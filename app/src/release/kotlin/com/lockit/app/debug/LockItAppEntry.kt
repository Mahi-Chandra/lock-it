package com.lockit.app.debug

import androidx.compose.runtime.Composable
import com.lockit.app.navigation.LockItNavShell
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.ThemeMode

@Composable
fun LockItAppEntry(themeMode: ThemeMode) {
    LockItTheme(themeMode = themeMode) {
        LockItNavShell()
    }
}
