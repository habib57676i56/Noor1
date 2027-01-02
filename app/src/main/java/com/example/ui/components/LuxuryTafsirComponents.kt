package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.AyahMultiTafsirBundle
import com.example.domain.model.AppLanguage
import com.example.domain.model.QuranReadingTheme
import com.example.domain.model.QuranVerse
import com.example.ui.i18n.L10n
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.CairoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dedicated high-contrast reading tones for Tafsir & Quran study views.
 * Crafted for effortless readability in bright daylight, warm parchment sessions, and OLED night reading.
 */
enum class TafsirTone {
    DAY,
    SEPIA,
    NIGHT;

    companion object {
        fun fromReadingTheme(theme: QuranReadingTheme, isAppDark: Boolean): TafsirTone = when (theme) {
            QuranReadingTheme.LIGHT, QuranReadingTheme.EMERALD_COMFORT -> DAY
            QuranReadingTheme.SEPIA -> SEPIA
            QuranReadingTheme.NIGHT -> NIGHT
            QuranReadingTheme.AUTO -> if (isAppDark) NIGHT else DAY
        }

        fun toReadingTheme(tone: TafsirTone): QuranReadingTheme = when (tone) {
            DAY -> QuranReadingTheme.LIGHT
            SEPIA -> QuranReadingTheme.SEPIA
            NIGHT -> QuranReadingTheme.NIGHT
        }
    }
}

@Immutable
data class TafsirReadingPalette(
    val tone: TafsirTone,
    val pageBackground: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val ayahFrameBg: Color,
    val ayahFrameBorder: Color,
    val tafsirPanelBg: Color,
    val tafsirAccentBar: Color,
    val cardBorder: Color,
    val cardActiveBorder: Color,
    val divider: Color,
    val ayahInk: Color,
    val bodyInk: Color,
    val mutedInk: Color,
    val accentPrimary: Color,
    val accentGold: Color,
    val chipSelectedBg: Color,
    val chipSelectedInk: Color,
    val chipUnselectedBg: Color,
    val chipUnselectedInk: Color,
    val rosetteFill: Color,
    val rosetteStroke: Color,
    val highlightAyahBg: Color
) {
    companion object {
        fun forTone(tone: TafsirTone): TafsirReadingPalette = when (tone) {
            TafsirTone.DAY -> TafsirReadingPalette(
                tone = TafsirTone.DAY,
                pageBackground = Color(0xFFF3F6F4),
                cardTop = Color(0xFFFFFFFF),
                cardBottom = Color(0xFFFAFCFB),
                ayahFrameBg = Color(0xFFF4F8F5),
                ayahFrameBorder = Color(0xFFD1DFD8),
                tafsirPanelBg = Color(0xFFF0F5F2),
                tafsirAccentBar = Color(0xFF0E6E52),
                cardBorder = Color(0xFFDCE5DF),
                cardActiveBorder = Color(0xFFB89036),
                divider = Color(0xFFE1EAE5),
                ayahInk = Color(0xFF0F211B),
                bodyInk = Color(0xFF1E3029),
                mutedInk = Color(0xFF556B62),
                accentPrimary = Color(0xFF0B6B4E),
                accentGold = Color(0xFF8C6516),
                chipSelectedBg = Color(0xFF0B6B4E),
                chipSelectedInk = Color(0xFFFFFFFF),
                chipUnselectedBg = Color(0xFFE7EFEA),
                chipUnselectedInk = Color(0xFF284238),
                rosetteFill = Color(0xFFEDF5F0),
                rosetteStroke = Color(0xFFB48C32),
                highlightAyahBg = Color(0x28D4AF37)
            )

            TafsirTone.SEPIA -> TafsirReadingPalette(
                tone = TafsirTone.SEPIA,
                pageBackground = Color(0xFFEFE4CE),
                cardTop = Color(0xFFFBF5E7),
                cardBottom = Color(0xFFF4EAD4),
                ayahFrameBg = Color(0xFFF1E4C9),
                ayahFrameBorder = Color(0xFFD2BC90),
                tafsirPanelBg = Color(0xFFECE0C4),
                tafsirAccentBar = Color(0xFF9C6D24),
                cardBorder = Color(0xFFD8C49B),
                cardActiveBorder = Color(0xFFA0701E),
                divider = Color(0xFFDCCAA4),
                ayahInk = Color(0xFF261B0E),
                bodyInk = Color(0xFF3A2A16),
                mutedInk = Color(0xFF6E5739),
                accentPrimary = Color(0xFF6E4B16),
                accentGold = Color(0xFF8B5D15),
                chipSelectedBg = Color(0xFF6E4B16),
                chipSelectedInk = Color(0xFFFFF8E8),
                chipUnselectedBg = Color(0xFFE6D6B7),
                chipUnselectedInk = Color(0xFF47331B),
                rosetteFill = Color(0xFFF2E5CA),
                rosetteStroke = Color(0xFFA07428),
                highlightAyahBg = Color(0x2EB8872B)
            )

            TafsirTone.NIGHT -> TafsirReadingPalette(
                tone = TafsirTone.NIGHT,
                pageBackground = Color(0xFF06100E),
                cardTop = Color(0xFF0E1F1B),
                cardBottom = Color(0xFF091613),
                ayahFrameBg = Color(0xFF0B1A16),
                ayahFrameBorder = Color(0xFF244038),
                tafsirPanelBg = Color(0xFF10241E),
                tafsirAccentBar = Color(0xFFE2BE6E),
                cardBorder = Color(0xFF1D362F),
                cardActiveBorder = Color(0xFFE2BE6E),
                divider = Color(0xFF1B332C),
                ayahInk = Color(0xFFF2ECDC), // Warm eye-friendly cream, avoids harsh white glare
                bodyInk = Color(0xFFDCE6E1),
                mutedInk = Color(0xFF8CA69C),
                accentPrimary = Color(0xFF56C99E),
                accentGold = Color(0xFFE8C872),
                chipSelectedBg = Color(0xFF164A3B),
                chipSelectedInk = Color(0xFFFFF2C8),
                chipUnselectedBg = Color(0xFF122822),
                chipUnselectedInk = Color(0xFFB3C8BF),
                rosetteFill = Color(0xFF112922),
                rosetteStroke = Color(0xFFD9B45A),
                highlightAyahBg = Color(0x26E2BE6E)
            )
        }
    }
}

