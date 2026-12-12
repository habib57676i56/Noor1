package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.util.NoorLaunchAnimationStyle
import com.example.util.NoorLauncherIconPreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class SplashIconPalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgDeep: Color,
    val primaryAccent: Color,
    val brightAccent: Color,
    val secondaryGlow: Color,
    val badgeBg: Color,
    val bevelDark: Color
)

internal fun paletteForLauncherIcon(preset: NoorLauncherIconPreset): SplashIconPalette = when (preset) {
    NoorLauncherIconPreset.CLASSIC_EMERALD -> SplashIconPalette(
        bgTop = Color(0xFF12523F),
        bgMid = Color(0xFF0A3326),
        bgDeep = Color(0xFF08261B),
        primaryAccent = Color(0xFFD4AF37),
        brightAccent = Color(0xFFFCE38A),
        secondaryGlow = Color(0xFF1A7A5A),
        badgeBg = Color(0xFF0C382B),
        bevelDark = Color(0xFF031912)
    )
    NoorLauncherIconPreset.ROYAL_KAABA -> SplashIconPalette(
        bgTop = Color(0xFF1F190E),
        bgMid = Color(0xFF0D0B09),
        bgDeep = Color(0xFF040304),
        primaryAccent = Color(0xFFD9A73E),
        brightAccent = Color(0xFFFFE58F),
        secondaryGlow = Color(0xFF9C721A),
        badgeBg = Color(0xFF1A150D),
        bevelDark = Color(0xFF070605)
    )
    NoorLauncherIconPreset.MADINAH_DOME -> SplashIconPalette(
        bgTop = Color(0xFF0D593D),
        bgMid = Color(0xFF063020),
        bgDeep = Color(0xFF02150D),
        primaryAccent = Color(0xFF34D399),
        brightAccent = Color(0xFFFFF0B8),
        secondaryGlow = Color(0xFF10B981),
        badgeBg = Color(0xFF0A3E2A),
        bevelDark = Color(0xFF021C11)
    )
    NoorLauncherIconPreset.RAMADAN_CRESCENT -> SplashIconPalette(
        bgTop = Color(0xFF123066),
        bgMid = Color(0xFF081736),
        bgDeep = Color(0xFF030A1A),
        primaryAccent = Color(0xFFF59E0B),
        brightAccent = Color(0xFFFDE68A),
        secondaryGlow = Color(0xFF38BDF8),
        badgeBg = Color(0xFF0D214A),
        bevelDark = Color(0xFF040D21)
    )
    NoorLauncherIconPreset.IMPERIAL_GOLD -> SplashIconPalette(
        bgTop = Color(0xFF3E1F5E),
        bgMid = Color(0xFF231435),
        bgDeep = Color(0xFF0E0718),
        primaryAccent = Color(0xFFF5B727),
        brightAccent = Color(0xFFFFF3C4),
        secondaryGlow = Color(0xFF2DD4BF),
        badgeBg = Color(0xFF2C1744),
        bevelDark = Color(0xFF140921)
    )
    NoorLauncherIconPreset.EMERALD_GOLD_STUDIO -> SplashIconPalette(
        bgTop = Color(0xFF1D4835),
        bgMid = Color(0xFF0F3223),
        bgDeep = Color(0xFF09291C),
        primaryAccent = Color(0xFFD9AE48),
        brightAccent = Color(0xFFFFEEAA),
        secondaryGlow = Color(0xFF249468),
        badgeBg = Color(0xFF123626),
        bevelDark = Color(0xFF071A12)
    )
}

/**
 * Cinematic Multi-Style 3D Launch Splash Overlay for NOOR.
 *
 * Automatically adapts its visual atmosphere, center app-icon artwork, and signature choreography
 * whenever the Super Admin changes `launcherIconPreset` OR picks one of 6 bespoke Islamic animations
 * (`RUB_EL_HIZB_3D`, `ROYAL_PORTAL_RAYS`, `CELESTIAL_ORBIT`, `MIHRAB_LOTUS_BLOOM`,
 * `IMPERIAL_COIN_FLIP`, `SACRED_MANDALA`).
 */
