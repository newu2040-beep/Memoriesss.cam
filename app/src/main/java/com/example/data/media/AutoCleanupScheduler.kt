package com.example.data.media

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MemoriesssApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Play-Policy compliant scheduled local clean-up alarm using [AlarmManager.setAndAllowWhileIdle]
 * (no SCHEDULE_EXACT_ALARM permission required) paired with in-app foreground deadline verification.
 */
object AutoCleanupScheduler {
    private const val REQUEST_CODE = 5609

    fun schedule(context: Context, triggerAtMs: Long) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildPendingIntent(appCtx)
        am.cancel(pi)
        val safeTrigger = triggerAtMs.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
    }

    fun cancel(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildPendingIntent(appCtx)
        am.cancel(pi)
        pi.cancel()
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AutoCleanupReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class AutoCleanupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context?.applicationContext ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = ctx as? MemoriesssApp ?: return@launch
                val prefs = app.repository.userPreferences.first()
                if (prefs.autoCleanupEnabled && prefs.autoCleanupTriggerAtMs > 0L) {
                    val (deletedCount, freedBytes) = app.repository.executeScheduledCleanup(
                        scope = prefs.autoCleanupScope,
                        keepFavorites = prefs.autoCleanupKeepFavorites
                    )
                    app.repository.preferences.recordAutoCleanupExecuted(deletedCount)
                    if (prefs.notificationsEnabled) {
                        val freedLabel = formatStorageSize(freedBytes)
                        NotificationsHelper.notifyMemorySaved(
                            context = ctx,
                            title = "Scheduled Clean-Up Complete",
                            message = "Removed $deletedCount local item${if (deletedCount == 1) "" else "s"} ($freedLabel freed)."
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
