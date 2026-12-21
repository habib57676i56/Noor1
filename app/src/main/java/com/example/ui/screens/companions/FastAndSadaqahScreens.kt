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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.prefs.UserPreferences
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HijriDateModel
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// #7 — Sunnah Fast & White Days (13-14-15) Planner
// ─────────────────────────────────────────────────────────────────────────────

private object FastLogStore {
    private const val PREF = "noor_sunnah_fast_planner"
    fun loadDays(ctx: Context): Set<String> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("days", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
        }.getOrDefault(emptySet())
    }
    fun saveDays(ctx: Context, set: Set<String>) {
        val arr = JSONArray().apply { set.forEach { put(it) } }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("days", arr.toString()).apply()
    }
}

@Composable
fun SunnahFastPlannerScreen(
    prefs: UserPreferences,
    todaySchedule: DailyPrayerSchedule,
    hijriToday: HijriDateModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current
    var fastedDays by remember { mutableStateOf(FastLogStore.loadDays(context)) }
    var filterMode by remember { mutableIntStateOf(0) } // 0=All, 1=White Days, 2=Mon/Thu
    val suhoorEnd = todaySchedule.fajrMillis - 10 * 60_000L

    val whiteDays = remember(prefs.hijriAdjustmentDays) {
        HijriCalendarEngine.getCurrentOrNextWhiteDays(prefs.hijriAdjustmentDays)
    }
    val isSacredNow = HijriCalendarEngine.isSacredMonth(hijriToday.month)
    val whiteMonthNameAr = whiteDays.firstOrNull()?.hijri?.monthNameAr ?: hijriToday.monthNameAr
    val whiteMonthNameEn = whiteDays.firstOrNull()?.hijri?.monthNameEn ?: hijriToday.monthNameEn
    val whiteMonthIsSacred = whiteDays.firstOrNull()?.let { HijriCalendarEngine.isSacredMonth(it.hijri.month) } ?: isSacredNow

    val upcoming = remember(prefs.hijriAdjustmentDays) {
        val cal = Calendar.getInstance()
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val lblFmt = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
        (0 until 30).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
            val dow = c.get(Calendar.DAY_OF_WEEK)
            val realHijri = HijriCalendarEngine.gregorianToHijri(
                year = c.get(Calendar.YEAR),
                month = c.get(Calendar.MONTH) + 1,
                day = c.get(Calendar.DAY_OF_MONTH),
                dayAdjustment = prefs.hijriAdjustmentDays
            )
            val isMonThu = dow == Calendar.MONDAY || dow == Calendar.THURSDAY
            val isWhite = realHijri.day in 13..15 && !(realHijri.month == 12 && realHijri.day == 13)
            Triple(keyFmt.format(c.time), lblFmt.format(c.time), Triple(isMonThu, isWhite, realHijri))
        }
    }

    val filteredUpcoming = remember(upcoming, filterMode) {
        when (filterMode) {
            1 -> upcoming.filter { it.third.second }
            2 -> upcoming.filter { it.third.first }
            else -> upcoming
        }
    }

    val shortGregFmt = remember { SimpleDateFormat("EEE d MMM", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("sunnah_fast_planner_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مخطط الصيام النبوي والأيام البيض", "Sunnah Fast & White Days"),
            subtitle = L10n.pick(lang, "الإثنين والخميس + ١٣-١٤-١٥ ($whiteMonthNameAr) + السحور والإفطار", "Mon/Thu · 13-14-15 $whiteMonthNameEn · Suhoor & Iftar"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Dedicated White Days (13, 14, 15) Spotlight Card — prominently surfaces Rajab & Sacred Months
            if (whiteDays.isNotEmpty()) {
                item(key = "white_days_spotlight") {
                    val firstOffset = whiteDays.first().daysFromToday
                    val countdownText = when (firstOffset) {
                        0 -> L10n.pick(lang, "تبدأ اليوم!", "Starts Today!")
                        1 -> L10n.pick(lang, "تبدأ غداً بإذن الله", "Starts Tomorrow!")
                        else -> L10n.pick(lang, "بعد $firstOffset أيام", "In $firstOffset days")
                    }
                    LiquidGlassCard(strong = true, goldBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "الأيام البيض — ١٣، ١٤، ١٥ $whiteMonthNameAr",
                                        "White Days — 13, 14, 15 $whiteMonthNameEn"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright
                                )
                                if (whiteMonthIsSacred) {
                                    Text(
                                        text = L10n.pick(lang, "في شهر حرام (الأشهر الحرم) ✨", "During a Sacred Month ✨"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = GoldPrimary.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = countdownText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            whiteDays.forEach { wd ->
                                val logged = wd.key in fastedDays
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val next = if (logged) fastedDays - wd.key else fastedDays + wd.key
                                        fastedDays = next; FastLogStore.saveDays(context, next)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (logged) EmeraldPrimary.copy(alpha = 0.26f) else GoldPrimary.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, if (logged) EmeraldPrimary else GoldBright.copy(alpha = 0.55f)),
                                    modifier = Modifier.weight(1f).heightIn(min = 66.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "${wd.hijri.day} ${wd.hijri.monthNameAr}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (logged) EmeraldPrimary else GoldBright,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = shortGregFmt.format(wd.gregorian.time),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        if (logged) {
                                            Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "تنبيه فقهي موثّق: صيام الأيام البيض (١٣، ١٤، ١٥) سُنّة نبوية ثابتة في كل شهر هجري ومنها شهر رجب الحرام. أما تخصيص أيام أخرى في رجب بأجر مخصوص فلم يثبت فيه حديث صحيح.",
                                "Authentic note: Fasting the 3 White Days (13, 14, 15) is a verified Sunnah every Hijri month including Sacred Rajab, while singling out other days of Rajab with special rewards is not established in authentic hadith."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.NightsStay, null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "مواقيت الصيام اليوم (${prefs.cityNameAr})", "Fasting Times Today (${prefs.cityNameEn})"),
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "اليوم الهجري: ${hijriToday.day} ${hijriToday.monthNameAr} ${hijriToday.year} هـ · مجموع ما صُمتَ: ${fastedDays.size}",
                                    "Hijri: ${hijriToday.day} ${hijriToday.monthNameEn} ${hijriToday.year} AH · Logged: ${fastedDays.size}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            Triple(L10n.pick(lang, "إمساك السحور", "Suhoor Ends"), L10n.formatPrayerTime(suhoorEnd, prefs.timezoneId, lang, false), GoldBright),
                            Triple(L10n.pick(lang, "أذان الفجر", "Fajr"), L10n.formatPrayerTime(todaySchedule.fajrMillis, prefs.timezoneId, lang, false), EmeraldPrimary),
                            Triple(L10n.pick(lang, "الإفطار (المغرب)", "Iftar"), L10n.formatPrayerTime(todaySchedule.maghribMillis, prefs.timezoneId, lang, false), GoldPrimary)
                        ).forEach { (lbl, tm, accent) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .border(0.9.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(lbl, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text(tm, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to L10n.pick(lang, "٣٠ يوماً القادمة", "Next 30 Days"),
                        1 to L10n.pick(lang, "الأيام البيض", "White Days"),
                        2 to L10n.pick(lang, "إثنين / خميس", "Mon / Thu")
                    ).forEach { (code, label) ->
                        val selected = filterMode == code
                        Surface(
                            onClick = { filterMode = code },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) GoldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, if (selected) GoldPrimary else Color.Transparent),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            items(filteredUpcoming, key = { it.first }) { (key, label, meta) ->
                val (isMonThu, isWhite, realHijri) = meta
                val isLogged = key in fastedDays
                val badgeColor = when {
                    isWhite -> GoldBright
                    isMonThu -> EmeraldPrimary
                    else -> Color.Gray
                }
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val next = if (isLogged) fastedDays - key else fastedDays + key
                        fastedDays = next; FastLogStore.saveDays(context, next)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isLogged) EmeraldPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, if (isWhite || isMonThu) badgeColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (isLogged) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            null,
                            tint = if (isLogged) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, fontWeight = FontWeight.Bold)
                            Text(
                                L10n.pick(lang, "${realHijri.day} ${realHijri.monthNameAr} ${realHijri.year} هـ", "${realHijri.day} ${realHijri.monthNameEn} ${realHijri.year} AH"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isWhite) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isWhite || isMonThu) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(badgeColor.copy(alpha = 0.18f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = when {
                                        isWhite && isMonThu -> L10n.pick(lang, "أبيض + سنة", "White + Mon/Thu")
                                        isWhite -> L10n.pick(lang, "الأيام البيض", "White Day")
                                        else -> L10n.pick(lang, "سُنّة", "Sunnah")
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #8 — Secret Sadaqah & Jariyah Tracker (with 1-Tap Sitr Privacy Veil)
// ─────────────────────────────────────────────────────────────────────────────

data class SadaqahEntry(
    val id: String,
    val category: String,
    val amount: Double,
    val note: String,
    val ts: Long
)

private val sadaqahCategories = listOf("إطعام", "سقيا ماء", "كفالة", "مصحف", "عامة")

private object SadaqahStore {
    private const val PREF = "noor_secret_sadaqah"
    fun load(ctx: Context): List<SadaqahEntry> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("entries", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                SadaqahEntry(o.optString("id"), o.optString("category"), o.optDouble("amount", 0.0), o.optString("note"), o.optLong("ts"))
            }.sortedByDescending { it.ts }
        }.getOrDefault(emptyList())
    }
    fun save(ctx: Context, list: List<SadaqahEntry>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id); put("category", s.category); put("amount", s.amount)
                put("note", s.note); put("ts", s.ts)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("entries", arr.toString()).apply()
    }
}

@Composable
fun SecretSadaqahScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    var entries by remember { mutableStateOf(SadaqahStore.load(context)) }
    var privacyVeil by remember { mutableStateOf(true) } // Default veiled for Sitr!
    var showAdd by remember { mutableStateOf(false) }

    val total = remember(entries) { entries.sumOf { it.amount } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("secret_sadaqah_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "متتبع الصدقة السرية والجارية", "Secret Sadaqah Tracker"),
            subtitle = L10n.pick(lang, "خصوصية تامة بوضع الستر · بينك وبين الله", "Private charity log with 1-tap Sitr privacy veil"),
            onBack = onBack,
            trailing = {
                Row {
                    IconButton(onClick = { privacyVeil = !privacyVeil }, modifier = Modifier.testTag("sadaqah_veil_btn")) {
                        Icon(if (privacyVeil) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Privacy Veil", tint = GoldPrimary)
                    }
                    IconButton(onClick = { showAdd = true }, modifier = Modifier.testTag("sadaqah_add_btn")) {
                        Icon(Icons.Rounded.Add, "Add Sadaqah", tint = EmeraldPrimary)
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(L10n.pick(lang, "مجموع صدقاتك المسجّلة", "Total Recorded Sadaqah"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (privacyVeil) "•••••" else nf.format(total),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldBright
                            )
                            Text(
                                text = L10n.pick(lang, "${entries.size} عملية خير مسجلة محلياً فقط", "${entries.size} private entries stored locally"),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary
                            )
                        }
                        Icon(Icons.Rounded.VolunteerActivism, null, tint = GoldPrimary, modifier = Modifier.size(34.dp))
                    }
                }
            }

            item {
                Button(
                    onClick = { showAdd = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.pick(lang, "تسجيل صدقة جديدة", "Log Secret Sadaqah"))
                }
            }

            items(entries, key = { it.id }) { s ->
                LiquidGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.category, fontWeight = FontWeight.Bold, color = GoldPrimary)
                            Text(dateFmt.format(Date(s.ts)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (s.note.isNotBlank()) Text(s.note, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (privacyVeil) "•••" else nf.format(s.amount),
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                            IconButton(onClick = {
                                val next = entries.filterNot { it.id == s.id }
                                entries = next; SadaqahStore.save(context, next)
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFFFB7185))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var amountTxt by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(sadaqahCategories.first()) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(L10n.pick(lang, "تسجيل صدقة سرية", "Add Secret Sadaqah")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(sadaqahCategories) { c ->
                            Surface(
                                onClick = { cat = c },
                                shape = RoundedCornerShape(50),
                                color = if (cat == c) GoldPrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
                            ) { Text(c, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 12.sp) }
                        }
                    }
                    OutlinedTextField(
                        value = amountTxt,
                        onValueChange = { amountTxt = it },
                        label = { Text(L10n.pick(lang, "المبلغ (أو اتركه 0 للنية/العمل)", "Amount (or 0 for deed)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(L10n.pick(lang, "ملاحظة (اختيارية)", "Optional note")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountTxt.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        val next = listOf(SadaqahEntry(UUID.randomUUID().toString(), cat, amt, note.trim(), System.currentTimeMillis())) + entries
                        entries = next; SadaqahStore.save(context, next)
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text(L10n.pick(lang, "حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(L10n.pick(lang, "إلغاء", "Cancel")) } }
        )
    }
}
