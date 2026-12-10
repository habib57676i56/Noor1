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
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
    val arcPos = remember(schedule, nowMillis) {
        CelestialHorizonMath.computeArcPosition(schedule, nowMillis)
    }
    val windows = remember(schedule, nowMillis) {
        CelestialHorizonMath.computeSacredWindows(schedule, nowMillis)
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
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    color = orbColor
                )
            }
            Text(
                text = "${(arcPos.progress * 100f).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = arcActiveColor
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val w = size.width
            val h = size.height
            val padX = 16.dp.toPx()
            val horizonY = h - 10.dp.toPx()
            val arcHeight = h - 22.dp.toPx()
            val spanX = (w - padX * 2f).coerceAtLeast(1f)

            // Dashed baseline horizon
            drawLine(
                color = arcActiveColor.copy(alpha = 0.25f),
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

            // Sun / Moon orb at exact progress point
            val orbX = padX + spanX * arcPos.progress
            val orbY = horizonY - sin(arcPos.progress * Math.PI).toFloat() * arcHeight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbColor.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(orbX, orbY),
                    radius = 18.dp.toPx() * glowPulse
                ),
                radius = 18.dp.toPx() * glowPulse,
                center = Offset(orbX, orbY)
            )
            drawCircle(
                color = orbColor,
                radius = 6.5.dp.toPx(),
                center = Offset(orbX, orbY)
            )
        }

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
