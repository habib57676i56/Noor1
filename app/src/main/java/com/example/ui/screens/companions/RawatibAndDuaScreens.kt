package com.example.ui.screens.companions

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// #3 — Daily 12 Sunnah Rawatib Crown Tracker ("House in Paradise")
// ─────────────────────────────────────────────────────────────────────────────

private data class RawatibSlot(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val rakahs: Int,
    val isCore12: Boolean,
    val linkedTimeMs: (DailyPrayerSchedule) -> Long
)

private val rawatibSlots = listOf(
    RawatibSlot("fajr_before", "ركعتا سنة الفجر", "2 Before Fajr", 2, true) { it.fajrMillis },
    RawatibSlot("duha", "صلاة الضحى (إضافية)", "Duha (Bonus)", 2, false) { it.sunriseMillis + 20 * 60_000L },
    RawatibSlot("dhuhr_before_1", "ركعتان قبل الظهر (١)", "2 Before Dhuhr (I)", 2, true) { it.dhuhrMillis },
    RawatibSlot("dhuhr_before_2", "ركعتان قبل الظهر (٢)", "2 Before Dhuhr (II)", 2, true) { it.dhuhrMillis },
    RawatibSlot("dhuhr_after", "ركعتان بعد الظهر", "2 After Dhuhr", 2, true) { it.dhuhrMillis },
    RawatibSlot("maghrib_after", "ركعتان بعد المغرب", "2 After Maghrib", 2, true) { it.maghribMillis },
    RawatibSlot("isha_after", "ركعتان بعد العشاء", "2 After Isha", 2, true) { it.ishaMillis },
    RawatibSlot("witr", "صلاة الوتر (إضافية)", "Witr (Bonus)", 1, false) { it.ishaMillis }
)

private object RawatibStore {
    private const val PREF = "noor_rawatib_tracker"
    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun keyForDaysAgo(daysAgo: Int): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() - daysAgo * 86_400_000L))
    fun loadDay(ctx: Context, dateKey: String): Set<String> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(dateKey, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
        }.getOrDefault(emptySet())
    }
    fun saveDay(ctx: Context, dateKey: String, ids: Set<String>) {
        val arr = JSONArray().apply { ids.forEach { put(it) } }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(dateKey, arr.toString()).apply()
    }
}

