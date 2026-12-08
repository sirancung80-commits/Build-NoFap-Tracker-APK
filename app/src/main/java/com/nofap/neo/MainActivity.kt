@file:OptIn(ExperimentalMaterial3Api::class)

package com.nofap.neo

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.sin
import kotlin.random.Random

data class Milestone(
    val days: Int,
    val title: String,
    val description: String
)

data class JournalEntry(
    val id: Long,
    val date: String,
    val mood: String,
    val note: String
)

data class NeoRank(
    val name: String,
    val minDays: Int,
    val badgeColor: Color
)

class DailyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("nofap_neo_prefs", Context.MODE_PRIVATE)
        val startTime = prefs.getLong("start_time", System.currentTimeMillis())
        val elapsedDays = ((System.currentTimeMillis() - startTime).coerceAtLeast(0L) / 86_400_000L).toInt()

        sendReminderNotification(
            applicationContext,
            "NoFap Neo • Hari ke-$elapsedDays",
            "Pertahankan kendali dirimu hari ini. Buka aplikasi untuk mencatat progres."
        )
        return Result.success()
    }
}

fun sendReminderNotification(context: Context, title: String, message: String) {
    val channelId = "nofap_neo_daily"
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            channelId,
            "Pengingat Harian NoFap Neo",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
    }

    val notification = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title)
        .setContentText(message)
        .setAutoCancel(true)
        .build()

    manager.notify(1001, notification)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkColors = darkColorScheme(
                primary = Color(0xFF38BDF8),
                secondary = Color(0xFF34D399),
                tertiary = Color(0xFFFBBF24),
                background = Color(0xFF090E1A),
                surface = Color(0xFF151F32),
                onPrimary = Color(0xFF090E1A),
                onBackground = Color(0xFFF8FAFC),
                onSurface = Color(0xFFF1F5F9)
            )
            MaterialTheme(colorScheme = darkColors) {
                NoFapNeoRoot()
            }
        }
    }
}

@Composable
fun NoFapNeoLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Perisai Luar
        val shieldPath = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.24f)
            lineTo(w * 0.88f, h * 0.52f)
            cubicTo(w * 0.88f, h * 0.76f, w * 0.72f, h * 0.90f, w * 0.5f, h * 0.96f)
            cubicTo(w * 0.28f, h * 0.90f, w * 0.12f, h * 0.76f, w * 0.12f, h * 0.52f)
            lineTo(w * 0.12f, h * 0.24f)
            close()
        }
        drawPath(
            path = shieldPath,
            brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7)))
        )

        // Inti Perisai Gelap
        val innerShield = Path().apply {
            moveTo(w * 0.5f, h * 0.14f)
            lineTo(w * 0.82f, h * 0.28f)
            lineTo(w * 0.82f, h * 0.51f)
            cubicTo(w * 0.82f, h * 0.72f, w * 0.68f, h * 0.84f, w * 0.5f, h * 0.89f)
            cubicTo(w * 0.32f, h * 0.84f, w * 0.18f, h * 0.72f, w * 0.18f, h * 0.51f)
            lineTo(w * 0.18f, h * 0.28f)
            close()
        }
        drawPath(path = innerShield, color = Color(0xFF0F172A))

        // Api Kebangkitan di Tengah
        val flamePath = Path().apply {
            moveTo(w * 0.5f, h * 0.23f)
            cubicTo(w * 0.62f, h * 0.35f, w * 0.68f, h * 0.45f, w * 0.65f, h * 0.56f)
            cubicTo(w * 0.62f, h * 0.64f, w * 0.56f, h * 0.68f, w * 0.5f, h * 0.68f)
            cubicTo(w * 0.44f, h * 0.68f, w * 0.38f, h * 0.64f, w * 0.35f, h * 0.56f)
            cubicTo(w * 0.32f, h * 0.45f, w * 0.40f, h * 0.36f, w * 0.5f, h * 0.23f)
            close()
        }
        drawPath(
            path = flamePath,
            brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFF38BDF8)))
        )

        // Rantai Terputus Kiri & Kanan
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(w * 0.28f, h * 0.72f),
            end = Offset(w * 0.42f, h * 0.72f),
            strokeWidth = w * 0.05f
        )
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(w * 0.58f, h * 0.72f),
            end = Offset(w * 0.72f, h * 0.72f),
            strokeWidth = w * 0.05f
        )
        drawCircle(
            color = Color(0xFF34D399),
            radius = w * 0.045f,
            center = Offset(w * 0.5f, h * 0.72f)
        )
    }
}

