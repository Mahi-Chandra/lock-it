package com.lockit.feature.apps

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lockit.core.data.apps.AppIconCache
import com.lockit.core.data.apps.InstalledAppsSource
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.model.AppRule
import com.lockit.core.model.InstalledApp
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AppFilter(val label: String) {
    ALL("All"),
    LOCKED("Locked"),
    UNLOCKED("Unlocked"),
}

data class AppListItem(val packageName: String, val label: String, val locked: Boolean)

data class AppsUiState(
    val items: List<AppListItem> = emptyList(),
    val query: String = "",
    val filter: AppFilter = AppFilter.ALL,
    val isLoaded: Boolean = false,
)

fun buildFilteredAppItems(
    installedApps: List<InstalledApp>,
    rules: List<AppRule>,
    query: String,
    filter: AppFilter,
): List<AppListItem> {
    val lockedPackages = rules.filter { it.locked }.mapTo(HashSet()) { it.packageName }
    val trimmedQuery = query.trim()
    return installedApps
        .asSequence()
        .map { app ->
            AppListItem(
                packageName = app.packageName,
                label = app.label,
                locked = app.packageName in lockedPackages,
            )
        }.filter { item ->
            val matchesFilter =
                when (filter) {
                    AppFilter.ALL -> true
                    AppFilter.LOCKED -> item.locked
                    AppFilter.UNLOCKED -> !item.locked
                }
            val matchesQuery =
                trimmedQuery.isEmpty() ||
                    item.label.contains(trimmedQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }.toList()
}

@HiltViewModel
class AppsViewModel
@Inject
constructor(
    installedAppsSource: InstalledAppsSource,
    private val appRuleRepository: AppRuleRepository,
    private val appIconCache: AppIconCache,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(AppFilter.ALL)

    val uiState: StateFlow<AppsUiState> =
        combine(
            installedAppsSource.observeInstalledApps(),
            appRuleRepository.observeAllRules(),
            query,
            filter,
        ) { installedApps, rules, currentQuery, currentFilter ->
            AppsUiState(
                items = buildFilteredAppItems(installedApps, rules, currentQuery, currentFilter),
                query = currentQuery,
                filter = currentFilter,
                isLoaded = true,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = AppsUiState(),
        )

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
    }

    fun clearSearch() {
        query.value = ""
    }

    fun onFilterChange(newFilter: AppFilter) {
        filter.value = newFilter
    }

    fun toggleLocked(packageName: String, locked: Boolean) {
        viewModelScope.launch {
            appRuleRepository.setLocked(packageName, locked)
        }
    }

    fun getCachedIcon(packageName: String): Bitmap? = appIconCache.getCached(packageName)

    suspend fun loadIcon(packageName: String): Bitmap? = appIconCache.getOrLoad(packageName)

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
