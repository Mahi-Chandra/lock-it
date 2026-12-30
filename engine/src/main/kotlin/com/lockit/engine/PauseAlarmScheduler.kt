package com.lockit.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.lockit.core.model.PAUSED_INDEFINITELY
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val REQUEST_CODE_RESUME = 1001

@Singleton
class PauseAlarmScheduler
@Inject
constructor(@ApplicationContext private val context: Context) {
    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleResume(pausedUntilMillis: Long) {
        val manager = alarmManager ?: return
        if (pausedUntilMillis <= 0L || pausedUntilMillis == PAUSED_INDEFINITELY) {
            cancel()
            return
        }
        val intent = resumePendingIntent()
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            pausedUntilMillis,
            intent,
        )
    }

    fun cancel() {
        val manager = alarmManager ?: return
        manager.cancel(resumePendingIntent())
    }

    private fun resumePendingIntent(): PendingIntent {
        val intent =
            Intent(context, PauseResumeReceiver::class.java).apply {
                action = ACTION_RESUME_FROM_PAUSE
            }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_RESUME,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_RESUME_FROM_PAUSE = "com.lockit.engine.ACTION_RESUME_FROM_PAUSE"
    }
}
