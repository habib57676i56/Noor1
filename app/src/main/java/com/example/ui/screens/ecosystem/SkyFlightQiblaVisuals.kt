package com.example.ui.screens.ecosystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.domain.astronomy.StarQiblaGuideMatch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val SkyDeep = Color(0xFF07131A)
private val SkyHorizon = Color(0xFF0D2630)
private val GoldBeam = Color(0xFFE9C46A)
private val EmeraldGlow = Color(0xFF2EC4B6)
private val StarLight = Color(0xFFF6F1D5)
private val SunAmber = Color(0xFFFFB703)

@Composable
fun AirplaneCabinQiblaCanvas(
    relativeAngleToNoseDeg: Double,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val pulse by rememberInfiniteTransition(label = "qibla_beam_pulse").animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = min(w, h) * 0.44f

        // Night-sky radial cockpit backdrop
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SkyHorizon, SkyDeep, Color(0xFF040B0F)),
                center = Offset(cx, cy),
                radius = outerR * 1.18f
            ),
            radius = outerR * 1.08f,
            center = Offset(cx, cy)
        )

        // Concentric radar rings
        drawCircle(
            color = EmeraldGlow.copy(alpha = 0.16f),
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 2f)
        )
        drawCircle(
            color = GoldBeam.copy(alpha = 0.22f),
            radius = outerR * 0.72f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
        )

        // Degree ticks every 15 degrees (forward = 0 deg = straight up)
        for (deg in 0 until 360 step 15) {
            val rad = Math.toRadians((deg - 90).toDouble())
            val isMajor = deg % 90 == 0
            val innerTick = outerR * (if (isMajor) 0.87f else 0.93f)
            val p1 = Offset(cx + cos(rad).toFloat() * innerTick, cy + sin(rad).toFloat() * innerTick)
            val p2 = Offset(cx + cos(rad).toFloat() * outerR, cy + sin(rad).toFloat() * outerR)
            drawLine(
                color = if (isMajor) GoldBeam.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f),
                start = p1,
                end = p2,
                strokeWidth = if (isMajor) 3.2f else 1.5f
            )
        }

        // Highlight side sector (left or right window glow)
        val qRad = Math.toRadians(relativeAngleToNoseDeg - 90.0)
        val targetX = cx + cos(qRad).toFloat() * (outerR * 0.94f)
        val targetY = cy + sin(qRad).toFloat() * (outerR * 0.94f)

        // Wide translucent beam wedge
        val wedgePath = Path().apply {
            val halfSpan = 0.11
            moveTo(cx, cy)
            lineTo(cx + cos(qRad - halfSpan).toFloat() * outerR, cy + sin(qRad - halfSpan).toFloat() * outerR)
            lineTo(cx + cos(qRad + halfSpan).toFloat() * outerR, cy + sin(qRad + halfSpan).toFloat() * outerR)
            close()
        }
        drawPath(
            path = wedgePath,
            brush = Brush.radialGradient(
                colors = listOf(GoldBeam.copy(alpha = 0.34f * pulse), GoldBeam.copy(alpha = 0.04f)),
                center = Offset(cx, cy),
                radius = outerR
            )
        )

        // Crisp Qibla laser ray
        drawLine(
            color = GoldBeam.copy(alpha = 0.95f),
            start = Offset(cx, cy),
            end = Offset(targetX, targetY),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )

        // Airplane silhouette pointing straight UP (along flight heading)
        val planeColor = Color(0xFFE7F0F2)
        val planeScale = outerR * 0.56f
        val wingPath = Path().apply {
            // Swept main wings
            moveTo(cx, cy - planeScale * 0.16f)
            lineTo(cx + planeScale * 0.72f, cy + planeScale * 0.22f)
            lineTo(cx + planeScale * 0.65f, cy + planeScale * 0.34f)
            lineTo(cx, cy + planeScale * 0.10f)
            lineTo(cx - planeScale * 0.65f, cy + planeScale * 0.34f)
            lineTo(cx - planeScale * 0.72f, cy + planeScale * 0.22f)
            close()
        }
        val tailPath = Path().apply {
            moveTo(cx, cy + planeScale * 0.48f)
            lineTo(cx + planeScale * 0.30f, cy + planeScale * 0.68f)
            lineTo(cx + planeScale * 0.25f, cy + planeScale * 0.75f)
            lineTo(cx, cy + planeScale * 0.64f)
            lineTo(cx - planeScale * 0.25f, cy + planeScale * 0.75f)
            lineTo(cx - planeScale * 0.30f, cy + planeScale * 0.68f)
            close()
        }
        drawPath(wingPath, color = planeColor.copy(alpha = 0.85f))
        drawPath(tailPath, color = planeColor.copy(alpha = 0.85f))
        // Fuselage
        drawRoundRect(
            color = planeColor,
            topLeft = Offset(cx - planeScale * 0.11f, cy - planeScale * 0.66f),
            size = Size(planeScale * 0.22f, planeScale * 1.38f),
            cornerRadius = CornerRadius(planeScale * 0.12f, planeScale * 0.16f)
        )
        // Subtle seat side tint (right vs left highlight)
        val sideX = if (relativeAngleToNoseDeg >= 0) cx + planeScale * 0.10f else cx - planeScale * 0.14f
        drawRoundRect(
            color = GoldBeam.copy(alpha = 0.85f * pulse),
            topLeft = Offset(sideX, cy - planeScale * 0.35f),
            size = Size(planeScale * 0.04f, planeScale * 0.68f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Kaaba beacon icon on outer rim
        drawCircle(
            color = GoldBeam.copy(alpha = 0.30f * pulse),
            radius = 28f * pulse,
            center = Offset(targetX, targetY)
        )
        val kaabaSize = 24f
        drawRoundRect(
            color = Color(0xFF141414),
            topLeft = Offset(targetX - kaabaSize / 2f, targetY - kaabaSize / 2f),
            size = Size(kaabaSize, kaabaSize),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = GoldBeam,
            topLeft = Offset(targetX - kaabaSize / 2f, targetY - kaabaSize / 2f),
            size = Size(kaabaSize, kaabaSize),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = 2.6f)
        )
        drawLine(
            color = GoldBeam,
            start = Offset(targetX - kaabaSize / 2f + 2f, targetY - 4f),
            end = Offset(targetX + kaabaSize / 2f - 2f, targetY - 4f),
            strokeWidth = 3f
        )

        // Cardinal cabin labels
        val labelStyle = TextStyle(color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        val fwd = textMeasurer.measure("▲", labelStyle.copy(color = EmeraldGlow, fontSize = 13.sp))
        drawText(fwd, topLeft = Offset(cx - fwd.size.width / 2f, cy - outerR - fwd.size.height - 4f))
        val rightLbl = textMeasurer.measure("R", labelStyle)
        drawText(rightLbl, topLeft = Offset(cx + outerR + 6f, cy - rightLbl.size.height / 2f))
        val leftLbl = textMeasurer.measure("L", labelStyle)
        drawText(leftLbl, topLeft = Offset(cx - outerR - leftLbl.size.width - 6f, cy - leftLbl.size.height / 2f))
    }
}

