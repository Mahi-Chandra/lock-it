package com.lockit.engine

import com.lockit.core.model.AppRule
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.PAUSED_INDEFINITELY
import com.lockit.core.model.Timeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class LockDecisionEngineTest {
    private val ownPkg = "com.lockit.app"
    private val launcherPkg = "com.android.launcher"
    private val systemUiPkg = "com.android.systemui"
    private val bankPkg = "com.example.bank"
    private val galleryPkg = "com.example.gallery"
    private val unlockedAppPkg = "com.example.notes"

    private lateinit var engine: LockDecisionEngine

    private val defaultSettings =
        LockItSettings(
            protectionEnabled = true,
            defaultTimeout = Timeout.TWO_MIN,
            pausedUntil = 0L,
        )

    private val rules =
        mapOf(
            bankPkg to AppRule(bankPkg, locked = true, customTimeout = Timeout.IMMEDIATELY),
            galleryPkg to AppRule(galleryPkg, locked = true, customTimeout = null),
            unlockedAppPkg to AppRule(unlockedAppPkg, locked = false),
        )

    @Before
    fun setUp() {
        engine =
            LockDecisionEngine(
                ownPackage = ownPkg,
                systemPackages = setOf(systemUiPkg),
                launcherPackages = setOf(launcherPkg),
            )
    }

    @Test
    fun unlockedOrUnlistedApp_doesNothing() {
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(unlockedAppPkg, 1_000L, defaultSettings, rules),
        )
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged("com.example.other", 2_000L, defaultSettings, rules),
        )
    }

    @Test
    fun pausedOrDisabledProtection_doesNothing() {
        val timedPause = defaultSettings.copy(pausedUntil = 10_000L)
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(bankPkg, 5_000L, timedPause, rules),
        )

        val indefinitePause = defaultSettings.copy(pausedUntil = PAUSED_INDEFINITELY)
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(bankPkg, 999_000L, indefinitePause, rules),
        )

        val disabled = defaultSettings.copy(protectionEnabled = false)
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(bankPkg, 1_000L, disabled, rules),
        )
    }

    @Test
    fun expiredTimedPause_locksApp() {
        val expiredPause = defaultSettings.copy(pausedUntil = 10_000L)
        assertEquals(
            LockDecision.Lock(bankPkg),
            engine.onForegroundChanged(bankPkg, 10_000L, expiredPause, rules),
        )
    }

    @Test
    fun immediateTimeout_locksOnSwitchInButNotRightAfterUnlock() {
        assertEquals(
            LockDecision.Lock(bankPkg),
            engine.onForegroundChanged(bankPkg, 1_000L, defaultSettings, rules),
        )

        // User unlocks bank app; LockActivity (ownPkg) closes and bank resumes
        engine.onUnlocked(bankPkg, 2_000L)
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(ownPkg, 2_010L, defaultSettings, rules),
        )
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(bankPkg, 2_050L, defaultSettings, rules),
        )

        // Switching to another app and back locks immediately
        engine.onForegroundChanged(unlockedAppPkg, 3_000L, defaultSettings, rules)
        assertEquals(
            LockDecision.Lock(bankPkg),
            engine.onForegroundChanged(bankPkg, 3_500L, defaultSettings, rules),
        )
    }

    @Test
    fun timedTimeout_measuresFromLastLeftForeground() {
        assertEquals(
            LockDecision.Lock(galleryPkg),
            engine.onForegroundChanged(galleryPkg, 1_000L, defaultSettings, rules),
        )
        engine.onUnlocked(galleryPkg, 2_000L)

        // User stays inside gallery for 10 minutes -> leaves at 602_000
        engine.onForegroundChanged(launcherPkg, 602_000L, defaultSettings, rules)
        assertEquals(602_000L, engine.getRecord(galleryPkg)?.lastLeftForegroundAt)

        // Returns 60 seconds after leaving (< 2 min) -> stays unlocked
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(galleryPkg, 662_000L, defaultSettings, rules),
        )

        // Leaves again and returns after 120 seconds (>= 2 min) -> locks
        engine.onForegroundChanged(unlockedAppPkg, 700_000L, defaultSettings, rules)
        assertEquals(
            LockDecision.Lock(galleryPkg),
            engine.onForegroundChanged(galleryPkg, 820_000L, defaultSettings, rules),
        )
    }

    @Test
    fun perAppTimeoutOverride_overridesDefaultTimeout() {
        val fiveMinDefault = defaultSettings.copy(defaultTimeout = Timeout.FIVE_MIN)
        // Bank overrides to IMMEDIATELY, so even after 1s away it locks
        engine.onForegroundChanged(bankPkg, 1_000L, fiveMinDefault, rules)
        engine.onUnlocked(bankPkg, 2_000L)
        engine.onForegroundChanged(launcherPkg, 3_000L, fiveMinDefault, rules)
        assertEquals(
            LockDecision.Lock(bankPkg),
            engine.onForegroundChanged(bankPkg, 4_000L, fiveMinDefault, rules),
        )

        // Gallery inherits 5 min default, so returning after 3 min stays unlocked
        engine.onForegroundChanged(galleryPkg, 10_000L, fiveMinDefault, rules)
        engine.onUnlocked(galleryPkg, 11_000L)
        engine.onForegroundChanged(launcherPkg, 12_000L, fiveMinDefault, rules)
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(galleryPkg, 192_000L, fiveMinDefault, rules),
        )
    }

    @Test
    fun ownPackage_systemUi_andRotation_behaveCorrectly() {
        engine.onForegroundChanged(galleryPkg, 1_000L, defaultSettings, rules)
        engine.onUnlocked(galleryPkg, 2_000L)

        // Lock It itself does NOT mark gallery as left
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(ownPkg, 3_000L, defaultSettings, rules),
        )
        assertNull(engine.getRecord(galleryPkg)?.lastLeftForegroundAt)

        // Duplicate event (rotation) does nothing
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(galleryPkg, 4_000L, defaultSettings, rules),
        )

        // System UI is ignored for locking itself
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(systemUiPkg, 5_000L, defaultSettings, rules),
        )
    }

    @Test
    fun rapidAppSwitching_keepsUnlockWithinTimeout() {
        engine.onForegroundChanged(galleryPkg, 1_000L, defaultSettings, rules)
        engine.onUnlocked(galleryPkg, 1_500L)

        engine.onForegroundChanged(unlockedAppPkg, 2_000L, defaultSettings, rules)
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(galleryPkg, 2_500L, defaultSettings, rules),
        )
        engine.onForegroundChanged(launcherPkg, 3_000L, defaultSettings, rules)
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(galleryPkg, 3_200L, defaultSettings, rules),
        )
    }

    @Test
    fun protectionResumedWhileInsideLockedApp_locksImmediately() {
        val paused = defaultSettings.copy(pausedUntil = PAUSED_INDEFINITELY)
        assertEquals(
            LockDecision.DoNothing,
            engine.onForegroundChanged(bankPkg, 1_000L, paused, rules),
        )

        // User resumes protection while bank is still open
        assertEquals(
            LockDecision.Lock(bankPkg),
            engine.onProtectionResumed(5_000L, defaultSettings, rules),
        )
    }

    @Test
    fun screenOff_marksCurrentAppLeftForTimeoutExpiry() {
        engine.onForegroundChanged(galleryPkg, 1_000L, defaultSettings, rules)
        engine.onUnlocked(galleryPkg, 2_000L)
        engine.onScreenOff(10_000L)
        assertEquals(10_000L, engine.getRecord(galleryPkg)?.lastLeftForegroundAt)

        // Returning after > 2 min while screen off triggers lock when re-evaluated
        assertEquals(
            LockDecision.Lock(galleryPkg),
            engine.onProtectionResumed(150_000L, defaultSettings, rules),
        )
    }

    @Test
    fun resetAfterReboot_clearsUnlockStateAndLocksAgain() {
        engine.onForegroundChanged(galleryPkg, 1_000L, defaultSettings, rules)
        engine.onUnlocked(galleryPkg, 2_000L)
        engine.onForegroundChanged(launcherPkg, 3_000L, defaultSettings, rules)

        engine.reset()
        assertEquals(
            LockDecision.Lock(galleryPkg),
            engine.onForegroundChanged(galleryPkg, 4_000L, defaultSettings, rules),
        )
    }
}
