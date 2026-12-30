package com.lockit.feature.lockscreen

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.component.LockItPrimaryButton
import com.lockit.core.designsystem.component.LockItTonalButton
import com.lockit.core.designsystem.component.PasswordLockInput
import com.lockit.core.designsystem.component.PatternLockGrid
import com.lockit.core.designsystem.component.PinDotsIndicator
import com.lockit.core.designsystem.component.PinNumericKeypad
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.LockType

private const val PIN_LENGTH = 4
private const val BLUR_SCRIM_ALPHA = 0.60f
private const val FALLBACK_SCRIM_ALPHA = 0.94f
private const val SHAKE_STEP_MS = 45
private const val SHAKE_DISTANCE_PX = 18f
private val AppBadgeSize = 64.dp
private val FallbackIconSize = 32.dp
private val FingerprintKeyHeight = 64.dp

@Composable
fun LockScreen(
    state: LockScreenUiState,
    blurActive: Boolean,
    onPinDigit: (String) -> Unit,
    onPinBackspace: () -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSubmitPassword: () -> Unit,
    onRequestBiometric: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(state.wrongAttemptCount) {
        if (state.wrongAttemptCount > 0) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val offsets = listOf(-SHAKE_DISTANCE_PX, SHAKE_DISTANCE_PX, -SHAKE_DISTANCE_PX / 2f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(SHAKE_STEP_MS))
            }
        }
    }

    val scrimAlpha = if (blurActive) BLUR_SCRIM_ALPHA else FALLBACK_SCRIM_ALPHA

    Box(
        modifier =
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = scrimAlpha)),
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterXl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            LockedAppHeader(
                appLabel = state.appLabel,
                appIcon = state.appIcon,
                promptText = headerPromptFor(state.effectiveLockType),
            )

            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = LockItSpacing.GutterLg),
                contentAlignment = Alignment.Center,
            ) {
                when (state.effectiveLockType) {
                    LockType.PIN ->
                        PinLockBody(
                            pinInput = state.pinInput,
                            errorMessage = state.errorMessage,
                            biometricEnabled = state.biometricEnabled,
                            shakeOffsetX = shakeOffset.value,
                            onPinDigit = onPinDigit,
                            onPinBackspace = onPinBackspace,
                            onRequestBiometric = onRequestBiometric,
                        )
                    LockType.PATTERN ->
                        PatternLockBody(
                            errorMessage = state.errorMessage,
                            shakeOffsetX = shakeOffset.value,
                            onPatternComplete = onPatternComplete,
                        )
                    LockType.PASSWORD ->
                        PasswordLockBody(
                            passwordInput = state.passwordInput,
                            errorMessage = state.errorMessage,
                            isVerifying = state.isVerifying,
                            shakeOffsetX = shakeOffset.value,
                            onPasswordChanged = onPasswordChanged,
                            onSubmitPassword = onSubmitPassword,
                        )
                }
            }

            LockScreenFooter(
                lockType = state.effectiveLockType,
                biometricEnabled = state.biometricEnabled,
                onRequestBiometric = onRequestBiometric,
            )
        }
    }
}

private fun headerPromptFor(lockType: LockType): String? = when (lockType) {
    LockType.PIN -> null
    LockType.PATTERN -> "Draw your pattern to unlock"
    LockType.PASSWORD -> "Enter your password to unlock"
}

