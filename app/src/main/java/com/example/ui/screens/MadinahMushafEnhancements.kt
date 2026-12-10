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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
                        imageVector = Icons.Rounded.MenuBook,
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
