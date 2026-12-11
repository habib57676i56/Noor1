package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.LiveRecitationState
import com.example.audio.LiveRecitationStatus
import com.example.audio.RecitationRecordingState
import com.example.audio.RecordingPlaybackState
import com.example.data.local.catalog.SurahCatalog
import com.example.data.quran.MushafCoordinateTransform
import com.example.data.quran.MushafPageLayout
import com.example.domain.quran.MushafBlankMaskMode
import com.example.domain.quran.MushafHifzPageNote
import com.example.domain.quran.MushafHifzPageRecord
import com.example.domain.quran.MushafHifzSessionRecord
import com.example.domain.quran.MushafHifzVaultSecuritySummary
import com.example.domain.quran.MushafWordSlot
import com.example.domain.quran.MushafWordSlotStatus
import com.example.domain.quran.ProgressiveRecitationState
import com.example.domain.quran.ProgressiveSessionReport
import com.example.domain.quran.WordTasmiaStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess

/**
 * Pixel-locked word-level blanks & live Tasmee kinetic overlay drawn directly over the
 * untouched basic printed Madinah Mushaf page bitmap.
 *
 * Supports both:
 * 1) Non-blocking Open Blanks (`OPEN_TRACK_SLOT` / open `CURSOR_TARGET`) so words stay 100% readable
 *    while guiding word-by-word memorization and live voice Tasmee ("ما تسكر وما تخفي المهم").
 * 2) Selective Smart Gaps / Progressive Hide keeping Ayah starters, landmark words, headers, and
 *    end medallions unobstructed.
 */
