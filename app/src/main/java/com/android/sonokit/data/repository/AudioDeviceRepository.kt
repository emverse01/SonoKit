package com.android.sonokit.data.repository

import com.android.sonokit.data.db.AudioDeviceDao
import com.android.sonokit.data.db.AudioDeviceEntity
import com.android.sonokit.data.db.DeviceSettingsEntity
import kotlinx.coroutines.flow.Flow

class AudioDeviceRepository(private val dao: AudioDeviceDao) {
    val allDevices: Flow<List<AudioDeviceEntity>> = dao.getAllDevices()
    val activeDevice: Flow<AudioDeviceEntity?> = dao.getActiveDevice()

    suspend fun saveDevice(device: AudioDeviceEntity) {
        dao.insertOrUpdateDevice(device)
    }

    suspend fun updateConnectionStatus(address: String, isConnected: Boolean) {
        if (isConnected) {
            dao.disconnectAll()
        }
        dao.updateConnectionStatus(address, isConnected)
    }

    suspend fun getDeviceByAddress(address: String): AudioDeviceEntity? {
        return dao.getDeviceByAddress(address)
    }

    fun getSettingsForDevice(address: String): Flow<DeviceSettingsEntity?> {
        return dao.getSettingsForDevice(address)
    }

    suspend fun getSettingsForDeviceSync(address: String): DeviceSettingsEntity? {
        return dao.getSettingsForDeviceSync(address)
    }

    suspend fun saveSettings(settings: DeviceSettingsEntity) {
        dao.insertOrUpdateSettings(settings)
    }

    suspend fun deleteDevice(device: AudioDeviceEntity) {
        dao.deleteDevice(device)
    }
}
