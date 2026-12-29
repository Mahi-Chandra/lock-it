package com.lockit.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.theme.LockItMonoTypography
import com.lockit.core.designsystem.theme.LockItMotion
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme

private val TimerIconSize = 20.dp

@Composable
fun LockItTimerChip(
    timeText: String,
    paused: Boolean,
    modifier: Modifier = Modifier,
) {
    val contentColor =
        if (paused) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val iconColor =
        if (paused) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.primary
        }
    val icon = if (paused) Icons.Rounded.PauseCircle else Icons.Rounded.Timer

    Surface(
        modifier = modifier,
        shape = LockItShapeTokens.Pill,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier =
            Modifier.padding(
                horizontal = LockItSpacing.GutterLg,
                vertical = LockItSpacing.GutterSm,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = if (paused) "Protection paused timer" else "Protected duration timer",
                tint = iconColor,
                modifier = Modifier.size(TimerIconSize),
            )
            Text(
                text = timeText,
                style = LockItMonoTypography.TimerLarge,
                color = contentColor,
            )
        }
    }
}

@Composable
fun LockItStatusHeadline(
    headline: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
) {
    AnimatedContent(
        targetState = headline to supportingText,
        transitionSpec = {
            fadeIn(LockItMotion.stateChangeSpec()) togetherWith fadeOut(LockItMotion.stateChangeSpec())
        },
        modifier = modifier,
        label = "statusHeadline",
    ) { (title, subtitle) ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LockItStatusPreview() {
    LockItTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(LockItSpacing.GutterLg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
                LockItStatusHeadline(
                    headline = "Your apps are protected",
                    supportingText = "12 apps locked",
                )
                LockItTimerChip(timeText = "04:28:15", paused = false)
                LockItTimerChip(timeText = "14:32", paused = true)
            }
        }
    }
}
