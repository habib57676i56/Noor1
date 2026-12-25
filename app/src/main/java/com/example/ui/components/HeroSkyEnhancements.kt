package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.weather.WeatherSkyCondition
import com.example.domain.astronomy.CelestialAzimuthEngine
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

enum class IslamicSkyOccasion {
    NONE,
    FRIDAY,
    WHITE_DAYS,
    RAMADAN,
    LAST_TEN_NIGHTS,
    EID_FITR,
    EID_ADHA
}

internal fun detectIslamicSkyOccasion(
    hijriMonth: Int,
    hijriDay: Int,
    dayOfWeek: Int
): IslamicSkyOccasion = when {
    hijriMonth == 9 && hijriDay >= 21 -> IslamicSkyOccasion.LAST_TEN_NIGHTS
    hijriMonth == 9 -> IslamicSkyOccasion.RAMADAN
    hijriMonth == 10 && hijriDay in 1..3 -> IslamicSkyOccasion.EID_FITR
    hijriMonth == 12 && hijriDay in 10..13 -> IslamicSkyOccasion.EID_ADHA
    dayOfWeek == Calendar.FRIDAY -> IslamicSkyOccasion.FRIDAY
    hijriDay in 13..15 -> IslamicSkyOccasion.WHITE_DAYS
    else -> IslamicSkyOccasion.NONE
}

/**
 * Real-weather glass atmospheric effects drawn seamlessly over the Hero sky shader:
 * - Rain/Drizzle/Storm: diagonal rain streaks, water-mirror splash ripples, subtle glass droplets
 * - Storm: infrequent soft distant cloud-sheet lightning pulse
 * - Fog: gently rolling low-altitude valley mist ribbons
 * - Wind (>= 20 km/h): warm sunlit drifting breeze motes
 * - Snow: soft parallax snowflakes drifting gently downward
 */
