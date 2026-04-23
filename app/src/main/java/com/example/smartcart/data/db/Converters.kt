package com.example.smartcart.data.db

import androidx.room.TypeConverter
import com.example.smartcart.data.StoreCategory

class Converters {
    @TypeConverter
    fun categoryToString(c: StoreCategory): String = c.name

    @TypeConverter
    fun stringToCategory(s: String): StoreCategory =
        StoreCategory.fromStorageName(s) ?: StoreCategory.IMPULSE_REGISTERS
}
