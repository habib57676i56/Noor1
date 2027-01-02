package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.model.PrayerName
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * Computes a natural, geographically authentic astronomical sky arc for the sun:
 * - SUNRISE: Emerges gradually little by little over the EASTERN horizon ridge (partially eclipsed at 0%).
 * - DHUHR: High radiant zenith sun sweeping near the top center.
 * - ASR: Warm descending golden-hour sun traveling down the WESTERN sky slope.
 * - MAGHRIB: Sinks gracefully little by little behind the WESTERN horizon ridge (partially eclipsed near 100%).
 *
 * The mountain ridges are drawn after the sun so they physically occlude its lower edge just like real life.
 */
internal fun computeLivingSunPosition(
    size: Size,
    prayer: PrayerName,
    progress: Float,
    isRtl: Boolean,
    waveX: Float,
    waveY: Float
): Offset {
    val w = size.width
    val h = size.height
    val p = progress.coerceIn(0f, 1f)
    val driftX = waveX * 2.6f
    val driftY = waveY * 1.8f
    val eastDir = if (isRtl) 1f else -1f

    return when (prayer) {
        PrayerName.SUNRISE -> Offset(
            // Rising along the eastern hills (right side in RTL, left side in LTR), sweeping gently upward & inward
            x = w * (0.50f + eastDir * (0.28f - p * 0.08f)) + driftX,
            y = h * (0.81f - p * 0.25f) + driftY
        )
        PrayerName.DHUHR -> Offset(
            // High clear midday sun near the celestial zenith
            x = w * (0.50f + eastDir * (0.06f - p * 0.12f)) + driftX,
            y = h * (0.17f + sin(p * PI.toDouble()).toFloat() * -0.03f) + driftY
        )
        PrayerName.ASR -> Offset(
            // Golden-hour descending sun traveling smoothly down the western slope
            x = w * (0.50f - eastDir * (0.16f + p * 0.09f)) + driftX,
            y = h * (0.33f + p * 0.21f) + driftY
        )
        PrayerName.MAGHRIB -> Offset(
            // Setting slowly behind the western horizon hills, melting into crimson-gold ridge light
            x = w * (0.50f - eastDir * (0.25f + p * 0.05f)) + driftX,
            y = h * (0.61f + p * 0.22f) + driftY
        )
        PrayerName.FAJR, PrayerName.ISHA -> Offset(
            x = w * (0.50f + eastDir * 0.26f),
            y = h * 0.84f
        )
    }
}

/**
 * Renders a photorealistic, multi-layered living sky scene strictly in the Canvas draw phase
 * (zero extra recompositions while scrolling):
 * - Belt-of-Venus & Rayleigh/Mie atmospheric sky band glow
 * - Subtle high-altitude wispy cirrus streaks
 * - Feathered crepuscular god-rays anchored to the real unobstructed sun
 * - 5-layer incandescent sun with optical lens flare & atmospheric refraction
 * - Continuous seamless drifting volumetric clouds with directional sun-lit underbellies
 * - 3-layer aerial-perspective horizon hills, valley mist ribbon, & distant mosque silhouette
 * - Gliding horizon birds, sunlit atmospheric motes, & delicate dawn/dusk ridge shimmer
 */
internal fun DrawScope.drawLivingSkyAtmosphere(
    prayer: PrayerName,
    sunPos: Offset,
    ambientOrbit: Float,
    waveX: Float,
    waveY: Float,
    progress: Float,
    isRtl: Boolean,
    horizonGlow: Color,
    orbGlow: Color,
    accentPrimary: Color,
    animateMotion: Boolean
) {
    val fallbackState = RealTimeSolarSkyEngine.fromNextPrayerFallback(prayer, progress)
    drawLivingSkyAtmosphereContinuous(
        skyState = fallbackState,
        sunPos = sunPos,
        ambientOrbit = ambientOrbit,
        waveX = waveX,
        waveY = waveY,
        isRtl = isRtl,
        animateMotion = animateMotion
    )
}

/**
 * Renders the full multi-layered living sky driven strictly by continuous interpolated
 * [ContinuousSkyState] values — ZERO prayer-boundary jumps anywhere in sun position,
 * sun ray direction, cloud color, atmospheric haze, ridge tint, birds, motes, or lights.
 */
internal fun DrawScope.drawLivingSkyAtmosphereContinuous(
    skyState: ContinuousSkyState,
    sunPos: Offset,
    ambientOrbit: Float,
    waveX: Float,
    waveY: Float,
    isRtl: Boolean,
    animateMotion: Boolean,
    adhanGlow: Float = 0f,
    rainIntensity: Float = 0f,
    cloudCoverFraction: Float = 0.25f,
    moonBehindClouds: (DrawScope.() -> Unit)? = null
) {
    val w = size.width
    val h = size.height
    val drift = if (animateMotion) ambientOrbit else 0f
    val cycleU = ((drift / (2.0 * PI)) % 1.0).toFloat().let { if (it < 0f) it + 1f else it }

    // 1. Continuous atmospheric horizon scattering belt (Belt of Venus / golden haze / crisp midday mist)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                skyState.beltTopColor.copy(alpha = (skyState.beltAlpha * 0.72f).coerceIn(0f, 0.36f)),
                skyState.beltMidColor.copy(alpha = skyState.beltAlpha.coerceIn(0f, 0.38f)),
                skyState.beltBotColor.copy(alpha = (skyState.beltAlpha * 0.85f).coerceIn(0f, 0.36f))
            ),
            startY = h * skyState.beltStartYFrac,
            endY = h * 0.92f
        )
    )
    if (skyState.mieAlpha > 0.01f) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    skyState.horizonGlow.copy(alpha = skyState.mieAlpha.coerceIn(0f, 0.38f)),
                    Color.Transparent
                ),
                center = Offset(sunPos.x, (sunPos.y + h * 0.06f).coerceAtMost(h * 0.88f)),
                radius = w * 0.48f
            )
        )
    }

    // Scale cirrus and volumetric cloud decks strictly by live cloud cover & rain so clear skies stay clear
    val cloudScale = maxOf(
        ((cloudCoverFraction - 0.06f) / 0.56f).coerceIn(0f, 1f),
        (rainIntensity * 1.15f).coerceIn(0f, 1f)
    )

    // 2. High-altitude wispy cirrus cloud streaks
    if (cloudScale > 0.04f) {
        val cirrusSpecs = listOf(
            Triple(0.18f, 0.14f, 0.34f),
            Triple(0.72f, 0.11f, 0.28f),
            Triple(0.45f, 0.28f, 0.24f)
        )
        cirrusSpecs.forEachIndexed { idx, (baseX, yFrac, wFrac) ->
            val shift = if (animateMotion) sin((cycleU * 2.0 * PI + idx * 2.1)).toFloat() * 0.06f else 0f
            val cx = w * (baseX + shift)
            val cy = h * yFrac
            val rw = w * wFrac
            val rh = 5.5.dp.toPx()
            val nearSunBoost = (1f - (abs(cx - sunPos.x) / w).coerceIn(0f, 1f)) * 0.08f * skyState.sunVisibility
            val c = skyState.cirrusTint.copy(
                alpha = ((skyState.cirrusTint.alpha + nearSunBoost) * cloudScale).coerceAtMost(0.30f)
            )
            drawOval(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, c, c.copy(alpha = c.alpha * 0.85f), Color.Transparent),
                    startX = cx - rw * 0.5f,
                    endX = cx + rw * 0.5f
                ),
                topLeft = Offset(cx - rw * 0.5f, cy - rh * 0.5f),
                size = Size(rw, rh)
            )
        }
    }

    // 2B. Astronomical Moon rendered strictly BEHIND drifting volumetric clouds & rain veil!
    moonBehindClouds?.invoke(this)

    // 3. Far seamless drifting volumetric clouds (BEHIND sun rays for natural aerial depth; occludes Moon!)
    if (cloudScale > 0.05f) {
        drawSeamlessCloudLayer(
            cycleU = (cycleU + 0.12f) % 1f,
            yFraction = skyState.farCloudYFrac,
            cloudWidth = w * 0.46f,
            cloudHeight = 26.dp.toPx(),
            sunPos = sunPos,
            shadowColor = skyState.farCloudShadow,
            litColor = skyState.farCloudLit,
            baseAlpha = (skyState.farCloudAlpha * cloudScale + rainIntensity * 0.36f).coerceAtMost(0.84f),
            seed = 0
        )
        drawSeamlessCloudLayer(
            cycleU = (cycleU + 0.62f) % 1f,
            yFraction = (skyState.farCloudYFrac + 0.11f).coerceAtMost(0.62f),
            cloudWidth = w * 0.38f,
            cloudHeight = 22.dp.toPx(),
            sunPos = sunPos,
            shadowColor = skyState.farCloudShadow,
            litColor = skyState.farCloudLit,
            baseAlpha = (skyState.farCloudAlpha * 0.90f * cloudScale + rainIntensity * 0.34f).coerceAtMost(0.82f),
            seed = 1
        )
    }

    // 4. Feathered Crepuscular God-Rays + 5-Layer Photorealistic Sun (smooth fade & orbit angle!)
    if (skyState.sunVisibility > 0.01f) {
        if (skyState.rayAlpha > 0.005f) {
            val raySpec = RaySpec(
                color = skyState.rayColor,
                length = w * skyState.rayLengthFactor,
                baseAngleDeg = skyState.computeRayBaseAngleDeg(isRtl),
                spreadDeg = skyState.raySpreadDeg,
                count = 7,
                alpha = skyState.rayAlpha * skyState.sunVisibility,
                sway = sin(drift.toDouble()).toFloat() * 3.0f
            )
            drawCrepuscularSunRays(origin = sunPos, spec = raySpec)
        }
        val breath = 1f + 0.045f * sin((drift * 1.3f).toDouble()).toFloat()
        drawPhotorealisticSunContinuous(
            skyState = skyState,
            center = sunPos,
            breath = breath,
            waveX = waveX,
            waveY = waveY
        )
    }

    // 5. Closer mid-layer volumetric cloud bank catching sunlit/moonlit rim edges
    if (cloudScale > 0.08f) {
        drawSeamlessCloudLayer(
            cycleU = (cycleU + 0.34f) % 1f,
            yFraction = skyState.nearCloudYFrac,
            cloudWidth = w * 0.44f,
            cloudHeight = 20.dp.toPx(),
            sunPos = sunPos,
            shadowColor = skyState.nearCloudShadow,
            litColor = skyState.nearCloudLit,
            baseAlpha = (skyState.nearCloudAlpha * cloudScale + rainIntensity * 0.38f).coerceAtMost(0.86f),
            seed = 2
        )
    }

    // 6. Soft drifting sunlit horizon clouds hugging the distant valley (fade in/out smoothly)
    if (skyState.lowCloudAlpha > 0.02f && cloudScale > 0.10f) {
        drawSeamlessCloudLayer(
            cycleU = (cycleU + 0.81f) % 1f,
            yFraction = 0.77f,
            cloudWidth = w * 0.52f,
            cloudHeight = 14.dp.toPx(),
            sunPos = sunPos,
            shadowColor = skyState.nearCloudLit.copy(alpha = 0.7f),
            litColor = skyState.horizonGlow,
            baseAlpha = (skyState.nearCloudAlpha * 0.72f * skyState.lowCloudAlpha * cloudScale + rainIntensity * 0.24f).coerceAtMost(0.76f),
            seed = 3
        )
    }

    // 7. Three-layer aerial-perspective horizon ridges + valley mist + distant mosque silhouette + rain-reactive water shimmer
    drawRealisticHorizonLandscapeContinuous(
        skyState = skyState,
        sunPos = sunPos,
        isRtl = isRtl,
        drift = drift,
        adhanGlow = adhanGlow,
        rainIntensity = rainIntensity
    )

    // 8. Graceful soaring distant birds fading smoothly across dawn & golden hour
    if (animateMotion && skyState.birdsAlpha > 0.03f) {
        drawGlidingHorizonBirds(
            ambientOrbit = drift,
            birdColor = skyState.birdColor.copy(alpha = skyState.birdsAlpha),
            isRtl = isRtl
        )
    }

    // 9. Delicate sunlit floating atmospheric motes fading smoothly with daylight
    if (animateMotion && skyState.motesAlpha > 0.03f) {
        for (i in 0 until 7) {
            val p = drift * 0.9f + i * 0.96f
            val mx = w * (0.12f + i * 0.125f) + sin(p.toDouble()).toFloat() * 8.dp.toPx()
            val my = h * (0.26f + ((i * 23) % 48) / 100f) - ((cos((p * 0.8f).toDouble()).toFloat() + 1f) * 0.5f) * 9.dp.toPx()
            val ma = (0.16f + 0.30f * ((sin((p * 1.4f).toDouble()).toFloat() + 1f) * 0.5f)).coerceIn(0.08f, 0.48f) * skyState.motesAlpha
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(skyState.moteColor.copy(alpha = ma), Color.Transparent),
                    center = Offset(mx, my),
                    radius = (if (i % 2 == 0) 3.0.dp else 2.0.dp).toPx()
                ),
                radius = (if (i % 2 == 0) 3.0.dp else 2.0.dp).toPx(),
                center = Offset(mx, my)
            )
        }
    }

    // 10. Subtle solar specular ground bounce along the bottom rim aligned straight beneath the sun
    if (skyState.groundBounceAlpha > 0.01f) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    skyState.horizonGlow.copy(alpha = skyState.groundBounceAlpha * skyState.sunVisibility.coerceAtLeast(0.25f)),
                    Color.Transparent
                ),
                center = Offset(sunPos.x, h * 0.98f),
                radius = w * 0.46f
            )
        )
    }
}