internal fun DrawScope.drawWeatherGlassEffects(
    condition: WeatherSkyCondition,
    windSpeedKmh: Double?,
    timeSec: Float,
    horizonYFraction: Float = 0.86f
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return
    val wind = (windSpeedKmh ?: 6.0).toFloat().coerceIn(0f, 60f)
    val horizonY = h * horizonYFraction

    when (condition) {
        WeatherSkyCondition.DRIZZLE,
        WeatherSkyCondition.RAIN,
        WeatherSkyCondition.STORM -> {
            val isStorm = condition == WeatherSkyCondition.STORM
            val isDrizzle = condition == WeatherSkyCondition.DRIZZLE
            val dropCount = when {
                isStorm -> 48
                isDrizzle -> 22
                else -> 36
            }
            val speed = when {
                isStorm -> 2.15f
                isDrizzle -> 1.1f
                else -> 1.65f
            }
            val slant = (0.14f + wind * 0.004f).coerceIn(0.12f, 0.36f)
            val streakLen = if (isDrizzle) 14.dp.toPx() else if (isStorm) 24.dp.toPx() else 19.dp.toPx()
            val baseAlpha = if (isDrizzle) 0.16f else if (isStorm) 0.28f else 0.22f

            for (i in 0 until dropCount) {
                val seedX = ((i * 73.13f + 19.7f) % 100f) / 100f
                val seedY = ((i * 41.91f + 11.3f) % 100f) / 100f
                val layer = 0.65f + ((i * 17) % 5) * 0.12f
                val p = (seedY + timeSec * speed * layer * 0.65f) % 1.12f - 0.06f
                val x = ((seedX + p * slant) % 1.1f) * w - w * 0.05f
                val y = p * h
                drawLine(
                    color = Color(0xFFDDEEFF).copy(alpha = baseAlpha * layer),
                    start = Offset(x, y),
                    end = Offset(x - streakLen * slant, y - streakLen),
                    strokeWidth = (0.75f + (i % 2) * 0.35f).dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Soft expanding puddle ripples directly on the water mirror line
            val rippleCount = if (isStorm) 7 else 5
            for (r in 0 until rippleCount) {
                val cycle = (timeSec * (0.95f + (r % 3) * 0.2f) + r * 0.37f) % 1.0f
                val rx = w * (0.10f + ((r * 29.7f + 7.1f) % 80f) / 100f)
                val ry = horizonY + (h - horizonY) * (0.28f + ((r * 13) % 5) * 0.14f)
                val radiusX = (3f + cycle * 16f).dp.toPx()
                val radiusY = radiusX * 0.28f
                val rAlpha = (1f - cycle) * 0.30f
                drawOval(
                    color = Color(0xFFEAF4FF).copy(alpha = rAlpha),
                    topLeft = Offset(rx - radiusX, ry - radiusY),
                    size = Size(radiusX * 2f, radiusY * 2f),
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }

            // Subtle glistening glass rain droplets stuck near the top edge
            for (d in 0 until 10) {
                val dx = w * (0.06f + ((d * 61.3f + 5.7f) % 88f) / 100f)
                val slide = (timeSec * 0.025f * (0.5f + (d % 3) * 0.35f) + d * 0.21f) % 1f
                val dy = h * (0.06f + slide * 0.62f)
                val rad = (1.3f + (d % 3) * 0.65f).dp.toPx()
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f * (1f - slide * 0.4f)),
                    radius = rad,
                    center = Offset(dx, dy)
                )
            }

            // Rare soft distant lightning sheet flash during thunderstorms
            if (isStorm) {
                val flashPeriod = timeSec % 7.5f
                val flashAlpha = when {
                    flashPeriod in 0.12f..0.24f -> 0.22f * (1f - abs(flashPeriod - 0.18f) / 0.06f)
                    flashPeriod in 0.31f..0.38f -> 0.14f * (1f - abs(flashPeriod - 0.345f) / 0.035f)
                    else -> 0f
                }
                if (flashAlpha > 0.005f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color(0xFFE8F1FF).copy(alpha = flashAlpha),
                            0.55f to Color(0xFFCFE0FF).copy(alpha = flashAlpha * 0.45f),
                            1.0f to Color.Transparent
                        )
                    )
                }
            }
        }

        WeatherSkyCondition.FOG -> {
            // Drifting translucent mist ribbons enveloping the mountains and horizon
            for (band in 0 until 4) {
                val drift = sin((timeSec * (0.14f + band * 0.04f) + band * 1.9f).toDouble()).toFloat() * w * 0.09f
                val bandY = h * (0.52f + band * 0.11f)
                val bandH = h * (0.18f + (band % 2) * 0.05f)
                drawOval(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.5f to Color(0xFFE6EEF2).copy(alpha = 0.11f + band * 0.025f),
                        1.0f to Color.Transparent
                    ),
                    topLeft = Offset(-w * 0.18f + drift, bandY - bandH * 0.5f),
                    size = Size(w * 1.36f, bandH)
                )
            }
        }

        WeatherSkyCondition.SNOW -> {
            val flakes = 34
            for (i in 0 until flakes) {
                val seedX = ((i * 53.7f + 13.1f) % 100f) / 100f
                val seedY = ((i * 37.3f + 29.9f) % 100f) / 100f
                val speed = 0.08f + ((i * 11) % 5) * 0.022f
                val y = ((seedY + timeSec * speed) % 1.06f - 0.03f) * h
                val sway = sin((timeSec * 0.9f + i * 1.4f).toDouble()).toFloat() * 9.dp.toPx()
                val x = seedX * w + sway
                val radius = (1.1f + (i % 3) * 0.85f).dp.toPx()
                drawCircle(
                    color = Color(0xFFF4F8FF).copy(alpha = 0.42f + (i % 3) * 0.14f),
                    radius = radius,
                    center = Offset(x, y)
                )
            }
        }

        else -> Unit
    }

    // Drifting golden sand/breeze motes when live wind is brisk (>= 18 km/h)
    if (wind >= 18f && condition != WeatherSkyCondition.SNOW) {
        val dustAlpha = ((wind - 16f) / 40f).coerceIn(0.08f, 0.28f)
        val count = 18
        for (i in 0 until count) {
            val seedX = ((i * 67.3f + 9.2f) % 100f) / 100f
            val seedY = ((i * 29.4f + 41.0f) % 100f) / 100f
            val speed = 0.09f + (wind / 180f) + (i % 4) * 0.02f
            val x = ((seedX + timeSec * speed) % 1.1f - 0.05f) * w
            val y = (0.15f + seedY * 0.72f) * h + sin((timeSec * 1.3f + i).toDouble()).toFloat() * 4.dp.toPx()
            drawLine(
                color = Color(0xFFF8DFA8).copy(alpha = dustAlpha * 0.85f),
                start = Offset(x, y),
                end = Offset(x - 10.dp.toPx(), y - 1.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Subtle, refined Islamic occasion ambiance synced automatically to the live Hijri date:
 * - Ramadan & Eid: gently swaying warm glowing brass lanterns hanging from upper corners
 * - Last 10 Nights of Ramadan: elevated silver-gold tranquil stardust sparkle
 * - Friday (Jumu'ah): warm golden halo enveloping the sanctuary dome & upper rim
 * - White Days (13-15): pearl halo around the Moon
 */
internal fun DrawScope.drawIslamicOccasionEffects(
    occasion: IslamicSkyOccasion,
    timeSec: Float,
    moonPos: Offset?,
    mosqueX: Float,
    horizonY: Float
) {
    if (occasion == IslamicSkyOccasion.NONE) return
    val w = size.width
    val h = size.height

    when (occasion) {
        IslamicSkyOccasion.RAMADAN,
        IslamicSkyOccasion.LAST_TEN_NIGHTS,
        IslamicSkyOccasion.EID_FITR,
        IslamicSkyOccasion.EID_ADHA -> {
            // Pair of delicate hanging brass lanterns swaying slowly in the upper sky
            val lanternPositions = listOf(
                Triple(w * 0.10f, h * 0.21f, 1.0f),
                Triple(w * 0.90f, h * 0.18f, 0.82f)
            )
            lanternPositions.forEachIndexed { idx, (anchorX, cordLen, scale) ->
                val sway = sin((timeSec * 0.85f + idx * 2.2f).toDouble()).toFloat() * 6.dp.toPx()
                val bobX = anchorX + sway
                val bobY = cordLen
                // Hanging golden cord
                drawLine(
                    color = Color(0xFFEBD08A).copy(alpha = 0.42f),
                    start = Offset(anchorX, 0f),
                    end = Offset(bobX, bobY - 8.dp.toPx() * scale),
                    strokeWidth = 0.9.dp.toPx()
                )
                // Warm radial lantern aura
                val glowR = 26.dp.toPx() * scale * (0.94f + 0.06f * sin((timeSec * 2.2f + idx).toDouble()).toFloat())
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color(0xFFFFD87A).copy(alpha = 0.36f),
                        0.45f to Color(0xFFF5A623).copy(alpha = 0.14f),
                        1.0f to Color.Transparent
                    ),
                    radius = glowR,
                    center = Offset(bobX, bobY)
                )
                // Lantern body (clean geometric fanous silhouette)
                val bodyW = 9.dp.toPx() * scale
                val bodyH = 12.dp.toPx() * scale
                drawRoundRect(
                    color = Color(0xFF1F160A).copy(alpha = 0.85f),
                    topLeft = Offset(bobX - bodyW / 2f, bobY - bodyH / 2f),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(3.dp.toPx() * scale, 3.dp.toPx() * scale)
                )
                drawRoundRect(
                    color = Color(0xFFFFE59E).copy(alpha = 0.90f),
                    topLeft = Offset(bobX - bodyW * 0.30f, bobY - bodyH * 0.28f),
                    size = Size(bodyW * 0.60f, bodyH * 0.56f),
                    cornerRadius = CornerRadius(2.dp.toPx() * scale, 2.dp.toPx() * scale)
                )
                drawCircle(
                    color = Color(0xFFFFF4CC),
                    radius = 1.6.dp.toPx() * scale,
                    center = Offset(bobX, bobY)
                )
                // Lantern dome cap
                val capPath = Path().apply {
                    moveTo(bobX - bodyW * 0.58f, bobY - bodyH * 0.48f)
                    lineTo(bobX, bobY - bodyH * 0.92f)
                    lineTo(bobX + bodyW * 0.58f, bobY - bodyH * 0.48f)
                    close()
                }
                drawPath(capPath, color = Color(0xFFE6BE6B).copy(alpha = 0.88f))
            }

            if (occasion == IslamicSkyOccasion.LAST_TEN_NIGHTS ||
                occasion == IslamicSkyOccasion.EID_FITR ||
                occasion == IslamicSkyOccasion.EID_ADHA
            ) {
                val sparkCount = if (occasion == IslamicSkyOccasion.LAST_TEN_NIGHTS) 14 else 10
                val tint = if (occasion == IslamicSkyOccasion.LAST_TEN_NIGHTS) Color(0xFFF6F2DE) else Color(0xFFFFD873)
                for (i in 0 until sparkCount) {
                    val sx = w * (0.08f + ((i * 59.3f + 12.1f) % 84f) / 100f)
                    val sy = h * (0.08f + ((i * 31.7f + 6.4f) % 52f) / 100f)
                    val twinkle = (0.5f + 0.5f * sin((timeSec * 1.9f + i * 1.7f).toDouble()).toFloat()).pow(2f)
                    drawCircle(
                        color = tint.copy(alpha = 0.16f + twinkle * 0.42f),
                        radius = (0.9f + twinkle * 1.5f).dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        IslamicSkyOccasion.FRIDAY -> {
            // Serene golden Jumu'ah aura rising gently behind the sanctuary mosque dome
            val pulse = 0.85f + 0.15f * sin((timeSec * 0.9f).toDouble()).toFloat()
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to Color(0xFFF7D57E).copy(alpha = 0.22f * pulse),
                    0.55f to Color(0xFFE4B04A).copy(alpha = 0.08f * pulse),
                    1.0f to Color.Transparent
                ),
                radius = w * 0.22f,
                center = Offset(mosqueX, horizonY - h * 0.06f)
            )
        }

        IslamicSkyOccasion.WHITE_DAYS -> {
            if (moonPos != null) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color(0xFFEBF3FF).copy(alpha = 0.24f),
                        0.5f to Color(0xFFC5DCFF).copy(alpha = 0.09f),
                        1.0f to Color.Transparent
                    ),
                    radius = 40.dp.toPx(),
                    center = moonPos
                )
            }
        }

        IslamicSkyOccasion.NONE -> Unit
    }
}

/**
 * Tiny refined glowing Kaaba/Qibla diamond beacon on the horizon strip
 * mapped from the user's real great-circle Qibla bearing relative to East (left) -> West (right).
 */
internal fun DrawScope.drawHorizonQiblaMarker(
    latitude: Double,
    longitude: Double,
    horizonYFraction: Float = 0.91f,
    timeSec: Float
) {
    if (latitude == 0.0 && longitude == 0.0) return
    val qiblaDeg = CelestialAzimuthEngine.qiblaBearingDeg(latitude, longitude)
    val frac = CelestialAzimuthEngine.azimuthToHeroHorizonFraction(qiblaDeg)
    val cx = size.width * frac
    val cy = size.height * horizonYFraction
    val pulse = 0.82f + 0.18f * sin((timeSec * 1.8f).toDouble()).toFloat()

    // Soft gold vertical hair-line rising subtly from the horizon
    drawLine(
        brush = Brush.verticalGradient(
            0.0f to Color.Transparent,
            1.0f to Color(0xFFFFD873).copy(alpha = 0.45f * pulse)
        ),
        start = Offset(cx, cy - 16.dp.toPx()),
        end = Offset(cx, cy),
        strokeWidth = 1.dp.toPx()
    )
    // Radiant beacon halo
    drawCircle(
        color = Color(0xFFFFD873).copy(alpha = 0.28f * pulse),
        radius = 8.dp.toPx(),
        center = Offset(cx, cy)
    )
    // Tiny black-and-gold Kaaba diamond glyph
    val r = 4.2.dp.toPx()
    val diamond = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r, cy)
        lineTo(cx, cy + r)
        lineTo(cx - r, cy)
        close()
    }
    drawPath(diamond, color = Color(0xFF1A1610))
    drawPath(diamond, color = Color(0xFFFFE28A), style = Stroke(width = 1.2.dp.toPx()))
}

