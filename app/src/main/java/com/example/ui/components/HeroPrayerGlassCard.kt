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
import androidx.compose.runtime.remember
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
import com.example.domain.model.AppLanguage
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.PrayerName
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
    }
    val celestialFx by NoorCelestialStore.state.collectAsState()
    val luxuryFx by NoorLuxuryDesignStore.state.collectAsState()
    val cardGradientEnabled by NoorSkyHarmonyStore.cardGradientEnabled.collectAsState()
    val liveMoonEnabled by NoorSkyHarmonyStore.moonEnabled.collectAsState()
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

    // Live device tilt 3D parallax (enabled by default, cleanly toggleable OFF in Settings)
    val gyroTilt = rememberGyroParallaxState(
        enabled = use3dParallax || useGyroFoilRim || luxuryFx.liquidGoldEngravingEnabled
    )

    val isNightPhase = nextInfo.nextPrayer == PrayerName.FAJR || nextInfo.nextPrayer == PrayerName.ISHA
    val moonTargetVisible = liveMoonEnabled && isNightPhase
    val moonVisibilityState = animateFloatAsState(
        targetValue = if (moonTargetVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 1200),
        label = "night_moon_visibility"
    )
    val currentMinuteBucket = System.currentTimeMillis() / 60_000L
    val lunarPhase = remember(currentMinuteBucket) {
        LunarAstronomyEngine.computeLunarPhase(System.currentTimeMillis())
    }
    val moonIllumination = (lunarPhase.illuminationPercent / 100.0).toFloat().coerceIn(0f, 1f)
    val heroAccessibilityDesc = remember(
        lang,
        nextInfo.nextPrayer,
        nextInfo.remainingMillis / 1000L,
        moonTargetVisible,
        lunarPhase.phaseNameAr,
        lunarPhase.phaseNameEn,
        lunarPhase.illuminationPercent
    ) {
        buildString {
            append(L10n.pick(lang, "الصلاة القادمة: ", "Next prayer: "))
            append(L10n.prayerName(nextInfo.nextPrayer, lang))
            append(" — ")
            append(L10n.formatCountdown(nextInfo.remainingMillis, lang))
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

    // 1B. Cinematic multi-layer palette tailored per prayer (pure emerald when card gradient toggle is OFF)
    val targetPalette = remember(cardGradientEnabled, nextInfo.nextPrayer) {
        prayerHeroPalette(
            prayer = nextInfo.nextPrayer,
            gradientEnabled = cardGradientEnabled
        )
    }
    val skyTop by animateColorAsState(targetPalette.skyTop, tween(1100), label = "hero_sky_top")
    val skyMid by animateColorAsState(targetPalette.skyMid, tween(1100), label = "hero_sky_mid")
    val skyBottom by animateColorAsState(targetPalette.skyBottom, tween(1100), label = "hero_sky_bottom")
    val orbGlowColor by animateColorAsState(targetPalette.orbGlow, tween(1100), label = "hero_orb_glow")
    val horizonGlowColor by animateColorAsState(targetPalette.horizonGlow, tween(1100), label = "hero_horizon_glow")
    val accentPrimary by animateColorAsState(targetPalette.accentPrimary, tween(1100), label = "hero_accent_primary")
    val accentSecondary by animateColorAsState(targetPalette.accentSecondary, tween(1100), label = "hero_accent_secondary")
    val shadowTone by animateColorAsState(targetPalette.shadowColor, tween(1100), label = "hero_shadow_tone")
    val pillBgTone by animateColorAsState(targetPalette.pillBackdrop, tween(1100), label = "hero_pill_bg")
    val washTopAlpha by animateFloatAsState(targetPalette.washAlphaTop, tween(1100), label = "hero_wash_top_a")
    val washMidAlpha by animateFloatAsState(targetPalette.washAlphaMid, tween(1100), label = "hero_wash_mid_a")
    val washBotAlpha by animateFloatAsState(targetPalette.washAlphaBottom, tween(1100), label = "hero_wash_bot_a")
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
        // 1. Living 3D Parallax Royal Emerald & Golden Sunbeam Geometric Background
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

        // 2. Cinematic sky wash, progress-reactive horizon radiance, sculpted glass sheen & living astronomical moon
        val clampedProgress = nextInfo.progress.coerceIn(0f, 1f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ambientOrbit = ambientOrbitState.value
            val waveX = if (use3dParallax) (sin(ambientOrbit.toDouble()).toFloat() * 0.45f + gyroTilt.x * 0.85f) else 0f
            val waveY = if (use3dParallax) (cos(ambientOrbit.toDouble()).toFloat() * 0.45f + gyroTilt.y * 0.85f) else 0f
            val waveSlow = if (use3dParallax) sin((ambientOrbit * 0.5f).toDouble()).toFloat() else 0f
            val mv = moonVisibilityState.value.coerceIn(0f, 1f)

            // 2A. Rich multi-stop atmospheric sky layer (allows delicate Islamic geometric filigree to shine through without muddying the hue)
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to skyAtmosphere.first.copy(alpha = washTopAlpha),
                    0.50f to skyAtmosphere.second.copy(alpha = washMidAlpha),
                    1.0f to skyAtmosphere.third.copy(alpha = washBotAlpha)
                )
            )

            // 2B. Drifting celestial light source (zenith sun / golden-hour beam / nocturnal aura)
            val isZenithPrayer = nextInfo.nextPrayer == PrayerName.DHUHR
            val isHorizonPrayer = nextInfo.nextPrayer == PrayerName.SUNRISE ||
                nextInfo.nextPrayer == PrayerName.MAGHRIB ||
                nextInfo.nextPrayer == PrayerName.ASR
            val rayX = size.width * (when {
                isZenithPrayer -> 0.52f + waveX * 0.04f
                nextInfo.nextPrayer == PrayerName.ASR -> (if (isRtl) 0.24f else 0.76f) + waveX * 0.05f
                else -> (if (isRtl) 0.18f else 0.82f) + waveX * 0.04f
            })
            val rayY = size.height * (when {
                isZenithPrayer -> 0.06f + waveY * 0.03f
                isHorizonPrayer -> 0.82f + waveY * 0.03f
                else -> 0.16f + waveY * 0.04f
            })
            val orbStrength = (if (cardGradientEnabled) 0.24f else 0.16f) + clampedProgress * 0.08f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        orbGlowColor.copy(alpha = orbStrength.coerceAtMost(0.36f)),
                        horizonGlowColor.copy(alpha = orbStrength * 0.36f),
                        Color.Transparent
                    ),
                    center = Offset(rayX, rayY),
                    radius = size.width * (0.72f + waveSlow * 0.04f)
                )
            )

            // 2C. Progress-reactive lower horizon glow (deepens gently as the next prayer approaches)
            if (cardGradientEnabled) {
                val horizonAlpha = (when (nextInfo.nextPrayer) {
                    PrayerName.MAGHRIB -> 0.30f
                    PrayerName.SUNRISE -> 0.28f
                    PrayerName.ASR -> 0.24f
                    PrayerName.FAJR -> 0.16f
                    PrayerName.DHUHR -> 0.12f
                    PrayerName.ISHA -> 0.14f
                }) + clampedProgress * 0.09f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            horizonGlowColor.copy(alpha = horizonAlpha * 0.45f),
                            horizonGlowColor.copy(alpha = horizonAlpha.coerceAtMost(0.42f))
                        ),
                        startY = size.height * 0.40f,
                        endY = size.height
                    )
                )
            }

            // 2D. Living Sky Scene: Sun/Horizon Orb, Crepuscular Light Shafts, Drifting Parallax Clouds, Distant Hills & Gliding Birds
            if (cardGradientEnabled) {
                drawLivingSkyAtmosphere(
                    prayer = nextInfo.nextPrayer,
                    ambientOrbit = ambientOrbit,
                    waveX = waveX,
                    waveY = waveY,
                    progress = clampedProgress,
                    isRtl = isRtl,
                    horizonGlow = horizonGlowColor,
                    orbGlow = orbGlowColor,
                    accentPrimary = accentPrimary,
                    animateMotion = use3dParallax
                )
            }

            // 2E. Delicate text-side depth vignette so Arabic/English typography stays crystal-crisp on every prayer
            val textSideX = if (isRtl) size.width * 0.85f else size.width * 0.15f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF020B0E).copy(alpha = if (isHorizonPrayer) 0.28f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(textSideX, size.height * 0.56f),
                    radius = size.width * 0.62f
                )
            )

            // 2F. Top optical glass specular sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (cardGradientEnabled && nextInfo.nextPrayer == PrayerName.DHUHR) 0.17f else 0.11f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.26f
                )
            )

            // Living Astronomical Moon (STRICTLY night-only — hidden in daytime!) & twinkling starfield
            if (mv > 0.01f) {
                val moonCx = size.width * (if (isRtl) 0.175f else 0.825f) - waveX * 2.5.dp.toPx()
                val moonCy = size.height * 0.295f - waveY * 1.5.dp.toPx()
                val moonR = 12.8.dp.toPx()
                val breathPulse = 1f + 0.055f * sin((ambientOrbit * 1.2f).toDouble()).toFloat()

                // Gentle ambient night-sky glow brightening subtly from Hilal to Badr without washing out the card backdrop
                val skyMoonRadius = size.width * (0.30f + moonIllumination * 0.34f) * breathPulse
                val skyMoonAlpha = ((0.01f + moonIllumination * 0.085f) * mv).coerceIn(0f, 0.10f)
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

                val nightStars = listOf(
                    0.30f to 0.14f, 0.42f to 0.22f, 0.50f to 0.10f, 0.61f to 0.17f,
                    0.71f to 0.12f, 0.81f to 0.26f, 0.91f to 0.18f, 0.08f to 0.50f,
                    0.34f to 0.72f, 0.56f to 0.79f, 0.74f to 0.66f, 0.88f to 0.74f
                )
                val starContrast = (1f - moonIllumination * 0.32f).coerceIn(0.65f, 1f) * mv
                nightStars.forEachIndexed { idx, (sx, sy) ->
                    val tw = 0.35f + 0.65f * ((sin((ambientOrbit * 1.8f + idx * 1.15f).toDouble()).toFloat() + 1f) * 0.5f)
                    val isBrightStar = idx == 0 || idx == 3 || idx == 6
                    val starAlpha = (tw * (if (isBrightStar) 0.94f else 0.76f) * starContrast).coerceIn(0f, 0.94f)
                    val sr = (if (isBrightStar) 2.0.dp else if (idx % 3 == 0) 1.6.dp else 1.15.dp).toPx()
                    val starCenter = Offset(size.width * sx, size.height * sy)
                    drawCircle(
                        color = Color(0xFFFFFAE6).copy(alpha = starAlpha),
                        radius = sr,
                        center = starCenter
                    )
                    if (isBrightStar) {
                        val flareLen = sr * (2.8f + tw * 1.6f)
                        val flareStroke = 0.78.dp.toPx()
                        val flareColor = Color(0xFFFFF8DF).copy(alpha = starAlpha * 0.60f)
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

                // Delicate occasional shooting star gliding softly across the upper night sky
                val cycleNorm = (ambientOrbit / (2.0 * PI)).toFloat()
                if (use3dParallax && cycleNorm in 0.14f..0.28f) {
                    val u = ((cycleNorm - 0.14f) / 0.14f).coerceIn(0f, 1f)
                    val meteorAlpha = (sin(u * PI.toDouble()).toFloat() * 0.62f * mv).coerceIn(0f, 0.62f)
                    val headX = size.width * (0.78f - u * 0.42f)
                    val headY = size.height * (0.10f + u * 0.24f)
                    val tailX = headX + 34.dp.toPx()
                    val tailY = headY - 19.dp.toPx()
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFFFBF0).copy(alpha = meteorAlpha), Color.Transparent),
                            start = Offset(headX, headY),
                            end = Offset(tailX, tailY)
                        ),
                        start = Offset(headX, headY),
                        end = Offset(tailX, tailY),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = meteorAlpha),
                        radius = 1.7.dp.toPx(),
                        center = Offset(headX, headY)
                    )
                }

                drawLivingAstronomicalMoon(
                    center = Offset(moonCx, moonCy),
                    radius = moonR,
                    phaseFraction = lunarPhase.phaseFraction.toFloat(),
                    illumination = moonIllumination,
                    isWaxing = lunarPhase.isWaxing,
                    breathPulse = breathPulse,
                    visibility = mv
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

            // Rotating Holographic Islamic Celestial Seal & Twin Orbit Halo behind the glass
            if (use3dParallax) {
                val sealCx = size.width * (0.78f + waveX * 0.02f)
                val sealCy = size.height * (0.50f + waveY * 0.02f)
                val sealR = size.minDimension * 0.44f
                val sealRotDeg = (ambientOrbit * (180.0 / PI)).toFloat() * 0.5f
                rotate(degrees = sealRotDeg, pivot = Offset(sealCx, sealCy)) {
                    drawRubElHizb(
                        cx = sealCx,
                        cy = sealCy,
                        radius = sealR,
                        color = accentPrimary.copy(alpha = 0.095f * intensity.coerceAtMost(1.25f)),
                        strokeWidthPx = 1.1.dp.toPx()
                    )
                    drawCircle(
                        color = accentSecondary.copy(alpha = 0.08f * intensity.coerceAtMost(1.25f)),
                        radius = sealR * 1.14f,
                        center = Offset(sealCx, sealCy),
                        style = Stroke(width = 0.9.dp.toPx())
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
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = prayerIcon(nextInfo.nextPrayer),
                        contentDescription = null,
                        tint = accentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L10n.pick(lang, "الصلاة القادمة", "Next Prayer", "Keyingi namoz"),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFFF8E8),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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

            // Main Centerpiece Row: Prayer Typography + Glowing Emerald-Gold Orbital Progress Circle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = L10n.prayerName(nextInfo.nextPrayer, lang),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 31.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = L10n.formatCountdown(nextInfo.remainingMillis, lang),
                        style = TextStyle(
                            fontSize = 30.sp,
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
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "☾ ${lunarPhase.phaseNameAr.substringBefore(" ")} ${lunarPhase.illuminationPercent.roundToInt()}%",
                                    "☾ ${lunarPhase.illuminationPercent.roundToInt()}%"
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = accentPrimary.copy(alpha = 0.96f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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

                Spacer(modifier = Modifier.width(12.dp))

                // Harmonized Orbital Progress Circle floating in counter-parallax 3D depth
                CelestialOrbitalProgressRing(
                    progress = nextInfo.progress,
                    prayer = nextInfo.nextPrayer,
                    accentPrimary = accentPrimary,
                    accentColor = accentSecondary,
                    medallionTint = pillBgTone,
                    shimmerPhase = 0.35f,
                    ambientOrbitState = ambientOrbitState,
                    show3dOrbitHalo = use3dParallax,
                    lang = lang,
                    modifier = Modifier
                        .size(124.dp)
                        .graphicsLayer {
                            if (use3dParallax) {
                                val ao = ambientOrbitState.value
                                val wx = sin(ao.toDouble()).toFloat() * 0.45f + gyroTilt.x * 0.85f
                                val wy = cos(ao.toDouble()).toFloat() * 0.45f + gyroTilt.y * 0.85f
                                translationX = -wx * 2.8.dp.toPx() * intensity
                                translationY = -wy * 2.0.dp.toPx() * intensity
                            }
                        }
                )
            }
        }
    }
    }
}

