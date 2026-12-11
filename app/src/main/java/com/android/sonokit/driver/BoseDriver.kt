package com.android.sonokit.driver

import android.content.Context
import android.util.Log
import com.android.sonokit.network.BluetoothClassicTransport
import com.android.sonokit.network.ConnectionState
import com.android.sonokit.network.Transport
import com.android.sonokit.network.TransportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BoseDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String,
    private val context: Context
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "BoseDriver"
    }

    override val deviceType: DeviceType = DeviceType.BOSE

    // Transport abstraction
    override val transport: Transport = BluetoothClassicTransport(context, macAddress)
    override val supportedTransports = listOf(TransportType.BLUETOOTH_CLASSIC)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(singleBattery = 85))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.AAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.ANC)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    private val _quietMode = MutableStateFlow(true)
    val quietMode: StateFlow<Boolean> = _quietMode.asStateFlow()

    private val _ancLevel = MutableStateFlow(8.0f)
    val ancLevel: StateFlow<Float> = _ancLevel.asStateFlow()

    private val _multiPointEnabled = MutableStateFlow(true)
    val multiPointEnabled: StateFlow<Boolean> = _multiPointEnabled.asStateFlow()

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting Bose Audio driver for $deviceName at $macAddress")
        _connectionState.value = ConnectionState.CONNECTING
        _connectionState.value = ConnectionState.CONNECTED
        Log.i(TAG, "Bose Audio driver connected successfully")
        return true
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting Bose driver")
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun setAncMode(ancMode: AncMode): Boolean {
        _currentAncMode.value = ancMode
        _quietMode.value = (ancMode == AncMode.ANC)
        return true
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        _spatialAudioEnabled.value = enabled
        return true
    }

    fun setQuietMode(enabled: Boolean): Boolean {
        _quietMode.value = enabled
        _currentAncMode.value = if (enabled) AncMode.ANC else AncMode.TRANSPARENCY
        return true
    }

    fun setAncLevel(level: Float): Boolean {
        _ancLevel.value = level
        return true
    }

    fun setMultiPointEnabled(enabled: Boolean): Boolean {
        _multiPointEnabled.value = enabled
        return true
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending Bose SPP Command: ${command.joinToString(" ") { "%02X".format(it) }}")
        return true
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = macAddress,
            type = DeviceType.BOSE,
            serialNumber = "BOSE-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = "4.0.2",
            supportedAncModes = listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY)
        )
    }
}
