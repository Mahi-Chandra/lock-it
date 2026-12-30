package com.lockit.core.designsystem.component

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lockit.core.designsystem.R
import com.lockit.core.designsystem.theme.LockItMotion
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MascotPose(@DrawableRes val drawableRes: Int, val description: String) {
    HAPPY(R.drawable.mascot_happy, "Happy Lock It mascot"),
    SLEEPY(R.drawable.mascot_sleepy, "Sleepy Lock It mascot"),
    WAVING(R.drawable.mascot_waving, "Waving Lock It mascot"),
    CELEBRATING(R.drawable.mascot_celebrating, "Celebrating Lock It mascot"),
    STERN(R.drawable.mascot_stern, "Stern Lock It mascot"),
    PEEKING(R.drawable.mascot_peeking, "Peeking Lock It mascot"),
    THINKING(R.drawable.mascot_thinking, "Thinking Lock It mascot"),
}

enum class IdleEffect {
    NONE,
    BLINK,
    YAWN,
}

data class IdleBeat(val pose: MascotPose? = null, val effect: IdleEffect = IdleEffect.NONE, val durationMs: Long)

private const val BEAT_REST_LONG_MS = 3_000L
private const val BEAT_REST_SHORT_MS = 1_800L
private const val BEAT_BLINK_MS = 220L
private const val BEAT_WAVE_MS = 1_600L
private const val BEAT_YAWN_MS = 900L
private const val BEAT_PEEK_MS = 1_600L
private const val TAP_WAVE_DURATION_MS = 1_200L
private const val FLOAT_DURATION_MS = 3_000
private const val FLOAT_AMPLITUDE_DP = 4f
private const val BLINK_SCALE_Y = 0.88f
private const val BLINK_SCALE_X = 1.05f
private const val YAWN_SCALE_UP = 1.08f
private const val YAWN_SCALE_X = 0.96f
private const val ANIM_HALF_MS = 110
private const val YAWN_UP_MS = 420
private const val YAWN_DOWN_MS = 480

/**
 * Storyboard-driven idle loop: resting -> blink -> wave -> yawn -> peek -> resting.
 */
val DefaultMascotIdleBeats: List<IdleBeat> =
    listOf(
        IdleBeat(durationMs = BEAT_REST_LONG_MS),
        IdleBeat(effect = IdleEffect.BLINK, durationMs = BEAT_BLINK_MS),
        IdleBeat(durationMs = BEAT_REST_SHORT_MS),
        IdleBeat(pose = MascotPose.WAVING, durationMs = BEAT_WAVE_MS),
        IdleBeat(durationMs = BEAT_REST_SHORT_MS),
        IdleBeat(effect = IdleEffect.YAWN, durationMs = BEAT_YAWN_MS),
        IdleBeat(durationMs = BEAT_REST_SHORT_MS),
        IdleBeat(pose = MascotPose.PEEKING, durationMs = BEAT_PEEK_MS),
    )

