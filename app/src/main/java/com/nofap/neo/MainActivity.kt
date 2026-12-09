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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.roundToInt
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

data class FastSession(
    val id: Long,
    val dateKey: String,
    val dateDisplay: String,
    val type: String, // "DRY" or "WATER"
    val realHours: Double,
    val equivHours: Double,
    val stemCellUnlocked: Boolean
)

data class NeoRank(
    val id: Int,
    val name: String,
    val minDays: Int,
    val badgeColor: Color
)

data class WetonInfo(
    val hari: String,
    val pasaran: String,
    val neptu: Int
)

val ALL_NEO_RANKS = listOf(
    NeoRank(0, "Clown", 0, Color(0xFFF87171)),
    NeoRank(1, "Noob", 1, Color(0xFF94A3B8)),
    NeoRank(2, "Novice", 3, Color(0xFF2DD4BF)),
    NeoRank(3, "Average", 7, Color(0xFF38BDF8)),
    NeoRank(4, "Advanced", 15, Color(0xFF34D399)),
    NeoRank(5, "Sigma", 30, Color(0xFFA78BFA)),
    NeoRank(6, "Chad", 45, Color(0xFF60A5FA)),
    NeoRank(7, "Absolute Chad", 60, Color(0xFFFBBF24)),
    NeoRank(8, "Giga Chad", 120, Color(0xFFF59E0B)),
    NeoRank(9, "Absolute Giga Chad", 365, Color(0xFFE879F9))
)

fun getRankForDays(days: Int): NeoRank {
    return ALL_NEO_RANKS.lastOrNull { days >= it.minDays } ?: ALL_NEO_RANKS.first()
}

fun getNextRankForDays(days: Int): NeoRank? {
    return ALL_NEO_RANKS.firstOrNull { it.minDays > days }
}

class DailyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("nofap_neo_prefs", Context.MODE_PRIVATE)
        val startTime = prefs.getLong("start_time", System.currentTimeMillis())
        val elapsedDays = ((System.currentTimeMillis() - startTime).coerceAtLeast(0L) / 86_400_000L).toInt()
        val rank = getRankForDays(elapsedDays)

        sendReminderNotification(
            applicationContext,
            "NoFap Neo • Hari ke-$elapsedDays (${rank.name})",
            "Jaga fokus, pantau weton harian, dan naikkan rank menuju Giga Chad!"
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
                background = Color(0xFF060A13),
                surface = Color(0xFF101726),
                onPrimary = Color(0xFF060A13),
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
fun RankAvatar(
    rankId: Int,
    modifier: Modifier = Modifier,
    borderColor: Color = Color(0xFF334155),
    borderWidth: Float = 2f
) {
    Canvas(
        modifier = modifier
            .clip(CircleShape)
            .border(borderWidth.dp, borderColor, CircleShape)
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        when (rankId) {
            0 -> {
                // 0: Clown (0+ Days)
                drawRect(color = Color(0xFF7F1D1D))
                // Rambut pelangi
                drawCircle(color = Color(0xFFEF4444), radius = w * 0.16f, center = Offset(w * 0.24f, h * 0.34f))
                drawCircle(color = Color(0xFFFBBF24), radius = w * 0.16f, center = Offset(w * 0.36f, h * 0.22f))
                drawCircle(color = Color(0xFF10B981), radius = w * 0.16f, center = Offset(w * 0.64f, h * 0.22f))
                drawCircle(color = Color(0xFF3B82F6), radius = w * 0.16f, center = Offset(w * 0.76f, h * 0.34f))
                // Wajah putih badut
                drawOval(
                    color = Color(0xFFF8FAFC),
                    topLeft = Offset(w * 0.28f, h * 0.26f),
                    size = Size(w * 0.44f, h * 0.54f)
                )
                // Mata & alis
                drawCircle(color = Color(0xFF0F172A), radius = w * 0.035f, center = Offset(w * 0.42f, h * 0.45f))
                drawCircle(color = Color(0xFF0F172A), radius = w * 0.035f, center = Offset(w * 0.58f, h * 0.45f))
                // Hidung merah bulat
                drawCircle(color = Color(0xFFDC2626), radius = w * 0.075f, center = Offset(cx, h * 0.54f))
                // Senyum lebar merah
                drawArc(
                    color = Color(0xFFDC2626),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.36f, h * 0.54f),
                    size = Size(w * 0.28f, h * 0.16f),
                    style = Stroke(width = w * 0.04f, cap = StrokeCap.Round)
                )
            }
            1 -> {
                // 1: Noob (1+ Days) - Wojak kacamata panik
                drawRect(color = Color(0xFFF1F5F9))
                drawOval(
                    color = Color(0xFFE2E8F0),
                    topLeft = Offset(w * 0.27f, h * 0.20f),
                    size = Size(w * 0.46f, h * 0.62f)
                )
                drawOval(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(w * 0.27f, h * 0.20f),
                    size = Size(w * 0.46f, h * 0.62f),
                    style = Stroke(width = w * 0.03f)
                )
                // Kacamata kotak
                drawRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(w * 0.32f, h * 0.40f),
                    size = Size(w * 0.15f, h * 0.10f),
                    style = Stroke(width = w * 0.025f)
                )
                drawRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(w * 0.53f, h * 0.40f),
                    size = Size(w * 0.15f, h * 0.10f),
                    style = Stroke(width = w * 0.025f)
                )
                drawLine(Color(0xFF0F172A), Offset(w * 0.47f, h * 0.45f), Offset(w * 0.53f, h * 0.45f), w * 0.025f)
                // Mulut teriak/panik
                drawOval(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(w * 0.41f, h * 0.58f),
                    size = Size(w * 0.18f, h * 0.14f)
                )
            }
            2 -> {
                // 2: Novice (3+ Days) - Mulai tenang
                drawRect(color = Color(0xFFE2E8F0))
                drawOval(
                    color = Color(0xFFF8FAFC),
                    topLeft = Offset(w * 0.27f, h * 0.20f),
                    size = Size(w * 0.46f, h * 0.62f)
                )
                drawOval(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(w * 0.27f, h * 0.20f),
                    size = Size(w * 0.46f, h * 0.62f),
                    style = Stroke(width = w * 0.03f)
                )
                drawCircle(Color(0xFF0F172A), w * 0.03f, Offset(w * 0.41f, h * 0.45f))
                drawCircle(Color(0xFF0F172A), w * 0.03f, Offset(w * 0.59f, h * 0.45f))
                drawArc(
                    color = Color(0xFF0F172A),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.40f, h * 0.56f),
                    size = Size(w * 0.20f, h * 0.10f),
                    style = Stroke(width = w * 0.03f, cap = StrokeCap.Round)
                )
            }
            3 -> {
                // 3: Average (7+ Days) - Profil pria pirang klasik
                drawRect(color = Color(0xFFF8FAFC))
                // Kaos hitam
                drawPath(
                    Path().apply {
                        moveTo(w * 0.22f, h * 0.95f)
                        lineTo(w * 0.34f, h * 0.72f)
                        lineTo(w * 0.66f, h * 0.72f)
                        lineTo(w * 0.78f, h * 0.95f)
                        close()
                    },
                    color = Color(0xFF0F172A)
                )
                // Wajah & rahang
                drawOval(
                    color = Color(0xFFFDE68A),
                    topLeft = Offset(w * 0.31f, h * 0.25f),
                    size = Size(w * 0.38f, h * 0.50f)
                )
                // Rambut pirang rapi
                drawArc(
                    color = Color(0xFFD97706),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.29f, h * 0.16f),
                    size = Size(w * 0.42f, h * 0.28f)
                )
                drawCircle(Color(0xFF1E3A8A), w * 0.028f, Offset(w * 0.41f, h * 0.46f))
            }
            4 -> {
                // 4: Advanced (15+ Days) - Profil Chad pirang berewok tebal (seperti di screenshot!)
                drawRect(color = Color(0xFFF8FAFC))
                // Baju hitam
                drawPath(
                    Path().apply {
                        moveTo(w * 0.20f, h * 0.95f)
                        lineTo(w * 0.34f, h * 0.74f)
                        lineTo(w * 0.68f, h * 0.74f)
                        lineTo(w * 0.80f, h * 0.95f)
                        close()
                    },
                    color = Color(0xFF0F172A)
                )
                // Kepala & kulit
                drawOval(
                    color = Color(0xFFFEF3C7),
                    topLeft = Offset(w * 0.30f, h * 0.22f),
                    size = Size(w * 0.40f, h * 0.52f)
                )
                // Rambut pirang undercut
                drawPath(
                    Path().apply {
                        moveTo(w * 0.28f, h * 0.38f)
                        cubicTo(w * 0.28f, h * 0.16f, w * 0.72f, h * 0.16f, w * 0.72f, h * 0.38f)
                        lineTo(w * 0.62f, h * 0.34f)
                        lineTo(w * 0.32f, h * 0.34f)
                        close()
                    },
                    color = Color(0xFFEAB308)
                )
                // Berewok tebal pirang
                drawArc(
                    color = Color(0xFFCA8A04),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.30f, h * 0.45f),
                    size = Size(w * 0.38f, h * 0.32f)
                )
                drawCircle(Color(0xFF0284C7), w * 0.03f, Offset(w * 0.40f, h * 0.43f))
            }
            5, 6, 7, 8 -> {
                // 5-8: Sigma / Chad / Absolute Chad / Giga Chad (Monokrom maskulin berkarisma)
                val bgShade = when (rankId) {
                    5 -> Color(0xFF1E293B)
                    6 -> Color(0xFF334155)
                    7 -> Color(0xFF0F172A)
                    else -> Color(0xFF18181B)
                }
                drawRect(color = bgShade)
                // Aura cahaya belakang untuk Giga Chad
                if (rankId >= 7) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFBBF24).copy(alpha = 0.45f), Color.Transparent)),
                        radius = w * 0.48f,
                        center = Offset(cx, cy)
                    )
                }
                // Bahu & dada monokrom
                drawPath(
                    Path().apply {
                        moveTo(w * 0.14f, h * 0.96f)
                        lineTo(w * 0.28f, h * 0.68f)
                        lineTo(w * 0.72f, h * 0.68f)
                        lineTo(w * 0.86f, h * 0.96f)
                        close()
                    },
                    brush = Brush.verticalGradient(listOf(Color(0xFF94A3B8), Color(0xFF334155)))
                )
                // Wajah rahang tegas monokrom
                drawPath(
                    Path().apply {
                        moveTo(w * 0.34f, h * 0.24f)
                        lineTo(w * 0.66f, h * 0.24f)
                        lineTo(w * 0.64f, h * 0.56f)
                        lineTo(w * 0.50f, h * 0.68f)
                        lineTo(w * 0.36f, h * 0.56f)
                        close()
                    },
                    brush = Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFF64748B)))
                )
                // Rambut gelap tebal
                drawArc(
                    color = Color(0xFF090D16),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.32f, h * 0.15f),
                    size = Size(w * 0.36f, h * 0.22f)
                )
                // Mata tajam & senyum percaya diri
                drawLine(Color(0xFF090D16), Offset(w * 0.39f, h * 0.41f), Offset(w * 0.46f, h * 0.42f), w * 0.03f)
                drawLine(Color(0xFF090D16), Offset(w * 0.54f, h * 0.42f), Offset(w * 0.61f, h * 0.41f), w * 0.03f)
                if (rankId >= 6) {
                    drawArc(
                        color = Color.White,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(w * 0.42f, h * 0.51f),
                        size = Size(w * 0.16f, h * 0.08f),
                        style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
                    )
                }
            }
            else -> {
                // 9: Absolute Giga Chad (365+ Days) - Kosmik Galaksi Ungu-Emas
                drawRect(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF581C87), Color(0xFF1E1B4B), Color(0xFF090D16))
                    )
                )
                // Bintang kosmik
                drawCircle(Color(0xFFFDE047), w * 0.02f, Offset(w * 0.22f, h * 0.25f))
                drawCircle(Color(0xFF38BDF8), w * 0.025f, Offset(w * 0.78f, h * 0.28f))
                drawCircle(Color.White, w * 0.018f, Offset(w * 0.25f, h * 0.72f))
                drawCircle(Color(0xFFF472B6), w * 0.022f, Offset(w * 0.76f, h * 0.68f))
                // Siluet legendaris bercahaya emas
                drawPath(
                    Path().apply {
                        moveTo(w * 0.16f, h * 0.96f)
                        lineTo(w * 0.30f, h * 0.66f)
                        lineTo(w * 0.70f, h * 0.66f)
                        lineTo(w * 0.84f, h * 0.96f)
                        close()
                    },
                    brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF6366F1)))
                )
                drawPath(
                    Path().apply {
                        moveTo(w * 0.35f, h * 0.24f)
                        lineTo(w * 0.65f, h * 0.24f)
                        lineTo(w * 0.63f, h * 0.55f)
                        lineTo(w * 0.50f, h * 0.66f)
                        lineTo(w * 0.37f, h * 0.55f)
                        close()
                    },
                    brush = Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFA5B4FC)))
                )
                // Mata bercahaya emas kosmik
                drawCircle(Color(0xFFFBBF24), w * 0.032f, Offset(w * 0.43f, h * 0.42f))
                drawCircle(Color(0xFFFBBF24), w * 0.032f, Offset(w * 0.57f, h * 0.42f))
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
                .background(Color(0xFF060A13))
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
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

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
    var showPanicModal by remember { mutableStateOf(false) }

    // State Puasa Kering & Puasa Air
    var fastingActive by remember { mutableStateOf(prefs.getBoolean("fasting_active", false)) }
    var fastingType by remember { mutableStateOf(prefs.getString("fasting_type", "DRY") ?: "DRY") }
    var fastingStartTime by remember { mutableLongStateOf(prefs.getLong("fasting_start", 0L)) }
    var fastHistory by remember {
        mutableStateOf(loadFastSessions(prefs.getString("fast_history", "[]") ?: "[]"))
    }
    var fastingDates by remember {
        mutableStateOf(prefs.getStringSet("fasting_dates", emptySet())?.toSet() ?: emptySet())
    }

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

    val totalXp = (elapsedDays * 100) +
            (checkedInDates.size * 50) +
            (journals.size * 30) +
            (fastHistory.size * 80) +
            bonusXp
    val currentLevel = (totalXp / 250) + 1
    val levelProgress = (totalXp % 250) / 250f

    val todayKey = getDateKey(currentTime)
    val todayCal = remember(todayKey) { Calendar.getInstance() }
    val todayWeton = remember(todayKey) {
        getWetonInfo(
            todayCal.get(Calendar.YEAR),
            todayCal.get(Calendar.MONTH),
            todayCal.get(Calendar.DAY_OF_MONTH)
        )
    }

    val isCheckedInToday = checkedInDates.contains(todayKey)
    val hasJournaledToday = journals.any { it.dateKey == todayKey }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF141821),
                modifier = Modifier.width(295.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NoFapNeoLogo(modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Tingkatan NoFap Neo", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                            Text("Hari Aktif: $elapsedDays Hari", fontSize = 12.sp, color = Color(0xFF34D399))
                        }
                    }

                    HorizontalDivider(color = Color(0xFF262D3D))

                    ALL_NEO_RANKS.forEach { rankItem ->
                        val isUnlocked = elapsedDays >= rankItem.minDays
                        val isCurrent = currentRank.id == rankItem.id

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isCurrent) rankItem.badgeColor.copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (isCurrent) 1.2.dp else 0.dp,
                                    color = if (isCurrent) rankItem.badgeColor else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RankAvatar(
                                rankId = rankItem.id,
                                modifier = Modifier.size(48.dp),
                                borderColor = if (isUnlocked) rankItem.badgeColor else Color(0xFF334155),
                                borderWidth = if (isCurrent) 2.5f else 1.5f
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rankItem.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUnlocked) Color.White else Color(0xFF94A3B8)
                                )
                                Text(
                                    text = "${rankItem.minDays}+ Days",
                                    fontSize = 12.sp,
                                    color = if (isCurrent) rankItem.badgeColor else Color(0xFF94A3B8)
                                )
                            }
                            if (isCurrent) {
                                Surface(
                                    shape = CircleShape,
                                    color = rankItem.badgeColor
                                ) {
                                    Text(
                                        "AKTIF",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF060A13)
                                    )
                                }
                            } else if (!isUnlocked) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF475569),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Daftar Rank", tint = Color.White)
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("NO FAP NEO", fontWeight = FontWeight.Black, fontSize = 17.sp, letterSpacing = 0.8.sp)
                                    Spacer(Modifier.width(6.dp))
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
                                    "${todayWeton.hari} ${todayWeton.pasaran} • ${currentRank.name}",
                                    fontSize = 11.sp,
                                    color = currentRank.badgeColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = { showPanicModal = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFFEF4444).copy(alpha = 0.22f),
                                contentColor = Color(0xFFFCA5A5)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Darurat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF060A13),
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0B1120)) {
                    val items = listOf(
                        Triple("Home", Icons.Rounded.Home, 0),
                        Triple("Puasa", Icons.Rounded.Whatshot, 1),
                        Triple("Kalender", Icons.Rounded.CalendarMonth, 2),
                        Triple("Jurnal", Icons.Rounded.EditNote, 3),
                        Triple("Neo", Icons.Rounded.Security, 4)
                    )
                    items.forEach { (label, icon, index) ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                showPanicModal = false
                                selectedTab = index
                            },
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
                    .background(Color(0xFF060A13))
                    .padding(padding)
            ) {
                if (showPanicModal) {
                    PanicScreen(
                        onClose = { showPanicModal = false },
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
                } else {
                    when (selectedTab) {
                        0 -> StatusScreen(
                            elapsedMs = elapsedMs,
                            bestStreakMs = bestStreakMs,
                            resetCount = resetCount,
                            rank = currentRank,
                            level = currentLevel,
                            levelProgress = levelProgress,
                            todayWeton = todayWeton,
                            fastingActive = fastingActive,
                            fastingType = fastingType,
                            fastingStartTime = fastingStartTime,
                            currentTime = currentTime,
                            isCheckedInToday = isCheckedInToday,
                            hasJournaledToday = hasJournaledToday,
                            panicCompletedToday = panicCompletedToday,
                            onOpenRankDrawer = { scope.launch { drawerState.open() } },
                            onQuickCheckIn = {
                                if (!isCheckedInToday) {
                                    val updated = checkedInDates + todayKey
                                    checkedInDates = updated
                                    prefs.edit().putStringSet("checked_in_dates", updated).apply()
                                    triggerShortHaptic(context)
                                }
                            },
                            onOpenPanic = { showPanicModal = true },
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

                                val noteText = if (triggerReason.isNotBlank()) "Pemicu: $triggerReason" else "Reset ke Clown tercatat."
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
                        1 -> FastingScreen(
                            currentTime = currentTime,
                            fastingActive = fastingActive,
                            fastingType = fastingType,
                            fastingStartTime = fastingStartTime,
                            fastHistory = fastHistory,
                            onSelectType = { newType ->
                                if (!fastingActive) {
                                    fastingType = newType
                                    prefs.edit().putString("fasting_type", newType).apply()
                                }
                            },
                            onStartFast = {
                                val now = System.currentTimeMillis()
                                fastingActive = true
                                fastingStartTime = now
                                prefs.edit()
                                    .putBoolean("fasting_active", true)
                                    .putLong("fasting_start", now)
                                    .apply()
                                triggerShortHaptic(context)
                            },
                            onStopFast = {
                                val now = System.currentTimeMillis()
                                val realMs = (now - fastingStartTime).coerceAtLeast(0L)
                                val realHours = realMs / 3_600_000.0
                                val mult = if (fastingType == "DRY") 3.0 else 1.0
                                val equivHours = realHours * mult
                                val stemUnlocked = equivHours >= 72.0
                                val dKey = getDateKey(now)

                                if (realMs >= 60_000L) {
                                    val session = FastSession(
                                        id = now,
                                        dateKey = dKey,
                                        dateDisplay = formatDate(now),
                                        type = fastingType,
                                        realHours = realHours,
                                        equivHours = equivHours,
                                        stemCellUnlocked = stemUnlocked
                                    )
                                    val updatedHist = listOf(session) + fastHistory
                                    fastHistory = updatedHist
                                    val updatedDates = fastingDates + dKey
                                    fastingDates = updatedDates
                                    prefs.edit()
                                        .putString("fast_history", saveFastSessions(updatedHist))
                                        .putStringSet("fasting_dates", updatedDates)
                                        .apply()
                                }

                                fastingActive = false
                                fastingStartTime = 0L
                                prefs.edit()
                                    .putBoolean("fasting_active", false)
                                    .putLong("fasting_start", 0L)
                                    .apply()
                                triggerShortHaptic(context)
                            },
                            onDeleteFast = { id ->
                                val updatedHist = fastHistory.filterNot { it.id == id }
                                fastHistory = updatedHist
                                prefs.edit().putString("fast_history", saveFastSessions(updatedHist)).apply()
                            }
                        )
                        2 -> CalendarScreen(
                            startTime = startTime,
                            currentTime = currentTime,
                            checkedInDates = checkedInDates,
                            fastingDates = fastingDates,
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
                            fastHistoryCount = fastHistory.size,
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
    todayWeton: WetonInfo,
    fastingActive: Boolean,
    fastingType: String,
    fastingStartTime: Long,
    currentTime: Long,
    isCheckedInToday: Boolean,
    hasJournaledToday: Boolean,
    panicCompletedToday: Boolean,
    onOpenRankDrawer: () -> Unit,
    onQuickCheckIn: () -> Unit,
    onOpenPanic: () -> Unit,
    onNavigateTab: (Int) -> Unit,
    onReset: (String) -> Unit
) {
    val totalSeconds = elapsedMs / 1000
    val days = (totalSeconds / 86400).toInt()
    val hours = (totalSeconds % 86400) / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    val nextRank = getNextRankForDays(days)
    val nextTargetDays = nextRank?.minDays ?: 365
    val prevTargetDays = rank.minDays
    val spanMs = ((nextTargetDays - prevTargetDays).coerceAtLeast(1)) * 86_400_000f
    val progress = ((elapsedMs - (prevTargetDays * 86_400_000f)) / spanMs).coerceIn(0f, 1f)

    val filonovQuotes = remember {
        listOf(
            "\"Puasa kering memaksa tubuh memproduksi air endogen murni dari dalam sel sendiri—air paling bersih yang tidak bisa didapat dari luar.\" — Dr. Sergei Filonov",
            "\"Dalam puasa kering, proses regenerasi dan pembersihan jaringan berlangsung tiga kali lebih intens dibanding puasa air biasa.\" — Dr. Sergei Filonov",
            "\"Hanya sel yang kuat dan sehat yang mampu bertahan dalam kondisi tanpa air dari luar; sel yang lemah akan didaur ulang oleh tubuh.\" — Dr. Sergei Filonov",
            "\"Puasa bukan sekadar menahan lapar dan haus, melainkan latihan tertinggi bagi kekuatan kehendak dan kejernihan kesadaran manusia.\" — Dr. Sergei Filonov"
        )
    }
    var quoteIndex by remember { mutableIntStateOf(0) }
    var showResetDialog by remember { mutableStateOf(false) }
    var triggerInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Kartu Current Badge dengan Overlapping Avatar (Seperti Referensi)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenRankDrawer() },
                contentAlignment = Alignment.TopCenter
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 56.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = rank.name,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Current Badge • Ketuk untuk lihat 10 Rank",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF475569)
                        )
                    }
                }

                RankAvatar(
                    rankId = rank.id,
                    modifier = Modifier.size(96.dp),
                    borderColor = Color(0xFF0F172A),
                    borderWidth = 3f
                )
            }

            // Cincin Progres Besar dengan Hari & Timer HH:MM:SS (Seperti Referensi)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(220.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 10.dp.toPx()
                    drawArc(
                        color = Color(0xFFE2E8F0).copy(alpha = 0.22f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFF34D399),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$days",
                        fontSize = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Days",
                        fontSize = 14.sp,
                        color = Color(0xFFCBD5E1),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF8FAFC)
                    )
                    if (nextRank != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Next: ${nextRank.name} (${nextRank.minDays}d)",
                            fontSize = 11.sp,
                            color = nextRank.badgeColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Banner Status Puasa Live (Puasa Kering 3x & Puasa Air)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateTab(1) },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (fastingActive) Color(0xFFFBBF24).copy(alpha = 0.6f) else Color(0xFF1E293B)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (fastingActive) Color(0xFFFBBF24).copy(alpha = 0.18f) else Color(0xFF38BDF8).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Whatshot,
                            contentDescription = null,
                            tint = if (fastingActive) Color(0xFFFBBF24) else Color(0xFF38BDF8)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (fastingActive) {
                            val mult = if (fastingType == "DRY") 3 else 1
                            val realHrs = (currentTime - fastingStartTime).coerceAtLeast(0L) / 3_600_000.0
                            val equivHrs = realHrs * mult
                            val labelType = if (fastingType == "DRY") "Puasa Kering (3x)" else "Puasa Air (1x)"
                            Text("$labelType Sedang Berjalan", fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24), fontSize = 14.sp)
                            Text(
                                String.format(Locale.US, "Nyata: %.1f jam • Setara Stem Cell: %.1f / 72 jam", realHrs, equivHrs),
                                fontSize = 12.sp,
                                color = Color(0xFFCBD5E1)
                            )
                        } else {
                            Text("Pelacak Puasa Kering (3x) & Puasa Air", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                            Text("1 hari puasa kering = 3 hari puasa air (Stem Cell aktif)", fontSize = 12.sp, color = Color(0xFF94A3B8))
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF94A3B8))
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

            // Kartu Pemikiran Dr. Sergei Filonov
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { quoteIndex = (quoteIndex + 1) % filonovQuotes.size },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "WAWASAN DR. FILONOV (KETUK GANTI)",
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold
                        )
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        filonovQuotes[quoteIndex],
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 19.sp,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }

            // Misi Harian (Daily Quests)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFFFBBF24))
                        Spacer(Modifier.width(6.dp))
                        Text("Misi Harian (+XP)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    }

                    QuestRow(
                        title = "Check-In Kalender ${todayWeton.pasaran} (+50 XP)",
                        completed = isCheckedInToday,
                        onClick = onQuickCheckIn
                    )
                    QuestRow(
                        title = "Tulis 1 Catatan Jurnal (+30 XP)",
                        completed = hasJournaledToday,
                        onClick = { onNavigateTab(3) }
                    )
                    QuestRow(
                        title = "Latihan Napas Mode Darurat (+40 XP)",
                        completed = panicCompletedToday,
                        onClick = onOpenPanic
                    )
                }
            }

            // Meteran Pemulihan Tubuh & Otak
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Pemulihan Biologis Real-Time", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    RecoveryBar("Stabilitas Reseptor Dopamin (14 Hari)", (elapsedMs / (14f * 86_400_000f)).coerceIn(0f, 1f), Color(0xFF38BDF8))
                    RecoveryBar("Energi Fisik & Tidur Dalam (21 Hari)", (elapsedMs / (21f * 86_400_000f)).coerceIn(0f, 1f), Color(0xFF34D399))
                    RecoveryBar("Kejernihan Fokus / Brain Fog (30 Hari)", (elapsedMs / (30f * 86_400_000f)).coerceIn(0f, 1f), Color(0xFFA78BFA))
                    RecoveryBar("Reboot Kebiasaan Baru (90 Hari)", (elapsedMs / (90f * 86_400_000f)).coerceIn(0f, 1f), Color(0xFFFBBF24))
                }
            }

            Spacer(Modifier.height(54.dp))
        }

        // Tombol Melayang Cepat "Back to Clown / Relapse" di Pojok Kanan Bawah (Seperti Referensi)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF7F1D1D))
                .border(1.5.dp, Color(0xFFF87171), RoundedCornerShape(16.dp))
                .clickable { showResetDialog = true }
                .padding(6.dp)
        ) {
            RankAvatar(
                rankId = 0,
                modifier = Modifier.size(44.dp),
                borderColor = Color(0xFFF87171),
                borderWidth = 1.5f
            )
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Relapse & Kembali ke Clown (0 Hari)?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Total reset tercatat: $resetCount kali. Tanggal ${todayWeton.hari} ${todayWeton.pasaran} akan ditandai merah di kalender. Catat pemicunya:")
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
                    Text("Reset ke Clown", color = Color.White)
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
fun FastingScreen(
    currentTime: Long,
    fastingActive: Boolean,
    fastingType: String,
    fastingStartTime: Long,
    fastHistory: List<FastSession>,
    onSelectType: (String) -> Unit,
    onStartFast: () -> Unit,
    onStopFast: () -> Unit,
    onDeleteFast: (Long) -> Unit
) {
    val isDry = fastingType == "DRY"
    val multiplier = if (isDry) 3 else 1
    val realMs = if (fastingActive) (currentTime - fastingStartTime).coerceAtLeast(0L) else 0L
    val equivMs = realMs * multiplier

    val realTotalSec = realMs / 1000
    val realHoursInt = realTotalSec / 3600
    val realMinsInt = (realTotalSec % 3600) / 60
    val realSecsInt = realTotalSec % 60

    val equivHoursFloat = equivMs / 3_600_000f
    val stemCellTargetEquiv = 72f
    val stemProgress = (equivHoursFloat / stemCellTargetEquiv).coerceIn(0f, 1f)
    val isStemUnlocked = equivHoursFloat >= 72f

    var showFinishDialog by remember { mutableStateOf(false) }

    val filonovInsights = listOf(
        "Dr. Sergei Filonov: \"1 hari (24 jam) puasa kering memicu pembersihan sel dan regenerasi setara 3 hari (72 jam) puasa air, karena tubuh menciptakan air endogen sendiri dari pembakaran lemak.\"",
        "Dr. Sergei Filonov: \"Tanpa asupan air dari luar, peradangan tidak memiliki media untuk bertahan. Tubuh mempercepat autofagi dan membangkitkan sel punca (stem cell) lebih dini.\"",
        "Protokol Keluar Puasa Kering: Saat mengakhiri puasa kering, minumlah air putih sedikit demi sedikit secara perlahan selama 1–2 jam pertama agar ginjal dan pencernaan beradaptasi lembut."
    )
    var insightIdx by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FastModeCard(
                modifier = Modifier.weight(1f),
                title = "Puasa Kering",
                subtitle = "Rasio 3x • Stem Cell 24 Jam",
                badge = "1 HARI = 3 HARI AIR",
                selected = isDry,
                accent = Color(0xFFFBBF24),
                enabled = !fastingActive,
                onClick = { onSelectType("DRY") }
            )
            FastModeCard(
                modifier = Modifier.weight(1f),
                title = "Puasa Air",
                subtitle = "Rasio 1x • Stem Cell 72 Jam",
                badge = "STANDAR 72 JAM",
                selected = !isDry,
                accent = Color(0xFF38BDF8),
                enabled = !fastingActive,
                onClick = { onSelectType("WATER") }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (isDry) Color(0xFF261E14) else Color(0xFF132238),
                            Color(0xFF0B1120)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    color = if (isDry) Color(0xFFFBBF24).copy(alpha = 0.55f) else Color(0xFF38BDF8).copy(alpha = 0.55f),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isDry) "MODE PUASA KERING (AKSELERASI 3X)" else "MODE PUASA AIR (1X STANDAR)",
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDry) Color(0xFFFBBF24) else Color(0xFF38BDF8)
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = String.format(Locale.US, "%02d:%02d:%02d", realHoursInt, realMinsInt, realSecsInt),
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "Durasi Puasa Nyata",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                String.format(Locale.US, "%.1f Jam", equivHoursFloat),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF34D399)
                            )
                            Text("Setara Puasa Air", fontSize = 11.sp, color = Color(0xFF94A3B8))
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(Color(0xFF334155))
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (isDry) "24 Jam (1 Hari)" else "72 Jam (3 Hari)",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFBBF24)
                            )
                            Text("Target Stem Cell", fontSize = 11.sp, color = Color(0xFF94A3B8))
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (isStemUnlocked) "STEM CELL AKTIF (100%)" else "Menuju Aktivasi Stem Cell",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isStemUnlocked) Color(0xFF34D399) else Color(0xFFCBD5E1)
                    )
                    Text(
                        "${(stemProgress * 100).toInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24)
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { stemProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape),
                    color = if (isStemUnlocked) Color(0xFF34D399) else Color(0xFFFBBF24),
                    trackColor = Color(0xFF1E293B)
                )

                Spacer(Modifier.height(16.dp))

                if (!fastingActive) {
                    Button(
                        onClick = onStartFast,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDry) Color(0xFFFBBF24) else Color(0xFF38BDF8),
                            contentColor = Color(0xFF060A13)
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isDry) "Mulai Puasa Kering Sekarang" else "Mulai Puasa Air Sekarang",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Button(
                        onClick = { showFinishDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF34D399),
                            contentColor = Color(0xFF060A13)
                        )
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Selesaikan & Catat Puasa (+80 XP)", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tahapan Regenerasi Tubuh (Waktu Setara)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                FastStageRow("12 Jam Setara (4j Kering / 12j Air)", "Penurunan Insulin & Pembakaran Glikogen", equivHoursFloat >= 12f)
                FastStageRow("24 Jam Setara (8j Kering / 24j Air)", "Ketosis Dalam & Energi Lemak Bersih", equivHoursFloat >= 24f)
                FastStageRow("48 Jam Setara (16j Kering / 48j Air)", "Autofagi Maksimal (Daur Ulang Sel Rusak)", equivHoursFloat >= 48f)
                FastStageRow("72 Jam Setara (24j Kering / 72j Air)", "Stem Cell Muncul (Regenerasi Sel Induk Baru)", equivHoursFloat >= 72f)
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { insightIdx = (insightIdx + 1) % filonovInsights.size },
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.4f)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "CATATAN DR. SERGEI FILONOV (KETUK LANJUT)",
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24)
                    )
                    Icon(Icons.Rounded.LocalLibrary, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    filonovInsights[insightIdx],
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = Color(0xFFE2E8F0)
                )
            }
        }

        if (fastHistory.isNotEmpty()) {
            Text("Riwayat Sesi Puasa", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
            fastHistory.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF1E293B)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val typeLabel = if (item.type == "DRY") "Puasa Kering (3x)" else "Puasa Air (1x)"
                            Text(
                                "${item.dateDisplay} • $typeLabel",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (item.type == "DRY") Color(0xFFFBBF24) else Color(0xFF38BDF8)
                            )
                            Text(
                                String.format(
                                    Locale.US,
                                    "Nyata: %.1f jam • Setara: %.1f jam %s",
                                    item.realHours,
                                    item.equivHours,
                                    if (item.stemCellUnlocked) "• Stem Cell Aktif!" else ""
                                ),
                                fontSize = 13.sp,
                                color = Color.White
                            )
                        }
                        IconButton(onClick = { onDeleteFast(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = Color(0xFF94A3B8))
                        }
                    }
                }
            }
        }
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Akhiri Sesi Puasa?") },
            text = {
                Text(
                    if (isDry) {
                        "Sesi Puasa Kering akan disimpan ke riwayat & kalender. Ingat untuk berbuka dengan air putih sedikit demi sedikit secara perlahan."
                    } else {
                        "Sesi Puasa Air akan disimpan ke riwayat dan ditandai pada kalender."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onStopFast()
                    showFinishDialog = false
                }) {
                    Text("Simpan Sesi")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) {
                    Text("Lanjut Puasa")
                }
            }
        )
    }
}

