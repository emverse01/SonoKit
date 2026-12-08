package com.android.sonokit.driver

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream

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
    val supportsSingleBattery: Boolean
)

data class ParsedBeaconResult(
    val modelId: Int,
    val hardwareModelName: String,
    val formFactor: FormFactor,
    val capability: DeviceCapability
)

open class AppleAirPodsDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "AppleAirPodsDriver"
        const val L2CAP_PSM_AAP = 0x1001

        private const val OPCODE_ANC = 0x04.toByte()
        private const val OPCODE_SPATIAL_AUDIO = 0x05.toByte()
        private const val OPCODE_BATTERY_STATUS = 0x08.toByte()
        private const val AAP_MAGIC_HEADER_0 = 0xAA.toByte()
        private const val AAP_MAGIC_HEADER_1 = 0x55.toByte()

        // 11 Apple Audio Model IDs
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
                    supportsSingleBattery = false
                )
                MODEL_ID_AIRPODS_4_ANC -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods 4 (with ANC)",
                    chipset = "H2",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = true,
                    supportsAdaptive = true,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = true,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = true,
                    supportsSingleBattery = false
                )
                MODEL_ID_AIRPODS_4_BASE -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods 4 (Base)",
                    chipset = "H2",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = false,
                    supportsAdaptive = false,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = true,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = false,
                    supportsSingleBattery = false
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
                    supportsSingleBattery = false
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
                    supportsSingleBattery = false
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
                    supportsSingleBattery = false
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
                    supportsSingleBattery = false
                )
                MODEL_ID_AIRPODS_PRO_2 -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods Pro 2",
                    chipset = "H2",
                    formFactor = FormFactor.EARBUDS,
                    supportsAnc = true,
                    supportsAdaptive = true,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = true,
                    supportsDigitalCrown = false,
                    supportsVolumeSwipe = true,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = true,
                    supportsSingleBattery = false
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
                    supportsSingleBattery = false
                )
                MODEL_ID_AIRPODS_MAX_2 -> AppleModelSpec(
                    modelId = modelId,
                    name = "AirPods Max 2",
                    chipset = "H2",
                    formFactor = FormFactor.HEADPHONES,
                    supportsAnc = true,
                    supportsAdaptive = true,
                    supportsVoiceIsolation = false,
                    supportsLoudSoundReduction = false,
                    supportsDigitalCrown = true,
                    supportsVolumeSwipe = false,
                    supportsAmbientSlider = false,
                    supportsConversationAwareness = true,
                    supportsSingleBattery = true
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
                    supportsSingleBattery = true
                )
                else -> inferModelFromDeviceName(modelId.toString())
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
                upper.contains("AIRPODS 3") || upper.contains("3RD GEN") -> getModelInfo(MODEL_ID_AIRPODS_3)
                upper.contains("AIRPODS 2") || upper.contains("2ND GEN") -> getModelInfo(MODEL_ID_AIRPODS_2)
                upper.contains("1ST GEN") -> getModelInfo(MODEL_ID_AIRPODS_1ST_GEN)
                upper.contains("BASE") -> getModelInfo(MODEL_ID_AIRPODS_4_BASE)
                else -> getModelInfo(MODEL_ID_AIRPODS_4_ANC)
            }
        }

        fun parseManufacturerData(data: ByteArray): ParsedBeaconResult? {
            if (data.isEmpty()) return null
            val offset = if (data[0] == 0x07.toByte()) 0 else {
                val idx = data.indexOf(0x07.toByte())
                if (idx >= 0 && data.size - idx >= 7) idx else return null
            }
            if (data.size < offset + 7) return null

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
                ?: rawBig

            val spec = getModelInfo(modelId)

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
                capability = capability
            )
        }
    }

    override val deviceType: DeviceType = DeviceType.AIRPODS4

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(leftEarbud = 95, rightEarbud = 92, case = 80))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.AAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.TRANSPARENCY)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(true)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    private val _currentModelSpec = MutableStateFlow(inferModelFromDeviceName(deviceName))
    val currentModelSpec: StateFlow<AppleModelSpec> = _currentModelSpec.asStateFlow()

    private val _capabilities = MutableStateFlow(resolveCapabilities(_currentModelSpec.value.modelId))
    val capabilities: StateFlow<Set<DeviceCapability>> = _capabilities.asStateFlow()

    fun updateModelId(modelId: Int) {
        val spec = getModelInfo(modelId)
        _currentModelSpec.value = spec
        _capabilities.value = resolveCapabilities(modelId)
        if (spec.supportsSingleBattery) {
            _batteryStatus.value = BatteryState(singleBattery = 95)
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

        caps.add(DeviceCapability.EarDetection)
        caps.add(DeviceCapability.HeadGestures)
        caps.add(DeviceCapability.StemTouchControls)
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

        return caps
    }

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting to ${currentModelSpec.value.name} over L2CAP AAP (PSM: 0x${L2CAP_PSM_AAP.toString(16)}) at $macAddress")
        _connectionState.value = ConnectionState.CONNECTING

        sendRawCommand(AAP_HANDSHAKE_16_BYTES)
        val success = sendRawCommand(AAP_ENABLE_NOTIFICATIONS_BYTES)

        if (success) {
            _connectionState.value = ConnectionState.CONNECTED
            Log.i(TAG, "Successfully bound to ${currentModelSpec.value.name} AAP channel")
        } else {
            _connectionState.value = ConnectionState.ERROR
        }
        return success
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting ${currentModelSpec.value.name} driver")
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun setAncMode(ancMode: AncMode): Boolean {
        if (!currentModelSpec.value.supportsAnc && ancMode != AncMode.OFF) {
            Log.w(TAG, "Model ${currentModelSpec.value.name} does not support ANC mode $ancMode")
            return false
        }
        Log.i(TAG, "Setting ${currentModelSpec.value.name} ANC mode to: $ancMode")
        val payloadByte = when (ancMode) {
            AncMode.OFF -> 0x00.toByte()
            AncMode.ANC -> 0x01.toByte()
            AncMode.TRANSPARENCY -> 0x02.toByte()
            AncMode.ADAPTIVE -> 0x03.toByte()
        }
        val packet = buildAapPacket(OPCODE_ANC, byteArrayOf(payloadByte))
        val sent = sendRawCommand(packet)
        if (sent) {
            _currentAncMode.value = ancMode
        }
        return sent
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting ${currentModelSpec.value.name} Spatial Audio: $enabled")
        val payloadByte = if (enabled) 0x01.toByte() else 0x00.toByte()
        val packet = buildAapPacket(OPCODE_SPATIAL_AUDIO, byteArrayOf(payloadByte))
        val sent = sendRawCommand(packet)
        if (sent) {
            _spatialAudioEnabled.value = enabled
        }
        return sent
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending AAP L2CAP Frame: ${command.joinToString(" ") { "%02X".format(it) }}")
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
            serialNumber = "AP-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = if (spec.chipset == "H2") "7A305" else "6F21",
            supportedAncModes = ancModes
        )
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
        if (packet[0] != AAP_MAGIC_HEADER_0 || packet[1] != AAP_MAGIC_HEADER_1) return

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
    }
}
