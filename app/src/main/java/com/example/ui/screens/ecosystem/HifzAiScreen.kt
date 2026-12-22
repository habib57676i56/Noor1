package com.example.ui.screens.ecosystem

import android.Manifest
import android.app.Activity
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.LiveRecitationStatus
import com.example.audio.MistakeAlertConfig
import com.example.audio.MistakeAlertMode
import com.example.audio.RecitationRecordingStatus
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Switch
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.data.quran.MushafCoordinateRepository
import com.example.data.quran.MushafPageImageManager
import com.example.domain.model.QuranReadingTheme
import com.example.domain.model.QuranVerse
import com.example.domain.quran.MadinahMushafHifzVault
import com.example.domain.quran.MadinahMushafWordMapper
import com.example.domain.quran.MushafBlankMaskMode
import com.example.domain.quran.RecitationAssessmentReport
import com.example.domain.quran.RecitationOverallLevel
import com.example.domain.quran.WordEvaluationStatus
import com.example.ui.components.ChooseReciterButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.NoorSectionHeader
import com.example.ui.components.WarmIvoryParchmentCard
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.screens.MadinahMushafEmbeddedPageCard
import com.example.ui.screens.MadinahMushafEncryptedNoteDialog
import com.example.ui.screens.MadinahMushafSessionHistoryDialog
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import com.example.viewmodel.EcosystemViewModel
import kotlinx.coroutines.delay

private enum class HifzTestMode(val key: String, val labelAr: String, val labelEn: String) {
    HIDDEN_TEXT("HIDDEN_TEXT", "إخفاء النص", "Hidden Text"),
    COMPLETE_MISSING("COMPLETE_MISSING", "إكمال الآية", "Complete Verse"),
    CONTINUE_FROM_VERSE("CONTINUE_FROM_VERSE", "متابعة من آية", "Continue From"),
    RANDOM_VERSE("RANDOM_VERSE", "آية عشوائية", "Random Verse"),
    FULL_SURAH("FULL_SURAH", "السورة كاملة", "Full Surah"),
    DAILY_TEST("DAILY_TEST", "الورد اليومي", "Daily Test"),
    REVISION_TEST("REVISION_TEST", "اختبار مراجعة", "Revision Test"),
    MISTAKE_REVISION("MISTAKE_REVISION", "مراجعة الأخطاء", "Mistake Review")
}

