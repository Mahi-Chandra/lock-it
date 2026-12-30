package com.lockit.feature.settings

import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.LockType
import com.lockit.core.model.ThemeMode
import com.lockit.core.model.Timeout
import com.lockit.core.security.BiometricHelper
import com.lockit.core.security.CredentialManager
import com.lockit.core.security.VerifyResult
import io.mockk.coEvery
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settingsFlow = MutableStateFlow(LockItSettings())
    private val settingsRepository = mockk<SettingsRepository>(relaxed = true)
    private val credentialManager = mockk<CredentialManager>(relaxed = true)
    private val biometricHelper = mockk<BiometricHelper>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { settingsRepository.settings } returns settingsFlow
        every { biometricHelper.isAvailable() } returns true
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun selectThemeAndTimeout_persistToRepository() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.selectTheme(ThemeMode.AMOLED)
        vm.selectDefaultTimeout(Timeout.FIVE_MIN)
        advanceUntilIdle()

        coVerify { settingsRepository.setThemeMode(ThemeMode.AMOLED) }
        coVerify { settingsRepository.setDefaultTimeout(Timeout.FIVE_MIN) }
    }

    @Test
    fun toggleBiometric_refusesEnableWhenUnavailable() = runTest {
        every { biometricHelper.isAvailable() } returns false
        val vm = createViewModel()
        advanceUntilIdle()

        vm.toggleBiometric(true)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.biometricEnabled)
        assertNotNull(vm.uiState.value.statusMessage)
        coVerify(exactly = 0) { settingsRepository.setBiometricEnabled(true) }
    }

    @Test
    fun changeDefaultLock_verifiesCurrentThenChoosesAndSavesNewLock() = runTest {
        coEvery { credentialManager.getLockType(CredentialManager.DEFAULT_CREDENTIAL_ID) } returns LockType.PIN
        coEvery {
            credentialManager.verifyCredential(CredentialManager.DEFAULT_CREDENTIAL_ID, "0000")
        } returns VerifyResult.INVALID
        coEvery {
            credentialManager.verifyCredential(CredentialManager.DEFAULT_CREDENTIAL_ID, "1234")
        } returns VerifyResult.VALID

        val vm = createViewModel()
        advanceUntilIdle()

        vm.startChangeDefaultLock()
        advanceUntilIdle()
        assertEquals(ChangeLockStage.VERIFY_CURRENT, vm.uiState.value.changeLockStage)

        // Wrong PIN rejected
        "0000".forEach { vm.onPinDigit(it.toString()) }
        advanceUntilIdle()
        assertEquals(ChangeLockStage.VERIFY_CURRENT, vm.uiState.value.changeLockStage)
        assertNotNull(vm.uiState.value.errorMessage)

        // Correct PIN advances to CHOOSE_TYPE
        "1234".forEach { vm.onPinDigit(it.toString()) }
        advanceUntilIdle()
        assertEquals(ChangeLockStage.CHOOSE_TYPE, vm.uiState.value.changeLockStage)

        vm.selectNewLockType(LockType.PASSWORD)
        vm.confirmNewLockTypeChoice()
        assertEquals(ChangeLockStage.SET_NEW, vm.uiState.value.changeLockStage)

        vm.onPasswordChanged("NewPass9")
        vm.submitPassword()
        assertTrue(vm.uiState.value.isConfirming)

        vm.onPasswordChanged("NewPass9")
        vm.submitPassword()
        advanceUntilIdle()

        coVerify {
            credentialManager.setCredential(
                CredentialManager.DEFAULT_CREDENTIAL_ID,
                LockType.PASSWORD,
                "NewPass9",
            )
        }
        coVerify { settingsRepository.setDefaultLockType(LockType.PASSWORD) }
        assertEquals(ChangeLockStage.NONE, vm.uiState.value.changeLockStage)
        assertEquals("Default lock updated", vm.uiState.value.statusMessage)
    }

    private fun createViewModel(): SettingsViewModel = SettingsViewModel(
        settingsRepository = settingsRepository,
        credentialManager = credentialManager,
        biometricHelper = biometricHelper,
    )
}
