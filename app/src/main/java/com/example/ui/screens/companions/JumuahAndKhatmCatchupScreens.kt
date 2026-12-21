package com.example.ui.screens.companions

import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.prefs.UserPreferences
import com.example.domain.model.DailyPrayerSchedule
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

// ─────────────────────────────────────────────────────────────────────────────
// #5 — Complete Live Jumu'ah Master Checklist + Salawat Counter + Last Hour
// ─────────────────────────────────────────────────────────────────────────────

private val jumuahSteps = listOf(
    "ghusl" to ("الاغتسال والتطيّب ولبس أحسن الثياب" to "Ghusl, perfume & best clean attire"),
    "siwak" to ("السواك وتقليم الأظافر" to "Siwak & trimming nails"),
    "kahf" to ("قراءة سورة الكهف" to "Read Surah Al-Kahf"),
    "early" to ("التبكير إلى المسجد وصلاة التحية" to "Arrive early to the Masjid"),
    "listen" to ("الإنصات التام للخطبة دون لغو" to "Listen attentively to the Khutbah"),
    "dua" to ("تحرّي آخر ساعة قبل المغرب للدعاء" to "Seek the final hour before Maghrib for Dua")
)

private object JumuahStore {
    private const val PREF = "noor_jumuah_master"
    fun key(): String = SimpleDateFormat("yyyy-ww", Locale.US).format(Date())
    fun loadSteps(ctx: Context): Set<String> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("steps_${key()}", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
        }.getOrDefault(emptySet())
    }
    fun saveSteps(ctx: Context, set: Set<String>) {
        val arr = JSONArray().apply { set.forEach { put(it) } }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("steps_${key()}", arr.toString()).apply()
    }
    fun loadSalawat(ctx: Context): Int = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("salawat_${key()}", 0)
    fun saveSalawat(ctx: Context, v: Int) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("salawat_${key()}", v).apply()
    }
}

