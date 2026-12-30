package com.lockit.app.debug

import androidx.compose.runtime.Composable
import com.lockit.app.navigation.LockItNavShell
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.ThemeMode
import com.lockit.feature.onboarding.OnboardingScreen

@Composable
fun LockItAppEntry(themeMode: ThemeMode, onboardingDone: Boolean) {
    LockItTheme(themeMode = themeMode) {
        if (onboardingDone) {
            LockItNavShell()
        } else {
            OnboardingScreen()
        }
    }
}
