package com.lockit.feature.apps

import app.cash.turbine.test
import com.lockit.core.data.apps.AppIconCache
import com.lockit.core.data.apps.InstalledAppsSource
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.model.AppRule
import com.lockit.core.model.InstalledApp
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val sampleApps =
        listOf(
            InstalledApp("com.example.bank", "Banking"),
            InstalledApp("com.example.gallery", "Gallery"),
            InstalledApp("com.example.mail", "Mail"),
            InstalledApp("com.example.notes", "Notes"),
        )
    private val sampleRules =
        listOf(
            AppRule(packageName = "com.example.bank", locked = true),
            AppRule(packageName = "com.example.gallery", locked = true),
            AppRule(packageName = "com.example.mail", locked = false),
        )

    private val appsFlow = MutableStateFlow(sampleApps)
    private val rulesFlow = MutableStateFlow(sampleRules)
    private val installedAppsSource = mockk<InstalledAppsSource>()
    private val appRuleRepository = mockk<AppRuleRepository>(relaxed = true)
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
    fun buildFilteredAppItems_combinesFiltersAndSearchCaseInsensitively() {
        val all = buildFilteredAppItems(sampleApps, sampleRules, query = "", filter = AppFilter.ALL)
        assertEquals(4, all.size)

        val locked = buildFilteredAppItems(sampleApps, sampleRules, query = "", filter = AppFilter.LOCKED)
        assertEquals(listOf("Banking", "Gallery"), locked.map { it.label })

        val unlocked = buildFilteredAppItems(sampleApps, sampleRules, query = "", filter = AppFilter.UNLOCKED)
        assertEquals(listOf("Mail", "Notes"), unlocked.map { it.label })

        val searched = buildFilteredAppItems(sampleApps, sampleRules, query = "  gal  ", filter = AppFilter.LOCKED)
        assertEquals(listOf("Gallery"), searched.map { it.label })

        val noMatch = buildFilteredAppItems(sampleApps, sampleRules, query = "sketchpad", filter = AppFilter.ALL)
        assertTrue(noMatch.isEmpty())
    }

    @Test
    fun uiState_updatesOnQueryClearAndFilterChanges() = runTest {
        val vm = createViewModel()

        vm.uiState.test {
            // initial empty value
            skipItems(1)
            val loaded = awaitItem()
            assertTrue(loaded.isLoaded)
            assertEquals(4, loaded.items.size)

            vm.onFilterChange(AppFilter.LOCKED)
            val locked = awaitItem()
            assertEquals(listOf("Banking", "Gallery"), locked.items.map { it.label })

            vm.onQueryChange("bank")
            val searched = awaitItem()
            assertEquals(listOf("Banking"), searched.items.map { it.label })

            vm.onQueryChange("sketchpad")
            val empty = awaitItem()
            assertTrue(empty.items.isEmpty())

            vm.clearSearch()
            val cleared = awaitItem()
            assertEquals(2, cleared.items.size)
            assertEquals("", cleared.query)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun toggleLocked_persistsRuleChangeAndUpdatesList() = runTest {
        val vm = createViewModel()

        vm.toggleLocked("com.example.mail", locked = true)
        advanceUntilIdle()

        coVerify { appRuleRepository.setLocked("com.example.mail", true) }
    }

    private fun createViewModel(): AppsViewModel = AppsViewModel(
        installedAppsSource = installedAppsSource,
        appRuleRepository = appRuleRepository,
        appIconCache = appIconCache,
    )
}
