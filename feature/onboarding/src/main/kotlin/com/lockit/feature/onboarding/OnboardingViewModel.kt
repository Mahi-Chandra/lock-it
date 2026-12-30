package com.lockit.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.model.LockType
import com.lockit.core.security.BiometricHelper
import com.lockit.core.security.CredentialManager
import com.lockit.core.security.PatternSerializer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

const val ONBOARDING_STEP_WELCOME = 0
const val ONBOARDING_STEP_CHOOSE_LOCK = 1
const val ONBOARDING_STEP_SET_LOCK = 2
const val ONBOARDING_STEP_BIOMETRIC = 3
const val ONBOARDING_STEP_PERMISSIONS = 4

const val PIN_LENGTH = 4
const val MIN_PASSWORD_LENGTH = 4

data class OnboardingUiState(
    val isReady: Boolean = false,
    val step: Int = ONBOARDING_STEP_WELCOME,
    val selectedLockType: LockType = LockType.PIN,
    val isConfirming: Boolean = false,
    val firstSecret: String = "",
    val pinInput: String = "",
    val passwordInput: String = "",
    val errorMessage: String? = null,
    val biometricAvailable: Boolean = false,
    val biometricEnabled: Boolean = false,
    val permissions: OnboardingPermissions = OnboardingPermissions(),
    val isSaving: Boolean = false,
)

