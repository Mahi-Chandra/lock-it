package com.lockit.app.debug

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lockit.app.navigation.LockItNavShell
import com.lockit.core.designsystem.theme.LockItTheme

private const val PREVIEW_TAP_THRESHOLD = 5

@Composable
fun LockItAppEntry() {
    var showPreview by remember { mutableStateOf(false) }
    var tapCount by remember { mutableIntStateOf(0) }

    if (showPreview) {
        DesignPreviewScreen(
            onClose = {
                showPreview = false
                tapCount = 0
            },
        )
    } else {
        LockItTheme {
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
