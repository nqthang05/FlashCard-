package com.sotaytuvung.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sotaytuvung.app.MainActivity
import com.sotaytuvung.app.R

object NotificationHelper {

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val dailyChannel = NotificationChannel(
            NotificationConstants.CHANNEL_DAILY_REMINDER,
            "Nhắc ôn tập hằng ngày",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Tổng hợp số từ cần ôn mỗi ngày theo từng Project"
        }

        val nudgeChannel = NotificationChannel(
            NotificationConstants.CHANNEL_INTERVAL_NUDGE,
            "Nhắc ôn ngắt quãng trong ngày",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Nhắc nhẹ các từ mới học hoặc vừa đánh dấu khó"
        }

        manager.createNotificationChannel(dailyChannel)
        manager.createNotificationChannel(nudgeChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun postGroupedReminder(
        context: Context,
        channelId: String,
        notificationId: Int,
        projectId: Long,
        title: String,
        message: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(NotificationConstants.EXTRA_PROJECT_ID, projectId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun sendTestNotification(context: Context, projectId: Long, projectName: String) {
        postGroupedReminder(
            context = context,
            channelId = NotificationConstants.CHANNEL_DAILY_REMINDER,
            notificationId = 99001,
            projectId = projectId,
            title = "Thông báo thử — Sổ Tay Từ Vựng",
            message = "Nhắc học đang hoạt động bình thường cho \"$projectName\". Chạm để mở màn Ôn tập SRS."
        )
    }
}
