package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.catalog.SurahCatalog
import com.example.domain.model.QuranReciter
import com.example.ui.components.IslamicRosetteOrnament
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.OrnamentalSurahBadge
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
import com.example.viewmodel.NoorViewModel

private data class QuranFeatureTileSpec(
    val tag: String,
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun QuranScreen(
    viewModel: NoorViewModel,
    onOpenSurah: (Int) -> Unit,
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
    onOpenCalligraphyStudio: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
    val bookmarks by viewModel.quranBookmarks.collectAsStateWithLifecycle()
    val verseResults by viewModel.verseSearchResults.collectAsStateWithLifecycle()

    // 0: Surahs, 1: Juz & Hizb, 2: Mushaf Pages, 3: Bookmarks
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var pageInput by remember { mutableStateOf("1") }
    var featuresExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        viewModel.searchQuranVerses(searchQuery)
    }

    val filteredSurahs = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) SurahCatalog.allSurahs
        else SurahCatalog.allSurahs.filter {
            it.nameAr.contains(q, ignoreCase = true) ||
                it.nameEn.contains(q, ignoreCase = true) ||
                it.meaningEn.contains(q, ignoreCase = true) ||
                it.number.toString() == q
        }
    }

    val savedPage = prefs.lastReadPage.coerceIn(1, 604)
    val savedPagePercent = ((savedPage * 100f) / 604f).toInt().coerceIn(1, 100)
    val savedPageMeta = remember(savedPage) {
        com.example.data.local.catalog.MadinahMushafPageCatalog.pageMeta(savedPage)
    }
    val surahsByJuz = remember { SurahCatalog.allSurahs.groupBy { it.startJuz } }
    val quickPages = remember(lang) {
        listOf(
            1 to L10n.pick(lang, "الفاتحة (ص ١)", "Al-Fatiha (p.1)"),
            293 to L10n.pick(lang, "الكهف (ص ٢٩٣)", "Al-Kahf (p.293)"),
            440 to L10n.pick(lang, "يس (ص ٤٤٠)", "Ya-Sin (p.440)"),
            562 to L10n.pick(lang, "الملك (ص ٥٦٢)", "Al-Mulk (p.562)"),
            582 to L10n.pick(lang, "جزء عمّ (ص ٥٨٢)", "Juz Amma (p.582)")
        )
    }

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
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Prominent Top "Last Read Page" Banner right above the Surah list
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continue_reading_banner")
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldForest, Color(0xFF0A2A20))))
                        .border(1.4.dp, GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                        .clickable {
                            if (onOpenLastReadPage != null) {
                                onOpenLastReadPage()
                            } else {
                                onOpenSurah(savedPageMeta.primarySurahNumber)
                            }
                        }
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IslamicRosetteOrnament(size = 44.dp, tint = GoldBright)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, "آخر صفحة قرأتها · اضغط للفتح", "Last Read Page · Tap to Open"),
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
                                        "الجزء ${savedPageMeta.juzNumber} · الآية ${prefs.lastReadAyah} · مصحف المدينة المصوّر",
                                        "Juz ${savedPageMeta.juzNumber} · Ayah ${prefs.lastReadAyah} · Madinah Mushaf"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.86f)
                                )
                            }
                            Icon(
                                Icons.Rounded.AutoStories,
                                contentDescription = L10n.pick(lang, "فتح آخر صفحة قرأتها", "Open last read page"),
                                tint = GoldBright,
                                modifier = Modifier.size(30.dp)
                            )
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
                                    .height(6.dp)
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
                    }
                }
            }

            // Celebrated Mashayikh & Audio Library Card with Instant Reciter Switcher
            item {
                LiquidGlassCard(
                    goldBorder = true,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenAudioLibrary)
                                .padding(2.dp)
                                .testTag("quran_open_audio_library_btn"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = noorColors.goldAccent)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "${prefs.quranReciter.nameAr} والمكتبة الصوتية",
                                            "${prefs.quranReciter.nameEn} — Audio Library"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.goldAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = GoldPrimary.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = L10n.pick(
                                                lang,
                                                "${QuranReciter.entries.size} قارئ",
                                                "${QuranReciter.entries.size} Reciters"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = noorColors.goldAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "مشايخ الحرمين ومصر · تلاوات كاملة ومؤقت النوم والتحميل دون نت",
                                        "Master Mashayikh · Full 114-Surah streaming, sleep timer & offline cache"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Open Audio", tint = noorColors.goldAccent)
                        }

                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quran_screen_reciters_strip"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(QuranReciter.entries, key = { it.id }) { reciter ->
                                val isSelected = prefs.quranReciter == reciter
                                Surface(
                                    onClick = { viewModel.setQuranReciter(reciter) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        GoldPrimary.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.42f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) GoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                    ),
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("quran_quick_reciter_${reciter.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = L10n.pick(lang, "القارئ المحدد", "Selected Reciter"),
                                                tint = GoldBright,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = L10n.pick(lang, reciter.nameAr, reciter.nameEn),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) GoldBright else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Holy Quran Features & Additions Hub (Tafseer, Tajweed, Hifz AI, Khatm & Quran Sciences)
            item {
                val arrowRotation by animateFloatAsState(
                    targetValue = if (featuresExpanded) 180f else 0f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                    label = "quran_features_arrow_rotation"
                )
                val coreFeatures = remember(lang) {
                    listOf(
                        QuranFeatureTileSpec(
                            tag = "tafseer",
                            title = L10n.pick(lang, "التفسير", "Tafseer"),
                            icon = Icons.Rounded.MenuBook,
                            tint = GoldBright,
                            onClick = onOpenTafseer
                        ),
                        QuranFeatureTileSpec(
                            tag = "tajweed",
                            title = L10n.pick(lang, "التجويد", "Tajweed"),
                            icon = Icons.Rounded.RecordVoiceOver,
                            tint = EmeraldSoft,
                            onClick = onOpenTajweed
                        ),
                        QuranFeatureTileSpec(
                            tag = "hifz",
                            title = L10n.pick(lang, "التحفيظ AI", "Hifz AI"),
                            icon = Icons.Rounded.Mic,
                            tint = Color(0xFFFF8A65),
                            onClick = onOpenHifzAi
                        ),
                        QuranFeatureTileSpec(
                            tag = "khatm",
                            title = L10n.pick(lang, "الختمة", "Khatm"),
                            icon = Icons.Rounded.NightsStay,
                            tint = Color(0xFF4DD0E1),
                            onClick = onOpenKhatm
                        )
                    )
                }
                val advancedFeatures = remember(lang, globalConfig) {
                    buildList {
                        add(
                            QuranFeatureTileSpec(
                                tag = "search",
                                title = L10n.pick(lang, "الباحث القرآني", "Quran Search"),
                                icon = Icons.Rounded.TravelExplore,
                                tint = GoldBright,
                                onClick = onOpenGlobalQuranSearch
                            )
                        )
                        add(
                            QuranFeatureTileSpec(
                                tag = "sm2",
                                title = L10n.pick(lang, "بطاقات SM-2", "Hifz SM-2"),
                                icon = Icons.Rounded.Psychology,
                                tint = Color(0xFFBA68C8),
                                onClick = onOpenHifzSm2
                            )
                        )
                        add(
                            QuranFeatureTileSpec(
                                tag = "makharij",
                                title = L10n.pick(lang, "مختبر المخارج", "Makharij Lab"),
                                icon = Icons.Rounded.RecordVoiceOver,
                                tint = EmeraldSoft,
                                onClick = onOpenMakharijLab
                            )
                        )
                        add(
                            QuranFeatureTileSpec(
                                tag = "voice",
                                title = L10n.pick(lang, "ميزان المدود", "Voice Madd"),
                                icon = Icons.Rounded.GraphicEq,
                                tint = Color(0xFF4FC3F7),
                                onClick = onOpenVoiceAnalyzer
                            )
                        )
                        add(
                            QuranFeatureTileSpec(
                                tag = "asbab",
                                title = L10n.pick(lang, "أسباب النزول", "Asbab Nuzul"),
                                icon = Icons.Rounded.MenuBook,
                                tint = GoldPrimary,
                                onClick = onOpenAsbabAlNuzul
                            )
                        )
                        if (globalConfig.featureMutashabihatSeerahEnabled) {
                            add(
                                QuranFeatureTileSpec(
                                    tag = "mutashabihat",
                                    title = L10n.pick(lang, "متشابهات القرآن", "Mutashabihat"),
                                    icon = Icons.Rounded.CompareArrows,
                                    tint = Color(0xFF81C784),
                                    onClick = onOpenMutashabihat
                                )
                            )
                        }
                        if (globalConfig.featureIrabSarfEnabled) {
                            add(
                                QuranFeatureTileSpec(
                                    tag = "irab",
                                    title = L10n.pick(lang, "إعراب وصرف", "I'rab & Sarf"),
                                    icon = Icons.Rounded.Spellcheck,
                                    tint = Color(0xFFFFB74D),
                                    onClick = onOpenQuranIrabSarf
                                )
                            )
                        }
                        add(
                            QuranFeatureTileSpec(
                                tag = "waqf",
                                title = L10n.pick(lang, "الوقف والابتداء", "Waqf Lab"),
                                icon = Icons.Rounded.AutoAwesome,
                                tint = Color(0xFFE57373),
                                onClick = onOpenWaqfLab
                            )
                        )
                        if (globalConfig.featureQuranUniverseEnabled) {
                            add(
                                QuranFeatureTileSpec(
                                    tag = "universe",
                                    title = L10n.pick(lang, "مجرة الجذور", "Root Galaxy"),
                                    icon = Icons.Rounded.Hub,
                                    tint = Color(0xFF64B5F6),
                                    onClick = onOpenQuranUniverse
                                )
                            )
                        }
                        add(
                            QuranFeatureTileSpec(
                                tag = "maqamat",
                                title = L10n.pick(lang, "المقامات الـ٧", "7 Maqamat"),
                                icon = Icons.Rounded.GraphicEq,
                                tint = Color(0xFF9575CD),
                                onClick = onOpenMaqamatAcademy
                            )
                        )
                        add(
                            QuranFeatureTileSpec(
                                tag = "sanad",
                                title = L10n.pick(lang, "شجرة الإسناد", "Sanad Tree"),
                                icon = Icons.Rounded.Hub,
                                tint = EmeraldSoft,
                                onClick = onOpenSanadChain
                            )
                        )
                        add(
                            QuranFeatureTileSpec(
                                tag = "shared_khatm",
                                title = L10n.pick(lang, "ختمة جماعية", "Shared Khatm"),
                                icon = Icons.Rounded.Groups,
                                tint = Color(0xFF4DB6AC),
                                onClick = onOpenSharedKhatm
                            )
                        )
                        add(
                            QuranFeatureTileSpec(
                                tag = "dosari_maqam",
                                title = L10n.pick(lang, "مقام الدوسري", "Dosari Maqam"),
                                icon = Icons.Rounded.Headphones,
                                tint = GoldBright,
                                onClick = onOpenYasserIraqiMaqam
                            )
                        )
                        if (globalConfig.featureMiraclesProphetsEnabled) {
                            add(
                                QuranFeatureTileSpec(
                                    tag = "miracles",
                                    title = L10n.pick(lang, "الإعجاز والأنبياء", "Miracles"),
                                    icon = Icons.Rounded.Science,
                                    tint = Color(0xFF7986CB),
                                    onClick = onOpenMiraclesProphets
                                )
                            )
                        }
                        if (globalConfig.featureSoulRemedyEnabled) {
                            add(
                                QuranFeatureTileSpec(
                                    tag = "soul_remedy",
                                    title = L10n.pick(lang, "دواء القلوب", "Soul Remedy"),
                                    icon = Icons.Rounded.Favorite,
                                    tint = Color(0xFFF06292),
                                    onClick = onOpenSoulRemedy
                                )
                            )
                        }
                        add(
                            QuranFeatureTileSpec(
                                tag = "cards",
                                title = L10n.pick(lang, "بطاقات آيات", "Verse Cards"),
                                icon = Icons.Rounded.Palette,
                                tint = Color(0xFFFFD54F),
                                onClick = onOpenCardDesigner
                            )
                        )
                        if (globalConfig.featureCalligraphyEnabled) {
                            add(
                                QuranFeatureTileSpec(
                                    tag = "calligraphy",
                                    title = L10n.pick(lang, "مرسم التذهيب", "Calligraphy"),
                                    icon = Icons.Rounded.Brush,
                                    tint = GoldPrimary,
                                    onClick = onOpenCalligraphyStudio
                                )
                            )
                        }
                    }
                }

                LiquidGlassCard(
                    strong = true,
                    goldBorder = true,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("quran_features_hub_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "ميزات وإضافات القرآن الكريم",
                                    "Holy Quran Features & Extensions"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "التفسير، التجويد، التحفيظ، أسباب النزول، المتشابهات والختمة",
                                    "Tafseer, Tajweed, Hifz AI, Asbab Nuzul, Mutashabihat & Khatm"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { featuresExpanded = !featuresExpanded },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.16f))
                                .border(1.dp, GoldPrimary.copy(alpha = 0.45f), CircleShape)
                                .testTag("quran_features_expand_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = L10n.pick(
                                    lang,
                                    "عرض جميع ميزات القرآن",
                                    "Show all Quran features"
                                ),
                                tint = noorColors.goldAccent,
                                modifier = Modifier.rotate(arrowRotation)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Core 4 Quran Pillars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        coreFeatures.forEach { spec ->
                            QuranFeatureMiniTile(
                                spec = spec,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Smoothly expandable grid of all advanced Quran sciences & additions
                    AnimatedVisibility(
                        visible = featuresExpanded,
                        enter = expandVertically(
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                        ) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quran_features_expanded_grid")
                        ) {
                            advancedFeatures.chunked(3).forEach { rowSpecs ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowSpecs.forEach { spec ->
                                        QuranFeatureMiniTile(
                                            spec = spec,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(3 - rowSpecs.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EmeraldPrimary.copy(alpha = 0.14f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                            .clickable { featuresExpanded = !featuresExpanded }
                            .padding(vertical = 12.dp, horizontal = 12.dp)
                            .testTag("quran_features_more_pill"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (featuresExpanded) {
                                L10n.pick(lang, "طيّ إضافات القرآن", "Show Fewer Extensions")
                            } else {
                                L10n.pick(
                                    lang,
                                    "عرض جميع إضافات وعلوم القرآن (${advancedFeatures.size})",
                                    "Explore All Quran Sciences & Add-ons (${advancedFeatures.size})"
                                )
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = noorColors.goldAccent,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(arrowRotation)
                        )
                    }
                }
            }

            // Search Field
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = {
                        Text(
                            L10n.pick(lang, "ابحث عن سورة أو رقم أو آية محفوظة...", "Search Surah, number, or cached Ayah..."),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                )
            }

            // Tabs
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

            // Cached Verse Search Matches
            if (searchQuery.trim().length >= 2 && verseResults.isNotEmpty()) {
                item {
                    Text(
                        text = L10n.pick(lang, "نتائج الآيات (${verseResults.size})", "Matching Ayahs (${verseResults.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                }
                items(verseResults.take(10), key = { "v_${it.surahNumber}_${it.numberInSurah}" }) { v ->
                    val sMeta = SurahCatalog.findSurah(v.surahNumber)
                    LiquidGlassCard(
                        onClick = { onOpenSurah(v.surahNumber) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, "سورة ${sMeta.nameAr} · الآية ${v.numberInSurah}", "${sMeta.nameEn} · Ayah ${v.numberInSurah}"),
                            style = MaterialTheme.typography.labelMedium,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = v.textUthmani,
                            fontFamily = AmiriFontFamily,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        LiquidGlassCard(
                            onClick = { onOpenSurah(surah.number) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("surah_item_${surah.number}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrnamentalSurahBadge(number = surah.number, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = L10n.pick(lang, "سورة ${surah.nameAr}", surah.nameEn),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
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
                                            contentDescription = "Play Surah",
                                            tint = noorColors.goldAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    items((1..30).toList(), key = { it }) { juz ->
                        val surahsInJuz = surahsByJuz[juz].orEmpty()
                        val firstSurah = surahsInJuz.firstOrNull() ?: SurahCatalog.findSurah(1)
                        val startHizb = (juz - 1) * 2 + 1
                        LiquidGlassCard(
                            onClick = { onOpenSurah(firstSurah.number) },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrnamentalSurahBadge(number = juz, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = L10n.pick(lang, "الجزء $juz · الحزب $startHizb - ${startHizb + 1}", "Juz $juz · Hizb $startHizb - ${startHizb + 1}"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "يبدأ من سورة ${firstSurah.nameAr} · ص ${firstSurah.startPage} · ٤ أرباع لكل حزب",
                                            "Starts at ${firstSurah.nameEn} · Page ${firstSurah.startPage} · 8 Rub sections"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = noorColors.goldAccent)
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
                                        val targetSurah = SurahCatalog.findSurahByPage(page)
                                        onOpenSurah(targetSurah.number)
                                    },
                                    modifier = Modifier.height(52.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                ) {
                                    Text(L10n.pick(lang, "فتح", "Go"))
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            quickPages.forEach { (pNum, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenSurah(SurahCatalog.findSurahByPage(pNum).number) }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("p.$pNum", style = MaterialTheme.typography.labelMedium, color = noorColors.goldAccent)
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
                                onClick = { onOpenSurah(bm.surahNumber) },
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
}

@Composable
private fun QuranFeatureMiniTile(
    spec: QuranFeatureTileSpec,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        EmeraldPrimary.copy(alpha = 0.16f),
                        noorColors.glassSurface
                    )
                )
            )
            .border(1.dp, GoldPrimary.copy(alpha = 0.34f), RoundedCornerShape(16.dp))
            .clickable(onClick = spec.onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .testTag("quran_feature_tile_${spec.tag}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(spec.tint.copy(alpha = 0.18f))
                .border(0.8.dp, spec.tint.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = spec.title,
                tint = spec.tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = spec.title,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

