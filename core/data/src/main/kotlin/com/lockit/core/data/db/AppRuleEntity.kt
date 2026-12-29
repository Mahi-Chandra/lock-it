package com.lockit.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.lockit.core.model.AppRule
import com.lockit.core.model.LockType
import com.lockit.core.model.Timeout

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val locked: Boolean,
    val customLockType: LockType? = null,
    val customTimeout: Timeout? = null,
    val customCredentialId: String? = null,
)

fun AppRuleEntity.toDomain(): AppRule = AppRule(
    packageName = packageName,
    locked = locked,
    customLockType = customLockType,
    customTimeout = customTimeout,
    customCredentialId = customCredentialId,
)

fun AppRule.toEntity(): AppRuleEntity = AppRuleEntity(
    packageName = packageName,
    locked = locked,
    customLockType = customLockType,
    customTimeout = customTimeout,
    customCredentialId = customCredentialId,
)