@Composable
fun Mascot(
    restingPose: MascotPose,
    modifier: Modifier = Modifier,
    idleEnabled: Boolean = true,
    beats: List<IdleBeat> = DefaultMascotIdleBeats,
    onTap: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reduceMotion =
        remember(context) {
            isReduceMotionEnabled(context)
        }

    val isVisible = rememberMascotVisibility(lifecycleOwner)

    var activePose by remember(restingPose) { mutableStateOf(restingPose) }
    var tapWaveTrigger by remember { mutableIntStateOf(0) }
    var isTapWaving by remember { mutableStateOf(false) }
    val effectScaleX = remember { Animatable(1f) }
    val effectScaleY = remember { Animatable(1f) }

    val shouldAnimate = idleEnabled && !reduceMotion && isVisible

    // Tap reaction: briefly wave then return to resting pose and resume idle loop
    LaunchedEffect(tapWaveTrigger, restingPose) {
        if (tapWaveTrigger > 0 && !reduceMotion) {
            isTapWaving = true
            activePose = MascotPose.WAVING
            delay(TAP_WAVE_DURATION_MS)
            isTapWaving = false
        } else {
            isTapWaving = false
        }
        activePose = restingPose
    }

    // Idle storyboard loop (paused off-screen, during tap wave, or when reduce motion is active)
    LaunchedEffect(restingPose, shouldAnimate, isTapWaving, beats) {
        if (!shouldAnimate || beats.isEmpty() || isTapWaving) {
            if (!isTapWaving) activePose = restingPose
            effectScaleX.snapTo(1f)
            effectScaleY.snapTo(1f)
            return@LaunchedEffect
        }
        var index = 0
        while (true) {
            val beat = beats[index % beats.size]
            activePose = beat.pose ?: restingPose
            runIdleBeat(beat, effectScaleX, effectScaleY)
            index += 1
        }
    }

    val floatPx = with(LocalDensity.current) { FLOAT_AMPLITUDE_DP.dp.toPx() }
    val floatOffsetY =
        if (shouldAnimate) {
            val transition = rememberInfiniteTransition(label = "mascotFloat")
            val value by transition.animateFloat(
                initialValue = -floatPx,
                targetValue = floatPx,
                animationSpec =
                infiniteRepeatable(
                    animation = tween(FLOAT_DURATION_MS, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "floatY",
            )
            value
        } else {
            0f
        }

    val clickModifier =
        if (onTap != null) {
            Modifier.clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                role = Role.Button,
                onClick = {
                    tapWaveTrigger += 1
                    onTap()
                },
            )
        } else {
            Modifier
        }

    Box(
        modifier =
        modifier
            .semantics { contentDescription = activePose.description }
            .then(clickModifier)
            .graphicsLayer {
                translationY = floatOffsetY
                scaleX = effectScaleX.value
                scaleY = effectScaleY.value
            },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = activePose,
            transitionSpec = {
                fadeIn(LockItMotion.stateChangeSpec()) togetherWith
                    fadeOut(LockItMotion.stateChangeSpec())
            },
            label = "mascotPose",
        ) { pose ->
            Image(
                painter = painterResource(pose.drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private suspend fun runIdleBeat(beat: IdleBeat, scaleX: Animatable<Float, *>, scaleY: Animatable<Float, *>) {
    when (beat.effect) {
        IdleEffect.NONE -> delay(beat.durationMs)
        IdleEffect.BLINK -> {
            animateScalePair(scaleX, scaleY, BLINK_SCALE_X, BLINK_SCALE_Y, ANIM_HALF_MS)
            animateScalePair(scaleX, scaleY, 1f, 1f, ANIM_HALF_MS)
        }
        IdleEffect.YAWN -> {
            animateScalePair(scaleX, scaleY, YAWN_SCALE_X, YAWN_SCALE_UP, YAWN_UP_MS)
            animateScalePair(scaleX, scaleY, 1f, 1f, YAWN_DOWN_MS)
        }
    }
}

private suspend fun animateScalePair(
    scaleX: Animatable<Float, *>,
    scaleY: Animatable<Float, *>,
    targetX: Float,
    targetY: Float,
    durationMs: Int,
) {
    coroutineScope {
        launch { scaleX.animateTo(targetX, tween(durationMs, easing = FastOutSlowInEasing)) }
        launch { scaleY.animateTo(targetY, tween(durationMs, easing = FastOutSlowInEasing)) }
    }
}

@Composable
private fun rememberMascotVisibility(lifecycleOwner: androidx.lifecycle.LifecycleOwner): Boolean {
    var isVisible by remember(lifecycleOwner) { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> isVisible = true
                    Lifecycle.Event.ON_PAUSE -> isVisible = false
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return isVisible
}

private fun isReduceMotionEnabled(context: android.content.Context): Boolean {
    val scale =
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        } catch (_: SecurityException) {
            1f
        }
    return scale == 0f
}

@Preview(showBackground = true)
@Composable
private fun MascotPreview() {
    LockItTheme(dynamicColor = false) {
        Surface {
            Box(modifier = Modifier.padding(LockItSpacing.GutterLg)) {
                Mascot(
                    restingPose = MascotPose.HAPPY,
                    modifier = Modifier.size(220.dp),
                    idleEnabled = false,
                )
            }
        }
    }
}
