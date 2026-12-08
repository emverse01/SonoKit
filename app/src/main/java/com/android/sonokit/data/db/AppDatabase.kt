package com.android.sonokit.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [AudioDeviceEntity::class, DeviceSettingsEntity::class, EqPresetEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun audioDeviceDao(): AudioDeviceDao
    abstract fun eqPresetDao(): EqPresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sonokit_database"
                )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            populateDefaultPresets(getInstance(context).eqPresetDao())
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun populateDefaultPresets(dao: EqPresetDao) {
            val flatBands = List(31) { 0.0f }
            val bassBoostBands = List(31) { index ->
                when {
                    index < 6 -> 6.0f - (index * 0.8f)
                    index in 6..12 -> 1.0f
                    else -> 0.0f
                }
            }
            val vocalBoostBands = List(31) { index ->
                when (index) {
                    in 13..21 -> 4.5f
                    in 0..5 -> -2.0f
                    else -> 0.0f
                }
            }
            val trebleBoostBands = List(31) { index ->
                when {
                    index > 22 -> (index - 22) * 0.8f
                    else -> 0.0f
                }
            }
            val studioMasterBands = List(31) { index ->
                when (index) {
                    0, 1 -> 1.5f
                    in 15..25 -> 0.5f
                    30 -> 1.0f
                    else -> 0.0f
                }
            }

            dao.insertPreset(EqPresetEntity(id = 1, name = "Flat", isCustom = false, bands = flatBands))
            dao.insertPreset(EqPresetEntity(id = 2, name = "Bass Boost", isCustom = false, bands = bassBoostBands))
            dao.insertPreset(EqPresetEntity(id = 3, name = "Vocal Clarity", isCustom = false, bands = vocalBoostBands))
            dao.insertPreset(EqPresetEntity(id = 4, name = "Treble Boost", isCustom = false, bands = trebleBoostBands))
            dao.insertPreset(EqPresetEntity(id = 5, name = "Studio Master", isCustom = false, bands = studioMasterBands))
        }
    }
}
