package com.example.ui.screens.companions

import android.content.Context
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.prefs.UserPreferences
import com.example.domain.astronomy.CosmicEarthGlobeEngine
import com.example.domain.model.CityLocation
import com.example.domain.model.PrayerName
import com.example.domain.prayer.CityCatalog
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import org.json.JSONArray
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ─────────────────────────────────────────────────────────────────────────────
// #1 — Live Umrah & Hajj Tawaf / Sa'i Step Counter (Haptic, Eyes-Free Ready)
// ─────────────────────────────────────────────────────────────────────────────

private data class RoundDua(val round: Int, val ar: String, val en: String)

private val tawafDuas = listOf(
    RoundDua(1, "بِسْمِ اللَّهِ وَاللَّهُ أَكْبَرُ، اللَّهُمَّ إِيمَانًا بِكَ وَتَصْدِيقًا بِكِتَابِكَ وَوَفَاءً بِعَهْدِكَ وَاتِّبَاعًا لِسُنَّةِ نَبِيِّكَ ﷺ", "In the name of Allah, Allah is the Greatest. O Allah, out of faith in You, belief in Your Book, fulfilling Your covenant, and following the Sunnah of Your Prophet ﷺ."),
    RoundDua(2, "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "Our Lord, give us in this world good and in the Hereafter good, and protect us from the punishment of the Fire."),
    RoundDua(3, "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ", "O Allah, I ask You for pardon and well-being in this world and the Hereafter."),
    RoundDua(4, "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ زَوَالِ نِعْمَتِكَ وَتَحَوُّلِ عَافِيَتِكَ وَفُجَاءَةِ نِقْمَتِكَ وَجَمِيعِ سَخَطِكَ", "O Allah, I seek refuge in You from the decline of Your blessings, the change of Your protection, Your sudden wrath, and all Your displeasure."),
    RoundDua(5, "اللَّهُمَّ أَصْلِحْ لِي دِينِي وَدُنْيَايَ وَآخِرَتِي وَاجْعَلِ الْحَيَاةَ زِيَادَةً لِي فِي كُلِّ خَيْرٍ", "O Allah, rectify for me my religion, my worldly affairs, and my Hereafter, and make life an increase for me in every good."),
    RoundDua(6, "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ، وَيَا مُصَرِّفَ الْقُلُوبِ صَرِّفْ قَلْبِي عَلَى طَاعَتِكَ", "O Turner of hearts, keep my heart firm upon Your religion, and direct my heart toward Your obedience."),
    RoundDua(7, "رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ، وَتُبْ عَلَيْنَا إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ", "Our Lord, accept from us; indeed You are the Hearing, the Knowing. And accept our repentance; indeed You are the Accepting of repentance, the Merciful.")
)

private val umrahChecklist = listOf(
    "miqat" to ("الاغتسال ولبس الإحرام قبل الميقات" to "Ghusl & wearing Ihram before Miqat"),
    "talbiyah" to ("النية والتلبية: لبيك اللهم عمرة" to "Intention & Talbiyah: Labbayka Allahumma Umrah"),
    "tawaf" to ("إتمام ٧ أشواط للطواف من الحجر الأسود" to "Complete 7 Tawaf rounds starting at Black Stone"),
    "maqam" to ("صلاة ركعتين خلف مقام إبراهيم وشرب زمزم" to "Pray 2 Rak'ahs behind Maqam Ibrahim & drink Zamzam"),
    "sai" to ("إتمام ٧ أشواط للسعي بين الصفا والمروة" to "Complete 7 Sa'i rounds between Safa & Marwah"),
    "halq" to ("الحلق أو التقصير للتحلّل من الإحرام" to "Shaving or trimming hair to complete Umrah")
)

private object UmrahStore {
    private const val PREF = "noor_umrah_companion"
    fun loadInt(ctx: Context, key: String): Int =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(key, 0)
    fun saveInt(ctx: Context, key: String, value: Int) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt(key, value).apply()
    }
    fun loadChecked(ctx: Context): Set<String> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("checks", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
        }.getOrDefault(emptySet())
    }
    fun saveChecked(ctx: Context, items: Set<String>) {
        val arr = JSONArray().apply { items.forEach { put(it) } }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("checks", arr.toString()).apply()
    }
}

