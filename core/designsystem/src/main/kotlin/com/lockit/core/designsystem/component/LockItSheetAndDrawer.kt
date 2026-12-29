package com.lockit.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockItBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = LockItShapeTokens.SheetTop,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant)
        },
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = LockItSpacing.GutterXl)
                .padding(bottom = LockItSpacing.GutterXl),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            content()
        }
    }
}

@Composable
fun LockItDrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationDrawerItem(
        label = {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        },
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(imageVector = icon, contentDescription = null)
        },
        modifier = modifier.defaultMinSize(minHeight = LockItSpacing.TouchTarget),
        shape = LockItShapeTokens.Pill,
        colors =
        NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun LockItDrawerItemPreview() {
    LockItTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(LockItSpacing.GutterLg),
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
            ) {
                LockItDrawerItem(label = "Home", icon = Icons.Rounded.Home, selected = true, onClick = {})
                LockItDrawerItem(label = "Apps", icon = Icons.Rounded.Apps, selected = false, onClick = {})
                LockItDrawerItem(label = "Custom Lock", icon = Icons.Rounded.Lock, selected = false, onClick = {})
                LockItDrawerItem(label = "Settings", icon = Icons.Rounded.Settings, selected = false, onClick = {})
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
private fun LockItBottomSheetSurfacePreview() {
    LockItTheme(dynamicColor = false) {
        Surface(
            shape = LockItShapeTokens.SheetTop,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(LockItSpacing.GutterXl),
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
                BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Pause protection",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                LockItPrimaryButton(
                    text = "15 minutes",
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
