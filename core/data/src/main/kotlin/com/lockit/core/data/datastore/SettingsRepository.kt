package com.lockit.core.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.LockType
import com.lockit.core.model.ThemeMode
import com.lockit.core.model.Timeout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

object SettingsKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val DEFAULT_LOCK_TYPE = stringPreferencesKey("default_lock_type")
    val DEFAULT_TIMEOUT = stringPreferencesKey("default_timeout")
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val ONBOARDING_STEP = intPreferencesKey("onboarding_step")
    val PENDING_LOCK_TYPE = stringPreferencesKey("pending_lock_type")
    val PROTECTION_ENABLED = booleanPreferencesKey("protection_enabled")
    val PAUSED_UNTIL = longPreferencesKey("paused_until")
    val PROTECTION_STARTED_AT = longPreferencesKey("protection_started_at")
}

interface SettingsRepository {
    val settings: Flow<LockItSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setBiometricEnabled(enabled: Boolean)

    suspend fun setDefaultLockType(lockType: LockType)

    suspend fun setDefaultTimeout(timeout: Timeout)

    suspend fun setOnboardingDone(done: Boolean)

    suspend fun setOnboardingStep(step: Int)

    suspend fun setPendingLockType(lockType: LockType)

    suspend fun setProtectionEnabled(enabled: Boolean)

    suspend fun setPausedUntil(pausedUntilMillis: Long)

    suspend fun setProtectionStartedAt(startedAtMillis: Long)
}

@Singleton
class DataStoreSettingsRepository
@Inject
constructor(private val dataStore: DataStore<Preferences>) :
    SettingsRepository {
    override val settings: Flow<LockItSettings> =
        dataStore.data.map { prefs ->
            LockItSettings(
                themeMode = prefs[SettingsKeys.THEME_MODE].toEnumOrDefault(ThemeMode.LIGHT),
                biometricEnabled = prefs[SettingsKeys.BIOMETRIC_ENABLED] ?: false,
                defaultLockType = prefs[SettingsKeys.DEFAULT_LOCK_TYPE].toEnumOrDefault(LockType.PIN),
                defaultTimeout = prefs[SettingsKeys.DEFAULT_TIMEOUT].toEnumOrDefault(Timeout.TWO_MIN),
                onboardingDone = prefs[SettingsKeys.ONBOARDING_DONE] ?: false,
                onboardingStep = prefs[SettingsKeys.ONBOARDING_STEP] ?: 0,
                pendingLockType = prefs[SettingsKeys.PENDING_LOCK_TYPE].toEnumOrDefault(LockType.PIN),
                protectionEnabled = prefs[SettingsKeys.PROTECTION_ENABLED] ?: true,
                pausedUntil = prefs[SettingsKeys.PAUSED_UNTIL] ?: 0L,
                protectionStartedAt = prefs[SettingsKeys.PROTECTION_STARTED_AT] ?: 0L,
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[SettingsKeys.THEME_MODE] = mode.name }
    }

    override suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { it[SettingsKeys.BIOMETRIC_ENABLED] = enabled }
    }

    override suspend fun setDefaultLockType(lockType: LockType) {
        dataStore.edit { it[SettingsKeys.DEFAULT_LOCK_TYPE] = lockType.name }
    }

    override suspend fun setDefaultTimeout(timeout: Timeout) {
        dataStore.edit { it[SettingsKeys.DEFAULT_TIMEOUT] = timeout.name }
    }

    override suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[SettingsKeys.ONBOARDING_DONE] = done }
    }

    override suspend fun setOnboardingStep(step: Int) {
        dataStore.edit { it[SettingsKeys.ONBOARDING_STEP] = step }
    }

    override suspend fun setPendingLockType(lockType: LockType) {
        dataStore.edit { it[SettingsKeys.PENDING_LOCK_TYPE] = lockType.name }
    }

    override suspend fun setProtectionEnabled(enabled: Boolean) {
        dataStore.edit { it[SettingsKeys.PROTECTION_ENABLED] = enabled }
    }

    override suspend fun setPausedUntil(pausedUntilMillis: Long) {
        dataStore.edit { it[SettingsKeys.PAUSED_UNTIL] = pausedUntilMillis }
    }

    override suspend fun setProtectionStartedAt(startedAtMillis: Long) {
        dataStore.edit { it[SettingsKeys.PROTECTION_STARTED_AT] = startedAtMillis }
    }
}

private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
    if (this == null) return default
    return enumValues<T>().firstOrNull { it.name == this } ?: default
}
