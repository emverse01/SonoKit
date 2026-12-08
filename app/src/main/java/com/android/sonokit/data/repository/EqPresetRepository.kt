package com.android.sonokit.data.repository

import com.android.sonokit.data.db.EqPresetDao
import com.android.sonokit.data.db.EqPresetEntity
import kotlinx.coroutines.flow.Flow

class EqPresetRepository(private val dao: EqPresetDao) {
    val allPresets: Flow<List<EqPresetEntity>> = dao.getAllPresets()

    suspend fun getPresetById(id: Long): EqPresetEntity? {
        return dao.getPresetById(id)
    }

    suspend fun savePreset(preset: EqPresetEntity): Long {
        return if (preset.id == 0L) {
            dao.insertPreset(preset)
        } else {
            dao.updatePreset(preset)
            preset.id
        }
    }

    suspend fun deletePreset(preset: EqPresetEntity) {
        if (preset.isCustom) {
            dao.deletePreset(preset)
        }
    }
}
