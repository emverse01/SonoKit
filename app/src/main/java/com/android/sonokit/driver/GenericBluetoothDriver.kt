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

class GenericBluetoothDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String,
    private val context: Context,
    initialCodec: CodecType = CodecType.AAC
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "GenericBtDriver"
    }

    override val deviceType: DeviceType = DeviceType.GENERIC_BLUETOOTH

    // Transport abstraction
    override val transport: Transport = BluetoothLeTransport(context, macAddress)
    override val supportedTransports = listOf(TransportType.BLUETOOTH_LE)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(singleBattery = 75))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(initialCodec)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.OFF)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting Generic Bluetooth Driver (A2DP/HFP) to $macAddress")
        _connectionState.value = ConnectionState.CONNECTING
        _connectionState.value = ConnectionState.CONNECTED
        return true
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting Generic Bluetooth Driver")
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun setAncMode(ancMode: AncMode): Boolean {
        Log.w(TAG, "Generic Bluetooth driver does not support custom ANC commands")
        _currentAncMode.value = AncMode.OFF
        return false
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        _spatialAudioEnabled.value = enabled
        return true
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        Log.d(TAG, "Generic BT raw command pass-through: ${command.size} bytes")
        return true
    }

    fun updateCodec(codec: CodecType) {
        _currentCodec.value = codec
    }

    fun updateBattery(level: Int) {
        _batteryStatus.value = BatteryState(singleBattery = level)
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = macAddress,
            type = DeviceType.GENERIC_BLUETOOTH,
            serialNumber = "BT-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = "1.0",
            supportedAncModes = listOf(AncMode.OFF)
        )
    }
}
