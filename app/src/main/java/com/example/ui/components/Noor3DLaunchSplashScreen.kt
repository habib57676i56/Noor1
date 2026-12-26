package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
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
        bgTop = Color(0xFF104937),
        bgMid = Color(0xFF07281E),
        bgDeep = Color(0xFF03140F),
        primaryAccent = Color(0xFFD4AF37),
        brightAccent = Color(0xFFFDE99E),
        secondaryGlow = Color(0xFF1C8A66),
        badgeBg = Color(0xFF093125),
        bevelDark = Color(0xFF031912)
    )
    NoorLauncherIconPreset.ROYAL_KAABA -> SplashIconPalette(
        bgTop = Color(0xFF211A0F),
        bgMid = Color(0xFF0C0A08),
        bgDeep = Color(0xFF030203),
        primaryAccent = Color(0xFFD9A73E),
        brightAccent = Color(0xFFFFE99E),
        secondaryGlow = Color(0xFFA6781E),
        badgeBg = Color(0xFF17120B),
        bevelDark = Color(0xFF060504)
    )
    NoorLauncherIconPreset.MADINAH_DOME -> SplashIconPalette(
        bgTop = Color(0xFF0C5338),
        bgMid = Color(0xFF052A1B),
        bgDeep = Color(0xFF02110B),
        primaryAccent = Color(0xFF34D399),
        brightAccent = Color(0xFFFFF2C4),
        secondaryGlow = Color(0xFF10B981),
        badgeBg = Color(0xFF083624),
        bevelDark = Color(0xFF021810)
    )
    NoorLauncherIconPreset.RAMADAN_CRESCENT -> SplashIconPalette(
        bgTop = Color(0xFF122F64),
        bgMid = Color(0xFF071530),
        bgDeep = Color(0xFF020814),
        primaryAccent = Color(0xFFF59E0B),
        brightAccent = Color(0xFFFEE9A4),
        secondaryGlow = Color(0xFF38BDF8),
        badgeBg = Color(0xFF0B1E44),
        bevelDark = Color(0xFF030A1B)
    )
    NoorLauncherIconPreset.IMPERIAL_GOLD -> SplashIconPalette(
        bgTop = Color(0xFF3B1C58),
        bgMid = Color(0xFF1D102D),
        bgDeep = Color(0xFF0A0512),
        primaryAccent = Color(0xFFF5B727),
        brightAccent = Color(0xFFFFF3CC),
        secondaryGlow = Color(0xFF2DD4BF),
        badgeBg = Color(0xFF27133D),
        bevelDark = Color(0xFF11071C)
    )
    NoorLauncherIconPreset.EMERALD_GOLD_STUDIO -> SplashIconPalette(
        bgTop = Color(0xFF1A4331),
        bgMid = Color(0xFF0C2A1E),
        bgDeep = Color(0xFF061B12),
        primaryAccent = Color(0xFFD9AE48),
        brightAccent = Color(0xFFFFF0B4),
        secondaryGlow = Color(0xFF249468),
        badgeBg = Color(0xFF0F2F21),
        bevelDark = Color(0xFF06160F)
    )
}

private val ArchitecturalEase = CubicBezierEasing(0.18f, 0.88f, 0.22f, 1f)
private val SilkEase = CubicBezierEasing(0.25f, 0.10f, 0.25f, 1f)

