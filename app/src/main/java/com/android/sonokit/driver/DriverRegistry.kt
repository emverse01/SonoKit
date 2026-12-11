package com.android.sonokit.driver

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DriverRegistry(private val context: Context) {

    companion object {
        private const val TAG = "DriverRegistry"
    }

    private val registeredDrivers = mutableMapOf<String, AudioDeviceDriver>()

    private val _activeDriver = MutableStateFlow<AudioDeviceDriver?>(null)
    val activeDriver: StateFlow<AudioDeviceDriver?> = _activeDriver.asStateFlow()

    private val _availableDrivers = MutableStateFlow<List<AudioDeviceDriver>>(emptyList())
    val availableDrivers: StateFlow<List<AudioDeviceDriver>> = _availableDrivers.asStateFlow()

    init {
        val wiredDriver = WiredAudioDriver(context)
        registerDriver(wiredDriver)
        _activeDriver.value = wiredDriver
    }

    fun registerDriver(driver: AudioDeviceDriver) {
        registeredDrivers[driver.deviceId] = driver
        updateAvailableDrivers()
        Log.i(TAG, "Registered driver: ${driver.deviceName} (${driver.deviceType}) [ID: ${driver.deviceId}]")
    }

    fun unregisterDriver(deviceId: String) {
        registeredDrivers.remove(deviceId)
        if (_activeDriver.value?.deviceId == deviceId) {
            _activeDriver.value = registeredDrivers.values.firstOrNull()
        }
        updateAvailableDrivers()
    }

    fun setActiveDriver(deviceId: String): AudioDeviceDriver? {
        val driver = registeredDrivers[deviceId]
        if (driver != null) {
            _activeDriver.value = driver
            Log.i(TAG, "Set active driver to: ${driver.deviceName}")
        }
        return driver
    }

    fun createAndRegisterDriver(
        name: String,
        address: String,
        suggestedType: DeviceType? = null
    ): AudioDeviceDriver {
        val existing = registeredDrivers.values.find {
            (it as? AppleAirPodsDriver)?.macAddress == address ||
            (it as? SonyMdrDriver)?.macAddress == address ||
            (it as? BoseDriver)?.macAddress == address ||
            (it as? SamsungDriver)?.macAddress == address ||
            (it as? SennheiserDriver)?.macAddress == address ||
            (it as? JBLHarmanDriver)?.macAddress == address ||
            (it as? SoundcoreDriver)?.macAddress == address ||
            (it as? NothingCMFDriver)?.macAddress == address ||
            (it as? OnePlusOppoDriver)?.macAddress == address ||
            (it as? RealmeDriver)?.macAddress == address ||
            (it as? AudioTechnicaMarshallSkullcandyDriver)?.macAddress == address ||
            (it as? GenericBluetoothDriver)?.macAddress == address ||
            (it as? BoatDriver)?.macAddress == address ||
            (it as? NoiseDriver)?.macAddress == address ||
            (it as? BoultDriver)?.macAddress == address ||
            (it as? IndianBrandDriver)?.macAddress == address ||
            (it as? LgSoundbarDriver)?.deviceId == "lg_soundbar_$address" ||
            it.deviceId == address
        }
        if (existing != null) return existing

        val driver = DeviceBridgeFactory.createDriver(context, name, address, suggestedType)
        registerDriver(driver)
        if (_activeDriver.value == null || _activeDriver.value is WiredAudioDriver) {
            _activeDriver.value = driver
        }
        return driver
    }

    private fun updateAvailableDrivers() {
        _availableDrivers.value = registeredDrivers.values.toList()
    }
}

object DeviceBridgeFactory {
    // LG Soundbar model prefixes for detection (soundbars only)
    private val LG_SOUNDBAR_PREFIXES = listOf(
        "S95", "S90", "S80", "S77", "S75", "S65", "S60", "S40",
        "SP11", "SP9Y", "SP8Y", "SP7Y",
        "DSN10", "SN11", "SN10", "SN9Y", "SN8Y",
        "SK10", "SK9Y"
    )

