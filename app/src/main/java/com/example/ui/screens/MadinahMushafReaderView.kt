package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AudioPlaybackState
import com.example.audio.LiveRecitationState
import com.example.audio.LiveRecitationStatus
import com.example.audio.RecitationRecordingState
import com.example.audio.RecordingPlaybackState
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.data.local.db.StudentRecitationRecordingEntity
import com.example.data.quran.AyahLinguisticAnalysis
import com.example.data.quran.AyahPageRegion
import com.example.data.quran.MushafCoordinateRepository
import com.example.data.quran.MushafCoordinateTransform
import com.example.data.quran.MushafDownloadProgress
import com.example.data.quran.MushafHighlightStyle
import com.example.data.quran.MushafPageImageManager
import com.example.data.quran.MushafPageLayout
import com.example.data.quran.MushafPageLoadResult
import com.example.data.quran.QuranLinguisticRepository
import com.example.domain.model.AudioRepeatMode
import com.example.domain.model.QuranDisplayMode
import com.example.domain.model.QuranReadingTheme
import com.example.domain.model.QuranVerse
import com.example.domain.quran.MadinahMushafHifzVault
import com.example.domain.quran.MadinahMushafWordMapper
import com.example.domain.quran.MushafBlankMaskMode
import com.example.domain.quran.MushafWordSlot
import com.example.domain.quran.ProgressiveRecitationState
import com.example.domain.quran.ProgressiveSessionReport
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.SemanticSuccess
import com.example.viewmodel.EcosystemViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

// Warm eye-comfort yellowish cream parchment matching the Madinah Mushaf reading screenshots
private val MushafPaperBg = Color(0xFFFAF0CA)
private val MushafNightPaper = Color(0xFF0A1411)
private val MushafOverlayBarBg = Color(0xE016191D)

// Soft yellowish cream tint for daytime width_1024 PNGs: maps pure white (255,255,255) -> #FAF0CA while keeping ink crisp black
private val MushafWarmPaperColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.980f, 0f, 0f, 0f, 0f,
            0f, 0.941f, 0f, 0f, 0f,
            0f, 0f, 0.792f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

// Gentle inverted-sepia matrix for reading printed Mushaf page images comfortably at night
private val MushafNightColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.88f, 0f, 0f, 0f, 238f,
            0f, -0.88f, 0f, 0f, 235f,
            0f, 0f, -0.85f, 0f, 224f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