private fun DrawScope.drawPhotorealisticSunContinuous(
    skyState: ContinuousSkyState,
    center: Offset,
    breath: Float,
    waveX: Float,
    waveY: Float
) {
    val vis = skyState.sunVisibility.coerceIn(0f, 1f)
    if (vis <= 0.01f) return
    val coreR = skyState.sunCoreRadiusDp.dp.toPx()
    val outerColor = skyState.sunOuterColor
    val midColor = skyState.sunMidColor
    val rimColor = skyState.sunRimColor
    val coreColor = skyState.sunCoreColor
    val horizonFactor = 1f - skyState.daylightWeight

    // Layer 1: Wide Mie atmospheric scattering bloom
    val mieR = coreR * (4.6f + horizonFactor * 0.65f) * breath
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                midColor.copy(alpha = (0.36f + horizonFactor * 0.08f) * vis),
                outerColor.copy(alpha = (0.14f + horizonFactor * 0.08f) * vis),
                Color.Transparent
            ),
            center = center,
            radius = mieR
        ),
        radius = mieR,
        center = center
    )

    // Layer 2: Soft anamorphic horizontal atmospheric shimmer streak
    val streakW = coreR * (5.8f + horizonFactor * 1.6f)
    val streakH = coreR * 0.72f
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                midColor.copy(alpha = (0.14f + horizonFactor * 0.10f) * vis),
                Color.White.copy(alpha = (0.20f + horizonFactor * 0.08f) * vis),
                midColor.copy(alpha = (0.14f + horizonFactor * 0.10f) * vis),
                Color.Transparent
            ),
            startX = center.x - streakW * 0.5f,
            endX = center.x + streakW * 0.5f
        ),
        topLeft = Offset(center.x - streakW * 0.5f, center.y - streakH * 0.5f),
        size = Size(streakW, streakH)
    )

    // Layer 3: Radiant solar corona
    val coronaR = coreR * 2.35f * breath
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                coreColor.copy(alpha = 0.85f * vis),
                rimColor.copy(alpha = 0.56f * vis),
                outerColor.copy(alpha = 0.18f * vis),
                Color.Transparent
            ),
            center = center,
            radius = coronaR
        ),
        radius = coronaR,
        center = center
    )

    // Layer 4: Crisp solar photosphere disk with smooth atmospheric flattening near horizon
    val diskW = coreR * 1.98f
    val diskH = coreR * 1.98f * skyState.sunFlattenY.coerceIn(0.84f, 1.0f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                coreColor.copy(alpha = vis),
                coreColor.copy(alpha = 0.96f * vis),
                rimColor.copy(alpha = 0.92f * vis),
                midColor.copy(alpha = 0.45f * vis)
            ),
            center = Offset(center.x, center.y - coreR * 0.08f),
            radius = coreR * 1.15f
        ),
        topLeft = Offset(center.x - diskW * 0.5f, center.y - diskH * 0.5f),
        size = Size(diskW, diskH)
    )

    // Layer 5: Crisp limb halo ring
    drawOval(
        color = coreColor.copy(alpha = 0.52f * vis),
        topLeft = Offset(center.x - diskW * 0.50f, center.y - diskH * 0.50f),
        size = Size(diskW, diskH),
        style = Stroke(width = 0.9.dp.toPx())
    )

    // Layer 6: Subtle optical camera lens-flare ghost bokeh drifting diagonally from the sun
    val cardCenter = Offset(size.width * 0.5f, size.height * 0.52f)
    val dir = Offset(cardCenter.x - center.x + waveX * 8f, cardCenter.y - center.y + waveY * 5f)
    val flare1 = Offset(center.x + dir.x * 0.48f, center.y + dir.y * 0.48f)
    val flare2 = Offset(center.x + dir.x * 0.92f, center.y + dir.y * 0.92f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(rimColor.copy(alpha = 0.14f * vis), Color.Transparent),
            center = flare1,
            radius = 9.dp.toPx()
        ),
        radius = 9.dp.toPx(),
        center = flare1
    )
    drawCircle(
        color = midColor.copy(alpha = 0.11f * vis),
        radius = 4.5.dp.toPx(),
        center = flare2
    )
}

private fun DrawScope.drawRealisticHorizonLandscapeContinuous(
    skyState: ContinuousSkyState,
    sunPos: Offset,
    isRtl: Boolean,
    drift: Float,
    adhanGlow: Float = 0f,
    rainIntensity: Float = 0f
) {
    val w = size.width
    val h = size.height
    val farColor = skyState.farMountainColor
    val midColor = skyState.midMountainColor
    val frontColor = skyState.frontMountainColor

    // 1. Far misty mountain range (physically eclipses rising/setting sun!)
    val farRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.84f)
        cubicTo(w * 0.16f, h * 0.74f, w * 0.30f, h * 0.83f, w * 0.44f, h * 0.78f)
        cubicTo(w * 0.58f, h * 0.73f, w * 0.74f, h * 0.82f, w * 0.88f, h * 0.77f)
        cubicTo(w * 0.94f, h * 0.75f, w * 0.98f, h * 0.78f, w, h * 0.79f)
        lineTo(w, h)
        close()
    }
    drawPath(farRidge, color = farColor)

    // Smooth ridge-crest rim-burn spill when the sun grazes the mountain edge
    if (skyState.ridgeSpillAlpha > 0.02f) {
        val spillScale = skyState.ridgeSpillAlpha.coerceIn(0f, 1f)
        val spillColor = skyState.sunMidColor
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF0C8).copy(alpha = 0.42f * spillScale),
                    spillColor.copy(alpha = 0.24f * spillScale),
                    Color.Transparent
                ),
                center = Offset(sunPos.x, h * 0.79f),
                radius = w * 0.24f
            ),
            radius = w * 0.24f,
            center = Offset(sunPos.x, h * 0.79f)
        )
        drawPath(
            path = farRidge,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    ((sunPos.x / w) - 0.18f).coerceIn(0.04f, 0.80f) to spillColor.copy(alpha = 0.12f * spillScale),
                    (sunPos.x / w).coerceIn(0.10f, 0.90f) to Color(0xFFFFF2C4).copy(alpha = 0.62f * spillScale),
                    ((sunPos.x / w) + 0.18f).coerceIn(0.20f, 0.96f) to spillColor.copy(alpha = 0.12f * spillScale),
                    1.0f to Color.Transparent
                )
            ),
            style = Stroke(width = 1.25.dp.toPx())
        )
    }

    // 2. Soft glowing valley mist ribbon
    val mistShift = sin((drift * 0.45f).toDouble()).toFloat() * w * 0.04f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                skyState.horizonGlow.copy(alpha = skyState.valleyMistAlpha.coerceIn(0f, 0.30f)),
                Color.Transparent
            ),
            startY = h * 0.73f,
            endY = h * 0.91f
        ),
        topLeft = Offset(mistShift - w * 0.04f, h * 0.73f),
        size = Size(w * 1.08f, h * 0.18f)
    )

    // 3. Delicate distant minimalist Mosque dome & slender minaret silhouette with smooth twilight illumination
    val mosqueX = w * (if (isRtl) 0.575f else 0.425f)
    val mosqueBaseY = h * 0.875f
    val effectiveMosqueGlow = maxOf(skyState.mosqueLightAlpha, adhanGlow.coerceIn(0f, 1f))
    drawDistantMosqueSilhouette(
        centerX = mosqueX,
        baseY = mosqueBaseY,
        color = midColor.copy(alpha = (midColor.alpha + 0.18f).coerceAtMost(0.92f)),
        rimColor = skyState.accentPrimary.copy(alpha = skyState.mosqueRimAlpha),
        lightIntensity = effectiveMosqueGlow,
        adhanGlow = adhanGlow,
        drift = drift
    )

    // 4. Mid rolling ridge with directional sunlit rim-light peaking directly beneath the sun
    val midRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.88f)
        cubicTo(w * 0.22f, h * 0.80f, w * 0.36f, h * 0.90f, w * 0.55f, h * 0.85f)
        cubicTo(w * 0.74f, h * 0.80f, w * 0.88f, h * 0.89f, w, h * 0.84f)
        lineTo(w, h)
        close()
    }
    drawPath(midRidge, color = midColor)

    val rimCenter = (sunPos.x / w).coerceIn(0.2f, 0.8f)
    val rimAlpha = 0.16f + 0.20f * skyState.sunVisibility
    drawPath(
        path = midRidge,
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                (rimCenter - 0.22f).coerceAtLeast(0.05f) to skyState.accentPrimary.copy(alpha = 0.08f),
                rimCenter to Color(0xFFFFF4D2).copy(alpha = rimAlpha),
                (rimCenter + 0.22f).coerceAtMost(0.95f) to skyState.accentPrimary.copy(alpha = 0.08f),
                1.0f to Color.Transparent
            )
        ),
        style = Stroke(width = 1.05.dp.toPx())
    )

    // 5. Foreground grounding dune silhouette
    val frontRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.935f)
        cubicTo(w * 0.18f, h * 0.89f, w * 0.42f, h * 0.96f, w * 0.64f, h * 0.905f)
        cubicTo(w * 0.82f, h * 0.87f, w * 0.92f, h * 0.93f, w, h * 0.915f)
        lineTo(w, h)
        close()
    }
    drawPath(frontRidge, color = frontColor)

    // 6. Distant warm golden lights shimmering softly along the lower dusk/night horizon
    if (skyState.horizonCityLightsAlpha > 0.02f) {
        val lights = listOf(0.46f to 0.912f, 0.49f to 0.918f, 0.53f to 0.914f, 0.59f to 0.908f, 0.62f to 0.916f)
        lights.forEachIndexed { idx, (lx, ly) ->
            val twinkle = 0.35f + 0.65f * ((sin((drift * 2.2f + idx * 1.7f).toDouble()).toFloat() + 1f) * 0.5f)
            drawCircle(
                color = Color(0xFFFFD88F).copy(alpha = 0.45f * twinkle * skyState.horizonCityLightsAlpha),
                radius = 1.15.dp.toPx(),
                center = Offset(w * lx, h * ly)
            )
        }
    }

    // 7. Calm shimmering water/marble reflection strip along the lower edge (reacts to live rain!)
    drawShimmeringWaterReflectionContinuous(
        baseWaterTint = skyState.waterBaseTint,
        pillarColor = skyState.waterPillarColor,
        shimmerFactor = skyState.waterShimmerFactor,
        mosqueReflectAlpha = maxOf(skyState.waterMosqueReflectAlpha, adhanGlow.coerceIn(0f, 1f) * 0.72f),
        sunPos = sunPos,
        mosqueX = mosqueX,
        horizonGlow = skyState.horizonGlow,
        drift = drift,
        rainIntensity = rainIntensity
    )
}

