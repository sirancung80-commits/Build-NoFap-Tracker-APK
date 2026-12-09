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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
    val dateKey: String,
    val dateDisplay: String,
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
            "Waktunya check-in di kalender dan jaga streak tetap hijau!"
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
                background = Color(0xFF070B14),
                surface = Color(0xFF111827),
                onPrimary = Color(0xFF070B14),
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
                .background(Color(0xFF070B14))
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
    var bonusXp by remember { mutableIntStateOf(prefs.getInt("bonus_xp", 0)) }
    var reminderEnabled by remember { mutableStateOf(prefs.getBoolean("daily_reminder", true)) }
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedTab by remember { mutableIntStateOf(0) }

    var journals by remember {
        mutableStateOf(loadJournals(prefs.getString("journals", "[]") ?: "[]"))
    }

    var checkedInDates by remember {
        mutableStateOf(prefs.getStringSet("checked_in_dates", emptySet())?.toSet() ?: emptySet())
    }
    var relapseDates by remember {
        mutableStateOf(prefs.getStringSet("relapse_dates", emptySet())?.toSet() ?: emptySet())
    }
    var panicCompletedToday by remember {
        val today = getDateKey(System.currentTimeMillis())
        mutableStateOf(prefs.getString("panic_done_date", "") == today)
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

    val totalXp = (elapsedDays * 100) + (checkedInDates.size * 50) + (journals.size * 30) + bonusXp
    val currentLevel = (totalXp / 250) + 1
    val levelProgress = (totalXp % 250) / 250f

    val todayKey = getDateKey(currentTime)
    val isCheckedInToday = checkedInDates.contains(todayKey)
    val hasJournaledToday = journals.any { it.dateKey == todayKey }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NoFapNeoLogo(modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("NoFap Neo", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF38BDF8).copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        "LVL $currentLevel",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF38BDF8)
                                    )
                                }
                            }
                            Text(
                                "Rank: ${currentRank.name} • $totalXp XP",
                                fontSize = 11.sp,
                                color = currentRank.badgeColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF070B14),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0D1322)) {
                val items = listOf(
                    Triple("Status", Icons.Rounded.LocalFireDepartment, 0),
                    Triple("Kalender", Icons.Rounded.CalendarMonth, 1),
                    Triple("Darurat", Icons.Rounded.SelfImprovement, 2),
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
                .background(Color(0xFF070B14))
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> StatusScreen(
                    elapsedMs = elapsedMs,
                    bestStreakMs = bestStreakMs,
                    resetCount = resetCount,
                    rank = currentRank,
                    level = currentLevel,
                    levelProgress = levelProgress,
                    isCheckedInToday = isCheckedInToday,
                    hasJournaledToday = hasJournaledToday,
                    panicCompletedToday = panicCompletedToday,
                    onQuickCheckIn = {
                        if (!isCheckedInToday) {
                            val updated = checkedInDates + todayKey
                            checkedInDates = updated
                            prefs.edit().putStringSet("checked_in_dates", updated).apply()
                            triggerShortHaptic(context)
                        }
                    },
                    onNavigateTab = { selectedTab = it },
                    onReset = { triggerReason ->
                        val now = System.currentTimeMillis()
                        val dKey = getDateKey(now)
                        startTime = now
                        resetCount += 1
                        val updatedRelapses = relapseDates + dKey
                        relapseDates = updatedRelapses
                        prefs.edit()
                            .putLong("start_time", now)
                            .putInt("reset_count", resetCount)
                            .putStringSet("relapse_dates", updatedRelapses)
                            .apply()

                        val noteText = if (triggerReason.isNotBlank()) "Pemicu: $triggerReason" else "Reset tercatat di sistem."
                        val newEntry = JournalEntry(
                            id = now,
                            dateKey = dKey,
                            dateDisplay = formatDate(now),
                            mood = "Evaluasi Reset",
                            note = noteText
                        )
                        val updated = listOf(newEntry) + journals
                        journals = updated
                        prefs.edit().putString("journals", saveJournals(updated)).apply()
                    }
                )
                1 -> CalendarScreen(
                    startTime = startTime,
                    currentTime = currentTime,
                    checkedInDates = checkedInDates,
                    relapseDates = relapseDates,
                    journals = journals,
                    onToggleCheckIn = { dateKey ->
                        val updated = if (checkedInDates.contains(dateKey)) {
                            checkedInDates - dateKey
                        } else {
                            checkedInDates + dateKey
                        }
                        checkedInDates = updated
                        prefs.edit().putStringSet("checked_in_dates", updated).apply()
                        triggerShortHaptic(context)
                    }
                )
                2 -> PanicScreen(
                    onExerciseComplete = {
                        if (!panicCompletedToday) {
                            panicCompletedToday = true
                            bonusXp += 40
                            prefs.edit()
                                .putString("panic_done_date", todayKey)
                                .putInt("bonus_xp", bonusXp)
                                .apply()
                        }
                    }
                )
                3 -> JournalScreen(
                    journals = journals,
                    onAddJournal = { mood, note ->
                        val now = System.currentTimeMillis()
                        val dKey = getDateKey(now)
                        val updated = listOf(
                            JournalEntry(now, dKey, formatDate(now), mood, note)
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
                    onUpdatePin = onUpdatePin,
                    onAdjustStartDays = { daysAgo ->
                        val newStart = System.currentTimeMillis() - (daysAgo.coerceAtLeast(0) * 86_400_000L)
                        startTime = newStart
                        val newChecks = checkedInDates.toMutableSet()
                        for (i in 0..daysAgo) {
                            newChecks.add(getDateKey(System.currentTimeMillis() - (i * 86_400_000L)))
                        }
                        checkedInDates = newChecks
                        prefs.edit()
                            .putLong("start_time", newStart)
                            .putStringSet("checked_in_dates", newChecks)
                            .apply()
                    }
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
    level: Int,
    levelProgress: Float,
    isCheckedInToday: Boolean,
    hasJournaledToday: Boolean,
    panicCompletedToday: Boolean,
    onQuickCheckIn: () -> Unit,
    onNavigateTab: (Int) -> Unit,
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
        // Kartu Utama Timer dengan Cincin Progres
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF17223B), Color(0xFF0D1322))
                        )
                    )
                    .padding(20.dp),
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

                Spacer(Modifier.height(16.dp))

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(165.dp)) {
                    CircularProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.fillMaxSize(),
                        color = Color(0xFF1E293B),
                        strokeWidth = 10.dp
                    )
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        color = Color(0xFF34D399),
                        strokeWidth = 10.dp
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$days",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            "HARI BERSIH",
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = Color(0xFF94A3B8),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TimeBox(hours, "Jam")
                    TimeBox(minutes, "Menit")
                    TimeBox(seconds, "Detik")
                }
                Spacer(Modifier.height(16.dp))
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
                        .height(8.dp)
                        .clip(CircleShape),
                    color = Color(0xFF34D399),
                    trackColor = Color(0xFF1E293B)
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
                title = "Level Disiplin",
                value = "Level $level (${(levelProgress * 100).toInt()}%)",
                accent = Color(0xFF38BDF8)
            )
        }

        // Misi Harian (Daily Quests)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFFFBBF24))
                    Spacer(Modifier.width(6.dp))
                    Text("Misi Harian (+XP)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                }

                QuestRow(
                    title = "Check-In Kalender Hari Ini (+50 XP)",
                    completed = isCheckedInToday,
                    onClick = onQuickCheckIn
                )
                QuestRow(
                    title = "Tulis 1 Catatan Jurnal (+30 XP)",
                    completed = hasJournaledToday,
                    onClick = { onNavigateTab(3) }
                )
                QuestRow(
                    title = "Latihan Fokus / Napas 1 Siklus (+40 XP)",
                    completed = panicCompletedToday,
                    onClick = { onNavigateTab(2) }
                )
            }
        }

        // Meteran Pemulihan Tubuh & Otak
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pemulihan Biologis Real-Time", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                RecoveryBar("Stabilitas Reseptor Dopamin", (elapsedMs / (14f * 86_400_000f)).coerceIn(0f, 1f), Color(0xFF38BDF8))
                RecoveryBar("Energi Fisik & Kualitas Tidur", (elapsedMs / (21f * 86_400_000f)).coerceIn(0f, 1f), Color(0xFF34D399))
                RecoveryBar("Kejernihan Fokus (Brain Fog)", (elapsedMs / (30f * 86_400_000f)).coerceIn(0f, 1f), Color(0xFFA78BFA))
                RecoveryBar("Reboot Kebiasaan Baru (90 Hari)", (elapsedMs / (90f * 86_400_000f)).coerceIn(0f, 1f), Color(0xFFFBBF24))
            }
        }

        // Kartu Motivasi Harian
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { quoteIndex = (quoteIndex + 1) % quotes.size },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))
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
            Text("Reset Streak ($resetCount Kali Relapse)", fontWeight = FontWeight.SemiBold)
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Timer NoFap Neo?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tanggal hari ini akan ditandai merah di kalender. Catat pemicunya agar bisa dievaluasi:")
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
fun QuestRow(title: String, completed: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1A2234))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (completed) Color(0xFF34D399) else Color(0xFF64748B),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 13.sp,
            color = if (completed) Color(0xFF94A3B8) else Color.White,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun RecoveryBar(label: String, progress: Float, barColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = Color(0xFFCBD5E1))
            Text("${(progress * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = barColor)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape),
            color = barColor,
            trackColor = Color(0xFF1E293B)
        )
    }
}

