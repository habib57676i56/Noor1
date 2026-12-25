package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.PrayerName
import kotlinx.coroutines.delay
import com.example.ui.i18n.L10n
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors

/**
 * Compact 1-tap horizontal strip letting the user preview ALL 6 living prayer skies
 * instantaneously without waiting for each prayer time, plus a clear "Live" reset pill.
 */
@Composable
fun LivingSkyPreviewStrip(
    lang: AppLanguage,
    activePreview: PrayerName?,
    livePrayer: PrayerName,
    onSelectPreview: (PrayerName?) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val noorColors = LocalNoorColors.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = noorColors.goldAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = L10n.pick(lang, "معاينة السماء الحية", "Live Sky Preview", "Jonli osmon ko'rinishi"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (activePreview != null) {
                Text(
                    text = L10n.pick(lang, "وضع المعاينة", "Preview Active"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .testTag("sky_preview_strip"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live reset chip
            SkyPreviewPill(
                label = L10n.pick(lang, "حي ●", "Live ●"),
                selected = activePreview == null,
                accentColor = if (activePreview == null) Color(0xFF4ADE80) else noorColors.goldAccent,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectPreview(null)
                },
                modifier = Modifier.testTag("sky_preview_chip_live")
            )

            PrayerName.entries.forEach { prayer ->
                val isSelected = activePreview == prayer
                val isNow = activePreview == null && livePrayer == prayer
                val chipAccent = when (prayer) {
                    PrayerName.FAJR -> Color(0xFF8AB4FF)
                    PrayerName.SUNRISE -> Color(0xFFFFB273)
                    PrayerName.DHUHR -> Color(0xFF5CE2D6)
                    PrayerName.ASR -> Color(0xFFFFC857)
                    PrayerName.MAGHRIB -> Color(0xFFFF8652)
                    PrayerName.ISHA -> Color(0xFF72D8D2)
                }
                SkyPreviewPill(
                    label = L10n.prayerName(prayer, lang),
                    selected = isSelected,
                    accentColor = if (isSelected || isNow) chipAccent else noorColors.goldAccent,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectPreview(prayer)
                    },
                    modifier = Modifier.testTag("sky_preview_chip_${prayer.key}")
                )
            }
        }
    }
}

@Composable
private fun SkyPreviewPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.24f) else noorColors.glassSurface,
        animationSpec = tween(260),
        label = "preview_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.85f) else noorColors.glassBorderBottom,
        animationSpec = tween(260),
        label = "preview_pill_border"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Compact serene interactive daily worship tracker on Home showing real live progress for:
 * - 5 daily prayers (directly tappable to check off entered prayers right from the card!)
 * - Streak badge (consecutive active days from real activity log)
 * - Mini 7-day weekly prayer bar chart (real Room daily logs)
 * - Morning & Evening Adhkar quick chips
 */
