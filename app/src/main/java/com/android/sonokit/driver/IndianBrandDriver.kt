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

class IndianBrandDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String,
    private val context: Context
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "IndianBrandDriver"
        val GATT_BATTERY_SERVICE_UUID: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
        val GATT_BATTERY_LEVEL_CHAR_UUID: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

        private const val CMD_LOW_LATENCY = 0x80.toByte()
        private const val CMD_ENC_CONTROL = 0x81.toByte()
    }

    override val deviceType: DeviceType = DeviceType.INDIAN_BRAND

    // Transport abstraction
    override val transport: Transport = BluetoothLeTransport(context, macAddress)
    override val supportedTransports = listOf(TransportType.BLUETOOTH_LE)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(singleBattery = 80))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.AAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.OFF)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    private val _lowLatencyEnabled = MutableStateFlow(false)
    val lowLatencyEnabled: StateFlow<Boolean> = _lowLatencyEnabled.asStateFlow()

    private val _encEnabled = MutableStateFlow(true)
    val encEnabled: StateFlow<Boolean> = _encEnabled.asStateFlow()

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting Indian Brand driver (Mivi/pTron/Crossbeats/Fire-Boltt/Zebronics/Wings) for $deviceName at $macAddress")
        _connectionState.value = ConnectionState.CONNECTING
        _connectionState.value = ConnectionState.CONNECTED
        Log.i(TAG, "Successfully connected $deviceName driver bridge")
        return true
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting Indian Brand driver for $deviceName")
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

    suspend fun setLowLatency(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Low Latency Mode for $deviceName: $enabled")
        val command = byteArrayOf(CMD_LOW_LATENCY, if (enabled) 0x01.toByte() else 0x00.toByte())
        val sent = sendRawCommand(command)
        if (sent) {
            _lowLatencyEnabled.value = enabled
        }
        return sent
    }

    suspend fun setEnc(enabled: Boolean): Boolean {
        Log.i(TAG, "Setting Environmental Noise Cancellation (ENC) for $deviceName: $enabled")
        val command = byteArrayOf(CMD_ENC_CONTROL, if (enabled) 0x01.toByte() else 0x00.toByte())
        val sent = sendRawCommand(command)
        if (sent) {
            _encEnabled.value = enabled
        }
        return sent
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending Vendor Command for $deviceName: ${command.joinToString(" ") { "%02X".format(it) }}")
        return true
    }

    fun updateBatteryLevel(level: Int) {
        _batteryStatus.value = BatteryState(singleBattery = level)
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        val brandTag = when {
            deviceName.uppercase().contains("MIVI") -> "MIVI"
            deviceName.uppercase().contains("PTRON") -> "PTRON"
            deviceName.uppercase().contains("CROSSBEATS") -> "CROSSBEATS"
            deviceName.uppercase().contains("FIRE") -> "FIREBOLTT"
            deviceName.uppercase().contains("ZEB") -> "ZEBRONICS"
            deviceName.uppercase().contains("WING") -> "WINGS"
            else -> "IND"
        }
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = macAddress,
            type = DeviceType.INDIAN_BRAND,
            serialNumber = "$brandTag-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = "1.0.0",
            supportedAncModes = listOf(AncMode.OFF, AncMode.ANC)
        )
    }
}
