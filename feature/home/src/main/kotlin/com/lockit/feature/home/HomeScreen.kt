package com.lockit.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.lockit.core.common.formatElapsedDuration
import com.lockit.core.common.formatLockedAppsCount
import com.lockit.core.common.formatRemainingCountdown
import com.lockit.core.designsystem.component.LockItBottomSheet
import com.lockit.core.designsystem.component.LockItIconButton
import com.lockit.core.designsystem.component.LockItPrimaryButton
import com.lockit.core.designsystem.component.LockItStatusHeadline
import com.lockit.core.designsystem.component.LockItTimerChip
import com.lockit.core.designsystem.component.LockItTonalButton
import com.lockit.core.designsystem.component.LockItTopBar
import com.lockit.core.designsystem.component.Mascot
import com.lockit.core.designsystem.component.MascotPose
import com.lockit.core.designsystem.theme.LockItMotion
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.model.PAUSED_INDEFINITELY
import com.lockit.core.model.ProtectionState
import kotlinx.coroutines.delay

private const val TICK_INTERVAL_MS = 1_000L
private val HomeMascotSize = 300.dp
private val SwitchIconSize = 16.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenDrawer: () -> Unit,
    onNavigateApps: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier,
    healthIssueMessage: String? = null,
    onFixPermissions: (() -> Unit)? = null,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var clockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(healthIssueMessage) {
        viewModel.setHealthIssue(healthIssueMessage)
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = System.currentTimeMillis()
                clockMillis = now
                viewModel.onTick(now)
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    val restingPose = resolveRestingPose(state.protectionState)
    val (headline, supportingText) = resolveHomeCopy(state)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            LockItTopBar(
                onOpenDrawer = onOpenDrawer,
                actions = {
                    LockItIconButton(
                        icon = Icons.Rounded.Apps,
                        contentDescription = "Apps",
                        onClick = onNavigateApps,
                    )
                    LockItIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = onNavigateSettings,
                    )
                    ProtectionSwitch(
                        checked = state.protectionState == ProtectionState.PROTECTED,
                        onCheckedChange = { wantProtected ->
                            if (wantProtected) {
                                viewModel.resumeProtection()
                            } else {
                                viewModel.openPauseSheet()
                            }
                        },
                    )
                },
            )

            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = LockItSpacing.PageMargin),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Mascot(
                    restingPose = restingPose,
                    modifier = Modifier.size(HomeMascotSize),
                    idleEnabled = true,
                    onTap = {},
                )
                Spacer(modifier = Modifier.height(LockItSpacing.GutterLg))
                LockItStatusHeadline(
                    headline = headline,
                    supportingText = supportingText,
                )
            }

            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = LockItSpacing.PageMargin,
                        vertical = LockItSpacing.GutterXl,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = state.protectionState,
                    transitionSpec = {
                        fadeIn(LockItMotion.stateChangeSpec()) togetherWith
                            fadeOut(LockItMotion.stateChangeSpec())
                    },
                    label = "homeBottomBar",
                ) { protectionState ->
                    HomeBottomAction(
                        protectionState = protectionState,
                        protectionStartedAt = state.protectionStartedAt,
                        pausedUntil = state.pausedUntil,
                        clockMillis = clockMillis,
                        onFixPermissions = onFixPermissions,
                        onResume = { viewModel.resumeProtection() },
                    )
                }
            }
        }
    }

    if (state.showPauseSheet) {
        PauseDurationSheet(
            onSelect = viewModel::pauseFor,
            onDismiss = viewModel::dismissPauseSheet,
        )
    }
}

private fun resolveRestingPose(state: ProtectionState): MascotPose = when (state) {
    ProtectionState.PROTECTED -> MascotPose.HAPPY
    ProtectionState.PAUSED -> MascotPose.SLEEPY
    ProtectionState.UNPROTECTED -> MascotPose.PEEKING
}

private fun resolveHomeCopy(state: HomeUiState): Pair<String, String> = when (state.protectionState) {
    ProtectionState.PROTECTED ->
        "Your apps are protected" to formatLockedAppsCount(state.lockedAppsCount)
    ProtectionState.PAUSED -> {
        val note =
            if (state.pausedUntil == PAUSED_INDEFINITELY) {
                "Until you turn it back on"
            } else {
                "Tap resume when you're ready"
            }
        "Protection is paused" to note
    }
    ProtectionState.UNPROTECTED ->
        "Your apps are not protected" to (state.healthIssueMessage ?: "Resume protection to lock your apps")
}

@Composable
private fun HomeBottomAction(
    protectionState: ProtectionState,
    protectionStartedAt: Long,
    pausedUntil: Long,
    clockMillis: Long,
    onFixPermissions: (() -> Unit)?,
    onResume: () -> Unit,
) {
    when (protectionState) {
        ProtectionState.PROTECTED -> {
            val elapsed = if (protectionStartedAt > 0L) clockMillis - protectionStartedAt else 0L
            LockItTimerChip(
                timeText = formatElapsedDuration(elapsed),
                paused = false,
            )
        }
        ProtectionState.PAUSED -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
            ) {
                val remainingText =
                    if (pausedUntil == PAUSED_INDEFINITELY) {
                        "Paused"
                    } else {
                        formatRemainingCountdown(pausedUntil - clockMillis)
                    }
                LockItTimerChip(
                    timeText = remainingText,
                    paused = true,
                )
                LockItPrimaryButton(
                    text = "Resume protection",
                    leadingIcon = Icons.Rounded.PlayArrow,
                    onClick = onResume,
                )
            }
        }
        ProtectionState.UNPROTECTED -> {
            if (onFixPermissions != null) {
                LockItPrimaryButton(
                    text = "Fix now",
                    leadingIcon = Icons.Rounded.Build,
                    onClick = onFixPermissions,
                )
            } else {
                LockItPrimaryButton(
                    text = "Resume protection",
                    leadingIcon = Icons.Rounded.PlayArrow,
                    onClick = onResume,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PauseDurationSheet(onSelect: (PauseDuration) -> Unit, onDismiss: () -> Unit) {
    LockItBottomSheet(
        title = "Pause protection",
        onDismissRequest = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        ) {
            LockItTonalButton(
                text = PauseDuration.FIVE_MIN.label,
                onClick = { onSelect(PauseDuration.FIVE_MIN) },
                modifier = Modifier.weight(1f),
            )
            LockItPrimaryButton(
                text = PauseDuration.FIFTEEN_MIN.label,
                onClick = { onSelect(PauseDuration.FIFTEEN_MIN) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        ) {
            LockItTonalButton(
                text = PauseDuration.ONE_HOUR.label,
                onClick = { onSelect(PauseDuration.ONE_HOUR) },
                modifier = Modifier.weight(1f),
            )
            LockItTonalButton(
                text = PauseDuration.INDEFINITE.label,
                onClick = { onSelect(PauseDuration.INDEFINITE) },
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = "You can resume anytime from the switch or button.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProtectionSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val label = if (checked) "Pause protection" else "Resume protection"
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.semantics { contentDescription = label },
        thumbContent = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                modifier = Modifier.size(SwitchIconSize),
            )
        },
        colors =
        SwitchDefaults.colors(
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
            uncheckedIconColor = MaterialTheme.colorScheme.surface,
        ),
    )
}
