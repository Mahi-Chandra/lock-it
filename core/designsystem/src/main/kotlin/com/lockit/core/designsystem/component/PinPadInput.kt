package com.lockit.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.theme.LockItMotion
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme

private val PinDotSize = 16.dp
private val KeypadKeyHeight = 64.dp
private val KeypadMaxWidth = 312.dp
private const val KEYPAD_ROW_1_START = 1
private const val KEYPAD_ROW_2_START = 4
private const val KEYPAD_ROW_3_START = 7

@Composable
fun PinDotsIndicator(
    enteredLength: Int,
    modifier: Modifier = Modifier,
    totalLength: Int = 4,
    isError: Boolean = false,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalLength) { index ->
            val filled = index < enteredLength
            val targetColor =
                when {
                    isError -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                }
            val color by animateColorAsState(
                targetValue = targetColor,
                animationSpec = LockItMotion.stateChangeSpec(),
                label = "pinDot",
            )
            Surface(
                modifier = Modifier.size(PinDotSize),
                shape = LockItShapeTokens.Pill,
                color = color,
                tonalElevation = 0.dp,
            ) {}
        }
    }
}

@Composable
fun PinNumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    bottomLeftContent: @Composable () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier.widthIn(max = KeypadMaxWidth).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
    ) {
        listOf(
            listOf(KEYPAD_ROW_1_START, KEYPAD_ROW_1_START + 1, KEYPAD_ROW_1_START + 2),
            listOf(KEYPAD_ROW_2_START, KEYPAD_ROW_2_START + 1, KEYPAD_ROW_2_START + 2),
            listOf(KEYPAD_ROW_3_START, KEYPAD_ROW_3_START + 1, KEYPAD_ROW_3_START + 2),
        ).forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
                rowDigits.forEach { digit ->
                    KeypadDigitButton(
                        digit = digit.toString(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigit(digit.toString())
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f).height(KeypadKeyHeight),
                contentAlignment = Alignment.Center,
            ) {
                bottomLeftContent()
            }
            KeypadDigitButton(
                digit = "0",
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigit("0")
                },
                modifier = Modifier.weight(1f),
            )
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBackspace()
                },
                modifier = Modifier.weight(1f).height(KeypadKeyHeight),
                shape = LockItShapeTokens.Pill,
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Delete last digit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadDigitButton(digit: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(KeypadKeyHeight),
        shape = LockItShapeTokens.Pill,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PinPadInputPreview() {
    LockItTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(LockItSpacing.GutterLg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PinDotsIndicator(enteredLength = 2)
                Spacer(modifier = Modifier.height(LockItSpacing.GutterLg))
                PinNumericKeypad(onDigit = {}, onBackspace = {})
            }
        }
    }
}
