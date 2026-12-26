package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.components.rememberGyroParallaxState
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Isolated museum-grade physical realism layer for the Madinah Mushaf reader.
 * Zero cheesy flashes, zero clutter — designed strictly to evoke holding a real
 * bound King Fahd Complex printed Mushaf near a quiet natural window.
 *
 * Kept modular in this single file so the entire layer can be toggled or reverted cleanly.
 */

private data class AmbientDaylightSample(
    val keyTint: Color,
    val shadowTint: Color,
    val keyAlpha: Float,
    val shadowAlpha: Float,
    val windowFromRight: Float
)

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

private fun computeAmbientDaylight(hourFloat: Float): AmbientDaylightSample {
    val h = ((hourFloat % 24f) + 24f) % 24f
    return when {
        // Pre-dawn / Fajr: cool blue-silver window light
        h in 4.5f..6.5f -> {
            val t = (h - 4.5f) / 2.0f
            AmbientDaylightSample(
                keyTint = lerp(Color(0xFFCDE0F8), Color(0xFFFFF4DC), t),
                shadowTint = lerp(Color(0xFF1A2538), Color(0xFF3E3124), t),
                keyAlpha = 0.055f,
                shadowAlpha = 0.05f,
                windowFromRight = 0.85f
            )
        }
        // Crisp morning ivory daylight
        h in 6.5f..10.5f -> {
            val t = (h - 6.5f) / 4.0f
            AmbientDaylightSample(
                keyTint = lerp(Color(0xFFFFF8E8), Color(0xFFFFFFFC), t),
                shadowTint = Color(0xFF4A3D2F),
                keyAlpha = lerpFloat(0.050f, 0.025f, t),
                shadowAlpha = lerpFloat(0.038f, 0.018f, t),
                windowFromRight = lerpFloat(0.85f, 0.62f, t)
            )
        }
        // Pure midday clarity
        h in 10.5f..14.5f -> AmbientDaylightSample(
            keyTint = Color(0xFFFFFFFF),
            shadowTint = Color(0xFF3D342B),
            keyAlpha = 0.018f,
            shadowAlpha = 0.016f,
            windowFromRight = 0.50f
        )
        // Golden afternoon / Asr sunlight
        h in 14.5f..17.25f -> {
            val t = (h - 14.5f) / 2.75f
            AmbientDaylightSample(
                keyTint = lerp(Color(0xFFFFF3D4), Color(0xFFF6C67E), t),
                shadowTint = lerp(Color(0xFF443524), Color(0xFF3E2616), t),
                keyAlpha = lerpFloat(0.028f, 0.068f, t),
                shadowAlpha = lerpFloat(0.024f, 0.052f, t),
                windowFromRight = lerpFloat(0.42f, 0.18f, t)
            )
        }
        // Sunset / Maghrib soft amber-rose rim
        h in 17.25f..19.0f -> {
            val t = (h - 17.25f) / 1.75f
            AmbientDaylightSample(
                keyTint = lerp(Color(0xFFF4BC7A), Color(0xFFE6A56B), t),
                shadowTint = lerp(Color(0xFF3B2418), Color(0xFF231810), t),
                keyAlpha = lerpFloat(0.072f, 0.088f, t),
                shadowAlpha = lerpFloat(0.052f, 0.072f, t),
                windowFromRight = 0.16f
            )
        }
        // Night: serene warm reading-lamp amber comfort over the paper
        else -> AmbientDaylightSample(
            keyTint = Color(0xFFE6B676),
            shadowTint = Color(0xFF1F160E),
            keyAlpha = 0.085f,
            shadowAlpha = 0.065f,
            windowFromRight = 0.72f
        )
    }
}

/**
 * 1) Real-time natural ambient daylight washing softly across the printed Mushaf page.
 * Updates silently once per minute and stays ultra-subtle so Quranic ink remains razor-sharp.
 */
