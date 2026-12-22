package com.example.ui.components

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.NoorEncryptedPrefs
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalNoorColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Rare, museum-grade Islamic celestial atmosphere worlds.
 * Each world re-tints the live rotating astrolabe, radial aurora, floating gold motes,
 * and fingertip sacred-geometry light blooms without obstructing readability.
 */
enum class NoorCelestialPreset(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val auroraPrimary: Color,
    val auroraSecondary: Color,
    val ringColor: Color,
    val moteColor: Color,
    val bloomColor: Color,
    val previewTop: Color,
    val previewBottom: Color
) {
    EMERALD_ASTROLABE(
        key = "emerald_astrolabe",
        labelAr = "الإسطرلاب الزمردي",
        labelEn = "Emerald Astrolabe",
        auroraPrimary = Color(0xFF16A073),
        auroraSecondary = Color(0xFFE5B84B),
        ringColor = Color(0xFFF3CF72),
        moteColor = Color(0xFFFFE49D),
        bloomColor = Color(0xFFF7D57E),
        previewTop = Color(0xFF0A3A2B),
        previewBottom = Color(0xFF041712)
    ),
    DOME_GOLD(
        key = "dome_gold",
        labelAr = "ذهب قبة الصخرة",
        labelEn = "Dome Gold",
        auroraPrimary = Color(0xFFD99426),
        auroraSecondary = Color(0xFF1B7A63),
        ringColor = Color(0xFFFFDF8A),
        moteColor = Color(0xFFFFEEB8),
        bloomColor = Color(0xFFFFCE5C),
        previewTop = Color(0xFF4C3308),
        previewBottom = Color(0xFF161004)
    ),
    MADINAH_DAWN(
        key = "madinah_dawn",
        labelAr = "فجر المدينة",
        labelEn = "Madinah Dawn",
        auroraPrimary = Color(0xFF39B79B),
        auroraSecondary = Color(0xFFE29BB2),
        ringColor = Color(0xFFFFE4DA),
        moteColor = Color(0xFFFFF2EC),
        bloomColor = Color(0xFFF5B7C8),
        previewTop = Color(0xFF1D3E48),
        previewBottom = Color(0xFF121C29)
    ),
    KAABA_NOCTURNE(
        key = "kaaba_nocturne",
        labelAr = "سكون الكعبة",
        labelEn = "Kaaba Nocturne",
        auroraPrimary = Color(0xFF283A5E),
        auroraSecondary = Color(0xFFD6AC46),
        ringColor = Color(0xFFE6C263),
        moteColor = Color(0xFFFCE5A2),
        bloomColor = Color(0xFFEBC567),
        previewTop = Color(0xFF171E2E),
        previewBottom = Color(0xFF07090F)
    ),
    PURE_SILENCE(
        key = "pure_silence",
        labelAr = "سكون كلاسيكي",
        labelEn = "Pure Silence",
        auroraPrimary = Color.Transparent,
        auroraSecondary = Color.Transparent,
        ringColor = Color.Transparent,
        moteColor = Color.Transparent,
        bloomColor = Color(0xFFE5C15C),
        previewTop = Color(0xFF10241F),
        previewBottom = Color(0xFF071310)
    );

    companion object {
        fun fromKey(key: String?): NoorCelestialPreset =
            entries.firstOrNull { it.key == key } ?: EMERALD_ASTROLABE
    }
}

@Immutable
data class NoorCelestialState(
    val preset: NoorCelestialPreset = NoorCelestialPreset.PURE_SILENCE,
    val astrolabeEnabled: Boolean = false,
    val particlesEnabled: Boolean = false,
    val touchLightEnabled: Boolean = false,
    val gyroFoilEnabled: Boolean = false
)

/**
 * Encrypted persistent store for the Living Celestial Noor visual effects system.
 */
object NoorCelestialStore {
    private const val PREFS_NAME = "noor_celestial_fx_prefs_v2"
    private const val KEY_PRESET = "celestial_preset"
    private const val KEY_ASTROLABE = "celestial_astrolabe"
    private const val KEY_PARTICLES = "celestial_particles"
    private const val KEY_TOUCH = "celestial_touch_bloom"
    private const val KEY_GYRO_FOIL = "celestial_gyro_foil"

