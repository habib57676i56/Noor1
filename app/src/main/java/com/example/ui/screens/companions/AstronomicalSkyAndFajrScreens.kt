package com.example.ui.screens.companions

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// 1. Astronomical Times Observatory ("مرصد الأوقات الفلكية الدقيقة")
// Live radial sky-dial showing exact solar arc, Duha golden window, Zawal,
// Makruh forbidden prayer times, Last Third of the Night, and Friday Hour.
// ─────────────────────────────────────────────────────────────────────────────

private fun formatTimeOfDay(millis: Long): String =
    SimpleDateFormat("hh:mm a", Locale.US).format(Date(millis))

private fun formatDurationAr(millisLeft: Long): String {
    val totalSec = (millisLeft / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

@Composable
fun AstronomicalTimesObservatoryScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    val dashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val sched = dashboard.todaySchedule
    val sunrise = sched.sunriseMillis
    val dhuhr = sched.dhuhrMillis
    val asr = sched.asrMillis
    val maghrib = sched.maghribMillis
    val fajr = sched.fajrMillis
    val isha = sched.ishaMillis

    // Precise derived prophetic/astronomical windows
    val duhaStart = sunrise + 15L * 60_000L
    val duhaPeak = sunrise + ((dhuhr - sunrise) / 2L)
    val zawalStart = dhuhr - 10L * 60_000L
    val makruhMorningStart = sunrise
    val makruhMorningEnd = duhaStart
    val makruhEveningStart = maghrib - 15L * 60_000L
    val nextFajr = if (nowMillis >= maghrib) fajr + 24L * 3600_000L else fajr
    val nightBaseMaghrib = if (nowMillis >= maghrib) maghrib else maghrib - 24L * 3600_000L
    val nightLength = (nextFajr - nightBaseMaghrib).coerceAtLeast(6L * 3600_000L)
    val lastThirdStart = nextFajr - (nightLength / 3L)
    val fridayHourStart = maghrib - 60L * 60_000L
    val isFriday = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    }

    val isDaytime = nowMillis in sunrise..maghrib
    val skyProgress = remember(nowMillis, sunrise, maghrib, nightBaseMaghrib, nextFajr) {
        if (isDaytime) {
            ((nowMillis - sunrise).toFloat() / (maghrib - sunrise).coerceAtLeast(1L)).coerceIn(0f, 1f)
        } else {
            ((nowMillis - nightBaseMaghrib).toFloat() / (nextFajr - nightBaseMaghrib).coerceAtLeast(1L)).coerceIn(0f, 1f)
        }
    }
    val animatedProgress by animateFloatAsState(skyProgress, tween(500), label = "sky_prog")

    val currentPhaseLabel = when {
        nowMillis in makruhMorningStart..makruhMorningEnd ->
            L10n.pick(lang, "وقت كراهة (شروق الشمس)", "Disliked Time (Sunrise)") to Color(0xFFE57373)
        nowMillis in zawalStart..dhuhr ->
            L10n.pick(lang, "وقت الاستواء (كراهة قصيرة)", "Zawal Zenith (Short Disliked Window)") to Color(0xFFE57373)
        nowMillis in makruhEveningStart..maghrib ->
            L10n.pick(lang, "وقت اصفرار الشمس (قُبيل الغروب)", "Disliked Window (Before Sunset)") to Color(0xFFE57373)
        isFriday && nowMillis in fridayHourStart..maghrib ->
            L10n.pick(lang, "ساعة الاستجابة المباركة يوم الجمعة ✨", "Blessed Friday Hour of Acceptance ✨") to GoldBright
        nowMillis in duhaStart..zawalStart ->
            L10n.pick(lang, "وقت صلاة الضحى الذهبي ☀️", "Golden Duha Prayer Window ☀️") to GoldPrimary
        nowMillis in lastThirdStart..nextFajr ->
            L10n.pick(lang, "الثلث الأخير من الليل (وقت النزول الإلهي) 🌙", "Last Third of the Night 🌙") to EmeraldPrimary
        nowMillis in fajr..sunrise ->
            L10n.pick(lang, "وقت الفجر المبارك", "Blessed Fajr Window") to Color(0xFF64B5F6)
        else ->
            L10n.pick(lang, "وقت طاعة وذكر مستمر", "Active Prayer & Remembrance Time") to EmeraldPrimary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("astronomical_observatory_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مرصد الأوقات الفلكية الدقيقة", "Astronomical Times Observatory"),
            subtitle = L10n.pick(lang, "موقع الشمس الآن · الضحى · الكراهة · الثلث الأخير · ساعة الجمعة", "Live solar arc · Duha · Makruh · Last Third · Friday Hour"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Solar/Lunar Radial Dial
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = currentPhaseLabel.second.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, currentPhaseLabel.second.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = currentPhaseLabel.first,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = currentPhaseLabel.second,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val pad = 26.dp.toPx()
                                val arcW = size.width - pad * 2
                                val arcH = (size.height - pad) * 1.85f
                                val topLeft = Offset(pad, size.height - arcH / 2 - 18.dp.toPx())
                                val arcSize = Size(arcW, arcH)
                                val cx = size.width / 2f
                                val cy = topLeft.y + arcH / 2f
                                val rx = arcW / 2f
                                val ry = arcH / 2f

                                // Horizon line
                                drawLine(
                                    color = GoldPrimary.copy(alpha = 0.35f),
                                    start = Offset(pad - 8.dp.toPx(), cy),
                                    end = Offset(size.width - pad + 8.dp.toPx(), cy),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )

                                // Base celestial track
                                drawArc(
                                    color = if (isDaytime) GoldPrimary.copy(alpha = 0.22f) else Color(0xFF4FC3F7).copy(alpha = 0.22f),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )

                                // Forbidden edge arcs (sunrise & sunset) during daytime
                                if (isDaytime) {
                                    drawArc(
                                        color = Color(0xFFE57373).copy(alpha = 0.85f),
                                        startAngle = 180f,
                                        sweepAngle = 8f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = Color(0xFFE57373).copy(alpha = 0.85f),
                                        startAngle = 352f,
                                        sweepAngle = 8f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    // Duha golden span
                                    drawArc(
                                        color = GoldBright.copy(alpha = 0.55f),
                                        startAngle = 190f,
                                        sweepAngle = 72f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = 8.dp.toPx())
                                    )
                                } else {
                                    // Last Third of the Night emerald highlight
                                    drawArc(
                                        color = EmeraldPrimary.copy(alpha = 0.85f),
                                        startAngle = 300f,
                                        sweepAngle = 60f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }

                                // Elapsed progress arc
                                drawArc(
                                    brush = Brush.horizontalGradient(
                                        if (isDaytime) listOf(GoldPrimary, GoldBright)
                                        else listOf(Color(0xFF4FC3F7), EmeraldPrimary)
                                    ),
                                    startAngle = 180f,
                                    sweepAngle = animatedProgress * 180f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                )

                                // Current Sun / Moon orb position
                                val angleRad = PI + animatedProgress * PI
                                val orbX = cx + (rx * cos(angleRad)).toFloat()
                                val orbY = cy + (ry * sin(angleRad)).toFloat()
                                val orbColor = if (isDaytime) GoldBright else Color(0xFFB3E5FC)
                                drawCircle(color = orbColor.copy(alpha = 0.25f), radius = 22.dp.toPx(), center = Offset(orbX, orbY))
                                drawCircle(color = orbColor, radius = 10.dp.toPx(), center = Offset(orbX, orbY))
                                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(orbX, orbY))
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(bottom = 10.dp)
                            ) {
                                Text(
                                    text = formatTimeOfDay(nowMillis),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDaytime) colors.goldAccent else EmeraldPrimary
                                )
                                Text(
                                    text = if (isDaytime) {
                                        L10n.pick(lang, "متبقي حتى الغروب: ${formatDurationAr(maghrib - nowMillis)}", "Sunset in ${formatDurationAr(maghrib - nowMillis)}")
                                    } else {
                                        val target = if (nowMillis < lastThirdStart) lastThirdStart else nextFajr
                                        val label = if (nowMillis < lastThirdStart) {
                                            L10n.pick(lang, "الثلث الأخير بعد:", "Last Third in:")
                                        } else {
                                            L10n.pick(lang, "أذان الفجر بعد:", "Fajr in:")
                                        }
                                        "$label ${formatDurationAr(target - nowMillis)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isDaytime) "${L10n.pick(lang, "الشروق", "Sunrise")}: ${formatTimeOfDay(sunrise)}"
                                else "${L10n.pick(lang, "المغرب", "Maghrib")}: ${formatTimeOfDay(nightBaseMaghrib)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isDaytime) "${L10n.pick(lang, "الغروب", "Sunset")}: ${formatTimeOfDay(maghrib)}"
                                else "${L10n.pick(lang, "الفجر", "Fajr")}: ${formatTimeOfDay(nextFajr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Key Sacred & Astronomical Windows
            item {
                Text(
                    text = L10n.pick(lang, "النوافذ الفلكية والشرعية اليوم", "Today's Sacred & Solar Windows"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }

            item {
                AstroWindowCard(
                    icon = Icons.Rounded.WbSunny,
                    accent = GoldPrimary,
                    title = L10n.pick(lang, "صلاة الضحى الذهبية (الإشراق إلى قبيل الزوال)", "Golden Duha Window"),
                    timeRange = "${formatTimeOfDay(duhaStart)} — ${formatTimeOfDay(zawalStart)}",
                    note = L10n.pick(lang, "أفضل وقتها عند اشتداد الضحى: ${formatTimeOfDay(duhaPeak)}", "Peak time (salat al-awwabin): ${formatTimeOfDay(duhaPeak)}"),
                    active = nowMillis in duhaStart..zawalStart
                )
            }
            item {
                AstroWindowCard(
                    icon = Icons.Rounded.NightsStay,
                    accent = EmeraldPrimary,
                    title = L10n.pick(lang, "الثلث الأخير من الليل (قيام الليل والسحر)", "Last Third of the Night"),
                    timeRange = "${formatTimeOfDay(lastThirdStart)} — ${formatTimeOfDay(nextFajr)}",
                    note = L10n.pick(
                        lang,
                        if (nowMillis < lastThirdStart) "يبدأ بعد ${formatDurationAr(lastThirdStart - nowMillis)}"
                        else "الوقت المبارك متاح الآن — لا تفوّت ركعتين ودعاءً!",
                        if (nowMillis < lastThirdStart) "Begins in ${formatDurationAr(lastThirdStart - nowMillis)}"
                        else "Active now — golden time for Tahajjud & dua!"
                    ),
                    active = nowMillis in lastThirdStart..nextFajr
                )
            }
            item {
                AstroWindowCard(
                    icon = Icons.Rounded.Star,
                    accent = GoldBright,
                    title = L10n.pick(lang, "آخر ساعة قبل المغرب (ساعة الجمعة)", "Last Hour Before Maghrib (Friday Hour)"),
                    timeRange = "${formatTimeOfDay(fridayHourStart)} — ${formatTimeOfDay(maghrib)}",
                    note = L10n.pick(
                        lang,
                        if (isFriday) "اليوم الجمعة! أرجى أوقات استجابة الدعاء بإذن الله."
                        else "تتأكّد فضيلتها يوم الجمعة، ويُستحب الذكر فيها كل يوم.",
                        if (isFriday) "Today is Friday! Prime hour for answered supplication."
                        else "Especially blessed on Fridays for sincere dua."
                    ),
                    active = isFriday && nowMillis in fridayHourStart..maghrib
                )
            }
            item {
                AstroWindowCard(
                    icon = Icons.Rounded.WarningAmber,
                    accent = Color(0xFFE57373),
                    title = L10n.pick(lang, "أوقات النهي والكراهة للصلاة المطلقة", "Disliked Windows (No Voluntary Prayers)"),
                    timeRange = "${formatTimeOfDay(makruhMorningStart)} • ${formatTimeOfDay(zawalStart)} • ${formatTimeOfDay(makruhEveningStart)}",
                    note = L10n.pick(
                        lang,
                        "تُمنع النوافل المطلقة عند الشروق (${formatTimeOfDay(sunrise)}-${formatTimeOfDay(duhaStart)}) وعند الاستواء وقُبيل الغروب.",
                        "Avoid unrestricted nafilah at sunrise, zenith, and just before sunset."
                    ),
                    active = nowMillis in makruhMorningStart..makruhMorningEnd ||
                        nowMillis in zawalStart..dhuhr ||
                        nowMillis in makruhEveningStart..maghrib
                )
            }
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        MiniTimeChip(L10n.pick(lang, "الفجر", "Fajr"), formatTimeOfDay(fajr))
                        MiniTimeChip(L10n.pick(lang, "الظهر", "Dhuhr"), formatTimeOfDay(dhuhr))
                        MiniTimeChip(L10n.pick(lang, "العصر", "Asr"), formatTimeOfDay(asr))
                        MiniTimeChip(L10n.pick(lang, "العشاء", "Isha"), formatTimeOfDay(isha))
                    }
                }
            }
        }
    }
}

