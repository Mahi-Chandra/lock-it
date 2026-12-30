package com.lockit.feature.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pattern
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockit.core.designsystem.component.CredentialInputPane
import com.lockit.core.designsystem.component.LockItIconButton
import com.lockit.core.designsystem.component.LockItLockTypeCard
import com.lockit.core.designsystem.component.LockItPrimaryButton
import com.lockit.core.designsystem.component.LockItSettingRow
import com.lockit.core.designsystem.component.LockItThemeChoiceCard
import com.lockit.core.designsystem.component.LockItTimeoutChipGroup
import com.lockit.core.designsystem.component.LockItTonalButton
import com.lockit.core.designsystem.component.LockItTopBar
import com.lockit.core.designsystem.component.displayLabel
import com.lockit.core.designsystem.theme.LockItMotion
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.LockType
import com.lockit.core.model.ThemeMode
import com.lockit.core.model.Timeout

@Composable
fun SettingsScreen(
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenReliabilityGuide: (() -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshBiometricAvailability()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = state.changeLockStage != ChangeLockStage.NONE) {
        viewModel.goBackInChangeFlow()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        AnimatedContent(
            targetState = state.changeLockStage,
            transitionSpec = {
                fadeIn(LockItMotion.stateChangeSpec()) togetherWith fadeOut(LockItMotion.stateChangeSpec())
            },
            label = "settingsStage",
        ) { stage ->
            when (stage) {
                ChangeLockStage.NONE ->
                    SettingsMainContent(
                        state = state,
                        onOpenDrawer = onOpenDrawer,
                        onSelectTheme = viewModel::selectTheme,
                        onToggleBiometric = viewModel::toggleBiometric,
                        onStartChangeDefaultLock = viewModel::startChangeDefaultLock,
                        onSelectTimeout = viewModel::selectDefaultTimeout,
                        onOpenAppSettings = {
                            if (onOpenReliabilityGuide != null) {
                                onOpenReliabilityGuide()
                            } else {
                                val intent =
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                context.startActivity(intent)
                            }
                        },
                    )
                ChangeLockStage.VERIFY_CURRENT ->
                    ChangeLockCredentialStep(
                        lockType = state.currentCredentialLockType,
                        badgeLabel = "Verify current lock",
                        headline = "Enter current ${state.currentCredentialLockType.displayLabel()}",
                        supportingText = state.errorMessage ?: "Confirm your identity to change your default lock.",
                        isError = state.errorMessage != null,
                        submitLabel = "Verify",
                        state = state,
                        onBack = viewModel::cancelChangeDefaultLock,
                        onPinDigit = viewModel::onPinDigit,
                        onPinBackspace = viewModel::onPinBackspace,
                        onPatternComplete = viewModel::onPatternComplete,
                        onPasswordChanged = viewModel::onPasswordChanged,
                        onSubmitPassword = viewModel::submitPassword,
                    )
                ChangeLockStage.CHOOSE_TYPE ->
                    ChooseNewDefaultLockStep(
                        selectedLockType = state.newLockType,
                        onBack = viewModel::cancelChangeDefaultLock,
                        onSelectLockType = viewModel::selectNewLockType,
                        onContinue = viewModel::confirmNewLockTypeChoice,
                    )
                ChangeLockStage.SET_NEW ->
                    ChangeLockCredentialStep(
                        lockType = state.newLockType,
                        badgeLabel =
                        if (state.isConfirming) {
                            "Confirm new ${state.newLockType.displayLabel()}"
                        } else {
                            "Set new ${state.newLockType.displayLabel()}"
                        },
                        headline =
                        if (state.isConfirming) {
                            "Re-enter your ${state.newLockType.displayLabel()}"
                        } else {
                            "Create your ${state.newLockType.displayLabel()}"
                        },
                        supportingText = state.errorMessage ?: "Stored encrypted on this device only.",
                        isError = state.errorMessage != null,
                        submitLabel = if (state.isConfirming) "Save lock" else "Continue",
                        state = state,
                        onBack = viewModel::goBackInChangeFlow,
                        onPinDigit = viewModel::onPinDigit,
                        onPinBackspace = viewModel::onPinBackspace,
                        onPatternComplete = viewModel::onPatternComplete,
                        onPasswordChanged = viewModel::onPasswordChanged,
                        onSubmitPassword = viewModel::submitPassword,
                    )
            }
        }
    }
}