@Composable
fun Noor3DLaunchSplashOverlay(
    visible: Boolean,
    appNameAr: String = "نور",
    appNameEn: String = "NOOR",
    iconPresetKey: String = NoorLauncherIconPreset.CLASSIC_EMERALD.key,
    animationStyleKey: String = NoorLaunchAnimationStyle.AUTO_MATCH_ICON.key,
    onFinished: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val density = LocalDensity.current.density

    val iconPreset = remember(iconPresetKey) { NoorLauncherIconPreset.fromKey(iconPresetKey) }
    val effectiveStyle = remember(animationStyleKey, iconPreset) {
        NoorLaunchAnimationStyle.resolveEffective(animationStyleKey, iconPreset)
    }
    val palette = remember(iconPreset) { paletteForLauncherIcon(iconPreset) }

    val formation = remember { Animatable(0f) }
    val spin3DY = remember { Animatable(0f) }
    val tilt3DX = remember { Animatable(0f) }
    val iconTranslateY = remember { Animatable(0f) }
    val coreRadiance = remember { Animatable(0f) }
    val sheenProgress = remember { Animatable(-0.6f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(36f) }
    val duaAlpha = remember { Animatable(0f) }
    val loadingProgress = remember { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "splash_ambient_motion")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val counterOrbitAngle by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_orbit"
    )
    val pulseGlow by infinite.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )

    LaunchedEffect(visible, iconPreset.key, effectiveStyle.key) {
        if (!visible) return@LaunchedEffect

        // Reset animatables cleanly for every fresh launch or Admin preview replay
        formation.snapTo(0f)
        coreRadiance.snapTo(0f)
        sheenProgress.snapTo(-0.6f)
        titleAlpha.snapTo(0f)
        titleOffsetY.snapTo(30f)
        duaAlpha.snapTo(0f)
        loadingProgress.snapTo(0f)

        // Style-specific starting 3D transforms with crisp perspective angles
        when (effectiveStyle) {
            NoorLaunchAnimationStyle.IMPERIAL_COIN_FLIP -> {
                spin3DY.snapTo(-360f)
                tilt3DX.snapTo(20f)
                iconTranslateY.snapTo(12f)
            }
            NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS -> {
                spin3DY.snapTo(-45f)
                tilt3DX.snapTo(24f)
                iconTranslateY.snapTo(76f)
            }
            NoorLaunchAnimationStyle.CELESTIAL_ORBIT -> {
                spin3DY.snapTo(58f)
                tilt3DX.snapTo(-22f)
                iconTranslateY.snapTo(-42f)
            }
            NoorLaunchAnimationStyle.MIHRAB_LOTUS_BLOOM -> {
                spin3DY.snapTo(-42f)
                tilt3DX.snapTo(14f)
                iconTranslateY.snapTo(26f)
            }
            NoorLaunchAnimationStyle.SACRED_MANDALA -> {
                spin3DY.snapTo(-75f)
                tilt3DX.snapTo(-18f)
                iconTranslateY.snapTo(0f)
            }
            else -> { // RUB_EL_HIZB_3D
                spin3DY.snapTo(-180f)
                tilt3DX.snapTo(30f)
                iconTranslateY.snapTo(0f)
            }
        }

        // Let frame 0 lay out completely before starting the 3D clock so cold-start never swallows the spin
        withFrameNanos { }

        val p1 = launch {
            formation.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 920, easing = FastOutSlowInEasing)
            )
        }
        val p2 = launch {
            val animSpec = if (effectiveStyle == NoorLaunchAnimationStyle.IMPERIAL_COIN_FLIP) {
                tween<Float>(durationMillis = 1050, easing = FastOutSlowInEasing)
            } else {
                spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMediumLow)
            }
            spin3DY.animateTo(targetValue = 0f, animationSpec = animSpec)
        }
        val p3 = launch {
            tilt3DX.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        val p3b = launch {
            iconTranslateY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        val p4 = launch {
            delay(220)
            coreRadiance.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
        }
        val p4b = launch {
            delay(480)
            sheenProgress.animateTo(
                targetValue = 1.6f,
                animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing)
            )
        }
        val p5 = launch {
            delay(480)
            launch { titleAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
            launch { titleOffsetY.animateTo(0f, spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)) }
        }
        val p6 = launch {
            delay(760)
            duaAlpha.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
        }
        val p7 = launch {
            loadingProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1750, easing = FastOutSlowInEasing)
            )
        }
        p1.join()
        p2.join()
        p3.join()
        p3b.join()
        p4.join()
        p4b.join()
        p5.join()
        p6.join()
        p7.join()
        delay(120)
        onFinished()
    }

    val backdropScratchPath = remember { Path() }
    val centerScratchPath = remember { Path() }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(260, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.08f, animationSpec = tween(260, easing = FastOutSlowInEasing))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(palette.bgTop, palette.bgMid, palette.bgDeep)
                    )
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    if (formation.value > 0.15f) onFinished()
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("noor_3d_launch_splash"),
            contentAlignment = Alignment.Center
        ) {
            // Dynamic Style-Specific Atmospheric Background Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawAtmosphericBackdrop(
                    style = effectiveStyle,
                    palette = palette,
                    formation = formation.value,
                    radiance = coreRadiance.value,
                    orbitAngle = orbitAngle,
                    counterOrbitAngle = counterOrbitAngle,
                    pulseGlow = pulseGlow,
                    scratchPath = backdropScratchPath
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // 1. Centerpiece 3D Emblem Stage synced to the active App Launcher Icon & Animation Style
                Box(
                    modifier = Modifier.size(252.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Levitating 3D floor shadow beneath the suspended medallion
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .size(width = 160.dp, height = 26.dp)
                            .graphicsLayer {
                                val shadowScale = (0.65f + 0.35f * formation.value) * (1.03f - 0.04f * pulseGlow)
                                scaleX = shadowScale
                                scaleY = shadowScale
                                alpha = 0.58f * formation.value
                            }
                    ) {
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    palette.primaryAccent.copy(alpha = 0.20f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.52f
                            )
                        )
                    }

                    // Dual 3D Gimbal-Tilted Astrolabe Gyroscopic Orbital Rings in true 3D perspective
                    Canvas(
                        modifier = Modifier
                            .size(242.dp)
                            .graphicsLayer {
                                cameraDistance = 12f * density
                                rotationX = 68f
                                rotationY = (spin3DY.value * 0.32f) + 18f
                                rotationZ = orbitAngle * 0.65f
                                val s = 0.48f + 0.52f * formation.value
                                scaleX = s
                                scaleY = s
                                alpha = (formation.value * 1.25f).coerceIn(0f, 1f)
                            }
                    ) {
                        val ringRadius = size.minDimension * 0.46f
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    palette.brightAccent.copy(alpha = 0.92f),
                                    palette.primaryAccent.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    palette.secondaryGlow.copy(alpha = 0.85f),
                                    Color.Transparent
                                )
                            ),
                            radius = ringRadius,
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .size(224.dp)
                            .graphicsLayer {
                                cameraDistance = 12f * density
                                rotationX = -64f
                                rotationY = (-spin3DY.value * 0.25f) - 20f
                                rotationZ = counterOrbitAngle * 0.55f
                                val s = 0.52f + 0.48f * formation.value
                                scaleX = s
                                scaleY = s
                                alpha = (coreRadiance.value * 1.15f).coerceIn(0f, 0.95f)
                            }
                    ) {
                        val ringRadius = size.minDimension * 0.45f
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    palette.primaryAccent.copy(alpha = 0.78f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.65f),
                                    Color.Transparent,
                                    palette.brightAccent.copy(alpha = 0.60f)
                                )
                            ),
                            radius = ringRadius,
                            style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    // Orbiting 3D golden geometric stars revolving around the suspended medallion
                    Canvas(
                        modifier = Modifier
                            .size(252.dp)
                            .graphicsLayer {
                                alpha = (formation.value * 1.25f).coerceIn(0f, 1f)
                            }
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val orbitR = size.minDimension * 0.45f
                        for (sIdx in 0 until 6) {
                            val angleRad = (orbitAngle * 1.25f + sIdx * 60f) * (PI / 180.0)
                            val sx = cx + (cos(angleRad) * orbitR).toFloat()
                            val sy = cy + (sin(angleRad) * orbitR * 0.68f).toFloat()
                            val starSize = (5.5f + (sIdx % 2) * 3f).dp.toPx() * pulseGlow
                            drawNoorStar(sx, sy, starSize, palette.brightAccent, centerScratchPath)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(232.dp)
                            .graphicsLayer {
                                cameraDistance = 11.5f * density
                                rotationY = spin3DY.value
                                rotationX = tilt3DX.value
                                translationY = iconTranslateY.value - (4f * (pulseGlow - 1f) * density)
                                val s = when (effectiveStyle) {
                                    NoorLaunchAnimationStyle.MIHRAB_LOTUS_BLOOM -> 0.54f + 0.46f * formation.value
                                    NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS -> 0.72f + 0.28f * formation.value
                                    else -> 0.66f + 0.34f * formation.value
                                }
                                scaleX = s
                                scaleY = s
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Geometric 3D Frame / Sacred Orbits drawn behind & around the real icon
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCenterpieceGeometry(
                                style = effectiveStyle,
                                palette = palette,
                                f = formation.value,
                                glow = coreRadiance.value,
                                orbitAngle = orbitAngle,
                                counterOrbitAngle = counterOrbitAngle,
                                pulseGlow = pulseGlow,
                                scratchPath = centerScratchPath
                            )
                        }

                        // Active External Launcher Icon displayed cleanly inside a sculpted 3D Golden Medallion
                        val iconShape = if (effectiveStyle == NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS ||
                            effectiveStyle == NoorLaunchAnimationStyle.MIHRAB_LOTUS_BLOOM
                        ) {
                            RoundedCornerShape(30.dp)
                    } else {
                        CircleShape
                    }
                    val iconDiameter = 114.dp
                    Box(
                        modifier = Modifier
                            .size(iconDiameter)
                            .graphicsLayer {
                                val revealScale = 0.72f + 0.28f * formation.value
                                scaleX = revealScale
                                scaleY = revealScale
                                alpha = (formation.value * 1.35f).coerceIn(0f, 1f)
                            }
                            .clip(iconShape)
                            .background(palette.bevelDark)
                            .border(
                                width = 2.6.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFFF8DC),
                                        palette.brightAccent,
                                        palette.primaryAccent,
                                        palette.secondaryGlow
                                    )
                                ),
                                shape = iconShape
                            )
                            .testTag("splash_active_icon_${iconPreset.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = iconPreset.previewDrawableRes),
                            contentDescription = L10n.pick(lang, iconPreset.labelAr, iconPreset.labelEn),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Diagonal Liquid-Gold Specular Sheen Sweep across the Icon
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sweepX = size.width * sheenProgress.value
                            if (sheenProgress.value in -0.5f..1.5f) {
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.42f),
                                            palette.brightAccent.copy(alpha = 0.25f),
                                            Color.Transparent
                                        ),
                                        start = Offset(sweepX - size.width * 0.35f, 0f),
                                        end = Offset(sweepX + size.width * 0.35f, size.height)
                                    )
                                )
                            }
                        }
                    }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. App Name Reveal Beneath the 3D Emblem
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = titleAlpha.value
                        translationY = titleOffsetY.value
                    },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = L10n.pick(lang, appNameAr.ifBlank { "نور" }, appNameEn.ifBlank { "NOOR" }, "NOOR"),
                        fontFamily = AmiriFontFamily,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.brightAccent,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "القرآن الكريم · الصلاة · الذكر",
                            "Holy Quran · Prayer · Remembrance",
                            "Qur'oni Karim · Namoz · Zikr"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.82f),
                        letterSpacing = 0.8.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // 3. Sincere Dua Footer: "لا تنسونا من صالح دعائكم"
                Column(
                    modifier = Modifier
                        .alpha(duaAlpha.value)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.badgeBg.copy(alpha = 0.68f))
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    palette.brightAccent.copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            ),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.brightAccent)
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "لا تنسونا من صالح دعائكم",
                                "Remember us in your sincere prayers",
                                "Bizni ham solih duolaringizda unutmang"
                            ),
                            fontFamily = AmiriFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFF4CC),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("splash_dua_message")
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.brightAccent)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))

                // 4. Shimmer Loading Progress Bar matching the active Icon Palette
                Box(
                    modifier = Modifier
                        .width(176.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(loadingProgress.value.coerceIn(0.05f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(palette.secondaryGlow, palette.primaryAccent, palette.brightAccent)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = L10n.pick(lang, "اضغط في أي مكان للمتابعة ✕", "Tap anywhere to continue ✕"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
        }
    }
}

private fun DrawScope.drawAtmosphericBackdrop(
    style: NoorLaunchAnimationStyle,
    palette: SplashIconPalette,
    formation: Float,
    radiance: Float,
    orbitAngle: Float,
    counterOrbitAngle: Float,
    pulseGlow: Float,
    scratchPath: Path
) {
    val cx = size.width / 2f
    val cy = size.height * 0.41f
    val maxR = size.minDimension * 0.62f

    // Central radiant sanctuary aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.brightAccent.copy(alpha = 0.28f * radiance * pulseGlow),
                palette.secondaryGlow.copy(alpha = 0.16f * radiance),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = maxR
        ),
        radius = maxR,
        center = Offset(cx, cy)
    )

    // 3D Starfield Warp Streaks radiating from depth center during launch expansion
    val warpCount = 24
    val maxWarpLen = size.maxDimension * 0.54f
    for (i in 0 until warpCount) {
        val baseAngle = (i * 15.0 + orbitAngle * 0.08) * (PI / 180.0)
        val phase = ((formation * (0.85f + (i % 4) * 0.18f) + (i % 5) * 0.14f) % 1f)
        val innerDist = maxR * 0.18f + maxWarpLen * phase * 0.72f
        val outerDist = innerDist + (14f + (i % 3) * 10f).dp.toPx() * (0.4f + 0.6f * formation)
        val sx = cx + (cos(baseAngle) * innerDist).toFloat()
        val sy = cy + (sin(baseAngle) * innerDist).toFloat()
        val ex = cx + (cos(baseAngle) * outerDist).toFloat()
        val ey = cy + (sin(baseAngle) * outerDist).toFloat()
        val starAlpha = (0.34f * (1f - phase * 0.55f) * radiance).coerceIn(0f, 0.45f)
        if (starAlpha > 0.02f) {
            drawLine(
                color = if (i % 2 == 0) palette.brightAccent.copy(alpha = starAlpha) else Color.White.copy(alpha = starAlpha * 0.8f),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = (1.1f + (i % 2) * 0.7f).dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    when (style) {
        NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS -> {
            // 12 volumetric rotating golden sanctuary light beams
            val rayCount = 12
            val rayLength = size.maxDimension * 0.72f * formation
            for (i in 0 until rayCount) {
                val angleDeg = (i * (360f / rayCount)) + orbitAngle * 0.25f
                rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                    scratchPath.reset()
                    scratchPath.moveTo(cx, cy)
                    scratchPath.lineTo(cx - 26.dp.toPx(), cy - rayLength)
                    scratchPath.lineTo(cx + 26.dp.toPx(), cy - rayLength)
                    scratchPath.close()
                    drawPath(
                        path = scratchPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                palette.brightAccent.copy(alpha = 0.14f * radiance),
                                palette.primaryAccent.copy(alpha = 0.04f * radiance),
                                Color.Transparent
                            ),
                            startY = cy,
                            endY = cy - rayLength
                        )
                    )
                }
            }
        }

        NoorLaunchAnimationStyle.CELESTIAL_ORBIT -> {
            // Twinkling midnight constellations & shooting orbital arc
            for (i in 0 until 28) {
                val angleRad = ((i * 13.7f) + orbitAngle * (if (i % 2 == 0) 0.35f else -0.25f)) * (PI / 180.0)
                val dist = maxR * (0.26f + (i % 7) * 0.14f) * formation
                val px = cx + (cos(angleRad) * dist).toFloat()
                val py = cy + (sin(angleRad) * dist).toFloat()
                val starSize = (1.6f + (i % 4) * 0.9f).dp.toPx()
                drawCircle(
                    color = palette.brightAccent.copy(alpha = (0.28f + (i % 3) * 0.22f) * radiance),
                    radius = starSize,
                    center = Offset(px, py)
                )
            }
            for (ring in 1..2) {
                rotate(degrees = (if (ring == 1) orbitAngle else counterOrbitAngle) * 0.45f, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = palette.brightAccent.copy(alpha = 0.20f * formation),
                        topLeft = Offset(cx - maxR * (0.55f + ring * 0.18f), cy - maxR * (0.26f + ring * 0.10f)),
                        size = Size(maxR * (1.1f + ring * 0.36f), maxR * (0.52f + ring * 0.20f)),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }

        NoorLaunchAnimationStyle.MIHRAB_LOTUS_BLOOM -> {
            // Expanding concentric scalloped dome halo ripples
            for (wave in 1..4) {
                val waveR = maxR * (0.24f + wave * 0.18f) * (0.65f + 0.35f * formation) * (0.96f + 0.04f * pulseGlow)
                drawCircle(
                    color = palette.brightAccent.copy(alpha = (0.22f / wave) * formation),
                    radius = waveR,
                    center = Offset(cx, cy),
                    style = Stroke(width = (2.2f - wave * 0.35f).dp.toPx())
                )
            }
        }

        NoorLaunchAnimationStyle.SACRED_MANDALA -> {
            // Large faint geometric sacred mandala watermark rotating behind the emblem
            val petals = 12
            val r = maxR * 0.72f * formation
            rotate(degrees = counterOrbitAngle * 0.22f, pivot = Offset(cx, cy)) {
                for (i in 0 until petals) {
                    val deg = i * (360f / petals)
                    rotate(degrees = deg, pivot = Offset(cx, cy)) {
                        drawOval(
                            color = palette.primaryAccent.copy(alpha = 0.10f * radiance),
                            topLeft = Offset(cx - r * 0.22f, cy - r),
                            size = Size(r * 0.44f, r),
                            style = Stroke(width = 1.1.dp.toPx())
                        )
                    }
                }
            }
        }

        else -> {
            // RUB_EL_HIZB_3D & IMPERIAL_COIN_FLIP: Concentric geometric halos + orbiting golden stardust
            for (ring in 1..3) {
                val r = maxR * (0.36f + ring * 0.19f) * (0.75f + 0.25f * formation)
                drawCircle(
                    color = palette.primaryAccent.copy(alpha = (0.16f / ring) * formation),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
            for (i in 0 until 18) {
                val angleRad = ((i * 20f) + orbitAngle * (if (i % 2 == 0) 0.5f else -0.35f)) * (PI / 180.0)
                val dist = maxR * (0.28f + (i % 5) * 0.13f) * formation
                val px = cx + (cos(angleRad) * dist).toFloat()
                val py = cy + (sin(angleRad) * dist).toFloat()
                drawCircle(
                    color = palette.brightAccent.copy(alpha = (0.26f + (i % 3) * 0.18f) * radiance),
                    radius = (1.5f + (i % 3)).dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}

private fun DrawScope.drawCenterpieceGeometry(
    style: NoorLaunchAnimationStyle,
    palette: SplashIconPalette,
    f: Float,
    glow: Float,
    orbitAngle: Float,
    counterOrbitAngle: Float,
    pulseGlow: Float,
    scratchPath: Path
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.37f

    val goldBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFFFF5CC), palette.brightAccent, palette.primaryAccent, palette.secondaryGlow),
        start = Offset(cx - r, cy - r),
        end = Offset(cx + r, cy + r)
    )

    when (style) {
        NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS -> {
            // Pointed Royal Islamic Arch Portal glowing behind the medallion
            val archW = r * 1.72f * f
            val archH = r * 2.08f * f
            scratchPath.reset()
            scratchPath.moveTo(cx - archW / 2f, cy + archH * 0.48f)
            scratchPath.lineTo(cx - archW / 2f, cy - archH * 0.08f)
            scratchPath.quadraticTo(cx - archW * 0.46f, cy - archH * 0.44f, cx, cy - archH * 0.56f)
            scratchPath.quadraticTo(cx + archW * 0.46f, cy - archH * 0.44f, cx + archW / 2f, cy - archH * 0.08f)
            scratchPath.lineTo(cx + archW / 2f, cy + archH * 0.48f)
            scratchPath.close()
            drawPath(path = scratchPath, color = palette.badgeBg.copy(alpha = 0.55f * f))
            drawPath(path = scratchPath, brush = goldBrush, style = Stroke(width = 2.8.dp.toPx()))

            // Glowing Crown Star at apex of the Royal Portal
            if (glow > 0.1f) {
                drawNoorStar(cx, cy - archH * 0.56f, 11.dp.toPx() * glow * pulseGlow, palette.brightAccent, scratchPath)
            }
        }

        NoorLaunchAnimationStyle.CELESTIAL_ORBIT -> {
            // Sweeping golden crescent arc & orbiting 4-point star satellite
            val orbitR = r * 1.12f * f
            rotate(degrees = orbitAngle * 0.7f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, palette.brightAccent, palette.primaryAccent, Color.Transparent),
                        center = Offset(cx, cy)
                    ),
                    startAngle = 15f,
                    sweepAngle = 240f * f,
                    useCenter = false,
                    topLeft = Offset(cx - orbitR, cy - orbitR),
                    size = Size(orbitR * 2f, orbitR * 2f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            // Orbiting bright star satellite
            val satRad = (orbitAngle * 1.15f) * (PI / 180.0)
            val satX = cx + (cos(satRad) * orbitR).toFloat()
            val satY = cy + (sin(satRad) * orbitR).toFloat()
            drawNoorStar(satX, satY, 10.dp.toPx() * glow * pulseGlow, palette.brightAccent, scratchPath)

            // Secondary tilted counter-orbiting halo
            rotate(degrees = counterOrbitAngle * 0.5f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = palette.secondaryGlow.copy(alpha = 0.55f * glow),
                    topLeft = Offset(cx - r * 1.24f, cy - r * 0.68f),
                    size = Size(r * 2.48f, r * 1.36f),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }
        }

        NoorLaunchAnimationStyle.MIHRAB_LOTUS_BLOOM -> {
            // 8 blooming lotus-arch petals radiating harmoniously around the app icon
            val petalCount = 8
            val petalLen = r * 1.15f * f
            for (i in 0 until petalCount) {
                val deg = i * (360f / petalCount) + orbitAngle * 0.14f
                rotate(degrees = deg, pivot = Offset(cx, cy)) {
                    scratchPath.reset()
                    scratchPath.moveTo(cx, cy - r * 0.45f * f)
                    scratchPath.quadraticTo(cx + r * 0.34f * f, cy - petalLen * 0.78f, cx, cy - petalLen * 1.12f)
                    scratchPath.quadraticTo(cx - r * 0.34f * f, cy - petalLen * 0.78f, cx, cy - r * 0.45f * f)
                    scratchPath.close()
                    drawPath(path = scratchPath, color = palette.secondaryGlow.copy(alpha = 0.22f * glow))
                    drawPath(path = scratchPath, brush = goldBrush, style = Stroke(width = 1.6.dp.toPx()))
                }
            }
        }

        NoorLaunchAnimationStyle.IMPERIAL_COIN_FLIP -> {
            // Extruded golden metallic coin rim + radiant starburst rays
            val coinR = r * 1.06f * f
            for (step in 5 downTo 1) {
                drawCircle(
                    color = palette.primaryAccent.copy(alpha = (0.12f * step) * f),
                    radius = coinR + step * 2.dp.toPx(),
                    center = Offset(cx, cy + step * 1.4.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            // 16 fine crown ticks around the imperial medallion
            rotate(degrees = orbitAngle * 0.35f, pivot = Offset(cx, cy)) {
                for (i in 0 until 16) {
                    val a = i * (360f / 16f) * (PI / 180.0)
                    val inner = coinR * 0.92f
                    val outer = coinR * (if (i % 2 == 0) 1.14f else 1.05f)
                    drawLine(
                        color = palette.brightAccent.copy(alpha = 0.72f * glow),
                        start = Offset(cx + (cos(a) * inner).toFloat(), cy + (sin(a) * inner).toFloat()),
                        end = Offset(cx + (cos(a) * outer).toFloat(), cy + (sin(a) * outer).toFloat()),
                        strokeWidth = (if (i % 2 == 0) 2.2f else 1.2f).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        NoorLaunchAnimationStyle.SACRED_MANDALA -> {
            // Dual counter-rotating 12-point Islamic geometric star rings
            val outerR = r * 1.18f * f
            val innerR = r * 0.96f * f
            rotate(degrees = orbitAngle * 0.45f, pivot = Offset(cx, cy)) {
                drawStarPolygon(cx, cy, outerR, outerR * 0.78f, 12, goldBrush, 2.dp.toPx(), scratchPath)
            }
            rotate(degrees = counterOrbitAngle * 0.55f, pivot = Offset(cx, cy)) {
                drawStarPolygon(cx, cy, innerR, innerR * 0.76f, 8, Brush.linearGradient(listOf(palette.brightAccent, palette.secondaryGlow)), 1.8.dp.toPx(), scratchPath)
            }
        }

        else -> {
            // RUB_EL_HIZB_3D: Classic 3D interlocking 8-pointed Rub el Hizb + tilted orbital halo
            val sqSize = r * 1.48f * f
            val sqTopLeft = Offset(cx - sqSize / 2f, cy - sqSize / 2f)

            for (depthStep in 4 downTo 1) {
                val dy = depthStep * 2.2.dp.toPx()
                val topLeft = Offset(cx - sqSize / 2f, cy - sqSize / 2f + dy)
                val shadowColor = palette.bevelDark.copy(alpha = 0.45f * f)
                rotate(degrees = 45f * f, pivot = Offset(cx, cy + dy)) {
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = topLeft,
                        size = Size(sqSize, sqSize),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                }
            }

            rotate(degrees = orbitAngle * 0.6f, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.brightAccent.copy(alpha = 0.85f * glow),
                            Color.Transparent,
                            palette.primaryAccent.copy(alpha = 0.65f * glow),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy)
                    ),
                    topLeft = Offset(cx - r * 1.28f, cy - r * 0.66f),
                    size = Size(r * 2.56f, r * 1.32f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            val bevelFill = Brush.linearGradient(
                colors = listOf(palette.secondaryGlow, palette.bgTop, palette.bevelDark),
                start = sqTopLeft,
                end = Offset(cx + sqSize / 2f, cy + sqSize / 2f)
            )
            rotate(degrees = -45f * (1f - f), pivot = Offset(cx, cy)) {
                drawRoundRect(brush = bevelFill, topLeft = sqTopLeft, size = Size(sqSize, sqSize), cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()))
                drawRoundRect(brush = goldBrush, topLeft = sqTopLeft, size = Size(sqSize, sqSize), cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()), style = Stroke(width = 2.8.dp.toPx()))
            }
            rotate(degrees = 90f - 45f * f, pivot = Offset(cx, cy)) {
                drawRoundRect(brush = bevelFill, topLeft = sqTopLeft, size = Size(sqSize, sqSize), cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()))
                drawRoundRect(brush = goldBrush, topLeft = sqTopLeft, size = Size(sqSize, sqSize), cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()), style = Stroke(width = 2.8.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.drawNoorStar(
    cx: Float,
    cy: Float,
    starR: Float,
    accent: Color,
    path: Path
) {
    if (starR <= 1f) return
    path.reset()
    path.moveTo(cx, cy - starR)
    path.quadraticTo(cx, cy, cx + starR, cy)
    path.quadraticTo(cx, cy, cx, cy + starR)
    path.quadraticTo(cx, cy, cx - starR, cy)
    path.quadraticTo(cx, cy, cx, cy - starR)
    path.close()
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color.White, accent, accent.copy(alpha = 0.1f)),
            center = Offset(cx, cy),
            radius = starR
        )
    )
}

private fun DrawScope.drawStarPolygon(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    points: Int,
    brush: Brush,
    strokeWidthPx: Float,
    path: Path
) {
    if (outerR <= 1f) return
    val totalVerts = points * 2
    path.reset()
    for (i in 0 until totalVerts) {
        val rad = (i * (360.0 / totalVerts) - 90.0) * (PI / 180.0)
        val radius = if (i % 2 == 0) outerR else innerR
        val x = cx + (cos(rad) * radius).toFloat()
        val y = cy + (sin(rad) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, brush = brush, style = Stroke(width = strokeWidthPx))
}