@Composable
internal fun MushafAmbientDaylightOverlay(
    isDarkPaper: Boolean,
    modifier: Modifier = Modifier
) {
    var minuteTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            minuteTick++
        }
    }
    val sample = remember(minuteTick) {
        val cal = Calendar.getInstance()
        val hourFloat = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
        computeAmbientDaylight(hourFloat)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("mushaf_ambient_daylight_overlay")
    ) {
        val w = size.width
        val h = size.height
        val lightOrigin = Offset(w * sample.windowFromRight, -h * 0.06f)
        val effectiveKeyAlpha = if (isDarkPaper) sample.keyAlpha * 0.36f else sample.keyAlpha
        val effectiveShadowAlpha = if (isDarkPaper) sample.shadowAlpha * 0.50f else sample.shadowAlpha

        // Soft directional sunlight gradient falling gently from the upper side window
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    sample.keyTint.copy(alpha = effectiveKeyAlpha),
                    sample.keyTint.copy(alpha = effectiveKeyAlpha * 0.42f),
                    Color.Transparent
                ),
                center = lightOrigin,
                radius = maxOf(w, h) * 1.15f
            )
        )

        // Feather-soft reading margin depth falloff toward the lower opposite corner
        val shadowOrigin = Offset(w * (1f - sample.windowFromRight), h * 1.04f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    sample.shadowTint.copy(alpha = effectiveShadowAlpha),
                    Color.Transparent
                ),
                center = shadowOrigin,
                radius = maxOf(w, h) * 0.88f
            )
        )
    }
}

/**
 * 2) Authentic physical bound-book spine gutter shadow, dynamic 604-page stacked fore-edges,
 * subtle corner curl hint, and whisper-refined leaf orientation mark (يمين · وجه vs يسار · ظهر).
 * Always uses physical screen coordinates (x = 0 LEFT, x = width RIGHT) so odd/even sides are exact.
 */
