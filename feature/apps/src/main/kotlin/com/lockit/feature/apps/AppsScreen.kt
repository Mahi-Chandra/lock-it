package com.lockit.feature.apps

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockit.core.designsystem.component.LockItAppSwitchRow
import com.lockit.core.designsystem.component.LockItFilterChip
import com.lockit.core.designsystem.component.LockItSearchBar
import com.lockit.core.designsystem.component.LockItTonalButton
import com.lockit.core.designsystem.component.LockItTopBar
import com.lockit.core.designsystem.component.Mascot
import com.lockit.core.designsystem.component.MascotPose
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme

private val AppIconSize = 44.dp
private val FallbackIconSize = 22.dp
private val EmptyMascotSize = 240.dp

@Composable
fun AppsScreen(onOpenDrawer: () -> Unit, modifier: Modifier = Modifier, viewModel: AppsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AppsScreenContent(
        state = state,
        onOpenDrawer = onOpenDrawer,
        onQueryChange = viewModel::onQueryChange,
        onClearSearch = viewModel::clearSearch,
        onFilterChange = viewModel::onFilterChange,
        onToggleLocked = viewModel::toggleLocked,
        getCachedIcon = viewModel::getCachedIcon,
        loadIcon = viewModel::loadIcon,
        modifier = modifier,
    )
}

@Composable
internal fun AppsScreenContent(
    state: AppsUiState,
    onOpenDrawer: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onFilterChange: (AppFilter) -> Unit,
    onToggleLocked: (String, Boolean) -> Unit,
    getCachedIcon: (String) -> Bitmap?,
    loadIcon: suspend (String) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            LockItTopBar(
                title = "Apps",
                onOpenDrawer = onOpenDrawer,
            )

            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LockItSpacing.PageMargin),
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
            ) {
                LockItSearchBar(
                    query = state.query,
                    onQueryChange = onQueryChange,
                    placeholder = "Search installed apps",
                    onClear = onClearSearch,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    AppFilter.entries.forEach { appFilter ->
                        LockItFilterChip(
                            label = appFilter.label,
                            selected = state.filter == appFilter,
                            onClick = { onFilterChange(appFilter) },
                        )
                    }
                }
            }

            if (state.isLoaded && state.items.isEmpty()) {
                AppsEmptyState(
                    query = state.query,
                    filter = state.filter,
                    onClearSearch = onClearSearch,
                    onShowAll = { onFilterChange(AppFilter.ALL) },
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding =
                    PaddingValues(
                        start = LockItSpacing.PageMargin,
                        end = LockItSpacing.PageMargin,
                        top = LockItSpacing.GutterLg,
                        bottom = LockItSpacing.GutterXl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    items(
                        items = state.items,
                        key = { it.packageName },
                        contentType = { "app_row" },
                    ) { item ->
                        LockItAppSwitchRow(
                            title = item.label,
                            checked = item.locked,
                            onCheckedChange = { locked -> onToggleLocked(item.packageName, locked) },
                            leadingContent = {
                                CachedAppIcon(
                                    packageName = item.packageName,
                                    getCachedIcon = getCachedIcon,
                                    loadIcon = loadIcon,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CachedAppIcon(
    packageName: String,
    getCachedIcon: (String) -> Bitmap?,
    loadIcon: suspend (String) -> Bitmap?,
) {
    var bitmap by remember(packageName) { mutableStateOf(getCachedIcon(packageName)) }
    LaunchedEffect(packageName) {
        if (bitmap == null) {
            bitmap = loadIcon(packageName)
        }
    }
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }

    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier =
            Modifier
                .size(AppIconSize)
                .clip(LockItShapeTokens.Medium),
        )
    } else {
        Box(
            modifier =
            Modifier
                .size(AppIconSize)
                .clip(LockItShapeTokens.Medium)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(FallbackIconSize),
            )
        }
    }
}

@Composable
private fun AppsEmptyState(
    query: String,
    filter: AppFilter,
    onClearSearch: () -> Unit,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSearchEmpty = query.isNotBlank()
    val headline =
        when {
            isSearchEmpty -> "No apps found"
            filter == AppFilter.LOCKED -> "No locked apps yet"
            filter == AppFilter.UNLOCKED -> "No unlocked apps"
            else -> "No apps found"
        }
    val message =
        when {
            isSearchEmpty -> "Nothing matched \"${query.trim()}\". Try another app name or clear your search."
            filter == AppFilter.LOCKED -> "Toggle a switch under All to protect an app."
            filter == AppFilter.UNLOCKED -> "Every installed app is currently locked."
            else -> "No launchable apps were found on this device."
        }

    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.Section),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg, Alignment.CenterVertically),
    ) {
        Mascot(
            restingPose = MascotPose.PEEKING,
            modifier = Modifier.size(EmptyMascotSize),
            idleEnabled = false,
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (isSearchEmpty) {
            LockItTonalButton(
                text = "Clear search",
                onClick = onClearSearch,
            )
        } else if (filter != AppFilter.ALL) {
            LockItTonalButton(
                text = "Show all apps",
                onClick = onShowAll,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppsScreenPreview() {
    LockItTheme(dynamicColor = false) {
        AppsScreenContent(
            state =
            AppsUiState(
                items =
                listOf(
                    AppListItem("com.example.bank", "Banking", true),
                    AppListItem("com.example.gallery", "Gallery", true),
                    AppListItem("com.example.mail", "Mail", false),
                    AppListItem("com.example.messages", "Messages", true),
                ),
                filter = AppFilter.ALL,
                isLoaded = true,
            ),
            onOpenDrawer = {},
            onQueryChange = {},
            onClearSearch = {},
            onFilterChange = {},
            onToggleLocked = { _, _ -> },
            getCachedIcon = { null },
            loadIcon = { null },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AppsScreenEmptySearchPreview() {
    LockItTheme(dynamicColor = false) {
        AppsScreenContent(
            state =
            AppsUiState(
                items = emptyList(),
                query = "sketchpad",
                filter = AppFilter.ALL,
                isLoaded = true,
            ),
            onOpenDrawer = {},
            onQueryChange = {},
            onClearSearch = {},
            onFilterChange = {},
            onToggleLocked = { _, _ -> },
            getCachedIcon = { null },
            loadIcon = { null },
        )
    }
}