    private val _state = MutableStateFlow(NoorCelestialState())
    val state: StateFlow<NoorCelestialState> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            _state.value = NoorCelestialState(
                preset = NoorCelestialPreset.fromKey(sp.getString(KEY_PRESET, NoorCelestialPreset.PURE_SILENCE.key)),
                astrolabeEnabled = sp.getBoolean(KEY_ASTROLABE, false),
                particlesEnabled = sp.getBoolean(KEY_PARTICLES, false),
                touchLightEnabled = sp.getBoolean(KEY_TOUCH, false),
                gyroFoilEnabled = sp.getBoolean(KEY_GYRO_FOIL, false)
            )
        }
    }

    private fun save(context: Context, transform: (NoorCelestialState) -> NoorCelestialState) {
        loaded = true
        val next = transform(_state.value)
        _state.value = next
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            sp.putString(KEY_PRESET, next.preset.key)
            sp.putBoolean(KEY_ASTROLABE, next.astrolabeEnabled)
            sp.putBoolean(KEY_PARTICLES, next.particlesEnabled)
            sp.putBoolean(KEY_TOUCH, next.touchLightEnabled)
            sp.putBoolean(KEY_GYRO_FOIL, next.gyroFoilEnabled)
        }
    }

    fun setPreset(context: Context, preset: NoorCelestialPreset) = save(context) { current ->
        if (preset == NoorCelestialPreset.PURE_SILENCE) {
            current.copy(
                preset = preset,
                astrolabeEnabled = false,
                particlesEnabled = false,
                touchLightEnabled = false,
                gyroFoilEnabled = false
            )
        } else if (current.preset == NoorCelestialPreset.PURE_SILENCE) {
            current.copy(
                preset = preset,
                astrolabeEnabled = true,
                particlesEnabled = true,
                touchLightEnabled = true,
                gyroFoilEnabled = true
            )
        } else {
            current.copy(preset = preset)
        }
    }
    fun setAstrolabeEnabled(context: Context, enabled: Boolean) = save(context) { cur ->
        cur.copy(
            preset = if (enabled && cur.preset == NoorCelestialPreset.PURE_SILENCE) NoorCelestialPreset.EMERALD_ASTROLABE else cur.preset,
            astrolabeEnabled = enabled
        )
    }
    fun setParticlesEnabled(context: Context, enabled: Boolean) = save(context) { cur ->
        cur.copy(
            preset = if (enabled && cur.preset == NoorCelestialPreset.PURE_SILENCE) NoorCelestialPreset.EMERALD_ASTROLABE else cur.preset,
            particlesEnabled = enabled
        )
    }
    fun setTouchLightEnabled(context: Context, enabled: Boolean) = save(context) { cur ->
        cur.copy(
            preset = if (enabled && cur.preset == NoorCelestialPreset.PURE_SILENCE) NoorCelestialPreset.EMERALD_ASTROLABE else cur.preset,
            touchLightEnabled = enabled
        )
    }
    fun setGyroFoilEnabled(context: Context, enabled: Boolean) = save(context) { cur ->
        cur.copy(
            preset = if (enabled && cur.preset == NoorCelestialPreset.PURE_SILENCE) NoorCelestialPreset.EMERALD_ASTROLABE else cur.preset,
            gyroFoilEnabled = enabled
        )
    }
}

private data class NoorMoteSeed(
    val xNorm: Float,
    val yOffset: Float,
    val speed: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val phase: Float,
    val radiusDp: Float,
    val alphaBase: Float
)

/**
 * Full-screen living celestial backdrop rendered beneath UI content:
 * 1) Harmonized atmospheric radial aurora
 * 2) Slowly counter-rotating engraved 12-point Islamic Astrolabe shifted by live phone tilt
 * 3) Silky drifting gold-leaf / lantern light motes
 */