    // Apple MAC OUI prefixes for reliable Bluetooth detection (AirPods, Beats, Apple Watch)
    private val APPLE_MAC_OUIS = listOf(
        // Apple Inc. OUIs (primary)
        "00:03:93", "00:05:02", "00:0A:27", "00:0A:95", "00:0D:93",
        "00:11:24", "00:16:CB", "00:17:F2", "00:1A:E3", "00:1B:63",
        "00:1C:B3", "00:1E:52", "00:1E:C2", "00:1F:5B", "00:1F:F3",
        "00:21:E9", "00:22:41", "00:23:12", "00:23:32", "00:23:6C",
        "00:24:36", "00:25:00", "00:25:4B", "00:26:08", "00:26:4A",
        "00:26:BB", "00:3E:E1", "00:50:E4", "00:88:65", "00:90:84",
        "00:A0:40", "00:B0:D0", "00:C0:B3", "00:D0:97", "04:0C:CE",
        "04:48:9A", "04:52:C7", "04:F1:3E", "04:F7:E4", "08:00:07",
        "08:1F:71", "08:3E:5D", "08:66:98", "08:70:45", "08:74:02",
        "08:86:3B", "08:9E:01", "08:9E:08", "08:B4:04", "08:D4:0C",
        "0C:11:62", "0C:15:39", "0C:30:21", "0C:41:3E", "0C:4D:E9",
        "0C:5C:52", "0C:74:C2", "0C:77:1A", "0C:7C:D4", "0C:BC:66",
        "10:02:B5", "10:1C:0C", "10:2F:CA", "10:40:F3", "10:41:7F", "10:93:E9",
        "10:9A:DD", "10:DD:B1", "14:10:9F", "14:5A:05", "14:99:B2",
        "18:20:32", "18:34:51", "18:65:90", "18:81:0E", "18:AF:61",
        "18:AF:8F", "1C:1A:C0", "1C:36:BB", "1C:5C:F2", "1C:6F:65",
        "1C:AB:A7", "20:3D:66", "20:71:74", "20:C9:D0", "24:0A:64",
        "24:AB:81", "24:E3:14", "24:F0:94", "28:37:37", "28:CF:DA",
        "2C:0E:3D", "2C:33:61", "2C:33:7A", "2C:54:2D", "2C:61:F6",
        "2C:B4:3A", "2C:F0:EE", "30:10:B3", "30:65:EC", "30:90:AB",
        "34:0E:D5", "34:15:9E", "34:36:3D", "34:51:C9", "34:6D:0E",
        "34:7E:39", "34:99:70", "34:A8:4E", "34:AB:37", "38:0F:4A",
        "38:48:4C", "38:53:9C", "38:59:F9", "38:6B:1C", "38:7A:F6",
        "38:CA:DA", "38:F9:D3", "3C:07:54", "3C:15:C2", "3C:1E:04",
        "3C:28:6D", "3C:7D:3A", "3C:AB:8E", "3C:D9:2B", "40:16:3E",
        "40:16:7E", "40:30:04", "40:33:1A", "40:3C:FC", "40:6C:8F",
        "40:A6:D9", "40:CB:A8", "40:D3:2D", "44:00:10", "44:1E:98",
        "44:3D:F4", "44:4C:0C", "44:5E:F3", "44:D8:84", "48:2C:6A",
        "48:4B:AA", "48:60:5F", "48:A9:1C", "48:D6:D5", "48:E9:F1",
        "4C:0B:BE", "4C:1F:CC", "4C:32:75", "4C:57:CA", "4C:6B:E8",
        "4C:73:A5", "4C:8D:79", "50:00:F5", "50:32:37", "50:3D:E5",
        "50:56:BF", "50:7B:9D", "50:9A:4C", "50:E0:85", "54:1F:0B",
        "54:26:96", "54:27:1E", "54:60:09", "54:72:4F", "54:9F:13",
        "54:E4:BD", "58:1F:AA", "58:55:CA", "58:61:8F", "58:67:1A",
        "58:82:A8", "58:94:6B", "58:B0:35", "5C:0A:5B", "5C:17:CF",
        "5C:59:48", "5C:95:AE", "5C:96:56", "5C:96:9D", "5C:F3:70",
        "5C:F9:38", "5C:F9:DD", "60:03:47", "60:33:4B", "60:F8:1D",
        "60:FA:CD", "64:00:6A", "64:0E:94", "64:20:0C", "64:27:37",
        "64:4B:F0", "64:5D:86", "64:87:D7", "64:9F:6D", "64:A2:F9",
        "64:B3:10", "68:09:27", "68:1D:EF", "68:5B:35", "68:5D:43",
        "68:7A:6A", "68:9A:87", "68:9C:5E", "68:A8:6D", "68:AB:1E",
        "68:AE:20", "68:DB:54", "6C:1D:EB", "6C:2D:DC", "6C:3A:6B",
        "6C:3E:9D", "6C:40:08", "6C:70:39", "6C:71:D9", "6C:8B:4F",
        "6C:8D:C1", "6C:AB:05", "6C:AB:4D", "70:11:24", "70:18:8B",
        "70:1A:04", "70:35:09", "70:4D:7B", "70:56:81", "70:73:CB",
        "70:76:30", "70:8B:CD", "70:91:8F", "70:CD:60", "70:EC:E4",
        "74:1B:B2", "74:2F:68", "74:40:BB", "74:6A:89", "74:81:14",
        "74:D4:35", "78:31:C1", "78:4F:43", "78:72:5D", "78:7E:61",
        "78:8A:84", "78:CA:39", "78:D7:52", "78:DD:08", "7C:04:D0",
        "7C:11:BE", "7C:1E:52", "7C:61:93", "7C:6D:62", "7C:C3:A1",
        "7C:D1:C3", "80:00:0B", "80:1F:02", "80:30:DC", "80:32:53",
        "80:38:BC", "80:3F:5D", "80:49:71", "80:56:F2", "80:9B:20",
        "80:A5:89", "80:E6:50", "84:38:35", "84:3A:4B", "84:8E:0F",
        "84:8E:DC", "84:A1:34", "84:B5:17", "84:C1:C1", "84:E0:F4",
        "88:1F:A1", "88:53:2E", "88:53:95", "88:63:DF", "88:6B:0F",
        "88:94:7E", "88:94:F9", "88:9F:FA", "88:A2:D7", "88:C6:63",
        "8C:00:6D", "8C:14:7D", "8C:2D:AA", "8C:2F:39", "8C:3A:E3",
        "8C:58:77", "8C:85:90", "8C:A9:82", "8C:CD:E8", "90:2B:34",
        "90:3C:92", "90:4C:E5", "90:60:F1", "90:72:40", "90:7F:61",
        "90:84:0D", "90:B6:86", "90:DE:80", "94:65:2D", "94:94:26",
        "94:B8:6D", "94:E6:86", "94:F1:9E", "98:01:A7", "98:03:D8",
        "98:0C:A5", "98:0D:2E", "98:29:A6", "98:5A:EB", "98:D6:BB",
        "98:D6:F7", "98:FE:03", "9C:04:EB", "9C:20:7B", "9C:3A:9F",
        "9C:4E:36", "9C:4F:DA", "9C:5C:8E", "9C:8E:CD", "A0:99:9B",
        "A0:CC:2B", "A4:31:35", "A4:3B:FA", "A4:5E:60", "A4:83:E7",
        "A4:C0:E1", "A8:1B:5A", "A8:2B:B5", "A8:6E:1D", "A8:86:DD",
        "A8:88:08", "A8:FA:D8", "AC:3B:77", "AC:60:B6", "AC:61:D2",
        "AC:87:A3", "AC:BC:32", "AC:CF:23", "AC:DE:48", "B0:19:C6",
        "B0:34:95", "B0:5B:1F", "B0:65:BD", "B0:6E:BF", "B0:9B:E4",
        "B4:18:D1", "B4:52:7D", "B4:F0:AB", "B8:09:8A", "B8:17:C2",
        "B8:38:61", "B8:5E:7B", "B8:63:BC", "B8:81:98",
        "B8:86:87", "B8:8A:EC", "B8:E8:56", "BC:3B:AF", "BC:52:B7",
        "BC:67:1C", "BC:67:78", "BC:92:6B", "BC:A8:A6", "BC:D0:74",
        "C0:1D:F4", "C0:33:5E", "C0:3F:D5", "C0:56:27", "C0:6A:00",
        "C0:9F:42", "C0:BD:D1", "C0:EE:FB", "C4:2C:03", "C4:8E:8F",
        "C4:B3:01", "C4:C1:38", "C4:E0:AD", "C8:0E:14", "C8:1E:E7",
        "C8:2A:14", "C8:3D:D4", "C8:69:CD", "C8:85:50", "C8:BC:C8",
        "C8:E7:D8", "C8:F7:33", "CC:25:EF", "CC:29:F5", "CC:3D:82",
        "CC:52:AF", "CC:55:AD", "CC:67:5A", "CC:78:5F", "CC:8D:A0",
        "CC:9E:00", "CC:9E:A2", "CC:D4:2E", "CC:D8:3A", "CC:FC:48",
        "D0:03:DF", "D0:23:DB", "D0:25:44", "D0:57:7C", "D0:5F:B8",
        "D0:81:7A", "D0:A6:37", "D0:EF:C6", "D4:09:48", "D4:2C:44",
        "D4:3D:7E", "D4:61:9D", "D4:6A:6A", "D4:9A:20", "D4:A3:3D",
        "D4:CA:6D", "D4:F4:BE", "D8:00:4D", "D8:09:C3", "D8:1D:72",
        "D8:30:62", "D8:61:62", "D8:96:85", "D8:96:95", "D8:9E:F3",
        "D8:BB:2C", "D8:BB:C1", "D8:C4:97", "DC:0B:1A", "DC:0E:A1",
        "DC:2B:61", "DC:37:14", "DC:44:6D", "DC:76:8F", "DC:7F:A4",
        "DC:9F:DB", "DC:A9:04", "DC:F5:05", "E0:06:E6", "E0:2A:82",
        "E0:3E:44", "E0:5E:7B", "E0:71:FD", "E0:91:53", "E0:99:71",
        "E0:AC:CB", "E0:D7:BA", "E4:8B:7F", "E4:B3:18", "E4:CE:8F",
        "E4:E0:3C", "E8:04:0B", "E8:04:62", "E8:06:88", "E8:1C:A2",
        "E8:2A:EA", "E8:4E:06", "E8:6C:DA", "E8:99:C4", "E8:A8:B7",
        "EC:1F:72", "EC:21:E5", "EC:35:86", "EC:8E:B5", "EC:9B:F3",
        "EC:A8:6B", "EC:E1:79", "F0:18:98", "F0:99:BF", "F0:DB:E2",
        "F0:E1:9C", "F4:0F:1A", "F4:0F:24", "F4:0F:67", "F4:5C:89",
        "F4:F1:5A", "F4:F5:D8", "F4:F9:51", "F8:0D:60", "F8:1E:DF",
        "F8:27:93", "F8:2F:A8", "F8:32:E4", "F8:4E:17", "F8:4F:57",
        "F8:5F:2A", "F8:63:3F", "F8:66:F2", "F8:73:A2", "F8:8E:85",
        "F8:95:EA", "F8:A2:D6", "F8:D1:11", "F8:E0:79", "F8:E4:FB",
        "FC:25:3F", "FC:3F:DB", "FC:58:FA", "FC:60:5F", "FC:67:1F",
        "FC:E9:98", "FC:F1:36", "FC:F1:52", "FC:F8:AE"
    )