/**
 * Foreground photographic-grade sculpted horizon overlay layered cleanly ABOVE the real-time
 * GPU atmospheric sky shader so:
 * - Rising/setting sun is physically occluded behind the mountain peaks
 * - Mountain crests catch authentic sunlit rim-burn right behind the sun
 * - Minimalist sanctuary mosque & glowing lanterns reflect softly into the GPU water mirror below
 */
internal fun DrawScope.drawCinematicHorizonOverlay(
    skyState: ContinuousSkyState,
    sunPos: Offset,
    ambientOrbit: Float,
    humidityFraction: Float,
    isRtl: Boolean,
    animateMotion: Boolean,
    adhanGlow: Float = 0f,
    rainIntensity: Float = 0f,
    waterLightX: Float = sunPos.x
) {
    val w = size.width
    val h = size.height
    val drift = if (animateMotion) ambientOrbit else 0f

    // 1. Far misty desert mountain range with sculptural depth shading (framed cleanly below the rising/setting solar disk!)
    val farCrest = Path().apply {
        moveTo(0f, h * 0.848f)
        cubicTo(w * 0.11f, h * 0.805f, w * 0.21f, h * 0.788f, w * 0.30f, h * 0.832f)
        cubicTo(w * 0.40f, h * 0.858f, w * 0.50f, h * 0.806f, w * 0.62f, h * 0.824f)
        cubicTo(w * 0.74f, h * 0.846f, w * 0.84f, h * 0.790f, w * 0.93f, h * 0.822f)
        cubicTo(w * 0.97f, h * 0.836f, w * 0.99f, h * 0.832f, w, h * 0.838f)
    }
    val farRidge = Path().apply {
        addPath(farCrest)
        lineTo(w, h * 0.90f)
        lineTo(0f, h * 0.90f)
        close()
    }
    drawPath(
        path = farRidge,
        brush = Brush.verticalGradient(
            colors = listOf(
                skyState.farMountainColor.copy(alpha = 0.86f),
                skyState.midMountainColor.copy(alpha = 0.94f)
            ),
            startY = h * 0.78f,
            endY = h * 0.90f
        )
    )

    // Physical ridge-crest rim-burn spill when sun grazes the eastern or western peak
    if (skyState.ridgeSpillAlpha > 0.02f) {
        val spillScale = skyState.ridgeSpillAlpha.coerceIn(0f, 1f)
        val spillColor = skyState.sunMidColor
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE59E).copy(alpha = 0.34f * spillScale),
                    spillColor.copy(alpha = 0.18f * spillScale),
                    Color.Transparent
                ),
                center = Offset(sunPos.x, h * 0.80f),
                radius = w * 0.26f
            ),
            radius = w * 0.26f,
            center = Offset(sunPos.x, h * 0.80f)
        )
        drawPath(
            path = farCrest,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    ((sunPos.x / w) - 0.18f).coerceIn(0.04f, 0.80f) to spillColor.copy(alpha = 0.12f * spillScale),
                    (sunPos.x / w).coerceIn(0.10f, 0.90f) to Color(0xFFFFF4CE).copy(alpha = 0.56f * spillScale),
                    ((sunPos.x / w) + 0.18f).coerceIn(0.20f, 0.96f) to spillColor.copy(alpha = 0.12f * spillScale),
                    1.0f to Color.Transparent
                )
            ),
            style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // 2. Soft valley mist ribbon responding subtly to live humidity telemetry
    val mistAlpha = (skyState.valleyMistAlpha + humidityFraction * 0.08f).coerceIn(0.04f, 0.22f)
    val mistShift = sin((drift * 0.45f).toDouble()).toFloat() * w * 0.04f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                skyState.horizonGlow.copy(alpha = mistAlpha),
                Color.Transparent
            ),
            startY = h * 0.74f,
            endY = h * 0.89f
        ),
        topLeft = Offset(mistShift - w * 0.04f, h * 0.74f),
        size = Size(w * 1.08f, h * 0.15f)
    )

    // 3. Sculpted shoreline ridge flanking the open mosque & water mirror corridor
    val midCrest = Path().apply {
        moveTo(0f, h * 0.862f)
        cubicTo(w * 0.18f, h * 0.818f, w * 0.34f, h * 0.882f, w * 0.50f, h * 0.866f)
        cubicTo(w * 0.68f, h * 0.848f, w * 0.85f, h * 0.818f, w, h * 0.858f)
    }
    val midRidge = Path().apply {
        addPath(midCrest)
        lineTo(w, h * 0.905f)
        lineTo(0f, h * 0.905f)
        close()
    }
    drawPath(
        path = midRidge,
        brush = Brush.verticalGradient(
            colors = listOf(
                skyState.midMountainColor.copy(alpha = 0.92f),
                skyState.frontMountainColor.copy(alpha = 0.98f)
            ),
            startY = h * 0.81f,
            endY = h * 0.91f
        )
    )
    val rimCenter = (sunPos.x / w).coerceIn(0.18f, 0.82f)
    drawPath(
        path = midCrest,
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                (rimCenter - 0.22f).coerceAtLeast(0.05f) to skyState.accentPrimary.copy(alpha = 0.08f),
                rimCenter to Color(0xFFFFF4D2).copy(alpha = 0.14f + 0.22f * skyState.sunVisibility),
                (rimCenter + 0.22f).coerceAtMost(0.95f) to skyState.accentPrimary.copy(alpha = 0.08f),
                1.0f to Color.Transparent
            )
        ),
        style = Stroke(width = 0.95.dp.toPx(), cap = StrokeCap.Round)
    )

    // 4. Minimalist Islamic Sanctuary Mosque silhouette standing along the water edge
    val mosqueX = w * (if (isRtl) 0.575f else 0.425f)
    val mosqueBaseY = h * 0.878f
    val clampedAdhan = adhanGlow.coerceIn(0f, 1f)
    val effectiveMosqueGlow = maxOf(skyState.mosqueLightAlpha, clampedAdhan)
    drawDistantMosqueSilhouette(
        centerX = mosqueX,
        baseY = mosqueBaseY,
        color = skyState.frontMountainColor.copy(alpha = 0.94f),
        rimColor = skyState.accentPrimary.copy(alpha = skyState.mosqueRimAlpha),
        lightIntensity = effectiveMosqueGlow,
        adhanGlow = clampedAdhan,
        drift = drift
    )

    // 5. Crisp soft shoreline horizon line blending seamlessly into the GPU shader's live rippled lake mirror below!
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                skyState.frontMountainColor.copy(alpha = 0.70f),
                Color.Transparent
            ),
            startY = h * 0.892f,
            endY = h * 0.935f
        ),
        topLeft = Offset(0f, h * 0.892f),
        size = Size(w, h * 0.043f)
    )

    // Soft inverted golden mosque reflection shimmering gently across the GPU water mirror (shatters & jitters in rain!)
    val clampedRain = rainIntensity.coerceIn(0f, 1f)
    if (effectiveMosqueGlow > 0.04f) {
        val mScale = effectiveMosqueGlow.coerceIn(0f, 1f) * (1f - clampedRain * 0.25f)
        val mWave = sin((drift * (1.8f + clampedRain * 2.5f)).toDouble()).toFloat() * (1.6f + clampedRain * 2.8f).dp.toPx()
        for (i in 0 until 4) {
            val ry = h * (0.916f + i * 0.019f)
            val hw = (7.5f + i * (3.0f + clampedRain * 2.2f)).dp.toPx()
            val alpha = (0.28f - i * 0.055f).coerceAtLeast(0.06f) * mScale
            val jitter = if (clampedRain > 0.05f) {
                sin((drift * 5.8f + i * 2.7f).toDouble()).toFloat() * 3.5.dp.toPx() * clampedRain
            } else 0f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFFFD885).copy(alpha = alpha),
                        Color(0xFFFFF2C8).copy(alpha = alpha * 0.9f),
                        Color.Transparent
                    ),
                    startX = mosqueX - hw + mWave * (i + 1) * 0.35f + jitter,
                    endX = mosqueX + hw + mWave * (i + 1) * 0.35f + jitter
                ),
                start = Offset(mosqueX - hw + mWave * (i + 1) * 0.35f + jitter, ry),
                end = Offset(mosqueX + hw + mWave * (i + 1) * 0.35f + jitter, ry),
                strokeWidth = 1.25.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // Crisp foreground elliptical raindrop impact rings & micro-splash crowns right on the GPU sea surface
    if (clampedRain > 0.02f) {
        drawWaterRainImpactRipples(
            waterTopY = h * 0.900f,
            waterHeight = h * 0.098f,
            lightX = waterLightX,
            lightColor = skyState.waterPillarColor,
            drift = drift,
            rainIntensity = clampedRain
        )
    }

    // Distant warm horizon village lights twinkling gently at dusk/night
    if (skyState.horizonCityLightsAlpha > 0.02f) {
        val lights = listOf(0.45f to 0.888f, 0.485f to 0.892f, 0.528f to 0.889f, 0.605f to 0.886f, 0.635f to 0.893f)
        lights.forEachIndexed { idx, (lx, ly) ->
            val twinkle = 0.35f + 0.65f * ((sin((drift * 2.2f + idx * 1.7f).toDouble()).toFloat() + 1f) * 0.5f)
            drawCircle(
                color = Color(0xFFFFD88F).copy(alpha = 0.50f * twinkle * skyState.horizonCityLightsAlpha),
                radius = 1.2.dp.toPx(),
                center = Offset(w * lx, h * ly)
            )
        }
    }

    // 6. Graceful soaring distant birds fading smoothly across dawn & golden hour
    if (animateMotion && skyState.birdsAlpha > 0.03f) {
        drawGlidingHorizonBirds(
            ambientOrbit = drift,
            birdColor = skyState.birdColor.copy(alpha = skyState.birdsAlpha),
            isRtl = isRtl
        )
    }
}

