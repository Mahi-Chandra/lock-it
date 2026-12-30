package com.lockit.core.model

const val PAUSED_INDEFINITELY = Long.MAX_VALUE

data class LockItSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val biometricEnabled: Boolean = false,
    val defaultLockType: LockType = LockType.PIN,
    val defaultTimeout: Timeout = Timeout.TWO_MIN,
    val onboardingDone: Boolean = false,
    val onboardingStep: Int = 0,
    val pendingLockType: LockType = LockType.PIN,
    val protectionEnabled: Boolean = true,
    val pausedUntil: Long = 0L,
    val protectionStartedAt: Long = 0L,
)