/**
 * Gentle golden breathing halo behind the mosque minaret & warm rim shimmer
 * during the final 5 minutes before the next prayer's Adhan.
 */
internal fun DrawScope.drawAdhanCountdownAura(
    remainingMillis: Long,
    mosqueX: Float,
    horizonY: Float,
    timeSec: Float
) {
    val windowMs = 5L * 60_000L
    if (remainingMillis !in 1L..windowMs) return
    val urgency = (1f - remainingMillis.toFloat() / windowMs.toFloat()).coerceIn(0f, 1f)
    val pulse = 0.6f + 0.4f * sin((timeSec * (2.2f + urgency * 1.4f)).toDouble()).toFloat()
    val radius = (34f + urgency * 28f).dp.toPx() * (0.9f + pulse * 0.2f)

    drawCircle(
        brush = Brush.radialGradient(
            0.0f to Color(0xFFFFE08A).copy(alpha = (0.30f + urgency * 0.25f) * pulse),
            0.48f to Color(0xFFF5B041).copy(alpha = (0.14f + urgency * 0.14f) * pulse),
            1.0f to Color.Transparent
        ),
        radius = radius,
        center = Offset(mosqueX, horizonY - 12.dp.toPx())
    )
    // Thin radiant rim at top edge signaling imminent Adhan
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to Color(0xFFFFDC80).copy(alpha = (0.14f + urgency * 0.14f) * pulse),
            0.22f to Color.Transparent
        )
    )
}
