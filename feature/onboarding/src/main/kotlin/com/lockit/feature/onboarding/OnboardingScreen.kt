package com.lockit.feature.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pattern
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockit.core.designsystem.component.LockItIconButton
import com.lockit.core.designsystem.component.LockItLockTypeCard
import com.lockit.core.designsystem.component.LockItPrimaryButton
import com.lockit.core.designsystem.component.LockItTonalButton
import com.lockit.core.designsystem.component.PasswordLockInput
import com.lockit.core.designsystem.component.PatternLockGrid
import com.lockit.core.designsystem.component.PinDotsIndicator
import com.lockit.core.designsystem.component.PinNumericKeypad
import com.lockit.core.designsystem.theme.LockItMotion
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.model.LockType
import com.lockit.core.designsystem.R as DesignR

private const val TOTAL_PROGRESS_STEPS = 4
private val ProgressBarHeight = 8.dp
private val WelcomeMascotHeight = 320.dp
private val CelebratingMascotSize = 72.dp
private val BiometricHeroSize = 176.dp
private val BiometricIconSize = 72.dp
private val PillIconSize = 16.dp
private val StatusIconSize = 18.dp
private val TextMaxWidth = 320.dp

@Composable
fun OnboardingScreen(modifier: Modifier = Modifier, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) {
            viewModel.refreshPermissions()
        }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshPermissions()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = state.step > ONBOARDING_STEP_WELCOME) {
        viewModel.goBack()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        if (!state.isReady) {
            Box(modifier = Modifier.fillMaxSize())
            return@Surface
        }

        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                fadeIn(LockItMotion.stateChangeSpec()) togetherWith fadeOut(LockItMotion.stateChangeSpec())
            },
            modifier =
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            label = "onboardingStep",
        ) { step ->
            when (step) {
                ONBOARDING_STEP_WELCOME ->
                    WelcomeStepContent(onGetStarted = viewModel::startOnboarding)
                ONBOARDING_STEP_CHOOSE_LOCK ->
                    ChooseLockTypeStepContent(
                        selectedLockType = state.selectedLockType,
                        onSelectLockType = viewModel::selectLockType,
                        onContinue = viewModel::confirmLockTypeChoice,
                    )
                ONBOARDING_STEP_SET_LOCK ->
                    SetLockStepContent(
                        state = state,
                        onBack = { viewModel.goBack() },
                        onPinDigit = viewModel::onPinDigit,
                        onPinBackspace = viewModel::onPinBackspace,
                        onPatternComplete = viewModel::onPatternComplete,
                        onPasswordChanged = viewModel::onPasswordChanged,
                        onSubmitPassword = viewModel::submitPassword,
                    )
                ONBOARDING_STEP_BIOMETRIC ->
                    BiometricStepContent(
                        onEnable = viewModel::onEnableBiometric,
                        onSkip = viewModel::onSkipBiometric,
                    )
                else ->
                    PermissionsDoneStepContent(
                        permissions = state.permissions,
                        isSaving = state.isSaving,
                        onOpenUsageAccess = {
                            context.startActivity(PermissionIntents.usageAccess())
                        },
                        onOpenOverlay = {
                            context.startActivity(PermissionIntents.overlay(context.packageName))
                        },
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !state.permissions.notifications
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                context.startActivity(PermissionIntents.notifications(context.packageName))
                            }
                        },
                        onDone = viewModel::finishOnboarding,
                    )
            }
        }
    }
}

@Composable
private fun OnboardingStepIndicator(currentStep: Int, modifier: Modifier = Modifier) {
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .semantics { stateDescription = "Setup step $currentStep of $TOTAL_PROGRESS_STEPS" },
        horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
    ) {
        for (i in 1..TOTAL_PROGRESS_STEPS) {
            val active = i <= currentStep
            Surface(
                modifier =
                Modifier
                    .weight(1f)
                    .height(ProgressBarHeight),
                shape = LockItShapeTokens.Pill,
                color =
                if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                tonalElevation = 0.dp,
            ) {}
        }
    }
}