@Composable
fun NoFapNeoRoot() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("nofap_neo_prefs", Context.MODE_PRIVATE) }

    var savedPin by remember { mutableStateOf(prefs.getString("app_pin", "") ?: "") }
    var isUnlocked by remember { mutableStateOf(savedPin.isEmpty()) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    if (!isUnlocked && savedPin.isNotEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090E1A))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            NoFapNeoLogo(modifier = Modifier.size(84.dp))
            Spacer(Modifier.height(16.dp))
            Text("NoFap Neo Terkunci", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text("Masukkan PIN 4 digit untuk membuka progresmu", color = Color(0xFF94A3B8), fontSize = 13.sp)
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = {
                    if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                        pinInput = it
                        pinError = false
                        if (it == savedPin) {
                            isUnlocked = true
                        } else if (it.length == 4) {
                            pinError = true
                        }
                    }
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                placeholder = { Text("••••") }
            )
            if (pinError) {
                Spacer(Modifier.height(8.dp))
                Text("PIN salah, coba lagi.", color = Color(0xFFF87171), fontSize = 13.sp)
            }
        }
    } else {
        NoFapNeoApp(
            savedPin = savedPin,
            onUpdatePin = { newPin ->
                savedPin = newPin
                prefs.edit().putString("app_pin", newPin).apply()
            }
        )
    }
}

@Composable
fun NoFapNeoApp(
    savedPin: String,
    onUpdatePin: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("nofap_neo_prefs", Context.MODE_PRIVATE) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var startTime by remember {
        val saved = prefs.getLong("start_time", 0L)
        if (saved == 0L) {
            val now = System.currentTimeMillis()
            prefs.edit().putLong("start_time", now).apply()
            mutableLongStateOf(now)
        } else {
            mutableLongStateOf(saved)
        }
    }
    var bestStreakMs by remember { mutableLongStateOf(prefs.getLong("best_streak", 0L)) }
    var resetCount by remember { mutableIntStateOf(prefs.getInt("reset_count", 0)) }
    var reminderEnabled by remember { mutableStateOf(prefs.getBoolean("daily_reminder", true)) }
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedTab by remember { mutableIntStateOf(0) }

    var journals by remember {
        mutableStateOf(loadJournals(prefs.getString("journals", "[]") ?: "[]"))
    }

    LaunchedEffect(reminderEnabled) {
        val workManager = WorkManager.getInstance(context)
        if (reminderEnabled) {
            val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS).build()
            workManager.enqueueUniquePeriodicWork(
                "nofap_neo_daily_work",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } else {
            workManager.cancelUniqueWork("nofap_neo_daily_work")
        }
    }

    LaunchedEffect(startTime) {
        while (true) {
            currentTime = System.currentTimeMillis()
            val elapsed = (currentTime - startTime).coerceAtLeast(0L)
            if (elapsed > bestStreakMs) {
                bestStreakMs = elapsed
                prefs.edit().putLong("best_streak", bestStreakMs).apply()
            }
            delay(1000L)
        }
    }

    val elapsedMs = (currentTime - startTime).coerceAtLeast(0L)
    val elapsedDays = (elapsedMs / 86_400_000L).toInt()
    val currentRank = getRankForDays(elapsedDays)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NoFapNeoLogo(modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("NoFap Neo", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Text(
                                "Rank: ${currentRank.name}",
                                fontSize = 11.sp,
                                color = currentRank.badgeColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF090E1A),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0F172A)) {
                val items = listOf(
                    Triple("Status", Icons.Rounded.LocalFireDepartment, 0),
                    Triple("Darurat", Icons.Rounded.SelfImprovement, 1),
                    Triple("Target", Icons.Rounded.EmojiEvents, 2),
                    Triple("Jurnal", Icons.Rounded.EditNote, 3),
                    Triple("Neo", Icons.Rounded.Security, 4)
                )
                items.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090E1A))
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> StatusScreen(
                    elapsedMs = elapsedMs,
                    bestStreakMs = bestStreakMs,
                    resetCount = resetCount,
                    rank = currentRank,
                    onReset = { triggerReason ->
                        val now = System.currentTimeMillis()
                        startTime = now
                        resetCount += 1
                        prefs.edit()
                            .putLong("start_time", now)
                            .putInt("reset_count", resetCount)
                            .apply()

                        if (triggerReason.isNotBlank()) {
                            val newEntry = JournalEntry(
                                id = now,
                                date = formatDate(now),
                                mood = "Evaluasi Reset",
                                note = "Pemicu: $triggerReason"
                            )
                            val updated = listOf(newEntry) + journals
                            journals = updated
                            prefs.edit().putString("journals", saveJournals(updated)).apply()
                        }
                    }
                )
                1 -> PanicScreen()
                2 -> MilestoneScreen(elapsedDays = elapsedDays)
                3 -> JournalScreen(
                    journals = journals,
                    onAddJournal = { mood, note ->
                        val now = System.currentTimeMillis()
                        val updated = listOf(
                            JournalEntry(now, formatDate(now), mood, note)
                        ) + journals
                        journals = updated
                        prefs.edit().putString("journals", saveJournals(updated)).apply()
                    },
                    onDeleteJournal = { id ->
                        val updated = journals.filterNot { it.id == id }
                        journals = updated
                        prefs.edit().putString("journals", saveJournals(updated)).apply()
                    }
                )
                4 -> NeoSettingsScreen(
                    elapsedDays = elapsedDays,
                    bestStreakDays = (bestStreakMs / 86_400_000L).toInt(),
                    resetCount = resetCount,
                    journals = journals,
                    reminderEnabled = reminderEnabled,
                    onToggleReminder = { enabled ->
                        reminderEnabled = enabled
                        prefs.edit().putBoolean("daily_reminder", enabled).apply()
                    },
                    savedPin = savedPin,
                    onUpdatePin = onUpdatePin
                )
            }
        }
    }
}