private enum class HifzReciteDisplayTab {
    MADANI_MUSHAF,
    PROGRESSIVE_TEXT,
    SINGLE_AYAH
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HifzAiScreen(
    viewModel: EcosystemViewModel,
    onBack: () -> Unit,
    globalConfig: GlobalAppConfigDoc = GlobalAppConfigDoc(),
    initialSurah: Int = 1,
    initialAyah: Int = 1,
    onOpenMushaf: (Int) -> Unit = {},
    onOpenVisualMadinahHifz: (pageNumber: Int, primarySurah: Int) -> Unit = { _, surah -> onOpenMushaf(surah) },
    imageManager: MushafPageImageManager? = null,
    coordinateRepository: MushafCoordinateRepository? = null,
    loadPageVerses: (suspend (Int) -> List<QuranVerse>)? = null,
    readingTheme: QuranReadingTheme = QuranReadingTheme.LIGHT,
    onSelectReadingTheme: (QuranReadingTheme) -> Unit = {},
    onOpenLiveDictation: (Int) -> Unit = {},
    onOpenContinueAyahExam: () -> Unit = {},
    onOpenShadowing: () -> Unit = {},
    onOpenMutashabihatRadar: () -> Unit = {},
    onOpenHuffazChallenge: () -> Unit = {},
    onOpenHifzHeatmap: () -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    val verses by viewModel.hifzVerses.collectAsStateWithLifecycle()
    val isPageMode by viewModel.hifzPageMode.collectAsStateWithLifecycle()
    val selectedPage by viewModel.hifzSelectedPage.collectAsStateWithLifecycle()
    val isVersesLoading by viewModel.hifzVersesLoading.collectAsStateWithLifecycle()
    val versesLoadError by viewModel.hifzLoadError.collectAsStateWithLifecycle()
    val progressiveState by viewModel.progressiveState.collectAsStateWithLifecycle()
    val mistakeSoundEnabled by viewModel.mistakeSoundEnabled.collectAsStateWithLifecycle()
    val mistakeAlertConfig by viewModel.mistakeAlertConfig.collectAsStateWithLifecycle()
    val lastMistakeKind by viewModel.lastMistakeKind.collectAsStateWithLifecycle()
    val consecutiveMistakes by viewModel.consecutiveMistakesOnSpot.collectAsStateWithLifecycle()
    val liveState by viewModel.hifzLiveState.collectAsStateWithLifecycle()
    val recState by viewModel.recordingState.collectAsStateWithLifecycle()
    val playbackState by viewModel.recordingPlaybackState.collectAsStateWithLifecycle()
    val audioState by viewModel.quranAudioState.collectAsStateWithLifecycle()
    val selectedReciter by viewModel.selectedReciter.collectAsStateWithLifecycle()
    val report by viewModel.recitationReport.collectAsStateWithLifecycle()
    val progressiveReport by viewModel.progressiveSessionReport.collectAsStateWithLifecycle()
    val liveVoiceClarity by viewModel.liveVoiceClarity.collectAsStateWithLifecycle()
    val plans by viewModel.hifzPlans.collectAsStateWithLifecycle()
    val logs by viewModel.hifzRevisionLogs.collectAsStateWithLifecycle()
    val weakVerses by viewModel.hifzWeakVerses.collectAsStateWithLifecycle()
    val recordings by viewModel.recitationRecordings.collectAsStateWithLifecycle()
    val masteredVaultVersion by MadinahMushafHifzVault.masteredVersion.collectAsStateWithLifecycle()

    val hasMadaniImageCanvas = imageManager != null && coordinateRepository != null
    val clampedInitialSurah = initialSurah.coerceIn(1, 114)
    var selectedSurah by remember(clampedInitialSurah) { mutableIntStateOf(clampedInitialSurah) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var reciteDisplayTab by remember {
        mutableStateOf(HifzReciteDisplayTab.PROGRESSIVE_TEXT)
    }
    val useProgressiveWriteMode = reciteDisplayTab != HifzReciteDisplayTab.SINGLE_AYAH
    var ghostPreviewEnabled by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var showSessionHistoryDialog by remember { mutableStateOf(false) }
    var madaniMaskMode by remember { mutableStateOf(MushafBlankMaskMode.OPEN_BLANKS) }
    val madaniPeekedWords = remember { mutableStateMapOf<Int, Boolean>() }
    var showMadaniNoteDialog by remember { mutableStateOf(false) }
    var tajweedColorModeEnabled by remember { mutableStateOf(false) }
    var activeAyahIdx by remember(clampedInitialSurah, initialAyah) { mutableIntStateOf((initialAyah - 1).coerceAtLeast(0)) }
    var pendingInitialAyah by remember(clampedInitialSurah, initialAyah) { mutableStateOf<Int?>(initialAyah.coerceAtLeast(1)) }
    var hideVerseText by remember { mutableStateOf(true) }
    var showTafsirCard by remember { mutableStateOf(false) }
    var showManualInput by remember { mutableStateOf(false) }
    var manualReciteInput by remember { mutableStateOf("") }
    var showPlanDialog by remember { mutableStateOf(false) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var showPagePicker by remember { mutableStateOf(false) }
    var showMoreToolsDialog by remember { mutableStateOf(false) }
    var showAlertStudioDialog by remember { mutableStateOf(false) }
    var showTestModeDialog by remember { mutableStateOf(false) }
    var selectedTestMode by remember { mutableStateOf(HifzTestMode.HIDDEN_TEXT) }
    var pendingMicAction by remember { mutableStateOf("STT") } // "STT" or "RECORD"

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val ayahNum = verses.getOrNull(activeAyahIdx)?.numberInSurah ?: 1
            if (pendingMicAction == "RECORD") {
                viewModel.startRecitationRecording(selectedSurah, ayahNum)
            } else {
                viewModel.startHifzLiveMic(resetTranscript = false)
            }
        }
    }

    val systemSpeechFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                manualReciteInput = spoken
                if (useProgressiveWriteMode) {
                    viewModel.submitProgressiveDictation(spoken)
                }
                viewModel.injectHifzSpeechResult(spoken)
                val target = verses.getOrNull(activeAyahIdx)
                if (target != null) {
                    viewModel.evaluateRecitedVerses(listOf(target), spoken, testMode = selectedTestMode.key)
                }
            }
        }
    }

    val view = LocalView.current
    val keepScreenAwake = liveState.isActive || liveState.isContinuousSessionActive || recState.isRecordingOrPaused
    DisposableEffect(view, keepScreenAwake) {
        if (keepScreenAwake) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopHifzLiveMic(clearTranscript = false)
            viewModel.stopSavedRecording()
        }
    }

    LaunchedEffect(clampedInitialSurah, initialAyah) {
        if (initialAyah <= 1) {
            val page = SurahCatalog.findSurah(clampedInitialSurah).startPage
            viewModel.loadHifzMushafPage(page, startSurah = clampedInitialSurah, startAyah = 1)
        } else {
            viewModel.loadHifzSurah(clampedInitialSurah, startAyah = initialAyah)
        }
    }

    LaunchedEffect(verses, pendingInitialAyah) {
        val targetAyah = pendingInitialAyah ?: return@LaunchedEffect
        if (verses.isNotEmpty() && verses.any { it.surahNumber == selectedSurah }) {
            val idx = verses.indexOfFirst { it.numberInSurah == targetAyah && it.surahNumber == selectedSurah }
            if (idx >= 0) {
                activeAyahIdx = idx
            }
            pendingInitialAyah = null
        }
    }

    val activeVerse = verses.getOrNull(activeAyahIdx.coerceIn(0, (verses.size - 1).coerceAtLeast(0)))
    val currentSurahMeta = remember(selectedSurah) { SurahCatalog.findSurah(selectedSurah) }
    val currentPageMeta = remember(selectedPage) { MadinahMushafPageCatalog.pageMeta(selectedPage) }
    val vaultSecuritySummary = remember(masteredVaultVersion) {
        MadinahMushafHifzVault.getVaultSecuritySummary(context)
    }

    val isLiveSessionCounting = liveState.isActive || liveState.isContinuousSessionActive
    LaunchedEffect(isLiveSessionCounting) {
        while (isLiveSessionCounting) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    LaunchedEffect(liveState.effectiveTranscript, activeVerse?.numberInSurah, liveState.isActive) {
        val spoken = liveState.effectiveTranscript
        if (spoken.isNotBlank() && activeVerse != null && liveState.isActive && !useProgressiveWriteMode) {
            viewModel.evaluateRecitedVerses(listOf(activeVerse), spoken, testMode = selectedTestMode.key)
        }
    }

    val tabs = listOf(
        L10n.pick(lang, "يكتب", "Write"),
        L10n.pick(lang, "اختبار", "Test"),
        L10n.pick(lang, "التقدم", "Progress")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Ultra-minimal single-line header: Back | Clickable Surah/Page Pill | History | Tune Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = L10n.pick(lang, "رجوع", "Back"),
                    tint = noorColors.goldAccent
                )
            }

            Surface(
                onClick = { if (isPageMode) showPagePicker = true else showSurahPicker = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.38f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag(if (isPageMode) "hifz_page_picker_btn" else "hifz_surah_picker_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isPageMode) {
                            L10n.pick(
                                lang,
                                "${currentPageMeta.primarySurahNameAr} · ص $selectedPage",
                                "${currentPageMeta.primarySurahNameEn} · p.$selectedPage"
                            )
                        } else {
                            "${currentSurahMeta.number}. ${L10n.pick(lang, currentSurahMeta.nameAr, currentSurahMeta.nameEn)}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = { showSessionHistoryDialog = true },
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("hifz_history_vault_btn")
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = L10n.pick(lang, "سجل التسميع المشفّر", "Encrypted History"),
                        tint = noorColors.goldAccent
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (vaultSecuritySummary.allVerified) SemanticSuccess else SemanticError)
                    )
                }
            }

            IconButton(
                onClick = { showMoreToolsDialog = true },
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("hifz_more_options_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = L10n.pick(lang, "الإعدادات والاستوديوهات", "Settings & Studios"),
                    tint = noorColors.goldAccent
                )
            }
        }

        if (!globalConfig.featureMemorizationEnabled) {
            LiquidGlassCard(
                modifier = Modifier.padding(16.dp),
                goldBorder = true
            ) {
                Text(
                    text = L10n.pick(
                        lang,
                        "قسم الحفظ والمراجعة متوقف مؤقتاً من إعدادات المشرف الأعلى.",
                        "Quran Memorization is temporarily paused by Super Admin settings."
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            return
        }

        // Slim 3-Mode Segmented Pill Row — leaves ~80%+ of screen for the live writing page!
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, label ->
                LiquidGlassChip(
                    label = label,
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hifz_tab_$idx")
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (selectedTab) {
                // 0: Clean Full-Page Live-Writing Primary View
                0 -> {
                    item {
                        LiquidGlassCard(
                            strong = true,
                            goldBorder = true,
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            val activeMadaniPage = if (isPageMode) {
                                selectedPage.coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES)
                            } else {
                                verses.firstOrNull {
                                    it.surahNumber == progressiveState.currentSurahNumber &&
                                        it.numberInSurah == progressiveState.currentAyahNumber
                                }?.pageNumber?.takeIf { it in 1..MadinahMushafPageCatalog.TOTAL_PAGES }
                                    ?: activeVerse?.pageNumber?.takeIf { it in 1..MadinahMushafPageCatalog.TOTAL_PAGES }
                                    ?: SurahCatalog.findSurah(selectedSurah).startPage
                            }
                            LaunchedEffect(activeMadaniPage, madaniMaskMode) {
                                madaniPeekedWords.clear()
                            }

                            // Inner mode chips removed — screen opens straight onto the full-page live-writing canvas.
                            // Optional alternate modes live neatly inside the Tune Settings sheet.

                            val imgMgr = imageManager
                            val coordRepo = coordinateRepository
                            if (reciteDisplayTab == HifzReciteDisplayTab.MADANI_MUSHAF && imgMgr != null && coordRepo != null) {
                                val madaniPageMastered = remember(activeMadaniPage, masteredVaultVersion) {
                                    MadinahMushafHifzVault.getPageRecord(context, activeMadaniPage)
                                }
                                val madaniPageNote = remember(activeMadaniPage, masteredVaultVersion) {
                                    MadinahMushafHifzVault.getPageNote(context, activeMadaniPage)
                                }
                                val madaniMeta = remember(activeMadaniPage) {
                                    MadinahMushafPageCatalog.pageMeta(activeMadaniPage)
                                }
                                LaunchedEffect(progressiveReport, activeMadaniPage) {
                                    val rep = progressiveReport ?: return@LaunchedEffect
                                    if (rep.accuracyPercent >= 70 && rep.reachedWordCount >= 3) {
                                        MadinahMushafHifzVault.recordPageMastery(
                                            context = context,
                                            pageNumber = activeMadaniPage,
                                            accuracyPercent = rep.accuracyPercent,
                                            modeKey = madaniMaskMode.key
                                        )
                                    }
                                }

                                // Top Embedded Madani Mushaf Bar: Page Info + Prev/Next Page + Fullscreen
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
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = L10n.pick(
                                                        lang,
                                                        "المصحف المدني · ص $activeMadaniPage",
                                                        "Madani Mushaf · p.$activeMadaniPage"
                                                    ),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = noorColors.goldAccent
                                                )
                                                if (madaniPageMastered != null) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.VerifiedUser,
                                                        contentDescription = null,
                                                        tint = if (madaniPageMastered.integrityVerified) SemanticSuccess else SemanticError,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = L10n.pick(
                                                    lang,
                                                    "سورة ${madaniMeta.primarySurahNameAr} · جزء ${madaniMeta.juzNumber}",
                                                    "Surah ${madaniMeta.primarySurahNameEn} · Juz ${madaniMeta.juzNumber}"
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (activeMadaniPage > 1) {
                                                    viewModel.loadHifzMushafPage(activeMadaniPage - 1)
                                                }
                                            },
                                            enabled = activeMadaniPage > 1,
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("hifz_madani_prev_page_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = L10n.pick(lang, "الصفحة السابقة", "Previous Page"),
                                                tint = noorColors.goldAccent
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (activeMadaniPage < MadinahMushafPageCatalog.TOTAL_PAGES) {
                                                    viewModel.loadHifzMushafPage(activeMadaniPage + 1)
                                                }
                                            },
                                            enabled = activeMadaniPage < MadinahMushafPageCatalog.TOTAL_PAGES,
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("hifz_madani_next_page_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                contentDescription = L10n.pick(lang, "الصفحة التالية", "Next Page"),
                                                tint = noorColors.goldAccent
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(6.dp))

                                // Blank Mode Selector (Defaults to Non-Blocking OPEN_BLANKS so important words stay legible)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val blankModes = listOf(
                                        MushafBlankMaskMode.OPEN_BLANKS to L10n.pick(lang, "فراغات مفتوحة", "Open Blanks"),
                                        MushafBlankMaskMode.SMART_GAPS to L10n.pick(lang, "فراغات ذكية", "Smart Gaps"),
                                        MushafBlankMaskMode.PROGRESSIVE_WORDS to L10n.pick(lang, "تدرّج الكلمات", "Progressive"),
                                        MushafBlankMaskMode.HIDE_ALL_WORDS to L10n.pick(lang, "إخفاء مع الإشارة", "Full Mask")
                                    )
                                    blankModes.forEach { (mode, label) ->
                                        val isModeSelected = madaniMaskMode == mode
                                        LiquidGlassChip(
                                            label = label,
                                            selected = isModeSelected,
                                            onClick = {
                                                madaniMaskMode = mode
                                                madaniPeekedWords.clear()
                                            },
                                            modifier = Modifier.testTag("hifz_madani_blank_${mode.key}")
                                        )
                                    }
                                }

                                Spacer(Modifier.height(6.dp))

                                // Eye-Comfort Paper Theme Swatches for the Embedded Basic Madinah Mushaf
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val themeChips = listOf(
                                        QuranReadingTheme.LIGHT to L10n.pick(lang, "ورقي أصلي", "Cream Paper"),
                                        QuranReadingTheme.SEPIA to L10n.pick(lang, "أثري دافئ", "Antique"),
                                        QuranReadingTheme.EMERALD_COMFORT to L10n.pick(lang, "زمردي", "Emerald"),
                                        QuranReadingTheme.NIGHT to L10n.pick(lang, "ليلي", "Night")
                                    )
                                    themeChips.forEach { (t, lbl) ->
                                        val active = readingTheme == t ||
                                            (readingTheme == QuranReadingTheme.AUTO && t == QuranReadingTheme.LIGHT)
                                        LiquidGlassChip(
                                            label = lbl,
                                            selected = active,
                                            onClick = { onSelectReadingTheme(t) },
                                            modifier = Modifier.testTag("hifz_madani_theme_${t.key}")
                                        )
                                    }
                                }

                                Spacer(Modifier.height(8.dp))

                                // Authentic Printed 604-Page Basic Madinah Mushaf Canvas inside Hifz & Tasmee
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1024f / 1656f)
                                        .heightIn(min = 380.dp, max = 560.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.60f)),
                                    shadowElevation = 4.dp
                                ) {
                                    MadinahMushafEmbeddedPageCard(
                                        pageNumber = activeMadaniPage,
                                        imageManager = imgMgr,
                                        coordinateRepository = coordRepo,
                                        loadPageVerses = loadPageVerses ?: { emptyList() },
                                        progressiveState = progressiveState,
                                        maskMode = madaniMaskMode,
                                        isLiveVoiceCursorActive = liveState.isActive || liveState.isContinuousSessionActive,
                                        readingTheme = readingTheme,
                                        peekedWordIndices = madaniPeekedWords.keys.toSet(),
                                        onTogglePeekWord = { slot ->
                                            if (slot.globalIndex in madaniPeekedWords) {
                                                madaniPeekedWords.remove(slot.globalIndex)
                                            } else {
                                                madaniPeekedWords[slot.globalIndex] = true
                                            }
                                        },
                                        onJumpToAyah = { s, a ->
                                            viewModel.jumpProgressiveToAyah(s, a)
                                        },
                                        onSwitchToTextMushaf = {
                                            reciteDisplayTab = HifzReciteDisplayTab.PROGRESSIVE_TEXT
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("hifz_embedded_madani_mushaf")
                                    )
                                }

                                Spacer(Modifier.height(8.dp))

                                // Quick Utility Strip under Madani Page: Encrypted Note | Hint Word | Reset | Beep
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { showMadaniNoteDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("hifz_madani_note_btn"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (madaniPageNote != null) SemanticSuccess.copy(alpha = 0.65f)
                                            else GoldPrimary.copy(alpha = 0.45f)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (madaniPageNote != null) Icons.Rounded.Lock else Icons.Rounded.EditNote,
                                            contentDescription = null,
                                            tint = if (madaniPageNote != null) SemanticSuccess else GoldPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (madaniPageNote != null) {
                                                L10n.pick(lang, "ملاحظة مشفّرة ✓", "Encrypted Note ✓")
                                            } else {
                                                L10n.pick(lang, "ملاحظة مشفّرة", "Page Note")
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (madaniMaskMode == MushafBlankMaskMode.OPEN_BLANKS ||
                                                madaniMaskMode == MushafBlankMaskMode.PROGRESSIVE_WORDS ||
                                                liveState.isActive
                                            ) {
                                                viewModel.nudgeProgressiveSingleWord()
                                            } else {
                                                val nextHidden = progressiveState.words.firstOrNull { w ->
                                                    w.globalIndex !in madaniPeekedWords &&
                                                        (madaniMaskMode == MushafBlankMaskMode.HIDE_ALL_WORDS ||
                                                            MadinahMushafWordMapper.isSmartGapWord(
                                                                surahNumber = w.surahNumber,
                                                                ayahNumber = w.ayahNumber,
                                                                wordIndexInAyah = w.wordIndexInAyah,
                                                                totalWordsInAyah = progressiveState.words.count {
                                                                    it.surahNumber == w.surahNumber && it.ayahNumber == w.ayahNumber
                                                                },
                                                                displayUthmani = w.displayUthmani
                                                            ))
                                                }
                                                if (nextHidden != null) {
                                                    madaniPeekedWords[nextHidden.globalIndex] = true
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("hifz_madani_hint_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lightbulb,
                                            contentDescription = L10n.pick(lang, "تلميح كلمة", "Hint Word"),
                                            tint = GoldPrimary
                                        )
                                    }

                                    IconButton(
                                        onClick = { viewModel.toggleMistakeSoundEnabled() },
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("hifz_madani_sound_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (mistakeSoundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                            contentDescription = L10n.pick(lang, "صوت التنبيه", "Mistake Beep"),
                                            tint = if (mistakeSoundEnabled) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            madaniPeekedWords.clear()
                                            viewModel.resetProgressiveRecitation()
                                        },
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("hifz_madani_reset_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = L10n.pick(lang, "إعادة البدء", "Reset"),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                if (madaniPageNote != null && madaniPageNote.noteText.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        onClick = { showMadaniNoteDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        color = GoldPrimary.copy(alpha = 0.12f),
                                        border = BorderStroke(0.8.dp, GoldPrimary.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("hifz_madani_note_preview")
                                    ) {
                                        Text(
                                            text = "🔒 ${madaniPageNote.noteText}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        val meta = MadinahMushafPageCatalog.pageMeta(activeMadaniPage)
                                        onOpenVisualMadinahHifz(activeMadaniPage, meta.primarySurahNumber)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("hifz_open_madinah_visual_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.72f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "فتح في القارئ الكامل (ملء الشاشة · ص $activeMadaniPage)",
                                            "Open Fullscreen Madani Reader (p.$activeMadaniPage)"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else if (reciteDisplayTab == HifzReciteDisplayTab.PROGRESSIVE_TEXT) {
                                // Clean full-page canvas: paper theme swatches moved into Settings sheet so page fills the screen!

                                ProgressiveMushafDictationSection(
                                    state = progressiveState,
                                    isPageMode = isPageMode,
                                    selectedPage = selectedPage,
                                    isLoading = isVersesLoading,
                                    loadError = versesLoadError,
                                    mistakeSoundEnabled = mistakeSoundEnabled,
                                    onToggleMistakeSound = { viewModel.toggleMistakeSoundEnabled() },
                                    onReset = {
                                        elapsedSeconds = 0
                                        viewModel.resetProgressiveRecitation()
                                    },
                                    onNudgeWord = { viewModel.nudgeProgressiveSingleWord() },
                                    onJumpToAyah = { s, a -> viewModel.jumpProgressiveToAyah(s, a) },
                                    onPrevPage = {
                                        if (selectedPage > 1) {
                                            elapsedSeconds = 0
                                            viewModel.loadHifzMushafPage(selectedPage - 1)
                                        }
                                    },
                                    onNextPage = {
                                        if (selectedPage < MadinahMushafPageCatalog.TOTAL_PAGES) {
                                            elapsedSeconds = 0
                                            viewModel.loadHifzMushafPage(selectedPage + 1)
                                        }
                                    },
                                    onRetryLoad = {
                                        if (isPageMode) viewModel.loadHifzMushafPage(selectedPage)
                                        else viewModel.loadHifzSurah(selectedSurah)
                                    },
                                    tajweedColorModeEnabled = tajweedColorModeEnabled,
                                    showTajweedToggle = globalConfig.featureTajweedCoachEnabled,
                                    onToggleTajweedColorMode = { tajweedColorModeEnabled = !tajweedColorModeEnabled },
                                    ghostPreviewEnabled = ghostPreviewEnabled,
                                    onToggleGhostPreview = { ghostPreviewEnabled = !ghostPreviewEnabled },
                                    paperTheme = readingTheme,
                                    elapsedSeconds = elapsedSeconds,
                                    lastMistakeKind = lastMistakeKind,
                                    consecutiveMistakes = consecutiveMistakes,
                                    onSpeakCorrection = {
                                        progressiveState.currentExpectedWord?.displayUthmani?.let {
                                            viewModel.speakExpectedWordNow(it)
                                        }
                                    },
                                    onPlayAyahCorrection = {
                                        viewModel.playReferenceAyah(
                                            progressiveState.currentSurahNumber,
                                            progressiveState.currentAyahNumber
                                        )
                                    },
                                    onOpenAlertStudio = { showAlertStudioDialog = true }
                                )
                            } else if (activeVerse != null) {
                                // Header row: Ayah position + Show/Hide text toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val sMeta = SurahCatalog.findSurah(activeVerse.surahNumber)
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "سورة ${sMeta.nameAr} · آية ${activeVerse.numberInSurah} / ${verses.size}",
                                            "${sMeta.nameEn} · Ayah ${activeVerse.numberInSurah} / ${verses.size}"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.goldAccent
                                    )
                                    IconButton(
                                        onClick = { hideVerseText = !hideVerseText },
                                        modifier = Modifier.testTag("hifz_toggle_hide_text_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (hideVerseText) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = L10n.pick(lang, "إظهار أو إخفاء الآية", "Show or hide Ayah")
                                        )
                                    }
                                }

                                WarmIvoryParchmentCard {
                                    Text(
                                        text = if (hideVerseText) {
                                            L10n.pick(
                                                lang,
                                                "••••••••••••••\n(النص مخفي لاختبار الحفظ — اضغط العين للإظهار)",
                                                "••••••••••••••\n(Verse hidden — tap the eye icon to reveal)"
                                            )
                                        } else {
                                            activeVerse.textUthmani
                                        },
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 36.sp,
                                        color = IvoryInk,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                // Optional Tafsir View (toggled from More Options)
                                AnimatedVisibility(visible = showTafsirCard && activeVerse.tafsirAr.isNotBlank()) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                        Text(
                                            text = L10n.pick(lang, "التفسير الميسر", "Tafsir"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = noorColors.goldAccent
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = activeVerse.tafsirAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            val controlSurah = if (useProgressiveWriteMode) {
                                progressiveState.currentSurahNumber
                            } else {
                                activeVerse?.surahNumber ?: selectedSurah
                            }
                            val controlAyah = if (useProgressiveWriteMode) {
                                progressiveState.currentAyahNumber
                            } else {
                                activeVerse?.numberInSurah ?: 1
                            }

                            if (verses.isNotEmpty() || useProgressiveWriteMode) {
                                Spacer(Modifier.height(12.dp))

                                val finishAndSealSession: () -> Unit = {
                                    viewModel.stopHifzLiveMic(clearTranscript = false)
                                    if (useProgressiveWriteMode) {
                                        if (liveState.effectiveTranscript.isNotBlank()) {
                                            viewModel.submitProgressiveDictation(liveState.effectiveTranscript)
                                        }
                                        viewModel.generateProgressiveSessionReportNow()
                                        val evaluated = progressiveState.correctCount +
                                            progressiveState.mistakeCount +
                                            progressiveState.skippedCount
                                        val accPct = if (evaluated > 0) {
                                            ((progressiveState.correctCount.toFloat() / evaluated.toFloat()) * 100f)
                                                .toInt().coerceIn(0, 100)
                                        } else if (progressiveState.revealedCount > 0) 100 else 0
                                        val hintTotal = progressiveState.wordStatuses.values.count {
                                            it == com.example.domain.quran.WordTasmiaStatus.NUDGED_HINT
                                        }
                                        if (progressiveState.revealedCount > 0 || evaluated > 0) {
                                            MadinahMushafHifzVault.recordTasmeeSession(
                                                context = context,
                                                scopeTitleAr = progressiveState.scopeTitleAr,
                                                scopeTitleEn = progressiveState.scopeTitleEn,
                                                surahNumber = progressiveState.currentSurahNumber,
                                                pageNumber = activeMadaniPage,
                                                revealedWords = progressiveState.revealedCount,
                                                totalWords = progressiveState.totalWords.coerceAtLeast(1),
                                                mistakeCount = progressiveState.mistakeCount,
                                                hintCount = hintTotal,
                                                durationSeconds = elapsedSeconds,
                                                accuracyPercent = accPct,
                                                modeKey = reciteDisplayTab.name
                                            )
                                            if (accPct >= 70 && progressiveState.revealedCount >= 3) {
                                                MadinahMushafHifzVault.recordPageMastery(
                                                    context = context,
                                                    pageNumber = activeMadaniPage,
                                                    accuracyPercent = accPct,
                                                    modeKey = reciteDisplayTab.name
                                                )
                                            }
                                        }
                                    } else if (activeVerse != null && liveState.effectiveTranscript.isNotBlank()) {
                                        viewModel.evaluateRecitedVerses(
                                            listOf(activeVerse),
                                            liveState.effectiveTranscript,
                                            testMode = selectedTestMode.key
                                        )
                                    }
                                }

                                val isPlayingThisVerse = audioState.isPlaying &&
                                    audioState.playingSurah == controlSurah &&
                                    audioState.playingAyah == controlAyah
                                val isMicSessionOpen = liveState.isActive ||
                                    liveState.isContinuousSessionActive ||
                                    liveState.status == LiveRecitationStatus.PAUSED

                                if (reciteDisplayTab == HifzReciteDisplayTab.PROGRESSIVE_TEXT) {
                                    // Shatibiyyah Mic Dock with Finish & Hint for Progressive Text mode
                                    val micHaloScale = if (isMicSessionOpen) {
                                        val micPulse = rememberInfiniteTransition(label = "mic_halo_pulse")
                                        micPulse.animateFloat(
                                            initialValue = 1.0f,
                                            targetValue = 1.24f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "mic_halo_scale"
                                        ).value
                                    } else 1.0f

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("hifz_shatibiyyah_mic_dock"),
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        border = BorderStroke(1.dp, noorColors.goldAccent.copy(alpha = 0.28f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    isMicSessionOpen -> L10n.pick(
                                                        lang,
                                                        "جارٍ الاستماع لتلاوتك... كل كلمة تُنطق بدقة تُكتب فوراً",
                                                        "Listening live... spoken words write automatically"
                                                    )
                                                    progressiveState.isCompleted -> L10n.pick(
                                                        lang,
                                                        "انتهى التسميع. اضغط لتسميع جديد أو توثيق الجلسة",
                                                        "Tasmee complete. Tap Mic for a new session or Finish to seal"
                                                    )
                                                    else -> L10n.pick(
                                                        lang,
                                                        "اضغط الميكروفون وابدأ التلاوة — يُكتب المصحف خلفك كلمة بكلمة",
                                                        "Tap the mic & recite — the Mushaf writes word-by-word"
                                                    )
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isMicSessionOpen) SemanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable(
                                                            enabled = progressiveState.revealedCount > 0 ||
                                                                isMicSessionOpen ||
                                                                liveState.effectiveTranscript.isNotBlank(),
                                                            onClick = finishAndSealSession
                                                        )
                                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                                        .testTag("hifz_finish_seal_btn")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Flag,
                                                        contentDescription = L10n.pick(lang, "إنهاء وتوثيق", "Finish & Seal"),
                                                        tint = if (progressiveState.revealedCount > 0 || isMicSessionOpen) {
                                                            noorColors.goldAccent
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                        },
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = L10n.pick(lang, "إنهاء", "Finish"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (progressiveState.revealedCount > 0 || isMicSessionOpen) {
                                                            MaterialTheme.colorScheme.onSurface
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                        }
                                                    )
                                                }

                                                Box(
                                                    modifier = Modifier.size(82.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isMicSessionOpen) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size((66f * micHaloScale).dp)
                                                                .clip(CircleShape)
                                                                .background(GoldBright.copy(alpha = 0.24f))
                                                        )
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            if (!isMicSessionOpen) {
                                                                pendingMicAction = "STT"
                                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                            } else {
                                                                viewModel.stopHifzLiveMic(clearTranscript = false)
                                                            }
                                                        },
                                                        shape = CircleShape,
                                                        color = if (isMicSessionOpen) SemanticError else Color(0xFF0E445D),
                                                        shadowElevation = 6.dp,
                                                        border = BorderStroke(
                                                            1.5.dp,
                                                            if (isMicSessionOpen) GoldBright else GoldPrimary.copy(alpha = 0.55f)
                                                        ),
                                                        modifier = Modifier
                                                            .size(66.dp)
                                                            .testTag(if (!isMicSessionOpen) "hifz_start_mic_btn" else "hifz_stop_mic_btn")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = if (isMicSessionOpen) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                                                contentDescription = if (isMicSessionOpen) {
                                                                    L10n.pick(lang, "إيقاف الميكروفون", "Stop Mic")
                                                                } else {
                                                                    L10n.pick(lang, "بدء التسميع الصوتي", "Start Live Mic")
                                                                },
                                                                tint = Color.White,
                                                                modifier = Modifier.size(30.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable(
                                                            enabled = progressiveState.revealedCount < progressiveState.totalWords
                                                        ) {
                                                            viewModel.nudgeProgressiveSingleWord()
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                                        .testTag("hifz_dock_hint_btn")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Lightbulb,
                                                        contentDescription = L10n.pick(lang, "تلميح كلمة", "Hint Word"),
                                                        tint = noorColors.goldAccent,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = L10n.pick(lang, "تلميح", "Hint"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }

                                            HorizontalDivider(color = noorColors.goldAccent.copy(alpha = 0.14f))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        if (isPlayingThisVerse) viewModel.stopAudio()
                                                        else viewModel.playReferenceAyah(
                                                            surahNumber = controlSurah,
                                                            ayahNumber = controlAyah,
                                                            explicitReciter = selectedReciter
                                                        )
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("hifz_listen_sheikh_btn"),
                                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                                    shape = RoundedCornerShape(14.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPlayingThisVerse) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        text = if (isPlayingThisVerse) L10n.pick(lang, "إيقاف القراءة", "Stop") else L10n.pick(lang, "استماع للشيخ", "Listen"),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                if (!recState.isRecordingOrPaused) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            pendingMicAction = "RECORD"
                                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("hifz_record_start_btn"),
                                                        shape = RoundedCornerShape(14.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.FiberManualRecord, contentDescription = null, tint = SemanticError, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(5.dp))
                                                        Text(L10n.pick(lang, "تسجيل تلاوتك", "Record"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                } else {
                                                    Button(
                                                        onClick = {
                                                            viewModel.stopRecitationRecording(
                                                                surahNumber = controlSurah,
                                                                fromAyah = controlAyah,
                                                                toAyah = controlAyah,
                                                                testMode = selectedTestMode.key
                                                            )
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("hifz_record_stop_btn"),
                                                        colors = ButtonDefaults.buttonColors(containerColor = SemanticError, contentColor = Color.White),
                                                        shape = RoundedCornerShape(14.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(5.dp))
                                                        Text(L10n.pick(lang, "حفظ التسجيل", "Save"), maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // Restored Classic Clean 3 Primary Actions: Listen | Record | Live Recite + Seal option
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                if (isPlayingThisVerse) viewModel.stopAudio()
                                                else viewModel.playReferenceAyah(
                                                    surahNumber = controlSurah,
                                                    ayahNumber = controlAyah,
                                                    explicitReciter = selectedReciter
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("hifz_listen_sheikh_btn"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldPrimary,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isPlayingThisVerse) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (isPlayingThisVerse) L10n.pick(lang, "إيقاف", "Stop") else L10n.pick(lang, "استماع", "Listen"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (!recState.isRecordingOrPaused) {
                                            OutlinedButton(
                                                onClick = {
                                                    pendingMicAction = "RECORD"
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("hifz_record_start_btn"),
                                                shape = RoundedCornerShape(14.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.FiberManualRecord,
                                                    contentDescription = null,
                                                    tint = SemanticError,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = L10n.pick(lang, "تسجيل", "Record"),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    viewModel.stopRecitationRecording(
                                                        surahNumber = controlSurah,
                                                        fromAyah = controlAyah,
                                                        toAyah = controlAyah,
                                                        testMode = selectedTestMode.key
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("hifz_record_stop_btn"),
                                                colors = ButtonDefaults.buttonColors(containerColor = SemanticError, contentColor = Color.White),
                                                shape = RoundedCornerShape(14.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                            ) {
                                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(L10n.pick(lang, "حفظ", "Save"), maxLines = 1)
                                            }
                                        }

                                        if (!isMicSessionOpen) {
                                            Button(
                                                onClick = {
                                                    pendingMicAction = "STT"
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("hifz_start_mic_btn"),
                                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                                                shape = RoundedCornerShape(14.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                            ) {
                                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = L10n.pick(lang, "تسميع", "Recite"),
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = finishAndSealSession,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("hifz_stop_mic_btn"),
                                                colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = EmeraldDeep),
                                                shape = RoundedCornerShape(14.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                            ) {
                                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(L10n.pick(lang, "إنهاء", "Stop"), fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }
                                    }

                                    if (useProgressiveWriteMode && progressiveState.revealedCount > 0) {
                                        Spacer(Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = finishAndSealSession,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 44.dp)
                                                .testTag("hifz_finish_seal_btn"),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f))
                                        ) {
                                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(L10n.pick(lang, "حفظ وتوثيق الجلسة في السجل المشفّر", "Seal Session in Encrypted Vault"))
                                        }
                                    }
                                }

                                // Live Recording Status (only shown while recording)
                                if (recState.isRecordingOrPaused) {
                                    Spacer(Modifier.height(8.dp))
                                    val sec = recState.elapsedMs / 1000
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = L10n.pick(
                                                lang,
                                                "جارٍ التسجيل: %02d:%02d".format(sec / 60, sec % 60),
                                                "Recording: %02d:%02d".format(sec / 60, sec % 60)
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SemanticError,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(
                                            onClick = {
                                                if (recState.status == RecitationRecordingStatus.PAUSED) viewModel.resumeRecitationRecording()
                                                else viewModel.pauseRecitationRecording()
                                            },
                                            modifier = Modifier.testTag("hifz_record_pause_btn")
                                        ) {
                                            Icon(
                                                if (recState.status == RecitationRecordingStatus.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (recState.status == RecitationRecordingStatus.PAUSED) L10n.pick(lang, "استئناف", "Resume") else L10n.pick(lang, "إيقاف مؤقت", "Pause"))
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { recState.amplitudeNormalized },
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                                        color = SemanticError
                                    )
                                }

                                // Live Speech-to-Text Status, Live Voice Clarity Meter & Provider Diagnostics
                                if (liveState.isActive || liveState.isContinuousSessionActive) {
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { liveState.rmsLevel.coerceIn(0.12f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(4.dp),
                                        color = noorColors.goldAccent
                                    )
                                    if (globalConfig.featureVoiceClarityMeterEnabled) {
                                        Spacer(Modifier.height(8.dp))
                                        val vcScore = liveVoiceClarity.scorePercent
                                        val vcColor = when {
                                            vcScore >= 85 -> SemanticSuccess
                                            vcScore >= 68 -> GoldPrimary
                                            vcScore > 0 -> com.example.ui.theme.SemanticWarning
                                            else -> noorColors.goldAccent
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("hifz_live_voice_clarity_card"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = vcColor.copy(alpha = 0.10f),
                                            border = BorderStroke(1.dp, vcColor.copy(alpha = 0.45f))
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.GraphicEq,
                                                            contentDescription = null,
                                                            tint = vcColor,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Text(
                                                            text = L10n.pick(lang, "وضوح الصوت المباشر", "Live Voice Clarity"),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = vcColor
                                                        )
                                                    }
                                                    Text(
                                                        text = L10n.pick(lang, liveVoiceClarity.labelAr, liveVoiceClarity.labelEn),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = vcColor,
                                                        modifier = Modifier.testTag("hifz_live_voice_clarity_label")
                                                    )
                                                }
                                                LinearProgressIndicator(
                                                    progress = { (vcScore / 100f).coerceIn(0.08f, 1f) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(5.dp)
                                                        .clip(RoundedCornerShape(4.dp)),
                                                    color = vcColor
                                                )
                                                Text(
                                                    text = L10n.pick(lang, liveVoiceClarity.tipAr, liveVoiceClarity.tipEn),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                if (liveState.activeProviderName.isNotBlank() && (liveState.isActive || liveState.isContinuousSessionActive || liveState.status == LiveRecitationStatus.ERROR)) {
                                    Spacer(Modifier.height(4.dp))
                                    val modeLabel = if (liveState.usingOnlineMode) {
                                        L10n.pick(lang, "عبر الإنترنت", "Online", "Onlayn")
                                    } else {
                                        L10n.pick(lang, "دون إنترنت", "Offline", "Oflayn")
                                    }
                                    Text(
                                        text = "${liveState.activeProviderName} · $modeLabel · ${liveState.activeLocale}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("hifz_stt_provider_badge")
                                    )
                                }
                                if (liveState.statusNoteAr.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(L10n.pick(lang, liveState.statusNoteAr, liveState.statusNoteEn), style = MaterialTheme.typography.labelSmall, color = noorColors.goldAccent)
                                }
                                if (liveState.errorMessageAr.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = L10n.pick(lang, liveState.errorMessageAr, liveState.errorMessageEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SemanticError,
                                        modifier = Modifier.testTag("hifz_stt_error_text")
                                    )
                                }
                                if (liveState.status == LiveRecitationStatus.ERROR ||
                                    liveState.status == LiveRecitationStatus.PAUSED ||
                                    (liveState.hasReceivedEmptyResult && !liveState.isContinuousSessionActive)
                                ) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TextButton(
                                            onClick = {
                                                pendingMicAction = "STT"
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            },
                                            modifier = Modifier.testTag("hifz_stt_retry_btn")
                                        ) {
                                            Text(L10n.pick(lang, "إعادة المحاولة", "Retry", "Qayta urinish"))
                                        }
                                        TextButton(
                                            onClick = {
                                                runCatching {
                                                    systemSpeechFallbackLauncher.launch(viewModel.buildSystemSpeechIntent())
                                                }
                                            },
                                            modifier = Modifier.testTag("hifz_stt_system_fallback_btn")
                                        ) {
                                            Text(L10n.pick(lang, "إملاء النظام", "Voice Input", "Tizim ovozli kiritishi"))
                                        }
                                    }
                                }
                                recState.errorAr?.let { err ->
                                    Spacer(Modifier.height(4.dp))
                                    Text(L10n.pick(lang, err, recState.errorEn ?: err), style = MaterialTheme.typography.labelSmall, color = SemanticError)
                                }

                                if (liveState.effectiveTranscript.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${L10n.pick(lang, "النص الملتقط", "Recognized")}: ${liveState.effectiveTranscript}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = {
                                                if (useProgressiveWriteMode) {
                                                    viewModel.submitProgressiveDictation(liveState.effectiveTranscript)
                                                    viewModel.generateProgressiveSessionReportNow()
                                                } else if (activeVerse != null) {
                                                    viewModel.evaluateRecitedVerses(
                                                        listOf(activeVerse),
                                                        liveState.effectiveTranscript,
                                                        testMode = selectedTestMode.key
                                                    )
                                                }
                                            },
                                            modifier = Modifier.testTag("hifz_evaluate_btn")
                                        ) {
                                            Text(L10n.pick(lang, "تقرير التسميع", "Report"))
                                        }
                                    }
                                }

                                // Latest Saved Recording quick play bar (only when a recording was just saved)
                                recState.lastSavedFilePath?.let { savedPath ->
                                    Spacer(Modifier.height(8.dp))
                                    val isPlayingThis = playbackState.isPlaying && playbackState.playingFilePath == savedPath
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = L10n.pick(
                                                lang,
                                                "آخر تسجيل (${recState.lastSavedDurationMs / 1000} ث)",
                                                "Last recording (${recState.lastSavedDurationMs / 1000}s)"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SemanticSuccess
                                        )
                                        TextButton(
                                            onClick = {
                                                if (isPlayingThis) viewModel.stopSavedRecording()
                                                else viewModel.playSavedRecording(savedPath)
                                            },
                                            modifier = Modifier.testTag("hifz_play_last_recording_btn")
                                        ) {
                                            Icon(if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isPlayingThis) L10n.pick(lang, "إيقاف", "Stop") else L10n.pick(lang, "استمع لتلاوتك", "Play Recording"))
                                        }
                                    }
                                }

                                // Optional Manual Input Evaluation (toggled from More Options — feeds progressive dictation too)
                                AnimatedVisibility(visible = showManualInput) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                        OutlinedTextField(
                                            value = manualReciteInput,
                                            onValueChange = { manualReciteInput = it },
                                            label = { Text(L10n.pick(lang, "اكتب أو عدّل النص المتلو للتقييم", "Type or edit recited text")) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("hifz_manual_input_field")
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    val input = manualReciteInput.ifBlank { liveState.effectiveTranscript }
                                                    if (useProgressiveWriteMode) {
                                                        viewModel.submitProgressiveDictation(input)
                                                    } else if (activeVerse != null) {
                                                        viewModel.evaluateRecitedVerses(listOf(activeVerse), input, testMode = selectedTestMode.key)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f).testTag("hifz_manual_submit_btn"),
                                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep)
                                            ) {
                                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    if (useProgressiveWriteMode) L10n.pick(lang, "تطبيق على الصفحة", "Apply to Page")
                                                    else L10n.pick(lang, "تقييم كلمة بكلمة", "Word-by-Word Check")
                                                )
                                            }
                                            TextButton(onClick = {
                                                manualReciteInput = ""
                                                viewModel.clearHifzTranscript()
                                            }) { Text(L10n.pick(lang, "مسح", "Clear")) }
                                        }
                                    }
                                }

                                if (!useProgressiveWriteMode) {
                                    Spacer(Modifier.height(6.dp))
                                    HorizontalDivider(color = noorColors.goldAccent.copy(alpha = 0.16f))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        TextButton(onClick = { if (activeAyahIdx > 0) activeAyahIdx-- }, enabled = activeAyahIdx > 0) {
                                            Text(L10n.pick(lang, "← الآية السابقة", "← Previous"))
                                        }
                                        TextButton(onClick = { if (activeAyahIdx < verses.lastIndex) activeAyahIdx++ }, enabled = activeAyahIdx < verses.lastIndex) {
                                            Text(L10n.pick(lang, "الآية التالية →", "Next →"))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (useProgressiveWriteMode) {
                        progressiveReport?.let { pReport ->
                            item(key = "shatibiyyah_report") {
                                ShatibiyyahSessionReportCard(
                                    report = pReport,
                                    onContinueReciting = {
                                        viewModel.dismissProgressiveSessionReport()
                                        pendingMicAction = "STT"
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    onRestartFromBeginning = {
                                        viewModel.resetProgressiveRecitation()
                                    },
                                    onListenAyah = { sNum, aNum ->
                                        viewModel.playReferenceAyah(sNum, aNum, explicitReciter = selectedReciter)
                                    },
                                    onRetryFromAyah = { sNum, aNum ->
                                        viewModel.retryMistakeAyahFromReport(sNum, aNum)
                                    },
                                    onDismiss = {
                                        viewModel.dismissProgressiveSessionReport()
                                    },
                                    showTajweedAudit = globalConfig.featureTajweedCoachEnabled,
                                    showVoiceClarity = globalConfig.featureVoiceClarityMeterEnabled
                                )
                            }
                        }
                    }

                    report?.let { r ->
                        item { RecitationAssessmentReportCard(report = r) }
                    }
                }

                // 1: Memorization Test (Clean Single Test-Mode Picker + Drill Card + Weak Verses)
                1 -> {
                    item {
                        OutlinedButton(
                            onClick = { showTestModeDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("hifz_test_mode_picker_btn"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "${L10n.pick(lang, "نمط الاختبار", "Test Mode")}: ${L10n.pick(lang, selectedTestMode.labelAr, selectedTestMode.labelEn)}",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = noorColors.goldAccent)
                        }
                    }

                    if (verses.isNotEmpty()) {
                        item {
                            var drillIndex by remember(selectedSurah, selectedTestMode) {
                                mutableIntStateOf(
                                    when (selectedTestMode) {
                                        HifzTestMode.RANDOM_VERSE -> verses.indices.random()
                                        HifzTestMode.MISTAKE_REVISION -> {
                                            val weak = weakVerses.firstOrNull { it.surahNumber == selectedSurah && !it.resolved }
                                            verses.indexOfFirst { it.numberInSurah == weak?.ayahNumber }.coerceAtLeast(0)
                                        }
                                        else -> 0
                                    }
                                )
                            }
                            var showAnswer by remember(selectedSurah, selectedTestMode, drillIndex) { mutableStateOf(false) }
                            var testAnswerText by remember(selectedSurah, selectedTestMode, drillIndex) { mutableStateOf("") }

                            val targetVerses = when (selectedTestMode) {
                                HifzTestMode.FULL_SURAH -> verses
                                HifzTestMode.DAILY_TEST -> verses.take(5)
                                HifzTestMode.REVISION_TEST -> verses.drop(drillIndex).take(3).ifEmpty { verses.take(3) }
                                HifzTestMode.CONTINUE_FROM_VERSE -> verses.drop(drillIndex).take(2).ifEmpty { listOf(verses[drillIndex]) }
                                else -> listOf(verses[drillIndex.coerceIn(0, verses.lastIndex)])
                            }
                            val promptVerse = targetVerses.first()
                            val words = promptVerse.textUthmani.split(" ")
                            val promptDisplay = when (selectedTestMode) {
                                HifzTestMode.COMPLETE_MISSING -> "${words.take((words.size / 2).coerceAtLeast(2)).joinToString(" ")} ......."
                                HifzTestMode.CONTINUE_FROM_VERSE -> "${promptVerse.textUthmani}\n← أكمل الآية التالية (${promptVerse.numberInSurah + 1})"
                                HifzTestMode.FULL_SURAH -> "اتلُ سورة ${currentSurahMeta.nameAr} كاملة (${verses.size} آيات)"
                                HifzTestMode.DAILY_TEST -> "اختبار الورد اليومي: الآيات 1 إلى ${targetVerses.last().numberInSurah}"
                                else -> "اتلُ غيباً: سورة ${currentSurahMeta.nameAr} — آية ${promptVerse.numberInSurah}"
                            }

                            LiquidGlassCard(strong = true) {
                                Text(L10n.pick(lang, selectedTestMode.labelAr, selectedTestMode.labelEn), fontWeight = FontWeight.Bold, color = noorColors.goldAccent)
                                Spacer(Modifier.height(8.dp))
                                WarmIvoryParchmentCard {
                                    Text(
                                        text = promptDisplay,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 20.sp,
                                        color = IvoryInk,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (showAnswer) {
                                    Spacer(Modifier.height(8.dp))
                                    targetVerses.forEach { v ->
                                        Text("${v.textUthmani} ﴿${v.numberInSurah}﴾", fontFamily = AmiriFontFamily, fontSize = 18.sp)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = testAnswerText,
                                    onValueChange = { testAnswerText = it },
                                    label = { Text(L10n.pick(lang, "أدخل تلاوتك للتصحيح الفوري", "Enter recitation to evaluate")) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val spoken = testAnswerText.ifBlank { liveState.effectiveTranscript }
                                            viewModel.evaluateRecitedVerses(targetVerses, spoken, testMode = selectedTestMode.key)
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep)
                                    ) { Text(L10n.pick(lang, "تصحيح", "Grade")) }
                                    OutlinedButton(onClick = { showAnswer = !showAnswer }) {
                                        Text(if (showAnswer) L10n.pick(lang, "إخفاء", "Hide") else L10n.pick(lang, "إظهار", "Reveal"))
                                    }
                                    OutlinedButton(onClick = {
                                        drillIndex = if (selectedTestMode == HifzTestMode.RANDOM_VERSE) {
                                            verses.indices.random()
                                        } else {
                                            (drillIndex + 1) % verses.size.coerceAtLeast(1)
                                        }
                                        showAnswer = false
                                        testAnswerText = ""
                                    }) { Text(L10n.pick(lang, "التالي", "Next")) }
                                }
                            }
                        }
                    }

                    report?.let { r -> item { RecitationAssessmentReportCard(report = r) } }

                    if (weakVerses.isNotEmpty()) {
                        item { NoorSectionHeader(title = L10n.pick(lang, "الآيات الأكثر حاجة للمراجعة (${weakVerses.size})", "Weak Verses (${weakVerses.size})")) }
                        items(weakVerses, key = { "weak_${it.id}" }) { w ->
                            val s = SurahCatalog.findSurah(w.surahNumber)
                            LiquidGlassCard {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("سورة ${s.nameAr} — آية ${w.ayahNumber}", fontWeight = FontWeight.Bold)
                                        Text("مرات الخطأ: ${w.missCount} · ${w.lastMistakeNote}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = {
                                        viewModel.playReferenceAyah(w.surahNumber, w.ayahNumber, explicitReciter = selectedReciter)
                                    }) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Listen")
                                    }
                                    IconButton(onClick = { viewModel.markWeakVerseResolved(w.id, !w.resolved) }) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Resolve", tint = if (w.resolved) SemanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // 2: Progress Tracking, Memorization Plans & Saved Recordings Archive
                2 -> {
                    item {
                        Button(
                            onClick = { showPlanDialog = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "إنشاء جدول حفظ ومراجعة شخصي", "Create Memorization Plan"))
                        }
                    }
                    items(plans, key = { "plan_${it.id}" }) { p ->
                        val surah = SurahCatalog.findSurah(p.targetSurahNumber)
                        val progress = ((p.currentAyah - p.fromAyah + 1).toFloat() / (p.toAyah - p.fromAyah + 1).coerceAtLeast(1)).coerceIn(0f, 1f)
                        LiquidGlassCard {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.title, fontWeight = FontWeight.Bold)
                                    Text("سورة ${surah.nameAr} (${p.fromAyah}–${p.toAyah}) · وصلت إلى آية ${p.currentAyah}", style = MaterialTheme.typography.bodySmall, color = noorColors.goldAccent)
                                }
                                IconButton(onClick = { viewModel.deleteHifzPlan(p.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Plan", tint = SemanticError)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = GoldPrimary)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.advanceHifzPlan(p) },
                                enabled = !p.isCompleted,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep)
                            ) {
                                Text(if (p.isCompleted) "مكتمل بحمد الله ✓" else "تسجيل ورد اليوم (+${p.dailyAyahTarget} آيات)")
                            }
                        }
                    }

                    item { NoorSectionHeader(title = L10n.pick(lang, "أرشيف تسجيلات التلاوة (${recordings.size})", "Saved Recordings (${recordings.size})")) }
                    if (recordings.isEmpty()) {
                        item {
                            LiquidGlassCard {
                                Text(L10n.pick(lang, "لا توجد تسجيلات صوتية محفوظة بعد. استخدم زر «تسجيل» لحفظ تلاوتك.", "No saved recordings yet. Use 'Record' to save your recitation."))
                            }
                        }
                    }
                    items(recordings, key = { "rec_${it.id}" }) { rec ->
                        val s = SurahCatalog.findSurah(rec.surahNumber)
                        val isPlaying = playbackState.isPlaying && playbackState.playingFilePath == rec.filePath
                        LiquidGlassCard(goldBorder = rec.teacherReviewStatus == "APPROVED") {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("سورة ${s.nameAr} (${rec.fromAyah}–${rec.toAyah}) · ${rec.durationMs / 1000}ث", fontWeight = FontWeight.Bold)
                                    Text("الدقة: ${rec.accuracyPercent}% · الحالة: ${rec.teacherReviewStatus}", style = MaterialTheme.typography.labelSmall, color = noorColors.goldAccent)
                                    if (rec.teacherComment.isNotBlank()) {
                                        Text("ملاحظة المعلم: ${rec.teacherComment}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                IconButton(onClick = {
                                    if (isPlaying) viewModel.stopSavedRecording()
                                    else viewModel.playSavedRecording(rec.filePath)
                                }) {
                                    Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = "Play Recording", tint = noorColors.goldAccent)
                                }
                                IconButton(onClick = {
                                    val nextStatus = if (rec.teacherReviewStatus == "APPROVED") "NEEDS_REVISION" else "APPROVED"
                                    viewModel.reviewStudentRecording(rec.id, nextStatus, rec.teacherComment)
                                }) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Approve Recording",
                                        tint = if (rec.teacherReviewStatus == "APPROVED") SemanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteSavedRecording(rec) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Recording", tint = SemanticError)
                                }
                            }
                        }
                    }

                    item {
                        val avgAcc = if (logs.isEmpty()) 0 else logs.map { it.accuracyPercent }.average().toInt()
                        NoorSectionHeader(title = L10n.pick(lang, "سجل جلسات التسميع (المتوسط $avgAcc%)", "Revision Log (Avg $avgAcc%)"))
                    }
                    items(logs.take(15), key = { "log_${it.id}" }) { log ->
                        val s = SurahCatalog.findSurah(log.surahNumber)
                        LiquidGlassCard {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("سورة ${s.nameAr} (${log.fromAyah}–${log.toAyah})", fontWeight = FontWeight.Bold)
                                    Text("${log.dateKey} · الدقة: ${log.accuracyPercent}% · ${log.sessionType}", style = MaterialTheme.typography.bodySmall, color = noorColors.goldAccent)
                                }
                                TextButton(onClick = { viewModel.approveHifzLog(log.id, !log.teacherApproved) }) {
                                    Text(if (log.teacherApproved) "معتمد ✓" else "اعتماد", color = if (log.teacherApproved) SemanticSuccess else noorColors.goldAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Clean Surah Picker Dialog (replaces 12 cluttered horizontal chips!)
    if (showSurahPicker) {
        var query by remember { mutableStateOf("") }
        val filtered = remember(query) {
            val q = query.trim()
            if (q.isBlank()) SurahCatalog.allSurahs
            else SurahCatalog.allSurahs.filter {
                it.nameAr.contains(q, ignoreCase = true) ||
                    it.nameEn.contains(q, ignoreCase = true) ||
                    it.number.toString() == q
            }
        }
        AlertDialog(
            onDismissRequest = { showSurahPicker = false },
            modifier = Modifier.testTag("hifz_surah_picker_dialog"),
            title = { Text(L10n.pick(lang, "اختر السورة", "Choose Surah"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(L10n.pick(lang, "ابحث باسم السورة أو رقمها", "Search Surah name or number")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.number }) { s ->
                            val isSel = s.number == selectedSurah
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedSurah = s.number
                                        activeAyahIdx = 0
                                        viewModel.loadHifzSurah(s.number)
                                        showSurahPicker = false
                                    },
                                color = if (isSel) GoldPrimary.copy(alpha = 0.16f) else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${s.number}. ${L10n.pick(lang, s.nameAr, s.nameEn)}", fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                                    if (isSel) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSurahPicker = false }) { Text(L10n.pick(lang, "إغلاق", "Close")) } }
        )
    }

    if (showPagePicker) {
        MushafPagePickerDialog(
            currentPage = selectedPage,
            onSelectPage = { page ->
                activeAyahIdx = 0
                viewModel.loadHifzMushafPage(page)
            },
            onDismiss = { showPagePicker = false }
        )
    }

    // Unified Clean Settings & Ultra-Rare Studios Sheet (keeps the main writing page 100% uncluttered!)
    if (showMoreToolsDialog) {
        AlertDialog(
            onDismissRequest = { showMoreToolsDialog = false },
            modifier = Modifier.testTag("hifz_more_options_dialog"),
            title = { Text(L10n.pick(lang, "الإعدادات واستوديوهات الحفظ", "Hifz Settings & Studios"), fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Scope: By Page / By Surah
                    item {
                        Text(
                            text = L10n.pick(lang, "نطاق التسميع", "Scope"),
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassChip(
                                label = L10n.pick(lang, "بالصفحة (١–٦٠٤)", "By Page"),
                                selected = isPageMode,
                                onClick = {
                                    viewModel.toggleHifzScopeMode(pageMode = true, currentSurah = selectedSurah)
                                },
                                modifier = Modifier.weight(1f).testTag("hifz_scope_page_btn")
                            )
                            LiquidGlassChip(
                                label = L10n.pick(lang, "بالسورة (١–١١٤)", "By Surah"),
                                selected = !isPageMode,
                                onClick = {
                                    viewModel.toggleHifzScopeMode(pageMode = false, currentSurah = selectedSurah)
                                },
                                modifier = Modifier.weight(1f).testTag("hifz_scope_surah_btn")
                            )
                        }
                    }

                    // Reciter
                    item {
                        Text(
                            text = L10n.pick(lang, "القارئ", "Reciter"),
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        ChooseReciterButton(
                            selectedReciter = selectedReciter,
                            onSelectReciter = { viewModel.selectReciter(it) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Paper Theme
                    item {
                        Text(
                            text = L10n.pick(lang, "مظهر الورقة", "Paper Theme"),
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                QuranReadingTheme.LIGHT to L10n.pick(lang, "ورقي شاطبي", "Parchment"),
                                QuranReadingTheme.SEPIA to L10n.pick(lang, "أثري دافئ", "Antique"),
                                QuranReadingTheme.EMERALD_COMFORT to L10n.pick(lang, "زمردي", "Emerald"),
                                QuranReadingTheme.NIGHT to L10n.pick(lang, "ليلي", "Night")
                            ).forEach { (t, lbl) ->
                                val active = readingTheme == t ||
                                    (readingTheme == QuranReadingTheme.AUTO && t == QuranReadingTheme.LIGHT)
                                LiquidGlassChip(
                                    label = lbl,
                                    selected = active,
                                    onClick = { onSelectReadingTheme(t) },
                                    modifier = Modifier.testTag("hifz_shatibiyyah_theme_${t.key}")
                                )
                            }
                        }
                    }

                    // Display Style Mode
                    item {
                        Text(
                            text = L10n.pick(lang, "نمط العرض", "Display Mode"),
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiquidGlassChip(
                                label = L10n.pick(lang, "يكتب من وراك", "Write-As-Recite"),
                                selected = reciteDisplayTab == HifzReciteDisplayTab.PROGRESSIVE_TEXT,
                                onClick = {
                                    reciteDisplayTab = HifzReciteDisplayTab.PROGRESSIVE_TEXT
                                    selectedTab = 0
                                    showMoreToolsDialog = false
                                }
                            )
                            LiquidGlassChip(
                                label = L10n.pick(lang, "آية بآية", "Ayah Card"),
                                selected = reciteDisplayTab == HifzReciteDisplayTab.SINGLE_AYAH,
                                onClick = {
                                    reciteDisplayTab = HifzReciteDisplayTab.SINGLE_AYAH
                                    selectedTab = 0
                                    showMoreToolsDialog = false
                                }
                            )
                        }
                    }

                    // Quick Toggles
                    item {
                        Text(
                            text = L10n.pick(lang, "خيارات القراءة", "Reading Helpers"),
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    ghostPreviewEnabled = !ghostPreviewEnabled
                                    showMoreToolsDialog = false
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(if (ghostPreviewEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (ghostPreviewEnabled) L10n.pick(lang, "إخفاء التلميح الباهت", "Hide Ghost Peek")
                                    else L10n.pick(lang, "إظهار تلميح باهت للكلمات", "Enable Ghost Peek"),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    tajweedColorModeEnabled = !tajweedColorModeEnabled
                                    showMoreToolsDialog = false
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (tajweedColorModeEnabled) L10n.pick(lang, "إخفاء دليل التجويد", "Hide Tajweed Legend")
                                    else L10n.pick(lang, "إظهار تلوين ودليل التجويد", "Show Tajweed Colors"),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    showTafsirCard = !showTafsirCard
                                    selectedTab = 0
                                    showMoreToolsDialog = false
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hifz_toggle_tafsir_btn")
                            ) {
                                Icon(Icons.Rounded.AutoStories, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (showTafsirCard) L10n.pick(lang, "إخفاء التفسير", "Hide Tafsir")
                                    else L10n.pick(lang, "عرض تفسير الآية", "Show Verse Tafsir"),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    showManualInput = !showManualInput
                                    selectedTab = 0
                                    showMoreToolsDialog = false
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hifz_toggle_manual_input_btn")
                            ) {
                                Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (showManualInput) L10n.pick(lang, "إخفاء التصحيح اليدوي", "Hide Manual Check")
                                    else L10n.pick(lang, "كتابة / تعديل النص للتصحيح", "Manual Text Evaluation"),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    showMoreToolsDialog = false
                                    showAlertStudioDialog = true
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hifz_open_alert_studio_btn")
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, null, tint = noorColors.goldAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "إعدادات التنبيه الصوتي عند الخطأ", "Voice Mistake Alert Studio"), modifier = Modifier.weight(1f))
                            }
                            OutlinedButton(
                                onClick = {
                                    showMoreToolsDialog = false
                                    runCatching { systemSpeechFallbackLauncher.launch(viewModel.buildSystemSpeechIntent()) }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hifz_system_stt_fallback_btn")
                            ) {
                                Icon(Icons.Rounded.RecordVoiceOver, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "إملاء صوتي عبر النظام (بديل)", "System Voice Dictation"), modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Ultra-Rare Hifz Studios
                    item {
                        Text(
                            text = L10n.pick(lang, "استوديوهات الحفظ المتقدمة", "Advanced Hifz Studios"),
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { showMoreToolsDialog = false; onOpenLiveDictation(selectedSurah) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hifz_open_live_dictation_card")
                            ) {
                                Icon(Icons.Rounded.Mic, null, tint = noorColors.goldAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "اللوحة الإملائية الحرة المستقلة", "Standalone Dictation Studio"), modifier = Modifier.weight(1f))
                            }
                            OutlinedButton(
                                onClick = { showMoreToolsDialog = false; onOpenContinueAyahExam() },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.RecordVoiceOver, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "امتحان الإكمال الغيبي بالصوت", "Voice Continuation Exam"), modifier = Modifier.weight(1f))
                            }
                            OutlinedButton(
                                onClick = { showMoreToolsDialog = false; onOpenShadowing() },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Headphones, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "المعلّم الصوتي (Shadowing)", "Quran Shadowing"), modifier = Modifier.weight(1f))
                            }
                            OutlinedButton(
                                onClick = { showMoreToolsDialog = false; onOpenMutashabihatRadar() },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Radar, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "رادار المتشابهات الصوتية", "Mutashabihat Radar"), modifier = Modifier.weight(1f))
                            }
                            OutlinedButton(
                                onClick = { showMoreToolsDialog = false; onOpenHuffazChallenge() },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "تحدي الحفّاظ العشوائي", "Huffaz Random Challenge"), modifier = Modifier.weight(1f))
                            }
                            OutlinedButton(
                                onClick = { showMoreToolsDialog = false; onOpenHifzHeatmap() },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.GridView, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "خريطة الحفظ (١١٤ سورة)", "114-Surah Heatmap"), modifier = Modifier.weight(1f))
                            }
                            OutlinedButton(
                                onClick = { showMoreToolsDialog = false; onOpenMushaf(selectedSurah) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hifz_open_mushaf_btn")
                            ) {
                                Icon(Icons.Rounded.MenuBook, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(L10n.pick(lang, "فتح السورة في المصحف", "Open Surah in Mushaf"), modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMoreToolsDialog = false }) { Text(L10n.pick(lang, "تم", "Done")) } }
        )
    }

    // Smart Voice & Acoustic Mistake Alert Coach Studio
    if (showAlertStudioDialog) {
        AlertDialog(
            onDismissRequest = { showAlertStudioDialog = false },
            modifier = Modifier.testTag("hifz_alert_studio_dialog"),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = noorColors.goldAccent)
                    Text(
                        L10n.pick(lang, "المعلّم والتنبيه الصوتي للأخطاء", "Voice Mistake Coach"),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                L10n.pick(lang, "تفعيل التنبيه عند الخطأ", "Enable Error Alerts"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Switch(
                                checked = mistakeSoundEnabled,
                                onCheckedChange = { viewModel.toggleMistakeSoundEnabled() }
                            )
                        }
                    }

                    item {
                        Text(
                            L10n.pick(lang, "اختر نمط التنبيه (مع تجربة فورية)", "Choose Alert Style (live preview)"),
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(MistakeAlertMode.entries) { mode ->
                        val selected = mistakeAlertConfig.mode == mode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) GoldPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(if (selected) 1.4.dp else 0.8.dp, if (selected) GoldPrimary else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateMistakeAlertConfig(mistakeAlertConfig.copy(mode = mode))
                                    viewModel.previewMistakeAlertMode(mode)
                                }
                                .testTag("alert_mode_${mode.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        L10n.pick(lang, mode.labelAr, mode.labelEn),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) noorColors.goldAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        L10n.pick(lang, mode.descAr, mode.descEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.previewMistakeAlertMode(mode) },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = "Preview", tint = if (selected) GoldBright else noorColors.goldAccent)
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(L10n.pick(lang, "نطق الكلمة الصحيحة عند التكرار", "Whisper Word on Repeat"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(L10n.pick(lang, "بعد خطأين متتاليين على نفس الكلمة", "After 2 stumbles on same word"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = mistakeAlertConfig.autoSpeakWordOnRepeat,
                                onCheckedChange = {
                                    viewModel.updateMistakeAlertConfig(mistakeAlertConfig.copy(autoSpeakWordOnRepeat = it))
                                }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(L10n.pick(lang, "نغمة إتمام الآية", "Ayah Complete Chime"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(L10n.pick(lang, "وتر هادئ عند إنهاء الآية بدقة", "Serene triad chord on ayah finish"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = mistakeAlertConfig.ayahCompleteChime,
                                onCheckedChange = {
                                    viewModel.updateMistakeAlertConfig(mistakeAlertConfig.copy(ayahCompleteChime = it))
                                }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(L10n.pick(lang, "الاهتزاز التفاعلي المرافق", "Haptic Pulse Feedback"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = mistakeAlertConfig.hapticsEnabled,
                                onCheckedChange = {
                                    viewModel.updateMistakeAlertConfig(mistakeAlertConfig.copy(hapticsEnabled = it))
                                }
                            )
                        }
                    }

                    item {
                        Text(
                            L10n.pick(lang, "سرعة الصوت العربي", "Arabic Voice Speed"),
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                0.78f to L10n.pick(lang, "بطيء", "Slow"),
                                0.92f to L10n.pick(lang, "هادئ", "Calm"),
                                1.08f to L10n.pick(lang, "سريع", "Crisp")
                            ).forEach { (rate, lbl) ->
                                val active = kotlin.math.abs(mistakeAlertConfig.speechRate - rate) < 0.05f
                                LiquidGlassChip(
                                    label = lbl,
                                    selected = active,
                                    onClick = {
                                        viewModel.updateMistakeAlertConfig(mistakeAlertConfig.copy(speechRate = rate))
                                        viewModel.previewMistakeAlertMode(mistakeAlertConfig.mode)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlertStudioDialog = false }) {
                    Text(L10n.pick(lang, "حفظ وإغلاق", "Save & Close"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 8 Memorization Test Modes Selector Dialog
    if (showTestModeDialog) {
        AlertDialog(
            onDismissRequest = { showTestModeDialog = false },
            modifier = Modifier.testTag("hifz_test_mode_dialog"),
            title = { Text(L10n.pick(lang, "اختر نمط اختبار الحفظ", "Choose Memorization Test Mode"), fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(HifzTestMode.entries, key = { it.key }) { mode ->
                        val isSel = selectedTestMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedTestMode = mode
                                    showTestModeDialog = false
                                }
                                .testTag("hifz_mode_${mode.key.lowercase()}"),
                            color = if (isSel) GoldPrimary.copy(alpha = 0.16f) else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(L10n.pick(lang, mode.labelAr, mode.labelEn), fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                                if (isSel) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTestModeDialog = false }) { Text(L10n.pick(lang, "إغلاق", "Close")) } }
        )
    }

    if (showPlanDialog) {
        var title by remember { mutableStateOf("ورد حفظ جزء عمّ") }
        var surahText by remember { mutableStateOf(selectedSurah.toString()) }
        var fromText by remember { mutableStateOf("1") }
        var toText by remember { mutableStateOf("15") }
        var dailyText by remember { mutableStateOf("5") }
        AlertDialog(
            onDismissRequest = { showPlanDialog = false },
            title = { Text("جدول حفظ ومراجعة جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الخطة") }, singleLine = true)
                    OutlinedTextField(value = surahText, onValueChange = { surahText = it.filter(Char::isDigit) }, label = { Text("رقم السورة (1-114)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = fromText, onValueChange = { fromText = it.filter(Char::isDigit) }, label = { Text("من آية") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = toText, onValueChange = { toText = it.filter(Char::isDigit) }, label = { Text("إلى آية") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = dailyText, onValueChange = { dailyText = it.filter(Char::isDigit) }, label = { Text("الهدف اليومي (آيات)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveHifzPlan(
                        title,
                        surahText.toIntOrNull() ?: 1,
                        fromText.toIntOrNull() ?: 1,
                        toText.toIntOrNull() ?: 10,
                        dailyText.toIntOrNull() ?: 5
                    )
                    showPlanDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showPlanDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showSessionHistoryDialog) {
        val sessions = remember(masteredVaultVersion, showSessionHistoryDialog) {
            MadinahMushafHifzVault.loadAllSessionRecords(context)
        }
        val summary = remember(masteredVaultVersion, showSessionHistoryDialog) {
            MadinahMushafHifzVault.getVaultSecuritySummary(context)
        }
        MadinahMushafSessionHistoryDialog(
            sessions = sessions,
            securitySummary = summary,
            onClearHistory = {
                MadinahMushafHifzVault.clearAll(context)
            },
            onDismiss = { showSessionHistoryDialog = false }
        )
    }

    if (showMadaniNoteDialog) {
        val noteTargetPage = if (isPageMode) {
            selectedPage.coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES)
        } else {
            verses.firstOrNull {
                it.surahNumber == progressiveState.currentSurahNumber &&
                    it.numberInSurah == progressiveState.currentAyahNumber
            }?.pageNumber?.takeIf { it in 1..MadinahMushafPageCatalog.TOTAL_PAGES }
                ?: activeVerse?.pageNumber?.takeIf { it in 1..MadinahMushafPageCatalog.TOTAL_PAGES }
                ?: currentSurahMeta.startPage
        }
        val existingNote = remember(noteTargetPage, masteredVaultVersion) {
            MadinahMushafHifzVault.getPageNote(context, noteTargetPage)
        }
        MadinahMushafEncryptedNoteDialog(
            pageNumber = noteTargetPage,
            existingNote = existingNote,
            onSaveNote = { rawNote ->
                MadinahMushafHifzVault.savePageNote(context, noteTargetPage, rawNote)
                showMadaniNoteDialog = false
            },
            onDismiss = { showMadaniNoteDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecitationAssessmentReportCard(report: RecitationAssessmentReport) {
    val lang = LocalAppLanguage.current
    val levelColor = when (report.overallLevel) {
        RecitationOverallLevel.EXCELLENT -> SemanticSuccess
        RecitationOverallLevel.GOOD_REVIEW -> GoldPrimary
        RecitationOverallLevel.NEEDS_REVISION -> SemanticWarning
        RecitationOverallLevel.RECOGNITION_UNCLEAR -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    LiquidGlassCard(strong = true, goldBorder = report.overallLevel == RecitationOverallLevel.EXCELLENT) {
        Text(
            text = "${L10n.pick(lang, report.overallLevel.labelAr, report.overallLevel.labelEn)} — ${report.accuracyPercent}%",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = levelColor
        )
        Spacer(Modifier.height(4.dp))
        Text(L10n.pick(lang, report.summaryAr, report.summaryEn), style = MaterialTheme.typography.bodySmall)

        if (report.wordEvaluations.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                report.wordEvaluations.take(40).forEach { w ->
                    val (bg, borderCol, label) = when (w.status) {
                        WordEvaluationStatus.CORRECT -> Triple(SemanticSuccess.copy(alpha = 0.16f), SemanticSuccess, w.expectedWord.orEmpty())
                        WordEvaluationStatus.OMITTED -> Triple(SemanticError.copy(alpha = 0.16f), SemanticError, "ناقص: ${w.expectedWord}")
                        WordEvaluationStatus.REPLACED -> Triple(SemanticError.copy(alpha = 0.16f), SemanticError, "${w.expectedWord} ← ${w.spokenWord}")
                        WordEvaluationStatus.ADDED -> Triple(SemanticWarning.copy(alpha = 0.16f), SemanticWarning, "زائد: ${w.spokenWord}")
                        WordEvaluationStatus.REPEATED -> Triple(SemanticWarning.copy(alpha = 0.16f), SemanticWarning, "مكرر: ${w.spokenWord}")
                        WordEvaluationStatus.PHONETIC_UNCERTAIN -> Triple(GoldPrimary.copy(alpha = 0.18f), GoldPrimary, "فرق صوتي: ${w.expectedWord}")
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .border(1.dp, borderCol, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = L10n.pick(
                lang,
                "ملاحظة: الفروق الصوتية المصنّفة بـ «فرق صوتي» قد تكون ناتجة عن التعرف الآلي وليست خطأً جازماً — يُنصح بمراجعة المعلم للتثبت.",
                "Note: Items marked 'Phonetic Uncertain' may stem from ASR variance and are not confirmed Quranic errors — teacher verification is recommended."
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