/**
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
            skyTop = Color(0xFF07102E),        // Deep sapphire pre-dawn sky
            skyMid = Color(0xFF122959),        // Royal indigo mid-sky
            skyBottom = Color(0xFF1E274E),     // Soft violet-blue dawn horizon
            orbGlow = Color(0xFF8AB4FF),
            horizonGlow = Color(0xFF5C8CE6),
            accentPrimary = Color(0xFFF5E1A4), // Moonlight champagne
            accentSecondary = Color(0xFF7FD1FF), // Crisp starlight cyan
            shadowColor = Color(0xFF0C1E4A),
            pillBackdrop = Color(0xFF0B193B),
            washAlphaTop = 0.80f,
            washAlphaMid = 0.70f,
            washAlphaBottom = 0.74f
        )
        PrayerName.SUNRISE -> PrayerHeroPalette(
            skyTop = Color(0xFF262A5C),        // Cool upper dawn sky
            skyMid = Color(0xFF7E3F6B),        // Velvet rose twilight
            skyBottom = Color(0xFFD97E4A),     // Luminous apricot-gold horizon
            orbGlow = Color(0xFFFFD09C),
            horizonGlow = Color(0xFFFFB273),
            accentPrimary = Color(0xFFFFDCA2), // Sunlit rose-champagne
            accentSecondary = Color(0xFFFF9EB1), // Dawn rose-gold
            shadowColor = Color(0xFF5C2C4A),
            pillBackdrop = Color(0xFF2B1C3D),
            washAlphaTop = 0.78f,
            washAlphaMid = 0.72f,
            washAlphaBottom = 0.78f
        )
        PrayerName.DHUHR -> PrayerHeroPalette(
            skyTop = Color(0xFF065772),        // Radiant cyan-teal sky
            skyMid = Color(0xFF0B6E59),        // Bright luminous emerald
            skyBottom = Color(0xFF073B30),     // Royal emerald grounding
            orbGlow = Color(0xFFFFF0A8),
            horizonGlow = Color(0xFF4AD5BA),
            accentPrimary = Color(0xFFFFE694), // Bright zenith gold
            accentSecondary = Color(0xFF6BE7C8), // Crystal mint-emerald
            shadowColor = Color(0xFF08423A),
            pillBackdrop = Color(0xFF063233),
            washAlphaTop = 0.68f,
            washAlphaMid = 0.54f,
            washAlphaBottom = 0.62f
        )
        PrayerName.ASR -> PrayerHeroPalette(
            skyTop = Color(0xFF0D4B43),        // Deep emerald zenith
            skyMid = Color(0xFF6D511E),        // Olive-gold golden-hour blend
            skyBottom = Color(0xFFB0721B),     // Rich honey-amber afternoon
            orbGlow = Color(0xFFFFDA70),
            horizonGlow = Color(0xFFFFB947),
            accentPrimary = Color(0xFFFFE287), // Warm sunlit gold
            accentSecondary = Color(0xFFF4AE4B), // Burnished amber
            shadowColor = Color(0xFF5B3E12),
            pillBackdrop = Color(0xFF282411),
            washAlphaTop = 0.66f,
            washAlphaMid = 0.62f,
            washAlphaBottom = 0.74f
        )
        PrayerName.MAGHRIB -> PrayerHeroPalette(
            skyTop = Color(0xFF26143D),        // Royal twilight plum
            skyMid = Color(0xFF7E2630),        // Deep velvet crimson
            skyBottom = Color(0xFFCE621E),     // Glowing sunset copper-gold
            orbGlow = Color(0xFFFFAD5C),
            horizonGlow = Color(0xFFFF8F35),
            accentPrimary = Color(0xFFFFD485), // Sunset gold
            accentSecondary = Color(0xFFFF8F5E), // Warm copper-coral
            shadowColor = Color(0xFF4D1924),
            pillBackdrop = Color(0xFF2D1322),
            washAlphaTop = 0.80f,
            washAlphaMid = 0.74f,
            washAlphaBottom = 0.80f
        )
        PrayerName.ISHA -> PrayerHeroPalette(
            skyTop = Color(0xFF090F2D),        // Velvet cosmos indigo
            skyMid = Color(0xFF13224A),        // Rich royal sapphire
            skyBottom = Color(0xFF0B2D36),     // Midnight teal-emerald depth
            orbGlow = Color(0xFF9AC9FF),
            horizonGlow = Color(0xFF4DA3D4),
            accentPrimary = Color(0xFFF5E0A3), // Soft champagne starlight
            accentSecondary = Color(0xFF6ED3CF), // Moonlit turquoise-teal
            shadowColor = Color(0xFF08152E),
            pillBackdrop = Color(0xFF0A172F),
            washAlphaTop = 0.82f,
            washAlphaMid = 0.72f,
            washAlphaBottom = 0.76f
        )
    }
}

/**
 * Draws a living, prayer-specific atmospheric sky scene strictly in the Canvas draw phase
 * (zero extra recompositions): drifting layered clouds, solar orb with crepuscular rays,
 * delicate layered distant horizon ridges, and graceful horizon birds.
 */
