package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.catalog.SurahCatalog
import com.example.domain.model.AppLanguage
import com.example.ui.i18n.L10n
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import kotlin.math.sqrt

/**
 * Rare physical index visualization for the Surah list:
 * Renders all 114 Surahs side-by-side as a miniature skyline strictly proportional
 * to each Surah's real verse count (Al-Baqarah 286 tallest → Al-Kawthar 3 shortest).
 * - Colored by revelation era: Emerald (Meccan / مكية) vs Burnished Gold (Medinan / مدنية).
 * - Real reading patina brightens Surahs you've genuinely lingered on.
 * - Scrub smoothly with a finger across all 114 Surahs with delicate haptic ticks & 1-tap open!
 */
@Composable
internal fun Quran114SurahHorizonStrip(
    currentReadSurahNumber: Int,
    lang: AppLanguage,
    onOpenSurah: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val haptic = LocalHapticFeedback.current
    val patinaRevision by MushafReadingPatinaStore.revision.collectAsState()
    val allSurahs = remember { SurahCatalog.allSurahs }
    val maxVerses = 286f

    var activeSurahNum by remember { mutableIntStateOf(currentReadSurahNumber.coerceIn(1, 114)) }
    var isScrubbing by remember { mutableStateOf(false) }

    val activeSurah = remember(activeSurahNum) { SurahCatalog.findSurah(activeSurahNum) ?: allSurahs.first() }
    val activeEndPage = remember(activeSurahNum) {
        val next = SurahCatalog.findSurah(activeSurahNum + 1)
        if (next != null) (next.startPage - 1).coerceAtLeast(activeSurah.startPage) else 604
    }
    val activeWarmth = remember(activeSurahNum, activeEndPage, patinaRevision) {
        MushafReadingPatinaStore.surahWarmth(activeSurah.startPage, activeEndPage)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = noorColors.glassSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.34f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("quran_114_surah_horizon_strip")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row: active preview Surah + legend dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSurah(activeSurah.number) },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "خريطة السور · سورة ${activeSurah.nameAr}",
                            "Surah Skyline · ${activeSurah.nameEn}"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeWarmth > 0.08f) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFD99A3B).copy(alpha = 0.22f),
                            border = BorderStroke(0.7.dp, Color(0xFFD99A3B).copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = L10n.pick(lang, "أثر تلاوة", "Lived in"),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.5.sp,
                                color = Color(0xFFF3C675),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = L10n.pick(
                        lang,
                        "${if (activeSurah.isMeccan) "مكية" else "مدنية"} · ${activeSurah.verseCount} آية · ص ${activeSurah.startPage}",
                        "${if (activeSurah.isMeccan) "Meccan" else "Medinan"} · ${activeSurah.verseCount}v · p.${activeSurah.startPage}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // 114 proportional vertical bars (Right-to-Left order: Al-Fatiha on RIGHT, An-Nas on LEFT)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                val frac = (1f - (pos.x / size.width.coerceAtLeast(1))).coerceIn(0f, 1f)
                                val idx = (frac * 113f).toInt().coerceIn(0, 113)
                                val num = allSurahs[idx].number
                                activeSurahNum = num
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSurah(num)
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { pos ->
                                    isScrubbing = true
                                    val frac = (1f - (pos.x / size.width.coerceAtLeast(1))).coerceIn(0f, 1f)
                                    val idx = (frac * 113f).toInt().coerceIn(0, 113)
                                    activeSurahNum = allSurahs[idx].number
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val frac = (1f - (change.position.x / size.width.coerceAtLeast(1))).coerceIn(0f, 1f)
                                    val idx = (frac * 113f).toInt().coerceIn(0, 113)
                                    val num = allSurahs[idx].number
                                    if (num != activeSurahNum) {
                                        activeSurahNum = num
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    isScrubbing = false
                                    onOpenSurah(activeSurahNum)
                                },
                                onDragCancel = { isScrubbing = false }
                            )
                        }
                        .testTag("quran_114_bars_canvas")
                ) {
                    val revCheck = patinaRevision
                    val w = size.width
                    val h = size.height
                    val count = allSurahs.size.coerceAtLeast(1)
                    val slotW = w / count
                    val barW = (slotW * 0.72f).coerceAtLeast(1.2f)
                    val baselineY = h - 4.dp.toPx()

                    // Hairline parchment baseline
                    drawLine(
                        color = GoldPrimary.copy(alpha = 0.28f),
                        start = Offset(0f, baselineY),
                        end = Offset(w, baselineY),
                        strokeWidth = 0.8.dp.toPx()
                    )

                    allSurahs.forEachIndexed { idx, surah ->
                        // Draw RTL: Al-Fatiha (idx 0) at far RIGHT, An-Nas (idx 113) at far LEFT
                        val x = w - (idx + 1) * slotW + (slotW - barW) * 0.5f
                        // Square-root scale makes both towering Al-Baqarah and short Surahs legible & sculptural
                        val normH = sqrt((surah.verseCount / maxVerses).coerceIn(0.01f, 1f))
                        val barH = (normH * (h - 9.dp.toPx())).coerceAtLeast(3.dp.toPx())
                        val topY = baselineY - barH

                        val endP = if (idx + 1 < count) (allSurahs[idx + 1].startPage - 1).coerceAtLeast(surah.startPage) else 604
                        val warmth = if (revCheck >= 0) MushafReadingPatinaStore.surahWarmth(surah.startPage, endP) else 0f
                        val isActive = surah.number == activeSurahNum
                        val isCurrentRead = surah.number == currentReadSurahNumber

                        val baseCol = when {
                            isActive && isScrubbing -> GoldBright
                            isCurrentRead -> Color(0xFFFFF5D4)
                            surah.isMeccan -> EmeraldPrimary.copy(alpha = 0.62f + warmth * 0.35f)
                            else -> Color(0xFFCFA255).copy(alpha = 0.68f + warmth * 0.30f)
                        }
                        drawRoundRect(
                            color = baseCol,
                            topLeft = Offset(x, topY),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW, barW)
                        )

                        // Warm pearl patina dot resting above Surahs you've genuinely spent time reading
                        if (warmth > 0.12f || isCurrentRead) {
                            drawCircle(
                                color = if (isCurrentRead) Color(0xFFFFF9E6) else Color(0xFFFFC864).copy(alpha = warmth),
                                radius = if (isCurrentRead) 2.2.dp.toPx() else 1.4.dp.toPx(),
                                center = Offset(x + barW * 0.5f, (topY - 2.6.dp.toPx()).coerceAtLeast(2f))
                            )
                        }
                    }
                }
            }

            // Quiet revelation key strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(50)).background(EmeraldPrimary))
                        Text(L10n.pick(lang, "مكية", "Meccan"), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(50)).background(Color(0xFFCFA255)))
                        Text(L10n.pick(lang, "مدنية", "Medinan"), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    text = L10n.pick(lang, "اسحب للانتقال السريع بين السور", "Slide to jump across Surahs"),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
            }
        }
    }
}

