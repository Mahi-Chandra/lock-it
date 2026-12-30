package com.lockit.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.LockType

const val LOCK_IT_PIN_LENGTH = 4
private val BadgeIconSize = 16.dp

fun LockType.displayLabel(): String = when (this) {
    LockType.PIN -> "PIN"
    LockType.PATTERN -> "Pattern"
    LockType.PASSWORD -> "Password"
}

fun LockType.icon(): ImageVector = when (this) {
    LockType.PIN -> Icons.Rounded.Pin
    LockType.PATTERN -> Icons.Rounded.Pattern
    LockType.PASSWORD -> Icons.Rounded.Password
}

@Composable
fun CredentialInputPane(
    lockType: LockType,
    badgeLabel: String,
    headline: String,
    supportingText: String,
    isError: Boolean,
    pinInput: String,
    passwordInput: String,
    submitLabel: String,
    isSaving: Boolean,
    onPinDigit: (String) -> Unit,
    onPinBackspace: () -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSubmitPassword: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
        ) {
            Surface(
                shape = LockItShapeTokens.Pill,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                tonalElevation = 0.dp,
            ) {
                Row(
                    modifier =
                    Modifier.padding(
                        horizontal = LockItSpacing.GutterMd,
                        vertical = LockItSpacing.GutterXs,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs),
                ) {
                    Icon(
                        imageVector = lockType.icon(),
                        contentDescription = null,
                        modifier = Modifier.size(BadgeIconSize),
                    )
                    Text(text = badgeLabel, style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                text = headline,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodyMedium,
                color =
                if (isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
            )
        }

        when (lockType) {
            LockType.PIN -> {
                PinDotsIndicator(
                    enteredLength = pinInput.length,
                    totalLength = LOCK_IT_PIN_LENGTH,
                    isError = isError,
                )
                PinNumericKeypad(
                    onDigit = onPinDigit,
                    onBackspace = onPinBackspace,
                )
            }
            LockType.PATTERN -> {
                PatternLockGrid(
                    onPatternComplete = onPatternComplete,
                    isError = isError,
                )
                Text(
                    text = "Connect at least 4 dots",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LockType.PASSWORD -> {
                PasswordLockInput(
                    value = passwordInput,
                    onValueChange = onPasswordChanged,
                    onDone = onSubmitPassword,
                    placeholder = submitLabel,
                    isError = isError,
                )
                LockItPrimaryButton(
                    text = submitLabel,
                    onClick = onSubmitPassword,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CredentialInputPanePreview() {
    LockItTheme(dynamicColor = false) {
        Surface {
            CredentialInputPane(
                lockType = LockType.PIN,
                badgeLabel = "Set your 4-digit PIN",
                headline = "Create your PIN",
                supportingText = "Stored encrypted on this device only.",
                isError = false,
                pinInput = "12",
                passwordInput = "",
                submitLabel = "Continue",
                isSaving = false,
                onPinDigit = {},
                onPinBackspace = {},
                onPatternComplete = {},
                onPasswordChanged = {},
                onSubmitPassword = {},
                modifier = Modifier.padding(LockItSpacing.PageMargin),
            )
        }
    }
}
