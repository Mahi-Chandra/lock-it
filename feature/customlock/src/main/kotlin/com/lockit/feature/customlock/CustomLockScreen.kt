package com.lockit.feature.customlock

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pattern
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockit.core.designsystem.component.CredentialInputPane
import com.lockit.core.designsystem.component.LockItIconButton
import com.lockit.core.designsystem.component.LockItLockTypeCard
import com.lockit.core.designsystem.component.LockItPrimaryButton
import com.lockit.core.designsystem.component.LockItSearchBar
import com.lockit.core.designsystem.component.LockItTimeoutChipGroup
import com.lockit.core.designsystem.component.LockItTonalButton
import com.lockit.core.designsystem.component.LockItTopBar
import com.lockit.core.designsystem.component.Mascot
import com.lockit.core.designsystem.component.MascotPose
import com.lockit.core.designsystem.component.displayLabel
import com.lockit.core.designsystem.theme.LockItMotion
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.LockType
import com.lockit.core.model.Timeout

private val ListAppIconSize = 44.dp
private val DetailAppIconSize = 64.dp
private val EmptyMascotSize = 220.dp

@Composable
fun CustomLockScreen(
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomLockViewModel = hiltViewModel(),
) {
    val listState by viewModel.listState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()

    BackHandler(enabled = detailState != null) {
        if (detailState?.isCredentialFlow == true) {
            viewModel.exitCredentialFlow()
        } else {
            viewModel.closeDetail()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        AnimatedContent(
            targetState = detailState,
            contentKey = { state ->
                when {
                    state == null -> "list"
                    state.isCredentialFlow -> "cred_${state.packageName}"
                    else -> "detail_${state.packageName}"
                }
            },
            transitionSpec = {
                fadeIn(LockItMotion.stateChangeSpec()) togetherWith fadeOut(LockItMotion.stateChangeSpec())
            },
            label = "customLockView",
        ) { currentDetail ->
            when {
                currentDetail == null ->
                    CustomLockListContent(
                        state = listState,
                        onOpenDrawer = onOpenDrawer,
                        onQueryChange = viewModel::onQueryChange,
                        onClearSearch = viewModel::clearSearch,
                        onSelectApp = viewModel::openDetail,
                        getCachedIcon = viewModel::getCachedIcon,
                        loadIcon = viewModel::loadIcon,
                    )
                currentDetail.isCredentialFlow && currentDetail.selectedLockType != null ->
                    CustomCredentialSetupContent(
                        state = currentDetail,
                        lockType = currentDetail.selectedLockType,
                        onBack = viewModel::exitCredentialFlow,
                        onPinDigit = viewModel::onPinDigit,
                        onPinBackspace = viewModel::onPinBackspace,
                        onPatternComplete = viewModel::onPatternComplete,
                        onPasswordChanged = viewModel::onPasswordChanged,
                        onSubmitPassword = viewModel::submitPassword,
                    )
                else ->
                    CustomLockDetailContent(
                        state = currentDetail,
                        onBack = viewModel::closeDetail,
                        onSelectLockType = viewModel::selectLockType,
                        onSelectTimeout = viewModel::selectTimeout,
                        onSave = viewModel::onSaveClicked,
                        onResetToDefault = viewModel::onResetToDefault,
                        getCachedIcon = viewModel::getCachedIcon,
                        loadIcon = viewModel::loadIcon,
                    )
            }
        }
    }
}

@Composable
internal fun CustomLockListContent(
    state: CustomLockListUiState,
    onOpenDrawer: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectApp: (String, String) -> Unit,
    getCachedIcon: (String) -> Bitmap?,
    loadIcon: suspend (String) -> Bitmap?,
) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        LockItTopBar(
            title = "Custom Lock",
            onOpenDrawer = onOpenDrawer,
        )
        Box(modifier = Modifier.padding(horizontal = LockItSpacing.PageMargin)) {
            LockItSearchBar(
                query = state.query,
                onQueryChange = onQueryChange,
                placeholder = "Find an app to customize",
                onClear = onClearSearch,
            )
        }
        if (state.isLoaded && state.items.isEmpty()) {
            CustomLockEmptyState(
                query = state.query,
                onClearSearch = onClearSearch,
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
                    contentType = { "custom_lock_row" },
                ) { item ->
                    CustomLockRow(
                        item = item,
                        onClick = { onSelectApp(item.packageName, item.label) },
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomLockRow(
    item: CustomLockListItem,
    onClick: () -> Unit,
    getCachedIcon: (String) -> Bitmap?,
    loadIcon: suspend (String) -> Bitmap?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = LockItShapeTokens.Large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = LockItSpacing.TouchTarget)
                .clickable(onClick = onClick)
                .padding(horizontal = LockItSpacing.GutterLg, vertical = LockItSpacing.GutterMd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
        ) {
            AppIconImage(
                packageName = item.packageName,
                size = ListAppIconSize,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                    if (item.isCustom) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun CustomLockDetailContent(
    state: CustomLockDetailUiState,
    onBack: () -> Unit,
    onSelectLockType: (LockType?) -> Unit,
    onSelectTimeout: (Timeout?) -> Unit,
    onSave: () -> Unit,
    onResetToDefault: () -> Unit,
    getCachedIcon: (String) -> Bitmap?,
    loadIcon: suspend (String) -> Bitmap?,
) {
    val isCustomActive = state.selectedLockType != null || state.selectedTimeout != null

    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterLg),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
        ) {
            LockItIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to Custom Lock",
                onClick = onBack,
            )
            Text(
                text = "App lock rules",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = LockItSpacing.GutterXl),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXl),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
            ) {
                AppIconImage(
                    packageName = state.packageName,
                    size = DetailAppIconSize,
                    getCachedIcon = getCachedIcon,
                    loadIcon = loadIcon,
                )
                Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs)) {
                    Text(
                        text = state.label,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isCustomActive) "Custom lock rule active" else "Using default lock rule",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm)) {
                Text(
                    text = "Lock type",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    LockItLockTypeCard(
                        title = "Use default",
                        icon = Icons.Rounded.Tune,
                        selected = state.selectedLockType == null,
                        onClick = { onSelectLockType(null) },
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                    LockItLockTypeCard(
                        title = "PIN",
                        icon = Icons.Rounded.Pin,
                        selected = state.selectedLockType == LockType.PIN,
                        onClick = { onSelectLockType(LockType.PIN) },
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    LockItLockTypeCard(
                        title = "Pattern",
                        icon = Icons.Rounded.Pattern,
                        selected = state.selectedLockType == LockType.PATTERN,
                        onClick = { onSelectLockType(LockType.PATTERN) },
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                    LockItLockTypeCard(
                        title = "Password",
                        icon = Icons.Rounded.Password,
                        selected = state.selectedLockType == LockType.PASSWORD,
                        onClick = { onSelectLockType(LockType.PASSWORD) },
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm)) {
                Text(
                    text = "Re-lock timeout",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                LockItTimeoutChipGroup(
                    selectedTimeout = state.selectedTimeout,
                    onSelectTimeout = onSelectTimeout,
                    includeDefaultOption = true,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        ) {
            LockItPrimaryButton(
                text = "Save",
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                onClick = onResetToDefault,
                enabled = !state.isSaving,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = LockItSpacing.TouchTarget),
            ) {
                Text(
                    text = "Reset to default",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun CustomCredentialSetupContent(
    state: CustomLockDetailUiState,
    lockType: LockType,
    onBack: () -> Unit,
    onPinDigit: (String) -> Unit,
    onPinBackspace: () -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSubmitPassword: () -> Unit,
) {
    val label = lockType.displayLabel()
    val badge = if (state.isConfirming) "Confirm ${state.label} $label" else "Set ${state.label} $label"
    val headline = if (state.isConfirming) "Confirm custom $label" else "Create custom $label"

    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterLg),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LockItIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
        )
        CredentialInputPane(
            lockType = lockType,
            badgeLabel = badge,
            headline = headline,
            supportingText = state.errorMessage ?: "Stored encrypted for ${state.label} only.",
            isError = state.errorMessage != null,
            pinInput = state.pinInput,
            passwordInput = state.passwordInput,
            submitLabel = if (state.isConfirming) "Save lock" else "Continue",
            isSaving = state.isSaving,
            onPinDigit = onPinDigit,
            onPinBackspace = onPinBackspace,
            onPatternComplete = onPatternComplete,
            onPasswordChanged = onPasswordChanged,
            onSubmitPassword = onSubmitPassword,
        )
        Spacer(modifier = Modifier.height(LockItSpacing.GutterSm))
    }
}

@Composable
private fun CustomLockEmptyState(query: String, onClearSearch: () -> Unit, modifier: Modifier = Modifier) {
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
                text = "No apps found",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Nothing matched \"${query.trim()}\". Try another app name or clear your search.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (query.isNotBlank()) {
            LockItTonalButton(text = "Clear search", onClick = onClearSearch)
        }
    }
}

@Composable
private fun AppIconImage(
    packageName: String,
    size: Dp,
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
    val shape = if (size >= DetailAppIconSize) LockItShapeTokens.Large else LockItShapeTokens.Medium

    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier =
            Modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Box(
            modifier =
            Modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(size / 2),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomLockListPreview() {
    LockItTheme(dynamicColor = false) {
        CustomLockListContent(
            state =
            CustomLockListUiState(
                items =
                listOf(
                    CustomLockListItem("com.example.bank", "Banking", "Pattern · Immediately", true),
                    CustomLockListItem("com.example.gallery", "Gallery", "Default", false),
                    CustomLockListItem("com.example.mail", "Mail", "Password · 5 minutes", true),
                ),
                isLoaded = true,
            ),
            onOpenDrawer = {},
            onQueryChange = {},
            onClearSearch = {},
            onSelectApp = { _, _ -> },
            getCachedIcon = { null },
            loadIcon = { null },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomLockDetailPreview() {
    LockItTheme(dynamicColor = false) {
        CustomLockDetailContent(
            state =
            CustomLockDetailUiState(
                packageName = "com.example.bank",
                label = "Banking",
                selectedLockType = LockType.PATTERN,
                selectedTimeout = Timeout.IMMEDIATELY,
            ),
            onBack = {},
            onSelectLockType = {},
            onSelectTimeout = {},
            onSave = {},
            onResetToDefault = {},
            getCachedIcon = { null },
            loadIcon = { null },
        )
    }
}
