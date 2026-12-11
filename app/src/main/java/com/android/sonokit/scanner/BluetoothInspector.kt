package com.android.sonokit.scanner

import android.bluetooth.BluetoothDevice
import android.content.Intent
import com.android.sonokit.driver.BatteryState
import com.android.sonokit.driver.CodecType
import com.android.sonokit.driver.DeviceType

/**
 * Inspector utility for extracting device metadata, signal strength (RSSI),
 * active audio codec (SBC, AAC, aptX, LDAC, LC3), battery level, and device types.
 */
object BluetoothInspector {

    const val EXTRA_BATTERY_LEVEL_KEY = "android.bluetooth.device.extra.BATTERY_LEVEL"
    val BLE_BATTERY_SERVICE_UUID = java.util.UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    val BLE_BATTERY_LEVEL_CHAR_UUID = java.util.UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

    fun extractRssi(intent: Intent?, scanRssi: Int? = null, rssiOverride: Int? = null): Int? {
        if (rssiOverride != null) return rssiOverride
        if (scanRssi != null && scanRssi != 0) return scanRssi
        if (intent != null && intent.hasExtra(BluetoothDevice.EXTRA_RSSI)) {
            val rssiShort = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE)
            if (rssiShort != Short.MIN_VALUE) {
                return rssiShort.toInt()
            }
        }
        return null
    }

    fun extractBatteryState(
        intent: Intent? = null,
        bleBatteryBytes: ByteArray? = null,
        batteryLevelOverride: Int? = null
    ): BatteryState {
        if (batteryLevelOverride != null && batteryLevelOverride in 0..100) {
            return BatteryState(singleBattery = batteryLevelOverride)
        }

        if (bleBatteryBytes != null && bleBatteryBytes.isNotEmpty()) {
            val level = bleBatteryBytes[0].toInt() and 0xFF
            if (level in 0..100) {
                return BatteryState(singleBattery = level)
            }
        }

        if (intent != null) {
            val level = try { intent.getIntExtra(EXTRA_BATTERY_LEVEL_KEY, -1) } catch (_: Exception) { -1 }
            if (level in 0..100) {
                return BatteryState(singleBattery = level)
            }
        }

        return BatteryState()
    }

    fun determineCodec(
        codecConfigValue: Int? = null,
        deviceName: String = "",
        deviceType: DeviceType = DeviceType.GENERIC_BLUETOOTH
    ): CodecType {
        if (codecConfigValue != null) {
            when (codecConfigValue) {
                0 -> return CodecType.SBC
                1 -> return CodecType.AAC
                2 -> return CodecType.APTX
                3 -> return CodecType.APTX_HD
                4 -> return CodecType.LDAC
                5 -> return CodecType.LC3
            }
        }

        val upperName = deviceName.uppercase()
        return when {
            deviceType == DeviceType.AIRPODS4 || upperName.contains("AIRPODS") -> CodecType.AAC
            deviceType == DeviceType.SONY_MDR || upperName.contains("WH-1000") || upperName.contains("WF-1000") || upperName.contains("LDAC") -> CodecType.LDAC
            deviceType == DeviceType.WIRED || upperName.contains("WIRED") || upperName.contains("USB") -> CodecType.PCM_HIRES
            deviceType == DeviceType.SENNHEISER -> CodecType.APTX_HD
            deviceType == DeviceType.SOUNDCORE || deviceType == DeviceType.NOTHING_CMF || deviceType == DeviceType.ONEPLUS_OPPO || deviceType == DeviceType.REALME -> CodecType.LDAC
            upperName.contains("LE AUDIO") || upperName.contains("LC3") -> CodecType.LC3
            upperName.contains("APTX HD") -> CodecType.APTX_HD
            upperName.contains("APTX") -> CodecType.APTX
            else -> CodecType.SBC
        }
    }

    fun inferDeviceType(deviceName: String, address: String): DeviceType {
        val upperName = deviceName.uppercase()
        val upperAddress = address.uppercase()
        return when {
            upperName.contains("AIRPODS") || Regex("\\bBEATS\\b").containsMatchIn(upperName) ||
                com.android.sonokit.driver.DeviceBridgeFactory.isAppleMacAddress(upperAddress) -> DeviceType.AIRPODS4
            upperName.contains("WH-1000") || upperName.contains("WF-1000") || upperName.contains("SONY") || upperName.contains("MDR") || upperName.contains("LINKBUDS") -> DeviceType.SONY_MDR
            upperName.startsWith("LG ") && listOf("S95", "S90", "S80", "S77", "S75", "S65", "S60", "S40", "SP11", "SP9Y", "SP8Y", "SP7Y", "DSN10", "SN11", "SN10", "SN9Y", "SN8Y", "SK10", "SK9Y").any { upperName.contains(it) } -> DeviceType.LG
            upperName.contains("BOSE") || upperName.contains("QUIETCOMFORT") || upperName.contains("NC700") || upperName.contains("SOUNDLINK") -> DeviceType.BOSE
            upperName.contains("SAMSUNG") || upperName.contains("GALAXY BUDS") -> DeviceType.SAMSUNG
            upperName.contains("SENNHEISER") || upperName.contains("MOMENTUM") || upperName.contains("ACCENTUM") -> DeviceType.SENNHEISER
            upperName.contains("SOUNDCORE") || upperName.contains("LIBERTY") || upperName.contains("SPACE ONE") -> DeviceType.SOUNDCORE
            upperName.contains("NOTHING") || upperName.contains("CMF") -> DeviceType.NOTHING_CMF
            upperName.contains("ONEPLUS") || upperName.contains("OPPO") || upperName.contains("ENCO") -> DeviceType.ONEPLUS_OPPO
            upperName.contains("REALME") -> DeviceType.REALME
            upperName.contains("AUDIO-TECHNICA") || upperName.contains("ATH-") || upperName.contains("MARSHALL") || upperName.contains("SKULLCANDY") || upperName.contains("CRUSHER") -> DeviceType.AUDIO_TECHNICA_MARSHALL_SKULLCANDY
            upperName.contains("JBL") || upperName.contains("HARMAN") -> DeviceType.JBL_HARMAN
            upperName.contains("BOAT") || upperName.contains("AIRDOPES") || upperName.contains("ROCKERZ") || upperName.contains("NIRVANA") -> DeviceType.BOAT
            upperName.contains("NOISE") || upperName.contains("AIR BUDS") || upperName.contains("SHOTS") -> DeviceType.NOISE
            upperName.contains("BOULT") || upperName.contains("AIRBASS") || upperName.contains("Z40") || upperName.contains("FX") -> DeviceType.BOULT
            upperName.contains("MIVI") || upperName.contains("PTRON") || upperName.contains("CROSSBEATS") || upperName.contains("FIRE-BOLTT") || upperName.contains("FIREBOLTT") || upperName.contains("ZEBRONICS") || upperName.contains("WINGS") -> DeviceType.INDIAN_BRAND
            address.startsWith("WIRED") || upperName.contains("WIRED") || upperName.contains("USB") -> DeviceType.WIRED
            else -> DeviceType.GENERIC_BLUETOOTH
        }
    }
}