@Composable
private fun WelcomeStepContent(onGetStarted: () -> Unit) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterXl),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(LockItSpacing.GutterSm))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
        ) {
            Image(
                painter = painterResource(DesignR.drawable.mascot_waving),
                contentDescription = "Lock It mascot waving hello",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(WelcomeMascotHeight),
            )
            Text(
                text = "Your apps, safe and sound",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = TextMaxWidth),
            )
        }

        LockItPrimaryButton(
            text = "Get started",
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            onClick = onGetStarted,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ChooseLockTypeStepContent(
    selectedLockType: LockType,
    onSelectLockType: (LockType) -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterXl),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        OnboardingStepIndicator(currentStep = 1)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Choose your lock",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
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
        }

        LockItPrimaryButton(
            text = "Continue",
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private data class SetLockCopy(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val badge: String,
    val headline: String,
)

private fun resolveSetLockCopy(lockType: LockType, isConfirming: Boolean): SetLockCopy = when (lockType) {
    LockType.PIN ->
        SetLockCopy(
            icon = Icons.Rounded.Pin,
            badge = if (isConfirming) "Confirm your 4-digit PIN" else "Set your 4-digit PIN",
            headline = if (isConfirming) "Re-enter your PIN" else "Create your PIN",
        )
    LockType.PATTERN ->
        SetLockCopy(
            icon = Icons.Rounded.Pattern,
            badge = if (isConfirming) "Confirm your pattern" else "Draw your pattern",
            headline = if (isConfirming) "Re-draw your pattern" else "Create your pattern",
        )
    LockType.PASSWORD ->
        SetLockCopy(
            icon = Icons.Rounded.Password,
            badge = if (isConfirming) "Confirm your password" else "Set your password",
            headline = if (isConfirming) "Re-enter your password" else "Create your password",
        )
}

@Composable
private fun SetLockStepContent(
    state: OnboardingUiState,
    onBack: () -> Unit,
    onPinDigit: (String) -> Unit,
    onPinBackspace: () -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSubmitPassword: () -> Unit,
) {
    val copy = resolveSetLockCopy(state.selectedLockType, state.isConfirming)
    val badgeIcon = copy.icon
    val badgeLabel = copy.badge
    val headline = copy.headline

    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterXl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
        ) {
            OnboardingStepIndicator(currentStep = 2)
            LockItIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
            )
        }

        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = LockItSpacing.GutterMd),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
            ) {
                Surface(
                    shape = LockItShapeTokens.Pill,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    tonalElevation = 0.dp,
                ) {
                    Row(
                        modifier =
                        Modifier.padding(
                            horizontal = LockItSpacing.GutterMd,
                            vertical = LockItSpacing.GutterXs,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            modifier = Modifier.size(PillIconSize),
                        )
                        Text(text = badgeLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = state.errorMessage ?: "Stored encrypted on this device only.",
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                    if (state.errorMessage != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                )
            }

            when (state.selectedLockType) {
                LockType.PIN -> {
                    PinDotsIndicator(
                        enteredLength = state.pinInput.length,
                        totalLength = PIN_LENGTH,
                        isError = state.errorMessage != null,
                    )
                    PinNumericKeypad(
                        onDigit = onPinDigit,
                        onBackspace = onPinBackspace,
                    )
                }
                LockType.PATTERN -> {
                    PatternLockGrid(
                        onPatternComplete = onPatternComplete,
                        isError = state.errorMessage != null,
                    )
                    Text(
                        text = "Connect at least 4 dots",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LockType.PASSWORD -> {
                    PasswordLockInput(
                        value = state.passwordInput,
                        onValueChange = onPasswordChanged,
                        onDone = onSubmitPassword,
                        placeholder =
                        if (state.isConfirming) "Confirm password" else "At least 4 characters",
                        isError = state.errorMessage != null,
                    )
                    LockItPrimaryButton(
                        text = if (state.isConfirming) "Save lock" else "Continue",
                        onClick = onSubmitPassword,
                        enabled = !state.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(LockItSpacing.GutterSm))
    }
}

@Composable
private fun BiometricStepContent(onEnable: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterXl),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OnboardingStepIndicator(currentStep = 3)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXl),
        ) {
            Surface(
                modifier = Modifier.size(BiometricHeroSize),
                shape = LockItShapeTokens.ExtraLarge,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                tonalElevation = 0.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(BiometricIconSize),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
                modifier = Modifier.widthIn(max = TextMaxWidth),
            ) {
                Text(
                    text = "Unlock with fingerprint",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Use your device fingerprint or face unlock for instant access to locked apps.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        ) {
            LockItPrimaryButton(
                text = "Enable",
                leadingIcon = Icons.Rounded.Fingerprint,
                onClick = onEnable,
                modifier = Modifier.fillMaxWidth(),
            )
            LockItTonalButton(
                text = "Skip for now",
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PermissionsDoneStepContent(
    permissions: OnboardingPermissions,
    isSaving: Boolean,
    onOpenUsageAccess: () -> Unit,
    onOpenOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterXl),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        OnboardingStepIndicator(currentStep = TOTAL_PROGRESS_STEPS)

        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = LockItSpacing.GutterLg),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
        ) {
            Text(
                text = "Grant permissions",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd)) {
                PermissionRowCard(
                    title = "Usage access",
                    description = "Detects when a locked app opens",
                    granted = permissions.usageAccess,
                    onClick = onOpenUsageAccess,
                )
                PermissionRowCard(
                    title = "Display over other apps",
                    description = "Shows the lock screen before launch",
                    granted = permissions.displayOverApps,
                    onClick = onOpenOverlay,
                )
                PermissionRowCard(
                    title = "Notifications",
                    description = "Keeps pause timers visible",
                    granted = permissions.notifications,
                    onClick = onRequestNotifications,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = LockItShapeTokens.Large,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                tonalElevation = 0.dp,
            ) {
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(LockItSpacing.GutterMd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
                ) {
                    Image(
                        painter = painterResource(DesignR.drawable.mascot_celebrating),
                        contentDescription = "Celebrating mascot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(CelebratingMascotSize),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs)) {
                        Text(
                            text = "All set! You are ready to lock",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Tap Done to protect your first apps.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        LockItPrimaryButton(
            text = "Done",
            onClick = onDone,
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PermissionRowCard(title: String, description: String, granted: Boolean, onClick: () -> Unit) {
    val containerColor =
        if (granted) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    val badgeBg =
        if (granted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
    val badgeFg =
        if (granted) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = LockItShapeTokens.Large,
        color = containerColor,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(LockItSpacing.GutterLg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = LockItShapeTokens.Pill,
                color = badgeBg,
                contentColor = badgeFg,
                tonalElevation = 0.dp,
            ) {
                Row(
                    modifier =
                    Modifier
                        .defaultMinSize(minHeight = LockItSpacing.TouchTarget)
                        .padding(horizontal = LockItSpacing.GutterMd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
                ) {
                    Icon(
                        imageVector =
                        if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        modifier = Modifier.size(StatusIconSize),
                    )
                    Text(
                        text = if (granted) "Enabled" else "Disabled",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