@Suppress("TooManyFunctions")
@HiltViewModel
class OnboardingViewModel
@Inject
constructor(
    private val settingsRepository: SettingsRepository,
    private val credentialManager: CredentialManager,
    private val biometricHelper: BiometricHelper,
    private val permissionChecker: PermissionStatusChecker,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = settingsRepository.settings.first()
            val bioAvailable = biometricHelper.isAvailable()
            val restoredStep =
                saved.onboardingStep.coerceIn(ONBOARDING_STEP_WELCOME, ONBOARDING_STEP_PERMISSIONS).let { s ->
                    if (s == ONBOARDING_STEP_BIOMETRIC && !bioAvailable) {
                        ONBOARDING_STEP_PERMISSIONS
                    } else {
                        s
                    }
                }
            _uiState.update {
                it.copy(
                    isReady = true,
                    step = restoredStep,
                    selectedLockType = saved.pendingLockType,
                    biometricAvailable = bioAvailable,
                    permissions = permissionChecker.check(),
                )
            }
        }
    }

    fun refreshPermissions() {
        val bioAvailable = biometricHelper.isAvailable()
        _uiState.update {
            it.copy(
                biometricAvailable = bioAvailable,
                permissions = permissionChecker.check(),
            )
        }
    }

    fun startOnboarding() {
        goToStep(ONBOARDING_STEP_CHOOSE_LOCK)
    }

    fun selectLockType(lockType: LockType) {
        _uiState.update {
            it.copy(
                selectedLockType = lockType,
                isConfirming = false,
                firstSecret = "",
                pinInput = "",
                passwordInput = "",
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            settingsRepository.setPendingLockType(lockType)
        }
    }

    fun confirmLockTypeChoice() {
        viewModelScope.launch {
            settingsRepository.setPendingLockType(_uiState.value.selectedLockType)
            goToStepInternal(ONBOARDING_STEP_SET_LOCK)
        }
    }

    fun onPinDigit(digit: String) {
        val state = _uiState.value
        if (state.isSaving || state.pinInput.length >= PIN_LENGTH) return
        val updated = state.pinInput + digit
        _uiState.update { it.copy(pinInput = updated, errorMessage = null) }
        if (updated.length == PIN_LENGTH) {
            submitSecret(updated)
        }
    }

    fun onPinBackspace() {
        _uiState.update { state ->
            if (state.pinInput.isEmpty()) {
                state
            } else {
                state.copy(pinInput = state.pinInput.dropLast(1), errorMessage = null)
            }
        }
    }

    fun onPatternComplete(nodes: List<Int>) {
        if (_uiState.value.isSaving) return
        if (!PatternSerializer.isValid(nodes)) {
            _uiState.update { it.copy(errorMessage = "Connect at least 4 dots") }
            return
        }
        submitSecret(PatternSerializer.serialize(nodes))
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(passwordInput = value, errorMessage = null) }
    }

    fun submitPassword() {
        val password = _uiState.value.passwordInput
        if (password.length < MIN_PASSWORD_LENGTH) {
            _uiState.update { it.copy(errorMessage = "Use at least 4 characters") }
            return
        }
        submitSecret(password)
    }

    fun onEnableBiometric() {
        _uiState.update { it.copy(biometricEnabled = true) }
        viewModelScope.launch {
            settingsRepository.setBiometricEnabled(true)
            goToStepInternal(ONBOARDING_STEP_PERMISSIONS)
        }
    }

    fun onSkipBiometric() {
        _uiState.update { it.copy(biometricEnabled = false) }
        viewModelScope.launch {
            settingsRepository.setBiometricEnabled(false)
            goToStepInternal(ONBOARDING_STEP_PERMISSIONS)
        }
    }

    fun goBack(): Boolean {
        val state = _uiState.value
        return when {
            state.step == ONBOARDING_STEP_SET_LOCK && state.isConfirming -> {
                _uiState.update {
                    it.copy(
                        isConfirming = false,
                        firstSecret = "",
                        pinInput = "",
                        passwordInput = "",
                        errorMessage = null,
                    )
                }
                true
            }
            state.step == ONBOARDING_STEP_PERMISSIONS -> {
                val target =
                    if (state.biometricAvailable) ONBOARDING_STEP_BIOMETRIC else ONBOARDING_STEP_SET_LOCK
                goToStep(target)
                true
            }
            state.step > ONBOARDING_STEP_WELCOME -> {
                goToStep(state.step - 1)
                true
            }
            else -> false
        }
    }

    fun finishOnboarding() {
        val state = _uiState.value
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            settingsRepository.setDefaultLockType(state.selectedLockType)
            settingsRepository.setBiometricEnabled(state.biometricEnabled && state.biometricAvailable)
            settingsRepository.setProtectionEnabled(true)
            settingsRepository.setProtectionStartedAt(System.currentTimeMillis())
            settingsRepository.setOnboardingStep(ONBOARDING_STEP_WELCOME)
            settingsRepository.setOnboardingDone(true)
            _uiState.update { it.copy(isSaving = false) }
        }
    }

    private fun submitSecret(secret: String) {
        val state = _uiState.value
        if (!state.isConfirming) {
            _uiState.update {
                it.copy(
                    isConfirming = true,
                    firstSecret = secret,
                    pinInput = "",
                    passwordInput = "",
                    errorMessage = null,
                )
            }
            return
        }

        if (secret != state.firstSecret) {
            val mismatch =
                when (state.selectedLockType) {
                    LockType.PIN -> "PINs don't match, try again"
                    LockType.PATTERN -> "Patterns don't match, try again"
                    LockType.PASSWORD -> "Passwords don't match, try again"
                }
            _uiState.update {
                it.copy(
                    pinInput = "",
                    passwordInput = "",
                    errorMessage = mismatch,
                )
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            credentialManager.setCredential(
                id = CredentialManager.DEFAULT_CREDENTIAL_ID,
                lockType = state.selectedLockType,
                secret = secret,
            )
            settingsRepository.setDefaultLockType(state.selectedLockType)
            val nextStep =
                if (biometricHelper.isAvailable()) {
                    ONBOARDING_STEP_BIOMETRIC
                } else {
                    ONBOARDING_STEP_PERMISSIONS
                }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    isConfirming = false,
                    firstSecret = "",
                    pinInput = "",
                    passwordInput = "",
                    biometricAvailable = biometricHelper.isAvailable(),
                    permissions = permissionChecker.check(),
                )
            }
            goToStepInternal(nextStep)
        }
    }

    private fun goToStep(step: Int) {
        viewModelScope.launch { goToStepInternal(step) }
    }

    private suspend fun goToStepInternal(step: Int) {
        settingsRepository.setOnboardingStep(step)
        _uiState.update {
            it.copy(
                step = step,
                isConfirming = false,
                firstSecret = "",
                pinInput = "",
                passwordInput = "",
                errorMessage = null,
            )
        }
    }
}