@Composable
fun RawatibCrownScreen(
    prefs: UserPreferences,
    todaySchedule: DailyPrayerSchedule,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val todayKey = remember { RawatibStore.todayKey() }
    var doneIds by remember { mutableStateOf(RawatibStore.loadDay(context, todayKey)) }

    val coreRakahs = rawatibSlots.filter { it.isCore12 && it.id in doneIds }.sumOf { it.rakahs }
    val allCoreDone = coreRakahs >= 12
    val progress = (coreRakahs / 12f).coerceIn(0f, 1f)

    val weekDots = remember(doneIds) {
        (6 downTo 0).map { ago ->
            val k = RawatibStore.keyForDaysAgo(ago)
            val set = if (ago == 0) doneIds else RawatibStore.loadDay(context, k)
            val r = rawatibSlots.filter { it.isCore12 && it.id in set }.sumOf { it.rakahs }
            k.takeLast(2) to (r >= 12)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("rawatib_crown_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "متتبع السنن الرواتب الـ ١٢", "12 Sunnah Rawatib Tracker"),
            subtitle = L10n.pick(lang, "«مَن صلّى اثنتي عشرة ركعة بُني له بيت في الجنة»", "A house built in Paradise for 12 daily Sunnah rak'ahs"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "$coreRakahs / ١٢ ركعة راتبة اليوم", "$coreRakahs / 12 Core Rak'ahs Today"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (allCoreDone) GoldBright else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (allCoreDone) L10n.pick(lang, "ما شاء الله! اكتملت السنن الرواتب اليوم", "MashaAllah! All 12 core Rawatib complete!")
                                else L10n.pick(lang, "بقي ${12 - coreRakahs} ركعات لإتمام ورد اليوم", "${12 - coreRakahs} rak'ahs remaining today"),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (allCoreDone) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.AutoAwesome, null, tint = if (allCoreDone) GoldBright else EmeraldPrimary, modifier = Modifier.size(30.dp))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = if (allCoreDone) GoldBright else EmeraldPrimary,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDots.forEach { (dayNum, complete) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (complete) GoldPrimary.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, if (complete) GoldBright else Color.White.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(dayNum, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (complete) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            items(rawatibSlots, key = { it.id }) { slot ->
                val done = slot.id in doneIds
                Surface(
                    onClick = {
                        val next = if (done) doneIds - slot.id else doneIds + slot.id
                        doneIds = next
                        RawatibStore.saveDay(context, todayKey, next)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (done) EmeraldPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, if (done) GoldPrimary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (done) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, slot.titleAr, slot.titleEn),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = L10n.formatPrayerTime(slot.linkedTimeMs(todaySchedule), prefs.timezoneId, lang, false),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background((if (slot.isCore12) GoldPrimary else EmeraldPrimary).copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = L10n.pick(lang, "${slot.rakahs} ركعات", "${slot.rakahs}R"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (slot.isCore12) GoldBright else EmeraldPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #4 — Personal Dua Vault & Situation Finder + Live Best Time for Dua
// ─────────────────────────────────────────────────────────────────────────────

data class PersonalDuaItem(
    val id: String,
    val title: String,
    val text: String,
    val situation: String,
    val favorite: Boolean = false
)

private val situationDuas = listOf(
    Triple("همّ", "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ وَالْعَجْزِ وَالْكَسَلِ", "Anxiety & Relief"),
    Triple("رزق", "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ", "Provision & Rizq"),
    Triple("شفاء", "أَذْهِبِ الْبَاسَ رَبَّ النَّاسِ، اشْفِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ", "Healing & Health"),
    Triple("تيسير", "اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا", "Ease & Success"),
    Triple("ثبات", "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً", "Steadfastness"),
    Triple("شكر", "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", "Gratitude")
)

private object PersonalDuaStore {
    private const val PREF = "noor_personal_dua_vault"
    fun load(ctx: Context): List<PersonalDuaItem> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("duas", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PersonalDuaItem(o.optString("id"), o.optString("title"), o.optString("text"), o.optString("situation"), o.optBoolean("favorite"))
            }
        }.getOrDefault(emptyList())
    }
    fun save(ctx: Context, list: List<PersonalDuaItem>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id); put("title", d.title); put("text", d.text)
                put("situation", d.situation); put("favorite", d.favorite)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("duas", arr.toString()).apply()
    }
}

@Composable
fun PersonalDuaVaultScreen(
    prefs: UserPreferences,
    todaySchedule: DailyPrayerSchedule,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var personalDuas by remember { mutableStateOf(PersonalDuaStore.load(context)) }
    var filterSituation by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val lastThirdMs = remember(todaySchedule) {
        val nightLen = (todaySchedule.fajrMillis + 86_400_000L - todaySchedule.maghribMillis).coerceAtLeast(1L) % 86_400_000L
        todaySchedule.fajrMillis - (nightLen / 3L)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("personal_dua_vault_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "خزنة دعائي وأوقات الإجابة", "Personal Dua Vault"),
            subtitle = L10n.pick(lang, "أدعيتك الخاصة + أدعية المواقف + أقرب وقت إجابة", "Your private duas, situations & best times"),
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("dua_vault_add_btn")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Dua", tint = GoldPrimary)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Best Time for Dua Card
            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Schedule, null, tint = GoldPrimary, modifier = Modifier.size(24.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, "أقرب أوقات الإجابة اليوم", "Best Times for Dua Today"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "بداية الثلث الأخير: ${L10n.formatPrayerTime(lastThirdMs, prefs.timezoneId, lang, false)} · بين الأذان والإقامة · في السجود",
                                    "Last 1/3 of night: ${L10n.formatPrayerTime(lastThirdMs, prefs.timezoneId, lang, false)} · Between Adhan & Iqamah · In Sujud"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Situation Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        val sel = filterSituation.isBlank()
                        Surface(
                            onClick = { filterSituation = "" },
                            shape = RoundedCornerShape(50),
                            color = if (sel) GoldPrimary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (sel) GoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(L10n.pick(lang, "الكل", "All"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    items(situationDuas) { (tagAr, _, tagEn) ->
                        val sel = filterSituation == tagAr
                        Surface(
                            onClick = { filterSituation = if (sel) "" else tagAr },
                            shape = RoundedCornerShape(50),
                            color = if (sel) EmeraldPrimary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (sel) EmeraldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(L10n.pick(lang, tagAr, tagEn), fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            // Personal Saved Duas
            if (personalDuas.isNotEmpty()) {
                item {
                    Text(
                        L10n.pick(lang, "أدعيتي الخاصة (${personalDuas.size})", "My Private Duas (${personalDuas.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                }
                val visiblePersonal = personalDuas.filter { filterSituation.isBlank() || it.situation == filterSituation }
                items(visiblePersonal, key = { it.id }) { dua ->
                    LiquidGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(dua.title.ifBlank { dua.situation }, fontWeight = FontWeight.Bold, color = EmeraldPrimary, modifier = Modifier.weight(1f))
                            Row {
                                IconButton(onClick = {
                                    val next = personalDuas.map { if (it.id == dua.id) it.copy(favorite = !it.favorite) else it }
                                    personalDuas = next; PersonalDuaStore.save(context, next)
                                }) {
                                    Icon(if (dua.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorite", tint = GoldPrimary)
                                }
                                IconButton(onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, dua.text)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Dua"))
                                }) {
                                    Icon(Icons.Rounded.Share, "Share")
                                }
                                IconButton(onClick = {
                                    val next = personalDuas.filterNot { it.id == dua.id }
                                    personalDuas = next; PersonalDuaStore.save(context, next)
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFFFB7185))
                                }
                            }
                        }
                        Text(dua.text, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp)
                    }
                }
            } else {
                item {
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "أضف أول دعاء خاص بك", "Add your first personal Dua"))
                    }
                }
            }

            // Authentic Situation Duas
            item {
                Text(
                    L10n.pick(lang, "أدعية مأثورة حسب الموقف", "Authentic Duas by Situation"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            val visibleAuth = situationDuas.filter { filterSituation.isBlank() || it.first == filterSituation }
            items(visibleAuth) { (tagAr, text, tagEn) ->
                LiquidGlassCard {
                    Text(L10n.pick(lang, tagAr, tagEn), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = GoldPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(text, fontFamily = AmiriQuranFontFamily, fontSize = 20.sp, lineHeight = 36.sp)
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var sit by remember { mutableStateOf(situationDuas.first().first) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(L10n.pick(lang, "إضافة دعاء خاص", "Add Personal Dua")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(L10n.pick(lang, "عنوان مختصر", "Short title")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(L10n.pick(lang, "نص الدعاء", "Dua text")) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(situationDuas) { (tAr, _, _) ->
                            Surface(
                                onClick = { sit = tAr },
                                shape = RoundedCornerShape(50),
                                color = if (sit == tAr) EmeraldPrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(tAr, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = body.isNotBlank(),
                    onClick = {
                        val next = listOf(PersonalDuaItem(UUID.randomUUID().toString(), title.trim(), body.trim(), sit)) + personalDuas
                        personalDuas = next
                        PersonalDuaStore.save(context, next)
                        showAddDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text(L10n.pick(lang, "حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(L10n.pick(lang, "إلغاء", "Cancel")) } }
        )
    }
}
