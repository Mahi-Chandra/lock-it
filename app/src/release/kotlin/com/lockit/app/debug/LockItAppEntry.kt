package com.lockit.app.debug

import androidx.compose.runtime.Composable
import com.lockit.app.navigation.LockItNavShell
import com.lockit.core.designsystem.theme.LockItTheme

@Composable
fun LockItAppEntry() {
    LockItTheme {
        LockItNavShell()
    }
}