/**
 * Compact editorial control bar for switching Day / Sepia / Night reading tone,
 * adjusting Tafsir body font size, and toggling optional sections.
 */
@Composable
fun TafsirReadingToolbar(
    activeTone: TafsirTone,
    palette: TafsirReadingPalette,
    tafsirFontSizeSp: Int,
    lang: AppLanguage,
    onSelectTone: (TafsirTone) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showTafsirToggle: Boolean = false,
    showTafsir: Boolean = true,
    onToggleTafsir: (() -> Unit)? = null,
    showEnglishToggle: Boolean = false,
    showEnglish: Boolean = true,
    onToggleEnglish: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardTop,
        border = BorderStroke(1.dp, palette.cardBorder),
        shadowElevation = if (palette.tone == TafsirTone.NIGHT) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("tafsir_reading_toolbar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Day / Sepia / Night Tone Switcher
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.chipUnselectedBg)
                        .padding(3.dp)
                ) {
                    TafsirToneButton(
                        icon = Icons.Rounded.LightMode,
                        label = L10n.pick(lang, "نهاري", "Day"),
                        selected = activeTone == TafsirTone.DAY,
                        palette = palette,
                        testTag = "tafsir_tone_day",
                        onClick = { onSelectTone(TafsirTone.DAY) }
                    )
                    TafsirToneButton(
                        icon = Icons.Rounded.AutoStories,
                        label = L10n.pick(lang, "ورقي", "Sepia"),
                        selected = activeTone == TafsirTone.SEPIA,
                        palette = palette,
                        testTag = "tafsir_tone_sepia",
                        onClick = { onSelectTone(TafsirTone.SEPIA) }
                    )
                    TafsirToneButton(
                        icon = Icons.Rounded.DarkMode,
                        label = L10n.pick(lang, "ليلي", "Night"),
                        selected = activeTone == TafsirTone.NIGHT,
                        palette = palette,
                        testTag = "tafsir_tone_night",
                        onClick = { onSelectTone(TafsirTone.NIGHT) }
                    )
                }

                // Compact Tafsir Font Size Stepper (48.dp touch targets preserved)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.chipUnselectedBg)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = tafsirFontSizeSp > 13) {
                                onFontSizeChange((tafsirFontSizeSp - 1).coerceAtLeast(13))
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .semantics {
                                contentDescription = L10n.pick(lang, "تصغير خط التفسير", "Decrease Tafsir font size")
                            }
                            .testTag("tafsir_font_dec")
                    ) {
                        Text(
                            text = "A-",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.chipUnselectedInk.copy(alpha = if (tafsirFontSizeSp > 13) 1f else 0.35f)
                        )
                    }
                    Text(
                        text = "$tafsirFontSizeSp",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentGold,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = tafsirFontSizeSp < 24) {
                                onFontSizeChange((tafsirFontSizeSp + 1).coerceAtMost(24))
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .semantics {
                                contentDescription = L10n.pick(lang, "تكبير خط التفسير", "Increase Tafsir font size")
                            }
                            .testTag("tafsir_font_inc")
                    ) {
                        Text(
                            text = "A+",
                            fontFamily = CairoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.chipUnselectedInk.copy(alpha = if (tafsirFontSizeSp < 24) 1f else 0.35f)
                        )
                    }
                }
            }

            if (showTafsirToggle || showEnglishToggle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showTafsirToggle && onToggleTafsir != null) {
                        TafsirPillToggle(
                            label = L10n.pick(lang, "عرض التفسير", "Show Tafsir"),
                            icon = Icons.Rounded.MenuBook,
                            selected = showTafsir,
                            palette = palette,
                            onClick = onToggleTafsir,
                            testTag = "tafsir_visibility_chip"
                        )
                    }
                    if (showEnglishToggle && onToggleEnglish != null) {
                        TafsirPillToggle(
                            label = L10n.pick(lang, "الترجمة EN", "English EN"),
                            icon = Icons.Rounded.Translate,
                            selected = showEnglish,
                            palette = palette,
                            onClick = onToggleEnglish,
                            testTag = "tafsir_english_chip"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TafsirToneButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    palette: TafsirReadingPalette,
    testTag: String,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) palette.chipSelectedBg else Color.Transparent,
        animationSpec = tween(220),
        label = "tone_btn_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) palette.chipSelectedInk else palette.chipUnselectedInk,
        animationSpec = tween(220),
        label = "tone_btn_fg"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            fontFamily = CairoFontFamily,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun TafsirPillToggle(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    palette: TafsirReadingPalette,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.chipSelectedBg.copy(alpha = if (palette.tone == TafsirTone.NIGHT) 0.9f else 0.14f) else palette.chipUnselectedBg,
        border = BorderStroke(
            width = if (selected) 1.dp else 0.6.dp,
            color = if (selected) palette.accentGold else palette.cardBorder
        ),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    if (palette.tone == TafsirTone.NIGHT) palette.accentGold else palette.accentPrimary
                } else {
                    palette.mutedInk
                },
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    if (palette.tone == TafsirTone.NIGHT) palette.chipSelectedInk else palette.accentPrimary
                } else {
                    palette.mutedInk
                },
                maxLines = 1
            )
        }
    }
}