fun getRankForDays(days: Int): NeoRank {
    return when {
        days >= 90 -> NeoRank("Neo Ascendant", 90, Color(0xFFFBBF24))
        days >= 60 -> NeoRank("Legend", 60, Color(0xFFA78BFA))
        days >= 30 -> NeoRank("Master", 30, Color(0xFF34D399))
        days >= 14 -> NeoRank("Guardian", 14, Color(0xFF38BDF8))
        days >= 7 -> NeoRank("Warrior", 7, Color(0xFF60A5FA))
        days >= 3 -> NeoRank("Initiate", 3, Color(0xFF2DD4BF))
        else -> NeoRank("Novice", 0, Color(0xFF94A3B8))
    }
}

@Composable
fun StatusScreen(
    elapsedMs: Long,
    bestStreakMs: Long,
    resetCount: Int,
    rank: NeoRank,
    onReset: (String) -> Unit
) {
    val totalSeconds = elapsedMs / 1000
    val days = totalSeconds / 86400
    val hours = (totalSeconds % 86400) / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    val nextTargetDays = when {
        days < 1 -> 1
        days < 3 -> 3
        days < 7 -> 7
        days < 14 -> 14
        days < 30 -> 30
        days < 60 -> 60
        days < 90 -> 90
        else -> 365
    }
    val progress = (elapsedMs.toFloat() / (nextTargetDays * 86_400_000f)).coerceIn(0f, 1f)

    val quotes = remember {
        listOf(
            "Disiplin adalah memilih antara apa yang kamu inginkan sekarang dan apa yang paling kamu inginkan dalam hidup.",
            "Kendali atas pikiran adalah kekuatan sejati. Satu hari bersih adalah satu kemenangan nyata.",
            "Dorongan hanya gelombang sementara; kamu adalah lautan yang tetap tenang.",
            "Fokus pada membangun versi terbaik dirimu, bukan memuaskan impuls sesaat."
        )
    }
    var quoteIndex by remember { mutableIntStateOf((days % quotes.size).toInt()) }
    var showResetDialog by remember { mutableStateOf(false) }
    var triggerInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Kartu Utama Timer
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151F32))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                        )
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = rank.badgeColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        "PANGKAT: ${rank.name.uppercase()}",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = rank.badgeColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    "$days Hari",
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TimeBox(hours, "Jam")
                    TimeBox(minutes, "Menit")
                    TimeBox(seconds, "Detik")
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Target Berikutnya: $nextTargetDays Hari", fontSize = 12.sp, color = Color(0xFF94A3B8))
                    Text("${(progress * 100).toInt()}%", fontSize = 12.sp, color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape),
                    color = Color(0xFF34D399),
                    trackColor = Color(0xFF334155)
                )
            }
        }

        // Statistik Ringkas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                modifier = Modifier.weight(1f),
                title = "Rekor Terlama",
                value = "${bestStreakMs / 86_400_000L} Hari",
                accent = Color(0xFFFBBF24)
            )
            StatCard(
                modifier = Modifier.weight(1f),
                title = "Total Reset",
                value = "$resetCount Kali",
                accent = Color(0xFFF87171)
            )
        }

        // Kartu Motivasi Harian
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { quoteIndex = (quoteIndex + 1) % quotes.size },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151F32))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pengingat Mental (Ketuk untuk ganti)", fontSize = 11.sp, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "\"${quotes[quoteIndex]}\"",
                    fontSize = 13.sp,
                    fontStyle = FontStyle.Italic,
                    color = Color(0xFFE2E8F0)
                )
            }
        }

        OutlinedButton(
            onClick = { showResetDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171))
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Reset Streak (Relapse)", fontWeight = FontWeight.SemiBold)
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Timer NoFap Neo?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Catat pemicu utama agar sistem dapat menganalisis pola kelemahanmu:")
                    OutlinedTextField(
                        value = triggerInput,
                        onValueChange = { triggerInput = it },
                        placeholder = { Text("Contoh: Begadang, bosan, media sosial...") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReset(triggerInput)
                        triggerInput = ""
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Konfirmasi Reset", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun TimeBox(value: Long, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(Color(0xFF334155).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            String.format(Locale.US, "%02d", value),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(label, fontSize = 11.sp, color = Color(0xFF94A3B8))
    }
}

