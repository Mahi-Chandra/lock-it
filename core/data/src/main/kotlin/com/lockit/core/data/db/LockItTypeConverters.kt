package com.lockit.core.data.db

import androidx.room.TypeConverter
import com.lockit.core.model.LockType
import com.lockit.core.model.Timeout

class LockItTypeConverters {
    @TypeConverter
    fun fromLockType(value: LockType?): String? = value?.name

    @TypeConverter
    fun toLockType(value: String?): LockType? = value?.let { name -> LockType.entries.firstOrNull { it.name == name } }

    @TypeConverter
    fun fromTimeout(value: Timeout?): String? = value?.name

    @TypeConverter
    fun toTimeout(value: String?): Timeout? = value?.let { name -> Timeout.entries.firstOrNull { it.name == name } }
}