@Composable
fun CalendarScreen(
    startTime: Long,
    currentTime: Long,
    checkedInDates: Set<String>,
    relapseDates: Set<String>,
    journals: List<JournalEntry>,
    onToggleCheckIn: (String) -> Unit
) {
    val initCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var selectedDateKey by remember { mutableStateOf(getDateKey(currentTime)) }

    val todayKey = getDateKey(currentTime)
    val startDayStartMs = getStartOfDayMs(startTime)
    val todayEndMs = getEndOfDayMs(currentTime)

    val monthNames = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    val dayHeaders = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")

    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, displayYear)
        set(Calendar.MONTH, displayMonth)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Minggu
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Kartu Kalender Bulanan
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header Navigasi Bulan
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (displayMonth == 0) {
                            displayMonth = 11
                            displayYear -= 1
                        } else {
                            displayMonth -= 1
                        }
                    }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan Sebelumnya", tint = Color.White)
                    }

                    Text(
                        "${monthNames[displayMonth]} $displayYear",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    IconButton(onClick = {
                        if (displayMonth == 11) {
                            displayMonth = 0
                            displayYear += 1
                        } else {
                            displayMonth += 1
                        }
                    }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan Berikutnya", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Nama Hari
                Row(modifier = Modifier.fillMaxWidth()) {
                    dayHeaders.forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Grid Tanggal
                for (row in 0 until (totalCells / 7)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - firstDayOfWeek + 1
                            if (dayNum in 1..daysInMonth) {
                                val cellCal = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, displayYear)
                                    set(Calendar.MONTH, displayMonth)
                                    set(Calendar.DAY_OF_MONTH, dayNum)
                                    set(Calendar.HOUR_OF_DAY, 12)
                                    set(Calendar.MINUTE, 0)
                                    set(Calendar.SECOND, 0)
                                }
                                val cellMs = cellCal.timeInMillis
                                val cellKey = String.format(Locale.US, "%04d-%02d-%02d", displayYear, displayMonth + 1, dayNum)

                                val isRelapse = relapseDates.contains(cellKey)
                                val isInActiveStreak = cellMs in startDayStartMs..todayEndMs && !isRelapse
                                val isClean = checkedInDates.contains(cellKey) || isInActiveStreak
                                val isToday = cellKey == todayKey
                                val isSelected = cellKey == selectedDateKey
                                val hasNote = journals.any { it.dateKey == cellKey }

                                val bgColor = when {
                                    isRelapse -> Color(0xFFEF4444).copy(alpha = 0.28f)
                                    isClean -> Color(0xFF10B981).copy(alpha = 0.28f)
                                    else -> Color(0xFF1E293B).copy(alpha = 0.45f)
                                }
                                val textColor = when {
                                    isRelapse -> Color(0xFFFCA5A5)
                                    isClean -> Color(0xFF6EE7B7)
                                    else -> Color(0xFFCBD5E1)
                                }
                                val borderModifier = when {
                                    isSelected -> Modifier.border(2.dp, Color(0xFF38BDF8), RoundedCornerShape(10.dp))
                                    isToday -> Modifier.border(1.5.dp, Color(0xFFFBBF24), RoundedCornerShape(10.dp))
                                    else -> Modifier
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgColor)
                                        .then(borderModifier)
                                        .clickable { selectedDateKey = cellKey },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$dayNum",
                                            fontSize = 13.sp,
                                            fontWeight = if (isToday || isClean) FontWeight.Bold else FontWeight.Normal,
                                            color = textColor
                                        )
                                        if (hasNote) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF38BDF8))
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Legenda Warna Kalender
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LegendDot(Color(0xFF10B981), "Bersih")
                    LegendDot(Color(0xFFEF4444), "Relapse")
                    LegendDot(Color(0xFFFBBF24), "Hari Ini")
                    LegendDot(Color(0xFF38BDF8), "Ada Jurnal")
                }
            }
        }

        // Panel Detail Tanggal Terpilih
        val selectedRelapse = relapseDates.contains(selectedDateKey)
        val selectedChecked = checkedInDates.contains(selectedDateKey)
        val selectedJournals = journals.filter { it.dateKey == selectedDateKey }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Detail Tanggal: $selectedDateKey", fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            text = when {
                                selectedRelapse -> "Status: Tercatat Reset / Relapse"
                                selectedChecked -> "Status: Hari Bersih Terverifikasi"
                                else -> "Status: Belum ditandai manual"
                            },
                            fontSize = 12.sp,
                            color = when {
                                selectedRelapse -> Color(0xFFF87171)
                                selectedChecked -> Color(0xFF34D399)
                                else -> Color(0xFF94A3B8)
                            }
                        )
                    }

                    FilledTonalButton(
                        onClick = { onToggleCheckIn(selectedDateKey) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (selectedChecked) "Batalkan" else "Tandai Bersih", fontSize = 12.sp)
                    }
                }

                if (selectedJournals.isNotEmpty()) {
                    HorizontalDivider(color = Color(0xFF1E293B))
                    selectedJournals.forEach { entry ->
                        Text(
                            "• [${entry.mood}] ${entry.note}",
                            fontSize = 13.sp,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                } else {
                    Text(
                        "Belum ada catatan jurnal pada tanggal ini.",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 11.sp, color = Color(0xFF94A3B8))
    }
}

@Composable
fun TimeBox(value: Long, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(Color(0xFF1E293B).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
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
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontSize = 11.sp, color = Color(0xFF94A3B8))
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
fun PanicScreen(onExerciseComplete: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isBreathing by remember { mutableStateOf(false) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var audioMode by remember { mutableIntStateOf(0) }
    var phaseText by remember { mutableStateOf("Aktifkan latihan napas atau suara terapi di bawah") }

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
                                val white = Random.nextDouble(-1.0, 1.0)
                                lastOut = (lastOut + (0.04 * white)) / 1.04
                                (lastOut * 14000.0).coerceIn(-32000.0, 32000.0)
                            } else {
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
        var cycles = 0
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
            cycles += 1
            if (cycles >= 2) {
                onExerciseComplete()
            }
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
            "Dorongan hanya gelombang sementara selama 10–15 menit. Alihkan fokus sekarang.",
            textAlign = TextAlign.Center,
            color = Color(0xFF94A3B8),
            fontSize = 13.sp
        )

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(185.dp)) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8).copy(alpha = 0.25f))
            )
            Box(
                modifier = Modifier
                    .size(95.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (isBreathing) "FOKUS" else "SIAP",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF070B14)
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

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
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
                if (isBreathing) "Hentikan Latihan Napas" else "Mulai Latihan Napas (+40 XP)",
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
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Jurnal Harian (Otomatis Tersambung ke Kalender)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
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
                    placeholder = { Text("Tulis refleksi, pencapaian, atau pemicu hari ini...") }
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
                    Text("Simpan (+30 XP)")
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(journals, key = { it.id }) { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    border = BorderStroke(1.dp, Color(0xFF1E293B)),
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
                                "${entry.dateDisplay} • ${entry.mood}",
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
    onUpdatePin: (String) -> Unit,
    onAdjustStartDays: (Int) -> Unit
) {
    var newPinInput by remember { mutableStateOf(savedPin) }
    var pinStatusMsg by remember { mutableStateOf("") }
    var daysBackInput by remember { mutableStateOf("") }
    var adjustStatusMsg by remember { mutableStateOf("") }

    val milestones = listOf(
        Milestone(1, "Langkah Pertama (24 Jam)", "Memutus siklus impuls otomatis hari pertama."),
        Milestone(3, "Puncak Godaan Awal", "Reseptor dopamin mulai beradaptasi dengan stimulasi normal."),
        Milestone(7, "1 Minggu — Rank Warrior", "Energi fisik lebih stabil dan kepercayaan diri meningkat."),
        Milestone(14, "2 Minggu — Rank Guardian", "Kabut otak (brain fog) berkurang, kualitas tidur membaik."),
        Milestone(30, "1 Bulan — Rank Master", "Jalur kebiasaan baru terbentuk kuat di korteks prefrontal."),
        Milestone(60, "2 Bulan — Rank Legend", "Stabilitas emosi dan fokus berada pada tingkat tinggi."),
        Milestone(90, "90 Hari — Neo Ascendant", "Reboot penuh selesai. Kendali diri sepenuhnya di tanganmu.")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Kartu Identitas
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NoFapNeoLogo(modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(10.dp))
                Text("NoFap Neo v3.0", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Android 5.0 – Android 16 • Signed Build", fontSize = 12.sp, color = Color(0xFF38BDF8))
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFF1E293B))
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
                        Text("${journals.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF34D399))
                        Text("Catatan", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                }
            }
        }

        // Penyesuaian Tanggal Mulai Streak
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = Color(0xFF38BDF8))
                    Spacer(Modifier.width(8.dp))
                    Text("Sesuaikan Hari Mulai Streak", fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text(
                    "Sudah mulai NoFap sebelum instal aplikasi? Masukkan jumlah hari yang sudah dilewati agar kalender dan timer otomatis menyesuaikan.",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
                OutlinedTextField(
                    value = daysBackInput,
                    onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) daysBackInput = it },
                    placeholder = { Text("Contoh: 5 (untuk 5 hari yang lalu)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val d = daysBackInput.toIntOrNull()
                        if (d != null) {
                            onAdjustStartDays(d)
                            adjustStatusMsg = "Streak diperbarui ke $d hari dan kalender ditandai bersih!"
                            daysBackInput = ""
                        }
                    }
                ) {
                    Text("Terapkan ke Timer & Kalender")
                }
                if (adjustStatusMsg.isNotEmpty()) {
                    Text(adjustStatusMsg, fontSize = 12.sp, color = Color(0xFF34D399))
                }
            }
        }

        // Pengaturan Kunci Privasi PIN
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kunci Privasi PIN (App Lock)", fontWeight = FontWeight.Bold, color = Color.White)
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = {
                        if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                            newPinInput = it
                            pinStatusMsg = ""
                        }
                    },
                    placeholder = { Text("Isi 4 digit angka atau kosongkan") },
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
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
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
                    Text("Pengingat Check-In Harian", fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Notifikasi otomatis setiap 24 jam", fontSize = 12.sp, color = Color(0xFF94A3B8))
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = onToggleReminder
                )
            }
        }

        // Peta Pangkat & Milestone
        Text("Peta Pangkat & Target Milestone", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
        milestones.forEach { item ->
            val unlocked = elapsedDays >= item.days
            Card(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                colors = CardDefaults.cardColors(
                    containerColor = if (unlocked) Color(0xFF111827) else Color(0xFF0B101D)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (unlocked) Color(0xFF34D399) else Color(0xFF64748B),
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Hari ke-${item.days}: ${item.title}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (unlocked) Color.White else Color(0xFF94A3B8)
                        )
                        Text(item.description, fontSize = 12.sp, color = Color(0xFF94A3B8))
                    }
                }
            }
        }
    }
}

fun getDateKey(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date(millis))
}

fun getStartOfDayMs(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun getEndOfDayMs(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return cal.timeInMillis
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
        obj.put("dateKey", it.dateKey)
        obj.put("dateDisplay", it.dateDisplay)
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
            val idVal = obj.getLong("id")
            JournalEntry(
                id = idVal,
                dateKey = obj.optString("dateKey", getDateKey(idVal)),
                dateDisplay = obj.optString("dateDisplay", obj.optString("date", formatDate(idVal))),
                mood = obj.getString("mood"),
                note = obj.getString("note")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
