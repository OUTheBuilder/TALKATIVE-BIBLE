package com.outhebuilder.talkativebible

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerTitle = intent.getStringExtra(EXTRA_PRAYER_TITLE) ?: "Prayer Reminder"
        val prayerBody = intent.getStringExtra(EXTRA_PRAYER_BODY) ?: "Time for your daily prayer."
        val language = intent.getStringExtra(EXTRA_PRAYER_LANGUAGE) ?: "English"
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val lock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "TalkativeBible:AlarmWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(15_000L)
        }
        activeWakeLock = lock

        createPrayerChannel(context)

        val canPostNotifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canPostNotifications) {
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

        val serviceIntent = Intent(context, PrayerPlaybackService::class.java).apply {
            putExtra(EXTRA_PRAYER_TITLE, prayerTitle)
            putExtra(EXTRA_PRAYER_BODY, prayerBody)
            putExtra(EXTRA_PRAYER_LANGUAGE, language)
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (_: Exception) {
            releaseWakeLock()
        }
    }

    companion object {
        const val CHANNEL_ID = "prayer_reminders_channel"
        const val PLAYBACK_CHANNEL_ID = "prayer_playback_channel"
        const val EXTRA_PRAYER_TITLE = "extra_prayer_title"
        const val EXTRA_PRAYER_BODY = "extra_prayer_body"
        const val EXTRA_PRAYER_LANGUAGE = "extra_prayer_language"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

        @Volatile
        private var activeWakeLock: PowerManager.WakeLock? = null

        fun releaseWakeLock() {
            try {
                if (activeWakeLock?.isHeld == true) {
                    activeWakeLock?.release()
                }
            } catch (_: Exception) {
            } finally {
                activeWakeLock = null
            }
        }

        fun createPrayerChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val reminderChannel = NotificationChannel(
                    CHANNEL_ID,
                    "Prayer Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Scheduled reminders for daily prayers"
                }
                val playbackChannel = NotificationChannel(
                    PLAYBACK_CHANNEL_ID,
                    "Prayer Audio Playback",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Plays scheduled prayer audio"
                }
                manager.createNotificationChannel(reminderChannel)
                manager.createNotificationChannel(playbackChannel)
            }
        }
    }
}

class PrayerPlaybackService : Service(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var pendingText: String = ""
    private var pendingLanguage: String = "English"
    private var ttsReady = false

    override fun onCreate() {
        super.onCreate()
        PrayerAlarmReceiver.createPrayerChannel(this)
        startAsForeground("Playing Prayer")
        tts = TextToSpeech(this, this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val title = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TITLE) ?: "Playing Prayer"
        pendingText = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_BODY) ?: ""
        pendingLanguage = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_LANGUAGE) ?: "English"

        startAsForeground(title)
        if (ttsReady && pendingText.isNotBlank()) {
            speakNow(pendingText, pendingLanguage)
        }
        return START_NOT_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    stopSelf()
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    stopSelf()
                }
            })
            if (pendingText.isNotBlank()) {
                speakNow(pendingText, pendingLanguage)
            } else {
                stopSelf()
            }
        } else {
            stopSelf()
        }
    }

    private fun speakNow(text: String, language: String) {
        val locale = when (language) {
            "Tagalog" -> Locale("fil", "PH")
            "Cebuano" -> Locale("ceb", "PH")
            "Latin" -> Locale("la")
            else -> Locale.US
        }
        tts?.language = locale
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "alarm-prayer-utterance")
    }

    private fun startAsForeground(title: String) {
        val notification = NotificationCompat.Builder(this, PrayerAlarmReceiver.PLAYBACK_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText("Reading prayer aloud...")
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                2001,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(2001, notification)
        }
        PrayerAlarmReceiver.releaseWakeLock()
    }

    override fun onDestroy() {
        PrayerAlarmReceiver.releaseWakeLock()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