private data class RaySpec(
    val color: Color,
    val length: Float,
    val baseAngleDeg: Float,
    val spreadDeg: Float,
    val count: Int,
    val alpha: Float,
    val sway: Float
)

private data class LivingCloudStyle(
    val farShadow: Color,
    val farLit: Color,
    val farAlpha: Float,
    val nearShadow: Color,
    val nearLit: Color,
    val nearAlpha: Float
)

private fun livingCloudStyle(prayer: PrayerName): LivingCloudStyle = when (prayer) {
    PrayerName.FAJR -> LivingCloudStyle(
        farShadow = Color(0xFF14244E),
        farLit = Color(0xFF6B98E8),
        farAlpha = 0.20f,
        nearShadow = Color(0xFF1A2C5E),
        nearLit = Color(0xFF9AC2FF),
        nearAlpha = 0.16f
    )
    PrayerName.SUNRISE -> LivingCloudStyle(
        farShadow = Color(0xFF7D456E),
        farLit = Color(0xFFFFCBA8),
        farAlpha = 0.30f,
        nearShadow = Color(0xFF9D4B68),
        nearLit = Color(0xFFFFDFBA),
        nearAlpha = 0.28f
    )
    PrayerName.DHUHR -> LivingCloudStyle(
        farShadow = Color(0xFFB5E6F5),
        farLit = Color(0xFFFFFFFF),
        farAlpha = 0.28f,
        nearShadow = Color(0xFFD6F4FA),
        nearLit = Color(0xFFFFFFFF),
        nearAlpha = 0.24f
    )
    PrayerName.ASR -> LivingCloudStyle(
        farShadow = Color(0xFF8C6B37),
        farLit = Color(0xFFFFF0C4),
        farAlpha = 0.26f,
        nearShadow = Color(0xFF9F6E2A),
        nearLit = Color(0xFFFFE59E),
        nearAlpha = 0.26f
    )
    PrayerName.MAGHRIB -> LivingCloudStyle(
        farShadow = Color(0xFF5A1D38),
        farLit = Color(0xFFFFAD6E),
        farAlpha = 0.32f,
        nearShadow = Color(0xFF7A2232),
        nearLit = Color(0xFFFFCE8C),
        nearAlpha = 0.30f
    )
    PrayerName.ISHA -> LivingCloudStyle(
        farShadow = Color(0xFF112042),
        farLit = Color(0xFF4D80B8),
        farAlpha = 0.16f,
        nearShadow = Color(0xFF16274F),
        nearLit = Color(0xFF6DAAD9),
        nearAlpha = 0.14f
    )
}

private fun DrawScope.drawAtmosphericBelt(
    prayer: PrayerName,
    sunPos: Offset,
    horizonGlow: Color,
    progress: Float
) {
    val w = size.width
    val h = size.height
    val p = progress.coerceIn(0f, 1f)

    // Wide horizontal atmospheric band above the ridge (creates real photograph depth)
    when (prayer) {
        PrayerName.FAJR -> {
            // Faint astronomical dawn first-light blush hugging the horizon
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF3E63B8).copy(alpha = 0.14f + p * 0.08f),
                        Color(0xFFD68D9E).copy(alpha = 0.08f + p * 0.12f),
                        Color(0xFF6BA6FF).copy(alpha = 0.18f + p * 0.08f)
                    ),
                    startY = h * 0.45f,
                    endY = h * 0.92f
                )
            )
        }
        PrayerName.SUNRISE -> {
            // Authentic Belt of Venus soft rose-lavender transition into apricot glow
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFE07A9A).copy(alpha = 0.18f),
                        Color(0xFFFFAD73).copy(alpha = 0.28f),
                        Color(0xFFFFD8A3).copy(alpha = 0.22f)
                    ),
                    startY = h * 0.34f,
                    endY = h * 0.90f
                )
            )
        }
        PrayerName.DHUHR -> {
            // Crisp clean bright horizon mist on a vivid sunlit sky
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF7BE8F5).copy(alpha = 0.12f),
                        Color(0xFFDDFEFF).copy(alpha = 0.16f)
                    ),
                    startY = h * 0.48f,
                    endY = h * 0.90f
                )
            )
        }
        PrayerName.ASR -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFE8A43C).copy(alpha = 0.16f + p * 0.06f),
                        Color(0xFFFFCE6E).copy(alpha = 0.22f + p * 0.06f)
                    ),
                    startY = h * 0.44f,
                    endY = h * 0.92f
                )
            )
        }
        PrayerName.MAGHRIB -> {
            // Fiery sunset band: plum-violet above, crimson-magenta mid, glowing amber bottom
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFD93F5E).copy(alpha = 0.20f),
                        Color(0xFFFF7A30).copy(alpha = 0.30f),
                        Color(0xFFFFC56B).copy(alpha = 0.26f)
                    ),
                    startY = h * 0.32f,
                    endY = h * 0.90f
                )
            )
        }
        PrayerName.ISHA -> {
            // Subtle cool moonlight atmospheric haze along the distant horizon
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        horizonGlow.copy(alpha = 0.12f),
                        Color(0xFF1D4E5E).copy(alpha = 0.16f)
                    ),
                    startY = h * 0.56f,
                    endY = h * 0.94f
                )
            )
        }
    }

    // Soft localized Mie scattering aureole hugging the horizon around the sun's horizontal x
    if (prayer != PrayerName.FAJR && prayer != PrayerName.ISHA) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    horizonGlow.copy(alpha = if (prayer == PrayerName.DHUHR) 0.16f else 0.32f),
                    Color.Transparent
                ),
                center = Offset(sunPos.x, (sunPos.y + h * 0.06f).coerceAtMost(h * 0.88f)),
                radius = w * 0.48f
            )
        )
    }
}

private fun DrawScope.drawCirrusWisps(
    prayer: PrayerName,
    cycleU: Float,
    sunPos: Offset,
    animateMotion: Boolean
) {
    val w = size.width
    val h = size.height
    val tint = when (prayer) {
        PrayerName.FAJR -> Color(0xFFB5D2FF).copy(alpha = 0.08f)
        PrayerName.SUNRISE -> Color(0xFFFFD8C8).copy(alpha = 0.18f)
        PrayerName.DHUHR -> Color(0xFFFFFFFF).copy(alpha = 0.19f)
        PrayerName.ASR -> Color(0xFFFFF0C8).copy(alpha = 0.17f)
        PrayerName.MAGHRIB -> Color(0xFFFFB588).copy(alpha = 0.20f)
        PrayerName.ISHA -> Color(0xFF8CBCE6).copy(alpha = 0.07f)
    }
    val specs = listOf(
        Triple(0.18f, 0.14f, 0.34f),
        Triple(0.72f, 0.11f, 0.28f),
        Triple(0.45f, 0.28f, 0.24f)
    )
    specs.forEachIndexed { idx, (baseX, yFrac, wFrac) ->
        val shift = if (animateMotion) sin((cycleU * 2.0 * PI + idx * 2.1)).toFloat() * 0.06f else 0f
        val cx = w * (baseX + shift)
        val cy = h * yFrac
        val rw = w * wFrac
        val rh = 5.5.dp.toPx()
        // Slightly brighten wisps closer to the sun
        val nearSunBoost = (1f - (abs(cx - sunPos.x) / w).coerceIn(0f, 1f)) * 0.08f
        val c = tint.copy(alpha = (tint.alpha + nearSunBoost).coerceAtMost(0.30f))
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, c, c.copy(alpha = c.alpha * 0.85f), Color.Transparent),
                startX = cx - rw * 0.5f,
                endX = cx + rw * 0.5f
            ),
            topLeft = Offset(cx - rw * 0.5f, cy - rh * 0.5f),
            size = Size(rw, rh)
        )
    }
}

private fun DrawScope.drawPhotorealisticSun(
    prayer: PrayerName,
    center: Offset,
    breath: Float,
    waveX: Float,
    waveY: Float
) {
    val isHorizon = prayer == PrayerName.SUNRISE || prayer == PrayerName.MAGHRIB
    val coreR = when (prayer) {
        PrayerName.MAGHRIB -> 16.5.dp.toPx()
        PrayerName.SUNRISE -> 14.5.dp.toPx()
        PrayerName.ASR -> 13.5.dp.toPx()
        else -> 12.0.dp.toPx() // DHUHR
    }
    val (outerColor, midColor, rimColor, coreColor) = when (prayer) {
        PrayerName.SUNRISE -> listOf(
            Color(0xFFFF8F52), Color(0xFFFFBA6E), Color(0xFFFFDF9B), Color(0xFFFFFAF0)
        )
        PrayerName.DHUHR -> listOf(
            Color(0xFFFFEA8A), Color(0xFFFFF4B8), Color(0xFFFFFBE0), Color(0xFFFFFFFF)
        )
        PrayerName.ASR -> listOf(
            Color(0xFFFF9C2E), Color(0xFFFFCA5E), Color(0xFFFFE99E), Color(0xFFFFFCF0)
        )
        else -> listOf( // MAGHRIB
            Color(0xFFFF4F26), Color(0xFFFF8B38), Color(0xFFFFCC75), Color(0xFFFFF0C8)
        )
    }

    // Layer 1: Wide Mie atmospheric scattering bloom
    val mieR = coreR * (if (isHorizon) 5.2f else 4.6f) * breath
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                midColor.copy(alpha = if (isHorizon) 0.44f else 0.36f),
                outerColor.copy(alpha = if (isHorizon) 0.22f else 0.14f),
                Color.Transparent
            ),
            center = center,
            radius = mieR
        ),
        radius = mieR,
        center = center
    )

    // Layer 2: Soft anamorphic horizontal atmospheric shimmer streak (cinematic photography touch)
    val streakW = coreR * (if (isHorizon) 7.4f else 5.8f)
    val streakH = coreR * 0.72f
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                midColor.copy(alpha = if (isHorizon) 0.24f else 0.14f),
                Color.White.copy(alpha = if (isHorizon) 0.28f else 0.20f),
                midColor.copy(alpha = if (isHorizon) 0.24f else 0.14f),
                Color.Transparent
            ),
            startX = center.x - streakW * 0.5f,
            endX = center.x + streakW * 0.5f
        ),
        topLeft = Offset(center.x - streakW * 0.5f, center.y - streakH * 0.5f),
        size = Size(streakW, streakH)
    )

    // Layer 3: Radiant solar corona
    val coronaR = coreR * 2.35f * breath
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                coreColor.copy(alpha = 0.85f),
                rimColor.copy(alpha = 0.56f),
                outerColor.copy(alpha = 0.18f),
                Color.Transparent
            ),
            center = center,
            radius = coronaR
        ),
        radius = coronaR,
        center = center
    )

    // Layer 4: Crisp solar photosphere disk with gentle vertical atmospheric flattening at sunrise/sunset
    val flattenY = if (isHorizon) 0.90f else 1.0f
    val diskW = coreR * 1.98f
    val diskH = coreR * 1.98f * flattenY
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                coreColor,
                coreColor.copy(alpha = 0.96f),
                rimColor.copy(alpha = 0.92f),
                midColor.copy(alpha = 0.45f)
            ),
            center = Offset(center.x, center.y - coreR * 0.08f),
            radius = coreR * 1.15f
        ),
        topLeft = Offset(center.x - diskW * 0.5f, center.y - diskH * 0.5f),
        size = Size(diskW, diskH)
    )

    // Layer 5: Ultra-delicate crisp limb halo ring for genuine photographic solar presence
    drawOval(
        color = coreColor.copy(alpha = 0.52f),
        topLeft = Offset(center.x - diskW * 0.50f, center.y - diskH * 0.50f),
        size = Size(diskW, diskH),
        style = Stroke(width = 0.9.dp.toPx())
    )

    // Layer 6: Subtle optical camera lens-flare ghost bokeh drifting diagonally from the sun
    val cardCenter = Offset(size.width * 0.5f, size.height * 0.52f)
    val dir = Offset(cardCenter.x - center.x + waveX * 8f, cardCenter.y - center.y + waveY * 5f)
    val flare1 = Offset(center.x + dir.x * 0.48f, center.y + dir.y * 0.48f)
    val flare2 = Offset(center.x + dir.x * 0.92f, center.y + dir.y * 0.92f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(rimColor.copy(alpha = 0.14f), Color.Transparent),
            center = flare1,
            radius = 9.dp.toPx()
        ),
        radius = 9.dp.toPx(),
        center = flare1
    )
    drawCircle(
        color = midColor.copy(alpha = 0.11f),
        radius = 4.5.dp.toPx(),
        center = flare2
    )
}

