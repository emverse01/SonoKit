package com.android.sonokit.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "device_settings",
    foreignKeys = [
        ForeignKey(
            entity = AudioDeviceEntity::class,
            parentColumns = ["address"],
            childColumns = ["deviceAddress"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["deviceAddress"])]
)
data class DeviceSettingsEntity(
    @PrimaryKey val deviceAddress: String,
    val ancMode: String = "OFF", // OFF, ANC, TRANSPARENCY, ADAPTIVE
    val spatialAudioEnabled: Boolean = false,
    val customProfileName: String = "Default",
    val activePresetId: Long = 1L,
    val limiterEnabled: Boolean = true,
    val limiterThresholdDb: Float = -1.0f,
    val balance: Float = 0.0f // -1.0f (Left) to +1.0f (Right)
)
