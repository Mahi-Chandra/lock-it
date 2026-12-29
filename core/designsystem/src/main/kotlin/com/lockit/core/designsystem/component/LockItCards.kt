package com.lockit.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pattern
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.theme.LockItColorTokens
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.ThemeMode

private val ThemePreviewHeight = 80.dp
private val ThemePreviewBarWidth = 32.dp
private val ThemePreviewBarHeight = 12.dp
private val ThemePreviewBlockHeight = 24.dp
private val ThemeCheckIconSize = 16.dp
private val LockIconBoxSize = 48.dp

@Composable
fun LockItThemeChoiceCard(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label =
        when (mode) {
            ThemeMode.LIGHT -> "Light"
            ThemeMode.DARK -> "Dark"
            ThemeMode.AMOLED -> "AMOLED"
        }
    val previewSurface: Color
    val previewPrimary: Color
    val previewBlock: Color
    when (mode) {
        ThemeMode.LIGHT -> {
            previewSurface = LockItColorTokens.Light.Surface
            previewPrimary = LockItColorTokens.Light.Primary
            previewBlock = LockItColorTokens.Light.SurfaceContainerHigh
        }
        ThemeMode.DARK -> {
            previewSurface = LockItColorTokens.Dark.Surface
            previewPrimary = LockItColorTokens.Dark.Primary
            previewBlock = LockItColorTokens.Dark.SurfaceContainerHigh
        }
        ThemeMode.AMOLED -> {
            previewSurface = LockItColorTokens.Amoled.Surface
            previewPrimary = LockItColorTokens.Amoled.Primary
            previewBlock = LockItColorTokens.Amoled.SurfaceContainerHigh
        }
    }

    val containerColor =
        if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    val contentColor =
        if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    Surface(
        modifier =
        modifier.semantics {
            this.selected = selected
        },
        shape = LockItShapeTokens.Large,
        color = containerColor,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier =
            Modifier
                .clickable(role = Role.RadioButton, onClick = onClick)
                .padding(LockItSpacing.GutterMd),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .height(ThemePreviewHeight)
                    .clip(LockItShapeTokens.Medium)
                    .background(previewSurface)
                    .padding(LockItSpacing.GutterSm),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier =
                    Modifier
                        .width(ThemePreviewBarWidth)
                        .height(ThemePreviewBarHeight)
                        .clip(LockItShapeTokens.Pill)
                        .background(previewPrimary),
                )
                Box(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(ThemePreviewBlockHeight)
                        .clip(LockItShapeTokens.Small)
                        .background(previewBlock),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ThemeCheckIconSize),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
fun LockItLockTypeCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val containerColor =
        if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    val titleColor =
        if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val shape = if (compact) LockItShapeTokens.Medium else LockItShapeTokens.Large

    Surface(
        modifier = modifier.semantics { this.selected = selected },
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier =
            Modifier
                .defaultMinSize(minHeight = LockItSpacing.TouchTarget)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .padding(if (compact) LockItSpacing.GutterMd else LockItSpacing.GutterLg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement =
            Arrangement.spacedBy(if (compact) LockItSpacing.GutterSm else LockItSpacing.GutterLg),
        ) {
            if (compact) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = titleColor,
                )
            } else {
                val badgeBg =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                val badgeFg =
                    if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                Box(
                    modifier =
                    Modifier
                        .size(LockIconBoxSize)
                        .clip(LockItShapeTokens.Medium)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = badgeFg)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LockItCardsPreview() {
    LockItTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(LockItSpacing.GutterLg),
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    LockItThemeChoiceCard(
                        mode = ThemeMode.LIGHT,
                        selected = true,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                    )
                    LockItThemeChoiceCard(
                        mode = ThemeMode.DARK,
                        selected = false,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                    )
                    LockItThemeChoiceCard(
                        mode = ThemeMode.AMOLED,
                        selected = false,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                    )
                }
                LockItLockTypeCard(
                    title = "PIN",
                    icon = Icons.Rounded.Pin,
                    selected = true,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    LockItLockTypeCard(
                        title = "Pattern",
                        icon = Icons.Rounded.Pattern,
                        selected = true,
                        onClick = {},
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                    LockItLockTypeCard(
                        title = "Password",
                        icon = Icons.Rounded.Password,
                        selected = false,
                        onClick = {},
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