private fun DrawScope.drawLivingSkyAtmosphere(
    prayer: PrayerName,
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
    val w = size.width
    val h = size.height
    val drift = if (animateMotion) ambientOrbit else 0f
    val openSideX = if (isRtl) w * 0.22f else w * 0.78f

    // 1. Living Solar Orb & Crepuscular Light Shafts (daytime / dawn / sunset)
    when (prayer) {
        PrayerName.SUNRISE -> {
            val sunPos = Offset(
                x = w * (if (isRtl) 0.30f else 0.70f) - waveX * 3.dp.toPx(),
                y = h * (0.86f - progress * 0.08f) - waveY * 2.dp.toPx()
            )
            drawCrepuscularSunRays(
                origin = sunPos,
                rayColor = Color(0xFFFFD8A8),
                rayLength = w * 0.56f,
                baseAngleDeg = -90f,
                spreadDeg = 112f,
                rayCount = 5,
                alpha = 0.14f,
                sway = sin(drift.toDouble()).toFloat() * 3.5f
            )
            drawSolarOrb(
                center = sunPos,
                coreRadius = 15.dp.toPx(),
                coreColor = Color(0xFFFFF5E0),
                haloColor = Color(0xFFFFA86B),
                haloAlpha = 0.42f
            )
        }
        PrayerName.DHUHR -> {
            val sunPos = Offset(
                x = w * (if (isRtl) 0.34f else 0.66f) + waveX * 4.dp.toPx(),
                y = h * 0.14f + waveY * 2.dp.toPx()
            )
            drawCrepuscularSunRays(
                origin = sunPos,
                rayColor = Color(0xFFFFF7D1),
                rayLength = h * 1.15f,
                baseAngleDeg = 90f,
                spreadDeg = 104f,
                rayCount = 5,
                alpha = 0.11f,
                sway = sin(drift.toDouble()).toFloat() * 4.2f
            )
            drawSolarOrb(
                center = sunPos,
                coreRadius = 13.dp.toPx(),
                coreColor = Color(0xFFFFFFF2),
                haloColor = Color(0xFFFFE999),
                haloAlpha = 0.38f
            )
        }
        PrayerName.ASR -> {
            val sunPos = Offset(
                x = openSideX + waveX * 3.dp.toPx(),
                y = h * (0.48f + progress * 0.14f) + waveY * 2.dp.toPx()
            )
            val aimAngle = if (isRtl) 26f else 154f
            drawCrepuscularSunRays(
                origin = sunPos,
                rayColor = Color(0xFFFFDA75),
                rayLength = w * 0.72f,
                baseAngleDeg = aimAngle,
                spreadDeg = 68f,
                rayCount = 4,
                alpha = 0.13f,
                sway = cos(drift.toDouble()).toFloat() * 3.2f
            )
            drawSolarOrb(
                center = sunPos,
                coreRadius = 14.dp.toPx(),
                coreColor = Color(0xFFFFF3CC),
                haloColor = Color(0xFFFFB740),
                haloAlpha = 0.42f
            )
        }
        PrayerName.MAGHRIB -> {
            val sunPos = Offset(
                x = w * (if (isRtl) 0.28f else 0.72f) - waveX * 2.5.dp.toPx(),
                y = h * (0.85f + progress * 0.05f)
            )
            drawCrepuscularSunRays(
                origin = sunPos,
                rayColor = Color(0xFFFFAA55),
                rayLength = w * 0.62f,
                baseAngleDeg = -90f,
                spreadDeg = 122f,
                rayCount = 5,
                alpha = 0.15f,
                sway = sin((drift * 0.8f).toDouble()).toFloat() * 3.0f
            )
            drawSolarOrb(
                center = sunPos,
                coreRadius = 17.dp.toPx(),
                coreColor = Color(0xFFFFE5BA),
                haloColor = Color(0xFFFF6D2E),
                haloAlpha = 0.48f
            )
        }
        PrayerName.FAJR, PrayerName.ISHA -> Unit
    }

    // 2. Drifting Parallax Layered Sky Clouds (tinted specifically for each prayer's atmosphere)
    val (cloudTopTint, cloudLitTint, cloudAlpha) = when (prayer) {
        PrayerName.FAJR -> Triple(Color(0xFF28427B), Color(0xFF9AC2FF), 0.16f)
        PrayerName.SUNRISE -> Triple(Color(0xFFFFD0B5), Color(0xFFFF9FB2), 0.24f)
        PrayerName.DHUHR -> Triple(Color(0xFFFFFFFF), Color(0xFFC8F7EA), 0.22f)
        PrayerName.ASR -> Triple(Color(0xFFFFEBB8), Color(0xFFF5B24C), 0.20f)
        PrayerName.MAGHRIB -> Triple(Color(0xFFFFB27D), Color(0xFFD94A4A), 0.24f)
        PrayerName.ISHA -> Triple(Color(0xFF223663), Color(0xFF6DAAD9), 0.15f)
    }

    // Far mist cloud bank
    drawSoftSkyCloud(
        center = Offset(
            x = w * 0.26f + sin((drift * 0.55f).toDouble()).toFloat() * w * 0.085f,
            y = h * (if (prayer == PrayerName.DHUHR) 0.24f else 0.56f) + cos((drift * 0.4f).toDouble()).toFloat() * 2.dp.toPx()
        ),
        width = w * 0.36f,
        height = 24.dp.toPx(),
        topColor = cloudTopTint.copy(alpha = cloudAlpha * 0.85f),
        bottomColor = cloudLitTint.copy(alpha = cloudAlpha * 0.55f)
    )
    // Mid-layer graceful cloud
    drawSoftSkyCloud(
        center = Offset(
            x = w * 0.64f - sin((drift * 0.70f + 1.1f).toDouble()).toFloat() * w * 0.10f,
            y = h * (if (prayer == PrayerName.FAJR || prayer == PrayerName.ISHA) 0.64f else 0.34f) + sin((drift * 0.5f).toDouble()).toFloat() * 2.5.dp.toPx()
        ),
        width = w * 0.42f,
        height = 28.dp.toPx(),
        topColor = cloudTopTint.copy(alpha = cloudAlpha),
        bottomColor = cloudLitTint.copy(alpha = cloudAlpha * 0.72f)
    )
    // Low horizon accent cloud catching rich rim light
    drawSoftSkyCloud(
        center = Offset(
            x = w * 0.46f + cos((drift * 0.5f + 2.2f).toDouble()).toFloat() * w * 0.09f,
            y = h * 0.78f
        ),
        width = w * 0.48f,
        height = 20.dp.toPx(),
        topColor = cloudLitTint.copy(alpha = cloudAlpha * 0.62f),
        bottomColor = horizonGlow.copy(alpha = cloudAlpha * 0.58f)
    )

    // 3. Delicate Distant Layered Horizon Ridges along the very bottom ~14% (cinematic sky depth)
    drawDistantHorizonHills(
        backColor = when (prayer) {
            PrayerName.FAJR -> Color(0xFF0E1D3F).copy(alpha = 0.46f)
            PrayerName.SUNRISE -> Color(0xFF472544).copy(alpha = 0.40f)
            PrayerName.DHUHR -> Color(0xFF073A32).copy(alpha = 0.34f)
            PrayerName.ASR -> Color(0xFF3A2910).copy(alpha = 0.38f)
            PrayerName.MAGHRIB -> Color(0xFF331120).copy(alpha = 0.48f)
            PrayerName.ISHA -> Color(0xFF081428).copy(alpha = 0.50f)
        },
        frontColor = when (prayer) {
            PrayerName.FAJR -> Color(0xFF060E24).copy(alpha = 0.62f)
            PrayerName.SUNRISE -> Color(0xFF281629).copy(alpha = 0.52f)
            PrayerName.DHUHR -> Color(0xFF04251E).copy(alpha = 0.46f)
            PrayerName.ASR -> Color(0xFF211708).copy(alpha = 0.50f)
            PrayerName.MAGHRIB -> Color(0xFF1E0A14).copy(alpha = 0.60f)
            PrayerName.ISHA -> Color(0xFF040A18).copy(alpha = 0.64f)
        },
        rimHighlight = accentPrimary.copy(alpha = 0.14f)
    )

    // 4. Tiny graceful distant silhouette birds gliding gently across dawn, afternoon, and sunset skies
    if (animateMotion && (prayer == PrayerName.SUNRISE || prayer == PrayerName.ASR || prayer == PrayerName.MAGHRIB)) {
        val birdTint = when (prayer) {
            PrayerName.SUNRISE -> Color(0xFF2F182D)
            PrayerName.ASR -> Color(0xFF2B1D0B)
            else -> Color(0xFF240B16)
        }
        drawGlidingHorizonBirds(
            ambientOrbit = drift,
            birdColor = birdTint,
            isRtl = isRtl
        )
    }

    // 5. Delicate sunlit motes / sunset shimmer flecks drifting lightly near the open sky
    if (animateMotion && (prayer == PrayerName.DHUHR || prayer == PrayerName.ASR || prayer == PrayerName.MAGHRIB)) {
        val moteColor = if (prayer == PrayerName.MAGHRIB) Color(0xFFFFCA85) else orbGlow
        for (i in 0 until 6) {
            val p = drift * 0.9f + i * 1.1f
            val mx = w * (0.14f + i * 0.14f) + sin(p.toDouble()).toFloat() * 9.dp.toPx()
            val my = h * (0.28f + ((i * 19) % 45) / 100f) - ((cos((p * 0.8f).toDouble()).toFloat() + 1f) * 0.5f) * 10.dp.toPx()
            val ma = (0.18f + 0.28f * ((sin((p * 1.3f).toDouble()).toFloat() + 1f) * 0.5f)).coerceIn(0.10f, 0.48f)
            drawCircle(
                color = moteColor.copy(alpha = ma),
                radius = (if (i % 2 == 0) 1.6.dp else 1.1.dp).toPx(),
                center = Offset(mx, my)
            )
        }
    }
}

