package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.domain.model.QuranReadingTheme
import com.example.domain.model.QuranVerse
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary

internal data class MushafPaperStyle(
    val paperBg: Color,
    val colorFilter: ColorFilter,
    val statusInk: Color,
    val runningMetaInk: Color,
    val isDark: Boolean
)

private val WarmCreamPaperFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.980f, 0f, 0f, 0f, 0f,
            0f, 0.941f, 0f, 0f, 0f,
            0f, 0f, 0.792f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private val AntiqueSepiaPaperFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.929f, 0f, 0f, 0f, 0f,
            0f, 0.878f, 0f, 0f, 0f,
            0f, 0f, 0.769f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private val EmeraldComfortPaperFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.894f, 0f, 0f, 0f, 0f,
            0f, 0.945f, 0f, 0f, 0f,
            0f, 0f, 0.914f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private val NightEmeraldPaperFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.88f, 0f, 0f, 0f, 238f,
            0f, -0.88f, 0f, 0f, 235f,
            0f, 0f, -0.85f, 0f, 224f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

internal fun resolveMushafPaperStyle(
    readingTheme: QuranReadingTheme,
    nightInvertEnabled: Boolean
): MushafPaperStyle {
    return when {
        nightInvertEnabled || readingTheme == QuranReadingTheme.NIGHT -> MushafPaperStyle(
            paperBg = Color(0xFF0A1411),
            colorFilter = NightEmeraldPaperFilter,
            statusInk = GoldBright,
            runningMetaInk = Color(0xFFB5C7BF),
            isDark = true
        )
        readingTheme == QuranReadingTheme.SEPIA -> MushafPaperStyle(
            paperBg = Color(0xFFEDE0C4),
            colorFilter = AntiqueSepiaPaperFilter,
            statusInk = EmeraldDeep,
            runningMetaInk = Color(0xFF5D4D39),
            isDark = false
        )
        readingTheme == QuranReadingTheme.EMERALD_COMFORT -> MushafPaperStyle(
            paperBg = Color(0xFFE4F1E9),
            colorFilter = EmeraldComfortPaperFilter,
            statusInk = EmeraldDeep,
            runningMetaInk = Color(0xFF3E6352),
            isDark = false
        )
        else -> MushafPaperStyle(
            paperBg = Color(0xFFFAF0CA),
            colorFilter = WarmCreamPaperFilter,
            statusInk = EmeraldDeep,
            runningMetaInk = Color(0xFF6B5D4A),
            isDark = false
        )
    }
}