@Composable
fun UmrahTawafCompanionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    var mode by remember { mutableIntStateOf(0) } // 0 = Tawaf, 1 = Sa'i
    var tawafCount by remember { mutableIntStateOf(UmrahStore.loadInt(context, "tawaf").coerceIn(0, 7)) }
    var saiCount by remember { mutableIntStateOf(UmrahStore.loadInt(context, "sai").coerceIn(0, 7)) }
    var checkedSteps by remember { mutableStateOf(UmrahStore.loadChecked(context)) }

    val activeCount = if (mode == 0) tawafCount else saiCount
    val activeKey = if (mode == 0) "tawaf" else "sai"
    val progress by animateFloatAsState(
        targetValue = (activeCount / 7f).coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "tawaf_ring_progress"
    )
    val currentDua = tawafDuas.getOrElse((activeCount - 1).coerceIn(0, 6)) { tawafDuas.first() }

    fun setCount(next: Int) {
        val clamped = next.coerceIn(0, 7)
        if (mode == 0) tawafCount = clamped else saiCount = clamped
        UmrahStore.saveInt(context, activeKey, clamped)
        haptics.performHapticFeedback(
            if (clamped == 7) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("umrah_companion_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "رفيق العمرة والطواف والسعي", "Umrah, Tawaf & Sa'i Companion"),
            subtitle = L10n.pick(lang, "عدّاد بالاهتزاز · ٧ أشواط · أدعية ومهام الميقات", "Haptic 7-round counter · Authentic Duas & checklist"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        0 to L10n.pick(lang, "الطواف ($tawafCount/٧)", "Tawaf ($tawafCount/7)"),
                        1 to L10n.pick(lang, "السعي ($saiCount/٧)", "Sa'i ($saiCount/7)")
                    ).forEach { (idx, label) ->
                        val selected = mode == idx
                        Surface(
                            onClick = { mode = idx },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) EmeraldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (selected) GoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(label, fontWeight = FontWeight.Bold, color = if (selected) GoldBright else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            // Giant Eyes-Free Tap Ring Counter
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("umrah_tap_counter_card"),
                    onClick = { if (activeCount < 7) setCount(activeCount + 1) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(196.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                val sw = 12.dp.toPx()
                                drawArc(
                                    color = Color.White.copy(alpha = 0.12f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(sw, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(EmeraldPrimary, GoldBright, EmeraldPrimary)),
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = Stroke(sw, cap = StrokeCap.Round)
                                )
                                // 7 round tick dots
                                for (i in 0 until 7) {
                                    val ang = Math.toRadians((-90.0 + i * (360.0 / 7.0)))
                                    val r = size.minDimension / 2f
                                    val cx = size.width / 2f + (r * cos(ang)).toFloat()
                                    val cy = size.height / 2f + (r * sin(ang)).toFloat()
                                    drawCircle(
                                        color = if (i < activeCount) GoldBright else Color.White.copy(alpha = 0.25f),
                                        radius = 4.5.dp.toPx(),
                                        center = Offset(cx, cy)
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$activeCount / 7",
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeCount == 7) GoldBright else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        activeCount == 7 -> L10n.pick(lang, "تقبّل الله منك!", "Completed!")
                                        mode == 0 -> L10n.pick(lang, "اضغط بعد كل شوط", "Tap per round")
                                        else -> L10n.pick(lang, if (activeCount % 2 == 0) "من الصفا إلى المروة" else "من المروة إلى الصفا", if (activeCount % 2 == 0) "Safa → Marwah" else "Marwah → Safa")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.goldAccent
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Vibration, null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = L10n.pick(lang, "اضغط في أي مكان بالبطاقة مع اهتزاز للعدّ دون النظر", "Tap anywhere on the ring for eyes-free haptic counting"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { setCount(activeCount - 1) },
                                enabled = activeCount > 0,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Undo, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(L10n.pick(lang, "تراجع", "Undo"))
                            }
                            OutlinedButton(
                                onClick = { setCount(0) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(L10n.pick(lang, "تصفير", "Reset"))
                            }
                        }
                    }
                }
            }

            // Round-specific Dua Card
            item {
                LiquidGlassCard {
                    Text(
                        text = L10n.pick(lang, "دعاء الشوط ${if (activeCount == 0) 1 else activeCount} (مختار مأثور)", "Suggested Dua · Round ${if (activeCount == 0) 1 else activeCount}"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = currentDua.ar,
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 36.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!lang.isRtl) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentDua.en,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = L10n.pick(lang, "تنبيه لطيف: لا يوجد دعاء مخصّص لكل شوط واجباً، ويجوز أن تدعو بما تشاء من خير الدنيا والآخرة.", "Note: There is no mandatory fixed supplication per round; you may make any sincere Dua."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Persistent Umrah Checklist
            item {
                LiquidGlassCard {
                    Text(
                        text = L10n.pick(lang, "قائمة خطوات العمرة (${checkedSteps.size}/${umrahChecklist.size})", "Umrah Steps Checklist (${checkedSteps.size}/${umrahChecklist.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        umrahChecklist.forEach { (id, labels) ->
                            val isDone = id in checkedSteps
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val next = if (isDone) checkedSteps - id else checkedSteps + id
                                        checkedSteps = next
                                        UmrahStore.saveChecked(context, next)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isDone) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = L10n.pick(lang, labels.first, labels.second),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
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
// #2 — Smart Traveler Fiqh & Qasr/Jam' Compass (Real Haversine + Live Prayer Times)
// ─────────────────────────────────────────────────────────────────────────────

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    return 2.0 * r * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
}

@Composable
fun TravelerFiqhScreen(
    prefs: UserPreferences,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var search by remember { mutableStateOf("") }
    var destination by remember {
        mutableStateOf(
            CityCatalog.cities.firstOrNull { it.id != prefs.cityId } ?: CityCatalog.cities.first()
        )
    }

    val filteredCities = remember(search) {
        val q = search.trim()
        if (q.isBlank()) CityCatalog.cities.take(18)
        else CityCatalog.cities.filter {
            it.nameAr.contains(q, true) || it.nameEn.contains(q, true) ||
                it.countryAr.contains(q, true) || it.countryEn.contains(q, true)
        }.take(20)
    }

    val distKm = remember(prefs.latitude, prefs.longitude, destination) {
        haversineKm(prefs.latitude, prefs.longitude, destination.latitude, destination.longitude)
    }
    val qasrEligible = distKm >= 81.0
    val destQibla = remember(destination) {
        CosmicEarthGlobeEngine.qiblaBearingDegrees(destination.latitude, destination.longitude)
    }
    val destSchedule = remember(destination) {
        val tz = TimeZone.getTimeZone(destination.timezoneId)
        val cal = Calendar.getInstance(tz)
        val (method, madhhab) = CityCatalog.recommendedSettingsFor(destination)
        PrayerTimeCalculator.calculateForCalendar(
            calendar = cal,
            latitude = destination.latitude,
            longitude = destination.longitude,
            method = method,
            madhhab = madhhab
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("traveler_fiqh_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "حقيبة المسافر الشرعية", "Smart Traveler Fiqh"),
            subtitle = L10n.pick(lang, "حساب القصر والجمع ومواقيت بلد الوصول", "Real distance · Qasr/Jam' ruling · Destination prayers"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Origin -> Destination Ruling Card
            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.FlightTakeoff, null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "${prefs.cityNameAr} ← ${destination.nameAr}", "${prefs.cityNameEn} → ${destination.nameEn}"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "المسافة المستقيمة التقريبية: ${distKm.roundToInt()} كم",
                                    "Approx. great-circle distance: ${distKm.roundToInt()} km"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background((if (qasrEligible) EmeraldPrimary else GoldPrimary).copy(alpha = 0.16f))
                            .border(1.dp, (if (qasrEligible) EmeraldPrimary else GoldPrimary).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (qasrEligible) {
                                    L10n.pick(lang, "✓ تنطبق رخصة القصر والجمع (≥ ٨١ كم)", "✓ Eligible for Qasr & Jam' (≥ 81 km)")
                                } else {
                                    L10n.pick(lang, "المسافة أقل من مسافة القصر عند الجمهور (< ٨١ كم)", "Below standard 81 km travel threshold")
                                },
                                fontWeight = FontWeight.Bold,
                                color = if (qasrEligible) EmeraldPrimary else GoldPrimary
                            )
                            Text(
                                text = if (qasrEligible) {
                                    L10n.pick(lang, "تُقصر الرباعية (الظهر والعصر والعشاء) إلى ركعتين، ويُباح الجمع بين الظهر والعصر، وبين المغرب والعشاء عند الحاجة. (يبدأ بعد مغادرة عمران مدينتك).", "4-rak'ah prayers (Dhuhr, Asr, Isha) shorten to 2 rak'ahs; combining Dhuhr+Asr or Maghrib+Isha is permitted once past city limits.")
                                } else {
                                    L10n.pick(lang, "تُصلّى الصلوات تامة إلا إذا كانت المسافة البرية الفعلية تتجاوز مسافة القصر وفق المذهب المتبع.", "Pray full length unless actual road distance crosses the travel threshold under your school of jurisprudence.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Destination Live Prayer Times & Qibla Bearing
            item {
                LiquidGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L10n.pick(lang, "مواقيت اليوم في ${destination.nameAr}", "Today in ${destination.nameEn}"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Explore, null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${destQibla.roundToInt()}°",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val rows = listOf(
                        PrayerName.FAJR to destSchedule.fajrMillis,
                        PrayerName.DHUHR to destSchedule.dhuhrMillis,
                        PrayerName.ASR to destSchedule.asrMillis,
                        PrayerName.MAGHRIB to destSchedule.maghribMillis,
                        PrayerName.ISHA to destSchedule.ishaMillis
                    )
                    rows.forEach { (p, ms) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(L10n.prayerName(p, lang), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = L10n.formatPrayerTime(ms, destination.timezoneId, lang, false),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                    }
                }
            }

            // Searchable Destination Picker
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    label = { Text(L10n.pick(lang, "اختر وجهة السفر", "Choose destination city")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filteredCities, key = { it.id }) { city ->
                val isSelected = city.id == destination.id
                Surface(
                    onClick = { destination = city },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) EmeraldPrimary.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, if (isSelected) GoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(L10n.pick(lang, city.nameAr, city.nameEn), fontWeight = FontWeight.Bold)
                            Text(
                                L10n.pick(lang, city.countryAr, city.countryEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${haversineKm(prefs.latitude, prefs.longitude, city.latitude, city.longitude).roundToInt()} km",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary
                        )
                    }
                }
            }

            // Authentic Travel Dua
            item {
                LiquidGlassCard {
                    Text(
                        text = L10n.pick(lang, "دعاء السفر المأثور", "Authentic Travel Dua"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ، وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ. اللَّهُمَّ إِنَّا نَسْأَلُكَ فِي سَفَرِنَا هَذَا الْبِرَّ وَالتَّقْوَى، وَمِنَ الْعَمَلِ مَا تَرْضَى.",
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 19.sp,
                        lineHeight = 34.sp
                    )
                }
            }
        }
    }
}