private fun DrawScope.drawSolarOrb(
    center: Offset,
    coreRadius: Float,
    coreColor: Color,
    haloColor: Color,
    haloAlpha: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                haloColor.copy(alpha = haloAlpha),
                haloColor.copy(alpha = haloAlpha * 0.34f),
                Color.Transparent
            ),
            center = center,
            radius = coreRadius * 4.4f
        ),
        radius = coreRadius * 4.4f,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                coreColor,
                coreColor.copy(alpha = 0.86f),
                haloColor.copy(alpha = 0.45f),
                Color.Transparent
            ),
            center = center,
            radius = coreRadius * 1.45f
        ),
        radius = coreRadius * 1.45f,
        center = center
    )
}

private fun DrawScope.drawCrepuscularSunRays(
    origin: Offset,
    rayColor: Color,
    rayLength: Float,
    baseAngleDeg: Float,
    spreadDeg: Float,
    rayCount: Int,
    alpha: Float,
    sway: Float
) {
    val step = if (rayCount > 1) spreadDeg / (rayCount - 1) else 0f
    for (i in 0 until rayCount) {
        val centerDeg = baseAngleDeg - spreadDeg * 0.5f + i * step + sway
        val halfCone = (6.5f + (i % 2) * 2.2f) * PI / 180.0
        val a1 = centerDeg * PI / 180.0 - halfCone
        val a2 = centerDeg * PI / 180.0 + halfCone
        val p1 = Offset(origin.x + (cos(a1) * rayLength).toFloat(), origin.y + (sin(a1) * rayLength).toFloat())
        val p2 = Offset(origin.x + (cos(a2) * rayLength).toFloat(), origin.y + (sin(a2) * rayLength).toFloat())
        val path = Path().apply {
            moveTo(origin.x, origin.y)
            lineTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            close()
        }
        val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(rayColor.copy(alpha = alpha), rayColor.copy(alpha = alpha * 0.25f), Color.Transparent),
                start = origin,
                end = mid
            )
        )
    }
}

