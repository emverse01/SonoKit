package com.android.sonokit.driver

import com.android.sonokit.network.Transport
import com.android.sonokit.network.TransportType
import com.android.sonokit.network.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface AudioDeviceDriver {
    val deviceId: String
    val deviceName: String
    val deviceType: DeviceType

    // Transport abstraction
    val transport: Transport
    val supportedTransports: List<TransportType>

    val connectionState: StateFlow<ConnectionState>
    val batteryStatus: StateFlow<BatteryState>
    val currentCodec: StateFlow<CodecType>
    val currentAncMode: StateFlow<AncMode>
    val spatialAudioEnabled: StateFlow<Boolean>

    suspend fun connect(): Boolean
    suspend fun disconnect()
    suspend fun setAncMode(ancMode: AncMode): Boolean
    suspend fun setSpatialAudio(enabled: Boolean): Boolean
    suspend fun sendRawCommand(command: ByteArray): Boolean
    fun getDeviceInfo(): DriverDeviceInfo

    // Transport management - default implementations for backward compatibility
    suspend fun switchTransport(type: TransportType): Boolean = type in supportedTransports
    fun getTransportState(): ConnectionState = connectionState.value
}