@Composable
internal fun MushafPhysicalSpineGutterOverlay(
    isRightPage: Boolean,
    isDarkPaper: Boolean,
    pageNumber: Int = 1,
    patinaWarmth: Float = 0f,
    showLeafEdgeLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safePage = pageNumber.coerceIn(1, 604)
    val safePatina = patinaWarmth.coerceIn(0f, 1f)
    val remainingFrac = ((604 - safePage) / 603f).coerceIn(0f, 1f)
    val readFrac = 1f - remainingFrac

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("mushaf_spine_gutter_overlay")
        ) {
            val w = size.width
            val h = size.height
            val gutterWidth = (w * 0.095f).coerceIn(22.dp.toPx(), 48.dp.toPx())
            val spineDark = if (isDarkPaper) Color(0xFF000403) else Color(0xFF241A10)
            val spineCrest = if (isDarkPaper) Color(0xFFFFFFFF) else Color(0xFFFFFCF3)
            val darkPeak = if (isDarkPaper) 0.48f else 0.21f
            val crestPeak = if (isDarkPaper) 0.035f else 0.068f
            val deckleCream = if (isDarkPaper) Color(0xFF1A2822) else Color(0xFFF3EBDC)
            val deckleLine = if (isDarkPaper) Color(0xFF040B08) else Color(0xFF7B6952)

            // Dynamic stacked-page edge width reflecting real thickness left on that side of the 604-page Mushaf
            val outerFrac = if (isRightPage) readFrac else remainingFrac
            val stackCount = (3 + (outerFrac * 6f).roundToInt()).coerceIn(3, 9)
            val stackTotalW = (stackCount * 1.45f + 2f).dp.toPx()

            if (isRightPage) {
                // RTL right-hand (odd / front leaf / وجه):
                // Physical LEFT (x = 0) = stitched bound spine crease
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to spineDark.copy(alpha = darkPeak),
                            0.18f to spineDark.copy(alpha = darkPeak * 0.62f),
                            0.46f to spineDark.copy(alpha = darkPeak * 0.18f),
                            0.74f to spineCrest.copy(alpha = crestPeak),
                            1.0f to Color.Transparent
                        ),
                        startX = 0f,
                        endX = gutterWidth
                    ),
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(gutterWidth, h)
                )
                // Thin stitched inner binding seam along spine x = 0
                drawLine(
                    color = (if (isDarkPaper) Color(0xFF0B1F18) else Color(0xFF3E2D1D)).copy(alpha = 0.55f),
                    start = Offset(0.75.dp.toPx(), 0f),
                    end = Offset(0.75.dp.toPx(), h),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Physical RIGHT (x = w) = layered stacked uncut cream pages (fore-edge deckle)
                drawRect(
                    color = deckleCream.copy(alpha = if (isDarkPaper) 0.55f else 0.72f),
                    topLeft = Offset(w - stackTotalW, 0f),
                    size = androidx.compose.ui.geometry.Size(stackTotalW, h)
                )
                for (i in 0 until stackCount) {
                    val lx = w - (i + 1) * 1.45.dp.toPx()
                    val alpha = (0.28f - i * 0.022f).coerceAtLeast(0.08f)
                    drawLine(
                        color = deckleLine.copy(alpha = if (isDarkPaper) alpha * 1.3f else alpha),
                        start = Offset(lx, 0f),
                        end = Offset(lx, h),
                        strokeWidth = 0.6.dp.toPx()
                    )
                }
                // Soft shadow dropping left from the outer page lip
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, spineDark.copy(alpha = darkPeak * 0.28f)),
                        startX = w - stackTotalW - 10.dp.toPx(),
                        endX = w - stackTotalW
                    ),
                    topLeft = Offset(w - stackTotalW - 10.dp.toPx(), 0f),
                    size = androidx.compose.ui.geometry.Size(10.dp.toPx(), h)
                )
                // Subtle delicate outer bottom-RIGHT corner curl hint indicating free flip corner
                val curlR = 16.dp.toPx()
                val curlPath = Path().apply {
                    moveTo(w - stackTotalW, h)
                    lineTo(w - stackTotalW - curlR, h)
                    quadraticTo(w - stackTotalW - curlR * 0.28f, h - curlR * 0.28f, w - stackTotalW, h - curlR)
                    close()
                }
                drawPath(curlPath, color = spineDark.copy(alpha = if (isDarkPaper) 0.25f else 0.10f))
                // Real golden reading patina glow warming the outer thumb corner of cherished pages
                if (safePatina > 0.02f) {
                    val patinaCenter = Offset(w - stackTotalW, h * 0.68f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFD69A3F).copy(alpha = (if (isDarkPaper) 0.09f else 0.14f) * safePatina),
                                Color(0xFFC48832).copy(alpha = (if (isDarkPaper) 0.03f else 0.055f) * safePatina),
                                Color.Transparent
                            ),
                            center = patinaCenter,
                            radius = w * 0.28f
                        ),
                        radius = w * 0.28f,
                        center = patinaCenter
                    )
                }
            } else {
                // RTL left-hand (even / back leaf / ظهر):
                // Physical RIGHT (x = w) = stitched bound spine crease
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.26f to spineCrest.copy(alpha = crestPeak),
                            0.54f to spineDark.copy(alpha = darkPeak * 0.18f),
                            0.82f to spineDark.copy(alpha = darkPeak * 0.62f),
                            1.0f to spineDark.copy(alpha = darkPeak)
                        ),
                        startX = w - gutterWidth,
                        endX = w
                    ),
                    topLeft = Offset(w - gutterWidth, 0f),
                    size = androidx.compose.ui.geometry.Size(gutterWidth, h)
                )
                // Thin stitched inner binding seam along spine x = w
                drawLine(
                    color = (if (isDarkPaper) Color(0xFF0B1F18) else Color(0xFF3E2D1D)).copy(alpha = 0.55f),
                    start = Offset(w - 0.75.dp.toPx(), 0f),
                    end = Offset(w - 0.75.dp.toPx(), h),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Physical LEFT (x = 0) = layered stacked uncut cream pages (fore-edge deckle)
                drawRect(
                    color = deckleCream.copy(alpha = if (isDarkPaper) 0.55f else 0.72f),
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(stackTotalW, h)
                )
                for (i in 0 until stackCount) {
                    val lx = (i + 1) * 1.45.dp.toPx()
                    val alpha = (0.28f - i * 0.022f).coerceAtLeast(0.08f)
                    drawLine(
                        color = deckleLine.copy(alpha = if (isDarkPaper) alpha * 1.3f else alpha),
                        start = Offset(lx, 0f),
                        end = Offset(lx, h),
                        strokeWidth = 0.6.dp.toPx()
                    )
                }
                // Soft shadow dropping right from the outer page lip
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(spineDark.copy(alpha = darkPeak * 0.28f), Color.Transparent),
                        startX = stackTotalW,
                        endX = stackTotalW + 10.dp.toPx()
                    ),
                    topLeft = Offset(stackTotalW, 0f),
                    size = androidx.compose.ui.geometry.Size(10.dp.toPx(), h)
                )
                // Subtle delicate outer bottom-LEFT corner curl hint indicating free flip corner
                val curlR = 16.dp.toPx()
                val curlPath = Path().apply {
                    moveTo(stackTotalW, h)
                    lineTo(stackTotalW + curlR, h)
                    quadraticTo(stackTotalW + curlR * 0.28f, h - curlR * 0.28f, stackTotalW, h - curlR)
                    close()
                }
                drawPath(curlPath, color = spineDark.copy(alpha = if (isDarkPaper) 0.25f else 0.10f))
                // Real golden reading patina glow warming the outer thumb corner of cherished pages
                if (safePatina > 0.02f) {
                    val patinaCenter = Offset(stackTotalW, h * 0.68f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFD69A3F).copy(alpha = (if (isDarkPaper) 0.09f else 0.14f) * safePatina),
                                Color(0xFFC48832).copy(alpha = (if (isDarkPaper) 0.03f else 0.055f) * safePatina),
                                Color.Transparent
                            ),
                            center = patinaCenter,
                            radius = w * 0.28f
                        ),
                        radius = w * 0.28f,
                        center = patinaCenter
                    )
                }
            }
        }

        // Whisper-quiet classical ink margin mark tucked strictly in the outer bottom margin
        // so the reader knows instantly whether they hold the right/front leaf or left/back leaf.
        if (showLeafEdgeLabel) {
            val inkColor = if (isDarkPaper) Color(0xFFD9C9A3).copy(alpha = 0.62f) else Color(0xFF4F3E2A).copy(alpha = 0.60f)
            val sheetNumber = (safePage + 1) / 2
            val labelText = if (isRightPage) {
                "ورقة $sheetNumber · وجه (يمين)"
            } else {
                "ورقة $sheetNumber · ظهر (يسار)"
            }
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = if (!isRightPage) 14.dp else 0.dp,
                            end = if (isRightPage) 14.dp else 0.dp,
                            bottom = 14.dp
                        )
                ) {
                    androidx.compose.material3.Text(
                        text = labelText,
                        color = inkColor,
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        fontSize = androidx.compose.ui.unit.TextUnit(10.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                        modifier = Modifier
                            .align(if (isRightPage) Alignment.BottomEnd else Alignment.BottomStart)
                            .testTag(if (isRightPage) "mushaf_leaf_badge_right" else "mushaf_leaf_badge_left")
                    )
                }
            }
        }
    }
}

