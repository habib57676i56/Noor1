package com.example.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TouchApp
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.AudioPlaybackState
import com.example.shortcuts.NoorShortcutManager
import com.example.ui.admin.AdminControlCenterScreen
import com.example.ui.components.AcousticSerenityAuraBox
import com.example.ui.components.Ios27DockTabItem
import com.example.ui.components.Ios27LiquidGlassBottomDock
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.NoorLuxuryDesignStore
import com.example.ui.components.NoorTouchLightOverlay
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.LocalNoorVisualSettings
import com.example.ui.screens.AdhanSettingsScreen
import com.example.ui.screens.AdhkarDetailScreen
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.AudioLibraryScreen
import com.example.ui.screens.ContactSupportScreen
import com.example.ui.screens.EveningAdhkarScreen
import com.example.ui.screens.FounderProfileScreen
import com.example.ui.screens.HijriCalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KhushuMosqueModeScreen
import com.example.ui.screens.MorningAdhkarScreen
import com.example.ui.screens.companions.LaylatAlQadrScreen
import com.example.ui.screens.MosqueFinderScreen
import com.example.ui.screens.NoorAppGuideScreen
import com.example.ui.screens.NoorCertificatesStudioScreen
import com.example.ui.screens.NoorShareInviteScreen
import com.example.ui.screens.NoorTourPreferences
import com.example.ui.screens.NoorWelcomeTourOverlay
import com.example.ui.screens.NotificationCenterScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranReaderScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.SunnahRemindersScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.screens.ecosystem.AsmaUlHusnaScreen
import com.example.ui.screens.ecosystem.CosmicQiblaGlobeScreen
import com.example.ui.screens.ecosystem.CrescentObservatoryScreen
import com.example.ui.screens.ecosystem.EcosystemHubScreen
import com.example.ui.screens.ecosystem.GlobalQuranSearchScreen
import com.example.ui.screens.ecosystem.GlobalUmmahPulseScreen
import com.example.ui.screens.ecosystem.HalaqatScreen
import com.example.ui.screens.ecosystem.HaramainLiveScreen
import com.example.ui.screens.ecosystem.HifzAiScreen
import com.example.ui.screens.ecosystem.IslamicAstrolabeScreen
import com.example.ui.screens.ecosystem.IslamicCardDesignerScreen
import com.example.ui.screens.ecosystem.IslamicLibraryScreen
import com.example.ui.screens.ecosystem.IslamicSanctuaryAudioScreen
import com.example.ui.screens.ecosystem.KhatmAndWorshipScreen
import com.example.ui.screens.ecosystem.LiveHadithEncyclopediaScreen
import com.example.ui.screens.ecosystem.MirathCalculatorScreen
import com.example.ui.screens.ecosystem.NoorDuaaScreen
import com.example.ui.screens.ecosystem.NoorKidsScreen
import com.example.ui.screens.ecosystem.NoorLocalAiScreen
import com.example.ui.screens.ecosystem.NoorNotesScreen
import com.example.ui.screens.ecosystem.NoorQuizScreen
import com.example.ui.screens.ecosystem.NoorRadioScreen
import com.example.ui.screens.ecosystem.NoorTafseerExplorerScreen
import com.example.ui.screens.ecosystem.NoorVideosScreen
import com.example.ui.screens.ecosystem.NoorZakatScreen
import com.example.ui.screens.ecosystem.OfflineSuperAdminScreen
import com.example.ui.screens.ecosystem.QadaTrackerScreen
import com.example.ui.screens.ecosystem.QuranCalligraphyStudioScreen
import com.example.ui.screens.ecosystem.QuranIrabSarfScreen
import com.example.domain.model.QuranReciter
import com.example.ui.screens.ecosystem.PropheticSundialScreen
import com.example.ui.screens.ecosystem.QuranMaqamatAcademyScreen
import com.example.ui.screens.ecosystem.QuranMemorizationFlashcardsScreen
import com.example.ui.screens.ecosystem.QuranMiraclesAndParablesScreen
import com.example.ui.screens.ecosystem.QuranicSanadChainScreen
import com.example.ui.screens.ecosystem.SacredTimeAndMeeqatScreen
import com.example.ui.screens.ecosystem.LunarEclipseObservatoryScreen
import com.example.ui.screens.ecosystem.QuranWaqfLabScreen
import com.example.ui.screens.ecosystem.SkyFlightQiblaScreen
import com.example.ui.screens.companions.AdaptiveKhatmCatchupScreen
import com.example.ui.screens.companions.BlessedHomeFamilyScreen
import com.example.ui.screens.companions.CrisisCalmKitScreen
import com.example.ui.screens.companions.ElderlyAndSickCareScreen
import com.example.ui.screens.companions.ForgottenSunnahVaultScreen
import com.example.ui.screens.companions.HalalSustenanceCompassScreen
import com.example.ui.screens.companions.IstikharaJournalScreen
import com.example.ui.screens.companions.JanaizCompanionScreen
import com.example.ui.screens.companions.JumuahMasterScreen
import com.example.ui.screens.companions.KhuffWuduTimerScreen
import com.example.ui.screens.companions.AdhkarFlowModeScreen
import com.example.ui.screens.companions.ContinueAyahVoiceExamScreen
import com.example.ui.screens.companions.HifzHeatmapScreen
import com.example.ui.screens.companions.HuffazRandomChallengeScreen
import com.example.ui.screens.companions.LiveDictationHifzScreen
import com.example.ui.screens.companions.MutashabihatRadarScreen
import com.example.ui.screens.companions.PersonalDuaVaultScreen
import com.example.ui.screens.companions.QuranShadowingStudioScreen
import com.example.ui.screens.companions.RawatibCrownScreen
import com.example.ui.screens.companions.RightsAndGrievancesScreen
import com.example.ui.screens.companions.RuqyahCompanionScreen
import com.example.ui.screens.companions.SacredSeasonsPlannerScreen
import com.example.ui.screens.companions.SecretSadaqahScreen
import com.example.ui.screens.companions.SilatAlRahimScreen
import com.example.ui.screens.companions.SunnahFastPlannerScreen
import com.example.ui.screens.companions.TadabburLabScreen
import com.example.ui.screens.companions.TawbahHabitShieldScreen
import com.example.ui.screens.companions.TongueGuardScreen
import com.example.ui.screens.companions.TravelerFiqhScreen
import com.example.ui.screens.companions.UmrahTawafCompanionScreen
import com.example.ui.screens.companions.WasiyyahDebtsVaultScreen
import com.example.ui.screens.companions.WhiteDaysEvePlannerScreen
import com.example.ui.screens.companions.AstronomicalTimesObservatoryScreen
import com.example.ui.screens.companions.BlindQiblaSonarScreen
import com.example.ui.screens.companions.DailyMicroQuizScreen
import com.example.ui.screens.companions.EyesClosedTasbihScreen
import com.example.ui.screens.companions.FajrWakeLadderScreen
import com.example.ui.screens.companions.GharibQuranDecoderScreen
import com.example.ui.screens.companions.RecitationSanctuaryMixerScreen
import com.example.ui.screens.companions.SpiritualBalanceRadarScreen
import com.example.ui.screens.ecosystem.TajweedVoiceAnalyzerScreen
import com.example.ui.screens.ecosystem.YasserDosariIraqiMaqamScreen
import com.example.ui.screens.ecosystem.QuranMutashabihatScreen
import com.example.ui.screens.ecosystem.QuranRootAndQiraatUniverseScreen
import com.example.ui.screens.ecosystem.QuranicSoulRemedyScreen
import com.example.ui.screens.ecosystem.AsbabAlNuzulScreen
import com.example.ui.screens.ecosystem.SeerahChronicleAtlasScreen
import com.example.ui.screens.ecosystem.SpiritualMuhasabahScreen
import com.example.ui.screens.ecosystem.TajweedMakharijLabScreen
import com.example.ui.screens.ecosystem.TajweedScreen
import com.example.ui.screens.ecosystem.LockScreenCalligraphyScreen
import com.example.ui.screens.ecosystem.SharedKhatmRoomScreen
import com.example.ui.screens.ecosystem.SpiritualWrappedScreen
import com.example.ui.screens.ecosystem.WorshipGuidesScreen
import com.example.data.local.catalog.IslamicVideoCategory
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.AudioBatchDownloadState
import com.example.viewmodel.EcosystemViewModel
import com.example.viewmodel.NoorViewModel

object NoorRoutes {
    const val HOME = "home"
    const val PRAYERS = "prayers"
    const val QURAN = "quran"
    const val QURAN_INDEX = "quran_index"
    const val ADHKAR = "adhkar"
    const val MORNING_ADHKAR = "morning_adhkar"
    const val EVENING_ADHKAR = "evening_adhkar"
    const val TASBIH = "tasbih"
    const val QIBLA = "qibla"
    const val MOSQUES = "mosques"
    const val AUDIO_LIBRARY = "audio_library"
    const val CALENDAR = "calendar"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val ADHAN_SETTINGS = "adhan_settings"
    const val FOUNDER_PROFILE = "founder_profile"
    const val CONTACT_SUPPORT = "contact_support"
    const val NOTIFICATIONS = "notifications"
    const val ADMIN_CENTER = "admin_center"
    const val QURAN_READER = "quran_reader/{surahNumber}?openLastRead={openLastRead}&targetPage={targetPage}&targetAyah={targetAyah}"
    const val CAR_NIGHT_LISTENING = "car_night_listening"
    const val QURAN_TOPICS = "quran_topics"
    const val ADHKAR_DETAIL = "adhkar_detail/{categoryId}"

