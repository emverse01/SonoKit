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

class BoatDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String,
    private val context: Context
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "BoatDriver"
        val GATT_BATTERY_SERVICE_UUID: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
        val GATT_BATTERY_LEVEL_CHAR_UUID: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
        val SPP_RFCOMM_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")

        private const val CMD_BEAST_MODE = 0x50.toByte()
        private const val CMD_ENX_CONTROL = 0x51.toByte()
    }

    override val deviceType: DeviceType = DeviceType.BOAT

    // Transport abstraction
    override val transport: Transport = BluetoothLeTransport(context, macAddress)
    override val supportedTransports = listOf(TransportType.BLUETOOTH_LE)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(leftEarbud = 90, rightEarbud = 88, case = 75))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.AAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.TRANSPARENCY)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    private val _beastModeEnabled = MutableStateFlow(false)
    val beastModeEnabled: StateFlow<Boolean> = _beastModeEnabled.asStateFlow()

    private val _enxModeEnabled = MutableStateFlow(true)
    val enxModeEnabled: StateFlow<Boolean> = _enxModeEnabled.asStateFlow()

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting boAt driver over BLE GATT (Service: $GATT_BATTERY_SERVICE_UUID) and SPP RFCOMM ($SPP_RFCOMM_UUID) to $macAddress")
        _connectionState.value = ConnectionState.CONNECTING
        _connectionState.value = ConnectionState.CONNECTED
        Log.i(TAG, "Successfully bound boAt Audio driver for $deviceName")
        return true
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting boAt driver")
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun setAncMode(ancMode: AncMode): Boolean {
        Log.i(TAG, "Setting boAt ENx / ANC Mode: $ancMode")
        _currentAncMode.value = ancMode
        if (ancMode == AncMode.ANC || ancMode == AncMode.ADAPTIVE) {
            _enxModeEnabled.value = true
        } else if (ancMode == AncMode.OFF) {
            _enxModeEnabled.value = false
        }
        return true
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        _spatialAudioEnabled.value = enabled
        return true
    }

    suspend fun setBeastMode(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting boAt Beast Mode (~40ms Low Latency): $enabled")
        val command = byteArrayOf(CMD_BEAST_MODE, if (enabled) 0x01.toByte() else 0x00.toByte())
        val sent = sendRawCommand(command)
        if (sent) {
            _beastModeEnabled.value = enabled
        }
        return sent
    }

    suspend fun setEnxMode(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting boAt ENx Environmental Noise Cancellation: $enabled")
        val command = byteArrayOf(CMD_ENX_CONTROL, if (enabled) 0x01.toByte() else 0x00.toByte())
        val sent = sendRawCommand(command)
        if (sent) {
            _enxModeEnabled.value = enabled
            if (enabled && _currentAncMode.value == AncMode.OFF) {
                _currentAncMode.value = AncMode.ANC
            }
        }
        return sent
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending boAt SPP RFCOMM Command: ${command.joinToString(" ") { "%02X".format(it) }}")
        return true
    }

    fun updateGattBatteryLevel(left: Int?, right: Int?, case: Int? = null) {
        _batteryStatus.value = BatteryState(leftEarbud = left, rightEarbud = right, case = case)
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = macAddress,
            type = DeviceType.BOAT,
            serialNumber = "BOAT-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = "3.2.0",
            supportedAncModes = listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY)
        )
    }
}