@Composable
fun LivingCelestialBackdropLayer(
    modifier: Modifier = Modifier,
    pauseAnimation: Boolean = false
) {
    val context = LocalContext.current
    NoorCelestialStore.ensureLoaded(context)
    val fx by NoorCelestialStore.state.collectAsState()
    val noorColors = LocalNoorColors.current

    if (pauseAnimation || fx.preset == NoorCelestialPreset.PURE_SILENCE) return

    val isDark = noorColors.isDark
    val preset = fx.preset
    val gyroTilt = rememberGyroParallaxState(enabled = fx.astrolabeEnabled || fx.gyroFoilEnabled)

    val aurora1 by animateColorAsState(preset.auroraPrimary, tween(1100), label = "cel_a1")
    val aurora2 by animateColorAsState(preset.auroraSecondary, tween(1100), label = "cel_a2")
    val ringCol by animateColorAsState(preset.ringColor, tween(1100), label = "cel_ring")
    val moteCol by animateColorAsState(preset.moteColor, tween(1100), label = "cel_mote")

    val inf = rememberInfiniteTransition(label = "celestial_noor_backdrop")
    val orbitDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 88000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "astrolabe_orbit"
    )
    val driftPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mote_drift"
    )
    val breath by inf.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_breath"
    )

    val motes = remember {
        val rng = Random(786114)
        List(26) {
            NoorMoteSeed(
                xNorm = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.55f + rng.nextFloat() * 0.95f,
                swayAmp = 10f + rng.nextFloat() * 24f,
                swayFreq = 1f + rng.nextFloat() * 2f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                radiusDp = 1.1f + rng.nextFloat() * 2.1f,
                alphaBase = 0.25f + rng.nextFloat() * 0.5f
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val tiltDx = gyroTilt.x * 22.dp.toPx()
        val tiltDy = gyroTilt.y * 16.dp.toPx()
        val auroraScale = if (isDark) 1f else 0.42f

        // 1. Living Dual-Tone Celestial Aurora Orbs
        val orb1Center = Offset(w * 0.22f + tiltDx * 0.6f, h * 0.16f + tiltDy * 0.5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(aurora1.copy(alpha = 0.24f * auroraScale), Color.Transparent),
                center = orb1Center,
                radius = size.minDimension * 0.92f * breath
            ),
            radius = size.minDimension * 0.92f * breath,
            center = orb1Center
        )
        val orb2Center = Offset(w * 0.84f - tiltDx * 0.5f, h * 0.42f - tiltDy * 0.4f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(aurora2.copy(alpha = 0.18f * auroraScale), Color.Transparent),
                center = orb2Center,
                radius = size.minDimension * 0.78f
            ),
            radius = size.minDimension * 0.78f,
            center = orb2Center
        )

        // 2. Engraved Rotating Islamic Astrolabe & 12-Pointed Girih Rosette
        if (fx.astrolabeEnabled) {
            val astroCenter = Offset(
                x = w * 0.50f + tiltDx * 1.1f,
                y = h * 0.22f + tiltDy * 0.9f
            )
            val astroRadius = size.minDimension * 0.44f
            val alphaScale = if (isDark) 1f else 0.55f
            drawCelestialAstrolabe(
                center = astroCenter,
                radius = astroRadius,
                orbitDeg = orbitDeg,
                tint = ringCol.copy(alpha = 0.19f * alphaScale),
                accentTint = aurora1.copy(alpha = 0.24f * alphaScale)
            )
        }

        // 3. Drifting Golden Lantern Motes / Dust Fireflies
        if (fx.particlesEnabled) {
            val moteScale = if (isDark) 1f else 0.48f
            motes.forEach { m ->
                val progress = (m.yOffset + driftPhase * m.speed) % 1f
                val y = h * (1f - progress)
                val x = (w * m.xNorm) +
                    sin(progress * 2f * PI.toFloat() * m.swayFreq + m.phase) * m.swayAmp +
                    tiltDx * 0.4f * (m.radiusDp / 3f)
                val edgeFade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
                val r = m.radiusDp.dp.toPx()
                val a = m.alphaBase * edgeFade * moteScale
                // Soft outer halo
                drawCircle(
                    color = moteCol.copy(alpha = a * 0.28f),
                    radius = r * 3.8f,
                    center = Offset(x, y)
                )
                // Crisp luminous core
                drawCircle(
                    color = moteCol.copy(alpha = a),
                    radius = r,
                    center = Offset(x, y)
                )
            }
        }
    }
}

