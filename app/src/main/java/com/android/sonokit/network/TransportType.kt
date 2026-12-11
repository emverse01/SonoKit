package com.android.sonokit.network

/**
 * Transport abstraction for device communication.
 * Supports both Bluetooth (local) and WiFi/LAN (local network) transports.
 */
enum class TransportType(
    val displayName: String,
    val requiresInternet: Boolean = false,
    val typicalLatencyMs: Int
) {
    BLUETOOTH_CLASSIC("Bluetooth Classic (RFCOMM)", false, 20),
    BLUETOOTH_LE("Bluetooth LE (GATT)", false, 50),
    WIFI_LAN("WiFi / LAN (mDNS + HTTP)", false, 100),
    CLOUD("Cloud API (Internet)", true, 1000)
}

sealed interface Transport {
    val type: TransportType
    val isConnected: Boolean
    val deviceAddress: String  // MAC for BT, IP for LAN, deviceId for cloud

    suspend fun connect(): Boolean
    suspend fun disconnect()
    suspend fun sendCommand(command: ByteArray): ByteArray?
    suspend fun sendCommandAsync(command: ByteArray)

    val connectionState: kotlinx.coroutines.flow.StateFlow<ConnectionState>
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR,
    RECONNECTING
}

/**
 * Capability flags for each transport type
 */
data class TransportCapabilities(
    val supportsRealTimeControl: Boolean = true,
    val supportsFirmwareUpdate: Boolean = false,
    val supportsBatteryQuery: Boolean = true,
    val supportsANCControl: Boolean = true,
    val supportsEQControl: Boolean = true,
    val supportsSpatialAudio: Boolean = false,
    val maxPayloadSize: Int = 512,
    val requiresPairing: Boolean = true
) {
    companion object {
        val BLUETOOTH_CLASSIC = TransportCapabilities(
            supportsRealTimeControl = true,
            supportsFirmwareUpdate = true,
            maxPayloadSize = 1024,
            requiresPairing = true
        )
        val BLUETOOTH_LE = TransportCapabilities(
            supportsRealTimeControl = true,
            supportsFirmwareUpdate = true,
            maxPayloadSize = 512,
            requiresPairing = true
        )
        val WIFI_LAN = TransportCapabilities(
            supportsRealTimeControl = true,
            supportsFirmwareUpdate = true,
            maxPayloadSize = 8192,
            requiresPairing = false  // Local network, no BT pairing
        )
        val CLOUD = TransportCapabilities(
            supportsRealTimeControl = false,
            supportsFirmwareUpdate = true,
            maxPayloadSize = 16384,
            requiresPairing = false  // Account linking instead
        )
    }
}