/**
 * Interactive 604-Page Madinah Mushaf Page-Image Reader.
 *
 * Key engineering guarantees:
 * - Authentic untouched printed Madinah Mushaf page images without redundant outer frames/borders.
 * - Touch-anywhere vertical scrolling & horizontal page swiping (pinch-zoom only consumes 2-finger
 *   or zoomed-pan gestures, never blocking single-finger drags at 1.0x zoom).
 * - Clean gesture separation:
 *     * Single tap on an **empty area** -> toggles Clean Full-Screen Mushaf Mode (or dismisses open menu).
 *     * Single tap or long press on an **Ayah** -> accurately selects & highlights that exact Ayah
 *       with a clean translucent fill and opens the non-overlapping RTL contextual toolbar.
 *     * Vertical drag / horizontal swipe -> scrolls or turns page without accidental Ayah selection.
 * - Auto-downloads `ayahinfo_1024.db` once silently in the background when online for pixel-exact
 *   604-page glyph coordinates synced to `width_1024` Madinah PNGs.
 * - Independent live audio highlight tracking that NEVER interrupts or restarts Sheikh audio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MadinahMushafReaderView(
    imageManager: MushafPageImageManager,
    coordinateRepository: MushafCoordinateRepository,
    linguisticRepository: QuranLinguisticRepository,
    initialPage: Int,
    activeSyncedPage: Int?,
    activeSyncedVerse: QuranVerse?,
    activeRecitedAyah: Pair<Int, Int>?,
    activeWordPosition: Int?,
    hasVerifiedWordTiming: Boolean,
    isAudioPlaying: Boolean,
    isNightTheme: Boolean,
    audioState: AudioPlaybackState = AudioPlaybackState(),
    selectedReciterName: String = "",
    isOverlayVisible: Boolean = false,
    onToggleOverlay: () -> Unit = {},
    onBack: () -> Unit = {},
    onOpenSurahIndex: (() -> Unit)? = null,
    onSwitchDisplayMode: (QuranDisplayMode) -> Unit = {},
    onStopAudio: () -> Unit = {},
    onPreviousAudio: () -> Unit = {},
    onNextAudio: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onCycleSpeed: () -> Unit = {},
    onSelectSpeed: (Float) -> Unit = { _ -> onCycleSpeed() },
    onOpenReciterPicker: () -> Unit = {},
    isLiveMicActive: Boolean = false,
    onToggleLiveMic: () -> Unit = {},
    savedLastReadPage: Int = 1,
    onJumpToLastReadPage: () -> Unit = {},
    jumpToPageRequest: Pair<Int, Int>? = null,
    initialHighlightAyah: Pair<Int, Int>? = null,
    highlightStyle: MushafHighlightStyle,
    bookmarkedKeys: Set<Pair<Int, Int>>,
    loadPageVerses: suspend (Int) -> List<QuranVerse>,
    onPageChanged: (pageNumber: Int, primarySurah: Int, isUserNavigation: Boolean) -> Unit,
    onToggleAudio: () -> Unit,
    onUpdateHighlightStyle: (MushafHighlightStyle) -> Unit,
    onReadFromAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onPlaySingleAyah: (surahNumber: Int, ayahNumber: Int, pageNumber: Int) -> Unit,
    onRepeatAyahRange: (surahNumber: Int, fromAyah: Int, toAyah: Int) -> Unit,
    onToggleBookmarkAyah: (surahNumber: Int, ayahNumber: Int, textUthmani: String) -> Unit,
    onAddToMemorization: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenInMemorization: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onStatusBanner: (String) -> Unit,
    onSwitchToTextMushaf: () -> Unit,
    isSurahAudioCachedOffline: (Int) -> Boolean = { false },
    isDownloadingSurahAudio: (Int) -> Boolean = { false },
    onDownloadSurahAudio: (Int) -> Unit = {},
    onToggleNightTheme: (Boolean) -> Unit = {},
    readingTheme: QuranReadingTheme = if (isNightTheme) QuranReadingTheme.NIGHT else QuranReadingTheme.LIGHT,
    onSelectReadingTheme: (QuranReadingTheme) -> Unit = { theme ->
        onToggleNightTheme(theme == QuranReadingTheme.NIGHT)
    },
    ecosystemViewModel: EcosystemViewModel? = null,
    pendingVisualHifzPageRequest: Pair<Int, Int>? = null,
    onConsumeVisualHifzRequest: () -> Unit = {},
    startVisualHifzMode: Boolean = false,
    onPlaySingleAyahRepeat: ((surahNumber: Int, ayahNumber: Int, pageNumber: Int, repeatCount: Int) -> Unit)? = null,
    onSetSleepTimerMinutes: (Int?) -> Unit = {},
    onOpenCarNightMode: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val downloadProgress by imageManager.progress.collectAsStateWithLifecycle()
    val coordPackStatus by coordinateRepository.packStatus.collectAsStateWithLifecycle()

    val safeInitialIndex = (initialPage.coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES) - 1)
    val pagerState = rememberPagerState(
        initialPage = safeInitialIndex,
        pageCount = { MadinahMushafPageCatalog.TOTAL_PAGES }
    )

    var nightInvertEnabled by remember(isNightTheme, readingTheme) {
        mutableStateOf(isNightTheme || readingTheme == QuranReadingTheme.NIGHT)
    }
    var activePaperTheme by remember(readingTheme, isNightTheme) {
        mutableStateOf(
            when {
                isNightTheme -> QuranReadingTheme.NIGHT
                readingTheme == QuranReadingTheme.AUTO -> QuranReadingTheme.LIGHT
                else -> readingTheme
            }
        )
    }
    var twoPageSpreadEnabled by rememberSaveable { mutableStateOf(true) }
    var focusSpotlightEnabled by rememberSaveable { mutableStateOf(false) }
    var showSplitTafsir by rememberSaveable { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showOfflineManagerDialog by remember { mutableStateOf(false) }
    var showHighlightSettingsDialog by remember { mutableStateOf(false) }
    var showMushafSettingsDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var zoomOffset by remember { mutableStateOf(Offset.Zero) }
    var coordReloadNonce by remember { mutableIntStateOf(0) }
    var hasEmittedInitialPage by remember(initialPage) { mutableStateOf(false) }
    var lastAutoSyncedPage by remember(initialPage) { mutableStateOf<Int?>(null) }

    // Interactive Ayah Selection & Contextual Action Menu State (single active selection at a time)
    var selectedAyah by remember { mutableStateOf<AyahPageRegion?>(null) }
    var searchHighlightAyah by remember(initialHighlightAyah) { mutableStateOf(initialHighlightAyah) }
    var showContextualMenu by remember { mutableStateOf(false) }
    var currentPageVerses by remember { mutableStateOf<List<QuranVerse>>(emptyList()) }

    // Linguistic Analysis Sheet (I'rab / Sarf / Tafsir) State
    var activeLinguisticAnalysis by remember { mutableStateOf<AyahLinguisticAnalysis?>(null) }
    var activeLinguisticTab by remember { mutableStateOf(LinguisticSheetTab.IRAB) }

    // Repeat Ayah Range / Smart Hifz Repeat Dialog & Engine State
    var repeatRangeTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var smartHifzSession by remember { mutableStateOf<SmartHifzRepeatSession?>(null) }
    var smartHifzWasPlaying by remember { mutableStateOf(false) }

    // Persistent Daily Khatmah Plan & Sleep Timer Dialog State
    var showKhatmahPlanDialog by remember { mutableStateOf(false) }
    var khatmahPlan by remember { mutableStateOf(KhatmahPlanStore.load(context)) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }

    // Pictured Madinah Mushaf Word-Level Blanks & Live Tasmee State
    var hifzMaskMode by rememberSaveable { mutableStateOf(MushafBlankMaskMode.OFF) }
    val peekedWordIndices = remember { mutableStateMapOf<Int, Boolean>() }
    var lastMasteredSavedKey by remember { mutableStateOf<String?>(null) }
    val fallbackProg = remember { MutableStateFlow(ProgressiveRecitationState()) }
    val fallbackLive = remember { MutableStateFlow(LiveRecitationState()) }
    val fallbackRec = remember { MutableStateFlow(RecitationRecordingState()) }
    val fallbackPlayback = remember { MutableStateFlow(RecordingPlaybackState()) }
    val fallbackRecordings = remember { MutableStateFlow(emptyList<StudentRecitationRecordingEntity>()) }
    val fallbackSound = remember { MutableStateFlow(true) }
    val fallbackReport = remember { MutableStateFlow<ProgressiveSessionReport?>(null) }
    val fallbackLoading = remember { MutableStateFlow(false) }

    val progressiveState by (ecosystemViewModel?.progressiveState ?: fallbackProg).collectAsStateWithLifecycle()
    val hifzLiveState by (ecosystemViewModel?.hifzLiveState ?: fallbackLive).collectAsStateWithLifecycle()
    val hifzRecState by (ecosystemViewModel?.recordingState ?: fallbackRec).collectAsStateWithLifecycle()
    val hifzPlaybackState by (ecosystemViewModel?.recordingPlaybackState ?: fallbackPlayback).collectAsStateWithLifecycle()
    val hifzRecordings by (ecosystemViewModel?.recitationRecordings ?: fallbackRecordings).collectAsStateWithLifecycle()
    val hifzMistakeSound by (ecosystemViewModel?.mistakeSoundEnabled ?: fallbackSound).collectAsStateWithLifecycle()
    val hifzSessionReport by (ecosystemViewModel?.progressiveSessionReport ?: fallbackReport).collectAsStateWithLifecycle()
    val hifzVersesLoading by (ecosystemViewModel?.hifzVersesLoading ?: fallbackLoading).collectAsStateWithLifecycle()
    val masteredVaultVersion by MadinahMushafHifzVault.masteredVersion.collectAsStateWithLifecycle()

    // Silently upgrade to exact 604-page King Fahd glyph coordinates DB in background when online
    LaunchedEffect(Unit) {
        if (!coordinateRepository.hasExactGlyphDb()) {
            val upgraded = coordinateRepository.ensureExactGlyphDbInBackground()
            if (upgraded) {
                coordReloadNonce++
            }
        }
    }

    val zipImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch { imageManager.importOfflineZipPack(uri) }
        }
    }

    val glyphDbImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ok = coordinateRepository.importGlyphDatabaseFromUri(uri)
                if (ok) {
                    coordReloadNonce++
                    onStatusBanner(L10n.pick(lang, "تم تفعيل قاعدة إحداثيات المصحف الدقيقة بنجاح", "Exact glyph coordinates DB activated"))
                } else {
                    onStatusBanner(L10n.pick(lang, "الملف غير صالح كقاعدة إحداثيات للمصحف", "Invalid glyph coordinates file"))
                }
            }
        }
    }

    val linguisticPackImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val count = linguisticRepository.importOfflineLinguisticPack(uri)
                if (count > 0) {
                    onStatusBanner(
                        L10n.pick(
                            lang,
                            "تم استيراد $count سجل إعراب وصرف موثّق للعمل دون إنترنت",
                            "Imported $count offline linguistic records"
                        )
                    )
                    activeLinguisticAnalysis?.let { current ->
                        activeLinguisticAnalysis = linguisticRepository.getAyahLinguisticAnalysis(
                            surahNumber = current.surahNumber,
                            ayahNumber = current.ayahNumber,
                            exactImmutableUthmaniText = current.exactUthmaniAyahText,
                            cachedTafsirAr = current.tafsirMuyassarAr
                        )
                    }
                } else {
                    onStatusBanner(L10n.pick(lang, "تعذّر قراءة حزمة الإعراب والصرف (JSON)", "Unable to parse linguistic JSON pack"))
                }
            }
        }
    }

    // Ensure pagerState never stays on a restored stale page when a specific initialPage is requested
    LaunchedEffect(safeInitialIndex) {
        if (!hasEmittedInitialPage && pagerState.currentPage != safeInitialIndex) {
            runCatching { pagerState.scrollToPage(safeInitialIndex) }
        }
    }

    // Automatically turn to the exact Madinah Mushaf page ONLY when activeSyncedPage transitions
    // to a new page — never fights the user if they manually browse another page while audio plays!
    LaunchedEffect(activeSyncedPage) {
        val targetPage = activeSyncedPage?.coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES)
        if (targetPage == null) {
            lastAutoSyncedPage = null
            return@LaunchedEffect
        }
        if (lastAutoSyncedPage != targetPage) {
            lastAutoSyncedPage = targetPage
            val targetIndex = targetPage - 1
            if (pagerState.currentPage != targetIndex) {
                runCatching { pagerState.animateScrollToPage(targetIndex) }
            }
        }
    }

    // Imperative Jump-to-Page (e.g., tapping the top "Last Read Page" shortcut icon!)
    LaunchedEffect(jumpToPageRequest) {
        val req = jumpToPageRequest ?: return@LaunchedEffect
        val targetIndex = (req.second.coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES) - 1)
        zoomScale = 1f
        zoomOffset = Offset.Zero
        selectedAyah = null
        showContextualMenu = false
        if (pagerState.currentPage != targetIndex) {
            runCatching { pagerState.animateScrollToPage(targetIndex) }
        }
    }

    // Whenever live recitation starts or moves from one Ayah to the next, clear any static
    // selection marker immediately so ONLY the moving recitation highlight tracks the active Ayah!
    LaunchedEffect(activeRecitedAyah) {
        if (activeRecitedAyah != null) {
            selectedAyah = null
            searchHighlightAyah = null
            showContextualMenu = false
        }
    }

    LaunchedEffect(audioState.errorMessage) {
        val err = audioState.errorMessage
        if (!err.isNullOrBlank()) {
            val localizedErr = if (err.startsWith("لا ") || err.contains("تعذّر") || err.contains("الإنترنت")) {
                err
            } else {
                L10n.pick(
                    lang,
                    "تعذّر تشغيل الصوت دون إنترنت — حمّل صوت السورة للعمل بدون نت",
                    err
                )
            }
            onStatusBanner(localizedErr)
        }
    }

    val currentPageNumber = pagerState.currentPage + 1
    val currentMeta = remember(currentPageNumber) { MadinahMushafPageCatalog.pageMeta(currentPageNumber) }
    val currentMasteredRecord = remember(currentPageNumber, masteredVaultVersion) {
        MadinahMushafHifzVault.getPageRecord(context, currentPageNumber)
    }
    val currentPageNote = remember(currentPageNumber, masteredVaultVersion) {
        MadinahMushafHifzVault.getPageNote(context, currentPageNumber)
    }
    var showPageNoteDialog by remember { mutableStateOf(false) }
    var showInPageInsightsDialog by remember { mutableStateOf(false) }
    var goldenCardTarget by remember { mutableStateOf<AyahPageRegion?>(null) }
    val masteredPagesCount = remember(masteredVaultVersion) {
        MadinahMushafHifzVault.getMasteredPageCount(context)
    }

    LaunchedEffect(startVisualHifzMode) {
        if (startVisualHifzMode && hifzMaskMode == MushafBlankMaskMode.OFF) {
            hifzMaskMode = MushafBlankMaskMode.OPEN_BLANKS
            peekedWordIndices.clear()
        }
    }

    var pendingHifzMicAction by remember { mutableStateOf<String?>(null) }
    val hifzMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingHifzMicAction) {
                "STT" -> {
                    if (audioState.isPlaying) onToggleAudio()
                    ecosystemViewModel?.startHifzLiveMic(resetTranscript = false)
                }
                "RECORD" -> {
                    if (audioState.isPlaying) onToggleAudio()
                    val sNum = progressiveState.currentSurahNumber.takeIf { it in 1..114 } ?: currentMeta.primarySurahNumber
                    val aNum = progressiveState.currentAyahNumber.coerceAtLeast(1)
                    ecosystemViewModel?.startRecitationRecording(sNum, aNum)
                }
            }
        } else {
            onStatusBanner(
                L10n.pick(
                    lang,
                    "يرجى منح إذن الميكروفون للتسميع الصوتي أو التسجيل على المصحف.",
                    "Microphone permission is required for voice Tasmee or recording."
                )
            )
        }
        pendingHifzMicAction = null
    }

    LaunchedEffect(pendingVisualHifzPageRequest) {
        val req = pendingVisualHifzPageRequest ?: return@LaunchedEffect
        val targetPage = req.first.coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES)
        val targetIndex = targetPage - 1
        if (pagerState.currentPage != targetIndex) {
            runCatching { pagerState.scrollToPage(targetIndex) }
        }
        hifzMaskMode = MushafBlankMaskMode.OPEN_BLANKS
        peekedWordIndices.clear()
        if (isOverlayVisible) onToggleOverlay()
        onConsumeVisualHifzRequest()
    }

    LaunchedEffect(hifzMaskMode, currentPageNumber) {
        if (hifzMaskMode != MushafBlankMaskMode.OFF) {
            peekedWordIndices.clear()
            ecosystemViewModel?.loadHifzMushafPage(currentPageNumber)
        }
    }

    LaunchedEffect(hifzSessionReport, currentPageNumber, hifzMaskMode) {
        val rep = hifzSessionReport ?: return@LaunchedEffect
        if (hifzMaskMode != MushafBlankMaskMode.OFF && rep.accuracyPercent >= 70 && rep.reachedWordCount >= 3) {
            val saveKey = "${currentPageNumber}_${rep.reachedWordCount}_${rep.accuracyPercent}"
            if (lastMasteredSavedKey != saveKey) {
                lastMasteredSavedKey = saveKey
                MadinahMushafHifzVault.recordPageMastery(
                    context = context,
                    pageNumber = currentPageNumber,
                    accuracyPercent = rep.accuracyPercent,
                    modeKey = hifzMaskMode.key
                )
            }
        }
    }

    LaunchedEffect(progressiveState.isCompleted, currentPageNumber, hifzMaskMode) {
        if (hifzMaskMode != MushafBlankMaskMode.OFF &&
            progressiveState.isCompleted &&
            progressiveState.totalWords > 0
        ) {
            val total = progressiveState.totalWords.coerceAtLeast(1)
            val wrong = progressiveState.mistakeCount + progressiveState.skippedCount
            val acc = (((total - wrong).coerceAtLeast(0).toFloat() / total) * 100f).toInt().coerceIn(0, 100)
            val saveKey = "done_${currentPageNumber}_${total}_${acc}"
            if (lastMasteredSavedKey != saveKey) {
                lastMasteredSavedKey = saveKey
                MadinahMushafHifzVault.recordPageMastery(
                    context = context,
                    pageNumber = currentPageNumber,
                    accuracyPercent = acc,
                    modeKey = hifzMaskMode.key
                )
            }
        }
    }

    // Clear selection, reset zoom, and report genuine page transitions (strictly independent of coordReloadNonce)
    LaunchedEffect(currentPageNumber) {
        zoomScale = 1f
        zoomOffset = Offset.Zero
        selectedAyah = null
        showContextualMenu = false
        val isUserNav = hasEmittedInitialPage
        if (isUserNav) {
            searchHighlightAyah = null
        }
        hasEmittedInitialPage = true
        onPageChanged(currentPageNumber, currentMeta.primarySurahNumber, isUserNav)
    }

    // Load verses cleanly & prefetch neighbor Mushaf pages/layouts in parallel after page swipe settles
    LaunchedEffect(pagerState.settledPage, coordReloadNonce) {
        val settledNum = pagerState.settledPage + 1
        delay(65L)
        kotlinx.coroutines.coroutineScope {
            launch { coordinateRepository.prefetchLayouts(settledNum) }
            launch { imageManager.prefetchNeighborPages(settledNum) }
            launch {
                val verses = loadPageVerses(settledNum)
                if (pagerState.settledPage + 1 == settledNum) {
                    currentPageVerses = verses
                }
            }
        }
    }

    fun resolveVerseFor(surahNumber: Int, ayahNumber: Int): QuranVerse? =
        currentPageVerses.firstOrNull { it.surahNumber == surahNumber && it.numberInSurah == ayahNumber }

    fun openLinguisticSheet(ayah: AyahPageRegion, tab: LinguisticSheetTab) {
        val verse = resolveVerseFor(ayah.surahNumber, ayah.ayahNumber)
        val immutableText = verse?.textUthmani.orEmpty()
        val tafsir = verse?.tafsirAr.orEmpty()
        showContextualMenu = false
        scope.launch {
            activeLinguisticTab = tab
            activeLinguisticAnalysis = linguisticRepository.getAyahLinguisticAnalysis(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                exactImmutableUthmaniText = immutableText,
                cachedTafsirAr = tafsir
            )
        }
    }

    fun copyAyahToClipboard(ayah: AyahPageRegion) {
        val verse = resolveVerseFor(ayah.surahNumber, ayah.ayahNumber)
        val surah = SurahCatalog.findSurah(ayah.surahNumber)
        val text = if (!verse?.textUthmani.isNullOrBlank()) {
            "﴿${verse.textUthmani}﴾ [${surah.nameAr}: ${ayah.ayahNumber}]"
        } else {
            "سورة ${surah.nameAr} — آية ${ayah.ayahNumber} (صفحة ${ayah.pageNumber})"
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Quran Ayah", text))
        onStatusBanner(L10n.pick(lang, "تم نسخ الآية بنجاح", "Ayah copied to clipboard"))
        showContextualMenu = false
        selectedAyah = null
    }

    fun shareAyahIntent(ayah: AyahPageRegion) {
        val verse = resolveVerseFor(ayah.surahNumber, ayah.ayahNumber)
        val surah = SurahCatalog.findSurah(ayah.surahNumber)
        val shareText = if (!verse?.textUthmani.isNullOrBlank()) {
            "﴿${verse.textUthmani}﴾\n— سورة ${surah.nameAr}، آية ${ayah.ayahNumber} (ص ${ayah.pageNumber})\nعبر تطبيق نور"
        } else {
            "سورة ${surah.nameAr} — آية ${ayah.ayahNumber} (ص ${ayah.pageNumber})"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, L10n.pick(lang, "مشاركة الآية", "Share Ayah")))
        }
        showContextualMenu = false
        selectedAyah = null
    }

    val paperStyle = remember(activePaperTheme, nightInvertEnabled) {
        resolveMushafPaperStyle(activePaperTheme, nightInvertEnabled)
    }
    val fullScreenPaperBg = paperStyle.paperBg
    val activeSelected = selectedAyah
    val menuPlacement = remember(activeSelected) {
        activeSelected?.let { MushafCoordinateTransform.computeContextualMenuPlacement(it) }
    }
    val firstVerseOnPage = currentPageVerses.firstOrNull()
    val bookmarkSurah = firstVerseOnPage?.surahNumber ?: currentMeta.primarySurahNumber
    val bookmarkAyah = firstVerseOnPage?.numberInSurah ?: 1
    val bookmarkText = firstVerseOnPage?.textUthmani.orEmpty()
    val isCurrentPageBookmarked = currentPageVerses.any { bookmarkedKeys.contains(it.surahNumber to it.numberInSurah) } ||
        bookmarkedKeys.contains(bookmarkSurah to bookmarkAyah)
    val pageTurnHaptic = LocalHapticFeedback.current
    val paperSoundEnabled by MushafReadingPatinaStore.paperSoundEnabled.collectAsStateWithLifecycle()
    val patinaRevision by MushafReadingPatinaStore.revision.collectAsStateWithLifecycle()
    LaunchedEffect(context) {
        MushafReadingPatinaStore.ensureLoaded(context)
    }
    var hasSettledInitialPage by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.settledPage) {
        if (hasSettledInitialPage) {
            pageTurnHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            MushafPaperSoundEngine.playPageTurnWhisper(paperSoundEnabled)
        } else {
            hasSettledInitialPage = true
        }
    }
    // Track genuine dwell reading seconds on the active page so patina grows strictly from real reading
    LaunchedEffect(pagerState.settledPage) {
        val activePage = (pagerState.settledPage + 1).coerceIn(1, 604)
        while (true) {
            kotlinx.coroutines.delay(5_000L)
            MushafReadingPatinaStore.recordDwellSeconds(context, activePage, 5)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(fullScreenPaperBg)
            .testTag("madinah_mushaf_image_reader")
    ) {
        // Authentic Printed Madinah Mushaf 604-Page Full-Screen Fixed Viewer (stationary, non-zoomable)
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            // True tablet dimensions get optional two-page spread; phones in landscape get full-width vertical scroll (Quran for Android style)
            val canShowTwoPageSpread = maxWidth >= 840.dp && maxHeight >= 560.dp
            val isSpreadActive = canShowTwoPageSpread && twoPageSpreadEnabled && zoomScale <= 1.05f
            val isLandscapeFullWidth = maxWidth > maxHeight && !isSpreadActive && zoomScale <= 1.05f

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { it },
                userScrollEnabled = zoomScale <= 1.05f,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("madinah_mushaf_pager")
            ) { pageIndex ->
                val pageNum = pageIndex + 1
                val isCurrentPage = pagerState.currentPage == pageIndex
                val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                    .coerceIn(-1f, 1f)
                val absOffset = kotlin.math.abs(pageOffset)

                val pageTurnGraphicsModifier = if (absOffset > 0.001f && zoomScale <= 1.02f) {
                    Modifier.graphicsLayer {
                        cameraDistance = 12f * density
                        transformOrigin = if (pageOffset >= 0f) {
                            TransformOrigin(1.0f, 0.5f)
                        } else {
                            TransformOrigin(0.0f, 0.5f)
                        }
                        rotationY = -pageOffset * 38f
                        val curlScaleX = 1f - (absOffset * 0.085f)
                        val curlScaleY = 1f - (absOffset * 0.045f)
                        scaleX = curlScaleX
                        scaleY = curlScaleY
                        translationY = -absOffset * 6.dp.toPx()
                        alpha = (1f - absOffset * 0.20f).coerceIn(0.76f, 1f)
                    }
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(pageTurnGraphicsModifier)
                ) {
                    if (isSpreadActive) {
                        val (rightPage, leftPage) = remember(pageNum) {
                            MadinahMushafPageCatalog.spreadPairForPage(pageNum)
                        }
                        val rightMeta = remember(rightPage) { MadinahMushafPageCatalog.pageMeta(rightPage) }
                        val leftMeta = remember(leftPage) { leftPage?.let { MadinahMushafPageCatalog.pageMeta(it) } }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("mushaf_two_page_spread_$rightPage")
                            ) {
                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    MadinahMushafSinglePageCard(
                                        pageNumber = rightPage,
                                        juzNumber = rightMeta.juzNumber,
                                        hizbNumber = rightMeta.hizbNumber,
                                        surahNameAr = rightMeta.primarySurahNameAr,
                                        isPageBookmarked = if (isCurrentPage) isCurrentPageBookmarked else false,
                                        isRightPage = true,
                                        imageManager = imageManager,
                                        coordinateRepository = coordinateRepository,
                                        coordReloadNonce = coordReloadNonce,
                                        loadPageVerses = loadPageVerses,
                                        activeRecitedAyah = activeRecitedAyah,
                                        activeWordPosition = activeWordPosition,
                                        selectedAyah = if (isCurrentPage) selectedAyah?.takeIf { it.pageNumber == rightPage } else null,
                                        highlightedSearchAyah = if (isCurrentPage) searchHighlightAyah else null,
                                        highlightStyle = highlightStyle,
                                        nightInvertEnabled = nightInvertEnabled,
                                        paperStyle = paperStyle,
                                        focusSpotlightEnabled = focusSpotlightEnabled,
                                        zoomScale = 1f,
                                        zoomOffset = Offset.Zero,
                                        onZoomChange = { _, _ -> },
                                        onSwipeNextPage = {
                                            val nextSpreadIdx = (rightPage + 1).coerceAtMost(MadinahMushafPageCatalog.TOTAL_PAGES - 1)
                                            scope.launch { pagerState.animateScrollToPage(nextSpreadIdx) }
                                        },
                                        onSwipePrevPage = {
                                            val prevSpreadIdx = (rightPage - 3).coerceAtLeast(0)
                                            scope.launch { pagerState.animateScrollToPage(prevSpreadIdx) }
                                        },
                                        onSingleTapPage = {
                                            if (showOverflowMenu) {
                                                showOverflowMenu = false
                                            } else if (showContextualMenu || selectedAyah != null || searchHighlightAyah != null) {
                                                showContextualMenu = false
                                                selectedAyah = null
                                                searchHighlightAyah = null
                                            } else {
                                                onToggleOverlay()
                                            }
                                        },
                                        onAyahLongPressed = { hit ->
                                            searchHighlightAyah = null
                                            selectedAyah = hit
                                            showContextualMenu = true
                                        },
                                        onSwitchToTextMushaf = onSwitchToTextMushaf,
                                        hifzMaskMode = if (isCurrentPage) hifzMaskMode else MushafBlankMaskMode.OFF,
                                        progressiveState = progressiveState,
                                        isLiveVoiceCursorActive = hifzLiveState.isActive || hifzLiveState.isContinuousSessionActive,
                                        peekedWordIndices = peekedWordIndices.keys.toSet(),
                                        onTogglePeekWord = { slot ->
                                            if (slot.globalIndex in peekedWordIndices) {
                                                peekedWordIndices.remove(slot.globalIndex)
                                            } else {
                                                peekedWordIndices[slot.globalIndex] = true
                                            }
                                        }
                                    )
                                    MushafPhysicalSpineGutterOverlay(
                                        isRightPage = true,
                                        isDarkPaper = paperStyle.isDark,
                                        pageNumber = rightPage,
                                        patinaWarmth = remember(rightPage, patinaRevision) { MushafReadingPatinaStore.pageWarmth(rightPage) },
                                        showLeafEdgeLabel = true
                                    )
                                }

                                // Realistic central Mushaf spine gutter fold
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    if (paperStyle.isDark) Color(0x6602110C) else Color(0x383A2F22),
                                                    if (paperStyle.isDark) Color(0x88000805) else Color(0x4D2C2217),
                                                    if (paperStyle.isDark) Color(0x6602110C) else Color(0x383A2F22),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )

                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    if (leftPage != null && leftMeta != null) {
                                        MadinahMushafSinglePageCard(
                                            pageNumber = leftPage,
                                            juzNumber = leftMeta.juzNumber,
                                            hizbNumber = leftMeta.hizbNumber,
                                            surahNameAr = leftMeta.primarySurahNameAr,
                                            isPageBookmarked = if (isCurrentPage) isCurrentPageBookmarked else false,
                                            isRightPage = false,
                                            imageManager = imageManager,
                                            coordinateRepository = coordinateRepository,
                                            coordReloadNonce = coordReloadNonce,
                                            loadPageVerses = loadPageVerses,
                                            activeRecitedAyah = activeRecitedAyah,
                                            activeWordPosition = activeWordPosition,
                                            selectedAyah = if (isCurrentPage) selectedAyah?.takeIf { it.pageNumber == leftPage } else null,
                                            highlightedSearchAyah = if (isCurrentPage) searchHighlightAyah else null,
                                            highlightStyle = highlightStyle,
                                            nightInvertEnabled = nightInvertEnabled,
                                            paperStyle = paperStyle,
                                            focusSpotlightEnabled = focusSpotlightEnabled,
                                            zoomScale = 1f,
                                            zoomOffset = Offset.Zero,
                                            onZoomChange = { _, _ -> },
                                            onSwipeNextPage = {
                                                val nextSpreadIdx = (rightPage + 1).coerceAtMost(MadinahMushafPageCatalog.TOTAL_PAGES - 1)
                                                scope.launch { pagerState.animateScrollToPage(nextSpreadIdx) }
                                            },
                                            onSwipePrevPage = {
                                                val prevSpreadIdx = (rightPage - 3).coerceAtLeast(0)
                                                scope.launch { pagerState.animateScrollToPage(prevSpreadIdx) }
                                            },
                                            onSingleTapPage = {
                                                if (showOverflowMenu) {
                                                    showOverflowMenu = false
                                                } else if (showContextualMenu || selectedAyah != null || searchHighlightAyah != null) {
                                                    showContextualMenu = false
                                                    selectedAyah = null
                                                    searchHighlightAyah = null
                                                } else {
                                                    onToggleOverlay()
                                                }
                                            },
                                            onAyahLongPressed = { hit ->
                                                searchHighlightAyah = null
                                                selectedAyah = hit
                                                showContextualMenu = true
                                            },
                                            onSwitchToTextMushaf = onSwitchToTextMushaf,
                                            hifzMaskMode = if (isCurrentPage) hifzMaskMode else MushafBlankMaskMode.OFF,
                                            progressiveState = progressiveState,
                                            isLiveVoiceCursorActive = hifzLiveState.isActive || hifzLiveState.isContinuousSessionActive,
                                            peekedWordIndices = peekedWordIndices.keys.toSet(),
                                            onTogglePeekWord = { slot ->
                                                if (slot.globalIndex in peekedWordIndices) {
                                                    peekedWordIndices.remove(slot.globalIndex)
                                                } else {
                                                    peekedWordIndices[slot.globalIndex] = true
                                                }
                                            }
                                        )
                                        MushafPhysicalSpineGutterOverlay(
                                            isRightPage = false,
                                            isDarkPaper = paperStyle.isDark,
                                            pageNumber = leftPage,
                                            patinaWarmth = remember(leftPage, patinaRevision) { MushafReadingPatinaStore.pageWarmth(leftPage) },
                                            showLeafEdgeLabel = true
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val meta = remember(pageNum) { MadinahMushafPageCatalog.pageMeta(pageNum) }
                        MadinahMushafSinglePageCard(
                            pageNumber = pageNum,
                            juzNumber = meta.juzNumber,
                            hizbNumber = meta.hizbNumber,
                            surahNameAr = meta.primarySurahNameAr,
                            isPageBookmarked = if (isCurrentPage) isCurrentPageBookmarked else false,
                            isRightPage = meta.isRightPage,
                            imageManager = imageManager,
                            coordinateRepository = coordinateRepository,
                            coordReloadNonce = coordReloadNonce,
                            loadPageVerses = loadPageVerses,
                            activeRecitedAyah = activeRecitedAyah,
                            activeWordPosition = activeWordPosition,
                            selectedAyah = if (isCurrentPage) selectedAyah else null,
                            highlightedSearchAyah = if (isCurrentPage) searchHighlightAyah else null,
                            highlightStyle = highlightStyle,
                            nightInvertEnabled = nightInvertEnabled,
                            paperStyle = paperStyle,
                            focusSpotlightEnabled = focusSpotlightEnabled,
                            isLandscapeFullWidth = isLandscapeFullWidth,
                            zoomScale = if (isCurrentPage) zoomScale else 1f,
                            zoomOffset = if (isCurrentPage) zoomOffset else Offset.Zero,
                            onZoomChange = { newScale, newOffset ->
                                zoomScale = newScale
                                zoomOffset = newOffset
                            },
                            onSwipeNextPage = {
                                if (pagerState.currentPage < MadinahMushafPageCatalog.TOTAL_PAGES - 1) {
                                    zoomScale = 1f
                                    zoomOffset = Offset.Zero
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                }
                            },
                            onSwipePrevPage = {
                                if (pagerState.currentPage > 0) {
                                    zoomScale = 1f
                                    zoomOffset = Offset.Zero
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                }
                            },
                            onSingleTapPage = {
                                if (showOverflowMenu) {
                                    showOverflowMenu = false
                                } else if (showContextualMenu || selectedAyah != null || searchHighlightAyah != null) {
                                    showContextualMenu = false
                                    selectedAyah = null
                                    searchHighlightAyah = null
                                } else {
                                    onToggleOverlay()
                                }
                            },
                            onAyahLongPressed = { hit ->
                                searchHighlightAyah = null
                                selectedAyah = hit
                                showContextualMenu = true
                            },
                            onSwitchToTextMushaf = onSwitchToTextMushaf,
                            hifzMaskMode = if (isCurrentPage) hifzMaskMode else MushafBlankMaskMode.OFF,
                            progressiveState = progressiveState,
                            isLiveVoiceCursorActive = hifzLiveState.isActive || hifzLiveState.isContinuousSessionActive,
                            peekedWordIndices = peekedWordIndices.keys.toSet(),
                            onTogglePeekWord = { slot ->
                                if (slot.globalIndex in peekedWordIndices) {
                                    peekedWordIndices.remove(slot.globalIndex)
                                } else {
                                    peekedWordIndices[slot.globalIndex] = true
                                }
                            }
                        )
                        MushafPhysicalSpineGutterOverlay(
                            isRightPage = meta.isRightPage,
                            isDarkPaper = paperStyle.isDark,
                            pageNumber = pageNum,
                            patinaWarmth = remember(pageNum, patinaRevision) { MushafReadingPatinaStore.pageWarmth(pageNum) },
                            showLeafEdgeLabel = !isLandscapeFullWidth
                        )
                    }

                    if (absOffset > 0.012f && zoomScale <= 1.02f) {
                        val edgeAlpha = (absOffset * 0.42f).coerceIn(0f, 0.42f)
                        val sheenAlpha = (absOffset * 0.28f).coerceIn(0f, 0.20f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        if (pageOffset > 0f) {
                                            listOf(
                                                Color.Black.copy(alpha = edgeAlpha),
                                                Color(0x301A140C),
                                                Color(0xFFFFF7E2).copy(alpha = sheenAlpha),
                                                GoldBright.copy(alpha = sheenAlpha * 0.6f),
                                                Color.Transparent
                                            )
                                        } else {
                                            listOf(
                                                Color.Transparent,
                                                GoldBright.copy(alpha = sheenAlpha * 0.6f),
                                                Color(0xFFFFF7E2).copy(alpha = sheenAlpha),
                                                Color(0x301A140C),
                                                Color.Black.copy(alpha = edgeAlpha)
                                            )
                                        }
                                    )
                                )
                        )
                    }
                }
            }

            // Natural ambient daylight wash across the printed Mushaf page synced to real solar time
            MushafAmbientDaylightOverlay(
                isDarkPaper = paperStyle.isDark
            )

            // Hanging Ottoman-burgundy silk bookmark ribbon anchored at top-center gap so it never covers Surah names
            if (!isOverlayVisible && !showContextualMenu && zoomScale <= 1.05f) {
                MushafSilkBookmarkRibbon(
                    isBookmarked = isCurrentPageBookmarked,
                    isDarkPaper = paperStyle.isDark,
                    isLandscapeCompact = isLandscapeFullWidth,
                    contentDesc = L10n.pick(
                        lang,
                        if (isCurrentPageBookmarked) "إزالة العلامة المرجعية من الصفحة" else "سحب أو لمس لوضع علامة مرجعية",
                        if (isCurrentPageBookmarked) "Remove page bookmark" else "Pull or tap to bookmark page"
                    ),
                    onToggleBookmark = {
                        onToggleBookmarkAyah(bookmarkSurah, bookmarkAyah, bookmarkText)
                    },
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        // Tactile 604-page gilded fore-edge thumb riffle scrubber (30 carved Juz notches + reading patina marks)
        if (!showContextualMenu && zoomScale <= 1.05f && !isOverlayVisible) {
            MushafForeEdgeThumbRiffle(
                currentPageNumber = currentPageNumber,
                isDarkPaper = paperStyle.isDark,
                paperSoundEnabled = paperSoundEnabled,
                onJumpToPage = { targetPage ->
                    val targetIdx = (targetPage - 1).coerceIn(0, MadinahMushafPageCatalog.TOTAL_PAGES - 1)
                    scope.launch { pagerState.scrollToPage(targetIdx) }
                }
            )
        }

        // Floating Long-Press Ayah Contextual Menu (never resizes or shifts the Mushaf page!)
        if (showContextualMenu && activeSelected != null) {
            val selectedVerse = resolveVerseFor(activeSelected.surahNumber, activeSelected.ayahNumber)
            val placeAbove = menuPlacement?.placeAboveAyah ?: true
            Box(
                modifier = Modifier
                    .align(if (placeAbove) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(
                        if (placeAbove) {
                            Modifier
                                .statusBarsPadding()
                                .padding(top = if (isOverlayVisible) 62.dp else 10.dp, start = 8.dp, end = 8.dp)
                        } else {
                            Modifier
                                .navigationBarsPadding()
                                .padding(bottom = if (isOverlayVisible) 64.dp else 10.dp, start = 8.dp, end = 8.dp)
                        }
                    )
            ) {
                MushafAyahContextualMenu(
                    selectedAyah = activeSelected,
                    ayahTextUthmani = selectedVerse?.textUthmani.orEmpty(),
                    cachedTafsirAr = selectedVerse?.tafsirAr.orEmpty(),
                    cachedTranslationEn = selectedVerse?.translationEn.orEmpty(),
                    isBookmarked = bookmarkedKeys.contains(activeSelected.surahNumber to activeSelected.ayahNumber),
                    placeAboveAyah = placeAbove,
                    nightMode = nightInvertEnabled,
                    onReadFromHere = {
                        showContextualMenu = false
                        selectedAyah = null
                        onReadFromAyah(activeSelected.surahNumber, activeSelected.ayahNumber)
                    },
                    onOpenTafsir = { openLinguisticSheet(activeSelected, LinguisticSheetTab.TAFSIR) },
                    onOpenIrab = { openLinguisticSheet(activeSelected, LinguisticSheetTab.IRAB) },
                    onOpenSarf = { openLinguisticSheet(activeSelected, LinguisticSheetTab.SARF) },
                    onPlaySingleAyah = {
                        showContextualMenu = false
                        selectedAyah = null
                        onPlaySingleAyah(activeSelected.surahNumber, activeSelected.ayahNumber, activeSelected.pageNumber)
                    },
                    onPlaySingleAyahWithRepeat = { repeatCount ->
                        showContextualMenu = false
                        selectedAyah = null
                        val repeatCb = onPlaySingleAyahRepeat
                        if (repeatCb != null) {
                            repeatCb(activeSelected.surahNumber, activeSelected.ayahNumber, activeSelected.pageNumber, repeatCount)
                        } else {
                            onPlaySingleAyah(activeSelected.surahNumber, activeSelected.ayahNumber, activeSelected.pageNumber)
                        }
                    },
                    onRepeatRange = {
                        showContextualMenu = false
                        selectedAyah = null
                        repeatRangeTarget = activeSelected.surahNumber to activeSelected.ayahNumber
                    },
                    onCopyAyah = { copyAyahToClipboard(activeSelected) },
                    onShareAyah = { shareAyahIntent(activeSelected) },
                    onToggleBookmark = {
                        onToggleBookmarkAyah(
                            activeSelected.surahNumber,
                            activeSelected.ayahNumber,
                            selectedVerse?.textUthmani.orEmpty()
                        )
                    },
                    onAddToMemorization = {
                        showContextualMenu = false
                        selectedAyah = null
                        onAddToMemorization(activeSelected.surahNumber, activeSelected.ayahNumber)
                    },
                    onOpenInMemorization = {
                        showContextualMenu = false
                        selectedAyah = null
                        onOpenInMemorization(activeSelected.surahNumber, activeSelected.ayahNumber)
                    },
                    onStartVisualHifzFromHere = {
                        val targetSurah = activeSelected.surahNumber
                        val targetAyah = activeSelected.ayahNumber
                        showContextualMenu = false
                        selectedAyah = null
                        if (isOverlayVisible) onToggleOverlay()
                        hifzMaskMode = MushafBlankMaskMode.PROGRESSIVE_WORDS
                        peekedWordIndices.clear()
                        ecosystemViewModel?.loadHifzMushafPage(
                            pageNumber = currentPageNumber,
                            startSurah = targetSurah,
                            startAyah = targetAyah
                        )
                    },
                    onOpenGoldenCard = {
                        goldenCardTarget = activeSelected
                        showContextualMenu = false
                        selectedAyah = null
                    },
                    onDismiss = {
                        showContextualMenu = false
                        selectedAyah = null
                    }
                )
            }
        }

        // Sleek 1-Tap Top Dark Overlay Bar (Quran for Android minimal layout)
        AnimatedVisibility(
            visible = isOverlayVisible,
            enter = fadeIn(tween(190)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { -it },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(200, easing = FastOutLinearInEasing)) { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = MushafOverlayBarBg,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mushaf_top_overlay_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("quran_reader_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = L10n.pick(lang, "رجوع", "Back"),
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    ) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "سورة ${currentMeta.primarySurahNameAr}",
                                "Surah ${currentMeta.primarySurahNameEn}"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "ص $currentPageNumber · ج ${currentMeta.juzNumber}",
                                "p.$currentPageNumber · Juz ${currentMeta.juzNumber}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB8BDC4),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            MushafReadingPatinaStore.setPaperSoundEnabled(context, !paperSoundEnabled)
                        },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("mushaf_paper_sound_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (paperSoundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = L10n.pick(lang, "صوت تقليب الورق", "Page Turn Sound"),
                            tint = if (paperSoundEnabled) GoldBright else Color(0xFFB8BDC4)
                        )
                    }

                    IconButton(
                        onClick = {
                            onToggleBookmarkAyah(bookmarkSurah, bookmarkAyah, bookmarkText)
                        },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("mushaf_overlay_bookmark_btn")
                    ) {
                        Icon(
                            imageVector = if (isCurrentPageBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = L10n.pick(lang, "حفظ علامة", "Bookmark Page"),
                            tint = if (isCurrentPageBookmarked) GoldBright else Color.White
                        )
                    }

                    IconButton(
                        onClick = { showMushafSettingsDialog = true },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("mushaf_top_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = L10n.pick(lang, "إعدادات المصحف والمظهر", "Mushaf Settings"),
                            tint = Color.White
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("mushaf_overlay_more_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = L10n.pick(lang, "المزيد", "More Options"),
                                tint = Color.White
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(L10n.pick(lang, "اختيار القارئ", "Choose Reciter")) },
                                leadingIcon = { Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenReciterPicker()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(L10n.pick(lang, "التفسير والمعاني", "Tafsir & Translation")) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onSwitchDisplayMode(QuranDisplayMode.STUDY)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(L10n.pick(lang, "تسميع بالفراغات على المصحف المصوّر", "Madani Page Hifz Blanks")) },
                                leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    hifzMaskMode = MushafBlankMaskMode.OPEN_BLANKS
                                    peekedWordIndices.clear()
                                    if (isOverlayVisible) onToggleOverlay()
                                },
                                modifier = Modifier.testTag("mushaf_menu_visual_hifz")
                            )
                            DropdownMenuItem(
                                text = { Text(L10n.pick(lang, "التحفيظ والتسميع", "Memorization")) },
                                leadingIcon = { Icon(Icons.Rounded.Psychology, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onSwitchDisplayMode(QuranDisplayMode.MEMORIZE)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(L10n.pick(lang, "النص العثماني", "Uthmani Text")) },
                                leadingIcon = { Icon(Icons.Rounded.TextFields, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onSwitchToTextMushaf()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(L10n.pick(lang, "الانتقال إلى صفحة / جزء", "Jump to Page / Juz")) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showJumpDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        L10n.pick(
                                            lang,
                                            "آخر صفحة قرأتها (ص $savedLastReadPage)",
                                            "Last Read Page (p.$savedLastReadPage)"
                                        )
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onJumpToLastReadPage()
                                }
                            )
                            if (onOpenSurahIndex != null) {
                                DropdownMenuItem(
                                    text = { Text(L10n.pick(lang, "فهرس السور", "Surah Index")) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenSurahIndex()
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(L10n.pick(lang, "إعدادات التظليل والإحداثيات", "Highlight & Coordinates")) },
                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showHighlightSettingsDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (nightInvertEnabled) {
                                            L10n.pick(lang, "الوضع النهاري للمصحف", "Daylight Parchment")
                                        } else {
                                            L10n.pick(lang, "الوضع الليلي للمصحف", "Night Mode")
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (nightInvertEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    val nextNight = !nightInvertEnabled
                                    nightInvertEnabled = nextNight
                                    activePaperTheme = if (nextNight) QuranReadingTheme.NIGHT else QuranReadingTheme.LIGHT
                                    onToggleNightTheme(nextNight)
                                },
                                modifier = Modifier.testTag("mushaf_overlay_theme_toggle_btn")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (focusSpotlightEnabled) {
                                            L10n.pick(lang, "إيقاف تركيز الخشوع", "Disable Focus Spotlight")
                                        } else {
                                            L10n.pick(lang, "وضع تركيز الخشوع", "Khashoo Focus Spotlight")
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    focusSpotlightEnabled = !focusSpotlightEnabled
                                },
                                modifier = Modifier.testTag("mushaf_menu_focus_toggle")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (twoPageSpreadEnabled) {
                                            L10n.pick(lang, "عرض صفحة واحدة (للأجهزة اللوحية)", "Single Page on Tablet")
                                        } else {
                                            L10n.pick(lang, "صفحتان متقابلتان (للأجهزة اللوحية)", "Two-Page Tablet Spread")
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    twoPageSpreadEnabled = !twoPageSpreadEnabled
                                },
                                modifier = Modifier.testTag("mushaf_two_page_spread_toggle")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isLiveMicActive) {
                                            L10n.pick(lang, "إيقاف التتبع الصوتي", "Stop Mic Follow")
                                        } else {
                                            L10n.pick(lang, "التتبع الصوتي بالميكروفون", "Live Mic Follow")
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (isLiveMicActive) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onToggleLiveMic()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(L10n.pick(lang, "المصحف دون إنترنت (٦٠٤ صفحة)", "Offline 604 Pages")) },
                                leadingIcon = { Icon(Icons.Rounded.CloudDownload, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showOfflineManagerDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }

        // Smart Hifz Repeat live status & echo pause countdown pill (shown ONLY while active)
        val activeRepeatSession = smartHifzSession
        if (activeRepeatSession != null) {
            LaunchedEffect(
                activeRepeatSession.config,
                activeRepeatSession.currentAyah,
                activeRepeatSession.currentAyahIteration,
                activeRepeatSession.currentRangeIteration,
                activeRepeatSession.isEchoPauseActive,
                audioState.isPlaying,
                audioState.isBuffering
            ) {
                val cfg = activeRepeatSession.config
                if (activeRepeatSession.isEchoPauseActive) {
                    var rem = cfg.pauseSeconds.coerceAtLeast(1)
                    while (rem > 0) {
                        smartHifzSession = smartHifzSession?.copy(echoSecondsRemaining = rem)
                        kotlinx.coroutines.delay(1000L)
                        rem--
                    }
                    val cur = smartHifzSession ?: return@LaunchedEffect
                    val nextAyahIter = cur.currentAyahIteration + 1
                    val (nextAyah, nextIter, nextRangeIter) = when {
                        nextAyahIter <= cfg.perAyahRepeat -> Triple(cur.currentAyah, nextAyahIter, cur.currentRangeIteration)
                        cur.currentAyah < cfg.toAyah -> Triple(cur.currentAyah + 1, 1, cur.currentRangeIteration)
                        cfg.rangeRepeat == 0 || cur.currentRangeIteration < cfg.rangeRepeat -> Triple(cfg.fromAyah, 1, cur.currentRangeIteration + 1)
                        else -> {
                            smartHifzSession = null
                            onStatusBanner(L10n.pick(lang, "ما شاء الله! أتممت دورة التكرار الذكي.", "Smart Hifz repeat complete!"))
                            return@LaunchedEffect
                        }
                    }
                    smartHifzWasPlaying = false
                    smartHifzSession = cur.copy(
                        currentAyah = nextAyah,
                        currentAyahIteration = nextIter,
                        currentRangeIteration = nextRangeIter,
                        isEchoPauseActive = false,
                        echoSecondsRemaining = 0
                    )
                    onPlaySingleAyah(cfg.surahNumber, nextAyah, currentPageNumber)
                } else {
                    if (audioState.isPlaying || audioState.isBuffering) {
                        smartHifzWasPlaying = true
                    } else if (smartHifzWasPlaying) {
                        smartHifzWasPlaying = false
                        if (cfg.pauseSeconds > 0) {
                            smartHifzSession = activeRepeatSession.copy(
                                isEchoPauseActive = true,
                                echoSecondsRemaining = cfg.pauseSeconds
                            )
                        } else {
                            val nextAyahIter = activeRepeatSession.currentAyahIteration + 1
                            val (nextAyah, nextIter, nextRangeIter) = when {
                                nextAyahIter <= cfg.perAyahRepeat -> Triple(activeRepeatSession.currentAyah, nextAyahIter, activeRepeatSession.currentRangeIteration)
                                activeRepeatSession.currentAyah < cfg.toAyah -> Triple(activeRepeatSession.currentAyah + 1, 1, activeRepeatSession.currentRangeIteration)
                                cfg.rangeRepeat == 0 || activeRepeatSession.currentRangeIteration < cfg.rangeRepeat -> Triple(cfg.fromAyah, 1, activeRepeatSession.currentRangeIteration + 1)
                                else -> {
                                    smartHifzSession = null
                                    onStatusBanner(L10n.pick(lang, "ما شاء الله! أتممت دورة التكرار الذكي.", "Smart Hifz repeat complete!"))
                                    return@LaunchedEffect
                                }
                            }
                            smartHifzSession = activeRepeatSession.copy(
                                currentAyah = nextAyah,
                                currentAyahIteration = nextIter,
                                currentRangeIteration = nextRangeIter,
                                isEchoPauseActive = false,
                                echoSecondsRemaining = 0
                            )
                            onPlaySingleAyah(cfg.surahNumber, nextAyah, currentPageNumber)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = if (isOverlayVisible) 62.dp else 10.dp, start = 12.dp, end = 12.dp)
            ) {
                SmartHifzRepeatStatusBanner(
                    session = activeRepeatSession,
                    onStop = {
                        smartHifzSession = null
                        smartHifzWasPlaying = false
                        if (audioState.isPlaying) onToggleAudio()
                    }
                )
            }
        }

        // Compact Sleep Timer countdown pill (shown ONLY while active)
        val activeSleepSec = audioState.sleepTimerRemainingSec
        if (activeSleepSec != null && activeSleepSec > 0 && smartHifzSession == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = if (isOverlayVisible) 62.dp else 10.dp, start = 12.dp)
            ) {
                MushafSleepTimerActiveChip(
                    remainingSeconds = activeSleepSec,
                    onOpenDialog = { showSleepTimerDialog = true },
                    onCancel = { onSetSleepTimerMinutes(null) }
                )
            }
        }

        // Compact pill when Khashoo Focus Spotlight is active so the user can turn it off in 1 tap anytime
        AnimatedVisibility(
            visible = focusSpotlightEnabled && !isOverlayVisible && !showContextualMenu,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 10.dp, end = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = EmeraldDeep.copy(alpha = 0.88f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { focusSpotlightEnabled = false }
                    .testTag("mushaf_focus_active_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = L10n.pick(lang, "إيقاف تركيز الخشوع", "Turn off focus spotlight"),
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = L10n.pick(lang, "تركيز الخشوع · إيقاف", "Focus · Off"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Pictured Madinah Mushaf Hifz & Live Voice Tasmee HUD
        AnimatedVisibility(
            visible = hifzMaskMode != MushafBlankMaskMode.OFF && !isOverlayVisible && !showSplitTafsir,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val latestPageRec = remember(hifzRecordings, currentMeta.primarySurahNumber) {
                hifzRecordings.firstOrNull { it.surahNumber == currentMeta.primarySurahNumber }
                    ?: hifzRecordings.firstOrNull()
            }
            val isLiveMicOpen = hifzLiveState.isActive ||
                hifzLiveState.isContinuousSessionActive ||
                hifzLiveState.status == LiveRecitationStatus.PAUSED
            val revealedMaskCount = remember(
                peekedWordIndices.size,
                progressiveState.revealedCount,
                progressiveState.totalWords
            ) {
                (peekedWordIndices.size + progressiveState.revealedCount)
                    .coerceIn(0, progressiveState.totalWords.coerceAtLeast(peekedWordIndices.size))
            }
            MadinahMushafHifzHud(
                pageNumber = currentPageNumber,
                maskMode = hifzMaskMode,
                progressiveState = progressiveState,
                liveState = hifzLiveState,
                recState = hifzRecState,
                playbackState = hifzPlaybackState,
                latestRecordingPath = latestPageRec?.filePath,
                latestRecordingLabel = latestPageRec?.let {
                    L10n.pick(lang, "تشغيل آخر تسجيل (${it.fromAyah})", "Play Latest (${it.fromAyah})")
                }.orEmpty(),
                mistakeSoundEnabled = hifzMistakeSound,
                masteredRecord = currentMasteredRecord,
                masteredPagesCount = masteredPagesCount,
                revealedInMaskCount = revealedMaskCount,
                totalVeilableCount = progressiveState.totalWords,
                isLoadingVerses = hifzVersesLoading,
                pageNote = currentPageNote,
                onOpenPageNoteDialog = { showPageNoteDialog = true },
                onSelectMode = { chosen ->
                    hifzMaskMode = chosen
                    peekedWordIndices.clear()
                },
                onToggleLiveMic = {
                    val eco = ecosystemViewModel
                    if (eco == null) {
                        onToggleLiveMic()
                    } else if (isLiveMicOpen) {
                        eco.stopHifzLiveMic(clearTranscript = false)
                    } else {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            if (audioState.isPlaying) onToggleAudio()
                            eco.startHifzLiveMic(resetTranscript = false)
                        } else {
                            pendingHifzMicAction = "STT"
                            hifzMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                onToggleRecord = {
                    val eco = ecosystemViewModel ?: return@MadinahMushafHifzHud
                    if (hifzRecState.isRecordingOrPaused) {
                        val sNum = progressiveState.currentSurahNumber.takeIf { it in 1..114 } ?: currentMeta.primarySurahNumber
                        val aNum = progressiveState.currentAyahNumber.coerceAtLeast(1)
                        eco.stopRecitationRecording(
                            surahNumber = sNum,
                            fromAyah = aNum,
                            toAyah = aNum,
                            testMode = "MADANI_PAGE_${hifzMaskMode.key}"
                        )
                    } else {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            if (audioState.isPlaying) onToggleAudio()
                            val sNum = progressiveState.currentSurahNumber.takeIf { it in 1..114 } ?: currentMeta.primarySurahNumber
                            val aNum = progressiveState.currentAyahNumber.coerceAtLeast(1)
                            eco.startRecitationRecording(sNum, aNum)
                        } else {
                            pendingHifzMicAction = "RECORD"
                            hifzMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                onPlayLatestRecording = {
                    val recPath = latestPageRec?.filePath ?: return@MadinahMushafHifzHud
                    val eco = ecosystemViewModel ?: return@MadinahMushafHifzHud
                    if (hifzPlaybackState.isPlaying && hifzPlaybackState.playingFilePath == recPath) {
                        eco.stopSavedRecording()
                    } else {
                        eco.playSavedRecording(recPath)
                    }
                },
                onHintOneWord = {
                    if (hifzMaskMode == MushafBlankMaskMode.PROGRESSIVE_WORDS ||
                        hifzMaskMode == MushafBlankMaskMode.OPEN_BLANKS ||
                        isLiveMicOpen
                    ) {
                        ecosystemViewModel?.nudgeProgressiveSingleWord()
                    } else {
                        val nextHidden = progressiveState.words.firstOrNull { w ->
                            w.globalIndex !in peekedWordIndices &&
                                (hifzMaskMode == MushafBlankMaskMode.HIDE_ALL_WORDS ||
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
                            peekedWordIndices[nextHidden.globalIndex] = true
                        }
                    }
                },
                onToggleMistakeSound = {
                    ecosystemViewModel?.toggleMistakeSoundEnabled()
                },
                onResetSession = {
                    peekedWordIndices.clear()
                    ecosystemViewModel?.resetProgressiveRecitation()
                },
                onClose = {
                    hifzMaskMode = MushafBlankMaskMode.OFF
                    peekedWordIndices.clear()
                    ecosystemViewModel?.stopHifzLiveMic(clearTranscript = false)
                    if (startVisualHifzMode) {
                        onSwitchDisplayMode(QuranDisplayMode.MUSHAF)
                    }
                }
            )
        }

        // Non-overlapping Split Tafsir Al-Muyassar Drawer inside Madinah Mushaf
        AnimatedVisibility(
            visible = showSplitTafsir,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            MushafSplitTafsirPane(
                pageNumber = currentPageNumber,
                surahNameAr = currentMeta.primarySurahNameAr,
                verses = currentPageVerses,
                activeRecitedAyah = activeRecitedAyah,
                selectedAyahKey = activeSelected?.let { it.surahNumber to it.ayahNumber },
                isOverlayBottomBarVisible = isOverlayVisible,
                isDark = paperStyle.isDark,
                onPlayAyah = { sNum, aNum, pNum -> onPlaySingleAyah(sNum, aNum, pNum) },
                onClose = { showSplitTafsir = false }
            )
        }

        // Sleek 1-Tap Bottom Dark Audio Bar (Quran for Android minimal icon row)
        AnimatedVisibility(
            visible = isOverlayVisible,
            enter = fadeIn(tween(190)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(200, easing = FastOutLinearInEasing)) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = MushafOverlayBarBg,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mushaf_bottom_overlay_bar")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                ) {
                    if (isLiveMicActive) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(EmeraldDeep.copy(alpha = 0.7f))
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = L10n.pick(lang, "التتبع الصوتي نشط", "Live Mic Follow Active"),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                            TextButton(
                                onClick = onToggleLiveMic,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(L10n.pick(lang, "إيقاف", "Stop"), color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = audioState.hasActiveSession,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "mushaf_bottom_audio_bar_mode"
                    ) { hasActiveAudio ->
                        if (!hasActiveAudio) {
                            // Idle state (no Sheikh playing): minimal bar [Play | Reciter Name | Chevron]
                            val reciterLabel = selectedReciterName.ifBlank {
                                L10n.pick(lang, "اختر القارئ", "Choose Reciter")
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onToggleAudio,
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("mushaf_overlay_play_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = L10n.pick(lang, "تشغيل التلاوة", "Play Recitation"),
                                        tint = Color.White
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenReciterPicker)
                                        .padding(horizontal = 12.dp)
                                        .testTag("mushaf_overlay_reciter_btn"),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = reciterLabel,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = onOpenReciterPicker,
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("mushaf_overlay_collapse_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = L10n.pick(lang, "قائمة القرّاء", "Reciters List"),
                                        tint = Color.White
                                    )
                                }
                            }
                        } else {
                            // Active audio session: live recitation waveform header + full 7-icon compact audio transport bar
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val recitingSurahMeta = remember(audioState.playingSurah) {
                                    audioState.playingSurah.takeIf { it in 1..114 }?.let { SurahCatalog.findSurah(it) }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(EmeraldDeep.copy(alpha = 0.55f))
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                        .testTag("mushaf_bottom_audio_visualizer_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (recitingSurahMeta != null) {
                                            val pAyah = audioState.playingAyah ?: 0
                                            L10n.pick(
                                                lang,
                                                "سورة ${recitingSurahMeta.nameAr}" +
                                                    if (pAyah > 0) " · آية $pAyah" else "",
                                                "${recitingSurahMeta.nameEn}" +
                                                    if (pAyah > 0) " · Ayah $pAyah" else ""
                                            )
                                        } else {
                                            selectedReciterName.ifBlank { L10n.pick(lang, "التلاوة القرآنية", "Quran Recitation") }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldBright,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AudioWaveformVisualizer(
                                        isPlaying = isAudioPlaying,
                                        barCount = 16,
                                        modifier = Modifier
                                            .width(96.dp)
                                            .height(18.dp)
                                    )
                                }

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 54.dp)
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                    IconButton(
                                        onClick = onStopAudio,
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("mushaf_overlay_stop_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = L10n.pick(lang, "إيقاف التلاوة", "Stop"),
                                            tint = Color.White
                                        )
                                    }

                                    IconButton(
                                        onClick = onPreviousAudio,
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("mushaf_overlay_prev_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FastRewind,
                                            contentDescription = L10n.pick(lang, "الآية السابقة", "Previous"),
                                            tint = Color.White
                                        )
                                    }

                                    IconButton(
                                        onClick = onToggleAudio,
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("mushaf_overlay_play_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = L10n.pick(lang, "تشغيل / إيقاف مؤقت", "Play or Pause"),
                                            tint = Color.White
                                        )
                                    }

                                    IconButton(
                                        onClick = onNextAudio,
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("mushaf_overlay_next_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FastForward,
                                            contentDescription = L10n.pick(lang, "الآية التالية", "Next"),
                                            tint = Color.White
                                        )
                                    }

                                    IconButton(
                                        onClick = onCycleRepeat,
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("mushaf_overlay_repeat_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (audioState.repeatMode == AudioRepeatMode.REPEAT_ONE) {
                                                Icons.Rounded.RepeatOne
                                            } else {
                                                Icons.Rounded.Repeat
                                            },
                                            contentDescription = L10n.pick(lang, "تكرار", "Repeat"),
                                            tint = if (audioState.repeatMode != AudioRepeatMode.OFF) GoldBright else Color.White
                                        )
                                    }

                                    var showSpeedMenu by remember { mutableStateOf(false) }
                                    Box {
                                        IconButton(
                                            onClick = { showSpeedMenu = true },
                                            modifier = Modifier
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("mushaf_overlay_speed_btn")
                                        ) {
                                            val speedActive = kotlin.math.abs(audioState.playbackSpeed - 1.0f) > 0.05f
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Speed,
                                                    contentDescription = L10n.pick(lang, "سرعة التلاوة", "Playback Speed"),
                                                    tint = if (speedActive) GoldBright else Color.White,
                                                    modifier = Modifier.size(if (speedActive) 18.dp else 24.dp)
                                                )
                                                if (speedActive) {
                                                    Text(
                                                        text = com.example.audio.QuranAudioPlayer.formatSpeedLabel(audioState.playbackSpeed),
                                                        color = GoldBright,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        lineHeight = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showSpeedMenu,
                                            onDismissRequest = { showSpeedMenu = false }
                                        ) {
                                            com.example.audio.QuranAudioPlayer.SUPPORTED_PLAYBACK_SPEEDS.forEach { spd ->
                                                val isCurr = kotlin.math.abs(audioState.playbackSpeed - spd) < 0.03f
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = com.example.audio.QuranAudioPlayer.formatSpeedLabel(spd) +
                                                                if (kotlin.math.abs(spd - 1.0f) < 0.03f) "  (${L10n.pick(lang, "عادي", "Normal")})" else "",
                                                            fontWeight = if (isCurr) FontWeight.ExtraBold else FontWeight.Medium,
                                                            color = if (isCurr) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    },
                                                    onClick = {
                                                        showSpeedMenu = false
                                                        onSelectSpeed(spd)
                                                    },
                                                    modifier = Modifier.testTag("mushaf_speed_opt_${spd}")
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = onOpenReciterPicker,
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("mushaf_overlay_settings_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = L10n.pick(lang, "اختيار القارئ والإعدادات", "Reciter & Settings"),
                                            tint = Color.White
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

    // Structured RTL Linguistic Analysis Sheet (I'rab, Sarf, Tafsir)
    activeLinguisticAnalysis?.let { analysis ->
        val matchedVerse = resolveVerseFor(analysis.surahNumber, analysis.ayahNumber)
        AyahLinguisticAnalysisSheet(
            analysis = analysis,
            initialTab = activeLinguisticTab,
            cachedTranslationEn = matchedVerse?.translationEn.orEmpty(),
            onImportLinguisticPack = {
                linguisticPackImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onPlayAyah = {
                onPlaySingleAyah(analysis.surahNumber, analysis.ayahNumber, currentPageNumber)
            },
            onDismiss = { activeLinguisticAnalysis = null }
        )
    }

    // Smart Hifz Repeat Dialog (per-Ayah repeat, range loop & silent echo pause)
    repeatRangeTarget?.let { (sNum, fromAyah) ->
        MushafSmartHifzRepeatDialog(
            surahNumber = sNum,
            initialFromAyah = fromAyah,
            onStartRepeat = { cfg ->
                repeatRangeTarget = null
                smartHifzWasPlaying = false
                smartHifzSession = SmartHifzRepeatSession(
                    config = cfg,
                    currentAyah = cfg.fromAyah,
                    currentAyahIteration = 1,
                    currentRangeIteration = 1,
                    isEchoPauseActive = false,
                    echoSecondsRemaining = 0
                )
                onPlaySingleAyah(cfg.surahNumber, cfg.fromAyah, currentPageNumber)
            },
            onDismiss = { repeatRangeTarget = null }
        )
    }

    // Highlight Style & Exact Glyph DB Coordinate Manager Dialog
    if (showHighlightSettingsDialog) {
        var dialogPageLayout by remember(currentPageNumber, coordReloadNonce) {
            mutableStateOf<MushafPageLayout?>(null)
        }
        LaunchedEffect(currentPageNumber, coordReloadNonce) {
            dialogPageLayout = coordinateRepository.getPageLayout(currentPageNumber)
        }
        MushafHighlightSettingsDialog(
            style = highlightStyle,
            coordStatus = coordPackStatus,
            currentPagePrecisionAr = dialogPageLayout?.precision?.labelAr ?: "جارٍ التحميل...",
            currentPagePrecisionEn = dialogPageLayout?.precision?.labelEn ?: "Loading...",
            onUpdateStyle = onUpdateHighlightStyle,
            onDownloadGlyphDb = {
                scope.launch {
                    val ok = coordinateRepository.downloadExactGlyphDatabase()
                    if (ok) coordReloadNonce++
                }
            },
            onImportGlyphDb = {
                glyphDbImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            },
            onDismiss = { showHighlightSettingsDialog = false }
        )
    }

    // Unified Mushaf Settings Dialog (Theme, Reciter, Study/Hifz tools, Navigation, Coordinates)
    if (showMushafSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showMushafSettingsDialog = false },
            containerColor = Color(0xFF16201D),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Text(
                    text = L10n.pick(lang, "إعدادات وأدوات المصحف", "Mushaf Settings & Tools"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = L10n.pick(lang, "مظهر ولون الصفحة", "Page Appearance"),
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold
                    )
                    MushafThemeQuickPickerRow(
                        selectedTheme = activePaperTheme,
                        effectiveNight = nightInvertEnabled,
                        onSelectTheme = { chosen ->
                            activePaperTheme = chosen
                            nightInvertEnabled = (chosen == QuranReadingTheme.NIGHT)
                            onSelectReadingTheme(chosen)
                        }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Text(
                        text = L10n.pick(lang, "الأدوات والقراءة", "Tools & Navigation"),
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold
                    )
                    MushafInPageToolsStrip(
                        pageNumber = currentPageNumber,
                        hizbNumber = currentMeta.hizbNumber,
                        selectedReciterName = selectedReciterName,
                        isHifzBlanksActive = hifzMaskMode != MushafBlankMaskMode.OFF,
                        hasPageNote = currentPageNote?.noteText?.isNotBlank() == true,
                        onOpenReciterPicker = {
                            showMushafSettingsDialog = false
                            onOpenReciterPicker()
                        },
                        onOpenPageInsights = {
                            showMushafSettingsDialog = false
                            showInPageInsightsDialog = true
                        },
                        onToggleHifzBlanks = {
                            showMushafSettingsDialog = false
                            if (hifzMaskMode == MushafBlankMaskMode.OFF) {
                                hifzMaskMode = MushafBlankMaskMode.OPEN_BLANKS
                                peekedWordIndices.clear()
                                if (isOverlayVisible) onToggleOverlay()
                            } else {
                                hifzMaskMode = MushafBlankMaskMode.OFF
                                peekedWordIndices.clear()
                                ecosystemViewModel?.stopHifzLiveMic(clearTranscript = false)
                            }
                        },
                        onOpenPageNote = {
                            showMushafSettingsDialog = false
                            showPageNoteDialog = true
                        },
                        isFocusSpotlightActive = focusSpotlightEnabled,
                        onToggleFocusSpotlight = {
                            focusSpotlightEnabled = !focusSpotlightEnabled
                        },
                        onOpenJumpDialog = {
                            showMushafSettingsDialog = false
                            showJumpDialog = true
                        }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showMushafSettingsDialog = false
                                showSplitTafsir = !showSplitTafsir
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mushaf_split_tafsir_toggle")
                        ) {
                            Text(
                                text = L10n.pick(lang, "تفسير مقسّم", "Split Tafsir"),
                                maxLines = 1,
                                color = if (showSplitTafsir) GoldBright else Color.White
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                showMushafSettingsDialog = false
                                onSwitchDisplayMode(QuranDisplayMode.STUDY)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mushaf_overlay_tafsir_btn")
                        ) {
                            Text(
                                text = L10n.pick(lang, "التفسير والمعاني", "Tafsir"),
                                maxLines = 1,
                                color = Color.White
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onOpenSurahIndex != null) {
                            OutlinedButton(
                                onClick = {
                                    showMushafSettingsDialog = false
                                    onOpenSurahIndex()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = L10n.pick(lang, "فهرس السور", "Surah Index"),
                                    maxLines = 1,
                                    color = Color.White
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                showMushafSettingsDialog = false
                                showHighlightSettingsDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = L10n.pick(lang, "التظليل والإحداثيات", "Highlight"),
                                maxLines = 1,
                                color = Color.White
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showMushafSettingsDialog = false
                                val seedAyah = activeRecitedAyah
                                    ?.takeIf { it.first == currentMeta.primarySurahNumber }
                                    ?.second
                                    ?: firstVerseOnPage?.numberInSurah
                                    ?: 1
                                repeatRangeTarget = currentMeta.primarySurahNumber to seedAyah
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mushaf_settings_smart_repeat_btn")
                        ) {
                            Text(
                                text = L10n.pick(lang, "تكرار ذكي للحفظ", "Smart Repeat"),
                                maxLines = 1,
                                color = if (smartHifzSession != null) GoldBright else Color.White
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                showMushafSettingsDialog = false
                                khatmahPlan = KhatmahPlanStore.load(context)
                                showKhatmahPlanDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mushaf_settings_khatmah_btn")
                        ) {
                            Text(
                                text = L10n.pick(lang, "خطة الختمة", "Khatmah Plan"),
                                maxLines = 1,
                                color = GoldBright
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showMushafSettingsDialog = false
                            val v = currentPageVerses.firstOrNull {
                                activeRecitedAyah != null && it.surahNumber == activeRecitedAyah.first && it.numberInSurah == activeRecitedAyah.second
                            } ?: firstVerseOnPage
                            if (v != null) {
                                goldenCardTarget = AyahPageRegion(
                                    surahNumber = v.surahNumber,
                                    ayahNumber = v.numberInSurah,
                                    pageNumber = currentPageNumber,
                                    lineRegions = emptyList(),
                                    endMarkerBounds = null
                                )
                            } else {
                                onStatusBanner(L10n.pick(lang, "اضغط مطوّلًا على أي آية لإنشاء بطاقة فاخرة.", "Long-press any Ayah to design a luxury card."))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_settings_card_studio_btn")
                    ) {
                        Text(
                            text = L10n.pick(lang, "صانع بطاقة الآية الفاخرة (صورة)", "Luxury Ayah Card Studio"),
                            color = Color.White
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showMushafSettingsDialog = false
                            showSleepTimerDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_settings_sleep_timer_btn")
                    ) {
                        val timerSec = audioState.sleepTimerRemainingSec
                        Text(
                            text = if (timerSec != null) {
                                L10n.pick(
                                    lang,
                                    "مؤقت النوم (${formatSleepRemaining(timerSec)})",
                                    "Sleep Timer (${formatSleepRemaining(timerSec)})"
                                )
                            } else {
                                L10n.pick(lang, "مؤقت النوم والتلاوة الليلية", "Night Sleep Timer")
                            },
                            color = if (timerSec != null) GoldBright else Color.White
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showMushafSettingsDialog = false
                            onOpenCarNightMode()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_settings_car_night_btn")
                    ) {
                        Text(
                            text = L10n.pick(lang, "وضع الاستماع في السيارة والليل", "Car & Night Listening Mode"),
                            color = Color.White
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showMushafSettingsDialog = false
                            showOfflineManagerDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, "إدارة صفحات المصحف دون إنترنت (٦٠٤)", "Offline 604 Pages"),
                            color = Color.White
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMushafSettingsDialog = false }) {
                    Text(L10n.pick(lang, "إغلاق", "Close"), color = GoldBright)
                }
            },
            modifier = Modifier.testTag("mushaf_settings_dialog")
        )
    }

    // Jump to Page / Juz Dialog
    if (showJumpDialog) {
        var pageInput by remember { mutableStateOf(currentPageNumber.toString()) }
        var juzInput by remember { mutableStateOf(currentMeta.juzNumber.toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text(L10n.pick(lang, "الانتقال السريع في مصحف المدينة", "Jump in Madinah Mushaf")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { pageInput = it.filter(Char::isDigit).take(3) },
                        label = { Text(L10n.pick(lang, "رقم الصفحة (1 - 604)", "Page Number (1 - 604)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mushaf_jump_page_input")
                    )
                    OutlinedTextField(
                        value = juzInput,
                        onValueChange = { juzInput = it.filter(Char::isDigit).take(2) },
                        label = { Text(L10n.pick(lang, "أو رقم الجزء (1 - 30)", "Or Juz Number (1 - 30)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val j = juzInput.toIntOrNull()?.coerceIn(1, 30) ?: 1
                                val startP = MadinahMushafPageCatalog.pagesForJuz(j).first
                                scope.launch { pagerState.animateScrollToPage(startP - 1) }
                                showJumpDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(L10n.pick(lang, "انتقال للجزء", "Go to Juz")) }
                        Button(
                            onClick = {
                                val p = pageInput.toIntOrNull()?.coerceIn(1, 604) ?: 1
                                scope.launch { pagerState.animateScrollToPage(p - 1) }
                                showJumpDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(L10n.pick(lang, "انتقال للصفحة", "Go to Page")) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text(L10n.pick(lang, "إغلاق", "Close")) }
            }
        )
    }

    // Offline Mushaf Pages & Surah Audio Download Manager
    if (showOfflineManagerDialog) {
        val currentSurahNum = currentMeta.primarySurahNumber
        MushafOfflinePackDialog(
            progress = downloadProgress,
            currentSurahNumber = currentSurahNum,
            currentSurahNameAr = currentMeta.primarySurahNameAr,
            currentJuz = currentMeta.juzNumber,
            isCurrentSurahAudioCached = isSurahAudioCachedOffline(currentSurahNum),
            isDownloadingCurrentSurahAudio = isDownloadingSurahAudio(currentSurahNum),
            onDownloadCurrentSurah = {
                val range = MadinahMushafPageCatalog.pagesForSurah(currentSurahNum)
                scope.launch {
                    imageManager.downloadPagesRange(
                        range = range,
                        labelAr = "سورة ${currentMeta.primarySurahNameAr}",
                        labelEn = "Surah ${currentMeta.primarySurahNameEn}"
                    )
                }
            },
            onDownloadCurrentSurahAudio = {
                onDownloadSurahAudio(currentSurahNum)
            },
            onDownloadCurrentJuz = {
                val range = MadinahMushafPageCatalog.pagesForJuz(currentMeta.juzNumber)
                scope.launch {
                    imageManager.downloadPagesRange(
                        range = range,
                        labelAr = "الجزء ${currentMeta.juzNumber}",
                        labelEn = "Juz ${currentMeta.juzNumber}"
                    )
                }
            },
            onDownloadFull604 = {
                scope.launch {
                    imageManager.downloadPagesRange(
                        range = 1..MadinahMushafPageCatalog.TOTAL_PAGES,
                        labelAr = "مصحف المدينة الكامل (٦٠٤ صفحة)",
                        labelEn = "Full Madinah Mushaf (604 pages)"
                    )
                }
            },
            onImportLocalZip = {
                zipImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            },
            onClearCache = {
                scope.launch { imageManager.clearOfflinePagesCache() }
            },
            onDismiss = { showOfflineManagerDialog = false }
        )
    }

    // Encrypted Post-Tasmee Evaluation Dialog on Pictured Madinah Mushaf
    val activeHifzReport = hifzSessionReport
    if (hifzMaskMode != MushafBlankMaskMode.OFF && activeHifzReport != null) {
        MadinahMushafHifzReportDialog(
            pageNumber = currentPageNumber,
            report = activeHifzReport,
            isMasteryRecorded = currentMasteredRecord?.integrityVerified == true && activeHifzReport.accuracyPercent >= 70,
            onRetryMistakeAyah = { sNum, aNum ->
                ecosystemViewModel?.retryMistakeAyahFromReport(sNum, aNum)
            },
            onResetAndRepeat = {
                peekedWordIndices.clear()
                ecosystemViewModel?.dismissProgressiveSessionReport()
                ecosystemViewModel?.resetProgressiveRecitation()
            },
            onDismiss = {
                ecosystemViewModel?.dismissProgressiveSessionReport()
            }
        )
    }
    // Encrypted Personal Page Hifz Margin Note Dialog (AES-256-GCM + HKDF HMAC)
    if (showPageNoteDialog) {
        MadinahMushafEncryptedNoteDialog(
            pageNumber = currentPageNumber,
            existingNote = currentPageNote,
            onSaveNote = { rawNote ->
                MadinahMushafHifzVault.savePageNote(context, currentPageNumber, rawNote)
                showPageNoteDialog = false
            },
            onDismiss = { showPageNoteDialog = false }
        )
    }

    // In-Page Verses, Brief Tafsir, Play, Bookmark & Reading Progress Card
    if (showInPageInsightsDialog) {
        MushafInPageInsightsDialog(
            pageNumber = currentPageNumber,
            surahNameAr = currentMeta.primarySurahNameAr,
            surahNameEn = currentMeta.primarySurahNameEn,
            juzNumber = currentMeta.juzNumber,
            hizbNumber = currentMeta.hizbNumber,
            verses = currentPageVerses,
            bookmarkedKeys = bookmarkedKeys,
            nightMode = nightInvertEnabled,
            onPlayAyah = { sNum, aNum ->
                showInPageInsightsDialog = false
                onPlaySingleAyah(sNum, aNum, currentPageNumber)
            },
            onToggleBookmark = { sNum, aNum, text ->
                onToggleBookmarkAyah(sNum, aNum, text)
            },
            onCopyAyah = { verse ->
                val surah = SurahCatalog.findSurah(verse.surahNumber)
                val text = "﴿${verse.textUthmani}﴾ [${surah.nameAr}: ${verse.numberInSurah}]"
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Quran Ayah", text))
                onStatusBanner(L10n.pick(lang, "تم نسخ الآية بنجاح", "Ayah copied to clipboard"))
            },
            onOpenReciterPicker = onOpenReciterPicker,
            onDismiss = { showInPageInsightsDialog = false }
        )
    }

    // Interactive Daily Khatmah Plan Dialog
    if (showKhatmahPlanDialog) {
        MushafKhatmahPlanDialog(
            plan = khatmahPlan,
            currentMushafPage = currentPageNumber,
            onChangeTargetDays = { days ->
                val updated = khatmahPlan.copy(
                    targetDays = days,
                    currentDay = khatmahPlan.currentDay.coerceIn(1, days)
                )
                khatmahPlan = updated
                KhatmahPlanStore.save(context, updated)
            },
            onMarkTodayDone = {
                val updated = khatmahPlan.copy(
                    currentDay = (khatmahPlan.currentDay + 1).coerceAtMost(khatmahPlan.targetDays + 1)
                )
                khatmahPlan = updated
                KhatmahPlanStore.save(context, updated)
                onStatusBanner(L10n.pick(lang, "تقبّل الله! تم إنجاز ورد اليوم بنجاح.", "Today's Khatmah portion completed!"))
            },
            onJumpToPage = { page ->
                showKhatmahPlanDialog = false
                scope.launch { pagerState.animateScrollToPage((page - 1).coerceIn(0, MadinahMushafPageCatalog.TOTAL_PAGES - 1)) }
            },
            onResetPlan = {
                val reset = KhatmahPlanState(
                    targetDays = khatmahPlan.targetDays,
                    currentDay = 1,
                    startPage = 1,
                    startedAtMillis = System.currentTimeMillis()
                )
                khatmahPlan = reset
                KhatmahPlanStore.save(context, reset)
            },
            onDismiss = { showKhatmahPlanDialog = false }
        )
    }

    // Serene Night Sleep Timer Dialog with Animated Golden Soundwaves
    if (showSleepTimerDialog) {
        MushafSleepTimerDialog(
            remainingSeconds = audioState.sleepTimerRemainingSec,
            isPlayingAudio = audioState.isPlaying,
            onSelectMinutes = { mins ->
                onSetSleepTimerMinutes(mins)
                if (mins != null) {
                    onStatusBanner(
                        L10n.pick(
                            lang,
                            "تم ضبط مؤقت النوم على $mins دقيقة مع خفض تدريجي للصوت.",
                            "Sleep timer set for $mins min with gentle fade-out."
                        )
                    )
                }
            },
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    // Luxury Ayah Share Card Studio ("استوديو بطاقة الآية الفاخرة") — 4 Themes + 1080x1350 PNG Export
    goldenCardTarget?.let { targetAyah ->
        val verseObj = resolveVerseFor(targetAyah.surahNumber, targetAyah.ayahNumber)
        val surahObj = remember(targetAyah.surahNumber) { SurahCatalog.findSurah(targetAyah.surahNumber) }
        MushafGoldenVerseCardDialog(
            surahNumber = targetAyah.surahNumber,
            ayahNumber = targetAyah.ayahNumber,
            pageNumber = targetAyah.pageNumber,
            ayahTextUthmani = verseObj?.textUthmani.orEmpty(),
            onCopyFormatted = {
                copyAyahToClipboard(targetAyah)
                goldenCardTarget = null
            },
            onShareFormatted = {
                shareAyahIntent(targetAyah)
                goldenCardTarget = null
            },
            onShareAsImage = { themeIdx ->
                val textUth = verseObj?.textUthmani.orEmpty()
                goldenCardTarget = null
                scope.launch {
                    val res = MushafAyahCardBitmapRenderer.renderAndShareCard(
                        context = context,
                        surahNameAr = surahObj.nameAr,
                        surahNameEn = surahObj.nameEn,
                        ayahNumber = targetAyah.ayahNumber,
                        pageNumber = targetAyah.pageNumber,
                        ayahTextUthmani = textUth,
                        themeIndex = themeIdx,
                        isArabic = lang.code == "ar"
                    )
                    if (res.isFailure) {
                        onStatusBanner(L10n.pick(lang, "تعذر إنشاء صورة البطاقة، تم نسخ الآية بدلًا من ذلك.", "Could not render card image."))
                    }
                }
            },
            onDismiss = { goldenCardTarget = null }
        )
    }
}

/**
 * Reusable single-page Basic Pictured Madinah Mushaf embeddable canvas for the Hifz & Tasmee
 * screen, keeping the exact 604-page printed parchment paper, script, lines, live word-by-word
 * highlight, pinch zoom, and non-blocking open blanks overlay inside the Hifz workspace.
 */
