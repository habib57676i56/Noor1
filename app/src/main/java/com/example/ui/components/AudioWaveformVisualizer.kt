package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animated harmonic Islamic gold/emerald equalizer waveform displayed inside the Featured Audio Player.
 * Smoothly pulses when playback is active and rests at a calm balanced profile when paused.
 */
@Composable
fun AudioWaveformVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 24
) {
    val transition = rememberInfiniteTransition(label = "audio_waveform_phase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform_sine_phase"
    )

    val activeColorTop = GoldBright
    val activeColorBottom = Color(0xFF39D98A)
    val idleBarColor = GoldPrimary.copy(alpha = 0.36f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .testTag("audio_live_waveform")
    ) {
        val count = barCount.coerceAtLeast(8)
        val totalW = size.width
        val totalH = size.height
        val slotW = totalW / count
        val barW = (slotW * 0.56f).coerceIn(3.dp.toPx(), 7.dp.toPx())
        val corner = CornerRadius(barW / 2f, barW / 2f)

        for (i in 0 until count) {
            val centerRatio = 1f - kotlin.math.abs((i - (count - 1) / 2f) / (count / 2f))
            val ampFraction = if (isPlaying) {
                val w1 = sin(phase + i * 0.55f)
                val w2 = sin(phase * 1.4f - i * 0.35f) * 0.5f
                val normalized = ((w1 + w2) / 1.5f + 1f) * 0.5f
                (0.24f + normalized * 0.66f * (0.45f + 0.55f * centerRatio)).coerceIn(0.20f, 0.96f)
            } else {
                (0.18f + centerRatio * 0.24f).coerceIn(0.16f, 0.44f)
            }

            val barH = (totalH * ampFraction).coerceAtLeast(4.dp.toPx())
            val x = i * slotW + (slotW - barW) * 0.5f
            val y = (totalH - barH) * 0.5f

            if (isPlaying) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(activeColorTop, activeColorBottom),
                        startY = y,
                        endY = y + barH
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = corner
                )
            } else {
                drawRoundRect(
                    color = idleBarColor,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = corner
                )
            }
        }
    }
}
