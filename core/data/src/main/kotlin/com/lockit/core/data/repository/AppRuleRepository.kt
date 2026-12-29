package com.lockit.core.data.repository

import com.lockit.core.data.db.AppRuleDao
import com.lockit.core.data.db.AppRuleEntity
import com.lockit.core.data.db.toDomain
import com.lockit.core.model.AppRule
import com.lockit.core.model.LockType
import com.lockit.core.model.Timeout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface AppRuleRepository {
    fun observeAllRules(): Flow<List<AppRule>>

    fun observeLockedCount(): Flow<Int>

    fun observeRule(packageName: String): Flow<AppRule?>

    suspend fun getRule(packageName: String): AppRule?

    suspend fun setLocked(
        packageName: String,
        locked: Boolean,
    )

    suspend fun updateCustomRule(
        packageName: String,
        customLockType: LockType?,
        customTimeout: Timeout?,
        customCredentialId: String?,
    )

    suspend fun resetToDefault(packageName: String)
}

fun resolveEffectiveLockType(
    rule: AppRule?,
    defaultLockType: LockType,
): LockType = rule?.customLockType ?: defaultLockType

fun resolveEffectiveTimeout(
    rule: AppRule?,
    defaultTimeout: Timeout,
): Timeout = rule?.customTimeout ?: defaultTimeout

@Singleton
class RoomAppRuleRepository
@Inject
constructor(
    private val dao: AppRuleDao,
) : AppRuleRepository {
    override fun observeAllRules(): Flow<List<AppRule>> = dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeLockedCount(): Flow<Int> = dao.observeLockedCount()

    override fun observeRule(packageName: String): Flow<AppRule?> = dao.observeRule(packageName).map { it?.toDomain() }

    override suspend fun getRule(packageName: String): AppRule? = dao.getRule(packageName)?.toDomain()

    override suspend fun setLocked(
        packageName: String,
        locked: Boolean,
    ) {
        val existing = dao.getRule(packageName)
        val updated =
            existing?.copy(locked = locked)
                ?: AppRuleEntity(packageName = packageName, locked = locked)
        dao.upsert(updated)
    }

    override suspend fun updateCustomRule(
        packageName: String,
        customLockType: LockType?,
        customTimeout: Timeout?,
        customCredentialId: String?,
    ) {
        val existing = dao.getRule(packageName)
        val updated =
            (existing ?: AppRuleEntity(packageName = packageName, locked = true)).copy(
                customLockType = customLockType,
                customTimeout = customTimeout,
                customCredentialId = customCredentialId,
            )
        dao.upsert(updated)
    }

    override suspend fun resetToDefault(packageName: String) {
        val existing = dao.getRule(packageName) ?: return
        dao.upsert(
            existing.copy(
                customLockType = null,
                customTimeout = null,
                customCredentialId = null,
            ),
        )
    }
}
