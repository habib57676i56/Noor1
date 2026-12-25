package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.weather.WeatherSkyCondition
import com.example.domain.model.PrayerName
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Isolated cinema-grade atmospheric visual effects used across the Living Sky Hero Card,
 * Tasbih counter, and reading overlays. Kept modular so any effect can be tuned or reverted cleanly.
 */

/**
 * 1) Shimmering calm water/marble reflection strip along the lower horizon.
 * Reflects the sun/moon vertical light pillar, gentle undulating scanlines,
 * and a faint warm reflection of the distant illuminated mosque at dusk/night.
 */
internal fun DrawScope.drawShimmeringWaterReflection(
    prayer: PrayerName,
    sunPos: Offset,
    mosqueX: Float,
    horizonGlow: Color,
    drift: Float
) {
    val isNightOrDawn = prayer == PrayerName.FAJR || prayer == PrayerName.ISHA
    val baseWaterTint = when (prayer) {
        PrayerName.FAJR -> Color(0xFF0A1633)
        PrayerName.ISHA -> Color(0xFF050C1D)
        PrayerName.MAGHRIB -> Color(0xFF280D1F)
        PrayerName.SUNRISE -> Color(0xFF331B32)
        PrayerName.ASR -> Color(0xFF423117)
        PrayerName.DHUHR -> Color(0xFF145470)
    }
    val pillarColor = when (prayer) {
        PrayerName.FAJR, PrayerName.ISHA -> Color(0xFFCDE2FF)
        PrayerName.MAGHRIB -> Color(0xFFFFB266)
        PrayerName.SUNRISE -> Color(0xFFFFD8A8)
        PrayerName.ASR -> Color(0xFFFFE69A)
        PrayerName.DHUHR -> Color(0xFFFFFBE8)
    }
    drawShimmeringWaterReflectionContinuous(
        baseWaterTint = baseWaterTint,
        pillarColor = pillarColor,
        shimmerFactor = if (isNightOrDawn) 0.78f else 1.0f,
        mosqueReflectAlpha = if (isNightOrDawn || prayer == PrayerName.MAGHRIB) 1.0f else 0f,
        sunPos = sunPos,
        mosqueX = mosqueX,
        horizonGlow = horizonGlow,
        drift = drift
    )
}

