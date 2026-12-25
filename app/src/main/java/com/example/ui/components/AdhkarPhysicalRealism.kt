package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Isolated museum-grade physical realism layer for Morning & Evening Adhkar parchment cards.
 * Adds natural time-of-day parchment lighting and tactile sculpted prayer beads / dew pearls
 * reflecting exact remaining repetitions. Kept in one file for instant rollback on request.
 */

/**
 * 1) Subtle directional ambient light over authentic ivory parchment:
 * - Morning cards catch crisp pale-gold dawn light from the upper corner.
 * - Evening cards glow with soothing warm amber dusk light settling below.
 */
internal fun Modifier.parchmentAmbientTimeLight(isMorning: Boolean): Modifier = this.background(
    brush = if (isMorning) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFFFFDF7),
                0.42f to Color(0xFFF6F2E4),
                1.0f to Color(0xFFEEE8D8)
            )
        )
    } else {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFF7EEDB),
                0.48f to Color(0xFFEEE0C5),
                1.0f to Color(0xFFE3D0B1)
            )
        )
    }
)

/**
 * 2) Tactile sculpted dew-pearl / prayer-bead repetition strip.
 * - For counts 2..10: renders individual sculpted translucent beads that softly dim & recess
 *   into carved pearl dimples as each repetition is completed.
 * - For counts > 10: renders a whisper-thin matte beaded thread progress indicator.
 */
@Composable
internal fun RealisticDhikrBeadRow(
    currentCount: Int,
    targetCount: Int,
    isMorning: Boolean,
    modifier: Modifier = Modifier
) {
    if (targetCount <= 1) return
    val safeCount = currentCount.coerceIn(0, targetCount)

    if (targetCount <= 10) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .testTag("dhikr_physical_bead_row"),
            horizontalArrangement = Arrangement.spacedBy(
                space = 8.dp,
                alignment = Alignment.CenterHorizontally
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0 until targetCount) {
                // Remaining beads stay radiant; completed beads softly extinguish from the front
                val isDone = index < safeCount
                SculptedDhikrBead(
                    isCompleted = isDone,
                    isMorning = isMorning
                )
            }
        }
    } else {
        val fraction by animateFloatAsState(
            targetValue = safeCount.toFloat() / targetCount.toFloat(),
            animationSpec = tween(durationMillis = 280),
            label = "dhikr_bead_thread_fraction"
        )
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(10.dp)
                .padding(horizontal = 24.dp)
                .testTag("dhikr_physical_bead_thread"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                val trackH = 3.dp.toPx()
                val cy = (size.height - trackH) * 0.5f
                val activeColor = if (isMorning) Color(0xFF1D6B53) else Color(0xFFB3742B)
                val grooveColor = if (isMorning) Color(0xFFD5CCB8) else Color(0xFFCBBBA0)
                drawRoundRect(
                    color = grooveColor,
                    topLeft = Offset(0f, cy),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(trackH, trackH)
                )
                if (fraction > 0.005f) {
                    val fillW = (size.width * fraction).coerceAtLeast(trackH)
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(0f, cy),
                        size = Size(fillW, trackH),
                        cornerRadius = CornerRadius(trackH, trackH)
                    )
                }
            }
        }
    }
}

@Composable
private fun SculptedDhikrBead(
    isCompleted: Boolean,
    isMorning: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (isCompleted) 0.86f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dhikr_bead_scale"
    )
    val baseColor by animateColorAsState(
        targetValue = when {
            isCompleted && isMorning -> Color(0xFFD8D0BE)
            isCompleted && !isMorning -> Color(0xFFCBBBA1)
            isMorning -> Color(0xFF1F7057)
            else -> Color(0xFFAD6F29)
        },
        animationSpec = tween(durationMillis = 280),
        label = "dhikr_bead_base"
    )
    val deepTone by animateColorAsState(
        targetValue = when {
            isCompleted && isMorning -> Color(0xFFC1B8A3)
            isCompleted && !isMorning -> Color(0xFFB5A386)
            isMorning -> Color(0xFF0E3F30)
            else -> Color(0xFF6B3E11)
        },
        animationSpec = tween(durationMillis = 280),
        label = "dhikr_bead_deep"
    )

    Canvas(
        modifier = Modifier
            .size(13.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        val r = size.minDimension * 0.44f
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f

        // Soft cast shadow onto the parchment beneath each uncompleted bead
        if (!isCompleted) {
            drawCircle(
                color = Color(0xFF281D10).copy(alpha = 0.22f),
                radius = r * 1.02f,
                center = Offset(cx + 0.8.dp.toPx(), cy + 1.2.dp.toPx())
            )
        } else {
            // Subtle recessed dimple edge for completed repetitions
            drawCircle(
                color = Color(0xFF5A4B37).copy(alpha = 0.16f),
                radius = r * 1.05f,
                center = Offset(cx, cy - 0.5.dp.toPx())
            )
        }

        // Tactile spherical bead body with smooth directional light shading
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isCompleted) {
                    listOf(deepTone, baseColor)
                } else {
                    listOf(
                        if (isMorning) Color(0xFF6EC4A4) else Color(0xFFEFC47C),
                        baseColor,
                        deepTone
                    )
                },
                center = Offset(cx - r * 0.30f, cy - r * 0.32f),
                radius = r * 1.35f
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // Delicate specular pinpoint highlight mimicking real polished stone/dew
        if (!isCompleted) {
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = r * 0.22f,
                center = Offset(cx - r * 0.32f, cy - r * 0.34f)
            )
        }
    }
}
