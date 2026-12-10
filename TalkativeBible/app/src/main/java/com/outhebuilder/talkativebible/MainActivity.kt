package com.outhebuilder.talkativebible

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import java.text.DateFormat
import java.util.Calendar
import java.util.Locale

private val Forest = Color(0xFF174C3C)
private val Mint = Color(0xFFE8F3EC)
private val Gold = Color(0xFFC49A45)

private data class PrayerItem(
    val id: Int,
    val title: String,
    val defaultHour: Int,
    val defaultMinute: Int,
    val body: String
)

private data class ScheduledPrayerAction(
    val prayer: PrayerItem,
    val hour: Int,
    val minute: Int
)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
        setContent {
            TalkativeBibleApp(
                speak = ::speak,
                stop = ::stopSpeech,
                schedulePrayerAt = ::schedulePrayerForTime,
                cancelPrayerAlarm = ::cancelPrayerForId
            )
        }
    }

    private fun speak(text: String, language: String) {
        val locale = when (language) {
            "Tagalog" -> Locale("fil", "PH")
            "Cebuano" -> Locale("ceb", "PH")
            "Latin" -> Locale("la")
            else -> Locale.US
        }
        tts?.language = locale
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "talkative-reading")
    }

    private fun stopSpeech() {
        tts?.stop()
        stopService(Intent(this, PrayerPlaybackService::class.java))
    }

    private fun cancelPrayerForId(requestCode: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun schedulePrayerForTime(
        hourOfDay: Int,
        minute: Int,
        requestCode: Int,
        title: String,
        body: String,
        language: String
    ): Boolean {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
            return false
        }

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val alarmIntent = Intent(this, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TITLE, title)
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_BODY, body)
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_LANGUAGE, language)
            putExtra(PrayerAlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            requestCode,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            this,
            requestCode + 1000,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(target.timeInMillis, showIntent),
            pendingIntent
        )

        val formattedTarget = DateFormat.getDateTimeInstance(
            DateFormat.SHORT,
            DateFormat.SHORT
        ).format(target.time)
        Toast.makeText(
            this,
            "Scheduled for: $formattedTarget",
            Toast.LENGTH_LONG
        ).show()

        return true
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun TalkativeBibleApp(
    speak: (String, String) -> Unit,
    stop: () -> Unit,
    schedulePrayerAt: (Int, Int, Int, String, String, String) -> Boolean,
    cancelPrayerAlarm: (Int) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("prayer_alarms", Context.MODE_PRIVATE) }
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    var language by remember { mutableStateOf(prefs.getString("language", "English") ?: "English") }

    fun updateLanguage(newLang: String) {
        language = newLang
        prefs.edit().putString("language", newLang).apply()
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Forest,
            secondary = Gold,
            background = Mint,
            surface = Color.White
        )
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    listOf("Home", "Bible", "Prayers", "Settings").forEach { item ->
                        val route = item.lowercase()
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = {
                                nav.navigate(route) {
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    when (item) {
                                        "Home" -> Icons.Default.Home
                                        "Bible" -> Icons.Default.MenuBook
                                        "Prayers" -> Icons.Default.Favorite
                                        else -> Icons.Default.Settings
                                    },
                                    contentDescription = null
                                )
                            },
                            label = { Text(item) }
                        )
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = "home",
                modifier = Modifier.padding(padding)
            ) {
                composable("home") { HomeScreen(nav, language) }
                composable("bible") { BibleScreen(language, ::updateLanguage, speak, stop) }
                composable("prayers") {
                    PrayerScreen(
                        speak = speak,
                        stop = stop,
                        language = language,
                        schedulePrayerAt = schedulePrayerAt,
                        cancelPrayerAlarm = cancelPrayerAlarm
                    )
                }
                composable("settings") { SettingsScreen(language, ::updateLanguage) }
            }
        }
    }
}

@Composable
private fun Page(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Mint)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Forest)
        if (subtitle != null) {
            Text(subtitle, color = Color.DarkGray)
        }
        content()
    }
}

@Composable
private fun HomeScreen(nav: NavHostController, language: String) {
    Page("Talkative Bible", "Walk with God's Word • Today") {
        Card(
            colors = CardDefaults.cardColors(containerColor = Forest),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("DAILY GOSPEL", color = Color(0xFFE7D7AE), fontWeight = FontWeight.Bold)
                Text("A moment with the Word", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Read today's reading, listen to the passage, and take a moment for quiet reflection.",
                    color = Color.White
                )
                Button(
                    onClick = { nav.navigate("bible") },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold)
                ) {
                    Text("Open Bible")
                }
            }
        }
        Text("Your daily devotion", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Forest)
        listOf("Daily Rosary", "Angelus Prayer", "3 O'Clock Prayer").forEach { label ->
            Card(
                onClick = { nav.navigate("prayers") },
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Favorite, null, tint = Forest)
                    Spacer(Modifier.width(12.dp))
                    Text(label, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, null)
                }
            }
        }
        Text("Reading language: $language", color = Forest)
    }
}

