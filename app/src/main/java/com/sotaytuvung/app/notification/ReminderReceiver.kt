package com.sotaytuvung.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sotaytuvung.app.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val projectId = intent.getLongExtra(NotificationConstants.EXTRA_PROJECT_ID, -1L)
        if (projectId <= 0L) return

        val action = intent.action ?: return
        val hour = intent.getIntExtra(ReminderScheduler.EXTRA_HOUR, 20)
        val minute = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTE, 0)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val project = db.projectDao().getById(projectId) ?: return@launch
                val settings = db.studySettingsDao().getByProject(projectId) ?: return@launch
                val now = System.currentTimeMillis()

                // Count due & hard-flagged cards for this project
                val sql = db.openHelper.readableDatabase
                val dueCount = sql.query(
                    """
                    SELECT COUNT(*) FROM srs_progress 
                    WHERE project_id = ? AND ((next_review_at IS NOT NULL AND next_review_at <= ?) OR is_hard_flagged = 1)
                    """.trimIndent(),
                    arrayOf(projectId, now)
                ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

                val newCount = sql.query(
                    """
                    SELECT COUNT(c.id) FROM vocab_cards c
                    INNER JOIN decks d ON d.id = c.deck_id
                    LEFT JOIN srs_progress s ON s.item_type = 'vocab' AND s.item_id = c.id
                    WHERE d.project_id = ? AND (s.id IS NULL OR s.status = 'NEW')
                    """.trimIndent(),
                    arrayOf(projectId)
                ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

                if (action == ReminderScheduler.ACTION_DAILY_REMINDER && settings.reminderEnabled) {
                    if (dueCount > 0 || newCount > 0) {
                        val msg = if (dueCount > 0) {
                            "Bạn có $dueCount từ cần ôn ở ${project.name} hôm nay!"
                        } else {
                            "Bạn có $newCount từ mới sẵn sàng học ở ${project.name}."
                        }
                        NotificationHelper.postGroupedReminder(
                            context = context,
                            channelId = NotificationConstants.CHANNEL_DAILY_REMINDER,
                            notificationId = (20_000 + projectId).toInt(),
                            projectId = projectId,
                            title = "Đến giờ ôn tập từ vựng",
                            message = msg
                        )
                    }
                    ReminderScheduler.scheduleDailyReminder(context, projectId, settings.reminderHour, settings.reminderMinute)
                } else if (action == ReminderScheduler.ACTION_EVENING_NUDGE && settings.eveningReviewEnabled) {
                    if (dueCount > 0) {
                        NotificationHelper.postGroupedReminder(
                            context = context,
                            channelId = NotificationConstants.CHANNEL_INTERVAL_NUDGE,
                            notificationId = (30_000 + projectId).toInt(),
                            projectId = projectId,
                            title = "Nhắc ôn ngắt quãng buổi tối",
                            message = "Còn $dueCount từ đang học/khó ở ${project.name} — lướt nhanh vài phút trước khi ngủ nhé!"
                        )
                    }
                    ReminderScheduler.scheduleEveningNudge(context, projectId, settings.eveningHour, settings.eveningMinute)
                } else {
                    // Reschedule based on passed fallback hour/minute if needed
                    if (action == ReminderScheduler.ACTION_DAILY_REMINDER && settings.reminderEnabled) {
                        ReminderScheduler.scheduleDailyReminder(context, projectId, hour, minute)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
