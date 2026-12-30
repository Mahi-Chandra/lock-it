package com.lockit.feature.lockscreen

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lockit.core.data.apps.AppIconCache
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.data.repository.resolveEffectiveLockType
import com.lockit.core.model.LockType
import com.lockit.core.model.ThemeMode
import com.lockit.core.security.BiometricHelper
import com.lockit.core.security.CredentialManager
import com.lockit.core.security.PatternSerializer
import com.lockit.core.security.VerifyResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PIN_LENGTH = 4

data class LockScreenUiState(
    val packageName: String = "",
    val appLabel: String = "",
    val appIcon: Bitmap? = null,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val effectiveLockType: LockType = LockType.PIN,
    val credentialId: String = CredentialManager.DEFAULT_CREDENTIAL_ID,
    val biometricEnabled: Boolean = false,
    val pinInput: String = "",
    val passwordInput: String = "",
    val errorMessage: String? = null,
    val wrongAttemptCount: Int = 0,
    val isVerifying: Boolean = false,
    val isReady: Boolean = false,
    val isUnlocked: Boolean = false,
    val shouldAutoPromptBiometric: Boolean = false,
)

@HiltViewModel
class LockScreenViewModel
@Inject
constructor(
    private val settingsRepository: SettingsRepository,
    private val appRuleRepository: AppRuleRepository,
    private val credentialManager: CredentialManager,
    private val biometricHelper: BiometricHelper,
    private val appIconCache: AppIconCache,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LockScreenUiState())
    val uiState: StateFlow<LockScreenUiState> = _uiState.asStateFlow()

    fun loadTarget(packageName: String, appLabel: String) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val rule = appRuleRepository.getRule(packageName)
            val resolvedType = resolveEffectiveLockType(rule, settings.defaultLockType)

            val candidateCredentialId =
                if (rule?.customLockType != null) {
                    rule.customCredentialId ?: CredentialManager.appCredentialId(packageName)
                } else {
                    CredentialManager.DEFAULT_CREDENTIAL_ID
                }

            val useDefaultFallback =
                candidateCredentialId != CredentialManager.DEFAULT_CREDENTIAL_ID &&
                    !credentialManager.hasUsableCredential(candidateCredentialId)

            val finalCredentialId =
                if (useDefaultFallback) CredentialManager.DEFAULT_CREDENTIAL_ID else candidateCredentialId
            val finalLockType =
                if (useDefaultFallback) settings.defaultLockType else resolvedType
            val bioAllowed = settings.biometricEnabled && biometricHelper.isAvailable()

            _uiState.value =
                LockScreenUiState(
                    packageName = packageName,
                    appLabel = appLabel,
                    appIcon = appIconCache.getCached(packageName),
                    themeMode = settings.themeMode,
                    effectiveLockType = finalLockType,
                    credentialId = finalCredentialId,
                    biometricEnabled = bioAllowed,
                    isReady = true,
                    shouldAutoPromptBiometric = bioAllowed,
                )

            if (_uiState.value.appIcon == null) {
                val loadedIcon = appIconCache.getOrLoad(packageName)
                if (loadedIcon != null) {
                    _uiState.update { it.copy(appIcon = loadedIcon) }
                }
            }
        }
    }

    fun consumeAutoBiometricPrompt() {
        _uiState.update { it.copy(shouldAutoPromptBiometric = false) }
    }

    fun onBiometricSuccess() {
        _uiState.update { it.copy(isUnlocked = true, errorMessage = null) }
    }

    fun onPinDigit(digit: String) {
        val current = _uiState.value
        if (current.isVerifying || current.isUnlocked || current.pinInput.length >= PIN_LENGTH) return
        val updated = current.pinInput + digit
        _uiState.update { it.copy(pinInput = updated, errorMessage = null) }
        if (updated.length == PIN_LENGTH) {
            verifySecret(updated)
        }
    }

    fun onPinBackspace() {
        _uiState.update { current ->
            if (current.isVerifying || current.pinInput.isEmpty()) {
                current
            } else {
                current.copy(pinInput = current.pinInput.dropLast(1), errorMessage = null)
            }
        }
    }

    fun onPatternComplete(nodes: List<Int>) {
        val current = _uiState.value
        if (current.isVerifying || current.isUnlocked) return
        val serialized = runCatching { PatternSerializer.serialize(nodes) }.getOrNull()
        if (serialized == null) {
            recordWrongAttempt("Wrong pattern")
        } else {
            verifySecret(serialized)
        }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(passwordInput = value, errorMessage = null) }
    }

    fun submitPassword() {
        val current = _uiState.value
        if (current.isVerifying || current.isUnlocked) return
        if (current.passwordInput.isEmpty()) {
            recordWrongAttempt("Wrong password")
        } else {
            verifySecret(current.passwordInput)
        }
    }

    private fun verifySecret(secret: String) {
        val current = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifying = true, errorMessage = null) }
            val result = credentialManager.verifyCredential(current.credentialId, secret)
            when (result) {
                VerifyResult.VALID ->
                    _uiState.update { it.copy(isVerifying = false, isUnlocked = true, errorMessage = null) }
                VerifyResult.INVALID ->
                    recordWrongAttempt(wrongMessageFor(current.effectiveLockType))
                VerifyResult.NOT_SET, VerifyResult.NEEDS_RESET ->
                    _uiState.update {
                        it.copy(
                            isVerifying = false,
                            pinInput = "",
                            passwordInput = "",
                            errorMessage = "Lock needs reset in Lock It settings",
                        )
                    }
            }
        }
    }

    private fun recordWrongAttempt(message: String) {
        _uiState.update {
            it.copy(
                isVerifying = false,
                pinInput = "",
                passwordInput = "",
                errorMessage = message,
                wrongAttemptCount = it.wrongAttemptCount + 1,
            )
        }
    }
}

private fun wrongMessageFor(lockType: LockType): String = when (lockType) {
    LockType.PIN -> "Wrong PIN, try again"
    LockType.PATTERN -> "Wrong pattern"
    LockType.PASSWORD -> "Wrong password"
}
