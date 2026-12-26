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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.domain.model.QuranReciter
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

    // 0: Surahs, 1: Juz & Hizb, 2: Mushaf Pages, 3: Bookmarks
    var activeTab by remember { mutableIntStateOf(0) }
    var surahFilter by remember { mutableStateOf(SurahFilterMode.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var pageInput by remember { mutableStateOf("1") }
    var showReflectionsJournal by remember { mutableStateOf(false) }

    val context = LocalContext.current
    LaunchedEffect(context) {
        MushafReadingPatinaStore.ensureLoaded(context)
    }
    val patinaRevision by MushafReadingPatinaStore.revision.collectAsStateWithLifecycle()

    LaunchedEffect(searchQuery) {
        viewModel.searchQuranVerses(searchQuery)
    }

    val filteredSurahs = remember(searchQuery, surahFilter) {
        val q = searchQuery.trim()
        val byFilter = when (surahFilter) {
            SurahFilterMode.ALL -> SurahCatalog.allSurahs
            SurahFilterMode.MECCAN -> SurahCatalog.allSurahs.filter { it.isMeccan }
            SurahFilterMode.MEDINAN -> SurahCatalog.allSurahs.filter { !it.isMeccan }
            SurahFilterMode.SHORT -> SurahCatalog.allSurahs.filter { it.number >= 78 }
        }
        if (q.isEmpty()) byFilter
        else byFilter.filter {
            it.nameAr.contains(q, ignoreCase = true) ||
                it.nameEn.contains(q, ignoreCase = true) ||
                it.meaningEn.contains(q, ignoreCase = true) ||
                it.number.toString() == q
        }
    }

    val savedPage = prefs.lastReadPage.coerceIn(1, 604)
    val savedPagePercent = ((savedPage * 100f) / 604f).toInt().coerceIn(1, 100)
    val remainingPages = (604 - savedPage).coerceAtLeast(0)
    val savedPageMeta = remember(savedPage) {
        MadinahMushafPageCatalog.pageMeta(savedPage)
    }
    val surahsByJuz = remember { SurahCatalog.allSurahs.groupBy { it.startJuz } }
    val quickPages = remember(lang) {
        listOf(
            1 to L10n.pick(lang, "الفاتحة (ص ١)", "Al-Fatiha (p.1)"),
            255 to L10n.pick(lang, "آية الكرسي (ص ٤٢)", "Ayat Al-Kursi (p.42)"),
            293 to L10n.pick(lang, "الكهف (ص ٢٩٣)", "Al-Kahf (p.293)"),
            440 to L10n.pick(lang, "يس (ص ٤٤٠)", "Ya-Sin (p.440)"),
            562 to L10n.pick(lang, "الملك (ص ٥٦٢)", "Al-Mulk (p.562)"),
            582 to L10n.pick(lang, "جزء عمّ (ص ٥٨٢)", "Juz Amma (p.582)")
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

    val pureQuranPillars = remember(lang) {
        listOf(
            QuranQuickPillarSpec(
                tag = "tafseer",
                title = L10n.pick(lang, "التفسير", "Tafseer"),
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                tint = GoldBright,
                onClick = onOpenTafseer
            ),
            QuranQuickPillarSpec(
                tag = "tajweed",
                title = L10n.pick(lang, "التجويد", "Tajweed"),
                icon = Icons.Rounded.RecordVoiceOver,
                tint = EmeraldSoft,
                onClick = onOpenTajweed
            ),
            QuranQuickPillarSpec(
                tag = "hifz",
                title = L10n.pick(lang, "التحفيظ", "Hifz AI"),
                icon = Icons.Rounded.Mic,
                tint = Color(0xFFFF8A65),
                onClick = onOpenHifzAi
            ),
            QuranQuickPillarSpec(
                tag = "khatm",
                title = L10n.pick(lang, "الختمة", "Khatm"),
                icon = Icons.Rounded.NightsStay,
                tint = Color(0xFF4DD0E1),
                onClick = onOpenKhatm
            ),
            QuranQuickPillarSpec(
                tag = "search",
                title = L10n.pick(lang, "الباحث", "Search"),
                icon = Icons.Rounded.TravelExplore,
                tint = GoldPrimary,
                onClick = onOpenGlobalQuranSearch
            ),
            QuranQuickPillarSpec(
                tag = "gharib_quran",
                title = L10n.pick(lang, "غريب القرآن", "Gharib"),
                icon = Icons.Rounded.Translate,
                tint = Color(0xFF4DD0E1),
                onClick = onOpenGharibQuran
            ),
            QuranQuickPillarSpec(
                tag = "topics",
                title = L10n.pick(lang, "المواضيع", "Topics"),
                icon = Icons.Rounded.AutoStories,
                tint = GoldBright,
                onClick = onOpenTopics
            ),
            QuranQuickPillarSpec(
                tag = "car_night",
                title = L10n.pick(lang, "وضع السيارة", "Car/Night"),
                icon = Icons.Rounded.Bedtime,
                tint = Color(0xFF4ADE80),
                onClick = onOpenCarNightMode
            ),
            QuranQuickPillarSpec(
                tag = "reflections",
                title = L10n.pick(lang, "خواطري", "Journal"),
                icon = Icons.Rounded.AutoStories,
                tint = GoldBright,
                onClick = { showReflectionsJournal = true }
            )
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

            // 2. Slim 1-Row Core Quran Study Pills (Clean — NO Ecosystem Hub Drawer!)
            item {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_quick_pillars_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(pureQuranPillars, key = { it.tag }) { pillar ->
                        Surface(
                            onClick = pillar.onClick,
                            shape = RoundedCornerShape(16.dp),
                            color = noorColors.glassSurface.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, pillar.tint.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quran_pillar_${pillar.tag}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = pillar.icon,
                                    contentDescription = pillar.title,
                                    tint = pillar.tint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = pillar.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 3. Celebrated Mashayikh & Audio Library Card with Instant Reciter Switcher + Live Waveform
            item {
                val isPlayingCurrentReciter = audioState.hasActiveSession && audioState.isPlaying
                LiquidGlassCard(
                    goldBorder = true,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.noor3dCardEntrance()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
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
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    if (audioState.hasActiveSession) {
                                        viewModel.toggleAudioPauseResume()
                                    } else {
                                        viewModel.playFullSurahWithReciter(savedPageMeta.primarySurahNumber)
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.85f))
                                    .border(1.dp, GoldBright.copy(alpha = 0.72f), CircleShape)
                                    .testTag("quran_reciter_play_btn")
                            ) {
                                Icon(
                                    imageVector = if (isPlayingCurrentReciter) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = L10n.pick(lang, "تشغيل أو إيقاف التلاوة", "Play or Pause Recitation"),
                                    tint = Color.White
                                )
                            }
                        }

                        // Live Harmonic Equalizer Wave while actively listening in Quran tab
                        AnimatedVisibility(
                            visible = audioState.hasActiveSession,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            val playingSurahMeta = remember(audioState.playingSurah) {
                                audioState.playingSurah.takeIf { it in 1..114 }?.let { SurahCatalog.findSurah(it) }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmeraldDeep.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.38f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quran_live_audio_wave_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (playingSurahMeta != null) {
                                        val pAyah = audioState.playingAyah ?: 0
                                        Text(
                                            text = L10n.pick(
                                                lang,
                                                "يتلو الآن: سورة ${playingSurahMeta.nameAr}" +
                                                    if (pAyah > 0) " · آية $pAyah" else "",
                                                "Reciting: ${playingSurahMeta.nameEn}" +
                                                    if (pAyah > 0) " · Ayah $pAyah" else ""
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldBright,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    AudioWaveformVisualizer(
                                        isPlaying = isPlayingCurrentReciter,
                                        barCount = 26,
                                        modifier = Modifier.height(26.dp)
                                    )
                                }
                            }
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

            // 4. Search Field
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

            // 6. Rare 114-Surah Proportional Skyline + Revelation & Quick Surah Filter Chips
            if (activeTab == 0) {
                if (searchQuery.isBlank()) {
                    item {
                        Quran114SurahHorizonStrip(
                            currentReadSurahNumber = savedPageMeta.primarySurahNumber,
                            lang = lang,
                            onOpenSurah = onOpenSurah
                        )
                    }
                }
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
                        val isCurrentReadSurah = surah.number == savedPageMeta.primarySurahNumber
                        val surahEndPage = remember(surah.number) {
                            val next = SurahCatalog.findSurah(surah.number + 1)
                            if (next != null) (next.startPage - 1).coerceAtLeast(surah.startPage) else 604
                        }
                        val surahWarmth = remember(surah.number, surahEndPage, patinaRevision) {
                            MushafReadingPatinaStore.surahWarmth(surah.startPage, surahEndPage)
                        }
                        LiquidGlassCard(
                            onClick = { onOpenSurah(surah.number) },
                            goldBorder = isCurrentReadSurah || surahWarmth > 0.35f,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .noor3dCardEntrance()
                                .testTag("surah_item_${surah.number}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SurahCardPhysicalSpine(
                                    isMeccan = surah.isMeccan,
                                    patinaWarmth = surahWarmth
                                )
                                Spacer(modifier = Modifier.width(8.dp))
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
                                        } else if (surahWarmth > 0.12f) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFFD99A3B).copy(alpha = 0.18f),
                                                border = BorderStroke(0.7.dp, Color(0xFFD99A3B).copy(alpha = 0.55f))
                                            ) {
                                                Text(
                                                    text = L10n.pick(lang, "أثر تلاوة", "Lived in"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.5.sp,
                                                    color = Color(0xFFF3C675),
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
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
                                    SurahVerseLengthHairline(
                                        verseCount = surah.verseCount,
                                        isMeccan = surah.isMeccan,
                                        patinaWarmth = surahWarmth,
                                        modifier = Modifier.padding(top = 1.dp, end = 6.dp)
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
                    items((1..30).toList(), key = { it }) { juz ->
                        val surahsInJuz = surahsByJuz[juz].orEmpty()
                        val firstSurah = surahsInJuz.firstOrNull() ?: SurahCatalog.findSurah(1)
                        val startHizb = (juz - 1) * 2 + 1
                        val startPage = MadinahMushafPageCatalog.JUZ_START_PAGES[(juz - 1).coerceIn(0, 29)]
                        val isCurrentJuz = juz == savedPageMeta.juzNumber
                        LiquidGlassCard(
                            onClick = { onOpenSurah(firstSurah.number) },
                            goldBorder = isCurrentJuz,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.noor3dCardEntrance()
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
                                            "يبدأ من سورة ${firstSurah.nameAr} · ص $startPage · ٤ أرباع لكل حزب",
                                            "Starts at ${firstSurah.nameEn} · Page $startPage · 8 Rub sections"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = noorColors.goldAccent)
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