/**
 * Ornamental 8-point Islamic geometric rosette badge for Ayah numerals.
 */
@Composable
fun AyahRosetteBadge(
    number: Int,
    palette: TafsirReadingPalette,
    useArabicIndic: Boolean = true,
    modifier: Modifier = Modifier
) {
    val label = remember(number, useArabicIndic) {
        if (useArabicIndic) toArabicIndicDigits(number) else number.toString()
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(38.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.46f
            val innerR = outerR * 0.78f
            val points = 16
            val path = Path().apply {
                for (i in 0 until points) {
                    val angle = -PI / 2.0 + i * (2.0 * PI / points)
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = c.x + (r * cos(angle)).toFloat()
                    val y = c.y + (r * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(path = path, color = palette.rosetteFill)
            drawPath(
                path = path,
                color = palette.rosetteStroke,
                style = Stroke(width = 1.25.dp.toPx())
            )
            drawCircle(
                color = palette.rosetteStroke.copy(alpha = 0.35f),
                radius = innerR * 0.74f,
                center = c,
                style = Stroke(width = 0.65.dp.toPx())
            )
        }
        Text(
            text = label,
            fontFamily = AmiriFontFamily,
            fontSize = if (label.length >= 3) 11.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accentGold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

fun toArabicIndicDigits(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}

/**
 * Clean editorial card for displaying a single Tafsir commentary edition
 * with an accent side bar, distinct source label, and generous readable line spacing.
 */
@Composable
fun LuxuryTafsirEditionCard(
    title: String,
    subtitle: String? = null,
    body: String,
    palette: TafsirReadingPalette,
    fontSizeSp: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.tafsirPanelBg,
        border = BorderStroke(0.8.dp, palette.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Vertical emerald/gold editorial accent bar spanning full commentary height
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(palette.tafsirAccentBar)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentGold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontFamily = CairoFontFamily,
                            fontSize = 10.sp,
                            color = palette.mutedInk
                        )
                    }
                }
                Text(
                    text = body,
                    fontFamily = CairoFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.82f).sp,
                    color = palette.bodyInk,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private enum class StudyTafsirTab {
    MUYASSAR,
    WORDS,
    ASBAB,
    TRANSLATION
}

/**
 * Magazine-grade Quran & Tafsir Verse Card for QuranReaderScreen (Tafsir / Study & Memorize modes).
 */
@Composable
fun LuxuryTafsirVerseCard(
    verse: QuranVerse,
    fontSizeSp: Int,
    tafsirFontSizeSp: Int,
    palette: TafsirReadingPalette,
    isBookmarked: Boolean,
    isPlaying: Boolean,
    isLiveTracked: Boolean,
    isSearchHighlighted: Boolean = false,
    isMemorizeMode: Boolean,
    isRevealed: Boolean,
    showTafsir: Boolean,
    showEnglish: Boolean,
    onToggleReveal: () -> Unit,
    onPlay: () -> Unit,
    onBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSavePosition: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguageOrDefault(palette)
    val isHighlighted = isPlaying || isLiveTracked || isSearchHighlighted

    val availableTabs = remember(
        showTafsir, showEnglish, verse.tafsirAr, verse.wordMeaningsAr,
        verse.asbabAlNuzulAr, verse.asbabAlNuzulEn, verse.translationEn
    ) {
        buildList {
            if (showTafsir && verse.tafsirAr.isNotBlank()) add(StudyTafsirTab.MUYASSAR)
            if (showTafsir && verse.wordMeaningsAr.isNotBlank()) add(StudyTafsirTab.WORDS)
            if (showTafsir && (verse.asbabAlNuzulAr.isNotBlank() || verse.asbabAlNuzulEn.isNotBlank())) {
                add(StudyTafsirTab.ASBAB)
            }
            if (showEnglish && verse.translationEn.isNotBlank()) add(StudyTafsirTab.TRANSLATION)
        }
    }
    var selectedTab by remember(availableTabs) { mutableStateOf(availableTabs.firstOrNull()) }
    val activeTab = if (selectedTab in availableTabs) selectedTab else availableTabs.firstOrNull()

    val cardShape = RoundedCornerShape(22.dp)
    val borderColor by animateColorAsState(
        targetValue = if (isHighlighted) palette.cardActiveBorder else palette.cardBorder,
        animationSpec = tween(260),
        label = "tafsir_card_border"
    )
    val ayahBg by animateColorAsState(
        targetValue = if (isHighlighted) palette.highlightAyahBg else palette.ayahFrameBg,
        animationSpec = tween(260),
        label = "tafsir_ayah_bg"
    )

    Surface(
        shape = cardShape,
        color = palette.cardTop,
        border = BorderStroke(if (isHighlighted) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (palette.tone == TafsirTone.NIGHT) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                if (isMemorizeMode) onToggleReveal() else onSavePosition()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row: Rosette Numeral Badge + Metadata + Accessible Actions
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
                    AyahRosetteBadge(
                        number = verse.numberInSurah,
                        palette = palette,
                        useArabicIndic = lang == AppLanguage.ARABIC
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "الآية ${verse.numberInSurah}",
                                    "Ayah ${verse.numberInSurah}"
                                ),
                                fontFamily = CairoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.ayahInk
                            )
                            if (isLiveTracked) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.accentGold.copy(alpha = 0.18f),
                                    border = BorderStroke(0.8.dp, palette.accentGold)
                                ) {
                                    Text(
                                        text = L10n.pick(lang, "تتبع مباشر", "Live"),
                                        fontFamily = CairoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentGold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (isSearchHighlighted) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.accentGold.copy(alpha = 0.24f),
                                    border = BorderStroke(1.dp, palette.accentGold)
                                ) {
                                    Text(
                                        text = L10n.pick(lang, "نتيجة البحث", "Search Match"),
                                        fontFamily = CairoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentGold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = L10n.pick(
                                lang,
                                "صفحة ${verse.pageNumber} · الجزء ${verse.juzNumber}",
                                "Page ${verse.pageNumber} · Juz ${verse.juzNumber}"
                            ),
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            color = palette.mutedInk
                        )
                    }
                }

                // Action Icons (unsized IconButtons preserve 48.dp touch targets cleanly)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isMemorizeMode) {
                        IconButton(onClick = onToggleReveal) {
                            Icon(
                                imageVector = if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = L10n.pick(lang, "إظهار أو إخفاء الآية", "Reveal or hide Ayah"),
                                tint = palette.accentGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(onClick = onPlay) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = L10n.pick(lang, "تشغيل الآية", "Play Ayah"),
                            tint = if (isPlaying) palette.accentGold else palette.accentPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = onBookmark) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = L10n.pick(lang, "حفظ مرجعي", "Bookmark Ayah"),
                            tint = if (isBookmarked) palette.accentGold else palette.mutedInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Sacred Quranic Ayah Showcase Frame
            if (isRevealed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ayahBg)
                        .border(0.9.dp, palette.ayahFrameBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "${verse.textUthmani} ﴿${toArabicIndicDigits(verse.numberInSurah)}﴾",
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.98f).sp,
                        color = palette.ayahInk,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.tafsirPanelBg)
                        .border(1.dp, palette.accentGold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "اضغط لإظهار الآية ${verse.numberInSurah} واختبار حفظك",
                            "Tap to reveal Ayah ${verse.numberInSurah} for memorization check"
                        ),
                        fontFamily = CairoFontFamily,
                        fontSize = 14.sp,
                        color = palette.accentGold,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Tabbed Editorial Tafsir / Word Meanings / Asbab al-Nuzul / Translation
            if (activeTab != null && availableTabs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        availableTabs.forEach { tab ->
                            val isSelected = tab == activeTab
                            val (label, icon) = when (tab) {
                                StudyTafsirTab.MUYASSAR -> L10n.pick(lang, "التفسير الميسّر", "Al-Muyassar") to Icons.Rounded.MenuBook
                                StudyTafsirTab.WORDS -> L10n.pick(lang, "معاني الكلمات", "Words") to Icons.Rounded.AutoStories
                                StudyTafsirTab.ASBAB -> L10n.pick(lang, "سبب النزول", "Asbab al-Nuzul") to Icons.Rounded.HistoryEdu
                                StudyTafsirTab.TRANSLATION -> L10n.pick(lang, "الترجمة", "English") to Icons.Rounded.Translate
                            }
                            Surface(
                                onClick = { selectedTab = tab },
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) palette.chipSelectedBg else palette.chipUnselectedBg,
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.7.dp,
                                    color = if (isSelected) palette.accentGold else palette.cardBorder
                                ),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) palette.chipSelectedInk else palette.chipUnselectedInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = label,
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) palette.chipSelectedInk else palette.chipUnselectedInk,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "verse_tafsir_tab"
                    ) { tab ->
                        when (tab) {
                            StudyTafsirTab.MUYASSAR -> LuxuryTafsirEditionCard(
                                title = L10n.pick(lang, "التفسير الميسّر", "Tafsir Al-Muyassar"),
                                subtitle = L10n.pick(lang, "مجمع الملك فهد", "King Fahd Complex"),
                                body = verse.tafsirAr,
                                palette = palette,
                                fontSizeSp = tafsirFontSizeSp
                            )
                            StudyTafsirTab.WORDS -> LuxuryTafsirEditionCard(
                                title = L10n.pick(lang, "معاني المفردات", "Word Meanings"),
                                body = verse.wordMeaningsAr,
                                palette = palette,
                                fontSizeSp = tafsirFontSizeSp
                            )
                            StudyTafsirTab.ASBAB -> LuxuryTafsirEditionCard(
                                title = L10n.pick(lang, "سبب النزول الموثّق", "Verified Asbab al-Nuzul"),
                                body = L10n.pick(lang, verse.asbabAlNuzulAr, verse.asbabAlNuzulEn),
                                palette = palette,
                                fontSizeSp = tafsirFontSizeSp
                            )
                            StudyTafsirTab.TRANSLATION -> LuxuryTafsirEditionCard(
                                title = L10n.pick(lang, "الترجمة المعتمدة", "Translation"),
                                body = verse.translationEn,
                                palette = palette,
                                fontSizeSp = (tafsirFontSizeSp - 1).coerceAtLeast(12)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.divider, thickness = 0.75.dp)

            // Compact Utility Footer (Copy / Share)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onCopy,
                    shape = RoundedCornerShape(10.dp),
                    color = palette.chipUnselectedBg,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = palette.accentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = L10n.pick(lang, "نسخ", "Copy"),
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.chipUnselectedInk
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = onShare,
                    shape = RoundedCornerShape(10.dp),
                    color = palette.chipUnselectedBg,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = L10n.pick(lang, "مشاركة", "Share"),
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.chipUnselectedInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalAppLanguageOrDefault(palette: TafsirReadingPalette): AppLanguage =
    com.example.ui.i18n.LocalAppLanguage.current

/**
 * Full-width luxury Multi-Tafsir modal dialog for Global Quran Search
 * with live Day / Sepia / Night switcher, font-size stepper, and tabbed editions.
 */
@Composable
fun LuxuryMultiTafsirDialog(
    bundle: AyahMultiTafsirBundle,
    lang: AppLanguage,
    isAppDark: Boolean,
    playingAudio: Boolean,
    onToggleAudio: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onOpenInMushaf: () -> Unit,
    onDismiss: () -> Unit
) {
    var tone by remember { mutableStateOf(if (isAppDark) TafsirTone.NIGHT else TafsirTone.DAY) }
    var tafsirFontSp by remember { mutableIntStateOf(16) }
    val palette = TafsirReadingPalette.forTone(tone)

    val editions = remember(bundle, lang) {
        buildList {
            if (bundle.tafsirMuyassarAr.isNotBlank()) {
                add(Triple(L10n.pick(lang, "الميسّر", "Al-Muyassar"), L10n.pick(lang, "مجمع الملك فهد", "King Fahd Complex"), bundle.tafsirMuyassarAr))
            }
            if (bundle.tafsirJalalaynAr.isNotBlank()) {
                add(Triple(L10n.pick(lang, "الجلالين", "Al-Jalalayn"), L10n.pick(lang, "تفسير الجلالين", "Al-Mahalli & As-Suyuti"), bundle.tafsirJalalaynAr))
            }
            if (bundle.uzbekSodik.isNotBlank()) {
                add(Triple("O'zbek", "Shayx Muhammad Sodiq", bundle.uzbekSodik))
            }
            if (bundle.russianKuliev.isNotBlank()) {
                add(Triple("Русский", "Эльмир Кулиев", bundle.russianKuliev))
            }
            if (bundle.englishSahih.isNotBlank()) {
                add(Triple("English", "Sahih International", bundle.englishSahih))
            }
        }
    }
    var selectedEditionIdx by remember(editions) { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.pageBackground,
            border = BorderStroke(1.dp, palette.cardBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("luxury_multi_tafsir_dialog")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.cardTop)
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        AyahRosetteBadge(
                            number = bundle.ayahNumber,
                            palette = palette,
                            useArabicIndic = lang == AppLanguage.ARABIC
                        )
                        Column {
                            Text(
                                text = bundle.surahNameAr.ifBlank { "Surah ${bundle.surahNumber}" },
                                fontFamily = CairoFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.ayahInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "سورة ${bundle.surahNumber} · الآية ${bundle.ayahNumber}",
                                    "Surah ${bundle.surahNumber} · Ayah ${bundle.ayahNumber}"
                                ),
                                fontFamily = CairoFontFamily,
                                fontSize = 11.sp,
                                color = palette.accentGold
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = L10n.pick(lang, "إغلاق", "Close"),
                            tint = palette.mutedInk,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                HorizontalDivider(color = palette.divider, thickness = 0.8.dp)

                // Scrollable body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Built-in Day / Sepia / Night reading toolbar
                    TafsirReadingToolbar(
                        activeTone = tone,
                        palette = palette,
                        tafsirFontSizeSp = tafsirFontSp,
                        lang = lang,
                        onSelectTone = { tone = it },
                        onFontSizeChange = { tafsirFontSp = it }
                    )

                    // Ornamental Ayah Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.ayahFrameBg)
                            .border(1.dp, palette.ayahFrameBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "﴿ ${bundle.uthmaniText} ﴾",
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = (tafsirFontSp + 6).sp,
                            lineHeight = ((tafsirFontSp + 6) * 1.9f).sp,
                            color = palette.ayahInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Audio Recitation Button
                    if (bundle.audioUrl.isNotBlank()) {
                        Button(
                            onClick = onToggleAudio,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.chipSelectedBg,
                                contentColor = palette.chipSelectedInk
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = if (playingAudio) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (playingAudio) {
                                    L10n.pick(lang, "إيقاف التلاوة", "Stop Recitation")
                                } else {
                                    L10n.pick(lang, "استمع للآية (مشاري العفاسي)", "Listen to Ayah (Alafasy)")
                                },
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Tabbed Multi-Tafsir Selector
                    if (editions.isNotEmpty()) {
                        val safeIdx = selectedEditionIdx.coerceIn(0, editions.lastIndex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            editions.forEachIndexed { idx, (tabLabel, _, _) ->
                                val selected = idx == safeIdx
                                Surface(
                                    onClick = { selectedEditionIdx = idx },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) palette.chipSelectedBg else palette.chipUnselectedBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.dp else 0.7.dp,
                                        color = if (selected) palette.accentGold else palette.cardBorder
                                    ),
                                    modifier = Modifier.heightIn(min = 38.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = tabLabel,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) palette.chipSelectedInk else palette.chipUnselectedInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = safeIdx,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "multi_tafsir_dialog_tab"
                        ) { idx ->
                            val (title, subtitle, body) = editions[idx]
                            LuxuryTafsirEditionCard(
                                title = title,
                                subtitle = subtitle,
                                body = body,
                                palette = palette,
                                fontSizeSp = tafsirFontSp
                            )
                        }
                    }
                }

                // Footer Actions
                HorizontalDivider(color = palette.divider, thickness = 0.8.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.cardTop)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onCopy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = L10n.pick(lang, "نسخ", "Copy"),
                            tint = palette.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = onShare,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = L10n.pick(lang, "مشاركة", "Share"),
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = onOpenInMushaf,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.chipSelectedBg,
                            contentColor = palette.chipSelectedInk
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L10n.pick(lang, "فتح في المصحف", "Open in Mushaf"),
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