@Composable
private fun AstroWindowCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    timeRange: String,
    note: String,
    active: Boolean
) {
    LiquidGlassCard(
        contentPadding = PaddingValues(14.dp),
        goldBorder = active
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = if (active) 0.25f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(timeRange, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (active) {
                Surface(shape = CircleShape, color = accent.copy(alpha = 0.2f)) {
                    Text(
                        "الآن",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniTimeChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. Smart Fajr Wake Ladder ("سُلّم الاستيقاظ الذكي للفجر")
// 3-step gentle pre-Fajr ladder persisted locally + interactive dhikr wake-up
// challenge preventing groggy snooze + 1-tap open Morning/Wake-up Adhkar.
// ─────────────────────────────────────────────────────────────────────────────

private object FajrLadderStore {
    private const val PREF = "noor_fajr_wake_ladder"
    fun loadInt(ctx: Context, key: String, def: Int) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(key, def)
    fun saveInt(ctx: Context, key: String, v: Int) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt(key, v).apply()
    fun loadBool(ctx: Context, key: String, def: Boolean) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(key, def)
    fun saveBool(ctx: Context, key: String, v: Boolean) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean(key, v).apply()
}

@Composable
fun FajrWakeLadderScreen(
    viewModel: NoorViewModel,
    onOpenMorningAdhkar: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current
    val dashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()

    var ladderEnabled by remember { mutableStateOf(FajrLadderStore.loadBool(context, "enabled", true)) }
    var stage1MinBefore by remember { mutableIntStateOf(FajrLadderStore.loadInt(context, "s1", 30)) }
    var stage2MinBefore by remember { mutableIntStateOf(FajrLadderStore.loadInt(context, "s2", 15)) }
    var stage3MinBefore by remember { mutableIntStateOf(FajrLadderStore.loadInt(context, "s3", 5)) }
    var sleepHoursGoal by remember { mutableIntStateOf(FajrLadderStore.loadInt(context, "sleep_h", 7)) }
    var challengeActive by remember { mutableStateOf(false) }
    var challengeTaps by remember { mutableIntStateOf(0) }
    var challengeCompleted by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val nextFajrMillis = remember(dashboard.todaySchedule.fajrMillis, nowMillis) {
        val f = dashboard.todaySchedule.fajrMillis
        if (f > nowMillis) f else f + 24L * 3600_000L
    }
    val recommendedBedtimeMillis = nextFajrMillis - (stage1MinBefore * 60_000L) - (sleepHoursGoal * 3600_000L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("fajr_wake_ladder_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "سُلّم الاستيقاظ الذكي للفجر", "Smart Fajr Wake Ladder"),
            subtitle = L10n.pick(lang, "3 درجات لطيفة قبل الأذان + تحدّي يقظة ذكري يمنع الغفوة", "3 gentle escalating stages + dhikr wake challenge"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "الفجر القادم: ${formatTimeOfDay(nextFajrMillis)}", "Next Fajr: ${formatTimeOfDay(nextFajrMillis)}"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.goldAccent
                            )
                            Text(
                                text = L10n.pick(lang, "متبقي ${formatDurationAr(nextFajrMillis - nowMillis)}", "In ${formatDurationAr(nextFajrMillis - nowMillis)}"),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldPrimary
                            )
                        }
                        Switch(
                            checked = ladderEnabled,
                            onCheckedChange = {
                                ladderEnabled = it
                                FajrLadderStore.saveBool(context, "enabled", it)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldPrimary.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Bedtime, null, tint = colors.goldAccent)
                            Column {
                                Text(
                                    L10n.pick(lang, "أفضل وقت للنوم لتحصل على $sleepHoursGoal ساعات هادئة:", "Ideal bedtime for $sleepHoursGoal restful hours:"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    formatTimeOfDay(recommendedBedtimeMillis),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3 Ladder Stages
            item {
                LadderStageCard(
                    step = 1,
                    title = L10n.pick(lang, "الدرجة 1: تنبيه تمهيدي لطيف (قبل السحور/القيام)", "Stage 1: Gentle Pre-Alarm"),
                    timeLabel = formatTimeOfDay(nextFajrMillis - stage1MinBefore * 60_000L),
                    minutesBefore = stage1MinBefore,
                    range = 20f..60f,
                    accent = Color(0xFF64B5F6),
                    onChangeMinutes = {
                        stage1MinBefore = it
                        FajrLadderStore.saveInt(context, "s1", it)
                    }
                )
            }
            item {
                LadderStageCard(
                    step = 2,
                    title = L10n.pick(lang, "الدرجة 2: نغمة دافئة + تذكير «الصلاة خير من النوم»", "Stage 2: Warm Chime Reminder"),
                    timeLabel = formatTimeOfDay(nextFajrMillis - stage2MinBefore * 60_000L),
                    minutesBefore = stage2MinBefore,
                    range = 8f..30f,
                    accent = GoldPrimary,
                    onChangeMinutes = {
                        stage2MinBefore = it
                        FajrLadderStore.saveInt(context, "s2", it)
                    }
                )
            }
            item {
                LadderStageCard(
                    step = 3,
                    title = L10n.pick(lang, "الدرجة 3: تنبيه الحسم + تحدّي اليقظة الذكري", "Stage 3: Wake-Up Challenge"),
                    timeLabel = formatTimeOfDay(nextFajrMillis - stage3MinBefore * 60_000L),
                    minutesBefore = stage3MinBefore,
                    range = 1f..15f,
                    accent = EmeraldPrimary,
                    onChangeMinutes = {
                        stage3MinBefore = it
                        FajrLadderStore.saveInt(context, "s3", it)
                    }
                )
            }

            // Sleep Hours Preference
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        L10n.pick(lang, "ساعات النوم المستهدفة: $sleepHoursGoal ساعات", "Target sleep duration: $sleepHoursGoal hrs"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = sleepHoursGoal.toFloat(),
                        onValueChange = {
                            sleepHoursGoal = it.toInt()
                            FajrLadderStore.saveInt(context, "sleep_h", sleepHoursGoal)
                        },
                        valueRange = 5f..9f,
                        steps = 3,
                        colors = SliderDefaults.colors(thumbColor = GoldPrimary, activeTrackColor = GoldPrimary)
                    )
                }
            }

            // Interactive Dhikr Wake-Up Challenge Simulator
            item {
                LiquidGlassCard(strong = true) {
                    Text(
                        L10n.pick(lang, "جرّب تحدّي اليقظة الذكري الآن", "Try the Dhikr Wake-Up Challenge"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    if (!challengeActive && !challengeCompleted) {
                        Text(
                            L10n.pick(
                                lang,
                                "عند استيقاظك للفجر اقرأ ذكر الاستيقاظ 3 مرات بالضغط لإيقاف الغفوة وتنشيط القلب فوراً.",
                                "On wake-up, tap 3 times reciting the awakening dhikr to silence snooze mindfully."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                challengeActive = true
                                challengeTaps = 0
                                challengeCompleted = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Alarm, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(L10n.pick(lang, "بدء التحدّي الآن", "Start Challenge"))
                        }
                    } else if (challengeCompleted) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldPrimary)
                            Text(
                                L10n.pick(lang, "أحسنت! بارك الله في بكورك ✨", "Well done! Blessed early rising ✨"),
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenMorningAdhkar,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(L10n.pick(lang, "أذكار الصباح والاستيقاظ", "Morning Adhkar"), color = Color(0xFF1A1405), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    challengeCompleted = false
                                    challengeActive = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(L10n.pick(lang, "إعادة", "Reset"))
                            }
                        }
                    } else {
                        Text(
                            text = "الحمد لله الذي أحيانا بعد ما أماتنا وإليه النشور",
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center,
                            color = colors.goldAccent,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                challengeTaps += 1
                                if (challengeTaps >= 3) {
                                    challengeActive = false
                                    challengeCompleted = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                        ) {
                            Text(
                                L10n.pick(lang, "قَرَأْتُ الذّكر ($challengeTaps / 3)", "Recited ($challengeTaps / 3)"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LadderStageCard(
    step: Int,
    title: String,
    timeLabel: String,
    minutesBefore: Int,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChangeMinutes: (Int) -> Unit
) {
    LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$step", fontWeight = FontWeight.ExtraBold, color = accent)
                }
                Column {
                    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "قبل الفجر بـ $minutesBefore د · $timeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
        }
        Slider(
            value = minutesBefore.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { onChangeMinutes(it.toInt()) },
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
    }
}