@Composable
fun FastModeCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    badge: String,
    selected: Boolean,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else Color(0xFF1E293B)
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) accent.copy(alpha = 0.12f) else Color(0xFF101726)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                badge,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
            Text(subtitle, fontSize = 11.sp, color = Color(0xFF94A3B8))
        }
    }
}

@Composable
fun FastStageRow(title: String, desc: String, reached: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF182236))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (reached) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
            contentDescription = null,
            tint = if (reached) Color(0xFF34D399) else Color(0xFF64748B),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (reached) Color(0xFF34D399) else Color.White)
            Text(desc, fontSize = 11.sp, color = Color(0xFF94A3B8))
        }
    }
}

@Composable
fun QuestRow(title: String, completed: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF182236))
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
    fastingDates: Set<String>,
    relapseDates: Set<String>,
    journals: List<JournalEntry>,
    onToggleCheckIn: (String) -> Unit
) {
    val initCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var selectedYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(initCal.get(Calendar.DAY_OF_MONTH)) }

    val selectedDateKey = String.format(Locale.US, "%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
    val selectedWeton = getWetonInfo(selectedYear, selectedMonth, selectedDay)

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
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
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

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${monthNames[displayMonth]} $displayYear",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Kalender Masehi & Pasaran Weton",
                            fontSize = 11.sp,
                            color = Color(0xFF38BDF8)
                        )
                    }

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

                Spacer(Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    dayHeaders.forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                for (row in 0 until (totalCells / 7)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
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
                                val weton = getWetonInfo(displayYear, displayMonth, dayNum)

                                val isRelapse = relapseDates.contains(cellKey)
                                val isInActiveStreak = cellMs in startDayStartMs..todayEndMs && !isRelapse
                                val isClean = checkedInDates.contains(cellKey) || isInActiveStreak
                                val isFastDay = fastingDates.contains(cellKey)
                                val isToday = cellKey == todayKey
                                val isSelected = cellKey == selectedDateKey
                                val hasNote = journals.any { it.dateKey == cellKey }

                                val bgColor = when {
                                    isRelapse -> Color(0xFFEF4444).copy(alpha = 0.28f)
                                    isClean -> Color(0xFF10B981).copy(alpha = 0.24f)
                                    else -> Color(0xFF182236).copy(alpha = 0.55f)
                                }
                                val textColor = when {
                                    isRelapse -> Color(0xFFFCA5A5)
                                    isClean -> Color(0xFF6EE7B7)
                                    else -> Color(0xFFE2E8F0)
                                }
                                val pasaranColor = when (weton.pasaran) {
                                    "Kliwon" -> Color(0xFFFBBF24)
                                    "Wage" -> Color(0xFF38BDF8)
                                    else -> Color(0xFF94A3B8)
                                }
                                val borderModifier = when {
                                    isSelected -> Modifier.border(2.dp, Color(0xFF38BDF8), RoundedCornerShape(10.dp))
                                    isToday -> Modifier.border(1.5.dp, Color(0xFFFBBF24), RoundedCornerShape(10.dp))
                                    else -> Modifier
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgColor)
                                        .then(borderModifier)
                                        .clickable {
                                            selectedYear = displayYear
                                            selectedMonth = displayMonth
                                            selectedDay = dayNum
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        Text(
                                            text = weton.pasaran,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = pasaranColor,
                                            maxLines = 1
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (isFastDay) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFFFBBF24))
                                                )
                                            }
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
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f).height(52.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LegendDot(Color(0xFF10B981), "Bersih")
                    LegendDot(Color(0xFFFBBF24), "Puasa")
                    LegendDot(Color(0xFFEF4444), "Relapse")
                    LegendDot(Color(0xFF38BDF8), "Jurnal")
                }
            }
        }

        val selectedRelapse = relapseDates.contains(selectedDateKey)
        val selectedChecked = checkedInDates.contains(selectedDateKey)
        val selectedFasted = fastingDates.contains(selectedDateKey)
        val selectedJournals = journals.filter { it.dateKey == selectedDateKey }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${selectedWeton.hari} ${selectedWeton.pasaran} (Neptu ${selectedWeton.neptu})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = Color(0xFFFBBF24)
                        )
                        Text(
                            "Tanggal: $selectedDateKey",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                append(
                                    when {
                                        selectedRelapse -> "Status: Relapse"
                                        selectedChecked -> "Status: Bersih Terverifikasi"
                                        else -> "Status: Belum ditandai"
                                    }
                                )
                                if (selectedFasted) append(" • Puasa Tercatat")
                            },
                            fontSize = 12.sp,
                            color = if (selectedRelapse) Color(0xFFF87171) else Color(0xFF34D399)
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
                        "Belum ada catatan jurnal pada tanggal ${selectedWeton.hari} ${selectedWeton.pasaran} ini.",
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
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, color = Color(0xFF94A3B8))
    }
}

