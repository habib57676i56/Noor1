package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.astronomy.LunarAstronomyEngine
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.PrayerName
import kotlinx.coroutines.delay
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalIs24HourFormat
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorVisualSettings
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Luxury Emerald & Gold Liquid Glass Next-Prayer Hero Card.
 * Preserves the iconic deep-emerald Islamic geometric golden-ray hero background
 * with smooth ambient 3D parallax background motion, celestial stardust glints,
 * a luminous Orbital Circular Progress Dial, and quick Tahajjud shortcut.
 */
@Composable
fun HeroPrayerGlassCard(
    nextInfo: NextPrayerInfo,
    timezoneId: String,
    iqamahDelayMinutes: Int,
    tahajjudHour: Int,
    tahajjudMinute: Int,
    lang: AppLanguage,
    onOpenPrayers: () -> Unit,
    onOpenTahajjudReminders: () -> Unit,
    isAudioPlaying: Boolean = false,
    latitude: Double = 0.0,
    longitude: Double = 0.0,
    hijriAdjustmentDays: Int = 0,
    todaySchedule: DailyPrayerSchedule? = null,
    tomorrowSchedule: DailyPrayerSchedule? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val is24Hour = LocalIs24HourFormat.current
    val visualSettings = LocalNoorVisualSettings.current
    val heroShape = RoundedCornerShape(30.dp)
    val intensity = visualSettings.effectsIntensity.coerceIn(0.5f, 1.5f)
    val use3dParallax = visualSettings.effects3dHeroParallaxEnabled

    LaunchedEffect(context) {
        NoorCelestialStore.ensureLoaded(context)
        NoorLuxuryDesignStore.ensureLoaded(context)
        NoorSkyHarmonyStore.ensureLoaded(context)
        com.example.data.weather.LiveWeatherRepository.ensureLoaded(context)
    }
    LaunchedEffect(context, latitude, longitude) {
        com.example.data.weather.LiveWeatherRepository.refreshIfNeeded(context, latitude, longitude)
    }
    val celestialFx by NoorCelestialStore.state.collectAsState()
    val luxuryFx by NoorLuxuryDesignStore.state.collectAsState()
    val cardGradientEnabled by NoorSkyHarmonyStore.cardGradientEnabled.collectAsState()
    val liveMoonEnabled by NoorSkyHarmonyStore.moonEnabled.collectAsState()
    val previewPrayer by NoorSkyHarmonyStore.previewPrayer.collectAsState()
    val weatherSnapshot by com.example.data.weather.LiveWeatherRepository.state.collectAsState()
    val effectivePrayer = previewPrayer ?: nextInfo.nextPrayer
    val useGyroFoilRim = celestialFx.gyroFoilEnabled && celestialFx.preset != NoorCelestialPreset.PURE_SILENCE
    val serenityActive = luxuryFx.serenityAudioAuraEnabled &&
        (isAudioPlaying || nextInfo.remainingMillis in 0..(15L * 60_000L))

    // Hold animated angle as State<Float> so ONLY graphicsLayer/Canvas draw phase updates (ZERO recompositions while scrolling!)
    val infiniteTransition = rememberInfiniteTransition(label = "hero_3d_ambient")
    val staticZeroOrbit = remember { mutableFloatStateOf(0f) }
    val ambientOrbitState: State<Float> = if (use3dParallax) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero_orbital_angle"
        )
    } else {
        staticZeroOrbit
    }

    // Monotonic smooth frame clock for the GPU atmospheric sky shader so clouds & water ripples NEVER loop or jump
    val useGpuSkyShader = remember { RealTimeSkyShaderEngine.isSupported() }
    val shaderTimeSeconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(useGpuSkyShader, cardGradientEnabled, use3dParallax) {
        if (useGpuSkyShader && cardGradientEnabled && use3dParallax) {
            var startNanos = -1L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (startNanos < 0L) startNanos = frameNanos
                    shaderTimeSeconds.floatValue = (frameNanos - startNanos) / 1_000_000_000f
                }
            }
        }
    }

    // Live device tilt 3D parallax (enabled by default, cleanly toggleable OFF in Settings)
    val gyroTilt = rememberGyroParallaxState(
        enabled = use3dParallax || useGyroFoilRim || luxuryFx.liquidGoldEngravingEnabled
    )

    // Lightweight live clock tick (15s) so the Sun, Moon, stars, and sky drift smoothly in real time
    var liveNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            liveNowMillis = System.currentTimeMillis()
        }
    }

    // Continuous real-time orbital sky state (ZERO jumps at prayer boundaries!)
    val rawSkyState = remember(previewPrayer, todaySchedule, tomorrowSchedule, liveNowMillis, nextInfo.nextPrayer, nextInfo.progress) {
        when {
            previewPrayer != null -> RealTimeSolarSkyEngine.fromPreviewPrayer(previewPrayer!!, progress = 0.5f)
            todaySchedule != null -> RealTimeSolarSkyEngine.fromLiveTime(
                nowMillis = liveNowMillis,
                today = todaySchedule,
                tomorrow = tomorrowSchedule
            )
            else -> RealTimeSolarSkyEngine.fromNextPrayerFallback(nextInfo.nextPrayer, nextInfo.progress)
        }
    }
    val skyState = remember(rawSkyState, cardGradientEnabled) {
        if (cardGradientEnabled) rawSkyState else rawSkyState.withEmeraldFallback()
    }

    val moonTargetVisible = liveMoonEnabled && skyState.moonVisibility > 0.04f
    val moonVisibilityTarget = if (liveMoonEnabled) skyState.moonVisibility else 0f
    val moonVisibilityState = animateFloatAsState(
        targetValue = moonVisibilityTarget,
        animationSpec = tween(durationMillis = 1100),
        label = "night_moon_visibility"
    )
    val nightStarsVisibilityState = animateFloatAsState(
        targetValue = if (cardGradientEnabled) skyState.starVisibility else if (skyState.starVisibility > 0.5f) skyState.starVisibility * 0.72f else 0f,
        animationSpec = tween(durationMillis = 1100),
        label = "night_stars_visibility"
    )
    val milkyWayState = animateFloatAsState(
        targetValue = if (cardGradientEnabled) skyState.milkyWayAlpha else 0f,
        animationSpec = tween(durationMillis = 1100),
        label = "night_milky_way_visibility"
    )
    // Sacred Adhan Moment Glow: ignites smoothly during the final 5 minutes before any fard prayer,
    // peaks right at Adhan entry (or while audio plays), and fades gently over 3 minutes after entry.
    val adhanGlowTarget = remember(
        nextInfo.nextPrayer,
        nextInfo.remainingMillis / 5_000L,
        todaySchedule,
        liveNowMillis,
        isAudioPlaying
    ) {
        computeAdhanMomentGlow(
            nextInfo = nextInfo,
            todaySchedule = todaySchedule,
            nowMillis = liveNowMillis,
            isAudioPlaying = isAudioPlaying
        )
    }
    val adhanGlowState = animateFloatAsState(
        targetValue = adhanGlowTarget,
        animationSpec = tween(durationMillis = 1200),
        label = "adhan_sanctuary_glow"
    )
    val currentMinuteBucket = liveNowMillis / 60_000L
    val lunarPhase = remember(currentMinuteBucket) {
        LunarAstronomyEngine.computeLunarPhase(liveNowMillis)
    }
    val liveEclipse = remember(currentMinuteBucket) {
        LunarAstronomyEngine.computeLiveEclipse(liveNowMillis)
    }
    val hijriNow = remember(currentMinuteBucket / 60L, hijriAdjustmentDays, timezoneId) {
        val tz = runCatching { java.util.TimeZone.getTimeZone(timezoneId) }.getOrDefault(java.util.TimeZone.getDefault())
        val cal = java.util.Calendar.getInstance(tz)
        HijriCalendarEngine.gregorianToHijri(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH),
            hijriAdjustmentDays
        )
    }
    val hijriMonthLabel = remember(hijriNow.monthNameAr, hijriNow.monthNameEn, lang) {
        L10n.pick(lang, hijriNow.monthNameAr, hijriNow.monthNameEn)
    }
    var showWeatherSheet by remember { mutableStateOf(false) }
    val isWhiteDayMoon = hijriNow.day in 13..15
    val moonIllumination = (lunarPhase.illuminationPercent / 100.0).toFloat().coerceIn(0f, 1f)
    val heroAccessibilityDesc = remember(
        lang,
        nextInfo.nextPrayer,
        nextInfo.remainingMillis / 1000L,
        moonTargetVisible,
        lunarPhase.phaseNameAr,
        lunarPhase.phaseNameEn,
        lunarPhase.illuminationPercent,
        weatherSnapshot.isLiveLoaded,
        weatherSnapshot.condition
    ) {
        buildString {
            append(L10n.pick(lang, "الصلاة القادمة: ", "Next prayer: "))
            append(L10n.prayerName(nextInfo.nextPrayer, lang))
            append(" — ")
            append(L10n.formatCountdown(nextInfo.remainingMillis, lang))
            if (weatherSnapshot.isLiveLoaded) {
                append(". ")
                append(weatherSnapshot.shortLabel(lang))
            }
            if (moonTargetVisible) {
                append(". ")
                append(
                    L10n.pick(
                        lang,
                        "القمر الآن: ${lunarPhase.phaseNameAr} (${lunarPhase.illuminationPercent.roundToInt()}%)",
                        "Moon phase: ${lunarPhase.phaseNameEn} (${lunarPhase.illuminationPercent.roundToInt()}%)"
                    )
                )
            }
        }
    }

    // 1B. Smooth continuous atmospheric palette interpolated in real time from true solar position
    val skyTop by animateColorAsState(skyState.skyTop, tween(950), label = "hero_sky_top")
    val skyMid by animateColorAsState(skyState.skyMid, tween(950), label = "hero_sky_mid")
    val skyBottom by animateColorAsState(skyState.skyBottom, tween(950), label = "hero_sky_bottom")
    val orbGlowColor by animateColorAsState(skyState.orbGlow, tween(950), label = "hero_orb_glow")
    val horizonGlowColor by animateColorAsState(skyState.horizonGlow, tween(950), label = "hero_horizon_glow")
    val accentPrimary by animateColorAsState(skyState.accentPrimary, tween(950), label = "hero_accent_primary")
    val accentSecondary by animateColorAsState(skyState.accentSecondary, tween(950), label = "hero_accent_secondary")
    val shadowTone by animateColorAsState(skyState.shadowColor, tween(950), label = "hero_shadow_tone")
    val pillBgTone by animateColorAsState(skyState.pillBackdrop, tween(950), label = "hero_pill_bg")
    val washTopAlpha by animateFloatAsState(skyState.washAlphaTop, tween(950), label = "hero_wash_top_a")
    val washMidAlpha by animateFloatAsState(skyState.washAlphaMid, tween(950), label = "hero_wash_mid_a")
    val washBotAlpha by animateFloatAsState(skyState.washAlphaBottom, tween(950), label = "hero_wash_bot_a")
    val skyAtmosphere = Triple(skyTop, skyMid, skyBottom)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    AcousticSerenityAuraBox(
        active = serenityActive,
        cornerRadius = 30.dp,
        modifier = modifier.fillMaxWidth()
    ) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp)
            .graphicsLayer {
                if (use3dParallax) {
                    val ao = ambientOrbitState.value
                    val wx = sin(ao.toDouble()).toFloat() * 0.45f + gyroTilt.x * 0.85f
                    val wy = cos(ao.toDouble()).toFloat() * 0.45f + gyroTilt.y * 0.85f
                    val ws = sin((ao * 0.5f).toDouble()).toFloat()
                    cameraDistance = 20f * density
                    rotationX = wy * (2.6f * intensity)
                    rotationY = wx * (3.2f * intensity)
                    translationY = ws * 1.6.dp.toPx()
                }
            }
            .shadow(
                elevation = 18.dp,
                shape = heroShape,
                ambientColor = shadowTone.copy(alpha = 0.65f),
                spotColor = shadowTone.copy(alpha = 0.78f),
                clip = false
            )
            .clip(heroShape)
            .liquidGoldEngraving(enabled = luxuryFx.liquidGoldEngravingEnabled)
            .semantics {
                role = Role.Button
                contentDescription = heroAccessibilityDesc
            }
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenPrayers()
            }
            .testTag("hero_next_prayer_card")
    ) {
        // 1. Classic deep-emerald Islamic geometric hero texture (cleanly restored, layered beneath continuous living sky)
        Image(
            painter = painterResource(id = R.drawable.img_noor_hero_bg_1795289370813),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (use3dParallax) {
                        val ao = ambientOrbitState.value
                        val wx = sin(ao.toDouble()).toFloat() * 0.45f + gyroTilt.x * 0.85f
                        val wy = cos(ao.toDouble()).toFloat() * 0.45f + gyroTilt.y * 0.85f
                        val ws = sin((ao * 0.5f).toDouble()).toFloat()
                        val zoomBreath = 1.11f + (0.03f * intensity) * ((ws + 1f) * 0.5f)
                        scaleX = zoomBreath
                        scaleY = zoomBreath
                        translationX = wx * 11.dp.toPx() * intensity
                        translationY = wy * 7.dp.toPx() * intensity
                        rotationZ = wx * (0.75f * intensity)
                    } else {
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                }
        )

        // 2. Continuous Real-Time Orbital Sky Wash, Living Sun/Moon Arc, Volumetric Clouds, Starfield & Horizon
        val clampedProgress = nextInfo.progress.coerceIn(0f, 1f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ambientOrbit = ambientOrbitState.value
            val waveX = if (use3dParallax) (sin(ambientOrbit.toDouble()).toFloat() * 0.45f + gyroTilt.x * 0.85f) else 0f
            val waveY = if (use3dParallax) (cos(ambientOrbit.toDouble()).toFloat() * 0.45f + gyroTilt.y * 0.85f) else 0f
            val waveSlow = if (use3dParallax) sin((ambientOrbit * 0.5f).toDouble()).toFloat() else 0f
            val mv = moonVisibilityState.value.coerceIn(0f, 1f)
            val sv = nightStarsVisibilityState.value.coerceIn(0f, 1f)
            val mwv = milkyWayState.value.coerceIn(0f, 1f)
            val adhanGlow = adhanGlowState.value.coerceIn(0f, 1f)

            // 2A. Live weather telemetry feeding real cloud density, wind drift, humidity haze & overcast darkening
            val liveCloudCoverFrac = when {
                !weatherSnapshot.isLiveLoaded -> 0.04f
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.CLEAR ->
                    (weatherSnapshot.visualCloudCoverPercent / 100f).coerceIn(0f, 0.22f)
                else -> (weatherSnapshot.visualCloudCoverPercent / 100f).coerceIn(0f, 1f)
            }
            val liveWindKmh = if (weatherSnapshot.isLiveLoaded) {
                (weatherSnapshot.windSpeedKmh ?: 9.0).toFloat().coerceIn(0f, 55f)
            } else {
                9f
            }
            val liveHumidityFrac = if (weatherSnapshot.isLiveLoaded) {
                ((weatherSnapshot.humidityPercent ?: 45) / 100f).coerceIn(0f, 1f)
            } else {
                0.45f
            }
            val cloudOvercastRamp = ((liveCloudCoverFrac - 0.42f) / 0.58f).coerceIn(0f, 1f)
            val liveOvercastFrac = when {
                !weatherSnapshot.isLiveLoaded -> 0f
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.CLEAR -> 0f
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.STORM ->
                    maxOf(0.85f, cloudOvercastRamp)
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.RAIN ->
                    maxOf(0.68f, cloudOvercastRamp)
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.SNOW ->
                    maxOf(0.62f, cloudOvercastRamp)
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.CLOUDY ->
                    maxOf(0.54f, cloudOvercastRamp)
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.FOG ->
                    maxOf(0.48f, cloudOvercastRamp * 0.85f)
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.DRIZZLE ->
                    maxOf(0.40f, cloudOvercastRamp)
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.PARTLY_CLOUDY ->
                    (cloudOvercastRamp * 0.42f).coerceIn(0.08f, 0.42f)
                else -> 0f
            }
            val liveRainIntensity = when {
                !weatherSnapshot.isLiveLoaded -> 0f
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.STORM ->
                    (0.82f + (weatherSnapshot.precipitationMm.toFloat() / 6f).coerceIn(0f, 0.18f)).coerceIn(0.82f, 1.0f)
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.RAIN ->
                    (0.52f + (weatherSnapshot.precipitationMm.toFloat() / 5f).coerceIn(0f, 0.42f)).coerceIn(0.52f, 0.94f)
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.DRIZZLE ->
                    (0.24f + (weatherSnapshot.precipitationMm.toFloat() / 2f).coerceIn(0f, 0.24f)).coerceIn(0.24f, 0.48f)
                else -> 0f
            }
            val liveStormIntensity = if (
                weatherSnapshot.isLiveLoaded &&
                weatherSnapshot.condition == com.example.data.weather.WeatherSkyCondition.STORM
            ) {
                (0.78f + (weatherSnapshot.precipitationMm.toFloat() / 6f).coerceIn(0f, 0.22f)).coerceIn(0.78f, 1.0f)
            } else {
                0f
            }
            val thunderStrike = if (liveStormIntensity > 0.01f && use3dParallax) {
                computeThunderStrikeState(
                    timeSeconds = shaderTimeSeconds.floatValue,
                    stormIntensity = liveStormIntensity
                )
            } else {
                ThunderStrikeState()
            }
            val effectiveMoonVisible = liveMoonEnabled && mv > 0.01f

            // 2B. Drifting celestial light source anchored directly to the real unbroken East -> Zenith -> West solar arc
            val livingSunPos = skyState.computeSunPosition(
                size = size,
                isRtl = isRtl,
                waveX = waveX,
                waveY = waveY
            )
            val livingMoonPos = skyState.computeMoonPosition(
                size = size,
                isRtl = isRtl,
                waveX = waveX,
                waveY = waveY
            )

            // 2C. Try Cinematic Hybrid GPU Atmospheric Sky Shader (Android 13+ AGSL RuntimeShader)
            val renderedWithGpuShader = if (cardGradientEnabled && useGpuSkyShader) {
                RealTimeSkyShaderEngine.drawGpuAtmosphericSky(
                    drawScope = this,
                    skyState = skyState,
                    sunPos = livingSunPos,
                    moonPos = livingMoonPos,
                    timeSeconds = shaderTimeSeconds.floatValue,
                    cloudCoverFraction = liveCloudCoverFrac,
                    windSpeedKmh = liveWindKmh,
                    humidityFraction = liveHumidityFrac,
                    overcastFraction = liveOvercastFrac,
                    zenithColor = skyAtmosphere.first,
                    midColor = skyAtmosphere.second,
                    horizonColor = horizonGlowColor,
                    sunColor = skyState.sunMidColor,
                    horizonYFrac = 0.892f,
                    rainIntensity = liveRainIntensity,
                    moonPhaseFraction = lunarPhase.phaseFraction.toFloat(),
                    moonIllumination = moonIllumination,
                    drawMoon = effectiveMoonVisible,
                    stormIntensity = liveStormIntensity,
                    stormFlash = thunderStrike.flashIntensity,
                    strikeXNorm = thunderStrike.strikeXNorm,
                    lunarEclipseMag = if (liveEclipse.isLunar) liveEclipse.magnitude else 0f,
                    lunarEclipseProgress = if (liveEclipse.isLunar) liveEclipse.progress else 0.5f,
                    solarEclipseMag = if (liveEclipse.isSolar) liveEclipse.magnitude else 0f,
                    solarEclipseProgress = if (liveEclipse.isSolar) liveEclipse.progress else 0.5f,
                    solarEclipseAnnular = liveEclipse.isAnnularSolar
                )
            } else {
                false
            }

            if (renderedWithGpuShader) {
                val activeWaterLightX = if (skyState.sunVisibility >= skyState.moonVisibility) livingSunPos.x else livingMoonPos.x
                // Sculpted desert mountains, sanctuary mosque, crest rim-burn, rain impact rings & water reflections over GPU sky
                drawCinematicHorizonOverlay(
                    skyState = skyState.copy(
                        horizonGlow = horizonGlowColor,
                        orbGlow = orbGlowColor,
                        accentPrimary = accentPrimary
                    ),
                    sunPos = livingSunPos,
                    ambientOrbit = ambientOrbit,
                    humidityFraction = liveHumidityFrac,
                    isRtl = isRtl,
                    animateMotion = use3dParallax,
                    adhanGlow = adhanGlow,
                    rainIntensity = liveRainIntensity,
                    waterLightX = activeWaterLightX
                )
            } else {
                // Seamless Canvas fallback (API < 33, emerald fallback mode, or headless tests)
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to skyAtmosphere.first.copy(alpha = washTopAlpha.coerceIn(0f, 1f)),
                        0.50f to skyAtmosphere.second.copy(alpha = washMidAlpha.coerceIn(0f, 1f)),
                        1.0f to skyAtmosphere.third.copy(alpha = washBotAlpha.coerceIn(0f, 1f))
                    )
                )

                val activeOrbPos = if (cardGradientEnabled) {
                    if (skyState.sunVisibility >= skyState.moonVisibility) livingSunPos else livingMoonPos
                } else {
                    Offset(
                        x = size.width * ((if (isRtl) 0.22f else 0.78f) + waveX * 0.04f),
                        y = size.height * (0.20f + waveY * 0.04f)
                    )
                }
                val orbStrength = (if (cardGradientEnabled) 0.26f + skyState.twilightWeight * 0.08f else 0.16f) + clampedProgress * 0.04f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            orbGlowColor.copy(alpha = orbStrength.coerceAtMost(0.40f)),
                            horizonGlowColor.copy(alpha = orbStrength * 0.38f),
                            Color.Transparent
                        ),
                        center = activeOrbPos,
                        radius = size.width * (0.68f + waveSlow * 0.04f)
                    )
                )

                if (cardGradientEnabled) {
                    val horizonAlpha = (0.14f + skyState.twilightWeight * 0.18f + skyState.goldenHourWeight * 0.08f).coerceAtMost(0.40f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                horizonGlowColor.copy(alpha = horizonAlpha * 0.45f),
                                horizonGlowColor.copy(alpha = horizonAlpha)
                            ),
                            startY = size.height * 0.40f,
                            endY = size.height
                        )
                    )
                }

                if (sv > 0.01f) {
                    drawLivingNightStarfield(
                        visibility = sv,
                        ambientOrbit = ambientOrbit,
                        moonIllumination = moonIllumination,
                        moonVisible = mv > 0.1f,
                        isTwilightOnly = mwv < 0.25f,
                        animateMotion = use3dParallax,
                        milkyWayStrength = mwv
                    )
                }

                if (cardGradientEnabled) {
                    val cloudDimFactor = (1f - liveOvercastFrac * 0.42f).coerceIn(0.45f, 1f)
                    drawLivingSkyAtmosphereContinuous(
                        skyState = skyState.copy(
                            horizonGlow = horizonGlowColor,
                            orbGlow = orbGlowColor,
                            accentPrimary = accentPrimary
                        ),
                        sunPos = livingSunPos,
                        ambientOrbit = ambientOrbit,
                        waveX = waveX,
                        waveY = waveY,
                        isRtl = isRtl,
                        animateMotion = use3dParallax,
                        adhanGlow = adhanGlow,
                        rainIntensity = liveRainIntensity,
                        cloudCoverFraction = liveCloudCoverFrac,
                        moonBehindClouds = if (effectiveMoonVisible) {
                            {
                                val moonCx = livingMoonPos.x
                                val moonCy = livingMoonPos.y
                                val moonR = 12.2.dp.toPx()
                                val breathPulse = 1f + 0.055f * sin((ambientOrbit * 1.2f).toDouble()).toFloat()
                                val skyMoonRadius = size.width * (0.30f + moonIllumination * 0.34f) * breathPulse
                                val skyMoonAlpha = ((0.02f + moonIllumination * 0.10f) * mv * cloudDimFactor).coerceIn(0f, 0.12f)
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFFFF6DC).copy(alpha = skyMoonAlpha),
                                            Color(0xFFD6E4FF).copy(alpha = skyMoonAlpha * 0.30f),
                                            Color.Transparent
                                        ),
                                        center = Offset(moonCx, moonCy),
                                        radius = skyMoonRadius
                                    )
                                )
                                val moonHNormFallback = ((size.height * 0.892f - moonCy) / (size.height * 0.892f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                val lowMoonRedFallback = (1f - ((moonHNormFallback - 0.06f) / 0.22f).coerceIn(0f, 1f)) * 0.78f
                                drawLivingAstronomicalMoon(
                                    center = Offset(moonCx, moonCy),
                                    radius = moonR,
                                    phaseFraction = lunarPhase.phaseFraction.toFloat(),
                                    illumination = moonIllumination,
                                    isWaxing = lunarPhase.isWaxing,
                                    breathPulse = breathPulse,
                                    visibility = mv * (1f - liveOvercastFrac * 0.25f),
                                    isWhiteDay = isWhiteDayMoon,
                                    lunarEclipseMag = if (liveEclipse.isLunar) liveEclipse.magnitude else 0f,
                                    lunarEclipseProgress = if (liveEclipse.isLunar) liveEclipse.progress else 0.5f,
                                    lowMoonRedTint = lowMoonRedFallback
                                )
                            }
                        } else null
                    )
                }
            }

            // 2D-1. Real Live Weather Atmosphere Overlay (rain, glass condensation beads, snow, synchronized lightning bolts, fog)
            if (cardGradientEnabled && weatherSnapshot.isLiveLoaded) {
                drawLiveWeatherAtmosphere(
                    condition = weatherSnapshot.condition,
                    ambientOrbit = ambientOrbit,
                    animateMotion = use3dParallax,
                    timeSeconds = shaderTimeSeconds.floatValue,
                    stormIntensity = liveStormIntensity,
                    strikeState = thunderStrike
                )
            }

            // 2E. Delicate text-side depth vignette so Arabic/English typography stays crystal-crisp continuously
            val textSideX = if (isRtl) size.width * 0.85f else size.width * 0.15f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF020B12).copy(alpha = if (renderedWithGpuShader) skyState.textScrimAlpha + 0.08f else skyState.textScrimAlpha),
                        Color.Transparent
                    ),
                    center = Offset(textSideX, size.height * 0.56f),
                    radius = size.width * 0.58f
                )
            )

            // 2F. Top optical glass specular sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = skyState.glassSheenAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.24f
                )
            )

            // Living Astronomical Moon for classic emerald fallback mode only
            // (In living sky mode, the Moon lives strictly BEHIND clouds, rain, and overcast!)
            if (!cardGradientEnabled && effectiveMoonVisible) {
                val moonCx = livingMoonPos.x
                val moonCy = livingMoonPos.y
                val moonR = 12.2.dp.toPx()
                val breathPulse = 1f + 0.055f * sin((ambientOrbit * 1.2f).toDouble()).toFloat()
                val moonHNormEmerald = ((size.height * 0.892f - moonCy) / (size.height * 0.892f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                val lowMoonRedEmerald = (1f - ((moonHNormEmerald - 0.06f) / 0.22f).coerceIn(0f, 1f)) * 0.78f
                drawLivingAstronomicalMoon(
                    center = Offset(moonCx, moonCy),
                    radius = moonR,
                    phaseFraction = lunarPhase.phaseFraction.toFloat(),
                    illumination = moonIllumination,
                    isWaxing = lunarPhase.isWaxing,
                    breathPulse = breathPulse,
                    visibility = mv,
                    isWhiteDay = isWhiteDayMoon,
                    lunarEclipseMag = if (liveEclipse.isLunar) liveEclipse.magnitude else 0f,
                    lunarEclipseProgress = if (liveEclipse.isLunar) liveEclipse.progress else 0.5f,
                    lowMoonRedTint = lowMoonRedEmerald
                )
            }

            // Floating ambient celestial stardust glints inside the hero backdrop
            if (use3dParallax) {
                val particleAnchors = listOf(
                    0.16f to 0.24f,
                    0.34f to 0.18f,
                    0.52f to 0.30f,
                    0.72f to 0.22f,
                    0.22f to 0.78f,
                    0.46f to 0.82f,
                    0.66f to 0.72f,
                    0.88f to 0.52f
                )
                particleAnchors.forEachIndexed { idx, (ax, ay) ->
                    val phase = ambientOrbit + idx * 0.85f
                    val px = size.width * ax + sin(phase.toDouble()).toFloat() * 7.dp.toPx() * intensity
                    val py = size.height * ay + cos((phase * 0.9f).toDouble()).toFloat() * 5.dp.toPx() * intensity
                    val alpha = (0.22f + 0.32f * ((sin((phase * 1.4f).toDouble()).toFloat() + 1f) * 0.5f))
                        .coerceIn(0.12f, 0.65f)
                    val glowR = (if (idx % 2 == 0) 5.5.dp else 4.dp).toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF8DF).copy(alpha = alpha),
                                orbGlowColor.copy(alpha = alpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(px, py),
                            radius = glowR
                        ),
                        radius = glowR,
                        center = Offset(px, py)
                    )
                }
            }

            // Rotating Holographic Islamic Celestial Seal & Twin Orbit Halo (classic emerald card mode only — keeps living sky & moon unobstructed!)
            if (use3dParallax && !cardGradientEnabled) {
                val sealCx = size.width * (0.78f + waveX * 0.02f)
                val sealCy = size.height * (0.50f + waveY * 0.02f)
                val sealR = size.minDimension * 0.44f
                val sealRotDeg = (ambientOrbit * (180.0 / PI)).toFloat() * 0.5f
                val sealAlpha = 0.095f
                rotate(degrees = sealRotDeg, pivot = Offset(sealCx, sealCy)) {
                    drawRubElHizb(
                        cx = sealCx,
                        cy = sealCy,
                        radius = sealR,
                        color = accentPrimary.copy(alpha = sealAlpha * intensity.coerceAtMost(1.25f)),
                        strokeWidthPx = 1.0.dp.toPx()
                    )
                    drawCircle(
                        color = accentSecondary.copy(alpha = sealAlpha * 0.85f * intensity.coerceAtMost(1.25f)),
                        radius = sealR * 1.14f,
                        center = Offset(sealCx, sealCy),
                        style = Stroke(width = 0.85.dp.toPx())
                    )
                }
            }
        }

        // 3. Prismatic prayer-harmonized outer rim border (tilt-reactive foil when enabled)
        val borderBrush = remember(useGyroFoilRim, celestialFx.preset, gyroTilt.x, gyroTilt.y, accentPrimary, accentSecondary) {
            Brush.linearGradient(
                colors = if (useGyroFoilRim) {
                    listOf(
                        accentPrimary,
                        Color.White.copy(alpha = 0.88f),
                        celestialFx.preset.ringColor.takeIf { it != Color.Transparent } ?: accentSecondary,
                        accentSecondary.copy(alpha = 0.65f),
                        accentPrimary.copy(alpha = 0.90f)
                    )
                } else {
                    listOf(
                        accentPrimary.copy(alpha = 0.94f),
                        Color.White.copy(alpha = 0.56f),
                        accentSecondary.copy(alpha = 0.60f),
                        accentPrimary.copy(alpha = 0.64f)
                    )
                },
                start = Offset(if (useGyroFoilRim) gyroTilt.x * 260f else 0f, if (useGyroFoilRim) gyroTilt.y * 180f else 0f),
                end = Offset(480f + if (useGyroFoilRim) -gyroTilt.x * 260f else 0f, 320f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = if (useGyroFoilRim) 1.75.dp else 1.4.dp,
                    brush = borderBrush,
                    shape = heroShape
                )
        )

        // 4. Foreground Content Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Crystal Emerald-Gold "Next Prayer" badge + Sleek Tahajjud Shortcut Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(pillBgTone.copy(alpha = 0.56f), pillBgTone.copy(alpha = 0.34f))
                                )
                            )
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(accentPrimary.copy(alpha = 0.78f), Color.White.copy(alpha = 0.38f))
                                ),
                                RoundedCornerShape(50)
                            )
                            .then(
                                if (previewPrayer != null) {
                                    Modifier.clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        NoorSkyHarmonyStore.setPreviewPrayer(null)
                                    }
                                } else Modifier
                            )
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = prayerIcon(effectivePrayer),
                            contentDescription = null,
                            tint = accentPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (previewPrayer != null) {
                                L10n.pick(lang, "معاينة: ${L10n.prayerName(effectivePrayer, lang)} · حي", "Preview: ${L10n.prayerName(effectivePrayer, lang)} · Live")
                            } else {
                                L10n.pick(lang, "الصلاة القادمة", "Next Prayer", "Keyingi namoz")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFFF8E8),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (weatherSnapshot.isLiveLoaded && previewPrayer == null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(pillBgTone.copy(alpha = 0.52f))
                                .border(0.9.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showWeatherSheet = true
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("hero_live_weather_badge")
                        ) {
                            Icon(
                                imageVector = weatherSnapshot.condition.icon(),
                                contentDescription = weatherSnapshot.condition.label(lang),
                                tint = Color(0xFFFFF6DC),
                                modifier = Modifier.size(14.dp)
                            )
                            weatherSnapshot.temperatureC?.roundToInt()?.let { temp ->
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "$temp°",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Compact Jewel Tahajjud & Adhkar Quick Shortcut Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(accentPrimary.copy(alpha = 0.24f), pillBgTone.copy(alpha = 0.52f))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(accentPrimary.copy(alpha = 0.88f), Color.White.copy(alpha = 0.42f))
                            ),
                            RoundedCornerShape(50)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenTahajjudReminders()
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                        .testTag("home_tahajjud_reminders_shortcut")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = accentPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = L10n.pick(lang, "التهجد", "Tahajjud", "Tahajjud"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", tahajjudHour, tahajjudMinute),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFF6D6),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Main Centerpiece: Clean Prayer Typography leaving the Living Sky completely unobstructed
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = L10n.prayerName(nextInfo.nextPrayer, lang),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 33.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = L10n.formatCountdown(nextInfo.remainingMillis, lang),
                    style = TextStyle(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.White,
                                accentPrimary,
                                accentSecondary
                            )
                        )
                    ),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Exact Prayer Time + Optional Iqamah / Moon Phase Glass Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(pillBgTone.copy(alpha = 0.50f))
                            .border(0.9.dp, accentPrimary.copy(alpha = 0.68f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = accentPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = L10n.formatPrayerTime(
                                millis = nextInfo.nextPrayerMillis,
                                timeZoneId = timezoneId,
                                lang = lang,
                                is24Hour = is24Hour,
                                includeSeconds = true
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    if (moonTargetVisible) {
                        val moonShortLabelAr = when {
                            liveEclipse.isActive && liveEclipse.isLunar -> "خسوف القمر"
                            liveEclipse.isActive && liveEclipse.isSolar -> "كسوف الشمس"
                            lunarPhase.ageDays in 26.0..28.3 -> "العرجون القديم"
                            else -> lunarPhase.phaseNameAr.substringBefore(" ")
                        }
                        val moonShortLabelEn = when {
                            liveEclipse.isActive && liveEclipse.isLunar -> "Lunar Eclipse"
                            liveEclipse.isActive && liveEclipse.isSolar -> "Solar Eclipse"
                            else -> "${hijriNow.day} $hijriMonthLabel · ${lunarPhase.illuminationPercent.roundToInt()}%"
                        }
                        Text(
                            text = L10n.pick(
                                lang,
                                "☾ $moonShortLabelAr · ${hijriNow.day} $hijriMonthLabel",
                                "☾ $moonShortLabelEn"
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                liveEclipse.isActive && liveEclipse.isLunar -> Color(0xFFFFB496)
                                liveEclipse.isActive && liveEclipse.isSolar -> Color(0xFFFFE0A3)
                                isWhiteDayMoon -> Color(0xFFFFF1B8)
                                else -> accentPrimary.copy(alpha = 0.96f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showWeatherSheet = true
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("hero_live_moon_pill")
                        )
                    } else if (iqamahDelayMinutes > 0) {
                        val iqTime = L10n.formatPrayerTime(
                            millis = nextInfo.nextPrayerMillis + iqamahDelayMinutes * 60_000L,
                            timeZoneId = timezoneId,
                            lang = lang,
                            is24Hour = is24Hour,
                            includeSeconds = false
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "إقامة $iqTime",
                                "Iqamah $iqTime",
                                "Iqomat $iqTime"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accentSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
    }

    if (showWeatherSheet) {
        LiveWeatherAndMoonSheet(
            snapshot = weatherSnapshot,
            lunarPhase = lunarPhase,
            hijriDay = hijriNow.day,
            hijriMonthLabel = hijriMonthLabel,
            latitude = latitude,
            longitude = longitude,
            lang = lang,
            onDismiss = { showWeatherSheet = false }
        )
    }
}

/**
 * Computes a smooth 0..1 glow intensity for the sanctuary mosque dome & lanterns:
 * - Ramps gracefully from 0 → 1 during the final 5 minutes before any fard prayer
 * - Peaks at 1.0 at Adhan entry and fades serenely over the following 3 minutes
 * - Stays warmly lit (≥ 0.85) whenever Adhan / recitation audio is actively playing
 */
private fun computeAdhanMomentGlow(
    nextInfo: NextPrayerInfo,
    todaySchedule: DailyPrayerSchedule?,
    nowMillis: Long,
    isAudioPlaying: Boolean
): Float {
    val approachWindowMs = 5L * 60_000L
    val afterWindowMs = 3L * 60_000L
    var glow = 0f

    if (nextInfo.nextPrayer != PrayerName.SUNRISE && nextInfo.remainingMillis in 0L..approachWindowMs) {
        val raw = 1f - (nextInfo.remainingMillis.toFloat() / approachWindowMs.toFloat())
        // Smooth cubic ease so the dome warms gently then blooms radiantly in the last minute
        val eased = raw * raw * (3f - 2f * raw)
        glow = maxOf(glow, eased)
    }

    if (todaySchedule != null) {
        val fardTimes = listOf(
            todaySchedule.fajrMillis,
            todaySchedule.dhuhrMillis,
            todaySchedule.asrMillis,
            todaySchedule.maghribMillis,
            todaySchedule.ishaMillis
        )
        for (prayerTime in fardTimes) {
            val since = nowMillis - prayerTime
            if (since in 0L..afterWindowMs) {
                val u = since.toFloat() / afterWindowMs.toFloat()
                val fade = (cos(u * PI * 0.5).toFloat()).coerceIn(0f, 1f)
                glow = maxOf(glow, fade)
            }
        }
    }

    if (isAudioPlaying) {
        glow = maxOf(glow, 0.85f)
    }
    return glow.coerceIn(0f, 1f)
}

/**
 * Kept ready for instant restoration whenever the user asks to bring back the progress circle.
 * Luminous Emerald & Gold Circular Progress Dial with frosted glass medallion core,
 * 12 subtle celestial dial markers, glowing gold-to-emerald sweep arc, and orbiting pearl-star tip.
 */
@Composable
private fun CelestialOrbitalProgressRing(
    progress: Float,
    prayer: PrayerName,
    accentPrimary: Color,
    accentColor: Color,
    medallionTint: Color,
    shimmerPhase: Float,
    ambientOrbitState: State<Float>,
    show3dOrbitHalo: Boolean,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0.03f, 1f)
    val percent = (clamped * 100f).roundToInt().coerceIn(1, 100)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ambientOrbit = ambientOrbitState.value
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val strokePx = 7.5.dp.toPx()
            val outerGlowRadius = size.minDimension / 2f - strokePx * 0.9f

            // 0. 3D Outer Astrolabe Halo & Orbiting Luminous Satellite Dot
            if (show3dOrbitHalo) {
                val haloR = outerGlowRadius + 4.5.dp.toPx()
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentPrimary.copy(alpha = 0.66f),
                            Color.Transparent,
                            accentColor.copy(alpha = 0.50f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy)
                    ),
                    radius = haloR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                )
                val satX = cx + (haloR * cos(ambientOrbit.toDouble())).toFloat()
                val satY = cy + (haloR * sin(ambientOrbit.toDouble())).toFloat()
                drawCircle(
                    color = accentPrimary.copy(alpha = 0.95f),
                    radius = 2.6.dp.toPx(),
                    center = Offset(satX, satY)
                )
            }

            // 1. Frosted liquid glass circular medallion interior harmonized to prayer mood
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.24f),
                        medallionTint.copy(alpha = 0.58f),
                        Color(0xFF040C10).copy(alpha = 0.68f)
                    ),
                    center = Offset(cx - outerGlowRadius * 0.25f, cy - outerGlowRadius * 0.25f),
                    radius = outerGlowRadius * 1.35f
                ),
                radius = outerGlowRadius - strokePx * 0.55f,
                center = Offset(cx, cy)
            )

            // 2. Subtle inner Rub el Hizb star ornament inside the dial
            drawRubElHizb(
                cx = cx,
                cy = cy,
                radius = outerGlowRadius * 0.62f,
                color = accentPrimary.copy(alpha = 0.17f + shimmerPhase * 0.06f),
                strokeWidthPx = 0.85.dp.toPx()
            )

            // 3. Twelve delicate watch-face ticks around inner rim
            val tickOuter = outerGlowRadius - strokePx * 0.72f
            val tickInner = tickOuter - 4.dp.toPx()
            for (i in 0 until 12) {
                val angleRad = (i * 30.0 - 90.0) * PI / 180.0
                val isCardinal = i % 3 == 0
                val start = Offset(
                    cx + ((if (isCardinal) tickInner - 1.5.dp.toPx() else tickInner) * cos(angleRad)).toFloat(),
                    cy + ((if (isCardinal) tickInner - 1.5.dp.toPx() else tickInner) * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    cx + (tickOuter * cos(angleRad)).toFloat(),
                    cy + (tickOuter * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = if (isCardinal) accentPrimary.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.26f),
                    start = start,
                    end = end,
                    strokeWidth = if (isCardinal) 1.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val arcTopLeft = Offset(cx - outerGlowRadius, cy - outerGlowRadius)
            val arcSize = Size(outerGlowRadius * 2f, outerGlowRadius * 2f)

            // 4. Translucent glass orbital ring track
            drawArc(
                color = Color.White.copy(alpha = 0.19f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // 5. Soft radiant bloom behind active progress arc
            val sweepAngle = 360f * clamped
            drawArc(
                color = accentPrimary.copy(alpha = 0.26f + shimmerPhase * 0.10f),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx + 5.dp.toPx(), cap = StrokeCap.Round)
            )

            // 6. Luminous prayer-harmonized active progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to accentColor,
                    0.35f to accentPrimary,
                    0.75f to Color(0xFFFFFCF4),
                    1.0f to accentColor,
                    center = Offset(cx, cy)
                ),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // 7. Orbiting luminous pearl star orb at the exact tip of the arc
            val tipRad = (-90.0 + sweepAngle) * PI / 180.0
            val tipX = cx + (outerGlowRadius * cos(tipRad)).toFloat()
            val tipY = cy + (outerGlowRadius * sin(tipRad)).toFloat()

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xEEFFFDF5), accentPrimary.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(tipX, tipY),
                    radius = 10.dp.toPx()
                ),
                radius = 10.dp.toPx(),
                center = Offset(tipX, tipY)
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = Offset(tipX, tipY)
            )
        }

        // Inner Dial Content: Glowing Prayer Icon + Percentage + Label
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentPrimary.copy(alpha = 0.22f))
                    .border(0.75.dp, accentPrimary.copy(alpha = 0.68f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = prayerIcon(prayer),
                    contentDescription = null,
                    tint = accentPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "$percent%",
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                    brush = Brush.horizontalGradient(
                        listOf(Color.White, accentPrimary)
                    )
                )
            )
            Text(
                text = L10n.pick(lang, "تقدم الوقت", "Elapsed", "Vaqt"),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1
            )
        }
    }
}

