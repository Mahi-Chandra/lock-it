package com.lockit.feature.lockscreen

import com.lockit.core.data.apps.AppIconCache
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.model.AppRule
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.LockType
import com.lockit.core.security.BiometricHelper
import com.lockit.core.security.CredentialManager
import com.lockit.core.security.VerifyResult
import io.mockk.coEvery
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LockScreenViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settingsRepository = mockk<SettingsRepository>()
    private val appRuleRepository = mockk<AppRuleRepository>()
    private val credentialManager = mockk<CredentialManager>()
    private val biometricHelper = mockk<BiometricHelper>()
    private val appIconCache = mockk<AppIconCache>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { settingsRepository.settings } returns
            flowOf(LockItSettings(defaultLockType = LockType.PIN, biometricEnabled = true))
        every { biometricHelper.isAvailable() } returns true
        every { appIconCache.getCached(any()) } returns null
        coEvery { appIconCache.getOrLoad(any()) } returns null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pinUnlock_showsWrongMessageAndShakeCountThenUnlocksOnValidPin() = runTest {
        coEvery { appRuleRepository.getRule("com.example.bank") } returns null
        coEvery {
            credentialManager.verifyCredential(CredentialManager.DEFAULT_CREDENTIAL_ID, "0000")
        } returns VerifyResult.INVALID
        coEvery {
            credentialManager.verifyCredential(CredentialManager.DEFAULT_CREDENTIAL_ID, "1234")
        } returns VerifyResult.VALID

        val vm = createViewModel()
        vm.loadTarget("com.example.bank", "Banking")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isReady)
        assertTrue(vm.uiState.value.shouldAutoPromptBiometric)
        assertEquals(LockType.PIN, vm.uiState.value.effectiveLockType)

        "0000".forEach { vm.onPinDigit(it.toString()) }
        advanceUntilIdle()

        assertEquals("Wrong PIN, try again", vm.uiState.value.errorMessage)
        assertEquals(1, vm.uiState.value.wrongAttemptCount)
        assertFalse(vm.uiState.value.isUnlocked)
        assertEquals("", vm.uiState.value.pinInput)

        "1234".forEach { vm.onPinDigit(it.toString()) }
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isUnlocked)
    }

    @Test
    fun customPatternRule_usesAppCredentialAndReportsWrongPattern() = runTest {
        coEvery { appRuleRepository.getRule("com.example.gallery") } returns
            AppRule(
                packageName = "com.example.gallery",
                locked = true,
                customLockType = LockType.PATTERN,
                customCredentialId = "app:com.example.gallery",
            )
        coEvery { credentialManager.hasUsableCredential("app:com.example.gallery") } returns true
        coEvery {
            credentialManager.verifyCredential("app:com.example.gallery", "0,1,2,4")
        } returns VerifyResult.INVALID
        coEvery {
            credentialManager.verifyCredential("app:com.example.gallery", "0,1,2,5")
        } returns VerifyResult.VALID

        val vm = createViewModel()
        vm.loadTarget("com.example.gallery", "Gallery")
        advanceUntilIdle()

        assertEquals(LockType.PATTERN, vm.uiState.value.effectiveLockType)
        assertEquals("app:com.example.gallery", vm.uiState.value.credentialId)

        vm.onPatternComplete(listOf(0, 1, 2, 4))
        advanceUntilIdle()
        assertEquals("Wrong pattern", vm.uiState.value.errorMessage)
        assertEquals(1, vm.uiState.value.wrongAttemptCount)

        vm.onPatternComplete(listOf(0, 1, 2, 5))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isUnlocked)
    }

    @Test
    fun passwordRule_verifiesAndReportsWrongPassword() = runTest {
        coEvery { appRuleRepository.getRule("com.example.mail") } returns
            AppRule(
                packageName = "com.example.mail",
                locked = true,
                customLockType = LockType.PASSWORD,
                customCredentialId = "app:com.example.mail",
            )
        coEvery { credentialManager.hasUsableCredential("app:com.example.mail") } returns true
        coEvery { credentialManager.verifyCredential("app:com.example.mail", "bad") } returns VerifyResult.INVALID
        coEvery { credentialManager.verifyCredential("app:com.example.mail", "good123") } returns VerifyResult.VALID

        val vm = createViewModel()
        vm.loadTarget("com.example.mail", "Mail")
        advanceUntilIdle()

        vm.onPasswordChanged("bad")
        vm.submitPassword()
        advanceUntilIdle()
        assertEquals("Wrong password", vm.uiState.value.errorMessage)
        assertEquals(1, vm.uiState.value.wrongAttemptCount)

        vm.onPasswordChanged("good123")
        vm.submitPassword()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isUnlocked)
    }

    @Test
    fun missingCustomCredential_fallsBackToDefaultCredential() = runTest {
        coEvery { appRuleRepository.getRule("com.example.bank") } returns
            AppRule(
                packageName = "com.example.bank",
                locked = true,
                customLockType = LockType.PATTERN,
                customCredentialId = "app:com.example.bank",
            )
        coEvery { credentialManager.hasUsableCredential("app:com.example.bank") } returns false

        val vm = createViewModel()
        vm.loadTarget("com.example.bank", "Banking")
        advanceUntilIdle()

        assertEquals(CredentialManager.DEFAULT_CREDENTIAL_ID, vm.uiState.value.credentialId)
        assertEquals(LockType.PIN, vm.uiState.value.effectiveLockType)
    }

    private fun createViewModel(): LockScreenViewModel = LockScreenViewModel(
        settingsRepository = settingsRepository,
        appRuleRepository = appRuleRepository,
        credentialManager = credentialManager,
        biometricHelper = biometricHelper,
        appIconCache = appIconCache,
    )
}