@Composable
fun StatCard(modifier: Modifier, title: String, value: String, accent: Color) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101726))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontSize = 11.sp, color = Color(0xFF94A3B8))
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
fun PanicScreen(
    onClose: () -> Unit,
    onExerciseComplete: () -> Unit
) {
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Mode Darurat (Urge Surfing)",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White)
            }
        }
        Text(
            "Dorongan hanya gelombang sementara selama 10–15 menit. Alihkan fokus sekarang.",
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
                    color = Color(0xFF060A13)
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
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726)),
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
    val moods = listOf("Terkendali", "Puasa", "Fokus", "Godaan Berat")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726)),
            border = BorderStroke(1.dp, Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Jurnal Harian (Tersambung ke Kalender Weton)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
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
                    placeholder = { Text("Tulis refleksi, progres puasa, atau pemicu hari ini...") }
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
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101726)),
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
    fastHistoryCount: Int,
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726)),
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
                Text("NoFap Neo v5.0", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
                        Text("$fastHistoryCount", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF34D399))
                        Text("Sesi Puasa", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${journals.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF38BDF8))
                        Text("Jurnal", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726)),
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
                OutlinedTextField(
                    value = daysBackInput,
                    onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) daysBackInput = it },
                    placeholder = { Text("Contoh: 18 (untuk langsung ke rank Advanced)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val d = daysBackInput.toIntOrNull()
                        if (d != null) {
                            onAdjustStartDays(d)
                            adjustStatusMsg = "Streak diperbarui ke $d hari dan rank otomatis menyesuaikan!"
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

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726)),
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

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101726)),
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

        // Daftar Lengkap 10 Rank Evolusi
        Text("Daftar Lengkap 10 Rank Evolusi", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
        ALL_NEO_RANKS.forEach { item ->
            val unlocked = elapsedDays >= item.minDays
            Card(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (unlocked) item.badgeColor.copy(alpha = 0.45f) else Color(0xFF1E293B)),
                colors = CardDefaults.cardColors(
                    containerColor = if (unlocked) Color(0xFF101726) else Color(0xFF0A0F1C)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RankAvatar(
                        rankId = item.id,
                        modifier = Modifier.size(44.dp),
                        borderColor = if (unlocked) item.badgeColor else Color(0xFF334155)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (unlocked) Color.White else Color(0xFF94A3B8)
                        )
                        Text("${item.minDays}+ Days", fontSize = 12.sp, color = item.badgeColor)
                    }
                    Icon(
                        imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (unlocked) Color(0xFF34D399) else Color(0xFF64748B),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

fun getWetonInfo(year: Int, monthZeroBased: Int, day: Int): WetonInfo {
    val anchor = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(1945, Calendar.AUGUST, 17, 12, 0, 0)
    }
    val target = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(year, monthZeroBased, day, 12, 0, 0)
    }
    val diffDays = ((target.timeInMillis - anchor.timeInMillis) / 86_400_000.0).roundToInt()
    val pasaranList = listOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")
    val pasaranNeptu = listOf(5, 9, 7, 4, 8)
    val pasaranIdx = ((diffDays % 5) + 5) % 5

    val dayOfWeek = target.get(Calendar.DAY_OF_WEEK)
    val hariNames = listOf("", "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
    val hariNeptu = listOf(0, 5, 4, 3, 7, 8, 6, 9)

    val hari = hariNames[dayOfWeek]
    val pasaran = pasaranList[pasaranIdx]
    val totalNeptu = hariNeptu[dayOfWeek] + pasaranNeptu[pasaranIdx]
    return WetonInfo(hari = hari, pasaran = pasaran, neptu = totalNeptu)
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

fun saveFastSessions(list: List<FastSession>): String {
    val arr = JSONArray()
    list.forEach {
        val obj = JSONObject()
        obj.put("id", it.id)
        obj.put("dateKey", it.dateKey)
        obj.put("dateDisplay", it.dateDisplay)
        obj.put("type", it.type)
        obj.put("realHours", it.realHours)
        obj.put("equivHours", it.equivHours)
        obj.put("stemCellUnlocked", it.stemCellUnlocked)
        arr.put(obj)
    }
    return arr.toString()
}

fun loadFastSessions(json: String): List<FastSession> {
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            FastSession(
                id = obj.getLong("id"),
                dateKey = obj.getString("dateKey"),
                dateDisplay = obj.getString("dateDisplay"),
                type = obj.getString("type"),
                realHours = obj.getDouble("realHours"),
                equivHours = obj.getDouble("equivHours"),
                stemCellUnlocked = obj.getBoolean("stemCellUnlocked")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