/**
 * 3) True physical bound-book 3D page-turn transform modifier:
 * - Pins BOTH sheets at x = 0 (canceling flat carousel sliding!) so the lower page lies flat underneath.
 * - Hinges the upper lifting sheet (pageOffset >= 0) right at the physical spine edge, swinging open
 *   cleanly in 3D without card-shrinking gaps.
 * - Keeps the incoming/lower sheet (pageOffset < 0) completely flat and stationary beneath the cast shadow.
 */
internal fun androidx.compose.ui.graphics.GraphicsLayerScope.applyRealMushafPageTurn(
    pageOffset: Float,
    isRtl: Boolean
) {
    val absOffset = abs(pageOffset).coerceIn(0f, 1f)
    // Cancel HorizontalPager's default horizontal carousel shift in physical screen pixels
    translationX = if (isRtl) -pageOffset * size.width else pageOffset * size.width
    cameraDistance = 22f * density

    if (pageOffset >= 0f) {
        // Upper lifting sheet hinged along the physical spine edge (LEFT in RTL, RIGHT in LTR)
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(
            pivotFractionX = if (isRtl) 0.0f else 1.0f,
            pivotFractionY = 0.5f
        )
        // Smooth physical lift curving gracefully up and over the spine
        rotationY = if (isRtl) absOffset * 94f else -absOffset * 94f
        scaleY = 1f
        scaleX = 1f
        translationY = 0f
        // Fade smoothly right as the paper turns edge-on (~82°..94°) so zero popping occurs
        alpha = when {
            absOffset < 0.72f -> 1f
            absOffset < 0.96f -> (1f - (absOffset - 0.72f) / 0.24f).coerceIn(0f, 1f)
            else -> 0f
        }
    } else {
        // Lower stationary sheet lying completely flat underneath, waiting to be uncovered
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f)
        rotationY = 0f
        scaleX = 1f
        scaleY = 1f
        translationY = 0f
        alpha = 1f
    }
}

