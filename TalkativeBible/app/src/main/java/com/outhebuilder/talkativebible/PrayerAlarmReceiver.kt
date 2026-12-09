package com.outhebuilder.talkativebible

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerTitle = intent.getStringExtra(EXTRA_PRAYER_TITLE) ?: "Prayer Reminder"
        val prayerBody = intent.getStringExtra(EXTRA_PRAYER_BODY) ?: "Time for your daily prayer."
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)

        createPrayerChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(prayerTitle)
            .setContentText(prayerBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(prayerBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private fun createPrayerChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Prayer Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled reminders for daily prayers"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "prayer_reminders_channel"
        const val EXTRA_PRAYER_TITLE = "extra_prayer_title"
        const val EXTRA_PRAYER_BODY = "extra_prayer_body"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