@Composable
fun JumuahMasterScreen(
    prefs: UserPreferences,
    todaySchedule: DailyPrayerSchedule,
    onOpenKahf: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    var checked by remember { mutableStateOf(JumuahStore.loadSteps(context)) }
    var salawat by remember { mutableIntStateOf(JumuahStore.loadSalawat(context)) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val goldenStart = todaySchedule.maghribMillis - 3_600_000L
    val remToGolden = (goldenStart - nowMs).coerceAtLeast(0L)
    val inGoldenHour = nowMs in goldenStart until todaySchedule.maghribMillis
    val goldenLabel = if (inGoldenHour) {
        val left = (todaySchedule.maghribMillis - nowMs).coerceAtLeast(0L)
        val m = left / 60_000L; val s = (left % 60_000L) / 1000L
        L10n.pick(lang, "✨ أنت الآن في ساعة الإجابة! بقي %02d:%02d", "✨ Golden Hour Active! %02d:%02d left").format(Locale.US, m, s)
    } else if (remToGolden > 0L) {
        val h = remToGolden / 3_600_000L; val m = (remToGolden % 3_600_000L) / 60_000L
        L10n.pick(lang, "تبدأ ساعة الإجابة قبل المغرب بعد %02d:%02d س", "Golden Hour starts in %02d:%02d").format(Locale.US, h, m)
    } else {
        L10n.pick(lang, "انقضت ساعة المغرب اليوم — لا تنسَ الدعاء كل حين", "Maghrib passed — continue making Dua anytime")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("jumuah_master_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مُرافق يوم الجمعة الحيّ", "Live Jumu'ah Master"),
            subtitle = L10n.pick(lang, "سنن الجمعة + عدّاد الصلاة على النبي + ساعة الإجابة", "Sunnah checklist, Salawat & Golden Hour"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Schedule, null, tint = if (inGoldenHour) GoldBright else EmeraldPrimary, modifier = Modifier.size(26.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goldenLabel, fontWeight = FontWeight.Bold, color = if (inGoldenHour) GoldBright else MaterialTheme.colorScheme.onSurface)
                            Text(
                                L10n.pick(lang, "بداية الساعة الذهبية: ${L10n.formatPrayerTime(goldenStart, prefs.timezoneId, lang, false)}", "Starts at ${L10n.formatPrayerTime(goldenStart, prefs.timezoneId, lang, false)}"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Built-in Haptic Salawat Counter
            item {
                LiquidGlassCard(
                    onClick = {
                        val next = salawat + 1
                        salawat = next; JumuahStore.saveSalawat(context, next)
                        haptics.performHapticFeedback(if (next % 100 == 0) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
                    }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(L10n.pick(lang, "الصلاة على النبي ﷺ اليوم", "Salawat on Prophet ﷺ"), fontWeight = FontWeight.Bold, color = GoldPrimary)
                            Text(L10n.pick(lang, "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", "O Allah, send peace & blessings upon Muhammad ﷺ"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("$salawat", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = GoldBright)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { ((salawat % 100) / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                        color = GoldPrimary,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onOpenKahf,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Icon(Icons.Rounded.AutoStories, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "فتح سورة الكهف", "Open Al-Kahf"))
                        }
                        OutlinedButton(
                            onClick = { salawat = 0; JumuahStore.saveSalawat(context, 0) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            items(jumuahSteps, key = { it.first }) { (id, labels) ->
                val done = id in checked
                Surface(
                    onClick = {
                        val next = if (done) checked - id else checked + id
                        checked = next; JumuahStore.saveSteps(context, next)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (done) EmeraldPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, if (done) GoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = if (done) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(L10n.pick(lang, labels.first, labels.second), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #6 — Adaptive Smart Khatm Catch-Up Recalculator (604 Madinah Pages)
// ─────────────────────────────────────────────────────────────────────────────

private object KhatmCatchupStore {
    private const val PREF = "noor_khatm_catchup"
    fun loadPage(ctx: Context): Int = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("page", 1).coerceIn(1, 604)
    fun loadDays(ctx: Context): Int = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("days", 30).coerceIn(1, 365)
    fun save(ctx: Context, page: Int, days: Int) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("page", page).putInt("days", days).apply()
    }
}

@Composable
fun AdaptiveKhatmCatchupScreen(onOpenMushaf: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var currentPage by remember { mutableIntStateOf(KhatmCatchupStore.loadPage(context)) }
    var daysLeft by remember { mutableIntStateOf(KhatmCatchupStore.loadDays(context)) }

    val remaining = (604 - currentPage).coerceAtLeast(0)
    val pagesPerDay = if (daysLeft > 0) ceil(remaining.toDouble() / daysLeft.toDouble()).toInt() else remaining
    val pagesPerPrayer = if (pagesPerDay > 0) ceil(pagesPerDay.toDouble() / 5.0).toInt() else 0
    val pctDone = ((currentPage / 604f) * 100f).toInt().coerceIn(0, 100)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("adaptive_khatm_catchup_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "المُصلح الذكي للختمة والتعويض", "Adaptive Khatm Catch-Up"),
            subtitle = L10n.pick(lang, "أعد توزيع المتبقي بعد كل صلاة بلطف دون إحباط", "Instant recalculation per prayer across 604 pages"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(L10n.pick(lang, "تقدّمك الحالي: $pctDone% (صفحة $currentPage / 604)", "Current Progress: $pctDone% (Page $currentPage / 604)"), fontWeight = FontWeight.Bold, color = GoldPrimary)
                        LinearProgressIndicator(
                            progress = { (currentPage / 604f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                            color = EmeraldPrimary,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                Triple(L10n.pick(lang, "صفحات متبقية", "Remaining"), "$remaining", GoldBright),
                                Triple(L10n.pick(lang, "يومياً", "Per Day"), "$pagesPerDay", EmeraldPrimary),
                                Triple(L10n.pick(lang, "بعد كل صلاة", "Per Prayer"), "$pagesPerPrayer", GoldPrimary)
                            ).forEach { (lbl, valTxt, accent) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.14f))
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(lbl, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(valTxt, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = accent)
                                }
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Text(L10n.pick(lang, "صفحتك الحالية في المصحف: $currentPage", "Current Page: $currentPage"), fontWeight = FontWeight.Bold)
                    Slider(
                        value = currentPage.toFloat(),
                        onValueChange = {
                            currentPage = it.toInt().coerceIn(1, 604)
                            KhatmCatchupStore.save(context, currentPage, daysLeft)
                        },
                        valueRange = 1f..604f,
                        colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = EmeraldPrimary)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(L10n.pick(lang, "الأيام المتبقية لهدف الختمة: $daysLeft يوم", "Days Left Until Goal: $daysLeft days"), fontWeight = FontWeight.Bold)
                    Slider(
                        value = daysLeft.toFloat(),
                        onValueChange = {
                            daysLeft = it.toInt().coerceIn(1, 90)
                            KhatmCatchupStore.save(context, currentPage, daysLeft)
                        },
                        valueRange = 1f..90f,
                        colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = GoldPrimary)
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onOpenMushaf,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Icon(Icons.Rounded.Mosque, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "متابعة القراءة في المصحف", "Continue Reading in Mushaf"))
                    }
                }
            }
        }
    }
}
