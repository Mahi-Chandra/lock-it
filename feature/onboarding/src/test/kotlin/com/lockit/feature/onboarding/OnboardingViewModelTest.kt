package com.lockit.feature.onboarding

import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.LockType
import com.lockit.core.security.BiometricHelper
import com.lockit.core.security.CredentialManager
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settingsRepository = mockk<SettingsRepository>(relaxed = true)
    private val credentialManager = mockk<CredentialManager>(relaxed = true)
    private val biometricHelper = mockk<BiometricHelper>()
    private val permissionChecker = mockk<PermissionStatusChecker>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { biometricHelper.isAvailable() } returns true
        every { permissionChecker.check() } returns OnboardingPermissions()
        every { settingsRepository.settings } returns flowOf(LockItSettings())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pinFlow_completesAllFiveStepsAndPersistsCredential() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isReady)
        assertEquals(ONBOARDING_STEP_WELCOME, vm.uiState.value.step)

        vm.startOnboarding()
        advanceUntilIdle()
        assertEquals(ONBOARDING_STEP_CHOOSE_LOCK, vm.uiState.value.step)

        vm.selectLockType(LockType.PIN)
        vm.confirmLockTypeChoice()
        advanceUntilIdle()
        assertEquals(ONBOARDING_STEP_SET_LOCK, vm.uiState.value.step)

        // Create PIN 1234
        "1234".forEach { vm.onPinDigit(it.toString()) }
        assertTrue(vm.uiState.value.isConfirming)

        // Mismatch shows error and stays on confirm
        "9999".forEach { vm.onPinDigit(it.toString()) }
        assertNotNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.isConfirming)

        // Matching confirm saves credential and advances to Biometric
        "1234".forEach { vm.onPinDigit(it.toString()) }
        advanceUntilIdle()
        coVerify {
            credentialManager.setCredential(CredentialManager.DEFAULT_CREDENTIAL_ID, LockType.PIN, "1234")
        }
        assertEquals(ONBOARDING_STEP_BIOMETRIC, vm.uiState.value.step)

        vm.onEnableBiometric()
        advanceUntilIdle()
        assertEquals(ONBOARDING_STEP_PERMISSIONS, vm.uiState.value.step)

        vm.finishOnboarding()
        advanceUntilIdle()
        coVerify { settingsRepository.setDefaultLockType(LockType.PIN) }
        coVerify { settingsRepository.setBiometricEnabled(true) }
        coVerify { settingsRepository.setOnboardingDone(true) }
        coVerify { settingsRepository.setOnboardingStep(ONBOARDING_STEP_WELCOME) }
    }

    @Test
    fun biometricStep_isSkippedWhenNoBiometricsEnrolled() = runTest {
        every { biometricHelper.isAvailable() } returns false
        val vm = createViewModel()
        advanceUntilIdle()

        vm.startOnboarding()
        vm.confirmLockTypeChoice()
        advanceUntilIdle()

        "2468".forEach { vm.onPinDigit(it.toString()) }
        "2468".forEach { vm.onPinDigit(it.toString()) }
        advanceUntilIdle()

        assertEquals(ONBOARDING_STEP_PERMISSIONS, vm.uiState.value.step)
        assertFalse(vm.uiState.value.biometricAvailable)
    }

    @Test
    fun patternFlow_validatesMinimumNodesAndSavesSerializedPattern() = runTest {
        every { biometricHelper.isAvailable() } returns false
        val vm = createViewModel()
        advanceUntilIdle()

        vm.startOnboarding()
        vm.selectLockType(LockType.PATTERN)
        vm.confirmLockTypeChoice()
        advanceUntilIdle()

        // Reject too-short pattern
        vm.onPatternComplete(listOf(0, 1, 2))
        assertNotNull(vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isConfirming)

        vm.onPatternComplete(listOf(0, 1, 2, 5))
        assertTrue(vm.uiState.value.isConfirming)

        vm.onPatternComplete(listOf(0, 1, 2, 5))
        advanceUntilIdle()

        coVerify {
            credentialManager.setCredential(
                CredentialManager.DEFAULT_CREDENTIAL_ID,
                LockType.PATTERN,
                "0,1,2,5",
            )
        }
        assertEquals(ONBOARDING_STEP_PERMISSIONS, vm.uiState.value.step)
    }

    @Test
    fun passwordFlow_validatesLengthAndSavesPassword() = runTest {
        every { biometricHelper.isAvailable() } returns false
        val vm = createViewModel()
        advanceUntilIdle()

        vm.startOnboarding()
        vm.selectLockType(LockType.PASSWORD)
        vm.confirmLockTypeChoice()
        advanceUntilIdle()

        vm.onPasswordChanged("ab")
        vm.submitPassword()
        assertNotNull(vm.uiState.value.errorMessage)

        vm.onPasswordChanged("LockIt99")
        vm.submitPassword()
        assertTrue(vm.uiState.value.isConfirming)

        vm.onPasswordChanged("LockIt99")
        vm.submitPassword()
        advanceUntilIdle()

        coVerify {
            credentialManager.setCredential(
                CredentialManager.DEFAULT_CREDENTIAL_ID,
                LockType.PASSWORD,
                "LockIt99",
            )
        }
        assertEquals(ONBOARDING_STEP_PERMISSIONS, vm.uiState.value.step)
    }

    @Test
    fun resumesFromSavedStepAndSkipsBiometricIfUnavailable() = runTest {
        every { biometricHelper.isAvailable() } returns false
        every { settingsRepository.settings } returns
            flowOf(
                LockItSettings(
                    onboardingDone = false,
                    onboardingStep = ONBOARDING_STEP_BIOMETRIC,
                    pendingLockType = LockType.PASSWORD,
                ),
            )

        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(ONBOARDING_STEP_PERMISSIONS, vm.uiState.value.step)
        assertEquals(LockType.PASSWORD, vm.uiState.value.selectedLockType)
    }

    private fun createViewModel(): OnboardingViewModel = OnboardingViewModel(
        settingsRepository = settingsRepository,
        credentialManager = credentialManager,
        biometricHelper = biometricHelper,
        permissionChecker = permissionChecker,
    )
}