    // Sony MAC OUI prefixes for reliable Bluetooth detection
    private val SONY_MAC_OUIS = listOf(
        "00:1D:BA", "00:1A:7D", "00:22:37", "28:11:A5", "30:14:4A",
        "34:80:B3", "38:1F:8D", "40:E2:30", "48:02:2A", "4C:12:71",
        "50:46:5D", "54:9B:12", "58:CB:52", "60:F4:94", "64:6E:6C",
        "68:96:7B", "6C:3E:9D", "70:77:81", "74:85:2A", "78:44:76",
        "7C:E9:D3", "80:1F:02", "84:68:78", "88:87:DD", "8C:E7:48",
        "90:32:4B", "94:E6:86", "98:A0:E6", "9C:8E:CD", "A0:2B:B8",
        "A4:83:E7", "A8:5F:E3", "AC:18:26", "B0:E0:8A", "B4:BF:F7",
        "B8:3A:72", "BC:4E:BE", "C0:3F:D5", "C4:7B:75", "C8:BC:C8",
        "CC:D8:3A", "D0:14:5E", "D4:BE:D9", "D8:5C:E5", "DC:27:85",
        "E0:76:D0", "E4:F3:15", "E8:39:3A", "EC:47:BE", "F0:0C:B6",
        "F4:4E:FC", "F8:9D:BB"
    )

