package com.lockit.engine

import com.lockit.core.model.AppRule
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.PAUSED_INDEFINITELY
import com.lockit.core.model.Timeout

data class UnlockRecord(val lastUnlockedAt: Long, val lastLeftForegroundAt: Long? = null)

sealed interface LockDecision {
    data object DoNothing : LockDecision

    data class Lock(val packageName: String) : LockDecision
}

class LockDecisionEngine(
    private val ownPackage: String,
    private val systemPackages: Set<String> = DEFAULT_SYSTEM_PACKAGES,
    private var launcherPackages: Set<String> = emptySet(),
) {
    private val records = mutableMapOf<String, UnlockRecord>()
    var currentForegroundPackage: String? = null
        private set

    fun updateLauncherPackages(packages: Set<String>) {
        launcherPackages = packages
    }

    fun onForegroundChanged(
        packageName: String,
        nowMillis: Long,
        settings: LockItSettings,
        rulesByPackage: Map<String, AppRule>,
    ): LockDecision {
        val ignored = packageName.isBlank() || packageName == ownPackage || packageName == currentForegroundPackage
        if (ignored) return LockDecision.DoNothing

        val previous = currentForegroundPackage
        if (previous != null) {
            markLeftForeground(previous, nowMillis)
        }
        currentForegroundPackage = packageName

        return evaluatePackage(
            packageName = packageName,
            nowMillis = nowMillis,
            settings = settings,
            rulesByPackage = rulesByPackage,
            justSwitchedIn = true,
        )
    }

    fun onProtectionResumed(
        nowMillis: Long,
        settings: LockItSettings,
        rulesByPackage: Map<String, AppRule>,
    ): LockDecision {
        val pkg = currentForegroundPackage ?: return LockDecision.DoNothing
        return evaluatePackage(
            packageName = pkg,
            nowMillis = nowMillis,
            settings = settings,
            rulesByPackage = rulesByPackage,
            justSwitchedIn = false,
        )
    }

    fun onUnlocked(packageName: String, nowMillis: Long) {
        records[packageName] = UnlockRecord(lastUnlockedAt = nowMillis, lastLeftForegroundAt = null)
        currentForegroundPackage = packageName
    }

    fun onScreenOff(nowMillis: Long) {
        val pkg = currentForegroundPackage ?: return
        markLeftForeground(pkg, nowMillis)
    }

    fun reset() {
        records.clear()
        currentForegroundPackage = null
    }

    fun getRecord(packageName: String): UnlockRecord? = records[packageName]

    private fun markLeftForeground(packageName: String, nowMillis: Long) {
        val existing = records[packageName] ?: return
        if (existing.lastLeftForegroundAt == null) {
            records[packageName] = existing.copy(lastLeftForegroundAt = nowMillis)
        }
    }

    private fun evaluatePackage(
        packageName: String,
        nowMillis: Long,
        settings: LockItSettings,
        rulesByPackage: Map<String, AppRule>,
        justSwitchedIn: Boolean,
    ): LockDecision {
        val rule = rulesByPackage[packageName]
        val shouldSkip =
            isProtectionPaused(settings, nowMillis) ||
                packageName in systemPackages ||
                packageName in launcherPackages ||
                rule == null ||
                !rule.locked
        if (shouldSkip) return LockDecision.DoNothing

        val effectiveTimeout = rule!!.customTimeout ?: settings.defaultTimeout
        val shouldLock = shouldLockForRecord(records[packageName], effectiveTimeout, nowMillis, justSwitchedIn)
        return if (shouldLock) LockDecision.Lock(packageName) else LockDecision.DoNothing
    }

    companion object {
        val DEFAULT_SYSTEM_PACKAGES: Set<String> =
            setOf(
                "com.android.systemui",
            )
    }
}

private fun isProtectionPaused(settings: LockItSettings, nowMillis: Long): Boolean = !settings.protectionEnabled ||
    settings.pausedUntil == PAUSED_INDEFINITELY ||
    (settings.pausedUntil > 0L && nowMillis < settings.pausedUntil)

private fun shouldLockForRecord(
    record: UnlockRecord?,
    effectiveTimeout: Timeout,
    nowMillis: Long,
    justSwitchedIn: Boolean,
): Boolean = when {
    record == null -> true
    effectiveTimeout == Timeout.IMMEDIATELY -> justSwitchedIn || record.lastLeftForegroundAt != null
    record.lastLeftForegroundAt == null -> false
    else -> nowMillis - record.lastLeftForegroundAt >= effectiveTimeout.millis
}