@Composable
private fun LockedAppHeader(appLabel: String, appIcon: Bitmap?, promptText: String?) {
    val imageBitmap = remember(appIcon) { appIcon?.asImageBitmap() }
    Column(
        modifier = Modifier.padding(top = LockItSpacing.GutterMd),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                modifier =
                Modifier
                    .size(AppBadgeSize)
                    .clip(LockItShapeTokens.Large),
            )
        } else {
            Box(
                modifier =
                Modifier
                    .size(AppBadgeSize)
                    .clip(LockItShapeTokens.Large)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(FallbackIconSize),
                )
            }
        }
        Text(
            text = appLabel,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (promptText != null) {
            Text(
                text = promptText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PinLockBody(
    pinInput: String,
    errorMessage: String?,
    biometricEnabled: Boolean,
    shakeOffsetX: Float,
    onPinDigit: (String) -> Unit,
    onPinBackspace: () -> Unit,
    onRequestBiometric: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
    ) {
        Column(
            modifier = Modifier.graphicsLayer { translationX = shakeOffsetX },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        ) {
            PinDotsIndicator(
                enteredLength = pinInput.length,
                totalLength = PIN_LENGTH,
                isError = errorMessage != null,
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            } else {
                Spacer(modifier = Modifier.height(LockItSpacing.GutterLg))
            }
        }

        PinNumericKeypad(
            onDigit = onPinDigit,
            onBackspace = onPinBackspace,
            bottomLeftContent = {
                if (biometricEnabled) {
                    Surface(
                        onClick = onRequestBiometric,
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(FingerprintKeyHeight),
                        shape = LockItShapeTokens.Pill,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        tonalElevation = 0.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "Unlock with fingerprint",
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun PatternLockBody(errorMessage: String?, shakeOffsetX: Float, onPatternComplete: (List<Int>) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
    ) {
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.graphicsLayer { translationX = shakeOffsetX },
                textAlign = TextAlign.Center,
            )
        }
        PatternLockGrid(
            onPatternComplete = onPatternComplete,
            isError = errorMessage != null,
            modifier = Modifier.graphicsLayer { translationX = shakeOffsetX },
        )
    }
}

@Composable
private fun PasswordLockBody(
    passwordInput: String,
    errorMessage: String?,
    isVerifying: Boolean,
    shakeOffsetX: Float,
    onPasswordChanged: (String) -> Unit,
    onSubmitPassword: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = shakeOffsetX },
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PasswordLockInput(
                value = passwordInput,
                onValueChange = onPasswordChanged,
                onDone = onSubmitPassword,
                placeholder = "Password",
                isError = errorMessage != null,
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
        LockItPrimaryButton(
            text = "Unlock",
            leadingIcon = Icons.Rounded.LockOpen,
            onClick = onSubmitPassword,
            enabled = !isVerifying,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LockScreenFooter(lockType: LockType, biometricEnabled: Boolean, onRequestBiometric: () -> Unit) {
    when {
        lockType == LockType.PIN ->
            Text(
                text = "Protected by Lock It",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        biometricEnabled ->
            LockItTonalButton(
                text = "Use fingerprint",
                leadingIcon = Icons.Rounded.Fingerprint,
                onClick = onRequestBiometric,
            )
        else ->
            Text(
                text = "Protected by Lock It",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
    }
}

@Preview(showBackground = true)
@Composable
private fun LockScreenPinPreview() {
    LockItTheme(themeMode = com.lockit.core.model.ThemeMode.DARK, dynamicColor = false) {
        LockScreen(
            state =
            LockScreenUiState(
                packageName = "com.example.bank",
                appLabel = "Banking",
                effectiveLockType = LockType.PIN,
                biometricEnabled = true,
                pinInput = "1234",
                errorMessage = "Wrong PIN, try again",
                isReady = true,
            ),
            blurActive = false,
            onPinDigit = {},
            onPinBackspace = {},
            onPatternComplete = {},
            onPasswordChanged = {},
            onSubmitPassword = {},
            onRequestBiometric = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LockScreenPatternPreview() {
    LockItTheme(themeMode = com.lockit.core.model.ThemeMode.DARK, dynamicColor = false) {
        LockScreen(
            state =
            LockScreenUiState(
                packageName = "com.example.gallery",
                appLabel = "Gallery",
                effectiveLockType = LockType.PATTERN,
                biometricEnabled = true,
                isReady = true,
            ),
            blurActive = false,
            onPinDigit = {},
            onPinBackspace = {},
            onPatternComplete = {},
            onPasswordChanged = {},
            onSubmitPassword = {},
            onRequestBiometric = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LockScreenPasswordPreview() {
    LockItTheme(themeMode = com.lockit.core.model.ThemeMode.DARK, dynamicColor = false) {
        LockScreen(
            state =
            LockScreenUiState(
                packageName = "com.example.mail",
                appLabel = "Mail",
                effectiveLockType = LockType.PASSWORD,
                biometricEnabled = true,
                passwordInput = "secret",
                isReady = true,
            ),
            blurActive = false,
            onPinDigit = {},
            onPinBackspace = {},
            onPatternComplete = {},
            onPasswordChanged = {},
            onSubmitPassword = {},
            onRequestBiometric = {},
        )
    }
}