internal fun DrawScope.drawShimmeringWaterReflectionContinuous(
    baseWaterTint: Color,
    pillarColor: Color,
    shimmerFactor: Float,
    mosqueReflectAlpha: Float,
    sunPos: Offset,
    mosqueX: Float,
    horizonGlow: Color,
    drift: Float
) {
    val w = size.width
    val h = size.height
    val waterTop = h * 0.922f
    val waterH = h - waterTop
    if (waterH <= 1f) return

    // Smooth translucent sheen veil grounding the water surface
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                baseWaterTint.copy(alpha = 0.28f),
                baseWaterTint.copy(alpha = 0.42f)
            ),
            startY = waterTop,
            endY = h
        ),
        topLeft = Offset(0f, waterTop),
        size = Size(w, waterH)
    )

    // Reflected vertical celestial light column aligned directly beneath the Sun or Moon
    val rippleRows = 7
    for (r in 0 until rippleRows) {
        val frac = (r + 0.5f) / rippleRows.toFloat()
        val ry = waterTop + frac * waterH
        val spreadHalf = w * (0.045f + frac * 0.14f)
        val waveShift = sin((drift * 2.1f + r * 1.4f).toDouble()).toFloat() * (3.5.dp.toPx() * (0.4f + frac))
        val shimmerAlpha = (0.12f + 0.16f * ((sin((drift * 2.6f + r * 2.1f).toDouble()).toFloat() + 1f) * 0.5f)) *
            (1f - frac * 0.48f) * shimmerFactor.coerceIn(0f, 1.2f)

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, pillarColor.copy(alpha = shimmerAlpha), horizonGlow.copy(alpha = shimmerAlpha * 0.75f), Color.Transparent),
                startX = sunPos.x - spreadHalf + waveShift,
                endX = sunPos.x + spreadHalf + waveShift
            ),
            start = Offset(sunPos.x - spreadHalf + waveShift, ry),
            end = Offset(sunPos.x + spreadHalf + waveShift, ry),
            strokeWidth = (1.0f + frac * 0.9f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Soft inverted amber reflection shimmer directly beneath the lit mosque silhouette fading smoothly with twilight
    val mAlphaScale = mosqueReflectAlpha.coerceIn(0f, 1f)
    if (mAlphaScale > 0.01f) {
        val mWave = sin((drift * 1.8f).toDouble()).toFloat() * 1.6.dp.toPx()
        for (i in 0 until 3) {
            val ry = waterTop + (i + 1) * (waterH / 4.2f)
            val hw = (6.5f + i * 2.6f).dp.toPx()
            val alpha = (0.20f - i * 0.05f).coerceAtLeast(0.05f) * mAlphaScale
            drawLine(
                color = Color(0xFFFFD07A).copy(alpha = alpha),
                start = Offset(mosqueX - hw + mWave * (i + 1) * 0.4f, ry),
                end = Offset(mosqueX + hw + mWave * (i + 1) * 0.4f, ry),
                strokeWidth = 1.1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 2) Warm illuminated amber arched windows & subtle minaret lantern glow at dusk/night.
 */
internal fun DrawScope.drawIlluminatedMosqueLights(
    centerX: Float,
    baseY: Float,
    baseW: Float,
    baseH: Float,
    minaretOffsets: List<Pair<Float, Float>>,
    drift: Float,
    intensity: Float = 1f
) {
    val safeIntensity = intensity.coerceIn(0f, 1f)
    if (safeIntensity <= 0.01f) return
    val breath = (0.76f + 0.24f * ((sin((drift * 1.6f).toDouble()).toFloat() + 1f) * 0.5f)) * safeIntensity
    val warmGold = Color(0xFFFFD173)
    val warmCore = Color(0xFFFFF4CC)

    // Soft sanctuary ambient lantern halo behind the dome/hall
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                warmGold.copy(alpha = 0.26f * breath),
                warmGold.copy(alpha = 0.08f * breath),
                Color.Transparent
            ),
            center = Offset(centerX, baseY - baseH * 0.1f),
            radius = baseW * 1.35f
        ),
        radius = baseW * 1.35f,
        center = Offset(centerX, baseY - baseH * 0.1f)
    )

    // 3 tiny glowing arched sanctuary windows
    val winY = baseY - baseH * 0.05f
    val winW = 1.55.dp.toPx()
    val winH = 3.0.dp.toPx()
    listOf(-4.2.dp.toPx(), 0f, 4.2.dp.toPx()).forEach { xOff ->
        drawRoundRect(
            color = warmCore.copy(alpha = 0.85f * breath),
            topLeft = Offset(centerX + xOff - winW / 2f, winY),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(winW, winW)
        )
    }

    // Minaret lantern pinpoints
    minaretOffsets.forEach { (mxOff, mH) ->
        val mx = centerX + mxOff
        val ly = baseY - mH - 0.8.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(warmCore.copy(alpha = 0.72f * breath), warmGold.copy(alpha = 0.18f * breath), Color.Transparent),
                center = Offset(mx, ly),
                radius = 4.2.dp.toPx()
            ),
            radius = 4.2.dp.toPx(),
            center = Offset(mx, ly)
        )
        drawCircle(
            color = warmCore.copy(alpha = 0.92f * breath),
            radius = 0.95.dp.toPx(),
            center = Offset(mx, ly)
        )
    }
}

/**
 * 3) Translucent sliding glass raindrops & condensation beads triggered automatically
 * when live weather is DRIZZLE, RAIN, or STORM.
 */
internal fun DrawScope.drawGlassRaindropsCondensation(
    condition: WeatherSkyCondition,
    u: Float,
    animateMotion: Boolean
) {
    val w = size.width
    val h = size.height
    val beadCount = when (condition) {
        WeatherSkyCondition.STORM -> 16
        WeatherSkyCondition.RAIN -> 12
        else -> 7
    }
    val motionU = if (animateMotion) u else 0.18f

    for (i in 0 until beadCount) {
        val seedX = ((i * 59 + 13) % 92) / 100f + 0.04f
        val seedY = ((i * 43 + 7) % 88) / 100f
        val isSliding = i % 3 == 0
        val dropR = (if (isSliding) 2.5f else 1.6f + (i % 2) * 0.5f).dp.toPx()

        val cy = if (isSliding) {
            val slideSpeed = 0.45f + (i % 3) * 0.18f
            val p = (seedY + motionU * slideSpeed) % 1f
            p * h * 1.06f - h * 0.03f
        } else {
            h * (0.08f + seedY * 0.84f)
        }
        val cx = w * seedX + if (isSliding) sin((cy / 24f + i).toDouble()).toFloat() * 1.2.dp.toPx() else 0f

        // Delicate wet condensation trail behind sliding beads
        if (isSliding && cy > 8f) {
            val trailLen = (14f + (i % 3) * 7f).dp.toPx()
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xFFE6F3FF).copy(alpha = 0.24f)),
                    startY = (cy - trailLen).coerceAtLeast(0f),
                    endY = cy
                ),
                start = Offset(cx, (cy - trailLen).coerceAtLeast(0f)),
                end = Offset(cx, cy),
                strokeWidth = 1.15.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Tiny soft dark contact shadow underneath droplet for glass depth
        drawCircle(
            color = Color.Black.copy(alpha = 0.22f),
            radius = dropR * 1.05f,
            center = Offset(cx + 0.4.dp.toPx(), cy + 0.7.dp.toPx())
        )
        // Translucent bead body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFFFF).copy(alpha = 0.26f),
                    Color(0xFFCDE5FF).copy(alpha = 0.14f),
                    Color(0xFF1A2A3B).copy(alpha = 0.18f)
                ),
                center = Offset(cx - dropR * 0.28f, cy - dropR * 0.28f),
                radius = dropR * 1.15f
            ),
            radius = dropR,
            center = Offset(cx, cy)
        )
        // Crisp specular highlight rim catching ambient sky light
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = dropR * 0.34f,
            center = Offset(cx - dropR * 0.30f, cy - dropR * 0.30f)
        )
    }
}

