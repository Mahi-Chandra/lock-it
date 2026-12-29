package com.lockit.app.debug

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.lockit.core.designsystem.theme.LockItTheme

private const val PREVIEW_TAP_THRESHOLD = 5

@Composable
fun PlaceholderEntryContent() {
    var showPreview by remember { mutableStateOf(false) }
    var tapCount by remember { mutableIntStateOf(0) }

    if (showPreview) {
        DesignPreviewScreen(onClose = {
            showPreview = false
            tapCount = 0
        })
    } else {
        LockItTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Lock It",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier =
                        Modifier.clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                        ) {
                            tapCount += 1
                            if (tapCount >= PREVIEW_TAP_THRESHOLD) {
                                showPreview = true
                            }
                        },
                    )
                }
            }
        }
    }
}
