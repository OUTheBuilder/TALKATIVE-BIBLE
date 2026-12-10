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
                schedulePrayerAt = ::schedulePrayerForTime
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
    schedulePrayerAt: (Int, Int, Int, String, String, String) -> Boolean
) {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    var language by remember { mutableStateOf("English") }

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
                composable("bible") { BibleScreen(language, { language = it }, speak, stop) }
                composable("prayers") { PrayerScreen(speak, stop, language, schedulePrayerAt) }
                composable("settings") { SettingsScreen(language, { language = it }) }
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
        "English" to "Creation reading note: God brings order and light out of darkness across heaven and earth. (Genesis 1 summary)",
        "Tagalog" to "Buod ng paglikha: Nilalang ng Diyos ang langit at lupa at nagdala ng liwanag. (Buod ng Genesis 1)",
        "Cebuano" to "Katingbanan sa paglalang: Gibuhat sa Dios ang langit ug yuta ug naghatag og kahayag. (Katingbanan sa Genesis 1)",
        "Latin" to "Argumentum creationis: Deus caelum et terram condidit et lucem fecit. (Summarium Genesis 1)"
    )
    val text = passages[language] ?: passages.getValue("English")
    Page("The Holy Bible", "Choose a language and listen to the reading.") {
        LanguagePicker(language, setLanguage)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Genesis 1 • Overview", color = Gold, fontWeight = FontWeight.Bold)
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
        Text("Bible content note", fontWeight = FontWeight.Bold, color = Forest)
        Text(
            "This build uses short placeholder summaries. Load your licensed public-domain scripture text for full reading, and verify installed device TTS voices for each language."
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
    schedulePrayerAt: (Int, Int, Int, String, String, String) -> Boolean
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
                body = "Daily Rosary devotion: pause to reflect on the mysteries of faith and ask for peace and guidance."
            ),
            PrayerItem(
                id = 102,
                title = "Angelus Prayer",
                defaultHour = 12,
                defaultMinute = 0,
                body = "Angelus devotion: remember the incarnation and ask for grace to follow God's will throughout the day."
            ),
            PrayerItem(
                id = 103,
                title = "3 O'Clock Prayer",
                defaultHour = 15,
                defaultMinute = 0,
                body = "Three o'clock devotion: take a quiet moment to remember Christ's mercy and pray for the world."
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

    fun activateAlarm(prayer: PrayerItem, hour: Int, minute: Int) {
        prefs.edit()
            .putInt("hour_${prayer.id}", hour)
            .putInt("minute_${prayer.id}", minute)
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

    Page("Catholic Prayers", "Default times are set—change any time and auto-play when it rings.") {
        prayers.forEach { prayer ->
            val (hour, minute) = savedTimes[prayer.id] ?: (prayer.defaultHour to prayer.defaultMinute)
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(prayer.title, fontSize = 20.sp, color = Forest, fontWeight = FontWeight.Bold)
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
            "Tap Time to pick a custom alarm time, or Set Alarm to schedule the displayed default/custom time with auto-play in $language."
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