@Composable
private fun BibleScreen(
    language: String,
    setLanguage: (String) -> Unit,
    speak: (String, String) -> Unit,
    stop: () -> Unit
) {
    val passages = mapOf(
        "English" to "Creation reflection: God speaks light and order into creation and calls humanity into peace and gratitude.",
        "Tagalog" to "Pagninilay sa paglikha: Nagdadala ang Diyos ng liwanag at kaayusan sa sanlibutan at inaanyayahan tayo sa kapayapaan at pasasalamat.",
        "Cebuano" to "Pamalandong sa paglalang: Nagdala ang Dios og kahayag ug kahusay sa kalibutan ug nagdapit kanato sa kalinaw ug pagpasalamat.",
        "Latin" to "Meditatio creationis: Deus lucem et ordinem mundo affert et nos ad pacem atque gratiam vocat."
    )
    val text = passages[language] ?: passages.getValue("English")
    Page("The Holy Bible", "Choose a language and listen to the reading.") {
        LanguagePicker(language, setLanguage)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Genesis 1 • Reflection", color = Gold, fontWeight = FontWeight.Bold)
                Text(text, fontSize = 19.sp, lineHeight = 29.sp, color = Forest)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { speak(text, language) }) {
                        Icon(Icons.Default.PlayArrow, null)
                        Text(" Listen")
                    }
                    OutlinedButton(onClick = stop) {
                        Icon(Icons.Default.Stop, null)
                        Text(" Stop")
                    }
                }
            }
        }
        Text("Scripture & voice note", fontWeight = FontWeight.Bold, color = Forest)
        Text(
            "Add your chosen public-domain or licensed Bible text here as needed, and ensure matching TTS voice packs are installed on your device for each language."
        )
    }
}