    fun isAppleMacAddress(address: String): Boolean {
        val upper = address.uppercase()
        return APPLE_MAC_OUIS.any { upper.startsWith(it) }
    }

    fun createDriver(
        context: Context,
        deviceName: String,
        address: String,
        suggestedType: DeviceType? = null
    ): AudioDeviceDriver {
        val id = address.ifEmpty { "device_${System.currentTimeMillis()}" }
        val upperName = deviceName.uppercase()
        val upperAddress = address.uppercase()

        val type = suggestedType ?: when {
            upperName.contains("AIRPODS") || Regex("\\bBEATS\\b").containsMatchIn(upperName) || isAppleMacAddress(upperAddress) -> DeviceType.AIRPODS4
            upperName.contains("WH-1000") || upperName.contains("WF-1000") || upperName.contains("SONY") || upperName.contains("MDR") || upperName.contains("SRS-XB") || upperName.contains("ULT FIELD") || upperName.contains("LINKBUDS") || SONY_MAC_OUIS.any { upperAddress.startsWith(it) } -> DeviceType.SONY_MDR
            isLgSoundbar(upperName) -> DeviceType.LG
            upperName.contains("BOSE") || upperName.contains("QUIETCOMFORT") || upperName.contains("NC700") || upperName.contains("SOUNDLINK") -> DeviceType.BOSE
            upperName.contains("SAMSUNG") || upperName.contains("GALAXY BUDS") || upperName.contains("BUDS3") || upperName.contains("BUDS2") || upperName.contains("BUDS PRO") || upperName.contains("BUDS LIVE") || upperName.contains("BUDS FE") -> DeviceType.SAMSUNG
            upperName.contains("SENNHEISER") || upperName.contains("MOMENTUM") || upperName.contains("MTW") || upperName.contains("ACCENTUM") -> DeviceType.SENNHEISER
            upperName.contains("SOUNDCORE") || upperName.contains("LIBERTY") || upperName.contains("SPACE ONE") || upperName.contains("Q45") || upperName.contains("Q30") || upperName.contains("Q35") -> DeviceType.SOUNDCORE
            upperName.contains("NOTHING") || upperName.contains("CMF") -> DeviceType.NOTHING_CMF
            upperName.contains("ONEPLUS") || upperName.contains("OPPO") || upperName.contains("ENCO") || upperName.contains("HEYMELODY") -> DeviceType.ONEPLUS_OPPO
            upperName.contains("REALME") -> DeviceType.REALME
            upperName.contains("AUDIO-TECHNICA") || upperName.contains("ATH-") || upperName.contains("MARSHALL") || upperName.contains("SKULLCANDY") || upperName.contains("CRUSHER") -> DeviceType.AUDIO_TECHNICA_MARSHALL_SKULLCANDY
            upperName.contains("JBL") || upperName.contains("HARMAN") || upperName.contains("TUNE") || upperName.contains("LIVE") || upperName.contains("TOUR") || upperName.contains("WAVE") -> DeviceType.JBL_HARMAN
            upperName.contains("BOAT") || upperName.contains("AIRDOPES") || upperName.contains("ROCKERZ") || upperName.contains("STONE") || upperName.contains("NIRVANA") -> DeviceType.BOAT
            upperName.contains("NOISE") || upperName.contains("AIR BUDS") || upperName.contains("SHOTS") || upperName.contains("VIBE") -> DeviceType.NOISE
            upperName.contains("BOULT") || upperName.contains("AIRBASS") || upperName.contains("Z40") || upperName.contains("FX") || upperName.contains("BASSBOX") -> DeviceType.BOULT
            upperName.contains("MIVI") || upperName.contains("PTRON") || upperName.contains("CROSSBEATS") || upperName.contains("FIRE-BOLTT") || upperName.contains("FIREBOLTT") || upperName.contains("ZEBRONICS") || upperName.contains("ZEB") || upperName.contains("WINGS") -> DeviceType.INDIAN_BRAND
            address.startsWith("WIRED") || upperName.contains("WIRED") || upperName.contains("USB") -> DeviceType.WIRED
            else -> DeviceType.GENERIC_BLUETOOTH
        }

        return when (type) {
            DeviceType.AIRPODS4 -> AirPods4Driver(id, deviceName, address, context)
            DeviceType.SONY_MDR -> SonyMdrDriver(id, deviceName, address, context)
            DeviceType.LG -> LgSoundbarDriver(context, deviceName, address)  // LG Soundbar (LAN)
            DeviceType.BOSE -> BoseDriver(id, deviceName, address, context)
            DeviceType.SAMSUNG -> SamsungDriver(id, deviceName, address, context)
            DeviceType.SENNHEISER -> SennheiserDriver(id, deviceName, address, context)
            DeviceType.JBL_HARMAN, DeviceType.JBL_GALAXY -> JBLHarmanDriver(id, deviceName, address, context)
            DeviceType.SOUNDCORE -> SoundcoreDriver(id, deviceName, address, context)
            DeviceType.NOTHING_CMF -> NothingCMFDriver(id, deviceName, address, context)
            DeviceType.ONEPLUS_OPPO -> OnePlusOppoDriver(id, deviceName, address, context)
            DeviceType.REALME -> RealmeDriver(id, deviceName, address, context)
            DeviceType.AUDIO_TECHNICA_MARSHALL_SKULLCANDY -> AudioTechnicaMarshallSkullcandyDriver(id, deviceName, address, context)
            DeviceType.BOAT -> BoatDriver(id, deviceName, address, context)
            DeviceType.NOISE -> NoiseDriver(id, deviceName, address, context)
            DeviceType.BOULT -> BoultDriver(id, deviceName, address, context)
            DeviceType.INDIAN_BRAND -> IndianBrandDriver(id, deviceName, address, context)
            DeviceType.WIRED -> WiredAudioDriver(context, id, deviceName)
            DeviceType.GENERIC_BLUETOOTH -> GenericBluetoothDriver(id, deviceName, address, context)
        }
    }

    private fun isLgSoundbar(name: String): Boolean {
        return name.startsWith("LG ") && LG_SOUNDBAR_PREFIXES.any { name.contains(it) }
    }
}
