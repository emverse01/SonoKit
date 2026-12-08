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
            (it as? AirPods4Driver)?.macAddress == address ||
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
            upperName.contains("AIRPODS") || upperAddress.startsWith("70:35:09") || upperAddress.startsWith("F4:0F:24") -> DeviceType.AIRPODS4
            upperName.contains("WH-1000") || upperName.contains("WF-1000") || upperName.contains("SONY") || upperName.contains("MDR") || upperName.contains("SRS-XB") || upperName.contains("ULT FIELD") -> DeviceType.SONY_MDR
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
            DeviceType.AIRPODS4 -> AirPods4Driver(id, deviceName, address)
            DeviceType.SONY_MDR -> SonyMdrDriver(id, deviceName, address)
            DeviceType.BOSE -> BoseDriver(id, deviceName, address)
            DeviceType.SAMSUNG -> SamsungDriver(id, deviceName, address)
            DeviceType.SENNHEISER -> SennheiserDriver(id, deviceName, address)
            DeviceType.JBL_HARMAN, DeviceType.JBL_GALAXY -> JBLHarmanDriver(id, deviceName, address)
            DeviceType.SOUNDCORE -> SoundcoreDriver(id, deviceName, address)
            DeviceType.NOTHING_CMF -> NothingCMFDriver(id, deviceName, address)
            DeviceType.ONEPLUS_OPPO -> OnePlusOppoDriver(id, deviceName, address)
            DeviceType.REALME -> RealmeDriver(id, deviceName, address)
            DeviceType.AUDIO_TECHNICA_MARSHALL_SKULLCANDY -> AudioTechnicaMarshallSkullcandyDriver(id, deviceName, address)
            DeviceType.BOAT -> BoatDriver(id, deviceName, address)
            DeviceType.NOISE -> NoiseDriver(id, deviceName, address)
            DeviceType.BOULT -> BoultDriver(id, deviceName, address)
            DeviceType.INDIAN_BRAND -> IndianBrandDriver(id, deviceName, address)
            DeviceType.WIRED -> WiredAudioDriver(context, id, deviceName)
            DeviceType.GENERIC_BLUETOOTH -> GenericBluetoothDriver(id, deviceName, address)
        }
    }
}