/**
 * Rare Architectural Launch Entrance for NOOR — "Sacred Astrolabe Aperture".
 *
 * Choreography:
 * 1. Deep velvet sanctuary atmosphere opens with a soft rising Fajr horizon bloom and engraved astrolabe meridians.
 * 2. Live molten-gold geometric strokes (`PathMeasure`) trace interlocking Islamic star geometry & a pointed portal arch,
 *    with warm luminous pen-nib sparks riding the leading tips of each stroke.
 * 3. A silent horizontal dawn-light slit expands from the center and parts, unveiling the sculpted launcher medallion
 *    framed by a precision 72-tick engraved brass compass bezel & dual hairline parallax gimbal rings.
 * 4. A single calm sacred ripple wave radiates outward as a diagonal liquid-gold sheen sweeps the icon.
 * 5. Calligraphy title rises above a self-drawing diamond centerline rule, followed by the sincere Dua veil.
 *
 * Preserves all 6 `NoorLaunchAnimationStyle` keys, active launcher icon presets, and existing test tags.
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

    val traceProgress = remember { Animatable(0f) }       // 0..1 live gold ink geometry drawing
    val apertureSlit = remember { Animatable(0f) }        // 0..1 horizontal Fajr slit opening
    val medallionReveal = remember { Animatable(0f) }     // 0..1 icon medallion unveil + lock-in
    val spin3DY = remember { Animatable(0f) }             // subtle serene perspective settle
    val tilt3DX = remember { Animatable(0f) }
    val lockRipple = remember { Animatable(0f) }          // 0..1 single calm expanding sacred ring
    val coreRadiance = remember { Animatable(0f) }        // 0..1 steady atmospheric sanctuary glow
    val sheenProgress = remember { Animatable(-0.6f) }    // diagonal metallic glint across icon
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val ruleExpand = remember { Animatable(0f) }          // 0..1 centerline gold diamond divider
    val duaAlpha = remember { Animatable(0f) }
    val loadingProgress = remember { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "splash_astrolabe_drift")
    val slowDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_astrolabe_drift"
    )
    val counterDrift by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_astrolabe_drift"
    )
    val breath by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_breath"
    )

    LaunchedEffect(visible, iconPreset.key, effectiveStyle.key) {
        if (!visible) return@LaunchedEffect

        traceProgress.snapTo(0f)
        apertureSlit.snapTo(0f)
        medallionReveal.snapTo(0f)
        lockRipple.snapTo(0f)
        coreRadiance.snapTo(0f)
        sheenProgress.snapTo(-0.6f)
        titleAlpha.snapTo(0f)
        titleOffsetY.snapTo(22f)
        ruleExpand.snapTo(0f)
        duaAlpha.snapTo(0f)
        loadingProgress.snapTo(0f)

        // Serene, dignified perspective angles (subtle luxury — never dizzying)
        when (effectiveStyle) {
            NoorLaunchAnimationStyle.IMPERIAL_COIN_FLIP -> {
                spin3DY.snapTo(-180f)
                tilt3DX.snapTo(14f)
            }
            NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS -> {
                spin3DY.snapTo(-22f)
                tilt3DX.snapTo(12f)
            }
            NoorLaunchAnimationStyle.CELESTIAL_ORBIT -> {
                spin3DY.snapTo(28f)
                tilt3DX.snapTo(-12f)
            }
            NoorLaunchAnimationStyle.MIHRAB_LOTUS_BLOOM -> {
                spin3DY.snapTo(-18f)
                tilt3DX.snapTo(10f)
            }
            NoorLaunchAnimationStyle.SACRED_MANDALA -> {
                spin3DY.snapTo(-32f)
                tilt3DX.snapTo(-10f)
            }
            else -> {
                spin3DY.snapTo(-36f)
                tilt3DX.snapTo(14f)
            }
        }

        // Let frame 0 lay out cleanly so the very first golden ink stroke is visible
        withFrameNanos { }

        val jobs = listOf(
            // Phase 1: Molten-gold geometric ink trace begins immediately
            launch {
                traceProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1120, easing = ArchitecturalEase)
                )
            },
            // Phase 2: Horizontal Fajr dawn slit parts quietly from the center
            launch {
                delay(180)
                apertureSlit.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 680, easing = ArchitecturalEase)
                )
            },
            // Phase 3: Sanctuary glow rises steadily
            launch {
                delay(140)
                coreRadiance.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1050, easing = SilkEase)
                )
            },
            // Phase 4: Sculpted icon medallion unveils & aligns in calm 3D perspective
            launch {
                delay(290)
                launch {
                    medallionReveal.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 820, easing = ArchitecturalEase)
                    )
                }
                launch {
                    val spinDuration = if (effectiveStyle == NoorLaunchAnimationStyle.IMPERIAL_COIN_FLIP) 1100 else 920
                    spin3DY.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = spinDuration, easing = ArchitecturalEase)
                    )
                }
                launch {
                    tilt3DX.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 900, easing = ArchitecturalEase)
                    )
                }
            },
            // Phase 5: Single calm expanding sacred ripple on lock-in
            launch {
                delay(620)
                lockRipple.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1050, easing = ArchitecturalEase)
                )
            },
            // Phase 6: Diagonal liquid-gold specular glint across the revealed icon
            launch {
                delay(760)
                sheenProgress.animateTo(
                    targetValue = 1.6f,
                    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
                )
            },
            // Phase 7: Calligraphy title + self-drawing diamond rule
            launch {
                delay(640)
                launch { titleAlpha.animateTo(1f, tween(580, easing = SilkEase)) }
                launch { titleOffsetY.animateTo(0f, tween(680, easing = ArchitecturalEase)) }
                delay(140)
                ruleExpand.animateTo(1f, tween(560, easing = ArchitecturalEase))
            },
            // Phase 8: Sincere Dua veil appears softly
            launch {
                delay(960)
                duaAlpha.animateTo(1f, tween(560, easing = SilkEase))
            },
            // Phase 9: Hairline progress indicator completes cleanly (~2.15s total)
            launch {
                loadingProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 2080, easing = FastOutSlowInEasing)
                )
            }
        )
        jobs.forEach { it.join() }
        delay(180)
        onFinished()
    }

    val scratchPath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }
    val dustSeeds = remember {
        List(28) { idx ->
            val angle = (idx * 137.508f) * (PI / 180.0)
            val radiusFactor = 0.22f + ((idx * 37) % 100) / 145f
            val speedFactor = 0.55f + ((idx * 19) % 100) / 180f
            val sizeDp = 0.9f + ((idx * 13) % 100) / 55f
            Triple(angle, radiusFactor, speedFactor to sizeDp)
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(340, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.04f, animationSpec = tween(340, easing = FastOutSlowInEasing))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(palette.bgTop, palette.bgMid, palette.bgDeep),
                        radius = 1650f
                    )
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    if (traceProgress.value > 0.15f) onFinished()
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("noor_3d_launch_splash"),
            contentAlignment = Alignment.Center
        ) {
            // Layer 1: Architectural Astrolabe Dome Grid, Dawn Horizon Bloom, Aperture Slit & Suspended Gold Dust
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRareSanctuaryBackdrop(
                    style = effectiveStyle,
                    palette = palette,
                    trace = traceProgress.value,
                    slit = apertureSlit.value,
                    radiance = coreRadiance.value,
                    ripple = lockRipple.value,
                    slowDrift = slowDrift,
                    counterDrift = counterDrift,
                    breath = breath,
                    dustSeeds = dustSeeds,
                    scratchPath = scratchPath
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Layer 2: Centerpiece Live-Traced Geometric Portal & Sculpted Astrolabe Medallion
                Box(
                    modifier = Modifier.size(276.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Ultra-refined tilted hairline brass gimbal rings (quiet, astronomical precision)
                    Canvas(
                        modifier = Modifier
                            .size(264.dp)
                            .graphicsLayer {
                                cameraDistance = 14f * density
                                rotationX = 72f
                                rotationY = (spin3DY.value * 0.22f) + 14f
                                rotationZ = slowDrift * 0.9f
                                val s = 0.72f + 0.28f * traceProgress.value
                                scaleX = s
                                scaleY = s
                                alpha = (coreRadiance.value * 0.85f).coerceIn(0f, 0.85f)
                            }
                    ) {
                        val ringR = size.minDimension * 0.48f
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    palette.brightAccent.copy(alpha = 0.82f),
                                    palette.primaryAccent.copy(alpha = 0.28f),
                                    Color.Transparent,
                                    palette.secondaryGlow.copy(alpha = 0.55f),
                                    Color.Transparent
                                )
                            ),
                            radius = ringR,
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .size(244.dp)
                            .graphicsLayer {
                                cameraDistance = 14f * density
                                rotationX = -68f
                                rotationY = (-spin3DY.value * 0.18f) - 16f
                                rotationZ = counterDrift * 0.7f
                                val s = 0.78f + 0.22f * traceProgress.value
                                scaleX = s
                                scaleY = s
                                alpha = (coreRadiance.value * 0.68f).coerceIn(0f, 0.68f)
                            }
                    ) {
                        val ringR = size.minDimension * 0.47f
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    palette.primaryAccent.copy(alpha = 0.60f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.48f),
                                    Color.Transparent,
                                    palette.brightAccent.copy(alpha = 0.42f)
                                )
                            ),
                            radius = ringR,
                            style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Live-Traced Sacred Geometry Frame + 72-Tick Engraved Compass Bezel
                    Box(
                        modifier = Modifier
                            .size(252.dp)
                            .graphicsLayer {
                                cameraDistance = 13f * density
                                rotationY = spin3DY.value
                                rotationX = tilt3DX.value
                                translationY = -(2.5f * (breath - 1f) * density)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRareCenterpieceGeometry(
                                style = effectiveStyle,
                                palette = palette,
                                trace = traceProgress.value,
                                reveal = medallionReveal.value,
                                glow = coreRadiance.value,
                                slowDrift = slowDrift,
                                counterDrift = counterDrift,
                                breath = breath,
                                scratchPath = scratchPath,
                                segmentPath = segmentPath,
                                pathMeasure = pathMeasure
                            )
                        }

                        // Active Launcher Icon unveiled cleanly inside a sculpted double-beveled medallion
                        val iconShape = if (
                            effectiveStyle == NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS ||
                            effectiveStyle == NoorLaunchAnimationStyle.MIHRAB_LOTUS_BLOOM
                        ) {
                            RoundedCornerShape(30.dp)
                        } else {
                            CircleShape
                        }
                        val iconDiameter = 112.dp
                        Box(
                            modifier = Modifier
                                .size(iconDiameter)
                                .graphicsLayer {
                                    val unveilScale = 0.84f + 0.16f * medallionReveal.value
                                    scaleX = unveilScale
                                    scaleY = unveilScale
                                    alpha = medallionReveal.value.coerceIn(0f, 1f)
                                }
                                .clip(iconShape)
                                .background(palette.bevelDark)
                                .border(
                                    width = 1.8.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFFFF8E0),
                                            palette.brightAccent,
                                            palette.primaryAccent.copy(alpha = 0.85f),
                                            palette.secondaryGlow.copy(alpha = 0.7f)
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
                            // Diagonal liquid-gold specular glint gliding smoothly across the medallion
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sweepX = size.width * sheenProgress.value
                                if (sheenProgress.value in -0.5f..1.5f) {
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.36f),
                                                palette.brightAccent.copy(alpha = 0.22f),
                                                Color.Transparent
                                            ),
                                            start = Offset(sweepX - size.width * 0.32f, 0f),
                                            end = Offset(sweepX + size.width * 0.32f, size.height)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Layer 3: Calligraphy Title + Self-Drawing Illuminated Centerline Rule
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
                        fontSize = 46.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.brightAccent,
                        textAlign = TextAlign.Center
                    )
                    // Self-drawing hairline rule parting symmetrically from a central diamond
                    Canvas(
                        modifier = Modifier
                            .width(164.dp)
                            .height(12.dp)
                    ) {
                        val midX = size.width / 2f
                        val midY = size.height / 2f
                        val arm = (size.width * 0.44f) * ruleExpand.value
                        val gap = 7.dp.toPx()
                        if (arm > gap) {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.Transparent, palette.brightAccent.copy(alpha = 0.85f)),
                                    startX = midX - arm,
                                    endX = midX - gap
                                ),
                                start = Offset(midX - arm, midY),
                                end = Offset(midX - gap, midY),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(palette.brightAccent.copy(alpha = 0.85f), Color.Transparent),
                                    startX = midX + gap,
                                    endX = midX + arm
                                ),
                                start = Offset(midX + gap, midY),
                                end = Offset(midX + arm, midY),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        if (ruleExpand.value > 0.05f) {
                            val d = 3.2.dp.toPx() * ruleExpand.value
                            val diamond = Path().apply {
                                moveTo(midX, midY - d)
                                lineTo(midX + d, midY)
                                lineTo(midX, midY + d)
                                lineTo(midX - d, midY)
                                close()
                            }
                            drawPath(diamond, color = palette.brightAccent)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "القرآن الكريم · الصلاة · الذكر",
                            "Holy Quran · Prayer · Remembrance",
                            "Qur'oni Karim · Namoz · Zikr"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.78f),
                        letterSpacing = 1.0.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Layer 4: Sincere Dua Veil — "لا تنسونا من صالح دعائكم"
                Box(
                    modifier = Modifier
                        .alpha(duaAlpha.value)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.badgeBg.copy(alpha = 0.56f))
                        .border(
                            width = 0.9.dp,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    palette.brightAccent.copy(alpha = 0.62f),
                                    Color.Transparent
                                )
                            ),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 24.dp, vertical = 11.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(palette.brightAccent.copy(alpha = 0.9f))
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
                            color = Color(0xFFFFF5D4),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("splash_dua_message")
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(palette.brightAccent.copy(alpha = 0.9f))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Layer 5: Whisper-Thin Astrolabe Progress Hairline with Luminous Tip
                Canvas(
                    modifier = Modifier
                        .width(156.dp)
                        .height(10.dp)
                ) {
                    val midY = size.height / 2f
                    val p = loadingProgress.value.coerceIn(0f, 1f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    if (p > 0.01f) {
                        val endX = size.width * p
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    palette.secondaryGlow.copy(alpha = 0.5f),
                                    palette.primaryAccent,
                                    palette.brightAccent
                                ),
                                startX = 0f,
                                endX = endX
                            ),
                            start = Offset(0f, midY),
                            end = Offset(endX, midY),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, palette.brightAccent.copy(alpha = 0.5f), Color.Transparent),
                                center = Offset(endX, midY),
                                radius = 5.dp.toPx()
                            ),
                            radius = 5.dp.toPx(),
                            center = Offset(endX, midY)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = L10n.pick(lang, "اضغط في أي مكان للمتابعة", "Tap anywhere to continue"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.50f),
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}

private fun DrawScope.drawRareSanctuaryBackdrop(
    style: NoorLaunchAnimationStyle,
    palette: SplashIconPalette,
    trace: Float,
    slit: Float,
    radiance: Float,
    ripple: Float,
    slowDrift: Float,
    counterDrift: Float,
    breath: Float,
    dustSeeds: List<Triple<Double, Float, Pair<Float, Float>>>,
    scratchPath: Path
) {
    val cx = size.width / 2f
    val cy = size.height * 0.405f
    val maxR = size.minDimension * 0.72f

    // 1. Soft rising Fajr sanctuary bloom behind the emblem
    val bloomShiftY = cy + (1f - radiance) * 44.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.brightAccent.copy(alpha = 0.22f * radiance * breath),
                palette.secondaryGlow.copy(alpha = 0.14f * radiance),
                palette.bgTop.copy(alpha = 0.08f * radiance),
                Color.Transparent
            ),
            center = Offset(cx, bloomShiftY),
            radius = maxR * 1.15f
        ),
        radius = maxR * 1.15f,
        center = Offset(cx, bloomShiftY)
    )

    // 2. Engraved architectural astrolabe dome grid (hairline concentric parallels + tilted meridians)
    val gridAlpha = (0.095f * (0.35f + 0.65f * radiance))
    val gridRings = listOf(0.38f, 0.58f, 0.80f, 1.04f)
    for (factor in gridRings) {
        drawCircle(
            color = palette.primaryAccent.copy(alpha = gridAlpha),
            radius = maxR * factor * (0.90f + 0.10f * trace),
            center = Offset(cx, cy),
            style = Stroke(width = 0.8.dp.toPx())
        )
    }
    // 16 subtle architectural compass azimuth lines radiating from sanctuary center
    rotate(degrees = slowDrift * 0.18f, pivot = Offset(cx, cy)) {
        val innerAz = maxR * 0.26f
        val outerAz = maxR * 1.08f * (0.4f + 0.6f * trace)
        for (i in 0 until 16) {
            val rad = (i * 22.5) * (PI / 180.0)
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            drawLine(
                color = palette.primaryAccent.copy(alpha = if (i % 4 == 0) gridAlpha * 1.55f else gridAlpha * 0.7f),
                start = Offset(cx + cosA * innerAz, cy + sinA * innerAz),
                end = Offset(cx + cosA * outerAz, cy + sinA * outerAz),
                strokeWidth = 0.7.dp.toPx()
            )
        }
    }

    // 3. Subtle giant 12-petal sacred muqarnas watermark breathing far behind the scene
    if (style == NoorLaunchAnimationStyle.SACRED_MANDALA || style == NoorLaunchAnimationStyle.RUB_EL_HIZB_3D) {
        val r = maxR * 0.78f * (0.82f + 0.18f * trace)
        rotate(degrees = counterDrift * 0.14f, pivot = Offset(cx, cy)) {
            for (i in 0 until 12) {
                rotate(degrees = i * 30f, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = palette.primaryAccent.copy(alpha = 0.055f * radiance),
                        topLeft = Offset(cx - r * 0.19f, cy - r),
                        size = Size(r * 0.38f, r),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }
            }
        }
    }

    // 4. Signature volumetric Fajr rays for Royal Portal Rays style (gentle, translucent)
    if (style == NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS) {
        val rayLen = size.maxDimension * 0.68f * radiance
        for (i in 0 until 10) {
            val deg = i * 36f + slowDrift * 0.15f
            rotate(degrees = deg, pivot = Offset(cx, cy)) {
                scratchPath.reset()
                scratchPath.moveTo(cx, cy)
                scratchPath.lineTo(cx - 20.dp.toPx(), cy - rayLen)
                scratchPath.lineTo(cx + 20.dp.toPx(), cy - rayLen)
                scratchPath.close()
                drawPath(
                    path = scratchPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.brightAccent.copy(alpha = 0.09f * radiance),
                            Color.Transparent
                        ),
                        startY = cy,
                        endY = cy - rayLen
                    )
                )
            }
        }
    }

    // 5. Horizontal Fajr Aperture Light Slit — expands from center, then dissolves gracefully into ambient glow
    if (slit in 0.01f..0.99f) {
        val slitFade = sin(slit * PI).toFloat().coerceIn(0f, 1f)
        val slitHalfW = size.width * 0.50f * slit
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.brightAccent.copy(alpha = 0.45f * slitFade),
                    Color.White.copy(alpha = 0.92f * slitFade),
                    palette.brightAccent.copy(alpha = 0.45f * slitFade),
                    Color.Transparent
                ),
                startX = cx - slitHalfW,
                endX = cx + slitHalfW
            ),
            start = Offset(cx - slitHalfW, cy),
            end = Offset(cx + slitHalfW, cy),
            strokeWidth = (1.6f + 1.8f * (1f - slit)).dp.toPx(),
            cap = StrokeCap.Round
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.brightAccent.copy(alpha = 0.14f * slitFade),
                    Color.Transparent
                ),
                startY = cy - 42.dp.toPx() * slit,
                endY = cy + 42.dp.toPx() * slit
            ),
            topLeft = Offset(0f, cy - 42.dp.toPx() * slit),
            size = Size(size.width, 84.dp.toPx() * slit)
        )
    }

    // 6. Single serene sacred ripple wave radiating softly upon medallion lock-in
    if (ripple in 0.01f..0.99f) {
        val waveAlpha = ((1f - ripple) * 0.34f).coerceIn(0f, 0.34f)
        val waveR = maxR * (0.24f + 0.88f * ripple)
        drawCircle(
            color = palette.brightAccent.copy(alpha = waveAlpha),
            radius = waveR,
            center = Offset(cx, cy),
            style = Stroke(width = (1.9f * (1f - ripple * 0.6f)).dp.toPx())
        )
    }

    // 7. Delicate drifting golden dust motes floating in sanctuary light
    for ((baseAngle, radiusFactor, speedAndSize) in dustSeeds) {
        val (speedFactor, sizeDp) = speedAndSize
        val theta = baseAngle + (slowDrift * 0.0045 * speedFactor)
        val radialDrift = (1f - radiance) * 0.08f
        val dist = maxR * (radiusFactor - radialDrift)
        val px = cx + (cos(theta) * dist).toFloat()
        val py = cy + (sin(theta) * dist * 1.18f).toFloat() - (radiance * 14.dp.toPx() * speedFactor)
        val twinkle = (0.55f + 0.45f * sin(theta * 5.0)).toFloat()
        val moteAlpha = (0.14f + 0.34f * twinkle) * radiance
        if (moteAlpha > 0.02f) {
            drawCircle(
                color = if (sizeDp > 1.8f) palette.brightAccent.copy(alpha = moteAlpha) else Color.White.copy(alpha = moteAlpha * 0.8f),
                radius = sizeDp.dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}

private fun DrawScope.drawRareCenterpieceGeometry(
    style: NoorLaunchAnimationStyle,
    palette: SplashIconPalette,
    trace: Float,
    reveal: Float,
    glow: Float,
    slowDrift: Float,
    counterDrift: Float,
    breath: Float,
    scratchPath: Path,
    segmentPath: Path,
    pathMeasure: PathMeasure
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.38f

    val goldBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFFFF8DC), palette.brightAccent, palette.primaryAccent, palette.secondaryGlow),
        start = Offset(cx - r, cy - r),
        end = Offset(cx + r, cy + r)
    )

    // Precision 72-tick engraved brass astrolabe bezel encircling the icon medallion
    val bezelR = r * 0.86f
    val tickReveal = ((trace - 0.10f) / 0.78f).coerceIn(0f, 1f)
    if (tickReveal > 0.02f) {
        rotate(degrees = slowDrift * 0.25f, pivot = Offset(cx, cy)) {
            val totalTicks = 72
            val drawnTicks = (totalTicks * tickReveal).toInt()
            for (i in 0 until drawnTicks) {
                val a = (i * (360.0 / totalTicks)) * (PI / 180.0)
                val isMajor = i % 9 == 0
                val isMid = i % 3 == 0
                val inner = bezelR * (if (isMajor) 0.89f else if (isMid) 0.93f else 0.955f)
                val outer = bezelR * (if (isMajor) 1.02f else 0.995f)
                drawLine(
                    color = palette.brightAccent.copy(alpha = if (isMajor) 0.86f else if (isMid) 0.50f else 0.26f),
                    start = Offset(cx + (cos(a) * inner).toFloat(), cy + (sin(a) * inner).toFloat()),
                    end = Offset(cx + (cos(a) * outer).toFloat(), cy + (sin(a) * outer).toFloat()),
                    strokeWidth = (if (isMajor) 1.7f else 0.9f).dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }

    // Core signature live-traced molten-gold geometric emblem per style
    when (style) {
        NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS -> {
            // Pointed Royal Islamic Arch traced live from both shoulders to the apex
            val archW = r * 1.66f
            val archH = r * 1.98f
            scratchPath.reset()
            scratchPath.moveTo(cx - archW / 2f, cy + archH * 0.44f)
            scratchPath.lineTo(cx - archW / 2f, cy - archH * 0.08f)
            scratchPath.quadraticTo(cx - archW * 0.46f, cy - archH * 0.42f, cx, cy - archH * 0.54f)
            scratchPath.quadraticTo(cx + archW * 0.46f, cy - archH * 0.42f, cx + archW / 2f, cy - archH * 0.08f)
            scratchPath.lineTo(cx + archW / 2f, cy + archH * 0.44f)
            scratchPath.close()
            drawPathWithNibTrace(scratchPath, segmentPath, pathMeasure, trace, goldBrush, 2.2.dp.toPx(), palette.brightAccent)
            if (reveal > 0.25f) {
                drawNoorStar(cx, cy - archH * 0.54f, 9.5.dp.toPx() * reveal * breath, palette.brightAccent, scratchPath)
            }
        }

        NoorLaunchAnimationStyle.CELESTIAL_ORBIT -> {
            // Traced astrolabe orbital arc + luminous satellite star
            val orbitR = r * 1.06f
            scratchPath.reset()
            scratchPath.addOval(Rect(cx - orbitR, cy - orbitR, cx + orbitR, cy + orbitR))
            drawPathWithNibTrace(scratchPath, segmentPath, pathMeasure, trace, goldBrush, 1.8.dp.toPx(), palette.brightAccent)
            val satRad = (slowDrift * 1.3f) * (PI / 180.0)
            val satX = cx + (cos(satRad) * orbitR).toFloat()
            val satY = cy + (sin(satRad) * orbitR).toFloat()
            drawNoorStar(satX, satY, 9.dp.toPx() * glow * breath, palette.brightAccent, scratchPath)
        }

        NoorLaunchAnimationStyle.MIHRAB_LOTUS_BLOOM -> {
            // 8 serene pointed Islamic dome petals tracing open harmoniously
            val petalLen = r * 1.08f
            for (i in 0 until 8) {
                rotate(degrees = i * 45f + slowDrift * 0.12f, pivot = Offset(cx, cy)) {
                    scratchPath.reset()
                    scratchPath.moveTo(cx, cy - r * 0.56f)
                    scratchPath.quadraticTo(cx + r * 0.26f, cy - petalLen * 0.82f, cx, cy - petalLen * 1.08f)
                    scratchPath.quadraticTo(cx - r * 0.26f, cy - petalLen * 0.82f, cx, cy - r * 0.56f)
                    scratchPath.close()
                    drawPathWithNibTrace(scratchPath, segmentPath, pathMeasure, trace, goldBrush, 1.4.dp.toPx(), palette.brightAccent)
                }
            }
        }

        NoorLaunchAnimationStyle.SACRED_MANDALA -> {
            // Dual counter-turning 12-point & 8-point traced Islamic geometric stars
            val outerR = r * 1.14f
            val innerR = r * 0.94f
            rotate(degrees = slowDrift * 0.24f, pivot = Offset(cx, cy)) {
                buildStarPolygonPath(cx, cy, outerR, outerR * 0.78f, 12, scratchPath)
                drawPathWithNibTrace(scratchPath, segmentPath, pathMeasure, trace, goldBrush, 1.7.dp.toPx(), palette.brightAccent)
            }
            rotate(degrees = counterDrift * 0.30f, pivot = Offset(cx, cy)) {
                buildStarPolygonPath(cx, cy, innerR, innerR * 0.76f, 8, scratchPath)
                drawPathWithNibTrace(
                    scratchPath,
                    segmentPath,
                    pathMeasure,
                    ((trace - 0.12f) / 0.88f).coerceIn(0f, 1f),
                    Brush.linearGradient(listOf(palette.brightAccent, palette.secondaryGlow)),
                    1.4.dp.toPx(),
                    palette.brightAccent
                )
            }
        }

        else -> {
            // Signature Live-Traced Interlocking 8-Pointed Rub el Hizb (Khatam) — Museum-Grade Luxury
            val sqSize = r * 1.44f
            val half = sqSize / 2f
            val corner = 14.dp.toPx()

            // Faint dark sculpted backdrop once trace passes 45%
            val fillAlpha = ((reveal) * 0.42f).coerceIn(0f, 0.42f)
            if (fillAlpha > 0.01f) {
                drawRoundRect(
                    color = palette.bevelDark.copy(alpha = fillAlpha),
                    topLeft = Offset(cx - half, cy - half),
                    size = Size(sqSize, sqSize),
                    cornerRadius = CornerRadius(corner, corner)
                )
                rotate(degrees = 45f, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        color = palette.bevelDark.copy(alpha = fillAlpha),
                        topLeft = Offset(cx - half, cy - half),
                        size = Size(sqSize, sqSize),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                }
            }

            // First square traced clockwise in liquid gold
            scratchPath.reset()
            scratchPath.addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = cx - half,
                    top = cy - half,
                    right = cx + half,
                    bottom = cy + half,
                    cornerRadius = CornerRadius(corner, corner)
                )
            )
            drawPathWithNibTrace(scratchPath, segmentPath, pathMeasure, trace, goldBrush, 2.2.dp.toPx(), palette.brightAccent)

            // Second interlocking square rotated 45° traced smoothly right behind
            rotate(degrees = 45f, pivot = Offset(cx, cy)) {
                drawPathWithNibTrace(
                    scratchPath,
                    segmentPath,
                    pathMeasure,
                    ((trace - 0.14f) / 0.86f).coerceIn(0f, 1f),
                    goldBrush,
                    2.2.dp.toPx(),
                    palette.brightAccent
                )
            }

            // 8 delicate cardinal jewel stars softly appearing at the vertices upon lock-in
            if (reveal > 0.35f) {
                val starAlpha = ((reveal - 0.35f) / 0.65f).coerceIn(0f, 1f)
                val starDist = r * 1.07f
                for (i in 0 until 8) {
                    val rad = (i * 45.0) * (PI / 180.0)
                    val sx = cx + (cos(rad) * starDist).toFloat()
                    val sy = cy + (sin(rad) * starDist).toFloat()
                    drawCircle(
                        color = palette.brightAccent.copy(alpha = 0.85f * starAlpha),
                        radius = (if (i % 2 == 0) 2.2f else 1.5f).dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }
        }
    }
}

/**
 * Draws a closed geometric [sourcePath] progressively from `0f` to `progress` using [PathMeasure],
 * with a glowing warm-white calligraphy-nib spark travelling at the leading tip while tracing.
 */
