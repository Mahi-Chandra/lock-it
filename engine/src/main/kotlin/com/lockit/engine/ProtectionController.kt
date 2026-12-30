package com.lockit.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProtectionController
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val foregroundAppMonitor: ForegroundAppMonitor,
) {
    fun canMonitor(): Boolean = foregroundAppMonitor.hasUsageAccess()

    fun isServiceRunning(): Boolean = ProtectionService.isRunning

    fun startService(): Boolean {
        if (!foregroundAppMonitor.hasUsageAccess()) return false
        val intent = Intent(context, ProtectionService::class.java)
        return try {
            ContextCompat.startForegroundService(context, intent)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            // Includes ForegroundServiceStartNotAllowedException on Android 12+
            false
        }
    }

    fun stopService() {
        context.stopService(Intent(context, ProtectionService::class.java))
    }
}
