package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
    val is24Hour = LocalIs24HourFormat.current
    val visualSettings = LocalNoorVisualSettings.current
    val heroShape = RoundedCornerShape(30.dp)
    val intensity = visualSettings.effectsIntensity.coerceIn(0.5f, 1.5f)
    val use3dParallax = visualSettings.effects3dHeroParallaxEnabled
    val useShimmer = false

    LaunchedEffect(context) {
        NoorCelestialStore.ensureLoaded(context)
        NoorLuxuryDesignStore.ensureLoaded(context)
        NoorSkyHarmonyStore.ensureLoaded(context)
    }
    val celestialFx by NoorCelestialStore.state.collectAsState()
    val luxuryFx by NoorLuxuryDesignStore.state.collectAsState()
    val prayerGradientEnabled by NoorSkyHarmonyStore.cardGradientEnabled.collectAsState()
    val useGyroFoilRim = celestialFx.gyroFoilEnabled && celestialFx.preset != NoorCelestialPreset.PURE_SILENCE
    val serenityActive = luxuryFx.serenityAudioAuraEnabled &&
        (isAudioPlaying || nextInfo.remainingMillis in 0..(15L * 60_000L))

    val infiniteTransition = rememberInfiniteTransition(label = "hero_3d_ambient")
    val animatedOrbit by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_orbital_angle"
    )
    val shimmerPhase = 0.35f
    val ambientOrbit = if (use3dParallax) animatedOrbit else 0f

    // Live device tilt 3D parallax (enabled by default, cleanly toggleable OFF in Settings)
    val gyroTilt = rememberGyroParallaxState(
        enabled = use3dParallax || useGyroFoilRim || luxuryFx.liquidGoldEngravingEnabled
    )
    val waveX = if (use3dParallax) (sin(ambientOrbit.toDouble()).toFloat() * 0.45f + gyroTilt.x * 0.85f) else 0f
    val waveY = if (use3dParallax) (cos(ambientOrbit.toDouble()).toFloat() * 0.45f + gyroTilt.y * 0.85f) else 0f
    val waveSlow = if (use3dParallax) sin((ambientOrbit * 0.5f).toDouble()).toFloat() else 0f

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
                    cameraDistance = 20f * density
                    rotationX = waveY * (2.6f * intensity)
                    rotationY = waveX * (3.2f * intensity)
                    translationY = waveSlow * 1.6.dp.toPx()
                }
            }
            .shadow(
                elevation = 16.dp,
                shape = heroShape,
                ambientColor = EmeraldDeep.copy(alpha = 0.55f),
                spotColor = EmeraldDeep.copy(alpha = 0.65f),
                clip = false
            )
            .clip(heroShape)
            .liquidGoldEngraving(enabled = luxuryFx.liquidGoldEngravingEnabled)
            .clickable(onClick = onOpenPrayers)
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
                        val zoomBreath = 1.11f + (0.03f * intensity) * ((waveSlow + 1f) * 0.5f)
                        scaleX = zoomBreath
                        scaleY = zoomBreath
                        translationX = waveX * 11.dp.toPx() * intensity
                        translationY = waveY * 7.dp.toPx() * intensity
                        rotationZ = waveX * (0.75f * intensity)
                    } else {
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                }
        )

        // 1B. Living Sky Atmosphere synced automatically to the active prayer phase (pure emerald when OFF)
        val skyAtmosphere = if (!prayerGradientEnabled) {
            Triple(Color(0xFF06261E), Color(0xFF0A3A2C), Color(0xFF051C16))
        } else {
            when (nextInfo.nextPrayer) {
                PrayerName.FAJR -> Triple(Color(0xFF0A1432), Color(0xFF132C4A), Color(0xFF0B221E)) // Deep starry night before Fajr
                PrayerName.SUNRISE -> Triple(Color(0xFF3E2247), Color(0xFF9C4D65), Color(0xFFD68D61)) // Rose-amber Fajr dawn
                PrayerName.DHUHR -> Triple(Color(0xFF0D4D5E), Color(0xFF0E6856), Color(0xFF287D6A)) // Bright radiant sky-emerald morning
                PrayerName.ASR -> Triple(Color(0xFF1B4A41), Color(0xFF6B5326), Color(0xFF9E6B24)) // Warm golden-honey afternoon
                PrayerName.MAGHRIB -> Triple(Color(0xFF3D1D3B), Color(0xFF8C362D), Color(0xFFD47A2A)) // Vivid sunset crimson-gold
                PrayerName.ISHA -> Triple(Color(0xFF12183B), Color(0xFF1F2B52), Color(0xFF0A2422)) // Deep indigo-emerald twilight
            }
        }
        val showMoonAndStars = prayerGradientEnabled &&
            (nextInfo.nextPrayer == PrayerName.FAJR || nextInfo.nextPrayer == PrayerName.ISHA || nextInfo.nextPrayer == PrayerName.SUNRISE)
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val currentMinuteBucket = System.currentTimeMillis() / 60_000L
        val lunarPhase = remember(currentMinuteBucket) {
            LunarAstronomyEngine.computeLunarPhase(System.currentTimeMillis())
        }
        val moonIllumination = (lunarPhase.illuminationPercent / 100.0).toFloat().coerceIn(0f, 1f)

        // 2. Living sky wash, depth vignette, drifting sun/moon aura, celestial stardust glints & gold shimmer sweep
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Atmospheric time-of-day sky wash blending harmoniously with the 3D parallax backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        skyAtmosphere.first.copy(alpha = if (showMoonAndStars) 0.56f else 0.34f),
                        skyAtmosphere.second.copy(alpha = if (showMoonAndStars) 0.42f else 0.24f),
                        skyAtmosphere.third.copy(alpha = if (showMoonAndStars) 0.52f else 0.30f)
                    )
                )
            )
            // Soft drifting sun/sunset/moon glow matching the current sky phase (emerald-mint when gradient OFF)
            val orbGlowColor = if (!prayerGradientEnabled) {
                Color(0xFF1F9D75)
            } else {
                when (nextInfo.nextPrayer) {
                    PrayerName.SUNRISE -> Color(0xFFFFB28A)
                    PrayerName.MAGHRIB -> Color(0xFFFF9843)
                    PrayerName.ASR -> Color(0xFFFFD166)
                    PrayerName.DHUHR -> Color(0xFFFFF3B0)
                    else -> GoldBright
                }
            }
            val rayX = size.width * (0.86f + waveX * 0.05f)
            val rayY = size.height * (0.14f + waveY * 0.04f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        orbGlowColor.copy(alpha = if (useShimmer) 0.22f + (0.5f + waveX * 0.5f) * 0.08f else 0.16f),
                        skyAtmosphere.second.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(rayX, rayY),
                    radius = size.width * (0.64f + waveSlow * 0.04f)
                )
            )

            // Living Astronomical Moon (real phase + illumination-driven moonlight glow) & twinkling starfield
            if (showMoonAndStars) {
                val moonCx = size.width * (if (isRtl) 0.175f else 0.825f) - waveX * 2.5.dp.toPx()
                val moonCy = size.height * 0.295f - waveY * 1.5.dp.toPx()
                val moonR = 12.5.dp.toPx()
                val breathPulse = 1f + 0.06f * sin((ambientOrbit * 1.2f).toDouble()).toFloat()

                // Ambient night-sky wash brightening progressively from Hilal (Crescent) to Badr (Full Moon)
                val skyMoonRadius = size.width * (0.42f + moonIllumination * 0.56f) * breathPulse
                val skyMoonAlpha = (0.03f + moonIllumination * 0.21f).coerceIn(0.03f, 0.26f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF6DC).copy(alpha = skyMoonAlpha),
                            Color(0xFFDCE7FF).copy(alpha = skyMoonAlpha * 0.36f),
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
                // Faint stars soften slightly near a bright Full Moon just like the real night sky
                val starContrast = (1f - moonIllumination * 0.32f).coerceIn(0.65f, 1f)
                nightStars.forEachIndexed { idx, (sx, sy) ->
                    val tw = 0.35f + 0.65f * ((sin((ambientOrbit * 1.8f + idx * 1.15f).toDouble()).toFloat() + 1f) * 0.5f)
                    val isBrightStar = idx == 0 || idx == 3 || idx == 6
                    val starAlpha = (tw * (if (isBrightStar) 0.92f else 0.76f) * starContrast).coerceIn(0.16f, 0.94f)
                    val sr = (if (isBrightStar) 2.0.dp else if (idx % 3 == 0) 1.6.dp else 1.15.dp).toPx()
                    val starCenter = Offset(size.width * sx, size.height * sy)
                    drawCircle(
                        color = Color(0xFFFFFAE6).copy(alpha = starAlpha),
                        radius = sr,
                        center = starCenter
                    )
                    if (isBrightStar) {
                        val flareLen = sr * (2.6f + tw * 1.5f)
                        val flareStroke = 0.8.dp.toPx()
                        val flareColor = Color(0xFFFFF8DF).copy(alpha = starAlpha * 0.58f)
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

                drawLivingAstronomicalMoon(
                    center = Offset(moonCx, moonCy),
                    radius = moonR,
                    phaseFraction = lunarPhase.phaseFraction.toFloat(),
                    illumination = moonIllumination,
                    isWaxing = lunarPhase.isWaxing,
                    breathPulse = breathPulse,
                    isDawnTint = nextInfo.nextPrayer == PrayerName.SUNRISE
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
                        color = GoldBright.copy(alpha = 0.085f * intensity.coerceAtMost(1.25f)),
                        strokeWidthPx = 1.1.dp.toPx()
                    )
                    drawCircle(
                        color = EmeraldSoft.copy(alpha = 0.07f * intensity.coerceAtMost(1.25f)),
                        radius = sealR * 1.14f,
                        center = Offset(sealCx, sealCy),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }
            }

        }

        // 3. Prismatic Liquid Gold & Emerald outer rim border (tilt-reactive foil when enabled)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = if (useGyroFoilRim) 1.75.dp else 1.4.dp,
                    brush = Brush.linearGradient(
                        colors = if (useGyroFoilRim) {
                            listOf(
                                GoldBright,
                                Color.White.copy(alpha = 0.85f),
                                celestialFx.preset.ringColor.takeIf { it != Color.Transparent } ?: GoldBright,
                                EmeraldSoft.copy(alpha = 0.55f),
                                GoldBright.copy(alpha = 0.90f)
                            )
                        } else {
                            listOf(
                                GoldBright.copy(alpha = 0.92f),
                                Color.White.copy(alpha = 0.48f),
                                EmeraldSoft.copy(alpha = 0.48f),
                                GoldPrimary.copy(alpha = 0.60f)
                            )
                        },
                        start = Offset(
                            if (useGyroFoilRim) gyroTilt.x * 260f else if (use3dParallax) waveX * 140f else 0f,
                            if (useGyroFoilRim) gyroTilt.y * 180f else 0f
                        ),
                        end = Offset(
                            480f + if (useGyroFoilRim) -gyroTilt.x * 260f else if (use3dParallax) waveY * 140f else 0f,
                            320f
                        )
                    ),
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
                                listOf(Color(0x52082A1F), Color(0x360C3D2E))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(GoldBright.copy(alpha = 0.72f), Color.White.copy(alpha = 0.35f))
                            ),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = prayerIcon(nextInfo.nextPrayer),
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L10n.pick(lang, "الصلاة القادمة", "Next Prayer", "Keyingi namoz"),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFFF5D6),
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
                                listOf(Color(0x47E2BE6E), Color(0x4D07241B))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(GoldBright.copy(alpha = 0.85f), Color.White.copy(alpha = 0.38f))
                            ),
                            RoundedCornerShape(50)
                        )
                        .clickable(onClick = onOpenTahajjudReminders)
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                        .testTag("home_tahajjud_reminders_shortcut")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = GoldBright,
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
                                    Color(0xFFFFF8E1),
                                    GoldBright,
                                    Color(0xFFE7BA5C)
                                )
                            )
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Exact Prayer Time + Optional Iqamah Glass Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x47062319))
                                .border(0.9.dp, GoldBright.copy(alpha = 0.60f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = GoldBright,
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

                        if (iqamahDelayMinutes > 0) {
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
                                color = EmeraldSoft,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Clean Emerald & Gold Orbital Progress Circle floating in counter-parallax 3D depth
                CelestialOrbitalProgressRing(
                    progress = nextInfo.progress,
                    prayer = nextInfo.nextPrayer,
                    accentColor = EmeraldSoft,
                    shimmerPhase = shimmerPhase,
                    ambientOrbit = ambientOrbit,
                    show3dOrbitHalo = use3dParallax,
                    lang = lang,
                    modifier = Modifier
                        .size(124.dp)
                        .graphicsLayer {
                            if (use3dParallax) {
                                translationX = -waveX * 2.8.dp.toPx() * intensity
                                translationY = -waveY * 2.0.dp.toPx() * intensity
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
    accentColor: Color,
    shimmerPhase: Float,
    ambientOrbit: Float,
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
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val strokePx = 7.5.dp.toPx()
            val outerGlowRadius = size.minDimension / 2f - strokePx * 0.9f

            // 0. 3D Outer Astrolabe Halo & Orbiting Gold Satellite Dot
            if (show3dOrbitHalo) {
                val haloR = outerGlowRadius + 4.5.dp.toPx()
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            GoldBright.copy(alpha = 0.62f),
                            Color.Transparent,
                            accentColor.copy(alpha = 0.45f),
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
                    color = GoldBright.copy(alpha = 0.92f),
                    radius = 2.6.dp.toPx(),
                    center = Offset(satX, satY)
                )
            }

            // 1. Frosted liquid emerald-glass circular medallion interior
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x45184D3C),
                        Color(0x5208261C),
                        Color(0x6B03140E)
                    ),
                    center = Offset(cx - outerGlowRadius * 0.25f, cy - outerGlowRadius * 0.25f),
                    radius = outerGlowRadius * 1.35f
                ),
                radius = outerGlowRadius - strokePx * 0.55f,
                center = Offset(cx, cy)
            )

            // 2. Subtle inner Rub el Hizb golden star ornament inside the dial
            drawRubElHizb(
                cx = cx,
                cy = cy,
                radius = outerGlowRadius * 0.62f,
                color = GoldBright.copy(alpha = 0.16f + shimmerPhase * 0.06f),
                strokeWidthPx = 0.85.dp.toPx()
            )

            // 3. Twelve delicate golden watch-face ticks around inner rim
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
                    color = if (isCardinal) GoldBright.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.26f),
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
                color = Color.White.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // 5. Soft radiant golden bloom behind active progress arc
            val sweepAngle = 360f * clamped
            drawArc(
                color = GoldBright.copy(alpha = 0.26f + shimmerPhase * 0.10f),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx + 5.dp.toPx(), cap = StrokeCap.Round)
            )

            // 6. Luminous liquid-gold & emerald active progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to accentColor,
                    0.35f to GoldBright,
                    0.75f to Color(0xFFFFF8DF),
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

            // 7. Orbiting luminous pearl-gold star orb at the exact tip of the arc
            val tipRad = (-90.0 + sweepAngle) * PI / 180.0
            val tipX = cx + (outerGlowRadius * cos(tipRad)).toFloat()
            val tipY = cy + (outerGlowRadius * sin(tipRad)).toFloat()

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xE6FFF8DF), GoldBright.copy(alpha = 0.38f), Color.Transparent),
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
                    .background(GoldBright.copy(alpha = 0.20f))
                    .border(0.75.dp, GoldBright.copy(alpha = 0.62f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = prayerIcon(prayer),
                    contentDescription = null,
                    tint = GoldBright,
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
                        listOf(Color.White, GoldBright)
                    )
                )
            )
            Text(
                text = L10n.pick(lang, "تقدم الوقت", "Elapsed", "Vaqt"),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.84f),
                maxLines = 1
            )
        }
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
    isDawnTint: Boolean = false
) {
    val safeIllum = illumination.coerceIn(0f, 1f)
    val haloTint = if (isDawnTint) Color(0xFFFFDFC4) else Color(0xFFFFF8DF)
    val coronaOuterTint = if (isDawnTint) Color(0xFFFFBFA0) else Color(0xFFE0ECFF)
    val surfacePeak = if (isDawnTint) Color(0xFFFFF2E6) else Color(0xFFFFFEF7)
    val surfaceMid = if (isDawnTint) Color(0xFFF6D5BE) else Color(0xFFF6ECCE)
    val surfaceEdge = if (isDawnTint) Color(0xFFD6AE92) else Color(0xFFD7C8A3)

    // 1. Multi-layer illumination-driven moonlight halo (faint at New/Crescent, radiant at Full Moon)
    val outerHaloR = radius * (1.80f + safeIllum * 2.40f) * breathPulse
    val outerHaloAlpha = (0.06f + safeIllum * 0.36f).coerceIn(0.05f, 0.46f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                haloTint.copy(alpha = outerHaloAlpha),
                coronaOuterTint.copy(alpha = outerHaloAlpha * 0.44f),
                Color.Transparent
            ),
            center = center,
            radius = outerHaloR
        ),
        radius = outerHaloR,
        center = center
    )

    val innerCoronaR = radius * (1.24f + safeIllum * 0.78f) * breathPulse
    val innerCoronaAlpha = (0.11f + safeIllum * 0.44f).coerceIn(0.09f, 0.56f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                surfacePeak.copy(alpha = innerCoronaAlpha),
                surfaceMid.copy(alpha = innerCoronaAlpha * 0.38f),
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

    clipPath(moonClipPath) {
        // 2. Dark hemisphere with soft slate-blue Earthshine (so New Moon remains gently visible)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDawnTint) Color(0xFF42304C) else Color(0xFF283A5E)).copy(alpha = 0.78f),
                    (if (isDawnTint) Color(0xFF20182B) else Color(0xFF101B33)).copy(alpha = 0.92f)
                ),
                center = Offset(center.x - radius * 0.18f, center.y - radius * 0.18f),
                radius = radius * 1.45f
            ),
            radius = radius,
            center = center
        )

        // 3. Exact spherical terminator path for the sunlit lunar hemisphere
        if (safeIllum > 0.004f) {
            val cosPhase = cos(2.0 * PI * phaseFraction).toFloat()
            val steps = 36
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
                // Warm pearly-ivory (or dawn champagne) sunlit surface brightening towards Full Moon
                val litHighlightAlpha = (0.88f + safeIllum * 0.12f).coerceIn(0.88f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            surfacePeak.copy(alpha = litHighlightAlpha),
                            surfaceMid.copy(alpha = litHighlightAlpha),
                            surfaceEdge.copy(alpha = 0.96f)
                        ),
                        center = Offset(
                            center.x + (if (isWaxing) 0.28f else -0.28f) * radius,
                            center.y - 0.18f * radius
                        ),
                        radius = radius * 1.48f
                    ),
                    radius = radius,
                    center = center
                )

                // Realistic subtle lunar maria (Mare Imbrium, Serenitatis, Tranquillitatis, Crisium, Procellarum)
                val mariaColor = if (isDawnTint) Color(0xFF9E7F72) else Color(0xFF9C9178)
                val mariaSpecs = listOf(
                    Triple(-0.22f, -0.28f, 0.24f) to 0.25f,
                    Triple(0.14f, -0.24f, 0.18f) to 0.21f,
                    Triple(0.28f, 0.04f, 0.20f) to 0.23f,
                    Triple(-0.34f, 0.10f, 0.22f) to 0.20f,
                    Triple(0.46f, -0.18f, 0.11f) to 0.22f,
                    Triple(-0.08f, 0.26f, 0.16f) to 0.17f
                )
                mariaSpecs.forEach { (geom, alpha) ->
                    val (mx, my, mr) = geom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                mariaColor.copy(alpha = alpha),
                                Color.Transparent
                            ),
                            center = Offset(center.x + mx * radius, center.y + my * radius),
                            radius = mr * radius
                        ),
                        radius = mr * radius,
                        center = Offset(center.x + mx * radius, center.y + my * radius)
                    )
                }

                // Bright Tycho-inspired sunlit crater ray glint on the lower lunar hemisphere
                val tychoCenter = Offset(center.x - 0.08f * radius, center.y + 0.56f * radius)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.52f * safeIllum),
                            Color.Transparent
                        ),
                        center = tychoCenter,
                        radius = radius * 0.22f
                    ),
                    radius = radius * 0.22f,
                    center = tychoCenter
                )
            }

            // Soft spherical penumbra shadow glaze along the non-lit side for authentic 3D depth
            if (safeIllum < 0.96f) {
                drawCircle(
                    brush = Brush.horizontalGradient(
                        colors = if (isWaxing) {
                            listOf(Color(0xFF0A1426).copy(alpha = 0.26f * (1f - safeIllum)), Color.Transparent)
                        } else {
                            listOf(Color.Transparent, Color(0xFF0A1426).copy(alpha = 0.26f * (1f - safeIllum)))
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

    // 4. Delicate silver-gold limb outline brightening with lunar age
    drawCircle(
        color = haloTint.copy(alpha = (0.14f + safeIllum * 0.38f).coerceIn(0.12f, 0.52f)),
        radius = radius,
        center = center,
        style = Stroke(width = 0.75.dp.toPx())
    )
}