@Composable
fun StatCard(modifier: Modifier, title: String, value: String, accent: Color) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151F32))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontSize = 12.sp, color = Color(0xFF94A3B8))
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
fun PanicScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isBreathing by remember { mutableStateOf(false) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var audioMode by remember { mutableIntStateOf(0) } // 0 = Brown Noise, 1 = 432Hz Calm Tone
    var phaseText by remember { mutableStateOf("Aktifkan latihan napas atau suara terapi di bawah") }

    // Generator Audio Terapi Offline Real-Time (Kompatibel Android 5 - 16)
    DisposableEffect(isAudioPlaying, audioMode) {
        val job = if (isAudioPlaying) {
            scope.launch(Dispatchers.Default) {
                val sampleRate = 22050
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                val track = AudioTrack(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    minBuf,
                    AudioTrack.MODE_STREAM,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )

                val buffer = ShortArray(minBuf / 2)
                var lastOut = 0.0
                var phase = 0.0
                track.play()

                try {
                    while (isActive) {
                        for (i in buffer.indices) {
                            val sample = if (audioMode == 0) {
                                // Brown Noise (Suara Hujan / Air Terjun Dalam)
                                val white = Random.nextDouble(-1.0, 1.0)
                                lastOut = (lastOut + (0.04 * white)) / 1.04
                                (lastOut * 14000.0).coerceIn(-32000.0, 32000.0)
                            } else {
                                // 432Hz + 108Hz Harmonic Calm Hum
                                phase += 2.0 * Math.PI * 216.0 / sampleRate
                                val wave = 0.6 * sin(phase) + 0.4 * sin(phase * 0.5)
                                (wave * 7000.0)
                            }
                            buffer[i] = sample.toInt().toShort()
                        }
                        track.write(buffer, 0, buffer.size)
                    }
                } finally {
                    try {
                        track.stop()
                        track.release()
                    } catch (_: Exception) { }
                }
            }
        } else null

        onDispose {
            job?.cancel()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "breath")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = if (isBreathing) 1.25f else 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "circleScale"
    )

    LaunchedEffect(isBreathing) {
        if (!isBreathing) {
            phaseText = "Aktifkan latihan napas atau suara terapi di bawah"
            return@LaunchedEffect
        }
        while (isBreathing) {
            triggerShortHaptic(context)
            phaseText = "Tarik Napas Perlahan (4 detik)..."
            delay(4000)
            triggerShortHaptic(context)
            phaseText = "Tahan Napas (4 detik)..."
            delay(4000)
            triggerShortHaptic(context)
            phaseText = "Hembuskan Perlahan (4 detik)..."
            delay(4000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Mode Darurat (Urge Surfing)",
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            "Gelombang dorongan hanya bertahan 10–15 menit. Tenangkan sistem sarafmu sekarang.",
            textAlign = TextAlign.Center,
            color = Color(0xFF94A3B8),
            fontSize = 13.sp
        )

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(190.dp)) {
            Box(
                modifier = Modifier
                    .size(145.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8).copy(alpha = 0.25f))
            )
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (isBreathing) "FOKUS" else "SIAP",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF090E1A)
                )
            }
        }

        Text(
            phaseText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF34D399),
            textAlign = TextAlign.Center
        )

        // Kartu Terapi Audio Offline
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151F32)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF38BDF8))
                    Spacer(Modifier.width(8.dp))
                    Text("Audio Terapi Fokus (Offline)", fontWeight = FontWeight.Bold, color = Color.White)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = audioMode == 0,
                        onClick = { audioMode = 0 },
                        label = { Text("Brown Noise (Hujan)") }
                    )
                    FilterChip(
                        selected = audioMode == 1,
                        onClick = { audioMode = 1 },
                        label = { Text("Frekuensi Tenang") }
                    )
                }
                OutlinedButton(
                    onClick = { isAudioPlaying = !isAudioPlaying },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        if (isAudioPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAudioPlaying) "Matikan Suara Terapi" else "Putar Suara Terapi")
                }
            }
        }

        Button(
            onClick = { isBreathing = !isBreathing },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                if (isBreathing) "Hentikan Latihan Napas" else "Mulai Latihan Pernapasan",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Suppress("DEPRECATION")
fun triggerShortHaptic(context: Context) {
    try {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(45)
        }
    } catch (_: Exception) { }
}

