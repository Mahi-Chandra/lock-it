package com.lockit.feature.customlock

import com.lockit.core.data.apps.AppIconCache
import com.lockit.core.data.apps.InstalledAppsSource
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.model.AppRule
import com.lockit.core.model.InstalledApp
import com.lockit.core.model.LockType
import com.lockit.core.model.Timeout
import com.lockit.core.security.CredentialManager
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CustomLockViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val appsFlow =
        MutableStateFlow(
            listOf(
                InstalledApp("com.example.bank", "Banking"),
                InstalledApp("com.example.gallery", "Gallery"),
            ),
        )
    private val rulesFlow =
        MutableStateFlow(
            listOf(
                AppRule(
                    packageName = "com.example.bank",
                    locked = true,
                    customLockType = LockType.PATTERN,
                    customTimeout = Timeout.IMMEDIATELY,
                    customCredentialId = "app:com.example.bank",
                ),
            ),
        )

    private val installedAppsSource = mockk<InstalledAppsSource>()
    private val appRuleRepository = mockk<AppRuleRepository>(relaxed = true)
    private val credentialManager = mockk<CredentialManager>(relaxed = true)
    private val appIconCache = mockk<AppIconCache>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { installedAppsSource.observeInstalledApps() } returns appsFlow
        every { appRuleRepository.observeAllRules() } returns rulesFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun formatCustomRuleSubtitle_formatsAllCombinations() {
        assertEquals("Default", formatCustomRuleSubtitle(null))
        assertEquals(
            "Default",
            formatCustomRuleSubtitle(AppRule("pkg", locked = true)),
        )
        assertEquals(
            "Pattern · Immediately",
            formatCustomRuleSubtitle(
                AppRule("pkg", locked = true, customLockType = LockType.PATTERN, customTimeout = Timeout.IMMEDIATELY),
            ),
        )
        assertEquals(
            "Password · Default timeout",
            formatCustomRuleSubtitle(AppRule("pkg", locked = true, customLockType = LockType.PASSWORD)),
        )
        assertEquals(
            "Default lock · 5 minutes",
            formatCustomRuleSubtitle(AppRule("pkg", locked = true, customTimeout = Timeout.FIVE_MIN)),
        )
    }

    @Test
    fun buildCustomLockItems_filtersAndFlagsCustomRules() {
        val items = buildCustomLockItems(appsFlow.value, rulesFlow.value, query = "")
        assertEquals(2, items.size)
        assertTrue(items[0].isCustom)
        assertEquals("Pattern · Immediately", items[0].subtitle)
        assertFalse(items[1].isCustom)
        assertEquals("Default", items[1].subtitle)

        val filtered = buildCustomLockItems(appsFlow.value, rulesFlow.value, query = "gal")
        assertEquals(listOf("Gallery"), filtered.map { it.label })
    }

    @Test
    fun saveWithNewCustomType_runsSetAndConfirmFlowAndPersistsCredential() = runTest {
        coEvery { appRuleRepository.getRule("com.example.gallery") } returns null
        val vm = createViewModel()

        vm.openDetail("com.example.gallery", "Gallery")
        advanceUntilIdle()

        vm.selectLockType(LockType.PATTERN)
        vm.selectTimeout(Timeout.IMMEDIATELY)
        vm.onSaveClicked()
        assertTrue(vm.detailState.value?.isCredentialFlow == true)

        vm.onPatternComplete(listOf(0, 1, 2, 5))
        assertTrue(vm.detailState.value?.isConfirming == true)

        // Mismatch shows error
        vm.onPatternComplete(listOf(0, 1, 2, 4))
        assertNotNull(vm.detailState.value?.errorMessage)

        // Matching pattern persists credential and rule and closes detail
        vm.onPatternComplete(listOf(0, 1, 2, 5))
        advanceUntilIdle()

        coVerify {
            credentialManager.setCredential(
                "app:com.example.gallery",
                LockType.PATTERN,
                "0,1,2,5",
            )
        }
        coVerify {
            appRuleRepository.updateCustomRule(
                packageName = "com.example.gallery",
                customLockType = LockType.PATTERN,
                customTimeout = Timeout.IMMEDIATELY,
                customCredentialId = "app:com.example.gallery",
            )
        }
        assertNull(vm.detailState.value)
    }

    @Test
    fun saveTimeoutWithDefaultLockType_deletesOldCustomCredential() = runTest {
        coEvery { appRuleRepository.getRule("com.example.bank") } returns rulesFlow.value.first()
        coEvery { credentialManager.hasUsableCredential("app:com.example.bank") } returns true
        val vm = createViewModel()

        vm.openDetail("com.example.bank", "Banking")
        advanceUntilIdle()

        vm.selectLockType(null)
        vm.selectTimeout(Timeout.FIVE_MIN)
        vm.onSaveClicked()
        advanceUntilIdle()

        coVerify { credentialManager.deleteCredential("app:com.example.bank") }
        coVerify {
            appRuleRepository.updateCustomRule(
                packageName = "com.example.bank",
                customLockType = null,
                customTimeout = Timeout.FIVE_MIN,
                customCredentialId = null,
            )
        }
        assertNull(vm.detailState.value)
    }

    @Test
    fun resetToDefault_deletesCredentialAndResetsRule() = runTest {
        coEvery { appRuleRepository.getRule("com.example.bank") } returns rulesFlow.value.first()
        coEvery { credentialManager.hasUsableCredential("app:com.example.bank") } returns true
        val vm = createViewModel()

        vm.openDetail("com.example.bank", "Banking")
        advanceUntilIdle()
        vm.onResetToDefault()
        advanceUntilIdle()

        coVerify { credentialManager.deleteCredential("app:com.example.bank") }
        coVerify { appRuleRepository.resetToDefault("com.example.bank") }
        assertNull(vm.detailState.value)
    }

    private fun createViewModel(): CustomLockViewModel = CustomLockViewModel(
        installedAppsSource = installedAppsSource,
        appRuleRepository = appRuleRepository,
        credentialManager = credentialManager,
        appIconCache = appIconCache,
    )
}