/**
 * 4) Prismatic 22-degree astronomical Lunar Halo ring — delicate warm inner rim and pearlescent
 * ice-blue outer rim visible around gibbous and full moons (boosted gently on White Days 13–15).
 */
internal fun DrawScope.drawPrismaticLunarHalo22(
    center: Offset,
    radius: Float,
    illumination: Float,
    breathPulse: Float,
    visibility: Float,
    isWhiteDay: Boolean
) {
    val safeIllum = illumination.coerceIn(0f, 1f)
    if (safeIllum <= 0.50f || visibility <= 0.02f) return

    val intensity = (((safeIllum - 0.50f) / 0.50f) * visibility * (if (isWhiteDay) 1.35f else 0.9f)).coerceIn(0f, 1f)
    val haloR = radius * (2.15f + safeIllum * 0.28f) * breathPulse

    // Subtle inner warm reddish-gold ring edge (real ice-crystal 22° dispersion)
    drawCircle(
        color = Color(0xFFFFE5B8).copy(alpha = 0.095f * intensity),
        radius = haloR - 1.4.dp.toPx(),
        center = center,
        style = Stroke(width = 1.6.dp.toPx())
    )
    // Main pearlescent ring
    drawCircle(
        color = Color(0xFFEAF3FF).copy(alpha = 0.135f * intensity),
        radius = haloR,
        center = center,
        style = Stroke(width = 1.8.dp.toPx())
    )
    // Outer soft icy blue feather
    drawCircle(
        color = Color(0xFF9ACBFF).copy(alpha = 0.085f * intensity),
        radius = haloR + 2.2.dp.toPx(),
        center = center,
        style = Stroke(width = 2.6.dp.toPx())
    )
}

/**
 * 5) Silky expanding dual water-light ripples + rising golden light motes for Tasbih taps.
 * Bursts softly into a double sanctuary halo on milestone counts (multiples of 33 or 100).
 */
internal fun DrawScope.drawTasbihRippleAndMotes(
    center: Offset,
    baseRadius: Float,
    shock: Float,
    accentColor: Color,
    goldColor: Color,
    isMilestone: Boolean
) {
    if (shock <= 0.01f) return
    val fade = (1f - shock).coerceIn(0f, 1f)
    val waveR1 = baseRadius * (0.72f + shock * 0.54f)
    val waveR2 = baseRadius * (0.58f + shock * (if (isMilestone) 0.78f else 0.36f))

    // Primary silky water-light ripple
    drawCircle(
        color = goldColor.copy(alpha = fade * (if (isMilestone) 0.78f else 0.56f)),
        radius = waveR1,
        center = center,
        style = Stroke(width = ((if (isMilestone) 3.8f else 2.8f) * fade + 0.7f).dp.toPx())
    )
    // Secondary trailing inner/outer ripple
    drawCircle(
        color = accentColor.copy(alpha = fade * (if (isMilestone) 0.62f else 0.34f)),
        radius = waveR2,
        center = center,
        style = Stroke(width = (2.0f * fade + 0.5f).dp.toPx())
    )

    // 6 delicate rising golden light motes drifting upward gracefully
    val moteCount = if (isMilestone) 10 else 6
    for (i in 0 until moteCount) {
        val baseAngle = (i * (360.0 / moteCount)) * (PI / 180.0)
        val spreadR = baseRadius * (0.38f + shock * 0.44f)
        val mx = center.x + (spreadR * cos(baseAngle)).toFloat()
        val liftY = shock * (if (isMilestone) 42f else 28f).dp.toPx() * (0.75f + (i % 3) * 0.16f)
        val my = center.y + (spreadR * sin(baseAngle)).toFloat() * 0.55f - liftY
        val mr = ((if (isMilestone) 3.2f else 2.2f) * fade + 0.8f).dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(goldColor.copy(alpha = fade * 0.88f), Color.Transparent),
                center = Offset(mx, my),
                radius = mr * 2.1f
            ),
            radius = mr * 2.1f,
            center = Offset(mx, my)
        )
        drawCircle(
            color = Color.White.copy(alpha = fade * 0.82f),
            radius = mr * 0.58f,
            center = Offset(mx, my)
        )
    }
}
