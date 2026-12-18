package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Golden radial light-ripple wave & floating sparkle particle burst overlay for Adhkar taps.
 * Increment [tapPulseToken] on every count tap and [completeBurstToken] when a dhikr finishes.
 */
@Composable
fun AdhkarLightRippleOverlay(
    tapPulseToken: Int,
    completeBurstToken: Int,
    modifier: Modifier = Modifier
) {
    val rippleProgress = remember { Animatable(1f) }
    val burstProgress = remember { Animatable(1f) }

    LaunchedEffect(tapPulseToken) {
        if (tapPulseToken > 0) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(completeBurstToken) {
        if (completeBurstToken > 0) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 920, easing = FastOutSlowInEasing)
            )
        }
    }

    val rP = rippleProgress.value
    val bP = burstProgress.value
    if (rP >= 0.999f && bP >= 0.999f) return

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("adhkar_light_ripple_overlay")
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val maxR = size.maxDimension * 0.62f

        // 1. Expanding golden radial light ripple on every tap
        if (rP < 0.999f) {
            val radius = (maxR * (0.14f + 0.86f * rP)).coerceAtLeast(8f)
            val alpha = ((1f - rP) * 0.52f).coerceIn(0f, 0.52f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        GoldBright.copy(alpha = alpha * 0.35f),
                        GoldBright.copy(alpha = alpha),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius
                ),
                radius = radius,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = GoldBright.copy(alpha = alpha * 0.95f),
                radius = radius * 0.88f,
                center = Offset(cx, cy),
                style = Stroke(width = (3.0.dp.toPx() * (1f - rP * 0.65f)).coerceAtLeast(0.8f))
            )
        }

        // 2. Luminous golden & emerald sparkle burst on completing a dhikr
        if (bP < 0.999f) {
            val particleCount = 16
            val fade = (1f - bP).coerceIn(0f, 1f)
            for (i in 0 until particleCount) {
                val angle = (i * (2.0 * PI) / particleCount) + (bP * 0.32)
                val distScale = 0.16f + 0.78f * bP
                val radiusX = size.width * 0.44f * distScale * (0.82f + (i % 3) * 0.10f)
                val radiusY = size.height * 0.42f * distScale * (0.82f + ((i + 1) % 3) * 0.10f)
                val px = cx + (radiusX * cos(angle)).toFloat()
                val py = cy + (radiusY * sin(angle)).toFloat() - (bP * 18.dp.toPx())
                val sparkR = ((if (i % 2 == 0) 5.2.dp else 3.5.dp).toPx() * (0.55f + 0.45f * fade))
                val sparkColor = if (i % 3 == 0) Color(0xFF4ADE80) else GoldBright
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFBE8).copy(alpha = fade * 0.95f),
                            sparkColor.copy(alpha = fade * 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(px, py),
                        radius = sparkR * 2.2f
                    ),
                    radius = sparkR * 2.2f,
                    center = Offset(px, py)
                )
            }
        }
    }
}

/**
 * Smooth frame-paced auto-scroll bar for Adhkar full list reading.
 * Automatically pauses when the user drags/touches the list manually.
 */
@Composable
fun AdhkarAutoScrollBar(
    isRunning: Boolean,
    speedMultiplier: Float,
    listState: LazyListState,
    onToggleRunning: () -> Unit,
    onPauseFromUserScroll: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current

    // Pause automatically if the user drags the list manually
    LaunchedEffect(listState.interactionSource, isRunning) {
        if (!isRunning) return@LaunchedEffect
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                onPauseFromUserScroll()
            }
        }
    }

    LaunchedEffect(isRunning, speedMultiplier) {
        if (!isRunning) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            val deltaNanos = withFrameNanos { frameNanos ->
                val prev = lastNanos
                lastNanos = frameNanos
                if (prev == 0L) 0L else (frameNanos - prev).coerceAtMost(64_000_000L)
            }
            if (deltaNanos > 0L) {
                val pxPerSec = 52f * speedMultiplier.coerceIn(0.4f, 2.5f)
                val stepPx = pxPerSec * (deltaNanos / 1_000_000_000f)
                val consumed = listState.scrollBy(stepPx)
                if (consumed == 0f && !listState.canScrollForward) {
                    onPauseFromUserScroll()
                    break
                }
            }
        }
    }

    val speeds = listOf(0.6f to "0.5×", 1.0f to "1×", 1.5f to "1.5×", 2.1f to "2×")
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xCC0D231C),
        border = BorderStroke(1.dp, if (isRunning) GoldBright.copy(alpha = 0.72f) else GoldPrimary.copy(alpha = 0.30f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("adhkar_auto_scroll_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onToggleRunning,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("adhkar_auto_scroll_toggle_btn")
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = L10n.pick(lang, "تمرير تلقائي", "Auto Scroll"),
                    tint = if (isRunning) GoldBright else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = L10n.pick(lang, if (isRunning) "تمرير..." else "تمرير تلقائي", if (isRunning) "Scrolling..." else "Auto Scroll"),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isRunning) GoldBright else Color.White,
                maxLines = 1
            )
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                speeds.forEach { (spd, label) ->
                    val active = kotlin.math.abs(speedMultiplier - spd) < 0.15f
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) EmeraldPrimary else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(0.8.dp, if (active) GoldBright else Color.Transparent),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSpeedChange(spd) }
                            .testTag("adhkar_scroll_speed_${label.replace('×', 'x')}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (active) Color.White else Color(0xFFD5DFDB)
                            )
                        }
                    }
                }
            }
        }
    }
}
