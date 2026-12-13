package com.example.ui.screens

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PrayerName
import com.example.security.NoorCryptoVault
import com.example.security.NoorEncryptedPrefs
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class KhushuSessionLog(
    val id: String,
    val dateKey: String,
    val durationMinutes: Int,
    val dhikrCount: Int,
    val dndSilenced: Boolean
)

data class KhushuHistoryState(
    val totalSessions: Int = 0,
    val totalMinutes: Int = 0,
    val totalDhikr: Int = 0,
    val recentLogs: List<KhushuSessionLog> = emptyList()
)

/**
 * Hardware AES-256-GCM + RFC-5869 HKDF HMAC-SHA256 verified store for
 * Khushu & Mosque Focus sessions.
 */
object KhushuSessionStore {
    private const val PREF_FILE = "noor_khushu_sessions"
    private const val KEY_STATE = "khushu_history_json"
    private const val KEY_SEAL = "khushu_history_hkdf_seal"
    private const val HMAC_DOMAIN = "khushu_sessions_v1"

    fun load(context: Context): KhushuHistoryState {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val raw = prefs.getString(KEY_STATE, "").orEmpty()
        if (raw.isBlank()) return KhushuHistoryState()
        val seal = prefs.getString(KEY_SEAL, "").orEmpty()
        val ok = seal.isNotBlank() && NoorCryptoVault.verifyDomainHmac(
            domain = HMAC_DOMAIN,
            data = raw,
            expectedHex = seal
        )
        if (!ok) return KhushuHistoryState()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return KhushuHistoryState()
        val logsArr = root.optJSONArray("logs") ?: JSONArray()
        val logs = buildList {
            for (i in 0 until logsArr.length()) {
                val item = logsArr.optJSONObject(i) ?: continue
                val id = item.optString("id")
                if (id.isNotBlank()) {
                    add(
                        KhushuSessionLog(
                            id = id,
                            dateKey = item.optString("dateKey", ""),
                            durationMinutes = item.optInt("durationMinutes", 0),
                            dhikrCount = item.optInt("dhikrCount", 0),
                            dndSilenced = item.optBoolean("dndSilenced", false)
                        )
                    )
                }
            }
        }
        return KhushuHistoryState(
            totalSessions = root.optInt("totalSessions", 0),
            totalMinutes = root.optInt("totalMinutes", 0),
            totalDhikr = root.optInt("totalDhikr", 0),
            recentLogs = logs
        )
    }

    fun recordSession(
        context: Context,
        durationMinutes: Int,
        dhikrCount: Int,
        dndSilenced: Boolean
    ): KhushuHistoryState {
        val safeMinutes = durationMinutes.coerceAtLeast(1)
        val safeDhikr = dhikrCount.coerceAtLeast(0)
        val current = load(context)
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
        val entry = KhushuSessionLog(
            id = UUID.randomUUID().toString(),
            dateKey = dateKey,
            durationMinutes = safeMinutes,
            dhikrCount = safeDhikr,
            dndSilenced = dndSilenced
        )
        val next = KhushuHistoryState(
            totalSessions = current.totalSessions + 1,
            totalMinutes = current.totalMinutes + safeMinutes,
            totalDhikr = current.totalDhikr + safeDhikr,
            recentLogs = (listOf(entry) + current.recentLogs).take(30)
        )
        persist(context, next)
        return next
    }

    fun clearAll(context: Context) {
        NoorEncryptedPrefs.open(context, PREF_FILE).clear()
    }

    private fun persist(context: Context, state: KhushuHistoryState) {
        val arr = JSONArray()
        state.recentLogs.forEach { log ->
            arr.put(
                JSONObject().apply {
                    put("id", log.id)
                    put("dateKey", log.dateKey)
                    put("durationMinutes", log.durationMinutes)
                    put("dhikrCount", log.dhikrCount)
                    put("dndSilenced", log.dndSilenced)
                }
            )
        }
        val root = JSONObject().apply {
            put("totalSessions", state.totalSessions)
            put("totalMinutes", state.totalMinutes)
            put("totalDhikr", state.totalDhikr)
            put("logs", arr)
        }.toString()
        val seal = NoorCryptoVault.computeDomainHmac(domain = HMAC_DOMAIN, data = root)
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.putString(KEY_STATE, root)
        prefs.putString(KEY_SEAL, seal)
    }
}