@Composable
fun MadinahMushafHifzBlankOverlay(
    wordSlots: List<MushafWordSlot>,
    layout: MushafPageLayout?,
    imageWidth: Int,
    imageHeight: Int,
    nightMode: Boolean,
    paperTintColor: Color,
    modifier: Modifier = Modifier
) {
    if (wordSlots.isEmpty() || layout == null || imageWidth <= 0 || imageHeight <= 0) return

    val hasCursorTarget = remember(wordSlots) {
        wordSlots.any { it.status == MushafWordSlotStatus.CURSOR_TARGET }
    }
    val cursorPulse = if (hasCursorTarget) {
        val transition = rememberInfiniteTransition(label = "mushaf_hifz_cursor_pulse")
        transition.animateFloat(
            initialValue = 0.52f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mushaf_hifz_cursor_alpha"
        ).value
    } else {
        1f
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

    val veilBaseColor = remember(nightMode, paperTintColor) {
        if (nightMode) {
            Color(0xFF122C22)
        } else {
            Color(
                red = (paperTintColor.red * 0.90f).coerceIn(0f, 1f),
                green = (paperTintColor.green * 0.88f).coerceIn(0f, 1f),
                blue = (paperTintColor.blue * 0.80f).coerceIn(0f, 1f),
                alpha = 0.94f
            )
        }
    }
    val cursorVeilColor = if (nightMode) Color(0xFF1B3E30) else Color(0xFFF3E2AF)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .testTag("madinah_mushaf_hifz_blank_overlay")
    ) {
        val fitted = fittedRect ?: MushafCoordinateTransform.computeFittedImageRect(
            containerWidth = size.width,
            containerHeight = size.height,
            imageWidth = imageWidth.toFloat(),
            imageHeight = imageHeight.toFloat()
        )
        val radius = (fitted.width * 0.0055f).coerceIn(3f, 7f)
        val strokePx = (fitted.width * 0.0018f).coerceIn(1.2f, 2.6f)

        for (slot in wordSlots) {
            if (slot.status == MushafWordSlotStatus.VISIBLE) continue
            val px = MushafCoordinateTransform.normalizedRectToFittedRect(slot.bounds, fitted)
            if (px.width <= 1.5f || px.height <= 1.5f) continue

            val padX = (px.width * 0.04f).coerceIn(1f, 3f)
            val padY = (px.height * 0.04f).coerceIn(0.8f, 2.5f)
            val boxLeft = (px.left - padX).coerceAtLeast(fitted.left)
            val boxTop = (px.top - padY).coerceAtLeast(fitted.top)
            val boxW = (px.width + padX * 2f).coerceAtLeast(4f)
            val boxH = (px.height + padY * 2f).coerceAtLeast(4f)
            val topLeft = Offset(boxLeft, boxTop)
            val boxSize = Size(boxW, boxH)
            val corner = CornerRadius(radius, radius)

            when (slot.status) {
                MushafWordSlotStatus.OPEN_TRACK_SLOT -> {
                    // Transparent over the sacred Madinah ink; subtle golden slot underline guide underneath
                    val lineY = boxTop + boxH - (strokePx * 0.5f)
                    drawLine(
                        color = if (nightMode) GoldBright.copy(alpha = 0.45f) else GoldPrimary.copy(alpha = 0.55f),
                        start = Offset(boxLeft + 2f, lineY),
                        end = Offset(boxLeft + boxW - 2f, lineY),
                        strokeWidth = strokePx * 0.9f,
                        pathEffect = dashEffect
                    )
                }

                MushafWordSlotStatus.VEILED_BLANK -> {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                veilBaseColor.copy(alpha = 0.94f),
                                veilBaseColor.copy(alpha = 0.90f)
                            )
                        ),
                        topLeft = topLeft,
                        size = boxSize,
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = if (nightMode) GoldBright.copy(alpha = 0.36f) else GoldPrimary.copy(alpha = 0.48f),
                        topLeft = topLeft,
                        size = boxSize,
                        cornerRadius = corner,
                        style = Stroke(width = strokePx * 0.8f)
                    )
                    val midY = boxTop + boxH * 0.56f
                    val insetX = (boxW * 0.22f).coerceAtMost(10f)
                    if (boxW > insetX * 2f + 4f) {
                        drawLine(
                            color = if (nightMode) GoldBright.copy(alpha = 0.44f) else EmeraldDeep.copy(alpha = 0.28f),
                            start = Offset(boxLeft + insetX, midY),
                            end = Offset(boxLeft + boxW - insetX, midY),
                            strokeWidth = strokePx * 0.9f
                        )
                    }
                }

                MushafWordSlotStatus.CURSOR_TARGET -> {
                    if (slot.isNonBlockingMode) {
                        // Luminous transparent gold focus frame around the printed Madinah word
                        drawRoundRect(
                            color = GoldBright.copy(alpha = if (nightMode) 0.20f else 0.14f),
                            topLeft = topLeft,
                            size = boxSize,
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = GoldBright.copy(alpha = cursorPulse),
                            topLeft = topLeft,
                            size = boxSize,
                            cornerRadius = corner,
                            style = Stroke(width = strokePx * 1.45f)
                        )
                    } else {
                        drawRoundRect(
                            color = cursorVeilColor.copy(alpha = 0.93f),
                            topLeft = topLeft,
                            size = boxSize,
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = GoldBright.copy(alpha = cursorPulse),
                            topLeft = topLeft,
                            size = boxSize,
                            cornerRadius = corner,
                            style = Stroke(width = strokePx * 1.45f)
                        )
                        val dotY = boxTop + boxH * 0.52f
                        val dotX = boxLeft + boxW * 0.5f
                        drawCircle(
                            color = if (nightMode) GoldBright else EmeraldPrimary,
                            radius = (boxH * 0.14f).coerceIn(2.5f, 4.5f),
                            center = Offset(dotX, dotY),
                            alpha = cursorPulse
                        )
                    }
                }

                MushafWordSlotStatus.REVEALED_CORRECT -> {
                    drawRoundRect(
                        color = SemanticSuccess.copy(alpha = if (nightMode) 0.22f else 0.14f),
                        topLeft = topLeft,
                        size = boxSize,
                        cornerRadius = corner
                    )
                    val lineY = boxTop + boxH - strokePx
                    drawLine(
                        color = SemanticSuccess.copy(alpha = 0.80f),
                        start = Offset(boxLeft + 2f, lineY),
                        end = Offset(boxLeft + boxW - 2f, lineY),
                        strokeWidth = strokePx
                    )
                }

                MushafWordSlotStatus.REVEALED_HINT -> {
                    drawRoundRect(
                        color = GoldPrimary.copy(alpha = if (nightMode) 0.24f else 0.18f),
                        topLeft = topLeft,
                        size = boxSize,
                        cornerRadius = corner
                    )
                    val lineY = boxTop + boxH - strokePx
                    drawLine(
                        color = GoldPrimary.copy(alpha = 0.85f),
                        start = Offset(boxLeft + 2f, lineY),
                        end = Offset(boxLeft + boxW - 2f, lineY),
                        strokeWidth = strokePx,
                        pathEffect = dashEffect
                    )
                }

                MushafWordSlotStatus.MISTAKE_ALERT -> {
                    drawRoundRect(
                        color = SemanticError.copy(alpha = if (nightMode) 0.28f else 0.18f),
                        topLeft = topLeft,
                        size = boxSize,
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = SemanticError.copy(alpha = 0.88f),
                        topLeft = topLeft,
                        size = boxSize,
                        cornerRadius = corner,
                        style = Stroke(width = strokePx * 1.15f)
                    )
                }

                MushafWordSlotStatus.VISIBLE -> Unit
            }
        }
    }
}

