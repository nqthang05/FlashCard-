package com.sotaytuvung.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sotaytuvung.app.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores all spaced-repetition reminders after device reboot, clock change, or timezone change.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val cursor = db.openHelper.readableDatabase.query(
                    "SELECT project_id, reminder_enabled, reminder_hour, reminder_minute, evening_review_enabled, evening_hour, evening_minute FROM study_settings"
                )
                cursor.use { c ->
                    while (c.moveToNext()) {
                        val projectId = c.getLong(0)
                        val reminderEnabled = c.getInt(1) != 0
                        val rHour = c.getInt(2)
                        val rMin = c.getInt(3)
                        val eveningEnabled = c.getInt(4) != 0
                        val eHour = c.getInt(5)
                        val eMin = c.getInt(6)

                        if (reminderEnabled) {
                            ReminderScheduler.scheduleDailyReminder(context, projectId, rHour, rMin)
                        }
                        if (eveningEnabled) {
                            ReminderScheduler.scheduleEveningNudge(context, projectId, eHour, eMin)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
