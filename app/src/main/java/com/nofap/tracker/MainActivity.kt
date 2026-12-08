@file:OptIn(ExperimentalMaterial3Api::class)

package com.nofap.tracker

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkColors = darkColorScheme(
                primary = Color(0xFF38BDF8),
                secondary = Color(0xFF34D399),
                background = Color(0xFF0B1120),
                surface = Color(0xFF1E293B),
                onPrimary = Color(0xFF0B1120),
                onBackground = Color(0xFFF8FAFC),
                onSurface = Color(0xFFF1F5F9)
            )
            MaterialTheme(colorScheme = darkColors) {
                NoFapApp()
            }
        }
    }
}

@Composable
fun NoFapApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("purepath_prefs", Context.MODE_PRIVATE) }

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
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedTab by remember { mutableIntStateOf(0) }

    var journals by remember {
        mutableStateOf(loadJournals(prefs.getString("journals", "[]") ?: "[]"))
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("PurePath Tracker", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B1120),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0F172A)) {
                val items = listOf(
                    Triple("Status", Icons.Rounded.LocalFireDepartment, 0),
                    Triple("Darurat", Icons.Rounded.SelfImprovement, 1),
                    Triple("Milestone", Icons.Rounded.EmojiEvents, 2),
                    Triple("Jurnal", Icons.Rounded.EditNote, 3)
                )
                items.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B1120))
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> StatusScreen(
                    elapsedMs = elapsedMs,
                    bestStreakMs = bestStreakMs,
                    resetCount = resetCount,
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
                                mood = "Reset / Evaluasi",
                                note = "Pemicu: $triggerReason"
                            )
                            val updated = listOf(newEntry) + journals
                            journals = updated
                            prefs.edit().putString("journals", saveJournals(updated)).apply()
                        }
                    }
                )
                1 -> PanicScreen()
                2 -> MilestoneScreen(elapsedDays = (elapsedMs / 86_400_000L).toInt())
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
            }
        }
    }
}

@Composable
fun StatusScreen(
    elapsedMs: Long,
    bestStreakMs: Long,
    resetCount: Int,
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

    var showResetDialog by remember { mutableStateOf(false) }
    var triggerInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Kartu Utama Timer
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                        )
                    )
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "STATUS BERSIH SAAT INI",
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp,
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "$days Hari",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TimeBox(hours, "Jam")
                    TimeBox(minutes, "Menit")
                    TimeBox(seconds, "Detik")
                }
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Target: $nextTargetDays Hari", fontSize = 13.sp, color = Color(0xFF94A3B8))
                    Text("${(progress * 100).toInt()}%", fontSize = 13.sp, color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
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

        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = { showResetDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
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
            title = { Text("Reset Timer?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Jujur pada diri sendiri adalah bagian dari proses. Catat apa pemicunya agar bisa dihindari ke depan:")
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
            String.format("%02d", value),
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
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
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
    var isBreathing by remember { mutableStateOf(false) }
    var phaseText by remember { mutableStateOf("Tekan tombol untuk mulai menenangkan pikiran") }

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
            phaseText = "Tekan tombol untuk mulai menenangkan pikiran"
            return@LaunchedEffect
        }
        while (isBreathing) {
            phaseText = "Tarik Napas Perlahan (4 detik)..."
            delay(4000)
            phaseText = "Tahan Napas (4 detik)..."
            delay(4000)
            phaseText = "Hembuskan Perlahan (4 detik)..."
            delay(4000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Mode Darurat (Urge Surfing)",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Dorongan hanya bertahan 10–15 menit jika tidak diikuti. Alihkan fokus sekarang.",
                textAlign = TextAlign.Center,
                color = Color(0xFF94A3B8),
                fontSize = 14.sp
            )
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8).copy(alpha = 0.25f))
            )
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (isBreathing) "FOKUS" else "SIAP",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0B1120)
                )
            }
        }

        Text(
            phaseText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF34D399),
            textAlign = TextAlign.Center
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tindakan Cepat Sekarang:", fontWeight = FontWeight.Bold, color = Color.White)
                Text("• Letakkan HP dan cuci muka dengan air dingin", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                Text("• Lakukan 15x push-up atau jalan keluar kamar", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                Text("• Ingat alasan utama kenapa kamu memulai", color = Color(0xFFCBD5E1), fontSize = 13.sp)
            }
        }

        Button(
            onClick = { isBreathing = !isBreathing },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                if (isBreathing) "Hentikan Latihan" else "Mulai Latihan Pernapasan",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun MilestoneScreen(elapsedDays: Int) {
    val milestones = listOf(
        Milestone(1, "Langkah Pertama (24 Jam)", "Kamu berhasil melewati hari pertama dan memutus impuls otomatis."),
        Milestone(3, "Puncak Godaan Awal", "Kadar dopamin mulai menyesuaikan diri. Fokus mulai membaik."),
        Milestone(7, "1 Minggu Penuh", "Energi fisik terasa lebih stabil dan rasa percaya diri meningkat."),
        Milestone(14, "2 Minggu Konsisten", "Kabut otak (brain fog) mulai berkurang, tidur lebih berkualitas."),
        Milestone(30, "1 Bulan Transformasi", "Kebiasaan baru mulai terbentuk kuat di jalur saraf otak."),
        Milestone(60, "2 Bulan Kendali Penuh", "Stabilitas emosi dan disiplin diri berada di level tinggi."),
        Milestone(90, "90 Hari Reboot Selesai", "Pencapaian penuh pemulihan reseptor dopamin dan kontrol diri.")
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
                    containerColor = if (unlocked) Color(0xFF1E293B) else Color(0xFF0F172A)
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
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Hari ke-${item.days}: ${item.title}",
                            fontWeight = FontWeight.Bold,
                            color = if (unlocked) Color.White else Color(0xFF94A3B8)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            item.description,
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8)
                        )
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
    val moods = listOf("Terkendali", "Bersemangat", "Lelah", "Godaan Berat")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tulis Catatan / Kondisi Hari Ini", fontWeight = FontWeight.Bold, color = Color.White)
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
                    placeholder = { Text("Tulis progres, perasaan, atau hal yang disyukuri...") }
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
                    Text("Simpan")
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(journals, key = { it.id }) { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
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

fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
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
    } catch (e: Exception) {
        emptyList()
    }
}
