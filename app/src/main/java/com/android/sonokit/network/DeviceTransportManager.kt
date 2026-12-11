package com.android.sonokit.network

import android.content.Context
import android.util.Log
import com.android.sonokit.driver.AudioDeviceDriver
import com.android.sonokit.driver.DeviceType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Unified transport manager that handles multiple transport types
 * and automatically selects the best available transport for a device.
 */
class DeviceTransportManager(private val context: Context) {

    private val TAG = "DeviceTransportManager"

    // Transport instances
    private val bluetoothClassicTransports = mutableMapOf<String, BluetoothClassicTransport>()
    private val bluetoothLeTransports = mutableMapOf<String, BluetoothLeTransport>()
    private val lanTransports = mutableMapOf<String, LanTransport>()
    private val cloudTransports = mutableMapOf<String, CloudTransport>()

    // Active transport per device
    private val activeTransports = mutableMapOf<String, Transport>()

    // State
    private val _transportStates = MutableStateFlow<Map<String, TransportState>>(emptyMap())
    val transportStates: StateFlow<Map<String, TransportState>> = _transportStates

    data class TransportState(
        val deviceId: String,
        val availableTransports: List<TransportType>,
        val activeTransport: TransportType?,
        val connectionState: ConnectionState
    )

    /**
     * Register a device with its supported transports
     */
    fun registerDevice(
        deviceId: String,
        bluetoothMac: String? = null,
        lanIp: String? = null,
        lanPort: Int = 8080,
        deviceType: DeviceType
    ) {
        // Determine available transports based on device type and connection info
        val available = mutableListOf<TransportType>()

        // Bluetooth Classic - for Sony, Apple, some Bose
        if (bluetoothMac != null && supportsBluetoothClassic(deviceType)) {
            available.add(TransportType.BLUETOOTH_CLASSIC)
            bluetoothClassicTransports[deviceId] = BluetoothClassicTransport(context, bluetoothMac)
        }

        // Bluetooth LE - for Samsung, Bose, Sennheiser, Nothing, etc.
        if (bluetoothMac != null && supportsBluetoothLe(deviceType)) {
            available.add(TransportType.BLUETOOTH_LE)
            bluetoothLeTransports[deviceId] = BluetoothLeTransport(context, bluetoothMac)
        }

        // LAN - for LG Soundbars, Sony Audio Control, Denon, Yamaha, etc.
        if (lanIp != null && supportsLan(deviceType)) {
            available.add(TransportType.WIFI_LAN)
            val transport = when (deviceType) {
                DeviceType.LG -> LgSoundbarLanTransport(context)
                DeviceType.SONY_MDR -> SonyAudioControlLanTransport(context)
                else -> LanTransport(context)
            }
            transport.setTargetDevice(java.net.InetAddress.getByName(lanIp), lanPort, deviceId)
            lanTransports[deviceId] = transport
        }

        // Cloud - for SmartThings, ThinQ (if user links account)
        if (supportsCloud(deviceType)) {
            available.add(TransportType.CLOUD)
            cloudTransports[deviceId] = CloudTransport(deviceType)
        }

        updateTransportState(deviceId, available, null)
    }

    /**
     * Connect using the best available transport (priority: BT Classic > BT LE > LAN > Cloud)
     */
    suspend fun connect(deviceId: String): Boolean {
        val transports = getAvailableTransports(deviceId)
        val priorityOrder = listOf(
            TransportType.BLUETOOTH_CLASSIC,
            TransportType.BLUETOOTH_LE,
            TransportType.WIFI_LAN,
            TransportType.CLOUD
        )

        for (transportType in priorityOrder) {
            if (transportType in transports) {
                val transport = getTransport(deviceId, transportType)
                if (transport != null) {
                    activeTransports[deviceId] = transport
                    updateTransportState(deviceId, transports, transportType)

                    val connected = transport.connect()
                    if (connected) {
                        Log.i(TAG, "Connected $deviceId via $transportType")
                        updateTransportState(deviceId, transports, transportType)
                        return true
                    } else {
                        Log.w(TAG, "Failed to connect $deviceId via $transportType, trying next")
                    }
                }
            }
        }

        Log.e(TAG, "All transports failed for $deviceId")
        return false
    }

    /**
     * Send command using active transport with automatic fallback
     */
    suspend fun sendCommand(deviceId: String, command: ByteArray): ByteArray? {
        var transport = activeTransports[deviceId]

        // Try active transport first
        transport?.let {
            val result = it.sendCommand(command)
            if (result != null) return result
            Log.w(TAG, "Active transport failed, attempting fallback")
        }

        // Fallback to other available transports
        val available = getAvailableTransports(deviceId)
        for (transportType in available) {
            if (transportType == activeTransports[deviceId]?.type) continue

            val fallbackTransport = getTransport(deviceId, transportType)
            fallbackTransport?.let {
                val connected = it.connect()
                if (connected) {
                    val result = it.sendCommand(command)
                    if (result != null) {
                        activeTransports[deviceId] = it
                        updateTransportState(deviceId, available, transportType)
                        return result
                    }
                }
            }
        }

        return null
    }

