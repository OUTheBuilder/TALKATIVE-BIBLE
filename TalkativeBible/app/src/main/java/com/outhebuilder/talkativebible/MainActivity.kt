package com.outhebuilder.talkativebible

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.Locale

private val ForestGreen = Color(0xFF1B4332)
private val MintSurface = Color(0xFFEDF6F2)
private val WarmGold = Color(0xFFB58900)
private val SoftCream = Color(0xFFFAF8F2)

private data class PrayerScheduleConfig(
    val id: Int,
    val title: String,
    val defaultHour: Int,
    val defaultMinute: Int
)

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        PrayerAlarmReceiver.createPrayerChannel(this)
        requestNotificationPermissionIfNeeded()

        val prefs = getSharedPreferences("prayer_alarms", Context.MODE_PRIVATE)
        val initialLang = prefs.getString("language", "English") ?: "English"
        ensureInitialAlarmsScheduled(this, initialLang)

        setContent {
            TalkativeBibleScreen(
                onRequestExactAlarmSettings = { openExactAlarmSettingsIfNeeded(this) }
            )
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

private val supportedLanguages = listOf("English", "Tagalog", "Cebuano", "Latin")

private val prayerConfigs = listOf(
    PrayerScheduleConfig(101, "Daily Rosary", 6, 0),
    PrayerScheduleConfig(102, "Angelus", 12, 0),
    PrayerScheduleConfig(103, "Three O'Clock Devotion", 15, 0)
)

@Composable
private fun TalkativeBibleScreen(
    onRequestExactAlarmSettings: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("prayer_alarms", Context.MODE_PRIVATE) }

    var selectedLanguage by remember {
        mutableStateOf(prefs.getString("language", "English") ?: "English")
    }
    var statusMessage by remember { mutableStateOf("") }

    var enabledStates by remember {
        mutableStateOf(
            prayerConfigs.associate { cfg ->
                cfg.id to prefs.getBoolean("enabled_${cfg.id}", true)
            }
        )
    }
    var timeStates by remember {
        mutableStateOf(
            prayerConfigs.associate { cfg ->
                val h = prefs.getInt("hour_${cfg.id}", cfg.defaultHour)
                val m = prefs.getInt("minute_${cfg.id}", cfg.defaultMinute)
                cfg.id to (h to m)
            }
        )
    }

    val rosaryPlan = remember(selectedLanguage) {
        DailyRosaryProvider.getTodayRosary(selectedLanguage)
    }

    val bibleBooks = remember(context) {
        try {
            BibleRepository.getBooks(context)
        } catch (_: Exception) {
            emptyList()
        }
    }

    val gospelOfTheDay = remember(context, bibleBooks) {
        try {
            GospelOfTheDayProvider.getTodayGospel(context)
        } catch (_: Exception) {
            null
        }
    }

    var selectedBookIndex by remember(bibleBooks) {
        mutableIntStateOf(
            bibleBooks.indexOfFirst { it.name.equals("Matthew", ignoreCase = true) }
                .takeIf { it >= 0 } ?: 0
        )
    }

    val currentBook = bibleBooks.getOrNull(selectedBookIndex)
    var selectedChapterIndex by remember(selectedBookIndex) { mutableIntStateOf(0) }
    val currentChapter = currentBook?.chapters?.getOrNull(selectedChapterIndex)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = SoftCream
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ForestGreen, RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Talkative Bible: Word & Prayer",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Rosary • ${rosaryPlan.dayName} (${rosaryPlan.setTitle})" +
                            (gospelOfTheDay?.let { " • ${it.cycle.label}" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE9F5EE)
                    )
                }
            }

            // Language Selector
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Prayer & Audio Language",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ForestGreen
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            supportedLanguages.forEach { lang ->
                                val active = selectedLanguage == lang
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedLanguage = lang
                                        prefs.edit().putString("language", lang).apply()
                                        rescheduleAllEnabledPrayers(context, lang)
                                        statusMessage = "Language set to $lang"
                                    },
                                    label = { Text(lang) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForestGreen,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Gospel of the Day (Liturgical Year Cycle: Year A / Year B / Year C)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val cycleLabel = gospelOfTheDay?.cycle?.label ?: "Liturgical Cycle"
                        val refLabel = gospelOfTheDay?.reference ?: "Add assets/bible_public_domain.json"

                        Text(
                            text = "Gospel of the Day ($cycleLabel)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = refLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = WarmGold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val gospelVerses = gospelOfTheDay?.displayVerses.orEmpty()
                        if (gospelVerses.isNotEmpty()) {
                            gospelVerses.forEach { v ->
                                Text(
                                    text = "${v.number}. ${v.text}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF1F2933)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        } else {
                            Text(
                                text = "Place your public-domain Bible JSON at app/src/main/assets/bible_public_domain.json to load full verses offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF52606D)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val spoken = gospelOfTheDay?.spokenText
                                        ?: "Gospel of the Day ($cycleLabel): $refLabel."
                                    startPrayerPlayback(
                                        context = context,
                                        title = "Gospel ($cycleLabel) — $refLabel",
                                        body = spoken,
                                        language = selectedLanguage
                                    )
                                    statusMessage = "Playing Gospel ($cycleLabel) — $refLabel"
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                            ) {
                                Text("Listen to Gospel", color = Color.White)
                            }

                            OutlinedButton(
                                onClick = {
                                    stopPrayerPlayback(context)
                                    statusMessage = "Playback stopped"
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Stop", color = ForestGreen)
                            }
                        }
                    }
                }
            }

            // Full Bible Book & Chapter Reader
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Full Bible Reader",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (bibleBooks.isEmpty()) {
                            Text(
                                text = "No books loaded yet. Add app/src/main/assets/bible_public_domain.json to browse all books, chapters, and verses.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF52606D)
                            )
                        } else {
                            Text(
                                text = "Book (${currentBook?.name ?: ""})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ForestGreen
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                bibleBooks.forEachIndexed { idx, book ->
                                    FilterChip(
                                        selected = idx == selectedBookIndex,
                                        onClick = {
                                            selectedBookIndex = idx
                                            selectedChapterIndex = 0
                                        },
                                        label = { Text(book.name) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreen,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            val chapters = currentBook?.chapters.orEmpty()
                            if (chapters.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Chapter ${currentChapter?.number ?: 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ForestGreen
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    chapters.forEachIndexed { cIdx, chap ->
                                        FilterChip(
                                            selected = cIdx == selectedChapterIndex,
                                            onClick = { selectedChapterIndex = cIdx },
                                            label = { Text("${chap.number}") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = WarmGold,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                val verses = currentChapter?.verses.orEmpty()
                                verses.forEach { verse ->
                                    Text(
                                        text = "${verse.number}. ${verse.text}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF1F2933)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        val bookTitle = currentBook?.name ?: "Bible"
                                        val chapNum = currentChapter?.number ?: 1
                                        val spokenChapter = "$bookTitle chapter $chapNum. " +
                                            verses.joinToString(" ") { it.text }
                                        startPrayerPlayback(
                                            context = context,
                                            title = "$bookTitle $chapNum",
                                            body = spokenChapter,
                                            language = selectedLanguage
                                        )
                                        statusMessage = "Playing $bookTitle chapter $chapNum"
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                                ) {
                                    Text(
                                        "Listen to ${currentBook?.name ?: "Chapter"} ${currentChapter?.number ?: ""}",
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Day-by-Day Rosary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MintSurface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${rosaryPlan.dayName} — ${rosaryPlan.setTitle}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        rosaryPlan.mysteries.forEach { mystery ->
                            Text(
                                text = "${mystery.number}. ${mystery.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ForestGreen
                            )
                            Text(
                                text = mystery.meditation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF1F2933)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    startPrayerPlayback(
                                        context = context,
                                        title = "Daily Rosary — ${rosaryPlan.setTitle}",
                                        body = rosaryPlan.fullScript,
                                        language = selectedLanguage
                                    )
                                    statusMessage = "Playing ${rosaryPlan.setTitle} in $selectedLanguage"
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                            ) {
                                Text("Play Rosary", color = Color.White)
                            }

                            OutlinedButton(
                                onClick = {
                                    stopPrayerPlayback(context)
                                    statusMessage = "Playback stopped"
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Stop", color = ForestGreen)
                            }
                        }
                    }
                }
            }

            // Daily Prayer Alarms
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Daily Prayer Alarms",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ForestGreen
                        )

                        prayerConfigs.forEach { cfg ->
                            val isEnabled = enabledStates[cfg.id] ?: true
                            val (hour, minute) = timeStates[cfg.id] ?: (cfg.defaultHour to cfg.defaultMinute)
                            val formattedTime = String.format(Locale.US, "%02d:%02d", hour, minute)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cfg.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Scheduled at $formattedTime ($selectedLanguage)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF52606D)
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, pickedHour, pickedMinute ->
                                                prefs.edit()
                                                    .putInt("hour_${cfg.id}", pickedHour)
                                                    .putInt("minute_${cfg.id}", pickedMinute)
                                                    .apply()
                                                timeStates = timeStates.toMutableMap().apply {
                                                    put(cfg.id, pickedHour to pickedMinute)
                                                }
                                                if (isEnabled) {
                                                    val scheduled = schedulePrayerAlarm(
                                                        context = context,
                                                        config = cfg,
                                                        hourOfDay = pickedHour,
                                                        minute = pickedMinute,
                                                        language = selectedLanguage
                                                    )
                                                    statusMessage = if (scheduled) {
                                                        "${cfg.title} updated to ${String.format(Locale.US, "%02d:%02d", pickedHour, pickedMinute)}"
                                                    } else {
                                                        onRequestExactAlarmSettings()
                                                        "Enable exact alarms in Settings to schedule ${cfg.title}"
                                                    }
                                                }
                                            },
                                            hour,
                                            minute,
                                            true
                                        ).show()
                                    }
                                ) {
                                    Text(formattedTime, color = WarmGold, fontWeight = FontWeight.Bold)
                                }

                                Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        prefs.edit().putBoolean("enabled_${cfg.id}", checked).apply()
                                        enabledStates = enabledStates.toMutableMap().apply {
                                            put(cfg.id, checked)
                                        }
                                        if (checked) {
                                            val scheduled = schedulePrayerAlarm(
                                                context = context,
                                                config = cfg,
                                                hourOfDay = hour,
                                                minute = minute,
                                                language = selectedLanguage
                                            )
                                            statusMessage = if (scheduled) {
                                                "${cfg.title} enabled for $formattedTime"
                                            } else {
                                                onRequestExactAlarmSettings()
                                                "Grant exact alarm permission for ${cfg.title}"
                                            }
                                        } else {
                                            cancelPrayerAlarm(context, cfg.id)
                                            statusMessage = "${cfg.title} turned off"
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (statusMessage.isNotBlank()) {
                item {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = ForestGreen,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

private fun ensureInitialAlarmsScheduled(context: Context, language: String) {
    val prefs = context.getSharedPreferences("prayer_alarms", Context.MODE_PRIVATE)
    prayerConfigs.forEach { cfg ->
        val enabled = prefs.getBoolean("enabled_${cfg.id}", true)
        val hour = prefs.getInt("hour_${cfg.id}", cfg.defaultHour)
        val minute = prefs.getInt("minute_${cfg.id}", cfg.defaultMinute)
        if (enabled) {
            schedulePrayerAlarm(context, cfg, hour, minute, language)
        }
    }
}

private fun rescheduleAllEnabledPrayers(context: Context, language: String) {
    val prefs = context.getSharedPreferences("prayer_alarms", Context.MODE_PRIVATE)
    prayerConfigs.forEach { cfg ->
        val enabled = prefs.getBoolean("enabled_${cfg.id}", true)
        val hour = prefs.getInt("hour_${cfg.id}", cfg.defaultHour)
        val minute = prefs.getInt("minute_${cfg.id}", cfg.defaultMinute)
        if (enabled) {
            schedulePrayerAlarm(context, cfg, hour, minute, language)
        }
    }
}

private fun schedulePrayerAlarm(
    context: Context,
    config: PrayerScheduleConfig,
    hourOfDay: Int,
    minute: Int,
    language: String
): Boolean {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        return false
    }

    val targetTime = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hourOfDay)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) {
            add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    val body = PrayerAlarmReceiver.defaultPrayerBodyForId(config.id, context, language)
    val alarmIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
        action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TITLE, config.title)
        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_BODY, body)
        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_LANGUAGE, language)
        putExtra(PrayerAlarmReceiver.EXTRA_NOTIFICATION_ID, config.id)
    }

    val pendingIntent = PendingIntent.getBroadcast(
        context,
        config.id,
        alarmIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val showIntent = PendingIntent.getActivity(
        context,
        config.id + 1000,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    alarmManager.setAlarmClock(
        AlarmManager.AlarmClockInfo(targetTime.timeInMillis, showIntent),
        pendingIntent
    )
    return true
}

private fun cancelPrayerAlarm(context: Context, requestCode: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val alarmIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
        action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        alarmIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.cancel(pendingIntent)
}

private fun openExactAlarmSettingsIfNeeded(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!alarmManager.canScheduleExactAlarms()) {
            try {
                context.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            } catch (_: Exception) {
            }
        }
    }
}

private fun startPrayerPlayback(
    context: Context,
    title: String,
    body: String,
    language: String
) {
    val serviceIntent = Intent(context, PrayerPlaybackService::class.java).apply {
        action = PrayerPlaybackService.ACTION_PLAY
        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TITLE, title)
        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_BODY, body)
        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_LANGUAGE, language)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ContextCompat.startForegroundService(context, serviceIntent)
    } else {
        context.startService(serviceIntent)
    }
}

private fun stopPrayerPlayback(context: Context) {
    val stopIntent = Intent(context, PrayerPlaybackService::class.java).apply {
        action = PrayerPlaybackService.ACTION_STOP
    }
    context.startService(stopIntent)
}
