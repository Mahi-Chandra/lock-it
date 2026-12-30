package com.lockit.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.data.repository.AppRuleRepository
import com.lockit.core.model.AppRule
import com.lockit.core.model.LockItSettings
import com.lockit.core.model.PAUSED_INDEFINITELY
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val NOTIFICATION_CHANNEL_ID = "lockit_protection"
private const val NOTIFICATION_ID = 101
private const val POLL_INTERVAL_MS = 300L
private const val COUNTDOWN_TICK_MS = 1_000L

@Suppress("TooManyFunctions")
@AndroidEntryPoint
class ProtectionService : Service() {
    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var appRuleRepository: AppRuleRepository

    @Inject
    lateinit var foregroundAppMonitor: ForegroundAppMonitor

    @Inject
    lateinit var sessionTracker: LockSessionTracker

    @Inject
    lateinit var lockLauncher: LockLauncher

    @Inject
    lateinit var pauseAlarmScheduler: PauseAlarmScheduler

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pollJob: Job? = null
    private var countdownJob: Job? = null

    @Volatile
    private var currentSettings: LockItSettings = LockItSettings()

    @Volatile
    private var currentRules: Map<String, AppRule> = emptyMap()

    @Volatile
    private var isScreenInteractive: Boolean = true

    private val screenReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        isScreenInteractive = false
                        sessionTracker.onScreenOff()
                        stopPolling()
                        stopCountdownTicker()
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        isScreenInteractive = true
                        foregroundAppMonitor.resetCursor()
                        evaluateExpiredPause()
                        updateNotification()
                        startPolling()
                        syncCountdownTicker()
                    }
                }
            }
        }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        isScreenInteractive = powerManager?.isInteractive ?: true
        registerScreenReceiver()
        observeState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!foregroundAppMonitor.hasUsageAccess()) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(currentSettings, currentRules.values.count { it.locked })
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        evaluateExpiredPause()
        if (isScreenInteractive) {
            startPolling()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        stopPolling()
        stopCountdownTicker()
        unregisterScreenReceiver()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun observeState() {
        serviceScope.launch {
            settingsRepository.settings.collect { settings ->
                val wasPaused = isCurrentlyPaused(currentSettings, System.currentTimeMillis())
                currentSettings = settings
                pauseAlarmScheduler.scheduleResume(settings.pausedUntil)
                syncCountdownTicker()
                updateNotification()

                if (!settings.protectionEnabled) {
                    stopSelf()
                    return@collect
                }

                val nowPaused = isCurrentlyPaused(settings, System.currentTimeMillis())
                if (wasPaused && !nowPaused && isScreenInteractive) {
                    val decision = sessionTracker.onProtectionResumed(
                        System.currentTimeMillis(),
                        settings,
                        currentRules,
                    )
                    if (decision is LockDecision.Lock) {
                        lockLauncher.launchLockScreen(decision.packageName)
                    }
                }
            }
        }

        serviceScope.launch {
            appRuleRepository.observeAllRules().collect { rules ->
                currentRules = rules.associateBy { it.packageName }
                updateNotification()
            }
        }
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob =
            serviceScope.launch {
                while (isActive && isScreenInteractive) {
                    pollOnce()
                    delay(POLL_INTERVAL_MS)
                }
            }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun syncCountdownTicker() {
        val now = System.currentTimeMillis()
        val hasTimedPause =
            currentSettings.pausedUntil > 0L &&
                currentSettings.pausedUntil != PAUSED_INDEFINITELY &&
                currentSettings.pausedUntil > now
        if (!hasTimedPause || !isScreenInteractive) {
            stopCountdownTicker()
            return
        }
        if (countdownJob?.isActive == true) return
        countdownJob =
            serviceScope.launch {
                while (isActive && isScreenInteractive) {
                    val tickNow = System.currentTimeMillis()
                    if (isExpiredTimedPause(currentSettings, tickNow)) {
                        evaluateExpiredPause(tickNow)
                        break
                    }
                    updateNotification()
                    delay(COUNTDOWN_TICK_MS)
                }
            }
    }

    private fun stopCountdownTicker() {
        countdownJob?.cancel()
        countdownJob = null
    }

    private fun hasRequiredPermissions(): Boolean =
        foregroundAppMonitor.hasUsageAccess() && Settings.canDrawOverlays(this)

    private fun pollOnce() {
        if (!hasRequiredPermissions()) {
            updateNotification()
            return
        }
        val now = System.currentTimeMillis()
        val settings = currentSettings
        if (isExpiredTimedPause(settings, now)) {
            evaluateExpiredPause(now)
        } else {
            val pkg = foregroundAppMonitor.queryLatestForegroundPackage(now) ?: return
            val decision = sessionTracker.onForegroundChanged(pkg, now, settings, currentRules)
            if (decision is LockDecision.Lock) {
                lockLauncher.launchLockScreen(decision.packageName)
            }
        }
    }

    private fun isExpiredTimedPause(settings: LockItSettings, now: Long): Boolean = settings.pausedUntil > 0L &&
        settings.pausedUntil != PAUSED_INDEFINITELY &&
        now >= settings.pausedUntil

    private fun evaluateExpiredPause(now: Long = System.currentTimeMillis()) {
        val settings = currentSettings
        if (settings.pausedUntil > 0L &&
            settings.pausedUntil != PAUSED_INDEFINITELY &&
            now >= settings.pausedUntil
        ) {
            serviceScope.launch {
                settingsRepository.setPausedUntil(0L)
                settingsRepository.setProtectionStartedAt(now)
            }
        }
    }

    private fun isCurrentlyPaused(settings: LockItSettings, now: Long): Boolean =
        settings.pausedUntil == PAUSED_INDEFINITELY ||
            (settings.pausedUntil > 0L && now < settings.pausedUntil)

    private fun registerScreenReceiver() {
        val filter =
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    private fun unregisterScreenReceiver() {
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver was already unregistered
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel =
            NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "App protection",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Keeps Lock It active while protecting your apps"
                setShowBadge(false)
            }
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val lockedCount = currentRules.values.count { it.locked }
        manager.notify(NOTIFICATION_ID, buildNotification(currentSettings, lockedCount))
    }

    private fun buildNotification(settings: LockItSettings, lockedCount: Int): Notification {
        val now = System.currentTimeMillis()
        val contentText =
            formatProtectionNotificationText(
                settings = settings,
                lockedCount = lockedCount,
                nowMillis = now,
                permissionsGranted = hasRequiredPermissions(),
            )

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent =
            launchIntent?.let {
                PendingIntent.getActivity(
                    this,
                    0,
                    it,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }

        return NotificationCompat
            .Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Lock It")
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
