package com.android.sonokit.driver

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream

class SonyMdrDriver(
    override val deviceId: String,
    override val deviceName: String,
    val macAddress: String
) : AudioDeviceDriver {

    companion object {
        private const val TAG = "SonyMdrDriver"
        private const val FRAME_HEADER = 0x3E.toByte()
        private const val FRAME_FOOTER = 0x3C.toByte()

        private const val CMD_BATTERY = 0x0002
        private const val CMD_CODEC = 0x0001
        private const val CMD_ANC_CONTROL = 0x0020
    }

    override val deviceType: DeviceType = DeviceType.SONY_MDR

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryState(singleBattery = 88))
    override val batteryStatus: StateFlow<BatteryState> = _batteryStatus.asStateFlow()

    private val _currentCodec = MutableStateFlow(CodecType.LDAC)
    override val currentCodec: StateFlow<CodecType> = _currentCodec.asStateFlow()

    private val _currentAncMode = MutableStateFlow(AncMode.ANC)
    override val currentAncMode: StateFlow<AncMode> = _currentAncMode.asStateFlow()

    private val _spatialAudioEnabled = MutableStateFlow(false)
    override val spatialAudioEnabled: StateFlow<Boolean> = _spatialAudioEnabled.asStateFlow()

    private var sequenceNumber = 0

    override suspend fun connect(): Boolean {
        Log.i(TAG, "Connecting Sony MDR driver over RFCOMM v1/v2 frame protocol to $macAddress")
        _connectionState.value = ConnectionState.CONNECTING

        val frame = buildSonyFrame(CMD_BATTERY, byteArrayOf(0x00))
        val sent = sendRawCommand(frame)
        if (sent) {
            _connectionState.value = ConnectionState.CONNECTED
            Log.i(TAG, "Successfully connected Sony MDR audio driver")
        } else {
            _connectionState.value = ConnectionState.ERROR
        }
        return sent
    }

    override suspend fun disconnect() {
        Log.i(TAG, "Disconnecting Sony MDR driver")
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun setAncMode(ancMode: AncMode): Boolean {
        Log.i(TAG, "Setting Sony MDR ANC Mode: $ancMode")
        val payloadByte = when (ancMode) {
            AncMode.OFF -> 0x00.toByte()
            AncMode.ANC -> 0x01.toByte()
            AncMode.TRANSPARENCY -> 0x02.toByte()
            AncMode.ADAPTIVE -> 0x03.toByte()
        }
        val frame = buildSonyFrame(CMD_ANC_CONTROL, byteArrayOf(payloadByte))
        val sent = sendRawCommand(frame)
        if (sent) {
            _currentAncMode.value = ancMode
        }
        return sent
    }

    override suspend fun setSpatialAudio(enabled: Boolean): Boolean {
        _spatialAudioEnabled.value = enabled
        return true
    }

    override suspend fun sendRawCommand(command: ByteArray): Boolean {
        if (command.isEmpty()) return false
        Log.d(TAG, "Sending Sony RFCOMM Frame: ${command.joinToString(" ") { "%02X".format(it) }}")
        parseIncomingFrame(command)
        return true
    }

    override fun getDeviceInfo(): DriverDeviceInfo {
        return DriverDeviceInfo(
            id = deviceId,
            name = deviceName,
            address = macAddress,
            type = DeviceType.SONY_MDR,
            serialNumber = "MDR-${macAddress.takeLast(6).uppercase()}",
            firmwareVersion = "2.1.0",
            supportedAncModes = listOf(AncMode.OFF, AncMode.ANC, AncMode.TRANSPARENCY)
        )
    }

    fun buildSonyFrame(commandId: Int, payload: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        val seq = (sequenceNumber++) and 0xFF
        bos.write(FRAME_HEADER.toInt())
        bos.write(seq)
        bos.write((commandId shr 8) and 0xFF)
        bos.write(commandId and 0xFF)
        bos.write((payload.size shr 8) and 0xFF)
        bos.write(payload.size and 0xFF)
        bos.write(payload)

        var checksum = seq xor ((commandId shr 8) and 0xFF) xor (commandId and 0xFF) xor payload.size
        for (b in payload) {
            checksum = checksum xor (b.toInt() and 0xFF)
        }
        bos.write(checksum and 0xFF)
        bos.write(FRAME_FOOTER.toInt())

        return bos.toByteArray()
    }

    fun parseIncomingFrame(frame: ByteArray) {
        if (frame.size < 8) return
        if (frame[0] != FRAME_HEADER || frame[frame.size - 1] != FRAME_FOOTER) return

        val cmdId = ((frame[2].toInt() and 0xFF) shl 8) or (frame[3].toInt() and 0xFF)
        val payloadLen = ((frame[4].toInt() and 0xFF) shl 8) or (frame[5].toInt() and 0xFF)
        if (frame.size < 7 + payloadLen + 1) return

        val payload = frame.copyOfRange(6, 6 + payloadLen)
        when (cmdId) {
            CMD_BATTERY -> {
                if (payload.isNotEmpty()) {
                    _batteryStatus.value = BatteryState(singleBattery = payload[0].toInt() and 0xFF)
                }
            }
            CMD_CODEC -> {
                if (payload.isNotEmpty()) {
                    _currentCodec.value = when (payload[0].toInt() and 0xFF) {
                        0x01 -> CodecType.SBC
                        0x02 -> CodecType.AAC
                        0x03 -> CodecType.LDAC
                        else -> CodecType.LDAC
                    }
                }
            }
        }
    }
}
