package com.android.sonokit.driver

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.util.Log
import com.android.sonokit.network.Transport
import com.android.sonokit.network.TransportType
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.network.WiredTransport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WiredAudioDriver(
    private val context: Context,
    override val deviceId: String = "wired_default",
    override val deviceName: String = "Wired Headset / USB DAC"
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "WiredAudioDriver"
    }

    override val deviceType: DeviceType = DeviceType.WIRED

    // Transport abstraction - wired has no transport
    override val transport: Transport = WiredTransport()
    override val supportedTransports = listOf<TransportType>()

    private val _connectionState = MutableStateFlow(ConnectionState.CONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(singleBattery = 100))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.PCM_HIRES)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.OFF)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    init {
        detectWiredAudioState()
    }

    private fun detectWiredAudioState() {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audioManager != null) {
                val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                val isWired = devices.any { device ->
                    device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    device.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    device.type == AudioDeviceInfo.TYPE_USB_DEVICE
                }
                _connectionState.value = if (isWired) ConnectionState.CONNECTED else ConnectionState.DISCONNECTED
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting wired audio state: ${e.message}")
        }
    }

    override suspend fun connect(): Boolean {
        detectWiredAudioState()
        return _connectionState.value == ConnectionState.CONNECTED
    }

    override suspend fun disconnect() {
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun setAncMode(ancMode: AncMode): Boolean {
        _currentAncMode.value = AncMode.OFF
        return false
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        _spatialAudioEnabled.value = enabled
        return true
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        return false
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = "WIRED_00:00:00:00",
            type = DeviceType.WIRED,
            serialNumber = "WIRED-DAC-01",
            firmwareVersion = "Direct PCM / USB Audio 2.0",
            supportedAncModes = listOf(AncMode.OFF)
        )
    }
}