@Composable
fun MadinahMushafEmbeddedPageCard(
    pageNumber: Int,
    imageManager: MushafPageImageManager,
    coordinateRepository: MushafCoordinateRepository,
    loadPageVerses: suspend (Int) -> List<QuranVerse>,
    progressiveState: ProgressiveRecitationState,
    maskMode: MushafBlankMaskMode,
    isLiveVoiceCursorActive: Boolean,
    readingTheme: QuranReadingTheme = QuranReadingTheme.LIGHT,
    peekedWordIndices: Set<Int> = emptySet(),
    onTogglePeekWord: (MushafWordSlot) -> Unit = {},
    onJumpToAyah: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    onSwitchToTextMushaf: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val safePage = pageNumber.coerceIn(1, MadinahMushafPageCatalog.TOTAL_PAGES)
    val meta = remember(safePage) { MadinahMushafPageCatalog.pageMeta(safePage) }
    val paperStyle = remember(readingTheme) {
        resolveMushafPaperStyle(readingTheme, readingTheme == QuranReadingTheme.NIGHT)
    }
    var zoomScale by remember(safePage) { mutableFloatStateOf(1f) }
    var zoomOffset by remember(safePage) { mutableStateOf(Offset.Zero) }
    val activeAyahPair = remember(progressiveState.currentSurahNumber, progressiveState.currentAyahNumber) {
        if (progressiveState.words.isNotEmpty()) {
            progressiveState.currentSurahNumber to progressiveState.currentAyahNumber
        } else null
    }
    val activeWordPos = remember(progressiveState.words, progressiveState.revealedCount) {
        progressiveState.words.getOrNull(progressiveState.revealedCount)?.wordIndexInAyah
    }

    MadinahMushafSinglePageCard(
        pageNumber = safePage,
        juzNumber = meta.juzNumber,
        surahNameAr = meta.primarySurahNameAr,
        isRightPage = meta.isRightPage,
        imageManager = imageManager,
        coordinateRepository = coordinateRepository,
        coordReloadNonce = 0,
        loadPageVerses = loadPageVerses,
        activeRecitedAyah = activeAyahPair,
        activeWordPosition = activeWordPos,
        selectedAyah = null,
        highlightStyle = MushafHighlightStyle(),
        nightInvertEnabled = readingTheme == QuranReadingTheme.NIGHT,
        paperStyle = paperStyle,
        zoomScale = zoomScale,
        zoomOffset = zoomOffset,
        onZoomChange = { s, o ->
            zoomScale = s
            zoomOffset = o
        },
        onSwipeNextPage = {},
        onSwipePrevPage = {},
        onSingleTapPage = {},
        onAyahLongPressed = { hit ->
            onJumpToAyah(hit.surahNumber, hit.ayahNumber)
        },
        onSwitchToTextMushaf = onSwitchToTextMushaf,
        hifzMaskMode = maskMode,
        progressiveState = progressiveState,
        isLiveVoiceCursorActive = isLiveVoiceCursorActive,
        peekedWordIndices = peekedWordIndices,
        onTogglePeekWord = onTogglePeekWord,
        compactEmbedded = true,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MadinahMushafSinglePageCard(
    pageNumber: Int,
    juzNumber: Int,
    hizbNumber: Int = MadinahMushafPageCatalog.pageMeta(pageNumber).hizbNumber,
    surahNameAr: String,
    isPageBookmarked: Boolean = false,
    isRightPage: Boolean,
    imageManager: MushafPageImageManager,
    coordinateRepository: MushafCoordinateRepository,
    coordReloadNonce: Int,
    loadPageVerses: suspend (Int) -> List<QuranVerse>,
    activeRecitedAyah: Pair<Int, Int>?,
    activeWordPosition: Int?,
    selectedAyah: AyahPageRegion?,
    highlightedSearchAyah: Pair<Int, Int>? = null,
    highlightStyle: MushafHighlightStyle,
    nightInvertEnabled: Boolean,
    paperStyle: MushafPaperStyle = resolveMushafPaperStyle(QuranReadingTheme.LIGHT, nightInvertEnabled),
    zoomScale: Float,
    zoomOffset: Offset,
    onZoomChange: (Float, Offset) -> Unit,
    onSwipeNextPage: () -> Unit,
    onSwipePrevPage: () -> Unit,
    onSingleTapPage: () -> Unit,
    onAyahLongPressed: (AyahPageRegion) -> Unit,
    onSwitchToTextMushaf: () -> Unit,
    hifzMaskMode: MushafBlankMaskMode = MushafBlankMaskMode.OFF,
    progressiveState: ProgressiveRecitationState = ProgressiveRecitationState(),
    isLiveVoiceCursorActive: Boolean = false,
    peekedWordIndices: Set<Int> = emptySet(),
    onTogglePeekWord: (MushafWordSlot) -> Unit = {},
    focusSpotlightEnabled: Boolean = false,
    isLandscapeFullWidth: Boolean = false,
    compactEmbedded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptics = LocalHapticFeedback.current
    val landscapeScrollState = rememberScrollState()
    LaunchedEffect(pageNumber, isLandscapeFullWidth) {
        if (isLandscapeFullWidth && landscapeScrollState.value != 0) {
            landscapeScrollState.scrollTo(0)
        }
    }
    var reloadNonce by remember(pageNumber) { mutableIntStateOf(0) }
    var loadResult by remember(pageNumber, reloadNonce) {
        mutableStateOf<MushafPageLoadResult?>(
            if (reloadNonce == 0) imageManager.getCachedPageImmediate(pageNumber) else null
        )
    }
    var pageLayout by remember(pageNumber, coordReloadNonce) {
        val initialReady = loadResult as? MushafPageLoadResult.Ready
        val immediateLayout = coordinateRepository.getCachedLayoutImmediate(
            pageNumber = pageNumber,
            actualImageWidth = initialReady?.originalWidth ?: 0,
            actualImageHeight = initialReady?.originalHeight ?: 0
        )
        mutableStateOf(immediateLayout)
    }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val readyImage = loadResult as? MushafPageLoadResult.Ready
    val validReadyBitmap = readyImage?.bitmap?.takeIf { !it.isRecycled }
    val actualOriginalWidth = readyImage?.originalWidth ?: 0
    val actualOriginalHeight = readyImage?.originalHeight ?: 0

    LaunchedEffect(pageNumber, reloadNonce) {
        val existingReady = loadResult as? MushafPageLoadResult.Ready
        if (reloadNonce == 0 && existingReady != null && !existingReady.bitmap.isRecycled) {
            return@LaunchedEffect
        }
        loadResult = try {
            imageManager.loadPageBitmap(pageNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            MushafPageLoadResult.Unavailable(
                pageNumber = pageNumber,
                reasonAr = "تعذّر تحميل صفحة المصحف $pageNumber، يمكنك إعادة المحاولة.",
                reasonEn = "Unable to load Mushaf page $pageNumber. Please retry."
            )
        }
    }

    LaunchedEffect(pageNumber, coordReloadNonce, actualOriginalWidth, actualOriginalHeight, validReadyBitmap) {
        if (loadResult == null && imageManager.isPageCachedOffline(pageNumber)) return@LaunchedEffect
        try {
            val cachedImmediate = coordinateRepository.getCachedLayoutImmediate(
                pageNumber = pageNumber,
                actualImageWidth = actualOriginalWidth,
                actualImageHeight = actualOriginalHeight
            )
            if (cachedImmediate != null &&
                cachedImmediate.precision == com.example.data.quran.CoordinatePrecision.EXACT_GLYPH_DB &&
                (actualOriginalWidth == 0 || cachedImmediate.imageWidth == actualOriginalWidth)
            ) {
                pageLayout = cachedImmediate
                return@LaunchedEffect
            }
            val verses = if (coordinateRepository.hasExactGlyphDb()) emptyList() else loadPageVerses(pageNumber)
            pageLayout = coordinateRepository.getPageLayout(
                pageNumber = pageNumber,
                fallbackVerses = verses,
                actualImageWidth = actualOriginalWidth,
                actualImageHeight = actualOriginalHeight,
                loadedBitmap = if (pageNumber <= 2) validReadyBitmap?.takeIf { !it.isRecycled } else null
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Keep previously resolved layout safely without crashing reader
        }
    }

    val latestZoomScale by rememberUpdatedState(zoomScale)
    val latestZoomOffset by rememberUpdatedState(zoomOffset)
    val latestContainerSize by rememberUpdatedState(containerSize)
    val latestLayout by rememberUpdatedState(pageLayout)
    val latestLoadResult by rememberUpdatedState(loadResult)
    val latestOnSingleTap by rememberUpdatedState(onSingleTapPage)
    val latestOnLongPress by rememberUpdatedState(onAyahLongPressed)
    val latestOnZoomChange by rememberUpdatedState(onZoomChange)
    val latestOnSwipeNext by rememberUpdatedState(onSwipeNextPage)
    val latestOnSwipePrev by rememberUpdatedState(onSwipePrevPage)
    val latestHifzMaskMode by rememberUpdatedState(hifzMaskMode)
    val latestOnTogglePeekWord by rememberUpdatedState(onTogglePeekWord)

    val hifzWordSlots = remember(
        pageLayout,
        progressiveState.words,
        progressiveState.revealedCount,
        progressiveState.wordStatuses,
        hifzMaskMode,
        peekedWordIndices,
        isLiveVoiceCursorActive
    ) {
        if (hifzMaskMode == MushafBlankMaskMode.OFF) {
            emptyList()
        } else {
            MadinahMushafWordMapper.mapPageToWordSlots(
                layout = pageLayout,
                expectedWords = progressiveState.words,
                mode = hifzMaskMode,
                progressiveState = progressiveState,
                peekedWordIndices = peekedWordIndices,
                isLiveVoiceCursorActive = isLiveVoiceCursorActive
            )
        }
    }
    val latestHifzWordSlots by rememberUpdatedState(hifzWordSlots)

    fun resolveNormalizedAt(offset: Offset): Pair<Float, Float>? {
        val layout = latestLayout ?: return null
        if (!layout.hasVerifiedCoordinates) return null
        val cSize = latestContainerSize
        if (cSize.width <= 0 || cSize.height <= 0) return null
        val ready = latestLoadResult as? MushafPageLoadResult.Ready
        val safeBitmap = ready?.bitmap?.takeIf { !it.isRecycled }
        val imgW = (safeBitmap?.width ?: layout.imageWidth).toFloat()
        val imgH = (safeBitmap?.height ?: layout.imageHeight).toFloat()

        return MushafCoordinateTransform.screenPointToNormalizedPage(
            tapX = offset.x,
            tapY = offset.y,
            containerWidth = cSize.width.toFloat(),
            containerHeight = cSize.height.toFloat(),
            imageWidth = imgW,
            imageHeight = imgH,
            zoomScale = latestZoomScale,
            zoomOffsetX = latestZoomOffset.x,
            zoomOffsetY = latestZoomOffset.y
        )
    }

    fun resolveHitAt(offset: Offset): AyahPageRegion? {
        val layout = latestLayout ?: return null
        val normalized = resolveNormalizedAt(offset) ?: return null
        return MushafCoordinateTransform.hitTestAyah(layout, normalized.first, normalized.second)
    }

    fun resolveWordSlotAt(offset: Offset): MushafWordSlot? {
        val normalized = resolveNormalizedAt(offset) ?: return null
        return MadinahMushafWordMapper.findTappedWordSlot(
            slots = latestHifzWordSlots,
            normalizedX = normalized.first,
            normalizedY = normalized.second
        )
    }

    val paperBg = paperStyle.paperBg
    val statusInk = paperStyle.statusInk
    val runningMetaInk = paperStyle.runningMetaInk
    val effectiveIsDark = paperStyle.isDark

    val useLandscapeScroll = isLandscapeFullWidth && !compactEmbedded

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(paperBg)
            .testTag("mushaf_interactive_page_$pageNumber")
    ) {
        // Spine crease & stacked fore-edge shading are rendered in physical coordinates by MushafPhysicalSpineGutterOverlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (useLandscapeScroll) Modifier.verticalScroll(landscapeScrollState) else Modifier)
        ) {
            // Subtle traditional running header (Surah name & Juz) with safe status bar & cutout spacing
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (compactEmbedded) {
                            Modifier
                        } else {
                            Modifier
                                .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { latestOnSingleTap() }
                    )
                    .padding(
                        start = if (useLandscapeScroll) 24.dp else 20.dp,
                        end = if (useLandscapeScroll) 24.dp else 20.dp,
                        top = when {
                            compactEmbedded -> 4.dp
                            useLandscapeScroll -> 6.dp
                            else -> 6.dp
                        },
                        bottom = if (useLandscapeScroll) 4.dp else 2.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (isPageBookmarked) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = L10n.pick(lang, "علامة محفوظة", "Bookmarked Page"),
                            tint = if (effectiveIsDark) GoldBright else GoldPrimary,
                            modifier = Modifier
                                .size(14.dp)
                                .testTag("mushaf_page_bookmark_indicator_$pageNumber")
                        )
                    }
                    Text(
                        text = "سورة $surahNameAr",
                        fontFamily = AmiriFontFamily,
                        fontSize = if (useLandscapeScroll) 16.sp else 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = runningMetaInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = L10n.pick(
                        lang,
                        "الحزب $hizbNumber · الجزء $juzNumber",
                        "Hizb $hizbNumber · Juz $juzNumber"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = runningMetaInk
                )
            }

            // Interactive Page Canvas (Full-width vertical scroll in landscape; full-screen fit in portrait)
            val pageTapModifier = Modifier.pointerInput(pageNumber) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        if (latestHifzMaskMode != MushafBlankMaskMode.OFF) {
                            val wordHit = resolveWordSlotAt(tapOffset)
                            if (wordHit != null && (wordHit.isMaskingText || wordHit.isTapPeeked || wordHit.isNonBlockingMode)) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnTogglePeekWord(wordHit)
                                return@detectTapGestures
                            }
                        }
                        latestOnSingleTap()
                    },
                    onLongPress = { pressOffset ->
                        val hit = resolveHitAt(pressOffset)
                        if (hit != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnLongPress(hit)
                        }
                    }
                )
            }

            Box(
                modifier = if (useLandscapeScroll) {
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = 8.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .onSizeChanged { containerSize = it }
                        .then(pageTapModifier)
                },
                contentAlignment = Alignment.Center
            ) {
                when (val result = loadResult) {
                    null -> {
                        Column(
                            modifier = Modifier.then(if (useLandscapeScroll) Modifier.padding(vertical = 72.dp) else Modifier),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = GoldPrimary)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = L10n.pick(lang, "جارٍ تحميل صفحة المصحف $pageNumber...", "Loading Madinah Mushaf page $pageNumber..."),
                                style = MaterialTheme.typography.bodySmall,
                                color = statusInk
                            )
                        }
                    }

                    is MushafPageLoadResult.Ready -> {
                        val safeBitmap = result.bitmap.takeIf { !it.isRecycled }
                        if (safeBitmap == null) {
                            LaunchedEffect(pageNumber) { reloadNonce++ }
                            CircularProgressIndicator(
                                color = GoldPrimary,
                                modifier = if (useLandscapeScroll) Modifier.padding(vertical = 72.dp) else Modifier
                            )
                        } else {
                            val imageBitmap = result.imageBitmap
                            val sharedTransform = Modifier.fillMaxSize()
                            val imgAspect = (safeBitmap.width.toFloat() / safeBitmap.height.toFloat()).coerceIn(0.45f, 1.2f)

                            // In landscape full-width scroll mode, sizing this Box to exact bitmap aspect ratio guarantees
                            // zero letterboxing so ContentScale.FillWidth & MushafCoordinateTransform share 100% identical bounds.
                            Box(
                                modifier = if (useLandscapeScroll) {
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(imgAspect)
                                        .onSizeChanged { containerSize = it }
                                        .then(pageTapModifier)
                                } else {
                                    sharedTransform
                                }
                            ) {
                                // Layer 1: Authentic printed Madinah Mushaf page image tinted with chosen eye-comfort parchment
                                Image(
                                    bitmap = imageBitmap,
                                    contentDescription = "Madinah Mushaf Page $pageNumber — Surah $surahNameAr",
                                    contentScale = if (useLandscapeScroll) ContentScale.FillWidth else ContentScale.Fit,
                                    colorFilter = paperStyle.colorFilter,
                                    modifier = sharedTransform
                                )

                                val searchHighlightRegion = remember(pageLayout, highlightedSearchAyah) {
                                    val pair = highlightedSearchAyah ?: return@remember null
                                    val layout = pageLayout ?: return@remember null
                                    if (!layout.hasVerifiedCoordinates) return@remember null
                                    layout.findAyah(pair.first, pair.second)
                                }
                                val effectiveSelectedAyah = selectedAyah ?: searchHighlightRegion

                                // Layer 1B: Khashoo Focus Spotlight scrim gently dimming non-active lines
                                if (focusSpotlightEnabled) {
                                    MushafFocusSpotlightOverlay(
                                        layout = pageLayout,
                                        imageWidth = safeBitmap.width,
                                        imageHeight = safeBitmap.height,
                                        activeRecitedAyah = activeRecitedAyah,
                                        selectedAyah = effectiveSelectedAyah,
                                        focusSpotlightEnabled = true,
                                        nightMode = effectiveIsDark,
                                        modifier = sharedTransform
                                    )
                                }

                                // Layer 2: Crisp Ayah highlight overlay aligned cleanly to words & end-of-Ayah medallion
                                MushafAyahHighlightOverlay(
                                    layout = pageLayout,
                                    imageWidth = safeBitmap.width,
                                    imageHeight = safeBitmap.height,
                                    activeRecitedAyah = activeRecitedAyah,
                                    activeWordPosition = activeWordPosition,
                                    selectedAyah = effectiveSelectedAyah,
                                    highlightStyle = highlightStyle,
                                    nightMode = effectiveIsDark,
                                    modifier = sharedTransform
                                )

                                // Layer 3: Pictured Madinah Mushaf word-by-word Hifz blanks & live Tasmee overlay
                                if (hifzMaskMode != MushafBlankMaskMode.OFF && hifzWordSlots.isNotEmpty()) {
                                    MadinahMushafHifzBlankOverlay(
                                        wordSlots = hifzWordSlots,
                                        layout = pageLayout,
                                        imageWidth = safeBitmap.width,
                                        imageHeight = safeBitmap.height,
                                        nightMode = effectiveIsDark,
                                        paperTintColor = paperStyle.paperBg,
                                        modifier = sharedTransform
                                    )
                                }
                            }
                        }
                    }

                    is MushafPageLoadResult.Unavailable -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = if (useLandscapeScroll) 48.dp else 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = L10n.pick(lang, result.reasonAr, result.reasonEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (nightInvertEnabled) Color(0xFFD6E6DF) else IvoryInk,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { reloadNonce++ },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(L10n.pick(lang, "إعادة التحميل", "Retry"))
                                }
                                OutlinedButton(onClick = onSwitchToTextMushaf) {
                                    Text(L10n.pick(lang, "النص العثماني", "Uthmani Text"))
                                }
                            }
                        }
                    }
                }
            }

            // Centered page number footer + delicate gilded 1..604 reading progress indicator
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (compactEmbedded) {
                            Modifier
                        } else {
                            Modifier
                                .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { latestOnSingleTap() }
                    )
                    .padding(top = if (useLandscapeScroll) 10.dp else 2.dp, bottom = if (compactEmbedded) 4.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val sheetNumber = (pageNumber + 1) / 2
                val footerText = if (useLandscapeScroll) {
                    val faceLabel = if (isRightPage) "وجه (يمين)" else "ظهر (يسار)"
                    L10n.pick(lang, "صفحة $pageNumber / 604 · ورقة $sheetNumber · $faceLabel", "Page $pageNumber / 604 · Leaf $sheetNumber")
                } else {
                    L10n.pick(lang, "صفحة $pageNumber / 604", "Page $pageNumber / 604")
                }
                Text(
                    text = footerText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = runningMetaInk,
                    textAlign = TextAlign.Center
                )
                LinearProgressIndicator(
                    progress = { (pageNumber.toFloat() / 604f).coerceIn(0.01f, 1f) },
                    modifier = Modifier
                        .width(110.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .testTag("mushaf_page_gilded_progress_$pageNumber"),
                    color = if (effectiveIsDark) GoldBright.copy(alpha = 0.65f) else GoldPrimary.copy(alpha = 0.62f),
                    trackColor = runningMetaInk.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun MushafOfflinePackDialog(
    progress: MushafDownloadProgress,
    currentSurahNumber: Int,
    currentSurahNameAr: String,
    currentJuz: Int,
    isCurrentSurahAudioCached: Boolean = false,
    isDownloadingCurrentSurahAudio: Boolean = false,
    onDownloadCurrentSurah: () -> Unit,
    onDownloadCurrentSurahAudio: () -> Unit = {},
    onDownloadCurrentJuz: () -> Unit,
    onDownloadFull604: () -> Unit,
    onImportLocalZip: () -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val pct = (progress.cachedPagesCount.toFloat() / progress.totalPages.coerceAtLeast(1)).coerceIn(0f, 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(L10n.pick(lang, "مدير مصحف المدينة دون إنترنت (٦٠٤ صفحة)", "Offline Madinah Mushaf Manager (604 Pages)"))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = L10n.pick(
                        lang,
                        "الصفحات المحفوظة محلياً: ${progress.cachedPagesCount} / ${progress.totalPages} (${String.format("%.1f", progress.storageSizeMb)} م.ب)",
                        "Cached offline: ${progress.cachedPagesCount} / ${progress.totalPages} pages (${String.format("%.1f", progress.storageSizeMb)} MB)"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth(), color = GoldPrimary)

                if (progress.isDownloading) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "${progress.statusAr} (${progress.batchCompleted}/${progress.batchTotal})",
                            "${progress.statusEn} (${progress.batchCompleted}/${progress.batchTotal})"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldPrimary
                    )
                } else if (progress.statusAr.isNotBlank()) {
                    Text(
                        text = L10n.pick(lang, progress.statusAr, progress.statusEn),
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticSuccess
                    )
                }
                if (progress.errorAr.isNotBlank()) {
                    Text(
                        text = L10n.pick(lang, progress.errorAr, progress.errorEn),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onDownloadCurrentSurah,
                    enabled = !progress.isDownloading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(L10n.pick(lang, "تحميل صفحات سورة $currentSurahNameAr ($currentSurahNumber)", "Download Surah $currentSurahNumber Pages"))
                }
                OutlinedButton(
                    onClick = onDownloadCurrentSurahAudio,
                    enabled = !isCurrentSurahAudioCached && !isDownloadingCurrentSurahAudio,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("mushaf_download_surah_audio_btn")
                ) {
                    Icon(
                        imageVector = if (isCurrentSurahAudioCached) {
                            Icons.Rounded.Verified
                        } else {
                            Icons.Rounded.CloudDownload
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            isCurrentSurahAudioCached -> L10n.pick(
                                lang,
                                "صوت سورة $currentSurahNameAr محفوظ دون إنترنت ✓",
                                "Surah $currentSurahNumber Audio Saved Offline ✓"
                            )
                            isDownloadingCurrentSurahAudio -> L10n.pick(
                                lang,
                                "جارٍ تحميل صوت سورة $currentSurahNameAr...",
                                "Downloading Surah $currentSurahNumber Audio..."
                            )
                            else -> L10n.pick(
                                lang,
                                "تحميل صوت سورة $currentSurahNameAr دون إنترنت",
                                "Download Surah $currentSurahNumber Audio Offline"
                            )
                        }
                    )
                }
                OutlinedButton(
                    onClick = onDownloadCurrentJuz,
                    enabled = !progress.isDownloading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(L10n.pick(lang, "تحميل صفحات الجزء $currentJuz بالكامل", "Download Full Juz $currentJuz"))
                }
                OutlinedButton(
                    onClick = onDownloadFull604,
                    enabled = !progress.isDownloading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.pick(lang, "تحميل المصحف الكامل (٦٠٤ صفحة)", "Download All 604 Pages"))
                }
                OutlinedButton(
                    onClick = onImportLocalZip,
                    enabled = !progress.isDownloading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.pick(lang, "استيراد حزمة ZIP محلية (بدون إنترنت)", "Import Local ZIP Pack (Offline)"))
                }
                if (progress.cachedPagesCount > 0 && !progress.isDownloading) {
                    TextButton(onClick = onClearCache, modifier = Modifier.align(Alignment.End)) {
                        Text(L10n.pick(lang, "مسح ذاكرة الصور المؤقتة", "Clear Cached Pages"))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(L10n.pick(lang, "إغلاق", "Close")) }
        }
    )
}
