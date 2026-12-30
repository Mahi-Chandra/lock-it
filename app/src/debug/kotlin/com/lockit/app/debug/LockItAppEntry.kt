package com.lockit.app.debug

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lockit.app.navigation.LockItNavShell
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.ThemeMode
import com.lockit.feature.onboarding.OnboardingScreen

private const val PREVIEW_TAP_THRESHOLD = 5

@Composable
fun LockItAppEntry(themeMode: ThemeMode, onboardingDone: Boolean) {
    var showPreview by remember { mutableStateOf(false) }
    var tapCount by remember { mutableIntStateOf(0) }

    when {
        showPreview ->
            DesignPreviewScreen(
                initialThemeMode = themeMode,
                onClose = {
                    showPreview = false
                    tapCount = 0
                },
            )
        !onboardingDone ->
            LockItTheme(themeMode = themeMode) {
                OnboardingScreen()
            }
        else ->
            LockItTheme(themeMode = themeMode) {
                LockItNavShell(
                    onDrawerTitleTap = {
                        tapCount += 1
                        if (tapCount >= PREVIEW_TAP_THRESHOLD) {
                            showPreview = true
                        }
                    },
                )
            }
    }
}
