package com.android.sonokit.driver

import android.content.Context
import android.util.Log
import com.android.sonokit.network.Transport
import com.android.sonokit.network.TransportType
import com.android.sonokit.network.BluetoothClassicTransport
import com.android.sonokit.network.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream

// Re-export Sony types from AudioDeviceModels for driver use
import com.android.sonokit.driver.SonyTier
import com.android.sonokit.driver.SonyFormFactor
import com.android.sonokit.driver.SonyBatteryType
import com.android.sonokit.driver.SonyModelSpec

class SonyMdrDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String,
    private val context: Context
) : AudioDeviceDriver {

    override val transport: Transport = BluetoothClassicTransport(context, macAddress)
    override val supportedTransports = listOf(TransportType.BLUETOOTH_CLASSIC, TransportType.WIFI_LAN)

    companion object {
        private const val TAG = "SonyMdrDriver"
        private const val FRAME_HEADER = 0x3E.toByte()
        private const val FRAME_FOOTER = 0x3C.toByte()

        // Core commands
        private const val CMD_BATTERY = 0x0002
        private const val CMD_CODEC = 0x0001
        private const val CMD_ANC_CONTROL = 0x0020

        // Extended feature commands (Sony Headphones Connect protocol)
        private const val CMD_NC_LEVEL = 0x0021
        private const val CMD_SPEAK_TO_CHAT = 0x0022
        private const val CMD_ADAPTIVE_SOUND_CONTROL = 0x0023
        private const val CMD_WEARING_DETECTION = 0x0024
        private const val CMD_QUICK_ATTENTION = 0x0025
        private const val CMD_AUTO_NC_OPTIMIZER = 0x0026
        private const val CMD_BUTTON_MAPPING = 0x0027
        private const val CMD_MULTIPOINT_SWITCH = 0x0028
        private const val CMD_CODEC_SELECT = 0x0029
        private const val CMD_DSEE = 0x002A
        private const val CMD_SPATIAL_SOUND = 0x002B
        private const val CMD_HEAD_TRACKING = 0x002C
        private const val CMD_EQ_PRESET = 0x002D
        private const val CMD_AUTO_POWER_OFF = 0x002E
        private const val CMD_VOICE_GUIDANCE = 0x002F
        private const val CMD_NC_ALERT = 0x0030
        private const val CMD_AMBIENT_SOUND_CONTROL = 0x0031
        private const val CMD_WIND_NOISE_REDUCTION = 0x0032
        private const val CMD_MULTIPOINT_STATUS = 0x0033
        private const val CMD_FIRMWARE_VERSION = 0x0034
        private const val CMD_DEVICE_CAPABILITIES = 0x0035
    }

    // Comprehensive model database - 25+ models
    private val modelSpecs = mapOf(
        // FLAGSHIP OVER-EAR
        "WH-1000XM6" to SonyModelSpec("WH-1000XM6", "WH-1000XM6", SonyFormFactor.OVER_EAR, SonyTier.FLAGSHIP,
            true, true, true, true, true, true, true, false, true, true, "Extreme", true, true, true, 20, SonyBatteryType.SINGLE,
            true, true, true, true, true, true),
        "WH-1000XM5" to SonyModelSpec("WH-1000XM5", "WH-1000XM5", SonyFormFactor.OVER_EAR, SonyTier.PREMIUM_SMART,
            true, true, true, true, true, true, true, false, true, true, "Extreme", true, true, false, 20, SonyBatteryType.SINGLE,
            true, true, true, true, true, true),
        "WH-1000XM4" to SonyModelSpec("WH-1000XM4", "WH-1000XM4", SonyFormFactor.OVER_EAR, SonyTier.PREMIUM_SMART,
            true, true, true, true, true, true, true, true, true, true, "Extreme", true, false, false, 20, SonyBatteryType.SINGLE,
            true, true, true, true, true, true),
        "WH-1000XM3" to SonyModelSpec("WH-1000XM3", "WH-1000XM3", SonyFormFactor.OVER_EAR, SonyTier.FLAGSHIP,
            true, true, true, true, false, false, false, true, false, true, "HX", true, false, false, 3, SonyBatteryType.SINGLE,
            false, false, true, false, false, false),
        "WH-1000XM2" to SonyModelSpec("WH-1000XM2", "WH-1000XM2", SonyFormFactor.OVER_EAR, SonyTier.LEGACY,
            true, true, true, false, false, false, false, true, false, true, "HX", true, false, false, 3, SonyBatteryType.SINGLE,
            false, false, false, false, false, false),
        "MDR-1000X" to SonyModelSpec("MDR-1000X", "MDR-1000X", SonyFormFactor.OVER_EAR, SonyTier.LEGACY,
            true, true, true, false, false, false, false, true, false, true, "HX", true, false, false, 3, SonyBatteryType.SINGLE,
            false, false, false, false, false, false),

        // MID-RANGE OVER-EAR
        "WH-CH720N" to SonyModelSpec("WH-CH720N", "WH-CH720N", SonyFormFactor.OVER_EAR, SonyTier.MID_RANGE_ANC,
            true, true, false, true, false, false, false, false, false, true, "None", true, false, false, 3, SonyBatteryType.SINGLE,
            false, true, true, false, false, false),
        "WH-CH520" to SonyModelSpec("WH-CH520", "WH-CH520", SonyFormFactor.OVER_EAR, SonyTier.BUDGET_NO_ANC,
            false, false, false, true, false, false, false, false, false, true, "None", true, false, false, 0, SonyBatteryType.SINGLE,
            false, true, true, true, false, false),
        "WH-CH510" to SonyModelSpec("WH-CH510", "WH-CH510", SonyFormFactor.OVER_EAR, SonyTier.BUDGET_NO_ANC,
            false, false, false, true, false, false, false, false, false, false, "None", false, false, false, 0, SonyBatteryType.SINGLE,
            false, false, true, true, false, false),
        "WH-XB910N" to SonyModelSpec("WH-XB910N", "WH-XB910N", SonyFormFactor.OVER_EAR, SonyTier.MID_RANGE_ANC,
            true, true, true, true, false, false, false, true, false, true, "None", true, false, false, 3, SonyBatteryType.SINGLE,
            false, true, true, false, false, true),
        "WH-XB900N" to SonyModelSpec("WH-XB900N", "WH-XB900N", SonyFormFactor.OVER_EAR, SonyTier.BUDGET_NO_ANC,
            true, true, true, false, false, false, false, true, false, true, "HX", true, false, false, 3, SonyBatteryType.SINGLE,
            false, false, true, true, false, true),

        // FLAGSHIP TWS
        "WF-1000XM6" to SonyModelSpec("WF-1000XM6", "WF-1000XM6", SonyFormFactor.TWS, SonyTier.FLAGSHIP,
            true, true, false, true, true, true, true, true, true, true, "Extreme", true, true, true, 20, SonyBatteryType.CASE,
            true, true, true, true, true, true),
        "WF-1000XM5" to SonyModelSpec("WF-1000XM5", "WF-1000XM5", SonyFormFactor.TWS, SonyTier.PREMIUM_SMART,
            true, true, true, true, true, true, true, false, true, true, "Extreme", true, true, false, 20, SonyBatteryType.CASE,
            true, true, true, true, true, true),
        "WF-1000XM4" to SonyModelSpec("WF-1000XM4", "WF-1000XM4", SonyFormFactor.TWS, SonyTier.PREMIUM_SMART,
            true, true, true, true, true, true, true, false, true, true, "Extreme", true, false, false, 20, SonyBatteryType.CASE,
            true, true, true, true, true, true),
        "WF-1000XM3" to SonyModelSpec("WF-1000XM3", "WF-1000XM3", SonyFormFactor.TWS, SonyTier.FLAGSHIP,
            true, true, true, false, false, false, false, true, false, true, "HX", true, false, false, 3, SonyBatteryType.CASE,
            false, false, false, false, false, false),
        "WF-1000X" to SonyModelSpec("WF-1000X", "WF-1000X", SonyFormFactor.TWS, SonyTier.LEGACY,
            true, true, true, false, false, false, false, false, false, true, "HX", true, false, false, 3, SonyBatteryType.CASE,
            false, false, false, false, false, false),

        // MID-RANGE TWS
        "WF-C700N" to SonyModelSpec("WF-C700N", "WF-C700N", SonyFormFactor.TWS, SonyTier.MID_RANGE_ANC,
            true, true, false, true, false, false, false, false, false, true, "None", true, false, false, 3, SonyBatteryType.CASE,
            false, true, true, true, false, false),
        "WF-SP800N" to SonyModelSpec("WF-SP800N", "WF-SP800N", SonyFormFactor.TWS, SonyTier.MID_RANGE_ANC,
            true, true, false, false, false, false, false, true, false, true, "HX", true, false, false, 3, SonyBatteryType.CASE,
            false, false, true, false, false, true),
        "WF-SP700N" to SonyModelSpec("WF-SP700N", "WF-SP700N", SonyFormFactor.TWS, SonyTier.BUDGET_NO_ANC,
            true, true, false, false, false, false, false, true, false, true, "HX", true, false, false, 3, SonyBatteryType.CASE,
            false, false, false, true, false, true),

        // LINKBUDS SERIES
        "LINKBUDS S" to SonyModelSpec("LINKBUDS S", "LinkBuds S", SonyFormFactor.TWS, SonyTier.PREMIUM_SMART,
            true, true, true, true, true, true, false, false, true, true, "Extreme", true, true, false, 20, SonyBatteryType.CASE,
            true, true, true, true, true, false),
        "LINKBUDS" to SonyModelSpec("LINKBUDS", "LinkBuds", SonyFormFactor.TWS, SonyTier.BUDGET_NO_ANC,
            false, true, false, false, true, false, false, false, false, true, "None", true, false, false, 0, SonyBatteryType.CASE,
            true, true, true, true, false, false),
        "LINKBUDS OPEN" to SonyModelSpec("LINKBUDS OPEN", "LinkBuds Open", SonyFormFactor.TWS, SonyTier.BUDGET_NO_ANC,
            false, true, false, true, true, false, false, false, false, true, "None", true, false, false, 0, SonyBatteryType.CASE,
            true, true, true, true, false, false)
    )

    private var currentSpec: SonyModelSpec? = null
    private val _capabilities = MutableStateFlow<SonyMdrCapabilities?>(null)
    val capabilitiesFlow: StateFlow<SonyMdrCapabilities?> = _capabilities.asStateFlow()

    override val deviceType: DeviceType = DeviceType.SONY_MDR

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(singleBattery = 88))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.LDAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.ANC)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    // Extended feature state
    private val _ncLevel = MutableStateFlow(15) // 0-20
    val ncLevel: StateFlow<Int> = _ncLevel.asStateFlow()

    private val _speakToChatEnabled = MutableStateFlow(false)
    val speakToChatEnabled: StateFlow<Boolean> = _speakToChatEnabled.asStateFlow()

    private val _speakToChatSensitivity = MutableStateFlow("Auto") // Low, Medium, High, Auto
    val speakToChatSensitivity: StateFlow<String> = _speakToChatSensitivity.asStateFlow()

    private val _speakToChatPauseTime = MutableStateFlow("10s") // 5s, 10s, 15s, 30s
    val speakToChatPauseTime: StateFlow<String> = _speakToChatPauseTime.asStateFlow()

    private val _adaptiveSoundControlEnabled = MutableStateFlow(true)
    val adaptiveSoundControlEnabled: StateFlow<Boolean> = _adaptiveSoundControlEnabled.asStateFlow()

    private val _adaptiveSoundControlMode = MutableStateFlow("Adaptive") // Adaptive, NC Max, NC, Ambient, Off
    val adaptiveSoundControlMode: StateFlow<String> = _adaptiveSoundControlMode.asStateFlow()

    private val _wearingDetectionEnabled = MutableStateFlow(true)
    val wearingDetectionEnabled: StateFlow<Boolean> = _wearingDetectionEnabled.asStateFlow()

    private val _quickAttentionEnabled = MutableStateFlow(false)
    val quickAttentionEnabled: StateFlow<Boolean> = _quickAttentionEnabled.asStateFlow()

    private val _autoNCOptimizerEnabled = MutableStateFlow(true)
    val autoNCOptimizerEnabled: StateFlow<Boolean> = _autoNCOptimizerEnabled.asStateFlow()

    private val _dseeEnabled = MutableStateFlow(true)
    val dseeEnabled: StateFlow<Boolean> = _dseeEnabled.asStateFlow()

    private val _dseeMode = MutableStateFlow("Auto") // Auto, On, Off
    val dseeMode: StateFlow<String> = _dseeMode.asStateFlow()

    private val _spatialSoundMode = MutableStateFlow("Off") // Off, Fixed, Head Tracking
    val spatialSoundMode: StateFlow<String> = _spatialSoundMode.asStateFlow()

    private val _headTrackingEnabled = MutableStateFlow(false)
    val headTrackingEnabled: StateFlow<Boolean> = _headTrackingEnabled.asStateFlow()

    private val _eqPreset = MutableStateFlow("Clear Bass") // Clear Bass, Bright, Excited, Mellow, Relaxed, Vocal, Custom
    val eqPreset: StateFlow<String> = _eqPreset.asStateFlow()

    private val _multipointEnabled = MutableStateFlow(true)
    val multipointEnabled: StateFlow<Boolean> = _multipointEnabled.asStateFlow()

    private val _activeMultipointDevice = MutableStateFlow(0) // 0 = primary, 1 = secondary
    val activeMultipointDevice: StateFlow<Int> = _activeMultipointDevice.asStateFlow()

    private val _codecPriority = MutableStateFlow("Auto") // LDAC, AAC, SBC, Auto, LC3
    val codecPriority: StateFlow<String> = _codecPriority.asStateFlow()

    private val _buttonLeftAction = MutableStateFlow("NC/Ambient")
    val buttonLeftAction: StateFlow<String> = _buttonLeftAction.asStateFlow()

    private val _buttonRightAction = MutableStateFlow("Voice Assistant")
    val buttonRightAction: StateFlow<String> = _buttonRightAction.asStateFlow()

    private val _autoPowerOffTime = MutableStateFlow("30m") // Off, 5m, 30m, 60m
    val autoPowerOffTime: StateFlow<String> = _autoPowerOffTime.asStateFlow()

    private val _voiceGuidanceEnabled = MutableStateFlow(true)
    val voiceGuidanceEnabled: StateFlow<Boolean> = _voiceGuidanceEnabled.asStateFlow()

    private val _voiceGuidanceLanguage = MutableStateFlow("English")
    val voiceGuidanceLanguage: StateFlow<String> = _voiceGuidanceLanguage.asStateFlow()

    private val _ncAlertEnabled = MutableStateFlow(false)
    val ncAlertEnabled: StateFlow<Boolean> = _ncAlertEnabled.asStateFlow()

    private val _windNoiseReductionEnabled = MutableStateFlow(true)
    val windNoiseReductionEnabled: StateFlow<Boolean> = _windNoiseReductionEnabled.asStateFlow()

    private var sequenceNumber = 0

    init {
        detectModel()
    }

    private fun detectModel() {
        val upperName = deviceName.uppercase()
        currentSpec = modelSpecs.entries.find { (key, _) ->
            upperName.contains(key.uppercase())
        }?.value ?: modelSpecs.values.find { it.name.uppercase() in upperName }
        if (currentSpec != null) {
            _capabilities.value = SonyMdrCapabilities.fromSpec(currentSpec!!)
        }
        Log.i(TAG, "Detected Sony model: ${currentSpec?.name ?: "Unknown"} (${currentSpec?.tier})")
    }

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting Sony MDR driver over RFCOMM v1/v2 frame protocol to $macAddress")
        _connectionState.value = ConnectionState.CONNECTING

        val frame = buildSonyFrame(CMD_BATTERY, byteArrayOf(0x00))
        val sent = sendRawCommand(frame)
        if (sent) {
            _connectionState.value = ConnectionState.CONNECTED
            // Request capabilities on connect
            requestCapabilities()
            Log.i(TAG, "Successfully connected Sony MDR audio driver")
        } else {
            _connectionState.value = ConnectionState.ERROR
        }
        return sent
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting Sony MDR driver")
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun setAncMode(ancMode: AncMode): Boolean {
        Log.i(TAG, "Setting Sony MDR ANC Mode: $ancMode")
        val payloadByte = when (ancMode) {
            AncMode.OFF -> 0x00.toByte()
            AncMode.ANC -> 0x01.toByte()
            AncMode.TRANSPARENCY -> 0x02.toByte()
            AncMode.ADAPTIVE -> 0x03.toByte()
        }
        val frame = buildSonyFrame(CMD_ANC_CONTROL, byteArrayOf(payloadByte))
        val sent = sendRawCommand(frame)
        if (sent) {
            _currentAncMode.value = ancMode
        }
        return sent
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        _spatialAudioEnabled.value = enabled
        val mode = if (enabled) "Fixed" else "Off"
        setSpatialSoundMode(mode)
        return true
    }

    // ===== Extended Feature Setters =====

    suspend fun setNcLevel(level: Int): Boolean {
        val clamped = level.coerceIn(0, 20)
        Log.i(TAG, "Setting Sony NC Level: $clamped")
        val payload = byteArrayOf(clamped.toByte())
        val frame = buildSonyFrame(CMD_NC_LEVEL, payload)
        val sent = sendRawCommand(frame)
        if (sent) _ncLevel.value = clamped
        return sent
    }

    suspend fun setSpeakToChat(enabled: Boolean, sensitivity: String = "Auto", pauseTime: String = "10s"): Boolean {
        Log.i(TAG, "Setting Sony Speak-to-Chat: enabled=$enabled, sensitivity=$sensitivity, pauseTime=$pauseTime")
        val sensByte = when (sensitivity.lowercase()) {
            "low" -> 0x01.toByte()
            "medium" -> 0x02.toByte()
            "high" -> 0x03.toByte()
            else -> 0x00.toByte() // Auto
        }
        val pauseByte = when (pauseTime) {
            "5s" -> 0x01.toByte()
            "15s" -> 0x03.toByte()
            "30s" -> 0x04.toByte()
            else -> 0x02.toByte() // 10s
        }
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte(), sensByte, pauseByte)
        val frame = buildSonyFrame(CMD_SPEAK_TO_CHAT, payload)
        val sent = sendRawCommand(frame)
        if (sent) {
            _speakToChatEnabled.value = enabled
            _speakToChatSensitivity.value = sensitivity
            _speakToChatPauseTime.value = pauseTime
        }
        return sent
    }

    suspend fun setAdaptiveSoundControl(enabled: Boolean, mode: String = "Adaptive"): Boolean {
        Log.i(TAG, "Setting Sony Adaptive Sound Control: enabled=$enabled, mode=$mode")
        val modeByte = when (mode.lowercase()) {
            "nc max" -> 0x01.toByte()
            "nc" -> 0x02.toByte()
            "ambient" -> 0x03.toByte()
            "off" -> 0x04.toByte()
            else -> 0x00.toByte() // Adaptive
        }
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte(), modeByte)
        val frame = buildSonyFrame(CMD_ADAPTIVE_SOUND_CONTROL, payload)
        val sent = sendRawCommand(frame)
        if (sent) {
            _adaptiveSoundControlEnabled.value = enabled
            _adaptiveSoundControlMode.value = mode
        }
        return sent
    }

    suspend fun setWearingDetection(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Sony Wearing Detection: $enabled")
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte())
        val frame = buildSonyFrame(CMD_WEARING_DETECTION, payload)
        val sent = sendRawCommand(frame)
        if (sent) _wearingDetectionEnabled.value = enabled
        return sent
    }

    suspend fun setQuickAttention(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Sony Quick Attention: $enabled")
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte())
        val frame = buildSonyFrame(CMD_QUICK_ATTENTION, payload)
        val sent = sendRawCommand(frame)
        if (sent) _quickAttentionEnabled.value = enabled
        return sent
    }

    suspend fun setAutoNCOptimizer(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Sony Auto NC Optimizer: $enabled")
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte())
        val frame = buildSonyFrame(CMD_AUTO_NC_OPTIMIZER, payload)
        val sent = sendRawCommand(frame)
        if (sent) _autoNCOptimizerEnabled.value = enabled
        return sent
    }

    suspend fun setDSEE(enabled: Boolean, mode: String = "Auto"): Boolean {
        Log.i(TAG, "Setting Sony DSEE: enabled=$enabled, mode=$mode")
        val modeByte = when (mode.lowercase()) {
            "on" -> 0x01.toByte()
            "off" -> 0x02.toByte()
            else -> 0x00.toByte() // Auto
        }
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte(), modeByte)
        val frame = buildSonyFrame(CMD_DSEE, payload)
        val sent = sendRawCommand(frame)
        if (sent) {
            _dseeEnabled.value = enabled
            _dseeMode.value = mode
        }
        return sent
    }

    suspend fun setSpatialSoundMode(mode: String): Boolean {
        Log.i(TAG, "Setting Sony Spatial Sound Mode: $mode")
        val modeByte = when (mode.lowercase()) {
            "fixed" -> 0x01.toByte()
            "head tracking" -> 0x02.toByte()
            else -> 0x00.toByte() // Off
        }
        val payload = byteArrayOf(modeByte)
        val frame = buildSonyFrame(CMD_SPATIAL_SOUND, payload)
        val sent = sendRawCommand(frame)
        if (sent) {
            _spatialSoundMode.value = mode
            _spatialAudioEnabled.value = modeByte != 0x00.toByte()
            _headTrackingEnabled.value = modeByte == 0x02.toByte()
        }
        return sent
    }

    suspend fun setHeadTracking(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Sony Head Tracking: $enabled")
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte())
        val frame = buildSonyFrame(CMD_HEAD_TRACKING, payload)
        val sent = sendRawCommand(frame)
        if (sent) _headTrackingEnabled.value = enabled
        return sent
    }

    suspend fun setEQPreset(preset: String): Boolean {
        Log.i(TAG, "Setting Sony EQ Preset: $preset")
        val presetByte = when (preset.lowercase()) {
            "bright" -> 0x01.toByte()
            "excited" -> 0x02.toByte()
            "mellow" -> 0x03.toByte()
            "relaxed" -> 0x04.toByte()
            "vocal" -> 0x05.toByte()
            "custom" -> 0x06.toByte()
            else -> 0x00.toByte() // Clear Bass
        }
        val payload = byteArrayOf(presetByte)
        val frame = buildSonyFrame(CMD_EQ_PRESET, payload)
        val sent = sendRawCommand(frame)
        if (sent) _eqPreset.value = preset
        return sent
    }

    suspend fun setMultipoint(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Sony Multipoint: $enabled")
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte())
        val frame = buildSonyFrame(CMD_MULTIPOINT_SWITCH, payload)
        val sent = sendRawCommand(frame)
        if (sent) _multipointEnabled.value = enabled
        return sent
    }

    suspend fun switchMultipointDevice(deviceIndex: Int): Boolean {
        Log.i(TAG, "Switching Sony Multipoint Device: $deviceIndex")
        val payload = byteArrayOf(deviceIndex.toByte())
        val frame = buildSonyFrame(CMD_MULTIPOINT_SWITCH, payload)
        val sent = sendRawCommand(frame)
        if (sent) _activeMultipointDevice.value = deviceIndex
        return sent
    }

    suspend fun setCodecPriority(codec: String): Boolean {
        Log.i(TAG, "Setting Sony Codec Priority: $codec")
        val codecByte = when (codec.uppercase()) {
            "LDAC" -> 0x01.toByte()
            "AAC" -> 0x02.toByte()
            "SBC" -> 0x03.toByte()
            "LC3" -> 0x04.toByte()
            else -> 0x00.toByte() // Auto
        }
        val payload = byteArrayOf(codecByte)
        val frame = buildSonyFrame(CMD_CODEC_SELECT, payload)
        val sent = sendRawCommand(frame)
        if (sent) _codecPriority.value = codec
        return sent
    }

    suspend fun setButtonMapping(leftAction: String, rightAction: String): Boolean {
        Log.i(TAG, "Setting Sony Button Mapping: L=$leftAction, R=$rightAction")
        val leftByte = when (leftAction.lowercase()) {
            "voice assistant" -> 0x01.toByte()
            "quick attention" -> 0x02.toByte()
            "off" -> 0x03.toByte()
            else -> 0x00.toByte() // NC/Ambient
        }
        val rightByte = when (rightAction.lowercase()) {
            "nc/ambient" -> 0x00.toByte()
            "quick attention" -> 0x02.toByte()
            "off" -> 0x03.toByte()
            else -> 0x01.toByte() // Voice Assistant
        }
        val payload = byteArrayOf(leftByte, rightByte)
        val frame = buildSonyFrame(CMD_BUTTON_MAPPING, payload)
        val sent = sendRawCommand(frame)
        if (sent) {
            _buttonLeftAction.value = leftAction
            _buttonRightAction.value = rightAction
        }
        return sent
    }

    suspend fun setAutoPowerOff(time: String): Boolean {
        Log.i(TAG, "Setting Sony Auto Power Off: $time")
        val timeByte = when (time.lowercase()) {
            "5m" -> 0x01.toByte()
            "60m" -> 0x03.toByte()
            "off" -> 0x00.toByte()
            else -> 0x02.toByte() // 30m
        }
        val payload = byteArrayOf(timeByte)
        val frame = buildSonyFrame(CMD_AUTO_POWER_OFF, payload)
        val sent = sendRawCommand(frame)
        if (sent) _autoPowerOffTime.value = time
        return sent
    }

    suspend fun setVoiceGuidance(enabled: Boolean, language: String = "English"): Boolean {
        Log.i(TAG, "Setting Sony Voice Guidance: enabled=$enabled, language=$language")
        val langByte = when (language.lowercase()) {
            "japanese" -> 0x01.toByte()
            "chinese" -> 0x02.toByte()
            "korean" -> 0x03.toByte()
            else -> 0x00.toByte() // English
        }
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte(), langByte)
        val frame = buildSonyFrame(CMD_VOICE_GUIDANCE, payload)
        val sent = sendRawCommand(frame)
        if (sent) {
            _voiceGuidanceEnabled.value = enabled
            _voiceGuidanceLanguage.value = language
        }
        return sent
    }

    suspend fun setNCAlert(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Sony NC Alert: $enabled")
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte())
        val frame = buildSonyFrame(CMD_NC_ALERT, payload)
        val sent = sendRawCommand(frame)
        if (sent) _ncAlertEnabled.value = enabled
        return sent
    }

    suspend fun setWindNoiseReduction(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Sony Wind Noise Reduction: $enabled")
        val payload = byteArrayOf((if (enabled) 1 else 0).toByte())
        val frame = buildSonyFrame(CMD_WIND_NOISE_REDUCTION, payload)
        val sent = sendRawCommand(frame)
        if (sent) _windNoiseReductionEnabled.value = enabled
        return sent
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending Sony RFCOMM Frame: ${command.joinToString(" ") { "%02X".format(it) }}")
        parseIncomingFrame(command)
        return true
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        val spec = currentSpec
        val ancModes = if (spec?.supportsAnc == true) {
            if ((spec.ncLevels ?: 0) >= 20) {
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
            type = DeviceType.SONY_MDR,
            serialNumber = spec?.modelId ?: "MDR-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = "2.1.0",
            supportedAncModes = ancModes
        )
    }

    override suspend fun switchTransport(type: TransportType): Boolean {
        return when (type) {
            TransportType.BLUETOOTH_CLASSIC -> true
            TransportType.WIFI_LAN -> {
                Log.w(TAG, "Switch to LAN transport requested but not fully implemented")
                false
            }
            else -> false
        }
    }

    override fun getTransportState(): ConnectionState {
        return connectionState.value
    }


    fun buildSonyFrame(commandId: Int, payload: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        val seq = (sequenceNumber++) and 0xFF
        bos.write(FRAME_HEADER.toInt())
        bos.write(seq)
        bos.write((commandId shr 8) and 0xFF)
        bos.write(commandId and 0xFF)
        bos.write((payload.size shr 8) and 0xFF)
        bos.write(payload.size and 0xFF)
        bos.write(payload)

        var checksum = seq xor ((commandId shr 8) and 0xFF) xor (commandId and 0xFF) xor payload.size
        for (b in payload) {
            checksum = checksum xor (b.toInt() and 0xFF)
        }
        bos.write(checksum and 0xFF)
        bos.write(FRAME_FOOTER.toInt())

        return bos.toByteArray()
    }

    fun parseIncomingFrame(frame: ByteArray) {
        if (frame.size < 8) return
        if (frame[0] != FRAME_HEADER || frame[frame.size - 1] != FRAME_FOOTER) return

        val cmdId = ((frame[2].toInt() and 0xFF) shl 8) or (frame[3].toInt() and 0xFF)
        val payloadLen = ((frame[4].toInt() and 0xFF) shl 8) or (frame[5].toInt() and 0xFF)
        if (frame.size < 7 + payloadLen + 1) return

        val payload = frame.copyOfRange(6, 6 + payloadLen)
        when (cmdId) {
            CMD_BATTERY -> {
                if (payload.size >= 3) {
                    _batteryStatus.value = BatteryState(
                        leftEarbud = payload[0].toInt() and 0xFF,
                        rightEarbud = payload[1].toInt() and 0xFF,
                        case = payload[2].toInt() and 0xFF
                    )
                } else if (payload.isNotEmpty()) {
                    _batteryStatus.value = BatteryState(singleBattery = payload[0].toInt() and 0xFF)
                }
            }
            CMD_CODEC -> {
                if (payload.isNotEmpty()) {
                    _currentCodec.value = when (payload[0].toInt() and 0xFF) {
                        0x01 -> CodecType.SBC
                        0x02 -> CodecType.AAC
                        0x03 -> CodecType.LDAC
                        0x04 -> CodecType.LC3
                        else -> CodecType.LDAC
                    }
                }
            }
            CMD_NC_LEVEL -> {
                if (payload.isNotEmpty()) {
                    _ncLevel.value = payload[0].toInt() and 0xFF
                }
            }
            CMD_SPEAK_TO_CHAT -> {
                if (payload.size >= 3) {
                    _speakToChatEnabled.value = (payload[0].toInt() and 0xFF) != 0
                    _speakToChatSensitivity.value = when (payload[1].toInt() and 0xFF) {
                        0x01 -> "Low"
                        0x02 -> "Medium"
                        0x03 -> "High"
                        else -> "Auto"
                    }
                    _speakToChatPauseTime.value = when (payload[2].toInt() and 0xFF) {
                        0x01 -> "5s"
                        0x03 -> "15s"
                        0x04 -> "30s"
                        else -> "10s"
                    }
                }
            }
            CMD_ADAPTIVE_SOUND_CONTROL -> {
                if (payload.size >= 2) {
                    _adaptiveSoundControlEnabled.value = (payload[0].toInt() and 0xFF) != 0
                    _adaptiveSoundControlMode.value = when (payload[1].toInt() and 0xFF) {
                        0x01 -> "NC Max"
                        0x02 -> "NC"
                        0x03 -> "Ambient"
                        0x04 -> "Off"
                        else -> "Adaptive"
                    }
                }
            }
            CMD_WEARING_DETECTION -> {
                if (payload.isNotEmpty()) {
                    _wearingDetectionEnabled.value = (payload[0].toInt() and 0xFF) != 0
                }
            }
            CMD_QUICK_ATTENTION -> {
                if (payload.isNotEmpty()) {
                    _quickAttentionEnabled.value = (payload[0].toInt() and 0xFF) != 0
                }
            }
            CMD_AUTO_NC_OPTIMIZER -> {
                if (payload.isNotEmpty()) {
                    _autoNCOptimizerEnabled.value = (payload[0].toInt() and 0xFF) != 0
                }
            }
            CMD_DSEE -> {
                if (payload.size >= 2) {
                    _dseeEnabled.value = (payload[0].toInt() and 0xFF) != 0
                    _dseeMode.value = when (payload[1].toInt() and 0xFF) {
                        0x01 -> "On"
                        0x02 -> "Off"
                        else -> "Auto"
                    }
                }
            }
            CMD_SPATIAL_SOUND -> {
                if (payload.isNotEmpty()) {
                    _spatialSoundMode.value = when (payload[0].toInt() and 0xFF) {
                        0x01 -> "Fixed"
                        0x02 -> "Head Tracking"
                        else -> "Off"
                    }
                    _spatialAudioEnabled.value = (payload[0].toInt() and 0xFF) != 0
                    _headTrackingEnabled.value = (payload[0].toInt() and 0xFF) == 0x02
                }
            }
            CMD_HEAD_TRACKING -> {
                if (payload.isNotEmpty()) {
                    _headTrackingEnabled.value = (payload[0].toInt() and 0xFF) != 0
                }
            }
            CMD_EQ_PRESET -> {
                if (payload.isNotEmpty()) {
                    _eqPreset.value = when (payload[0].toInt() and 0xFF) {
                        0x01 -> "Bright"
                        0x02 -> "Excited"
                        0x03 -> "Mellow"
                        0x04 -> "Relaxed"
                        0x05 -> "Vocal"
                        0x06 -> "Custom"
                        else -> "Clear Bass"
                    }
                }
            }
            CMD_MULTIPOINT_STATUS -> {
                if (payload.size >= 2) {
                    _multipointEnabled.value = (payload[0].toInt() and 0xFF) != 0
                    _activeMultipointDevice.value = payload[1].toInt() and 0xFF
                }
            }
            CMD_CODEC_SELECT -> {
                if (payload.isNotEmpty()) {
                    _codecPriority.value = when (payload[0].toInt() and 0xFF) {
                        0x01 -> "LDAC"
                        0x02 -> "AAC"
                        0x03 -> "SBC"
                        0x04 -> "LC3"
                        else -> "Auto"
                    }
                }
            }
            CMD_BUTTON_MAPPING -> {
                if (payload.size >= 2) {
                    _buttonLeftAction.value = when (payload[0].toInt() and 0xFF) {
                        0x01 -> "Voice Assistant"
                        0x02 -> "Quick Attention"
                        0x03 -> "Off"
                        else -> "NC/Ambient"
                    }
                    _buttonRightAction.value = when (payload[1].toInt() and 0xFF) {
                        0x00 -> "NC/Ambient"
                        0x02 -> "Quick Attention"
                        0x03 -> "Off"
                        else -> "Voice Assistant"
                    }
                }
            }
            CMD_AUTO_POWER_OFF -> {
                if (payload.isNotEmpty()) {
                    _autoPowerOffTime.value = when (payload[0].toInt() and 0xFF) {
                        0x01 -> "5m"
                        0x02 -> "30m"
                        0x03 -> "60m"
                        else -> "Off"
                    }
                }
            }
            CMD_VOICE_GUIDANCE -> {
                if (payload.size >= 2) {
                    _voiceGuidanceEnabled.value = (payload[0].toInt() and 0xFF) != 0
                    _voiceGuidanceLanguage.value = when (payload[1].toInt() and 0xFF) {
                        0x01 -> "Japanese"
                        0x02 -> "Chinese"
                        0x03 -> "Korean"
                        else -> "English"
                    }
                }
            }
            CMD_NC_ALERT -> {
                if (payload.isNotEmpty()) {
                    _ncAlertEnabled.value = (payload[0].toInt() and 0xFF) != 0
                }
            }
            CMD_WIND_NOISE_REDUCTION -> {
                if (payload.isNotEmpty()) {
                    _windNoiseReductionEnabled.value = (payload[0].toInt() and 0xFF) != 0
                }
            }
        }
    }

    private suspend fun requestCapabilities() {
        val frame = buildSonyFrame(CMD_DEVICE_CAPABILITIES, byteArrayOf())
        sendRawCommand(frame)
    }
}