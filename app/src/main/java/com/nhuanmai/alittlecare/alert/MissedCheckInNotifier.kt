package com.nhuanmai.alittlecare.alert

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nhuanmai.alittlecare.MainActivity
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.data.AnalyticsLogger
import com.nhuanmai.alittlecare.model.Connection
import com.nhuanmai.alittlecare.reminder.ReminderNotifier

// Kênh riêng cho cảnh báo người thân, mức cao (hiện popup) vì đây là tin quan trọng nhất
private const val CHANNEL_ID = "relative_alert"

// Id thông báo bắt đầu từ 1000 để không trùng thông báo nhắc (1, 2) và tin chung (100)
private const val NOTIFICATION_ID_BASE = 1000
private const val NOTIFICATION_ID_RANGE = 10_000

// Hiện cảnh báo "chưa có tin" cho người thân
object MissedCheckInNotifier {

    fun show(context: Context, person: Connection, missedDays: Int) {
        if (!ReminderNotifier.hasNotificationPermission(context)) return
        createChannel(context)

        val name = person.name.ifBlank { context.getString(R.string.relative_default_name) }
        // 1 ngày: lời nhẹ nhàng; từ 2 ngày: lời khẩn hơn
        val text = if (missedDays <= 1) {
            context.getString(R.string.alert_missed_one_text, name)
        } else {
            context.getString(R.string.alert_missed_many_text, name, missedDays)
        }

        // Mỗi người một id cố định, để cảnh báo mới của cùng người thay thế cảnh báo cũ
        val notificationId = NOTIFICATION_ID_BASE + Math.floorMod(person.uid.hashCode(), NOTIFICATION_ID_RANGE)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_heart)
            .setContentTitle(context.getString(R.string.alert_missed_title, name))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text)) // lời dài thì hiện đủ khi mở rộng
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
        AnalyticsLogger.logMissedAlertShown(missedDays)
    }

    private fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.alert_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.alert_channel_description)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