@Composable
fun StarQiblaDomeCanvas(
    qiblaBearingDeg: Double,
    guides: List<StarQiblaGuideMatch>,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val pulse by rememberInfiniteTransition(label = "star_dome_pulse").animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = min(w, h) * 0.43f

        // Deep polar dome backdrop
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0E2235), Color(0xFF07131E), Color(0xFF03080D)),
                center = Offset(cx, cy),
                radius = outerR * 1.15f
            ),
            radius = outerR * 1.06f,
            center = Offset(cx, cy)
        )

        // Horizon (0°), 30°, and 60° altitude circles
        listOf(1.0f, 0.66f, 0.33f).forEachIndexed { idx, frac ->
            drawCircle(
                color = if (idx == 0) EmeraldGlow.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f),
                radius = outerR * frac,
                center = Offset(cx, cy),
                style = Stroke(width = if (idx == 0) 2.2f else 1.2f)
            )
        }

        // Crosshair N-S / E-W
        drawLine(Color.White.copy(alpha = 0.12f), Offset(cx, cy - outerR), Offset(cx, cy + outerR), strokeWidth = 1f)
        drawLine(Color.White.copy(alpha = 0.12f), Offset(cx - outerR, cy), Offset(cx + outerR, cy), strokeWidth = 1f)

        // Golden Qibla Azimuth Ray from zenith to horizon
        val qRad = Math.toRadians(qiblaBearingDeg - 90.0)
        val qEnd = Offset(cx + cos(qRad).toFloat() * outerR, cy + sin(qRad).toFloat() * outerR)
        drawLine(
            color = GoldBeam.copy(alpha = 0.9f),
            start = Offset(cx, cy),
            end = qEnd,
            strokeWidth = 3.8f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
        )
        drawCircle(color = GoldBeam.copy(alpha = 0.35f * pulse), radius = 18f * pulse, center = qEnd)
        drawCircle(color = GoldBeam, radius = 7f, center = qEnd)

        // Plot all live visible stars / Sun in polar zenith projection
        val bestGuide = guides.firstOrNull()
        guides.forEach { g ->
            val radiusFrac = ((90.0 - g.altitudeDeg.coerceIn(0.0, 90.0)) / 90.0).toFloat()
            val r = outerR * radiusFrac.coerceIn(0.06f, 0.96f)
            val rad = Math.toRadians(g.azimuthDeg - 90.0)
            val pos = Offset(cx + cos(rad).toFloat() * r, cy + sin(rad).toFloat() * r)
            val isBest = g === bestGuide

            if (isBest) {
                // Draw subtle golden arc linking best star/sun to Qibla ray at same radius
                val qMatchPt = Offset(cx + cos(qRad).toFloat() * r, cy + sin(qRad).toFloat() * r)
                drawLine(
                    color = EmeraldGlow.copy(alpha = 0.72f * pulse),
                    start = pos,
                    end = qMatchPt,
                    strokeWidth = 2.6f
                )
                drawCircle(
                    color = (if (g.isSun) SunAmber else EmeraldGlow).copy(alpha = 0.32f * pulse),
                    radius = 22f * pulse,
                    center = pos
                )
            }

            drawCircle(
                color = if (g.isSun) SunAmber else if (isBest) EmeraldGlow else StarLight,
                radius = if (g.isSun) 10f else if (isBest) 8f else 4.5f,
                center = pos
            )
            if (isBest) {
                val shortLabel = g.labelAr.substringBefore(" ")
                val measured = textMeasurer.measure(
                    shortLabel,
                    TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
                drawText(
                    measured,
                    topLeft = Offset(
                        (pos.x - measured.size.width / 2f).coerceIn(8f, w - measured.size.width - 8f),
                        (pos.y - measured.size.height - 10f).coerceAtLeast(8f)
                    )
                )
            }
        }

        // Cardinal letters
        val cStyle = TextStyle(color = GoldBeam.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        listOf(
            "N" to Offset(cx, cy - outerR - 18f),
            "S" to Offset(cx, cy + outerR + 18f),
            "E" to Offset(cx + outerR + 18f, cy),
            "W" to Offset(cx - outerR - 18f, cy)
        ).forEach { (letter, anchor) ->
            val m = textMeasurer.measure(letter, cStyle)
            drawText(m, topLeft = Offset(anchor.x - m.size.width / 2f, anchor.y - m.size.height / 2f))
        }

        // Rotate marker subtly for visual balance
        rotate(degrees = 0f, pivot = Offset(cx, cy)) {
            drawCircle(color = Color.White.copy(alpha = 0.4f), radius = 3f, center = Offset(cx, cy))
        }
    }
}
