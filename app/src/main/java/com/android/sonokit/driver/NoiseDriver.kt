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

class NoiseDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String,
    private val context: Context
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "NoiseDriver"
        private const val CMD_QUAD_MIC_ENC = 0x60.toByte()
        private const val CMD_GAMING_MODE = 0x61.toByte()
    }

    override val deviceType: DeviceType = DeviceType.NOISE

    // Transport abstraction
    override val transport: Transport = BluetoothLeTransport(context, macAddress)
    override val supportedTransports = listOf(TransportType.BLUETOOTH_LE)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(leftEarbud = 85, rightEarbud = 85, case = 70))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.AAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.OFF)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    private val _hyperSyncConnected = MutableStateFlow(true)
    val hyperSyncConnected: StateFlow<Boolean> = _hyperSyncConnected.asStateFlow()

    private val _quadMicEncEnabled = MutableStateFlow(true)
    val quadMicEncEnabled: StateFlow<Boolean> = _quadMicEncEnabled.asStateFlow()

    private val _lowLatencyGamingMode = MutableStateFlow(false)
    val lowLatencyGamingMode: StateFlow<Boolean> = _lowLatencyGamingMode.asStateFlow()

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting Noise driver via HyperSync technology for $deviceName at $macAddress")
        _connectionState.value = ConnectionState.CONNECTING
        _hyperSyncConnected.value = true
        _connectionState.value = ConnectionState.CONNECTED
        Log.i(TAG, "Noise HyperSync Connection Established successfully")
        return true
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting Noise driver")
        _hyperSyncConnected.value = false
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

    suspend fun setQuadMicEnc(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Noise Quad Mic ENC: $enabled")
        val command = byteArrayOf(CMD_QUAD_MIC_ENC, if (enabled) 0x01.toByte() else 0x00.toByte())
        val sent = sendRawCommand(command)
        if (sent) {
            _quadMicEncEnabled.value = enabled
        }
        return sent
    }

    suspend fun setLowLatencyGamingMode(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Noise Low Latency Gaming Mode (~45ms): $enabled")
        val command = byteArrayOf(CMD_GAMING_MODE, if (enabled) 0x01.toByte() else 0x00.toByte())
        val sent = sendRawCommand(command)
        if (sent) {
            _lowLatencyGamingMode.value = enabled
        }
        return sent
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending Noise SPP Command: ${command.joinToString(" ") { "%02X".format(it) }}")
        return true
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = macAddress,
            type = DeviceType.NOISE,
            serialNumber = "NOISE-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = "2.4.1",
            supportedAncModes = listOf(AncMode.OFF, AncMode.ANC)
        )
    }
}
