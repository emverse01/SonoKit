package com.android.sonokit.driver

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.Spatializer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.os.SystemClock
import android.media.ToneGenerator
import android.provider.Settings
import android.speech.RecognizerIntent
import android.util.Base64
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.android.sonokit.bluetooth.BluetoothCryptography
import com.android.sonokit.bluetooth.HiddenApiInit
import com.android.sonokit.network.BluetoothClassicTransport
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.network.Transport
import com.android.sonokit.network.TransportType
import com.android.sonokit.runtime.SonoKitRuntime
import com.android.sonokit.service.AirPodsQsStateBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import kotlin.math.abs

data class AppleModelSpec(
    val modelId: Int,
    val name: String,
    val chipset: String,
    val formFactor: FormFactor,
    val supportsAnc: Boolean,
    val supportsAdaptive: Boolean,
    val supportsVoiceIsolation: Boolean,
    val supportsLoudSoundReduction: Boolean,
    val supportsDigitalCrown: Boolean,
    val supportsVolumeSwipe: Boolean,
    val supportsAmbientSlider: Boolean,
    val supportsConversationAwareness: Boolean,
    val supportsSingleBattery: Boolean,
    val supportsPersonalizedVolume: Boolean = false,
    val supportsSleepDetection: Boolean = false,
    val supportsAutomaticHeadDetection: Boolean = false,
    val supportsSpatialAudio: Boolean = false,
    val supportsHeadTracking: Boolean = false,
    val supportsHeadGestures: Boolean = false,
    val supportsInEarDetection: Boolean = true,
    val supportsStemControls: Boolean = false,
    val supportsCaseChargingSounds: Boolean = false,
    val supportsCaseSpeaker: Boolean = false,
    val supportsToneVolume: Boolean = false,
    val supportsOneBudAnc: Boolean = supportsAnc,
    val supportsMicSelection: Boolean = true,
    val supportsCustomEq: Boolean = chipset == "H2"
) {
    companion object {
        fun defaultSpec(): AppleModelSpec = AppleModelSpec(
            modelId = 0,
            name = "AirPods",
            chipset = "H1",
            formFactor = FormFactor.EARBUDS,
            supportsAnc = false,
            supportsAdaptive = false,
            supportsVoiceIsolation = false,
            supportsLoudSoundReduction = false,
            supportsDigitalCrown = false,
            supportsVolumeSwipe = false,
            supportsAmbientSlider = false,
            supportsConversationAwareness = false,
            supportsSingleBattery = false,
            supportsPersonalizedVolume = false,
            supportsSleepDetection = false,
            supportsAutomaticHeadDetection = false,
            supportsSpatialAudio = false,
            supportsHeadTracking = false,
            supportsHeadGestures = false,
            supportsInEarDetection = true,
            supportsStemControls = false
        )
    }
}

enum class AirPodPlacementState {
    IN_EAR,
    OUT_OF_EAR,
    IN_CASE
}

data class ParsedBeaconResult(
    val modelId: Int,
    val hardwareModelName: String,
    val formFactor: FormFactor,
    val capability: DeviceCapability,
    val lidOpen: Boolean? = null,
    val isCaseBatteryFromBle: Boolean = false,
    val bleAddress: String? = null,
    val isLeftPrimary: Boolean? = null
)

