package com.lockit.core.data.repository

import app.cash.turbine.test
import com.lockit.core.data.db.AppRuleDao
import com.lockit.core.data.db.AppRuleEntity
import com.lockit.core.model.AppRule
import com.lockit.core.model.LockType
import com.lockit.core.model.Timeout
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomAppRuleRepositoryTest {
    private val dao = mockk<AppRuleDao>(relaxed = true)
    private val repository = RoomAppRuleRepository(dao)

    @Test
    fun observeAllRules_mapsEntitiesToDomain() = runTest {
        every { dao.observeAll() } returns
            flowOf(
                listOf(
                    AppRuleEntity(
                        packageName = "com.example.bank",
                        locked = true,
                        customLockType = LockType.PATTERN,
                        customTimeout = Timeout.IMMEDIATELY,
                        customCredentialId = "cred-1",
                    ),
                ),
            )

        repository.observeAllRules().test {
            assertEquals(
                listOf(
                    AppRule(
                        packageName = "com.example.bank",
                        locked = true,
                        customLockType = LockType.PATTERN,
                        customTimeout = Timeout.IMMEDIATELY,
                        customCredentialId = "cred-1",
                    ),
                ),
                awaitItem(),
            )
            awaitComplete()
        }
    }

    @Test
    fun setLocked_createsNewRuleWhenMissing() = runTest {
        coEvery { dao.getRule("com.example.mail") } returns null

        repository.setLocked("com.example.mail", locked = true)

        coVerify {
            dao.upsert(AppRuleEntity(packageName = "com.example.mail", locked = true))
        }
    }

    @Test
    fun setLocked_preservesCustomOverridesWhenUpdating() = runTest {
        val existing =
            AppRuleEntity(
                packageName = "com.example.bank",
                locked = true,
                customLockType = LockType.PASSWORD,
                customTimeout = Timeout.FIVE_MIN,
                customCredentialId = "cred-2",
            )
        coEvery { dao.getRule("com.example.bank") } returns existing

        repository.setLocked("com.example.bank", locked = false)

        coVerify {
            dao.upsert(existing.copy(locked = false))
        }
    }

    @Test
    fun resetToDefault_clearsCustomFieldsAndKeepsLockedState() = runTest {
        val existing =
            AppRuleEntity(
                packageName = "com.example.bank",
                locked = true,
                customLockType = LockType.PATTERN,
                customTimeout = Timeout.IMMEDIATELY,
                customCredentialId = "cred-3",
            )
        coEvery { dao.getRule("com.example.bank") } returns existing

        repository.resetToDefault("com.example.bank")

        coVerify {
            dao.upsert(
                AppRuleEntity(
                    packageName = "com.example.bank",
                    locked = true,
                    customLockType = null,
                    customTimeout = null,
                    customCredentialId = null,
                ),
            )
        }
    }

    @Test
    fun resolveEffectiveSettings_usesCustomOverrideOrFallsBackToDefault() {
        val defaultOnly = AppRule(packageName = "a", locked = true)
        val overridden =
            AppRule(
                packageName = "b",
                locked = true,
                customLockType = LockType.PASSWORD,
                customTimeout = Timeout.IMMEDIATELY,
            )

        assertEquals(LockType.PIN, resolveEffectiveLockType(defaultOnly, LockType.PIN))
        assertEquals(Timeout.TWO_MIN, resolveEffectiveTimeout(defaultOnly, Timeout.TWO_MIN))
        assertEquals(LockType.PASSWORD, resolveEffectiveLockType(overridden, LockType.PIN))
        assertEquals(Timeout.IMMEDIATELY, resolveEffectiveTimeout(overridden, Timeout.TWO_MIN))
        assertEquals(LockType.PATTERN, resolveEffectiveLockType(null, LockType.PATTERN))
        assertEquals(Timeout.FIVE_MIN, resolveEffectiveTimeout(null, Timeout.FIVE_MIN))
    }
}
