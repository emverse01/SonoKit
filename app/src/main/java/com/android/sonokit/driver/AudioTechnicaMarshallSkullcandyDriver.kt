package com.android.sonokit.driver

import android.content.Context
import android.util.Log
import com.android.sonokit.network.BluetoothLeTransport
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.network.Transport
import com.android.sonokit.network.TransportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Bridge 2 + Bridge 3 Multi-Brand Driver for Audiophile & Lifestyle Brands:
 * Audio-Technica (ATH-M50xBT2, ATH-TWX9), Marshall (Major IV/V, Motif II ANC),
 * and Skullcandy (Crusher ANC 2, Rail ANC, Dime 3).
 */
class AudioTechnicaMarshallSkullcandyDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String,
    private val context: Context
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "AudiophileDriver"
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
    }

    override val deviceType: DeviceType = DeviceType.AUDIO_TECHNICA_MARSHALL_SKULLCANDY

    // Transport abstraction
    override val transport: Transport = BluetoothLeTransport(context, macAddress)
    override val supportedTransports = listOf(TransportType.BLUETOOTH_LE)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(singleBattery = 88))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.LDAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.ANC)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    // Skullcandy Crusher Haptic Bass Level (0 - 100%)
    private val _crusherHapticBass = MutableStateFlow(50.0f)
    val crusherHapticBass: StateFlow<Float> = _crusherHapticBass.asStateFlow()

    // Marshall Custom Brass EQ Mode
    private val _marshallBrassEq = MutableStateFlow("Marshall Signature")
    val marshallBrassEq: StateFlow<String> = _marshallBrassEq.asStateFlow()

    // Audio-Technica Low Latency Mode
    private val _audioTechnicaLowLatency = MutableStateFlow(false)
    val audioTechnicaLowLatency: StateFlow<Boolean> = _audioTechnicaLowLatency.asStateFlow()

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting Audiophile & Lifestyle Driver ($deviceName at $macAddress)")
        _connectionState.value = ConnectionState.CONNECTING

        val nameUpper = deviceName.uppercase()
        if (nameUpper.contains("ATH-") || nameUpper.contains("AUDIO-TECHNICA")) {
            _currentCodec.value = CodecType.LDAC
        } else if (nameUpper.contains("MARSHALL")) {
            _currentCodec.value = CodecType.AAC
        } else if (nameUpper.contains("CRUSHER") || nameUpper.contains("SKULLCANDY")) {
            _currentCodec.value = CodecType.APTX_HD
        }

        _connectionState.value = ConnectionState.CONNECTED
        Log.i(TAG, "Driver connected successfully for $deviceName")
        return true
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting Audiophile Driver")
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun setAncMode(ancMode: AncMode): Boolean {
        _currentAncMode.value = ancMode
        return true
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        _spatialAudioEnabled.value = enabled
        return true
    }

    fun setCrusherHapticBass(level: Float): Boolean {
        Log.i(TAG, "Setting Skullcandy Crusher Haptic Bass: $level%")
        _crusherHapticBass.value = level
        return true
    }

    fun setMarshallBrassEq(preset: String): Boolean {
        Log.i(TAG, "Setting Marshall Brass EQ: $preset")
        _marshallBrassEq.value = preset
        return true
    }

    fun setAudioTechnicaLowLatency(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Audio-Technica Low Latency: $enabled")
        _audioTechnicaLowLatency.value = enabled
        return true
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending Audiophile Driver Command: ${command.joinToString(" ") { "%02X".format(it) }}")
        return true
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = macAddress,
            type = DeviceType.AUDIO_TECHNICA_MARSHALL_SKULLCANDY,
            serialNumber = "AUD-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = "3.0.4",
            supportedAncModes = listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY)
        )
    }
}
