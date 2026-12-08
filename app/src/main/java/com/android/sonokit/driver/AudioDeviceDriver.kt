package com.android.sonokit.driver

import kotlinx.coroutines.flow.StateFlow

interface AudioDeviceDriver {
    val deviceId: String
    val deviceName: String
    val deviceType: DeviceType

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
}