private data class PrayerHeroPalette(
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
    val washAlphaBottom: Float
)

private fun prayerHeroPalette(prayer: PrayerName, gradientEnabled: Boolean): PrayerHeroPalette {
    if (!gradientEnabled) {
        return PrayerHeroPalette(
            skyTop = Color(0xFF06281F),
            skyMid = Color(0xFF0B4131),
            skyBottom = Color(0xFF041913),
            orbGlow = Color(0xFF1F9D75),
            horizonGlow = Color(0xFF147255),
            accentPrimary = GoldBright,
            accentSecondary = EmeraldSoft,
            shadowColor = EmeraldDeep,
            pillBackdrop = Color(0xFF06241B),
            washAlphaTop = 0.42f,
            washAlphaMid = 0.32f,
            washAlphaBottom = 0.44f
        )
    }
    return when (prayer) {
        PrayerName.FAJR -> PrayerHeroPalette(
            skyTop = Color(0xFF060E2B),        // Deep astronomical pre-dawn indigo
            skyMid = Color(0xFF132C63),        // Clear cobalt dawn sky
            skyBottom = Color(0xFF283A6E),     // Pale violet-blue first-light horizon
            orbGlow = Color(0xFF9AC2FF),
            horizonGlow = Color(0xFF6B98EC),
            accentPrimary = Color(0xFFF6E3A8), // Moonlight champagne
            accentSecondary = Color(0xFF84D6FF), // Crisp starlight cyan
            shadowColor = Color(0xFF0A1B47),
            pillBackdrop = Color(0xFF091636),
            washAlphaTop = 0.88f,
            washAlphaMid = 0.82f,
            washAlphaBottom = 0.86f
        )
        PrayerName.SUNRISE -> PrayerHeroPalette(
            skyTop = Color(0xFF232B63),        // Cool twilight blue zenith
            skyMid = Color(0xFF8C446E),        // Authentic Belt of Venus rose-magenta
            skyBottom = Color(0xFFE68646),     // Luminous apricot-gold sunrise horizon
            orbGlow = Color(0xFFFFD8A3),
            horizonGlow = Color(0xFFFFAD66),
            accentPrimary = Color(0xFFFFE1A8), // Sunlit rose-champagne
            accentSecondary = Color(0xFFFFA3B5), // Dawn rose-gold
            shadowColor = Color(0xFF5A2A46),
            pillBackdrop = Color(0xFF281938),
            washAlphaTop = 0.86f,
            washAlphaMid = 0.82f,
            washAlphaBottom = 0.88f
        )
        PrayerName.DHUHR -> PrayerHeroPalette(
            skyTop = Color(0xFF0E6BB3),        // Vivid sunlit cerulean-azure sky
            skyMid = Color(0xFF168FA8),        // Bright clear sky-teal transition
            skyBottom = Color(0xFF0C5C59),     // Refined Islamic teal grounding
            orbGlow = Color(0xFFFFF5B8),
            horizonGlow = Color(0xFF5CE2D6),
            accentPrimary = Color(0xFFFFEB99), // Bright zenith sunlight gold
            accentSecondary = Color(0xFF82F0DE), // Crystal sky-mint
            shadowColor = Color(0xFF084B6E),
            pillBackdrop = Color(0xFF07314A),
            washAlphaTop = 0.86f,
            washAlphaMid = 0.80f,
            washAlphaBottom = 0.82f
        )
        PrayerName.ASR -> PrayerHeroPalette(
            skyTop = Color(0xFF10545E),        // Clear teal-slate afternoon zenith
            skyMid = Color(0xFF8A6522),        // Rich golden-hour olive-amber
            skyBottom = Color(0xFFCA801D),     // Warm glowing honey-gold horizon
            orbGlow = Color(0xFFFFDF78),
            horizonGlow = Color(0xFFFFBA42),
            accentPrimary = Color(0xFFFFE68C), // Warm sunlit gold
            accentSecondary = Color(0xFFF7B44D), // Burnished amber
            shadowColor = Color(0xFF5C3E10),
            pillBackdrop = Color(0xFF26200E),
            washAlphaTop = 0.82f,
            washAlphaMid = 0.78f,
            washAlphaBottom = 0.86f
        )
        PrayerName.MAGHRIB -> PrayerHeroPalette(
            skyTop = Color(0xFF201038),        // Royal twilight indigo-plum
            skyMid = Color(0xFF8C2538),        // Fiery velvet crimson-magenta
            skyBottom = Color(0xFFDD681E),     // Molten copper-gold sunset horizon
            orbGlow = Color(0xFFFFB463),
            horizonGlow = Color(0xFFFF852E),
            accentPrimary = Color(0xFFFFDA8A), // Sunset gold
            accentSecondary = Color(0xFFFF905C), // Warm copper-coral
            shadowColor = Color(0xFF4A1522),
            pillBackdrop = Color(0xFF2B101E),
            washAlphaTop = 0.88f,
            washAlphaMid = 0.84f,
            washAlphaBottom = 0.88f
        )
        PrayerName.ISHA -> PrayerHeroPalette(
            skyTop = Color(0xFF070C26),        // Velvet cosmic midnight navy
            skyMid = Color(0xFF102047),        // Rich royal sapphire
            skyBottom = Color(0xFF0A2E3B),     // Midnight teal-emerald depth
            orbGlow = Color(0xFFA0CCFF),
            horizonGlow = Color(0xFF4EA4D6),
            accentPrimary = Color(0xFFF6E3A6), // Soft champagne starlight
            accentSecondary = Color(0xFF72D8D2), // Moonlit turquoise-teal
            shadowColor = Color(0xFF061129),
            pillBackdrop = Color(0xFF08142B),
            washAlphaTop = 0.90f,
            washAlphaMid = 0.84f,
            washAlphaBottom = 0.86f
        )
    }
}


