package com.lockit.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

object LockItMotion {
    const val STATE_CHANGE_DURATION_MS = 150
    const val SURFACE_ENTER_DURATION_MS = 300
    const val SURFACE_EXIT_DURATION_MS = 200

    val StateChangeEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val SurfaceEnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val SurfaceExitEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    fun <T> stateChangeSpec(): TweenSpec<T> = tween(
        durationMillis = STATE_CHANGE_DURATION_MS,
        easing = StateChangeEasing,
    )

    fun <T> surfaceEnterSpec(): TweenSpec<T> = tween(
        durationMillis = SURFACE_ENTER_DURATION_MS,
        easing = SurfaceEnterEasing,
    )

    fun <T> surfaceExitSpec(): TweenSpec<T> = tween(
        durationMillis = SURFACE_EXIT_DURATION_MS,
        easing = SurfaceExitEasing,
    )
}
