package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.catalog.SurahCatalog
import com.example.data.quran.AyahLineRegion
import com.example.data.quran.AyahLinguisticAnalysis
import com.example.data.quran.AyahPageRegion
import com.example.data.quran.FittedImageRect
import com.example.data.quran.LinguisticVerificationStatus
import com.example.data.quran.MushafCoordinatePackStatus
import com.example.data.quran.MushafCoordinateTransform
import com.example.data.quran.MushafHighlightColor
import com.example.data.quran.MushafHighlightStyle
import com.example.data.quran.MushafPageLayout
import com.example.data.quran.NormalizedRect
import com.example.data.quran.WordLinguisticAnalysis
import com.example.data.remote.AyahMultiTafsirBundle
import com.example.data.remote.NoorLiveOnlineService
import com.example.domain.model.AppLanguage
import com.example.ui.components.IslamicRosetteOrnament
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldForest
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess

enum class LinguisticSheetTab(val index: Int) {
    IRAB(0),
    SARF(1),
    TAFSIR(2)
}

/**
 * Computes seamless, vertically-connected pixel rectangles for a single- or multi-line Ayah
 * so consecutive lines touch cleanly at their exact midpoint with ZERO white gap between lines
 * (matching the clean unified connected-block highlight style of King Fahd / Quran for Android).
 */
internal fun buildSeamlessConnectedHighlightRects(
    lineRegions: List<AyahLineRegion>,
    endMarkerBounds: NormalizedRect?,
    fitted: FittedImageRect
): List<FittedImageRect> {
    if (lineRegions.isEmpty() || fitted.width <= 0f || fitted.height <= 0f) return emptyList()
    val sorted = lineRegions.sortedBy { it.lineNumber }
    val lineNumbers = mutableListOf<Int>()
    val rawRects = mutableListOf<FittedImageRect>()

    for ((idx, seg) in sorted.withIndex()) {
        // Encompass the Ayah's ornamental end-rosette circle (﴿١﴾) cleanly when it sits on the
        // Ayah's final line, matching Quran-for-Android's even end-to-end highlight block while
        // keeping vertical top/bottom uniform with the line's text bounds (no jagged steps).
        var effectiveBounds = seg.bounds
        if (idx == sorted.lastIndex && endMarkerBounds != null && endMarkerBounds.width > 0f && endMarkerBounds.height > 0f) {
            val sameLineBand = endMarkerBounds.bottom >= seg.bounds.top - 0.025f &&
                endMarkerBounds.top <= seg.bounds.bottom + 0.025f
            val adjacentOnLeft = endMarkerBounds.left >= seg.bounds.left - 0.18f &&
                endMarkerBounds.right <= seg.bounds.right + 0.06f
            if (sameLineBand && adjacentOnLeft) {
                effectiveBounds = NormalizedRect(
                    left = minOf(seg.bounds.left, endMarkerBounds.left),
                    top = minOf(seg.bounds.top, endMarkerBounds.top),
                    right = maxOf(seg.bounds.right, endMarkerBounds.right),
                    bottom = maxOf(seg.bounds.bottom, endMarkerBounds.bottom)
                )
            }
        }
        val pxRect = MushafCoordinateTransform.normalizedRectToFittedRect(effectiveBounds, fitted)
        if (pxRect.width <= 1f || pxRect.height <= 1f) continue
        lineNumbers += seg.lineNumber
        rawRects += pxRect
    }
    if (rawRects.isEmpty()) return emptyList()

    val avgLineH = rawRects.map { it.height }.average().toFloat().coerceAtLeast(8f)
    val outerPadY = (avgLineH * 0.015f).coerceIn(0.5f, 1.5f)

    // Keep horizontal bounds strictly flush with first letter & Ayah circle (zero horizontal spillover onto neighbors)
    val tops = FloatArray(rawRects.size) { i -> (rawRects[i].top - outerPadY).coerceAtLeast(fitted.top) }
    val bottoms = FloatArray(rawRects.size) { i -> (rawRects[i].bottom + outerPadY).coerceAtMost(fitted.bottom) }
    val lefts = FloatArray(rawRects.size) { i -> rawRects[i].left.coerceAtLeast(fitted.left) }
    val rights = FloatArray(rawRects.size) { i -> rawRects[i].right.coerceAtMost(fitted.right) }

    // Bridge EVERY consecutive pair of lines in the same Ayah seamlessly at their exact vertical midpoint
    // so multi-line Ayahs form one clean solid block with ZERO white slit between lines.
    for (i in 0 until rawRects.lastIndex) {
        val consecutiveLine = (lineNumbers[i + 1] - lineNumbers[i]) <= 1
        if (consecutiveLine) {
            val midY = (rawRects[i].bottom + rawRects[i + 1].top) * 0.5f
            bottoms[i] = maxOf(bottoms[i], midY + 0.8f)
            tops[i + 1] = minOf(tops[i + 1], midY - 0.8f)
        }
    }

    return List(rawRects.size) { i ->
        FittedImageRect(
            left = lefts[i],
            top = tops[i],
            width = (rights[i] - lefts[i]).coerceAtLeast(1f),
            height = (bottoms[i] - tops[i]).coerceAtLeast(1f)
        )
    }
}

private fun buildUnifiedHighlightPath(rects: List<FittedImageRect>): Path {
    val combined = Path()
    for (r in rects) {
        val segPath = Path().apply {
            addRect(Rect(r.left, r.top, r.right, r.bottom))
        }
        if (combined.isEmpty) {
            combined.addPath(segPath)
        } else {
            combined.op(combined, segPath, PathOperation.Union)
        }
    }
    return combined
}

/**
 * Builds a single unified RTL sweep [Path] across all connected line rects of an Ayah.
 * Using a single unioned path ensures translucent fills render with uniform alpha and
 * zero dark horizontal overlap stripes between adjacent lines while animating.
 */
internal fun buildAnimatedSweepPath(
    rects: List<FittedImageRect>,
    progress: Float
): Path {
    if (rects.isEmpty()) return Path()
    val p = progress.coerceIn(0f, 1f)
    if (p >= 0.995f) return buildUnifiedHighlightPath(rects)

    val lineCount = rects.size
    val overlap = if (lineCount > 1) 0.30f else 0f
    val segDur = (1f + overlap * (lineCount - 1)) / lineCount.toFloat()
    val stepStart = (segDur - overlap).coerceAtLeast(0.05f)
    val sweptPath = Path()

    for (i in rects.indices) {
        val r = rects[i]
        val sStart = (i * stepStart).coerceIn(0f, 0.95f)
        val localP = ((p - sStart) / segDur).coerceIn(0f, 1f)
        if (localP <= 0.005f) continue
        val easedLocal = localP * localP * (3f - 2f * localP)
        val sweepLeft = r.right - (r.right - r.left) * easedLocal
        val segPath = Path().apply {
            addRect(Rect(sweepLeft, r.top, r.right, r.bottom))
        }
        if (sweptPath.isEmpty) {
            sweptPath.addPath(segPath)
        } else {
            sweptPath.op(sweptPath, segPath, PathOperation.Union)
        }
    }
    return sweptPath
}

internal data class SweepFrontier(
    val rect: FittedImageRect,
    val x: Float,
    val edgeStrength: Float
)

/**
 * Computes the soft luminous leading ink-edge position(s) while [buildAnimatedSweepPath]
 * is actively sweeping RTL across each line of an Ayah.
 */
internal fun computeSweepFrontiers(
    rects: List<FittedImageRect>,
    progress: Float
): List<SweepFrontier> {
    if (rects.isEmpty()) return emptyList()
    val p = progress.coerceIn(0f, 1f)
    if (p <= 0.01f || p >= 0.99f) return emptyList()

    val lineCount = rects.size
    val overlap = if (lineCount > 1) 0.30f else 0f
    val segDur = (1f + overlap * (lineCount - 1)) / lineCount.toFloat()
    val stepStart = (segDur - overlap).coerceAtLeast(0.05f)
    val frontiers = mutableListOf<SweepFrontier>()

    for (i in rects.indices) {
        val r = rects[i]
        val sStart = (i * stepStart).coerceIn(0f, 0.95f)
        val localP = ((p - sStart) / segDur).coerceIn(0f, 1f)
        if (localP <= 0.02f || localP >= 0.98f) continue
        val easedLocal = localP * localP * (3f - 2f * localP)
        val sweepLeft = r.right - (r.right - r.left) * easedLocal
        val edgeStrength = sin(localP * PI).toFloat().coerceIn(0f, 1f)
        frontiers += SweepFrontier(rect = r, x = sweepLeft, edgeStrength = edgeStrength)
    }
    return frontiers
}

/**
 * Computes a graceful RTL retracting [Path] for the outgoing Ayah toward its end rosette.
 */