/**
 * Compact docked Hifz & Live Voice Tasmee HUD inside the 604-page Pictured Madinah Mushaf.
 * Lets the user keep the basic Madinah Mushaf script fully open (`OPEN_BLANKS`) or switch to
 * safe Smart Gaps / Progressive Hide, recite via live Arabic STT, record real M4A audio,
 * and store HKDF-authenticated private Hifz margin notes per page!
 */
@Composable
fun MadinahMushafHifzHud(
    pageNumber: Int,
    maskMode: MushafBlankMaskMode,
    progressiveState: ProgressiveRecitationState,
    liveState: LiveRecitationState,
    recState: RecitationRecordingState,
    playbackState: RecordingPlaybackState,
    latestRecordingPath: String?,
    latestRecordingLabel: String,
    mistakeSoundEnabled: Boolean,
    masteredRecord: MushafHifzPageRecord?,
    masteredPagesCount: Int,
    revealedInMaskCount: Int,
    totalVeilableCount: Int,
    isLoadingVerses: Boolean,
    onSelectMode: (MushafBlankMaskMode) -> Unit,
    onToggleLiveMic: () -> Unit,
    onToggleRecord: () -> Unit,
    onPlayLatestRecording: () -> Unit,
    onHintOneWord: () -> Unit,
    onToggleMistakeSound: () -> Unit,
    onResetSession: () -> Unit,
    onClose: () -> Unit,
    pageNote: MushafHifzPageNote? = null,
    onOpenPageNoteDialog: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isLiveMicOpen = liveState.isActive ||
        liveState.isContinuousSessionActive ||
        liveState.status == LiveRecitationStatus.PAUSED
    val evaluatedCount = progressiveState.correctCount + progressiveState.mistakeCount + progressiveState.skippedCount
    val liveAccuracyPct = if (evaluatedCount > 0) {
        ((progressiveState.correctCount.toFloat() / evaluatedCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
    } else null

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .navigationBarsPadding()
                .testTag("madinah_mushaf_hifz_hud"),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF50B2019),
            shadowElevation = 14.dp,
            border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.60f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header row: Title, Encrypted Mastery Shield / Live Accuracy badge, Note, Reset, Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "المصحف المدني · ص $pageNumber",
                                        "Madani Mushaf · p.$pageNumber"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val badgeAccuracy = liveAccuracyPct ?: masteredRecord?.takeIf { it.integrityVerified }?.bestAccuracyPercent
                                if (badgeAccuracy != null) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = SemanticSuccess.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, SemanticSuccess.copy(alpha = 0.6f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VerifiedUser,
                                                contentDescription = null,
                                                tint = GoldBright,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "$badgeAccuracy%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                            val shownProgress = if (
                                (maskMode == MushafBlankMaskMode.PROGRESSIVE_WORDS || maskMode == MushafBlankMaskMode.OPEN_BLANKS) &&
                                progressiveState.totalWords > 0
                            ) {
                                "${progressiveState.revealedCount}/${progressiveState.totalWords}"
                            } else {
                                "$revealedInMaskCount/${totalVeilableCount.coerceAtLeast(progressiveState.totalWords)}"
                            }
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "الكلمات: $shownProgress · أخطاء: ${progressiveState.mistakeCount} · متقنة: $masteredPagesCount",
                                    "Words: $shownProgress · Mistakes: ${progressiveState.mistakeCount} · Mastered: $masteredPagesCount"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFC2D7CE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (onOpenPageNoteDialog != null) {
                        IconButton(
                            onClick = onOpenPageNoteDialog,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("mushaf_hifz_note_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = L10n.pick(lang, "ملاحظة حفظ مشفّرة للصفحة", "Encrypted Page Note"),
                                tint = if (pageNote != null && pageNote.integrityVerified) GoldBright else Color(0xFFC2D7CE)
                            )
                        }
                    }

                    IconButton(
                        onClick = onResetSession,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("mushaf_hifz_reset_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = L10n.pick(lang, "إعادة التسميع", "Reset"),
                            tint = GoldBright
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("mushaf_hifz_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = L10n.pick(lang, "إغلاق وضع التسميع", "Exit Hifz Mode"),
                            tint = Color.White
                        )
                    }
                }

                // Encrypted note preview chip when saved on this Madani page
                if (pageNote != null && pageNote.noteText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldPrimary.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (pageNote.integrityVerified) GoldPrimary.copy(alpha = 0.5f) else SemanticError.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = onOpenPageNoteDialog != null) { onOpenPageNoteDialog?.invoke() }
                            .testTag("mushaf_hifz_note_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (pageNote.integrityVerified) GoldBright else SemanticError,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (pageNote.integrityVerified) {
                                    pageNote.noteText
                                } else {
                                    L10n.pick(lang, "تحذير: تم تعديل الملاحظة خارجياً", "Warning: note integrity check failed")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Mode Switcher Row: Open Blanks (never obscures!) | Smart Gaps | Hide Page | Word-by-Word
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MushafHifzModeChip(
                        label = L10n.pick(lang, "فراغات مفتوحة", "Open Blanks"),
                        selected = maskMode == MushafBlankMaskMode.OPEN_BLANKS,
                        testTag = "mushaf_hifz_mode_open",
                        onClick = { onSelectMode(MushafBlankMaskMode.OPEN_BLANKS) }
                    )
                    MushafHifzModeChip(
                        label = L10n.pick(lang, "فراغات ذكية", "Smart Blanks"),
                        selected = maskMode == MushafBlankMaskMode.SMART_GAPS,
                        testTag = "mushaf_hifz_mode_gaps",
                        onClick = { onSelectMode(MushafBlankMaskMode.SMART_GAPS) }
                    )
                    MushafHifzModeChip(
                        label = L10n.pick(lang, "إخفاء متدرج", "Hide Page"),
                        selected = maskMode == MushafBlankMaskMode.HIDE_ALL_WORDS,
                        testTag = "mushaf_hifz_mode_hide",
                        onClick = { onSelectMode(MushafBlankMaskMode.HIDE_ALL_WORDS) }
                    )
                    MushafHifzModeChip(
                        label = L10n.pick(lang, "كلمة بكلمة", "Word-by-Word"),
                        selected = maskMode == MushafBlankMaskMode.PROGRESSIVE_WORDS,
                        testTag = "mushaf_hifz_mode_progressive",
                        onClick = { onSelectMode(MushafBlankMaskMode.PROGRESSIVE_WORDS) }
                    )
                }

                // Live status / mistake / recording meter strip
                if (isLoadingVerses) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = GoldBright
                    )
                } else if (recState.isRecordingOrPaused) {
                    val sec = recState.elapsedMs / 1000
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "جارٍ تسجيل صوتك للمصحف: %02d:%02d".format(sec / 60, sec % 60),
                                "Recording Mushaf recitation: %02d:%02d".format(sec / 60, sec % 60)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFF8A80),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { recState.amplitudeNormalized },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = SemanticError
                    )
                } else if (progressiveState.isMistakeActive) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SemanticError.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, SemanticError.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mushaf_hifz_mistake_banner")
                    ) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "تنبيه (آية ${progressiveState.lastMistakeAyah}): قلت «${progressiveState.lastMistakeSpoken}» — صحّح الكلمة أو اضغط تلميح",
                                "Correction (Ayah ${progressiveState.lastMistakeAyah}): heard \"${progressiveState.lastMistakeSpoken}\""
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFD6D6),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (isLiveMicOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val preview = liveState.effectiveTranscript.takeLast(65)
                        Text(
                            text = if (preview.isBlank()) {
                                L10n.pick(
                                    lang,
                                    "ابدأ التسميع بصوتك الآن — التتبع يضيء كل كلمة على المصحف المدني",
                                    "Start reciting aloud — highlighting tracks directly on the Madani page"
                                )
                            } else {
                                "«...$preview»"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { liveState.rmsLevel.coerceIn(0.10f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = GoldBright
                        )
                    }
                } else {
                    Text(
                        text = if (maskMode == MushafBlankMaskMode.OPEN_BLANKS) {
                            L10n.pick(
                                lang,
                                "كلمات المصحف المدني ظاهرة بالكامل مع مؤشرات التسميع؛ المس أي كلمة لتجاوزها أو ابدأ الميكروفون.",
                                "Madani script stays clearly open with word tracking; tap any word or start voice Tasmee."
                            )
                        } else {
                            L10n.pick(
                                lang,
                                "اضغط أي فراغ على صفحة المصحف لكشفه مع بقاء المهم ظاهراً، أو ابدأ التسميع الصوتي.",
                                "Tap any blank to peek while landmarks remain clear, or start voice Tasmee."
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB0CCC1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Bottom Controls Row (all >= 48dp accessible touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1) Live Voice Tasmee (Arabic STT directly driving Madani page words)
                    Button(
                        onClick = onToggleLiveMic,
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_hifz_mic_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLiveMicOpen) GoldBright else EmeraldPrimary,
                            contentColor = if (isLiveMicOpen) EmeraldDeep else Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiveMicOpen) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isLiveMicOpen) {
                                L10n.pick(lang, "إنهاء التسميع", "Stop")
                            } else {
                                L10n.pick(lang, "تسميع صوتي", "Recite")
                            },
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 2) Record Real M4A Audio on Madani Page
                    OutlinedButton(
                        onClick = onToggleRecord,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_hifz_rec_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (recState.isRecordingOrPaused) SemanticError else GoldPrimary.copy(alpha = 0.55f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (recState.isRecordingOrPaused) SemanticError.copy(alpha = 0.22f) else Color.Transparent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (recState.isRecordingOrPaused) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                            contentDescription = null,
                            tint = if (recState.isRecordingOrPaused) Color.White else SemanticError,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (recState.isRecordingOrPaused) {
                                L10n.pick(lang, "حفظ", "Save")
                            } else {
                                L10n.pick(lang, "تسجيل", "Record")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }

                    // 3) Play Latest Recording (if available)
                    if (!latestRecordingPath.isNullOrBlank()) {
                        val isPlayingLatest = playbackState.isPlaying && playbackState.playingFilePath == latestRecordingPath
                        IconButton(
                            onClick = onPlayLatestRecording,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(GoldPrimary.copy(alpha = 0.16f))
                                .testTag("mushaf_hifz_play_rec_btn")
                        ) {
                            Icon(
                                imageVector = if (isPlayingLatest) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = latestRecordingLabel,
                                tint = GoldBright
                            )
                        }
                    }

                    // 4) Reveal / Advance 1 Word Hint
                    IconButton(
                        onClick = onHintOneWord,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .testTag("mushaf_hifz_hint_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = L10n.pick(lang, "تلميح كلمة", "Hint 1 Word"),
                            tint = GoldBright
                        )
                    }

                    // 5) Mistake Beep Toggle
                    IconButton(
                        onClick = onToggleMistakeSound,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("mushaf_hifz_sound_btn")
                    ) {
                        Icon(
                            imageVector = if (mistakeSoundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = L10n.pick(lang, "صوت التنبيه", "Mistake Beep"),
                            tint = if (mistakeSoundEnabled) Color.White else Color.Gray
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafHifzModeChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) GoldPrimary else Color.White.copy(alpha = 0.09f),
        border = BorderStroke(
            1.dp,
            if (selected) GoldBright else Color.White.copy(alpha = 0.22f)
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) EmeraldDeep else Color.White,
                maxLines = 1
            )
        }
    }
}

/**
 * Dialog for saving/reading an AES-256-GCM + HKDF-HMAC authenticated personal Hifz reminder
 * pinned to the current Madinah Mushaf page.
 */
@Composable
fun MadinahMushafEncryptedNoteDialog(
    pageNumber: Int,
    existingNote: MushafHifzPageNote?,
    onSaveNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var text by remember(pageNumber, existingNote?.noteText) {
        mutableStateOf(existingNote?.noteText.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = GoldPrimary)
                Text(
                    text = L10n.pick(
                        lang,
                        "ملاحظة حفظ مشفّرة · ص $pageNumber",
                        "Encrypted Hifz Note · p.$pageNumber"
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = L10n.pick(
                        lang,
                        "تُحفظ الملاحظة بتشفير AES-256-GCM وتوقيع HMAC الخاص بالصفحة.",
                        "Sealed with AES-256-GCM & RFC-5869 HKDF HMAC for this page."
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = {
                        Text(L10n.pick(lang, "ملاحظة المتشابهات أو التنبيه...", "Mutashabihat or Hifz reminder..."))
                    },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mushaf_hifz_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveNote(text) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                modifier = Modifier.testTag("mushaf_hifz_note_save_btn")
            ) {
                Text(L10n.pick(lang, "حفظ مشفّر", "Save Encrypted"))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (existingNote != null) {
                    TextButton(
                        onClick = { onSaveNote("") },
                        modifier = Modifier.testTag("mushaf_hifz_note_clear_btn")
                    ) {
                        Text(L10n.pick(lang, "مسح", "Delete"), color = SemanticError)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        }
    )
}

/**
 * Encrypted Post-Tasmee Evaluation Dialog displayed directly over the Pictured Madinah Mushaf
 * showing Shatibiyyah accuracy, word-by-word mistakes, and HKDF mastery seal confirmation.
 */
@Composable
fun MadinahMushafHifzReportDialog(
    pageNumber: Int,
    report: ProgressiveSessionReport,
    isMasteryRecorded: Boolean,
    onRetryMistakeAyah: (surah: Int, ayah: Int) -> Unit,
    onResetAndRepeat: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val scoreColor = when {
        report.accuracyPercent >= 88 -> SemanticSuccess
        report.accuracyPercent >= 70 -> GoldPrimary
        else -> SemanticError
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                modifier = Modifier.testTag("mushaf_hifz_report_done_btn")
            ) {
                Text(L10n.pick(lang, "متابعة على المصحف", "Back to Mushaf"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onResetAndRepeat,
                modifier = Modifier.testTag("mushaf_hifz_report_retry_btn")
            ) {
                Text(L10n.pick(lang, "إعادة الاختبار", "Retry Page"))
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = GoldPrimary
                )
                Text(
                    text = L10n.pick(
                        lang,
                        "نتيجة تسميع صفحة $pageNumber",
                        "Page $pageNumber Tasmee Result"
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .testTag("mushaf_hifz_report_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scoreColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = L10n.pick(lang, report.gradeAr, report.gradeEn),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scoreColor
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "صحيح: ${report.correctCount} · أخطاء: ${report.mistakeCount} · متجاوز: ${report.skippedCount} · تلميح: ${report.hintCount}",
                                        "Correct: ${report.correctCount} · Mistakes: ${report.mistakeCount} · Skipped: ${report.skippedCount}"
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                text = "${report.accuracyPercent}%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = scoreColor
                            )
                        }
                    }
                }

                if (isMasteryRecorded) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimary.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.50f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SemanticSuccess)
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "تم حفظ إتقان هذه الصفحة وتوثيقه بتوقيع HMAC مشفّر.",
                                        "Page mastery sealed in encrypted HKDF vault."
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (report.mistakes.isEmpty()) {
                    item {
                        Text(
                            text = L10n.pick(
                                lang,
                                "ما شاء الله! لا توجد أخطاء مسجلة في كلمات هذا الموضع.",
                                "MashaAllah! No mistakes recorded in this passage."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SemanticSuccess,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    items(report.mistakes.take(10)) { m ->
                        val sMeta = SurahCatalog.findSurah(m.surahNumber)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRetryMistakeAyah(m.surahNumber, m.ayahNumber) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${sMeta.nameAr} · آية ${m.ayahNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (m.spokenWord.isNullOrBlank()) {
                                            "الكلمة الساقطة: ${m.expectedUthmani}"
                                        } else {
                                            "الصواب: ${m.expectedUthmani} ← نطقت: ${m.spokenWord}"
                                        },
                                        fontFamily = AmiriFontFamily,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SemanticError
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = L10n.pick(lang, "إعادة من هنا", "Retry from here"),
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

/**
 * Cryptographically Audited Tasmee History & AES-256-GCM + RFC-5869 HKDF Security Vault Dialog.
 * Displays past Shatibiyyah / Madani Mushaf sessions with per-record HMAC integrity badges.
 */
@Composable
fun MadinahMushafSessionHistoryDialog(
    sessions: List<MushafHifzSessionRecord>,
    securitySummary: MushafHifzVaultSecuritySummary,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = GoldPrimary
                )
                Text(
                    text = L10n.pick(
                        lang,
                        "سجل التسميع المشفّر والأمان",
                        "Encrypted Tasmee Vault & History"
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .testTag("mushaf_hifz_history_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    val isClean = securitySummary.allVerified
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isClean) EmeraldPrimary.copy(alpha = 0.12f) else SemanticError.copy(alpha = 0.12f),
                        border = BorderStroke(
                            1.dp,
                            if (isClean) SemanticSuccess.copy(alpha = 0.55f) else SemanticError.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mushaf_hifz_vault_security_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isClean) Icons.Rounded.VerifiedUser else Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = if (isClean) SemanticSuccess else SemanticError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isClean) {
                                        L10n.pick(
                                            lang,
                                            "تشفير AES-256-GCM + توقيع HKDF سليم ١٠٠٪",
                                            "AES-256-GCM + HKDF Integrity 100% Verified"
                                        )
                                    } else {
                                        L10n.pick(
                                            lang,
                                            "تحذير أمني: تم رصد ${securitySummary.tamperedSeals} سجل متلاعب به",
                                            "Security Alert: ${securitySummary.tamperedSeals} tampered seal(s) detected"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isClean) SemanticSuccess else SemanticError
                                )
                            }
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "الجلسات: ${securitySummary.totalSessions} · الصفحات المتقنة: ${securitySummary.totalMasteredPages} · الملاحظات المشفرة: ${securitySummary.totalNotes} · الأختام الموثقة: ${securitySummary.verifiedSeals}",
                                    "Sessions: ${securitySummary.totalSessions} · Mastered Pages: ${securitySummary.totalMasteredPages} · Notes: ${securitySummary.totalNotes} · Seals: ${securitySummary.verifiedSeals}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (sessions.isEmpty()) {
                    item {
                        Text(
                            text = L10n.pick(
                                lang,
                                "لا توجد جلسات مسجّلة بعد. ابدأ التسميع ثم اضغط «إنهاء» لتوثيق الجلسة.",
                                "No sealed sessions yet. Recite and tap Finish to save a signed session."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(sessions, key = { it.id }) { s ->
                        val verified = s.integrityVerified
                        val badgeColor = when {
                            !verified -> SemanticError
                            s.accuracyPercent >= 88 -> SemanticSuccess
                            s.accuracyPercent >= 70 -> GoldPrimary
                            else -> SemanticError
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                0.8.dp,
                                if (verified) GoldPrimary.copy(alpha = 0.35f) else SemanticError
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mushaf_hifz_session_item_${s.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (verified) Icons.Rounded.Lock else Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = if (verified) SemanticSuccess else SemanticError,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = L10n.pick(lang, s.scopeTitleAr, s.scopeTitleEn),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val min = s.durationSeconds / 60
                                    val sec = s.durationSeconds % 60
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "ص ${s.pageNumber} · ${s.revealedWords}/${s.totalWords} كلمة · أخطاء: ${s.mistakeCount} · %02d:%02d".format(min, sec),
                                            "p.${s.pageNumber} · ${s.revealedWords}/${s.totalWords} words · Mistakes: ${s.mistakeCount} · %02d:%02d".format(min, sec)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (verified) {
                                            "HMAC ✓ · ${fmt.format(Date(s.recordedAtMillis))}"
                                        } else {
                                            L10n.pick(lang, "⚠️ فشل التحقق من التوقيع الرقمي", "⚠️ Integrity signature mismatch")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (verified) SemanticSuccess else SemanticError,
                                        fontSize = 10.sp
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = badgeColor.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "${s.accuracyPercent}%",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                modifier = Modifier.testTag("mushaf_hifz_history_close_btn")
            ) {
                Text(L10n.pick(lang, "إغلاق", "Close"))
            }
        },
        dismissButton = {
            if (sessions.isNotEmpty()) {
                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier.testTag("mushaf_hifz_history_clear_btn")
                ) {
                    Text(L10n.pick(lang, "مسح السجل", "Clear Vault"), color = SemanticError)
                }
            }
        }
    )
}