private fun DrawScope.drawPathWithNibTrace(
    sourcePath: Path,
    segmentPath: Path,
    pathMeasure: PathMeasure,
    progress: Float,
    brush: Brush,
    strokeWidthPx: Float,
    sparkColor: Color
) {
    if (progress <= 0.005f) return
    pathMeasure.setPath(sourcePath, forceClosed = false)
    val totalLength = pathMeasure.length
    if (totalLength <= 0f) return
    val stopDist = (totalLength * progress.coerceIn(0f, 1f))
    segmentPath.reset()
    pathMeasure.getSegment(0f, stopDist, segmentPath, startWithMoveTo = true)
    drawPath(
        path = segmentPath,
        brush = brush,
        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
    )
    // Leading molten-gold calligraphy nib spark (fades cleanly once the shape closes)
    if (progress in 0.02f..0.985f) {
        val pos = pathMeasure.getPosition(stopDist)
        if (pos != Offset.Unspecified) {
            val nibR = (strokeWidthPx * 2.9f).coerceAtLeast(5.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, sparkColor.copy(alpha = 0.72f), Color.Transparent),
                    center = pos,
                    radius = nibR
                ),
                radius = nibR,
                center = pos
            )
        }
    }
}

private fun buildStarPolygonPath(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    points: Int,
    path: Path
) {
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