@Composable
fun DailyWorshipPulseCard(
    lang: AppLanguage,
    prayedCount: Int,
    prayedFlags: List<Pair<PrayerName, Boolean>>,
    enteredFlags: Map<PrayerName, Boolean> = emptyMap(),
    onTogglePrayer: ((PrayerName) -> Unit)? = null,
    streakDays: Int = 0,
    weeklyPrayerCounts: List<Int> = emptyList(),
    morningCompleted: Int,
    morningTotal: Int,
    eveningCompleted: Int,
    eveningTotal: Int,
    onOpenPrayers: () -> Unit,
    onOpenMorningAdhkar: () -> Unit,
    onOpenEveningAdhkar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val noorColors = LocalNoorColors.current
    val safeMorningTotal = morningTotal.coerceAtLeast(1)
    val safeEveningTotal = eveningTotal.coerceAtLeast(1)
    val morningDone = morningCompleted >= safeMorningTotal && morningTotal > 0
    val eveningDone = eveningCompleted >= safeEveningTotal && eveningTotal > 0
    val prayersDone = prayedCount >= 5
    val allDone = prayersDone && morningDone && eveningDone

    val overallFraction = (
        (prayedCount.coerceIn(0, 5) / 5f) * 0.6f +
            (morningCompleted.coerceIn(0, safeMorningTotal).toFloat() / safeMorningTotal) * 0.2f +
            (eveningCompleted.coerceIn(0, safeEveningTotal).toFloat() / safeEveningTotal) * 0.2f
        ).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = overallFraction,
        animationSpec = tween(550),
        label = "daily_worship_progress"
    )

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_daily_worship_pulse_card"),
        goldBorder = allDone || prayedCount >= 3,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (allDone) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (allDone) GoldBright else noorColors.emeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (allDone) {
                            L10n.pick(lang, "ما شاء الله! أتممت ورد اليوم ✨", "MashaAllah! Daily Wird Complete ✨")
                        } else {
                            L10n.pick(lang, "متابعة عبادات اليوم", "Today's Worship Pulse")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (allDone) GoldBright else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (streakDays > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GoldPrimary.copy(alpha = 0.16f))
                                .border(0.8.dp, GoldBright.copy(alpha = 0.50f), RoundedCornerShape(50))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = L10n.pick(lang, "$streakDays ي", "${streakDays}d"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = GoldBright
                            )
                        }
                    }
                    Text(
                        text = "${(overallFraction * 100f).toInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = noorColors.goldAccent
                    )
                }
            }

            // Sleek luminous gradient progress track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(noorColors.emeraldAccent, GoldPrimary, GoldBright)
                            )
                        )
                )
            }

            // Interactive 5 Daily Prayer Toggle Chips (direct 1-tap check-off inside the tracker!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                prayedFlags.forEach { (prayer, done) ->
                    val entered = enteredFlags[prayer] ?: true
                    val shortName = when (prayer) {
                        PrayerName.FAJR -> L10n.pick(lang, "فجر", "Faj")
                        PrayerName.DHUHR -> L10n.pick(lang, "ظهر", "Dhu")
                        PrayerName.ASR -> L10n.pick(lang, "عصر", "Asr")
                        PrayerName.MAGHRIB -> L10n.pick(lang, "مغرب", "Mag")
                        PrayerName.ISHA -> L10n.pick(lang, "عشاء", "Ish")
                        PrayerName.SUNRISE -> ""
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    done -> noorColors.emeraldAccent.copy(alpha = 0.22f)
                                    entered -> Color.White.copy(alpha = 0.08f)
                                    else -> Color.White.copy(alpha = 0.03f)
                                }
                            )
                            .border(
                                0.9.dp,
                                when {
                                    done -> noorColors.emeraldAccent.copy(alpha = 0.72f)
                                    entered -> Color.White.copy(alpha = 0.18f)
                                    else -> Color.White.copy(alpha = 0.08f)
                                },
                                RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = entered || onTogglePrayer == null) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (onTogglePrayer != null && entered) onTogglePrayer(prayer)
                                else onOpenPrayers()
                            }
                            .testTag("pulse_prayer_toggle_${prayer.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            done -> noorColors.emeraldAccent
                                            entered -> noorColors.goldAccent.copy(alpha = 0.55f)
                                            else -> Color.White.copy(alpha = 0.18f)
                                        }
                                    )
                            )
                            Text(
                                text = shortName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = if (done) FontWeight.ExtraBold else FontWeight.Medium,
                                color = when {
                                    done -> noorColors.emeraldAccent
                                    entered -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Bottom Row: Weekly 7-Day Spark Bars + Morning & Evening Adhkar chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (weeklyPrayerCounts.isNotEmpty()) {
                    val last7 = weeklyPrayerCounts.takeLast(7)
                    Row(
                        modifier = Modifier
                            .weight(1.05f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(0.9.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenPrayers()
                            }
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        last7.forEachIndexed { idx, count ->
                            val isToday = idx == last7.lastIndex
                            val barFrac = (count.coerceIn(0, 5) / 5f).coerceAtLeast(0.14f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((28.dp * barFrac).coerceAtLeast(4.dp))
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        when {
                                            isToday && count >= 5 -> GoldBright
                                            isToday -> noorColors.emeraldAccent
                                            count >= 5 -> GoldPrimary.copy(alpha = 0.72f)
                                            count > 0 -> noorColors.emeraldAccent.copy(alpha = 0.52f)
                                            else -> Color.White.copy(alpha = 0.14f)
                                        }
                                    )
                            )
                        }
                    }
                }

                // Morning Adhkar quick chip
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (morningDone) GoldPrimary.copy(alpha = 0.18f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .border(
                            0.9.dp,
                            if (morningDone) GoldBright.copy(alpha = 0.65f)
                            else Color.White.copy(alpha = 0.14f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenMorningAdhkar()
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = if (morningDone) GoldBright else Color(0xFFFFD08E),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = L10n.pick(lang, "الصباح", "AM"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "$morningCompleted/$morningTotal",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = noorColors.goldAccent,
                        maxLines = 1
                    )
                }

                // Evening Adhkar quick chip
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (eveningDone) GoldPrimary.copy(alpha = 0.18f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .border(
                            0.9.dp,
                            if (eveningDone) GoldBright.copy(alpha = 0.65f)
                            else Color.White.copy(alpha = 0.14f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenEveningAdhkar()
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = if (eveningDone) GoldBright else Color(0xFF9AC2FF),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = L10n.pick(lang, "المساء", "PM"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "$eveningCompleted/$eveningTotal",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = noorColors.goldAccent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Lightweight, zero-jank atmospheric living sky backdrop overlay for core & secondary screens
 * (Home, Prayer Times, Qibla, Adhkar, Tasbih) harmonizing the whole app with the active sky & stars.
 */
@Composable
fun LivingSkyAmbientBackdrop(
    prayer: PrayerName,
    enabled: Boolean,
    todaySchedule: DailyPrayerSchedule? = null,
    tomorrowSchedule: DailyPrayerSchedule? = null,
    isPreviewOverride: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    var liveNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(todaySchedule != null, isPreviewOverride) {
        if (todaySchedule != null && !isPreviewOverride) {
            while (true) {
                delay(30_000L)
                liveNowMillis = System.currentTimeMillis()
            }
        }
    }
    val skyState = remember(prayer, todaySchedule, tomorrowSchedule, isPreviewOverride, liveNowMillis) {
        when {
            isPreviewOverride -> RealTimeSolarSkyEngine.fromPreviewPrayer(prayer, progress = 0.5f)
            todaySchedule != null -> RealTimeSolarSkyEngine.fromLiveTime(
                nowMillis = liveNowMillis,
                today = todaySchedule,
                tomorrow = tomorrowSchedule
            )
            else -> RealTimeSolarSkyEngine.fromNextPrayerFallback(prayer, progress = 0.5f)
        }
    }
    val animTop by animateColorAsState(skyState.ambientTop.copy(alpha = 0.44f), tween(950), label = "ambient_sky_top")
    val animMid by animateColorAsState(skyState.ambientMid.copy(alpha = 0.16f), tween(950), label = "ambient_sky_mid")
    val starAlpha by animateFloatAsState(skyState.starVisibility, tween(950), label = "ambient_sky_stars")

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to animTop,
                        0.34f to animMid,
                        0.68f to Color.Transparent
                    )
                )
        )
        if (starAlpha > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val points = listOf(
                    0.12f to 0.06f, 0.28f to 0.11f, 0.44f to 0.05f, 0.62f to 0.09f,
                    0.78f to 0.07f, 0.90f to 0.13f, 0.18f to 0.18f, 0.54f to 0.16f,
                    0.72f to 0.19f, 0.85f to 0.22f
                )
                points.forEachIndexed { idx, (px, py) ->
                    drawCircle(
                        color = Color(0xFFFFF8E2).copy(alpha = (if (idx % 3 == 0) 0.55f else 0.34f) * starAlpha),
                        radius = (if (idx % 3 == 0) 1.5.dp else 1.0.dp).toPx(),
                        center = Offset(size.width * px, size.height * py)
                    )
                }
            }
        }
    }
}

/**
 * Automatic sunset-to-dawn warm reading tint for Quran Mushaf & Adhkar screens.
 * Softens harsh blue glare gently after Maghrib until Fajr without obscuring typography
 * or hijacking any touch events.
 */
@Composable
fun SunsetReadingWarmthOverlay(
    prayer: PrayerName,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val targetAlpha = when {
        !enabled -> 0f
        prayer == PrayerName.MAGHRIB -> 0.065f
        prayer == PrayerName.ISHA -> 0.075f
        prayer == PrayerName.FAJR -> 0.045f
        else -> 0f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 1200),
        label = "sunset_reading_warmth"
    )
    val gyroTilt = rememberGyroParallaxState(enabled = enabled)

    Box(modifier = modifier.fillMaxSize()) {
        if (alpha > 0.004f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFFAA44).copy(alpha = alpha))
            )
        }
        if (enabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val shiftX = gyroTilt.x * w * 0.28f
                val shiftY = gyroTilt.y * h * 0.16f
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.38f to Color.Transparent,
                            0.50f to Color(0xFFFFEBC2).copy(alpha = 0.042f),
                            0.62f to Color.Transparent,
                            1.0f to Color.Transparent
                        ),
                        start = Offset(shiftX, shiftY),
                        end = Offset(w + shiftX, h * 0.72f + shiftY)
                    )
                )
            }
        }
    }
}
