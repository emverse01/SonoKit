package com.android.sonokit.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EqPresetDao {
    @Query("SELECT * FROM eq_presets ORDER BY isCustom ASC, name ASC")
    fun getAllPresets(): Flow<List<EqPresetEntity>>

    @Query("SELECT * FROM eq_presets WHERE id = :id")
    suspend fun getPresetById(id: Long): EqPresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: EqPresetEntity): Long

    @Update
    suspend fun updatePreset(preset: EqPresetEntity)

    @Delete
    suspend fun deletePreset(preset: EqPresetEntity)

    @Query("SELECT COUNT(*) FROM eq_presets")
    suspend fun getPresetCount(): Int
}