    // NOOR Complete Islamic Ecosystem Routes
    const val ECOSYSTEM_HUB = "ecosystem_hub"
    const val HALAQAT = "halaqat"
    const val HIFZ_AI = "hifz_ai"
    const val HIFZ_AI_TARGET = "hifz_ai/{surahNumber}/{ayahNumber}"
    const val LOCAL_AI = "local_ai"
    const val LIBRARY = "library"
    const val HADITH_LIB = "hadith_lib"
    const val TAFSEER_EXPLORER = "tafseer_explorer"
    const val TAJWEED = "tajweed"
    const val KIDS = "kids"
    const val KHATM = "khatm"
    const val QUIZ = "quiz"
    const val KIDS_QUIZ = "kids_quiz"
    const val VIDEOS = "videos"
    const val KIDS_VIDEOS = "kids_videos"
    const val NOTES = "notes"
    const val DUAA = "duaa"
    const val RADIO = "radio"
    const val OFFLINE_ADMIN = "offline_admin"
    const val ZAKAT = "zakat"
    const val ASMA_UL_HUSNA = "asma_ul_husna"
    const val WORSHIP_GUIDES = "worship_guides"
    const val QADA_TRACKER = "qada_tracker"
    const val MIRATH = "mirath"
    const val CARD_DESIGNER = "card_designer"
    const val HARAMAIN_LIVE = "haramain_live"
    const val GLOBAL_QURAN_SEARCH = "global_quran_search"
    const val LIVE_HADITH = "live_hadith"
    const val QURAN_IRAB_SARF = "quran_irab_sarf"
    const val CRESCENT_OBSERVATORY = "crescent_observatory"
    const val GLOBAL_UMMAH_PULSE = "global_ummah_pulse"
    const val QURAN_MUTASHABIHAT = "quran_mutashabihat"
    const val SEERAH_ATLAS = "seerah_atlas"
    const val QURAN_UNIVERSE = "quran_root_qiraat_universe"
    const val COSMIC_QIBLA_GLOBE = "cosmic_qibla_globe"
    const val QURAN_SOUL_REMEDY = "quran_soul_remedy"
    const val QURAN_MIRACLES_PROPHETS = "quran_miracles_prophets"
    const val QURAN_CALLIGRAPHY_STUDIO = "quran_calligraphy_studio"
    const val ISLAMIC_SANCTUARY_AUDIO = "islamic_sanctuary_audio"
    const val ISLAMIC_ASTROLABE = "islamic_astrolabe"
    const val TAJWEED_MAKHARIJ_LAB = "tajweed_makharij_lab"
    const val SPIRITUAL_MUHASABAH = "spiritual_muhasabah"
    const val ASBAB_AL_NUZUL = "asbab_al_nuzul"
    const val TAJWEED_VOICE_ANALYZER = "tajweed_voice_analyzer"
    const val QURAN_MAQAMAT_ACADEMY = "quran_maqamat_academy"
    const val QURAN_SANAD_CHAIN = "quran_sanad_chain"
    const val SACRED_TIME_MEEQAT = "sacred_time_meeqat"
    const val HIFZ_SM2_FLASHCARDS = "hifz_sm2_flashcards"
    const val PROPHETIC_SUNDIAL = "prophetic_sundial"
    const val YASSER_IRAQI_MAQAM = "yasser_iraqi_maqam"
    const val QURAN_WAQF_LAB = "quran_waqf_lab"
    const val LUNAR_ECLIPSE_OBSERVATORY = "lunar_eclipse_observatory"
    const val APP_GUIDE = "app_guide"
    const val CERTIFICATES_STUDIO = "certificates_studio"
    const val SUNNAH_REMINDERS = "sunnah_reminders"
    const val SHARE_INVITE = "share_invite"
    const val SHARED_KHATM_ROOM = "shared_khatm_room"
    const val SPIRITUAL_WRAPPED = "spiritual_wrapped"
    const val LOCKSCREEN_CALLIGRAPHY = "lockscreen_calligraphy"
    const val KHUSHU_MODE = "khushu_mode"
    const val UMRAH_COMPANION = "umrah_companion"
    const val TRAVELER_FIQH = "traveler_fiqh"
    const val RAWATIB_CROWN = "rawatib_crown"
    const val PERSONAL_DUA_VAULT = "personal_dua_vault"
    const val SILAT_AL_RAHIM = "silat_al_rahim"
    const val ISTIKHARA_JOURNAL = "istikhara_journal"
    const val SUNNAH_FAST_PLANNER = "sunnah_fast_planner"
    const val SECRET_SADAQAH = "secret_sadaqah"
    const val KHUFF_WUDU_TIMER = "khuff_wudu_timer"
    const val RUQYAH_COMPANION = "ruqyah_companion"
    const val CRISIS_CALM_KIT = "crisis_calm_kit"
    const val WASIYYAH_DEBTS_VAULT = "wasiyyah_debts_vault"
    const val JUMUAH_MASTER = "jumuah_master"
    const val ADAPTIVE_KHATM_CATCHUP = "adaptive_khatm_catchup"
    const val TAWBAH_HABIT_SHIELD = "tawbah_habit_shield"
    const val BLESSED_HOME_FAMILY = "blessed_home_family"
    const val JANAIZ_COMPANION = "janaiz_companion"
    const val RIGHTS_LEDGER = "rights_ledger"
    const val HALAL_COMPASS = "halal_compass"
    const val TADABBUR_LAB = "tadabbur_lab"
    const val ELDERLY_CARE = "elderly_care"
    const val FORGOTTEN_SUNNAH = "forgotten_sunnah"
    const val SACRED_SEASONS = "sacred_seasons"
    const val LAYLAT_AL_QADR = "laylat_al_qadr"
    const val TONGUE_GUARD = "tongue_guard"
    const val LIVE_DICTATION_HIFZ = "live_dictation_hifz"
    const val WHITE_DAYS_EVE_PLANNER = "white_days_eve_planner"
    const val CONTINUE_AYAH_EXAM = "continue_ayah_exam"
    const val QURAN_SHADOWING = "quran_shadowing"
    const val MUTASHABIHAT_RADAR = "mutashabihat_radar"
    const val HUFFAZ_CHALLENGE = "huffaz_challenge"
    const val HIFZ_HEATMAP = "hifz_heatmap"
    const val ADHKAR_FLOW = "adhkar_flow"
    const val ASTRONOMICAL_OBSERVATORY = "astronomical_observatory"
    const val FAJR_WAKE_LADDER = "fajr_wake_ladder"
    const val BLIND_QIBLA_SONAR = "blind_qibla_sonar"
    const val EYES_CLOSED_TASBIH = "eyes_closed_tasbih"
    const val SANCTUARY_MIXER = "sanctuary_mixer"
    const val GHARIB_QURAN = "gharib_quran"
    const val SPIRITUAL_BALANCE_RADAR = "spiritual_balance_radar"
    const val DAILY_MICRO_QUIZ = "daily_micro_quiz"
    const val SKY_FLIGHT_QIBLA = "sky_flight_qibla"

    fun quranReader(
        surahNumber: Int,
        openLastRead: Boolean = false,
        targetPage: Int = -1,
        targetAyah: Int = -1
    ) = "quran_reader/$surahNumber?openLastRead=$openLastRead&targetPage=$targetPage&targetAyah=$targetAyah"
    fun adhkarDetail(categoryId: String) = "adhkar_detail/$categoryId"
    fun hifzAiTarget(surahNumber: Int, ayahNumber: Int) = "hifz_ai/$surahNumber/$ayahNumber"
}

