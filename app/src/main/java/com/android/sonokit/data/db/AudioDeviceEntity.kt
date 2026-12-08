package com.android.sonokit.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audio_devices")
data class AudioDeviceEntity(
    @PrimaryKey val address: String,
    val name: String,
    val deviceType: String, // "AIRPODS4", "SONY_MDR", "GENERIC_BLUETOOTH", "WIRED"
    val isConnected: Boolean = false,
    val batteryLeft: Int? = null,
    val batteryRight: Int? = null,
    val batteryCase: Int? = null,
    val activeCodec: String = "UNKNOWN",
    val lastConnectedTimestamp: Long = System.currentTimeMillis(),
    val extraMetadata: String? = null
)
