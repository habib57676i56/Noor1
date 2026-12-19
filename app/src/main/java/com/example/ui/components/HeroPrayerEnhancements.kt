package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.OpenInNew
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.PrayerName
import com.example.ui.i18n.L10n
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBright
import kotlin.math.abs
import kotlin.math.sin

/**
 * Isolated experimental Prayer Card visual & interactive enhancements:
 * 1. Architectural Mihrab arch crest + soft breathing volumetric light shafts.
 * 2. Luminous Day-Path Horizon Arc for the 5 obligatory prayers with live moving orb & tap details.
 * 3. Pre-Adhan calm golden pulse reminder strip + tap-to-expand inline full daily schedule.
 *
 * Kept in its own file so reverting to the previous card design is instant and clean.
 */
@Composable
internal fun MihrabVolumetricLightOverlay(
    breathPhase: Float,
    isPreAdhanWindow: Boolean,
    intensity: Float,
    modifier: Modifier = Modifier
) {
    val breathAlpha = (0.55f + 0.45f * sin(breathPhase.toDouble()).toFloat()).coerceIn(0f, 1f)
    val baseBoost = if (isPreAdhanWindow) 1.55f else 1.0f
    val rayAlpha = (0.08f + breathAlpha * 0.08f) * intensity.coerceIn(0.6f, 1.35f) * baseBoost

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val apexX = w * 0.5f
        val apexY = 5.dp.toPx()

        // 1. Volumetric diagonal light shafts streaming softly from the Mihrab crest
        val shaftLeft = Path().apply {
            moveTo(apexX - w * 0.08f, apexY)
            lineTo(apexX + w * 0.08f, apexY)
            lineTo(apexX + w * 0.36f, h * 0.92f)
            lineTo(apexX - w * 0.36f, h * 0.92f)
            close()
        }
        drawPath(
            path = shaftLeft,
            brush = Brush.verticalGradient(
                colors = listOf(
                    GoldBright.copy(alpha = rayAlpha.coerceAtMost(0.28f)),
                    Color(0xFFFFE599).copy(alpha = (rayAlpha * 0.45f).coerceAtMost(0.14f)),
                    Color.Transparent
                ),
                startY = apexY,
                endY = h * 0.92f
            )
        )

        // Two narrower outer filigree shafts
        val sideOffsets = listOf(-0.26f to -0.05f, 0.05f to 0.26f)
        sideOffsets.forEach { (startFrac, endSpread) ->
            val p = Path().apply {
                moveTo(apexX + w * startFrac, apexY + 8.dp.toPx())
                lineTo(apexX + w * (startFrac + 0.05f), apexY + 8.dp.toPx())
                lineTo(apexX + w * (endSpread + 0.20f), h * 0.78f)
                lineTo(apexX + w * (endSpread - 0.06f), h * 0.78f)
                close()
            }
            drawPath(
                path = p,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GoldBright.copy(alpha = (rayAlpha * 0.55f).coerceAtMost(0.16f)),
                        Color.Transparent
                    ),
                    startY = apexY,
                    endY = h * 0.78f
                )
            )
        }

        // 2. Delicate pointed Islamic Mihrab arch crest along the top rim
        val shoulderY = 26.dp.toPx()
        val archPath = Path().apply {
            moveTo(22.dp.toPx(), shoulderY)
            quadraticTo(w * 0.28f, shoulderY, apexX - w * 0.14f, 12.dp.toPx())
            quadraticTo(apexX - w * 0.05f, apexY, apexX, apexY)
            quadraticTo(apexX + w * 0.05f, apexY, apexX + w * 0.14f, 12.dp.toPx())
            quadraticTo(w * 0.72f, shoulderY, w - 22.dp.toPx(), shoulderY)
        }
        drawPath(
            path = archPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    GoldBright.copy(alpha = (0.28f + breathAlpha * 0.22f).coerceAtMost(0.62f)),
                    Color(0xFFFFF5CC).copy(alpha = (0.48f + breathAlpha * 0.30f).coerceAtMost(0.86f)),
                    GoldBright.copy(alpha = (0.28f + breathAlpha * 0.22f).coerceAtMost(0.62f)),
                    Color.Transparent
                )
            ),
            style = Stroke(width = if (isPreAdhanWindow) 1.5.dp.toPx() else 1.1.dp.toPx(), cap = StrokeCap.Round)
        )

        // Glowing keystone diamond bead at the apex of the Mihrab
        drawCircle(
            color = GoldBright.copy(alpha = (0.24f + breathAlpha * 0.30f).coerceAtMost(0.65f)),
            radius = if (isPreAdhanWindow) 7.dp.toPx() else 5.dp.toPx(),
            center = Offset(apexX, apexY + 1.dp.toPx())
        )
        drawCircle(
            color = Color(0xFFFFF9DF),
            radius = 2.dp.toPx(),
            center = Offset(apexX, apexY + 1.dp.toPx())
        )
    }
}

