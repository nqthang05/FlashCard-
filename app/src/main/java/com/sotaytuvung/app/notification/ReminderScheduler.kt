package com.sotaytuvung.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object ReminderScheduler {

    const val ACTION_DAILY_REMINDER = "com.sotaytuvung.app.ACTION_DAILY_REMINDER"
    const val ACTION_EVENING_NUDGE = "com.sotaytuvung.app.ACTION_EVENING_NUDGE"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleDailyReminder(
        context: Context,
        projectId: Long,
        hour: Int,
        minute: Int
    ) {
        val triggerAt = nextOccurrenceMillis(hour, minute)
        val pending = buildPendingIntent(
            context = context,
            requestCode = dailyRequestCode(projectId),
            action = ACTION_DAILY_REMINDER,
            projectId = projectId,
            hour = hour,
            minute = minute
        )
        scheduleAlarm(context, triggerAt, pending)
    }

    fun cancelDailyReminder(context: Context, projectId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = buildPendingIntent(
            context = context,
            requestCode = dailyRequestCode(projectId),
            action = ACTION_DAILY_REMINDER,
            projectId = projectId,
            hour = 0,
            minute = 0
        )
        alarmManager.cancel(pending)
    }

    fun scheduleEveningNudge(
        context: Context,
        projectId: Long,
        hour: Int,
        minute: Int
    ) {
        val triggerAt = nextOccurrenceMillis(hour, minute)
        val pending = buildPendingIntent(
            context = context,
            requestCode = eveningRequestCode(projectId),
            action = ACTION_EVENING_NUDGE,
            projectId = projectId,
            hour = hour,
            minute = minute
        )
        scheduleAlarm(context, triggerAt, pending)
    }

    fun cancelEveningNudge(context: Context, projectId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = buildPendingIntent(
            context = context,
            requestCode = eveningRequestCode(projectId),
            action = ACTION_EVENING_NUDGE,
            projectId = projectId,
            hour = 0,
            minute = 0
        )
        alarmManager.cancel(pending)
    }

    private fun scheduleAlarm(
        context: Context,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (canScheduleExactAlarms(context)) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        action: String,
        projectId: Long,
        hour: Int,
        minute: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(NotificationConstants.EXTRA_PROJECT_ID, projectId)
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextOccurrenceMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 15_000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    private fun dailyRequestCode(projectId: Long): Int = (10_000 + (projectId % 40_000)).toInt()
    private fun eveningRequestCode(projectId: Long): Int = (60_000 + (projectId % 40_000)).toInt()
}