private fun DrawScope.drawCrepuscularSunRays(
    origin: Offset,
    spec: RaySpec
) {
    val step = if (spec.count > 1) spec.spreadDeg / (spec.count - 1) else 0f
    for (i in 0 until spec.count) {
        val centerDeg = spec.baseAngleDeg - spec.spreadDeg * 0.5f + i * step + spec.sway
        // Alternating narrow & broad soft shafts look dramatically more natural than identical cones
        val widthFactor = if (i % 2 == 0) 6.0f else 3.8f
        val lenFactor = if (i % 2 == 0) 1.0f else 0.78f
        val halfCone = widthFactor * PI / 180.0
        val len = spec.length * lenFactor
        val a1 = centerDeg * PI / 180.0 - halfCone
        val a2 = centerDeg * PI / 180.0 + halfCone
        val p1 = Offset(origin.x + (cos(a1) * len).toFloat(), origin.y + (sin(a1) * len).toFloat())
        val p2 = Offset(origin.x + (cos(a2) * len).toFloat(), origin.y + (sin(a2) * len).toFloat())
        val path = Path().apply {
            moveTo(origin.x, origin.y)
            lineTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            close()
        }
        val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
        val rayAlpha = spec.alpha * (if (i % 2 == 0) 1.0f else 0.72f)
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(
                    spec.color.copy(alpha = rayAlpha),
                    spec.color.copy(alpha = rayAlpha * 0.34f),
                    Color.Transparent
                ),
                start = origin,
                end = mid
            )
        )
    }
}

/**
 * Draws a seamlessly wrapping volumetric cloud bank with flattened perspective base and
 * real directional silver-lining/golden-rim illumination facing [sunPos].
 */
private fun DrawScope.drawSeamlessCloudLayer(
    cycleU: Float,
    yFraction: Float,
    cloudWidth: Float,
    cloudHeight: Float,
    sunPos: Offset,
    shadowColor: Color,
    litColor: Color,
    baseAlpha: Float,
    seed: Int
) {
    val w = size.width
    val h = size.height
    val span = w + cloudWidth * 1.4f
    val cx = -cloudWidth * 0.7f + cycleU * span
    val cy = h * yFraction

    // Smooth fade as cloud enters or exits card edges so wrapping is invisible
    val edgeFade = when {
        cycleU < 0.14f -> (cycleU / 0.14f)
        cycleU > 0.86f -> ((1f - cycleU) / 0.14f)
        else -> 1f
    }.coerceIn(0f, 1f)
    val a = baseAlpha * edgeFade
    if (a <= 0.01f) return

    // Sun-proximity rim-light boost: clouds glow brightly near the sun!
    val distNorm = (abs(cx - sunPos.x) / w).coerceIn(0f, 1f)
    val rimBoost = (1f - distNorm) * 0.35f
    val sunIsBelow = sunPos.y > cy

    // Soft atmospheric base shadow mist so the cloud sits naturally in the sky
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                (if (sunIsBelow) litColor else shadowColor).copy(alpha = a * (0.44f + rimBoost * 0.5f)),
                (if (sunIsBelow) litColor else shadowColor).copy(alpha = a * 0.18f),
                Color.Transparent
            ),
            center = Offset(cx, cy + cloudHeight * 0.14f),
            radius = cloudWidth * 0.56f
        ),
        topLeft = Offset(cx - cloudWidth * 0.56f, cy - cloudHeight * 0.18f),
        size = Size(cloudWidth * 1.12f, cloudHeight * 0.68f)
    )

    // Layered organic volumetric cumulus puffs using soft radial falloff (zero hard oval seams)
    val puffs = if (seed % 2 == 0) {
        listOf(
            Triple(-0.36f, 0.10f, 0.72f),
            Triple(-0.22f, -0.06f, 0.90f),
            Triple(-0.08f, -0.20f, 1.06f),
            Triple(0.08f, -0.24f, 1.14f),
            Triple(0.24f, -0.08f, 0.92f),
            Triple(0.38f, 0.11f, 0.66f)
        )
    } else {
        listOf(
            Triple(-0.37f, 0.11f, 0.66f),
            Triple(-0.22f, -0.04f, 0.88f),
            Triple(-0.04f, -0.22f, 1.12f),
            Triple(0.12f, -0.18f, 1.02f),
            Triple(0.26f, -0.05f, 0.86f),
            Triple(0.39f, 0.10f, 0.64f)
        )
    }

    // Pass 1: Soft shaded cloud body
    puffs.forEach { (xOff, yOff, s) ->
        val px = cx + xOff * cloudWidth
        val py = cy + yOff * cloudHeight + cloudHeight * 0.08f
        val r = cloudHeight * 1.28f * s
        val bodyCol = if (sunIsBelow) litColor.copy(alpha = a * (0.48f + rimBoost * 0.4f))
            else shadowColor.copy(alpha = a * 0.42f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(bodyCol, bodyCol.copy(alpha = bodyCol.alpha * 0.35f), Color.Transparent),
                center = Offset(px, py),
                radius = r
            ),
            radius = r,
            center = Offset(px, py)
        )
    }

    // Pass 2: Bright sculpted sunlit billowing crowns biased toward the sun direction
    val lightBiasX = ((sunPos.x - cx) / w).coerceIn(-1f, 1f) * cloudHeight * 0.24f
    puffs.forEach { (xOff, yOff, s) ->
        val px = cx + xOff * cloudWidth + lightBiasX
        val py = cy + yOff * cloudHeight - cloudHeight * (if (sunIsBelow) -0.06f else 0.10f)
        val r = cloudHeight * 1.06f * s
        val crownCol = litColor.copy(alpha = a * (0.58f + rimBoost * 0.55f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(crownCol, crownCol.copy(alpha = crownCol.alpha * 0.32f), Color.Transparent),
                center = Offset(px, py),
                radius = r
            ),
            radius = r,
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawRealisticHorizonLandscape(
    prayer: PrayerName,
    sunPos: Offset,
    horizonGlow: Color,
    accentPrimary: Color,
    isRtl: Boolean,
    drift: Float
) {
    val w = size.width
    val h = size.height

    val (farColor, midColor, frontColor) = when (prayer) {
        PrayerName.FAJR -> Triple(
            Color(0xFF1A2E5C).copy(alpha = 0.54f),
            Color(0xFF0E1D3F).copy(alpha = 0.68f),
            Color(0xFF060E24).copy(alpha = 0.80f)
        )
        PrayerName.SUNRISE -> Triple(
            Color(0xFF6B3552).copy(alpha = 0.44f),
            Color(0xFF42213B).copy(alpha = 0.62f),
            Color(0xFF231124).copy(alpha = 0.76f)
        )
        PrayerName.DHUHR -> Triple(
            Color(0xFF1B6E78).copy(alpha = 0.34f),
            Color(0xFF0B4B4A).copy(alpha = 0.50f),
            Color(0xFF052A28).copy(alpha = 0.64f)
        )
        PrayerName.ASR -> Triple(
            Color(0xFF6B4C24).copy(alpha = 0.38f),
            Color(0xFF3E2A12).copy(alpha = 0.56f),
            Color(0xFF211608).copy(alpha = 0.72f)
        )
        PrayerName.MAGHRIB -> Triple(
            Color(0xFF541C32).copy(alpha = 0.48f),
            Color(0xFF2E0F1E).copy(alpha = 0.66f),
            Color(0xFF180710).copy(alpha = 0.80f)
        )
        PrayerName.ISHA -> Triple(
            Color(0xFF14264A).copy(alpha = 0.52f),
            Color(0xFF0A162E).copy(alpha = 0.68f),
            Color(0xFF040A18).copy(alpha = 0.82f)
        )
    }

    // 1. Far misty mountain range (aerial perspective fades it into the sky haze & physically eclipses rising/setting sun!)
    val farRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.84f)
        cubicTo(w * 0.16f, h * 0.74f, w * 0.30f, h * 0.83f, w * 0.44f, h * 0.78f)
        cubicTo(w * 0.58f, h * 0.73f, w * 0.74f, h * 0.82f, w * 0.88f, h * 0.77f)
        cubicTo(w * 0.94f, h * 0.75f, w * 0.98f, h * 0.78f, w, h * 0.79f)
        lineTo(w, h)
        close()
    }
    drawPath(farRidge, color = farColor)

    // Physical ridge-crest rim-burn spill when the sun peeks over or sinks behind the mountain edge
    if (prayer == PrayerName.SUNRISE || prayer == PrayerName.MAGHRIB) {
        val spillColor = if (prayer == PrayerName.MAGHRIB) Color(0xFFFFA04A) else Color(0xFFFFD08E)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF0C8).copy(alpha = 0.42f),
                    spillColor.copy(alpha = 0.24f),
                    Color.Transparent
                ),
                center = Offset(sunPos.x, h * 0.79f),
                radius = w * 0.24f
            ),
            radius = w * 0.24f,
            center = Offset(sunPos.x, h * 0.79f)
        )
        drawPath(
            path = farRidge,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    ((sunPos.x / w) - 0.18f).coerceIn(0.04f, 0.80f) to spillColor.copy(alpha = 0.12f),
                    (sunPos.x / w).coerceIn(0.10f, 0.90f) to Color(0xFFFFF2C4).copy(alpha = 0.62f),
                    ((sunPos.x / w) + 0.18f).coerceIn(0.20f, 0.96f) to spillColor.copy(alpha = 0.12f),
                    1.0f to Color.Transparent
                )
            ),
            style = Stroke(width = 1.25.dp.toPx())
        )
    }

    // 2. Soft glowing valley mist ribbon separating far mountains from closer dunes
    val mistShift = sin((drift * 0.45f).toDouble()).toFloat() * w * 0.04f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                horizonGlow.copy(alpha = if (prayer == PrayerName.ISHA || prayer == PrayerName.FAJR) 0.10f else 0.22f),
                Color.Transparent
            ),
            startY = h * 0.73f,
            endY = h * 0.91f
        ),
        topLeft = Offset(mistShift - w * 0.04f, h * 0.73f),
        size = Size(w * 1.08f, h * 0.18f)
    )

    // 3. Delicate distant minimalist Mosque dome & slender minaret silhouette tucked cleanly in the open corridor
    val mosqueX = w * (if (isRtl) 0.575f else 0.425f)
    val mosqueBaseY = h * 0.875f
    drawDistantMosqueSilhouette(
        centerX = mosqueX,
        baseY = mosqueBaseY,
        color = midColor.copy(alpha = (midColor.alpha + 0.18f).coerceAtMost(0.92f)),
        rimColor = accentPrimary.copy(alpha = if (prayer == PrayerName.DHUHR) 0.18f else 0.26f),
        isIlluminated = prayer == PrayerName.FAJR || prayer == PrayerName.MAGHRIB || prayer == PrayerName.ISHA,
        drift = drift
    )

    // 4. Mid rolling ridge with directional sunlit rim-light peaking directly beneath the sun!
    val midRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.88f)
        cubicTo(w * 0.22f, h * 0.80f, w * 0.36f, h * 0.90f, w * 0.55f, h * 0.85f)
        cubicTo(w * 0.74f, h * 0.80f, w * 0.88f, h * 0.89f, w, h * 0.84f)
        lineTo(w, h)
        close()
    }
    drawPath(midRidge, color = midColor)

    val rimCenter = (sunPos.x / w).coerceIn(0.2f, 0.8f)
    drawPath(
        path = midRidge,
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                (rimCenter - 0.22f).coerceAtLeast(0.05f) to accentPrimary.copy(alpha = 0.08f),
                rimCenter to Color(0xFFFFF4D2).copy(alpha = if (prayer == PrayerName.ISHA || prayer == PrayerName.FAJR) 0.16f else 0.36f),
                (rimCenter + 0.22f).coerceAtMost(0.95f) to accentPrimary.copy(alpha = 0.08f),
                1.0f to Color.Transparent
            )
        ),
        style = Stroke(width = 1.05.dp.toPx())
    )

    // 5. Foreground grounding dune silhouette
    val frontRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.935f)
        cubicTo(w * 0.18f, h * 0.89f, w * 0.42f, h * 0.96f, w * 0.64f, h * 0.905f)
        cubicTo(w * 0.82f, h * 0.87f, w * 0.92f, h * 0.93f, w, h * 0.915f)
        lineTo(w, h)
        close()
    }
    drawPath(frontRidge, color = frontColor)

    // 6. Distant warm golden lights shimmering softly along the lower dusk/night horizon
    if (prayer == PrayerName.FAJR || prayer == PrayerName.MAGHRIB || prayer == PrayerName.ISHA) {
        val lights = listOf(0.46f to 0.912f, 0.49f to 0.918f, 0.53f to 0.914f, 0.59f to 0.908f, 0.62f to 0.916f)
        lights.forEachIndexed { idx, (lx, ly) ->
            val twinkle = 0.35f + 0.65f * ((sin((drift * 2.2f + idx * 1.7f).toDouble()).toFloat() + 1f) * 0.5f)
            drawCircle(
                color = Color(0xFFFFD88F).copy(alpha = 0.45f * twinkle),
                radius = 1.15.dp.toPx(),
                center = Offset(w * lx, h * ly)
            )
        }
    }
    // 7. Calm shimmering water/marble reflection strip along the lower edge reflecting sky, sun/moon pillar, & mosque lights
    drawShimmeringWaterReflection(
        prayer = prayer,
        sunPos = sunPos,
        mosqueX = mosqueX,
        horizonGlow = horizonGlow,
        drift = drift
    )
}

