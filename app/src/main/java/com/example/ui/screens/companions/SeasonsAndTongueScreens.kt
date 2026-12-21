package com.example.ui.screens.companions

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.HijriDateModel
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// #7 — Sacred Seasons Planner (Ramadan, Last 10 Nights & Dhul Hijjah)
// ─────────────────────────────────────────────────────────────────────────────

private fun approxHijriDaysUntil(today: HijriDateModel, targetMonth: Int, targetDay: Int): Int {
    val curTotal = (today.month - 1) * 29.5 + today.day
    val tgtTotal = (targetMonth - 1) * 29.5 + targetDay
    val diff = tgtTotal - curTotal
    return if (diff >= 0) diff.toInt() else (diff + 354.36).toInt()
}

private object SeasonsStore {
    private const val PREF = "noor_sacred_seasons"
    fun loadChecked(ctx: Context): Set<String> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("checked", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.toSet()
        }.getOrDefault(emptySet())
    }

    fun saveChecked(ctx: Context, set: Set<String>) {
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("checked", arr.toString()).apply()
    }
}

private data class SeasonMilestone(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val month: Int,
    val day: Int,
    val accent: Color
)

@Composable
fun SacredSeasonsPlannerScreen(hijriToday: HijriDateModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    var checked by remember { mutableStateOf(SeasonsStore.loadChecked(context)) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Ramadan, 1=Last10, 2=DhulHijjah

    val milestones = remember(hijriToday) {
        listOf(
            SeasonMilestone("ramadan", "رمضان المبارك", "Ramadan", 9, 1, EmeraldPrimary),
            SeasonMilestone("laylat", "العشر الأواخر", "Last 10 Nights", 9, 21, GoldPrimary),
            SeasonMilestone("dhul", "عشر ذي الحجة", "Dhul Hijjah 10", 12, 1, GoldBright),
            SeasonMilestone("arafah", "يوم عرفة", "Day of Arafah", 12, 9, Color(0xFF26B37E)),
            SeasonMilestone("ashura", "يوم عاشوراء", "Ashura", 1, 10, Color(0xFF38BDF8))
        ).sortedBy { approxHijriDaysUntil(hijriToday, it.month, it.day) }
    }

    val nearest = milestones.first()
    val nearestDays = approxHijriDaysUntil(hijriToday, nearest.month, nearest.day)
    val arcProgress = (1f - (nearestDays / 354f)).coerceIn(0.05f, 1f)
    val animatedSweep by animateFloatAsState(arcProgress * 360f, tween(520), label = "season_arc")

    val checklistItems = when (activeTab) {
        0 -> listOf(
            "ram_1" to L10n.pick(lang, "قضاء ما بقي من أيام رمضان الماضي", "Complete any remaining Qada fasts"),
            "ram_2" to L10n.pick(lang, "تجديد التوبة وردّ المظالم وتصفية القلب", "Renew repentance and clear any grievances"),
            "ram_3" to L10n.pick(lang, "وضع خطة ختمة واقعية متدرجة قبل دخول الشهر", "Plan a realistic Quran Khatm schedule"),
            "ram_4" to L10n.pick(lang, "تقليص المشتتات الرقمية وتخصيص وقت هادئ للقرآن", "Trim digital distractions for quiet worship"),
            "ram_5" to L10n.pick(lang, "تجهيز مبلغ الصدقة وتفطير الصائمين مبكراً", "Set aside charity & iftar sharing budget")
        )
        1 -> listOf(
            "l10_1" to L10n.pick(lang, "إحياء ليلة القدر بدعاء العفو الجامع", "Repeat the comprehensive pardon dua"),
            "l10_2" to L10n.pick(lang, "صلاة القيام بطمأنينة ولو بركعات قليلة متقنة", "Pray night prayer calmly with focus"),
            "l10_3" to L10n.pick(lang, "صدقة سرية ولو يسيرة في كل ليلة وترية", "Give a quiet charity on every odd night"),
            "l10_4" to L10n.pick(lang, "إخراج زكاة الفطر قبل صلاة العيد بموعدها", "Pay Zakat al-Fitr before Eid prayer"),
            "l10_5" to L10n.pick(lang, "الاعتكاف الجزئي أو الخلوة الهادئة في المسجد", "Take calm retreat / reflection hours")
        )
        else -> listOf(
            "dh_1" to L10n.pick(lang, "الإكثار من التهليل والتكبير والتحميد", "Increase Takbeer, Tahleel & Tahmid"),
            "dh_2" to L10n.pick(lang, "صيام ما تيسّر من التسع الأولى لا سيما عرفة", "Fast early days, especially Day of Arafah"),
            "dh_3" to L10n.pick(lang, "الاستعداد للأضحية والصدقة على المحتاجين", "Prepare Udhiyah / charity for families"),
            "dh_4" to L10n.pick(lang, "ترتيب قائمة أدعية يوم عرفة الخاصة بك", "Write your focused Day of Arafah dua list"),
            "dh_5" to L10n.pick(lang, "إحياء سنن العيد وصلة الأرحام والفرح المشروع", "Revive Eid Sunnahs and family warmth")
        )
    }

    val oddNights = listOf(21, 23, 25, 27, 29)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مخطط مواسم الخير والطاعات", "Sacred Seasons Planner"),
            subtitle = L10n.pick(
                lang,
                "اليوم: ${hijriToday.day} ${hijriToday.monthNameAr} ${hijriToday.year} هـ",
                "Today: ${hijriToday.day} ${hijriToday.monthNameEn} ${hijriToday.year} AH"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(106.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 10.dp.toPx()
                                val inset = stroke / 2f
                                drawArc(
                                    color = nearest.accent.copy(alpha = 0.16f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(EmeraldPrimary, GoldPrimary, GoldBright)),
                                    startAngle = -90f,
                                    sweepAngle = animatedSweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$nearestDays",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.goldAccent
                                )
                                Text(
                                    text = L10n.pick(lang, "يوم", "days"),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "الموسم الأقرب", "Next Sacred Season"),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.emeraldAccent
                            )
                            Text(
                                text = L10n.pick(lang, nearest.titleAr, nearest.titleEn),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = L10n.pick(lang, "العدّاد تقريبي وفق التاريخ الهجري الحالي على جهازك.", "Estimated from your current device Hijri calendar."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    milestones.drop(1).chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { m ->
                                val days = approxHijriDaysUntil(hijriToday, m.month, m.day)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = m.accent.copy(alpha = 0.12f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(L10n.pick(lang, m.titleAr, m.titleEn), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text("${days}ي", style = MaterialTheme.typography.labelMedium, color = m.accent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "متابع الليالي الوترية (ليلة القدر)", "Odd Nights Tracker"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        oddNights.forEach { n ->
                            val key = "odd_$n"
                            val done = key in checked
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    checked = if (done) checked - key else checked + key
                                    SeasonsStore.saveChecked(context, checked)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (done) GoldPrimary.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (done) GoldPrimary else Color.Transparent),
                                modifier = Modifier.weight(1f).heightIn(min = 54.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text("$n", fontWeight = FontWeight.Bold, color = if (done) colors.goldAccent else MaterialTheme.colorScheme.onSurface)
                                    if (done) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = GoldBright, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to L10n.pick(lang, "رمضان", "Ramadan"),
                        1 to L10n.pick(lang, "العشر الأواخر", "Last 10"),
                        2 to L10n.pick(lang, "ذو الحجة", "Dhul Hijjah")
                    ).forEach { (idx, label) ->
                        val active = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) EmeraldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, if (active) EmeraldPrimary else Color.Transparent),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            items(checklistItems, key = { it.first }) { (key, title) ->
                val done = key in checked
                LiquidGlassCard(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        checked = if (done) checked - key else checked + key
                        SeasonsStore.saveChecked(context, checked)
                    },
                    goldBorder = done
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (done) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (done) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #8 — Tongue Guard & Kaffarat al-Majlis Serenity Meter
// ─────────────────────────────────────────────────────────────────────────────

private object TongueStore {
    private const val PREF = "noor_tongue_guard"
    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun loadDayScore(ctx: Context, key: String = todayKey()): Int {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("score_$key", 100)
    }

    fun loadDaySlips(ctx: Context): Int {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("slips_${todayKey()}", 0)
    }

    fun loadDayKaffarah(ctx: Context): Int {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("kaf_${todayKey()}", 0)
    }

    fun saveToday(ctx: Context, slips: Int, kaffarah: Int) {
        val score = (100 - slips * 12 + kaffarah * 10).coerceIn(0, 100)
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putInt("slips_${todayKey()}", slips)
            .putInt("kaf_${todayKey()}", kaffarah)
            .putInt("score_${todayKey()}", score)
            .apply()
    }

    fun last7Days(ctx: Context): List<Int> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val now = System.currentTimeMillis()
        return (6 downTo 0).map { offset ->
            val key = sdf.format(Date(now - offset * 86_400_000L))
            loadDayScore(ctx, key)
        }
    }
}

@Composable
fun TongueGuardScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    var slips by remember { mutableIntStateOf(TongueStore.loadDaySlips(context)) }
    var kaffarah by remember { mutableIntStateOf(TongueStore.loadDayKaffarah(context)) }
    var showKaffarahDialog by remember { mutableStateOf(false) }

    val purity = (100 - slips * 12 + kaffarah * 10).coerceIn(0, 100)
    val animatedSweep by animateFloatAsState((purity / 100f) * 360f, tween(450), label = "tongue_purity")
    val gaugeColor = when {
        purity >= 80 -> EmeraldPrimary
        purity >= 55 -> GoldPrimary
        else -> Color(0xFFE57373)
    }
    val history = remember(slips, kaffarah) { TongueStore.last7Days(context) }

    val slipTriggers = listOf(
        L10n.pick(lang, "غيبة أو ذكر عيب شخص", "Backbiting"),
        L10n.pick(lang, "جدال عقيم بلا فائدة", "Pointless Argument"),
        L10n.pick(lang, "كلام لا يعنيني (لغو)", "Vain Talk"),
        L10n.pick(lang, "كلمة قاسية أو انفعال", "Harsh Word")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "ميزان حفظ اللسان وكفارة المجلس", "Tongue Guard & Kaffarah"),
            subtitle = L10n.pick(lang, "راقب صفاء يومك بلطف وبادر فوراً بالتوبة وكفارة المجلس", "Track daily speech purity with instant Kaffarat al-Majlis"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(164.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 12.dp.toPx()
                                val inset = stroke / 2f
                                drawArc(
                                    color = gaugeColor.copy(alpha = 0.16f),
                                    startAngle = 140f,
                                    sweepAngle = 260f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(gaugeColor, GoldBright, gaugeColor)),
                                    startAngle = 140f,
                                    sweepAngle = (purity / 100f) * 260f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$purity%",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = gaugeColor
                                )
                                Text(
                                    text = L10n.pick(lang, "صفاء اللسان اليوم", "Speech Purity"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = L10n.pick(lang, "مَن كان يؤمن بالله واليوم الآخر فليقل خيراً أو ليصمت", "Speak what is good, or remain peacefully silent"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.goldAccent,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showKaffarahDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier.weight(1.4f).heightIn(min = 50.dp).testTag("tongue_kaffarah_btn")
                            ) {
                                Icon(Icons.Rounded.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(L10n.pick(lang, "كفارة المجلس", "Kaffarat al-Majlis"), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    slips = 0
                                    kaffarah = 0
                                    TongueStore.saveToday(context, 0, 0)
                                },
                                modifier = Modifier.weight(0.8f).heightIn(min = 50.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Text(
                        text = L10n.pick(lang, "سجّل زلّة لسان لتداركها بالاستغفار فوراً", "Log a Slip to Correct Gently"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    slipTriggers.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { trigger ->
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        slips += 1
                                        TongueStore.saveToday(context, slips, kaffarah)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFE57373).copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color(0xFFE57373).copy(alpha = 0.35f)),
                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                        Text(trigger, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = L10n.pick(lang, "اليوم: $slips زلات مسجلة · $kaffarah كفارات واستغفار", "Today: $slips slips · $kaffarah corrections"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "صفاء اللسان خلال آخر ٧ أيام", "7-Day Serenity Trend"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(84.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        history.forEachIndexed { idx, value ->
                            val frac = (value / 100f).coerceIn(0.08f, 1f)
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((62 * frac).dp)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(if (value >= 80) EmeraldPrimary else if (value >= 55) GoldPrimary else Color(0xFFE57373))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("${value}%", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Text(L10n.pick(lang, "بديل فوري بدل الجدال أو اللغو", "Instant Dhikr Alternative"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.emeraldAccent)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 23.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = L10n.pick(lang, "كلما هممت بقول ما لا ينفع، حوّل طاقتك إلى كلمتين ثقيلتين في الميزان.", "Whenever tempted to argue or gossip, shift immediately into two light words heavy on the scale."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showKaffarahDialog) {
        AlertDialog(
            onDismissRequest = { showKaffarahDialog = false },
            title = { Text(L10n.pick(lang, "دعاء كفارة المجلس", "Kaffarat al-Majlis")) },
            text = {
                Text(
                    text = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ.",
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = 24.sp,
                    lineHeight = 42.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        kaffarah += 1
                        TongueStore.saveToday(context, slips, kaffarah)
                        showKaffarahDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text(L10n.pick(lang, "قرأتها (+10% صفاء)", "Recited (+10%)"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showKaffarahDialog = false }) { Text(L10n.pick(lang, "إغلاق", "Close")) }
            }
        )
    }
}