@Composable
internal fun PreAdhanPulseStrip(
    remainingMillis: Long,
    lang: AppLanguage,
    breathPhase: Float,
    modifier: Modifier = Modifier
) {
    val pulse = (0.55f + 0.45f * sin(breathPhase.toDouble() * 2.0).toFloat()).coerceIn(0.2f, 1f)
    val minsLeft = (remainingMillis / 60_000L).coerceAtLeast(0L)
    val label = if (minsLeft <= 1L) {
        L10n.pick(lang, "حان وقت الاستعداد للأذان — اغتنم الدعاء", "Adhan is arriving — pause for supplication")
    } else {
        L10n.pick(
            lang,
            "اقترب الأذان ($minsLeft د) — الدعاء بين الأذان والإقامة مستجاب",
            "Adhan in $minsLeft min — supplicate between Adhan & Iqamah"
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        GoldBright.copy(alpha = 0.16f + pulse * 0.10f),
                        Color(0x55082A1F),
                        GoldBright.copy(alpha = 0.14f + pulse * 0.08f)
                    )
                )
            )
            .border(
                width = 0.9.dp,
                color = GoldBright.copy(alpha = 0.45f + pulse * 0.35f),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 11.dp, vertical = 5.dp)
            .testTag("hero_pre_adhan_pulse_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = GoldBright.copy(alpha = 0.7f + pulse * 0.3f),
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFF6D6),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Luminous Day-Path Horizon Arc displaying the 5 obligatory prayers along a gently arched path.
 * A radiant pearl-gold orb moves smoothly in real time from Fajr to Isha.
 * Tapping any prayer node displays an inline delta tooltip (remaining / elapsed).
 */
