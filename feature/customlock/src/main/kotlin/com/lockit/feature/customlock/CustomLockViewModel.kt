package com.lockit.feature.customlock

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lockit.core.data.apps.AppIconCache
import com.lockit.core.data.apps.InstalledAppsSource
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.model.AppRule
import com.lockit.core.model.InstalledApp
import com.lockit.core.model.LockType
import com.lockit.core.model.Timeout
import com.lockit.core.security.CredentialManager
import com.lockit.core.security.PatternSerializer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PIN_LENGTH = 4
private const val MIN_PASSWORD_LENGTH = 4
private const val STOP_TIMEOUT_MS = 5_000L

data class CustomLockListItem(val packageName: String, val label: String, val subtitle: String, val isCustom: Boolean)

data class CustomLockListUiState(
    val items: List<CustomLockListItem> = emptyList(),
    val query: String = "",
    val isLoaded: Boolean = false,
)

data class CustomLockDetailUiState(
    val packageName: String,
    val label: String,
    val selectedLockType: LockType? = null,
    val selectedTimeout: Timeout? = null,
    val existingCustomLockType: LockType? = null,
    val hasExistingCustomCredential: Boolean = false,
    val isCredentialFlow: Boolean = false,
    val pinInput: String = "",
    val passwordInput: String = "",
    val isConfirming: Boolean = false,
    val firstEntry: String = "",
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
)

fun formatTimeoutLabel(timeout: Timeout): String = when (timeout) {
    Timeout.IMMEDIATELY -> "Immediately"
    Timeout.TWO_MIN -> "2 minutes"
    Timeout.FIVE_MIN -> "5 minutes"
}

private fun lockTypeShortLabel(lockType: LockType): String = when (lockType) {
    LockType.PIN -> "PIN"
    LockType.PATTERN -> "Pattern"
    LockType.PASSWORD -> "Password"
}

fun formatCustomRuleSubtitle(rule: AppRule?): String {
    val customType = rule?.customLockType
    val customTimeout = rule?.customTimeout
    return when {
        customType == null && customTimeout == null -> "Default"
        customType != null && customTimeout != null ->
            "${lockTypeShortLabel(customType)} · ${formatTimeoutLabel(customTimeout)}"
        customType != null -> "${lockTypeShortLabel(customType)} · Default timeout"
        else -> "Default lock · ${formatTimeoutLabel(customTimeout!!)}"
    }
}

fun buildCustomLockItems(
    installedApps: List<InstalledApp>,
    rules: List<AppRule>,
    query: String,
): List<CustomLockListItem> {
    val rulesByPackage = rules.associateBy { it.packageName }
    val trimmed = query.trim()
    return installedApps
        .asSequence()
        .filter { trimmed.isEmpty() || it.label.contains(trimmed, ignoreCase = true) }
        .map { app ->
            val rule = rulesByPackage[app.packageName]
            val isCustom = rule?.customLockType != null || rule?.customTimeout != null
            CustomLockListItem(
                packageName = app.packageName,
                label = app.label,
                subtitle = formatCustomRuleSubtitle(rule),
                isCustom = isCustom,
            )
        }.toList()
}

