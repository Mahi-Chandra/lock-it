package com.lockit.engine

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val INITIAL_LOOKBACK_MS = 10_000L
private const val EVENT_OVERLAP_MS = 1_000L
private const val MAX_LOOKBACK_MS = 60_000L

@Singleton
class ForegroundAppMonitor
@Inject
constructor(@ApplicationContext private val context: Context) {
    private val usageStatsManager: UsageStatsManager? =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    private var lastEventTimestamp: Long = 0L

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun queryLatestForegroundPackage(nowMillis: Long = System.currentTimeMillis()): String? {
        val manager = usageStatsManager ?: return null
        val start =
            if (lastEventTimestamp > 0L) {
                (lastEventTimestamp - EVENT_OVERLAP_MS).coerceAtLeast(nowMillis - MAX_LOOKBACK_MS)
            } else {
                nowMillis - INITIAL_LOOKBACK_MS
            }
        val events = runCatching { manager.queryEvents(start, nowMillis) }.getOrNull()
        val targetEventType =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                UsageEvents.Event.MOVE_TO_FOREGROUND
            }

        var latestPackage: String? = null
        if (events != null) {
            val event = UsageEvents.Event()
            var latestTime = lastEventTimestamp
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == targetEventType && event.timeStamp >= latestTime) {
                    latestTime = event.timeStamp
                    latestPackage = event.packageName
                }
            }
            if (latestPackage != null) {
                lastEventTimestamp = latestTime
            }
        }
        return latestPackage
    }

    fun resetCursor() {
        lastEventTimestamp = 0L
    }
}

fun resolveLauncherPackages(context: Context): Set<String> {
    val homeIntent =
        Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
    val resolves =
        context.packageManager.queryIntentActivities(homeIntent, 0)
    return resolves.mapNotNullTo(HashSet()) { it.activityInfo?.packageName }
}