    suspend fun disconnect(deviceId: String) {
        activeTransports[deviceId]?.disconnect()
        activeTransports.remove(deviceId)
        updateTransportState(deviceId, getAvailableTransports(deviceId), null)
    }

    fun getActiveTransport(deviceId: String): Transport? = activeTransports[deviceId]

    private fun getAvailableTransports(deviceId: String): List<TransportType> {
        return mutableListOf<TransportType>().apply {
            if (bluetoothClassicTransports.containsKey(deviceId)) add(TransportType.BLUETOOTH_CLASSIC)
            if (bluetoothLeTransports.containsKey(deviceId)) add(TransportType.BLUETOOTH_LE)
            if (lanTransports.containsKey(deviceId)) add(TransportType.WIFI_LAN)
            if (cloudTransports.containsKey(deviceId)) add(TransportType.CLOUD)
        }
    }

    private fun getTransport(deviceId: String, type: TransportType): Transport? = when (type) {
        TransportType.BLUETOOTH_CLASSIC -> bluetoothClassicTransports[deviceId]
        TransportType.BLUETOOTH_LE -> bluetoothLeTransports[deviceId]
        TransportType.WIFI_LAN -> lanTransports[deviceId]
        TransportType.CLOUD -> cloudTransports[deviceId]
    }

    private fun updateTransportState(deviceId: String, available: List<TransportType>, active: TransportType?) {
        val state = activeTransports[deviceId]?.connectionState?.value ?: ConnectionState.DISCONNECTED
        val newState = TransportState(deviceId, available, active, state)
        _transportStates.value = _transportStates.value + (deviceId to newState)
    }

    // Device type transport support matrix
    private fun supportsBluetoothClassic(type: DeviceType): Boolean = when (type) {
        DeviceType.SONY_MDR, DeviceType.AIRPODS4 -> true
        else -> false
    }

    private fun supportsBluetoothLe(type: DeviceType): Boolean = when (type) {
        DeviceType.SAMSUNG, DeviceType.BOSE, DeviceType.SENNHEISER,
        DeviceType.NOTHING_CMF, DeviceType.SOUNDCORE, DeviceType.JBL_HARMAN,
        DeviceType.ONEPLUS_OPPO, DeviceType.REALME -> true
        else -> false
    }

    private fun supportsLan(type: DeviceType): Boolean = when (type) {
        DeviceType.LG, DeviceType.SONY_MDR -> true  // Sony has both BT and LAN
        else -> false
    }

    private fun supportsCloud(type: DeviceType): Boolean = when (type) {
        DeviceType.SAMSUNG, DeviceType.LG -> true  // SmartThings, ThinQ
        else -> false
    }
}

/**
 * Bluetooth Classic transport wrapper (for existing Sony/Apple drivers)
 */
open class BluetoothClassicTransport(
    private val context: Context,
    private val macAddress: String
) : Transport {
    private val TAG = "BtClassicTransport"
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()
    override val type = TransportType.BLUETOOTH_CLASSIC
    override val deviceAddress = macAddress
    override val isConnected = false

    override suspend fun connect(): Boolean = false  // Implemented by actual drivers
    override suspend fun disconnect() {}
    override suspend fun sendCommand(command: ByteArray): ByteArray? = null
    override suspend fun sendCommandAsync(command: ByteArray) {}
}

/**
 * Bluetooth LE transport wrapper
 */
class BluetoothLeTransport(
    private val context: Context,
    private val macAddress: String
) : Transport {
    private val TAG = "BtLeTransport"
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.DISCONNECTED)
    override val connectionState = _connectionState.asStateFlow()
    override val type = TransportType.BLUETOOTH_LE
    override val deviceAddress = macAddress
    override val isConnected = false

    override suspend fun connect(): Boolean = false
    override suspend fun disconnect() {}
    override suspend fun sendCommand(command: ByteArray): ByteArray? = null
    override suspend fun sendCommandAsync(command: ByteArray) {}
}

/**
 * Cloud transport wrapper
 */
class CloudTransport(private val deviceType: DeviceType) : Transport {
    private val TAG = "CloudTransport"
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.DISCONNECTED)
    override val connectionState = _connectionState.asStateFlow()
    override val type = TransportType.CLOUD
    override val deviceAddress = deviceType.name
    override val isConnected = false

    override suspend fun connect(): Boolean = false
    override suspend fun disconnect() {}
    override suspend fun sendCommand(command: ByteArray): ByteArray? = null
    override suspend fun sendCommandAsync(command: ByteArray) {}
}

/**
 * Wired transport - for wired headsets/USB DACs
 */
class WiredTransport : Transport {
    override val type = TransportType.BLUETOOTH_CLASSIC
    override val deviceAddress = "wired"
    override val isConnected = true
    override val connectionState = MutableStateFlow(ConnectionState.CONNECTED).asStateFlow()
    override suspend fun connect() = true
    override suspend fun disconnect() {}
    override suspend fun sendCommand(command: ByteArray) = null
    override suspend fun sendCommandAsync(command: ByteArray) {}
}