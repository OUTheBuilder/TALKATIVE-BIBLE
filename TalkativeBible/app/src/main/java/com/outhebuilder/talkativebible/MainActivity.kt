package com.outhebuilder.talkativebible

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import java.util.Locale

private val Forest = Color(0xFF174C3C)
private val Mint = Color(0xFFE8F3EC)
private val Gold = Color(0xFFC49A45)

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
            TalkativeBibleApp(::speak, ::stopSpeech)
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
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun TalkativeBibleApp(speak: (String, String) -> Unit, stop: () -> Unit) {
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
                composable("prayers") { PrayerScreen(speak, stop, language) }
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
                    "Read today's Gospel, listen to the passage, and take a moment for reflection.",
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
        "English" to "In the beginning God created heaven, and earth. And the earth was void and empty, and darkness was upon the face of the deep; and the spirit of God moved over the waters. (Genesis 1:1-2, Douay-Rheims excerpt)",
        "Tagalog" to "Nang pasimula ay nilikha ng Diyos ang langit at ang lupa. (Genesis 1:1, sample text)",
        "Cebuano" to "Sa sinugdan gibuhat sa Dios ang langit ug ang yuta. (Genesis 1:1, sample text)",
        "Latin" to "In principio creavit Deus caelum et terram. (Genesis 1:1, Vulgata)"
    )
    val text = passages[language] ?: passages.getValue("English")
    Page("The Holy Bible", "Choose a language and listen to the reading.") {
        LanguagePicker(language, setLanguage)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Genesis 1:1–2", color = Gold, fontWeight = FontWeight.Bold)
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
            "This starter build contains sample passages only. Import a complete, properly licensed public-domain Bible dataset before publishing the full Bible reader. Text-to-speech voice availability depends on the Android device and installed language data."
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

@Composable
private fun PrayerScreen(speak: (String, String) -> Unit, stop: () -> Unit, language: String) {
    val prayers = listOf(
        "Daily Rosary" to "In the name of the Father, and of the Son, and of the Holy Spirit. Amen. Our Father, who art in heaven, hallowed be thy name...",
        "Angelus Prayer" to "The Angel of the Lord declared unto Mary. And she conceived of the Holy Spirit. Hail Mary, full of grace...",
        "3 O'Clock Prayer" to "You expired, Jesus, but the source of life gushed forth for souls, and the ocean of mercy opened up for the whole world..."
    )
    Page("Catholic Prayers", "Listen, pray, and meditate.") {
        prayers.forEach { (name, body) ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(name, fontSize = 20.sp, color = Forest, fontWeight = FontWeight.Bold)
                    Text(body)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { speak(body, language) }) {
                            Icon(Icons.Default.PlayArrow, null)
                            Text(" Play")
                        }
                        OutlinedButton(onClick = stop) {
                            Text("Stop")
                        }
                    }
                }
            }
        }
        Text(
            "Prayer scheduling is prepared as a follow-up integration; configure notification permission and exact alarm behavior for the target Android version before release."
        )
    }
}

@Composable
private fun SettingsScreen(language: String, setLanguage: (String) -> Unit) {
    Page("Settings", "Make the app comfortable and accessible.") {
        Text("Default reading language", fontWeight = FontWeight.Bold, color = Forest)
        LanguagePicker(language, setLanguage)
        Text("Accessibility", fontWeight = FontWeight.Bold, color = Forest)
        Text(
            "Use Android TalkBack, system font scaling, and device text-to-speech language packs. Keep controls large and clearly labelled."
        )
        Text("About", fontWeight = FontWeight.Bold, color = Forest)
        Text("Talkative Bible • Version 1.0.0")
    }
}
