package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class DailyNoorLightSummary(
    val prayerRatio: Float,
    val sunnahRatio: Float,
    val adhkarRatio: Float,
    val tasbihRatio: Float,
    val overallPercent: Int,
    val prayedCount: Int,
    val sunnahDone: Int,
    val sunnahTotal: Int,
    val adhkarDone: Int,
    val adhkarTotal: Int,
    val tasbihDone: Int,
    val tasbihGoal: Int
)

object DailyNoorLightRingEngine {
    fun compute(
        prayedCount: Int,
        sunnahDone: Int,
        sunnahTotal: Int,
        adhkarDone: Int,
        adhkarTotal: Int,
        tasbihDone: Int,
        tasbihGoal: Int
    ): DailyNoorLightSummary {
        val safePrayed = prayedCount.coerceIn(0, 5)
        val safeSunnahTotal = sunnahTotal.coerceAtLeast(1)
        val safeSunnahDone = sunnahDone.coerceIn(0, safeSunnahTotal)
        val safeAdhkarTotal = adhkarTotal.coerceAtLeast(1)
        val safeAdhkarDone = adhkarDone.coerceIn(0, safeAdhkarTotal)
        val safeTasbihGoal = tasbihGoal.coerceAtLeast(1)
        val safeTasbihDone = tasbihDone.coerceAtLeast(0)

        val pRatio = (safePrayed / 5f).coerceIn(0f, 1f)
        val sRatio = (safeSunnahDone.toFloat() / safeSunnahTotal.toFloat()).coerceIn(0f, 1f)
        val aRatio = (safeAdhkarDone.toFloat() / safeAdhkarTotal.toFloat()).coerceIn(0f, 1f)
        val tRatio = (safeTasbihDone.toFloat() / safeTasbihGoal.toFloat()).coerceIn(0f, 1f)

        val weighted = (pRatio * 0.40f + sRatio * 0.25f + aRatio * 0.20f + tRatio * 0.15f).coerceIn(0f, 1f)
        return DailyNoorLightSummary(
            prayerRatio = pRatio,
            sunnahRatio = sRatio,
            adhkarRatio = aRatio,
            tasbihRatio = tRatio,
            overallPercent = (weighted * 100f).roundToInt(),
            prayedCount = safePrayed,
            sunnahDone = safeSunnahDone,
            sunnahTotal = safeSunnahTotal,
            adhkarDone = safeAdhkarDone,
            adhkarTotal = safeAdhkarTotal,
            tasbihDone = safeTasbihDone,
            tasbihGoal = safeTasbihGoal
        )
    }
}

/**
 * Interactive 4-Pillar Concentric Crystal Light Ring Card ("مؤشر النور اليومي").
 * Summarizes live daily completion across Obligatory Prayers, Prophetic Sunnahs, Morning/Evening Adhkar, and Tasbeeh,
 * with direct pillar navigation and a quick launch button to the detailed First-Install Tutorial.
 */