@Suppress("TooManyFunctions")
@HiltViewModel
class CustomLockViewModel
@Inject
constructor(
    installedAppsSource: InstalledAppsSource,
    private val appRuleRepository: AppRuleRepository,
    private val credentialManager: CredentialManager,
    private val appIconCache: AppIconCache,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val _detailState = MutableStateFlow<CustomLockDetailUiState?>(null)
    val detailState: StateFlow<CustomLockDetailUiState?> = _detailState.asStateFlow()

    val listState: StateFlow<CustomLockListUiState> =
        combine(
            installedAppsSource.observeInstalledApps(),
            appRuleRepository.observeAllRules(),
            query,
        ) { apps, rules, currentQuery ->
            CustomLockListUiState(
                items = buildCustomLockItems(apps, rules, currentQuery),
                query = currentQuery,
                isLoaded = true,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CustomLockListUiState(),
        )

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
    }

    fun clearSearch() {
        query.value = ""
    }

    fun getCachedIcon(packageName: String): Bitmap? = appIconCache.getCached(packageName)

    suspend fun loadIcon(packageName: String): Bitmap? = appIconCache.getOrLoad(packageName)

    fun openDetail(packageName: String, label: String) {
        viewModelScope.launch {
            val rule = appRuleRepository.getRule(packageName)
            val credentialId = CredentialManager.appCredentialId(packageName)
            val hasUsable =
                rule?.customLockType != null &&
                    credentialManager.hasUsableCredential(credentialId)
            _detailState.value =
                CustomLockDetailUiState(
                    packageName = packageName,
                    label = label,
                    selectedLockType = rule?.customLockType,
                    selectedTimeout = rule?.customTimeout,
                    existingCustomLockType = rule?.customLockType,
                    hasExistingCustomCredential = hasUsable,
                )
        }
    }

    fun closeDetail() {
        _detailState.value = null
    }

    fun exitCredentialFlow() {
        _detailState.update { current ->
            current?.copy(
                isCredentialFlow = false,
                pinInput = "",
                passwordInput = "",
                isConfirming = false,
                firstEntry = "",
                errorMessage = null,
            )
        }
    }

    fun selectLockType(lockType: LockType?) {
        _detailState.update { it?.copy(selectedLockType = lockType, errorMessage = null) }
    }

    fun selectTimeout(timeout: Timeout?) {
        _detailState.update { it?.copy(selectedTimeout = timeout, errorMessage = null) }
    }

    fun onSaveClicked() {
        val current = _detailState.value ?: return
        val selectedType = current.selectedLockType
        if (selectedType == null) {
            saveRuleWithoutCustomCredential(current)
            return
        }
        val reuseExisting =
            selectedType == current.existingCustomLockType &&
                current.hasExistingCustomCredential
        if (reuseExisting) {
            saveRuleWithExistingCredential(current, selectedType)
        } else {
            _detailState.update {
                it?.copy(
                    isCredentialFlow = true,
                    pinInput = "",
                    passwordInput = "",
                    isConfirming = false,
                    firstEntry = "",
                    errorMessage = null,
                )
            }
        }
    }

    fun onResetToDefault() {
        val current = _detailState.value ?: return
        viewModelScope.launch {
            _detailState.update { it?.copy(isSaving = true) }
            credentialManager.deleteCredential(CredentialManager.appCredentialId(current.packageName))
            appRuleRepository.resetToDefault(current.packageName)
            _detailState.value = null
        }
    }

    fun onPinDigit(digit: String) {
        val current = _detailState.value ?: return
        if (current.isSaving || current.pinInput.length >= PIN_LENGTH) return
        val updated = current.pinInput + digit
        _detailState.update { it?.copy(pinInput = updated, errorMessage = null) }
        if (updated.length == PIN_LENGTH) {
            handleSecretSubmitted(updated)
        }
    }

    fun onPinBackspace() {
        _detailState.update { current ->
            if (current == null || current.isSaving || current.pinInput.isEmpty()) {
                current
            } else {
                current.copy(pinInput = current.pinInput.dropLast(1), errorMessage = null)
            }
        }
    }

    fun onPatternComplete(nodes: List<Int>) {
        val current = _detailState.value ?: return
        if (current.isSaving) return
        val serialized = runCatching { PatternSerializer.serialize(nodes) }.getOrNull()
        if (serialized == null) {
            _detailState.update { it?.copy(errorMessage = "Connect at least 4 dots") }
        } else {
            handleSecretSubmitted(serialized)
        }
    }

    fun onPasswordChanged(value: String) {
        _detailState.update { it?.copy(passwordInput = value, errorMessage = null) }
    }

    fun submitPassword() {
        val current = _detailState.value ?: return
        when {
            current.isSaving -> Unit
            current.passwordInput.length < MIN_PASSWORD_LENGTH ->
                _detailState.update { it?.copy(errorMessage = "Use at least $MIN_PASSWORD_LENGTH characters") }
            else -> handleSecretSubmitted(current.passwordInput)
        }
    }

    private fun handleSecretSubmitted(secret: String) {
        val current = _detailState.value ?: return
        val lockType = current.selectedLockType ?: return
        when {
            !current.isConfirming ->
                _detailState.update {
                    it?.copy(
                        firstEntry = secret,
                        isConfirming = true,
                        pinInput = "",
                        passwordInput = "",
                        errorMessage = null,
                    )
                }
            secret != current.firstEntry ->
                _detailState.update {
                    it?.copy(
                        pinInput = "",
                        passwordInput = "",
                        errorMessage = "Entries do not match. Try again.",
                    )
                }
            else -> persistCustomCredential(current, lockType, secret)
        }
    }

    private fun persistCustomCredential(state: CustomLockDetailUiState, lockType: LockType, secret: String) {
        viewModelScope.launch {
            _detailState.update { it?.copy(isSaving = true, errorMessage = null) }
            val credentialId = CredentialManager.appCredentialId(state.packageName)
            credentialManager.setCredential(credentialId, lockType, secret)
            appRuleRepository.updateCustomRule(
                packageName = state.packageName,
                customLockType = lockType,
                customTimeout = state.selectedTimeout,
                customCredentialId = credentialId,
            )
            _detailState.value = null
        }
    }

    private fun saveRuleWithoutCustomCredential(state: CustomLockDetailUiState) {
        viewModelScope.launch {
            _detailState.update { it?.copy(isSaving = true) }
            credentialManager.deleteCredential(CredentialManager.appCredentialId(state.packageName))
            appRuleRepository.updateCustomRule(
                packageName = state.packageName,
                customLockType = null,
                customTimeout = state.selectedTimeout,
                customCredentialId = null,
            )
            _detailState.value = null
        }
    }

    private fun saveRuleWithExistingCredential(state: CustomLockDetailUiState, lockType: LockType) {
        viewModelScope.launch {
            _detailState.update { it?.copy(isSaving = true) }
            appRuleRepository.updateCustomRule(
                packageName = state.packageName,
                customLockType = lockType,
                customTimeout = state.selectedTimeout,
                customCredentialId = CredentialManager.appCredentialId(state.packageName),
            )
            _detailState.value = null
        }
    }
}
