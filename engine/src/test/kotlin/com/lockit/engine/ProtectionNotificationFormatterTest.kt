package com.lockit.engine

import com.lockit.core.model.LockItSettings
import com.lockit.core.model.PAUSED_INDEFINITELY
import org.junit.Assert.assertEquals
import org.junit.Test

class ProtectionNotificationFormatterTest {
    @Test
    fun formatsPermissionsNeededWhenRevoked() {
        val text =
            formatProtectionNotificationText(
                settings = LockItSettings(),
                lockedCount = 3,
                nowMillis = 1_000L,
                permissionsGranted = false,
            )
        assertEquals("Permissions needed — tap to fix", text)
    }

    @Test
    fun formatsProtectedCountsSingularAndPlural() {
        assertEquals(
            "Lock It is protecting 0 apps",
            formatProtectionNotificationText(LockItSettings(), 0, 1_000L, true),
        )
        assertEquals(
            "Lock It is protecting 1 app",
            formatProtectionNotificationText(LockItSettings(), 1, 1_000L, true),
        )
        assertEquals(
            "Lock It is protecting 5 apps",
            formatProtectionNotificationText(LockItSettings(), 5, 1_000L, true),
        )
    }

    @Test
    fun formatsTimedAndIndefinitePauseMessages() {
        val now = 10_000L
        val timed = LockItSettings(pausedUntil = now + 90_000L)
        assertEquals(
            "Paused · 01:30 left",
            formatProtectionNotificationText(timed, 3, now, true),
        )

        val indefinite = LockItSettings(pausedUntil = PAUSED_INDEFINITELY)
        assertEquals(
            "Protection is paused until you turn it on",
            formatProtectionNotificationText(indefinite, 3, now, true),
        )
    }
}
