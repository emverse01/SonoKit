package com.android.sonokit.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioDeviceDao {
    @Query("SELECT * FROM audio_devices ORDER BY lastConnectedTimestamp DESC")
    fun getAllDevices(): Flow<List<AudioDeviceEntity>>

    @Query("SELECT * FROM audio_devices WHERE isConnected = 1 LIMIT 1")
    fun getActiveDevice(): Flow<AudioDeviceEntity?>

    @Query("SELECT * FROM audio_devices WHERE address = :address")
    suspend fun getDeviceByAddress(address: String): AudioDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateDevice(device: AudioDeviceEntity)

    @Query("UPDATE audio_devices SET isConnected = :isConnected WHERE address = :address")
    suspend fun updateConnectionStatus(address: String, isConnected: Boolean)

    @Query("UPDATE audio_devices SET isConnected = 0")
    suspend fun disconnectAll()

    @Delete
    suspend fun deleteDevice(device: AudioDeviceEntity)

    // Device Settings queries
    @Query("SELECT * FROM device_settings WHERE deviceAddress = :deviceAddress")
    fun getSettingsForDevice(deviceAddress: String): Flow<DeviceSettingsEntity?>

    @Query("SELECT * FROM device_settings WHERE deviceAddress = :deviceAddress")
    suspend fun getSettingsForDeviceSync(deviceAddress: String): DeviceSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSettings(settings: DeviceSettingsEntity)
}