private fun DrawScope.drawDistantMosqueSilhouette(
    centerX: Float,
    baseY: Float,
    color: Color,
    rimColor: Color,
    isIlluminated: Boolean = false,
    lightIntensity: Float = if (isIlluminated) 1f else 0f,
    adhanGlow: Float = 0f,
    drift: Float = 0f
) {
    val domeW = 14.dp.toPx()
    val domeH = 8.5.dp.toPx()
    val baseW = 18.dp.toPx()
    val baseH = 9.dp.toPx()
    val domeTopY = baseY - baseH * 0.35f - domeH * 1.12f

    // Sacred Adhan light halo rising softly behind the mosque dome during the Adhan window
    if (adhanGlow > 0.01f) {
        drawAdhanSanctuaryAura(
            centerX = centerX,
            domeTopY = domeTopY,
            baseY = baseY,
            domeW = domeW,
            drift = drift,
            intensity = adhanGlow
        )
    }

    // Base sanctuary block
    drawRect(
        color = color,
        topLeft = Offset(centerX - baseW * 0.5f, baseY - baseH * 0.4f),
        size = Size(baseW, baseH)
    )
    // Graceful pointed Islamic dome
    val domePath = Path().apply {
        moveTo(centerX - domeW * 0.5f, baseY - baseH * 0.35f)
        cubicTo(
            centerX - domeW * 0.5f, baseY - baseH * 0.35f - domeH * 0.72f,
            centerX - domeW * 0.14f, baseY - baseH * 0.35f - domeH * 0.96f,
            centerX, domeTopY
        )
        cubicTo(
            centerX + domeW * 0.14f, baseY - baseH * 0.35f - domeH * 0.96f,
            centerX + domeW * 0.5f, baseY - baseH * 0.35f - domeH * 0.72f,
            centerX + domeW * 0.5f, baseY - baseH * 0.35f
        )
        close()
    }
    drawPath(domePath, color = color)
    val effectiveRimColor = if (adhanGlow > 0.01f) {
        androidx.compose.ui.graphics.lerp(
            rimColor,
            Color(0xFFFFE6A3).copy(alpha = 0.88f),
            adhanGlow.coerceIn(0f, 1f)
        )
    } else {
        rimColor
    }
    drawPath(
        domePath,
        color = effectiveRimColor,
        style = Stroke(width = (0.6f + adhanGlow.coerceIn(0f, 1f) * 0.55f).dp.toPx())
    )

    // Slender spire finial atop dome
    drawLine(
        color = effectiveRimColor.copy(alpha = (effectiveRimColor.alpha * 1.4f).coerceAtMost(0.92f)),
        start = Offset(centerX, domeTopY),
        end = Offset(centerX, baseY - baseH * 0.35f - domeH * 1.40f),
        strokeWidth = (0.75f + adhanGlow.coerceIn(0f, 1f) * 0.35f).dp.toPx(),
        cap = StrokeCap.Round
    )

    // Twin slender distant minarets flanking the dome
    val minaretOffsets = listOf(-10.5.dp.toPx() to 17.dp.toPx(), 11.dp.toPx() to 15.dp.toPx())
    minaretOffsets.forEach { (mxOff, mH) ->
        val mx = centerX + mxOff
        val mw = 2.0.dp.toPx()
        drawRect(
            color = color,
            topLeft = Offset(mx - mw * 0.5f, baseY - mH),
            size = Size(mw, mH + 4.dp.toPx())
        )
        drawLine(
            color = color,
            start = Offset(mx, baseY - mH),
            end = Offset(mx, baseY - mH - 3.6.dp.toPx()),
            strokeWidth = 0.9.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    if (lightIntensity > 0.01f) {
        drawIlluminatedMosqueLights(
            centerX = centerX,
            baseY = baseY,
            baseW = baseW,
            baseH = baseH,
            minaretOffsets = minaretOffsets,
            drift = drift,
            intensity = lightIntensity
        )
    }
}

private fun DrawScope.drawGlidingHorizonBirds(
    ambientOrbit: Float,
    birdColor: Color,
    isRtl: Boolean
) {
    val w = size.width
    val h = size.height
    val u = (ambientOrbit / (2.0 * PI)).toFloat().coerceIn(0f, 1f)
    val edgeFade = sin(u * PI.toDouble()).toFloat().coerceIn(0f, 1f) * 0.74f
    if (edgeFade <= 0.04f) return

    val dir = if (isRtl) -1f else 1f
    val baseStart = if (isRtl) 0.76f else 0.24f
    val specs = listOf(
        Triple(0f, 0.56f, 5.4.dp.toPx()),
        Triple(-0.048f, 0.525f, 4.2.dp.toPx()),
        Triple(-0.088f, 0.585f, 3.6.dp.toPx()),
        Triple(-0.13f, 0.542f, 2.9.dp.toPx())
    )
    specs.forEachIndexed { idx, (lag, yFrac, span) ->
        val bx = w * (baseStart + dir * (u * 0.52f + lag))
        val flap = sin((ambientOrbit * 5.2f + idx * 1.4f).toDouble()).toFloat() * span * 0.36f
        val by = h * yFrac + sin((ambientOrbit * 2.0f + idx).toDouble()).toFloat() * 3.dp.toPx()
        val birdPath = Path().apply {
            moveTo(bx - span, by + flap)
            quadraticTo(bx - span * 0.45f, by - span * 0.46f, bx, by)
            quadraticTo(bx + span * 0.45f, by - span * 0.46f, bx + span, by + flap)
        }
        drawPath(
            path = birdPath,
            color = birdColor.copy(alpha = edgeFade * (if (idx == 3) 0.72f else 1f)),
            style = Stroke(width = (if (idx == 0) 1.25.dp else 1.0.dp).toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Renders a photorealistic deep-night starfield strictly BEHIND drifting clouds & horizon hills:
 * - Layered diagonal Milky Way galactic band with subtle warm & cool dust clouds
 * - 42 multi-depth stars (fine background star-dust, crisp mid stars, 4 bright flared zenith stars)
 * - Authentic spectral tinting (O/B blue-white, A pure pearl, G/K warm amber-gold)
 * - Natural asymmetric atmospheric scintillation (twinkling)
 * - Occasional shooting star with luminous ionization head & tapered tail
 * - On Maghrib, shows only subtle high-zenith first evening stars (authentic dusk!)
 */
internal fun DrawScope.drawLivingNightStarfield(
    visibility: Float,
    ambientOrbit: Float,
    moonIllumination: Float,
    moonVisible: Boolean,
    isTwilightOnly: Boolean,
    animateMotion: Boolean,
    milkyWayStrength: Float = if (isTwilightOnly) 0f else visibility
) {
    val vis = visibility.coerceIn(0f, 1f)
    if (vis <= 0.01f) return
    val w = size.width
    val h = size.height
    val mwVis = milkyWayStrength.coerceIn(0f, 1f)

    // 1. Multi-layer diagonal Milky Way galactic band & subtle dusty nebula core (smooth continuous fade!)
    if (mwVis > 0.01f) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF7CA6F5).copy(alpha = 0.075f * mwVis),
                    Color(0xFFDDE7FF).copy(alpha = 0.055f * mwVis),
                    Color(0xFFB5A4E8).copy(alpha = 0.045f * mwVis),
                    Color.Transparent
                ),
                start = Offset(w * 0.08f, h * 0.00f),
                end = Offset(w * 0.92f, h * 0.78f)
            )
        )
        // Soft concentrated galactic dust puffs along the Milky Way diagonal
        val dustKnots = listOf(
            Triple(0.28f, 0.16f, 0.19f),
            Triple(0.49f, 0.34f, 0.22f),
            Triple(0.68f, 0.50f, 0.18f)
        )
        dustKnots.forEachIndexed { idx, (dx, dy, dr) ->
            val dustTint = if (idx == 1) Color(0xFFFFEAD2) else Color(0xFFA8C9FF)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(dustTint.copy(alpha = 0.06f * mwVis), Color.Transparent),
                    center = Offset(w * dx, h * dy),
                    radius = w * dr
                ),
                radius = w * dr,
                center = Offset(w * dx, h * dy)
            )
        }
    }

    // 2. 42 carefully distributed multi-depth stars (fine dust pinpoints + crisp mid stars + 4 bright beacons)
    // Triple: (xFrac, yFrac, baseSizeDp)
    val stars = listOf(
        // Fine deep-space background dust pinpoints
        Triple(0.05f, 0.09f, 0.65f), Triple(0.12f, 0.19f, 0.70f), Triple(0.18f, 0.14f, 0.60f),
        Triple(0.25f, 0.24f, 0.72f), Triple(0.32f, 0.07f, 0.65f), Triple(0.39f, 0.22f, 0.68f),
        Triple(0.45f, 0.16f, 0.60f), Triple(0.52f, 0.24f, 0.70f), Triple(0.58f, 0.09f, 0.62f),
        Triple(0.64f, 0.28f, 0.72f), Triple(0.70f, 0.20f, 0.60f), Triple(0.77f, 0.12f, 0.68f),
        Triple(0.84f, 0.24f, 0.65f), Triple(0.90f, 0.14f, 0.72f), Triple(0.96f, 0.28f, 0.62f),
        // Crisp mid-field stars
        Triple(0.09f, 0.34f, 1.05f), Triple(0.21f, 0.36f, 1.20f), Triple(0.34f, 0.31f, 0.95f),
        Triple(0.42f, 0.38f, 1.15f), Triple(0.51f, 0.13f, 1.35f), Triple(0.57f, 0.32f, 1.00f),
        Triple(0.66f, 0.14f, 1.28f), Triple(0.74f, 0.36f, 1.10f), Triple(0.82f, 0.34f, 0.95f),
        Triple(0.93f, 0.42f, 1.12f), Triple(0.14f, 0.48f, 0.95f), Triple(0.27f, 0.46f, 1.18f),
        Triple(0.39f, 0.52f, 1.02f), Triple(0.49f, 0.47f, 1.25f), Triple(0.61f, 0.45f, 0.98f),
        Triple(0.72f, 0.49f, 1.16f), Triple(0.85f, 0.48f, 0.92f), Triple(0.17f, 0.62f, 0.90f),
        Triple(0.31f, 0.66f, 1.05f), Triple(0.46f, 0.63f, 0.88f), Triple(0.60f, 0.60f, 1.02f),
        Triple(0.76f, 0.63f, 0.92f), Triple(0.89f, 0.61f, 0.85f),
        // 4 Brightest real-sky beacon stars (soft atmospheric halo + delicate 4-point diffraction flares)
        Triple(0.29f, 0.14f, 1.95f), // 38
        Triple(0.61f, 0.17f, 2.05f), // 39
        Triple(0.86f, 0.10f, 1.85f), // 40
        Triple(0.44f, 0.56f, 1.72f)  // 41
    )

    val moonDim = if (moonVisible) (1f - moonIllumination * 0.22f).coerceIn(0.76f, 1f) else 1f
    val spectralColors = listOf(
        Color(0xFFFFFBF0), // pearl white
        Color(0xFFCFE6FF), // ice blue (B-class star)
        Color(0xFFFFE7BA), // warm champagne gold (K-class star)
        Color(0xFFFFFFFF), // crisp pure white (A-class star)
        Color(0xFFE3ECFF)  // pale sapphire tint
    )

    stars.forEachIndexed { idx, (sx, sy, sizeDp) ->
        // Smooth altitude reveal: highest zenith stars appear FIRST at dusk, horizon stars emerge later
        val altitudeGate = if (mwVis > 0.5f) {
            1f
        } else {
            val revealFloor = sy * 0.85f
            RealTimeSolarSkyEngine.smoothstep(revealFloor, (revealFloor + 0.32f).coerceAtMost(1f), vis)
        }
        if (altitudeGate <= 0.01f) return@forEachIndexed
        val isBright = idx >= 38
        val isDust = idx < 15
        val phase = ambientOrbit * (1.35f + (idx % 5) * 0.38f) + idx * 1.49f
        val tw = if (animateMotion) {
            val base = if (isDust) 0.45f else 0.34f
            base + (1f - base) * ((sin(phase.toDouble()).toFloat() + 1f) * 0.5f)
        } else {
            0.80f
        }
        // Atmospheric extinction dims stars subtly closer to the horizon haze
        val horizonExtinction = (1f - ((sy - 0.52f).coerceAtLeast(0f) / 0.36f) * 0.42f).coerceIn(0.55f, 1f)
        val peakAlpha = when {
            isBright -> 0.98f
            isDust -> 0.58f
            else -> 0.82f
        }
        val starAlpha = (tw * peakAlpha * moonDim * altitudeGate * horizonExtinction * vis).coerceIn(0f, 0.98f)
        val starR = sizeDp.dp.toPx()
        val starCenter = Offset(w * sx, h * sy)
        val starColor = spectralColors[idx % spectralColors.size]

        if (isBright) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(starColor.copy(alpha = starAlpha * 0.44f), Color.Transparent),
                    center = starCenter,
                    radius = starR * 4.5f
                ),
                radius = starR * 4.5f,
                center = starCenter
            )
        }

        drawCircle(
            color = starColor.copy(alpha = starAlpha),
            radius = starR,
            center = starCenter
        )

        if (isBright && (!isTwilightOnly || sy < 0.24f)) {
            val flareLen = starR * (3.0f + tw * 1.6f)
            val flareStroke = 0.72.dp.toPx()
            val flareColor = starColor.copy(alpha = starAlpha * 0.68f)
            drawLine(
                color = flareColor,
                start = Offset(starCenter.x - flareLen, starCenter.y),
                end = Offset(starCenter.x + flareLen, starCenter.y),
                strokeWidth = flareStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = flareColor,
                start = Offset(starCenter.x, starCenter.y - flareLen),
                end = Offset(starCenter.x, starCenter.y + flareLen),
                strokeWidth = flareStroke,
                cap = StrokeCap.Round
            )
        }
    }

    // 3. Delicate occasional shooting star gliding smoothly across the upper night sky
    if (!isTwilightOnly && animateMotion) {
        val cycleNorm = ((ambientOrbit / (2.0 * PI)) % 1.0).toFloat().let { if (it < 0f) it + 1f else it }
        if (cycleNorm in 0.14f..0.30f) {
            val u = ((cycleNorm - 0.14f) / 0.16f).coerceIn(0f, 1f)
            val meteorAlpha = (sin(u * PI.toDouble()).toFloat() * 0.82f * vis).coerceIn(0f, 0.82f)
            val headX = w * (0.82f - u * 0.46f)
            val headY = h * (0.09f + u * 0.25f)
            val tailX = headX + 42.dp.toPx()
            val tailY = headY - 23.dp.toPx()
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFCF2).copy(alpha = meteorAlpha), Color(0xFFB3D6FF).copy(alpha = meteorAlpha * 0.35f), Color.Transparent),
                    start = Offset(headX, headY),
                    end = Offset(tailX, tailY)
                ),
                start = Offset(headX, headY),
                end = Offset(tailX, tailY),
                strokeWidth = 1.55.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = meteorAlpha), Color(0xFFCCE3FF).copy(alpha = meteorAlpha * 0.45f), Color.Transparent),
                    center = Offset(headX, headY),
                    radius = 5.5.dp.toPx()
                ),
                radius = 5.5.dp.toPx(),
                center = Offset(headX, headY)
            )
            drawCircle(
                color = Color.White.copy(alpha = meteorAlpha),
                radius = 1.8.dp.toPx(),
                center = Offset(headX, headY)
            )
        }
    }
}