/**
 * 3B) Photorealistic lighting & cast shadows matching true physical book turning:
 * - On the UPPER lifting sheet (pageOffset > 0): soft paper curvature shading + visible cream paper-edge lip.
 * - On the LOWER flat sheet (pageOffset < 0): dynamic moving cast shadow thrown across the page underneath,
 *   sweeping smoothly away toward the spine as the upper leaf opens.
 */
@Composable
internal fun MushafPageTurnDepthShadow(
    pageOffset: Float,
    isRtl: Boolean,
    isDarkPaper: Boolean,
    modifier: Modifier = Modifier
) {
    val absOffset = abs(pageOffset).coerceIn(0f, 1f)
    if (absOffset <= 0.01f) return
    val umberShadow = if (isDarkPaper) Color(0xFF000000) else Color(0xFF1A120A)

    if (pageOffset > 0f) {
        // Upper lifting sheet: subtle curved matte paper shading + crisp cream paper edge thickness
        val curlLight = sin(absOffset * PI.toDouble()).toFloat().coerceIn(0f, 1f)
        val edgeLipColor = if (isDarkPaper) Color(0xFF2B3A33) else Color(0xFFFFF8EA)
        val baseDarkAlpha = (if (isDarkPaper) 0.45f else 0.28f) * curlLight
        val spineDark = umberShadow.copy(alpha = baseDarkAlpha)
        val outerShade = umberShadow.copy(alpha = baseDarkAlpha * 0.4f)
        val midCrest = Color(0xFFFFFCF5).copy(alpha = (if (isDarkPaper) 0.04f else 0.11f) * curlLight)
        Canvas(modifier = modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = if (isRtl) {
                        listOf(spineDark, Color.Transparent, midCrest, outerShade)
                    } else {
                        listOf(outerShade, midCrest, Color.Transparent, spineDark)
                    }
                )
            )
            // Physical cream paper edge lip along the lifted outer free border
            val lipW = (2.5.dp.toPx() + curlLight * 3.dp.toPx())
            val lipX = if (isRtl) w - lipW else 0f
            drawRect(
                color = edgeLipColor.copy(alpha = 0.88f),
                topLeft = Offset(lipX, 0f),
                size = androidx.compose.ui.geometry.Size(lipW, h)
            )
            // Subtle shadow hairline next to the lifted lip
            drawLine(
                color = umberShadow.copy(alpha = 0.35f),
                start = Offset(if (isRtl) w - lipW else lipW, 0f),
                end = Offset(if (isRtl) w - lipW else lipW, h),
                strokeWidth = 0.8.dp.toPx()
            )
        }
    } else {
        // Lower stationary sheet: realistic dark shadow sweeping smoothly off the flat page as the upper sheet turns
        val revealFrac = (1f - absOffset).coerceIn(0f, 1f) // 0 = covered, 1 = fully uncovered
        val shadowAlpha = (if (isDarkPaper) 0.62f else 0.42f) * (1f - revealFrac * 0.88f)
        val shadowEdgeX = (1f - revealFrac * 0.92f).coerceIn(0.08f, 1f)
        Canvas(modifier = modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val edgePx = w * shadowEdgeX
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = if (isRtl) {
                        listOf(
                            umberShadow.copy(alpha = shadowAlpha),
                            umberShadow.copy(alpha = shadowAlpha * 0.55f),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            Color.Transparent,
                            umberShadow.copy(alpha = shadowAlpha * 0.55f),
                            umberShadow.copy(alpha = shadowAlpha)
                        )
                    },
                    startX = if (isRtl) 0f else w - edgePx,
                    endX = if (isRtl) edgePx else w
                ),
                topLeft = Offset.Zero,
                size = androidx.compose.ui.geometry.Size(w, h)
            )
        }
    }
}