@Composable
fun KhushuMosqueModeScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val dashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()
    KhushuMosqueModeContent(
        nextPrayer = dashboard.nextPrayerInfo.nextPrayer,
        onBack = onBack
    )
}

@Composable
fun KhushuMosqueModeContent(
    nextPrayer: PrayerName,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationManager = remember {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    }
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    var dndAccessGranted by remember {
        mutableStateOf(runCatching { notificationManager?.isNotificationPolicyAccessGranted == true }.getOrDefault(false))
    }
    var ringerMode by remember {
        mutableIntStateOf(runCatching { audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL }.getOrDefault(AudioManager.RINGER_MODE_NORMAL))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dndAccessGranted = runCatching { notificationManager?.isNotificationPolicyAccessGranted == true }.getOrDefault(false)
                ringerMode = runCatching { audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var history by remember { mutableStateOf(KhushuHistoryState()) }
    LaunchedEffect(Unit) {
        history = withContext(Dispatchers.IO) { KhushuSessionStore.load(context) }
    }

    val durationPresets = remember { listOf(15, 30, 45, 60) }
    var selectedDurationMin by rememberSaveable { mutableIntStateOf(30) }
    var enableAutoDnd by rememberSaveable { mutableStateOf(true) }
    var sessionActive by rememberSaveable { mutableStateOf(false) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(selectedDurationMin * 60) }
    var sessionDhikrCount by rememberSaveable { mutableIntStateOf(0) }
    var previousDndFilter by remember { mutableStateOf<Int?>(null) }
    var dndAppliedInSession by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val dhikrPhrases = remember(lang) {
        listOf(
            "سبحان الله",
            "الحمد لله",
            "لا إله إلا الله",
            "الله أكبر",
            "أستغفر الله العظيم"
        )
    }

    fun restoreDeviceDndSafely() {
        val prev = previousDndFilter
        if (dndAppliedInSession && prev != null && notificationManager != null) {
            runCatching {
                if (notificationManager.isNotificationPolicyAccessGranted) {
                    notificationManager.setInterruptionFilter(prev)
                }
            }
        }
        dndAppliedInSession = false
        previousDndFilter = null
    }

    fun endSession(completedFullDuration: Boolean) {
        if (!sessionActive) return
        val elapsedSec = ((selectedDurationMin * 60) - remainingSeconds).coerceAtLeast(60)
        val recordedMin = if (completedFullDuration) selectedDurationMin else (elapsedSec / 60).coerceAtLeast(1)
        val count = sessionDhikrCount
        val usedDnd = dndAppliedInSession
        sessionActive = false
        restoreDeviceDndSafely()
        scope.launch {
            history = withContext(Dispatchers.IO) {
                KhushuSessionStore.recordSession(
                    context = context,
                    durationMinutes = recordedMin,
                    dhikrCount = count,
                    dndSilenced = usedDnd
                )
            }
        }
        statusBanner = L10n.pick(
            lang,
            "تقبّل الله طاعتك 🤍 تم تسجيل $recordedMin دقيقة خشوع و $count تسبيحة",
            "May Allah accept your prayer 🤍 Recorded $recordedMin min Khushu & $count dhikr"
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            restoreDeviceDndSafely()
        }
    }

    LaunchedEffect(sessionActive) {
        while (sessionActive && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            if (remainingSeconds == 0) {
                endSession(completedFullDuration = true)
            }
        }
    }

    BackHandler(enabled = sessionActive) {
        endSession(completedFullDuration = false)
    }

    fun startSession() {
        sessionDhikrCount = 0
        remainingSeconds = selectedDurationMin * 60
        statusBanner = null
        if (enableAutoDnd && dndAccessGranted && notificationManager != null) {
            runCatching {
                previousDndFilter = notificationManager.currentInterruptionFilter
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
                dndAppliedInSession = true
            }
        } else {
            dndAppliedInSession = false
        }
        sessionActive = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("khushu_mosque_mode_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "وضع الخشوع والمسجد 🕌", "Khushu & Mosque Focus Mode 🕌"),
            subtitle = L10n.pick(
                lang,
                "تهدئة الهاتف في بيت الله · عدّاد صامت للذكر والتسبيح · حماية من الإشعارات المشتتة",
                "Silence distractions in the Mosque · Silent tactile Dhikr · Serene prayer focus"
            ),
            onBack = {
                if (sessionActive) endSession(completedFullDuration = false)
                onBack()
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            statusBanner?.let { banner ->
                item(key = "khushu_status_banner") {
                    LiquidGlassCard(goldBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SemanticSuccess)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = SemanticSuccess,
                                modifier = Modifier.testTag("khushu_completion_banner")
                            )
                        }
                    }
                }
            }

            if (sessionActive) {
                // Active Distraction-Free OLED Mosque Sanctuary Card
                item(key = "khushu_active_sanctuary") {
                    val mins = remainingSeconds / 60
                    val secs = remainingSeconds % 60
                    val formattedTime = String.format(Locale.ENGLISH, "%02d:%02d", mins, secs)
                    val activePhrase = dhikrPhrases[(sessionDhikrCount / 33) % dhikrPhrases.size]

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF04130F),
                                        Color(0xFF072119),
                                        Color(0xFF030C09)
                                    )
                                )
                            )
                            .border(1.6.dp, GoldBright.copy(alpha = 0.72f), RoundedCornerShape(26.dp))
                            .padding(22.dp)
                            .testTag("khushu_active_panel")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(GoldPrimary.copy(alpha = 0.16f))
                                    .border(1.dp, GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.DoNotDisturbOn, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (dndAppliedInSession) {
                                        L10n.pick(lang, "وضع المسجد الصامت مفعّل ✓", "Mosque Silent DND Active ✓")
                                    } else {
                                        L10n.pick(lang, "وضع الخشوع الهادئ نشط", "Calm Khushu Focus Active")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright
                                )
                            }

                            Text(
                                text = formattedTime,
                                fontSize = 54.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.testTag("khushu_timer_text")
                            )

                            Text(
                                text = L10n.pick(
                                    lang,
                                    "﴿ قَدْ أَفْلَحَ الْمُؤْمِنُونَ ۝ الَّذِينَ هُمْ فِي صَلَاتِهِمْ خَاشِعُونَ ﴾",
                                    "\"Successful indeed are the believers, who are humble in their prayers.\""
                                ),
                                fontFamily = AmiriFontFamily,
                                fontSize = 20.sp,
                                lineHeight = 32.sp,
                                color = GoldBright,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = L10n.pick(
                                    lang,
                                    "الصلاة القادمة: ${L10n.prayerName(nextPrayer, lang)}",
                                    "Next Prayer: ${L10n.prayerName(nextPrayer, lang)}"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.80f)
                            )

                            // Silent Haptic-Only Tasbih Circle
                            Box(
                                modifier = Modifier
                                    .size(148.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.25f))
                                    .border(2.dp, GoldBright.copy(alpha = 0.78f), CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        sessionDhikrCount += 1
                                    }
                                    .testTag("khushu_silent_tasbih_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = GoldBright, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "$sessionDhikrCount",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = activePhrase,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = L10n.pick(lang, "تسبيح صامت", "Silent Tap"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                }
                            }

                            Button(
                                onClick = { endSession(completedFullDuration = false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1F3A31),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("khushu_end_btn")
                            ) {
                                Icon(Icons.Rounded.StopCircle, contentDescription = null, tint = GoldBright)
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "إنهاء الجلسة واستعادة وضع الهاتف", "End Session & Restore Phone Audio"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // Pre-session setup & Device Audio / DND integration
                item(key = "khushu_setup_card") {
                    LiquidGlassCard(strong = true, goldBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Mosque, contentDescription = null, tint = noorColors.goldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(lang, "تجهيز جلسة الخشوع والصلاة", "Prepare Prayer & Mosque Focus"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = L10n.pick(lang, "اختر مدة الخلوة في المسجد:", "Choose Focus Duration:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(durationPresets, key = { "dur_$it" }) { mins ->
                                LiquidGlassChip(
                                    label = L10n.pick(lang, "$mins دقيقة", "$mins min"),
                                    selected = selectedDurationMin == mins,
                                    onClick = { selectedDurationMin = mins },
                                    modifier = Modifier.testTag("khushu_preset_$mins")
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        // Real Android Notification Policy (Do Not Disturb) status row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = L10n.pick(lang, "كتم المكالمات والإشعارات أثناء الخشوع", "Auto Silence Pings (DND) in Mosque"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (dndAccessGranted) {
                                            L10n.pick(
                                                lang,
                                                "مُصرّح به ✓ — يُفعَّل عند البدء ويُستعاد تلقائياً (مع إبقاء المنبهات والأذان)",
                                                "Permission granted ✓ — restores automatically on exit (alarms stay active)"
                                            )
                                        } else {
                                            L10n.pick(
                                                lang,
                                                "اختياري: يتطلب إذن «عدم الإزعاج» لكتم الهاتف تلقائياً",
                                                "Optional: requires Android Do Not Disturb access to silence automatically"
                                            )
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (dndAccessGranted) SemanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = enableAutoDnd,
                                onCheckedChange = { enableAutoDnd = it },
                                modifier = Modifier.testTag("khushu_auto_dnd_switch")
                            )
                        }

                        AnimatedVisibility(visible = enableAutoDnd && !dndAccessGranted, enter = fadeIn(), exit = fadeOut()) {
                            Column {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                L10n.pick(lang, "افتح إعدادات النظام ← عدم الإزعاج لمنح الإذن", "Open System Settings -> Do Not Disturb to grant access"),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("khushu_grant_dnd_btn"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(L10n.pick(lang, "منح إذن الصامت التلقائي في النظام", "Grant Automatic Silent / DND Access"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { startSession() },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("khushu_start_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(lang, "ابدأ وضع الخشوع والمسجد ($selectedDurationMin د)", "Start Mosque Focus ($selectedDurationMin min)"),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Encrypted Khushu Statistics & Recent Sessions
            item(key = "khushu_stats_summary") {
                val ringerStatusLabel = when (ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> L10n.pick(lang, "وضع الهاتف الآن: صامت ✓", "Device Ringer: Silent ✓")
                    AudioManager.RINGER_MODE_VIBRATE -> L10n.pick(lang, "وضع الهاتف الآن: اهتزاز", "Device Ringer: Vibrate")
                    else -> L10n.pick(lang, "وضع الهاتف الآن: رنين عادي", "Device Ringer: Normal Sound")
                }
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = noorColors.goldAccent)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "حصاد ساعات الخشوع والمحاسبة", "Khushu Focus Summary"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "الجلسات: ${history.totalSessions} · الدقائق: ${history.totalMinutes} د · التسبيح الصامت: ${history.totalDhikr}",
                            "Sessions: ${history.totalSessions} · Minutes: ${history.totalMinutes} min · Silent Dhikr: ${history.totalDhikr}"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("khushu_stats_text")
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = ringerStatusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (history.recentLogs.isNotEmpty()) {
                items(history.recentLogs.take(6), key = { "khushu_log_${it.id}" }) { log ->
                    LiquidGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "${log.dateKey} · ${log.durationMinutes} دقيقة خشوع",
                                        "${log.dateKey} · ${log.durationMinutes} min focus"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "تسبيح صامت: ${log.dhikrCount}" + if (log.dndSilenced) " · تم كتم التنبيهات ✓" else "",
                                        "Silent Dhikr: ${log.dhikrCount}" + if (log.dndSilenced) " · Auto DND ✓" else ""
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SemanticSuccess)
                        }
                    }
                }
            }
        }
    }
}
