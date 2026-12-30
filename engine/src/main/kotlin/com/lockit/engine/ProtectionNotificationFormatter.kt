package com.lockit.engine

import com.lockit.core.common.formatRemainingCountdown
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.PAUSED_INDEFINITELY

fun formatProtectionNotificationText(
    settings: LockItSettings,
    lockedCount: Int,
    nowMillis: Long,
    permissionsGranted: Boolean,
): String = when {
    !permissionsGranted -> "Permissions needed — tap to fix"
    settings.pausedUntil == PAUSED_INDEFINITELY -> "Protection is paused until you turn it on"
    settings.pausedUntil > nowMillis ->
        "Paused · ${formatRemainingCountdown(settings.pausedUntil - nowMillis)} left"
    lockedCount == 1 -> "Lock It is protecting 1 app"
    else -> "Lock It is protecting $lockedCount apps"
}