/**
 * Renders a live, astronomically accurate Moon sphere whose lit terminator curve,
 * surface maria shading, corona halo, and glow intensity all respond directly to
 * the real synodic lunar age ([phaseFraction] 0.0 = New Moon, 0.5 = Full Moon).
 */
private fun DrawScope.drawLivingAstronomicalMoon(
    center: Offset,
    radius: Float,
    phaseFraction: Float,
    illumination: Float,
    isWaxing: Boolean,
    breathPulse: Float,
    visibility: Float = 1f,
    isWhiteDay: Boolean = false,
    lunarEclipseMag: Float = 0f,
    lunarEclipseProgress: Float = 0.5f,
    lowMoonRedTint: Float = 0f
) {
    val vis = visibility.coerceIn(0f, 1f)
    if (vis <= 0.01f) return
    val safeIllum = illumination.coerceIn(0f, 1f)
    val redWeight = maxOf(lowMoonRedTint.coerceIn(0f, 1f), lunarEclipseMag.coerceIn(0f, 1f) * 0.95f)
    val isThinCrescent = safeIllum < 0.22f
    val haloTint = when {
        redWeight > 0.25f -> Color(0xFFFF8C5A)
        isThinCrescent -> Color(0xFFFFEAC0)
        isWhiteDay -> Color(0xFFFFF2C2)
        else -> Color(0xFFFFF8DF)
    }
    val coronaOuterTint = if (redWeight > 0.25f) Color(0xFFB53B1E) else Color(0xFFDCEBFF)
    val surfacePeak = when {
        redWeight > 0.25f -> Color(0xFFFFD8BA)
        isThinCrescent -> Color(0xFFFFF8E2)
        else -> Color(0xFFFFFEF8)
    }
    val surfaceMid = if (redWeight > 0.25f) Color(0xFFE07D4F) else Color(0xFFF6ECCF)
    val surfaceEdge = if (redWeight > 0.25f) Color(0xFF9C361C) else Color(0xFFD4C59F)

    // 1. Subtle multi-stage atmospheric moonlight halo (boosted softly on the White Days 13–15!)
    val whiteDayBoost = if (isWhiteDay) 1.18f else 1f
    val outerHaloR = radius * (1.65f + safeIllum * 1.55f) * breathPulse * whiteDayBoost
    val outerHaloAlpha = ((0.03f + safeIllum * 0.19f) * vis * whiteDayBoost).coerceIn(0f, 0.27f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                haloTint.copy(alpha = outerHaloAlpha),
                coronaOuterTint.copy(alpha = outerHaloAlpha * 0.35f),
                Color.Transparent
            ),
            center = center,
            radius = outerHaloR
        ),
        radius = outerHaloR,
        center = center
    )

    // Prismatic 22-degree ice-crystal moonlight halo on Gibbous / Full Moon nights (stronger on White Days 13–15)
    drawPrismaticLunarHalo22(
        center = center,
        radius = radius,
        illumination = safeIllum,
        breathPulse = breathPulse,
        visibility = vis,
        isWhiteDay = isWhiteDay
    )

    val litBiasDir = if (isWaxing) 1f else -1f
    val phaseGlowScale = (0.30f + safeIllum * 0.70f).coerceIn(0.30f, 1f)
    val coronaOffset = radius * (1f - safeIllum) * 0.34f * litBiasDir
    val innerCoronaR = radius * (1.14f + safeIllum * 0.44f) * breathPulse
    val innerCoronaAlpha = ((0.05f + safeIllum * 0.24f) * vis * phaseGlowScale).coerceIn(0f, 0.30f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                surfacePeak.copy(alpha = innerCoronaAlpha),
                surfaceMid.copy(alpha = innerCoronaAlpha * 0.32f),
                Color.Transparent
            ),
            center = Offset(center.x + coronaOffset, center.y),
            radius = innerCoronaR
        ),
        radius = innerCoronaR,
        center = Offset(center.x + coronaOffset, center.y)
    )

    val moonClipPath = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }

    // Real near-side Lunar Maria coordinates (normalized to moon radius)
    val mariaSpecs = listOf(
        Triple(-0.36f, -0.06f, 0.26f) to 0.22f, // Oceanus Procellarum
        Triple(-0.22f, -0.32f, 0.23f) to 0.26f, // Mare Imbrium
        Triple(0.08f, -0.32f, 0.16f) to 0.22f,  // Mare Serenitatis
        Triple(0.24f, -0.04f, 0.19f) to 0.24f,  // Mare Tranquillitatis
        Triple(0.42f, 0.14f, 0.14f) to 0.20f,   // Mare Fecunditatis
        Triple(0.26f, 0.26f, 0.11f) to 0.18f,   // Mare Nectaris
        Triple(0.50f, -0.22f, 0.11f) to 0.25f,  // Mare Crisium
        Triple(-0.18f, 0.22f, 0.19f) to 0.18f,  // Mare Nubium
        Triple(-0.42f, 0.28f, 0.13f) to 0.18f,  // Mare Humorum
        Triple(0.00f, -0.04f, 0.12f) to 0.16f,  // Mare Vaporum
        Triple(-0.04f, -0.60f, 0.18f) to 0.16f  // Mare Frigoris
    )

    clipPath(moonClipPath) {
        // 2. Subtle translucent Da Vinci Earthshine (avoids harsh opaque black cookie on twilight skies)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF2F446E).copy(alpha = 0.28f * vis),
                    Color(0xFF152544).copy(alpha = 0.44f * vis)
                ),
                center = Offset(center.x - radius * 0.18f, center.y - radius * 0.18f),
                radius = radius * 1.48f
            ),
            radius = radius,
            center = center
        )
        mariaSpecs.forEach { (geom, alpha) ->
            val (mx, my, mr) = geom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A1222).copy(alpha = alpha * 0.55f * vis),
                        Color.Transparent
                    ),
                    center = Offset(center.x + mx * radius, center.y + my * radius),
                    radius = mr * radius
                ),
                radius = mr * radius,
                center = Offset(center.x + mx * radius, center.y + my * radius)
            )
        }

        // 3. High-resolution (72-segment) exact spherical terminator path for the sunlit hemisphere
        if (safeIllum > 0.004f) {
            val cosPhase = cos(2.0 * PI * phaseFraction).toFloat()
            val steps = 72
            val litPath = Path()
            if (isWaxing) {
                for (i in 0..steps) {
                    val t = -1f + (2f * i / steps)
                    val y = t * radius
                    val xEdge = sqrt((1f - t * t).coerceAtLeast(0f)) * radius
                    if (i == 0) litPath.moveTo(center.x + xEdge, center.y + y)
                    else litPath.lineTo(center.x + xEdge, center.y + y)
                }
                for (i in steps downTo 0) {
                    val t = -1f + (2f * i / steps)
                    val y = t * radius
                    val xTerm = sqrt((1f - t * t).coerceAtLeast(0f)) * radius * cosPhase
                    litPath.lineTo(center.x + xTerm, center.y + y)
                }
            } else {
                for (i in 0..steps) {
                    val t = -1f + (2f * i / steps)
                    val y = t * radius
                    val xEdge = sqrt((1f - t * t).coerceAtLeast(0f)) * radius
                    if (i == 0) litPath.moveTo(center.x - xEdge, center.y + y)
                    else litPath.lineTo(center.x - xEdge, center.y + y)
                }
                for (i in steps downTo 0) {
                    val t = -1f + (2f * i / steps)
                    val y = t * radius
                    val xTerm = sqrt((1f - t * t).coerceAtLeast(0f)) * radius * (-cosPhase)
                    litPath.lineTo(center.x + xTerm, center.y + y)
                }
            }
            litPath.close()

            clipPath(litPath) {
                val litHighlightAlpha = ((0.88f + safeIllum * 0.12f) * vis).coerceIn(0f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            surfacePeak.copy(alpha = litHighlightAlpha),
                            surfaceMid.copy(alpha = litHighlightAlpha),
                            surfaceEdge.copy(alpha = 0.96f * vis)
                        ),
                        center = Offset(
                            center.x + (if (isWaxing) 0.30f else -0.30f) * radius,
                            center.y - 0.16f * radius
                        ),
                        radius = radius * 1.48f
                    ),
                    radius = radius,
                    center = center
                )

                val mariaColor = Color(0xFF91876E)
                mariaSpecs.forEach { (geom, alpha) ->
                    val (mx, my, mr) = geom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                mariaColor.copy(alpha = alpha * vis),
                                mariaColor.copy(alpha = alpha * 0.42f * vis),
                                Color.Transparent
                            ),
                            center = Offset(center.x + mx * radius, center.y + my * radius),
                            radius = mr * radius
                        ),
                        radius = mr * radius,
                        center = Offset(center.x + mx * radius, center.y + my * radius)
                    )
                }

                // Realistic impact craters with subtle shadow-rim relief
                val craters = listOf(
                    Triple(-0.28f, 0.04f, 0.055f),  // Copernicus
                    Triple(-0.44f, 0.02f, 0.036f),  // Kepler
                    Triple(-0.10f, -0.52f, 0.048f), // Plato
                    Triple(-0.56f, -0.24f, 0.032f), // Aristarchus
                    Triple(-0.14f, 0.72f, 0.070f),  // Clavius
                    Triple(-0.72f, 0.04f, 0.045f)   // Grimaldi
                )
                craters.forEach { (cxOff, cyOff, crFrac) ->
                    val cPos = Offset(center.x + cxOff * radius, center.y + cyOff * radius)
                    val cr = crFrac * radius
                    drawCircle(
                        color = Color(0xFF7B725D).copy(alpha = 0.28f * vis),
                        radius = cr,
                        center = cPos
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.34f * vis),
                        radius = cr * 0.92f,
                        center = Offset(cPos.x + cr * 0.16f, cPos.y - cr * 0.12f),
                        style = Stroke(width = 0.5.dp.toPx())
                    )
                }

                // Iconic Tycho crater + delicate radiating ejecta rays across the southern highlands
                val tycho = Offset(center.x - 0.10f * radius, center.y + 0.56f * radius)
                val rayAngles = listOf(-120.0, -78.0, -32.0, 22.0, 148.0, -155.0)
                val rayAlpha = (0.28f * safeIllum * vis).coerceIn(0f, 0.30f)
                rayAngles.forEachIndexed { idx, deg ->
                    val rad = deg * PI / 180.0
                    val rLen = radius * (if (idx % 2 == 0) 0.42f else 0.28f)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = rayAlpha), Color.Transparent),
                            start = tycho,
                            end = Offset(tycho.x + (cos(rad) * rLen).toFloat(), tycho.y + (sin(rad) * rLen).toFloat())
                        ),
                        start = tycho,
                        end = Offset(tycho.x + (cos(rad) * rLen).toFloat(), tycho.y + (sin(rad) * rLen).toFloat()),
                        strokeWidth = 0.65.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.68f * safeIllum * vis),
                            Color.Transparent
                        ),
                        center = tycho,
                        radius = radius * 0.18f
                    ),
                    radius = radius * 0.18f,
                    center = tycho
                )

                // Curved Earth umbra shadow during real Blood Moon Lunar Eclipse (Canvas fallback)
                if (lunarEclipseMag > 0.01f) {
                    val ecMag = lunarEclipseMag.coerceIn(0f, 1f)
                    val umbraCx = center.x + (1.90f - lunarEclipseProgress.coerceIn(0f, 1f) * 3.80f) * radius
                    val umbraCy = center.y + 0.08f * radius
                    val umbraR = radius * (1.15f + ecMag * 0.55f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF4A0D07).copy(alpha = 0.90f * ecMag * vis),
                                Color(0xFFB63210).copy(alpha = 0.72f * ecMag * vis),
                                Color(0xFFE06424).copy(alpha = 0.30f * ecMag * vis),
                                Color.Transparent
                            ),
                            center = Offset(umbraCx, umbraCy),
                            radius = umbraR
                        ),
                        radius = umbraR,
                        center = Offset(umbraCx, umbraCy)
                    )
                }
            }

            // Soft feathered spherical penumbra falloff across the shadow terminator (lighter on razor-thin old crescents)
            if (safeIllum < 0.96f) {
                val penumbraScale = if (isThinCrescent) 0.14f else 0.30f
                val penumbraAlpha = (penumbraScale * (1f - safeIllum) * vis).coerceIn(0f, 0.32f)
                drawCircle(
                    brush = Brush.horizontalGradient(
                        colors = if (isWaxing) {
                            listOf(Color(0xFF0A1426).copy(alpha = penumbraAlpha), Color.Transparent)
                        } else {
                            listOf(Color.Transparent, Color(0xFF0A1426).copy(alpha = penumbraAlpha))
                        },
                        startX = center.x - radius,
                        endX = center.x + radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }
    }

    // 4. Delicate silver-gold limb aureole brightening cleanly with lunar age
    drawCircle(
        color = haloTint.copy(alpha = ((0.14f + safeIllum * 0.42f) * vis).coerceIn(0f, 0.56f)),
        radius = radius,
        center = center,
        style = Stroke(width = 0.78.dp.toPx())
    )
}