@Composable
fun DailyNoorLightRingCard(
    summary: DailyNoorLightSummary,
    onOpenPrayers: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenAppGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    var unifyPulseToken by remember { mutableIntStateOf(0) }
    val dialScaleAnim = remember { Animatable(1f) }

    LaunchedEffect(unifyPulseToken) {
        if (unifyPulseToken > 0) {
            dialScaleAnim.snapTo(0.96f)
            dialScaleAnim.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val animP by animateFloatAsState(summary.prayerRatio, tween(650, easing = FastOutSlowInEasing), label = "ring_p")
    val animS by animateFloatAsState(summary.sunnahRatio, tween(700, easing = FastOutSlowInEasing), label = "ring_s")
    val animA by animateFloatAsState(summary.adhkarRatio, tween(750, easing = FastOutSlowInEasing), label = "ring_a")
    val animT by animateFloatAsState(summary.tasbihRatio, tween(800, easing = FastOutSlowInEasing), label = "ring_t")

    val rings = remember(animP, animS, animA, animT) {
        listOf(
            animP to GoldBright,
            animS to EmeraldBright,
            animA to Color(0xFF38BDF8),
            animT to Color(0xFFF59E0B)
        )
    }

    LiquidGlassCard(
        goldBorder = summary.overallPercent >= 75,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_daily_noor_ring_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 4-Concentric Worship Progress Dial (static rings, clean press without ripples)
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .graphicsLayer {
                            val s = dialScaleAnim.value
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .clickable {
                            unifyPulseToken += 1
                        }
                        .testTag("daily_noor_ring_dial"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outerRadius = size.minDimension * 0.43f
                        val strokeWidth = 5.2.dp.toPx()
                        val ringGap = 7.6.dp.toPx()

                        rings.forEachIndexed { idx, (ratio, color) ->
                            val r = (outerRadius - idx * ringGap).coerceAtLeast(8.dp.toPx())
                            val topLeft = Offset(cx - r, cy - r)
                            val arcSize = Size(r * 2f, r * 2f)

                            drawArc(
                                color = color.copy(alpha = 0.24f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )

                            if (ratio > 0.005f) {
                                val effectiveSweep = 360f * ratio.coerceIn(0f, 1f)
                                drawArc(
                                    color = color,
                                    startAngle = -90f,
                                    sweepAngle = effectiveSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                val endAngleRad = (-90.0 + effectiveSweep) * PI / 180.0
                                val tipX = cx + (r * cos(endAngleRad)).toFloat()
                                val tipY = cy + (r * sin(endAngleRad)).toFloat()
                                drawCircle(
                                    color = Color.White,
                                    radius = 2.2.dp.toPx(),
                                    center = Offset(tipX, tipY)
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${summary.overallPercent}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = noorColors.goldAccent
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, "مؤشر النور والإنجاز اليومي ✨", "Daily Noor Progress ✨"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = noorColors.goldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = L10n.pick(
                            lang,
                            when {
                                summary.overallPercent >= 80 ->
                                    "ما شاء الله! نورٌ على نور — يوم مبارك حافل بالطاعة"
                                summary.overallPercent >= 40 ->
                                    "تقدّم جميل اليوم، واصل إكمال أورادك وصلواتك"
                                else ->
                                    "أكمل صلواتك والسنن والأذكار والتسبيح ليزداد نور يومك"
                            },
                            when {
                                summary.overallPercent >= 80 ->
                                    "MashaAllah! Radiant worship streak today"
                                summary.overallPercent >= 40 ->
                                    "Great momentum today — keep completing your pillars"
                                else ->
                                    "Complete your prayers, Sunnahs, Adhkar & Tasbeeh today"
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GoldPrimary.copy(alpha = 0.14f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.36f), RoundedCornerShape(50))
                            .clickable(onClick = onOpenAppGuide)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("daily_noor_ring_guide_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(14.dp))
                        Text(
                            text = L10n.pick(lang, "دليل التطبيق والشرح التفصيلي", "Detailed App Guide & Tour"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                    }
                }
            }

            // 4 Interactive Pillar Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NoorRingPillarChip(
                    label = L10n.pick(lang, "الصلوات", "Prayers"),
                    valueText = "${summary.prayedCount}/5",
                    color = GoldBright,
                    icon = Icons.Rounded.Mosque,
                    onClick = onOpenPrayers,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("noor_ring_pillar_prayers")
                )
                NoorRingPillarChip(
                    label = L10n.pick(lang, "السنن", "Sunnah"),
                    valueText = "${summary.sunnahDone}/${summary.sunnahTotal}",
                    color = EmeraldBright,
                    icon = Icons.Rounded.CheckCircle,
                    onClick = onOpenPrayers,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("noor_ring_pillar_sunnah")
                )
                NoorRingPillarChip(
                    label = L10n.pick(lang, "الأذكار", "Adhkar"),
                    valueText = "${summary.adhkarDone}/${summary.adhkarTotal}",
                    color = Color(0xFF38BDF8),
                    icon = Icons.Rounded.MenuBook,
                    onClick = onOpenAdhkar,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("noor_ring_pillar_adhkar")
                )
                NoorRingPillarChip(
                    label = L10n.pick(lang, "التسبيح", "Tasbeeh"),
                    valueText = "${summary.tasbihDone}/${summary.tasbihGoal}",
                    color = Color(0xFFF59E0B),
                    icon = Icons.Rounded.TouchApp,
                    onClick = onOpenTasbih,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("noor_ring_pillar_tasbih")
                )
            }
        }
    }
}

@Composable
private fun NoorRingPillarChip(
    label: String,
    valueText: String,
    color: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.11f))
            .border(1.dp, color.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