@Composable
internal fun LuminousPrayerDayPathArc(
    schedule: DailyPrayerSchedule,
    nowMillis: Long,
    nextPrayer: PrayerName,
    timezoneId: String,
    is24Hour: Boolean,
    lang: AppLanguage,
    breathPhase: Float,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val fivePrayers = remember(schedule) {
        listOf(
            PrayerName.FAJR to schedule.fajrMillis,
            PrayerName.DHUHR to schedule.dhuhrMillis,
            PrayerName.ASR to schedule.asrMillis,
            PrayerName.MAGHRIB to schedule.maghribMillis,
            PrayerName.ISHA to schedule.ishaMillis
        )
    }
    var inspectedPrayer by remember { mutableStateOf<PrayerName?>(null) }

    val startMs = schedule.fajrMillis
    val endMs = schedule.ishaMillis.coerceAtLeast(startMs + 1L)
    val dayFraction = ((nowMillis - startMs).toFloat() / (endMs - startMs).toFloat()).coerceIn(0f, 1f)
    val pulse = (0.5f + 0.5f * sin(breathPhase.toDouble() * 1.6).toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_day_path_arc"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Optional inline tooltip when user taps any of the 5 nodes
        AnimatedVisibility(
            visible = inspectedPrayer != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            inspectedPrayer?.let { target ->
                val targetMs = schedule.timeFor(target)
                val diffMs = targetMs - nowMillis
                val formattedTime = L10n.formatPrayerTime(targetMs, timezoneId, lang, is24Hour, includeSeconds = false)
                val deltaText = formatCompactDelta(diffMs, lang)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x5A062218))
                        .border(0.8.dp, GoldBright.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .clickable { inspectedPrayer = null }
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${L10n.prayerName(target, lang)} · $formattedTime · $deltaText",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFF5D1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Luminous Curved Arc Canvas + Real-Time Sun/Light Orb
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 18.dp.toPx()
                val baseY = size.height - 4.dp.toPx()
                val peakY = 5.dp.toPx()
                val spanW = (size.width - padX * 2f).coerceAtLeast(1f)

                fun arcPoint(t: Float): Offset {
                    val x = padX + spanW * t
                    // Smooth parabola peeking at midday
                    val arch = 4f * t * (1f - t)
                    val y = baseY - (baseY - peakY) * arch
                    return Offset(x, y)
                }

                // Dim track arc
                val fullPath = Path().apply {
                    val steps = 32
                    for (i in 0..steps) {
                        val pt = arcPoint(i / steps.toFloat())
                        if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = fullPath,
                    color = Color.White.copy(alpha = 0.22f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active elapsed emerald-to-gold arc
                val activePath = Path().apply {
                    val steps = 28
                    val clamped = dayFraction.coerceAtLeast(0.01f)
                    for (i in 0..steps) {
                        val t = (i / steps.toFloat()) * clamped
                        val pt = arcPoint(t)
                        if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = activePath,
                    brush = Brush.horizontalGradient(
                        listOf(EmeraldSoft, GoldBright)
                    ),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // 5 prayer node dots anchored along the curve
                fivePrayers.forEachIndexed { idx, (prayer, timeMs) ->
                    val t = idx / 4f
                    val pt = arcPoint(t)
                    val isPassed = nowMillis >= timeMs
                    val isNext = prayer == nextPrayer
                    val isSelected = prayer == inspectedPrayer
                    when {
                        isNext -> {
                            drawCircle(
                                color = GoldBright.copy(alpha = 0.24f + pulse * 0.24f),
                                radius = 7.5.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = GoldBright,
                                radius = 3.8.dp.toPx(),
                                center = pt
                            )
                        }
                        isPassed -> {
                            drawCircle(
                                color = EmeraldSoft.copy(alpha = 0.90f),
                                radius = if (isSelected) 4.2.dp.toPx() else 3.dp.toPx(),
                                center = pt
                            )
                        }
                        else -> {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.55f),
                                radius = if (isSelected) 4.dp.toPx() else 2.6.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                // Live gliding pearl-gold orb representing exact current time progress
                val orbPt = arcPoint(dayFraction)
                drawCircle(
                    color = GoldBright.copy(alpha = 0.30f + pulse * 0.20f),
                    radius = 7.dp.toPx(),
                    center = orbPt
                )
                drawCircle(
                    color = Color(0xFFFFFCEB),
                    radius = 3.2.dp.toPx(),
                    center = orbPt
                )
            }
        }

        // Interactive tappable labels for the 5 prayers + Expand/Collapse Chevron
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            fivePrayers.forEach { (prayer, timeMs) ->
                val isNext = prayer == nextPrayer
                val isPassed = nowMillis >= timeMs
                val isSelected = prayer == inspectedPrayer
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            inspectedPrayer = if (inspectedPrayer == prayer) null else prayer
                        }
                        .padding(vertical = 3.dp)
                        .testTag("hero_arc_node_${prayer.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = L10n.prayerName(prayer, lang),
                        fontSize = 10.sp,
                        fontWeight = if (isNext || isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = when {
                            isNext -> GoldBright
                            isSelected -> Color(0xFFFFF5D1)
                            isPassed -> EmeraldSoft.copy(alpha = 0.90f)
                            else -> Color.White.copy(alpha = 0.70f)
                        },
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x4507251C))
                    .border(0.8.dp, GoldBright.copy(alpha = 0.45f), CircleShape)
                    .clickable(onClick = onToggleExpand)
                    .padding(4.dp)
                    .testTag("hero_expand_schedule_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) {
                        L10n.pick(lang, "طي المواقيت", "Collapse schedule")
                    } else {
                        L10n.pick(lang, "عرض كل المواقيت", "Expand full schedule")
                    },
                    tint = GoldBright,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Expandable frosted glass panel revealed when user taps the Prayer Card or its chevron.
 * Shows all 6 daily times + computed Last Third of Night (Qiyam / Tahajjud) + link to full Prayers screen.
 */
@Composable
internal fun HeroExpandedSchedulePanel(
    schedule: DailyPrayerSchedule,
    nowMillis: Long,
    nextPrayer: PrayerName,
    timezoneId: String,
    is24Hour: Boolean,
    lang: AppLanguage,
    onOpenFullPrayers: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Compute Last Third of Night window between Maghrib and next Fajr (approx +24h from today's Fajr)
    val nextFajrApprox = schedule.fajrMillis + 24L * 60L * 60L * 1000L
    val nightDurationMs = (nextFajrApprox - schedule.maghribMillis).coerceAtLeast(6L * 3600_000L)
    val lastThirdStartMs = nextFajrApprox - nightDurationMs / 3L

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x66051D16))
            .border(0.9.dp, GoldBright.copy(alpha = 0.36f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("hero_expanded_schedule_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 2 rows x 3 items grid for all 6 times
        schedule.allOrdered().chunked(3).forEach { triplet ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                triplet.forEach { (prayer, timeMs) ->
                    val isNext = prayer == nextPrayer
                    val isPassed = nowMillis >= timeMs
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isNext) GoldBright.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = if (isPassed) 0.05f else 0.09f)
                            )
                            .border(
                                width = if (isNext) 1.dp else 0.6.dp,
                                color = if (isNext) GoldBright.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = L10n.prayerName(prayer, lang),
                            fontSize = 11.sp,
                            fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isNext) GoldBright else if (isPassed) EmeraldSoft.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.88f),
                            maxLines = 1
                        )
                        Text(
                            text = L10n.formatPrayerTime(timeMs, timezoneId, lang, is24Hour, includeSeconds = false),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Last Third of Night (Qiyam) + Full Prayers Page Shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.NightsStay, null, tint = GoldBright, modifier = Modifier.size(14.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "الثلث الأخير: ${L10n.formatPrayerTime(lastThirdStartMs, timezoneId, lang, is24Hour, includeSeconds = false)}",
                        "Last Third: ${L10n.formatPrayerTime(lastThirdStartMs, timezoneId, lang, is24Hour, includeSeconds = false)}"
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = Color(0xFFFFF2C2),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(GoldBright.copy(alpha = 0.18f))
                    .border(0.8.dp, GoldBright.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .clickable(onClick = onOpenFullPrayers)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("hero_open_full_prayers_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = L10n.pick(lang, "التفاصيل", "Details"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldBright
                )
                Icon(Icons.Rounded.OpenInNew, null, tint = GoldBright, modifier = Modifier.size(12.dp))
            }
        }
    }
}

private fun formatCompactDelta(diffMillis: Long, lang: AppLanguage): String {
    val totalMinutes = (abs(diffMillis) / 60_000L).toInt()
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    val amount = when {
        h > 0 && m > 0 -> L10n.pick(lang, "${h}س ${m}د", "${h}h ${m}m")
        h > 0 -> L10n.pick(lang, "${h}س", "${h}h")
        else -> L10n.pick(lang, "${m}د", "${m}m")
    }
    return if (diffMillis >= 0L) {
        L10n.pick(lang, "بعد $amount", "in $amount")
    } else {
        L10n.pick(lang, "مضى $amount", "$amount ago")
    }
}