@Composable
internal fun MushafThemeQuickPickerRow(
    selectedTheme: QuranReadingTheme,
    effectiveNight: Boolean,
    onSelectTheme: (QuranReadingTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val resolvedSelection = when {
        effectiveNight -> QuranReadingTheme.NIGHT
        selectedTheme == QuranReadingTheme.AUTO -> QuranReadingTheme.LIGHT
        else -> selectedTheme
    }
    val swatches = listOf(
        Triple(QuranReadingTheme.LIGHT, L10n.pick(lang, "ورقي نهاري", "Daylight"), Color(0xFFFAF0CA)),
        Triple(QuranReadingTheme.SEPIA, L10n.pick(lang, "أثري دافئ", "Antique"), Color(0xFFEDE0C4)),
        Triple(QuranReadingTheme.EMERALD_COMFORT, L10n.pick(lang, "زمردي مريح", "Mint"), Color(0xFFE4F1E9)),
        Triple(QuranReadingTheme.NIGHT, L10n.pick(lang, "ليلي عميق", "Night"), Color(0xFF0F261E))
    )

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mushaf_paper_theme_row"),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(swatches, key = { it.first.key }) { (theme, label, swatchColor) ->
            val isSelected = resolvedSelection == theme
            Surface(
                onClick = { onSelectTheme(theme) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) EmeraldPrimary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f),
                border = BorderStroke(
                    width = if (isSelected) 1.4.dp else 0.8.dp,
                    color = if (isSelected) GoldBright else Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag("mushaf_paper_theme_${theme.key}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .padding(1.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun MushafSplitTafsirPane(
    pageNumber: Int,
    surahNameAr: String,
    verses: List<QuranVerse>,
    activeRecitedAyah: Pair<Int, Int>?,
    selectedAyahKey: Pair<Int, Int>?,
    isOverlayBottomBarVisible: Boolean,
    isDark: Boolean,
    onPlayAyah: (surahNumber: Int, ayahNumber: Int, pageNumber: Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var selectedVerseIndex by remember(pageNumber, verses.size) { mutableIntStateOf(0) }

    LaunchedEffect(activeRecitedAyah, selectedAyahKey, verses) {
        val priority = selectedAyahKey ?: activeRecitedAyah ?: return@LaunchedEffect
        val idx = verses.indexOfFirst { it.surahNumber == priority.first && it.numberInSurah == priority.second }
        if (idx >= 0) {
            selectedVerseIndex = idx
        }
    }

    val safeVerse = verses.getOrNull(selectedVerseIndex.coerceIn(0, (verses.size - 1).coerceAtLeast(0)))
    val cardBg = if (isDark) Color(0xF50B1C16) else Color(0xF8FBF6EA)
    val inkPrimary = if (isDark) Color(0xFFECF7F1) else Color(0xFF172B22)
    val inkSecondary = if (isDark) Color(0xFFB5CEC1) else Color(0xFF53635A)
    val borderCol = if (isDark) GoldPrimary.copy(alpha = 0.48f) else EmeraldPrimary.copy(alpha = 0.35f)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, borderCol),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isOverlayBottomBarVisible) {
                    Modifier.padding(bottom = 68.dp)
                } else {
                    Modifier.navigationBarsPadding()
                }
            )
            .heightIn(min = 180.dp, max = 300.dp)
            .testTag("mushaf_split_tafsir_pane")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = if (isDark) GoldBright else EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "التفسير الميسّر — سورة $surahNameAr (ص $pageNumber)",
                            "Split Tafsir — Surah $surahNameAr (p.$pageNumber)"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (safeVerse != null) {
                    IconButton(
                        onClick = { onPlayAyah(safeVerse.surahNumber, safeVerse.numberInSurah, pageNumber) },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("mushaf_split_tafsir_play_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = L10n.pick(lang, "استماع للآية", "Play Ayah"),
                            tint = if (isDark) GoldBright else EmeraldPrimary
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("mushaf_split_tafsir_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = L10n.pick(lang, "إغلاق التفسير المقسم", "Close Split Tafsir"),
                        tint = inkSecondary
                    )
                }
            }

            if (verses.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(verses.indices.toList(), key = { idx -> "${verses[idx].surahNumber}_${verses[idx].numberInSurah}" }) { idx ->
                        val v = verses[idx]
                        val selected = idx == selectedVerseIndex
                        Surface(
                            onClick = { selectedVerseIndex = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) EmeraldPrimary else inkSecondary.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, if (selected) GoldBright else Color.Transparent)
                        ) {
                            Text(
                                text = "﴿${v.numberInSurah}﴾",
                                color = if (selected) Color.White else inkPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = borderCol.copy(alpha = 0.35f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (safeVerse == null) {
                    Text(
                        text = L10n.pick(lang, "جارٍ تحميل آيات وتفسير الصفحة...", "Loading page verses and tafsir..."),
                        style = MaterialTheme.typography.bodySmall,
                        color = inkSecondary
                    )
                } else {
                    Text(
                        text = "${safeVerse.textUthmani} ﴿${safeVerse.numberInSurah}﴾",
                        fontFamily = AmiriFontFamily,
                        fontSize = 18.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) GoldBright else EmeraldDeep
                    )
                    Text(
                        text = safeVerse.tafsirAr.ifBlank {
                            L10n.pick(lang, "التفسير الميسّر غير متاح لهذه الآية محلياً.", "Brief Tafsir unavailable offline for this verse.")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp,
                        color = inkPrimary
                    )
                    if (safeVerse.translationEn.isNotBlank() && lang.code != "ar") {
                        Text(
                            text = safeVerse.translationEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = inkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MushafInPageToolsStrip(
    pageNumber: Int,
    hizbNumber: Int,
    selectedReciterName: String,
    isHifzBlanksActive: Boolean,
    hasPageNote: Boolean,
    onOpenReciterPicker: () -> Unit,
    onOpenPageInsights: () -> Unit,
    onToggleHifzBlanks: () -> Unit,
    onOpenPageNote: () -> Unit,
    isFocusSpotlightActive: Boolean = false,
    onToggleFocusSpotlight: () -> Unit = {},
    onOpenJumpDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val shortReciterLabel = remember(selectedReciterName, lang) {
        val raw = selectedReciterName.trim()
        if (raw.isBlank()) {
            L10n.pick(lang, "اختيار الشيخ", "Choose Sheikh")
        } else {
            val cleaned = raw.removePrefix("الشيخ ").trim()
            if (cleaned.length > 18) cleaned.take(17) + "…" else cleaned
        }
    }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mushaf_in_page_tools_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
    ) {
        item(key = "tool_insights") {
            MushafInPageToolChip(
                label = L10n.pick(lang, "دراسة ص $pageNumber · ح $hizbNumber", "Page $pageNumber Insights"),
                icon = Icons.Rounded.AutoStories,
                highlighted = false,
                testTag = "mushaf_tool_insights_btn",
                onClick = onOpenPageInsights
            )
        }
        item(key = "tool_focus") {
            MushafInPageToolChip(
                label = if (isFocusSpotlightActive) {
                    L10n.pick(lang, "تركيز الخشوع ✓", "Focus On ✓")
                } else {
                    L10n.pick(lang, "تركيز الخشوع", "Focus Mode")
                },
                icon = Icons.Rounded.CenterFocusStrong,
                highlighted = isFocusSpotlightActive,
                testTag = "mushaf_tool_focus_btn",
                onClick = onToggleFocusSpotlight
            )
        }
        item(key = "tool_reciter") {
            MushafInPageToolChip(
                label = shortReciterLabel,
                icon = Icons.Rounded.RecordVoiceOver,
                highlighted = selectedReciterName.isNotBlank(),
                testTag = "mushaf_tool_reciter_btn",
                onClick = onOpenReciterPicker
            )
        }
        item(key = "tool_hifz") {
            MushafInPageToolChip(
                label = if (isHifzBlanksActive) {
                    L10n.pick(lang, "إيقاف التسميع", "Stop Hifz")
                } else {
                    L10n.pick(lang, "تسميع الصفحة", "Page Hifz")
                },
                icon = Icons.Rounded.AutoFixHigh,
                highlighted = isHifzBlanksActive,
                testTag = "mushaf_tool_hifz_btn",
                onClick = onToggleHifzBlanks
            )
        }
        item(key = "tool_note") {
            MushafInPageToolChip(
                label = if (hasPageNote) {
                    L10n.pick(lang, "ملاحظة الصفحة ✓", "Page Note ✓")
                } else {
                    L10n.pick(lang, "تدوين فائدة", "Page Note")
                },
                icon = Icons.Rounded.EditNote,
                highlighted = hasPageNote,
                testTag = "mushaf_tool_note_btn",
                onClick = onOpenPageNote
            )
        }
        item(key = "tool_jump") {
            MushafInPageToolChip(
                label = L10n.pick(lang, "انتقال سريع", "Quick Jump"),
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                highlighted = false,
                testTag = "mushaf_tool_jump_btn",
                onClick = onOpenJumpDialog
            )
        }
    }
}

@Composable
internal fun MushafPageScrubberStrip(
    currentPage: Int,
    onJumpToPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var isScrubbing by remember { mutableIntStateOf(0) }
    var sliderVal by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }
    val previewPage = sliderVal.toInt().coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES)
    val previewMeta = remember(previewPage) { MadinahMushafPageCatalog.pageMeta(previewPage) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("mushaf_page_scrubber_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isScrubbing > 0) GoldBright.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
            border = BorderStroke(0.8.dp, if (isScrubbing > 0) GoldBright else Color.White.copy(alpha = 0.18f))
        ) {
            Text(
                text = if (isScrubbing > 0) {
                    L10n.pick(lang, "ص $previewPage · ${previewMeta.primarySurahNameAr}", "p.$previewPage · ${previewMeta.primarySurahNameEn}")
                } else {
                    L10n.pick(lang, "ص $currentPage/٦٠٤", "p.$currentPage/604")
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isScrubbing > 0) GoldBright else Color(0xFFEAEFF3),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Slider(
            value = sliderVal,
            onValueChange = {
                isScrubbing = 1
                sliderVal = it
            },
            onValueChangeFinished = {
                val target = sliderVal.toInt().coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES)
                isScrubbing = 0
                if (target != currentPage) {
                    onJumpToPage(target)
                }
            },
            valueRange = 1f..MadinahMushafPageCatalog.TOTAL_PAGES.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = GoldBright,
                activeTrackColor = GoldBright,
                inactiveTrackColor = Color.White.copy(alpha = 0.20f)
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("mushaf_page_scrubber_slider")
        )
        Text(
            text = L10n.pick(lang, "ج${previewMeta.juzNumber}", "J${previewMeta.juzNumber}"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = GoldBright
        )
    }
}

@Composable
private fun MushafInPageToolChip(
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) GoldBright.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.11f),
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) GoldBright.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.22f)
        ),
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) GoldBright else Color(0xFFE7ECEF),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                color = if (highlighted) GoldBright else Color(0xFFF3F6F8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun MushafInPageInsightsDialog(
    pageNumber: Int,
    surahNameAr: String,
    surahNameEn: String,
    juzNumber: Int,
    hizbNumber: Int,
    verses: List<QuranVerse>,
    bookmarkedKeys: Set<Pair<Int, Int>>,
    nightMode: Boolean,
    onPlayAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onToggleBookmark: (surahNumber: Int, ayahNumber: Int, textUthmani: String) -> Unit,
    onCopyAyah: (QuranVerse) -> Unit,
    onOpenReciterPicker: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val pct = ((pageNumber.toFloat() / 604f) * 100f).toInt().coerceIn(1, 100)
    val wordCountEstimate = remember(verses) {
        verses.sumOf { v -> v.textUthmani.trim().split(Regex("\\s+")).count { it.isNotBlank() } }
    }
    val cardBg = if (nightMode) Color(0xFF102820) else Color(0xFFFCF7EC)
    val inkPrimary = if (nightMode) Color(0xFFECF3EF) else Color(0xFF1E1B16)
    val inkSecondary = if (nightMode) Color(0xFFB5CEC4) else Color(0xFF5E5649)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (nightMode) Color(0xFF0A1D17) else Color(0xFFF6EEDF),
        modifier = Modifier.testTag("mushaf_in_page_insights_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(lang, "تفسير وآيات صفحة $pageNumber", "Page $pageNumber Study"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (nightMode) GoldBright else EmeraldDeep
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "سورة $surahNameAr · الجزء $juzNumber · الحزب $hizbNumber",
                            "Surah $surahNameEn · Juz $juzNumber · Hizb $hizbNumber"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = inkSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = L10n.pick(lang, "إغلاق", "Close"),
                        tint = inkSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "${verses.size} آية · $wordCountEstimate كلمة تقريباً",
                                    "${verses.size} Ayahs · ~$wordCountEstimate words"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (nightMode) GoldBright else EmeraldPrimary
                            )
                            Text(
                                text = L10n.pick(lang, "تقدم الختمة $pct%", "$pct% Khatm"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (pageNumber / 604f).coerceIn(0.01f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (nightMode) GoldBright else EmeraldPrimary,
                            trackColor = GoldPrimary.copy(alpha = 0.18f),
                            strokeCap = StrokeCap.Round
                        )
                        val remainingPages = (604 - pageNumber).coerceAtLeast(0)
                        val estDaysAt20 = ((remainingPages + 19) / 20).coerceAtLeast(if (remainingPages == 0) 0 else 1)
                        Text(
                            text = L10n.pick(
                                lang,
                                if (remainingPages == 0) "وصلت إلى ختام المصحف الشريف!"
                                else "متبقي $remainingPages صفحة للختمة · ≈ $estDaysAt20 يوم عند قراءة جزء يومياً",
                                if (remainingPages == 0) "Completed the entire Holy Quran!"
                                else "$remainingPages pages remaining · ~$estDaysAt20 days at 1 Juz/day"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = inkSecondary
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (verses.isEmpty()) {
                        Text(
                            text = L10n.pick(lang, "جارٍ تجهيز آيات الصفحة...", "Preparing page verses..."),
                            style = MaterialTheme.typography.bodySmall,
                            color = inkSecondary
                        )
                    } else {
                        verses.forEach { verse ->
                            val isBookmarked = bookmarkedKeys.contains(verse.surahNumber to verse.numberInSurah)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isBookmarked) GoldBright.copy(alpha = 0.65f) else GoldPrimary.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mushaf_insight_verse_${verse.surahNumber}_${verse.numberInSurah}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${verse.textUthmani} ﴿${verse.numberInSurah}﴾",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 18.sp,
                                        lineHeight = 30.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (nightMode) GoldBright else EmeraldDeep
                                    )
                                    if (verse.tafsirAr.isNotBlank()) {
                                        Text(
                                            text = verse.tafsirAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 20.sp,
                                            color = inkPrimary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onPlayAyah(verse.surahNumber, verse.numberInSurah) },
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("mushaf_insight_play_${verse.surahNumber}_${verse.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = L10n.pick(lang, "استماع للآية", "Play Ayah"),
                                                tint = if (nightMode) GoldBright else EmeraldPrimary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onToggleBookmark(verse.surahNumber, verse.numberInSurah, verse.textUthmani)
                                            },
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("mushaf_insight_bookmark_${verse.surahNumber}_${verse.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = L10n.pick(lang, "حفظ الآية", "Bookmark Ayah"),
                                                tint = if (isBookmarked) GoldBright else inkSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = { onCopyAyah(verse) },
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("mushaf_insight_copy_${verse.surahNumber}_${verse.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = L10n.pick(lang, "نسخ الآية", "Copy Ayah"),
                                                tint = inkSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onOpenReciterPicker()
                },
                modifier = Modifier.testTag("mushaf_insight_reciter_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = if (nightMode) GoldBright else EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = L10n.pick(lang, "تبديل الشيخ", "Switch Sheikh"),
                    color = if (nightMode) GoldBright else EmeraldPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = L10n.pick(lang, "إغلاق", "Close"),
                    color = inkSecondary
                )
            }
        }
    )
}