/**
 * 4) Real hanging woven Ottoman-burgundy silk bookmark ribbon inside the Mushaf.
 * - Sways smoothly like weighted fabric using live device tilt (gyroscope).
 * - Pull gently downward OR tap to save/remove the bookmark with soft haptic confirmation.
 * - Features fine gold selvedge stitches, notched fishtail bottom, and soft cast paper shadow.
 */
@Composable
internal fun MushafSilkBookmarkRibbon(
    isBookmarked: Boolean,
    isDarkPaper: Boolean,
    contentDesc: String,
    onToggleBookmark: () -> Unit,
    isLandscapeCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val gyro = rememberGyroParallaxState(enabled = true)
    var dragPullPx by remember { mutableFloatStateOf(0f) }
    var triggeredDuringDrag by remember { mutableIntStateOf(0) }

    val targetLengthDp = when {
        isLandscapeCompact && isBookmarked -> 40.dp
        isLandscapeCompact -> 18.dp
        isBookmarked -> 62.dp
        else -> 26.dp
    }
    val baseLengthDp by animateDpAsState(
        targetValue = targetLengthDp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "silk_ribbon_length"
    )
    val pullOffsetPx by animateFloatAsState(
        targetValue = dragPullPx.coerceIn(0f, 56f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "silk_ribbon_pull"
    )
    val swayFactor by animateFloatAsState(
        targetValue = (gyro.x * 11f).coerceIn(-12f, 12f),
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "silk_ribbon_sway"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(if (isLandscapeCompact) 76.dp else 112.dp)
            .semantics {
                role = Role.Button
                contentDescription = contentDesc
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleBookmark()
                    }
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {
                        dragPullPx = 0f
                        triggeredDuringDrag = 0
                    },
                    onVerticalDrag = { _, dragAmount ->
                        dragPullPx = (dragPullPx + dragAmount).coerceIn(0f, 64f)
                        if (dragPullPx >= 36f && triggeredDuringDrag == 0) {
                            triggeredDuringDrag = 1
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleBookmark()
                        }
                    },
                    onDragEnd = {
                        dragPullPx = 0f
                        triggeredDuringDrag = 0
                    },
                    onDragCancel = {
                        dragPullPx = 0f
                        triggeredDuringDrag = 0
                    }
                )
            }
            .testTag("mushaf_silk_bookmark_ribbon"),
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(
            modifier = Modifier
                .width(40.dp)
                .height(baseLengthDp + 24.dp)
                .offset { IntOffset(0, (pullOffsetPx * 0.45f).roundToInt()) }
        ) {
            val ribbonW = 16.dp.toPx()
            val ribbonH = baseLengthDp.toPx() + pullOffsetPx * 0.52f
            val centerX = size.width * 0.5f
            val halfW = ribbonW * 0.5f
            val swayTip = swayFactor.dp.toPx() * (if (isBookmarked) 1f else 0.45f)
            val notchDepth = 7.5.dp.toPx()

            drawSilkRibbonBody(
                centerX = centerX,
                halfW = halfW,
                ribbonH = ribbonH,
                swayTip = swayTip,
                notchDepth = notchDepth,
                isBookmarked = isBookmarked,
                isDarkPaper = isDarkPaper
            )
        }
    }
}

