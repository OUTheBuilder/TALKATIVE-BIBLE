package com.outhebuilder.talkativebible

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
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
import java.util.Calendar
import java.util.Locale

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("prayer_alarms", Context.MODE_PRIVATE)
        val requestCode = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 101)
        val isEnabled = prefs.getBoolean("enabled_$requestCode", true)
        if (!isEnabled) return

        val prayerTitle = intent.getStringExtra(EXTRA_PRAYER_TITLE) ?: "Prayer Reminder"
        val fallbackHour = if (requestCode == 102) 12 else if (requestCode == 103) 15 else 6
        val savedHour = prefs.getInt("hour_$requestCode", fallbackHour)
        val savedMinute = prefs.getInt("minute_$requestCode", 0)
        val language = prefs.getString("language", null)
            ?: intent.getStringExtra(EXTRA_PRAYER_LANGUAGE)
            ?: "English"
        val prayerBody = intent.getStringExtra(EXTRA_PRAYER_BODY)
            ?: defaultPrayerBodyForId(requestCode, context, language)

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val lock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "TalkativeBible:AlarmWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(20_000L)
        }
        activeWakeLock = lock

        createPrayerChannel(context)

        rescheduleNextDayIfAllowed(
            context = context,
            requestCode = requestCode,
            hourOfDay = savedHour,
            minute = savedMinute,
            title = prayerTitle,
            body = prayerBody,
            language = language
        )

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
            NotificationManagerCompat.from(context).notify(requestCode, notification)
        }

        val serviceIntent = Intent(context, PrayerPlaybackService::class.java).apply {
            action = PrayerPlaybackService.ACTION_PLAY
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
        const val ACTION_PRAYER_ALARM = "com.outhebuilder.talkativebible.action.PRAYER_ALARM"
        const val CHANNEL_ID = "prayer_reminders_channel"
        const val PLAYBACK_CHANNEL_ID = "prayer_playback_channel"
        const val EXTRA_PRAYER_TITLE = "extra_prayer_title"
        const val EXTRA_PRAYER_BODY = "extra_prayer_body"
        const val EXTRA_PRAYER_LANGUAGE = "extra_prayer_language"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

        @Volatile
        private var activeWakeLock: PowerManager.WakeLock? = null

        fun defaultPrayerBodyForId(
            id: Int,
            context: Context? = null,
            language: String? = null
        ): String {
            val resolvedLanguage = language
                ?: context?.getSharedPreferences("prayer_alarms", Context.MODE_PRIVATE)
                    ?.getString("language", "English")
                ?: "English"
            return when (id) {
                102 -> "Angelus devotion: pause at midday to reflect on the mystery of the Incarnation and ask for grace to follow God's will."
                103 -> "Three o'clock devotion: take a quiet moment to remember Christ's mercy and pray for peace and healing in the world."
                else -> DailyRosaryProvider.getTodayRosary(resolvedLanguage).fullScript
            }
        }

        fun rescheduleNextDayIfAllowed(
            context: Context,
            requestCode: Int,
            hourOfDay: Int,
            minute: Int,
            title: String,
            body: String,
            language: String
        ) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                return
            }
            val nextDay = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, hourOfDay)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val alarmIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_PRAYER_ALARM
                putExtra(EXTRA_PRAYER_TITLE, title)
                putExtra(EXTRA_PRAYER_BODY, body)
                putExtra(EXTRA_PRAYER_LANGUAGE, language)
                putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val showIntent = PendingIntent.getActivity(
                context,
                requestCode + 1000,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(nextDay.timeInMillis, showIntent),
                pendingIntent
            )
        }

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
        if (intent?.action == ACTION_STOP) {
            tts?.stop()
            stopSelf()
            return START_NOT_STICKY
        }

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
        val stopIntent = Intent(this, PrayerPlaybackService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            2099,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, PrayerAlarmReceiver.PLAYBACK_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText("Reading prayer aloud...")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPendingIntent)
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

    companion object {
        const val ACTION_PLAY = "com.outhebuilder.talkativebible.action.PLAY"
        const val ACTION_STOP = "com.outhebuilder.talkativebible.action.STOP"
    }
}