@Composable
private fun LanguagePicker(language: String, setLanguage: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Icon(Icons.Default.Language, null)
            Text("  $language")
            Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("English", "Tagalog", "Cebuano", "Latin").forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        setLanguage(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun formatTime12h(hour: Int, minute: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }
    return DateFormat.getTimeInstance(DateFormat.SHORT).format(cal.time)
}

@Composable
private fun PrayerScreen(
    speak: (String, String) -> Unit,
    stop: () -> Unit,
    language: String,
    schedulePrayerAt: (Int, Int, Int, String, String, String) -> Boolean,
    cancelPrayerAlarm: (Int) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("prayer_alarms", Context.MODE_PRIVATE) }

    val prayers = remember {
        listOf(
            PrayerItem(
                id = 101,
                title = "Daily Rosary",
                defaultHour = 6,
                defaultMinute = 0,
                body = PrayerAlarmReceiver.defaultPrayerBodyForId(101)
            ),
            PrayerItem(
                id = 102,
                title = "Angelus Prayer",
                defaultHour = 12,
                defaultMinute = 0,
                body = PrayerAlarmReceiver.defaultPrayerBodyForId(102)
            ),
            PrayerItem(
                id = 103,
                title = "3 O'Clock Prayer",
                defaultHour = 15,
                defaultMinute = 0,
                body = PrayerAlarmReceiver.defaultPrayerBodyForId(103)
            )
        )
    }

    val savedTimes = remember {
        mutableStateMapOf<Int, Pair<Int, Int>>().apply {
            prayers.forEach { p ->
                val h = prefs.getInt("hour_${p.id}", p.defaultHour)
                val m = prefs.getInt("minute_${p.id}", p.defaultMinute)
                put(p.id, h to m)
            }
        }
    }

    val enabledMap = remember {
        mutableStateMapOf<Int, Boolean>().apply {
            prayers.forEach { p ->
                put(p.id, prefs.getBoolean("enabled_${p.id}", false))
            }
        }
    }

    var pendingAction by remember { mutableStateOf<ScheduledPrayerAction?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingAction
        pendingAction = null
        if (granted && action != null) {
            val scheduled = schedulePrayerAt(
                action.hour,
                action.minute,
                action.prayer.id,
                action.prayer.title,
                action.prayer.body,
                language
            )
            if (scheduled) {
                prefs.edit().putBoolean("enabled_${action.prayer.id}", true).apply()
                enabledMap[action.prayer.id] = true
                Toast.makeText(
                    context,
                    "${action.prayer.title} alarm set for ${formatTime12h(action.hour, action.minute)}",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    context,
                    "Allow Alarms & reminders in Settings, then tap Set Alarm again",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            Toast.makeText(context, "Allow notifications to see prayer reminders", Toast.LENGTH_SHORT).show()
        }
    }

    fun setPrayerEnabled(prayer: PrayerItem, enabled: Boolean) {
        prefs.edit().putBoolean("enabled_${prayer.id}", enabled).apply()
        enabledMap[prayer.id] = enabled
        if (!enabled) {
            cancelPrayerAlarm(prayer.id)
            Toast.makeText(context, "${prayer.title} alarm turned off", Toast.LENGTH_SHORT).show()
        }
    }

    fun activateAlarm(prayer: PrayerItem, hour: Int, minute: Int) {
        prefs.edit()
            .putInt("hour_${prayer.id}", hour)
            .putInt("minute_${prayer.id}", minute)
            .putString("language", language)
            .apply()
        savedTimes[prayer.id] = hour to minute

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                pendingAction = ScheduledPrayerAction(prayer, hour, minute)
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        val scheduled = schedulePrayerAt(hour, minute, prayer.id, prayer.title, prayer.body, language)
        if (scheduled) {
            prefs.edit().putBoolean("enabled_${prayer.id}", true).apply()
            enabledMap[prayer.id] = true
            Toast.makeText(
                context,
                "${prayer.title} alarm set for ${formatTime12h(hour, minute)}",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                context,
                "Allow Alarms & reminders in Settings, then tap Set Alarm again",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun openTimePicker(prayer: PrayerItem) {
        val current = savedTimes[prayer.id] ?: (prayer.defaultHour to prayer.defaultMinute)
        TimePickerDialog(
            context,
            { _, selectedHour, selectedMinute ->
                activateAlarm(prayer, selectedHour, selectedMinute)
            },
            current.first,
            current.second,
            false
        ).show()
    }

    Page("Catholic Prayers", "Daily alarms auto-play in the background and repeat each day.") {
        prayers.forEach { prayer ->
            val (hour, minute) = savedTimes[prayer.id] ?: (prayer.defaultHour to prayer.defaultMinute)
            val isEnabled = enabledMap[prayer.id] ?: false
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(prayer.title, fontSize = 20.sp, color = Forest, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    activateAlarm(prayer, hour, minute)
                                } else {
                                    setPrayerEnabled(prayer, false)
                                }
                            }
                        )
                    }
                    Text("Alarm time: ${formatTime12h(hour, minute)}", color = Forest, fontWeight = FontWeight.SemiBold)
                    Text(prayer.body)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(onClick = { speak(prayer.body, language) }) {
                            Icon(Icons.Default.PlayArrow, null)
                            Text(" Play")
                        }
                        OutlinedButton(onClick = stop) {
                            Text("Stop")
                        }
                        OutlinedButton(onClick = { openTimePicker(prayer) }) {
                            Icon(Icons.Default.Schedule, null)
                            Text(" Time")
                        }
                    }
                    Button(
                        onClick = { activateAlarm(prayer, hour, minute) },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold)
                    ) {
                        Icon(Icons.Default.Alarm, null)
                        Text(" Set Alarm (${formatTime12h(hour, minute)})")
                    }
                }
            }
        }
        Text(
            "Enabled alarms automatically reschedule for the next day when they ring and play in $language."
        )
    }
}

private fun getInstalledVersionName(context: Context): String {
    return try {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        packageInfo.versionName ?: "Unknown"
    } catch (_: Exception) {
        "Unknown"
    }
}

@Composable
private fun SettingsScreen(language: String, setLanguage: (String) -> Unit) {
    val context = LocalContext.current
    val versionName = remember { getInstalledVersionName(context) }

    Page("Settings", "Make the app comfortable and accessible.") {
        Text("Default reading language", fontWeight = FontWeight.Bold, color = Forest)
        LanguagePicker(language, setLanguage)
        Text("Accessibility", fontWeight = FontWeight.Bold, color = Forest)
        Text(
            "Use Android TalkBack, system font scaling, and device text-to-speech language packs. Keep controls large and clearly labelled."
        )
        Text("About", fontWeight = FontWeight.Bold, color = Forest)
        Text("Talkative Bible • Version $versionName")
    }
}
