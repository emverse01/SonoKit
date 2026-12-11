package com.android.sonokit.driver

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.util.Log
import androidx.lifecycle.Lifecycle
import com.android.sonokit.network.LgSoundbarTcpTransport
import com.android.sonokit.network.Transport
import com.android.sonokit.network.TransportType
import com.android.sonokit.network.ConnectionState
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.nio.charset.StandardCharsets

/**
 * LG Soundbar Driver — TCP 9741 + AES-256-CBC (Temescal protocol).
 * Supports all 23 catalog models with tier-aware capabilities.
 */
class LgSoundbarDriver(
    context: Context,
    override val deviceName: String,
    private val deviceAddress: String, // IP address for LAN transport
    lifecycle: Lifecycle? = null
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "LgSoundbarDriver"
        // Input function indices (from temescal const)
        private const val INPUT_WIFI = 0
        private const val INPUT_BLUETOOTH = 1
        private const val INPUT_PORTABLE = 2
        private const val INPUT_AUX = 3
        private const val INPUT_OPTICAL = 4
        private const val INPUT_CP = 5
        private const val INPUT_HDMI = 6
        private const val INPUT_ARC = 7
        private const val INPUT_SPOTIFY = 8
        private const val INPUT_OPTICAL2 = 9
        private const val INPUT_HDMI2 = 10
        private const val INPUT_HDMI3 = 11
        private const val INPUT_LG_TV = 12
        private const val INPUT_MIC = 13
        private const val INPUT_CHROMECAST = 14
        private const val INPUT_OPTICAL_HDMI_ARC = 15
        private const val INPUT_LG_OPTICAL = 16
        private const val INPUT_FM = 17
        private const val INPUT_USB = 18
        private const val INPUT_USB2 = 19
        private const val INPUT_EARC = 20
    }

    // Transport (LAN Temescal TCP 9741 only applies when deviceAddress is an IP/hostname, not a Bluetooth MAC)
    private val isBluetoothMac: Boolean = BluetoothAdapter.checkBluetoothAddress(deviceAddress) ||
        Regex("^[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}$").matches(deviceAddress.trim())
    private val isLanHost: Boolean = !isBluetoothMac
    private val _transport = LgSoundbarTcpTransport(context, deviceAddress, lifecycle = lifecycle)
    override val transport: Transport
        get() = _transport

    // Model tier & capabilities
    private val capabilities = LgSoundbarModelRegistry.getCapabilities(deviceName)
    private val tier = capabilities.tier

    // State
    private val _volume = MutableStateFlow(50)
    private val _muted = MutableStateFlow(false)
    private val _currentInput = MutableStateFlow("HDMI")
    private val _currentEqPreset = MutableStateFlow("Standard")
    private val _nightMode = MutableStateFlow(false)
    private val _wooferLevel = MutableStateFlow(0)      // -15..+6
    private val _avSync = MutableStateFlow(0)           // 0-300ms
    private val _rearLevel = MutableStateFlow(0)
    private val _topLevel = MutableStateFlow(0)
    private val _centerLevel = MutableStateFlow(0)
    private val _avc = MutableStateFlow(false)
    private val _drc = MutableStateFlow(false)
    private val _neuralX = MutableStateFlow(false)
    private val _autoPower = MutableStateFlow(true)
    private val _autoDisplay = MutableStateFlow(true)
    private val _btStandby = MutableStateFlow(false)
    private val _btRestrict = MutableStateFlow(false)
    private val _sleepTimer = MutableStateFlow(0)       // minutes
    private val _deviceName = MutableStateFlow(deviceName)
    private val _powerOn = MutableStateFlow(true)
    private val _aiCalibrationRunning = MutableStateFlow(false)
    private val _firmwareVersion = MutableStateFlow("Unknown")
    private val _modelName = MutableStateFlow(deviceName)

    // Required AudioDeviceDriver state flows
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(singleBattery = 100))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.PCM_HIRES)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.OFF)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    // Command queue for sequential execution
    private val commandQueue = Channel<Command>(Channel.UNLIMITED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var processorJob: Job? = null

    // Input function names (index -> name)
    private val inputNames = listOf(
        "Wi-Fi", "Bluetooth", "Portable", "Aux", "Optical", "CP", "HDMI", "ARC",
        "Spotify", "Optical2", "HDMI2", "HDMI3", "LG TV", "Mic", "Chromecast",
        "Optical/HDMI ARC", "LG Optical", "FM", "USB", "USB2", "E-ARC"
    )

    // EQ preset names (index -> name)
    private val eqPresets = listOf(
        "Standard", "Bass", "Flat", "Boost", "Treble and Bass", "User", "Music",
        "Cinema", "Night", "News", "Voice", "AI Sound Pro", "Adaptive Sound Control",
        "Movie", "Bass Blast", "Dolby Atmos", "DTS Virtual X", "Bass Boost Plus",
        "DTS X", "Clear Voice", "Sports", "Game"
    )

    init {
        processorJob = scope.launch { commandProcessor() }
        if (isLanHost) {
            // Connect LAN transport only when host is an IP/hostname
            scope.launch { _transport.connect() }
            // Observe transport state
            scope.launch {
                _transport.connectionState.collect { state ->
                    _connectionState.value = state
                    if (state == ConnectionState.CONNECTED) {
                        requestFullState()
                    }
                }
            }
        } else {
            Log.i(TAG, "LG Soundbar '$deviceName' paired via Bluetooth MAC ($deviceAddress); skipping TCP 9741 LAN transport")
        }
    }

    // ===== AudioDeviceDriver Implementation =====

    override val deviceId: String = "lg_soundbar_$deviceAddress"
    override val deviceType: DeviceType = DeviceType.LG

    override val supportedTransports = if (isLanHost) {
        listOf(TransportType.WIFI_LAN)
    } else {
        listOf(TransportType.BLUETOOTH_CLASSIC)
    }

    override suspend fun connect(): Boolean {
        return if (isLanHost) {
            _transport.connect()
        } else {
            _connectionState.value = ConnectionState.CONNECTED
            true
        }
    }

    override suspend fun disconnect() {
        scope.cancel()
        processorJob?.cancel()
        _transport.disconnect()
    }

    // Use default implementations from AudioDeviceDriver for switchTransport and getTransportState

    override suspend fun setAncMode(mode: AncMode): Boolean {
        // Not applicable for soundbars
        return true
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        // Not applicable for soundbars
        return true
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        return _transport.sendCommand(command) != null
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = deviceAddress,
            type = DeviceType.LG,
            serialNumber = _modelName.value,
            firmwareVersion = _firmwareVersion.value,
            supportedAncModes = listOf(AncMode.OFF)
        )
    }

    // ===== LG Soundbar Specific Commands =====

    suspend fun setVolume(level: Int) {
        val clamped = level.coerceIn(0, 100)
        queueCommand(Command.SetVolume(clamped))
    }

    suspend fun setMute(muted: Boolean) {
        queueCommand(Command.SetMute(muted))
    }

    suspend fun setInput(inputName: String) {
        val index = inputNames.indexOf(inputName)
        if (index >= 0) {
            queueCommand(Command.SetInput(index))
        }
    }

    suspend fun setEqPreset(presetName: String) {
        val index = eqPresets.indexOf(presetName)
        if (index >= 0) {
            queueCommand(Command.SetEqPreset(index))
        }
    }

    suspend fun setNightMode(enabled: Boolean) {
        queueCommand(Command.SetNightMode(enabled))
    }

    suspend fun setWooferLevel(level: Int) {
        queueCommand(Command.SetWooferLevel(level.coerceIn(-15, 6)))
    }

    suspend fun setAVSync(ms: Int) {
        queueCommand(Command.SetAVSync(ms.coerceIn(0, 300)))
    }

    suspend fun setRearLevel(level: Int) {
        if (capabilities.supportsRearLevel) {
            queueCommand(Command.SetRearLevel(level.coerceIn(-6, 6)))
        }
    }

    suspend fun setTopLevel(level: Int) {
        if (capabilities.supportsTopLevel) {
            queueCommand(Command.SetTopLevel(level.coerceIn(-6, 6)))
        }
    }

    suspend fun setCenterLevel(level: Int) {
        if (capabilities.supportsCenterLevel) {
            queueCommand(Command.SetCenterLevel(level.coerceIn(-6, 6)))
        }
    }

    suspend fun setAVC(enabled: Boolean) {
        queueCommand(Command.SetAVC(enabled))
    }

    suspend fun setDRC(enabled: Boolean) {
        queueCommand(Command.SetDRC(enabled))
    }

    suspend fun setNeuralX(enabled: Boolean) {
        queueCommand(Command.SetNeuralX(enabled))
    }

    suspend fun setAutoPower(enabled: Boolean) {
        queueCommand(Command.SetAutoPower(enabled))
    }

    suspend fun setAutoDisplay(enabled: Boolean) {
        queueCommand(Command.SetAutoDisplay(enabled))
    }

    suspend fun setBTStandby(enabled: Boolean) {
        queueCommand(Command.SetBTStandby(enabled))
    }

    suspend fun setBTRestrict(enabled: Boolean) {
        queueCommand(Command.SetBTRestrict(enabled))
    }

    suspend fun setSleepTimer(minutes: Int) {
        queueCommand(Command.SetSleepTimer(minutes.coerceIn(0, 480)))
    }

    suspend fun setDeviceName(name: String) {
        queueCommand(Command.SetDeviceName(name))
    }

    suspend fun triggerAIRoomCalibration() {
        if (capabilities.supportsAIRoomCalibration) {
            queueCommand(Command.TriggerAICalibration)
        }
    }

    suspend fun requestFullState() {
        queueCommand(Command.RequestState)
    }

    // ===== State Getters for UI =====

    val volumeFlow: StateFlow<Int> = _volume
    val mutedFlow: StateFlow<Boolean> = _muted
    val currentInputFlow: StateFlow<String> = _currentInput
    val currentEqPresetFlow: StateFlow<String> = _currentEqPreset
    val nightModeFlow: StateFlow<Boolean> = _nightMode
    val wooferLevelFlow: StateFlow<Int> = _wooferLevel
    val avSyncFlow: StateFlow<Int> = _avSync
    val rearLevelFlow: StateFlow<Int> = _rearLevel
    val topLevelFlow: StateFlow<Int> = _topLevel
    val centerLevelFlow: StateFlow<Int> = _centerLevel
    val avcFlow: StateFlow<Boolean> = _avc
    val drcFlow: StateFlow<Boolean> = _drc
    val neuralXFlow: StateFlow<Boolean> = _neuralX
    val autoPowerFlow: StateFlow<Boolean> = _autoPower
    val autoDisplayFlow: StateFlow<Boolean> = _autoDisplay
    val btStandbyFlow: StateFlow<Boolean> = _btStandby
    val btRestrictFlow: StateFlow<Boolean> = _btRestrict
    val sleepTimerFlow: StateFlow<Int> = _sleepTimer
    val deviceNameFlow: StateFlow<String> = _deviceName
    val powerOnFlow: StateFlow<Boolean> = _powerOn
    val aiCalibrationRunningFlow: StateFlow<Boolean> = _aiCalibrationRunning
    val firmwareVersionFlow: StateFlow<String> = _firmwareVersion
    val modelNameFlow: StateFlow<String> = _modelName

    val capabilitiesFlow: StateFlow<LgSoundbarCapabilities> = MutableStateFlow(capabilities).asStateFlow()

    // ===== Command Processor =====

    private sealed class Command {
        data class SetVolume(val level: Int) : Command()
        data class SetMute(val muted: Boolean) : Command()
        data class SetInput(val index: Int) : Command()
        data class SetEqPreset(val index: Int) : Command()
        data class SetNightMode(val enabled: Boolean) : Command()
        data class SetWooferLevel(val level: Int) : Command()
        data class SetAVSync(val ms: Int) : Command()
        data class SetRearLevel(val level: Int) : Command()
        data class SetTopLevel(val level: Int) : Command()
        data class SetCenterLevel(val level: Int) : Command()
        data class SetAVC(val enabled: Boolean) : Command()
        data class SetDRC(val enabled: Boolean) : Command()
        data class SetNeuralX(val enabled: Boolean) : Command()
        data class SetAutoPower(val enabled: Boolean) : Command()
        data class SetAutoDisplay(val enabled: Boolean) : Command()
        data class SetBTStandby(val enabled: Boolean) : Command()
        data class SetBTRestrict(val enabled: Boolean) : Command()
        data class SetSleepTimer(val minutes: Int) : Command()
        data class SetDeviceName(val name: String) : Command()
        object TriggerAICalibration : Command()
        object RequestState : Command()
    }

    private suspend fun queueCommand(cmd: Command) {
        commandQueue.send(cmd)
    }

    private suspend fun commandProcessor() {
        while (true) {
            val result = commandQueue.receiveCatching()
            if (result.isClosed) break
            val cmd = result.getOrNull() ?: continue
            executeCommand(cmd)
        }
    }

    private fun executeCommand(cmd: Command) {
        scope.launch {
            try {
                when (cmd) {
                    is Command.SetVolume -> sendSetCommand("SPK_LIST_VIEW_INFO", "volume", cmd.level)
                    is Command.SetMute -> sendSetCommand("SPK_LIST_VIEW_INFO", "mute", if (cmd.muted) 1 else 0)
                    is Command.SetInput -> sendSetCommand("FUNC_VIEW_INFO", "function", cmd.index)
                    is Command.SetEqPreset -> sendSetCommand("EQ_VIEW_INFO", "eq", cmd.index)
                    is Command.SetNightMode -> sendSetCommand("SETTING_VIEW_INFO", "night_mode", if (cmd.enabled) 1 else 0)
                    is Command.SetWooferLevel -> sendSetCommand("SETTING_VIEW_INFO", "woofer_level", cmd.level)
                    is Command.SetAVSync -> sendSetCommand("SETTING_VIEW_INFO", "av_sync", cmd.ms)
                    is Command.SetRearLevel -> sendSetCommand("SETTING_VIEW_INFO", "rear_level", cmd.level)
                    is Command.SetTopLevel -> sendSetCommand("SETTING_VIEW_INFO", "top_level", cmd.level)
                    is Command.SetCenterLevel -> sendSetCommand("SETTING_VIEW_INFO", "center_level", cmd.level)
                    is Command.SetAVC -> sendSetCommand("SETTING_VIEW_INFO", "avc", if (cmd.enabled) 1 else 0)
                    is Command.SetDRC -> sendSetCommand("SETTING_VIEW_INFO", "drc", if (cmd.enabled) 1 else 0)
                    is Command.SetNeuralX -> sendSetCommand("SETTING_VIEW_INFO", "neuralx", if (cmd.enabled) 1 else 0)
                    is Command.SetAutoPower -> sendSetCommand("SETTING_VIEW_INFO", "auto_power", if (cmd.enabled) 1 else 0)
                    is Command.SetAutoDisplay -> sendSetCommand("SETTING_VIEW_INFO", "auto_display", if (cmd.enabled) 1 else 0)
                    is Command.SetBTStandby -> sendSetCommand("SETTING_VIEW_INFO", "bt_standby", if (cmd.enabled) 1 else 0)
                    is Command.SetBTRestrict -> sendSetCommand("SETTING_VIEW_INFO", "bt_restrict", if (cmd.enabled) 1 else 0)
                    is Command.SetSleepTimer -> sendSetCommand("SETTING_VIEW_INFO", "sleep_time", cmd.minutes)
                    is Command.SetDeviceName -> sendSetCommand("SETTING_VIEW_INFO", "name", cmd.name)
                    is Command.TriggerAICalibration -> sendSetCommand("C4A_SETTING_INFO", "calibration", 1)
                    is Command.RequestState -> requestAllState()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Command execution failed", e)
            }
        }
    }

    private suspend fun sendSetCommand(msgType: String, key: String, value: Any) {
        val json = JSONObject().apply {
            put("cmd", "set")
            put("msg", msgType)
            put("data", JSONObject().put(key, value))
        }.toString()
        _transport.sendCommand(json.toByteArray(StandardCharsets.UTF_8))
        // Small delay to avoid flooding
        delay(50)
    }

    private suspend fun requestAllState() {
        listOf("SPK_LIST_VIEW_INFO", "EQ_VIEW_INFO", "FUNC_VIEW_INFO", "SETTING_VIEW_INFO", "PRODUCT_INFO", "BUILD_INFO_DEV")
            .forEach { type ->
                val json = JSONObject().apply {
                    put("cmd", "get")
                    put("msg", type)
                }.toString()
                _transport.sendCommand(json.toByteArray(StandardCharsets.UTF_8))
                delay(30)
            }
    }

    // ===== Response Handling =====

    /**
     * Call this from transport when responses arrive.
     * In a full implementation, this would be wired via callback.
     */
    fun handleResponse(jsonString: String) {
        scope.launch {
            try {
                val json = JSONObject(jsonString)
                val msg = json.optString("msg", "")
                val data = json.optJSONObject("data")

                when (msg) {
                    "SPK_LIST_VIEW_INFO" -> parseSpeakerInfo(data)
                    "EQ_VIEW_INFO" -> parseEqInfo(data)
                    "FUNC_VIEW_INFO" -> parseFuncInfo(data)
                    "SETTING_VIEW_INFO" -> parseSettingInfo(data)
                    "PRODUCT_INFO" -> parseProductInfo(data)
                    "BUILD_INFO_DEV" -> parseBuildInfo(data)
                    "C4A_SETTING_INFO" -> parseCalibrationInfo(data)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse response: $jsonString", e)
            }
        }
    }

    private fun parseSpeakerInfo(data: JSONObject?) {
        data?.let {
            _volume.value = it.optInt("volume", _volume.value)
            _muted.value = it.optInt("mute", 0) == 1
            _wooferLevel.value = it.optInt("woofer_level", _wooferLevel.value)
            if (capabilities.supportsRearLevel) {
                _rearLevel.value = it.optInt("rear_level", _rearLevel.value)
            }
        }
    }

    private fun parseEqInfo(data: JSONObject?) {
        data?.let {
            val eqIndex = it.optInt("eq", 0)
            if (eqIndex in eqPresets.indices) {
                _currentEqPreset.value = eqPresets[eqIndex]
            }
        }
    }

    private fun parseFuncInfo(data: JSONObject?) {
        data?.let {
            val funcIndex = it.optInt("function", 0)
            if (funcIndex in inputNames.indices) {
                _currentInput.value = inputNames[funcIndex]
            }
        }
    }

    private fun parseSettingInfo(data: JSONObject?) {
        data?.let {
            _nightMode.value = it.optInt("night_mode", 0) == 1
            _avSync.value = it.optInt("av_sync", _avSync.value)
            _avc.value = it.optInt("avc", 0) == 1
            _drc.value = it.optInt("drc", 0) == 1
            _neuralX.value = it.optInt("neuralx", 0) == 1
            _autoPower.value = it.optInt("auto_power", 1) == 1
            _autoDisplay.value = it.optInt("auto_display", 1) == 1
            _btStandby.value = it.optInt("bt_standby", 0) == 1
            _btRestrict.value = it.optInt("bt_restrict", 0) == 1
            _sleepTimer.value = it.optInt("sleep_time", _sleepTimer.value)
            _deviceName.value = it.optString("name", _deviceName.value)
            if (capabilities.supportsTopLevel) {
                _topLevel.value = it.optInt("top_level", _topLevel.value)
            }
            if (capabilities.supportsCenterLevel) {
                _centerLevel.value = it.optInt("center_level", _centerLevel.value)
            }
        }
    }

    private fun parseProductInfo(data: JSONObject?) {
        data?.let {
            _modelName.value = it.optString("model_name", _modelName.value)
            _firmwareVersion.value = it.optString("sw_version", _firmwareVersion.value)
        }
    }

    private fun parseBuildInfo(data: JSONObject?) {
        data?.let {
            _firmwareVersion.value = it.optString("build_version", _firmwareVersion.value)
        }
    }

    private fun parseCalibrationInfo(data: JSONObject?) {
        data?.let {
            val running = it.optInt("calibration_running", 0) == 1
            _aiCalibrationRunning.value = running
        }
    }
}