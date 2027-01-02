package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.domain.model.QuranReciter
import com.example.domain.quran.QuranSearchNormalizer
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.components.AyahReflectionsJournalDialog
import com.example.ui.components.Icon
import com.example.ui.components.IslamicRosetteOrnament
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.OrnamentalSurahBadge
import com.example.ui.components.noor3dCardEntrance
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldForest
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorVisualSettings
import com.example.viewmodel.NoorViewModel
import kotlin.math.sin

private data class QuranQuickPillarSpec(
    val tag: String,
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

private enum class SurahFilterMode(val key: String) {
    ALL("all"),
    MECCAN("meccan"),
    MEDINAN("medinan"),
    SHORT("short")
}

private data class QuranWordSearchResult(
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val juzNumber: Int,
    val text: String,
    val isLiveMatch: Boolean
)

private data class QuranQuickPageSpec(
    val pageNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val label: String
)

private fun buildHighlightedVerseText(
    text: String,
    query: String,
    highlightColor: Color,
    highlightBackground: Color
) = buildAnnotatedString {
    append(text)
    val ranges = QuranSearchNormalizer.findMatchRanges(text, query)
    for (range in ranges) {
        val safeStart = range.first.coerceIn(0, text.length)
        val safeEnd = (range.last + 1).coerceIn(safeStart, text.length)
        if (safeEnd > safeStart) {
            addStyle(
                style = SpanStyle(
                    color = highlightColor,
                    background = highlightBackground,
                    fontWeight = FontWeight.Bold
                ),
                start = safeStart,
                end = safeEnd
            )
        }
    }
}

@Composable
fun QuranScreen(
    viewModel: NoorViewModel,
    onOpenSurah: (Int) -> Unit,
    onOpenPageAt: ((surahNumber: Int, pageNumber: Int, ayahNumber: Int) -> Unit)? = null,
    onOpenLastReadPage: (() -> Unit)? = null,
    onOpenAudioLibrary: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onOpenHifzAi: () -> Unit = {},
    onOpenTafseer: () -> Unit = {},
    onOpenTajweed: () -> Unit = {},
    onOpenKhatm: () -> Unit = {},
    onOpenGlobalQuranSearch: () -> Unit = {},
    onOpenMakharijLab: () -> Unit = {},
    onOpenVoiceAnalyzer: () -> Unit = {},
    onOpenAsbabAlNuzul: () -> Unit = {},
    onOpenMutashabihat: () -> Unit = {},
    onOpenQuranIrabSarf: () -> Unit = {},
    onOpenWaqfLab: () -> Unit = {},
    onOpenQuranUniverse: () -> Unit = {},
    onOpenMaqamatAcademy: () -> Unit = {},
    onOpenSanadChain: () -> Unit = {},
    onOpenHifzSm2: () -> Unit = {},
    onOpenSharedKhatm: () -> Unit = {},
    onOpenMiraclesProphets: () -> Unit = {},
    onOpenSoulRemedy: () -> Unit = {},
    onOpenCardDesigner: () -> Unit = {},
    onOpenYasserIraqiMaqam: () -> Unit = {},
    onOpenCalligraphyStudio: () -> Unit = {},
    onOpenTopics: () -> Unit = {},
    onOpenCarNightMode: () -> Unit = {},
    onOpenGharibQuran: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val visualSettings = LocalNoorVisualSettings.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.quranBookmarks.collectAsStateWithLifecycle()
    val verseResults by viewModel.verseSearchResults.collectAsStateWithLifecycle()
    val liveVerseResults by viewModel.quranLiveSearchResults.collectAsStateWithLifecycle()
    val isLiveSearching by viewModel.quranLiveSearchLoading.collectAsStateWithLifecycle()
    val liveSearchFailed by viewModel.quranLiveSearchError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val openTarget: (Int, Int, Int) -> Unit = { surahNum, pageNum, ayahNum ->
        val safeSurah = surahNum.coerceIn(1, 114)
        val resolvedPage = if (pageNum in 1..604) {
            pageNum
        } else if (ayahNum > 0) {
            com.example.data.local.catalog.OfflineQuranFullIndex
                .getPageNumberForAyah(context, safeSurah, ayahNum) ?: pageNum
        } else {
            pageNum
        }
        if (onOpenPageAt != null) {
            onOpenPageAt(safeSurah, resolvedPage, ayahNum)
        } else {
            onOpenSurah(safeSurah)
        }
    }

    // 0: Surahs, 1: Juz, 2: Mushaf Pages, 3: Bookmarks
    var activeTab by remember { mutableIntStateOf(0) }
    var surahFilter by remember { mutableStateOf(SurahFilterMode.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var pageInput by remember { mutableStateOf("1") }
    var showReflectionsJournal by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        MushafReadingPatinaStore.ensureLoaded(context)
    }
    val patinaRevision by MushafReadingPatinaStore.revision.collectAsStateWithLifecycle()

    LaunchedEffect(searchQuery) {
        viewModel.searchQuranVerses(searchQuery)
    }

    val trimmedQuery = remember(searchQuery) { searchQuery.trim() }
    val normalizedQuery = remember(trimmedQuery) { QuranSearchNormalizer.normalize(trimmedQuery) }

    val filteredSurahs = remember(trimmedQuery, normalizedQuery, surahFilter) {
        val byFilter = when (surahFilter) {
            SurahFilterMode.ALL -> SurahCatalog.allSurahs
            SurahFilterMode.MECCAN -> SurahCatalog.allSurahs.filter { it.isMeccan }
            SurahFilterMode.MEDINAN -> SurahCatalog.allSurahs.filter { !it.isMeccan }
            SurahFilterMode.SHORT -> SurahCatalog.allSurahs.filter { it.number >= 78 }
        }
        if (trimmedQuery.isEmpty()) byFilter
        else byFilter.filter { surah ->
            surah.number.toString() == trimmedQuery ||
                surah.nameAr.contains(trimmedQuery, ignoreCase = true) ||
                (normalizedQuery.isNotEmpty() && QuranSearchNormalizer.normalize(surah.nameAr).contains(normalizedQuery)) ||
                surah.nameEn.contains(trimmedQuery, ignoreCase = true) ||
                surah.meaningEn.contains(trimmedQuery, ignoreCase = true)
        }
    }

    val unifiedVerseResults = remember(trimmedQuery, verseResults, liveVerseResults) {
        if (trimmedQuery.length < 2) {
            emptyList()
        } else {
            val map = LinkedHashMap<Pair<Int, Int>, QuranWordSearchResult>()
            // Prefer live full-Quran matches (6,236 verses) first
            for (hit in liveVerseResults) {
                val key = hit.surahNumber to hit.ayahNumberInSurah
                map[key] = QuranWordSearchResult(
                    surahNumber = hit.surahNumber,
                    ayahNumber = hit.ayahNumberInSurah,
                    pageNumber = hit.pageNumber,
                    juzNumber = hit.juzNumber,
                    text = hit.matchedText,
                    isLiveMatch = true
                )
            }
            // Merge normalized offline cached & bundled verses (fills gaps & works offline)
            for (v in verseResults) {
                val key = v.surahNumber to v.numberInSurah
                if (!map.containsKey(key)) {
                    map[key] = QuranWordSearchResult(
                        surahNumber = v.surahNumber,
                        ayahNumber = v.numberInSurah,
                        pageNumber = v.pageNumber,
                        juzNumber = v.juzNumber,
                        text = v.textUthmani,
                        isLiveMatch = false
                    )
                }
            }
            map.values.toList()
        }
    }

    val savedPage = prefs.lastReadPage.coerceIn(1, 604)
    val savedPagePercent = ((savedPage * 100f) / 604f).toInt().coerceIn(1, 100)
    val remainingPages = (604 - savedPage).coerceAtLeast(0)
    val savedPageMeta = remember(savedPage) {
        MadinahMushafPageCatalog.pageMeta(savedPage)
    }
    val quickPages = remember(lang) {
        listOf(
            QuranQuickPageSpec(1, 1, 1, L10n.pick(lang, "الفاتحة (ص ١)", "Al-Fatiha (p.1)")),
            QuranQuickPageSpec(42, 2, 255, L10n.pick(lang, "آية الكرسي (ص ٤٢)", "Ayat Al-Kursi (p.42)")),
            QuranQuickPageSpec(293, 18, 1, L10n.pick(lang, "الكهف (ص ٢٩٣)", "Al-Kahf (p.293)")),
            QuranQuickPageSpec(440, 36, 1, L10n.pick(lang, "يس (ص ٤٤٠)", "Ya-Sin (p.440)")),
            QuranQuickPageSpec(562, 67, 1, L10n.pick(lang, "الملك (ص ٥٦٢)", "Al-Mulk (p.562)")),
            QuranQuickPageSpec(582, 78, 1, L10n.pick(lang, "جزء عمّ (ص ٥٨٢)", "Juz Amma (p.582)"))
        )
    }

    // Subtle spatial motion & golden shimmer for the Mushaf Hero card
    val heroAnim = rememberInfiniteTransition(label = "quran_hero_spatial_fx")
    val ambientPhase by heroAnim.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "quran_hero_ambient_phase"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("quran_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "القرآن الكريم", "Holy Quran"),
            subtitle = L10n.pick(lang, "١١٤ سورة · ٣٠ جزءاً · ٦٠٤ صفحة — مصحف المدينة المصوّر", "114 Surahs · 30 Juz · 604 Pages — Madinah Mushaf"),
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onOpenAudioLibrary,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmeraldPrimary.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = "Audio Library", tint = noorColors.goldAccent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("quran_lazy_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. 3D Spatial Luminous "Last Read Page" Mushaf Hero Banner + Live Khatm Telemetry
            item {
                val fxIntensity = visualSettings.effectsIntensity.coerceIn(0.4f, 1.4f)
                val spatialModifier = if (visualSettings.effects3dHeroParallaxEnabled) {
                    Modifier.graphicsLayer {
                        cameraDistance = 18f * density
                        rotationX = sin(ambientPhase) * 1.4f * fxIntensity
                        rotationY = kotlin.math.cos(ambientPhase.toDouble()).toFloat() * 1.8f * fxIntensity
                    }
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(spatialModifier)
                        .testTag("continue_reading_banner")
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(EmeraldDeep, EmeraldForest, Color(0xFF0A2A20))
                            )
                        )
                        .border(1.5.dp, GoldBright.copy(alpha = 0.72f), RoundedCornerShape(24.dp))
                        .clickable {
                            if (onOpenLastReadPage != null) {
                                onOpenLastReadPage()
                            } else {
                                onOpenSurah(savedPageMeta.primarySurahNumber)
                            }
                        }
                ) {
                    // Sacred star halo drawn calmly behind card text (no sweeping flash beam)
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    GoldBright.copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.88f, size.height * 0.22f),
                                radius = size.width * 0.42f
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.22f),
                            radius = size.width * 0.42f
                        )
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.rotate((ambientPhase * 18f) % 360f),
                                contentAlignment = Alignment.Center
                            ) {
                                IslamicRosetteOrnament(size = 46.dp, tint = GoldBright)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, "متابعة القراءة · مصحف المدينة", "Continue Reading · Madinah Mushaf"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GoldBright
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "صفحة $savedPage — سورة ${savedPageMeta.primarySurahNameAr}",
                                        "Page $savedPage — ${savedPageMeta.primarySurahNameEn}"
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "الجزء ${savedPageMeta.juzNumber} · الحزب ${savedPageMeta.hizbNumber} · الآية ${prefs.lastReadAyah}",
                                        "Juz ${savedPageMeta.juzNumber} · Hizb ${savedPageMeta.hizbNumber} · Ayah ${prefs.lastReadAyah}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = GoldBright.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.55f))
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoStories,
                                        contentDescription = L10n.pick(lang, "فتح آخر صفحة قرأتها", "Open last read page"),
                                        tint = GoldBright,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { (savedPage / 604f).coerceIn(0.01f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = GoldBright,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "$savedPagePercent%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldBright
                            )
                        }

                        // Khatm Telemetry Pills inside Hero Banner
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quran_hero_khatm_telemetry"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.8.dp, GoldPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = L10n.pick(lang, "قرأت $savedPage / ٦٠٤ ص", "Read $savedPage / 604 p"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.8.dp, GoldPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = L10n.pick(lang, "متبقي $remainingPages صفحة للختم", "$remainingPages pages to Khatm"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Search Field (Surah names, numbers, and words across all 6,236 Quran verses)
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_search_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("quran_search_clear_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = L10n.pick(lang, "مسح البحث", "Clear search")
                                )
                            }
                        }
                    },
                    placeholder = {
                        Text(
                            L10n.pick(lang, "ابحث عن سورة أو كلمة في القرآن الكريم...", "Search Surah or any word in Quran..."),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            // 5. Index Mode Tabs (Surahs | Juz | Pages | Bookmarks)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "السور", "Surahs"),
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "الأجزاء", "Juz"),
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "الصفحات", "Pages"),
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "العلامات", "Saved"),
                        selected = activeTab == 3,
                        onClick = { activeTab = 3 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Clean Revelation & Juz Amma Filter Chips (Surah Map removed per request)
            if (activeTab == 0) {
                item {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quran_surah_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filters = listOf(
                            SurahFilterMode.ALL to L10n.pick(lang, "الكل (١١٤)", "All (114)"),
                            SurahFilterMode.MECCAN to L10n.pick(lang, "مكية (٨٦)", "Meccan (86)"),
                            SurahFilterMode.MEDINAN to L10n.pick(lang, "مدنية (٢٨)", "Medinan (28)"),
                            SurahFilterMode.SHORT to L10n.pick(lang, "جزء عمّ (٣٧)", "Juz Amma (37)")
                        )
                        items(filters, key = { it.first.key }) { (mode, label) ->
                            val selected = surahFilter == mode
                            Surface(
                                onClick = { surahFilter = mode },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) EmeraldPrimary.copy(alpha = 0.85f) else noorColors.glassSurface.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    width = if (selected) 1.3.dp else 0.9.dp,
                                    color = if (selected) GoldBright else GoldPrimary.copy(alpha = 0.30f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("quran_surah_filter_${mode.key}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live + Normalized Offline Quran Word Search Results (works across all tabs)
            if (trimmedQuery.length >= 2) {
                if (isLiveSearching) {
                    item(key = "quran_word_search_loading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "جاري البحث عن \"$trimmedQuery\" في جميع آيات القرآن...",
                                    "Searching \"$trimmedQuery\" across all 6,236 ayahs..."
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (unifiedVerseResults.isNotEmpty()) {
                    item(key = "quran_word_search_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "الآيات المطابقة (${unifiedVerseResults.size})",
                                        "Matching Ayahs (${unifiedVerseResults.size})"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.goldAccent
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "يعمل دون إنترنت · اضغط على أي آية للانتقال إليها وتظليلها",
                                        "Works offline · Tap any ayah to jump & highlight it"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onOpenGlobalQuranSearch,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("quran_open_global_search_btn")
                            ) {
                                Text(
                                    text = L10n.pick(lang, "مع التفاسير", "With Tafsir"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                    items(
                        unifiedVerseResults.take(30),
                        key = { "v_${it.surahNumber}_${it.ayahNumber}" }
                    ) { v ->
                        val sMeta = SurahCatalog.findSurah(v.surahNumber)
                        val highlighted = remember(v.text, trimmedQuery, noorColors.goldAccent) {
                            buildHighlightedVerseText(
                                text = v.text,
                                query = trimmedQuery,
                                highlightColor = noorColors.goldAccent,
                                highlightBackground = GoldPrimary.copy(alpha = 0.22f)
                            )
                        }
                        LiquidGlassCard(
                            onClick = { openTarget(v.surahNumber, v.pageNumber, v.ayahNumber) },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.testTag("quran_search_verse_${v.surahNumber}_${v.ayahNumber}")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "سورة ${sMeta.nameAr} · الآية ${v.ayahNumber}",
                                            "${sMeta.nameEn} · Ayah ${v.ayahNumber}"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = noorColors.goldAccent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (v.pageNumber in 1..604) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = EmeraldPrimary.copy(alpha = 0.18f),
                                            border = BorderStroke(0.8.dp, EmeraldPrimary.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = L10n.pick(lang, "ص ${v.pageNumber}", "p.${v.pageNumber}"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = highlighted,
                                    fontFamily = if (QuranSearchNormalizer.containsArabic(v.text)) AmiriFontFamily else null,
                                    fontSize = if (QuranSearchNormalizer.containsArabic(v.text)) 19.sp else 14.sp,
                                    lineHeight = if (QuranSearchNormalizer.containsArabic(v.text)) 32.sp else 20.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (activeTab == 0 && filteredSurahs.isNotEmpty()) {
                        item(key = "quran_surah_matches_header") {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "السور المطابقة (${filteredSurahs.size})",
                                    "Matching Surahs (${filteredSurahs.size})"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                } else if (!isLiveSearching && liveSearchFailed) {
                    item(key = "quran_word_search_offline") {
                        LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "لم يتم العثور على \"$trimmedQuery\" في الآيات المحفوظة محلياً. اتصل بالإنترنت للبحث في جميع آيات القرآن (٦٢٣٦ آية).",
                                    "No offline match for \"$trimmedQuery\". Connect to search all 6,236 Quran verses."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (!isLiveSearching && filteredSurahs.isEmpty()) {
                    item(key = "quran_word_search_empty") {
                        LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "لا توجد نتائج مطابقة للكلمة \"$trimmedQuery\".",
                                    "No matching Surahs or Ayahs found for \"$trimmedQuery\"."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        val isCurrentReadSurah = surah.number == savedPageMeta.primarySurahNumber
                        LiquidGlassCard(
                            onClick = { onOpenSurah(surah.number) },
                            goldBorder = isCurrentReadSurah,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .noor3dCardEntrance()
                                .testTag("surah_item_${surah.number}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrnamentalSurahBadge(number = surah.number, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = L10n.pick(lang, "سورة ${surah.nameAr}", surah.nameEn),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isCurrentReadSurah) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = GoldBright.copy(alpha = 0.22f),
                                                border = BorderStroke(0.8.dp, GoldBright)
                                            ) {
                                                Text(
                                                    text = L10n.pick(lang, "قراءتك", "Reading"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GoldBright,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "${if (surah.isMeccan) "مكية" else "مدنية"} · ${surah.verseCount} آية · ص ${surah.startPage}",
                                            "${surah.meaningEn} · ${surah.verseCount} Ayahs · p.${surah.startPage}"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = surah.nameAr,
                                    fontFamily = AmiriFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = noorColors.goldAccent
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = { viewModel.playFullSurahWithReciter(surah.number) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldPrimary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = L10n.pick(lang, "تشغيل السورة", "Play Surah"),
                                            tint = noorColors.goldAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    items((1..30).toList(), key = { "juz_$it" }) { juz ->
                        val info = MadinahMushafPageCatalog.juzStartInfo(juz)
                        val startSurah = SurahCatalog.findSurah(info.surahNumber)
                        val isCurrentJuz = juz == savedPageMeta.juzNumber
                        LiquidGlassCard(
                            onClick = {
                                openTarget(info.surahNumber, info.startPage, info.ayahNumber)
                            },
                            goldBorder = isCurrentJuz,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .noor3dCardEntrance()
                                .testTag("juz_item_$juz")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrnamentalSurahBadge(number = juz, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = L10n.pick(lang, "الجزء $juz", "Juz $juz"),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isCurrentJuz) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = GoldBright.copy(alpha = 0.22f),
                                                border = BorderStroke(0.8.dp, GoldBright)
                                            ) {
                                                Text(
                                                    text = L10n.pick(lang, "قراءتك", "Reading"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GoldBright,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "يبدأ من سورة ${startSurah.nameAr} · الآية ${info.ayahNumber}",
                                            "Starts at ${startSurah.nameEn} · Ayah ${info.ayahNumber}"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "الصفحات: ${info.startPage} — ${info.endPage}",
                                            "Pages: ${info.startPage} — ${info.endPage}"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = noorColors.goldAccent.copy(alpha = 0.9f),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldPrimary.copy(alpha = 0.16f),
                                    border = BorderStroke(0.8.dp, GoldPrimary.copy(alpha = 0.40f))
                                ) {
                                    Text(
                                        text = L10n.pick(lang, "ص ${info.startPage}", "p.${info.startPage}"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = noorColors.goldAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = L10n.pick(lang, "فتح الجزء $juz", "Open Juz $juz"),
                                    tint = noorColors.goldAccent
                                )
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        LiquidGlassCard(goldBorder = true, contentPadding = PaddingValues(18.dp)) {
                            Text(
                                text = L10n.pick(lang, "الانتقال السريع برقم صفحة المصحف (١ — ٦٠٤)", "Mushaf Page Navigation (1 — 604)"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = pageInput,
                                    onValueChange = { s -> pageInput = s.filter { it.isDigit() }.take(3) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    label = { Text(L10n.pick(lang, "رقم الصفحة", "Page Number")) }
                                )
                                Button(
                                    onClick = {
                                        val page = pageInput.toIntOrNull()?.coerceIn(1, 604) ?: 1
                                        val targetMeta = MadinahMushafPageCatalog.pageMeta(page)
                                        openTarget(targetMeta.primarySurahNumber, page, -1)
                                    },
                                    modifier = Modifier.height(52.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                ) {
                                    Text(L10n.pick(lang, "فتح", "Go"))
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            quickPages.forEach { spec ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            openTarget(spec.surahNumber, spec.pageNumber, spec.ayahNumber)
                                        }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(spec.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("p.${spec.pageNumber}", style = MaterialTheme.typography.labelMedium, color = noorColors.goldAccent)
                                }
                            }
                        }
                    }
                }

                3 -> {
                    if (bookmarks.isEmpty()) {
                        item {
                            LiquidGlassCard(contentPadding = PaddingValues(24.dp)) {
                                Text(
                                    text = L10n.pick(lang, "لا توجد علامات مرجعية محفوظة بعد. اضغط على أيقونة العلامة بجانب أي آية أثناء القراءة.", "No saved bookmarks yet. Tap the bookmark icon next to any verse while reading."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(bookmarks, key = { "${it.surahNumber}_${it.ayahNumber}" }) { bm ->
                            LiquidGlassCard(
                                onClick = { openTarget(bm.surahNumber, -1, bm.ayahNumber) },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = noorColors.goldAccent)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = L10n.pick(lang, "سورة ${bm.surahNameAr} · الآية ${bm.ayahNumber}", "${bm.surahNameEn} · Ayah ${bm.ayahNumber}"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = bm.ayahPreview,
                                            fontFamily = AmiriFontFamily,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

    if (showReflectionsJournal) {
        AyahReflectionsJournalDialog(
            defaultSurahRef = L10n.pick(
                lang,
                "سورة ${savedPageMeta.primarySurahNameAr} · الآية ${prefs.lastReadAyah}",
                "${savedPageMeta.primarySurahNameEn} · Ayah ${prefs.lastReadAyah}"
            ),
            onDismiss = { showReflectionsJournal = false }
        )
    }
}