private data class NavTabItem(
    val route: String,
    val labelAr: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    NavTabItem(NoorRoutes.HOME, "الرئيسية", "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTabItem(NoorRoutes.PRAYERS, "الصلاة", "Prayers", Icons.Rounded.Mosque, Icons.Outlined.Mosque, "nav_prayers"),
    NavTabItem(NoorRoutes.QURAN, "القرآن", "Quran", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_quran"),
    NavTabItem(NoorRoutes.ADHKAR, "الأذكار", "Adhkar", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_adhkar"),
    NavTabItem(NoorRoutes.TASBIH, "المسبحة", "Tasbih", Icons.Rounded.TouchApp, Icons.Outlined.TouchApp, "nav_tasbih")
)

@Composable
fun NoorAppShell(
    viewModel: NoorViewModel,
    adminViewModel: AdminViewModel,
    ecosystemViewModel: EcosystemViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NoorRoutes.HOME
    var showWelcomeTour by remember { mutableStateOf(!NoorTourPreferences.hasCompletedTour(context)) }
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val ecosystemStatus by ecosystemViewModel.statusMessage.collectAsStateWithLifecycle()
    val audioState by remember(viewModel) {
        viewModel.audioState
            .map { st ->
                st.copy(
                    currentPositionMs = 0L,
                    durationMs = 0L,
                    activeWordPosition = null
                )
            }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = AudioPlaybackState())
    val batchDownloadState by viewModel.audioBatchDownloadState.collectAsStateWithLifecycle()
    val resolvedRole by viewModel.resolvedAdminRole.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val pendingShortcut by viewModel.pendingShortcutRoute.collectAsStateWithLifecycle()
    val prayerDash by viewModel.prayerDashboard.collectAsStateWithLifecycle()

    LaunchedEffect(prayerDash.todaySchedule, prayerDash.gregorianCal.timeInMillis, prayerDash.nextPrayerInfo.nextPrayer) {
        com.example.ui.components.NoorSkyHarmonyStore.updateFromNextPrayer(prayerDash.nextPrayerInfo.nextPrayer)
    }

    LaunchedEffect(resolvedRole) {
        adminViewModel.syncAuthorizedRole(resolvedRole)
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(ecosystemStatus) {
        ecosystemStatus?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            ecosystemViewModel.clearStatusMessage()
        }
    }

    var isMushafFullScreen by remember { mutableStateOf(false) }
    var hideSystemBarsInReader by remember { mutableStateOf(false) }
    val isReaderRoute = currentRoute.startsWith("quran_reader")
    LaunchedEffect(currentRoute) {
        if (!isReaderRoute) {
            isMushafFullScreen = false
            hideSystemBarsInReader = false
        }
    }

    val topLevelRoutes = remember { bottomTabs.map { it.route }.toSet() }
    val isAdminCenter = currentRoute == NoorRoutes.ADMIN_CENTER
    val isReaderFullScreen = isMushafFullScreen && isReaderRoute
    val shouldHideSystemBars = hideSystemBarsInReader && isReaderRoute
    val showNavBar = currentRoute in topLevelRoutes && !isAdminCenter && !isReaderFullScreen
    val showMiniPlayer = audioState.hasActiveSession &&
        currentRoute != NoorRoutes.AUDIO_LIBRARY &&
        !isAdminCenter &&
        !isReaderFullScreen
    val showBottomDownloadBar = (batchDownloadState.isDownloading ||
        !batchDownloadState.lastCompletedSummaryAr.isNullOrBlank()) &&
        !isAdminCenter &&
        !isReaderFullScreen

    // Sync Android system bars with the Mushaf 1-tap overlay state:
    // hidden in distraction-free reading, visible behind dark translucent bars when overlay is open!
    val currentView = LocalView.current
    DisposableEffect(shouldHideSystemBars, currentView) {
        val window = currentView.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, currentView) }
        if (controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (shouldHideSystemBars) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (shouldHideSystemBars && controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    fun navigateToTab(route: String) {
        if (route == NoorRoutes.QURAN) {
            val poppedToIndex = navController.popBackStack(NoorRoutes.QURAN, inclusive = false)
            if (!poppedToIndex) {
                navController.navigate(NoorRoutes.QURAN) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = false
                }
            }
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Handle Android App Shortcuts, Notification taps, and Home Screen Widget deep-links
    LaunchedEffect(pendingShortcut) {
        val target = pendingShortcut ?: return@LaunchedEffect
        viewModel.consumeShortcutRoute()
        when (target) {
            NoorShortcutManager.TARGET_QURAN -> navigateToTab(NoorRoutes.QURAN)
            NoorShortcutManager.TARGET_RESUME_READING -> {
                navController.navigate(NoorRoutes.quranReader(prefs.lastReadSurah.coerceIn(1, 114), openLastRead = true)) {
                    launchSingleTop = true
                }
            }
            NoorShortcutManager.TARGET_START_LISTENING -> {
                if (!audioState.isPlaying) {
                    viewModel.playFullSurahWithReciter(prefs.lastReadSurah.coerceIn(1, 114), prefs.quranReciter)
                }
                navController.navigate(NoorRoutes.AUDIO_LIBRARY) { launchSingleTop = true }
            }
            NoorShortcutManager.TARGET_AUDIO_LIBRARY -> {
                navController.navigate(NoorRoutes.AUDIO_LIBRARY) { launchSingleTop = true }
            }
            NoorShortcutManager.TARGET_PRAYER_TIMES -> navigateToTab(NoorRoutes.PRAYERS)
            NoorShortcutManager.TARGET_QIBLA -> {
                navController.navigate(NoorRoutes.QIBLA) { launchSingleTop = true }
            }
            NoorShortcutManager.TARGET_ADHAN_SETTINGS -> {
                navController.navigate(NoorRoutes.ADHAN_SETTINGS) { launchSingleTop = true }
            }
            NoorShortcutManager.TARGET_ADHKAR -> navigateToTab(NoorRoutes.ADHKAR)
            NoorShortcutManager.TARGET_TASBIH -> navigateToTab(NoorRoutes.TASBIH)
        }
    }

    IslamicGeometricBackground(pauseAnimation = isReaderFullScreen || isReaderRoute) {
        NoorTouchLightOverlay(enabled = !isReaderFullScreen && !isReaderRoute) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && showNavBar) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        containerColor = noorColors.glassSurfaceStrong
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = L10n.pick(lang, tab.labelAr, tab.labelEn)
                                    )
                                },
                                label = { Text(L10n.pick(lang, tab.labelAr, tab.labelEn)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets = if (isReaderFullScreen) {
                        WindowInsets(0, 0, 0, 0)
                    } else {
                        WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    },
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!isReaderFullScreen && (showBottomDownloadBar || showMiniPlayer || (!useRail && showNavBar))) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                            ) {
                                if (showBottomDownloadBar) {
                                    FloatingAudioDownloadBottomBar(
                                        state = batchDownloadState,
                                        onStop = { viewModel.cancelAudioBatchDownload() },
                                        onDismiss = { viewModel.dismissAudioBatchNotice() }
                                    )
                                }
                                if (showMiniPlayer) {
                                    FloatingAudioMiniPlayer(
                                        audioState = audioState,
                                        onOpenPlayer = { navController.navigate(NoorRoutes.AUDIO_LIBRARY) },
                                        onTogglePlayPause = { viewModel.toggleAudioPauseResume() },
                                        onNext = { viewModel.playNextAudio() },
                                        onStop = { viewModel.stopQuranAudio() }
                                    )
                                }
                                if (!useRail && showNavBar) {
                                    val skyPhase by com.example.ui.components.NoorSkyHarmonyStore.phase.collectAsStateWithLifecycle()
                                    val liveWeatherSnap by com.example.data.weather.LiveWeatherRepository.state.collectAsStateWithLifecycle()
                                    val isPrayerImminent = prayerDash.nextPrayerInfo.remainingMillis in 1L..(15L * 60_000L)
                                    val dockTabs = remember(lang) {
                                        bottomTabs.map { tab ->
                                            Ios27DockTabItem(
                                                route = tab.route,
                                                label = L10n.pick(lang, tab.labelAr, tab.labelEn),
                                                selectedIcon = tab.selectedIcon,
                                                unselectedIcon = tab.unselectedIcon,
                                                testTag = tab.testTag
                                            )
                                        }
                                    }
                                    Ios27LiquidGlassBottomDock(
                                        tabs = dockTabs,
                                        selectedRoute = currentRoute,
                                        onSelectTab = { tab -> navigateToTab(tab.route) },
                                        ambientSkyPhase = skyPhase,
                                        weatherCondition = liveWeatherSnap.condition,
                                        isPrayerImminent = isPrayerImminent
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = if (isReaderFullScreen) 0.dp else innerPadding.calculateTopPadding())
                            .clipToBounds()
                    ) {
                        val effects3dTransitions = LocalNoorVisualSettings.current.effects3dTransitionsEnabled
                        LaunchedEffect(context) { NoorLuxuryDesignStore.ensureLoaded(context) }
                        val luxuryNavFx by NoorLuxuryDesignStore.state.collectAsStateWithLifecycle()
                        val silkMushafFx = luxuryNavFx.silkMushafTransitionEnabled
                        val silkyEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
                        val tabRoutes = remember { bottomTabs.map { it.route }.toSet() }
                        NavHost(
                            navController = navController,
                            startDestination = NoorRoutes.HOME,
                            enterTransition = {
                                val isTabSwitch = initialState.destination.route in tabRoutes &&
                                    targetState.destination.route in tabRoutes
                                if (silkMushafFx) {
                                    slideInHorizontally(
                                        initialOffsetX = { fullWidth -> (fullWidth * 0.42f).toInt() },
                                        animationSpec = tween(420, easing = silkyEase)
                                    ) + scaleIn(
                                        initialScale = 0.88f,
                                        animationSpec = tween(420, easing = silkyEase)
                                    ) + fadeIn(animationSpec = tween(320, easing = silkyEase))
                                } else if (isTabSwitch) {
                                    fadeIn(animationSpec = tween(260, easing = silkyEase)) +
                                        scaleIn(initialScale = 0.965f, animationSpec = tween(300, easing = silkyEase)) +
                                        slideInVertically(initialOffsetY = { it / 28 }, animationSpec = tween(300, easing = silkyEase))
                                } else if (effects3dTransitions) {
                                    slideInHorizontally(
                                        initialOffsetX = { fullWidth -> (fullWidth * 0.28f).toInt() },
                                        animationSpec = tween(360, easing = silkyEase)
                                    ) + scaleIn(
                                        initialScale = 0.92f,
                                        animationSpec = tween(360, easing = silkyEase)
                                    ) + fadeIn(animationSpec = tween(280, easing = silkyEase))
                                } else {
                                    fadeIn(animationSpec = tween(180, easing = silkyEase))
                                }
                            },
                            exitTransition = {
                                val isTabSwitch = initialState.destination.route in tabRoutes &&
                                    targetState.destination.route in tabRoutes
                                if (silkMushafFx) {
                                    slideOutHorizontally(
                                        targetOffsetX = { fullWidth -> -(fullWidth * 0.26f).toInt() },
                                        animationSpec = tween(380, easing = silkyEase)
                                    ) + scaleOut(
                                        targetScale = 0.90f,
                                        animationSpec = tween(380, easing = silkyEase)
                                    ) + fadeOut(animationSpec = tween(260, easing = silkyEase))
                                } else if (isTabSwitch) {
                                    fadeOut(animationSpec = tween(180, easing = silkyEase)) +
                                        scaleOut(targetScale = 0.975f, animationSpec = tween(200, easing = silkyEase))
                                } else if (effects3dTransitions) {
                                    slideOutHorizontally(
                                        targetOffsetX = { fullWidth -> -(fullWidth * 0.14f).toInt() },
                                        animationSpec = tween(320, easing = silkyEase)
                                    ) + scaleOut(
                                        targetScale = 0.94f,
                                        animationSpec = tween(320, easing = silkyEase)
                                    ) + fadeOut(animationSpec = tween(220, easing = silkyEase))
                                } else {
                                    fadeOut(animationSpec = tween(140))
                                }
                            },
                            popEnterTransition = {
                                if (silkMushafFx) {
                                    slideInHorizontally(
                                        initialOffsetX = { fullWidth -> -(fullWidth * 0.26f).toInt() },
                                        animationSpec = tween(400, easing = silkyEase)
                                    ) + scaleIn(
                                        initialScale = 0.90f,
                                        animationSpec = tween(400, easing = silkyEase)
                                    ) + fadeIn(animationSpec = tween(300, easing = silkyEase))
                                } else if (effects3dTransitions) {
                                    slideInHorizontally(
                                        initialOffsetX = { fullWidth -> -(fullWidth * 0.14f).toInt() },
                                        animationSpec = tween(340, easing = silkyEase)
                                    ) + scaleIn(
                                        initialScale = 0.94f,
                                        animationSpec = tween(340, easing = silkyEase)
                                    ) + fadeIn(animationSpec = tween(260, easing = silkyEase))
                                } else {
                                    fadeIn(animationSpec = tween(180, easing = silkyEase))
                                }
                            },
                            popExitTransition = {
                                if (silkMushafFx) {
                                    slideOutHorizontally(
                                        targetOffsetX = { fullWidth -> (fullWidth * 0.42f).toInt() },
                                        animationSpec = tween(360, easing = silkyEase)
                                    ) + scaleOut(
                                        targetScale = 0.88f,
                                        animationSpec = tween(360, easing = silkyEase)
                                    ) + fadeOut(animationSpec = tween(240, easing = silkyEase))
                                } else if (effects3dTransitions) {
                                    slideOutHorizontally(
                                        targetOffsetX = { fullWidth -> (fullWidth * 0.28f).toInt() },
                                        animationSpec = tween(300, easing = silkyEase)
                                    ) + scaleOut(
                                        targetScale = 0.92f,
                                        animationSpec = tween(300, easing = silkyEase)
                                    ) + fadeOut(animationSpec = tween(210, easing = silkyEase))
                                } else {
                                    fadeOut(animationSpec = tween(140))
                                }
                            }
                        ) {
                            composable(NoorRoutes.HOME) {
                                HomeScreen(
                                    viewModel = viewModel,
                                    onOpenPrayers = { navigateToTab(NoorRoutes.PRAYERS) },
                                    onOpenQibla = { navController.navigate(NoorRoutes.QIBLA) },
                                    onOpenAdhkar = { navigateToTab(NoorRoutes.ADHKAR) },
                                    onOpenMorningAdhkar = { navController.navigate(NoorRoutes.MORNING_ADHKAR) },
                                    onOpenEveningAdhkar = { navController.navigate(NoorRoutes.EVENING_ADHKAR) },
                                    onOpenAdhkarCategory = { catId ->
                                        when (catId) {
                                            "morning" -> navController.navigate(NoorRoutes.MORNING_ADHKAR)
                                            "evening" -> navController.navigate(NoorRoutes.EVENING_ADHKAR)
                                            else -> navController.navigate(NoorRoutes.adhkarDetail(catId))
                                        }
                                    },
                                    onOpenTasbih = { navigateToTab(NoorRoutes.TASBIH) },
                                    onOpenQuran = { navigateToTab(NoorRoutes.QURAN) },
                                    onOpenSurah = { surah ->
                                        navController.navigate(NoorRoutes.quranReader(surah.coerceIn(1, 114), openLastRead = false)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenAudioLibrary = { navController.navigate(NoorRoutes.AUDIO_LIBRARY) },
                                    onOpenMosques = { navController.navigate(NoorRoutes.MOSQUES) },
                                    onOpenCalendar = { navController.navigate(NoorRoutes.CALENDAR) },
                                    onOpenLaylatAlQadr = { navController.navigate(NoorRoutes.LAYLAT_AL_QADR) },
                                    onOpenStats = { navController.navigate(NoorRoutes.STATS) },
                                    onOpenSettings = { navController.navigate(NoorRoutes.SETTINGS) },
                                    onOpenFounderProfile = { navController.navigate(NoorRoutes.FOUNDER_PROFILE) },
                                    onOpenSupport = { navController.navigate(NoorRoutes.CONTACT_SUPPORT) },
                                    onOpenNotifications = { navController.navigate(NoorRoutes.NOTIFICATIONS) },
                                    onOpenAdminCenter = { navController.navigate(NoorRoutes.ADMIN_CENTER) },
                                    onOpenEcosystemHub = { navController.navigate(NoorRoutes.ECOSYSTEM_HUB) },
                                    onOpenHalaqat = { navController.navigate(NoorRoutes.HALAQAT) },
                                    onOpenHifzAi = { navController.navigate(NoorRoutes.HIFZ_AI) },
                                    onOpenLocalAi = { navController.navigate(NoorRoutes.LOCAL_AI) },
                                    onOpenLibrary = { navController.navigate(NoorRoutes.LIBRARY) },
                                    onOpenKhatm = { navController.navigate(NoorRoutes.KHATM) },
                                    onOpenVideos = { navController.navigate(NoorRoutes.VIDEOS) },
                                    onOpenOfflineAdmin = { navController.navigate(NoorRoutes.OFFLINE_ADMIN) },
                                    onOpenZakat = { navController.navigate(NoorRoutes.ZAKAT) },
                                    onOpenAsmaUlHusna = { navController.navigate(NoorRoutes.ASMA_UL_HUSNA) },
                                    onOpenWorshipGuides = { navController.navigate(NoorRoutes.WORSHIP_GUIDES) },
                                    onOpenQadaTracker = { navController.navigate(NoorRoutes.QADA_TRACKER) },
                                    onOpenMirath = { navController.navigate(NoorRoutes.MIRATH) },
                                    onOpenCardDesigner = { navController.navigate(NoorRoutes.CARD_DESIGNER) },
                                    onOpenHaramainLive = { navController.navigate(NoorRoutes.HARAMAIN_LIVE) },
                                    onOpenGlobalQuranSearch = { navController.navigate(NoorRoutes.GLOBAL_QURAN_SEARCH) },
                                    onOpenLiveHadith = { navController.navigate(NoorRoutes.LIVE_HADITH) },
                                    onOpenQuranIrabSarf = { navController.navigate(NoorRoutes.QURAN_IRAB_SARF) },
                                    onOpenCrescentObservatory = { navController.navigate(NoorRoutes.CRESCENT_OBSERVATORY) },
                                    onOpenGlobalUmmahPulse = { navController.navigate(NoorRoutes.GLOBAL_UMMAH_PULSE) },
                                    onOpenMutashabihat = { navController.navigate(NoorRoutes.QURAN_MUTASHABIHAT) },
                                    onOpenSeerahAtlas = { navController.navigate(NoorRoutes.SEERAH_ATLAS) },
                                    onOpenQuranUniverse = { navController.navigate(NoorRoutes.QURAN_UNIVERSE) },
                                    onOpenCosmicGlobe = { navController.navigate(NoorRoutes.COSMIC_QIBLA_GLOBE) },
                                    onOpenSoulRemedy = { navController.navigate(NoorRoutes.QURAN_SOUL_REMEDY) },
                                    onOpenMiraclesProphets = { navController.navigate(NoorRoutes.QURAN_MIRACLES_PROPHETS) },
                                    onOpenCalligraphyStudio = { navController.navigate(NoorRoutes.QURAN_CALLIGRAPHY_STUDIO) },
                                    onOpenSanctuaryAudio = { navController.navigate(NoorRoutes.ISLAMIC_SANCTUARY_AUDIO) },
                                    onOpenAstrolabe = { navController.navigate(NoorRoutes.ISLAMIC_ASTROLABE) },
                                    onOpenMakharijLab = { navController.navigate(NoorRoutes.TAJWEED_MAKHARIJ_LAB) },
                                    onOpenMuhasabah = { navController.navigate(NoorRoutes.SPIRITUAL_MUHASABAH) },
                                    onOpenAsbabAlNuzul = { navController.navigate(NoorRoutes.ASBAB_AL_NUZUL) },
                                    onOpenVoiceAnalyzer = { navController.navigate(NoorRoutes.TAJWEED_VOICE_ANALYZER) },
                                    onOpenMaqamatAcademy = { navController.navigate(NoorRoutes.QURAN_MAQAMAT_ACADEMY) },
                                    onOpenSanadChain = { navController.navigate(NoorRoutes.QURAN_SANAD_CHAIN) },
                                    onOpenSacredMeeqat = { navController.navigate(NoorRoutes.SACRED_TIME_MEEQAT) },
                                    onOpenHifzSm2 = { navController.navigate(NoorRoutes.HIFZ_SM2_FLASHCARDS) },
                                    onOpenPropheticSundial = { navController.navigate(NoorRoutes.PROPHETIC_SUNDIAL) },
                                    onOpenYasserIraqiMaqam = { navController.navigate(NoorRoutes.YASSER_IRAQI_MAQAM) },
                                    onOpenWaqfLab = { navController.navigate(NoorRoutes.QURAN_WAQF_LAB) },
                                    onOpenLunarObservatory = { navController.navigate(NoorRoutes.LUNAR_ECLIPSE_OBSERVATORY) },
                                    onOpenQuiz = { navController.navigate(NoorRoutes.QUIZ) },
                                    onOpenAppGuide = { navController.navigate(NoorRoutes.APP_GUIDE) },
                                    onOpenCertificatesStudio = { navController.navigate(NoorRoutes.CERTIFICATES_STUDIO) },
                                    onOpenSunnahReminders = { navController.navigate(NoorRoutes.SUNNAH_REMINDERS) },
                                    onOpenShareInvite = { navController.navigate(NoorRoutes.SHARE_INVITE) },
                                    onOpenSharedKhatm = { navController.navigate(NoorRoutes.SHARED_KHATM_ROOM) },
                                    onOpenSpiritualWrapped = { navController.navigate(NoorRoutes.SPIRITUAL_WRAPPED) },
                                    onOpenLockScreenCalligraphy = { navController.navigate(NoorRoutes.LOCKSCREEN_CALLIGRAPHY) },
                                    onOpenKhushuMode = { navController.navigate(NoorRoutes.KHUSHU_MODE) }
                                )
                            }
                            composable(NoorRoutes.PRAYERS) {
                                PrayerTimesScreen(
                                    viewModel = viewModel,
                                    onOpenQibla = { navController.navigate(NoorRoutes.QIBLA) },
                                    onOpenMosques = { navController.navigate(NoorRoutes.MOSQUES) },
                                    onOpenAstronomicalObservatory = { navController.navigate(NoorRoutes.ASTRONOMICAL_OBSERVATORY) },
                                    onOpenFajrWakeLadder = { navController.navigate(NoorRoutes.FAJR_WAKE_LADDER) }
                                )
                            }
                            composable(NoorRoutes.QURAN) {
                                QuranScreen(
                                    viewModel = viewModel,
                                    onOpenSurah = { surah ->
                                        viewModel.setQuranDisplayMode(com.example.domain.model.QuranDisplayMode.MUSHAF)
                                        navController.navigate(NoorRoutes.quranReader(surah.coerceIn(1, 114), openLastRead = false)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenPageAt = { surah, page, ayah ->
                                        viewModel.setQuranDisplayMode(com.example.domain.model.QuranDisplayMode.MUSHAF)
                                        navController.navigate(
                                            NoorRoutes.quranReader(
                                                surahNumber = surah.coerceIn(1, 114),
                                                openLastRead = false,
                                                targetPage = if (page in 1..604) page else -1,
                                                targetAyah = if (ayah > 0) ayah else -1
                                            )
                                        ) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenLastReadPage = {
                                        val savedPage = prefs.lastReadPage.coerceIn(1, 604)
                                        val pageMeta = com.example.data.local.catalog.MadinahMushafPageCatalog.pageMeta(savedPage)
                                        viewModel.setQuranDisplayMode(com.example.domain.model.QuranDisplayMode.MUSHAF)
                                        navController.navigate(
                                            NoorRoutes.quranReader(pageMeta.primarySurahNumber, openLastRead = true)
                                        ) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenAudioLibrary = { navController.navigate(NoorRoutes.AUDIO_LIBRARY) { launchSingleTop = true } },
                                    onBack = null,
                                    onOpenHifzAi = { navController.navigate(NoorRoutes.HIFZ_AI) },
                                    onOpenTafseer = { navController.navigate(NoorRoutes.TAFSEER_EXPLORER) },
                                    onOpenTajweed = { navController.navigate(NoorRoutes.TAJWEED) },
                                    onOpenKhatm = { navController.navigate(NoorRoutes.KHATM) },
                                    onOpenGlobalQuranSearch = { navController.navigate(NoorRoutes.GLOBAL_QURAN_SEARCH) },
                                    onOpenMakharijLab = { navController.navigate(NoorRoutes.TAJWEED_MAKHARIJ_LAB) },
                                    onOpenVoiceAnalyzer = { navController.navigate(NoorRoutes.TAJWEED_VOICE_ANALYZER) },
                                    onOpenAsbabAlNuzul = { navController.navigate(NoorRoutes.ASBAB_AL_NUZUL) },
                                    onOpenMutashabihat = { navController.navigate(NoorRoutes.QURAN_MUTASHABIHAT) },
                                    onOpenQuranIrabSarf = { navController.navigate(NoorRoutes.QURAN_IRAB_SARF) },
                                    onOpenWaqfLab = { navController.navigate(NoorRoutes.QURAN_WAQF_LAB) },
                                    onOpenQuranUniverse = { navController.navigate(NoorRoutes.QURAN_UNIVERSE) },
                                    onOpenMaqamatAcademy = { navController.navigate(NoorRoutes.QURAN_MAQAMAT_ACADEMY) },
                                    onOpenSanadChain = { navController.navigate(NoorRoutes.QURAN_SANAD_CHAIN) },
                                    onOpenHifzSm2 = { navController.navigate(NoorRoutes.HIFZ_SM2_FLASHCARDS) },
                                    onOpenSharedKhatm = { navController.navigate(NoorRoutes.SHARED_KHATM_ROOM) },
                                    onOpenMiraclesProphets = { navController.navigate(NoorRoutes.QURAN_MIRACLES_PROPHETS) },
                                    onOpenSoulRemedy = { navController.navigate(NoorRoutes.QURAN_SOUL_REMEDY) },
                                    onOpenCardDesigner = { navController.navigate(NoorRoutes.CARD_DESIGNER) },
                                    onOpenYasserIraqiMaqam = { navController.navigate(NoorRoutes.YASSER_IRAQI_MAQAM) },
                                    onOpenCalligraphyStudio = { navController.navigate(NoorRoutes.QURAN_CALLIGRAPHY_STUDIO) },
                                    onOpenTopics = { navController.navigate(NoorRoutes.QURAN_TOPICS) { launchSingleTop = true } },
                                    onOpenCarNightMode = { navController.navigate(NoorRoutes.CAR_NIGHT_LISTENING) { launchSingleTop = true } },
                                    onOpenGharibQuran = { navController.navigate(NoorRoutes.GHARIB_QURAN) }
                                )
                            }
                            composable(NoorRoutes.QURAN_INDEX) {
                                QuranScreen(
                                    viewModel = viewModel,
                                    onOpenSurah = { surah ->
                                        viewModel.setQuranDisplayMode(com.example.domain.model.QuranDisplayMode.MUSHAF)
                                        navController.navigate(NoorRoutes.quranReader(surah.coerceIn(1, 114), openLastRead = false)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenPageAt = { surah, page, ayah ->
                                        viewModel.setQuranDisplayMode(com.example.domain.model.QuranDisplayMode.MUSHAF)
                                        navController.navigate(
                                            NoorRoutes.quranReader(
                                                surahNumber = surah.coerceIn(1, 114),
                                                openLastRead = false,
                                                targetPage = if (page in 1..604) page else -1,
                                                targetAyah = if (ayah > 0) ayah else -1
                                            )
                                        ) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenLastReadPage = {
                                        val savedPage = prefs.lastReadPage.coerceIn(1, 604)
                                        val pageMeta = com.example.data.local.catalog.MadinahMushafPageCatalog.pageMeta(savedPage)
                                        viewModel.setQuranDisplayMode(com.example.domain.model.QuranDisplayMode.MUSHAF)
                                        navController.navigate(
                                            NoorRoutes.quranReader(pageMeta.primarySurahNumber, openLastRead = true)
                                        ) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenAudioLibrary = { navController.navigate(NoorRoutes.AUDIO_LIBRARY) { launchSingleTop = true } },
                                    onBack = { navController.popBackStack() },
                                    onOpenHifzAi = { navController.navigate(NoorRoutes.HIFZ_AI) },
                                    onOpenTafseer = { navController.navigate(NoorRoutes.TAFSEER_EXPLORER) },
                                    onOpenTajweed = { navController.navigate(NoorRoutes.TAJWEED) },
                                    onOpenKhatm = { navController.navigate(NoorRoutes.KHATM) },
                                    onOpenGlobalQuranSearch = { navController.navigate(NoorRoutes.GLOBAL_QURAN_SEARCH) },
                                    onOpenMakharijLab = { navController.navigate(NoorRoutes.TAJWEED_MAKHARIJ_LAB) },
                                    onOpenVoiceAnalyzer = { navController.navigate(NoorRoutes.TAJWEED_VOICE_ANALYZER) },
                                    onOpenAsbabAlNuzul = { navController.navigate(NoorRoutes.ASBAB_AL_NUZUL) },
                                    onOpenMutashabihat = { navController.navigate(NoorRoutes.QURAN_MUTASHABIHAT) },
                                    onOpenQuranIrabSarf = { navController.navigate(NoorRoutes.QURAN_IRAB_SARF) },
                                    onOpenWaqfLab = { navController.navigate(NoorRoutes.QURAN_WAQF_LAB) },
                                    onOpenQuranUniverse = { navController.navigate(NoorRoutes.QURAN_UNIVERSE) },
                                    onOpenMaqamatAcademy = { navController.navigate(NoorRoutes.QURAN_MAQAMAT_ACADEMY) },
                                    onOpenSanadChain = { navController.navigate(NoorRoutes.QURAN_SANAD_CHAIN) },
                                    onOpenHifzSm2 = { navController.navigate(NoorRoutes.HIFZ_SM2_FLASHCARDS) },
                                    onOpenSharedKhatm = { navController.navigate(NoorRoutes.SHARED_KHATM_ROOM) },
                                    onOpenMiraclesProphets = { navController.navigate(NoorRoutes.QURAN_MIRACLES_PROPHETS) },
                                    onOpenSoulRemedy = { navController.navigate(NoorRoutes.QURAN_SOUL_REMEDY) },
                                    onOpenCardDesigner = { navController.navigate(NoorRoutes.CARD_DESIGNER) },
                                    onOpenYasserIraqiMaqam = { navController.navigate(NoorRoutes.YASSER_IRAQI_MAQAM) },
                                    onOpenCalligraphyStudio = { navController.navigate(NoorRoutes.QURAN_CALLIGRAPHY_STUDIO) },
                                    onOpenTopics = { navController.navigate(NoorRoutes.QURAN_TOPICS) { launchSingleTop = true } },
                                    onOpenCarNightMode = { navController.navigate(NoorRoutes.CAR_NIGHT_LISTENING) { launchSingleTop = true } },
                                    onOpenGharibQuran = { navController.navigate(NoorRoutes.GHARIB_QURAN) }
                                )
                            }
                            composable(
                                route = NoorRoutes.QURAN_READER,
                                arguments = listOf(
                                    navArgument("surahNumber") { type = NavType.IntType },
                                    navArgument("openLastRead") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    },
                                    navArgument("targetPage") {
                                        type = NavType.IntType
                                        defaultValue = -1
                                    },
                                    navArgument("targetAyah") {
                                        type = NavType.IntType
                                        defaultValue = -1
                                    }
                                )
                            ) { entry ->
                                val surahNum = entry.arguments?.getInt("surahNumber") ?: 1
                                val openLastRead = entry.arguments?.getBoolean("openLastRead") ?: false
                                val targetPage = entry.arguments?.getInt("targetPage") ?: -1
                                val targetAyah = entry.arguments?.getInt("targetAyah") ?: -1
                                QuranReaderScreen(
                                    surahNumber = surahNum,
                                    viewModel = viewModel,
                                    onBack = {
                                        if (!navController.popBackStack()) {
                                            navigateToTab(NoorRoutes.QURAN)
                                        }
                                    },
                                    onNavigateToSurah = { nextSurah ->
                                        navController.navigate(NoorRoutes.quranReader(nextSurah.coerceIn(1, 114))) {
                                            popUpTo(NoorRoutes.QURAN_READER) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenInMemorization = { targetSurah, targetAyahHifz ->
                                        navController.navigate(NoorRoutes.hifzAiTarget(targetSurah, targetAyahHifz))
                                    },
                                    ecosystemViewModel = ecosystemViewModel,
                                    onFullScreenChanged = { isMushafFullScreen = it },
                                    onSystemBarsHiddenChanged = { hideSystemBarsInReader = it },
                                    openAtLastReadPage = openLastRead,
                                    targetPage = targetPage,
                                    targetAyah = targetAyah,
                                    showBackButton = true,
                                    onOpenSurahIndex = {
                                        if (!navController.popBackStack()) {
                                            navigateToTab(NoorRoutes.QURAN)
                                        }
                                    },
                                    onOpenCarNightMode = {
                                        navController.navigate(NoorRoutes.CAR_NIGHT_LISTENING) { launchSingleTop = true }
                                    }
                                )
                            }
                            composable(NoorRoutes.CAR_NIGHT_LISTENING) {
                                com.example.ui.screens.CarNightListeningScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.QURAN_TOPICS) {
                                com.example.ui.screens.QuranTopicsScreen(
                                    viewModel = viewModel,
                                    onOpenInMushaf = { sNum, aNum ->
                                        viewModel.saveLastRead(sNum, aNum)
                                        viewModel.setQuranDisplayMode(com.example.domain.model.QuranDisplayMode.MUSHAF)
                                        navController.navigate(NoorRoutes.quranReader(sNum.coerceIn(1, 114), openLastRead = false)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.ADHKAR) {
                                AdhkarScreen(
                                    viewModel = viewModel,
                                    onOpenCategory = { catId ->
                                        when (catId) {
                                            "morning" -> navController.navigate(NoorRoutes.MORNING_ADHKAR)
                                            "evening" -> navController.navigate(NoorRoutes.EVENING_ADHKAR)
                                            else -> navController.navigate(NoorRoutes.adhkarDetail(catId))
                                        }
                                    },
                                    onOpenSunnahFast = { navController.navigate(NoorRoutes.SUNNAH_FAST_PLANNER) },
                                    onOpenRuqyah = { navController.navigate(NoorRoutes.RUQYAH_COMPANION) },
                                    onOpenCrisisCalm = { navController.navigate(NoorRoutes.CRISIS_CALM_KIT) },
                                    onOpenForgottenSunnah = { navController.navigate(NoorRoutes.FORGOTTEN_SUNNAH) },
                                    onOpenTongueGuard = { navController.navigate(NoorRoutes.TONGUE_GUARD) },
                                    onOpenWhiteDaysEve = { navController.navigate(NoorRoutes.WHITE_DAYS_EVE_PLANNER) },
                                    onOpenAdhkarFlow = { navController.navigate(NoorRoutes.ADHKAR_FLOW) }
                                )
                            }
                            composable(NoorRoutes.MORNING_ADHKAR) {
                                MorningAdhkarScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.EVENING_ADHKAR) {
                                EveningAdhkarScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = NoorRoutes.ADHKAR_DETAIL,
                                arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                            ) { entry ->
                                val catId = entry.arguments?.getString("categoryId") ?: "morning"
                                when (catId) {
                                    "morning" -> MorningAdhkarScreen(
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                    "evening" -> EveningAdhkarScreen(
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                    else -> AdhkarDetailScreen(
                                        categoryId = catId,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                            composable(NoorRoutes.TASBIH) {
                                TasbihScreen(
                                    viewModel = viewModel,
                                    onOpenEyesClosedTasbih = { navController.navigate(NoorRoutes.EYES_CLOSED_TASBIH) }
                                )
                            }
                            composable(NoorRoutes.QIBLA) {
                                QiblaScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenMosques = { navController.navigate(NoorRoutes.MOSQUES) },
                                    onOpenBlindQiblaSonar = { navController.navigate(NoorRoutes.BLIND_QIBLA_SONAR) }
                                )
                            }
                            composable(NoorRoutes.MOSQUES) {
                                MosqueFinderScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.AUDIO_LIBRARY) {
                                AudioLibraryScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenSanctuaryMixer = { navController.navigate(NoorRoutes.SANCTUARY_MIXER) }
                                )
                            }
                            composable(NoorRoutes.CALENDAR) {
                                HijriCalendarScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenLaylatAlQadr = { navController.navigate(NoorRoutes.LAYLAT_AL_QADR) }
                                )
                            }
                            composable(NoorRoutes.LAYLAT_AL_QADR) {
                                LaylatAlQadrScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.STATS) {
                                StatsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenSpiritualWrapped = { navController.navigate(NoorRoutes.SPIRITUAL_WRAPPED) },
                                    onOpenBalanceRadar = { navController.navigate(NoorRoutes.SPIRITUAL_BALANCE_RADAR) }
                                )
                            }
                            composable(NoorRoutes.FOUNDER_PROFILE) {
                                FounderProfileScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenSupport = { navController.navigate(NoorRoutes.CONTACT_SUPPORT) }
                                )
                            }
                            composable(NoorRoutes.CONTACT_SUPPORT) {
                                ContactSupportScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.NOTIFICATIONS) {
                                NotificationCenterScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.ADMIN_CENTER) {
                                AdminControlCenterScreen(
                                    adminViewModel = adminViewModel,
                                    resolvedRole = resolvedRole,
                                    onExitToApp = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.SETTINGS) {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenPrayers = {
                                        navController.popBackStack()
                                        navigateToTab(NoorRoutes.PRAYERS)
                                    },
                                    onOpenFounderProfile = { navController.navigate(NoorRoutes.FOUNDER_PROFILE) },
                                    onOpenSupport = { navController.navigate(NoorRoutes.CONTACT_SUPPORT) },
                                    onOpenNotifications = { navController.navigate(NoorRoutes.NOTIFICATIONS) },
                                    onOpenAdminCenter = { navController.navigate(NoorRoutes.ADMIN_CENTER) },
                                    onOpenAdhanSettings = { navController.navigate(NoorRoutes.ADHAN_SETTINGS) },
                                    onOpenOfflineAdmin = { navController.navigate(NoorRoutes.OFFLINE_ADMIN) },
                                    onOpenEcosystemHub = { navController.navigate(NoorRoutes.ECOSYSTEM_HUB) },
                                    onOpenAppGuide = { navController.navigate(NoorRoutes.APP_GUIDE) },
                                    onOpenCertificatesStudio = { navController.navigate(NoorRoutes.CERTIFICATES_STUDIO) },
                                    onOpenSunnahReminders = { navController.navigate(NoorRoutes.SUNNAH_REMINDERS) },
                                    onOpenShareInvite = { navController.navigate(NoorRoutes.SHARE_INVITE) },
                                    onOpenSharedKhatm = { navController.navigate(NoorRoutes.SHARED_KHATM_ROOM) },
                                    onOpenSpiritualWrapped = { navController.navigate(NoorRoutes.SPIRITUAL_WRAPPED) },
                                    onOpenLockScreenCalligraphy = { navController.navigate(NoorRoutes.LOCKSCREEN_CALLIGRAPHY) },
                                    onOpenKhushuMode = { navController.navigate(NoorRoutes.KHUSHU_MODE) }
                                )
                            }
                            composable(NoorRoutes.ADHAN_SETTINGS) {
                                AdhanSettingsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            // NOOR Complete Islamic Ecosystem Destinations
                            composable(NoorRoutes.ECOSYSTEM_HUB) {
                                val activeAdCards by viewModel.activeAdCards.collectAsStateWithLifecycle()
                                EcosystemHubScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenHalaqat = { navController.navigate(NoorRoutes.HALAQAT) },
                                    onOpenHifzAi = { navController.navigate(NoorRoutes.HIFZ_AI) },
                                    onOpenLocalAi = { navController.navigate(NoorRoutes.LOCAL_AI) },
                                    onOpenLibrary = { navController.navigate(NoorRoutes.LIBRARY) },
                                    onOpenTajweed = { navController.navigate(NoorRoutes.TAJWEED) },
                                    onOpenKids = { navController.navigate(NoorRoutes.KIDS) },
                                    onOpenVideos = { navController.navigate(NoorRoutes.VIDEOS) },
                                    onOpenKhatm = { navController.navigate(NoorRoutes.KHATM) },
                                    onOpenQuiz = { navController.navigate(NoorRoutes.QUIZ) },
                                    onOpenNotes = { navController.navigate(NoorRoutes.NOTES) },
                                    onOpenHadith = { navController.navigate(NoorRoutes.HADITH_LIB) },
                                    onOpenTafseer = { navController.navigate(NoorRoutes.TAFSEER_EXPLORER) },
                                    onOpenDuaa = { navController.navigate(NoorRoutes.DUAA) },
                                    onOpenRadio = { navController.navigate(NoorRoutes.RADIO) },
                                    onOpenOfflineAdmin = { navController.navigate(NoorRoutes.OFFLINE_ADMIN) },
                                    onOpenZakat = { navController.navigate(NoorRoutes.ZAKAT) },
                                    onOpenAsmaUlHusna = { navController.navigate(NoorRoutes.ASMA_UL_HUSNA) },
                                    onOpenWorshipGuides = { navController.navigate(NoorRoutes.WORSHIP_GUIDES) },
                                    onOpenQadaTracker = { navController.navigate(NoorRoutes.QADA_TRACKER) },
                                    onOpenMirath = { navController.navigate(NoorRoutes.MIRATH) },
                                    onOpenCardDesigner = { navController.navigate(NoorRoutes.CARD_DESIGNER) },
                                    onOpenHaramainLive = { navController.navigate(NoorRoutes.HARAMAIN_LIVE) },
                                    onOpenGlobalQuranSearch = { navController.navigate(NoorRoutes.GLOBAL_QURAN_SEARCH) },
                                    onOpenLiveHadith = { navController.navigate(NoorRoutes.LIVE_HADITH) },
                                    onOpenQuranIrabSarf = { navController.navigate(NoorRoutes.QURAN_IRAB_SARF) },
                                    onOpenCrescentObservatory = { navController.navigate(NoorRoutes.CRESCENT_OBSERVATORY) },
                                    onOpenGlobalUmmahPulse = { navController.navigate(NoorRoutes.GLOBAL_UMMAH_PULSE) },
                                    onOpenMutashabihat = { navController.navigate(NoorRoutes.QURAN_MUTASHABIHAT) },
                                    onOpenSeerahAtlas = { navController.navigate(NoorRoutes.SEERAH_ATLAS) },
                                    onOpenQuranUniverse = { navController.navigate(NoorRoutes.QURAN_UNIVERSE) },
                                    onOpenCosmicGlobe = { navController.navigate(NoorRoutes.COSMIC_QIBLA_GLOBE) },
                                    onOpenSoulRemedy = { navController.navigate(NoorRoutes.QURAN_SOUL_REMEDY) },
                                    onOpenMiraclesProphets = { navController.navigate(NoorRoutes.QURAN_MIRACLES_PROPHETS) },
                                    onOpenCalligraphyStudio = { navController.navigate(NoorRoutes.QURAN_CALLIGRAPHY_STUDIO) },
                                    onOpenSanctuaryAudio = { navController.navigate(NoorRoutes.ISLAMIC_SANCTUARY_AUDIO) },
                                    onOpenAstrolabe = { navController.navigate(NoorRoutes.ISLAMIC_ASTROLABE) },
                                    onOpenMakharijLab = { navController.navigate(NoorRoutes.TAJWEED_MAKHARIJ_LAB) },
                                    onOpenMuhasabah = { navController.navigate(NoorRoutes.SPIRITUAL_MUHASABAH) },
                                    onOpenAsbabAlNuzul = { navController.navigate(NoorRoutes.ASBAB_AL_NUZUL) },
                                    onOpenVoiceAnalyzer = { navController.navigate(NoorRoutes.TAJWEED_VOICE_ANALYZER) },
                                    onOpenMaqamatAcademy = { navController.navigate(NoorRoutes.QURAN_MAQAMAT_ACADEMY) },
                                    onOpenSanadChain = { navController.navigate(NoorRoutes.QURAN_SANAD_CHAIN) },
                                    onOpenSacredMeeqat = { navController.navigate(NoorRoutes.SACRED_TIME_MEEQAT) },
                                    onOpenHifzSm2 = { navController.navigate(NoorRoutes.HIFZ_SM2_FLASHCARDS) },
                                    onOpenPropheticSundial = { navController.navigate(NoorRoutes.PROPHETIC_SUNDIAL) },
                                    onOpenYasserIraqiMaqam = { navController.navigate(NoorRoutes.YASSER_IRAQI_MAQAM) },
                                    onOpenWaqfLab = { navController.navigate(NoorRoutes.QURAN_WAQF_LAB) },
                                    onOpenLunarObservatory = { navController.navigate(NoorRoutes.LUNAR_ECLIPSE_OBSERVATORY) },
                                    onOpenSkyFlightQibla = { navController.navigate(NoorRoutes.SKY_FLIGHT_QIBLA) },
                                    onOpenSharedKhatm = { navController.navigate(NoorRoutes.SHARED_KHATM_ROOM) },
                                    onOpenSpiritualWrapped = { navController.navigate(NoorRoutes.SPIRITUAL_WRAPPED) },
                                    onOpenLockScreenCalligraphy = { navController.navigate(NoorRoutes.LOCKSCREEN_CALLIGRAPHY) },
                                    onOpenUmrahCompanion = { navController.navigate(NoorRoutes.UMRAH_COMPANION) },
                                    onOpenTravelerFiqh = { navController.navigate(NoorRoutes.TRAVELER_FIQH) },
                                    onOpenRawatibCrown = { navController.navigate(NoorRoutes.RAWATIB_CROWN) },
                                    onOpenPersonalDuaVault = { navController.navigate(NoorRoutes.PERSONAL_DUA_VAULT) },
                                    onOpenSilatAlRahim = { navController.navigate(NoorRoutes.SILAT_AL_RAHIM) },
                                    onOpenIstikharaJournal = { navController.navigate(NoorRoutes.ISTIKHARA_JOURNAL) },
                                    onOpenSunnahFastPlanner = { navController.navigate(NoorRoutes.SUNNAH_FAST_PLANNER) },
                                    onOpenSecretSadaqah = { navController.navigate(NoorRoutes.SECRET_SADAQAH) },
                                    onOpenKhuffTimer = { navController.navigate(NoorRoutes.KHUFF_WUDU_TIMER) },
                                    onOpenRuqyah = { navController.navigate(NoorRoutes.RUQYAH_COMPANION) },
                                    onOpenCrisisCalm = { navController.navigate(NoorRoutes.CRISIS_CALM_KIT) },
                                    onOpenWasiyyahVault = { navController.navigate(NoorRoutes.WASIYYAH_DEBTS_VAULT) },
                                    onOpenJumuahMaster = { navController.navigate(NoorRoutes.JUMUAH_MASTER) },
                                    onOpenKhatmCatchup = { navController.navigate(NoorRoutes.ADAPTIVE_KHATM_CATCHUP) },
                                    onOpenTawbahShield = { navController.navigate(NoorRoutes.TAWBAH_HABIT_SHIELD) },
                                    onOpenBlessedHome = { navController.navigate(NoorRoutes.BLESSED_HOME_FAMILY) },
                                    onOpenJanaiz = { navController.navigate(NoorRoutes.JANAIZ_COMPANION) },
                                    onOpenRightsLedger = { navController.navigate(NoorRoutes.RIGHTS_LEDGER) },
                                    onOpenHalalCompass = { navController.navigate(NoorRoutes.HALAL_COMPASS) },
                                    onOpenTadabburLab = { navController.navigate(NoorRoutes.TADABBUR_LAB) },
                                    onOpenElderlyCare = { navController.navigate(NoorRoutes.ELDERLY_CARE) },
                                    onOpenForgottenSunnah = { navController.navigate(NoorRoutes.FORGOTTEN_SUNNAH) },
                                    onOpenSacredSeasons = { navController.navigate(NoorRoutes.SACRED_SEASONS) },
                                    onOpenTongueGuard = { navController.navigate(NoorRoutes.TONGUE_GUARD) },
                                    onOpenLiveDictation = { navController.navigate(NoorRoutes.LIVE_DICTATION_HIFZ) },
                                    onOpenWhiteDaysEve = { navController.navigate(NoorRoutes.WHITE_DAYS_EVE_PLANNER) },
                                    onOpenContinueAyahExam = { navController.navigate(NoorRoutes.CONTINUE_AYAH_EXAM) },
                                    onOpenShadowing = { navController.navigate(NoorRoutes.QURAN_SHADOWING) },
                                    onOpenMutashabihatRadar = { navController.navigate(NoorRoutes.MUTASHABIHAT_RADAR) },
                                    onOpenHuffazChallenge = { navController.navigate(NoorRoutes.HUFFAZ_CHALLENGE) },
                                    onOpenHifzHeatmap = { navController.navigate(NoorRoutes.HIFZ_HEATMAP) },
                                    onOpenAdhkarFlow = { navController.navigate(NoorRoutes.ADHKAR_FLOW) },
                                    onOpenAstronomicalObservatory = { navController.navigate(NoorRoutes.ASTRONOMICAL_OBSERVATORY) },
                                    onOpenFajrWakeLadder = { navController.navigate(NoorRoutes.FAJR_WAKE_LADDER) },
                                    onOpenBlindQiblaSonar = { navController.navigate(NoorRoutes.BLIND_QIBLA_SONAR) },
                                    onOpenEyesClosedTasbih = { navController.navigate(NoorRoutes.EYES_CLOSED_TASBIH) },
                                    onOpenSanctuaryMixer = { navController.navigate(NoorRoutes.SANCTUARY_MIXER) },
                                    onOpenGharibQuran = { navController.navigate(NoorRoutes.GHARIB_QURAN) },
                                    onOpenBalanceRadar = { navController.navigate(NoorRoutes.SPIRITUAL_BALANCE_RADAR) },
                                    onOpenDailyMicroQuiz = { navController.navigate(NoorRoutes.DAILY_MICRO_QUIZ) },
                                    activeAdCards = activeAdCards,
                                    onAdImpression = { viewModel.recordAdImpression(it) },
                                    onAdClick = { viewModel.recordAdClick(it) }
                                )
                            }
                            composable(NoorRoutes.HALAQAT) {
                                HalaqatScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.HIFZ_AI) {
                                val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
                                HifzAiScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    globalConfig = globalConfig,
                                    onOpenMushaf = { targetSurah ->
                                        navController.navigate(NoorRoutes.quranReader(targetSurah.coerceIn(1, 114)))
                                    },
                                    onOpenVisualMadinahHifz = { targetPage, primarySurah ->
                                        viewModel.setQuranDisplayMode(com.example.domain.model.QuranDisplayMode.MUSHAF)
                                        viewModel.requestOpenVisualMushafHifz(targetPage)
                                        navController.navigate(
                                            NoorRoutes.quranReader(primarySurah.coerceIn(1, 114), openLastRead = false)
                                        ) {
                                            launchSingleTop = true
                                        }
                                    },
                                    imageManager = viewModel.mushafPageImageManager,
                                    coordinateRepository = viewModel.mushafCoordinateRepository,
                                    loadPageVerses = { pageNum -> viewModel.loadVersesForMushafPage(pageNum) },
                                    readingTheme = prefs.quranReadingTheme,
                                    onSelectReadingTheme = { chosen -> viewModel.setQuranReadingTheme(chosen) },
                                    onOpenLiveDictation = { navController.navigate(NoorRoutes.LIVE_DICTATION_HIFZ) },
                                    onOpenContinueAyahExam = { navController.navigate(NoorRoutes.CONTINUE_AYAH_EXAM) },
                                    onOpenShadowing = { navController.navigate(NoorRoutes.QURAN_SHADOWING) },
                                    onOpenMutashabihatRadar = { navController.navigate(NoorRoutes.MUTASHABIHAT_RADAR) },
                                    onOpenHuffazChallenge = { navController.navigate(NoorRoutes.HUFFAZ_CHALLENGE) },
                                    onOpenHifzHeatmap = { navController.navigate(NoorRoutes.HIFZ_HEATMAP) }
                                )
                            }
                            composable(
                                route = NoorRoutes.HIFZ_AI_TARGET,
                                arguments = listOf(
                                    navArgument("surahNumber") { type = NavType.IntType },
                                    navArgument("ayahNumber") { type = NavType.IntType }
                                )
                            ) { entry ->
                                val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
                                val initSurah = entry.arguments?.getInt("surahNumber") ?: 1
                                val initAyah = entry.arguments?.getInt("ayahNumber") ?: 1
                                HifzAiScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    globalConfig = globalConfig,
                                    initialSurah = initSurah,
                                    initialAyah = initAyah,
                                    onOpenMushaf = { targetSurah ->
                                        navController.navigate(NoorRoutes.quranReader(targetSurah.coerceIn(1, 114)))
                                    },
                                    onOpenVisualMadinahHifz = { targetPage, primarySurah ->
                                        viewModel.setQuranDisplayMode(com.example.domain.model.QuranDisplayMode.MUSHAF)
                                        viewModel.requestOpenVisualMushafHifz(targetPage)
                                        navController.navigate(
                                            NoorRoutes.quranReader(primarySurah.coerceIn(1, 114), openLastRead = false)
                                        ) {
                                            launchSingleTop = true
                                        }
                                    },
                                    imageManager = viewModel.mushafPageImageManager,
                                    coordinateRepository = viewModel.mushafCoordinateRepository,
                                    loadPageVerses = { pageNum -> viewModel.loadVersesForMushafPage(pageNum) },
                                    readingTheme = prefs.quranReadingTheme,
                                    onSelectReadingTheme = { chosen -> viewModel.setQuranReadingTheme(chosen) },
                                    onOpenLiveDictation = { navController.navigate(NoorRoutes.LIVE_DICTATION_HIFZ) },
                                    onOpenContinueAyahExam = { navController.navigate(NoorRoutes.CONTINUE_AYAH_EXAM) },
                                    onOpenShadowing = { navController.navigate(NoorRoutes.QURAN_SHADOWING) },
                                    onOpenMutashabihatRadar = { navController.navigate(NoorRoutes.MUTASHABIHAT_RADAR) },
                                    onOpenHuffazChallenge = { navController.navigate(NoorRoutes.HUFFAZ_CHALLENGE) },
                                    onOpenHifzHeatmap = { navController.navigate(NoorRoutes.HIFZ_HEATMAP) }
                                )
                            }
                            composable(NoorRoutes.LOCAL_AI) {
                                NoorLocalAiScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.LIBRARY) {
                                IslamicLibraryScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.HADITH_LIB) {
                                IslamicLibraryScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    initialCategory = "HADITH"
                                )
                            }
                            composable(NoorRoutes.TAFSEER_EXPLORER) {
                                NoorTafseerExplorerScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.TAJWEED) {
                                TajweedScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.KIDS) {
                                NoorKidsScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { s -> navController.navigate(NoorRoutes.quranReader(s)) },
                                    onOpenKidsQuiz = { navController.navigate(NoorRoutes.KIDS_QUIZ) },
                                    onOpenCartoons = { navController.navigate(NoorRoutes.KIDS_VIDEOS) }
                                )
                            }
                            composable(NoorRoutes.VIDEOS) {
                                val authUser by viewModel.currentUser.collectAsStateWithLifecycle()
                                val userProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
                                val effectiveName = prefs.userName.ifBlank {
                                    userProfile?.displayName.orEmpty().ifBlank { authUser?.displayName.orEmpty() }
                                }
                                val effectiveAvatar = prefs.customAvatarUri.ifBlank {
                                    authUser?.photoUrl?.toString().orEmpty()
                                }
                                NoorVideosScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    currentUserName = effectiveName,
                                    currentUserAvatarUrl = effectiveAvatar
                                )
                            }
                            composable(NoorRoutes.KIDS_VIDEOS) {
                                val authUser by viewModel.currentUser.collectAsStateWithLifecycle()
                                val userProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
                                val effectiveName = prefs.userName.ifBlank {
                                    userProfile?.displayName.orEmpty().ifBlank { authUser?.displayName.orEmpty() }
                                }
                                val effectiveAvatar = prefs.customAvatarUri.ifBlank {
                                    authUser?.photoUrl?.toString().orEmpty()
                                }
                                NoorVideosScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    initialCategory = IslamicVideoCategory.ISLAMIC_CARTOONS,
                                    currentUserName = effectiveName,
                                    currentUserAvatarUrl = effectiveAvatar
                                )
                            }
                            composable(NoorRoutes.KHATM) {
                                val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
                                val authUser by viewModel.currentUser.collectAsStateWithLifecycle()
                                val currentPage = com.example.data.local.catalog.SurahCatalog.findSurah(prefs.lastReadSurah).startPage
                                val recipientName = prefs.userName.ifBlank { authUser?.displayName.orEmpty() }
                                KhatmAndWorshipScreen(
                                    viewModel = ecosystemViewModel,
                                    currentReaderPage = currentPage,
                                    onBack = { navController.popBackStack() },
                                    onOpenQuran = { navigateToTab(NoorRoutes.QURAN) },
                                    globalConfig = globalConfig,
                                    defaultRecipientName = recipientName
                                )
                            }
                            composable(NoorRoutes.QUIZ) {
                                val authUser by viewModel.currentUser.collectAsStateWithLifecycle()
                                val userProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
                                val effectiveName = prefs.userName.ifBlank {
                                    userProfile?.displayName.orEmpty().ifBlank { authUser?.displayName.orEmpty() }
                                }
                                NoorQuizScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    defaultContestantName = effectiveName,
                                    defaultCity = prefs.cityNameAr.ifBlank { prefs.cityNameEn }
                                )
                            }
                            composable(NoorRoutes.KIDS_QUIZ) {
                                NoorQuizScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    initialCategory = "KIDS"
                                )
                            }
                            composable(NoorRoutes.NOTES) {
                                NoorNotesScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { s -> navController.navigate(NoorRoutes.quranReader(s)) }
                                )
                            }
                            composable(NoorRoutes.DUAA) {
                                NoorDuaaScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.RADIO) {
                                NoorRadioScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.OFFLINE_ADMIN) {
                                OfflineSuperAdminScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.ZAKAT) {
                                NoorZakatScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.ASMA_UL_HUSNA) {
                                AsmaUlHusnaScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.WORSHIP_GUIDES) {
                                WorshipGuidesScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.QADA_TRACKER) {
                                QadaTrackerScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.UMRAH_COMPANION) {
                                UmrahTawafCompanionScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.TRAVELER_FIQH) {
                                TravelerFiqhScreen(prefs = prefs, onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.RAWATIB_CROWN) {
                                RawatibCrownScreen(
                                    prefs = prefs,
                                    todaySchedule = prayerDash.todaySchedule,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.PERSONAL_DUA_VAULT) {
                                PersonalDuaVaultScreen(
                                    prefs = prefs,
                                    todaySchedule = prayerDash.todaySchedule,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.SILAT_AL_RAHIM) {
                                SilatAlRahimScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.ISTIKHARA_JOURNAL) {
                                IstikharaJournalScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.SUNNAH_FAST_PLANNER) {
                                SunnahFastPlannerScreen(
                                    prefs = prefs,
                                    todaySchedule = prayerDash.todaySchedule,
                                    hijriToday = prayerDash.hijriToday,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.SECRET_SADAQAH) {
                                SecretSadaqahScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.KHUFF_WUDU_TIMER) {
                                KhuffWuduTimerScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.RUQYAH_COMPANION) {
                                RuqyahCompanionScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.CRISIS_CALM_KIT) {
                                CrisisCalmKitScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.WASIYYAH_DEBTS_VAULT) {
                                WasiyyahDebtsVaultScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.JUMUAH_MASTER) {
                                JumuahMasterScreen(
                                    prefs = prefs,
                                    todaySchedule = prayerDash.todaySchedule,
                                    onOpenKahf = { navController.navigate(NoorRoutes.quranReader(18, false)) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.ADAPTIVE_KHATM_CATCHUP) {
                                AdaptiveKhatmCatchupScreen(
                                    onOpenMushaf = { navController.navigate(NoorRoutes.quranReader(1, true)) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.TAWBAH_HABIT_SHIELD) {
                                TawbahHabitShieldScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.BLESSED_HOME_FAMILY) {
                                BlessedHomeFamilyScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.JANAIZ_COMPANION) {
                                JanaizCompanionScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.RIGHTS_LEDGER) {
                                RightsAndGrievancesScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.HALAL_COMPASS) {
                                HalalSustenanceCompassScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.TADABBUR_LAB) {
                                TadabburLabScreen(
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah, false)) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.ELDERLY_CARE) {
                                ElderlyAndSickCareScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.FORGOTTEN_SUNNAH) {
                                ForgottenSunnahVaultScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.SACRED_SEASONS) {
                                SacredSeasonsPlannerScreen(
                                    hijriToday = prayerDash.hijriToday,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.TONGUE_GUARD) {
                                TongueGuardScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NoorRoutes.LIVE_DICTATION_HIFZ) {
                                LiveDictationHifzScreen(
                                    viewModel = ecosystemViewModel,
                                    onOpenMushaf = { s -> navController.navigate(NoorRoutes.quranReader(s.coerceIn(1, 114))) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.WHITE_DAYS_EVE_PLANNER) {
                                WhiteDaysEvePlannerScreen(
                                    prefs = prefs,
                                    todaySchedule = prayerDash.todaySchedule,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.CONTINUE_AYAH_EXAM) {
                                ContinueAyahVoiceExamScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.QURAN_SHADOWING) {
                                QuranShadowingStudioScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.MUTASHABIHAT_RADAR) {
                                MutashabihatRadarScreen(
                                    onOpenSurah = { s -> navController.navigate(NoorRoutes.quranReader(s.coerceIn(1, 114))) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.HUFFAZ_CHALLENGE) {
                                HuffazRandomChallengeScreen(
                                    viewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.HIFZ_HEATMAP) {
                                HifzHeatmapScreen(
                                    onOpenDictation = { navController.navigate(NoorRoutes.LIVE_DICTATION_HIFZ) },
                                    onOpenMushaf = { s -> navController.navigate(NoorRoutes.quranReader(s.coerceIn(1, 114))) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.ADHKAR_FLOW) {
                                AdhkarFlowModeScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.ASTRONOMICAL_OBSERVATORY) {
                                AstronomicalTimesObservatoryScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.FAJR_WAKE_LADDER) {
                                FajrWakeLadderScreen(
                                    viewModel = viewModel,
                                    onOpenMorningAdhkar = { navController.navigate(NoorRoutes.MORNING_ADHKAR) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.BLIND_QIBLA_SONAR) {
                                BlindQiblaSonarScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.EYES_CLOSED_TASBIH) {
                                EyesClosedTasbihScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.SANCTUARY_MIXER) {
                                RecitationSanctuaryMixerScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.GHARIB_QURAN) {
                                GharibQuranDecoderScreen(
                                    onOpenSurah = { s -> navController.navigate(NoorRoutes.quranReader(s.coerceIn(1, 114), openLastRead = false)) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.SPIRITUAL_BALANCE_RADAR) {
                                SpiritualBalanceRadarScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.DAILY_MICRO_QUIZ) {
                                DailyMicroQuizScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.MIRATH) {
                                MirathCalculatorScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.CARD_DESIGNER) {
                                IslamicCardDesignerScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.HARAMAIN_LIVE) {
                                HaramainLiveScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.GLOBAL_QURAN_SEARCH) {
                                GlobalQuranSearchScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) },
                                    onOpenPageAt = { surah, page, ayah ->
                                        navController.navigate(
                                            NoorRoutes.quranReader(
                                                surahNumber = surah.coerceIn(1, 114),
                                                openLastRead = false,
                                                targetPage = if (page in 1..604) page else -1,
                                                targetAyah = if (ayah > 0) ayah else -1
                                            )
                                        )
                                    }
                                )
                            }
                            composable(NoorRoutes.LIVE_HADITH) {
                                LiveHadithEncyclopediaScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.QURAN_IRAB_SARF) {
                                QuranIrabSarfScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.CRESCENT_OBSERVATORY) {
                                CrescentObservatoryScreen(
                                    latitude = prefs.latitude,
                                    longitude = prefs.longitude,
                                    cityLabel = L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn),
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.GLOBAL_UMMAH_PULSE) {
                                GlobalUmmahPulseScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.QURAN_MUTASHABIHAT) {
                                QuranMutashabihatScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.SEERAH_ATLAS) {
                                SeerahChronicleAtlasScreen(
                                    userLatitude = prefs.latitude,
                                    userLongitude = prefs.longitude,
                                    userCityLabel = L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn),
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.QURAN_UNIVERSE) {
                                QuranRootAndQiraatUniverseScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.COSMIC_QIBLA_GLOBE) {
                                CosmicQiblaGlobeScreen(
                                    userLatitude = prefs.latitude,
                                    userLongitude = prefs.longitude,
                                    userCityLabel = L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn),
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.QURAN_SOUL_REMEDY) {
                                QuranicSoulRemedyScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.QURAN_MIRACLES_PROPHETS) {
                                QuranMiraclesAndParablesScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.QURAN_CALLIGRAPHY_STUDIO) {
                                QuranCalligraphyStudioScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.ISLAMIC_SANCTUARY_AUDIO) {
                                IslamicSanctuaryAudioScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.ISLAMIC_ASTROLABE) {
                                IslamicAstrolabeScreen(
                                    userLatitude = prefs.latitude,
                                    userLongitude = prefs.longitude,
                                    userCityLabel = L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn),
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.TAJWEED_MAKHARIJ_LAB) {
                                TajweedMakharijLabScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.SPIRITUAL_MUHASABAH) {
                                SpiritualMuhasabahScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.ASBAB_AL_NUZUL) {
                                AsbabAlNuzulScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.TAJWEED_VOICE_ANALYZER) {
                                TajweedVoiceAnalyzerScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.QURAN_MAQAMAT_ACADEMY) {
                                QuranMaqamatAcademyScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.QURAN_SANAD_CHAIN) {
                                QuranicSanadChainScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.SACRED_TIME_MEEQAT) {
                                SacredTimeAndMeeqatScreen(
                                    latitude = prefs.latitude,
                                    longitude = prefs.longitude,
                                    cityLabel = L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn),
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.HIFZ_SM2_FLASHCARDS) {
                                QuranMemorizationFlashcardsScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.PROPHETIC_SUNDIAL) {
                                PropheticSundialScreen(
                                    latitude = prefs.latitude,
                                    longitude = prefs.longitude,
                                    cityLabel = L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn),
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.YASSER_IRAQI_MAQAM) {
                                val customReciters by viewModel.customReciters.collectAsStateWithLifecycle()
                                val iraqiAdminTracks = remember(customReciters) {
                                    customReciters.filter { it.isYasserIraqiMaqamTrack() }
                                }
                                YasserDosariIraqiMaqamScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenInMushafWithDosariIraqi = { surah ->
                                        viewModel.setQuranReciter(QuranReciter.YASSER_AL_DOSARI_IRAQI_MAQAM)
                                        navController.navigate(NoorRoutes.quranReader(surah.coerceIn(1, 114)))
                                    },
                                    adminCustomTracks = iraqiAdminTracks
                                )
                            }
                            composable(NoorRoutes.QURAN_WAQF_LAB) {
                                QuranWaqfLabScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah)) }
                                )
                            }
                            composable(NoorRoutes.LUNAR_ECLIPSE_OBSERVATORY) {
                                LunarEclipseObservatoryScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.SKY_FLIGHT_QIBLA) {
                                SkyFlightQiblaScreen(
                                    latitude = prefs.latitude,
                                    longitude = prefs.longitude,
                                    cityLabel = L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn),
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.APP_GUIDE) {
                                NoorAppGuideScreen(
                                    onBack = { navController.popBackStack() },
                                    onReplayWelcomeTour = { showWelcomeTour = true },
                                    onOpenAction = { key ->
                                        when (key) {
                                            "adhan" -> navController.navigate(NoorRoutes.ADHAN_SETTINGS)
                                            "sunnah", "sunnah_stats" -> navController.navigate(NoorRoutes.SUNNAH_REMINDERS)
                                            "prayers" -> navController.navigate(NoorRoutes.PRAYERS)
                                            "tasbih" -> navController.navigate(NoorRoutes.TASBIH)
                                            "settings" -> navController.navigate(NoorRoutes.SETTINGS)
                                            "tajweed" -> navController.navigate(NoorRoutes.TAJWEED_VOICE_ANALYZER)
                                            "hadith" -> navController.navigate(NoorRoutes.HADITH_LIB)
                                            "quiz" -> navController.navigate(NoorRoutes.QUIZ)
                                            "certificates" -> navController.navigate(NoorRoutes.CERTIFICATES_STUDIO)
                                            "share_invite" -> navController.navigate(NoorRoutes.SHARE_INVITE)
                                        }
                                    }
                                )
                            }
                            composable(NoorRoutes.CERTIFICATES_STUDIO) {
                                NoorCertificatesStudioScreen(
                                    viewModel = viewModel,
                                    ecosystemViewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.SUNNAH_REMINDERS) {
                                SunnahRemindersScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.SHARE_INVITE) {
                                NoorShareInviteScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.SHARED_KHATM_ROOM) {
                                SharedKhatmRoomScreen(
                                    noorViewModel = viewModel,
                                    ecosystemViewModel = ecosystemViewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenSurah = { surah -> navController.navigate(NoorRoutes.quranReader(surah.coerceIn(1, 114))) },
                                    onOpenSettingsForSignIn = { navController.navigate(NoorRoutes.SETTINGS) }
                                )
                            }
                            composable(NoorRoutes.SPIRITUAL_WRAPPED) {
                                SpiritualWrappedScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.LOCKSCREEN_CALLIGRAPHY) {
                                LockScreenCalligraphyScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(NoorRoutes.KHUSHU_MODE) {
                                KhushuMosqueModeScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }

            // First-launch interactive 8-Step Master Guide (and replayable anytime from "كيف تستخدم نور")
            NoorWelcomeTourOverlay(
                visible = showWelcomeTour,
                onFinish = {
                    NoorTourPreferences.markCompleted(context)
                    showWelcomeTour = false
                },
                onTryFeatureRoute = { key ->
                    when (key) {
                        "prayers" -> navController.navigate(NoorRoutes.PRAYERS)
                        "adhan" -> navController.navigate(NoorRoutes.ADHAN_SETTINGS)
                        "sunnah" -> navController.navigate(NoorRoutes.SUNNAH_REMINDERS)
                        "tajweed" -> navController.navigate(NoorRoutes.TAJWEED_VOICE_ANALYZER)
                        "hadith" -> navController.navigate(NoorRoutes.HADITH_LIB)
                        "tasbih" -> navController.navigate(NoorRoutes.TASBIH)
                        "settings" -> navController.navigate(NoorRoutes.SETTINGS)
                        "quiz" -> navController.navigate(NoorRoutes.QUIZ)
                        "home" -> Unit
                    }
                }
            )
        }
        }
    }
}

@Composable
private fun FloatingAudioMiniPlayer(
    audioState: AudioPlaybackState,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(context) { NoorLuxuryDesignStore.ensureLoaded(context) }
    val miniLuxury by NoorLuxuryDesignStore.state.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val pillShape = RoundedCornerShape(26.dp)
    AcousticSerenityAuraBox(
        active = miniLuxury.serenityAudioAuraEnabled && audioState.isPlaying,
        cornerRadius = 26.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(pillShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xE810362C), Color(0xEC071D17), Color(0xF0051410))
                )
            )
            .border(
                1.2.dp,
                Brush.linearGradient(
                    listOf(GoldBright.copy(alpha = 0.8f), noorColors.glassBorderTop, GoldPrimary.copy(alpha = 0.4f))
                ),
                pillShape
            )
            .clickable(onClick = onOpenPlayer)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(GoldPrimary.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = GoldBright, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = L10n.pick(lang, audioState.titleAr, audioState.titleEn).ifBlank { "NOOR Audio" },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = L10n.pick(lang, audioState.subtitleAr, audioState.subtitleEn),
                style = MaterialTheme.typography.labelSmall,
                color = GoldBright.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Play/Pause",
                tint = GoldBright
            )
        }
        if (audioState.hasNext) {
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
            }
        }
        IconButton(onClick = onStop, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close Player", tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(20.dp))
        }
    }
    }
}

@Composable
private fun FloatingAudioDownloadBottomBar(
    state: AudioBatchDownloadState,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val pillShape = RoundedCornerShape(22.dp)
    val percent = (state.progress * 100f).toInt().coerceIn(0, 100)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(pillShape)
            .background(
                Brush.linearGradient(
                    listOf(noorColors.cardTopBase.copy(alpha = 0.96f), noorColors.cardMidBase.copy(alpha = 0.97f), noorColors.cardBottomBase.copy(alpha = 0.98f))
                )
            )
            .border(
                1.2.dp,
                Brush.linearGradient(
                    listOf(GoldBright.copy(alpha = 0.75f), noorColors.glassBorderTop, GoldPrimary.copy(alpha = 0.35f))
                ),
                pillShape
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("bottom_audio_download_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (state.isDownloading) GoldPrimary.copy(alpha = 0.22f)
                        else SemanticSuccess.copy(alpha = 0.20f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isDownloading) Icons.Rounded.CloudDownload else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (state.isDownloading) GoldBright else SemanticSuccess,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.isDownloading) {
                        val scopeText = L10n.pick(lang, state.scopeLabelAr, state.scopeLabelEn)
                        "$scopeText (${state.completedCount}/${state.totalCount}) · $percent%"
                    } else {
                        L10n.pick(lang, state.lastCompletedSummaryAr.orEmpty(), state.lastCompletedSummaryEn.orEmpty())
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.isDownloading) {
                    val curItem = L10n.pick(lang, state.currentItemTitleAr, state.currentItemTitleEn)
                    if (curItem.isNotBlank()) {
                        Text(
                            text = L10n.pick(lang, "جارٍ التنزيل: $curItem", "Downloading: $curItem"),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (state.isDownloading) {
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("bottom_audio_download_stop_btn")
                ) {
                    Icon(
                        Icons.Rounded.StopCircle,
                        contentDescription = L10n.pick(lang, "إيقاف", "Stop"),
                        tint = SemanticError,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("bottom_audio_download_dismiss_btn")
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = L10n.pick(lang, "إغلاق", "Dismiss"),
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        if (state.isDownloading) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = GoldPrimary,
                trackColor = Color.White.copy(alpha = 0.14f)
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
