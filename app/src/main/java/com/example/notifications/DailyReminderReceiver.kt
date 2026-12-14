package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ReminderPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val prefs = ReminderPreferences(appContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = prefs.getSettings()
                when (intent.action) {
                    DailyReminderScheduler.ACTION_DAILY_REMINDER -> {
                        if (settings.enabled) {
                            DailyReminderScheduler.showReminderNotification(appContext)
                            DailyReminderScheduler.scheduleDailyReminder(
                                appContext,
                                settings.hour,
                                settings.minute
                            )
                        }
                    }
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED -> {
                        if (settings.enabled) {
                            DailyReminderScheduler.scheduleDailyReminder(
                                appContext,
                                settings.hour,
                                settings.minute
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
