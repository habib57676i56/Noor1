package com.example.ui.screens.ecosystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MistakeAlertKind
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.domain.model.QuranReadingTheme
import com.example.domain.quran.ProgressiveRecitationState
import com.example.domain.quran.QuranTajweedAnalyzer
import com.example.domain.quran.TajweedRuleType
import com.example.domain.quran.WordTasmiaStatus
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassChip
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import kotlin.math.cos
import kotlin.math.sin

internal fun toEasternArabicDigits(number: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

private data class ShatibiyyahPaperPalette(
    val paperBg: Color,
    val innerBg: Color,
    val inkColor: Color,
    val mutedInk: Color,
    val outerBorder: Color,
    val innerBorder: Color,
    val bannerBgStart: Color,
    val bannerBgEnd: Color,
    val blankDashColor: Color,
    val dashActiveColor: Color,
    val upcomingMedallionColor: Color,
    val completedMedallionColor: Color,
    val hintUnderlineColor: Color,
    val tajweedDotColor: Color
)

private fun resolveShatibiyyahPalette(theme: QuranReadingTheme): ShatibiyyahPaperPalette = when (theme) {
    QuranReadingTheme.NIGHT -> ShatibiyyahPaperPalette(
        paperBg = Color(0xFF0D201A),
        innerBg = Color(0xFF10271F),
        inkColor = Color(0xFFF6EFDA),
        mutedInk = Color(0xFFB5CEC2),
        outerBorder = Color(0xFF8C7235),
        innerBorder = Color(0xFF5D4C26),
        bannerBgStart = Color(0xFF18362B),
        bannerBgEnd = Color(0xFF1F4235),
        blankDashColor = Color(0xFF335246),
        dashActiveColor = Color(0xFFD4AF37),
        upcomingMedallionColor = Color(0xFFD4AF37),
        completedMedallionColor = Color(0xFF4ADE80),
        hintUnderlineColor = Color(0xFF34D399),
        tajweedDotColor = Color(0xFF2DD4BF)
    )
    QuranReadingTheme.SEPIA -> ShatibiyyahPaperPalette(
        paperBg = Color(0xFFF3E7CB),
        innerBg = Color(0xFFF6ECD5),
        inkColor = Color(0xFF2B2111),
        mutedInk = Color(0xFF6B5834),
        outerBorder = Color(0xFFB79144),
        innerBorder = Color(0xFFCEB274),
        bannerBgStart = Color(0xFFEAD49D),
        bannerBgEnd = Color(0xFFF2E2B9),
        blankDashColor = Color(0xFFCBBCA0),
        dashActiveColor = Color(0xFF0F4C5C),
        upcomingMedallionColor = Color(0xFFB8892B),
        completedMedallionColor = Color(0xFF2E7D32),
        hintUnderlineColor = Color(0xFF2E7D32),
        tajweedDotColor = Color(0xFF00897B)
    )
    QuranReadingTheme.EMERALD_COMFORT -> ShatibiyyahPaperPalette(
        paperBg = Color(0xFFECF6F0),
        innerBg = Color(0xFFF3FAF5),
        inkColor = Color(0xFF132A20),
        mutedInk = Color(0xFF476A59),
        outerBorder = Color(0xFF89AE9A),
        innerBorder = Color(0xFFB4CFBE),
        bannerBgStart = Color(0xFFDCEEE2),
        bannerBgEnd = Color(0xFFE7F4EB),
        blankDashColor = Color(0xFFBBD0C3),
        dashActiveColor = Color(0xFF0B6E4F),
        upcomingMedallionColor = Color(0xFFC09332),
        completedMedallionColor = Color(0xFF168A49),
        hintUnderlineColor = Color(0xFF168A49),
        tajweedDotColor = Color(0xFF00897B)
    )
    else -> ShatibiyyahPaperPalette(
        paperBg = Color(0xFFFBF6E8),
        innerBg = Color(0xFFFDF9EE),
        inkColor = Color(0xFF1B1B18),
        mutedInk = Color(0xFF6F6344),
        outerBorder = Color(0xFFBE9B4B),
        innerBorder = Color(0xFFD6BE84),
        bannerBgStart = Color(0xFFF1E0B2),
        bannerBgEnd = Color(0xFFF6EAD0),
        blankDashColor = Color(0xFFD0D8E0),
        dashActiveColor = Color(0xFF0D4E66),
        upcomingMedallionColor = Color(0xFFC29839),
        completedMedallionColor = Color(0xFF3E8E41),
        hintUnderlineColor = Color(0xFF2E8B57),
        tajweedDotColor = Color(0xFF0D9488)
    )
}

/**
 * Authentic Al-Shatibiyyah Style "Write-As-I-Recite" (يكتب النصوص) progressive Mushaf canvas.
 * - Opens on double-bordered cream parchment paper with authentic Uthmani ligatures (Amiri Quran).
 * - Displays ornate 8-pointed Rub-el-Hizb Surah plaque, Basmalah, circular % ring, active Ayah pill, and MM:SS timer.
 * - Unrecited words ahead appear cleanly as proportionate capsule blanks while Ayah end medallions remain clearly visible.
 * - Supports Ghost-Eye faint preview, dotted hint underlines, Tajweed top dots, kinetic word reveal, and mistake chime feedback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressiveMushafDictationSection(
    state: ProgressiveRecitationState,
    isPageMode: Boolean,
    selectedPage: Int,
    isLoading: Boolean,
    loadError: String?,
    mistakeSoundEnabled: Boolean,
    onToggleMistakeSound: () -> Unit,
    onReset: () -> Unit,
    onNudgeWord: () -> Unit,
    onJumpToAyah: (surah: Int, ayah: Int) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onRetryLoad: () -> Unit,
    tajweedColorModeEnabled: Boolean = false,
    showTajweedToggle: Boolean = true,
    onToggleTajweedColorMode: () -> Unit = {},
    ghostPreviewEnabled: Boolean = false,
    onToggleGhostPreview: (() -> Unit)? = null,
    paperTheme: QuranReadingTheme = QuranReadingTheme.LIGHT,
    elapsedSeconds: Int = 0,
    lastMistakeKind: MistakeAlertKind = MistakeAlertKind.SUBSTITUTED,
    consecutiveMistakes: Int = 0,
    onSpeakCorrection: (() -> Unit)? = null,
    onPlayAyahCorrection: (() -> Unit)? = null,
    onOpenAlertStudio: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val palette = remember(paperTheme) { resolveShatibiyyahPalette(paperTheme) }
    val activePageNum = remember(isPageMode, selectedPage, state.currentSurahNumber, state.currentAyahNumber, state.verses) {
        if (isPageMode) selectedPage.coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES)
        else state.verses.firstOrNull {
            it.surahNumber == state.currentSurahNumber && it.numberInSurah == state.currentAyahNumber
        }?.pageNumber?.takeIf { it in 1..MadinahMushafPageCatalog.TOTAL_PAGES }
            ?: SurahCatalog.findSurah(state.currentSurahNumber).startPage
    }
    val activePageMeta = remember(activePageNum) { MadinahMushafPageCatalog.pageMeta(activePageNum) }
    val activeSurahMeta = remember(state.currentSurahNumber) { SurahCatalog.findSurah(state.currentSurahNumber) }
    val progressPct = (state.progressFraction * 100f).toInt().coerceIn(0, 100)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Ultra-compact Single-Line Telemetry + Action Strip (keeps ~85% height for the full Quran writing canvas!)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hifz_shatibiyyah_stats_strip"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
            border = BorderStroke(0.9.dp, noorColors.goldAccent.copy(alpha = 0.28f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ShatibiyyahCircularProgressRing(
                        progress = state.progressFraction,
                        percent = progressPct,
                        accentColor = if (state.isCompleted) SemanticSuccess else Color(0xFF0E4A64),
                        trackColor = noorColors.goldAccent.copy(alpha = 0.16f)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        val mm = elapsedSeconds / 60
                        val ss = elapsedSeconds % 60
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = L10n.pick(lang, "آية ${state.currentAyahNumber}", "A${state.currentAyahNumber}"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "· %02d:%02d".format(mm, ss),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("hifz_shatibiyyah_timer_text")
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = L10n.pick(lang, "${state.revealedCount}/${state.totalWords}", "${state.revealedCount}/${state.totalWords}"),
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.goldAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("hifz_progressive_stats_text")
                            )
                            Text(
                                text = "✓${state.correctCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SemanticSuccess
                            )
                            if (state.mistakeCount > 0) {
                                Text(
                                    text = "✕${state.mistakeCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SemanticError
                                )
                            }
                        }
                    }
                }

                // Compact quick icons right inside the single telemetry strip
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onToggleGhostPreview != null) {
                        IconButton(
                            onClick = onToggleGhostPreview,
                            modifier = Modifier.testTag("hifz_ghost_eye_inline_btn")
                        ) {
                            Icon(
                                imageVector = if (ghostPreviewEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = L10n.pick(lang, "إظهار تلميح باهت للكلمات", "Ghost Word Peek"),
                                tint = if (ghostPreviewEnabled) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (showTajweedToggle) {
                        IconButton(
                            onClick = onToggleTajweedColorMode,
                            modifier = Modifier.testTag("hifz_tajweed_color_toggle_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = L10n.pick(lang, "تلوين أحكام التجويد", "Tajweed Color Mode"),
                                tint = if (tajweedColorModeEnabled) Color(0xFF0D9488) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onOpenAlertStudio?.invoke() ?: onToggleMistakeSound() },
                        modifier = Modifier.testTag("hifz_mistake_sound_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (mistakeSoundEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                            contentDescription = L10n.pick(lang, "صوت تنبيه الخطأ", "Mistake Alert Sound"),
                            tint = if (mistakeSoundEnabled) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onNudgeWord,
                        enabled = state.revealedCount < state.totalWords,
                        modifier = Modifier.testTag("hifz_progressive_hint_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = L10n.pick(lang, "إظهار كلمة واحدة", "Hint Next Word"),
                            tint = noorColors.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("hifz_progressive_reset_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = L10n.pick(lang, "إعادة التسميع", "Reset Page"),
                            tint = noorColors.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = showTajweedToggle && tajweedColorModeEnabled) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hifz_tajweed_legend_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    TajweedRuleType.MADD,
                    TajweedRuleType.GHUNNAH,
                    TajweedRuleType.IDGHAM,
                    TajweedRuleType.IKHFA,
                    TajweedRuleType.IQLAB,
                    TajweedRuleType.QALQALAH
                ).forEach { rule ->
                    val ruleColor = Color(rule.colorHex)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ruleColor)
                        )
                        Text(
                            text = L10n.pick(lang, rule.titleAr.substringBefore(" ("), rule.titleEn.substringBefore(" (")),
                            style = MaterialTheme.typography.labelSmall,
                            color = ruleColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Smart Voice Error-Coach Card (appears ONLY when a mistake occurs — zero clutter while reciting!)
        AnimatedVisibility(visible = state.isMistakeActive) {
            val badgeLabel = when (lastMistakeKind) {
                MistakeAlertKind.SKIPPED -> L10n.pick(lang, "تجاوزتَ كلمة", "Skipped Word")
                MistakeAlertKind.REPEAT_STUMBLE -> L10n.pick(lang, "تعتّر متكرر ×$consecutiveMistakes", "Repeat ×$consecutiveMistakes")
                MistakeAlertKind.SUBSTITUTED -> L10n.pick(lang, "تبديل كلمة", "Word Mistake")
            }
            val badgeColor = when (lastMistakeKind) {
                MistakeAlertKind.SKIPPED -> GoldPrimary
                MistakeAlertKind.REPEAT_STUMBLE -> SemanticError
                MistakeAlertKind.SUBSTITUTED -> SemanticError
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hifz_mistake_banner"),
                shape = RoundedCornerShape(14.dp),
                color = badgeColor.copy(alpha = 0.13f),
                border = BorderStroke(1.2.dp, badgeColor.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = badgeColor.copy(alpha = 0.22f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = badgeLabel,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor
                            )
                        }
                        Text(
                            text = L10n.pick(
                                lang,
                                "آية ${state.lastMistakeAyah} · سمعتُ: «${state.lastMistakeSpoken}»",
                                "Ayah ${state.lastMistakeAyah} · Heard: \"${state.lastMistakeSpoken}\""
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onSpeakCorrection != null) {
                            Surface(
                                onClick = onSpeakCorrection,
                                shape = RoundedCornerShape(12.dp),
                                color = GoldPrimary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("hifz_coach_speak_word_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, null, tint = GoldBright, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(L10n.pick(lang, "انطق الكلمة", "Speak"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        if (onPlayAyahCorrection != null) {
                            Surface(
                                onClick = onPlayAyahCorrection,
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldPrimary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("hifz_coach_play_qari_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.RecordVoiceOver, null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(L10n.pick(lang, "صوت القارئ", "Qari"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        Surface(
                            onClick = onNudgeWord,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.weight(0.85f).heightIn(min = 42.dp).testTag("hifz_coach_nudge_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Lightbulb, null, tint = noorColors.goldAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(L10n.pick(lang, "تلميح", "Hint"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GoldPrimary)
            }
        } else if (!loadError.isNullOrBlank() && state.words.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SemanticError.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, SemanticError.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(loadError, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    OutlinedButton(onClick = onRetryLoad) {
                        Text(L10n.pick(lang, "إعادة المحاولة", "Retry"))
                    }
                }
            }
        } else {
            // 3) Double-Bordered Authentic Al-Shatibiyyah Parchment Mushaf Page Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hifz_shatibiyyah_parchment_card"),
                shape = RoundedCornerShape(18.dp),
                color = palette.paperBg,
                shadowElevation = 4.dp,
                border = BorderStroke(1.6.dp, palette.outerBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp)
                        .border(0.9.dp, palette.innerBorder, RoundedCornerShape(13.dp))
                        .background(palette.innerBg, RoundedCornerShape(13.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (state.words.isEmpty()) {
                        Text(
                            text = L10n.pick(lang, "اختر صفحة أو سورة للبدء", "Select a page or Surah to begin"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Running Mushaf Top Page Metadata Row (RTL: Surah Name right, Juz left)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "سورة ${activeSurahMeta.nameAr}",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.mutedInk
                                    )
                                    Text(
                                        text = "الجزء ${toEasternArabicDigits(activePageMeta.juzNumber)} · ص ${toEasternArabicDigits(activePageNum)}",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.mutedInk
                                    )
                                }
                            }

                            HorizontalDivider(
                                thickness = 0.8.dp,
                                color = palette.innerBorder.copy(alpha = 0.7f)
                            )

                            // Enforce authentic RTL Mushaf flow even when app UI language is English or Uzbek
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .testTag("hifz_progressive_page_canvas"),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    state.words.forEach { word ->
                                        if (word.isFirstWordOfSurah) {
                                            val sMeta = SurahCatalog.findSurah(word.surahNumber)
                                            ShatibiyyahOrnateSurahBanner(
                                                surahNameAr = sMeta.nameAr,
                                                isMeccan = sMeta.isMeccan,
                                                verseCount = sMeta.verseCount,
                                                palette = palette
                                            )
                                            if (word.surahNumber != 1 && word.surahNumber != 9) {
                                                Text(
                                                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                                    fontFamily = AmiriQuranFontFamily,
                                                    fontSize = 22.sp,
                                                    lineHeight = 36.sp,
                                                    color = palette.inkColor,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 2.dp, bottom = 4.dp)
                                                )
                                            }
                                        }

                                        val isRevealed = word.globalIndex < state.revealedCount
                                        val isCursor = word.globalIndex == state.revealedCount
                                        val isLatestWritten = word.globalIndex == state.revealedCount - 1
                                        val wordStatus = state.wordStatuses[word.globalIndex]

                                        if (isRevealed) {
                                            val nextWord = state.words.getOrNull(word.globalIndex + 1)
                                            val primaryTajweedRule = if (tajweedColorModeEnabled && showTajweedToggle) {
                                                remember(word.globalIndex, nextWord?.globalIndex) {
                                                    QuranTajweedAnalyzer.detectPrimaryRule(word, nextWord)
                                                }
                                            } else {
                                                null
                                            }
                                            val tajweedTint = primaryTajweedRule?.let { Color(it.colorHex) }
                                            val showDottedHintUnderline =
                                                wordStatus == WordTasmiaStatus.NUDGED_HINT || isLatestWritten

                                            ShatibiyyahRevealedWordToken(
                                                displayUthmani = word.displayUthmani,
                                                wordStatus = wordStatus,
                                                isLatestWritten = isLatestWritten,
                                                tajweedTint = tajweedTint,
                                                showTajweedDot = tajweedColorModeEnabled && primaryTajweedRule != null,
                                                showDottedHintUnderline = showDottedHintUnderline,
                                                palette = palette,
                                                onClick = { onJumpToAyah(word.surahNumber, word.ayahNumber) }
                                            )
                                        } else if (isCursor) {
                                            ShatibiyyahCursorBlankSlot(
                                                expectedWord = word.displayUthmani,
                                                tokenLen = word.normalizedToken.length,
                                                isMistakeActive = state.isMistakeActive,
                                                ghostPreviewEnabled = ghostPreviewEnabled,
                                                palette = palette,
                                                onClick = { onJumpToAyah(word.surahNumber, word.ayahNumber) }
                                            )
                                        } else {
                                            ShatibiyyahUpcomingBlankDash(
                                                displayUthmani = word.displayUthmani,
                                                tokenLen = word.normalizedToken.length,
                                                ghostPreviewEnabled = ghostPreviewEnabled,
                                                palette = palette,
                                                onClick = { onJumpToAyah(word.surahNumber, word.ayahNumber) }
                                            )
                                        }

                                        if (word.isLastWordOfAyah) {
                                            val ayahDone = word.globalIndex < state.revealedCount
                                            AyahEndMedallionCanvas(
                                                ayahNumber = word.ayahNumber,
                                                completed = ayahDone,
                                                palette = palette,
                                                onClick = { onJumpToAyah(word.surahNumber, word.ayahNumber) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = state.isCompleted) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hifz_progressive_completed_banner"),
                shape = RoundedCornerShape(14.dp),
                color = SemanticSuccess.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SemanticSuccess)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SemanticSuccess)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "ما شاء الله! أتممت تسميع هذا الجزء بدون ترك أي كلمة",
                                "MashAllah! You completed every word in this section"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SemanticSuccess
                        )
                    }
                    if (isPageMode && selectedPage < MadinahMushafPageCatalog.TOTAL_PAGES) {
                        Button(
                            onClick = onNextPage,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(L10n.pick(lang, "التالية", "Next"))
                        }
                    }
                }
            }
        }

        if (isPageMode) {
            HorizontalDivider(color = noorColors.goldAccent.copy(alpha = 0.16f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onPrevPage,
                    enabled = selectedPage > 1,
                    modifier = Modifier.testTag("hifz_prev_page_btn")
                ) {
                    Text(L10n.pick(lang, "← الصفحة السابقة", "← Prev Page"))
                }
                Text(
                    text = L10n.pick(lang, "صفحة $selectedPage / ٦٠٤", "Page $selectedPage / 604"),
                    style = MaterialTheme.typography.labelMedium,
                    color = noorColors.goldAccent,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onNextPage,
                    enabled = selectedPage < MadinahMushafPageCatalog.TOTAL_PAGES,
                    modifier = Modifier.testTag("hifz_next_page_btn")
                ) {
                    Text(L10n.pick(lang, "الصفحة التالية →", "Next Page →"))
                }
            }
        }
    }
}

@Composable
private fun ShatibiyyahCircularProgressRing(
    progress: Float,
    percent: Int,
    accentColor: Color,
    trackColor: Color
) {
    Box(
        modifier = Modifier.size(50.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(50.dp)) {
            val stroke = 3.6.dp.toPx()
            val inset = stroke / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val sweep = (progress.coerceIn(0f, 1f) * 360f).coerceAtLeast(6f)
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Ornamental tip dot
            val angleRad = Math.toRadians((-90f + sweep).toDouble())
            val radius = arcSize.width / 2f
            val cx = size.width / 2f + (radius * cos(angleRad)).toFloat()
            val cy = size.height / 2f + (radius * sin(angleRad)).toFloat()
            drawCircle(
                color = accentColor,
                radius = 3.2.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
    }
}

@Composable
private fun ShatibiyyahOrnateSurahBanner(
    surahNameAr: String,
    isMeccan: Boolean,
    verseCount: Int,
    palette: ShatibiyyahPaperPalette
) {
    val brush = remember(palette) {
        Brush.horizontalGradient(
            listOf(palette.bannerBgStart, palette.bannerBgEnd, palette.bannerBgStart)
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(brush)
            .border(1.4.dp, palette.outerBorder, RoundedCornerShape(14.dp))
            .padding(4.dp)
            .border(0.8.dp, palette.innerBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("hifz_shatibiyyah_surah_banner")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IslamicStarRosetteCanvas(
                outerColor = palette.outerBorder,
                fillColor = palette.bannerBgEnd,
                sizeDp = 28.dp
            )
            Text(
                text = if (isMeccan) "مكية" else "مدنية",
                fontFamily = AmiriFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.mutedInk
            )
            Text(
                text = "سُورَةُ $surahNameAr",
                fontFamily = AmiriQuranFontFamily,
                fontSize = 20.sp,
                color = palette.inkColor
            )
            Text(
                text = "آياتها ${toEasternArabicDigits(verseCount)}",
                fontFamily = AmiriFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.mutedInk
            )
            IslamicStarRosetteCanvas(
                outerColor = palette.outerBorder,
                fillColor = palette.bannerBgEnd,
                sizeDp = 28.dp
            )
        }
    }
}

@Composable
private fun IslamicStarRosetteCanvas(
    outerColor: Color,
    fillColor: Color,
    sizeDp: Dp
) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = this.size.width
        val h = this.size.height
        val sq = w * 0.62f
        val left = (w - sq) / 2f
        val top = (h - sq) / 2f
        drawRect(
            color = fillColor,
            topLeft = Offset(left, top),
            size = Size(sq, sq)
        )
        drawRect(
            color = outerColor,
            topLeft = Offset(left, top),
            size = Size(sq, sq),
            style = Stroke(width = 1.4.dp.toPx())
        )
        rotate(45f) {
            drawRect(
                color = fillColor.copy(alpha = 0.85f),
                topLeft = Offset(left, top),
                size = Size(sq, sq)
            )
            drawRect(
                color = outerColor,
                topLeft = Offset(left, top),
                size = Size(sq, sq),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
        drawCircle(
            color = outerColor,
            radius = w * 0.14f
        )
    }
}

@Composable
private fun ShatibiyyahRevealedWordToken(
    displayUthmani: String,
    wordStatus: WordTasmiaStatus?,
    isLatestWritten: Boolean,
    tajweedTint: Color?,
    showTajweedDot: Boolean,
    showDottedHintUnderline: Boolean,
    palette: ShatibiyyahPaperPalette,
    onClick: () -> Unit
) {
    val springScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "word_reveal_scale"
    )
    val wordBg = when {
        wordStatus == WordTasmiaStatus.MISTAKE_SUBSTITUTED -> SemanticError.copy(alpha = 0.14f)
        wordStatus == WordTasmiaStatus.SKIPPED_OMITTED -> SemanticWarning.copy(alpha = 0.15f)
        isLatestWritten -> palette.hintUnderlineColor.copy(alpha = 0.10f)
        else -> Color.Transparent
    }
    val wordColor = when {
        wordStatus == WordTasmiaStatus.MISTAKE_SUBSTITUTED -> SemanticError
        wordStatus == WordTasmiaStatus.SKIPPED_OMITTED -> SemanticWarning
        tajweedTint != null -> tajweedTint
        else -> palette.inkColor
    }
    val underlineColor = when {
        wordStatus == WordTasmiaStatus.MISTAKE_SUBSTITUTED -> SemanticError
        showDottedHintUnderline -> palette.hintUnderlineColor
        else -> Color.Transparent
    }

    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = springScale
                scaleY = springScale
            }
            .clip(RoundedCornerShape(6.dp))
            .background(wordBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showTajweedDot) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(palette.tajweedDotColor)
            )
        } else {
            Spacer(Modifier.height(3.dp))
        }
        Text(
            text = displayUthmani,
            fontFamily = AmiriQuranFontFamily,
            fontSize = 23.sp,
            lineHeight = 35.sp,
            color = wordColor
        )
        if (underlineColor != Color.Transparent) {
            Canvas(
                modifier = Modifier
                    .width(28.dp)
                    .height(3.dp)
            ) {
                drawLine(
                    color = underlineColor,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                )
            }
        }
    }
}

@Composable
private fun ShatibiyyahCursorBlankSlot(
    expectedWord: String,
    tokenLen: Int,
    isMistakeActive: Boolean,
    ghostPreviewEnabled: Boolean,
    palette: ShatibiyyahPaperPalette,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "cursor_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_pulse_alpha"
    )
    val dashWidth = (tokenLen * 9 + 24).coerceIn(36, 76).dp
    val accent by animateColorAsState(
        targetValue = if (isMistakeActive) SemanticError else palette.dashActiveColor,
        label = "cursor_accent"
    )

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.09f * pulseAlpha))
            .border(1.2.dp, accent.copy(alpha = pulseAlpha), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("hifz_progressive_cursor_slot"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (ghostPreviewEnabled) {
            Text(
                text = expectedWord,
                fontFamily = AmiriQuranFontFamily,
                fontSize = 18.sp,
                color = palette.inkColor.copy(alpha = 0.30f)
            )
        } else {
            Spacer(Modifier.height(10.dp))
        }
        Box(
            modifier = Modifier
                .width(dashWidth)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.85f * pulseAlpha))
        )
        if (isMistakeActive) {
            Text(
                text = "✕",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = SemanticError
            )
        }
    }
}

@Composable
private fun ShatibiyyahUpcomingBlankDash(
    displayUthmani: String,
    tokenLen: Int,
    ghostPreviewEnabled: Boolean,
    palette: ShatibiyyahPaperPalette,
    onClick: () -> Unit
) {
    val dashWidth = (tokenLen * 8 + 20).coerceIn(32, 68).dp
    Column(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (ghostPreviewEnabled) {
            Text(
                text = displayUthmani,
                fontFamily = AmiriQuranFontFamily,
                fontSize = 18.sp,
                color = palette.inkColor.copy(alpha = 0.25f)
            )
        }
        Box(
            modifier = Modifier
                .width(dashWidth)
                .height(5.5.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.blankDashColor)
        )
    }
}

@Composable
private fun AyahEndMedallionCanvas(
    ayahNumber: Int,
    completed: Boolean,
    palette: ShatibiyyahPaperPalette,
    onClick: () -> Unit
) {
    val ringColor = if (completed) palette.completedMedallionColor else palette.upcomingMedallionColor
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("hifz_ayah_medallion_$ayahNumber"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val stroke = 1.4.dp.toPx()
            val radius = size.minDimension * 0.42f
            drawCircle(
                color = ringColor.copy(alpha = 0.12f),
                radius = radius
            )
            drawCircle(
                color = ringColor,
                radius = radius,
                style = Stroke(width = stroke)
            )
            // 8 tiny ornamental petals around outer perimeter
            for (deg in 0 until 360 step 45) {
                val rad = Math.toRadians(deg.toDouble())
                val px = center.x + (radius + 1.8.dp.toPx()) * cos(rad).toFloat()
                val py = center.y + (radius + 1.8.dp.toPx()) * sin(rad).toFloat()
                drawCircle(
                    color = ringColor.copy(alpha = 0.78f),
                    radius = 1.4.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
        Text(
            text = toEasternArabicDigits(ayahNumber),
            fontFamily = AmiriFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = ringColor
        )
    }
}

/**
 * Clean selector dialog covering ALL 604 Madinah Mushaf pages and 30 Ajza so users can recite
 * page-by-page across the entire Quran.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MushafPagePickerDialog(
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    var pageInput by remember(currentPage) { mutableStateOf(currentPage.toString()) }
    var selectedJuz by remember(currentPage) { mutableStateOf(MadinahMushafPageCatalog.juzForPage(currentPage)) }
    val pagesInJuz = remember(selectedJuz) { MadinahMushafPageCatalog.pagesForJuz(selectedJuz).toList() }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("hifz_page_picker_dialog"),
        title = {
            Text(
                text = L10n.pick(lang, "اختر صفحة المصحف (١ – ٦٠٤)", "Choose Mushaf Page (1–604)", "Mushaf sahifasini tanlang (1–604)"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { txt -> pageInput = txt.filter(Char::isDigit).take(3) },
                        label = { Text(L10n.pick(lang, "رقم الصفحة (1-604)", "Page Number (1-604)")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val p = (pageInput.toIntOrNull() ?: currentPage).coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES)
                            onSelectPage(p)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(L10n.pick(lang, "انتقال", "Go", "O'tish"))
                    }
                }

                Text(
                    text = L10n.pick(lang, "تصفّح حسب الجزء (١–٣٠):", "Browse by Juz (1–30):", "Juz bo'yicha (1–30):"),
                    style = MaterialTheme.typography.labelMedium,
                    color = noorColors.goldAccent,
                    fontWeight = FontWeight.Bold
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (1..30).forEach { juz ->
                                LiquidGlassChip(
                                    label = L10n.pick(lang, "جزء $juz", "Juz $juz", "$juz-juz"),
                                    selected = selectedJuz == juz,
                                    onClick = { selectedJuz = juz }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    items(pagesInJuz, key = { it }) { p ->
                        val meta = remember(p) { MadinahMushafPageCatalog.pageMeta(p) }
                        val isSel = p == currentPage
                        val surahsNames = meta.surahsOnPage.joinToString(" · ") {
                            L10n.pick(lang, it.nameAr, it.nameEn)
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectPage(p)
                                    onDismiss()
                                },
                            color = if (isSel) GoldPrimary.copy(alpha = 0.16f) else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = noorColors.goldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = L10n.pick(lang, "صفحة $p · $surahsNames", "Page $p · $surahsNames"),
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (isSel) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إغلاق", "Close"))
            }
        }
    )
}