/**
 * Synchronized deterministic thunderstorm strike state shared by both the GPU sky shader
 * (internal cloud sheet-lightning + water mirror flash) and Canvas overlay (jagged branching bolts).
 *
 * Strictly inactive (flashIntensity = 0f) when stormIntensity <= 0.01f.
 */
internal data class ThunderStrikeState(
    val flashIntensity: Float = 0f,
    val boltAlpha: Float = 0f,
    val strikeXNorm: Float = 0.45f,
    val strikeSeed: Int = 0
)

private fun strikeHash(n: Int): Float {
    val s = sin(n * 127.1 + 311.7) * 43758.5453123
    return (s - floor(s)).toFloat()
}

internal fun computeThunderStrikeState(
    timeSeconds: Float,
    stormIntensity: Float
): ThunderStrikeState {
    if (stormIntensity <= 0.01f || timeSeconds.isNaN()) return ThunderStrikeState()
    // Irregular organic storm cycle (~5.6s base window, strikes shift position & timing per cycle)
    val cycleLen = 5.6f
    val tSafe = timeSeconds.coerceAtLeast(0f)
    val cycleIdx = floor((tSafe / cycleLen).toDouble()).toInt()
    val localT = tSafe - cycleIdx * cycleLen

    val hX = strikeHash(cycleIdx * 17 + 3)
    val hDelay = strikeHash(cycleIdx * 29 + 7)
    // Strike occurs inside [1.0s .. 2.8s] of each cycle, keeping realistic calm suspense between flashes
    val strikeOffset = 1.0f + hDelay * 1.8f
    val dt = localT - strikeOffset
    // Keep lightning strictly in natural scenic sky band away from extreme edges
    val strikeX = 0.16f + hX * 0.68f

    if (dt < 0f || dt > 0.68f) {
        return ThunderStrikeState(
            flashIntensity = 0f,
            boltAlpha = 0f,
            strikeXNorm = strikeX,
            strikeSeed = cycleIdx
        )
    }

    // Authentic double-strike flicker: sharp initial discharge + rapid secondary restrike + exponential decay
    val mainFlash = exp((-dt * 11.5f).toDouble()).toFloat() * (if (dt < 0.03f) dt / 0.03f else 1f)
    val dt2 = dt - 0.145f
    val restrike = if (dt2 >= 0f) {
        exp((-dt2 * 13.0f).toDouble()).toFloat() * (if (dt2 < 0.02f) dt2 / 0.02f else 1f) * 0.82f
    } else 0f
    val rawFlash = maxOf(mainFlash, restrike).coerceIn(0f, 1f)

    // Crisp bolt silhouette is sharpest during the two peak leader strokes
    val boltMain = if (dt in 0f..0.11f) (1f - dt / 0.11f).coerceIn(0f, 1f) else 0f
    val boltSecond = if (dt2 in 0f..0.16f) (1f - dt2 / 0.16f).coerceIn(0f, 1f) * 0.90f else 0f
    val boltAlpha = (maxOf(boltMain, boltSecond) * stormIntensity.coerceIn(0f, 1f)).coerceIn(0f, 1f)

    return ThunderStrikeState(
        flashIntensity = (rawFlash * stormIntensity.coerceIn(0f, 1f)).coerceIn(0f, 1f),
        boltAlpha = boltAlpha,
        strikeXNorm = strikeX,
        strikeSeed = cycleIdx
    )
}

