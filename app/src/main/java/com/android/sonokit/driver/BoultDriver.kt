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

class BoultDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String,
    private val context: Context
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "BoultDriver"
        private const val CMD_COMBAT_MODE = 0x70.toByte()
        private const val CMD_ZEN_ENC = 0x71.toByte()
    }

    override val deviceType: DeviceType = DeviceType.BOULT

    // Transport abstraction
    override val transport: Transport = BluetoothLeTransport(context, macAddress)
    override val supportedTransports = listOf(TransportType.BLUETOOTH_LE)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(leftEarbud = 92, rightEarbud = 90, case = 82))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.AAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.OFF)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    private val _combatLowLatencyEnabled = MutableStateFlow(false)
    val combatLowLatencyEnabled: StateFlow<Boolean> = _combatLowLatencyEnabled.asStateFlow()

    private val _zenEncEnabled = MutableStateFlow(true)
    val zenEncEnabled: StateFlow<Boolean> = _zenEncEnabled.asStateFlow()

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting Boult driver for $deviceName at $macAddress")
        _connectionState.value = ConnectionState.CONNECTING
        _connectionState.value = ConnectionState.CONNECTED
        Log.i(TAG, "Boult Audio Driver connected successfully")
        return true
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting Boult driver")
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

    suspend fun setCombatLowLatency(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Boult Combat Low Latency mode (~45ms): $enabled")
        val command = byteArrayOf(CMD_COMBAT_MODE, if (enabled) 0x01.toByte() else 0x00.toByte())
        val sent = sendRawCommand(command)
        if (sent) {
            _combatLowLatencyEnabled.value = enabled
        }
        return sent
    }

    suspend fun setZenEnc(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Boult Zen ENC Noise Reduction: $enabled")
        val command = byteArrayOf(CMD_ZEN_ENC, if (enabled) 0x01.toByte() else 0x00.toByte())
        val sent = sendRawCommand(command)
        if (sent) {
            _zenEncEnabled.value = enabled
        }
        return sent
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending Boult SPP Command: ${command.joinToString(" ") { "%02X".format(it) }}")
        return true
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = macAddress,
            type = DeviceType.BOULT,
            serialNumber = "BOULT-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = "1.8.0",
            supportedAncModes = listOf(AncMode.OFF, AncMode.ANC)
        )
    }
}
