@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.lockit.core.data.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.lockit.core.model.LockType
import com.lockit.core.model.PAUSED_INDEFINITELY
import com.lockit.core.model.ThemeMode
import com.lockit.core.model.Timeout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun defaults_matchSpec() = runTest(UnconfinedTestDispatcher()) {
        val repo = createRepository(this)
        val defaults = repo.settings.first()

        assertEquals(ThemeMode.LIGHT, defaults.themeMode)
        assertFalse(defaults.biometricEnabled)
        assertEquals(LockType.PIN, defaults.defaultLockType)
        assertEquals(Timeout.TWO_MIN, defaults.defaultTimeout)
        assertFalse(defaults.onboardingDone)
        assertTrue(defaults.protectionEnabled)
        assertEquals(0L, defaults.pausedUntil)
        assertEquals(0L, defaults.protectionStartedAt)
    }

    @Test
    fun setters_persistAllFields() = runTest(UnconfinedTestDispatcher()) {
        val repo = createRepository(this)

        repo.setThemeMode(ThemeMode.AMOLED)
        repo.setBiometricEnabled(true)
        repo.setDefaultLockType(LockType.PATTERN)
        repo.setDefaultTimeout(Timeout.FIVE_MIN)
        repo.setOnboardingDone(true)
        repo.setProtectionEnabled(false)
        repo.setPausedUntil(PAUSED_INDEFINITELY)
        repo.setProtectionStartedAt(123_456L)

        val updated = repo.settings.first()
        assertEquals(ThemeMode.AMOLED, updated.themeMode)
        assertTrue(updated.biometricEnabled)
        assertEquals(LockType.PATTERN, updated.defaultLockType)
        assertEquals(Timeout.FIVE_MIN, updated.defaultTimeout)
        assertTrue(updated.onboardingDone)
        assertFalse(updated.protectionEnabled)
        assertEquals(PAUSED_INDEFINITELY, updated.pausedUntil)
        assertEquals(123_456L, updated.protectionStartedAt)
    }

    @Test
    fun invalidStoredEnums_fallBackToDefaults() = runTest(UnconfinedTestDispatcher()) {
        val dataStore =
            PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { tempFolder.newFile("invalid_enums.preferences_pb") },
            )
        dataStore.edit { prefs ->
            prefs[SettingsKeys.THEME_MODE] = "NON_EXISTENT"
            prefs[SettingsKeys.DEFAULT_LOCK_TYPE] = "FACE_ID"
            prefs[SettingsKeys.DEFAULT_TIMEOUT] = "FOREVER"
        }

        val repo = DataStoreSettingsRepository(dataStore)
        val result = repo.settings.first()

        assertEquals(ThemeMode.LIGHT, result.themeMode)
        assertEquals(LockType.PIN, result.defaultLockType)
        assertEquals(Timeout.TWO_MIN, result.defaultTimeout)
    }

    private fun createRepository(scope: TestScope): DataStoreSettingsRepository {
        val dataStore =
            PreferenceDataStoreFactory.create(
                scope = scope.backgroundScope,
                produceFile = { tempFolder.newFile("test_${System.nanoTime()}.preferences_pb") },
            )
        return DataStoreSettingsRepository(dataStore)
    }
}