private fun DrawScope.drawSoftSkyCloud(
    center: Offset,
    width: Float,
    height: Float,
    topColor: Color,
    bottomColor: Color
) {
    val puffs = listOf(
        Triple(-0.30f, 0.16f, 0.62f),
        Triple(-0.10f, -0.06f, 0.88f),
        Triple(0.12f, -0.10f, 0.96f),
        Triple(0.32f, 0.14f, 0.66f)
    )
    puffs.forEach { (xOff, yOff, scale) ->
        val px = center.x + xOff * width
        val py = center.y + yOff * height
        val r = height * 0.85f * scale
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, bottomColor, Color.Transparent),
                startY = py - r,
                endY = py + r
            ),
            radius = r,
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawDistantHorizonHills(
    backColor: Color,
    frontColor: Color,
    rimHighlight: Color
) {
    val w = size.width
    val h = size.height

    val backRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.88f)
        cubicTo(w * 0.22f, h * 0.78f, w * 0.36f, h * 0.90f, w * 0.56f, h * 0.84f)
        cubicTo(w * 0.76f, h * 0.78f, w * 0.88f, h * 0.89f, w, h * 0.83f)
        lineTo(w, h)
        close()
    }
    drawPath(backRidge, color = backColor)
    drawPath(backRidge, color = rimHighlight, style = Stroke(width = 0.8.dp.toPx()))

    val frontRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.93f)
        cubicTo(w * 0.18f, h * 0.88f, w * 0.40f, h * 0.96f, w * 0.64f, h * 0.90f)
        cubicTo(w * 0.82f, h * 0.86f, w * 0.92f, h * 0.93f, w, h * 0.91f)
        lineTo(w, h)
        close()
    }
    drawPath(frontRidge, color = frontColor)
}

