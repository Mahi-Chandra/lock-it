package com.lockit.feature.home

import app.cash.turbine.test
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.PAUSED_INDEFINITELY
import com.lockit.core.model.ProtectionState
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settingsFlow = MutableStateFlow(LockItSettings())
    private val lockedCountFlow = MutableStateFlow(0)
    private val settingsRepository = mockk<SettingsRepository>(relaxed = true)
    private val appRuleRepository = mockk<AppRuleRepository>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { settingsRepository.settings } returns settingsFlow
        every { appRuleRepository.observeLockedCount() } returns lockedCountFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun protectedStateAndLockedCount_flowFromRepositories() = runTest {
        settingsFlow.value =
            LockItSettings(
                protectionEnabled = true,
                protectionStartedAt = 1_000L,
                pausedUntil = 0L,
            )
        lockedCountFlow.value = 5
        val vm = createViewModel()

        vm.uiState.test {
            skipItems(1)
            val state = awaitItem()
            assertEquals(ProtectionState.PROTECTED, state.protectionState)
            assertEquals(5, state.lockedAppsCount)
            assertEquals(1_000L, state.protectionStartedAt)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun pausedState_coversTimedAndIndefinitePauses() = runTest {
        val now = 10_000L
        settingsFlow.value = LockItSettings(protectionEnabled = true, pausedUntil = now + 60_000L)
        val vm = createViewModel()

        vm.uiState.test {
            skipItems(1)
            vm.onTick(now)
            val timed = awaitItem()
            assertEquals(ProtectionState.PAUSED, timed.protectionState)
            assertEquals(now + 60_000L, timed.pausedUntil)

            settingsFlow.value = LockItSettings(protectionEnabled = true, pausedUntil = PAUSED_INDEFINITELY)
            val indefinite = awaitItem()
            assertEquals(ProtectionState.PAUSED, indefinite.protectionState)
            assertEquals(PAUSED_INDEFINITELY, indefinite.pausedUntil)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun unprotectedState_whenProtectionDisabled() = runTest {
        settingsFlow.value = LockItSettings(protectionEnabled = false, pausedUntil = 0L)
        val vm = createViewModel()

        vm.uiState.test {
            skipItems(1)
            val state = awaitItem()
            assertEquals(ProtectionState.UNPROTECTED, state.protectionState)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun healthIssue_flipsHomeToUnprotectedUntilCleared() = runTest {
        settingsFlow.value = LockItSettings(protectionEnabled = true, pausedUntil = 0L)
        val vm = createViewModel()

        vm.uiState.test {
            assertEquals(ProtectionState.PROTECTED, awaitItem().protectionState)

            vm.setHealthIssue("Usage access is turned off")
            val degraded = awaitItem()
            assertEquals(ProtectionState.UNPROTECTED, degraded.protectionState)
            assertEquals("Usage access is turned off", degraded.healthIssueMessage)

            vm.setHealthIssue(null)
            assertEquals(ProtectionState.PROTECTED, awaitItem().protectionState)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun pauseSheet_opensAndDismisses() = runTest {
        val vm = createViewModel()

        vm.uiState.test {
            assertFalse(awaitItem().showPauseSheet)

            vm.openPauseSheet()
            assertTrue(awaitItem().showPauseSheet)

            vm.dismissPauseSheet()
            assertFalse(awaitItem().showPauseSheet)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun pauseFor_persistsExpectedTargetForAllDurations() = runTest {
        val now = 50_000L
        val vm = createViewModel()

        vm.pauseFor(PauseDuration.FIVE_MIN, currentMillis = now)
        advanceUntilIdle()
        coVerify { settingsRepository.setPausedUntil(now + PauseDuration.FIVE_MIN.millis) }

        vm.pauseFor(PauseDuration.FIFTEEN_MIN, currentMillis = now)
        advanceUntilIdle()
        coVerify { settingsRepository.setPausedUntil(now + PauseDuration.FIFTEEN_MIN.millis) }

        vm.pauseFor(PauseDuration.ONE_HOUR, currentMillis = now)
        advanceUntilIdle()
        coVerify { settingsRepository.setPausedUntil(now + PauseDuration.ONE_HOUR.millis) }

        vm.pauseFor(PauseDuration.INDEFINITE, currentMillis = now)
        advanceUntilIdle()
        coVerify { settingsRepository.setPausedUntil(PAUSED_INDEFINITELY) }
    }

    @Test
    fun resumeProtection_clearsPauseAndUpdatesStartTime() = runTest {
        val now = 123_456L
        val vm = createViewModel()

        vm.resumeProtection(currentMillis = now)
        advanceUntilIdle()

        coVerify { settingsRepository.setProtectionEnabled(true) }
        coVerify { settingsRepository.setPausedUntil(0L) }
        coVerify { settingsRepository.setProtectionStartedAt(now) }
    }

    @Test
    fun onTick_autoResumesWhenTimedPauseExpires() = runTest {
        val target = 20_000L
        settingsFlow.value = LockItSettings(protectionEnabled = true, pausedUntil = target)
        val vm = createViewModel()

        vm.uiState.test {
            skipItems(1)
            vm.onTick(target - 1_000L)
            assertEquals(ProtectionState.PAUSED, awaitItem().protectionState)

            vm.onTick(target)
            advanceUntilIdle()
            coVerify { settingsRepository.setProtectionEnabled(true) }
            coVerify { settingsRepository.setPausedUntil(0L) }
            coVerify { settingsRepository.setProtectionStartedAt(target) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun disableProtection_clearsPauseAndDisablesProtection() = runTest {
        val vm = createViewModel()

        vm.disableProtection()
        advanceUntilIdle()

        coVerify { settingsRepository.setProtectionEnabled(false) }
        coVerify { settingsRepository.setPausedUntil(0L) }
    }

    private fun createViewModel(): HomeViewModel = HomeViewModel(
        settingsRepository = settingsRepository,
        appRuleRepository = appRuleRepository,
    )
}
