package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlin.math.roundToInt

/**
 * Tactile 604-page gilded fore-edge thumb-riffle scrubber hugging the outer paper edge.
 * - Shows 30 delicate carved Juz thumb-index notches along the vertical paper stack.
 * - Displays warm golden patina ticks strictly on pages you've genuinely read.
 * - Dragging riffs smoothly through all 604 pages with subtle haptic & paper-whisper ticks
 *   and a classic ivory callout previewing Surah, page, sheet face, and Juz before releasing.
 */
@Composable
internal fun MushafForeEdgeThumbRiffle(
    currentPageNumber: Int,
    isDarkPaper: Boolean,
    paperSoundEnabled: Boolean,
    onJumpToPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val patinaRevision by MushafReadingPatinaStore.revision.collectAsState()

    var trackHeightPx by remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf((currentPageNumber - 1) / 603f) }
    var previewPage by remember { mutableIntStateOf(currentPageNumber.coerceIn(1, 604)) }
    var lastHapticJuz by remember { mutableIntStateOf(MadinahMushafPageCatalog.pageMeta(currentPageNumber).juzNumber) }
    var lastHapticBucket by remember { mutableIntStateOf(currentPageNumber / 6) }

    val activeFraction = if (isDragging) dragFraction else ((currentPageNumber.coerceIn(1, 604) - 1) / 603f)
    val previewMeta = remember(previewPage) { MadinahMushafPageCatalog.pageMeta(previewPage) }
    val previewSheet = (previewPage + 1) / 2
    val previewFaceAr = if (previewMeta.isRightPage) "وجه (يمين)" else "ظهر (يسار)"

    // Approximate starting pages for the 30 Juz index notches on the gilded fore-edge
    val juzMarks = remember {
        val list = ArrayList<Float>(30)
        for (j in 0 until 30) {
            list.add(((j * 20f) + 1f).coerceIn(1f, 604f) / 604f)
        }
        list
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(top = 84.dp, bottom = 54.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            // Soft floating fanned-paper preview card hovering right beside the thumb while riffling
            AnimatedVisibility(
                visible = isDragging,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 42.dp)
                    .offset {
                        val y = (activeFraction * (trackHeightPx - 80)).coerceIn(0f, (trackHeightPx - 80).coerceAtLeast(0).toFloat())
                        IntOffset(0, y.roundToInt())
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDarkPaper) Color(0xEE10241D) else Color(0xF6FAF4E6),
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, if (isDarkPaper) GoldPrimary.copy(alpha = 0.65f) else Color(0xFFCBB286)),
                    modifier = Modifier.testTag("mushaf_riffle_preview_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "سورة ${previewMeta.primarySurahNameAr}",
                            fontFamily = AmiriFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkPaper) GoldBright else EmeraldDeep
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الجزء ${previewMeta.juzNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDarkPaper) Color(0xFFD8D0BE) else Color(0xFF6B5842),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "·",
                                color = GoldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ص $previewPage",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDarkPaper) Color.White else Color(0xFF2B2117)
                            )
                        }
                        Text(
                            text = "ورقة $previewSheet · $previewFaceAr",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (isDarkPaper) GoldBright.copy(alpha = 0.8f) else Color(0xFF7D6547)
                        )
                    }
                }
            }

            // Physical stacked-paper gilded thumb rail (48dp touch zone, slender visual edge)
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .fillMaxHeight()
                    .onSizeChanged { trackHeightPx = it.height.coerceAtLeast(1) }
                    .pointerInput(paperSoundEnabled) {
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val frac = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                dragFraction = frac
                                val p = (1 + (frac * 603f).roundToInt()).coerceIn(1, 604)
                                previewPage = p
                                lastHapticJuz = MadinahMushafPageCatalog.pageMeta(p).juzNumber
                                lastHapticBucket = p / 6
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                val frac = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                dragFraction = frac
                                val p = (1 + (frac * 603f).roundToInt()).coerceIn(1, 604)
                                previewPage = p
                                val meta = MadinahMushafPageCatalog.pageMeta(p)
                                val bucket = p / 6
                                if (meta.juzNumber != lastHapticJuz) {
                                    lastHapticJuz = meta.juzNumber
                                    lastHapticBucket = bucket
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    MushafPaperSoundEngine.playRiffleTick(paperSoundEnabled)
                                } else if (bucket != lastHapticBucket) {
                                    lastHapticBucket = bucket
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    MushafPaperSoundEngine.playRiffleTick(paperSoundEnabled)
                                }
                            },
                            onDragEnd = {
                                val target = previewPage.coerceIn(1, 604)
                                isDragging = false
                                onJumpToPage(target)
                                MushafPaperSoundEngine.playPageTurnWhisper(paperSoundEnabled)
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        )
                    }
                    .testTag("mushaf_fore_edge_thumb_riffle"),
                contentAlignment = Alignment.CenterEnd
            ) {
                // Visual stacked-edge track with 30 gold Juz notches + real reading patina ticks
                Canvas(
                    modifier = Modifier
                        .width(if (isDragging) 14.dp else 7.dp)
                        .fillMaxHeight()
                        .padding(end = 1.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    // Read revision so Canvas updates live as you linger on pages
                    val revCheck = patinaRevision
                    val baseBg = if (isDarkPaper) Color(0x55122620) else Color(0x66E4D5BC)
                    val borderCol = if (isDarkPaper) Color(0x66C7A35D) else Color(0x889B8159)

                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, baseBg, borderCol)
                        ),
                        topLeft = Offset.Zero,
                        size = Size(w, h)
                    )

                    // 1. Real golden reading patina glow marks inside the 604-page edge stack
                    if (revCheck >= 0) {
                        val step = 4
                        for (p in 1..604 step step) {
                            var peak = 0f
                            for (q in p..(p + step - 1).coerceAtMost(604)) {
                                val wVal = MushafReadingPatinaStore.pageWarmth(q)
                                if (wVal > peak) peak = wVal
                            }
                            if (peak > 0.04f) {
                                val y = ((p - 1) / 603f) * h
                                drawLine(
                                    color = Color(0xFFD99A3B).copy(alpha = (0.28f + peak * 0.62f).coerceIn(0f, 0.90f)),
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 2.2.dp.toPx()
                                )
                            }
                        }
                    }

                    // 2. 30 carved gilded Juz index notches along the side paper edge
                    juzMarks.forEachIndexed { idx, frac ->
                        val ny = frac * h
                        val notchAlpha = if (isDragging) 0.72f else if (idx % 5 == 0) 0.55f else 0.25f
                        drawLine(
                            color = (if (isDarkPaper) GoldBright else Color(0xFF7B5C2E)).copy(alpha = notchAlpha),
                            start = Offset(w * 0.25f, ny),
                            end = Offset(w, ny),
                            strokeWidth = if (idx % 5 == 0) 1.4.dp.toPx() else 0.75.dp.toPx()
                        )
                    }

                    // 3. Crisp current-page ribbon indicator pin gliding smoothly under the thumb
                    val pinY = activeFraction * h
                    drawRect(
                        color = if (isDragging) Color(0xFF882635) else Color(0xFF6B1B28).copy(alpha = 0.85f),
                        topLeft = Offset(0f, (pinY - 5.dp.toPx()).coerceAtLeast(0f)),
                        size = Size(w, 10.dp.toPx())
                    )
                    drawLine(
                        color = GoldBright,
                        start = Offset(0f, pinY),
                        end = Offset(w, pinY),
                        strokeWidth = 1.25.dp.toPx()
                    )
                }
            }
        }
    }
}
