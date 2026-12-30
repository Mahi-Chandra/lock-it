package com.lockit.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.model.PAUSED_INDEFINITELY
import com.lockit.core.model.ProtectionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val FIVE_MIN_MS = 5 * 60 * 1_000L
private const val FIFTEEN_MIN_MS = 15 * 60 * 1_000L
private const val ONE_HOUR_MS = 60 * 60 * 1_000L

enum class PauseDuration(val label: String, val millis: Long) {
    FIVE_MIN("5 minutes", FIVE_MIN_MS),
    FIFTEEN_MIN("15 minutes", FIFTEEN_MIN_MS),
    ONE_HOUR("1 hour", ONE_HOUR_MS),
    INDEFINITE("Until I turn it on", PAUSED_INDEFINITELY),
}

data class HomeUiState(
    val protectionState: ProtectionState = ProtectionState.PROTECTED,
    val lockedAppsCount: Int = 0,
    val protectionStartedAt: Long = 0L,
    val pausedUntil: Long = 0L,
    val showPauseSheet: Boolean = false,
    val healthIssueMessage: String? = null,
)

@HiltViewModel
class HomeViewModel
@Inject
constructor(
    private val settingsRepository: SettingsRepository,
    appRuleRepository: AppRuleRepository,
) : ViewModel() {
    private val showPauseSheet = MutableStateFlow(false)
    private val nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val healthIssueMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HomeUiState> =
        combine(
            settingsRepository.settings,
            appRuleRepository.observeLockedCount(),
            showPauseSheet,
            nowMillis,
            healthIssueMessage,
        ) { settings, lockedCount, sheetVisible, now, healthIssue ->
            val isPaused =
                settings.pausedUntil == PAUSED_INDEFINITELY ||
                    (settings.pausedUntil > 0L && now < settings.pausedUntil)
            val state =
                when {
                    healthIssue != null || !settings.protectionEnabled -> ProtectionState.UNPROTECTED
                    isPaused -> ProtectionState.PAUSED
                    else -> ProtectionState.PROTECTED
                }
            HomeUiState(
                protectionState = state,
                lockedAppsCount = lockedCount,
                protectionStartedAt = settings.protectionStartedAt,
                pausedUntil = settings.pausedUntil,
                showPauseSheet = sheetVisible,
                healthIssueMessage = healthIssue,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = HomeUiState(),
        )

    fun setHealthIssue(message: String?) {
        healthIssueMessage.value = message
    }

    fun onTick(currentMillis: Long = System.currentTimeMillis()) {
        nowMillis.value = currentMillis
        val current = uiState.value
        if (current.pausedUntil > 0L &&
            current.pausedUntil != PAUSED_INDEFINITELY &&
            currentMillis >= current.pausedUntil
        ) {
            resumeProtection(currentMillis)
        }
    }

    fun openPauseSheet() {
        showPauseSheet.update { true }
    }

    fun dismissPauseSheet() {
        showPauseSheet.update { false }
    }

    fun pauseFor(duration: PauseDuration, currentMillis: Long = System.currentTimeMillis()) {
        showPauseSheet.update { false }
        val target =
            if (duration == PauseDuration.INDEFINITE) {
                PAUSED_INDEFINITELY
            } else {
                currentMillis + duration.millis
            }
        nowMillis.value = currentMillis
        viewModelScope.launch {
            settingsRepository.setProtectionEnabled(true)
            settingsRepository.setPausedUntil(target)
        }
    }

    fun resumeProtection(currentMillis: Long = System.currentTimeMillis()) {
        showPauseSheet.update { false }
        nowMillis.value = currentMillis
        viewModelScope.launch {
            settingsRepository.setProtectionEnabled(true)
            settingsRepository.setPausedUntil(0L)
            settingsRepository.setProtectionStartedAt(currentMillis)
        }
    }

    fun disableProtection() {
        showPauseSheet.update { false }
        viewModelScope.launch {
            settingsRepository.setProtectionEnabled(false)
            settingsRepository.setPausedUntil(0L)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