@Composable
fun MilestoneScreen(elapsedDays: Int) {
    val milestones = listOf(
        Milestone(1, "Langkah Pertama (24 Jam)", "Memutus siklus impuls otomatis hari pertama."),
        Milestone(3, "Puncak Godaan Awal", "Reseptor dopamin mulai beradaptasi dengan stimulasi normal."),
        Milestone(7, "1 Minggu — Rank Warrior", "Energi fisik lebih stabil dan kepercayaan diri meningkat."),
        Milestone(14, "2 Minggu — Rank Guardian", "Kabut otak (brain fog) berkurang, kualitas tidur membaik."),
        Milestone(30, "1 Bulan — Rank Master", "Jalur kebiasaan baru terbentuk kuat di korteks prefrontal."),
        Milestone(60, "2 Bulan — Rank Legend", "Stabilitas emosi dan fokus berada pada tingkat tinggi."),
        Milestone(90, "90 Hari — Neo Ascendant", "Reboot penuh selesai. Kendali diri sepenuhnya di tanganmu.")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(milestones) { item ->
            val unlocked = elapsedDays >= item.days
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (unlocked) Color(0xFF151F32) else Color(0xFF0F172A)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (unlocked) Color(0xFF34D399) else Color(0xFF64748B),
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Hari ke-${item.days}: ${item.title}",
                            fontWeight = FontWeight.Bold,
                            color = if (unlocked) Color.White else Color(0xFF94A3B8)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(item.description, fontSize = 13.sp, color = Color(0xFF94A3B8))
                    }
                }
            }
        }
    }
}

