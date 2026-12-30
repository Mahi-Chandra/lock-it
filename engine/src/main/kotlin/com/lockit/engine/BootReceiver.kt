package com.lockit.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lockit.core.data.datastore.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var protectionController: ProtectionController

    @Inject
    lateinit var sessionTracker: LockSessionTracker

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                sessionTracker.reset()
                val settings = settingsRepository.settings.first()
                val now = System.currentTimeMillis()
                if (settings.pausedUntil > 0L && now >= settings.pausedUntil) {
                    settingsRepository.setPausedUntil(0L)
                    settingsRepository.setProtectionStartedAt(now)
                }
                if (settings.onboardingDone && settings.protectionEnabled) {
                    protectionController.startService()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
