package com.lockit.core.designsystem.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.lockit.core.model.ThemeMode

@Composable
fun LockItTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val supportsDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme: ColorScheme =
        when (themeMode) {
            ThemeMode.LIGHT -> {
                if (supportsDynamic) dynamicLightColorScheme(context) else LockItLightColorScheme
            }
            ThemeMode.DARK -> {
                if (supportsDynamic) dynamicDarkColorScheme(context) else LockItDarkColorScheme
            }
            ThemeMode.AMOLED -> {
                if (supportsDynamic) {
                    amoledColorSchemeFrom(dynamicDarkColorScheme(context))
                } else {
                    LockItAmoledColorScheme
                }
            }
        }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val useLightBars = themeMode == ThemeMode.LIGHT
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useLightBars
            controller.isAppearanceLightNavigationBars = useLightBars
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LockItTypography,
        shapes = LockItShapes,
        content = content,
    )
}
