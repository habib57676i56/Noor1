package com.example.ui.screens.ecosystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.catalog.SurahCatalog
import com.example.data.local.db.LocalAiKnowledgeEntity
import com.example.domain.ai.AiChatSession
import com.example.domain.ai.AiFatwaUiState
import com.example.domain.ai.AiTafsirUiState
import com.example.domain.ai.NoorAiWorkspaceMode
import com.example.domain.ai.NoorFatwaTopic
import com.example.domain.ai.NoorFatwaTopicClassifier
import com.example.ui.components.AyahRosetteBadge
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LuxuryTafsirEditionCard
import com.example.ui.components.TafsirReadingPalette
import com.example.ui.components.TafsirReadingToolbar
import com.example.ui.components.TafsirTone
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NoorAiTopModeTabs(
    selectedMode: NoorAiWorkspaceMode,
    onSelectMode: (NoorAiWorkspaceMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    Surface(
        color = noorColors.glassSurface.copy(alpha = 0.85f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiModeTabButton(
                label = L10n.pick(lang, "المحادثة", "Chat"),
                icon = Icons.AutoMirrored.Rounded.Chat,
                selected = selectedMode == NoorAiWorkspaceMode.CHAT,
                tag = "ai_mode_tab_chat",
                onClick = { onSelectMode(NoorAiWorkspaceMode.CHAT) },
                modifier = Modifier.weight(1f)
            )
            AiModeTabButton(
                label = L10n.pick(lang, "تفسير القرآن", "Quran Tafsir"),
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                selected = selectedMode == NoorAiWorkspaceMode.TAFSIR,
                tag = "ai_mode_tab_tafsir",
                onClick = { onSelectMode(NoorAiWorkspaceMode.TAFSIR) },
                modifier = Modifier.weight(1f)
            )
            AiModeTabButton(
                label = L10n.pick(lang, "الفتاوى", "Fatwas"),
                icon = Icons.Rounded.Balance,
                selected = selectedMode == NoorAiWorkspaceMode.FATWA,
                tag = "ai_mode_tab_fatwa",
                onClick = { onSelectMode(NoorAiWorkspaceMode.FATWA) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AiModeTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val shape = RoundedCornerShape(14.dp)
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(GoldBright, GoldPrimary))
    } else {
        Brush.horizontalGradient(
            listOf(
                noorColors.glassSurface.copy(alpha = 0.65f),
                noorColors.glassSurface.copy(alpha = 0.45f)
            )
        )
    }
    val fg = if (selected) EmeraldDeep else MaterialTheme.colorScheme.onSurface
    val borderColor = if (selected) GoldBright else noorColors.glassBorderBottom

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NoorAiTafsirPanel(
    state: AiTafsirUiState,
    onSelectSurahAyah: (Int, Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchQuran: (String) -> Unit,
    onPinTafsir: () -> Unit,
    onAskAiAboutAyah: (String) -> Unit,
    onCopyTafsir: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val quickSurahs = remember {
        SurahCatalog.allSurahs
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("ai_tafsir_panel"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Quran online / offline
        item(key = "tafsir_search_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(noorColors.glassSurface.copy(alpha = 0.90f))
                    .border(0.9.dp, GoldPrimary.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "تفسير القرآن الكريم (مباشر بالإنترنت + محلي)",
                            "Quran Tafsir (Online + Offline)"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (state.isOnlineResult) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (state.isOnlineResult) SemanticSuccess else SemanticWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (state.isOnlineResult) {
                                L10n.pick(lang, "مباشر", "Live")
                            } else {
                                L10n.pick(lang, "محلي", "Local")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.isOnlineResult) SemanticSuccess else SemanticWarning,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = L10n.pick(lang, "ابحث في القرآن (كلمة أو اسم سورة)...", "Search Quran or Surah..."),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tafsir_search_input"),
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchQuran(state.searchQuery) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = noorColors.glassBorderBottom
                        )
                    )
                    Button(
                        onClick = { onSearchQuran(state.searchQuery) },
                        enabled = state.searchQuery.trim().length >= 2 && !state.isSearchingQuran,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tafsir_search_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = EmeraldDeep
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = L10n.pick(lang, "بحث", "Search"), modifier = Modifier.size(18.dp))
                    }
                }

                // Surah selector strip
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(quickSurahs, key = { it.number }) { surah ->
                        LiquidGlassChip(
                            label = "${surah.number}. ${L10n.pick(lang, surah.nameAr, surah.nameEn)}",
                            selected = surah.number == state.surahNumber,
                            onClick = { onSelectSurahAyah(surah.number, 1) }
                        )
                    }
                }

                // Ayah Stepper row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (state.ayahNumber > 1) {
                                onSelectSurahAyah(state.surahNumber, state.ayahNumber - 1)
                            } else if (state.surahNumber > 1) {
                                val prevMeta = SurahCatalog.findSurah(state.surahNumber - 1)
                                onSelectSurahAyah(prevMeta.number, prevMeta.verseCount)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tafsir_prev_ayah_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = L10n.pick(lang, "الآية السابقة", "Previous Ayah"),
                            tint = GoldPrimary
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "سورة ${state.surahNameAr} (${state.surahNumber})",
                                "Surah ${state.surahNameEn} (${state.surahNumber})"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "الآية ${state.ayahNumber} من ${state.maxAyahsInSurah}",
                                "Ayah ${state.ayahNumber} of ${state.maxAyahsInSurah}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.goldAccent
                        )
                    }

                    IconButton(
                        onClick = {
                            if (state.ayahNumber < state.maxAyahsInSurah) {
                                onSelectSurahAyah(state.surahNumber, state.ayahNumber + 1)
                            } else if (state.surahNumber < 114) {
                                onSelectSurahAyah(state.surahNumber + 1, 1)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tafsir_next_ayah_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = L10n.pick(lang, "الآية التالية", "Next Ayah"),
                            tint = GoldPrimary
                        )
                    }
                }
            }
        }

        // Quran search hits if present
        if (state.isSearchingQuran) {
            item(key = "tafsir_searching_indicator") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = GoldPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(lang, "جاري البحث في آيات القرآن الكريم...", "Searching Quran verses..."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.searchHits.isNotEmpty()) {
            item(key = "tafsir_search_hits_header") {
                Text(
                    text = L10n.pick(lang, "نتائج البحث (${state.searchHits.size})", "Search Results (${state.searchHits.size})"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
            }
            items(state.searchHits.take(6), key = { "${it.surahNumber}:${it.ayahNumberInSurah}" }) { hit ->
                Surface(
                    color = noorColors.glassSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .clickable { onSelectSurahAyah(hit.surahNumber, hit.ayahNumberInSurah) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${hit.surahNameAr} — الآية ${hit.ayahNumberInSurah}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = hit.matchedText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Main Ayah + Tafsir Display Card (Upgraded Day / Sepia / Night Editorial Experience)
        item(key = "tafsir_content_card") {
            var readerTone by remember { mutableStateOf(if (noorColors.isDark) TafsirTone.NIGHT else TafsirTone.DAY) }
            var tafsirFontSp by remember { mutableIntStateOf(16) }
            val tafsirPalette = remember(readerTone) { TafsirReadingPalette.forTone(readerTone) }

            val editions = remember(state.tafsirMuyassarAr, state.tafsirJalalaynAr, state.translationText, lang) {
                buildList {
                    if (state.tafsirMuyassarAr.isNotBlank()) {
                        add(Triple(L10n.pick(lang, "الميسّر", "Al-Muyassar"), L10n.pick(lang, "مجمع الملك فهد", "King Fahd Complex"), state.tafsirMuyassarAr))
                    }
                    if (state.tafsirJalalaynAr.isNotBlank()) {
                        add(Triple(L10n.pick(lang, "الجلالين", "Al-Jalalayn"), L10n.pick(lang, "تفسير الجلالين", "Classic Commentary"), state.tafsirJalalaynAr))
                    }
                    if (state.translationText.isNotBlank() && lang.code != "ar") {
                        add(Triple(L10n.pick(lang, "الترجمة", "Translation"), L10n.pick(lang, "الترجمة المعتمدة", "Verified"), state.translationText))
                    }
                }
            }
            var selectedEditionIdx by remember(editions) { mutableIntStateOf(0) }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = tafsirPalette.pageBackground,
                border = BorderStroke(1.dp, tafsirPalette.cardBorder),
                shadowElevation = if (tafsirPalette.tone == TafsirTone.NIGHT) 0.dp else 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header with Rosette & Surah Metadata
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AyahRosetteBadge(
                            number = state.ayahNumber,
                            palette = tafsirPalette,
                            useArabicIndic = lang.code == "ar"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "سورة ${state.surahNameAr} · الآية ${state.ayahNumber}",
                                    "Surah ${state.surahNameEn} · Ayah ${state.ayahNumber}"
                                ),
                                fontFamily = CairoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = tafsirPalette.ayahInk
                            )
                            Text(
                                text = state.sourceLabelAr,
                                fontFamily = CairoFontFamily,
                                fontSize = 11.sp,
                                color = tafsirPalette.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = tafsirPalette.accentGold
                            )
                        }
                    }

                    // Dedicated Day / Sepia / Night Toolbar + Font Stepper
                    TafsirReadingToolbar(
                        activeTone = readerTone,
                        palette = tafsirPalette,
                        tafsirFontSizeSp = tafsirFontSp,
                        lang = lang,
                        onSelectTone = { readerTone = it },
                        onFontSizeChange = { tafsirFontSp = it }
                    )

                    if (state.uthmaniText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tafsirPalette.ayahFrameBg)
                                .border(1.dp, tafsirPalette.ayahFrameBorder, RoundedCornerShape(18.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "﴿ ${state.uthmaniText} ﴾",
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = (tafsirFontSp + 6).sp,
                                lineHeight = ((tafsirFontSp + 6) * 1.92f).sp,
                                color = tafsirPalette.ayahInk,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (editions.isNotEmpty()) {
                        val safeIdx = selectedEditionIdx.coerceIn(0, editions.lastIndex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            editions.forEachIndexed { idx, (label, _, _) ->
                                val selected = idx == safeIdx
                                Surface(
                                    onClick = { selectedEditionIdx = idx },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) tafsirPalette.chipSelectedBg else tafsirPalette.chipUnselectedBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.dp else 0.7.dp,
                                        color = if (selected) tafsirPalette.accentGold else tafsirPalette.cardBorder
                                    ),
                                    modifier = Modifier.heightIn(min = 38.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) tafsirPalette.chipSelectedInk else tafsirPalette.chipUnselectedInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = safeIdx,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "ai_tafsir_edition_tab"
                        ) { idx ->
                            val (title, subtitle, body) = editions[idx]
                            LuxuryTafsirEditionCard(
                                title = title,
                                subtitle = subtitle,
                                body = body,
                                palette = tafsirPalette,
                                fontSizeSp = tafsirFontSp
                            )
                        }
                    }

                    if (!state.errorMessage.isNullOrBlank()) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticWarning
                        )
                    }

                    HorizontalDivider(color = tafsirPalette.divider, thickness = 0.75.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPinTafsir,
                            border = BorderStroke(1.dp, tafsirPalette.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tafsir_pin_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp), tint = tafsirPalette.accentGold)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = L10n.pick(lang, "تثبيت بالسجل", "Pin"),
                                style = MaterialTheme.typography.labelMedium,
                                color = tafsirPalette.ayahInk,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val combined = "${state.surahNameAr} (${state.ayahNumber})\n${state.uthmaniText}\n\n${state.tafsirMuyassarAr}\n${state.tafsirJalalaynAr}".trim()
                                onCopyTafsir(combined)
                            },
                            border = BorderStroke(1.dp, tafsirPalette.cardBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tafsir_copy_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = L10n.pick(lang, "نسخ", "Copy"),
                                tint = tafsirPalette.accentPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Button(
                            onClick = {
                                onAskAiAboutAyah("ما تفسير وفوائد سورة ${state.surahNameAr} آية ${state.ayahNumber}؟")
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .testTag("tafsir_ask_ai_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = EmeraldDeep
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = L10n.pick(lang, "اسأل نور عنها", "Ask AI"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoorAiFatwaPanel(
    state: AiFatwaUiState,
    approvedKnowledge: List<LocalAiKnowledgeEntity>,
    onSelectTopic: (NoorFatwaTopic) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchFatwas: (String) -> Unit,
    onPinFatwa: (question: String, answerAr: String, sourceRef: String, scholarlyNote: String) -> Unit,
    onAskAiFollowUp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    val filteredFatwas = remember(approvedKnowledge, state.selectedTopic, state.searchQuery) {
        val eligible = approvedKnowledge.filter { NoorFatwaTopicClassifier.isFatwaEligible(it) }
        val byTopic = if (state.selectedTopic == NoorFatwaTopic.ALL) {
            eligible
        } else {
            eligible.filter { NoorFatwaTopicClassifier.topicFor(it) == state.selectedTopic }
        }
        val q = state.searchQuery.trim().lowercase()
        if (q.isBlank()) {
            byTopic.take(25)
        } else {
            byTopic.filter {
                it.titleAr.lowercase().contains(q) ||
                    it.questionAr.lowercase().contains(q) ||
                    it.answerAr.lowercase().contains(q) ||
                    it.keywords.lowercase().contains(q) ||
                    it.questionEn.lowercase().contains(q)
            }.take(25)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("ai_fatwa_panel"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "fatwa_header_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(noorColors.glassSurface.copy(alpha = 0.92f))
                    .border(0.9.dp, GoldPrimary.copy(alpha = 0.34f), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = L10n.pick(lang, "الفتاوى الموثّقة والأدلة الشرعية", "Verified Fatwas & Evidence"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                    if (state.isLoadingOnline) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = GoldPrimary)
                    } else if (state.onlineHadithEvidence.isNotEmpty() || state.onlineQuranHits.isNotEmpty()) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = SemanticSuccess, modifier = Modifier.size(16.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = L10n.pick(lang, "ابحث في الفتاوى والأحكام (زكاة، ميراث، صلاة)...", "Search Fatwas (Zakat, Inheritance, Salah)..."),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fatwa_search_input"),
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchFatwas(state.searchQuery) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = noorColors.glassBorderBottom
                        )
                    )
                    Button(
                        onClick = { onSearchFatwas(state.searchQuery) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("fatwa_search_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = EmeraldDeep
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = L10n.pick(lang, "بحث", "Search"), modifier = Modifier.size(18.dp))
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(NoorFatwaTopic.entries, key = { it.key }) { topic ->
                        LiquidGlassChip(
                            label = L10n.pick(lang, topic.labelAr, topic.labelEn),
                            selected = state.selectedTopic == topic,
                            onClick = { onSelectTopic(topic) }
                        )
                    }
                }
            }
        }

        // Local verified Fatwas list
        items(filteredFatwas, key = { it.id }) { entry ->
            var expanded by remember(entry.id) { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(noorColors.glassSurface.copy(alpha = 0.93f))
                    .border(0.9.dp, GoldPrimary.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                    .clickable { expanded = !expanded }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = L10n.pick(lang, entry.questionAr, entry.questionEn.ifBlank { entry.questionAr }),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SemanticSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = L10n.pick(lang, entry.answerAr, entry.answerEn.ifBlank { entry.answerAr }),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (expanded) 40 else 4,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "المصدر: ${entry.sourceRef}",
                    style = MaterialTheme.typography.labelSmall,
                    color = noorColors.goldAccent
                )

                AnimatedVisibility(visible = expanded && entry.scholarlyNotes.isNotBlank()) {
                    Text(
                        text = "ملاحظة العلماء: ${entry.scholarlyNotes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onPinFatwa(entry.questionAr, entry.answerAr, entry.sourceRef, entry.scholarlyNotes)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("fatwa_pin_btn_${entry.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(15.dp), tint = GoldPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text(L10n.pick(lang, "تثبيت", "Pin"), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onAskAiFollowUp(entry.questionAr) },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("fatwa_ask_ai_${entry.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(L10n.pick(lang, "مناقشة مع نور", "Discuss"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Live online Hadith & Quranic evidence fetched via internet
        if (state.onlineHadithEvidence.isNotEmpty() || state.onlineQuranHits.isNotEmpty()) {
            item(key = "fatwa_online_evidence_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(EmeraldDeep.copy(alpha = 0.25f))
                        .border(1.dp, SemanticSuccess.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(14.dp)
                        .testTag("fatwa_online_evidence_section"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = SemanticSuccess, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "أدلة حيّة من الحديث والقرآن (متصل بالإنترنت)",
                                "Live Hadith & Quranic Evidence (Online)"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SemanticSuccess
                        )
                    }

                    state.onlineQuranHits.forEach { hit ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(noorColors.glassSurface.copy(alpha = 0.85f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "آية: ${hit.surahNameAr} (${hit.ayahNumberInSurah})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = hit.matchedText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    state.onlineHadithEvidence.forEach { hadith ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(noorColors.glassSurface.copy(alpha = 0.85f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = hadith.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = hadith.hadithText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (hadith.explanation.isNotBlank()) {
                                Text(
                                    text = hadith.explanation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${hadith.attribution} · الدرجة: ${hadith.grade}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SemanticSuccess
                            )
                            OutlinedButton(
                                onClick = {
                                    onPinFatwa(
                                        hadith.title,
                                        "${hadith.hadithText}\n\n${hadith.explanation}",
                                        "${hadith.attribution} (${hadith.grade})",
                                        "دليل حديثي موثّق عبر HadeethEnc"
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(15.dp), tint = GoldPrimary)
                                Spacer(Modifier.width(4.dp))
                                Text(L10n.pick(lang, "تثبيت الدليل بالسجل", "Pin Evidence"))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoorAiHistorySheet(
    sessions: List<AiChatSession>,
    activeSessionId: String?,
    onDismiss: () -> Unit,
    onSelectSession: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onClearUnpinned: () -> Unit,
    onNewChat: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    val filtered = remember(sessions, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) sessions
        else sessions.filter { s ->
            s.title.lowercase().contains(q) ||
                s.messages.any { m ->
                    m.query.lowercase().contains(q) || m.answerAr.lowercase().contains(q)
                }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = noorColors.bgMid
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 280.dp, max = 560.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("ai_history_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "سجل المحادثات والأسئلة (${sessions.size})",
                            "Chat & Questions History (${sessions.size})"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = L10n.pick(lang, "إغلاق", "Close"))
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = {
                    Text(
                        text = L10n.pick(lang, "ابحث في السجل والأسئلة السابقة...", "Search saved chats..."),
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_history_search_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onNewChat()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_history_new_chat_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AddComment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(L10n.pick(lang, "محادثة جديدة", "New Chat"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onClearUnpinned,
                    enabled = sessions.any { !it.isPinned },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_history_clear_unpinned_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = SemanticError)
                    Spacer(Modifier.width(5.dp))
                    Text(L10n.pick(lang, "مسح غير المثبت", "Clear Unpinned"), style = MaterialTheme.typography.labelMedium)
                }
            }

            HorizontalDivider(color = noorColors.glassBorderBottom.copy(alpha = 0.4f))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "لا توجد محادثات محفوظة بعد — اسأل ذكاء نور وسيُحفظ سؤالك تلقائياً.",
                            "No saved chats yet — your questions are auto-saved here."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filtered, key = { it.id }) { session ->
                        val isActive = session.id == activeSessionId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isActive) GoldPrimary.copy(alpha = 0.16f)
                                    else noorColors.glassSurface.copy(alpha = 0.88f)
                                )
                                .border(
                                    width = if (session.isPinned || isActive) 1.dp else 0.7.dp,
                                    color = if (session.isPinned) GoldPrimary else noorColors.glassBorderBottom,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    onSelectSession(session.id)
                                    onDismiss()
                                }
                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                                .testTag("ai_history_item_${session.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (session.isPinned) GoldPrimary.copy(alpha = 0.22f)
                                        else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (session.isPinned) Icons.Rounded.Bookmark else Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = null,
                                    tint = if (session.isPinned) GoldPrimary else noorColors.goldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${session.messages.size} ${L10n.pick(lang, "سؤال", "Q")} · ${dateFormat.format(Date(session.updatedAtMillis))}" +
                                        if (session.isPinned) L10n.pick(lang, " · مثبّت", " · Pinned") else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (session.isPinned) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = { onTogglePin(session.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ai_history_pin_${session.id}")
                            ) {
                                Icon(
                                    imageVector = if (session.isPinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = L10n.pick(lang, "تثبيت", "Pin"),
                                    tint = if (session.isPinned) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ai_history_delete_${session.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = L10n.pick(lang, "حذف", "Delete"),
                                    tint = SemanticError
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
