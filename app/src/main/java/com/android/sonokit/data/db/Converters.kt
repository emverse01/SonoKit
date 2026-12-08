package com.android.sonokit.data.db

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromFloatList(value: List<Float>?): String {
        return value?.joinToString(",") ?: ""
    }

    @TypeConverter
    fun toFloatList(value: String?): List<Float> {
        if (value.isNullOrBlank()) return emptyList()
        return value.split(",").mapNotNull { it.toFloatOrNull() }
    }
}
