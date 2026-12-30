package com.lockit.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.LockType
import com.lockit.core.model.ThemeMode
import com.lockit.core.model.Timeout
import com.lockit.core.security.BiometricHelper
import com.lockit.core.security.CredentialManager
import com.lockit.core.security.PatternSerializer
import com.lockit.core.security.VerifyResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PIN_LENGTH = 4
private const val MIN_PASSWORD_LENGTH = 4

enum class ChangeLockStage {
    NONE,
    VERIFY_CURRENT,
    CHOOSE_TYPE,
    SET_NEW,
}

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val biometricEnabled: Boolean = false,
    val biometricAvailable: Boolean = false,
    val defaultLockType: LockType = LockType.PIN,
    val defaultTimeout: Timeout = Timeout.TWO_MIN,
    val changeLockStage: ChangeLockStage = ChangeLockStage.NONE,
    val currentCredentialLockType: LockType = LockType.PIN,
    val newLockType: LockType = LockType.PIN,
    val pinInput: String = "",
    val passwordInput: String = "",
    val isConfirming: Boolean = false,
    val firstEntry: String = "",
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val isSaving: Boolean = false,
)

@Suppress("TooManyFunctions")
@HiltViewModel
class SettingsViewModel
@Inject
constructor(
    private val settingsRepository: SettingsRepository,
    private val credentialManager: CredentialManager,
    private val biometricHelper: BiometricHelper,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            SettingsUiState(biometricAvailable = biometricHelper.isAvailable()),
        )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                applySettings(settings)
            }
        }
    }

    private fun applySettings(settings: LockItSettings) {
        _uiState.update { current ->
            current.copy(
                themeMode = settings.themeMode,
                biometricEnabled = settings.biometricEnabled,
                defaultLockType = settings.defaultLockType,
                defaultTimeout = settings.defaultTimeout,
            )
        }
    }

    fun refreshBiometricAvailability() {
        _uiState.update { it.copy(biometricAvailable = biometricHelper.isAvailable()) }
    }

    fun selectTheme(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun toggleBiometric(enabled: Boolean) {
        val available = biometricHelper.isAvailable()
        _uiState.update { it.copy(biometricAvailable = available) }
        if (enabled && !available) {
            _uiState.update {
                it.copy(
                    biometricEnabled = false,
                    statusMessage = "Enroll a fingerprint or face in device settings first.",
                )
            }
            return
        }
        viewModelScope.launch {
            settingsRepository.setBiometricEnabled(enabled)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    fun selectDefaultTimeout(timeout: Timeout) {
        viewModelScope.launch {
            settingsRepository.setDefaultTimeout(timeout)
        }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun startChangeDefaultLock() {
        viewModelScope.launch {
            val storedType = credentialManager.getLockType(CredentialManager.DEFAULT_CREDENTIAL_ID)
            val nextStage = if (storedType != null) ChangeLockStage.VERIFY_CURRENT else ChangeLockStage.CHOOSE_TYPE
            _uiState.update {
                it.copy(
                    changeLockStage = nextStage,
                    currentCredentialLockType = storedType ?: it.defaultLockType,
                    newLockType = it.defaultLockType,
                    pinInput = "",
                    passwordInput = "",
                    isConfirming = false,
                    firstEntry = "",
                    errorMessage = null,
                    statusMessage = null,
                )
            }
        }
    }

    fun cancelChangeDefaultLock() {
        _uiState.update {
            it.copy(
                changeLockStage = ChangeLockStage.NONE,
                pinInput = "",
                passwordInput = "",
                isConfirming = false,
                firstEntry = "",
                errorMessage = null,
            )
        }
    }

    fun goBackInChangeFlow() {
        _uiState.update { current ->
            when (current.changeLockStage) {
                ChangeLockStage.SET_NEW ->
                    current.copy(
                        changeLockStage = ChangeLockStage.CHOOSE_TYPE,
                        pinInput = "",
                        passwordInput = "",
                        isConfirming = false,
                        firstEntry = "",
                        errorMessage = null,
                    )
                else ->
                    current.copy(
                        changeLockStage = ChangeLockStage.NONE,
                        pinInput = "",
                        passwordInput = "",
                        isConfirming = false,
                        firstEntry = "",
                        errorMessage = null,
                    )
            }
        }
    }

    fun selectNewLockType(lockType: LockType) {
        _uiState.update { it.copy(newLockType = lockType, errorMessage = null) }
    }

    fun confirmNewLockTypeChoice() {
        _uiState.update {
            it.copy(
                changeLockStage = ChangeLockStage.SET_NEW,
                pinInput = "",
                passwordInput = "",
                isConfirming = false,
                firstEntry = "",
                errorMessage = null,
            )
        }
    }

    fun onPinDigit(digit: String) {
        val current = _uiState.value
        if (current.isSaving || current.pinInput.length >= PIN_LENGTH) return
        val updated = current.pinInput + digit
        _uiState.update { it.copy(pinInput = updated, errorMessage = null) }
        if (updated.length == PIN_LENGTH) {
            handleSecretInput(updated)
        }
    }

    fun onPinBackspace() {
        _uiState.update { current ->
            if (current.isSaving || current.pinInput.isEmpty()) {
                current
            } else {
                current.copy(pinInput = current.pinInput.dropLast(1), errorMessage = null)
            }
        }
    }

    fun onPatternComplete(nodes: List<Int>) {
        if (_uiState.value.isSaving) return
        val serialized =
            try {
                PatternSerializer.serialize(nodes)
            } catch (_: IllegalArgumentException) {
                _uiState.update { it.copy(errorMessage = "Connect at least 4 dots") }
                return
            }
        handleSecretInput(serialized)
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(passwordInput = value, errorMessage = null) }
    }

    fun submitPassword() {
        val current = _uiState.value
        when {
            current.isSaving -> Unit
            current.changeLockStage == ChangeLockStage.SET_NEW &&
                current.passwordInput.length < MIN_PASSWORD_LENGTH ->
                _uiState.update { it.copy(errorMessage = "Use at least $MIN_PASSWORD_LENGTH characters") }
            current.passwordInput.isEmpty() ->
                _uiState.update { it.copy(errorMessage = "Enter your current password") }
            else -> handleSecretInput(current.passwordInput)
        }
    }

    private fun handleSecretInput(secret: String) {
        when (_uiState.value.changeLockStage) {
            ChangeLockStage.VERIFY_CURRENT -> verifyCurrentCredential(secret)
            ChangeLockStage.SET_NEW -> handleNewCredentialStep(secret)
            else -> Unit
        }
    }

    private fun verifyCurrentCredential(secret: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val result = credentialManager.verifyCredential(CredentialManager.DEFAULT_CREDENTIAL_ID, secret)
            when (result) {
                VerifyResult.VALID, VerifyResult.NOT_SET, VerifyResult.NEEDS_RESET ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            changeLockStage = ChangeLockStage.CHOOSE_TYPE,
                            pinInput = "",
                            passwordInput = "",
                            errorMessage = null,
                        )
                    }
                VerifyResult.INVALID ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            pinInput = "",
                            passwordInput = "",
                            errorMessage = "Incorrect lock. Try again.",
                        )
                    }
            }
        }
    }

    private fun handleNewCredentialStep(secret: String) {
        val current = _uiState.value
        if (!current.isConfirming) {
            _uiState.update {
                it.copy(
                    firstEntry = secret,
                    isConfirming = true,
                    pinInput = "",
                    passwordInput = "",
                    errorMessage = null,
                )
            }
            return
        }
        if (secret != current.firstEntry) {
            _uiState.update {
                it.copy(
                    pinInput = "",
                    passwordInput = "",
                    errorMessage = "Entries do not match. Try again.",
                )
            }
            return
        }
        saveNewDefaultCredential(current.newLockType, secret)
    }

    private fun saveNewDefaultCredential(lockType: LockType, secret: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            credentialManager.setCredential(CredentialManager.DEFAULT_CREDENTIAL_ID, lockType, secret)
            settingsRepository.setDefaultLockType(lockType)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    changeLockStage = ChangeLockStage.NONE,
                    defaultLockType = lockType,
                    pinInput = "",
                    passwordInput = "",
                    isConfirming = false,
                    firstEntry = "",
                    errorMessage = null,
                    statusMessage = "Default lock updated",
                )
            }
        }
    }
}
