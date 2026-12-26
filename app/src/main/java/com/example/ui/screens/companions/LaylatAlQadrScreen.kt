package com.example.ui.screens.companions

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.weather.LiveWeatherRepository
import com.example.domain.qadr.LaylatAlQadrNightForecast
import com.example.domain.qadr.LaylatAlQadrSignsEngine
import com.example.domain.qadr.LaylatAlQadrSnapshot
import com.example.domain.qadr.NightlyWeatherProfile
import com.example.domain.qadr.QadrSignCategory
import com.example.domain.qadr.QadrSignEvaluation
import com.example.domain.qadr.QadrUserObservation
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Sacred, scholarly Laylat al-Qadr Observatory driven by:
 * - Authentic reported Hadith signs (odd nights, mild balmy air, calm winds/clarity, waning crescent,
 *   and soft white rayless morning sunrise)
 * - Real Open-Meteo 10-day hourly nighttime + sunrise diffuse solar radiation forecasts (zero API key)
 * - Real synodic lunar astronomy
 * - Persistent personal observation check-ins for each night/morning
 *
 * Always framed with scholarly humility ("والله أعلم" — estimation from signs, never claiming unseen certainty).
 */
@Composable
fun LaylatAlQadrScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val dashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()
    val liveWeather by LiveWeatherRepository.state.collectAsStateWithLifecycle()

    var weatherMap by remember { mutableStateOf<Map<String, NightlyWeatherProfile>>(emptyMap()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var observationRevision by remember { mutableIntStateOf(0) }

    suspend fun refreshData(force: Boolean) {
        isRefreshing = true
        try {
            LiveWeatherRepository.refreshIfNeeded(
                context = context,
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                force = force
            )
            weatherMap = LaylatAlQadrSignsEngine.fetchNightlyWeatherProfiles(
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                force = force
            )
        } finally {
            isRefreshing = false
        }
    }

    LaunchedEffect(prefs.latitude, prefs.longitude) {
        refreshData(force = false)
    }

    val snapshot: LaylatAlQadrSnapshot = remember(
        dashboard.hijriToday,
        prefs.hijriAdjustmentDays,
        weatherMap,
        liveWeather,
        observationRevision
    ) {
        LaylatAlQadrSignsEngine.buildSnapshot(
            context = context,
            todayHijri = dashboard.hijriToday,
            hijriAdjustmentDays = prefs.hijriAdjustmentDays,
            weatherByDate = weatherMap,
            currentFallbackWeather = liveWeather
        )
    }

    var selectedNightNumber by remember(snapshot.isInRamadan) {
        mutableIntStateOf(snapshot.topCandidateNight?.nightNumber ?: snapshot.nights.firstOrNull()?.nightNumber ?: 0)
    }

    val activeNight = remember(snapshot, selectedNightNumber) {
        snapshot.nights.firstOrNull { it.nightNumber == selectedNightNumber }
            ?: snapshot.topCandidateNight
            ?: snapshot.nights.firstOrNull()
    }

    val isDark = colors.isDark

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "رصد علامات ليلة القدر", "Laylat al-Qadr Signs"),
            subtitle = if (snapshot.isInRamadan) {
                L10n.pick(lang, "تحرّي العشر الأواخر بالعلامات المأثورة", "Authentic signs for the Last 10 Nights")
            } else {
                L10n.pick(
                    lang,
                    "متبقٍ نحو ${snapshot.daysUntilRamadan} يوماً لرمضان • معاينة حية",
                    "~${snapshot.daysUntilRamadan} days to Ramadan • Live preview"
                )
            },
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        if (!isRefreshing) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch { refreshData(force = true) }
                        }
                    },
                    modifier = Modifier.testTag("qadr_refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.goldAccent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = L10n.pick(lang, "تحديث بيانات الطقس", "Refresh weather data"),
                            tint = colors.goldAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("laylat_al_qadr_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Serene Astronomical Hero Card
            activeNight?.let { night ->
                item(key = "qadr_hero") {
                    QadrHeroObservatoryCard(
                        night = night,
                        snapshot = snapshot,
                        cityLabel = L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn).ifBlank {
                            L10n.pick(lang, "موقعك", "Your Location")
                        },
                        isDark = isDark
                    )
                }
            }

            // 2. Last 10 Nights Timeline Selector
            item(key = "qadr_timeline") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (snapshot.isInRamadan) {
                            L10n.pick(lang, "ليالي العشر الأواخر", "Last 10 Nights of Ramadan")
                        } else {
                            L10n.pick(lang, "الليلة الحالية وأوتار رمضان القادم", "Tonight's Live Preview & Upcoming Odd Nights")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(snapshot.nights, key = { it.nightNumber }) { item ->
                            val selected = item.nightNumber == activeNight?.nightNumber
                            val isTop = snapshot.topCandidateNight?.nightNumber == item.nightNumber && !item.isPreviewNight
                            QadrNightPill(
                                night = item,
                                selected = selected,
                                isTop = isTop,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedNightNumber = item.nightNumber
                                }
                            )
                        }
                    }
                }
            }

            // 3. Detailed Authentic Signs Breakdown
            activeNight?.let { night ->
                item(key = "qadr_signs_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L10n.pick(lang, "تحليل العلامات المأثورة", "Authentic Signs Breakdown"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                if (night.hasLiveWeather) "قياس جوي حي" else "تقدير فلكي",
                                if (night.hasLiveWeather) "Live Telemetry" else "Astronomical"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (night.hasLiveWeather) EmeraldBright else colors.goldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                items(night.signs, key = { "${night.nightNumber}_${it.category.name}" }) { sign ->
                    QadrSignRowCard(sign = sign)
                }

                // 4. Personal Observation Check-In (Heart Serenity & Morning Sunrise Verification)
                item(key = "qadr_personal_log") {
                    val obsYear = if (snapshot.isInRamadan || night.isPreviewNight) {
                        snapshot.hijriYear
                    } else {
                        snapshot.hijriYear + if (dashboard.hijriToday.month > 9) 1 else 0
                    }
                    QadrPersonalObservationCard(
                        night = night,
                        onToggle = { updated ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            LaylatAlQadrSignsEngine.saveObservation(
                                context = context,
                                hijriYear = obsYear,
                                nightNumber = night.nightNumber,
                                observation = updated
                            )
                            observationRevision++
                        }
                    )
                }
            }

            // 5. Authentic Dua Card
            item(key = "qadr_dua") {
                LiquidGlassCard(
                    goldBorder = true,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = L10n.pick(lang, "دعاء ليلة القدر المأثور", "Authentic Supplication"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 20.sp,
                                lineHeight = 32.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "رواه الترمذي عن أم المؤمنين عائشة رضي الله عنها",
                                "O Allah, You are Pardoning and love pardon, so pardon me. (Tirmidhi)"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 6. Scholarly Humility & Data Transparency Footer
            item(key = "qadr_disclaimer") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.24f else 0.42f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "تنبيه علمي وشرعي",
                                "Scholarly Note"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.goldAccent
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "لا يعلم الجزم بليلة القدر إلا الله سبحانه، وإنما يعرض هذا المرصد مؤشر توافق تقريبي استناداً إلى العلامات المأثورة في السنة وبيانات الطقس والإشعاع الشمسي لموقعك. والأفضل قيام العشر الأواخر كلها.",
                                "Exact knowledge of Laylat al-Qadr belongs to Allah alone. This observatory presents an approximate sign-alignment index from authentic Hadith signs and live local weather & solar radiation data. Strive across all ten nights."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = L10n.pick(lang, snapshot.dataSourceNoteAr, snapshot.dataSourceNoteEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBright.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QadrHeroObservatoryCard(
    night: LaylatAlQadrNightForecast,
    snapshot: LaylatAlQadrSnapshot,
    cityLabel: String,
    isDark: Boolean
) {
    val lang = LocalAppLanguage.current
    val animatedProgress by animateFloatAsState(
        targetValue = (night.alignmentScore / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "qadr_alignment_arc"
    )

    val titleText = when {
        night.isPreviewNight -> L10n.pick(lang, "معاينة الليلة الحالية", "Tonight's Live Preview")
        else -> L10n.pick(lang, "ليلة ${night.nightNumber} من رمضان", "Night ${night.nightNumber} of Ramadan")
    }

    val verdictText = when {
        night.alignmentScore >= 80 -> L10n.pick(lang, "توافق قوي جداً مع العلامات", "Very high sign alignment")
        night.alignmentScore >= 65 -> L10n.pick(lang, "توافق جيّد — جدير بالاجتهاد", "Strong sign alignment")
        night.alignmentScore >= 48 -> L10n.pick(lang, "توافق متوسط", "Moderate alignment")
        else -> L10n.pick(lang, "توافق منخفض — والله أعلم", "Lower alignment — Allah knows best")
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color(0xFF061626),
                            Color(0xFF0B253A),
                            Color(0xFF0A2C29)
                        )
                    } else {
                        listOf(
                            Color(0xFF0D2840),
                            Color(0xFF143C54),
                            Color(0xFF0F4036)
                        )
                    },
                    start = Offset(0f, 0f),
                    end = Offset(900f, 700f)
                )
            )
            .padding(20.dp)
    ) {
        // Subtle calm starlight + waning crescent backdrop
        Canvas(
            modifier = Modifier
                .matchParentSize()
        ) {
            val stars = listOf(
                Offset(size.width * 0.14f, size.height * 0.22f) to 1.4f,
                Offset(size.width * 0.28f, size.height * 0.14f) to 1.1f,
                Offset(size.width * 0.42f, size.height * 0.28f) to 1.0f,
                Offset(size.width * 0.62f, size.height * 0.16f) to 1.5f,
                Offset(size.width * 0.88f, size.height * 0.24f) to 1.2f,
                Offset(size.width * 0.78f, size.height * 0.46f) to 1.0f,
                Offset(size.width * 0.18f, size.height * 0.74f) to 1.1f
            )
            stars.forEach { (pos, r) ->
                drawCircle(
                    color = Color(0xFFFFF6DC).copy(alpha = 0.45f),
                    radius = r.dp.toPx(),
                    center = pos
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = GoldBright.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, GoldBright.copy(alpha = 0.40f))
                    ) {
                        Text(
                            text = if (snapshot.isInRamadan && night.isOddNight && !night.isPreviewNight) {
                                L10n.pick(lang, "ليلة وتر • $cityLabel", "Odd Night • $cityLabel")
                            } else {
                                L10n.pick(lang, cityLabel, cityLabel)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDF8EC)
                    )
                    Text(
                        text = L10n.pick(lang, night.gregorianLabelAr, night.gregorianLabelEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC5D8E5)
                    )
                }

                // Exact Lunar Phase Illumination Dial
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(96.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 6.dp.toPx()
                        val pad = stroke * 0.5f + 2.dp.toPx()
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                        drawArc(
                            color = Color.White.copy(alpha = 0.14f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(GoldPrimary, GoldBright, Color(0xFFE7F7F0), GoldPrimary)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        // Subtle waning crescent disc in top center above percentage
                        val moonCenter = Offset(size.width * 0.5f, size.height * 0.33f)
                        val moonR = 9.dp.toPx()
                        drawCircle(
                            color = Color(0xFFFFF3CC).copy(alpha = 0.92f),
                            radius = moonR,
                            center = moonCenter
                        )
                        val shadowOffset = (night.moonIlluminationPct / 100f).coerceIn(0.05f, 0.95f) * moonR * 1.4f
                        drawCircle(
                            color = Color(0xFF0B253A),
                            radius = moonR * 0.94f,
                            center = Offset(moonCenter.x - moonR * 0.38f + shadowOffset, moonCenter.y - moonR * 0.1f)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 18.dp)
                    ) {
                        Text(
                            text = "${night.alignmentScore}%",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFFF7E2)
                        )
                        Text(
                            text = L10n.pick(lang, "توافق", "Match"),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = Color(0xFFB7CEDB)
                        )
                    }
                }
            }

            // Verdict line + Weather quick telemetry row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = verdictText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldBright,
                    modifier = Modifier.weight(1f)
                )
                night.weather?.let { w ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = "${w.nightAvgTempC.roundToInt()}° · ${w.nightAvgWindKmh.roundToInt()} km/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE7F2F8),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QadrNightPill(
    night: LaylatAlQadrNightForecast,
    selected: Boolean,
    isTop: Boolean,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    val bg by animateColorAsState(
        targetValue = when {
            selected -> GoldPrimary.copy(alpha = if (colors.isDark) 0.28f else 0.22f)
            night.isOddNight -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.38f else 0.56f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.18f else 0.30f)
        },
        animationSpec = tween(200),
        label = "qadr_pill_bg"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(
            width = if (selected) 1.3.dp else 0.7.dp,
            color = when {
                selected -> GoldBright
                isTop -> EmeraldBright.copy(alpha = 0.72f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            }
        ),
        modifier = Modifier
            .heightIn(min = 66.dp)
            .testTag("qadr_night_pill_${night.nightNumber}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (night.isPreviewNight) {
                    L10n.pick(lang, "الليلة", "Tonight")
                } else {
                    L10n.pick(lang, "ليلة ${night.nightNumber}", "Night ${night.nightNumber}")
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected || night.isOddNight) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.goldAccent else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${night.alignmentScore}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isTop) EmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (night.hasMorningObservation) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QadrSignRowCard(sign: QadrSignEvaluation) {
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    val icon: ImageVector = when (sign.category) {
        QadrSignCategory.ODD_NIGHT -> Icons.Rounded.AutoAwesome
        QadrSignCategory.MILD_TEMPERATURE -> Icons.Rounded.DeviceThermostat
        QadrSignCategory.CALM_WIND_NO_RAIN -> Icons.Rounded.Air
        QadrSignCategory.CLEAR_LUMINOUS_SKY -> Icons.Rounded.Cloud
        QadrSignCategory.CRESCENT_MOON -> Icons.Rounded.NightsStay
        QadrSignCategory.WHITE_RAYLESS_SUNRISE -> Icons.Rounded.WbTwilight
        QadrSignCategory.PERSONAL_OBSERVATION -> Icons.Rounded.SelfImprovement
    }
    val pct = (sign.matchScore * 100f).roundToInt().coerceIn(0, 100)
    val accentColor = when {
        pct >= 78 -> EmeraldBright
        pct >= 52 -> GoldBright
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    }

    LiquidGlassCard(
        goldBorder = pct >= 85,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = L10n.pick(lang, sign.titleAr, sign.titleEn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = L10n.pick(lang, sign.measuredValueAr, sign.measuredValueEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = L10n.pick(lang, sign.sourceAr, sign.sourceEn),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = colors.goldAccent.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
            LinearProgressIndicator(
                progress = { sign.matchScore.coerceIn(0f, 1f) },
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun QadrPersonalObservationCard(
    night: LaylatAlQadrNightForecast,
    onToggle: (QadrUserObservation) -> Unit
) {
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    val obs = night.observation

    LiquidGlassCard(
        contentPadding = PaddingValues(15.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = L10n.pick(lang, "توثيق مشاهدتك الشخصية", "Record Your Observation"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = L10n.pick(
                        lang,
                        "أضف ما شعرتَ به أو رأيتَه في صباح هذه الليلة لترتفع دقة المقارنة.",
                        "Log what you felt tonight or saw at sunrise to refine the alignment score."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ObservationToggleRow(
                    label = L10n.pick(lang, "انشراح وطمأنينة مميزة في القلب", "Deep serenity & calmness of heart"),
                    checked = obs.sereneHeart,
                    onClick = { onToggle(obs.copy(sereneHeart = !obs.sereneHeart)) }
                )
                ObservationToggleRow(
                    label = L10n.pick(lang, "هدوء وسكون غير معتاد في الليل", "Unusual quiet stillness at night"),
                    checked = obs.calmUnusualQuiet,
                    onClick = { onToggle(obs.copy(calmUnusualQuiet = !obs.calmUnusualQuiet)) }
                )
                ObservationToggleRow(
                    label = L10n.pick(lang, "جو معتدل لطيف لا حار ولا بارد", "Balanced mild weather felt"),
                    checked = obs.mildWeatherFelt,
                    onClick = { onToggle(obs.copy(mildWeatherFelt = !obs.mildWeatherFelt)) }
                )
                ObservationToggleRow(
                    label = L10n.pick(lang, "طلعت الشمس بيضاء لا شعاع لها", "Morning sun rose white without harsh rays"),
                    checked = obs.whiteRaylessSunrise,
                    onClick = { onToggle(obs.copy(whiteRaylessSunrise = !obs.whiteRaylessSunrise)) }
                )
            }

            if (obs.hasAny) {
                Text(
                    text = L10n.pick(
                        lang,
                        "تم تسجيل ${obs.count} من ٤ علامات شخصية لهذه الليلة.",
                        "Logged ${obs.count} of 4 personal observations for this night."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.goldAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ObservationToggleRow(
    label: String,
    checked: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalNoorColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (checked) {
            EmeraldPrimary.copy(alpha = if (colors.isDark) 0.24f else 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.25f else 0.42f)
        },
        border = BorderStroke(
            width = if (checked) 1.dp else 0.6.dp,
            color = if (checked) EmeraldBright.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (checked) EmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
