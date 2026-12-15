package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.ui.i18n.L10n
import com.example.ui.theme.LocalNoorColors
import kotlin.math.sin

data class CelestialArcPosition(
    val isDaytime: Boolean,
    val progress: Float
)

data class SacredSunnahWindows(
    val duhaStartMillis: Long,
    val duhaEndMillis: Long,
    val islamicMidnightMillis: Long,
    val lastThirdStartMillis: Long,
    val isInDuhaNow: Boolean,
    val isInLastThirdNow: Boolean
)

object CelestialHorizonMath {
    private const val ONE_DAY_MS = 24L * 3600_000L

    fun computeArcPosition(
        schedule: DailyPrayerSchedule,
        nowMillis: Long
    ): CelestialArcPosition {
        val sunrise = schedule.sunriseMillis
        val maghrib = schedule.maghribMillis
        if (nowMillis in sunrise until maghrib && maghrib > sunrise) {
            val fraction = ((nowMillis - sunrise).toFloat() / (maghrib - sunrise).toFloat()).coerceIn(0f, 1f)
            return CelestialArcPosition(isDaytime = true, progress = fraction)
        }
        val (nightStart, nightEnd) = if (nowMillis < sunrise) {
            (maghrib - ONE_DAY_MS) to sunrise
        } else {
            maghrib to (sunrise + ONE_DAY_MS)
        }
        val span = (nightEnd - nightStart).coerceAtLeast(1L)
        val fraction = ((nowMillis - nightStart).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        return CelestialArcPosition(isDaytime = false, progress = fraction)
    }

    fun computeSacredWindows(
        schedule: DailyPrayerSchedule,
        nowMillis: Long
    ): SacredSunnahWindows {
        val duhaStart = schedule.sunriseMillis + 15L * 60_000L
        val duhaEnd = (schedule.dhuhrMillis - 10L * 60_000L).coerceAtLeast(duhaStart + 60_000L)

        val (nightStart, nextFajr) = if (nowMillis < schedule.fajrMillis) {
            (schedule.maghribMillis - ONE_DAY_MS) to schedule.fajrMillis
        } else {
            schedule.maghribMillis to (schedule.fajrMillis + ONE_DAY_MS)
        }
        val nightDuration = (nextFajr - nightStart).coerceAtLeast(3_600_000L)
        val islamicMidnight = nightStart + (nightDuration / 2L)
        val lastThirdStart = nextFajr - (nightDuration / 3L)

        return SacredSunnahWindows(
            duhaStartMillis = duhaStart,
            duhaEndMillis = duhaEnd,
            islamicMidnightMillis = islamicMidnight,
            lastThirdStartMillis = lastThirdStart,
            isInDuhaNow = nowMillis in duhaStart until duhaEnd,
            isInLastThirdNow = nowMillis in lastThirdStart until nextFajr
        )
    }

    fun previewTimestampForArc(
        schedule: DailyPrayerSchedule,
        isDaytime: Boolean,
        progress: Float,
        nowMillis: Long
    ): Long {
        val clamped = progress.coerceIn(0f, 1f)
        val (startMs, endMs) = if (isDaytime && schedule.maghribMillis > schedule.sunriseMillis) {
            schedule.sunriseMillis to schedule.maghribMillis
        } else if (nowMillis < schedule.sunriseMillis) {
            (schedule.maghribMillis - ONE_DAY_MS) to schedule.sunriseMillis
        } else {
            schedule.maghribMillis to (schedule.sunriseMillis + ONE_DAY_MS)
        }
        val span = (endMs - startMs).coerceAtLeast(1L)
        return startMs + (span * clamped).toLong()
    }
}

/**
 * Interactive Celestial Sun/Moon Horizon Arc + Sacred Sunnah Windows card for [PrayerTimesScreen].
 */
@Composable
fun CelestialPrayerHorizonCard(
    schedule: DailyPrayerSchedule,
    nowMillis: Long,
    timezoneId: String,
    lang: AppLanguage,
    is24Hour: Boolean,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val liveArcPos = remember(schedule, nowMillis) {
        CelestialHorizonMath.computeArcPosition(schedule, nowMillis)
    }
    var scrubProgress by remember { mutableStateOf<Float?>(null) }
    val effectiveMillis = remember(scrubProgress, liveArcPos.isDaytime, schedule, nowMillis) {
        val scrubbed = scrubProgress
        if (scrubbed == null) nowMillis
        else CelestialHorizonMath.previewTimestampForArc(schedule, liveArcPos.isDaytime, scrubbed, nowMillis)
    }
    val arcPos = remember(liveArcPos, scrubProgress) {
        val scrubbed = scrubProgress
        if (scrubbed == null) liveArcPos
        else liveArcPos.copy(progress = scrubbed.coerceIn(0f, 1f))
    }
    val windows = remember(schedule, effectiveMillis) {
        CelestialHorizonMath.computeSacredWindows(schedule, effectiveMillis)
    }

    val pulseTransition = rememberInfiniteTransition(label = "celestial_orb_pulse")
    val glowPulse by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_glow"
    )

