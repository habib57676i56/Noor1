package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp as lerpColor
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.PrayerName
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure, zero-allocation-friendly continuous solar & atmospheric engine.
 *
 * Maps real wall-clock time ([nowMillis]) against the day's real astronomical
 * [DailyPrayerSchedule] onto an unbroken East -> Zenith (Zawal) -> West solar orbit
 * and a wrapped 24-hour atmospheric keyframe curve so that NO color, ray angle,
 * cloud tint, mountain shade, starfield, moon, or sun position ever jumps abruptly
 * when a prayer time boundary enters.
 */
internal data class ContinuousSkyState(
    /** Normalized solar cycle coordinate in [0f, 1f): 0=midnight, 0.18=Fajr, 0.26=Sunrise, 0.50=Dhuhr, 0.66=Asr, 0.78=Maghrib, 0.86=Isha. */
    val cycleT: Float,
    /** Continuous day arc parameter: 0.0=Sunrise (east), 0.5=Dhuhr (zenith), 1.0=Maghrib (west). Can drift just outside [0,1] during twilight. */
    val dayArcT: Float,
    /** Continuous night arc parameter: 0.0=Sunset, 0.5=Solar Midnight, 1.0=Sunrise. */
    val nightArcT: Float,
    /** Continuous solar elevation proxy in [-1f, +1f]: 0 at exact Sunrise/Sunset, +1 at Dhuhr, -1 at Midnight. */
    val solarElevation: Float,
    /** Visibility weights in [0f, 1f]. */
    val sunVisibility: Float,
    val starVisibility: Float,
    val milkyWayAlpha: Float,
    val moonVisibility: Float,
    val twilightWeight: Float,
    val goldenHourWeight: Float,
    val daylightWeight: Float,
    val mosqueLightAlpha: Float,
    val horizonCityLightsAlpha: Float,
    val birdsAlpha: Float,
    val motesAlpha: Float,
    val ridgeSpillAlpha: Float,
    val lowCloudAlpha: Float,
    val valleyMistAlpha: Float,
    val textScrimAlpha: Float,
    val glassSheenAlpha: Float,
    val readingWarmthAlpha: Float,
    /** Hero card atmospheric sky palette. */
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val orbGlow: Color,
    val horizonGlow: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val shadowColor: Color,
    val pillBackdrop: Color,
    val washAlphaTop: Float,
    val washAlphaMid: Float,
    val washAlphaBottom: Float,
    /** Ambient screen backdrop tint. */
    val ambientTop: Color,
    val ambientMid: Color,
    /** Cloud layers. */
    val farCloudShadow: Color,
    val farCloudLit: Color,
    val farCloudAlpha: Float,
    val nearCloudShadow: Color,
    val nearCloudLit: Color,
    val nearCloudAlpha: Float,
    val farCloudYFrac: Float,
    val nearCloudYFrac: Float,
    /** Atmospheric scattering belt & cirrus. */
    val beltTopColor: Color,
    val beltMidColor: Color,
    val beltBotColor: Color,
    val beltAlpha: Float,
    val beltStartYFrac: Float,
    val mieAlpha: Float,
    val cirrusTint: Color,
    /** Sun rays & sun disc. */
    val rayColor: Color,
    val rayLengthFactor: Float,
    val raySpreadDeg: Float,
    val rayAlpha: Float,
    val sunOuterColor: Color,
    val sunMidColor: Color,
    val sunRimColor: Color,
    val sunCoreColor: Color,
    val sunCoreRadiusDp: Float,
    val sunFlattenY: Float,
    /** Landscape ridges & water reflection. */
    val farMountainColor: Color,
    val midMountainColor: Color,
    val frontMountainColor: Color,
    val mosqueRimAlpha: Float,
    val birdColor: Color,
    val moteColor: Color,
    val waterBaseTint: Color,
    val waterPillarColor: Color,
    val waterShimmerFactor: Float,
    val waterMosqueReflectAlpha: Float,
    /** Bottom specular rim bounce. */
    val groundBounceAlpha: Float
) {
    /**
     * Single unbroken sinusoidal East -> Zenith -> West orbital path for the Sun.
     * Guaranteed continuous across Sunrise, Duha, Dhuhr (Zawal), Asr, and Maghrib.
     */
    fun computeSunPosition(
        size: Size,
        isRtl: Boolean,
        waveX: Float = 0f,
        waveY: Float = 0f
    ): Offset {
        val w = size.width
        val h = size.height
        val driftX = waveX * 2.6f
        val driftY = waveY * 1.8f
        val eastDir = if (isRtl) 1f else -1f
        val t = dayArcT.coerceIn(-0.18f, 1.18f)
        val arcSin = sin(PI * t.toDouble()).toFloat()
        return Offset(
            x = w * (0.50f + eastDir * (0.32f - t * 0.64f)) + driftX,
            y = h * (0.695f - arcSin * 0.535f) + driftY
        )
    }

    /**
     * Single unbroken East -> Zenith -> West orbital path for the Moon across the whole night.
     * Guaranteed continuous from Maghrib sunset through Isha & Midnight to Fajr & Sunrise.
     */
    fun computeMoonPosition(
        size: Size,
        isRtl: Boolean,
        waveX: Float = 0f,
        waveY: Float = 0f
    ): Offset {
        val w = size.width
        val h = size.height
        val driftX = waveX * 1.8f
        val driftY = waveY * 1.1f
        val eastDir = if (isRtl) 1f else -1f
        val t = nightArcT.coerceIn(0f, 1f)
        val arcSin = sin(PI * t.toDouble()).toFloat()
        return Offset(
            x = w * (0.50f + eastDir * (0.32f - t * 0.64f)) - driftX,
            y = h * (0.74f - arcSin * 0.51f) - driftY
        )
    }

    /**
     * Smooth ray base angle aiming outward from the sun's current position toward the card center:
     * upward from the horizon at Sunrise/Sunset, downward from the zenith at Dhuhr.
     */
    fun computeRayBaseAngleDeg(isRtl: Boolean): Float {
        val t = dayArcT.coerceIn(0f, 1f)
        val eastDir = if (isRtl) 1f else -1f
        // Vector pointing roughly from sun (on arc) inward/downward toward scene horizon center
        val sunX = 0.50f + eastDir * (0.32f - t * 0.64f)
        val sunY = 0.695f - sin(PI * t.toDouble()).toFloat() * 0.535f
        val targetX = 0.50f
        val targetY = 0.82f
        val dx = targetX - sunX
        val dy = targetY - sunY
        val aimToCenterDeg = (kotlin.math.atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
        // At exact horizon (low sun), fan rays gently upward; smoothly blend toward downward zenith fan
        val upFactor = (1f - RealTimeSolarSkyEngine.smoothstep(0.02f, 0.28f, solarElevation.coerceAtLeast(0f)))
        return RealTimeSolarSkyEngine.lerpFloat(aimToCenterDeg, -90f, upFactor * 0.85f)
    }

    /**
     * Smooth sky-harmony override preserving the classic Emerald & Gold card when toggled OFF.
     */
    fun withEmeraldFallback(): ContinuousSkyState = copy(
        skyTop = Color(0xFF06281F),
        skyMid = Color(0xFF0B4131),
        skyBottom = Color(0xFF041913),
        orbGlow = Color(0xFF1F9D75),
        horizonGlow = Color(0xFF147255),
        accentPrimary = Color(0xFFF6D373),
        accentSecondary = Color(0xFF28B589),
        shadowColor = Color(0xFF05241B),
        pillBackdrop = Color(0xFF06241B),
        washAlphaTop = 0.42f,
        washAlphaMid = 0.32f,
        washAlphaBottom = 0.44f,
        textScrimAlpha = 0.18f,
        glassSheenAlpha = 0.10f
    )
}

internal object RealTimeSolarSkyEngine {

    private const val ONE_DAY_MS = 86_400_000L

    // Canonical cycle anchors (wrapped cleanly so 0.0 == 1.0 == Solar Midnight)
    private const val T_MIDNIGHT = 0.00f
    private const val T_FAJR = 0.18f
    private const val T_SUNRISE = 0.26f
    private const val T_MORNING = 0.36f
    private const val T_DHUHR = 0.50f
    private const val T_ASR = 0.66f
    private const val T_MAGHRIB = 0.78f
    private const val T_ISHA = 0.86f

    private val KEYFRAMES: List<ContinuousSkyState> by lazy {
        val midnight = ContinuousSkyState(
            cycleT = T_MIDNIGHT,
            dayArcT = -0.18f,
            nightArcT = 0.50f,
            solarElevation = -1.0f,
            sunVisibility = 0f,
            starVisibility = 1.0f,
            milkyWayAlpha = 0.56f,
            moonVisibility = 1.0f,
            twilightWeight = 0f,
            goldenHourWeight = 0f,
            daylightWeight = 0f,
            mosqueLightAlpha = 1.0f,
            horizonCityLightsAlpha = 1.0f,
            birdsAlpha = 0f,
            motesAlpha = 0f,
            ridgeSpillAlpha = 0f,
            lowCloudAlpha = 0f,
            valleyMistAlpha = 0.05f,
            textScrimAlpha = 0.16f,
            glassSheenAlpha = 0.08f,
            readingWarmthAlpha = 0.075f,
            skyTop = Color(0xFF020616),
            skyMid = Color(0xFF07112B),
            skyBottom = Color(0xFF051526),
            orbGlow = Color(0xFF8AB8F0),
            horizonGlow = Color(0xFF1A3F68),
            accentPrimary = Color(0xFFF6E3A6),
            accentSecondary = Color(0xFF69C9C9),
            shadowColor = Color(0xFF040C20),
            pillBackdrop = Color(0xFF060F24),
            washAlphaTop = 0.90f,
            washAlphaMid = 0.86f,
            washAlphaBottom = 0.88f,
            ambientTop = Color(0xFF071230),
            ambientMid = Color(0xFF0A2033),
            farCloudShadow = Color(0xFF0E1B3A),
            farCloudLit = Color(0xFF426EA3),
            farCloudAlpha = 0.14f,
            nearCloudShadow = Color(0xFF132245),
            nearCloudLit = Color(0xFF5D92C4),
            nearCloudAlpha = 0.12f,
            farCloudYFrac = 0.44f,
            nearCloudYFrac = 0.62f,
            beltTopColor = Color(0xFF284F8C),
            beltMidColor = Color(0xFF193C59),
            beltBotColor = Color(0xFF153D4D),
            beltAlpha = 0.14f,
            beltStartYFrac = 0.56f,
            mieAlpha = 0f,
            cirrusTint = Color(0xFF80AEE0).copy(alpha = 0.06f),
            rayColor = Color(0xFFAAD2FF),
            rayLengthFactor = 0.55f,
            raySpreadDeg = 115f,
            rayAlpha = 0f,
            sunOuterColor = Color(0xFFFF8F52),
            sunMidColor = Color(0xFFFFBA6E),
            sunRimColor = Color(0xFFFFDF9B),
            sunCoreColor = Color(0xFFFFFAF0),
            sunCoreRadiusDp = 15.0f,
            sunFlattenY = 0.90f,
            farMountainColor = Color(0xFF102042).copy(alpha = 0.52f),
            midMountainColor = Color(0xFF081228).copy(alpha = 0.68f),
            frontMountainColor = Color(0xFF030814).copy(alpha = 0.84f),
            mosqueRimAlpha = 0.24f,
            birdColor = Color(0xFF251020),
            moteColor = Color(0xFFFFF0C8),
            waterBaseTint = Color(0xFF040A1A),
            waterPillarColor = Color(0xFFCDE2FF),
            waterShimmerFactor = 0.72f,
            waterMosqueReflectAlpha = 1.0f,
            groundBounceAlpha = 0f
        )

        val fajr = ContinuousSkyState(
            cycleT = T_FAJR,
            dayArcT = -0.10f,
            nightArcT = 0.84f,
            solarElevation = -0.35f,
            sunVisibility = 0f,
            starVisibility = 0.86f,
            milkyWayAlpha = 0.68f,
            moonVisibility = 0.85f,
            twilightWeight = 0.52f,
            goldenHourWeight = 0f,
            daylightWeight = 0f,
            mosqueLightAlpha = 0.92f,
            horizonCityLightsAlpha = 0.92f,
            birdsAlpha = 0.14f,
            motesAlpha = 0f,
            ridgeSpillAlpha = 0.18f,
            lowCloudAlpha = 0.12f,
            valleyMistAlpha = 0.13f,
            textScrimAlpha = 0.19f,
            glassSheenAlpha = 0.10f,
            readingWarmthAlpha = 0.045f,
            skyTop = Color(0xFF071133),
            skyMid = Color(0xFF16326C),
            skyBottom = Color(0xFF34457B),
            orbGlow = Color(0xFFA0C5FF),
            horizonGlow = Color(0xFF7FA4EE),
            accentPrimary = Color(0xFFF6E3A8),
            accentSecondary = Color(0xFF8CD6FF),
            shadowColor = Color(0xFF0B1C48),
            pillBackdrop = Color(0xFF0A183A),
            washAlphaTop = 0.88f,
            washAlphaMid = 0.82f,
            washAlphaBottom = 0.86f,
            ambientTop = Color(0xFF0A1D4E),
            ambientMid = Color(0xFF1B3261),
            farCloudShadow = Color(0xFF1C2D5A),
            farCloudLit = Color(0xFF7FA6E6),
            farCloudAlpha = 0.22f,
            nearCloudShadow = Color(0xFF253564),
            nearCloudLit = Color(0xFFAEC8FA),
            nearCloudAlpha = 0.18f,
            farCloudYFrac = 0.44f,
            nearCloudYFrac = 0.64f,
            beltTopColor = Color(0xFF4769BC),
            beltMidColor = Color(0xFFD995A8),
            beltBotColor = Color(0xFF7FB2FF),
            beltAlpha = 0.20f,
            beltStartYFrac = 0.45f,
            mieAlpha = 0.08f,
            cirrusTint = Color(0xFFBFE0FF).copy(alpha = 0.10f),
            rayColor = Color(0xFFFFD8BA),
            rayLengthFactor = 0.60f,
            raySpreadDeg = 122f,
            rayAlpha = 0.08f,
            sunOuterColor = Color(0xFFFF7A62),
            sunMidColor = Color(0xFFFFAA78),
            sunRimColor = Color(0xFFFFCFA0),
            sunCoreColor = Color(0xFFFFF4E6),
            sunCoreRadiusDp = 15.0f,
            sunFlattenY = 0.88f,
            farMountainColor = Color(0xFF1E3260).copy(alpha = 0.50f),
            midMountainColor = Color(0xFF112042).copy(alpha = 0.66f),
            frontMountainColor = Color(0xFF081126).copy(alpha = 0.78f),
            mosqueRimAlpha = 0.26f,
            birdColor = Color(0xFF2D1B3B),
            moteColor = Color(0xFFD6E6FF),
            waterBaseTint = Color(0xFF0B1838),
            waterPillarColor = Color(0xFFCDE2FF),
            waterShimmerFactor = 0.80f,
            waterMosqueReflectAlpha = 0.90f,
            groundBounceAlpha = 0.06f
        )

        val sunrise = ContinuousSkyState(
            cycleT = T_SUNRISE,
            dayArcT = 0.055f,
            nightArcT = 1.0f,
            solarElevation = 0.08f,
            sunVisibility = 1.0f,
            starVisibility = 0.12f,
            milkyWayAlpha = 0f,
            moonVisibility = 0.08f,
            twilightWeight = 1.0f,
            goldenHourWeight = 0.96f,
            daylightWeight = 0.22f,
            mosqueLightAlpha = 0.28f,
            horizonCityLightsAlpha = 0.25f,
            birdsAlpha = 1.0f,
            motesAlpha = 0.35f,
            ridgeSpillAlpha = 1.0f,
            lowCloudAlpha = 0.95f,
            valleyMistAlpha = 0.26f,
            textScrimAlpha = 0.28f,
            glassSheenAlpha = 0.12f,
            readingWarmthAlpha = 0.015f,
            skyTop = Color(0xFF142A60),
            skyMid = Color(0xFFB85272),
            skyBottom = Color(0xFFFF9F4D),
            orbGlow = Color(0xFFFFE09E),
            horizonGlow = Color(0xFFFFC470),
            accentPrimary = Color(0xFFFFE6AE),
            accentSecondary = Color(0xFFFFAAB8),
            shadowColor = Color(0xFF4D2444),
            pillBackdrop = Color(0xFF231838),
            washAlphaTop = 0.88f,
            washAlphaMid = 0.84f,
            washAlphaBottom = 0.90f,
            ambientTop = Color(0xFF5D2E54),
            ambientMid = Color(0xFFB8663B),
            farCloudShadow = Color(0xFF6D4066),
            farCloudLit = Color(0xFFFFD19C),
            farCloudAlpha = 0.34f,
            nearCloudShadow = Color(0xFF8E4A65),
            nearCloudLit = Color(0xFFFFE2B0),
            nearCloudAlpha = 0.32f,
            farCloudYFrac = 0.42f,
            nearCloudYFrac = 0.68f,
            beltTopColor = Color(0xFFEB7F96),
            beltMidColor = Color(0xFFFFB266),
            beltBotColor = Color(0xFFFFE1A6),
            beltAlpha = 0.36f,
            beltStartYFrac = 0.30f,
            mieAlpha = 0.40f,
            cirrusTint = Color(0xFFFFC4A6).copy(alpha = 0.24f),
            rayColor = Color(0xFFFFDEA8),
            rayLengthFactor = 0.82f,
            raySpreadDeg = 134f,
            rayAlpha = 0.30f,
            sunOuterColor = Color(0xFFFF7E38),
            sunMidColor = Color(0xFFFFC36B),
            sunRimColor = Color(0xFFFFE49E),
            sunCoreColor = Color(0xFFFFFDF2),
            sunCoreRadiusDp = 21.5f,
            sunFlattenY = 0.82f,
            farMountainColor = Color(0xFF64324F).copy(alpha = 0.46f),
            midMountainColor = Color(0xFF3E1F3A).copy(alpha = 0.64f),
            frontMountainColor = Color(0xFF1F0F22).copy(alpha = 0.78f),
            mosqueRimAlpha = 0.34f,
            birdColor = Color(0xFF2D1528),
            moteColor = Color(0xFFFFE3B5),
            waterBaseTint = Color(0xFF21203B),
            waterPillarColor = Color(0xFFFFDC9B),
            waterShimmerFactor = 1.15f,
            waterMosqueReflectAlpha = 0.38f,
            groundBounceAlpha = 0.28f
        )

        val morning = ContinuousSkyState(
            cycleT = T_MORNING,
            dayArcT = 0.22f,
            nightArcT = 1.0f,
            solarElevation = 0.64f,
            sunVisibility = 1.0f,
            starVisibility = 0f,
            milkyWayAlpha = 0f,
            moonVisibility = 0f,
            twilightWeight = 0.16f,
            goldenHourWeight = 0.42f,
            daylightWeight = 0.85f,
            mosqueLightAlpha = 0f,
            horizonCityLightsAlpha = 0f,
            birdsAlpha = 0.62f,
            motesAlpha = 0.68f,
            ridgeSpillAlpha = 0.12f,
            lowCloudAlpha = 0.24f,
            valleyMistAlpha = 0.18f,
            textScrimAlpha = 0.24f,
            glassSheenAlpha = 0.14f,
            readingWarmthAlpha = 0f,
            skyTop = Color(0xFF155E9E),
            skyMid = Color(0xFF2889A8),
            skyBottom = Color(0xFF4F947E),
            orbGlow = Color(0xFFFFECC0),
            horizonGlow = Color(0xFFFFDC9E),
            accentPrimary = Color(0xFFFFEBA6),
            accentSecondary = Color(0xFF8BEAD8),
            shadowColor = Color(0xFF0E4A6D),
            pillBackdrop = Color(0xFF0C334D),
            washAlphaTop = 0.86f,
            washAlphaMid = 0.80f,
            washAlphaBottom = 0.82f,
            ambientTop = Color(0xFF14629B),
            ambientMid = Color(0xFF2A7D7D),
            farCloudShadow = Color(0xFF9ACDE2),
            farCloudLit = Color(0xFFFFF8E8),
            farCloudAlpha = 0.28f,
            nearCloudShadow = Color(0xFFC2E2EE),
            nearCloudLit = Color(0xFFFFFAF0),
            nearCloudAlpha = 0.25f,
            farCloudYFrac = 0.34f,
            nearCloudYFrac = 0.65f,
            beltTopColor = Color(0xFF9CDFEA),
            beltMidColor = Color(0xFFFFEAC4),
            beltBotColor = Color(0xFFEAFBFF),
            beltAlpha = 0.18f,
            beltStartYFrac = 0.44f,
            mieAlpha = 0.22f,
            cirrusTint = Color(0xFFFFF8EC).copy(alpha = 0.19f),
            rayColor = Color(0xFFFFF2C2),
            rayLengthFactor = 0.82f,
            raySpreadDeg = 122f,
            rayAlpha = 0.18f,
            sunOuterColor = Color(0xFFFFD07A),
            sunMidColor = Color(0xFFFFEBA6),
            sunRimColor = Color(0xFFFFF7D2),
            sunCoreColor = Color(0xFFFFFFFF),
            sunCoreRadiusDp = 13.0f,
            sunFlattenY = 0.97f,
            farMountainColor = Color(0xFF2B6F78).copy(alpha = 0.36f),
            midMountainColor = Color(0xFF164D4A).copy(alpha = 0.52f),
            frontMountainColor = Color(0xFF0B2E2A).copy(alpha = 0.66f),
            mosqueRimAlpha = 0.22f,
            birdColor = Color(0xFF2A261E),
            moteColor = Color(0xFFFFF7D9),
            waterBaseTint = Color(0xFF18566C),
            waterPillarColor = Color(0xFFFFF4D2),
            waterShimmerFactor = 1.0f,
            waterMosqueReflectAlpha = 0f,
            groundBounceAlpha = 0.16f
        )

        val dhuhr = ContinuousSkyState(
            cycleT = T_DHUHR,
            dayArcT = 0.50f,
            nightArcT = 0f,
            solarElevation = 1.0f,
            sunVisibility = 1.0f,
            starVisibility = 0f,
            milkyWayAlpha = 0f,
            moonVisibility = 0f,
            twilightWeight = 0f,
            goldenHourWeight = 0f,
            daylightWeight = 1.0f,
            mosqueLightAlpha = 0f,
            horizonCityLightsAlpha = 0f,
            birdsAlpha = 0f,
            motesAlpha = 0.85f,
            ridgeSpillAlpha = 0f,
            lowCloudAlpha = 0f,
            valleyMistAlpha = 0.18f,
            textScrimAlpha = 0.26f,
            glassSheenAlpha = 0.16f,
            readingWarmthAlpha = 0f,
            skyTop = Color(0xFF0E6BB3),
            skyMid = Color(0xFF168FA8),
            skyBottom = Color(0xFF0C5C59),
            orbGlow = Color(0xFFFFF5B8),
            horizonGlow = Color(0xFF5CE2D6),
            accentPrimary = Color(0xFFFFEB99),
            accentSecondary = Color(0xFF82F0DE),
            shadowColor = Color(0xFF084B6E),
            pillBackdrop = Color(0xFF07314A),
            washAlphaTop = 0.86f,
            washAlphaMid = 0.80f,
            washAlphaBottom = 0.82f,
            ambientTop = Color(0xFF0E689E),
            ambientMid = Color(0xFF0E6E74),
            farCloudShadow = Color(0xFFB5E6F5),
            farCloudLit = Color(0xFFFFFFFF),
            farCloudAlpha = 0.28f,
            nearCloudShadow = Color(0xFFD6F4FA),
            nearCloudLit = Color(0xFFFFFFFF),
            nearCloudAlpha = 0.24f,
            farCloudYFrac = 0.25f,
            nearCloudYFrac = 0.64f,
            beltTopColor = Color(0xFF7BE8F5),
            beltMidColor = Color(0xFFA8F2FA),
            beltBotColor = Color(0xFFDDFEFF),
            beltAlpha = 0.16f,
            beltStartYFrac = 0.48f,
            mieAlpha = 0.16f,
            cirrusTint = Color(0xFFFFFFFF).copy(alpha = 0.19f),
            rayColor = Color(0xFFFFFBE0),
            rayLengthFactor = 1.05f,
            raySpreadDeg = 126f,
            rayAlpha = 0.17f,
            sunOuterColor = Color(0xFFFFEA8A),
            sunMidColor = Color(0xFFFFF4B8),
            sunRimColor = Color(0xFFFFFBE0),
            sunCoreColor = Color(0xFFFFFFFF),
            sunCoreRadiusDp = 12.0f,
            sunFlattenY = 1.0f,
            farMountainColor = Color(0xFF1B6E78).copy(alpha = 0.34f),
            midMountainColor = Color(0xFF0B4B4A).copy(alpha = 0.50f),
            frontMountainColor = Color(0xFF052A28).copy(alpha = 0.64f),
            mosqueRimAlpha = 0.18f,
            birdColor = Color(0xFF2B261C),
            moteColor = Color(0xFFFFFBE6),
            waterBaseTint = Color(0xFF145470),
            waterPillarColor = Color(0xFFFFFBE8),
            waterShimmerFactor = 1.0f,
            waterMosqueReflectAlpha = 0f,
            groundBounceAlpha = 0.14f
        )

        val asr = ContinuousSkyState(
            cycleT = T_ASR,
            dayArcT = 0.78f,
            nightArcT = 0f,
            solarElevation = 0.63f,
            sunVisibility = 1.0f,
            starVisibility = 0f,
            milkyWayAlpha = 0f,
            moonVisibility = 0f,
            twilightWeight = 0.25f,
            goldenHourWeight = 1.0f,
            daylightWeight = 0.58f,
            mosqueLightAlpha = 0f,
            horizonCityLightsAlpha = 0f,
            birdsAlpha = 0.92f,
            motesAlpha = 0.96f,
            ridgeSpillAlpha = 0.25f,
            lowCloudAlpha = 0.62f,
            valleyMistAlpha = 0.22f,
            textScrimAlpha = 0.30f,
            glassSheenAlpha = 0.11f,
            readingWarmthAlpha = 0f,
            skyTop = Color(0xFF10545E),
            skyMid = Color(0xFF8A6522),
            skyBottom = Color(0xFFCA801D),
            orbGlow = Color(0xFFFFDF78),
            horizonGlow = Color(0xFFFFBA42),
            accentPrimary = Color(0xFFFFE68C),
            accentSecondary = Color(0xFFF7B44D),
            shadowColor = Color(0xFF5C3E10),
            pillBackdrop = Color(0xFF26200E),
            washAlphaTop = 0.82f,
            washAlphaMid = 0.78f,
            washAlphaBottom = 0.86f,
            ambientTop = Color(0xFF7D591B),
            ambientMid = Color(0xFF8C5B19),
            farCloudShadow = Color(0xFF8C6B37),
            farCloudLit = Color(0xFFFFF0C4),
            farCloudAlpha = 0.26f,
            nearCloudShadow = Color(0xFF9F6E2A),
            nearCloudLit = Color(0xFFFFE59E),
            nearCloudAlpha = 0.26f,
            farCloudYFrac = 0.42f,
            nearCloudYFrac = 0.68f,
            beltTopColor = Color(0xFFE8A43C),
            beltMidColor = Color(0xFFFFBE5C),
            beltBotColor = Color(0xFFFFCE6E),
            beltAlpha = 0.24f,
            beltStartYFrac = 0.44f,
            mieAlpha = 0.30f,
            cirrusTint = Color(0xFFFFF0C8).copy(alpha = 0.17f),
            rayColor = Color(0xFFFFDC7A),
            rayLengthFactor = 0.74f,
            raySpreadDeg = 114f,
            rayAlpha = 0.20f,
            sunOuterColor = Color(0xFFFF9C2E),
            sunMidColor = Color(0xFFFFCA5E),
            sunRimColor = Color(0xFFFFE99E),
            sunCoreColor = Color(0xFFFFFCF0),
            sunCoreRadiusDp = 13.6f,
            sunFlattenY = 0.96f,
            farMountainColor = Color(0xFF6B4C24).copy(alpha = 0.38f),
            midMountainColor = Color(0xFF3E2A12).copy(alpha = 0.56f),
            frontMountainColor = Color(0xFF211608).copy(alpha = 0.72f),
            mosqueRimAlpha = 0.26f,
            birdColor = Color(0xFF2B1C09),
            moteColor = Color(0xFFFFDF78),
            waterBaseTint = Color(0xFF423117),
            waterPillarColor = Color(0xFFFFE69A),
            waterShimmerFactor = 1.0f,
            waterMosqueReflectAlpha = 0f,
            groundBounceAlpha = 0.18f
        )

        val maghrib = ContinuousSkyState(
            cycleT = T_MAGHRIB,
            dayArcT = 0.945f,
            nightArcT = 0.02f,
            solarElevation = 0.07f,
            sunVisibility = 1.0f,
            starVisibility = 0.46f,
            milkyWayAlpha = 0f,
            moonVisibility = 0.24f,
            twilightWeight = 1.0f,
            goldenHourWeight = 0.98f,
            daylightWeight = 0.08f,
            mosqueLightAlpha = 0.90f,
            horizonCityLightsAlpha = 0.92f,
            birdsAlpha = 1.0f,
            motesAlpha = 0.68f,
            ridgeSpillAlpha = 1.0f,
            lowCloudAlpha = 0.98f,
            valleyMistAlpha = 0.26f,
            textScrimAlpha = 0.30f,
            glassSheenAlpha = 0.11f,
            readingWarmthAlpha = 0.065f,
            skyTop = Color(0xFF150D38),
            skyMid = Color(0xFF8E1E3C),
            skyBottom = Color(0xFFF26819),
            orbGlow = Color(0xFFFFC066),
            horizonGlow = Color(0xFFFF8C32),
            accentPrimary = Color(0xFFFFDF94),
            accentSecondary = Color(0xFFFF925A),
            shadowColor = Color(0xFF421224),
            pillBackdrop = Color(0xFF250E1E),
            washAlphaTop = 0.90f,
            washAlphaMid = 0.86f,
            washAlphaBottom = 0.90f,
            ambientTop = Color(0xFF6B1B36),
            ambientMid = Color(0xFFBD4F1F),
            farCloudShadow = Color(0xFF4A1838),
            farCloudLit = Color(0xFFFF9E5A),
            farCloudAlpha = 0.36f,
            nearCloudShadow = Color(0xFF6E1F34),
            nearCloudLit = Color(0xFFFFC97A),
            nearCloudAlpha = 0.34f,
            farCloudYFrac = 0.42f,
            nearCloudYFrac = 0.68f,
            beltTopColor = Color(0xFFE63759),
            beltMidColor = Color(0xFFFF7228),
            beltBotColor = Color(0xFFFFC661),
            beltAlpha = 0.40f,
            beltStartYFrac = 0.28f,
            mieAlpha = 0.44f,
            cirrusTint = Color(0xFFFFAB78).copy(alpha = 0.26f),
            rayColor = Color(0xFFFFAE54),
            rayLengthFactor = 0.86f,
            raySpreadDeg = 142f,
            rayAlpha = 0.32f,
            sunOuterColor = Color(0xFFFF3E1C),
            sunMidColor = Color(0xFFFF862E),
            sunRimColor = Color(0xFFFFCD6E),
            sunCoreColor = Color(0xFFFFF4CC),
            sunCoreRadiusDp = 22.5f,
            sunFlattenY = 0.80f,
            farMountainColor = Color(0xFF4E1930).copy(alpha = 0.50f),
            midMountainColor = Color(0xFF2A0D1D).copy(alpha = 0.68f),
            frontMountainColor = Color(0xFF15060E).copy(alpha = 0.82f),
            mosqueRimAlpha = 0.36f,
            birdColor = Color(0xFF200812),
            moteColor = Color(0xFFFFD496),
            waterBaseTint = Color(0xFF1B1230),
            waterPillarColor = Color(0xFFFFB85C),
            waterShimmerFactor = 1.22f,
            waterMosqueReflectAlpha = 0.88f,
            groundBounceAlpha = 0.28f
        )

        val isha = ContinuousSkyState(
            cycleT = T_ISHA,
            dayArcT = 1.14f,
            nightArcT = 0.20f,
            solarElevation = -0.34f,
            sunVisibility = 0f,
            starVisibility = 1.0f,
            milkyWayAlpha = 0.50f,
            moonVisibility = 1.0f,
            twilightWeight = 0.05f,
            goldenHourWeight = 0f,
            daylightWeight = 0f,
            mosqueLightAlpha = 1.0f,
            horizonCityLightsAlpha = 1.0f,
            birdsAlpha = 0f,
            motesAlpha = 0f,
            ridgeSpillAlpha = 0f,
            lowCloudAlpha = 0f,
            valleyMistAlpha = 0.06f,
            textScrimAlpha = 0.16f,
            glassSheenAlpha = 0.08f,
            readingWarmthAlpha = 0.075f,
            skyTop = Color(0xFF04091E),
            skyMid = Color(0xFF091534),
            skyBottom = Color(0xFF061A2C),
            orbGlow = Color(0xFFA0CCFF),
            horizonGlow = Color(0xFF204B7A),
            accentPrimary = Color(0xFFF6E3A6),
            accentSecondary = Color(0xFF72D8D2),
            shadowColor = Color(0xFF061129),
            pillBackdrop = Color(0xFF08142B),
            washAlphaTop = 0.90f,
            washAlphaMid = 0.84f,
            washAlphaBottom = 0.86f,
            ambientTop = Color(0xFF0A183B),
            ambientMid = Color(0xFF0D283A),
            farCloudShadow = Color(0xFF112042),
            farCloudLit = Color(0xFF4D80B8),
            farCloudAlpha = 0.16f,
            nearCloudShadow = Color(0xFF16274F),
            nearCloudLit = Color(0xFF6DAAD9),
            nearCloudAlpha = 0.14f,
            farCloudYFrac = 0.44f,
            nearCloudYFrac = 0.62f,
            beltTopColor = Color(0xFF315A99),
            beltMidColor = Color(0xFF2B6080),
            beltBotColor = Color(0xFF1D4E5E),
            beltAlpha = 0.16f,
            beltStartYFrac = 0.56f,
            mieAlpha = 0f,
            cirrusTint = Color(0xFF8CBCE6).copy(alpha = 0.07f),
            rayColor = Color(0xFFAAD2FF),
            rayLengthFactor = 0.55f,
            raySpreadDeg = 115f,
            rayAlpha = 0f,
            sunOuterColor = Color(0xFFFF4F26),
            sunMidColor = Color(0xFFFF8B38),
            sunRimColor = Color(0xFFFFCC75),
            sunCoreColor = Color(0xFFFFF0C8),
            sunCoreRadiusDp = 15.8f,
            sunFlattenY = 0.90f,
            farMountainColor = Color(0xFF14264A).copy(alpha = 0.52f),
            midMountainColor = Color(0xFF0A162E).copy(alpha = 0.68f),
            frontMountainColor = Color(0xFF040A18).copy(alpha = 0.82f),
            mosqueRimAlpha = 0.26f,
            birdColor = Color(0xFF230A14),
            moteColor = Color(0xFFFFD194),
            waterBaseTint = Color(0xFF050C1D),
            waterPillarColor = Color(0xFFCDE2FF),
            waterShimmerFactor = 0.78f,
            waterMosqueReflectAlpha = 1.0f,
            groundBounceAlpha = 0f
        )

        val midnightWrap = midnight.copy(cycleT = 1.0f, dayArcT = 1.18f, nightArcT = 0.50f)
        listOf(midnight, fajr, sunrise, morning, dhuhr, asr, maghrib, isha, midnightWrap)
    }

    /**
     * Computes the exact live sky state from wall-clock time ([nowMillis]) and the day's real
     * astronomical [DailyPrayerSchedule].
     */
    fun fromLiveTime(
        nowMillis: Long,
        today: DailyPrayerSchedule,
        tomorrow: DailyPrayerSchedule? = null
    ): ContinuousSkyState {
        val fajr = today.fajrMillis
        val sunrise = today.sunriseMillis
        val dhuhr = today.dhuhrMillis
        val asr = today.asrMillis
        val maghrib = today.maghribMillis
        val isha = today.ishaMillis
        val nextFajr = tomorrow?.fajrMillis ?: (fajr + ONE_DAY_MS)
        val nextSunrise = tomorrow?.sunriseMillis ?: (sunrise + ONE_DAY_MS)
        val prevMaghrib = maghrib - ONE_DAY_MS

        // True solar midnight between Maghrib and next Fajr (and between previous Maghrib and today's Fajr)
        val earlyMidnight = (prevMaghrib + sunrise) / 2L
        val lateMidnight = (maghrib + nextSunrise) / 2L

        // Continuous unbroken day arc [0..1] from Sunrise -> Dhuhr (0.5) -> Maghrib
        val rawDayArcT = when {
            nowMillis < sunrise -> {
                val dawnSpan = (sunrise - fajr).coerceAtLeast(1L)
                -0.18f * ((sunrise - nowMillis).toFloat() / dawnSpan.toFloat()).coerceIn(0f, 1f)
            }
            nowMillis <= dhuhr -> {
                val span = (dhuhr - sunrise).coerceAtLeast(1L)
                0.5f * ((nowMillis - sunrise).toFloat() / span.toFloat())
            }
            nowMillis <= maghrib -> {
                val span = (maghrib - dhuhr).coerceAtLeast(1L)
                0.5f + 0.5f * ((nowMillis - dhuhr).toFloat() / span.toFloat())
            }
            else -> {
                val duskSpan = (isha - maghrib).coerceAtLeast(1L)
                1.0f + 0.18f * ((nowMillis - maghrib).toFloat() / duskSpan.toFloat()).coerceIn(0f, 1f)
            }
        }

        // Continuous unbroken night arc [0..1] from Sunset -> Solar Midnight -> Sunrise
        val rawNightArcT = when {
            nowMillis < sunrise -> {
                val nightSpan = (sunrise - prevMaghrib).coerceAtLeast(1L)
                ((nowMillis - prevMaghrib).toFloat() / nightSpan.toFloat()).coerceIn(0f, 1f)
            }
            nowMillis >= maghrib -> {
                val nightSpan = (nextSunrise - maghrib).coerceAtLeast(1L)
                ((nowMillis - maghrib).toFloat() / nightSpan.toFloat()).coerceIn(0f, 1f)
            }
            else -> 0f
        }

        // True continuous solar elevation proxy [-1..+1]: exact 0 at Sunrise & Sunset, +1 at Dhuhr, -1 at Midnight
        val solarElevation = if (nowMillis in sunrise..maghrib) {
            sin(PI * rawDayArcT.coerceIn(0f, 1f).toDouble()).toFloat()
        } else {
            -sin(PI * rawNightArcT.coerceIn(0f, 1f).toDouble()).toFloat()
        }

        // Map real time strictly monotonically to wrapped cycle coordinate [0..1)
        val morningAnchor = (sunrise + dhuhr) / 2L
        val cycleT = when {
            nowMillis <= earlyMidnight -> 0.0f
            nowMillis <= fajr -> lerpSpan(T_MIDNIGHT, T_FAJR, nowMillis, earlyMidnight, fajr)
            nowMillis <= sunrise -> lerpSpan(T_FAJR, T_SUNRISE, nowMillis, fajr, sunrise)
            nowMillis <= morningAnchor -> lerpSpan(T_SUNRISE, T_MORNING, nowMillis, sunrise, morningAnchor)
            nowMillis <= dhuhr -> lerpSpan(T_MORNING, T_DHUHR, nowMillis, morningAnchor, dhuhr)
            nowMillis <= asr -> lerpSpan(T_DHUHR, T_ASR, nowMillis, dhuhr, asr)
            nowMillis <= maghrib -> lerpSpan(T_ASR, T_MAGHRIB, nowMillis, asr, maghrib)
            nowMillis <= isha -> lerpSpan(T_MAGHRIB, T_ISHA, nowMillis, maghrib, isha)
            nowMillis <= lateMidnight -> lerpSpan(T_ISHA, 1.0f, nowMillis, isha, lateMidnight)
            else -> {
                // Past midnight within the same day object before schedule rollover
                val afterSpan = (nextFajr - lateMidnight).coerceAtLeast(1L)
                lerpFloat(0.0f, T_FAJR, ((nowMillis - lateMidnight).toFloat() / afterSpan.toFloat()).coerceIn(0f, 1f))
            }
        }

        val blended = sampleCycle(cycleT)

        // Override orbital coordinates & physical sun/moon/star visibility using the EXACT real solar elevation!
        val physicalSunVis = smoothstep(-0.10f, 0.01f, solarElevation)
        val physicalMoonVis = smoothstep(0.08f, -0.14f, solarElevation)
        val physicalStarsVis = smoothstep(0.04f, -0.34f, solarElevation)
        val physicalMilkyWay = smoothstep(-0.18f, -0.46f, solarElevation)
        val physicalMosqueLight = smoothstep(0.08f, -0.10f, solarElevation)
        val physicalCityLights = smoothstep(0.08f, -0.12f, solarElevation)
        val physicalSpill = (1f - smoothstep(0.04f, 0.34f, kotlin.math.abs(solarElevation))) *
            smoothstep(-0.22f, -0.02f, solarElevation)
        val physicalRays = blended.rayAlpha * smoothstep(-0.06f, 0.06f, solarElevation)
        val physicalReadingWarmth = smoothstep(0.14f, -0.22f, solarElevation) * 0.075f

        return blended.copy(
            cycleT = cycleT,
            dayArcT = rawDayArcT,
            nightArcT = rawNightArcT,
            solarElevation = solarElevation,
            sunVisibility = physicalSunVis,
            moonVisibility = physicalMoonVis,
            starVisibility = physicalStarsVis,
            milkyWayAlpha = physicalMilkyWay,
            mosqueLightAlpha = physicalMosqueLight,
            horizonCityLightsAlpha = physicalCityLights,
            ridgeSpillAlpha = maxOf(blended.ridgeSpillAlpha * 0.3f, physicalSpill),
            rayAlpha = physicalRays,
            readingWarmthAlpha = physicalReadingWarmth
        )
    }

    /**
     * Explicit preview state for the 1-tap Living Sky Preview Strip chips.
     */
    fun fromPreviewPrayer(prayer: PrayerName, progress: Float = 0.5f): ContinuousSkyState {
        val p = progress.coerceIn(0f, 1f)
        val targetT = when (prayer) {
            PrayerName.FAJR -> lerpFloat(0.15f, 0.21f, p)
            PrayerName.SUNRISE -> lerpFloat(0.24f, 0.29f, p)
            PrayerName.DHUHR -> lerpFloat(0.46f, 0.54f, p)
            PrayerName.ASR -> lerpFloat(0.63f, 0.70f, p)
            PrayerName.MAGHRIB -> lerpFloat(0.75f, 0.80f, p)
            PrayerName.ISHA -> lerpFloat(0.86f, 0.94f, p)
        }
        return sampleCycle(targetT)
    }

    /**
     * Continuous fallback when a caller doesn't have a [DailyPrayerSchedule] handy
     * (e.g., secondary screens or unit tests). Still smoothly interpolates via `nextPrayer` + `progress`.
     */
    fun fromNextPrayerFallback(nextPrayer: PrayerName, progress: Float): ContinuousSkyState {
        val p = progress.coerceIn(0f, 1f)
        val targetT = when (nextPrayer) {
            PrayerName.FAJR -> lerpFloat(T_ISHA, T_FAJR, p)
            PrayerName.SUNRISE -> lerpFloat(T_FAJR, T_SUNRISE, p)
            PrayerName.DHUHR -> lerpFloat(T_SUNRISE, T_DHUHR, p)
            PrayerName.ASR -> lerpFloat(T_DHUHR, T_ASR, p)
            PrayerName.MAGHRIB -> lerpFloat(T_ASR, T_MAGHRIB, p)
            PrayerName.ISHA -> lerpFloat(T_MAGHRIB, T_ISHA, p)
        }
        return sampleCycle(targetT)
    }

    /**
     * Smoothly interpolates all atmospheric properties between adjacent keyframes along [cycleT].
     */
    fun sampleCycle(rawCycleT: Float): ContinuousSkyState {
        val t = ((rawCycleT % 1f) + 1f) % 1f
        val kfs = KEYFRAMES
        var idx = 0
        for (i in 0 until kfs.lastIndex) {
            if (t >= kfs[i].cycleT && t <= kfs[i + 1].cycleT) {
                idx = i
                break
            }
        }
        val a = kfs[idx]
        val b = kfs[idx + 1]
        val span = (b.cycleT - a.cycleT).coerceAtLeast(0.0001f)
        // Smoothstep curve guarantees soft gentle transitions without sharp kinks at prayer anchors
        val rawF = ((t - a.cycleT) / span).coerceIn(0f, 1f)
        val f = rawF * rawF * (3f - 2f * rawF)

        return ContinuousSkyState(
            cycleT = t,
            dayArcT = lerpFloat(a.dayArcT, b.dayArcT, rawF),
            nightArcT = if (b.nightArcT < a.nightArcT) a.nightArcT else lerpFloat(a.nightArcT, b.nightArcT, rawF),
            solarElevation = lerpFloat(a.solarElevation, b.solarElevation, f),
            sunVisibility = lerpFloat(a.sunVisibility, b.sunVisibility, f),
            starVisibility = lerpFloat(a.starVisibility, b.starVisibility, f),
            milkyWayAlpha = lerpFloat(a.milkyWayAlpha, b.milkyWayAlpha, f),
            moonVisibility = lerpFloat(a.moonVisibility, b.moonVisibility, f),
            twilightWeight = lerpFloat(a.twilightWeight, b.twilightWeight, f),
            goldenHourWeight = lerpFloat(a.goldenHourWeight, b.goldenHourWeight, f),
            daylightWeight = lerpFloat(a.daylightWeight, b.daylightWeight, f),
            mosqueLightAlpha = lerpFloat(a.mosqueLightAlpha, b.mosqueLightAlpha, f),
            horizonCityLightsAlpha = lerpFloat(a.horizonCityLightsAlpha, b.horizonCityLightsAlpha, f),
            birdsAlpha = lerpFloat(a.birdsAlpha, b.birdsAlpha, f),
            motesAlpha = lerpFloat(a.motesAlpha, b.motesAlpha, f),
            ridgeSpillAlpha = lerpFloat(a.ridgeSpillAlpha, b.ridgeSpillAlpha, f),
            lowCloudAlpha = lerpFloat(a.lowCloudAlpha, b.lowCloudAlpha, f),
            valleyMistAlpha = lerpFloat(a.valleyMistAlpha, b.valleyMistAlpha, f),
            textScrimAlpha = lerpFloat(a.textScrimAlpha, b.textScrimAlpha, f),
            glassSheenAlpha = lerpFloat(a.glassSheenAlpha, b.glassSheenAlpha, f),
            readingWarmthAlpha = lerpFloat(a.readingWarmthAlpha, b.readingWarmthAlpha, f),
            skyTop = lerpColor(a.skyTop, b.skyTop, f),
            skyMid = lerpColor(a.skyMid, b.skyMid, f),
            skyBottom = lerpColor(a.skyBottom, b.skyBottom, f),
            orbGlow = lerpColor(a.orbGlow, b.orbGlow, f),
            horizonGlow = lerpColor(a.horizonGlow, b.horizonGlow, f),
            accentPrimary = lerpColor(a.accentPrimary, b.accentPrimary, f),
            accentSecondary = lerpColor(a.accentSecondary, b.accentSecondary, f),
            shadowColor = lerpColor(a.shadowColor, b.shadowColor, f),
            pillBackdrop = lerpColor(a.pillBackdrop, b.pillBackdrop, f),
            washAlphaTop = lerpFloat(a.washAlphaTop, b.washAlphaTop, f),
            washAlphaMid = lerpFloat(a.washAlphaMid, b.washAlphaMid, f),
            washAlphaBottom = lerpFloat(a.washAlphaBottom, b.washAlphaBottom, f),
            ambientTop = lerpColor(a.ambientTop, b.ambientTop, f),
            ambientMid = lerpColor(a.ambientMid, b.ambientMid, f),
            farCloudShadow = lerpColor(a.farCloudShadow, b.farCloudShadow, f),
            farCloudLit = lerpColor(a.farCloudLit, b.farCloudLit, f),
            farCloudAlpha = lerpFloat(a.farCloudAlpha, b.farCloudAlpha, f),
            nearCloudShadow = lerpColor(a.nearCloudShadow, b.nearCloudShadow, f),
            nearCloudLit = lerpColor(a.nearCloudLit, b.nearCloudLit, f),
            nearCloudAlpha = lerpFloat(a.nearCloudAlpha, b.nearCloudAlpha, f),
            farCloudYFrac = lerpFloat(a.farCloudYFrac, b.farCloudYFrac, f),
            nearCloudYFrac = lerpFloat(a.nearCloudYFrac, b.nearCloudYFrac, f),
            beltTopColor = lerpColor(a.beltTopColor, b.beltTopColor, f),
            beltMidColor = lerpColor(a.beltMidColor, b.beltMidColor, f),
            beltBotColor = lerpColor(a.beltBotColor, b.beltBotColor, f),
            beltAlpha = lerpFloat(a.beltAlpha, b.beltAlpha, f),
            beltStartYFrac = lerpFloat(a.beltStartYFrac, b.beltStartYFrac, f),
            mieAlpha = lerpFloat(a.mieAlpha, b.mieAlpha, f),
            cirrusTint = lerpColor(a.cirrusTint, b.cirrusTint, f),
            rayColor = lerpColor(a.rayColor, b.rayColor, f),
            rayLengthFactor = lerpFloat(a.rayLengthFactor, b.rayLengthFactor, f),
            raySpreadDeg = lerpFloat(a.raySpreadDeg, b.raySpreadDeg, f),
            rayAlpha = lerpFloat(a.rayAlpha, b.rayAlpha, f),
            sunOuterColor = lerpColor(a.sunOuterColor, b.sunOuterColor, f),
            sunMidColor = lerpColor(a.sunMidColor, b.sunMidColor, f),
            sunRimColor = lerpColor(a.sunRimColor, b.sunRimColor, f),
            sunCoreColor = lerpColor(a.sunCoreColor, b.sunCoreColor, f),
            sunCoreRadiusDp = lerpFloat(a.sunCoreRadiusDp, b.sunCoreRadiusDp, f),
            sunFlattenY = lerpFloat(a.sunFlattenY, b.sunFlattenY, f),
            farMountainColor = lerpColor(a.farMountainColor, b.farMountainColor, f),
            midMountainColor = lerpColor(a.midMountainColor, b.midMountainColor, f),
            frontMountainColor = lerpColor(a.frontMountainColor, b.frontMountainColor, f),
            mosqueRimAlpha = lerpFloat(a.mosqueRimAlpha, b.mosqueRimAlpha, f),
            birdColor = lerpColor(a.birdColor, b.birdColor, f),
            moteColor = lerpColor(a.moteColor, b.moteColor, f),
            waterBaseTint = lerpColor(a.waterBaseTint, b.waterBaseTint, f),
            waterPillarColor = lerpColor(a.waterPillarColor, b.waterPillarColor, f),
            waterShimmerFactor = lerpFloat(a.waterShimmerFactor, b.waterShimmerFactor, f),
            waterMosqueReflectAlpha = lerpFloat(a.waterMosqueReflectAlpha, b.waterMosqueReflectAlpha, f),
            groundBounceAlpha = lerpFloat(a.groundBounceAlpha, b.groundBounceAlpha, f)
        )
    }

    internal fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun lerpSpan(tStart: Float, tEnd: Float, now: Long, startMs: Long, endMs: Long): Float {
        val span = (endMs - startMs).coerceAtLeast(1L)
        val frac = ((now - startMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        return lerpFloat(tStart, tEnd, frac)
    }

    internal fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val denom = (edge1 - edge0)
        if (kotlin.math.abs(denom) < 1e-6f) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / denom).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