internal fun buildAnimatedRetractPath(
    rects: List<FittedImageRect>,
    progress: Float
): Path {
    if (rects.isEmpty()) return Path()
    val p = progress.coerceIn(0f, 1f)
    if (p <= 0.005f) return buildUnifiedHighlightPath(rects)
    if (p >= 0.995f) return Path()

    val lineCount = rects.size
    val overlap = if (lineCount > 1) 0.40f else 0f
    val segDur = (1f + overlap * (lineCount - 1)) / lineCount.toFloat()
    val stepStart = (segDur - overlap).coerceAtLeast(0.05f)
    val retractPath = Path()

    for (i in rects.indices) {
        val r = rects[i]
        val sStart = (i * stepStart).coerceIn(0f, 0.95f)
        val localP = ((p - sStart) / segDur).coerceIn(0f, 1f)
        val easedLocal = localP * localP * (3f - 2f * localP)
        // Retract cleanly toward left (end rosette) all the way to the left edge
        val retractRight = r.right - (r.right - r.left) * easedLocal
        if (retractRight - r.left <= 1f) continue
        val segPath = Path().apply {
            addRect(Rect(r.left, r.top, retractRight, r.bottom))
        }
        if (retractPath.isEmpty) {
            retractPath.addPath(segPath)
        } else {
            retractPath.op(retractPath, segPath, PathOperation.Union)
        }
    }
    return retractPath
}

/**
 * Separate transparent highlight overlay layer drawn ABOVE the untouched Madinah Mushaf page bitmap.
 *
 * Shares the exact same `graphicsLayer` zoom & pan transform as the Image, so highlights remain
 * locked pixel-accurately to Ayah & word bounds across zooming, panning, and different aspect ratios.
 */
