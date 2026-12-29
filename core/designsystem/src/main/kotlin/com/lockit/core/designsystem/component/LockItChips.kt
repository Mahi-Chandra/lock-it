package com.lockit.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.Timeout

private val ChipCheckIconSize = 18.dp

@Composable
fun LockItFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        },
        modifier = modifier.defaultMinSize(minHeight = LockItSpacing.TouchTarget),
        shape = LockItShapeTokens.Pill,
        border = null,
        leadingIcon =
        if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(ChipCheckIconSize),
                )
            }
        } else {
            null
        },
        colors =
        FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LockItTimeoutChipGroup(
    selectedTimeout: Timeout?,
    onSelectTimeout: (Timeout?) -> Unit,
    modifier: Modifier = Modifier,
    includeDefaultOption: Boolean = false,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
    ) {
        if (includeDefaultOption) {
            LockItFilterChip(
                label = "Use default",
                selected = selectedTimeout == null,
                onClick = { onSelectTimeout(null) },
            )
        }
        LockItFilterChip(
            label = "Immediately",
            selected = selectedTimeout == Timeout.IMMEDIATELY,
            onClick = { onSelectTimeout(Timeout.IMMEDIATELY) },
        )
        LockItFilterChip(
            label = "2 minutes",
            selected = selectedTimeout == Timeout.TWO_MIN,
            onClick = { onSelectTimeout(Timeout.TWO_MIN) },
        )
        LockItFilterChip(
            label = "5 minutes",
            selected = selectedTimeout == Timeout.FIVE_MIN,
            onClick = { onSelectTimeout(Timeout.FIVE_MIN) },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LockItChipsPreview() {
    LockItTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(LockItSpacing.GutterLg),
                verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
                LockItTimeoutChipGroup(
                    selectedTimeout = Timeout.TWO_MIN,
                    onSelectTimeout = {},
                    includeDefaultOption = true,
                )
            }
        }
    }
}