private fun DrawScope.drawSilkRibbonBody(
    centerX: Float,
    halfW: Float,
    ribbonH: Float,
    swayTip: Float,
    notchDepth: Float,
    isBookmarked: Boolean,
    isDarkPaper: Boolean
) {
    // 1. Soft cast shadow falling onto the Mushaf paper beneath the hanging silk
    val shadowShiftX = 2.6.dp.toPx() + swayTip * 0.25f
    val shadowShiftY = 3.dp.toPx()
    val shadowPath = buildRibbonPath(
        centerX = centerX + shadowShiftX,
        halfW = halfW * 1.02f,
        topY = 0f,
        ribbonH = ribbonH + shadowShiftY,
        swayTip = swayTip * 1.05f,
        notchDepth = notchDepth
    )
    drawPath(
        path = shadowPath,
        color = Color(0xFF140D08).copy(alpha = if (isDarkPaper) 0.45f else 0.20f)
    )

    // 2. Woven Ottoman burgundy-crimson silk ribbon body (harmonizes natively with ivory Mushaf paper)
    val ribbonPath = buildRibbonPath(
        centerX = centerX,
        halfW = halfW,
        topY = 0f,
        ribbonH = ribbonH,
        swayTip = swayTip,
        notchDepth = notchDepth
    )
    val silkColors = if (isBookmarked) {
        listOf(Color(0xFF53141E), Color(0xFF882635), Color(0xFF6B1B28), Color(0xFF471019))
    } else {
        listOf(Color(0xFF4A2027), Color(0xFF6C3039), Color(0xFF58262E), Color(0xFF3E181E))
    }
    drawPath(
        path = ribbonPath,
        brush = Brush.horizontalGradient(
            colors = silkColors,
            startX = centerX - halfW,
            endX = centerX + halfW + swayTip * 0.5f
        )
    )

    // 3. Subtle silk luster highlight running along the fold ridge
    val sheenPath = buildRibbonPath(
        centerX = centerX - halfW * 0.16f,
        halfW = halfW * 0.26f,
        topY = 0f,
        ribbonH = ribbonH - notchDepth * 0.5f,
        swayTip = swayTip * 0.96f,
        notchDepth = notchDepth * 0.4f
    )
    drawPath(
        path = sheenPath,
        color = Color(0xFFFFE5D0).copy(alpha = if (isBookmarked) 0.14f else 0.08f)
    )

    // 4. Fine twin gold selvedge stitched borders (authentic King Fahd Complex bookmark detail)
    val stitchAlpha = if (isBookmarked) 0.72f else 0.42f
    val stitchColor = Color(0xFFDAB974).copy(alpha = stitchAlpha)
    val inset = 2.0.dp.toPx()
    val leftStitch = Path().apply {
        moveTo(centerX - halfW + inset, 0f)
        quadraticTo(
            centerX - halfW + inset + swayTip * 0.22f,
            ribbonH * 0.5f,
            centerX - halfW + inset + swayTip,
            ribbonH - notchDepth * 0.25f
        )
    }
    val rightStitch = Path().apply {
        moveTo(centerX + halfW - inset, 0f)
        quadraticTo(
            centerX + halfW - inset + swayTip * 0.22f,
            ribbonH * 0.5f,
            centerX + halfW - inset + swayTip,
            ribbonH - notchDepth * 0.25f
        )
    }
    drawPath(leftStitch, color = stitchColor, style = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round))
    drawPath(rightStitch, color = stitchColor, style = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round))

    // 5. Delicate top crease shadow where the ribbon emerges from beneath the upper binding edge
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1B070A).copy(alpha = 0.45f), Color.Transparent),
            startY = 0f,
            endY = 9.dp.toPx()
        ),
        topLeft = Offset(centerX - halfW, 0f),
        size = androidx.compose.ui.geometry.Size(halfW * 2f, 9.dp.toPx())
    )
}

private fun buildRibbonPath(
    centerX: Float,
    halfW: Float,
    topY: Float,
    ribbonH: Float,
    swayTip: Float,
    notchDepth: Float
): Path = Path().apply {
    moveTo(centerX - halfW, topY)
    lineTo(centerX + halfW, topY)
    quadraticTo(
        centerX + halfW + swayTip * 0.22f,
        topY + ribbonH * 0.5f,
        centerX + halfW + swayTip,
        topY + ribbonH
    )
    // Classic tailored V-notch fishtail bottom
    lineTo(centerX + swayTip * 0.96f, topY + ribbonH - notchDepth)
    lineTo(centerX - halfW + swayTip, topY + ribbonH)
    quadraticTo(
        centerX - halfW + swayTip * 0.22f,
        topY + ribbonH * 0.5f,
        centerX - halfW,
        topY
    )
    close()
}