private fun DrawScope.drawGlidingHorizonBirds(
    ambientOrbit: Float,
    birdColor: Color,
    isRtl: Boolean
) {
    val w = size.width
    val h = size.height
    val u = (ambientOrbit / (2.0 * PI)).toFloat().coerceIn(0f, 1f)
    val edgeFade = sin(u * PI.toDouble()).toFloat().coerceIn(0f, 1f) * 0.66f
    if (edgeFade <= 0.04f) return

    val dir = if (isRtl) -1f else 1f
    val baseStart = if (isRtl) 0.84f else 0.16f
    val specs = listOf(
        Triple(0f, 0.72f, 5.2.dp.toPx()),
        Triple(-0.045f, 0.685f, 4.1.dp.toPx()),
        Triple(-0.082f, 0.742f, 3.6.dp.toPx())
    )
    specs.forEachIndexed { idx, (lag, yFrac, span) ->
        val bx = w * (baseStart + dir * (u * 0.68f + lag))
        val flap = sin((ambientOrbit * 5.0f + idx * 1.4f).toDouble()).toFloat() * span * 0.34f
        val by = h * yFrac + sin((ambientOrbit * 2.0f + idx).toDouble()).toFloat() * 3.dp.toPx()
        val birdPath = Path().apply {
            moveTo(bx - span, by + flap)
            quadraticTo(bx - span * 0.45f, by - span * 0.42f, bx, by)
            quadraticTo(bx + span * 0.45f, by - span * 0.42f, bx + span, by + flap)
        }
        drawPath(
            path = birdPath,
            color = birdColor.copy(alpha = edgeFade),
            style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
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
    visibility: Float = 1f
) {
    val vis = visibility.coerceIn(0f, 1f)
    if (vis <= 0.01f) return
    val safeIllum = illumination.coerceIn(0f, 1f)
    val haloTint = Color(0xFFFFF8DF)
    val coronaOuterTint = Color(0xFFDCEBFF)
    val surfacePeak = Color(0xFFFFFEF8)
    val surfaceMid = Color(0xFFF6ECCF)
    val surfaceEdge = Color(0xFFD4C59F)

    // 1. Subtle multi-stage atmospheric moonlight halo (keeps the hero backdrop & color clearly visible)
    val outerHaloR = radius * (1.65f + safeIllum * 1.55f) * breathPulse
    val outerHaloAlpha = ((0.03f + safeIllum * 0.19f) * vis).coerceIn(0f, 0.23f)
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

    // Ultra-delicate 22-degree ice-crystal moonlight ring on Gibbous / Full Moon nights
    if (safeIllum > 0.55f) {
        val haloRingAlpha = (((safeIllum - 0.55f) / 0.45f) * 0.08f * vis).coerceIn(0f, 0.085f)
        drawCircle(
            color = Color(0xFFEAF2FF).copy(alpha = haloRingAlpha),
            radius = radius * (2.05f + safeIllum * 0.22f) * breathPulse,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
    }

    val innerCoronaR = radius * (1.18f + safeIllum * 0.48f) * breathPulse
    val innerCoronaAlpha = ((0.06f + safeIllum * 0.26f) * vis).coerceIn(0f, 0.33f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                surfacePeak.copy(alpha = innerCoronaAlpha),
                surfaceMid.copy(alpha = innerCoronaAlpha * 0.32f),
                Color.Transparent
            ),
            center = center,
            radius = innerCoronaR
        ),
        radius = innerCoronaR,
        center = center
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
        // 2. Dark hemisphere with authentic Da Vinci Earthshine + ghostly shadowed maria
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF2F446E).copy(alpha = 0.80f * vis),
                    Color(0xFF101C34).copy(alpha = 0.94f * vis)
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
            }

            // Soft feathered spherical penumbra falloff across the shadow terminator for genuine 3D volume
            if (safeIllum < 0.96f) {
                val penumbraAlpha = (0.30f * (1f - safeIllum) * vis).coerceIn(0f, 0.32f)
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