@Composable
internal fun SettingsMainContent(
    state: SettingsUiState,
    onOpenDrawer: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onStartChangeDefaultLock: () -> Unit,
    onSelectTimeout: (Timeout) -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val currentLockSubtitle =
        when (state.defaultLockType) {
            LockType.PIN -> "Currently 4-digit PIN"
            LockType.PATTERN -> "Currently Pattern"
            LockType.PASSWORD -> "Currently Alphanumeric password"
        }
    val biometricSubtitle =
        if (state.biometricAvailable) {
            "Use fingerprint or face unlock"
        } else {
            "No strong biometric enrolled"
        }

    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        LockItTopBar(
            title = "Settings",
            onOpenDrawer = onOpenDrawer,
        )

        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = LockItSpacing.PageMargin)
                .padding(bottom = LockItSpacing.GutterXl),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXl),
        ) {
            if (state.statusMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = LockItShapeTokens.Large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    tonalElevation = 0.dp,
                ) {
                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(LockItSpacing.GutterLg),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd)) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        LockItThemeChoiceCard(
                            mode = mode,
                            selected = state.themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd)) {
                Text(
                    text = "Default lock settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm)) {
                    LockItSettingRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Biometric unlock",
                        subtitle = biometricSubtitle,
                        trailingContent = {
                            Switch(
                                checked = state.biometricEnabled && state.biometricAvailable,
                                onCheckedChange = onToggleBiometric,
                                enabled = state.biometricAvailable || state.biometricEnabled,
                                colors =
                                SwitchDefaults.colors(
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                ),
                            )
                        },
                    )
                    LockItSettingRow(
                        icon = Icons.Rounded.LockReset,
                        title = "Change default lock",
                        subtitle = currentLockSubtitle,
                        onClick = onStartChangeDefaultLock,
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = LockItShapeTokens.Large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp,
                    ) {
                        Column(
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = LockItSpacing.GutterLg, vertical = LockItSpacing.GutterMd),
                            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Default lock timeout",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            LockItTimeoutChipGroup(
                                selectedTimeout = state.defaultTimeout,
                                onSelectTimeout = { selected ->
                                    if (selected != null) onSelectTimeout(selected)
                                },
                                includeDefaultOption = false,
                            )
                        }
                    }
                }
            }

            BatteryOptimizationCard(onOpenAppSettings = onOpenAppSettings)
        }
    }
}

@Composable
private fun BatteryOptimizationCard(onOpenAppSettings: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = LockItShapeTokens.Large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(LockItSpacing.GutterLg),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Keep Lock It running",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text =
                "Some phones aggressively stop background apps. If locking pauses unexpectedly, " +
                    "set Lock It battery usage to Unrestricted in app settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LockItTonalButton(
                text = "Keep Lock It running",
                onClick = onOpenAppSettings,
            )
        }
    }
}

@Composable
private fun ChooseNewDefaultLockStep(
    selectedLockType: LockType,
    onBack: () -> Unit,
    onSelectLockType: (LockType) -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterLg),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
        ) {
            LockItIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Cancel",
                onClick = onBack,
            )
            Text(
                text = "Choose new lock",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd)) {
            LockItLockTypeCard(
                title = "PIN",
                icon = Icons.Rounded.Pin,
                selected = selectedLockType == LockType.PIN,
                onClick = { onSelectLockType(LockType.PIN) },
                modifier = Modifier.fillMaxWidth(),
            )
            LockItLockTypeCard(
                title = "Pattern",
                icon = Icons.Rounded.Pattern,
                selected = selectedLockType == LockType.PATTERN,
                onClick = { onSelectLockType(LockType.PATTERN) },
                modifier = Modifier.fillMaxWidth(),
            )
            LockItLockTypeCard(
                title = "Alphanumeric password",
                icon = Icons.Rounded.Password,
                selected = selectedLockType == LockType.PASSWORD,
                onClick = { onSelectLockType(LockType.PASSWORD) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        LockItPrimaryButton(
            text = "Continue",
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ChangeLockCredentialStep(
    lockType: LockType,
    badgeLabel: String,
    headline: String,
    supportingText: String,
    isError: Boolean,
    submitLabel: String,
    state: SettingsUiState,
    onBack: () -> Unit,
    onPinDigit: (String) -> Unit,
    onPinBackspace: () -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSubmitPassword: () -> Unit,
) {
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
            badgeLabel = badgeLabel,
            headline = headline,
            supportingText = supportingText,
            isError = isError,
            pinInput = state.pinInput,
            passwordInput = state.passwordInput,
            submitLabel = submitLabel,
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

@Preview(showBackground = true)
@Composable
private fun SettingsMainPreview() {
    LockItTheme(dynamicColor = false) {
        SettingsMainContent(
            state =
            SettingsUiState(
                themeMode = ThemeMode.LIGHT,
                biometricEnabled = true,
                biometricAvailable = true,
                defaultLockType = LockType.PIN,
                defaultTimeout = Timeout.TWO_MIN,
            ),
            onOpenDrawer = {},
            onSelectTheme = {},
            onToggleBiometric = {},
            onStartChangeDefaultLock = {},
            onSelectTimeout = {},
            onOpenAppSettings = {},
        )
    }
}