@Composable
fun JournalScreen(
    journals: List<JournalEntry>,
    onAddJournal: (String, String) -> Unit,
    onDeleteJournal: (Long) -> Unit
) {
    var noteText by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("Terkendali") }
    val moods = listOf("Terkendali", "Fokus", "Lelah", "Godaan Berat")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151F32)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Jurnal Harian NoFap Neo", fontWeight = FontWeight.Bold, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    moods.forEach { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = mood },
                            label = { Text(mood, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Catat kondisi mental atau pemicu hari ini...") }
                )
                Button(
                    onClick = {
                        if (noteText.isNotBlank()) {
                            onAddJournal(selectedMood, noteText.trim())
                            noteText = ""
                        }
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Simpan Catatan")
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(journals, key = { it.id }) { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF151F32)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${entry.date} • ${entry.mood}",
                                fontSize = 12.sp,
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(entry.note, color = Color.White, fontSize = 14.sp)
                        }
                        IconButton(onClick = { onDeleteJournal(entry.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = Color(0xFF94A3B8))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NeoSettingsScreen(
    elapsedDays: Int,
    bestStreakDays: Int,
    resetCount: Int,
    journals: List<JournalEntry>,
    reminderEnabled: Boolean,
    onToggleReminder: (Boolean) -> Unit,
    savedPin: String,
    onUpdatePin: (String) -> Unit
) {
    var newPinInput by remember { mutableStateOf(savedPin) }
    var pinStatusMsg by remember { mutableStateOf("") }

    val triggerCount = journals.count { it.mood == "Evaluasi Reset" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Kartu Identitas & Ringkasan Analisis
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151F32)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NoFapNeoLogo(modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(10.dp))
                Text("NoFap Neo v2.0", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Kompatibel Android 5.0 – Android 16", fontSize = 12.sp, color = Color(0xFF38BDF8))
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFF334155))
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$elapsedDays", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                        Text("Hari Aktif", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$bestStreakDays", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFFFBBF24))
                        Text("Rekor", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$triggerCount / $resetCount", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF34D399))
                        Text("Pemicu Tercatat", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                }
            }
        }

        // Pengaturan Kunci Privasi PIN
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151F32)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kunci Privasi PIN (App Lock)", fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    "Isi 4 digit angka untuk mengunci aplikasi saat dibuka, atau kosongkan untuk menonaktifkan kunci.",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = {
                        if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                            newPinInput = it
                            pinStatusMsg = ""
                        }
                    },
                    placeholder = { Text("Contoh: 1234") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (newPinInput.isEmpty() || newPinInput.length == 4) {
                            onUpdatePin(newPinInput)
                            pinStatusMsg = if (newPinInput.isEmpty()) "Kunci PIN dinonaktifkan." else "Kunci PIN 4 digit disimpan!"
                        } else {
                            pinStatusMsg = "PIN harus tepat 4 digit angka."
                        }
                    }
                ) {
                    Text("Simpan Pengaturan PIN")
                }
                if (pinStatusMsg.isNotEmpty()) {
                    Text(pinStatusMsg, fontSize = 12.sp, color = Color(0xFF34D399))
                }
            }
        }

        // Pengaturan Pengingat Harian
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151F32)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pengingat Motivasi Harian", fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Kirim notifikasi check-in otomatis setiap 24 jam", fontSize = 12.sp, color = Color(0xFF94A3B8))
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = onToggleReminder
                )
            }
        }
    }
}

fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun saveJournals(list: List<JournalEntry>): String {
    val arr = JSONArray()
    list.forEach {
        val obj = JSONObject()
        obj.put("id", it.id)
        obj.put("date", it.date)
        obj.put("mood", it.mood)
        obj.put("note", it.note)
        arr.put(obj)
    }
    return arr.toString()
}

fun loadJournals(json: String): List<JournalEntry> {
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            JournalEntry(
                id = obj.getLong("id"),
                date = obj.getString("date"),
                mood = obj.getString("mood"),
                note = obj.getString("note")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