@Composable
fun MushafAyahHighlightOverlay(
    layout: MushafPageLayout?,
    imageWidth: Int,
    imageHeight: Int,
    activeRecitedAyah: Pair<Int, Int>?,
    activeWordPosition: Int?,
    selectedAyah: AyahPageRegion?,
    highlightStyle: MushafHighlightStyle,
    nightMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (layout == null || !layout.hasVerifiedCoordinates || imageWidth <= 0 || imageHeight <= 0) return

    val breathTransition = rememberInfiniteTransition(label = "mushaf_nur_glow_breath")
    val pulseState: androidx.compose.runtime.State<Float>? =
        if (highlightStyle.pulseAnimated && activeRecitedAyah != null) {
            breathTransition.animateFloat(
                initialValue = 0.68f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse_alpha"
            )
        } else {
            null
        }
    val nurShimmerPos: androidx.compose.runtime.State<Float>? =
        if (highlightStyle.pulseAnimated && activeRecitedAyah != null) {
            breathTransition.animateFloat(
                initialValue = 1.35f,
                targetValue = -0.35f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "nur_shimmer_rtl"
            )
        } else {
            null
        }
    val baseAlpha = highlightStyle.alpha.coerceIn(0.16f, 0.50f)
    val preset = highlightStyle.colorPreset

    val activeRegion = remember(layout, activeRecitedAyah) {
        activeRecitedAyah?.let { (s, a) ->
            // In Surah Al-Fatihah (Surah 1), Bismillah IS Ayah 1 (1:1) and MUST be highlighted!
            // On Surahs 2..114, opening Bismillah headers use ayahNumber <= 0 so they are NOT highlighted.
            if (a <= 0) null else layout.findAyah(s, a)
        }
    }
    val activeWordRegion = remember(activeRegion, activeWordPosition) {
        if (activeRegion != null && activeWordPosition != null && activeWordPosition > 0) {
            activeRegion.words.firstOrNull { it.wordPosition == activeWordPosition }
        } else {
            null
        }
    }

    // Silky, luminous RTL ink-sweep transition keyed strictly on structural region key & page number
    val silkyEase = remember { CubicBezierEasing(0.18f, 0.88f, 0.24f, 1.0f) }
    val latestActiveRegion by rememberUpdatedState(activeRegion)
    var displayedRegion by remember(layout.pageNumber) { mutableStateOf(activeRegion) }
    var outgoingRegion by remember(layout.pageNumber) { mutableStateOf<AyahPageRegion?>(null) }
    val transitionProgress = remember(layout.pageNumber) { Animatable(1f) }
    val activeRegionKey = activeRegion?.key

    LaunchedEffect(activeRegionKey, layout.pageNumber) {
        val nextRegion = latestActiveRegion
        val nextKey = nextRegion?.key
        val currKey = displayedRegion?.key
        if (nextKey == currKey) {
            if (nextRegion != displayedRegion) {
                displayedRegion = nextRegion
            }
            return@LaunchedEffect
        }
        val previous = displayedRegion
        outgoingRegion = previous
        displayedRegion = nextRegion
        try {
            when {
                previous != null && nextRegion != null -> {
                    transitionProgress.snapTo(0f)
                    transitionProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 340, easing = silkyEase)
                    )
                }
                nextRegion != null -> {
                    transitionProgress.snapTo(0f)
                    transitionProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 300, easing = silkyEase)
                    )
                }
                else -> {
                    transitionProgress.snapTo(0f)
                    transitionProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    )
                }
            }
        } finally {
            outgoingRegion = null
        }
    }

    // Keep displayedRegion geometry synced if calibration upgrades while staying on the same Ayah key
    LaunchedEffect(activeRegion) {
        if (activeRegion != null && activeRegion.key == displayedRegion?.key && activeRegion != displayedRegion) {
            displayedRegion = activeRegion
        }
    }

    // Silky RTL sweep animation when user taps / long-presses an Ayah manually
    val selectionSweepProgress = remember(layout.pageNumber) { Animatable(1f) }
    val selectionBreath = if (selectedAyah != null) {
        breathTransition.animateFloat(
            initialValue = 0.78f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sel_ayah_breath"
        )
    } else null
    LaunchedEffect(selectedAyah?.key, layout.pageNumber) {
        if (selectedAyah != null) {
            selectionSweepProgress.snapTo(0f)
            selectionSweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 340, easing = silkyEase)
            )
        }
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val fittedRect = remember(canvasSize, imageWidth, imageHeight) {
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            MushafCoordinateTransform.computeFittedImageRect(
                containerWidth = canvasSize.width.toFloat(),
                containerHeight = canvasSize.height.toFloat(),
                imageWidth = imageWidth.toFloat(),
                imageHeight = imageHeight.toFloat()
            )
        } else {
            null
        }
    }

    // Precompute unified Skia Paths & non-overlapping vertical slices ONCE when region or fitted bounds change — ZERO Path.op inside draw frames!
    val cachedOutRects = remember(
        outgoingRegion?.key,
        outgoingRegion?.lineRegions,
        outgoingRegion?.endMarkerBounds,
        fittedRect
    ) {
        val reg = outgoingRegion
        val f = fittedRect
        if (reg == null || f == null) emptyList()
        else buildSeamlessConnectedHighlightRects(reg.lineRegions, reg.endMarkerBounds, f)
    }

    val cachedOutPath = remember(cachedOutRects) {
        if (cachedOutRects.isEmpty()) null
        else buildUnifiedHighlightPath(cachedOutRects).takeIf { !it.isEmpty }
    }

    val cachedOutSlices = remember(cachedOutRects) {
        List(cachedOutRects.size) { i ->
            val r = cachedOutRects[i]
            val top = if (i == 0) r.top - 4f else (cachedOutRects[i - 1].bottom + r.top) * 0.5f
            val bottom = if (i == cachedOutRects.lastIndex) r.bottom + 4f else (r.bottom + cachedOutRects[i + 1].top) * 0.5f
            top to bottom
        }
    }

    val cachedInRects = remember(
        displayedRegion?.key,
        displayedRegion?.lineRegions,
        displayedRegion?.endMarkerBounds,
        fittedRect
    ) {
        val reg = displayedRegion
        val f = fittedRect
        if (reg == null || f == null) emptyList()
        else buildSeamlessConnectedHighlightRects(reg.lineRegions, reg.endMarkerBounds, f)
    }

    val cachedInPath = remember(cachedInRects) {
        if (cachedInRects.isEmpty()) null
        else buildUnifiedHighlightPath(cachedInRects).takeIf { !it.isEmpty }
    }

    val cachedInSlices = remember(cachedInRects) {
        List(cachedInRects.size) { i ->
            val r = cachedInRects[i]
            val top = if (i == 0) r.top - 4f else (cachedInRects[i - 1].bottom + r.top) * 0.5f
            val bottom = if (i == cachedInRects.lastIndex) r.bottom + 4f else (r.bottom + cachedInRects[i + 1].top) * 0.5f
            top to bottom
        }
    }

    val cachedSelectionRects = remember(
        selectedAyah?.key,
        selectedAyah?.lineRegions,
        selectedAyah?.endMarkerBounds,
        fittedRect
    ) {
        val sel = selectedAyah
        val f = fittedRect
        if (sel == null || f == null) emptyList()
        else buildSeamlessConnectedHighlightRects(sel.lineRegions, sel.endMarkerBounds, f)
    }

    val cachedSelectionPath = remember(cachedSelectionRects) {
        if (cachedSelectionRects.isEmpty()) null
        else buildUnifiedHighlightPath(cachedSelectionRects).takeIf { !it.isEmpty }
    }

    val cachedSelectionSlices = remember(cachedSelectionRects) {
        List(cachedSelectionRects.size) { i ->
            val r = cachedSelectionRects[i]
            val top = if (i == 0) r.top - 4f else (cachedSelectionRects[i - 1].bottom + r.top) * 0.5f
            val bottom = if (i == cachedSelectionRects.lastIndex) r.bottom + 4f else (r.bottom + cachedSelectionRects[i + 1].top) * 0.5f
            top to bottom
        }
    }

    val cachedWordRect = remember(
        displayedRegion?.key,
        displayedRegion?.endMarkerBounds,
        activeWordRegion?.wordPosition,
        activeWordRegion?.bounds,
        fittedRect
    ) {
        val inReg = displayedRegion
        val wReg = activeWordRegion
        val f = fittedRect
        if (inReg != null && wReg != null && f != null) {
            val safeWordBounds = MushafCoordinateTransform.clipBoundsExcludingEndMarker(
                segBounds = wReg.bounds,
                endMarkerBounds = inReg.endMarkerBounds
            )
            safeWordBounds?.let { MushafCoordinateTransform.normalizedRectToFittedRect(it, f) }
                ?.takeIf { it.width > 1f && it.height > 1f }
        } else {
            null
        }
    }

    // Silky horizontal glide between consecutive words on the SAME line (snaps cleanly on line jump)
    var prevWordRect by remember(layout.pageNumber) { mutableStateOf<FittedImageRect?>(null) }
    var activeWordAnimTarget by remember(layout.pageNumber) { mutableStateOf<FittedImageRect?>(null) }
    val wordGlideProgress = remember(layout.pageNumber) { Animatable(1f) }
    LaunchedEffect(cachedWordRect, displayedRegion?.key) {
        val next = cachedWordRect
        val prev = activeWordAnimTarget
        if (next == null) {
            prevWordRect = null
            activeWordAnimTarget = null
            return@LaunchedEffect
        }
        val sameLine = prev != null &&
            kotlin.math.abs((prev.top + prev.bottom) * 0.5f - (next.top + next.bottom) * 0.5f) < (next.height * 0.65f)
        if (sameLine) {
            prevWordRect = prev
            activeWordAnimTarget = next
            wordGlideProgress.snapTo(0f)
            wordGlideProgress.animateTo(1f, animationSpec = tween(durationMillis = 155, easing = silkyEase))
        } else {
            prevWordRect = null
            activeWordAnimTarget = next
            wordGlideProgress.snapTo(0f)
            wordGlideProgress.animateTo(1f, animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .testTag("mushaf_highlight_overlay")
    ) {
        val fitted = fittedRect ?: MushafCoordinateTransform.computeFittedImageRect(
            containerWidth = size.width,
            containerHeight = size.height,
            imageWidth = imageWidth.toFloat(),
            imageHeight = imageHeight.toFloat()
        )
        val cornerPx = (fitted.width * 0.004f).coerceIn(2f, 5f)
        val effectivePulse = if (highlightStyle.pulseAnimated && activeRecitedAyah != null) (pulseState?.value ?: 1f) else 1f
        val targetAlpha = (baseAlpha * effectivePulse * (if (nightMode) 1.12f else 0.96f)).coerceIn(0.16f, 0.42f)
        val p = transitionProgress.value.coerceIn(0f, 1f)
        val outProgress = (p / 0.85f).coerceIn(0f, 1f)
        val easeOutFade = 1f - (outProgress * outProgress * (3f - 2f * outProgress))
        val inAlphaScale = (0.35f + 0.65f * p).coerceIn(0f, 1f)

        // 1A. Outgoing Ayah — graceful RTL ink retraction + gentle dissolve toward end rosette
        if (cachedOutPath != null && cachedOutRects.isNotEmpty() && easeOutFade > 0.01f) {
            val outLineCount = cachedOutRects.size
            val outOverlap = if (outLineCount > 1) 0.40f else 0f
            val outSegDur = (1f + outOverlap * (outLineCount - 1)) / outLineCount.toFloat()
            val outStepStart = (outSegDur - outOverlap).coerceAtLeast(0.05f)
            clipPath(cachedOutPath) {
                for (i in cachedOutRects.indices) {
                    val r = cachedOutRects[i]
                    val (sliceTop, sliceBottom) = cachedOutSlices[i]
                    val sStart = (i * outStepStart).coerceIn(0f, 0.95f)
                    val localP = ((outProgress - sStart) / outSegDur).coerceIn(0f, 1f)
                    val easedLocal = localP * localP * (3f - 2f * localP)
                    val retractRight = r.right - (r.right - r.left) * easedLocal
                    val w = (retractRight - r.left + 2f).coerceAtLeast(0f)
                    if (w > 1f) {
                        drawRect(
                            color = preset.ayahFillColor.copy(alpha = targetAlpha * easeOutFade),
                            topLeft = Offset(r.left - 2f, sliceTop),
                            size = Size(w, (sliceBottom - sliceTop).coerceAtLeast(1f))
                        )
                    }
                }
            }
        }

        // 1B. Incoming / Current Recited Ayah — silky RTL sweep across all lines with luminous leading aura
        if (cachedInPath != null && cachedInRects.isNotEmpty()) {
            if (p >= 0.995f) {
                // Radiant Breathing Nur Outer Halo (layered golden bloom around the recited Ayah)
                val nurColor = if (nightMode) GoldBright else preset.wordFillColor
                if (highlightStyle.pulseAnimated) {
                    val glowStrength = (0.14f + 0.16f * ((effectivePulse - 0.68f) / 0.32f).coerceIn(0f, 1f))
                    drawPath(
                        path = cachedInPath,
                        color = nurColor.copy(alpha = glowStrength * 0.65f),
                        style = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = cachedInPath,
                        color = GoldBright.copy(alpha = glowStrength),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                drawPath(path = cachedInPath, color = preset.ayahFillColor.copy(alpha = targetAlpha))
                // Gentle RTL luminous golden sheen gliding smoothly across the active verse
                val shimmerX = nurShimmerPos?.value
                if (shimmerX != null) {
                    val firstRect = cachedInRects.first()
                    val lastRect = cachedInRects.last()
                    val spanW = (cachedInRects.maxOf { it.right } - cachedInRects.minOf { it.left }).coerceAtLeast(40f)
                    val cx = cachedInRects.minOf { it.left } + spanW * shimmerX
                    val bandHalf = spanW * 0.22f
                    clipPath(cachedInPath) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    GoldBright.copy(alpha = if (nightMode) 0.22f else 0.18f),
                                    Color.Transparent
                                ),
                                startX = cx - bandHalf,
                                endX = cx + bandHalf
                            ),
                            topLeft = Offset(cx - bandHalf, firstRect.top - 4f),
                            size = Size(bandHalf * 2f, (lastRect.bottom - firstRect.top + 8f).coerceAtLeast(10f))
                        )
                    }
                }
                drawPath(
                    path = cachedInPath,
                    color = nurColor.copy(alpha = (targetAlpha * 0.78f).coerceIn(0.14f, 0.38f)),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            } else {
                // Soft whispered underglow so the eye immediately locks onto the arriving verse
                drawPath(
                    path = cachedInPath,
                    color = preset.ayahFillColor.copy(alpha = targetAlpha * 0.22f * inAlphaScale)
                )
                val lineCount = cachedInRects.size
                val overlap = if (lineCount > 1) 0.30f else 0f
                val segDur = (1f + overlap * (lineCount - 1)) / lineCount.toFloat()
                val stepStart = (segDur - overlap).coerceAtLeast(0.05f)

                clipPath(cachedInPath) {
                    for (i in cachedInRects.indices) {
                        val r = cachedInRects[i]
                        val (sliceTop, sliceBottom) = cachedInSlices[i]
                        val sliceH = (sliceBottom - sliceTop).coerceAtLeast(1f)
                        val sStart = (i * stepStart).coerceIn(0f, 0.95f)
                        val localP = ((p - sStart) / segDur).coerceIn(0f, 1f)
                        if (localP <= 0.005f) continue
                        val easedLocal = localP * localP * (3f - 2f * localP)
                        val sweepLeft = r.right - (r.right - r.left) * easedLocal
                        drawRect(
                            color = preset.ayahFillColor.copy(alpha = targetAlpha * inAlphaScale),
                            topLeft = Offset(sweepLeft - 1f, sliceTop),
                            size = Size((r.right - sweepLeft + 3f).coerceAtLeast(1f), sliceH)
                        )
                    }

                    // Feathered golden/emerald leading beam gliding RTL ahead of the sweeping ink fill
                    val frontiers = computeSweepFrontiers(cachedInRects, p)
                    val beamHalf = (fitted.width * 0.036f).coerceIn(14f, 34f)
                    for (f in frontiers) {
                        val glowColor = if (nightMode) GoldBright else preset.wordFillColor
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    glowColor.copy(alpha = 0.42f * f.edgeStrength),
                                    Color.Transparent
                                ),
                                startX = f.x - beamHalf,
                                endX = f.x + beamHalf
                            ),
                            topLeft = Offset(f.x - beamHalf, f.rect.top - 2f),
                            size = Size(beamHalf * 2f, f.rect.height + 4f)
                        )
                        drawLine(
                            color = glowColor.copy(alpha = 0.78f * f.edgeStrength),
                            start = Offset(f.x, f.rect.top),
                            end = Offset(f.x, f.rect.bottom),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }
                }

                // Radiant subtle perimeter tracing the arriving Ayah block
                drawPath(
                    path = cachedInPath,
                    color = preset.wordFillColor.copy(alpha = (targetAlpha * 0.55f * p).coerceIn(0.06f, 0.24f)),
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }
        }

        // 2. Verified Word-by-Word Audio Highlight — silky glide across same line + crisp bottom accent bar
        if (activeWordAnimTarget != null) {
            val targetWord = activeWordAnimTarget!!
            val gp = wordGlideProgress.value.coerceIn(0f, 1f)
            val prevW = prevWordRect
            val drawLeft = if (prevW != null) prevW.left + (targetWord.left - prevW.left) * gp else targetWord.left
            val drawTop = if (prevW != null) prevW.top + (targetWord.top - prevW.top) * gp else targetWord.top
            val drawWidth = if (prevW != null) prevW.width + (targetWord.width - prevW.width) * gp else targetWord.width
            val drawHeight = if (prevW != null) prevW.height + (targetWord.height - prevW.height) * gp else targetWord.height
            val fadeFactor = if (prevW != null) 1f else gp
            val wordAlpha = ((baseAlpha + 0.12f).coerceAtMost(0.45f)) * inAlphaScale * fadeFactor
            drawRoundRect(
                color = preset.wordFillColor.copy(alpha = wordAlpha),
                topLeft = Offset(drawLeft, drawTop),
                size = Size(drawWidth, drawHeight),
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )
            drawLine(
                color = (if (nightMode) GoldBright else preset.wordFillColor).copy(alpha = (wordAlpha + 0.35f).coerceAtMost(0.92f)),
                start = Offset(drawLeft + 2f, drawTop + drawHeight - 1f),
                end = Offset(drawLeft + drawWidth - 2f, drawTop + drawHeight - 1f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 3. User-Selected Ayah Highlight — silky RTL sweep + soft breathing golden halo & crisp rim
        if (cachedSelectionPath != null && cachedSelectionRects.isNotEmpty() && selectedAyah != null) {
            val isSameAsActive = activeRegion != null &&
                activeRegion.surahNumber == selectedAyah.surahNumber &&
                activeRegion.ayahNumber == selectedAyah.ayahNumber
            if (!isSameAsActive) {
                val selP = selectionSweepProgress.value.coerceIn(0f, 1f)
                val breath = selectionBreath?.value ?: 1f
                val selFillAlpha = (if (nightMode) 0.30f else 0.25f) * breath
                if (selP >= 0.995f) {
                    drawPath(
                        path = cachedSelectionPath,
                        color = (if (nightMode) GoldBright else preset.wordFillColor).copy(alpha = 0.14f * breath),
                        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(path = cachedSelectionPath, color = preset.ayahFillColor.copy(alpha = selFillAlpha))
                    drawPath(
                        path = cachedSelectionPath,
                        color = preset.wordFillColor.copy(alpha = 0.48f * breath),
                        style = Stroke(width = 1.35.dp.toPx())
                    )
                } else {
                    val lineCount = cachedSelectionRects.size
                    val overlap = if (lineCount > 1) 0.30f else 0f
                    val segDur = (1f + overlap * (lineCount - 1)) / lineCount.toFloat()
                    val stepStart = (segDur - overlap).coerceAtLeast(0.05f)
                    clipPath(cachedSelectionPath) {
                        for (i in cachedSelectionRects.indices) {
                            val r = cachedSelectionRects[i]
                            val (sliceTop, sliceBottom) = cachedSelectionSlices[i]
                            val sStart = (i * stepStart).coerceIn(0f, 0.95f)
                            val localP = ((selP - sStart) / segDur).coerceIn(0f, 1f)
                            if (localP <= 0.005f) continue
                            val easedLocal = localP * localP * (3f - 2f * localP)
                            val sweepLeft = r.right - (r.right - r.left) * easedLocal
                            drawRect(
                                color = preset.ayahFillColor.copy(alpha = selFillAlpha * (0.45f + 0.55f * selP)),
                                topLeft = Offset(sweepLeft - 1f, sliceTop),
                                size = Size((r.right - sweepLeft + 3f).coerceAtLeast(1f), (sliceBottom - sliceTop).coerceAtLeast(1f))
                            )
                        }
                        val frontiers = computeSweepFrontiers(cachedSelectionRects, selP)
                        val beamHalf = (fitted.width * 0.036f).coerceIn(14f, 34f)
                        val glowColor = if (nightMode) GoldBright else preset.wordFillColor
                        for (f in frontiers) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        glowColor.copy(alpha = 0.38f * f.edgeStrength),
                                        Color.Transparent
                                    ),
                                    startX = f.x - beamHalf,
                                    endX = f.x + beamHalf
                                ),
                                topLeft = Offset(f.x - beamHalf, f.rect.top - 2f),
                                size = Size(beamHalf * 2f, f.rect.height + 4f)
                            )
                        }
                    }
                    drawPath(
                        path = cachedSelectionPath,
                        color = preset.wordFillColor.copy(alpha = 0.42f * selP),
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * Khashoo Focus Spotlight Overlay ("تركيز الخشوع"):
 * Gently dims surrounding text outside the currently recited or selected Ayah so the eye
 * stays calmly anchored on the verse being recited or memorized. Zero per-frame Path.op allocations.
 */
@Composable
fun MushafFocusSpotlightOverlay(
    layout: MushafPageLayout?,
    imageWidth: Int,
    imageHeight: Int,
    activeRecitedAyah: Pair<Int, Int>?,
    selectedAyah: AyahPageRegion?,
    focusSpotlightEnabled: Boolean,
    nightMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (layout == null || !layout.hasVerifiedCoordinates || imageWidth <= 0 || imageHeight <= 0) return

    val activeRegion = remember(layout, activeRecitedAyah) {
        activeRecitedAyah?.let { (s, a) -> if (a <= 0) null else layout.findAyah(s, a) }
    }
    val focusTarget = activeRegion ?: selectedAyah

    val targetAlpha = when {
        !focusSpotlightEnabled -> 0f
        focusTarget != null -> if (nightMode) 0.54f else 0.42f
        else -> if (nightMode) 0.14f else 0.08f
    }
    val animatedScrimAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "mushaf_focus_spotlight_alpha"
    )
    if (animatedScrimAlpha <= 0.01f && !focusSpotlightEnabled) return

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val fittedRect = remember(canvasSize, imageWidth, imageHeight) {
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            MushafCoordinateTransform.computeFittedImageRect(
                containerWidth = canvasSize.width.toFloat(),
                containerHeight = canvasSize.height.toFloat(),
                imageWidth = imageWidth.toFloat(),
                imageHeight = imageHeight.toFloat()
            )
        } else {
            null
        }
    }

    val cachedSpotlightCutout = remember(
        focusTarget?.key,
        focusTarget?.lineRegions,
        focusTarget?.endMarkerBounds,
        fittedRect
    ) {
        val reg = focusTarget
        val f = fittedRect
        if (reg == null || f == null) {
            null
        } else {
            val rects = buildSeamlessConnectedHighlightRects(reg.lineRegions, reg.endMarkerBounds, f)
            if (rects.isEmpty()) {
                null
            } else {
                val padX = (f.width * 0.008f).coerceIn(4f, 10f)
                val padY = (f.height * 0.002f).coerceIn(1.5f, 4f)
                val expanded = rects.map { r ->
                    FittedImageRect(
                        left = (r.left - padX).coerceAtLeast(f.left),
                        top = (r.top - padY).coerceAtLeast(f.top),
                        width = ((r.right + padX).coerceAtMost(f.right) - (r.left - padX).coerceAtLeast(f.left)).coerceAtLeast(1f),
                        height = ((r.bottom + padY).coerceAtMost(f.bottom) - (r.top - padY).coerceAtLeast(f.top)).coerceAtLeast(1f)
                    )
                }
                buildUnifiedHighlightPath(expanded).takeIf { !it.isEmpty }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .testTag("mushaf_focus_spotlight_overlay")
    ) {
        val scrimColor = Color(0xFF06110D).copy(alpha = animatedScrimAlpha)
        if (cachedSpotlightCutout != null) {
            clipPath(path = cachedSpotlightCutout, clipOp = ClipOp.Difference) {
                drawRect(color = scrimColor)
            }
            drawPath(
                path = cachedSpotlightCutout,
                color = GoldBright.copy(alpha = if (nightMode) 0.58f else 0.72f),
                style = Stroke(width = 1.6.dp.toPx())
            )
        } else if (animatedScrimAlpha > 0.01f) {
            drawRect(color = scrimColor)
        }
    }
}

/**
 * Floating RTL Contextual Ayah Action Menu positioned cleanly ABOVE or BELOW the selected Ayah
 * so it never covers the Ayah text. Only one contextual menu is active at a time.
 */
@Composable
fun MushafAyahContextualMenu(
    selectedAyah: AyahPageRegion,
    ayahTextUthmani: String,
    cachedTafsirAr: String = "",
    cachedTranslationEn: String = "",
    isBookmarked: Boolean,
    placeAboveAyah: Boolean,
    nightMode: Boolean,
    onReadFromHere: () -> Unit,
    onOpenTafsir: () -> Unit = {},
    onOpenIrab: () -> Unit,
    onOpenSarf: () -> Unit,
    onPlaySingleAyah: () -> Unit,
    onRepeatRange: () -> Unit,
    onCopyAyah: () -> Unit,
    onShareAyah: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddToMemorization: () -> Unit,
    onOpenInMemorization: () -> Unit,
    onStartVisualHifzFromHere: () -> Unit = {},
    onOpenGoldenCard: () -> Unit = {},
    onDismiss: () -> Unit,
    onPlaySingleAyahWithRepeat: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val surahMeta = remember(selectedAyah.surahNumber) { SurahCatalog.findSurah(selectedAyah.surahNumber) }
    var selectedLoopCount by remember(selectedAyah.key) { mutableIntStateOf(1) }
    val cardBg = if (nightMode) Color(0xFF0C1E18) else Color(0xFFFFFCF5)
    val ink = if (nightMode) Color(0xFFF1F7F4) else Color(0xFF10241D)
    val mutedInk = if (nightMode) Color(0xFFAFC8BE) else Color(0xFF51635B)
    val borderCol = if (nightMode) GoldBright.copy(alpha = 0.72f) else GoldPrimary.copy(alpha = 0.85f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .testTag("mushaf_ayah_contextual_menu"),
            shape = RoundedCornerShape(18.dp),
            color = cardBg,
            shadowElevation = 10.dp,
            border = androidx.compose.foundation.BorderStroke(1.3.dp, borderCol)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header: Surah · Ayah · Page + Sajdah badge + Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "سورة ${surahMeta.nameAr} · آية ${selectedAyah.ayahNumber} · ص ${selectedAyah.pageNumber}",
                                    "${surahMeta.nameEn} · Ayah ${selectedAyah.ayahNumber} · p.${selectedAyah.pageNumber}"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (nightMode) GoldBright else EmeraldDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selectedAyah.hasSajdah) {
                                Text(
                                    text = L10n.pick(lang, "۩ سجدة", "۩ Sajdah"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmeraldDeep)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (ayahTextUthmani.isNotBlank()) {
                            Text(
                                text = "$ayahTextUthmani ﴿${selectedAyah.ayahNumber}﴾",
                                fontFamily = AmiriFontFamily,
                                fontSize = 15.sp,
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mushaf_menu_close_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = L10n.pick(lang, "إغلاق القائمة", "Close menu"),
                            tint = mutedInk
                        )
                    }
                }

                // Inline Multilingual Tafsir (Arabic · O'zbek · English · Русский) immediately visible on long-press!
                MultilingualAyahTafsirPanel(
                    surahNumber = selectedAyah.surahNumber,
                    ayahNumber = selectedAyah.ayahNumber,
                    cachedTafsirAr = cachedTafsirAr,
                    cachedTranslationEn = cachedTranslationEn,
                    nightMode = nightMode,
                    ink = ink,
                    mutedInk = mutedInk,
                    compact = true,
                    onExpandFullTafsir = onOpenTafsir
                )

                // Primary Actions: Start Reading from here | Listen + 1-Tap Repeat Count (x1/x3/x5/x7) | Memorize
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onReadFromHere,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_menu_read_from_ayah")
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = L10n.pick(lang, "بدء القراءة", "Start Reading"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (onPlaySingleAyahWithRepeat != null) {
                                onPlaySingleAyahWithRepeat(selectedLoopCount)
                            } else {
                                onPlaySingleAyah()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.0f)
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_menu_play_single")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (selectedLoopCount > 1) {
                                L10n.pick(lang, "استماع ×$selectedLoopCount", "Listen ×$selectedLoopCount")
                            } else {
                                L10n.pick(lang, "استماع للآية", "Listen")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedLoopCount > 1) GoldPrimary.copy(alpha = 0.20f) else Color.Transparent,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selectedLoopCount > 1) GoldPrimary else mutedInk.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedLoopCount = when (selectedLoopCount) {
                                    1 -> 3
                                    3 -> 5
                                    5 -> 7
                                    else -> 1
                                }
                            }
                            .testTag("mushaf_menu_repeat_count_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "×$selectedLoopCount",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selectedLoopCount > 1) GoldPrimary else ink
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenInMemorization,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_menu_open_hifz")
                    ) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = L10n.pick(lang, "تحفيظ", "Memorize"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Secondary Real Actions Row: Tafsir, I'rab, Sarf, Repeat Range, Bookmark, Add to Hifz Plan, Copy, Share
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ContextualMiniActionChip(
                        icon = Icons.Rounded.ContentCopy,
                        label = L10n.pick(lang, "نسخ", "Copy"),
                        ink = ink,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_copy",
                        onClick = onCopyAyah
                    )
                    ContextualMiniActionChip(
                        icon = Icons.Rounded.Share,
                        label = L10n.pick(lang, "مشاركة", "Share"),
                        ink = ink,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_share",
                        onClick = onShareAyah
                    )
                    ContextualMiniActionChip(
                        icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        label = if (isBookmarked) L10n.pick(lang, "محفوظة", "Saved") else L10n.pick(lang, "مفضلة", "Favorite"),
                        ink = if (isBookmarked) GoldPrimary else ink,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_bookmark",
                        onClick = onToggleBookmark
                    )
                    ContextualMiniActionChip(
                        icon = Icons.Rounded.AutoStories,
                        label = L10n.pick(lang, "التفسير", "Tafsir"),
                        ink = ink,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_tafsir",
                        onClick = onOpenTafsir
                    )
                    ContextualMiniActionChip(
                        icon = Icons.Rounded.School,
                        label = L10n.pick(lang, "إعراب الآية", "I'rab"),
                        ink = ink,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_irab",
                        onClick = onOpenIrab
                    )
                    ContextualMiniActionChip(
                        icon = Icons.Rounded.Translate,
                        label = L10n.pick(lang, "الصرف", "Sarf"),
                        ink = ink,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_sarf",
                        onClick = onOpenSarf
                    )
                    ContextualMiniActionChip(
                        icon = Icons.Rounded.Repeat,
                        label = L10n.pick(lang, "تكرار نطاق", "Repeat Range"),
                        ink = ink,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_repeat_range",
                        onClick = onRepeatRange
                    )
                    ContextualMiniActionChip(
                        icon = Icons.Rounded.PlaylistAdd,
                        label = L10n.pick(lang, "خطة حفظ", "Add Hifz"),
                        ink = ink,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_add_hifz",
                        onClick = onAddToMemorization
                    )
                    ContextualMiniActionChip(
                        icon = Icons.Rounded.AutoAwesome,
                        label = L10n.pick(lang, "بطاقة ذهبية", "Golden Card"),
                        ink = GoldPrimary,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_golden_card",
                        onClick = onOpenGoldenCard
                    )
                    ContextualMiniActionChip(
                        icon = Icons.Rounded.Visibility,
                        label = L10n.pick(lang, "تسميع بالفراغات", "Madani Blanks"),
                        ink = ink,
                        nightMode = nightMode,
                        testTag = "mushaf_menu_visual_hifz_here",
                        onClick = onStartVisualHifzFromHere
                    )
                }

                // Subtle placement indicator so screen readers know position relative to Ayah
                Text(
                    text = if (placeAboveAyah) {
                        L10n.pick(lang, "اضغط خارج الآية لإغلاق القائمة", "Tap outside the Ayah to dismiss")
                    } else {
                        L10n.pick(lang, "القائمة أسفل الآية حتى لا تحجب النص", "Positioned below Ayah to keep text clear")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedInk,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun ContextualMiniActionChip(
    icon: ImageVector,
    label: String,
    ink: Color,
    nightMode: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bg = if (nightMode) Color(0xFF143127) else Color(0xFFF3EBDA)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = GoldPrimary, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            maxLines = 1
        )
    }
}

/**
 * Structured RTL Linguistic Analysis Bottom Sheet (I'rab, Sarf, Tafsir).
 *
 * - Strictly separates immutable Uthmani Quran text from linguistic annotations.
 * - Clearly displays scholarly source & verification status.
 * - Never invents I'rab or Sarf when verified records are unavailable; offers SAF offline pack import.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AyahLinguisticAnalysisSheet(
    analysis: AyahLinguisticAnalysis,
    initialTab: LinguisticSheetTab,
    cachedTranslationEn: String = "",
    onImportLinguisticPack: () -> Unit,
    onPlayAyah: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab, analysis.surahNumber, analysis.ayahNumber) {
        mutableIntStateOf(initialTab.index)
    }
    var focusedWordPosition by remember(analysis.surahNumber, analysis.ayahNumber) {
        mutableStateOf<Int?>(null)
    }

    val surahMeta = remember(analysis.surahNumber) { SurahCatalog.findSurah(analysis.surahNumber) }
    val visibleWords = remember(analysis.words, focusedWordPosition) {
        val pos = focusedWordPosition
        if (pos == null) analysis.words else analysis.words.filter { it.wordPosition == pos }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("ayah_linguistic_sheet")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "التحليل اللغوي · سورة ${surahMeta.nameAr} — آية ${analysis.ayahNumber}",
                                "Linguistic Analysis · ${surahMeta.nameEn} — Ayah ${analysis.ayahNumber}"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val isVerifiedLinguistics = analysis.verificationStatus != LinguisticVerificationStatus.UNAVAILABLE
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isVerifiedLinguistics) Icons.Rounded.Verified else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (isVerifiedLinguistics) SemanticSuccess else GoldPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = L10n.pick(lang, analysis.sourceAr, analysis.sourceEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onPlayAyah,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = "Play Ayah", tint = GoldPrimary)
                    }
                }

                // Immutable Uthmani Ayah Text Box (strictly separated from annotations)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${analysis.exactUthmaniAyahText} ﴿${analysis.ayahNumber}﴾",
                        fontFamily = AmiriFontFamily,
                        fontSize = 21.sp,
                        lineHeight = 36.sp,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Tabs: I'rab | Sarf | Tafsir
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("linguistic_tab_irab"),
                        text = { Text(L10n.pick(lang, "إعراب الآية", "I'rab")) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("linguistic_tab_sarf"),
                        text = { Text(L10n.pick(lang, "الصرف", "Sarf")) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.testTag("linguistic_tab_tafsir"),
                        text = { Text(L10n.pick(lang, "التفسير", "Tafsir")) }
                    )
                }

                // Interactive RTL Word Selector Strip (for I'rab and Sarf tabs)
                if (selectedTab != 2 && analysis.words.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            WordFilterChip(
                                label = L10n.pick(lang, "جميع الكلمات (${analysis.words.size})", "All (${analysis.words.size})"),
                                selected = focusedWordPosition == null,
                                onClick = { focusedWordPosition = null }
                            )
                        }
                        items(analysis.words, key = { "chip_${it.wordPosition}" }) { w ->
                            WordFilterChip(
                                label = "${w.wordPosition}. ${w.exactUthmaniWord}",
                                selected = focusedWordPosition == w.wordPosition,
                                onClick = {
                                    focusedWordPosition = if (focusedWordPosition == w.wordPosition) null else w.wordPosition
                                }
                            )
                        }
                    }
                }

                // Tab Content Body
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            // I'RAB TAB
                            if (analysis.verificationStatus == LinguisticVerificationStatus.UNAVAILABLE) {
                                item {
                                    UnavailableLinguisticCard(
                                        modeAr = "الإعراب",
                                        modeEn = "I'rab (Grammatical Analysis)",
                                        onImportPack = onImportLinguisticPack
                                    )
                                }
                            } else {
                                if (analysis.sentenceSummaryAr.isNotBlank()) {
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = L10n.pick(lang, "ملخص الجملة النحوية:", "Sentence Structure Summary:"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = noorColors.goldAccent
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = analysis.sentenceSummaryAr,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }
                                }
                                items(visibleWords, key = { "irab_${it.wordPosition}" }) { word ->
                                    WordIrabCard(word = word)
                                }
                            }
                        }

                        1 -> {
                            // SARF TAB
                            if (analysis.verificationStatus == LinguisticVerificationStatus.UNAVAILABLE) {
                                item {
                                    UnavailableLinguisticCard(
                                        modeAr = "التحليل الصرفي",
                                        modeEn = "Sarf (Morphological Analysis)",
                                        onImportPack = onImportLinguisticPack
                                    )
                                }
                            } else {
                                items(visibleWords, key = { "sarf_${it.wordPosition}" }) { word ->
                                    WordSarfCard(word = word)
                                }
                            }
                        }

                        else -> {
                            // TAFSIR TAB (Arabic · O'zbek · English · Русский with live multi-edition fetch & offline fallback)
                            item {
                                val isDark = MaterialTheme.colorScheme.surface.let {
                                    (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
                                }
                                MultilingualAyahTafsirPanel(
                                    surahNumber = analysis.surahNumber,
                                    ayahNumber = analysis.ayahNumber,
                                    cachedTafsirAr = analysis.tafsirMuyassarAr,
                                    cachedTranslationEn = cachedTranslationEn,
                                    nightMode = isDark,
                                    ink = MaterialTheme.colorScheme.onSurface,
                                    mutedInk = MaterialTheme.colorScheme.onSurfaceVariant,
                                    compact = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class MushafTafsirLanguage(val chipLabel: String) {
    ARABIC("العربية"),
    UZBEK("O‘zbek"),
    ENGLISH("English"),
    RUSSIAN("Русский");

    companion object {
        fun fromAppLanguage(lang: AppLanguage): MushafTafsirLanguage = when (lang) {
            AppLanguage.ARABIC -> ARABIC
            AppLanguage.UZBEK -> UZBEK
            AppLanguage.ENGLISH -> ENGLISH
            AppLanguage.RUSSIAN -> RUSSIAN
        }
    }
}

private object MushafMultiTafsirMemoryCache {
    private const val MAX_ENTRIES = 80
    private val map = object : LinkedHashMap<String, AyahMultiTafsirBundle>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AyahMultiTafsirBundle>?): Boolean =
            size > MAX_ENTRIES
    }

    @Synchronized
    fun get(surah: Int, ayah: Int): AyahMultiTafsirBundle? = map["$surah:$ayah"]

    @Synchronized
    fun put(surah: Int, ayah: Int, bundle: AyahMultiTafsirBundle) {
        map["$surah:$ayah"] = bundle
    }
}

/**
 * Reusable inline Tafsir & Translation panel displaying verified Arabic (Al-Muyassar / Al-Jalalayn),
 * Uzbek (Shayx Muhammad Sodiq), English (Sahih International), and Russian (Elmir Kuliev).
 */
@Composable
private fun MultilingualAyahTafsirPanel(
    surahNumber: Int,
    ayahNumber: Int,
    cachedTafsirAr: String,
    cachedTranslationEn: String,
    nightMode: Boolean,
    ink: Color,
    mutedInk: Color,
    compact: Boolean,
    onExpandFullTafsir: (() -> Unit)? = null
) {
    val appLang = LocalAppLanguage.current
    var selectedTafsirLang by remember(surahNumber, ayahNumber, appLang) {
        mutableStateOf(MushafTafsirLanguage.fromAppLanguage(appLang))
    }
    var bundle by remember(surahNumber, ayahNumber) {
        mutableStateOf(MushafMultiTafsirMemoryCache.get(surahNumber, ayahNumber))
    }
    var loading by remember(surahNumber, ayahNumber) { mutableStateOf(bundle == null) }
    var failedOnline by remember(surahNumber, ayahNumber) { mutableStateOf(false) }

    LaunchedEffect(surahNumber, ayahNumber) {
        val cached = MushafMultiTafsirMemoryCache.get(surahNumber, ayahNumber)
        if (cached != null) {
            bundle = cached
            loading = false
            failedOnline = false
            return@LaunchedEffect
        }
        loading = true
        failedOnline = false
        NoorLiveOnlineService.fetchAyahMultiTafsir(surahNumber, ayahNumber)
            .onSuccess { fetched ->
                MushafMultiTafsirMemoryCache.put(surahNumber, ayahNumber, fetched)
                bundle = fetched
                failedOnline = false
            }
            .onFailure {
                failedOnline = true
            }
        loading = false
    }

    val panelBg = if (nightMode) Color(0xFF102A21) else Color(0xFFF6EFE0)
    val panelBorder = if (nightMode) GoldBright.copy(alpha = 0.28f) else GoldPrimary.copy(alpha = 0.36f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = panelBg,
        border = BorderStroke(1.dp, panelBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (compact) "mushaf_inline_tafsir_panel" else "mushaf_sheet_tafsir_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = if (nightMode) GoldBright else GoldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when (selectedTafsirLang) {
                            MushafTafsirLanguage.ARABIC -> "التفسير الميسّر"
                            MushafTafsirLanguage.UZBEK -> "O‘zbekcha tafsir · Shayx Muhammad Sodiq"
                            MushafTafsirLanguage.ENGLISH -> "English · Sahih International"
                            MushafTafsirLanguage.RUSSIAN -> "Русский · Эльмир Кулиев"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (nightMode) GoldBright else EmeraldDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = GoldPrimary
                    )
                } else if (compact && onExpandFullTafsir != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onExpandFullTafsir)
                            .padding(horizontal = 6.dp)
                            .testTag("mushaf_inline_tafsir_more")
                    ) {
                        Text(
                            text = L10n.pick(appLang, "المزيد", "More", "Batafsil", "Подробнее"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (nightMode) GoldBright else EmeraldPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // 4-Language Selector Chips (Arabic · Uzbek · English · Russian) with >=48dp touch targets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MushafTafsirLanguage.entries.forEach { tLang ->
                    val isSelected = selectedTafsirLang == tLang
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isSelected && nightMode -> GoldBright.copy(alpha = 0.22f)
                            isSelected -> EmeraldPrimary
                            nightMode -> Color(0xFF17382D)
                            else -> Color(0xFFEBE1CC)
                        },
                        border = if (isSelected) {
                            BorderStroke(1.dp, if (nightMode) GoldBright else EmeraldPrimary)
                        } else null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTafsirLang = tLang }
                            .testTag("mushaf_tafsir_lang_${tLang.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tLang.chipLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected && nightMode -> GoldBright
                                    isSelected -> Color.White
                                    else -> ink
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            val currentText = when (selectedTafsirLang) {
                MushafTafsirLanguage.ARABIC -> bundle?.tafsirMuyassarAr?.ifBlank { cachedTafsirAr } ?: cachedTafsirAr
                MushafTafsirLanguage.UZBEK -> bundle?.uzbekSodik.orEmpty()
                MushafTafsirLanguage.ENGLISH -> bundle?.englishSahih?.ifBlank { cachedTranslationEn } ?: cachedTranslationEn
                MushafTafsirLanguage.RUSSIAN -> bundle?.russianKuliev.orEmpty()
            }
            val jalalaynText = if (!compact && selectedTafsirLang == MushafTafsirLanguage.ARABIC) {
                bundle?.tafsirJalalaynAr.orEmpty()
            } else {
                ""
            }
            val textDir = if (selectedTafsirLang == MushafTafsirLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
            val textAlign = if (selectedTafsirLang == MushafTafsirLanguage.ARABIC) TextAlign.Right else TextAlign.Left

            val bodyModifier = if (compact) {
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp, max = 128.dp)
                    .verticalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxWidth()
            }

            CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                Column(
                    modifier = bodyModifier,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentText.isNotBlank()) {
                        Text(
                            text = currentText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ink,
                            lineHeight = if (compact) 21.sp else 24.sp,
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (jalalaynText.isNotBlank()) {
                            HorizontalDivider(color = panelBorder)
                            Text(
                                text = "تفسير الجلالين",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (nightMode) GoldBright else EmeraldDeep
                            )
                            Text(
                                text = jalalaynText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ink,
                                lineHeight = 24.sp,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else if (loading) {
                        Text(
                            text = when (selectedTafsirLang) {
                                MushafTafsirLanguage.ARABIC -> "جاري تحميل التفسير..."
                                MushafTafsirLanguage.UZBEK -> "Tafsir yuklanmoqda..."
                                MushafTafsirLanguage.ENGLISH -> "Loading Tafsir..."
                                MushafTafsirLanguage.RUSSIAN -> "Загрузка тафсира..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedInk,
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (failedOnline) {
                        Text(
                            text = when (selectedTafsirLang) {
                                MushafTafsirLanguage.ARABIC -> "التفسير الميسّر لهذه الآية يحتاج اتصالاً بالإنترنت لتحميله أول مرة."
                                MushafTafsirLanguage.UZBEK -> "O‘zbekcha tafsirni yuklash uchun internetga ulaning."
                                MushafTafsirLanguage.ENGLISH -> "Connect to the internet to load the English translation."
                                MushafTafsirLanguage.RUSSIAN -> "Подключитесь к интернету, чтобы загрузить русский перевод."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedInk,
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = L10n.pick(
                                appLang,
                                "لا يتوفر نص لهذا التفسير حالياً.",
                                "No Tafsir text available for this Ayah right now.",
                                "Bu oyat uchun tafsir topilmadi.",
                                "Текст тафсира для этого аята сейчас недоступен."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedInk,
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                fontFamily = AmiriFontFamily,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun WordIrabCard(word: WordLinguisticAnalysis) {
    val irab = word.irab
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("irab_word_card_${word.wordPosition}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${word.wordPosition}. ${word.exactUthmaniWord}",
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary
                )
                if (irab != null && irab.grammaticalRoleEn.isNotBlank()) {
                    Text(
                        text = irab.grammaticalRoleEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (irab != null) {
                Text(
                    text = "الموقع الإعرابي: ${irab.grammaticalRoleAr}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (irab.caseEndingAr.isNotBlank()) {
                    Text(
                        text = "الحكم والعلامة: ${irab.caseEndingAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (irab.relationshipAr.isNotBlank()) {
                    Text(
                        text = "التعلّق والعلاقة: ${irab.relationshipAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (irab.explanationAr.isNotBlank()) {
                    Text(
                        text = irab.explanationAr,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Text(
                    text = "لا يتوفر سجل إعراب موثّق لهذه الكلمة في القاعدة المحلية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordSarfCard(word: WordLinguisticAnalysis) {
    val sarf = word.sarf
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sarf_word_card_${word.wordPosition}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${word.wordPosition}. ${word.exactUthmaniWord}",
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary
                )
                if (sarf != null && sarf.partOfSpeechEn.isNotBlank()) {
                    Text(
                        text = sarf.partOfSpeechEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (sarf != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SarfTagPill("الجذر", sarf.rootAr)
                    SarfTagPill("الوزن", sarf.patternAr)
                    SarfTagPill("النوع", sarf.partOfSpeechAr)
                    if (sarf.verbFormAr != "—" && sarf.verbFormAr.isNotBlank()) {
                        SarfTagPill("الباب/الصيغة", sarf.verbFormAr)
                    }
                    if (sarf.tenseAr != "—" && sarf.tenseAr.isNotBlank()) {
                        SarfTagPill("الزمن", sarf.tenseAr)
                    }
                    if (sarf.numberGenderAr != "—" && sarf.numberGenderAr.isNotBlank()) {
                        SarfTagPill("العدد والنوع", sarf.numberGenderAr)
                    }
                    if (sarf.derivationAr != "—" && sarf.derivationAr.isNotBlank()) {
                        SarfTagPill("الاشتقاق", sarf.derivationAr)
                    }
                }
                if (sarf.notesAr.isNotBlank()) {
                    Text(
                        text = sarf.notesAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "لا يتوفر سجل صرفي موثّق لهذه الكلمة في القاعدة المحلية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SarfTagPill(label: String, value: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun UnavailableLinguisticCard(
    modeAr: String,
    modeEn: String,
    onImportPack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("linguistic_unavailable_notice")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = GoldPrimary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "بيانات $modeAr الموثّقة غير متوفرة لهذه الآية محلياً",
                        "Verified $modeEn is not yet available locally for this Ayah"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = L10n.pick(
                    lang,
                    "حفاظاً على الدقة العلمية للقرآن الكريم، لا يقوم التطبيق بتوليد أو تخمين الإعراب أو الصرف عشوائياً. يمكنك الاطلاع على التفسير الميسّر من التبويب المجاور، أو استيراد حزمة إعراب وصرف موثّقة بصيغة JSON للعمل دون إنترنت.",
                    "To preserve Quranic scholarly accuracy, NOOR never invents or guesses I'rab or Sarf. You can view Tafsir Al-Muyassar in the next tab, or import a verified local JSON linguistic pack for offline use."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onImportPack,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("import_linguistic_pack_btn")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(L10n.pick(lang, "استيراد حزمة إعراب وصرف محلية (JSON)", "Import Offline Linguistic Pack (JSON)"))
            }
        }
    }
}

/**
 * Dialog for configuring Mushaf Ayah Highlight Appearance (Color, Transparency, Animation)
 * AND managing the Exact 604-Page Glyph Coordinates DB (`ayahinfo_1024.db`).
 */
@Composable
fun MushafHighlightSettingsDialog(
    style: MushafHighlightStyle,
    coordStatus: MushafCoordinatePackStatus,
    currentPagePrecisionAr: String,
    currentPagePrecisionEn: String,
    onUpdateStyle: (MushafHighlightStyle) -> Unit,
    onDownloadGlyphDb: () -> Unit,
    onImportGlyphDb: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(L10n.pick(lang, "إعدادات التظليل وتفاعل المصحف", "Mushaf Highlight & Interaction Settings"))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = L10n.pick(lang, "لون تظليل الآية والكلمة:", "Highlight Color:"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MushafHighlightColor.entries.forEach { preset ->
                        val selected = style.colorPreset == preset
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onUpdateStyle(style.copy(colorPreset = preset)) }
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) preset.borderColor else Color.Gray.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("highlight_color_${preset.key}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(preset.ayahFillColor)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = L10n.pick(lang, preset.labelAr, preset.labelEn),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Transparency Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = L10n.pick(lang, "شفافية التظليل", "Highlight Opacity"),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "${(style.alpha * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = style.alpha,
                        onValueChange = { onUpdateStyle(style.copy(alpha = it)) },
                        valueRange = 0.15f..0.50f,
                        colors = SliderDefaults.colors(thumbColor = GoldPrimary, activeTrackColor = GoldPrimary)
                    )
                }

                // Pulse Animation Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = L10n.pick(lang, "نبض لطيف للآية المتلوّة", "Subtle Pulse Animation"),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = style.pulseAnimated,
                        onCheckedChange = { onUpdateStyle(style.copy(pulseAnimated = it)) }
                    )
                }

                HorizontalDivider()

                // Coordinate Precision & Exact 604-page Glyph DB Manager
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = L10n.pick(lang, "دقة إحداثيات المصحف الحالية:", "Current Page Coordinate Precision:"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = L10n.pick(lang, currentPagePrecisionAr, currentPagePrecisionEn),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (coordStatus.hasExactGlyphDb) SemanticSuccess else GoldPrimary
                    )
                    if (coordStatus.statusAr.isNotBlank()) {
                        Text(
                            text = L10n.pick(lang, coordStatus.statusAr, coordStatus.statusEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticSuccess
                        )
                    }
                    if (coordStatus.errorAr.isNotBlank()) {
                        Text(
                            text = L10n.pick(lang, coordStatus.errorAr, coordStatus.errorEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = onDownloadGlyphDb,
                        enabled = !coordStatus.isDownloading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            L10n.pick(
                                lang,
                                if (coordStatus.hasExactGlyphDb) "تحديث قاعدة إحداثيات المصحف (٦٠٤ ص)" else "تحميل إحداثيات الحروف الدقيقة (٦٠٤ ص)",
                                if (coordStatus.hasExactGlyphDb) "Refresh Exact Glyph DB (604p)" else "Download Exact Glyph DB (604p)"
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = onImportGlyphDb,
                        enabled = !coordStatus.isDownloading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "استيراد ملف ayahinfo_1024.db محلياً", "Import Local ayahinfo_1024.db / ZIP"))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "تم", "Done"))
            }
        }
    )
}

/**
 * Dialog allowing the user to continuously repeat an exact Ayah range (From Ayah -> To Ayah)
 * directly from the Mushaf long-press contextual menu.
 */
@Composable
fun MushafRepeatRangeDialog(
    surahNumber: Int,
    initialFromAyah: Int,
    onConfirmRange: (fromAyah: Int, toAyah: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val surah = remember(surahNumber) { SurahCatalog.findSurah(surahNumber) }
    val maxAyah = surah.verseCount.coerceAtLeast(1)
    var fromText by remember(initialFromAyah) { mutableStateOf(initialFromAyah.coerceIn(1, maxAyah).toString()) }
    var toText by remember(initialFromAyah, maxAyah) {
        mutableStateOf((initialFromAyah + 2).coerceAtMost(maxAyah).toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                L10n.pick(
                    lang,
                    "تكرار نطاق آيات · سورة ${surah.nameAr}",
                    "Repeat Ayah Range · ${surah.nameEn}"
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = L10n.pick(
                        lang,
                        "سيتم تلاوة وتكرار الآيات المختارة تلقائياً مع تظليل كل آية متلوّة.",
                        "Selected Ayahs will loop continuously with live Ayah highlighting."
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fromText,
                        onValueChange = { fromText = it.filter(Char::isDigit).take(3) },
                        label = { Text(L10n.pick(lang, "من آية (1-$maxAyah)", "From (1-$maxAyah)")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = toText,
                        onValueChange = { toText = it.filter(Char::isDigit).take(3) },
                        label = { Text(L10n.pick(lang, "إلى آية (1-$maxAyah)", "To (1-$maxAyah)")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val f = (fromText.toIntOrNull() ?: initialFromAyah).coerceIn(1, maxAyah)
                    val t = (toText.toIntOrNull() ?: f).coerceIn(f, maxAyah)
                    onConfirmRange(f, t)
                }
            ) {
                Text(L10n.pick(lang, "بدء التكرار", "Start Loop"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إلغاء", "Cancel"))
            }
        }
    )
}

/**
 * Ornamental Golden Verse Calligraphy Card Studio ("بطاقة آية ذهبية") triggered from any
 * long-pressed Ayah in the Madinah Mushaf. Displays the exact immutable Uthmani text in an
 * illuminated calligraphy frame with 3 sacred visual themes and instant copy/share actions.
 */
@Composable
fun MushafGoldenVerseCardDialog(
    surahNumber: Int,
    ayahNumber: Int,
    pageNumber: Int,
    ayahTextUthmani: String,
    onCopyFormatted: () -> Unit,
    onShareFormatted: () -> Unit,
    onShareAsImage: ((themeIndex: Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val surah = remember(surahNumber) { SurahCatalog.findSurah(surahNumber) }
    var presetIndex by remember { mutableIntStateOf(0) } // 0: Emerald, 1: Parchment, 2: Midnight, 3: Fajr Rose
    val sheenTransition = rememberInfiniteTransition(label = "golden_card_sheen")
    val sheenPos by sheenTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "golden_card_sheen_pos"
    )

    val bgBrush = when (presetIndex) {
        1 -> Brush.verticalGradient(listOf(Color(0xFFFAF0CA), Color(0xFFEBD9AD)))
        2 -> Brush.verticalGradient(listOf(Color(0xFF09131D), Color(0xFF102436)))
        3 -> Brush.verticalGradient(listOf(Color(0xFF2D1B38), Color(0xFF5C3048), Color(0xFFBC7660)))
        else -> Brush.verticalGradient(listOf(EmeraldDeep, EmeraldForest, Color(0xFF07231A)))
    }
    val cardInk = if (presetIndex == 1) Color(0xFF1E1912) else Color.White
    val accentCol = when (presetIndex) {
        1 -> Color(0xFF8C6214)
        3 -> Color(0xFFFFE2AE)
        else -> GoldBright
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("mushaf_golden_verse_card_dialog"),
        title = {
            Text(
                text = L10n.pick(lang, "استوديو بطاقة الآية الفاخرة", "Luxury Ayah Card Studio"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val styles = listOf(
                        0 to L10n.pick(lang, "زمردي", "Emerald"),
                        1 to L10n.pick(lang, "أثري", "Parchment"),
                        2 to L10n.pick(lang, "ليلي", "Night"),
                        3 to L10n.pick(lang, "فجر", "Fajr")
                    )
                    styles.forEach { (idx, label) ->
                        val picked = presetIndex == idx
                        Surface(
                            onClick = { presetIndex = idx },
                            shape = RoundedCornerShape(12.dp),
                            color = if (picked) EmeraldPrimary else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (picked) GoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("golden_card_style_$idx")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (picked) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Illuminated Verse Calligraphy Frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(bgBrush)
                        .border(1.8.dp, accentCol.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val beamX = size.width * sheenPos
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    accentCol.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                start = Offset(beamX - size.width * 0.28f, 0f),
                                end = Offset(beamX + size.width * 0.28f, size.height)
                            )
                        )
                        // Subtle twinkling stars on Night / Fajr themes
                        if (presetIndex == 2 || presetIndex == 3) {
                            listOf(0.14f to 0.18f, 0.84f to 0.16f, 0.18f to 0.82f, 0.86f to 0.78f, 0.50f to 0.12f).forEachIndexed { idx, (sx, sy) ->
                                drawCircle(
                                    color = Color(0xFFFFF8E1).copy(alpha = if (idx % 2 == 0) 0.55f else 0.30f),
                                    radius = (if (idx % 2 == 0) 2.4.dp else 1.5.dp).toPx(),
                                    center = Offset(size.width * sx, size.height * sy)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicRosetteOrnament(size = 22.dp, tint = accentCol)
                            Text(
                                text = L10n.pick(lang, "سورة ${surah.nameAr}", surah.nameEn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentCol
                            )
                            IslamicRosetteOrnament(size = 22.dp, tint = accentCol)
                        }

                        Text(
                            text = if (ayahTextUthmani.isNotBlank()) {
                                "﴿ $ayahTextUthmani ﴾"
                            } else {
                                L10n.pick(lang, "الآية $ayahNumber — صفحة $pageNumber", "Ayah $ayahNumber — p.$pageNumber")
                            },
                            fontFamily = AmiriFontFamily,
                            fontSize = 20.sp,
                            lineHeight = 36.sp,
                            color = cardInk,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accentCol.copy(alpha = 0.14f),
                            border = BorderStroke(0.9.dp, accentCol.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "الآية $ayahNumber · صفحة $pageNumber",
                                    "Ayah $ayahNumber · Page $pageNumber"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentCol,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onCopyFormatted,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("golden_card_copy_btn")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(L10n.pick(lang, "نسخ", "Copy"))
                }
                Button(
                    onClick = {
                        if (onShareAsImage != null) {
                            onShareAsImage(presetIndex)
                        } else {
                            onShareFormatted()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("golden_card_share_btn")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (onShareAsImage != null) L10n.pick(lang, "مشاركة صورة", "Share Image")
                        else L10n.pick(lang, "مشاركة", "Share")
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(L10n.pick(lang, "إغلاق", "Close"))
            }
        }
    )
}

