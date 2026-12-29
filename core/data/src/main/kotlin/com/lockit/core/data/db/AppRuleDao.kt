package com.lockit.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AppRuleDao {
    @Query("SELECT * FROM app_rules")
    fun observeAll(): Flow<List<AppRuleEntity>>

    @Query("SELECT COUNT(*) FROM app_rules WHERE locked = 1")
    fun observeLockedCount(): Flow<Int>

    @Query("SELECT * FROM app_rules WHERE packageName = :packageName LIMIT 1")
    fun observeRule(packageName: String): Flow<AppRuleEntity?>

    @Query("SELECT * FROM app_rules WHERE packageName = :packageName LIMIT 1")
    suspend fun getRule(packageName: String): AppRuleEntity?

    @Upsert
    suspend fun upsert(rule: AppRuleEntity)

    @Query("DELETE FROM app_rules WHERE packageName = :packageName")
    suspend fun delete(packageName: String)
}