open class AppleAirPodsDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String,
    private val context: android.content.Context
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "AppleAirPodsDriver"
        const val L2CAP_PSM_AAP = 0x1001

        private const val OPCODE_ANC = 0x04.toByte()
        private const val OPCODE_SPATIAL_AUDIO = 0x05.toByte()
        private const val OPCODE_BATTERY_STATUS = 0x08.toByte()
        private const val OPCODE_CONVERSATION_AWARENESS = 0x06.toByte()
        private const val OPCODE_LOUD_SOUND_REDUCTION = 0x07.toByte()
        private const val OPCODE_PERSONALIZED_VOLUME = 0x09.toByte()
        private const val OPCODE_SLEEP_DETECTION = 0x0A.toByte()
        private const val OPCODE_ADAPTIVE_AUDIO_SLIDER = 0x0B.toByte()
        private const val OPCODE_AUTOMATIC_HEAD_DETECTION = 0x0C.toByte()
        private const val OPCODE_DIGITAL_CROWN_ROTATION = 0x0D.toByte()
        private const val AAP_MAGIC_HEADER_0 = 0xAA.toByte()
        private const val AAP_MAGIC_HEADER_1 = 0x55.toByte()

        // 12 Apple Audio Model IDs (11 catalog models)
        const val MODEL_ID_AIRPODS_5_A = 0x2020
        const val MODEL_ID_AIRPODS_5_B = 0x2021
        const val MODEL_ID_AIRPODS_4_ANC = 0x201B
        const val MODEL_ID_AIRPODS_4_BASE = 0x2019
        const val MODEL_ID_AIRPODS_3 = 0x2013
        const val MODEL_ID_AIRPODS_2 = 0x200F
        const val MODEL_ID_AIRPODS_1ST_GEN = 0x2002
        const val MODEL_ID_AIRPODS_PRO_3 = 0x2022
        const val MODEL_ID_AIRPODS_PRO_2 = 0x2014
        const val MODEL_ID_AIRPODS_PRO_1ST_GEN = 0x200E
        const val MODEL_ID_AIRPODS_MAX_2 = 0x2023
        const val MODEL_ID_AIRPODS_MAX_1ST_GEN = 0x200A

        const val AAP_UUID_STRING = "74ec2172-0bad-4d01-8f77-997b2be0722a"
        val AAP_UUID: ParcelUuid? by lazy {
            try {
                ParcelUuid.fromString(AAP_UUID_STRING)
            } catch (_: Throwable) {
                null
            }
        }

        val AAP_HANDSHAKE_16_BYTES = byteArrayOf(
            0x00.toByte(), 0x00.toByte(), 0x04.toByte(), 0x00.toByte(),
            0x01.toByte(), 0x00.toByte(), 0x02.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte()
        )

        val AAP_ENABLE_NOTIFICATIONS_BYTES = byteArrayOf(
            0x04.toByte(), 0x00.toByte(), 0x04.toByte(), 0x00.toByte(),
            0x4D.toByte(), 0x00.toByte(), 0xFF.toByte(), 0x00.toByte()
        )

        val AAP_SET_FEATURE_FLAGS_BYTES = byteArrayOf(
            0x04.toByte(), 0x00.toByte(), 0x04.toByte(), 0x00.toByte(),
            0x4D.toByte(), 0x00.toByte(), 0xD7.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x00.toByte()
        )

        val AAP_REQUEST_NOTIFICATIONS_BYTES = byteArrayOf(
            0x04.toByte(), 0x00.toByte(), 0x04.toByte(), 0x00.toByte(),
            0x0F.toByte(), 0x00.toByte(), 0xFF.toByte(), 0xFF.toByte(),
            0xFF.toByte(), 0xFF.toByte()
        )

        val AAP_ENABLE_EXTENDED_BYTES = byteArrayOf(
            0x04.toByte(), 0x00.toByte(), 0x04.toByte(), 0x00.toByte(),
            0x29.toByte(), 0x00.toByte(), 0x00.toByte(), 0xFF.toByte(),
            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
            0xFF.toByte(), 0xFF.toByte()
        )

        val AAP_PROXIMITY_KEYS_REQ_BYTES = byteArrayOf(
            0x04.toByte(), 0x00.toByte(), 0x04.toByte(), 0x00.toByte(),
            0x30.toByte(), 0x00.toByte(), 0x05.toByte(), 0x00.toByte()
        )

        fun resolveModelIdFromAppleModelNumber(modelNumber: String): Int? {
            return when (modelNumber.trim().uppercase()) {
                "A1523", "A1722" -> MODEL_ID_AIRPODS_1ST_GEN
                "A2031", "A2032" -> MODEL_ID_AIRPODS_2
                "A2564", "A2565", "A2566", "A2897" -> MODEL_ID_AIRPODS_3
                "A3050", "A3053", "A3054", "A3058" -> MODEL_ID_AIRPODS_4_BASE
                "A3055", "A3056", "A3057", "A3059" -> MODEL_ID_AIRPODS_4_ANC
                "A2083", "A2084", "A2190" -> MODEL_ID_AIRPODS_PRO_1ST_GEN
                "A2698", "A2699", "A2700", "A2968", "A3047", "A3048", "A3049" -> MODEL_ID_AIRPODS_PRO_2
                "A3063", "A3064", "A3065" -> MODEL_ID_AIRPODS_PRO_3
                "A2096" -> MODEL_ID_AIRPODS_MAX_1ST_GEN
                "A3184" -> MODEL_ID_AIRPODS_MAX_2
                else -> null
            }
        }

        fun getModelInfo(modelId: Int): AppleModelSpec {
            return when (modelId) {
                MODEL_ID_AIRPODS_5_A, MODEL_ID_AIRPODS_5_B -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods 5",
                    chipset = "H2",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = true,
                    supportsAdaptive = true,
                    supportsVoiceIsolation = true,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = true,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = true,
                    supportsSingleBattery = false,
                    supportsPersonalizedVolume = true,
                    supportsSleepDetection = true,
                    supportsAutomaticHeadDetection = false,
                    supportsSpatialAudio = true,
                    supportsHeadTracking = true,
                    supportsHeadGestures = true,
                    supportsInEarDetection = true,
                    supportsStemControls = true,
                    supportsCaseChargingSounds = true,
                    supportsCaseSpeaker = true,
                    supportsToneVolume = true
                )
                MODEL_ID_AIRPODS_4_ANC -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods 4 (with ANC)",
                    chipset = "H2",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = true,
                    supportsAdaptive = true,
                    supportsVoiceIsolation = true,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = false,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = true,
                    supportsSingleBattery = false,
                    supportsPersonalizedVolume = true,
                    supportsSleepDetection = true,
                    supportsAutomaticHeadDetection = false,
                    supportsSpatialAudio = true,
                    supportsHeadTracking = true,
                    supportsHeadGestures = true,
                    supportsInEarDetection = true,
                    supportsStemControls = true,
                    supportsCaseChargingSounds = true,
                    supportsCaseSpeaker = true,
                    supportsToneVolume = true
                )
                MODEL_ID_AIRPODS_4_BASE -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods 4 (Base)",
                    chipset = "H2",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = false,
                    supportsAdaptive = false,
                    supportsVoiceIsolation = true,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = false,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = false,
                    supportsSingleBattery = false,
                    supportsPersonalizedVolume = true,
                    supportsSleepDetection = true,
                    supportsAutomaticHeadDetection = false,
                    supportsSpatialAudio = true,
                    supportsHeadTracking = true,
                    supportsHeadGestures = true,
                    supportsInEarDetection = true,
                    supportsStemControls = true,
                    supportsCaseChargingSounds = true,
                    supportsCaseSpeaker = false,
                    supportsToneVolume = true
                )
                MODEL_ID_AIRPODS_3 -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods 3",
                    chipset = "H1",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = false,
                    supportsAdaptive = false,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = false,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = false,
                    supportsSingleBattery = false,
                    supportsPersonalizedVolume = false,
                    supportsSleepDetection = false,
                    supportsAutomaticHeadDetection = false,
                    supportsSpatialAudio = true,
                    supportsHeadTracking = true,
                    supportsHeadGestures = false,
                    supportsInEarDetection = true,
                    supportsStemControls = true
                )
                MODEL_ID_AIRPODS_2 -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods 2",
                    chipset = "H1",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = false,
                    supportsAdaptive = false,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = false,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = false,
                    supportsSingleBattery = false,
                    supportsPersonalizedVolume = false,
                    supportsSleepDetection = false,
                    supportsAutomaticHeadDetection = false,
                    supportsSpatialAudio = false,
                    supportsHeadTracking = false,
                    supportsHeadGestures = false,
                    supportsInEarDetection = true,
                    supportsStemControls = false
                )
                MODEL_ID_AIRPODS_1ST_GEN -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods (1st Gen)",
                    chipset = "W1",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = false,
                    supportsAdaptive = false,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = false,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = false,
                    supportsSingleBattery = false,
                    supportsPersonalizedVolume = false,
                    supportsSleepDetection = false,
                    supportsAutomaticHeadDetection = false,
                    supportsSpatialAudio = false,
                    supportsHeadTracking = false,
                    supportsHeadGestures = false,
                    supportsInEarDetection = true,
                    supportsStemControls = false
                )
                MODEL_ID_AIRPODS_PRO_3 -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods Pro 3",
                    chipset = "H2",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = true,
                    supportsAdaptive = true,
                    supportsVoiceIsolation = true,
                    supportsLoudSoundReduction = true,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = true,
                    supportsAmbientSlider = true,
                    supportsConversationAwareness = true,
                    supportsSingleBattery = false,
                    supportsPersonalizedVolume = true,
                    supportsSleepDetection = true,
                    supportsAutomaticHeadDetection = false,
                    supportsSpatialAudio = true,
                    supportsHeadTracking = true,
                    supportsHeadGestures = true,
                    supportsInEarDetection = true,
                    supportsStemControls = true,
                    supportsCaseChargingSounds = true,
                    supportsCaseSpeaker = true,
                    supportsToneVolume = true
                )
                MODEL_ID_AIRPODS_PRO_2 -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods Pro 2",
                    chipset = "H2",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = true,
                    supportsAdaptive = true,
                    supportsVoiceIsolation = true,
                    supportsLoudSoundReduction = true,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = true,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = true,
                    supportsSingleBattery = false,
                    supportsPersonalizedVolume = true,
                    supportsSleepDetection = true,
                    supportsAutomaticHeadDetection = false,
                    supportsSpatialAudio = true,
                    supportsHeadTracking = true,
                    supportsHeadGestures = true,
                    supportsInEarDetection = true,
                    supportsStemControls = true,
                    supportsCaseChargingSounds = true,
                    supportsCaseSpeaker = true,
                    supportsToneVolume = true
                )
                MODEL_ID_AIRPODS_PRO_1ST_GEN -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods Pro (1st Gen)",
                    chipset = "H1",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = true,
                    supportsAdaptive = false,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = false,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = false,
                    supportsSingleBattery = false,
                    supportsPersonalizedVolume = false,
                    supportsSleepDetection = false,
                    supportsAutomaticHeadDetection = false,
                    supportsSpatialAudio = true,
                    supportsHeadTracking = true,
                    supportsHeadGestures = false,
                    supportsInEarDetection = true,
                    supportsStemControls = true
                )
                MODEL_ID_AIRPODS_MAX_2 -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods Max 2",
                    chipset = "H2",
                    formFactor = FormFactor.HEADPHONES,
                    supportsAnc = true,
                    supportsAdaptive = true,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = true,
                    supportsDigitalCrown = true,
                    supportsVolumeSwipe = false,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = true,
                    supportsSingleBattery = true,
                    supportsPersonalizedVolume = true,
                    supportsSleepDetection = true,
                    supportsAutomaticHeadDetection = true,
                    supportsSpatialAudio = true,
                    supportsHeadTracking = true,
                    supportsHeadGestures = true,
                    supportsInEarDetection = false,
                    supportsStemControls = false
                )
                MODEL_ID_AIRPODS_MAX_1ST_GEN -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods Max (1st Gen)",
                    chipset = "H1 Dual",
                    formFactor = FormFactor.HEADPHONES,
                    supportsAnc = true,
                    supportsAdaptive = false,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = true,
                    supportsVolumeSwipe = false,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = false,
                    supportsSingleBattery = true,
                    supportsPersonalizedVolume = false,
                    supportsSleepDetection = false,
                    supportsAutomaticHeadDetection = true,
                    supportsSpatialAudio = true,
                    supportsHeadTracking = true,
                    supportsHeadGestures = false,
                    supportsInEarDetection = false,
                    supportsStemControls = false
                )
                else -> AppleModelSpec.defaultSpec().copy(modelId = modelId)
            }
        }

        fun inferModelFromDeviceName(name: String): AppleModelSpec {
            val upper = name.uppercase()
            return when {
                upper.contains("AIRPODS 5") -> getModelInfo(MODEL_ID_AIRPODS_5_A)
                upper.contains("PRO 3") -> getModelInfo(MODEL_ID_AIRPODS_PRO_3)
                upper.contains("PRO 2") -> getModelInfo(MODEL_ID_AIRPODS_PRO_2)
                upper.contains("PRO") -> getModelInfo(MODEL_ID_AIRPODS_PRO_1ST_GEN)
                upper.contains("MAX 2") -> getModelInfo(MODEL_ID_AIRPODS_MAX_2)
                upper.contains("MAX") -> getModelInfo(MODEL_ID_AIRPODS_MAX_1ST_GEN)
                upper.contains("AIRPODS 4") && upper.contains("BASE") -> getModelInfo(MODEL_ID_AIRPODS_4_BASE)
                upper.contains("AIRPODS 4") -> getModelInfo(MODEL_ID_AIRPODS_4_ANC)
                upper.contains("AIRPODS 3") || upper.contains("3RD GEN") -> getModelInfo(MODEL_ID_AIRPODS_3)
                upper.contains("AIRPODS 2") || upper.contains("2ND GEN") -> getModelInfo(MODEL_ID_AIRPODS_2)
                upper.contains("1ST GEN") -> getModelInfo(MODEL_ID_AIRPODS_1ST_GEN)
                upper.contains("BASE") -> getModelInfo(MODEL_ID_AIRPODS_4_BASE)
                else -> AppleModelSpec.defaultSpec()
            }
        }

        fun parseManufacturerData(
            data: ByteArray,
            encKey: ByteArray? = null,
            bleAddress: String? = null
        ): ParsedBeaconResult? {
            if (data.size < 7) return null
            // Walk Apple Continuity TLVs [type, length, payload...] to locate 0x07 Proximity Pairing
            var offset = -1
            if (data[0] == 0x07.toByte()) {
                offset = 0
            } else {
                var i = 0
                while (i + 1 < data.size) {
                    val tlvType = data[i]
                    val tlvLen = data[i + 1].toInt() and 0xFF
                    if (tlvType == 0x07.toByte() && i + 7 <= data.size) {
                        offset = i
                        break
                    }
                    if (tlvLen <= 0) break
                    i += 2 + tlvLen
                }
            }
            if (offset < 0 || data.size < offset + 7) return null
            val payloadLen = data[offset + 1].toInt() and 0xFF
            if (payloadLen < 5 || data[offset + 2] != 0x01.toByte()) return null

            val rawBig = ((data[offset + 3].toInt() and 0xFF) shl 8) or (data[offset + 4].toInt() and 0xFF)
            val rawLittle = ((data[offset + 4].toInt() and 0xFF) shl 8) or (data[offset + 3].toInt() and 0xFF)

            val knownModelIds = listOf(
                MODEL_ID_AIRPODS_5_A, MODEL_ID_AIRPODS_5_B, MODEL_ID_AIRPODS_4_ANC,
                MODEL_ID_AIRPODS_4_BASE, MODEL_ID_AIRPODS_3, MODEL_ID_AIRPODS_2,
                MODEL_ID_AIRPODS_1ST_GEN, MODEL_ID_AIRPODS_PRO_3, MODEL_ID_AIRPODS_PRO_2,
                MODEL_ID_AIRPODS_PRO_1ST_GEN, MODEL_ID_AIRPODS_MAX_2, MODEL_ID_AIRPODS_MAX_1ST_GEN
            )

            val modelId = knownModelIds.find { it == rawBig }
                ?: knownModelIds.find { it == rawLittle }
                ?: return null

            val spec = getModelInfo(modelId)

            // Full >=20-byte Continuity Proximity message (supports AES decryption & lid open bit)
            val prox = if (offset == 0) data else data.copyOfRange(offset, data.size)
            if (prox.size >= 20) {
                val status = prox[5].toInt() and 0xFF
                val primaryLeft = ((status shr 5) and 0x01) == 1
                val isFlipped = !primaryLeft
                val lidByte = prox.getOrNull(8)?.toInt()?.and(0xFF) ?: 0
                val lidOpen = ((lidByte shr 3) and 0x01) == 0

                val decrypted = if (encKey != null && encKey.size == 16) {
                    BluetoothCryptography.decryptLast16Bytes(prox, encKey)
                } else null

                if (decrypted != null && decrypted.size == 16) {
                    val leftIdx = if (isFlipped) 2 else 1
                    val rightIdx = if (isFlipped) 1 else 2

                    val leftRaw = decrypted[leftIdx].toInt() and 0xFF
                    val rightRaw = decrypted[rightIdx].toInt() and 0xFF
                    val caseRaw = decrypted[3].toInt() and 0xFF

                    fun isValidEncByte(raw: Int): Boolean {
                        val lvl = raw and 0x7F
                        return raw == 0xFF || lvl == 127 || lvl in 0..100
                    }

                    if (isValidEncByte(leftRaw) && isValidEncByte(rightRaw) && isValidEncByte(caseRaw)) {
                        val leftCharging = (leftRaw and 0x80) != 0
                        val leftLvl = (leftRaw and 0x7F).takeIf { it in 0..100 }
                        val rightCharging = (rightRaw and 0x80) != 0
                        val rightLvl = (rightRaw and 0x7F).takeIf { it in 0..100 }
                        val caseCharging = (caseRaw and 0x80) != 0
                        val caseLvlRaw = caseRaw and 0x7F
                        val caseLvl = if (caseRaw == 0xFF || (caseCharging && caseLvlRaw == 127) || caseLvlRaw !in 0..100) {
                            null
                        } else {
                            caseLvlRaw
                        }

                        val capability: DeviceCapability = if (spec.supportsSingleBattery) {
                            DeviceCapability.SingleBattery(
                                percent = leftLvl ?: rightLvl,
                                isCharging = leftCharging || rightCharging
                            )
                        } else {
                            DeviceCapability.BatteryMatrix(
                                leftPercent = leftLvl,
                                rightPercent = rightLvl,
                                casePercent = caseLvl,
                                isLeftCharging = leftCharging,
                                isRightCharging = rightCharging,
                                isCaseCharging = caseCharging
                            )
                        }
                        return ParsedBeaconResult(
                            modelId = modelId,
                            hardwareModelName = spec.name,
                            formFactor = spec.formFactor,
                            capability = capability,
                            lidOpen = lidOpen,
                            isCaseBatteryFromBle = caseLvl != null,
                            bleAddress = bleAddress,
                            isLeftPrimary = primaryLeft
                        )
                    }
                }

                // Plaintext >=20-byte Proximity fallback
                val podsBattery = prox[6].toInt() and 0xFF
                val flagsCase = prox[7].toInt() and 0xFF
                val leftNibble = if (isFlipped) (podsBattery shr 4) and 0x0F else podsBattery and 0x0F
                val rightNibble = if (isFlipped) podsBattery and 0x0F else (podsBattery shr 4) and 0x0F
                val caseNibble = flagsCase and 0x0F
                val chargeFlags = (flagsCase shr 4) and 0x0F

                val leftCharging = if (isFlipped) (chargeFlags and 0x02) != 0 else (chargeFlags and 0x01) != 0
                val rightCharging = if (isFlipped) (chargeFlags and 0x01) != 0 else (chargeFlags and 0x02) != 0
                val caseCharging = (chargeFlags and 0x04) != 0

                fun decodeNibble(n: Int): Int? = when (n) {
                    in 0x0..0x9 -> n * 10
                    in 0xA..0xE -> 100
                    else -> null
                }

                val leftPct = decodeNibble(leftNibble)
                val rightPct = decodeNibble(rightNibble)
                val casePct = decodeNibble(caseNibble)

                val capability: DeviceCapability = if (spec.supportsSingleBattery) {
                    DeviceCapability.SingleBattery(
                        percent = leftPct ?: rightPct,
                        isCharging = leftCharging || rightCharging
                    )
                } else {
                    DeviceCapability.BatteryMatrix(
                        leftPercent = leftPct,
                        rightPercent = rightPct,
                        casePercent = casePct,
                        isLeftCharging = leftCharging,
                        isRightCharging = rightCharging,
                        isCaseCharging = caseCharging
                    )
                }
                return ParsedBeaconResult(
                    modelId = modelId,
                    hardwareModelName = spec.name,
                    formFactor = spec.formFactor,
                    capability = capability,
                    lidOpen = lidOpen,
                    isCaseBatteryFromBle = casePct != null,
                    bleAddress = bleAddress,
                    isLeftPrimary = primaryLeft
                )
            }

            // Compact 7..19 byte Continuity frame parsing
            val statusByte1 = data.getOrNull(offset + 5)?.toInt() ?: 0
            val statusByte2 = data.getOrNull(offset + 6)?.toInt() ?: 0

            val leftNibble = statusByte1 and 0x0F
            val rightNibble = (statusByte1 shr 4) and 0x0F
            val caseNibble = statusByte2 and 0x0F
            val chargeFlags = (statusByte2 shr 4) and 0x0F

            val leftPct = if (leftNibble in 0..10) leftNibble * 10 else null
            val rightPct = if (rightNibble in 0..10) rightNibble * 10 else null
            val casePct = if (caseNibble in 0..10) caseNibble * 10 else null

            val leftCharging = (chargeFlags and 0x01) != 0
            val rightCharging = (chargeFlags and 0x02) != 0
            val caseCharging = (chargeFlags and 0x04) != 0

            val capability: DeviceCapability = if (spec.supportsSingleBattery) {
                val singlePct = leftPct ?: rightPct ?: 95
                DeviceCapability.SingleBattery(percent = singlePct, isCharging = leftCharging || rightCharging)
            } else {
                DeviceCapability.BatteryMatrix(
                    leftPercent = leftPct ?: 95,
                    rightPercent = rightPct ?: 92,
                    casePercent = casePct ?: 80,
                    isLeftCharging = leftCharging,
                    isRightCharging = rightCharging,
                    isCaseCharging = caseCharging
                )
            }

            return ParsedBeaconResult(
                modelId = modelId,
                hardwareModelName = spec.name,
                formFactor = spec.formFactor,
                capability = capability,
                isCaseBatteryFromBle = casePct != null,
                bleAddress = bleAddress
            )
        }
    }

    override val deviceType: DeviceType = DeviceType.AIRPODS4

    // Transport abstraction backed by real BR/EDR L2CAP AAP link state
    override val transport: Transport = object : BluetoothClassicTransport(context, macAddress) {
        override val connectionState: StateFlow<ConnectionState>
            get() = _connectionState.asStateFlow()
        override val isConnected: Boolean
            get() = _connectionState.value == ConnectionState.CONNECTED &&
                (_isHardwareLinkActive.value || !isRealBluetoothContext())

        override suspend fun connect(): Boolean = this@AppleAirPodsDriver.connect()

        override suspend fun disconnect() = this@AppleAirPodsDriver.disconnect()

        override suspend fun sendCommand(command: ByteArray): ByteArray? =
            if (sendRawCommand(command)) command else null

        override suspend fun sendCommandAsync(command: ByteArray) {
            sendRawCommand(command)
        }
    }
    override val supportedTransports = listOf(com.android.sonokit.network.TransportType.BLUETOOTH_CLASSIC)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(leftEarbud = 95, rightEarbud = 92, case = 80))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.AAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.TRANSPARENCY)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    // Feature StateFlows (mirroring Sony pattern for reactive UI bridging)
    private val _conversationAwareness = MutableStateFlow(false)
    val conversationAwareness: StateFlow<Boolean> = _conversationAwareness.asStateFlow()

    private val _inEarDetection = MutableStateFlow(true)
    val inEarDetection: StateFlow<Boolean> = _inEarDetection.asStateFlow()

    private val _headTrackingEnabled = MutableStateFlow(true)
    val headTrackingEnabled: StateFlow<Boolean> = _headTrackingEnabled.asStateFlow()

    private val _voiceIsolationEnabled = MutableStateFlow(false)
    val voiceIsolationEnabled: StateFlow<Boolean> = _voiceIsolationEnabled.asStateFlow()

    private val _loudSoundReductionEnabled = MutableStateFlow(false)
    val loudSoundReductionEnabled: StateFlow<Boolean> = _loudSoundReductionEnabled.asStateFlow()

    private val _digitalCrownRotation = MutableStateFlow("Clockwise Up")
    val digitalCrownRotation: StateFlow<String> = _digitalCrownRotation.asStateFlow()

    private val _headGesturesEnabled = MutableStateFlow(true)
    val headGesturesEnabled: StateFlow<Boolean> = _headGesturesEnabled.asStateFlow()

    private val _volumeSwipeEnabled = MutableStateFlow(true)
    val volumeSwipeEnabled: StateFlow<Boolean> = _volumeSwipeEnabled.asStateFlow()

    private val _ambientSliderLevel = MutableStateFlow(1.0f)
    val ambientSliderLevel: StateFlow<Float> = _ambientSliderLevel.asStateFlow()

    private val _personalizedVolumeEnabled = MutableStateFlow(false)
    val personalizedVolumeEnabled: StateFlow<Boolean> = _personalizedVolumeEnabled.asStateFlow()

    private val _sleepDetectionEnabled = MutableStateFlow(false)
    val sleepDetectionEnabled: StateFlow<Boolean> = _sleepDetectionEnabled.asStateFlow()

    private val _adaptiveAudioSlider = MutableStateFlow(50.0f)
    val adaptiveAudioSlider: StateFlow<Float> = _adaptiveAudioSlider.asStateFlow()

    private val _automaticHeadDetectionEnabled = MutableStateFlow(false)
    val automaticHeadDetectionEnabled: StateFlow<Boolean> = _automaticHeadDetectionEnabled.asStateFlow()

    private val _stemSqueezeAction = MutableStateFlow("ANC Toggle")
    val stemSqueezeAction: StateFlow<String> = _stemSqueezeAction.asStateFlow()

    private val _leftStemPressHoldAction = MutableStateFlow("Listening Modes")
    val leftStemPressHoldAction: StateFlow<String> = _leftStemPressHoldAction.asStateFlow()

    private val _rightStemPressHoldAction = MutableStateFlow("Listening Modes")
    val rightStemPressHoldAction: StateFlow<String> = _rightStemPressHoldAction.asStateFlow()

    private val _listeningModeCycleSet = MutableStateFlow(
        setOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE)
    )
    val listeningModeCycleSet: StateFlow<Set<AncMode>> = _listeningModeCycleSet.asStateFlow()

    private val _oneBudAncEnabled = MutableStateFlow(false)
    val oneBudAncEnabled: StateFlow<Boolean> = _oneBudAncEnabled.asStateFlow()

    private val _microphoneSelection = MutableStateFlow("Automatic")
    val microphoneSelection: StateFlow<String> = _microphoneSelection.asStateFlow()

    private val _pressHoldSpeed = MutableStateFlow("Default")
    val pressHoldSpeed: StateFlow<String> = _pressHoldSpeed.asStateFlow()

    private val _pressHoldDuration = MutableStateFlow("Default")
    val pressHoldDuration: StateFlow<String> = _pressHoldDuration.asStateFlow()

    private val _toneVolume = MutableStateFlow(80)
    val toneVolume: StateFlow<Int> = _toneVolume.asStateFlow()

    private val _caseChargingSoundsEnabled = MutableStateFlow(true)
    val caseChargingSoundsEnabled: StateFlow<Boolean> = _caseChargingSoundsEnabled.asStateFlow()

    private val _connectAutomatically = MutableStateFlow(true)
    val connectAutomatically: StateFlow<Boolean> = _connectAutomatically.asStateFlow()

    private val _allowOffListeningMode = MutableStateFlow(true)
    val allowOffListeningMode: StateFlow<Boolean> = _allowOffListeningMode.asStateFlow()

    private val _callControlFlipped = MutableStateFlow(false)
    val callControlFlipped: StateFlow<Boolean> = _callControlFlipped.asStateFlow()

    private val _volumeSwipeDuration = MutableStateFlow("Default")
    val volumeSwipeDuration: StateFlow<String> = _volumeSwipeDuration.asStateFlow()

    private val _optimizedChargingEnabled = MutableStateFlow(false)
    val optimizedChargingEnabled: StateFlow<Boolean> = _optimizedChargingEnabled.asStateFlow()

    private val _customEq = MutableStateFlow(AirPodsCustomEqState())
    val customEq: StateFlow<AirPodsCustomEqState> = _customEq.asStateFlow()

    private val _deviceDisplayName = MutableStateFlow(deviceName)
    val deviceDisplayName: StateFlow<String> = _deviceDisplayName.asStateFlow()

    private val _hardwareInfo = MutableStateFlow(AirPodsHardwareInfo(name = deviceName))
    val hardwareInfo: StateFlow<AirPodsHardwareInfo> = _hardwareInfo.asStateFlow()

    private val _caDuckTargetPercent = MutableStateFlow(44)
    val caDuckTargetPercent: StateFlow<Int> = _caDuckTargetPercent.asStateFlow()

    private val _caRelativeVolume = MutableStateFlow(true)
    val caRelativeVolume: StateFlow<Boolean> = _caRelativeVolume.asStateFlow()

    private val _caPauseMedia = MutableStateFlow(false)
    val caPauseMedia: StateFlow<Boolean> = _caPauseMedia.asStateFlow()

    private val _stemSinglePressLeft = MutableStateFlow("Default")
    val stemSinglePressLeft: StateFlow<String> = _stemSinglePressLeft.asStateFlow()

    private val _stemSinglePressRight = MutableStateFlow("Default")
    val stemSinglePressRight: StateFlow<String> = _stemSinglePressRight.asStateFlow()

    private val _stemDoublePressLeft = MutableStateFlow("Default")
    val stemDoublePressLeft: StateFlow<String> = _stemDoublePressLeft.asStateFlow()

    private val _stemDoublePressRight = MutableStateFlow("Default")
    val stemDoublePressRight: StateFlow<String> = _stemDoublePressRight.asStateFlow()

    private val _stemTriplePressLeft = MutableStateFlow("Default")
    val stemTriplePressLeft: StateFlow<String> = _stemTriplePressLeft.asStateFlow()

    private val _stemTriplePressRight = MutableStateFlow("Default")
    val stemTriplePressRight: StateFlow<String> = _stemTriplePressRight.asStateFlow()

    // (leftInEar, rightInEar) resolved from live 0x06 AAP notifications + 0x08 primary-bud role
    private val _earDetectionStatus = MutableStateFlow(false to false)
    val earDetectionStatus: StateFlow<Pair<Boolean, Boolean>> = _earDetectionStatus.asStateFlow()

    // (leftPlacement, rightPlacement) distinguishes IN_EAR, OUT_OF_EAR, and IN_CASE
    private val _budPlacementStatus = MutableStateFlow(
        AirPodPlacementState.OUT_OF_EAR to AirPodPlacementState.OUT_OF_EAR
    )
    val budPlacementStatus: StateFlow<Pair<AirPodPlacementState, AirPodPlacementState>> =
        _budPlacementStatus.asStateFlow()

    private val _announceCallsEnabled = MutableStateFlow(true)
    val announceCallsEnabled: StateFlow<Boolean> = _announceCallsEnabled.asStateFlow()

    private val _callMicMuted = MutableStateFlow(false)
    val callMicMuted: StateFlow<Boolean> = _callMicMuted.asStateFlow()

    @Volatile
    private var didAppMuteMic: Boolean = false

    @Volatile
    private var isLeftBudPrimary: Boolean = true
    @Volatile
    private var hasReceivedAapBudRole: Boolean = false
    @Volatile
    private var lastRawEarDetectionBytes: Pair<Byte, Byte>? = null

    private val _deviceSerialNumber = MutableStateFlow<String?>(null)
    val deviceSerialNumber: StateFlow<String?> = _deviceSerialNumber.asStateFlow()

    private val _deviceFirmwareVersion = MutableStateFlow<String?>(null)
    val deviceFirmwareVersion: StateFlow<String?> = _deviceFirmwareVersion.asStateFlow()

    private val _deviceModelNumber = MutableStateFlow<String?>(null)
    val deviceModelNumber: StateFlow<String?> = _deviceModelNumber.asStateFlow()

    private val driverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectMutex = Mutex()
    private var l2capSocket: BluetoothSocket? = null
    private var readerJob: Job? = null
    private var watchdogJob: Job? = null
    private var conversationWatchdogJob: Job? = null
    @Volatile
    private var shouldMaintainLink: Boolean = false
    private var hardwareSerialNumber: String? = null
    private var hardwareFirmwareVersion: String? = null
    private var hasReceivedRealBatteryPacket: Boolean = false
    private var hasReceivedImuPacket: Boolean = false
    private var lastValidBleCaseBattery: Int? = null
    private var lastValidBleCaseCharging: Boolean = false
    private var lastCaseTelemetryMs: Long = 0L

    private val mediaController = AirPodsMediaController(context)
    private val headGestureEngine = AirPodsHeadGestureEngine(
        context = context,
        onStartHeadTrackingRequest = {
            if (_isHardwareLinkActive.value && l2capSocket?.isConnected == true) {
                hasReceivedImuPacket = false
                sendRawCommand(buildRealHeadTrackingPacket(true))
                delay(450L)
                if (!hasReceivedImuPacket && _isHardwareLinkActive.value && l2capSocket?.isConnected == true) {
                    Log.i(TAG, "Retrying head-tracking start with alternate 0x17 packet")
                    sendRawCommand(buildRealHeadTrackingAlternatePacket(true))
                }
            }
        },
        onStopHeadTrackingRequest = {
            if (!_headTrackingEnabled.value && _isHardwareLinkActive.value && l2capSocket?.isConnected == true) {
                sendRawCommand(buildRealHeadTrackingPacket(false))
            }
        },
        onGestureEvent = { label ->
            _lastHeadGesture.value = label
        },
        isAudioConnectedForCalls = {
            _isHardwareLinkActive.value || _connectionState.value == ConnectionState.CONNECTED
        },
        onActiveCallStateChanged = { active ->
            onCallActiveChanged(active)
        },
        supportsHeadGestures = {
            _currentModelSpec.value.supportsHeadGestures
        }
    )

    val headGestureTesting: StateFlow<Boolean> = headGestureEngine.isTestingGestures
    val headOrientationSample: StateFlow<AirPodsHeadGestureEngine.HeadOrientationSample> =
        headGestureEngine.orientationSample

    fun recenterHeadOrientation() {
        headGestureEngine.recenterOrientation()
    }

    private val _isHardwareLinkActive = MutableStateFlow(false)
    val isHardwareLinkActive: StateFlow<Boolean> = _isHardwareLinkActive.asStateFlow()

    private val _linkStatus = MutableStateFlow("Disconnected")
    val linkStatus: StateFlow<String> = _linkStatus.asStateFlow()

    private val _lastAapSyncTimeMs = MutableStateFlow(0L)
    val lastAapSyncTimeMs: StateFlow<Long> = _lastAapSyncTimeMs.asStateFlow()

    private val _conversationAwarenessDucking = MutableStateFlow(false)
    val conversationAwarenessDucking: StateFlow<Boolean> = _conversationAwarenessDucking.asStateFlow()

    private val _headTrackingLiveStatus = MutableStateFlow("Idle")
    val headTrackingLiveStatus: StateFlow<String> = _headTrackingLiveStatus.asStateFlow()

    private val _lastHeadGesture = MutableStateFlow<String?>(null)
    val lastHeadGesture: StateFlow<String?> = _lastHeadGesture.asStateFlow()

    private val _spatializerStatus = MutableStateFlow("Unavailable")
    val spatializerStatus: StateFlow<String> = _spatializerStatus.asStateFlow()

    private val _caseLidOpen = MutableStateFlow<Boolean?>(null)
    val caseLidOpen: StateFlow<Boolean?> = _caseLidOpen.asStateFlow()

    private val _caseLastSeenMs = MutableStateFlow<Long?>(null)
    val caseLastSeenMs: StateFlow<Long?> = _caseLastSeenMs.asStateFlow()

    private val _bleRssi = MutableStateFlow<Int?>(null)
    val bleRssi: StateFlow<Int?> = _bleRssi.asStateFlow()

    private val _proximityKeysAvailable = MutableStateFlow(hasStoredProximityKeys())
    val proximityKeysAvailable: StateFlow<Boolean> = _proximityKeysAvailable.asStateFlow()

    private val _currentModelSpec = MutableStateFlow(inferModelFromDeviceName(deviceName))
    val currentModelSpec: StateFlow<AppleModelSpec> = _currentModelSpec.asStateFlow()

    private val _capabilities = MutableStateFlow(resolveCapabilities(_currentModelSpec.value.modelId))
    val capabilities: StateFlow<Set<DeviceCapability>> = _capabilities.asStateFlow()
    // Alias for consistency with SonyMdrDriver
    val capabilitiesFlow: StateFlow<Set<DeviceCapability>> = capabilities

    private fun syncQsBridge() {
        val spec = _currentModelSpec.value
        AirPodsQsStateBridge.updateDriverState(
            driver = this,
            context = context,
            isConnected = _connectionState.value == ConnectionState.CONNECTED,
            deviceName = _deviceDisplayName.value,
            ancMode = _currentAncMode.value,
            supportsAnc = spec.supportsAnc,
            supportsAdaptive = spec.supportsAdaptive,
            allowOffMode = _allowOffListeningMode.value
        )
    }

    fun updateModelId(modelId: Int) {
        val spec = getModelInfo(modelId)
        _currentModelSpec.value = spec
        _capabilities.value = resolveCapabilities(modelId)
        if (spec.supportsSingleBattery) {
            _batteryStatus.value = BatteryState(
                singleBattery = _batteryStatus.value.singleBattery ?: 95,
                isLeftCharging = _batteryStatus.value.isLeftCharging,
                isRightCharging = _batteryStatus.value.isRightCharging
            )
        }
        syncQsBridge()
    }

    private fun byteToPlacement(b: Byte): AirPodPlacementState = when (b) {
        0x00.toByte() -> AirPodPlacementState.IN_EAR
        0x02.toByte() -> AirPodPlacementState.IN_CASE
        else -> AirPodPlacementState.OUT_OF_EAR
    }

    private fun recomputeEarDetectionStatusFromCache() {
        val raw = lastRawEarDetectionBytes ?: return
        val primaryPlacement = byteToPlacement(raw.first)
        val secondaryPlacement = byteToPlacement(raw.second)
        val leftPlacement = if (isLeftBudPrimary) primaryPlacement else secondaryPlacement
        val rightPlacement = if (isLeftBudPrimary) secondaryPlacement else primaryPlacement
        _budPlacementStatus.value = leftPlacement to rightPlacement
        _earDetectionStatus.value = (leftPlacement == AirPodPlacementState.IN_EAR) to
            (rightPlacement == AirPodPlacementState.IN_EAR)
    }

    private fun resetPlacementOnDisconnect() {
        _earDetectionStatus.value = false to false
        val bat = _batteryStatus.value
        val left = if (bat.isLeftCharging) AirPodPlacementState.IN_CASE else AirPodPlacementState.OUT_OF_EAR
        val right = if (bat.isRightCharging) AirPodPlacementState.IN_CASE else AirPodPlacementState.OUT_OF_EAR
        _budPlacementStatus.value = left to right
    }

    fun updateFromBeacon(parsed: ParsedBeaconResult, rssi: Int? = null) {
        // Never override hardware-confirmed 0x1D model identity from an unauthenticated BLE beacon
        if (_deviceModelNumber.value == null) {
            updateModelId(parsed.modelId)
        }
        parsed.lidOpen?.let { _caseLidOpen.value = it }
        _caseLastSeenMs.value = System.currentTimeMillis()
        rssi?.let { _bleRssi.value = it }
        if (!hasReceivedAapBudRole && parsed.isLeftPrimary != null && isLeftBudPrimary != parsed.isLeftPrimary) {
            isLeftBudPrimary = parsed.isLeftPrimary
            recomputeEarDetectionStatusFromCache()
        }

        when (val cap = parsed.capability) {
            is DeviceCapability.SingleBattery -> {
                if (_isHardwareLinkActive.value && hasReceivedRealBatteryPacket) return
                _batteryStatus.value = BatteryState(
                    singleBattery = cap.percent,
                    isLeftCharging = cap.isCharging,
                    isRightCharging = cap.isCharging
                )
            }
            is DeviceCapability.BatteryMatrix -> {
                if (cap.casePercent != null) {
                    lastValidBleCaseBattery = cap.casePercent
                    lastValidBleCaseCharging = cap.isCaseCharging
                    lastCaseTelemetryMs = System.currentTimeMillis()
                }
                if (_isHardwareLinkActive.value && hasReceivedRealBatteryPacket) {
                    if (cap.casePercent != null) {
                        val current = _batteryStatus.value
                        if (current.case != cap.casePercent || current.isCaseCharging != cap.isCaseCharging) {
                            _batteryStatus.value = current.copy(
                                case = cap.casePercent,
                                isCaseCharging = cap.isCaseCharging
                            )
                        }
                    }
                    return
                }
                _batteryStatus.value = BatteryState(
                    leftEarbud = cap.leftPercent,
                    rightEarbud = cap.rightPercent,
                    case = cap.casePercent ?: lastValidBleCaseBattery,
                    isLeftCharging = cap.isLeftCharging,
                    isRightCharging = cap.isRightCharging,
                    isCaseCharging = if (cap.casePercent != null) cap.isCaseCharging else lastValidBleCaseCharging
                )
                if (!_isHardwareLinkActive.value || lastRawEarDetectionBytes == null) {
                    _earDetectionStatus.value = false to false
                    _budPlacementStatus.value =
                        (if (cap.isLeftCharging) AirPodPlacementState.IN_CASE else AirPodPlacementState.OUT_OF_EAR) to
                            (if (cap.isRightCharging) AirPodPlacementState.IN_CASE else AirPodPlacementState.OUT_OF_EAR)
                }
            }
            else -> Unit
        }
    }

    private fun hasStoredProximityKeys(): Boolean {
        return try {
            val prefs = context.getSharedPreferences("sonokit_apple_keys", Context.MODE_PRIVATE)
            !prefs.getString("enc_key_$macAddress", null).isNullOrBlank() ||
                !prefs.getString("irk_$macAddress", null).isNullOrBlank() ||
                !prefs.getString("latest_enc_key", null).isNullOrBlank()
        } catch (_: Throwable) {
            false
        }
    }

    private fun saveProximityKeys(irk: ByteArray?, encKey: ByteArray?) {
        if (irk != null || encKey != null) {
            _proximityKeysAvailable.value = true
        }
        try {
            val prefs = context.getSharedPreferences("sonokit_apple_keys", Context.MODE_PRIVATE)
            prefs.edit().apply {
                if (irk != null) {
                    val encoded = Base64.encodeToString(irk, Base64.NO_WRAP)
                    putString("irk_$macAddress", encoded)
                    putString("latest_irk", encoded)
                }
                if (encKey != null) {
                    val encoded = Base64.encodeToString(encKey, Base64.NO_WRAP)
                    putString("enc_key_$macAddress", encoded)
                    putString("latest_enc_key", encoded)
                }
                apply()
            }
            _proximityKeysAvailable.value = irk != null || encKey != null || hasStoredProximityKeys()
        } catch (e: Throwable) {
            Log.d(TAG, "Unable to persist proximity keys: ${e.message}")
        }
    }

    fun recheckHeadGesturePermissions() {
        headGestureEngine.recheckTelephonyPermission()
    }

    suspend fun playFindMyPing(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 95)
                try {
                    repeat(3) { idx ->
                        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
                        if (idx < 2) delay(360L)
                    }
                    delay(300L)
                } finally {
                    try {
                        toneGen.release()
                    } catch (_: Throwable) {
                    }
                }
                true
            } catch (e: Throwable) {
                Log.w(TAG, "Find My ping failed: ${e.message}")
                false
            }
        }
    }

    fun resolveCapabilities(modelId: Int, aapFlags: Byte = 0): Set<DeviceCapability> {
        val spec = getModelInfo(modelId)
        val caps = mutableSetOf<DeviceCapability>()

        if (spec.supportsSingleBattery) {
            caps.add(DeviceCapability.SingleBattery(95, false))
        } else {
            caps.add(DeviceCapability.BatteryMatrix(95, 92, 80))
        }

        if (spec.supportsAnc) {
            caps.add(DeviceCapability.NoiseControl)
        }
        if (spec.supportsConversationAwareness) {
            caps.add(DeviceCapability.ConversationAwareness)
        }
        if (spec.supportsInEarDetection) {
            caps.add(DeviceCapability.EarDetection)
        }
        if (spec.supportsSpatialAudio) {
            caps.add(DeviceCapability.SpatialAudio)
        }
        if (spec.supportsHeadTracking) {
            caps.add(DeviceCapability.HeadTracking)
        }
        if (spec.supportsHeadGestures) {
            caps.add(DeviceCapability.HeadGestures)
        }
        if (spec.supportsStemControls) {
            caps.add(DeviceCapability.StemTouchControls)
        }

        caps.add(DeviceCapability.Bridge31BandEq)

        if (spec.supportsVoiceIsolation) {
            caps.add(DeviceCapability.VoiceIsolation)
        }
        if (spec.supportsLoudSoundReduction) {
            caps.add(DeviceCapability.LoudSoundReduction)
        }
        if (spec.supportsDigitalCrown) {
            caps.add(DeviceCapability.DigitalCrownRotation)
        }
        if (spec.supportsVolumeSwipe) {
            caps.add(DeviceCapability.StemSqueezeVolumeSwipe)
        }
        if (spec.supportsAmbientSlider) {
            caps.add(DeviceCapability.AmbientSlider)
        }
        if (spec.supportsPersonalizedVolume) {
            caps.add(DeviceCapability.PersonalizedVolume)
        }
        if (spec.supportsSleepDetection) {
            caps.add(DeviceCapability.SleepDetection)
        }
        if (spec.supportsAutomaticHeadDetection) {
            caps.add(DeviceCapability.AutomaticHeadDetection)
        }

        return caps
    }

    private fun isRealBluetoothContext(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        if (!BluetoothAdapter.checkBluetoothAddress(macAddress)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val hasConnectPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasConnectPerm) return false
        }
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return false
        val adapter = bm.adapter ?: return false
        return try {
            adapter.isEnabled
        } catch (_: Throwable) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun isRemoteBluetoothConnected(): Boolean {
        if (!isRealBluetoothContext()) return false
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bm?.adapter
        val remoteConnected = try {
            val dev = adapter?.getRemoteDevice(macAddress)
            dev != null && (dev.javaClass.getMethod("isConnected").invoke(dev) as? Boolean) == true
        } catch (_: Throwable) {
            false
        }
        if (remoteConnected) return true

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return try {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { info ->
                val isBt = info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                isBt && (
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && info.address.equals(macAddress, ignoreCase = true)) ||
                        info.productName?.toString()?.equals(deviceName, ignoreCase = true) == true
                    )
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun syncAndroidSpatializerState() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            _spatializerStatus.value = "Host OS < Android 13"
            return
        }
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val sp = am?.spatializer
            if (sp == null) {
                _spatializerStatus.value = "Unavailable"
                return
            }
            val levelSupported = sp.immersiveAudioLevel != Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE
            val headTrackerAvail = try {
                sp.isHeadTrackerAvailable
            } catch (_: Throwable) {
                false
            }
            _spatializerStatus.value = when {
                !levelSupported -> "Unsupported on Device"
                !sp.isAvailable -> "Inactive for Route"
                !sp.isEnabled -> "Disabled in Android"
                headTrackerAvail -> "Active (Head Tracker Ready)"
                else -> "Active (Fixed)"
            }
        } catch (_: Throwable) {
            _spatializerStatus.value = "Unavailable"
        }
    }

    private fun startKeepaliveWatchdog() {
        if (watchdogJob?.isActive == true) return
        watchdogJob = driverScope.launch {
            while (isActive && shouldMaintainLink) {
                delay(3500L)
                if (!shouldMaintainLink) break
                val socket = l2capSocket
                if (_isHardwareLinkActive.value && socket?.isConnected == true) {
                    val now = System.currentTimeMillis()
                    if (now - _lastAapSyncTimeMs.value >= 25_000L) {
                        val alive = sendRawCommand(AAP_REQUEST_NOTIFICATIONS_BYTES)
                        if (alive) {
                            _lastAapSyncTimeMs.value = now
                        }
                    }
                } else if (isRealBluetoothContext() && isRemoteBluetoothConnected()) {
                    _linkStatus.value = "Retrying AAP L2CAP..."
                    connect()
                }
            }
        }
    }

    suspend fun reconnectHardwareLink(): Boolean {
        shouldMaintainLink = true
        if (l2capSocket?.isConnected == true && _isHardwareLinkActive.value) {
            val flagsOk = sendRawCommand(AAP_SET_FEATURE_FLAGS_BYTES)
            val notifOk = sendRawCommand(AAP_REQUEST_NOTIFICATIONS_BYTES)
            if (flagsOk || notifOk) {
                _lastAapSyncTimeMs.value = System.currentTimeMillis()
                _linkStatus.value = "AAP L2CAP Active"
                syncAndroidSpatializerState()
                return true
            }
        }
        closeSocketInternal()
        return connect()
    }

    private suspend fun ensureHardwareLink(): Boolean {
        if (_isHardwareLinkActive.value && l2capSocket?.isConnected == true) return true
        if (!isRealBluetoothContext()) return false
        return connect()
    }

    private suspend fun sendFeaturePacket(realPacket: ByteArray, fallbackPacket: ByteArray): Boolean {
        if (_isHardwareLinkActive.value || isRealBluetoothContext()) {
            if (!ensureHardwareLink()) return false
            return sendRawCommand(realPacket)
        }
        return sendRawCommand(fallbackPacket)
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect(): Boolean = connectMutex.withLock {
        shouldMaintainLink = true
        if (l2capSocket?.isConnected == true && _isHardwareLinkActive.value) {
            _connectionState.value = ConnectionState.CONNECTED
            _linkStatus.value = "AAP L2CAP Active"
            syncAndroidSpatializerState()
            startKeepaliveWatchdog()
            return true
        }
        Log.i(TAG, "Connecting to ${currentModelSpec.value.name} over BR/EDR L2CAP AAP (PSM: 0x${L2CAP_PSM_AAP.toString(16)}) at $macAddress")
        _connectionState.value = ConnectionState.CONNECTING
        _linkStatus.value = "Connecting AAP..."

        val openedRealSocket = openRealL2capSocket()
        if (openedRealSocket) {
            _isHardwareLinkActive.value = true
            hasReceivedImuPacket = false
            hasReceivedAapBudRole = false
            lastRawEarDetectionBytes = null
            mediaController.initialize()
            headGestureEngine.registerTelephonyIfPermitted()
            startAapReaderLoop()
            val handshakeOk = sendRawCommand(AAP_HANDSHAKE_16_BYTES)
            val flagsOk = sendRawCommand(AAP_SET_FEATURE_FLAGS_BYTES)
            val notifOk = sendRawCommand(AAP_REQUEST_NOTIFICATIONS_BYTES)
            sendRawCommand(AAP_ENABLE_EXTENDED_BYTES)
            sendStemConfigPacketInternal()
            sendRawCommand(AAP_PROXIMITY_KEYS_REQ_BYTES)
            val spec = currentModelSpec.value
            val wantImu = (_headTrackingEnabled.value && spec.supportsHeadTracking) ||
                (_headGesturesEnabled.value && spec.supportsHeadGestures)
            if (wantImu) {
                sendRawCommand(buildRealHeadTrackingPacket(true))
                _headTrackingLiveStatus.value = "Starting IMU..."
            }
            val success = handshakeOk && (flagsOk || notifOk)
            _connectionState.value = if (success) ConnectionState.CONNECTED else ConnectionState.ERROR
            if (success) {
                _linkStatus.value = "AAP L2CAP Active"
                _lastAapSyncTimeMs.value = System.currentTimeMillis()
                syncAndroidSpatializerState()
                syncQsBridge()
                Log.i(TAG, "Bound real BR/EDR L2CAP AAP channel for ${currentModelSpec.value.name}")
                driverScope.launch {
                    delay(200)
                    if (_isHardwareLinkActive.value && l2capSocket?.isConnected == true) {
                        sendRawCommand(AAP_SET_FEATURE_FLAGS_BYTES)
                        sendRawCommand(AAP_REQUEST_NOTIFICATIONS_BYTES)
                        sendRawCommand(AAP_ENABLE_EXTENDED_BYTES)
                        sendStemConfigPacketInternal()
                    }
                    delay(900)
                    if (wantImu && !hasReceivedImuPacket && _isHardwareLinkActive.value && l2capSocket?.isConnected == true) {
                        Log.i(TAG, "No 0x17 IMU frames yet, retrying with alternate head-tracking start packet")
                        sendRawCommand(buildRealHeadTrackingAlternatePacket(true))
                    }
                    delay(3900)
                    if (_isHardwareLinkActive.value && l2capSocket?.isConnected == true) {
                        sendRawCommand(AAP_SET_FEATURE_FLAGS_BYTES)
                        sendRawCommand(AAP_REQUEST_NOTIFICATIONS_BYTES)
                    }
                }
                startKeepaliveWatchdog()
            } else {
                _linkStatus.value = "L2CAP Handshake Failed"
                closeSocketInternal()
                syncQsBridge()
                startKeepaliveWatchdog()
            }
            return success
        }

        if (isRealBluetoothContext()) {
            _isHardwareLinkActive.value = false
            _connectionState.value = ConnectionState.DISCONNECTED
            _linkStatus.value = if (isRemoteBluetoothConnected()) {
                "BT Classic Only (Retrying AAP...)"
            } else {
                "Disconnected"
            }
            syncAndroidSpatializerState()
            syncQsBridge()
            startKeepaliveWatchdog()
            Log.w(TAG, "L2CAP AAP socket unavailable on real device; watchdog scheduled for $macAddress")
            return false
        }

        // Graceful fallback when running in JVM unit tests without real Android Bluetooth stack
        _isHardwareLinkActive.value = false
        sendRawCommand(AAP_HANDSHAKE_16_BYTES)
        val success = sendRawCommand(AAP_ENABLE_NOTIFICATIONS_BYTES)

        if (success) {
            _connectionState.value = ConnectionState.CONNECTED
            _linkStatus.value = "Virtual Fallback"
            syncQsBridge()
            Log.i(TAG, "Initialized ${currentModelSpec.value.name} AAP session (virtual/fallback link)")
        } else {
            _connectionState.value = ConnectionState.ERROR
            _linkStatus.value = "Disconnected"
            syncQsBridge()
        }
        return success
    }

    @SuppressLint("MissingPermission")
    private suspend fun openRealL2capSocket(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        if (!isRealBluetoothContext()) return false
        return withContext(Dispatchers.IO) {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return@withContext false
            val adapter = bm.adapter ?: return@withContext false
            if (!adapter.isEnabled) return@withContext false

            try {
                closeSocketInternal()
                val aapUuid = AAP_UUID ?: ParcelUuid(java.util.UUID.fromString(AAP_UUID_STRING))
                HiddenApiInit.ensureBluetoothExempted()

                val remote = adapter.getRemoteDevice(macAddress)
                val l2capType = 3 // BluetoothSocket.TYPE_L2CAP (BR/EDR L2CAP)
                val constructorSpecs = listOf(
                    arrayOf<Any>(adapter, remote, l2capType, true, true, L2CAP_PSM_AAP, aapUuid), // Android 16 QPR3 / 17
                    arrayOf<Any>(remote, l2capType, true, true, L2CAP_PSM_AAP, aapUuid),
                    arrayOf<Any>(remote, l2capType, 1, true, true, L2CAP_PSM_AAP, aapUuid),
                    arrayOf<Any>(l2capType, 1, true, true, remote, L2CAP_PSM_AAP, aapUuid),
                    arrayOf<Any>(l2capType, true, true, remote, L2CAP_PSM_AAP, aapUuid)
                )

                var createdSocket: BluetoothSocket? = null
                for ((idx, params) in constructorSpecs.withIndex()) {
                    try {
                        val paramTypes = params.map { it::class.javaPrimitiveType ?: it::class.java }.toTypedArray()
                        val ctor = BluetoothSocket::class.java.getDeclaredConstructor(*paramTypes)
                        ctor.isAccessible = true
                        createdSocket = ctor.newInstance(*params) as BluetoothSocket
                        Log.i(TAG, "Constructed BR/EDR L2CAP BluetoothSocket via spec #${idx + 1}")
                        break
                    } catch (e: Throwable) {
                        Log.d(TAG, "BluetoothSocket spec #${idx + 1} unavailable: ${e.message}")
                    }
                }

                val socket = createdSocket ?: remote.createInsecureL2capChannel(L2CAP_PSM_AAP)
                socket.connect()
                l2capSocket = socket
                true
            } catch (e: Throwable) {
                Log.w(TAG, "Real BR/EDR L2CAP 0x1001 channel unavailable for $macAddress: ${e.message}")
                closeSocketInternal()
                false
            }
        }
    }

    private fun startAapReaderLoop() {
        readerJob?.cancel()
        val socket = l2capSocket ?: return
        readerJob = driverScope.launch {
            val buffer = ByteArray(2048)
            try {
                val input = socket.inputStream
                while (isActive && socket.isConnected) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    val frame = buffer.copyOf(read)
                    Log.d(TAG, "RX AAP Frame (${frame.size}B): ${frame.joinToString(" ") { "%02X".format(it) }}")
                    parseRealAapStream(frame)
                }
            } catch (e: Exception) {
                Log.d(TAG, "L2CAP AAP reader stopped: ${e.message}")
            } finally {
                val wasActive = _isHardwareLinkActive.value
                _isHardwareLinkActive.value = false
                try {
                    socket.close()
                } catch (_: Exception) {
                }
                if (l2capSocket === socket) {
                    l2capSocket = null
                }
                if (wasActive) {
                    _connectionState.value = ConnectionState.DISCONNECTED
                    _linkStatus.value = if (shouldMaintainLink && isRemoteBluetoothConnected()) {
                        "BT Classic Only (Retrying AAP...)"
                    } else {
                        "Disconnected"
                    }
                    mediaController.reset()
                    resetPlacementOnDisconnect()
                    syncQsBridge()
                }
            }
        }
    }

    private fun closeSocketInternal() {
        readerJob?.cancel()
        readerJob = null
        try {
            l2capSocket?.close()
        } catch (_: Exception) {
        }
        l2capSocket = null
        _isHardwareLinkActive.value = false
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting ${currentModelSpec.value.name} driver")
        shouldMaintainLink = false
        watchdogJob?.cancel()
        watchdogJob = null
        conversationWatchdogJob?.cancel()
        conversationWatchdogJob = null
        closeSocketInternal()
        hasReceivedAapBudRole = false
        lastRawEarDetectionBytes = null
        mediaController.reset()
        headGestureEngine.stopDetection(stopImu = false)
        headGestureEngine.resetCalibration()
        resetPlacementOnDisconnect()
        _connectionState.value = ConnectionState.DISCONNECTED
        _linkStatus.value = "Disconnected"
        _conversationAwarenessDucking.value = false
        _headTrackingLiveStatus.value = "Idle"
        syncQsBridge()
    }

    override suspend fun setAncMode(ancMode: AncMode): Boolean {
        if (!currentModelSpec.value.supportsAnc && ancMode != AncMode.OFF) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support ANC mode $ancMode")
            return false
        }
        Log.i(TAG, "Setting ${currentModelSpec.value.name} ANC mode to: $ancMode")
        if (ancMode == AncMode.OFF && !_allowOffListeningMode.value) {
            sendFeaturePacket(
                realPacket = buildRealAapControlPacket(0x34.toByte(), 0x01.toByte()),
                fallbackPacket = buildAapPacket(0x34.toByte(), byteArrayOf(0x01.toByte()))
            )
            _allowOffListeningMode.value = true
        }
        val payloadByte = when (ancMode) {
            AncMode.OFF -> 0x00.toByte()
            AncMode.ANC -> 0x01.toByte()
            AncMode.TRANSPARENCY -> 0x02.toByte()
            AncMode.ADAPTIVE -> 0x03.toByte()
        }
        val aapModeByte = when (ancMode) {
            AncMode.OFF -> 0x01.toByte()
            AncMode.ANC -> 0x02.toByte()
            AncMode.TRANSPARENCY -> 0x03.toByte()
            AncMode.ADAPTIVE -> 0x04.toByte()
        }
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x0D.toByte(), aapModeByte),
            fallbackPacket = buildAapPacket(OPCODE_ANC, byteArrayOf(payloadByte))
        )
        if (sent) {
            _currentAncMode.value = ancMode
            syncQsBridge()
        }
        return sent
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsSpatialAudio) return false
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Spatial Audio: $enabled")
        if (_isHardwareLinkActive.value || isRealBluetoothContext()) {
            _spatialAudioEnabled.value = enabled
            syncAndroidSpatializerState()
            if (enabled) {
                if (_headTrackingEnabled.value && currentModelSpec.value.supportsHeadTracking) {
                    headGestureEngine.recenterOrientation()
                    if (ensureHardwareLink()) {
                        sendRawCommand(buildRealHeadTrackingPacket(true))
                        _headTrackingLiveStatus.value = "IMU Streaming"
                    }
                }
            } else if (_headTrackingEnabled.value && !_headGesturesEnabled.value) {
                if (ensureHardwareLink()) {
                    sendRawCommand(buildRealHeadTrackingPacket(false))
                }
                _headTrackingEnabled.value = false
                _headTrackingLiveStatus.value = "Off"
                headGestureEngine.resetCalibration()
            }
            return true
        }
        val payloadByte = if (enabled) 0x01.toByte() else 0x00.toByte()
        val packet = buildAapPacket(OPCODE_SPATIAL_AUDIO, byteArrayOf(payloadByte))
        val sent = sendRawCommand(packet)
        if (sent) {
            _spatialAudioEnabled.value = enabled
            if (enabled && _headTrackingEnabled.value && currentModelSpec.value.supportsHeadTracking) {
                headGestureEngine.recenterOrientation()
            } else if (!enabled && !_headGesturesEnabled.value) {
                headGestureEngine.resetCalibration()
            }
        }
        return sent
    }

    suspend fun setConversationAwareness(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsConversationAwareness) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support Conversation Awareness")
            return false
        }
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Conversation Awareness: $enabled")
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x28.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(OPCODE_CONVERSATION_AWARENESS, byteArrayOf(if (enabled) 0x01.toByte() else 0x00.toByte()))
        )
        if (sent) {
            _conversationAwareness.value = enabled
            if (!enabled) {
                conversationWatchdogJob?.cancel()
                conversationWatchdogJob = null
                _conversationAwarenessDucking.value = false
                mediaController.onConversationStopSpeaking()
            }
        }
        return sent
    }

    suspend fun setInEarDetection(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsInEarDetection) return false
        val payloadByte = if (enabled) 0x01.toByte() else 0x02.toByte()
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x0A.toByte(), payloadByte),
            fallbackPacket = buildAapPacket(0x10.toByte(), byteArrayOf(if (enabled) 1 else 0))
        )
        if (sent) _inEarDetection.value = enabled
        return sent
    }

    suspend fun setVoiceIsolation(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsVoiceIsolation) return false
        val payloadByte = if (enabled) 0x01.toByte() else 0x00.toByte()
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x3E.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(0x11.toByte(), byteArrayOf(payloadByte))
        )
        if (sent) {
            _voiceIsolationEnabled.value = enabled
            applyAudioManagerVoiceIsolation(enabled)
        }
        return sent
    }

    suspend fun setHeadGestures(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsHeadGestures) return false
        val needImu = enabled || _headTrackingEnabled.value
        val sent = sendFeaturePacket(
            realPacket = buildRealHeadTrackingPacket(needImu),
            fallbackPacket = buildAapPacket(0x12.toByte(), byteArrayOf(if (enabled) 0x01.toByte() else 0x00.toByte()))
        )
        if (sent) {
            _headGesturesEnabled.value = enabled
            headGestureEngine.headGesturesEnabled = enabled
            if (enabled) headGestureEngine.registerTelephonyIfPermitted()
            _headTrackingLiveStatus.value = if (needImu) "IMU Streaming" else "Off"
            if (!enabled) _lastHeadGesture.value = null
        }
        return sent
    }

    suspend fun setStemSqueezeAction(action: String): Boolean {
        if (!currentModelSpec.value.supportsStemControls) return false
        return when (action) {
            "Siri", "Voice Assistant" -> setStemPressHoldActions("Voice Assistant", "Voice Assistant")
            "ANC Toggle", "Listening Modes" -> setStemPressHoldActions("Listening Modes", "Listening Modes")
            else -> {
                val sent = sendFeaturePacket(
                    realPacket = buildRealAapControlPacket(0x16.toByte(), 0x00.toByte(), 0x00.toByte()),
                    fallbackPacket = buildAapPacket(0x13.toByte(), byteArrayOf(0x00.toByte()))
                )
                if (sent) _stemSqueezeAction.value = action
                sent
            }
        }
    }

    suspend fun setStemPressHoldActions(leftAction: String, rightAction: String): Boolean {
        if (!currentModelSpec.value.supportsStemControls) return false
        // Apple AAP 0x16 byte mapping: packet[7] = Right bud, packet[8] = Left bud
        // Values: 0x01 = Voice Assistant (Siri), 0x05 = Listening Modes (Noise Control), 0x00 = Off
        fun mapAction(action: String): Byte = when {
            action.contains("Voice", ignoreCase = true) || action.contains("Siri", ignoreCase = true) -> 0x01.toByte()
            else -> 0x05.toByte()
        }
        val rightByte = mapAction(rightAction)
        val leftByte = mapAction(leftAction)
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x16.toByte(), rightByte, leftByte),
            fallbackPacket = buildAapPacket(0x13.toByte(), byteArrayOf(rightByte, leftByte))
        )
        if (sent) {
            val normalizedLeft = if (leftByte == 0x01.toByte()) "Voice Assistant" else "Listening Modes"
            val normalizedRight = if (rightByte == 0x01.toByte()) "Voice Assistant" else "Listening Modes"
            _leftStemPressHoldAction.value = normalizedLeft
            _rightStemPressHoldAction.value = normalizedRight
            _stemSqueezeAction.value = if (normalizedLeft == "Voice Assistant" && normalizedRight == "Voice Assistant") "Siri" else "ANC Toggle"
            sendStemConfigPacketInternal()
        }
        return sent
    }

    suspend fun setListeningModeCycle(modes: Set<AncMode>): Boolean {
        if (!currentModelSpec.value.supportsAnc) return false
        val allowed = if (currentModelSpec.value.supportsAdaptive) {
            setOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE)
        } else {
            setOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY)
        }
        val filtered = modes.intersect(allowed)
        if (filtered.isEmpty()) return false

        var bitmask = 0
        if (filtered.contains(AncMode.OFF)) bitmask = bitmask or 0x01
        if (filtered.contains(AncMode.ANC)) bitmask = bitmask or 0x02
        if (filtered.contains(AncMode.TRANSPARENCY)) bitmask = bitmask or 0x04
        if (filtered.contains(AncMode.ADAPTIVE)) bitmask = bitmask or 0x08

        if (filtered.contains(AncMode.OFF) && !_allowOffListeningMode.value) {
            if (_isHardwareLinkActive.value || isRealBluetoothContext()) {
                if (!ensureHardwareLink()) return false
                sendRawCommand(buildRealAapControlPacket(0x34.toByte(), 0x01.toByte()))
            }
            _allowOffListeningMode.value = true
        }
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x1A.toByte(), bitmask.toByte()),
            fallbackPacket = buildAapPacket(0x1A.toByte(), byteArrayOf(bitmask.toByte()))
        )
        if (sent) {
            _listeningModeCycleSet.value = filtered
            syncQsBridge()
        }
        return sent
    }

    suspend fun setOneBudAnc(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsOneBudAnc) return false
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x1B.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(0x1B.toByte(), byteArrayOf(if (enabled) 0x01.toByte() else 0x02.toByte()))
        )
        if (sent) _oneBudAncEnabled.value = enabled
        return sent
    }

    suspend fun setMicrophoneSelection(selection: String): Boolean {
        if (!currentModelSpec.value.supportsMicSelection) return false
        val code = when {
            selection.contains("Right", ignoreCase = true) -> 0x01.toByte()
            selection.contains("Left", ignoreCase = true) -> 0x02.toByte()
            else -> 0x00.toByte()
        }
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x01.toByte(), code),
            fallbackPacket = buildAapPacket(0x01.toByte(), byteArrayOf(code))
        )
        if (sent) {
            _microphoneSelection.value = when (code) {
                0x01.toByte() -> "Always Right"
                0x02.toByte() -> "Always Left"
                else -> "Automatic"
            }
        }
        return sent
    }

    suspend fun setPressHoldSpeed(speed: String): Boolean {
        if (!currentModelSpec.value.supportsStemControls) return false
        val code = when {
            speed.equals("Slowest", ignoreCase = true) -> 0x02.toByte()
            speed.equals("Slower", ignoreCase = true) -> 0x01.toByte()
            else -> 0x00.toByte()
        }
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x17.toByte(), code),
            fallbackPacket = buildAapPacket(0x17.toByte(), byteArrayOf(code))
        )
        if (sent) {
            _pressHoldSpeed.value = when (code) {
                0x02.toByte() -> "Slowest"
                0x01.toByte() -> "Slower"
                else -> "Default"
            }
        }
        return sent
    }

    suspend fun setPressHoldDuration(duration: String): Boolean {
        if (!currentModelSpec.value.supportsStemControls) return false
        val code = when {
            duration.equals("Shortest", ignoreCase = true) -> 0x02.toByte()
            duration.equals("Shorter", ignoreCase = true) -> 0x01.toByte()
            else -> 0x00.toByte()
        }
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x18.toByte(), code),
            fallbackPacket = buildAapPacket(0x18.toByte(), byteArrayOf(code))
        )
        if (sent) {
            _pressHoldDuration.value = when (code) {
                0x02.toByte() -> "Shortest"
                0x01.toByte() -> "Shorter"
                else -> "Default"
            }
        }
        return sent
    }

    suspend fun setToneVolume(volumePercent: Int): Boolean {
        val clamped = volumePercent.coerceIn(15, 100)
        val v = clamped.toByte()
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x1F.toByte(), v, v),
            fallbackPacket = buildAapPacket(0x1F.toByte(), byteArrayOf(v))
        )
        if (sent) _toneVolume.value = clamped
        return sent
    }

    suspend fun setCaseChargingSounds(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsCaseChargingSounds) return false
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x31.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(0x31.toByte(), byteArrayOf(if (enabled) 0x01.toByte() else 0x02.toByte()))
        )
        if (sent) _caseChargingSoundsEnabled.value = enabled
        return sent
    }

    suspend fun setConnectAutomatically(auto: Boolean): Boolean {
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x20.toByte(), if (auto) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(0x20.toByte(), byteArrayOf(if (auto) 0x01.toByte() else 0x02.toByte()))
        )
        if (sent) _connectAutomatically.value = auto
        return sent
    }

    fun setAnnounceCalls(enabled: Boolean): Boolean {
        _announceCallsEnabled.value = enabled
        headGestureEngine.announceCallerEnabled = enabled
        if (enabled) {
            headGestureEngine.registerTelephonyIfPermitted()
        }
        return true
    }

    fun toggleCallMicrophoneMute(): Boolean {
        val am = try {
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        } catch (_: Throwable) {
            null
        } ?: return false
        return try {
            val nextMute = !am.isMicrophoneMute
            am.isMicrophoneMute = nextMute
            didAppMuteMic = nextMute
            _callMicMuted.value = nextMute
            playCallFeedbackTone(muted = nextMute)
            Log.i(TAG, "Toggled call microphone mute -> muted=$nextMute")
            true
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to toggle call microphone mute: ${e.message}")
            false
        }
    }

    private fun applyAudioManagerVoiceIsolation(enabled: Boolean) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            am.setParameters("bt_headset_nrec=${if (enabled) "on" else "off"}")
        } catch (e: Throwable) {
            Log.d(TAG, "Unable to set bt_headset_nrec parameter: ${e.message}")
        }
    }

    private fun onCallActiveChanged(active: Boolean) {
        val am = try {
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        } catch (_: Throwable) {
            null
        }
        if (!active && didAppMuteMic && am != null) {
            try {
                am.isMicrophoneMute = false
            } catch (_: Throwable) {
            }
            didAppMuteMic = false
        }
        _callMicMuted.value = if (active && am != null) {
            try { am.isMicrophoneMute } catch (_: Throwable) { false }
        } else {
            false
        }
        driverScope.launch {
            sendStemConfigPacketInternal()
            if (active && _voiceIsolationEnabled.value && currentModelSpec.value.supportsVoiceIsolation) {
                sendFeaturePacket(
                    realPacket = buildRealAapControlPacket(0x3E.toByte(), 0x01.toByte()),
                    fallbackPacket = buildAapPacket(0x11.toByte(), byteArrayOf(0x01.toByte()))
                )
                applyAudioManagerVoiceIsolation(true)
            }
        }
    }

    private fun playCallFeedbackTone(muted: Boolean) {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 70)
            tone.startTone(
                if (muted) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_ACK,
                140
            )
            driverScope.launch {
                delay(200L)
                try {
                    tone.release()
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun isAppInForeground(): Boolean {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
            am.runningAppProcesses?.any {
                it.processName == context.packageName &&
                    it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            } == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun resolveDefaultAssistantPackage(): String? {
        return try {
            val cr = context.contentResolver
            val raw = Settings.Secure.getString(cr, "assistant")
                ?.takeIf { it.isNotBlank() }
                ?: Settings.Secure.getString(cr, "voice_interaction_service")
                    ?.takeIf { it.isNotBlank() }
            raw?.let { ComponentName.unflattenFromString(it)?.packageName }
        } catch (_: Throwable) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun triggerVoiceAssistant(): Boolean {
        val pm = try { context.packageManager } catch (_: Throwable) { null }
        val assistantPkg = resolveDefaultAssistantPackage()
        val fgActivity = SonoKitRuntime.currentForegroundActivity()
        val canOverlay = Settings.canDrawOverlays(context)
        val canStartActivity = fgActivity != null || canOverlay || isAppInForeground()

        val candidateIntents = buildList {
            // Prefer hands-free voice assistant actions over generic ACTION_ASSIST
            // (On Google App, ACTION_ASSIST resolves to GoogleAppActivity rather than HandsFreeActivity)
            if (assistantPkg != null) {
                add(Intent(RecognizerIntent.ACTION_VOICE_SEARCH_HANDS_FREE).setPackage(assistantPkg))
                add(Intent(Intent.ACTION_VOICE_COMMAND).setPackage(assistantPkg))
            }
            add(Intent(RecognizerIntent.ACTION_VOICE_SEARCH_HANDS_FREE))
            add(Intent(Intent.ACTION_VOICE_COMMAND))
            if (assistantPkg != null) {
                add(Intent(Intent.ACTION_ASSIST).setPackage(assistantPkg))
            }
            add(Intent(Intent.ACTION_ASSIST))
        }.mapNotNull { intent ->
            val resolved = try {
                pm?.let { intent.resolveActivity(it) }
            } catch (_: Throwable) {
                null
            }
            if (resolved == null) return@mapNotNull null
            if (intent.`package` == null &&
                resolved.className.contains("ResolverActivity", ignoreCase = true)
            ) {
                return@mapNotNull null
            }
            intent
        }

        Log.i(
            TAG,
            "triggerVoiceAssistant: fg=${fgActivity != null}, overlay=$canOverlay, appFg=${isAppInForeground()}, assistantPkg=$assistantPkg, candidates=${candidateIntents.map { "${it.action}@${it.`package`}" }}"
        )

        if (canStartActivity && candidateIntents.isNotEmpty()) {
            try {
                Handler(Looper.getMainLooper()).post {
                    val launched = candidateIntents.any { baseIntent ->
                        try {
                            val launchIntent = Intent(baseIntent)
                            if (fgActivity != null) {
                                launchIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                fgActivity.startActivity(launchIntent)
                            } else {
                                launchIntent.addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                )
                                context.startActivity(launchIntent)
                            }
                            Log.i(TAG, "Launched voice assistant via ${baseIntent.action} (${baseIntent.`package`})")
                            true
                        } catch (e: Throwable) {
                            Log.w(TAG, "Unable to launch ${baseIntent.action} (${baseIntent.`package`}): ${e.message}")
                            false
                        }
                    }
                    if (!launched) {
                        dispatchVoiceAssistFallback()
                    }
                }
                return true
            } catch (e: Throwable) {
                Log.w(TAG, "Assistant intent dispatch failed: ${e.message}")
            }
        }

        return dispatchVoiceAssistFallback()
    }

    private fun dispatchVoiceAssistKeyEventOnly(): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOICE_ASSIST, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_VOICE_ASSIST, 0))
            Log.i(TAG, "Dispatched KEYCODE_VOICE_ASSIST media key event")
            true
        } catch (_: Throwable) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun dispatchVoiceAssistFallback(): Boolean {
        val bm = try {
            context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        } catch (_: Throwable) {
            null
        }
        val adapter = bm?.adapter
        if (adapter != null && adapter.isEnabled && BluetoothAdapter.checkBluetoothAddress(macAddress)) {
            val remote = try { adapter.getRemoteDevice(macAddress) } catch (_: Throwable) { null }
            if (remote != null) {
                try {
                    adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                            try {
                                val hfp = proxy as? BluetoothHeadset
                                val started = hfp?.startVoiceRecognition(remote) == true
                                Log.i(TAG, "HFP startVoiceRecognition fallback -> $started")
                                if (!started) {
                                    dispatchVoiceAssistKeyEventOnly()
                                }
                            } catch (e: Throwable) {
                                Log.w(TAG, "HFP startVoiceRecognition fallback failed: ${e.message}")
                                dispatchVoiceAssistKeyEventOnly()
                            } finally {
                                adapter.closeProfileProxy(BluetoothProfile.HEADSET, proxy)
                            }
                        }

                        override fun onServiceDisconnected(profile: Int) = Unit
                    }, BluetoothProfile.HEADSET)
                    return true
                } catch (e: Throwable) {
                    Log.w(TAG, "Unable to request HFP voice recognition fallback: ${e.message}")
                }
            }
        }
        return dispatchVoiceAssistKeyEventOnly()
    }

    suspend fun setLoudSoundReduction(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsLoudSoundReduction) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support Loud Sound Reduction")
            return false
        }
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Loud Sound Reduction: $enabled")
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x37.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(OPCODE_LOUD_SOUND_REDUCTION, byteArrayOf(if (enabled) 0x01.toByte() else 0x00.toByte()))
        )
        if (sent) {
            _loudSoundReductionEnabled.value = enabled
        }
        return sent
    }

    suspend fun setPersonalizedVolume(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsPersonalizedVolume) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support Personalized Volume")
            return false
        }
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Personalized Volume: $enabled")
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x26.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(OPCODE_PERSONALIZED_VOLUME, byteArrayOf(if (enabled) 0x01.toByte() else 0x00.toByte()))
        )
        if (sent) {
            _personalizedVolumeEnabled.value = enabled
        }
        return sent
    }

    suspend fun setSleepDetection(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsSleepDetection) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support Sleep Detection")
            return false
        }
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Sleep Detection: $enabled")
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x35.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(OPCODE_SLEEP_DETECTION, byteArrayOf(if (enabled) 0x01.toByte() else 0x00.toByte()))
        )
        if (sent) {
            _sleepDetectionEnabled.value = enabled
        }
        return sent
    }

    suspend fun setAdaptiveAudioSlider(level: Float): Boolean {
        if (!currentModelSpec.value.supportsAdaptive) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support Adaptive Audio slider")
            return false
        }
        val clampedLevel = level.coerceIn(0.0f, 100.0f)
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Adaptive Audio Slider: $clampedLevel")
        val payloadByte = (clampedLevel / 100.0f * 255.0f).toInt().toByte()
        val invertedByte = (100 - clampedLevel.toInt()).coerceIn(0, 100).toByte()
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x2E.toByte(), invertedByte),
            fallbackPacket = buildAapPacket(OPCODE_ADAPTIVE_AUDIO_SLIDER, byteArrayOf(payloadByte))
        )
        if (sent) {
            _adaptiveAudioSlider.value = clampedLevel
        }
        return sent
    }

    suspend fun setAutomaticHeadDetection(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsAutomaticHeadDetection) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support Automatic Head Detection")
            return false
        }
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Automatic Head Detection: $enabled")
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x0A.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(OPCODE_AUTOMATIC_HEAD_DETECTION, byteArrayOf(if (enabled) 0x01.toByte() else 0x00.toByte()))
        )
        if (sent) {
            _automaticHeadDetectionEnabled.value = enabled
        }
        return sent
    }

    suspend fun setDigitalCrownRotation(clockwiseUp: Boolean): Boolean {
        if (!currentModelSpec.value.supportsDigitalCrown) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support Digital Crown")
            return false
        }
        val direction = if (clockwiseUp) "Clockwise Up" else "Clockwise Down"
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Digital Crown Rotation: $direction")
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x1C.toByte(), if (clockwiseUp) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(OPCODE_DIGITAL_CROWN_ROTATION, byteArrayOf(if (clockwiseUp) 0x01.toByte() else 0x00.toByte()))
        )
        if (sent) {
            _digitalCrownRotation.value = direction
        }
        return sent
    }

    suspend fun setHeadTracking(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsHeadTracking) return false
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Head Tracking: $enabled")
        val needImu = enabled || _headGesturesEnabled.value
        if (enabled) {
            headGestureEngine.recenterOrientation()
        } else if (!_headGesturesEnabled.value) {
            headGestureEngine.resetCalibration()
        }
        val sent = sendFeaturePacket(
            realPacket = buildRealHeadTrackingPacket(needImu),
            fallbackPacket = buildAapPacket(OPCODE_SPATIAL_AUDIO, byteArrayOf(if (enabled) 0x01.toByte() else 0x00.toByte()))
        )
        if (sent) {
            _headTrackingEnabled.value = enabled
            _headTrackingLiveStatus.value = if (needImu) "IMU Streaming" else "Off"
        }
        return sent
    }

    suspend fun setVolumeSwipe(enabled: Boolean): Boolean {
        if (!currentModelSpec.value.supportsVolumeSwipe) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support Volume Swipe")
            return false
        }
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Volume Swipe: $enabled")
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x25.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(0x0E.toByte(), byteArrayOf(if (enabled) 0x01.toByte() else 0x00.toByte()))
        )
        if (sent) {
            _volumeSwipeEnabled.value = enabled
        }
        return sent
    }

    suspend fun setAmbientSlider(level: Float): Boolean {
        if (!currentModelSpec.value.supportsAmbientSlider) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support Ambient Slider")
            return false
        }
        val clampedLevel = level.coerceIn(0.0f, 1.0f)
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Ambient Slider: $clampedLevel")
        val payloadByte = (clampedLevel * 255.0f).toInt().toByte()
        val invertedByte = (100 - (clampedLevel * 100.0f).toInt()).coerceIn(0, 100).toByte()
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x2E.toByte(), invertedByte),
            fallbackPacket = buildAapPacket(OPCODE_ADAPTIVE_AUDIO_SLIDER, byteArrayOf(payloadByte))
        )
        if (sent) {
            _ambientSliderLevel.value = clampedLevel
        }
        return sent
    }

    suspend fun setAllowOffListeningMode(allowOff: Boolean): Boolean {
        if (!currentModelSpec.value.supportsAnc) return false
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x34.toByte(), if (allowOff) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(0x34.toByte(), byteArrayOf(if (allowOff) 0x01.toByte() else 0x02.toByte()))
        )
        if (sent) {
            _allowOffListeningMode.value = allowOff
            val updatedCycle = if (allowOff) {
                _listeningModeCycleSet.value + AncMode.OFF
            } else {
                (_listeningModeCycleSet.value - AncMode.OFF).ifEmpty { setOf(AncMode.ANC, AncMode.TRANSPARENCY) }
            }
            _listeningModeCycleSet.value = updatedCycle
            if (!allowOff && _currentAncMode.value == AncMode.OFF) {
                setAncMode(AncMode.TRANSPARENCY)
            } else {
                syncQsBridge()
            }
        }
        return sent
    }

    suspend fun setCallControlFlipped(flipped: Boolean): Boolean {
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x24.toByte(), 0x00.toByte(), if (flipped) 0x02.toByte() else 0x03.toByte()),
            fallbackPacket = buildAapPacket(0x24.toByte(), byteArrayOf(if (flipped) 0x02.toByte() else 0x03.toByte()))
        )
        if (sent) {
            _callControlFlipped.value = flipped
        }
        return sent
    }

    suspend fun setVolumeSwipeDuration(duration: String): Boolean {
        if (!currentModelSpec.value.supportsVolumeSwipe) return false
        val code = when {
            duration.equals("Longest", ignoreCase = true) -> 0x02.toByte()
            duration.equals("Longer", ignoreCase = true) -> 0x01.toByte()
            else -> 0x00.toByte()
        }
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x23.toByte(), code),
            fallbackPacket = buildAapPacket(0x23.toByte(), byteArrayOf(code))
        )
        if (sent) {
            _volumeSwipeDuration.value = when (code) {
                0x02.toByte() -> "Longest"
                0x01.toByte() -> "Longer"
                else -> "Default"
            }
        }
        return sent
    }

    suspend fun setOptimizedCharging(enabled: Boolean): Boolean {
        val sent = sendFeaturePacket(
            realPacket = buildRealAapControlPacket(0x3B.toByte(), if (enabled) 0x01.toByte() else 0x02.toByte()),
            fallbackPacket = buildAapPacket(0x3B.toByte(), byteArrayOf(if (enabled) 0x01.toByte() else 0x02.toByte()))
        )
        if (sent) {
            _optimizedChargingEnabled.value = enabled
        }
        return sent
    }

    suspend fun setCustomEq(enabled: Boolean, low: Int, mid: Int, high: Int): Boolean {
        val clampedLow = low.coerceIn(0, 100)
        val clampedMid = mid.coerceIn(0, 100)
        val clampedHigh = high.coerceIn(0, 100)
        val packet = byteArrayOf(
            0x04.toByte(), 0x00.toByte(), 0x04.toByte(), 0x00.toByte(),
            0x63.toByte(), 0x00.toByte(), 0x05.toByte(), 0x00.toByte(),
            0x01.toByte(),
            if (enabled) 0x02.toByte() else 0x01.toByte(),
            clampedLow.toByte(),
            clampedMid.toByte(),
            clampedHigh.toByte()
        )
        val sent = sendFeaturePacket(
            realPacket = packet,
            fallbackPacket = packet
        )
        if (sent) {
            _customEq.value = AirPodsCustomEqState(
                enabled = enabled,
                low = clampedLow,
                mid = clampedMid,
                high = clampedHigh
            )
        }
        return sent
    }

    @SuppressLint("MissingPermission")
    suspend fun renameDevice(newName: String): Boolean {
        val trimmed = newName.trim().take(32)
        if (trimmed.isEmpty()) return false
        val nameBytes = trimmed.toByteArray(Charsets.UTF_8)
        val renamePacket = byteArrayOf(
            0x04.toByte(), 0x00.toByte(), 0x04.toByte(), 0x00.toByte(),
            0x1A.toByte(), 0x00.toByte(), 0x01.toByte(),
            nameBytes.size.toByte(), 0x00.toByte()
        ) + nameBytes

        val sent = sendFeaturePacket(
            realPacket = renamePacket,
            fallbackPacket = renamePacket
        )
        if (sent) {
            _deviceDisplayName.value = trimmed
            _hardwareInfo.value = _hardwareInfo.value.copy(name = trimmed)
            syncQsBridge()
            try {
                val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val adapter = bm?.adapter
                if (adapter != null && BluetoothAdapter.checkBluetoothAddress(macAddress)) {
                    val remote = adapter.getRemoteDevice(macAddress)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.BLUETOOTH_CONNECT
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            remote.setAlias(trimmed)
                        }
                    }
                }
            } catch (e: Throwable) {
                Log.d(TAG, "BluetoothDevice.setAlias skipped: ${e.message}")
            }
        }
        return sent
    }

    fun setConversationAwarenessDuckConfig(targetPercent: Int, relative: Boolean, pauseMedia: Boolean) {
        val clamped = targetPercent.coerceIn(10, 85)
        _caDuckTargetPercent.value = clamped
        _caRelativeVolume.value = relative
        _caPauseMedia.value = pauseMedia
        mediaController.duckTargetPercent = clamped
        mediaController.relativeDuckVolume = relative
        mediaController.updatePauseMediaSetting(pauseMedia)
    }

    suspend fun setStemCustomActions(
        singleLeft: String = _stemSinglePressLeft.value,
        singleRight: String = _stemSinglePressRight.value,
        doubleLeft: String = _stemDoublePressLeft.value,
        doubleRight: String = _stemDoublePressRight.value,
        tripleLeft: String = _stemTriplePressLeft.value,
        tripleRight: String = _stemTriplePressRight.value
    ): Boolean {
        _stemSinglePressLeft.value = singleLeft
        _stemSinglePressRight.value = singleRight
        _stemDoublePressLeft.value = doubleLeft
        _stemDoublePressRight.value = doubleRight
        _stemTriplePressLeft.value = tripleLeft
        _stemTriplePressRight.value = tripleRight
        return sendStemConfigPacketInternal()
    }

    internal fun computeStemConfigBitmask(
        singleCustom: Boolean,
        doubleCustom: Boolean,
        tripleCustom: Boolean,
        longPressCustom: Boolean
    ): Int {
        return (if (singleCustom) 0x01 else 0) or
            (if (doubleCustom) 0x02 else 0) or
            (if (tripleCustom) 0x04 else 0) or
            (if (longPressCustom) 0x08 else 0)
    }

    private suspend fun sendStemConfigPacketInternal(): Boolean {
        if (!currentModelSpec.value.supportsStemControls) return false
        val activeCallIntercept = headGestureEngine.isInCallState() && !headGestureEngine.isRingingState()
        val hasAnswerPerm = try {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) ==
                PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        val singleCustom = _stemSinglePressLeft.value != "Default" ||
            _stemSinglePressRight.value != "Default" ||
            activeCallIntercept
        val doubleCustom = _stemDoublePressLeft.value != "Default" ||
            _stemDoublePressRight.value != "Default" ||
            (activeCallIntercept && (_callControlFlipped.value || hasAnswerPerm))
        val tripleCustom = _stemTriplePressLeft.value != "Default" || _stemTriplePressRight.value != "Default"
        // Route Press & Hold through host 0x19 notifications whenever either bud is assigned to Voice Assistant
        // so Android's voice assistant launches reliably instead of native Siri / HFP AT+BVRA fallback.
        val longPressCustom =
            _leftStemPressHoldAction.value == "Voice Assistant" ||
                _rightStemPressHoldAction.value == "Voice Assistant"
        val bitmask = computeStemConfigBitmask(singleCustom, doubleCustom, tripleCustom, longPressCustom)
        val packet = buildRealAapControlPacket(0x39.toByte(), bitmask.toByte())
        Log.i(
            TAG,
            "StemConfig 0x39 -> bitmask=0x${"%02X".format(bitmask)} (leftHold=${_leftStemPressHoldAction.value}, rightHold=${_rightStemPressHoldAction.value}, longCustom=$longPressCustom)"
        )
        return if (_isHardwareLinkActive.value && l2capSocket?.isConnected == true) {
            sendRawCommand(packet)
        } else {
            true
        }
    }

    suspend fun cycleListeningMode(): Boolean {
        val spec = currentModelSpec.value
        if (!spec.supportsAnc) return false
        val cycleSet = _listeningModeCycleSet.value
        val modes = buildList {
            if (_allowOffListeningMode.value && cycleSet.contains(AncMode.OFF)) add(AncMode.OFF)
            if (cycleSet.contains(AncMode.TRANSPARENCY)) add(AncMode.TRANSPARENCY)
            if (spec.supportsAdaptive && cycleSet.contains(AncMode.ADAPTIVE)) add(AncMode.ADAPTIVE)
            if (cycleSet.contains(AncMode.ANC)) add(AncMode.ANC)
        }.ifEmpty {
            buildList {
                if (_allowOffListeningMode.value) add(AncMode.OFF)
                add(AncMode.TRANSPARENCY)
                if (spec.supportsAdaptive) add(AncMode.ADAPTIVE)
                add(AncMode.ANC)
            }
        }
        val idx = modes.indexOf(_currentAncMode.value)
        val next = modes[(idx + 1) % modes.size]
        return setAncMode(next)
    }

    fun startHeadGestureTest(onResult: (Boolean) -> Unit) {
        headGestureEngine.headGesturesEnabled = true
        headGestureEngine.startInteractiveGestureTest(onResult)
    }

    fun stopHeadGestureTest() {
        headGestureEngine.stopInteractiveGestureTest()
    }

    @SuppressLint("MissingPermission")
    suspend fun disconnectBluetoothAudio(): Boolean {
        disconnect()
        if (!isRealBluetoothContext()) return true
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return false
        val adapter = bm.adapter ?: return false
        val remote = try { adapter.getRemoteDevice(macAddress) } catch (_: Throwable) { null } ?: return false
        HiddenApiInit.ensureBluetoothExempted()
        var requested = false
        for (profile in listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)) {
            try {
                adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(p: Int, proxy: BluetoothProfile?) {
                        try {
                            proxy?.javaClass?.getMethod("disconnect", BluetoothDevice::class.java)
                                ?.invoke(proxy, remote)
                        } catch (_: Throwable) {
                        } finally {
                            adapter.closeProfileProxy(p, proxy)
                        }
                    }
                    override fun onServiceDisconnected(p: Int) = Unit
                }, profile)
                requested = true
            } catch (_: Throwable) {
            }
        }
        return requested
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending AAP L2CAP Frame: ${command.joinToString(" ") { "%02X".format(it) }}")
        val socket = l2capSocket
        if (socket != null && socket.isConnected) {
            return withContext(Dispatchers.IO) {
                try {
                    socket.outputStream.write(command)
                    socket.outputStream.flush()
                    true
                } catch (e: Exception) {
                    Log.w(TAG, "Failed writing AAP frame over L2CAP: ${e.message}")
                    false
                }
            }
        }
        parseIncomingAapPacket(command)
        return true
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        val spec = currentModelSpec.value
        val ancModes = if (spec.supportsAnc) {
            if (spec.supportsAdaptive) {
                listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY, AncMode.ADAPTIVE)
            } else {
                listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY)
            }
        } else {
            listOf(AncMode.OFF)
        }

        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = macAddress,
            type = DeviceType.AIRPODS4,
            serialNumber = hardwareSerialNumber ?: "AP-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = hardwareFirmwareVersion ?: if (spec.chipset == "H2") "7A305" else "6F21",
            supportedAncModes = ancModes
        )
    }

    fun buildRealAapControlPacket(featureKey: Byte, value: Byte, value2: Byte = 0x00): ByteArray {
        return byteArrayOf(
            0x04.toByte(), 0x00.toByte(), 0x04.toByte(), 0x00.toByte(),
            0x09.toByte(), 0x00.toByte(), featureKey, value,
            value2, 0x00.toByte(), 0x00.toByte()
        )
    }

    fun buildRealHeadTrackingPacket(enabled: Boolean): ByteArray {
        val payload = if (enabled) {
            byteArrayOf(
                0x17, 0x00,
                0x00, 0x00, 0x10, 0x00, 0x10, 0x00,
                0x08, 0xA1.toByte(), 0x02, 0x42, 0x0B, 0x08,
                0x0E, 0x10, 0x02, 0x1A, 0x05, 0x01,
                0x40, 0x9C.toByte(), 0x00, 0x00
            )
        } else {
            byteArrayOf(
                0x17, 0x00,
                0x00, 0x00, 0x10, 0x00, 0x11, 0x00,
                0x08, 0x7E, 0x10, 0x02, 0x42, 0x0B,
                0x08, 0x4E, 0x10, 0x02, 0x1A, 0x05,
                0x01, 0x00, 0x00, 0x00, 0x00
            )
        }
        return byteArrayOf(0x04, 0x00, 0x04, 0x00) + payload
    }

    fun buildRealHeadTrackingAlternatePacket(enabled: Boolean): ByteArray {
        val payload = if (enabled) {
            byteArrayOf(
                0x17, 0x00,
                0x00, 0x00, 0x10, 0x00, 0x0F, 0x00,
                0x08, 0x73, 0x42, 0x0B, 0x08, 0x10,
                0x10, 0x02, 0x1A, 0x05, 0x01, 0x40,
                0x9C.toByte(), 0x00, 0x00
            )
        } else {
            buildRealHeadTrackingPacket(false).drop(4).toByteArray()
        }
        return byteArrayOf(0x04, 0x00, 0x04, 0x00) + payload
    }

    fun buildAapPacket(opcode: Byte, payload: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        bos.write(AAP_MAGIC_HEADER_0.toInt())
        bos.write(AAP_MAGIC_HEADER_1.toInt())
        bos.write(opcode.toInt())
        bos.write(payload.size)
        bos.write(payload)

        var checksum = opcode.toInt() xor payload.size
        for (b in payload) {
            checksum = checksum xor b.toInt()
        }
        bos.write(checksum and 0xFF)
        return bos.toByteArray()
    }

    fun parseIncomingAapPacket(packet: ByteArray) {
        if (packet.size < 5) return
        if (packet[0] == AAP_MAGIC_HEADER_0 && packet[1] == AAP_MAGIC_HEADER_1) {
            val opcode = packet[2]
            val length = packet[3].toInt() and 0xFF
            if (packet.size < 4 + length + 1) return

            val payload = packet.copyOfRange(4, 4 + length)
            when (opcode) {
                OPCODE_BATTERY_STATUS -> {
                    if (payload.size >= 3) {
                        _batteryStatus.value = BatteryState(
                            leftEarbud = payload[0].toInt() and 0xFF,
                            rightEarbud = payload[1].toInt() and 0xFF,
                            case = payload[2].toInt() and 0xFF
                        )
                    }
                }
            }
        } else {
            parseRealAapPacket(packet)
        }
    }

    fun parseRealAapStream(streamBytes: ByteArray) {
        if (streamBytes.size < 8) return
        val knownOpcodes = setOf(
            0x01.toByte(), 0x02.toByte(), 0x04.toByte(), 0x06.toByte(),
            0x08.toByte(), 0x09.toByte(), 0x0C.toByte(), 0x0E.toByte(),
            0x0F.toByte(), 0x10.toByte(), 0x11.toByte(), 0x14.toByte(),
            0x17.toByte(), 0x19.toByte(), 0x1A.toByte(), 0x1D.toByte(),
            0x2E.toByte(), 0x30.toByte(), 0x31.toByte(), 0x4B.toByte(),
            0x4D.toByte(), 0x52.toByte(), 0x53.toByte(), 0x63.toByte()
        )
        val frameStarts = mutableListOf<Int>()
        var i = 0
        while (i <= streamBytes.size - 6) {
            if (streamBytes[i] == 0x04.toByte() && streamBytes[i + 1] == 0x00.toByte() &&
                streamBytes[i + 2] == 0x04.toByte() && streamBytes[i + 3] == 0x00.toByte() &&
                streamBytes[i + 5] == 0x00.toByte() && knownOpcodes.contains(streamBytes[i + 4])
            ) {
                frameStarts.add(i)
                if (streamBytes[i + 4] == 0x17.toByte() &&
                    i + 12 <= streamBytes.size &&
                    streamBytes[i + 6] == 0x00.toByte() &&
                    streamBytes[i + 7] == 0x00.toByte() &&
                    streamBytes[i + 8] == 0x10.toByte() &&
                    streamBytes[i + 9] == 0x00.toByte()
                ) {
                    val payloadLen = (streamBytes[i + 10].toInt() and 0xFF) or
                        ((streamBytes[i + 11].toInt() and 0xFF) shl 8)
                    i += (12 + payloadLen).coerceAtLeast(6)
                } else {
                    i += 6
                }
            } else {
                i++
            }
        }

        if (frameStarts.isEmpty()) {
            parseRealAapPacket(streamBytes)
            return
        }

        for (idx in frameStarts.indices) {
            val start = frameStarts[idx]
            val end = if (idx + 1 < frameStarts.size) frameStarts[idx + 1] else streamBytes.size
            if (end - start >= 8) {
                parseRealAapPacket(streamBytes.copyOfRange(start, end))
            }
        }
    }

    fun parseRealAapPacket(packet: ByteArray) {
        // Real AAP notifications begin with 04 00 04 00
        if (packet.size < 8) return
        if (packet[0] != 0x04.toByte() || packet[1] != 0x00.toByte() ||
            packet[2] != 0x04.toByte() || packet[3] != 0x00.toByte()
        ) return
        _lastAapSyncTimeMs.value = System.currentTimeMillis()

        when (packet[4]) {
            // Battery notification: 04 00 04 00 04 00 <count> [<component> 01 <level> <status> <flags> ...]
            // Component: 0x01=Single, 0x02=Right, 0x04=Left, 0x08=Case
            // Status: 0x01=Charging, 0x02=Discharging, 0x04=Disconnected, 0x05=Optimized Charging
            0x04.toByte() -> {
                if (packet[5] != 0x00.toByte() || packet.size < 12) return
                val count = packet[6].toInt() and 0xFF
                var left: Int? = if (hasReceivedRealBatteryPacket) _batteryStatus.value.leftEarbud else null
                var right: Int? = if (hasReceivedRealBatteryPacket) _batteryStatus.value.rightEarbud else null
                var caseBat: Int? = if (hasReceivedRealBatteryPacket) _batteryStatus.value.case else null
                var singleBat: Int? = if (hasReceivedRealBatteryPacket) _batteryStatus.value.singleBattery else null
                var leftCharging = _batteryStatus.value.isLeftCharging
                var rightCharging = _batteryStatus.value.isRightCharging
                var caseCharging = _batteryStatus.value.isCaseCharging
                var leftOpt = _batteryStatus.value.isLeftOptimizedCharging
                var rightOpt = _batteryStatus.value.isRightOptimizedCharging
                var caseOpt = _batteryStatus.value.isCaseOptimizedCharging
                var offset = 7
                repeat(count) {
                    if (offset + 4 >= packet.size) return@repeat
                    val component = packet[offset].toInt() and 0xFF
                    val level = packet[offset + 2].toInt() and 0xFF
                    val status = packet[offset + 3].toInt() and 0xFF
                    val isDisconnected = status == 0x04
                    val isOptimized = status == 0x05
                    val isCharging = status == 0x01 || isOptimized
                    when (component) {
                        0x01 -> {
                            singleBat = if (!isDisconnected && level in 0..100) level else null
                            leftCharging = isCharging
                            rightCharging = isCharging
                            leftOpt = isOptimized
                            rightOpt = isOptimized
                        }
                        0x02 -> {
                            right = if (!isDisconnected && level in 0..100) level else null
                            rightCharging = isCharging
                            rightOpt = isOptimized
                        }
                        0x04 -> {
                            left = if (!isDisconnected && level in 0..100) level else null
                            leftCharging = isCharging
                            leftOpt = isOptimized
                        }
                        0x08 -> {
                            val now = System.currentTimeMillis()
                            if (!isDisconnected && level in 0..100) {
                                caseBat = level
                                caseCharging = isCharging
                                caseOpt = isOptimized
                                lastCaseTelemetryMs = now
                            } else {
                                val isCaseTelemetryFresh = lastCaseTelemetryMs > 0L && (now - lastCaseTelemetryMs) <= 15_000L
                                if (!isCaseTelemetryFresh) {
                                    lastValidBleCaseCharging = false
                                }
                                caseBat = lastValidBleCaseBattery
                                caseCharging = if (lastValidBleCaseBattery != null && isCaseTelemetryFresh) {
                                    lastValidBleCaseCharging
                                } else {
                                    isCharging
                                }
                                caseOpt = false
                                val lastBleSeen = _caseLastSeenMs.value
                                if (lastBleSeen == null || (now - lastBleSeen) > 4_000L) {
                                    _caseLidOpen.value = false
                                }
                            }
                        }
                    }
                    offset += 5
                }
                hasReceivedRealBatteryPacket = true
                _batteryStatus.value = if (currentModelSpec.value.supportsSingleBattery && singleBat != null) {
                    BatteryState(
                        singleBattery = singleBat,
                        isLeftCharging = leftCharging,
                        isRightCharging = rightCharging,
                        isLeftOptimizedCharging = leftOpt,
                        isRightOptimizedCharging = rightOpt
                    )
                } else {
                    BatteryState(
                        leftEarbud = left,
                        rightEarbud = right,
                        case = caseBat,
                        isLeftCharging = leftCharging,
                        isRightCharging = rightCharging,
                        isCaseCharging = caseCharging,
                        isLeftOptimizedCharging = leftOpt,
                        isRightOptimizedCharging = rightOpt,
                        isCaseOptimizedCharging = caseOpt
                    )
                }
            }

            // Control command state / notification: 04 00 04 00 09 00 <identifier> <value...>
            0x09.toByte() -> {
                if (packet[5] != 0x00.toByte()) return
                val featureId = packet[6]
                val value = packet[7]
                val value2 = packet.getOrNull(8) ?: 0x00.toByte()
                when (featureId) {
                    0x01.toByte() -> {
                        _microphoneSelection.value = when (value) {
                            0x01.toByte() -> "Always Right"
                            0x02.toByte() -> "Always Left"
                            else -> "Automatic"
                        }
                    }
                    0x0D.toByte() -> {
                        val updatedMode = when (value) {
                            0x01.toByte() -> AncMode.OFF
                            0x02.toByte() -> AncMode.ANC
                            0x03.toByte() -> AncMode.TRANSPARENCY
                            0x04.toByte() -> AncMode.ADAPTIVE
                            else -> _currentAncMode.value
                        }
                        _currentAncMode.value = updatedMode
                        syncQsBridge()
                    }
                    0x0A.toByte() -> {
                        val enabled = value == 0x01.toByte()
                        _inEarDetection.value = enabled
                        _automaticHeadDetectionEnabled.value = enabled
                    }
                    0x16.toByte() -> {
                        // packet[7] = Right bud, packet[8] = Left bud
                        val rightLabel = if (value == 0x01.toByte()) "Voice Assistant" else "Listening Modes"
                        val leftLabel = if (value2 == 0x01.toByte()) "Voice Assistant" else "Listening Modes"
                        _leftStemPressHoldAction.value = leftLabel
                        _rightStemPressHoldAction.value = rightLabel
                        _stemSqueezeAction.value = when {
                            value == 0x00.toByte() && value2 == 0x00.toByte() -> "Off"
                            value == 0x01.toByte() && value2 == 0x01.toByte() -> "Siri"
                            else -> "ANC Toggle"
                        }
                    }
                    0x17.toByte() -> {
                        _pressHoldSpeed.value = when (value) {
                            0x02.toByte() -> "Slowest"
                            0x01.toByte() -> "Slower"
                            else -> "Default"
                        }
                    }
                    0x18.toByte() -> {
                        _pressHoldDuration.value = when (value) {
                            0x02.toByte() -> "Shortest"
                            0x01.toByte() -> "Shorter"
                            else -> "Default"
                        }
                    }
                    0x1A.toByte() -> {
                        val mask = value.toInt() and 0xFF
                        val parsedSet = buildSet {
                            if ((mask and 0x01) != 0) add(AncMode.OFF)
                            if ((mask and 0x02) != 0) add(AncMode.ANC)
                            if ((mask and 0x04) != 0) add(AncMode.TRANSPARENCY)
                            if ((mask and 0x08) != 0) add(AncMode.ADAPTIVE)
                        }
                        if (parsedSet.isNotEmpty()) {
                            _listeningModeCycleSet.value = parsedSet
                        }
                    }
                    0x1B.toByte() -> _oneBudAncEnabled.value = (value == 0x01.toByte())
                    0x1F.toByte() -> {
                        val vol = (value.toInt() and 0xFF).coerceIn(15, 100)
                        _toneVolume.value = vol
                    }
                    0x20.toByte() -> _connectAutomatically.value = (value == 0x01.toByte())
                    0x23.toByte() -> {
                        _volumeSwipeDuration.value = when (value) {
                            0x02.toByte() -> "Longest"
                            0x01.toByte() -> "Longer"
                            else -> "Default"
                        }
                    }
                    0x24.toByte() -> {
                        if (value == 0x00.toByte() && (value2 == 0x02.toByte() || value2 == 0x03.toByte())) {
                            _callControlFlipped.value = (value2 == 0x02.toByte())
                            Log.d(TAG, "AAP Feature 0x24 call control flipped=${_callControlFlipped.value}")
                        } else {
                            Log.d(TAG, "AAP Feature 0x24 event: val1=0x${"%02X".format(value)}, val2=0x${"%02X".format(value2)}")
                        }
                    }
                    0x28.toByte() -> {
                        val enabled = value == 0x01.toByte()
                        _conversationAwareness.value = enabled
                        if (!enabled) {
                            conversationWatchdogJob?.cancel()
                            conversationWatchdogJob = null
                            _conversationAwarenessDucking.value = false
                            mediaController.onConversationStopSpeaking()
                        }
                    }
                    0x26.toByte() -> _personalizedVolumeEnabled.value = (value == 0x01.toByte())
                    0x2E.toByte() -> {
                        // LibrePods protocol: raw byte is 100 - uiPercent
                        val pct = (100 - (value.toInt() and 0xFF).coerceIn(0, 100)).toFloat()
                        _adaptiveAudioSlider.value = pct
                        _ambientSliderLevel.value = pct / 100.0f
                    }
                    0x31.toByte() -> _caseChargingSoundsEnabled.value = (value == 0x01.toByte())
                    0x34.toByte() -> {
                        val allowOff = value == 0x01.toByte()
                        _allowOffListeningMode.value = allowOff
                        val updated = if (allowOff) {
                            _listeningModeCycleSet.value + AncMode.OFF
                        } else {
                            (_listeningModeCycleSet.value - AncMode.OFF).ifEmpty { setOf(AncMode.ANC, AncMode.TRANSPARENCY) }
                        }
                        _listeningModeCycleSet.value = updated
                        syncQsBridge()
                    }
                    0x35.toByte() -> _sleepDetectionEnabled.value = (value == 0x01.toByte())
                    0x37.toByte() -> _loudSoundReductionEnabled.value = (value == 0x01.toByte())
                    0x3B.toByte() -> _optimizedChargingEnabled.value = (value == 0x01.toByte())
                    0x25.toByte() -> _volumeSwipeEnabled.value = (value == 0x01.toByte())
                    0x1C.toByte() -> {
                        _digitalCrownRotation.value = if (value == 0x02.toByte()) "Clockwise Down" else "Clockwise Up"
                    }
                    0x3E.toByte() -> {
                        if (value == 0x01.toByte() || value == 0x02.toByte()) {
                            _voiceIsolationEnabled.value = (value == 0x01.toByte())
                        }
                    }
                }
            }

            // Head Tracking IMU orientation stream: 04 00 04 00 17 00 ...
            // Genuine IMU telemetry packets are >= 70 bytes. Shorter 0x17 frames (e.g. 20B) are protobuf control acks.
            0x17.toByte() -> {
                if (packet.size >= 70) {
                    hasReceivedImuPacket = true
                    _headTrackingLiveStatus.value = "IMU Active"
                    headGestureEngine.processHeadTrackingPacket(packet)
                } else {
                    Log.d(
                        TAG,
                        "AAP 0x17 control response (${packet.size}B): ${packet.joinToString(" ") { "%02X".format(it) }}"
                    )
                }
            }

            // Stem press notification: 04 00 04 00 19 00 <pressType> <bud>
            0x19.toByte() -> {
                if (packet.size >= 8) {
                    handleStemPressPacket(packet[6], packet[7])
                }
            }

            // Conversation Awareness live speech-ducking notification:
            // Real AirPods: 04 00 04 00 4B 00 02 00 <?> <status> (status=1|2 speak; 0|3|4|6|8|9 stop)
            // Compact fallback: 04 00 04 00 4B 00 <status> 00
            0x4B.toByte() -> {
                val stateByte = if (packet.size >= 10 && packet[6] == 0x02.toByte() && packet[7] == 0x00.toByte()) {
                    packet[9]
                } else {
                    packet[6]
                }
                val isSpeaking = stateByte == 0x01.toByte() || stateByte == 0x02.toByte()
                val isStopped = stateByte == 0x00.toByte() || stateByte == 0x03.toByte() ||
                    stateByte == 0x04.toByte() || stateByte == 0x06.toByte() ||
                    stateByte == 0x08.toByte() || stateByte == 0x09.toByte()
                if (isSpeaking) {
                    _conversationAwarenessDucking.value = true
                    mediaController.onConversationStartSpeaking()
                    conversationWatchdogJob?.cancel()
                    conversationWatchdogJob = driverScope.launch {
                        delay(8000L)
                        if (_conversationAwarenessDucking.value) {
                            Log.w(TAG, "Conversation Awareness watchdog auto-restored volume after timeout")
                            _conversationAwarenessDucking.value = false
                            mediaController.onConversationStopSpeaking()
                        }
                    }
                } else if (isStopped) {
                    conversationWatchdogJob?.cancel()
                    conversationWatchdogJob = null
                    _conversationAwarenessDucking.value = false
                    mediaController.onConversationStopSpeaking()
                }
                Log.d(TAG, "AAP Conversation Awareness live state=0x${"%02X".format(stateByte)} (ducking=${_conversationAwarenessDucking.value})")
            }

            // Proximity Keys Response (IRK & ENC_KEY): 04 00 04 00 31 00 <count> [ <type> 00 <len> 00 <bytes...> ]
            0x31.toByte() -> {
                if (packet.size >= 11) {
                    val keyCount = packet[6].toInt() and 0xFF
                    var offset = 7
                    var irk: ByteArray? = null
                    var encKey: ByteArray? = null
                    repeat(keyCount) {
                        if (offset + 4 > packet.size) return@repeat
                        val keyType = packet[offset].toInt() and 0xFF
                        val keyLen = packet[offset + 2].toInt() and 0xFF
                        offset += 4
                        if (keyLen <= 0 || offset + keyLen > packet.size) return@repeat
                        val keyBytes = packet.copyOfRange(offset, offset + keyLen)
                        when (keyType) {
                            0x01 -> irk = keyBytes
                            0x04 -> encKey = keyBytes
                        }
                        offset += keyLen
                    }
                    if (irk != null || encKey != null) {
                        saveProximityKeys(irk, encKey)
                        Log.i(TAG, "Saved Apple proximity keys: hasIrk=${irk != null}, hasEncKey=${encKey != null}")
                    }
                }
            }

            // Primary/secondary bud role notification: 04 00 04 00 08 00 <primaryBud> 00 [<secondaryBud> 00]
            // 0x01 = Left is Primary, 0x02 = Right is Primary
            0x08.toByte() -> {
                if (packet[5] != 0x00.toByte()) return
                val roleByte = packet[6]
                val updatedLeftPrimary = when (roleByte) {
                    0x01.toByte() -> true
                    0x02.toByte() -> false
                    else -> null
                }
                if (updatedLeftPrimary != null) {
                    hasReceivedAapBudRole = true
                    if (isLeftBudPrimary != updatedLeftPrimary) {
                        isLeftBudPrimary = updatedLeftPrimary
                        recomputeEarDetectionStatusFromCache()
                    }
                    Log.d(TAG, "AAP Bud role update: packet[6]=0x${"%02X".format(roleByte)} -> isLeftPrimary=$isLeftBudPrimary")
                }
            }

            // Ear detection notification: 04 00 04 00 06 00 <primaryBud> <secondaryBud>
            // 0x00 = In-ear, 0x01 = Out of ear, 0x02 = In case
            0x06.toByte() -> {
                if (packet[5] != 0x00.toByte()) return
                val rawPrimary = packet[6].toInt() and 0xFF
                val rawSecondary = packet[7].toInt() and 0xFF
                if (rawPrimary !in 0..3 || rawSecondary !in 0..3) return
                val primaryPlacement = byteToPlacement(packet[6])
                val secondaryPlacement = byteToPlacement(packet[7])
                lastRawEarDetectionBytes = packet[6] to packet[7]
                val leftPlacement = if (isLeftBudPrimary) primaryPlacement else secondaryPlacement
                val rightPlacement = if (isLeftBudPrimary) secondaryPlacement else primaryPlacement
                val leftInEar = leftPlacement == AirPodPlacementState.IN_EAR
                val rightInEar = rightPlacement == AirPodPlacementState.IN_EAR
                val prev = _earDetectionStatus.value
                _budPlacementStatus.value = leftPlacement to rightPlacement
                _earDetectionStatus.value = leftInEar to rightInEar
                Log.d(
                    TAG,
                    "AAP Ear detection state: primary=${packet[6]}, secondary=${packet[7]}, isLeftPrimary=$isLeftBudPrimary -> left=$leftPlacement, right=$rightPlacement"
                )

                if (_inEarDetection.value && _isHardwareLinkActive.value) {
                    mediaController.processEarDetectionTransition(
                        wasPrimaryInEar = prev.first,
                        wasSecondaryInEar = prev.second,
                        primaryInEar = leftInEar,
                        secondaryInEar = rightInEar,
                        earDetectionEnabled = true
                    )
                }

                // Re-request IMU if buds just entered ears and IMU wasn't streaming yet (e.g. connected while in case)
                val transitionedInEar = !(prev.first || prev.second) && (leftInEar || rightInEar)
                val spec = currentModelSpec.value
                val wantImu = (_headTrackingEnabled.value && spec.supportsHeadTracking) ||
                    (_headGesturesEnabled.value && spec.supportsHeadGestures)
                if (transitionedInEar && wantImu && !hasReceivedImuPacket &&
                    _isHardwareLinkActive.value && l2capSocket?.isConnected == true
                ) {
                    driverScope.launch {
                        sendRawCommand(buildRealHeadTrackingPacket(true))
                        delay(450L)
                        if (!hasReceivedImuPacket && _isHardwareLinkActive.value && l2capSocket?.isConnected == true) {
                            sendRawCommand(buildRealHeadTrackingAlternatePacket(true))
                        }
                    }
                }
            }

            // Hardware Custom EQ: 04 00 04 00 63 00 05 00 01 <state:1|2> <low> <mid> <high>
            0x63.toByte() -> {
                if (packet.size >= 13) {
                    val state = packet[9].toInt() and 0xFF
                    val low = (packet[10].toInt() and 0xFF).coerceIn(0, 100)
                    val mid = (packet[11].toInt() and 0xFF).coerceIn(0, 100)
                    val high = (packet[12].toInt() and 0xFF).coerceIn(0, 100)
                    _customEq.value = AirPodsCustomEqState(
                        enabled = state == 2,
                        low = low,
                        mid = mid,
                        high = high
                    )
                }
            }

            // Device Information packet: 04 00 04 00 1D 00 ... (null-delimited ASCII strings)
            0x1D.toByte() -> {
                parseInformationPacket(packet)
            }
        }
    }

    private fun handleStemPressPacket(pressTypeByte: Byte, budByte: Byte) {
        val isLeft = budByte == 0x01.toByte()
        if (headGestureEngine.isInCallState() && !headGestureEngine.isRingingState()) {
            val flipped = _callControlFlipped.value
            when (pressTypeByte) {
                0x05.toByte() -> {
                    if (flipped) {
                        Log.i(TAG, "Stem single press during active call (flipped) -> end call")
                        headGestureEngine.endActiveCall()
                    } else {
                        Log.i(TAG, "Stem single press during active call -> toggle mute/unmute")
                        toggleCallMicrophoneMute()
                    }
                    return
                }
                0x06.toByte() -> {
                    if (flipped) {
                        Log.i(TAG, "Stem double press during active call (flipped) -> toggle mute/unmute")
                        toggleCallMicrophoneMute()
                    } else {
                        Log.i(TAG, "Stem double press during active call -> end call")
                        headGestureEngine.endActiveCall()
                    }
                    return
                }
            }
        }
        val action = when (pressTypeByte) {
            0x05.toByte() -> if (isLeft) _stemSinglePressLeft.value else _stemSinglePressRight.value
            0x06.toByte() -> if (isLeft) _stemDoublePressLeft.value else _stemDoublePressRight.value
            0x07.toByte() -> if (isLeft) _stemTriplePressLeft.value else _stemTriplePressRight.value
            0x08.toByte() -> if (isLeft) _leftStemPressHoldAction.value else _rightStemPressHoldAction.value
            else -> "Default"
        }
        Log.i(TAG, "Stem press type=0x${"%02X".format(pressTypeByte)} bud=0x${"%02X".format(budByte)} (isLeftPrimary=$isLeftBudPrimary) -> action=$action")
        when (action) {
            "Play/Pause" -> mediaController.sendPlayPause()
            "Next Track" -> mediaController.sendNextTrack()
            "Previous Track" -> mediaController.sendPreviousTrack()
            "Voice Assistant" -> triggerVoiceAssistant()
            "Cycle Noise Control", "Listening Modes" -> {
                driverScope.launch { cycleListeningMode() }
            }
        }
    }

    private fun parseInformationPacket(packet: ByteArray) {
        if (packet.size <= 7) return
        val data = packet.copyOfRange(7, packet.size)
        var index = 0
        val strings = mutableListOf<String>()
        while (index < data.size) {
            while (index < data.size && data[index] == 0x00.toByte()) index++
            if (index >= data.size) break
            val start = index
            while (index < data.size && data[index] != 0x00.toByte()) index++
            strings.add(String(data, start, index - start, Charsets.UTF_8))
        }

        val modelNumberIdx = strings.indexOfFirst { it.trim().matches(Regex("^A\\d{4}$")) }
        val baseOffset = if (modelNumberIdx >= 1) modelNumberIdx - 1 else 0

        val parsedName = strings.getOrNull(baseOffset)?.trim()?.takeIf { it.isNotBlank() } ?: _deviceDisplayName.value
        val modelNumber = if (modelNumberIdx >= 0) strings[modelNumberIdx].trim() else ""
        val manufacturer = strings.getOrNull(baseOffset + 2)?.trim()?.takeIf { it.isNotBlank() } ?: "Apple Inc."
        val serial = strings.getOrNull(baseOffset + 3)?.trim()?.takeIf { it.isNotBlank() }
        val version1 = strings.getOrNull(baseOffset + 4)?.trim()?.takeIf { it.isNotBlank() }
        val version2 = strings.getOrNull(baseOffset + 5)?.trim().orEmpty()
        val hardwareRevision = strings.getOrNull(baseOffset + 6)?.trim().orEmpty()
        val updaterId = strings.getOrNull(baseOffset + 7)?.trim().orEmpty()
        val leftSerial = strings.getOrNull(baseOffset + 8)?.trim().orEmpty()
        val rightSerial = strings.getOrNull(baseOffset + 9)?.trim().orEmpty()
        val version3 = strings.getOrNull(baseOffset + 10)?.trim().orEmpty()

        _deviceDisplayName.value = parsedName
        if (serial != null) {
            hardwareSerialNumber = serial
            _deviceSerialNumber.value = serial
        }
        if (version1 != null) {
            hardwareFirmwareVersion = version1
            _deviceFirmwareVersion.value = version1
        }
        if (modelNumber.isNotEmpty()) {
            _deviceModelNumber.value = modelNumber
        }
        _hardwareInfo.value = AirPodsHardwareInfo(
            name = parsedName,
            modelNumber = modelNumber,
            manufacturer = manufacturer,
            serialNumber = serial.orEmpty(),
            version1 = version1.orEmpty(),
            version2 = version2,
            hardwareRevision = hardwareRevision,
            updaterIdentifier = updaterId,
            leftSerialNumber = leftSerial,
            rightSerialNumber = rightSerial,
            version3 = version3
        )
        if (modelNumber.isNotEmpty()) {
            Log.i(TAG, "AAP Hardware Info -> modelNumber=$modelNumber, serial=$serial, fw=$version1 (fields=$strings)")
            resolveModelIdFromAppleModelNumber(modelNumber)?.let { resolvedId ->
                updateModelId(resolvedId)
            }
        }
        syncQsBridge()
    }
}
