package com.lockit.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme

private val ButtonIconSize = 20.dp

@Composable
fun LockItPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = LockItSpacing.TouchTarget),
        enabled = enabled,
        shape = LockItShapeTokens.Pill,
        contentPadding =
        PaddingValues(
            horizontal = LockItSpacing.GutterXl,
            vertical = LockItSpacing.GutterMd,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors =
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(ButtonIconSize),
            )
            Spacer(modifier = Modifier.width(LockItSpacing.GutterSm))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(LockItSpacing.GutterSm))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                modifier = Modifier.size(ButtonIconSize),
            )
        }
    }
}

@Composable
fun LockItTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = LockItSpacing.TouchTarget),
        enabled = enabled,
        shape = LockItShapeTokens.Pill,
        contentPadding =
        PaddingValues(
            horizontal = LockItSpacing.GutterXl,
            vertical = LockItSpacing.GutterMd,
        ),
        elevation = ButtonDefaults.filledTonalButtonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors =
        ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(ButtonIconSize),
            )
            Spacer(modifier = Modifier.width(LockItSpacing.GutterSm))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun LockItIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier.size(LockItSpacing.TouchTarget),
        enabled = enabled,
        shape = LockItShapeTokens.Pill,
        colors =
        IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

@Preview(showBackground = true)
@Composable
private fun LockItButtonsPreview() {
    LockItTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(LockItSpacing.GutterLg),
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
                LockItPrimaryButton(
                    text = "Get started",
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = {},
                )
                LockItPrimaryButton(
                    text = "Resume protection",
                    leadingIcon = Icons.Rounded.PlayArrow,
                    onClick = {},
                )
                LockItTonalButton(text = "Reset to default", onClick = {})
                Row(horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm)) {
                    LockItIconButton(
                        icon = Icons.Rounded.Menu,
                        contentDescription = "Open menu",
                        onClick = {},
                    )
                }
            }
        }
    }
}
