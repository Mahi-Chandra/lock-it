package com.lockit.app.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pattern
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.component.LockItAppSwitchRow
import com.lockit.core.designsystem.component.LockItBottomSheet
import com.lockit.core.designsystem.component.LockItDrawerItem
import com.lockit.core.designsystem.component.LockItFilterChip
import com.lockit.core.designsystem.component.LockItIconButton
import com.lockit.core.designsystem.component.LockItLockTypeCard
import com.lockit.core.designsystem.component.LockItPrimaryButton
import com.lockit.core.designsystem.component.LockItSettingRow
import com.lockit.core.designsystem.component.LockItStatusHeadline
import com.lockit.core.designsystem.component.LockItThemeChoiceCard
import com.lockit.core.designsystem.component.LockItTimeoutChipGroup
import com.lockit.core.designsystem.component.LockItTimerChip
import com.lockit.core.designsystem.component.LockItTonalButton
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.LockType
import com.lockit.core.model.ThemeMode
import com.lockit.core.model.Timeout
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.launch

private val PreviewIconSize = 44.dp

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DebugSettingsEntryPoint {
    fun settingsRepository(): com.lockit.core.data.datastore.SettingsRepository
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignPreviewScreen(onClose: () -> Unit, initialThemeMode: ThemeMode = ThemeMode.LIGHT) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsRepository =
        remember(context) {
            EntryPointAccessors
                .fromApplication(
                    context.applicationContext,
                    DebugSettingsEntryPoint::class.java,
                ).settingsRepository()
        }
    var themeMode by remember(initialThemeMode) { mutableStateOf(initialThemeMode) }
    var showInstalledApps by remember { mutableStateOf(false) }
    var useDynamic by remember { mutableStateOf(false) }
    var appLocked by remember { mutableStateOf(true) }
    var biometricEnabled by remember { mutableStateOf(true) }
    var selectedLockType by remember { mutableStateOf(LockType.PIN) }
    var selectedTimeout by remember { mutableStateOf<Timeout?>(Timeout.TWO_MIN) }
    var selectedFilter by remember { mutableStateOf("Locked") }
    var showSheet by remember { mutableStateOf(false) }
    var selectedDrawer by remember { mutableStateOf("Home") }

    if (showInstalledApps) {
        InstalledAppsDebugScreen(
            themeMode = themeMode,
            onClose = { showInstalledApps = false },
        )
        return
    }

    LockItTheme(themeMode = themeMode, dynamicColor = useDynamic) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterLg),
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXl),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
                ) {
                    LockItIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Close preview",
                        onClick = onClose,
                    )
                    Text(
                        text = "Design preview",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                PreviewSection(title = "Theme") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            LockItThemeChoiceCard(
                                mode = mode,
                                selected = themeMode == mode,
                                onClick = {
                                    themeMode = mode
                                    scope.launch { settingsRepository.setThemeMode(mode) }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    LockItTonalButton(
                        text = "View installed apps (debug)",
                        onClick = { showInstalledApps = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LockItTonalButton(
                        text = "Reset onboarding (debug)",
                        onClick = {
                            scope.launch {
                                settingsRepository.setOnboardingStep(0)
                                settingsRepository.setOnboardingDone(false)
                                onClose()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LockItSettingRow(
                        icon = Icons.Rounded.Settings,
                        title = "Dynamic color (Android 12+)",
                        subtitle = "Off uses fallback tokens from design system",
                        trailingContent = {
                            Switch(checked = useDynamic, onCheckedChange = { useDynamic = it })
                        },
                    )
                }

                PreviewSection(title = "Status & timers") {
                    LockItStatusHeadline(
                        headline = "Your apps are protected",
                        supportingText = "12 apps locked",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(
                            LockItSpacing.GutterSm,
                            Alignment.CenterHorizontally,
                        ),
                    ) {
                        LockItTimerChip(timeText = "04:28:15", paused = false)
                        LockItTimerChip(timeText = "14:32", paused = true)
                    }
                }

                PreviewSection(title = "Buttons") {
                    LockItPrimaryButton(
                        text = "Get started",
                        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LockItPrimaryButton(
                        text = "Resume protection",
                        leadingIcon = Icons.Rounded.PlayArrow,
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LockItTonalButton(
                        text = "Open bottom sheet",
                        onClick = { showSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm)) {
                        LockItIconButton(icon = Icons.Rounded.Menu, contentDescription = "Menu", onClick = {})
                        LockItIconButton(icon = Icons.Rounded.Apps, contentDescription = "Apps", onClick = {})
                        LockItIconButton(icon = Icons.Rounded.Settings, contentDescription = "Settings", onClick = {})
                    }
                }

                PreviewSection(title = "Chips") {
                    Row(horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm)) {
                        listOf("All", "Locked", "Unlocked").forEach { label ->
                            LockItFilterChip(
                                label = label,
                                selected = selectedFilter == label,
                                onClick = { selectedFilter = label },
                            )
                        }
                    }
                    LockItTimeoutChipGroup(
                        selectedTimeout = selectedTimeout,
                        onSelectTimeout = { selectedTimeout = it },
                        includeDefaultOption = true,
                    )
                }

                PreviewSection(title = "Rows") {
                    LockItAppSwitchRow(
                        title = "Banking",
                        subtitle = "Pattern · Immediately",
                        checked = appLocked,
                        onCheckedChange = { appLocked = it },
                        leadingContent = {
                            Box(
                                modifier =
                                Modifier
                                    .size(PreviewIconSize)
                                    .clip(LockItShapeTokens.Medium)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        },
                    )
                    LockItSettingRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Biometric unlock",
                        subtitle = "Use fingerprint or face unlock",
                        trailingContent = {
                            Switch(checked = biometricEnabled, onCheckedChange = { biometricEnabled = it })
                        },
                    )
                    LockItSettingRow(
                        icon = Icons.Rounded.LockReset,
                        title = "Change default lock",
                        subtitle = "Currently 4-digit PIN",
                        onClick = {},
                    )
                }

                PreviewSection(title = "Lock type cards") {
                    LockItLockTypeCard(
                        title = "PIN",
                        icon = Icons.Rounded.Pin,
                        selected = selectedLockType == LockType.PIN,
                        onClick = { selectedLockType = LockType.PIN },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LockItLockTypeCard(
                        title = "Pattern",
                        icon = Icons.Rounded.Pattern,
                        selected = selectedLockType == LockType.PATTERN,
                        onClick = { selectedLockType = LockType.PATTERN },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LockItLockTypeCard(
                        title = "Alphanumeric password",
                        icon = Icons.Rounded.Password,
                        selected = selectedLockType == LockType.PASSWORD,
                        onClick = { selectedLockType = LockType.PASSWORD },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                PreviewSection(title = "Drawer items") {
                    Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs)) {
                        listOf(
                            "Home" to Icons.Rounded.Home,
                            "Apps" to Icons.Rounded.Apps,
                            "Custom Lock" to Icons.Rounded.Lock,
                            "Settings" to Icons.Rounded.Settings,
                        ).forEach { (label, icon) ->
                            LockItDrawerItem(
                                label = label,
                                icon = icon,
                                selected = selectedDrawer == label,
                                onClick = { selectedDrawer = label },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.size(LockItSpacing.GutterLg))
            }
        }

        if (showSheet) {
            LockItBottomSheet(
                title = "Pause protection",
                onDismissRequest = { showSheet = false },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    LockItTonalButton(
                        text = "5 minutes",
                        onClick = { showSheet = false },
                        modifier = Modifier.weight(1f),
                    )
                    LockItPrimaryButton(
                        text = "15 minutes",
                        onClick = { showSheet = false },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    LockItTonalButton(
                        text = "1 hour",
                        onClick = { showSheet = false },
                        modifier = Modifier.weight(1f),
                    )
                    LockItTonalButton(
                        text = "Until I turn it on",
                        onClick = { showSheet = false },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}