/**
 * Draws a jagged multi-branching procedural lightning bolt descending from the storm cloud deck
 * with an origin bloom inside the clouds, layered atmospheric glow halo, and crisp ice-white core.
 */
private fun DrawScope.drawProceduralLightningBolt(
    strike: ThunderStrikeState,
    w: Float,
    h: Float
) {
    val alpha = strike.boltAlpha
    if (alpha <= 0.02f) return

    val seed = strike.strikeSeed
    val startX = w * strike.strikeXNorm
    val startY = h * (0.14f + strikeHash(seed * 41 + 11) * 0.08f)
    val endY = h * 0.84f
    val segments = 11
    val dy = (endY - startY) / segments
    val jitterScale = w * 0.042f

    val trunkPoints = ArrayList<Offset>(segments + 1)
    var curX = startX
    trunkPoints.add(Offset(curX, startY))
    for (i in 1..segments) {
        val frac = i.toFloat() / segments
        val lateral = (strikeHash(seed * 131 + i * 19) - 0.5f) * 2f * jitterScale * (0.65f + 0.35f * (1f - frac))
        curX = (curX + lateral).coerceIn(w * 0.08f, w * 0.92f)
        val curY = startY + i * dy
        trunkPoints.add(Offset(curX, curY))
    }

    val trunkPath = Path().apply {
        moveTo(trunkPoints[0].x, trunkPoints[0].y)
        for (i in 1 until trunkPoints.size) {
            lineTo(trunkPoints[i].x, trunkPoints[i].y)
        }
    }

    // Origin luminous scatter nestled inside the storm cloud belly
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFF3F8FF).copy(alpha = 0.72f * alpha),
                Color(0xFF9AC2FF).copy(alpha = 0.36f * alpha),
                Color.Transparent
            ),
            center = Offset(startX, startY),
            radius = w * 0.14f
        ),
        radius = w * 0.14f,
        center = Offset(startX, startY)
    )

    // Side branches splitting naturally off upper/middle trunk nodes
    val branchIndices = intArrayOf(2, 4, 7)
    branchIndices.forEachIndexed { bIdx, nodeIdx ->
        if (nodeIdx >= trunkPoints.size - 1) return@forEachIndexed
        val branchSeed = seed * 97 + bIdx * 53 + 17
        val origin = trunkPoints[nodeIdx]
        val dir = if (strikeHash(branchSeed) >= 0.5f) 1f else -1f
        val bSteps = 4 + (bIdx % 2)
        val bPath = Path().apply {
            moveTo(origin.x, origin.y)
            var bx = origin.x
            var by = origin.y
            for (s in 1..bSteps) {
                bx += dir * (w * 0.015f + strikeHash(branchSeed + s * 11) * w * 0.022f)
                by += dy * (0.68f + strikeHash(branchSeed + s * 23) * 0.42f)
                lineTo(bx, by)
            }
        }
        drawPath(
            path = bPath,
            color = Color(0xFF88B4FF).copy(alpha = 0.34f * alpha),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = bPath,
            color = Color(0xFFECF5FF).copy(alpha = 0.78f * alpha),
            style = Stroke(width = 0.95.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Layered main lightning bolt: wide violet-blue glow -> electric cyan halo -> incandescent white core
    drawPath(
        path = trunkPath,
        color = Color(0xFF7CA7FF).copy(alpha = 0.24f * alpha),
        style = Stroke(width = 9.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = trunkPath,
        color = Color(0xFFBBD8FF).copy(alpha = 0.56f * alpha),
        style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = trunkPath,
        color = Color(0xFFFAFDFF).copy(alpha = 0.96f * alpha),
        style = Stroke(width = 1.45.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Subtle localized electric shimmer on the water directly beneath the bolt
    val waterTopY = h * 0.892f
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFD6E8FF).copy(alpha = 0.26f * alpha),
                Color.Transparent
            ),
            center = Offset(trunkPoints.last().x, waterTopY + h * 0.04f),
            radius = w * 0.22f
        ),
        topLeft = Offset(0f, waterTopY),
        size = Size(w, h - waterTopY)
    )
}

/**
 * Renders live weather atmosphere strictly inside the Canvas draw phase (zero extra recompositions)
 * driven directly by real Open-Meteo WMO conditions for the user's actual coordinates.
 */
internal fun DrawScope.drawLiveWeatherAtmosphere(
    condition: com.example.data.weather.WeatherSkyCondition,
    ambientOrbit: Float,
    animateMotion: Boolean,
    timeSeconds: Float = 0f,
    stormIntensity: Float = 0f,
    strikeState: ThunderStrikeState? = null
) {
    if (condition == com.example.data.weather.WeatherSkyCondition.CLEAR ||
        condition == com.example.data.weather.WeatherSkyCondition.PARTLY_CLOUDY
    ) return

    val w = size.width
    val h = size.height
    val t = if (animateMotion) ambientOrbit else 0f
    val u = ((t / (2.0 * PI)) % 1.0).toFloat().let { if (it < 0f) it + 1f else it }

    // 1. Overcast atmospheric cloud deck for cloudy/rain/storm conditions
    if (condition == com.example.data.weather.WeatherSkyCondition.CLOUDY ||
        condition == com.example.data.weather.WeatherSkyCondition.RAIN ||
        condition == com.example.data.weather.WeatherSkyCondition.DRIZZLE ||
        condition == com.example.data.weather.WeatherSkyCondition.STORM
    ) {
        val overcastAlpha = when (condition) {
            com.example.data.weather.WeatherSkyCondition.STORM -> 0.48f
            com.example.data.weather.WeatherSkyCondition.RAIN -> 0.34f
            com.example.data.weather.WeatherSkyCondition.CLOUDY -> 0.30f
            else -> 0.20f
        }
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0E1622).copy(alpha = overcastAlpha),
                    Color(0xFF152130).copy(alpha = overcastAlpha * 0.62f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h * 0.66f
            )
        )
    }

    // 2. Soft drifting layered valley fog ribbons
    if (condition == com.example.data.weather.WeatherSkyCondition.FOG) {
        val shift = sin(t.toDouble()).toFloat() * w * 0.06f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFE4ECF2).copy(alpha = 0.24f),
                    Color(0xFFCFDCE6).copy(alpha = 0.30f),
                    Color.Transparent
                ),
                startY = h * 0.34f,
                endY = h * 0.96f
            ),
            topLeft = Offset(shift - w * 0.06f, 0f),
            size = Size(w * 1.12f, h)
        )
        return
    }

    // 3. Synchronized realistic thunderstorm lightning (jagged branching bolts + directional sky flash)
    if (condition == com.example.data.weather.WeatherSkyCondition.STORM && animateMotion) {
        val effectiveStorm = if (stormIntensity > 0.01f) stormIntensity else 0.90f
        val activeStrike = strikeState ?: computeThunderStrikeState(timeSeconds, effectiveStorm)
        if (activeStrike.flashIntensity > 0.01f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE6F1FF).copy(alpha = 0.26f * activeStrike.flashIntensity),
                        Color(0xFFB5D2FF).copy(alpha = 0.11f * activeStrike.flashIntensity),
                        Color.Transparent
                    ),
                    center = Offset(w * activeStrike.strikeXNorm, h * 0.24f),
                    radius = w * 0.85f
                )
            )
        }
        drawProceduralLightningBolt(strike = activeStrike, w = w, h = h)
    }

    // 4. Translucent slanted rain streaks (drizzle / rain / storm)
    if (condition == com.example.data.weather.WeatherSkyCondition.DRIZZLE ||
        condition == com.example.data.weather.WeatherSkyCondition.RAIN ||
        condition == com.example.data.weather.WeatherSkyCondition.STORM
    ) {
        val dropCount = when (condition) {
            com.example.data.weather.WeatherSkyCondition.STORM -> 36
            com.example.data.weather.WeatherSkyCondition.RAIN -> 28
            else -> 16
        }
        val dropLen = when (condition) {
            com.example.data.weather.WeatherSkyCondition.STORM -> 19.dp.toPx()
            com.example.data.weather.WeatherSkyCondition.RAIN -> 14.dp.toPx()
            else -> 9.dp.toPx()
        }
        val dropAlpha = when (condition) {
            com.example.data.weather.WeatherSkyCondition.STORM -> 0.44f
            com.example.data.weather.WeatherSkyCondition.RAIN -> 0.36f
            else -> 0.26f
        }
        val slantX = if (condition == com.example.data.weather.WeatherSkyCondition.STORM) -5.5.dp.toPx() else -3.0.dp.toPx()
        val speedMul = if (condition == com.example.data.weather.WeatherSkyCondition.STORM) 5.0f else 3.5f

        for (i in 0 until dropCount) {
            val seedX = ((i * 73) % 100) / 100f
            val seedY = ((i * 37) % 100) / 100f
            val progress = (seedY + u * speedMul) % 1f
            val startX = w * seedX + progress * slantX * 1.4f
            val startY = -dropLen + progress * (h + dropLen * 2f)
            drawLine(
                color = Color(0xFFDCEEFF).copy(alpha = dropAlpha * (0.6f + 0.4f * (i % 3) / 2f)),
                start = Offset(startX, startY),
                end = Offset(startX + slantX, startY + dropLen),
                strokeWidth = (if (condition == com.example.data.weather.WeatherSkyCondition.DRIZZLE) 0.85.dp else 1.1.dp).toPx(),
                cap = StrokeCap.Round
            )
        }
        // Sliding translucent raindrops & condensation beads clinging to the glass card surface
        drawGlassRaindropsCondensation(
            condition = condition,
            u = u,
            animateMotion = animateMotion
        )
    }

    // 5. Gently swaying depth-layered snowflakes
    if (condition == com.example.data.weather.WeatherSkyCondition.SNOW) {
        val flakeCount = 26
        for (i in 0 until flakeCount) {
            val seedX = ((i * 61) % 100) / 100f
            val seedY = ((i * 41) % 100) / 100f
            val p = (seedY + u * (1.2f + (i % 3) * 0.35f)) % 1f
            val sway = sin((t * 1.6f + i * 1.3f).toDouble()).toFloat() * 7.dp.toPx()
            val fx = w * seedX + sway
            val fy = p * h
            val r = (if (i % 3 == 0) 2.2.dp else if (i % 2 == 0) 1.6.dp else 1.1.dp).toPx()
            drawCircle(
                color = Color.White.copy(alpha = if (i % 3 == 0) 0.78f else 0.52f),
                radius = r,
                center = Offset(fx, fy)
            )
        }
    }
}