    val orbColor = if (arcPos.isDaytime) Color(0xFFFBBF24) else noorColors.goldAccent
    val arcActiveColor = if (arcPos.isDaytime) Color(0xFFF59E0B) else noorColors.emeraldAccent

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("celestial_prayer_horizon_card"),
        strong = true,
        goldBorder = arcPos.isDaytime || windows.isInLastThirdNow,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (arcPos.isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                    contentDescription = null,
                    tint = orbColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (arcPos.isDaytime) {
                        L10n.pick(lang, "مسار الشمس وأوقات النوافل", "Solar Horizon & Sunnah Windows")
                    } else {
                        L10n.pick(lang, "مسار الليل وقيام الأسحار", "Night Horizon & Qiyam Windows")
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = orbColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (scrubProgress != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(orbColor.copy(alpha = 0.18f))
                        .border(1.dp, orbColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .clickable { scrubProgress = null }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("celestial_horizon_live_reset_btn")
                ) {
                    Text(
                        text = L10n.formatPrayerTime(effectiveMillis, timezoneId, lang, is24Hour, false, compact = true),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = orbColor
                    )
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = L10n.pick(lang, "العودة للوقت الحقيقي", "Reset to live time"),
                        tint = orbColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
            } else {
                Text(
                    text = "${(arcPos.progress * 100f).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = arcActiveColor
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val pad = 16.dp.toPx()
                            val span = (size.width - pad * 2f).coerceAtLeast(1f)
                            scrubProgress = ((offset.x - pad) / span).coerceIn(0f, 1f)
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            val pad = 16.dp.toPx()
                            val span = (size.width - pad * 2f).coerceAtLeast(1f)
                            scrubProgress = ((change.position.x - pad) / span).coerceIn(0f, 1f)
                        }
                    }
                    .testTag("celestial_horizon_canvas")
            ) {
                val w = size.width
                val h = size.height
                val padX = 16.dp.toPx()
                val horizonY = h - 10.dp.toPx()
                val arcHeight = h - 22.dp.toPx()
                val spanX = (w - padX * 2f).coerceAtLeast(1f)

                // Soft atmospheric dome aura beneath the celestial path
                val domePath = Path().apply {
                    moveTo(padX, horizonY)
                    val steps = 40
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val x = padX + spanX * t
                        val y = horizonY - sin(t * Math.PI).toFloat() * arcHeight
                        lineTo(x, y)
                    }
                    lineTo(w - padX, horizonY)
                    close()
                }
                drawPath(
                    path = domePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(orbColor.copy(alpha = 0.14f), Color.Transparent),
                        startY = horizonY - arcHeight,
                        endY = horizonY
                    )
                )

                // Subtle night stars inside dark sky arc
                if (!arcPos.isDaytime) {
                    val starOffsets = listOf(0.22f to 0.45f, 0.38f to 0.25f, 0.56f to 0.18f, 0.72f to 0.34f, 0.84f to 0.56f)
                    starOffsets.forEach { (tx, ty) ->
                        drawCircle(
                            color = Color(0xFFFFE7A3).copy(alpha = 0.42f),
                            radius = 1.6.dp.toPx(),
                            center = Offset(padX + spanX * tx, horizonY - arcHeight * (1f - ty))
                        )
                    }
                }

                // Dashed baseline horizon
                drawLine(
                    color = arcActiveColor.copy(alpha = 0.28f),
                    start = Offset(padX, horizonY),
                    end = Offset(w - padX, horizonY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                // Inactive background arc path
                val fullArc = Path()
                val steps = 40
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val x = padX + spanX * t
                    val y = horizonY - sin(t * Math.PI).toFloat() * arcHeight
                    if (i == 0) fullArc.moveTo(x, y) else fullArc.lineTo(x, y)
                }
                drawPath(
                    path = fullArc,
                    color = arcActiveColor.copy(alpha = 0.22f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Illuminated progress arc up to current time
                val progressSteps = (steps * arcPos.progress).toInt().coerceAtLeast(1)
                val litArc = Path()
                for (i in 0..progressSteps) {
                    val t = (i / steps.toFloat()).coerceAtMost(arcPos.progress)
                    val x = padX + spanX * t
                    val y = horizonY - sin(t * Math.PI).toFloat() * arcHeight
                    if (i == 0) litArc.moveTo(x, y) else litArc.lineTo(x, y)
                }
                drawPath(
                    path = litArc,
                    brush = Brush.horizontalGradient(
                        listOf(arcActiveColor.copy(alpha = 0.55f), orbColor)
                    ),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Sun / Moon orb at exact progress point + light beam to horizon
                val orbX = padX + spanX * arcPos.progress
                val orbY = horizonY - sin(arcPos.progress * Math.PI).toFloat() * arcHeight
                drawLine(
                    color = orbColor.copy(alpha = 0.30f),
                    start = Offset(orbX, orbY),
                    end = Offset(orbX, horizonY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbColor.copy(alpha = 0.48f), Color.Transparent),
                        center = Offset(orbX, orbY),
                        radius = 19.dp.toPx() * glowPulse
                    ),
                    radius = 19.dp.toPx() * glowPulse,
                    center = Offset(orbX, orbY)
                )
                drawCircle(
                    color = orbColor,
                    radius = 6.8.dp.toPx(),
                    center = Offset(orbX, orbY)
                )
            }
        }
        Text(
            text = L10n.pick(
                lang,
                if (scrubProgress != null) "معاينة فلكية تفاعلية · اضغط «الوقت» للعودة للآن" else "اسحب إصبعك على القوس لاستعراض حركة الشمس والقمر ✨",
                if (scrubProgress != null) "Interactive sky preview · Tap chip to return to live" else "Slide across arc to scrub Sun & Moon windows ✨"
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HorizonWindowPill(
                title = L10n.pick(lang, "صلاة الضحى", "Duha"),
                timeLabel = L10n.formatPrayerTime(windows.duhaStartMillis, timezoneId, lang, is24Hour, false, compact = true),
                highlighted = windows.isInDuhaNow,
                accentColor = Color(0xFFFBBF24),
                modifier = Modifier.weight(1f)
            )
            HorizonWindowPill(
                title = L10n.pick(lang, "منتصف الليل", "Midnight"),
                timeLabel = L10n.formatPrayerTime(windows.islamicMidnightMillis, timezoneId, lang, is24Hour, false, compact = true),
                highlighted = false,
                accentColor = noorColors.goldAccent,
                modifier = Modifier.weight(1f)
            )
            HorizonWindowPill(
                title = L10n.pick(lang, "الثلث الأخير", "Last Third"),
                timeLabel = L10n.formatPrayerTime(windows.lastThirdStartMillis, timezoneId, lang, is24Hour, false, compact = true),
                highlighted = windows.isInLastThirdNow,
                accentColor = noorColors.emeraldAccent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HorizonWindowPill(
    title: String,
    timeLabel: String,
    highlighted: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlighted) accentColor.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            )
            .border(
                width = if (highlighted) 1.1.dp else 0.7.dp,
                color = if (highlighted) accentColor.copy(alpha = 0.65f) else noorColors.glassBorderBottom.copy(alpha = 0.35f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = timeLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = if (highlighted) accentColor else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
