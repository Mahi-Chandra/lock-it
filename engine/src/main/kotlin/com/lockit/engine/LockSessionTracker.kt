package com.lockit.engine

import android.content.Context
import com.lockit.core.model.AppRule
import com.lockit.core.model.LockItSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface LockLauncher {
    fun launchLockScreen(packageName: String)
}

@Singleton
class LockSessionTracker
@Inject
constructor(@ApplicationContext context: Context) {
    private val engine =
        LockDecisionEngine(
            ownPackage = context.packageName,
            launcherPackages = resolveLauncherPackages(context),
        )
    private val lock = Any()

    fun refreshLauncherPackages(context: Context) {
        val launchers = resolveLauncherPackages(context)
        synchronized(lock) {
            engine.updateLauncherPackages(launchers)
        }
    }

    fun onForegroundChanged(
        packageName: String,
        nowMillis: Long,
        settings: LockItSettings,
        rulesByPackage: Map<String, AppRule>,
    ): LockDecision = synchronized(lock) {
        engine.onForegroundChanged(packageName, nowMillis, settings, rulesByPackage)
    }

    fun onProtectionResumed(
        nowMillis: Long,
        settings: LockItSettings,
        rulesByPackage: Map<String, AppRule>,
    ): LockDecision = synchronized(lock) {
        engine.onProtectionResumed(nowMillis, settings, rulesByPackage)
    }

    fun onUnlocked(packageName: String, nowMillis: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            engine.onUnlocked(packageName, nowMillis)
        }
    }

    fun onScreenOff(nowMillis: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            engine.onScreenOff(nowMillis)
        }
    }

    fun reset() {
        synchronized(lock) {
            engine.reset()
        }
    }
}
