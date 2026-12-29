package com.lockit.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [AppRuleEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(LockItTypeConverters::class)
abstract class LockItDatabase : RoomDatabase() {
    abstract fun appRuleDao(): AppRuleDao
}
