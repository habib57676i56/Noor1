package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AdhkarCelebrationParticle(
    val angleRad: Float,
    val speedScale: Float,
    val sizeDp: Float,
    val isGold: Boolean,
    val isStar: Boolean,
    val spinDeg: Float
)

/**
 * Celebratory visual + haptic completion effect shown when a user finishes all Adhkar
 * in a session (Morning, Evening, or any category in the Adhkar library).
 */
@Composable
fun AdhkarCompletionCelebrationOverlay(
    visible: Boolean,
    collectionTitleAr: String,
    collectionTitleEn: String,
    completedCount: Int,
    totalCount: Int,
    onDismiss: () -> Unit,
    onRestart: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val burstProgress = remember { Animatable(0f) }

    val particles = remember {
        List(30) { i ->
            val angle = ((i * 360f / 30f) + ((i * 13) % 11) - 5f) * (PI / 180.0)
            AdhkarCelebrationParticle(
                angleRad = angle.toFloat(),
                speedScale = 0.55f + (i % 5) * 0.14f,
                sizeDp = 5f + (i % 4) * 2.5f,
                isGold = i % 3 != 0,
                isStar = i % 2 == 0,
                spinDeg = ((i * 47) % 180).toFloat()
            )
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1550, easing = LinearEasing)
            )
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(220)) + scaleIn(
            initialScale = 0.88f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        exit = fadeOut(animationSpec = tween(180)) + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xA603120D))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(24.dp)
                .testTag("adhkar_completion_celebration"),
            contentAlignment = Alignment.Center
        ) {
            // Luminous Radiating Halo & Golden/Emerald Confetti Stars
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = burstProgress.value.coerceIn(0f, 1f)
                val center = Offset(size.width * 0.5f, size.height * 0.45f)
                val maxRadius = minOf(size.width, size.height) * 0.46f

                // Expanding radiant halo rings
                val ringProgress1 = (p / 0.65f).coerceIn(0f, 1f)
                if (ringProgress1 < 1f) {
                    val alpha1 = (1f - ringProgress1) * 0.55f
                    drawCircle(
                        color = GoldBright.copy(alpha = alpha1),
                        radius = maxRadius * (0.18f + 0.72f * ringProgress1),
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
                val ringProgress2 = ((p - 0.14f) / 0.70f).coerceIn(0f, 1f)
                if (ringProgress2 > 0f && ringProgress2 < 1f) {
                    val alpha2 = (1f - ringProgress2) * 0.45f
                    drawCircle(
                        color = Color(0xFF4ADE80).copy(alpha = alpha2),
                        radius = maxRadius * (0.16f + 0.80f * ringProgress2),
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                // Radiating golden & emerald stars/petals
                val particleFade = when {
                    p < 0.15f -> p / 0.15f
                    p > 0.75f -> ((1f - p) / 0.25f).coerceIn(0f, 1f)
                    else -> 1f
                }
                val easedDist = 1f - (1f - p) * (1f - p)
                particles.forEach { pt ->
                    val dist = maxRadius * pt.speedScale * (0.15f + 0.95f * easedDist)
                    val driftDown = p * p * 36.dp.toPx()
                    val px = center.x + cos(pt.angleRad) * dist
                    val py = center.y + sin(pt.angleRad) * dist + driftDown
                    val color = (if (pt.isGold) GoldBright else Color(0xFF4ADE80))
                        .copy(alpha = (particleFade * 0.92f).coerceIn(0f, 1f))
                    val rPx = pt.sizeDp.dp.toPx()

                    if (pt.isStar) {
                        val diamond = Path().apply {
                            moveTo(px, py - rPx)
                            lineTo(px + rPx * 0.42f, py - rPx * 0.42f)
                            lineTo(px + rPx, py)
                            lineTo(px + rPx * 0.42f, py + rPx * 0.42f)
                            lineTo(px, py + rPx)
                            lineTo(px - rPx * 0.42f, py + rPx * 0.42f)
                            lineTo(px - rPx, py)
                            lineTo(px - rPx * 0.42f, py - rPx * 0.42f)
                            close()
                        }
                        rotate(degrees = pt.spinDeg + p * 140f, pivot = Offset(px, py)) {
                            drawPath(path = diamond, color = color)
                        }
                    } else {
                        drawCircle(color = color, radius = rPx * 0.55f, center = Offset(px, py))
                    }
                }
            }

            // Centered Celebratory Card
            val cardShape = RoundedCornerShape(28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0E3328), Color(0xFF071D17), Color(0xFF04140F))
                        )
                    )
                    .border(
                        width = 1.6.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(GoldBright, Color(0xFF4ADE80), GoldPrimary)
                        ),
                        shape = cardShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Glowing Emblem
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(GoldBright.copy(alpha = 0.34f), EmeraldPrimary.copy(alpha = 0.25f))
                            )
                        )
                        .border(2.dp, GoldBright.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(40.dp)
                    )
                }

                // Count Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF16A34A).copy(alpha = 0.24f))
                        .border(1.dp, Color(0xFF4ADE80).copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "تم إتمام $completedCount / $totalCount بالكامل",
                            "$completedCount / $totalCount Completed"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFBBF7D0)
                    )
                }

                Text(
                    text = L10n.pick(lang, "تقبّل الله طاعتك وذكرك!", "MashaAllah! TaqabbalAllah!"),
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = L10n.pick(
                        lang,
                        "أتممت $collectionTitleAr بنجاح. جعلها الله في ميزان حسناتك وحصناً لك اليوم.",
                        "You have completed $collectionTitleEn. May Allah accept your remembrance and reward you."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldBright.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onRestart != null) {
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("adhkar_completion_restart_btn"),
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = L10n.pick(lang, "إعادة", "Repeat"),
                                color = GoldBright,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("adhkar_completion_dismiss_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = EmeraldDeep
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L10n.pick(lang, "الحمد لله · تم", "Alhamdulillah · Done"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Persistent warm emerald/gold completion banner shown once all Adhkar in the collection are completed.
 */
@Composable
fun AdhkarCompletedStatusBanner(
    collectionTitleAr: String,
    collectionTitleEn: String,
    totalCount: Int,
    onReplayEffect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF0E4432), Color(0xFF14532D), Color(0xFF6B5215))
                )
            )
            .border(1.2.dp, Color(0xFF4ADE80).copy(alpha = 0.72f), shape)
            .clickable(onClick = onReplayEffect)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("adhkar_completed_inline_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = null,
            tint = Color(0xFF86EFAC),
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = L10n.pick(
                    lang,
                    "ما شاء الله! أتممت $collectionTitleAr ($totalCount/$totalCount) ✓",
                    "MashaAllah! Completed $collectionTitleEn ($totalCount/$totalCount) ✓"
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = L10n.pick(lang, "تقبّل الله طاعتك — اضغط لعرض التهنئة", "May Allah accept your dhikr — tap to celebrate"),
                style = MaterialTheme.typography.labelSmall,
                color = GoldBright.copy(alpha = 0.9f)
            )
        }
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = GoldBright,
            modifier = Modifier.size(18.dp)
        )
    }
}