/**
 * Slender vertical revelation spine & proportional verse-length hairline inside each Surah card.
 * Turns subtly warmer with real cumulative reading patina from MushafReadingPatinaStore.
 */
@Composable
internal fun SurahCardPhysicalSpine(
    isMeccan: Boolean,
    patinaWarmth: Float,
    modifier: Modifier = Modifier
) {
    val spineColor = if (isMeccan) EmeraldPrimary else Color(0xFFCFA255)
    Box(
        modifier = modifier
            .width(3.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        if (patinaWarmth > 0.1f) GoldBright else spineColor.copy(alpha = 0.85f),
                        spineColor.copy(alpha = 0.55f + patinaWarmth * 0.4f)
                    )
                )
            )
    )
}

@Composable
internal fun SurahVerseLengthHairline(
    verseCount: Int,
    isMeccan: Boolean,
    patinaWarmth: Float,
    modifier: Modifier = Modifier
) {
    val fraction = sqrt((verseCount / 286f).coerceIn(0.01f, 1f)).coerceIn(0.10f, 1f)
    val fillColor = when {
        patinaWarmth > 0.12f -> Color(0xFFD99A3B).copy(alpha = 0.78f)
        isMeccan -> EmeraldPrimary.copy(alpha = 0.55f)
        else -> Color(0xFFCFA255).copy(alpha = 0.62f)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .clip(RoundedCornerShape(50))
            .background(EmeraldDeep.copy(alpha = 0.12f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(fillColor)
        )
    }
}