private fun DrawScope.drawCelestialAstrolabe(
    center: Offset,
    radius: Float,
    orbitDeg: Float,
    tint: Color,
    accentTint: Color
) {
    val fineStroke = Stroke(width = 0.9.dp.toPx())
    val hairStroke = Stroke(width = 0.6.dp.toPx())
    val boldStroke = Stroke(width = 1.4.dp.toPx())

    // Outer engraved meridian rings
    drawCircle(color = tint, radius = radius, center = center, style = fineStroke)
    drawCircle(color = tint.copy(alpha = tint.alpha * 0.7f), radius = radius * 0.89f, center = center, style = hairStroke)
    drawCircle(color = accentTint, radius = radius * 0.64f, center = center, style = boldStroke)
    drawCircle(color = tint.copy(alpha = tint.alpha * 0.55f), radius = radius * 0.36f, center = center, style = hairStroke)

    // 72 fine brass degree ticks slowly turning clockwise
    rotate(degrees = orbitDeg, pivot = center) {
        for (i in 0 until 72) {
            val angleRad = i * (2.0 * PI / 72.0)
            val isMajor = i % 6 == 0
            val innerR = if (isMajor) radius * 0.89f else radius * 0.945f
            val p1 = Offset(
                center.x + (cos(angleRad) * innerR).toFloat(),
                center.y + (sin(angleRad) * innerR).toFloat()
            )
            val p2 = Offset(
                center.x + (cos(angleRad) * radius).toFloat(),
                center.y + (sin(angleRad) * radius).toFloat()
            )
            drawLine(
                color = if (isMajor) tint.copy(alpha = tint.alpha * 1.45f) else tint.copy(alpha = tint.alpha * 0.6f),
                start = p1,
                end = p2,
                strokeWidth = if (isMajor) 1.3.dp.toPx() else 0.7.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Subtle 12-point outer sacred star (3 overlapping rotated squares)
        val starR = radius * 0.84f
        for (s in 0 until 3) {
            val path = Path()
            val rotOffset = s * 30.0
            for (v in 0 until 4) {
                val a = (rotOffset + v * 90.0) * PI / 180.0
                val x = center.x + (cos(a) * starR).toFloat()
                val y = center.y + (sin(a) * starR).toFloat()
                if (v == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = tint.copy(alpha = tint.alpha * 0.8f), style = hairStroke)
        }
    }

    // Counter-rotating inner ecliptic arc & crescent diamond nodes
    rotate(degrees = -orbitDeg * 1.6f, pivot = center) {
        drawArc(
            color = tint.copy(alpha = tint.alpha * 1.65f),
            startAngle = -50f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.50f, center.y - radius * 0.50f),
            size = Size(radius, radius),
            style = boldStroke
        )
        drawRubElHizb(
            cx = center.x,
            cy = center.y,
            radius = radius * 0.30f,
            color = tint.copy(alpha = tint.alpha * 1.25f),
            strokeWidthPx = 1.dp.toPx()
        )
        // Cardinal star jewels
        for (k in 0 until 4) {
            val a = (k * 90.0) * PI / 180.0
            val p = Offset(
                center.x + (cos(a) * radius * 0.64f).toFloat(),
                center.y + (sin(a) * radius * 0.64f).toFloat()
            )
            drawCircle(color = tint.copy(alpha = tint.alpha * 2.1f), radius = 2.6.dp.toPx(), center = p)
        }
    }
}

private class NoorTouchRipple(
    val origin: Offset,
    val startNanos: Long,
    val angleOffsetDeg: Float,
    val color: Color,
    val isDragSpark: Boolean = false
)

/**
 * Non-consuming global fingertip light-bloom overlay!
 * Uses [PointerEventPass.Initial] so zero clicks, scrolls, or gestures are ever blocked.
 * Frame loop automatically sleeps (0% CPU) whenever no ripples are active.
 */
@Composable
fun NoorTouchLightOverlay(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    NoorCelestialStore.ensureLoaded(context)
    val fx by NoorCelestialStore.state.collectAsState()
    val isActive = enabled && fx.touchLightEnabled && fx.preset != NoorCelestialPreset.PURE_SILENCE

    val ripples = remember { mutableStateListOf<NoorTouchRipple>() }
    var frameNanos by remember { mutableLongStateOf(0L) }
    val bloomColor = fx.preset.bloomColor

    LaunchedEffect(ripples.isNotEmpty(), isActive) {
        if (!isActive || ripples.isEmpty()) return@LaunchedEffect
        while (ripples.isNotEmpty()) {
            withFrameNanos { now ->
                frameNanos = now
                val maxDurNanos = 820_000_000L
                ripples.removeAll { now - it.startNanos > maxDurNanos }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isActive) {
                    Modifier.pointerInput(bloomColor) {
                        var lastDragNanos = 0L
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val now = System.nanoTime()
                                for (change in event.changes) {
                                    if (change.changedToDownIgnoreConsumed()) {
                                        if (ripples.size > 14) ripples.removeAt(0)
                                        ripples.add(
                                            NoorTouchRipple(
                                                origin = change.position,
                                                startNanos = now,
                                                angleOffsetDeg = (now % 90L).toFloat(),
                                                color = bloomColor,
                                                isDragSpark = false
                                            )
                                        )
                                        lastDragNanos = now
                                    } else if (change.pressed && now - lastDragNanos > 75_000_000L) {
                                        if (ripples.size > 14) ripples.removeAt(0)
                                        ripples.add(
                                            NoorTouchRipple(
                                                origin = change.position,
                                                startNanos = now,
                                                angleOffsetDeg = (now % 180L).toFloat(),
                                                color = bloomColor,
                                                isDragSpark = true
                                            )
                                        )
                                        lastDragNanos = now
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        content()

        if (isActive && ripples.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val now = if (frameNanos == 0L) System.nanoTime() else frameNanos
                for (r in ripples) {
                    val elapsed = (now - r.startNanos).coerceAtLeast(0L) / 1_000_000f
                    val duration = if (r.isDragSpark) 460f else 780f
                    val t = (elapsed / duration).coerceIn(0f, 1f)
                    if (t >= 1f) continue
                    val eased = 1f - (1f - t) * (1f - t) * (1f - t)
                    val fade = (1f - t) * (1f - t)

                    if (r.isDragSpark) {
                        val sparkR = (8.dp.toPx() + eased * 18.dp.toPx())
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(r.color.copy(alpha = 0.42f * fade), Color.Transparent),
                                center = r.origin,
                                radius = sparkR
                            ),
                            radius = sparkR,
                            center = r.origin
                        )
                    } else {
                        // Soft expanding halo
                        val haloR = 14.dp.toPx() + eased * 56.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(r.color.copy(alpha = 0.30f * fade), Color.Transparent),
                                center = r.origin,
                                radius = haloR
                            ),
                            radius = haloR,
                            center = r.origin
                        )
                        // Expanding crisp ring
                        drawCircle(
                            color = r.color.copy(alpha = 0.65f * fade),
                            radius = 10.dp.toPx() + eased * 44.dp.toPx(),
                            center = r.origin,
                            style = Stroke(width = (1.8f * (1f - t) + 0.5f).dp.toPx())
                        )
                        // Rotating delicate 8-point sacred star bloom
                        rotate(degrees = r.angleOffsetDeg + eased * 38f, pivot = r.origin) {
                            drawRubElHizb(
                                cx = r.origin.x,
                                cy = r.origin.y,
                                radius = 7.dp.toPx() + eased * 24.dp.toPx(),
                                color = r.color.copy(alpha = 0.72f * fade),
                                strokeWidthPx = 1.1.dp.toPx()
                            )
                        }
                        // 6 floating golden micro-sparks radiating outward
                        for (i in 0 until 6) {
                            val a = (r.angleOffsetDeg + i * 60f) * PI.toFloat() / 180f
                            val dist = 8.dp.toPx() + eased * 40.dp.toPx()
                            val p = Offset(r.origin.x + cos(a) * dist, r.origin.y + sin(a) * dist)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f * fade),
                                radius = (2.1f * (1f - t) + 0.6f).dp.toPx(),
                                center = p
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Celestial Atmosphere Studio with live rotating miniature Astrolabe preview.
 * Designed to live cleanly inside Home's Quick 3D Effects Studio dialog and Settings.
 */
@Composable
fun CelestialNoorStudioSection(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    LaunchedEffect(context) {
        NoorCelestialStore.ensureLoaded(context)
    }
    val fx by NoorCelestialStore.state.collectAsState()

    val inf = rememberInfiniteTransition(label = "celestial_preview_spin")
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "preview_spin"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("celestial_noor_studio_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Live Interactive Miniature Astrolabe Banner Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(listOf(fx.preset.previewTop, fx.preset.previewBottom))
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(GoldBright.copy(alpha = 0.72f), fx.preset.auroraPrimary.copy(alpha = 0.45f))
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
        ) {
            if (fx.preset != NoorCelestialPreset.PURE_SILENCE) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(fx.preset.auroraPrimary.copy(alpha = 0.38f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 1.15f
                        ),
                        radius = size.minDimension * 1.15f,
                        center = center
                    )
                    if (fx.astrolabeEnabled) {
                        drawCelestialAstrolabe(
                            center = center,
                            radius = size.minDimension * 0.44f,
                            orbitDeg = spinDeg,
                            tint = fx.preset.ringColor.copy(alpha = 0.65f),
                            accentTint = fx.preset.auroraSecondary.copy(alpha = 0.55f)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = L10n.pick(lang, "النور السماوي الحيّ ✨", "Living Celestial Noor ✨"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
                Text(
                    text = L10n.pick(lang, fx.preset.labelAr, fx.preset.labelEn),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Preset Worlds Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(NoorCelestialPreset.entries, key = { it.key }) { preset ->
                val selected = fx.preset == preset
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(78.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) noorColors.goldAccent.copy(alpha = 0.16f) else Color.Transparent)
                        .border(
                            width = if (selected) 1.4.dp else 0.9.dp,
                            color = if (selected) noorColors.goldAccent else noorColors.glassBorderBottom,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { NoorCelestialStore.setPreset(context, preset) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("celestial_preset_${preset.key}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(preset.previewTop, preset.auroraPrimary.takeIf { it != Color.Transparent } ?: preset.previewBottom)))
                            .border(1.dp, preset.ringColor.takeIf { it != Color.Transparent } ?: noorColors.glassBorderTop, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(14.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = L10n.pick(lang, preset.labelAr, preset.labelEn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Tactile Controls
        CelestialToggleLine(
            title = L10n.pick(lang, "إسطرلاب السماء الدوّار + الجيروسكوب", "Rotating Astrolabe + Gyro Parallax"),
            checked = fx.astrolabeEnabled,
            onCheckedChange = { NoorCelestialStore.setAstrolabeEnabled(context, it) }
        )
        CelestialToggleLine(
            title = L10n.pick(lang, "تفتّح النور عند اللمس (النجوم) ✨", "Fingertip Sacred-Light Blooms ✨"),
            checked = fx.touchLightEnabled,
            onCheckedChange = { NoorCelestialStore.setTouchLightEnabled(context, it) }
        )
        CelestialToggleLine(
            title = L10n.pick(lang, "غبار الذهب وفوانيس النور العائمة", "Floating Gold-Leaf Motes"),
            checked = fx.particlesEnabled,
            onCheckedChange = { NoorCelestialStore.setParticlesEnabled(context, it) }
        )
        CelestialToggleLine(
            title = L10n.pick(lang, "لمعان الذهب التفاعلي حسب إمالة الهاتف", "Tilt-Reactive Gold Foil Rim"),
            checked = fx.gyroFoilEnabled,
            onCheckedChange = { NoorCelestialStore.setGyroFoilEnabled(context, it) }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(noorColors.emeraldAccent.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.TouchApp, null, tint = noorColors.emeraldAccent, modifier = Modifier.size(16.dp))
            Text(
                text = L10n.pick(
                    lang,
                    "المس أو اسحب في أي مكان في التطبيق لتشاهد تفتّح النور الهندسي الحيّ!",
                    "Tap or glide anywhere in the app to bloom live sacred geometry light!"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CelestialToggleLine(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
