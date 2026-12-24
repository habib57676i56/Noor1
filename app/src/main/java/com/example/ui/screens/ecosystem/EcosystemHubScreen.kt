package com.example.ui.screens.ecosystem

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diversity1
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PsychologyAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbTwilight
import com.example.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.AdCardDoc
import com.example.data.cloud.AdPlacement
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.Noor3DFeatureIconTile
import com.example.ui.components.NoorAdCardBannerSection
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.NoorSectionHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.EcosystemViewModel

private data class EcosystemModuleItem(
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun EcosystemHubScreen(
    viewModel: EcosystemViewModel,
    onBack: () -> Unit,
    onOpenHalaqat: () -> Unit,
    onOpenHifzAi: () -> Unit,
    onOpenLocalAi: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenTajweed: () -> Unit,
    onOpenKids: () -> Unit,
    onOpenVideos: () -> Unit = {},
    onOpenKhatm: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenHadith: () -> Unit,
    onOpenTafseer: () -> Unit,
    onOpenDuaa: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenOfflineAdmin: () -> Unit,
    onOpenZakat: () -> Unit = {},
    onOpenAsmaUlHusna: () -> Unit = {},
    onOpenWorshipGuides: () -> Unit = {},
    onOpenQadaTracker: () -> Unit = {},
    onOpenMirath: () -> Unit = {},
    onOpenCardDesigner: () -> Unit = {},
    onOpenHaramainLive: () -> Unit = {},
    onOpenGlobalQuranSearch: () -> Unit = {},
    onOpenLiveHadith: () -> Unit = {},
    onOpenQuranIrabSarf: () -> Unit = {},
    onOpenCrescentObservatory: () -> Unit = {},
    onOpenGlobalUmmahPulse: () -> Unit = {},
    onOpenMutashabihat: () -> Unit = {},
    onOpenSeerahAtlas: () -> Unit = {},
    onOpenQuranUniverse: () -> Unit = {},
    onOpenCosmicGlobe: () -> Unit = {},
    onOpenSoulRemedy: () -> Unit = {},
    onOpenMiraclesProphets: () -> Unit = {},
    onOpenCalligraphyStudio: () -> Unit = {},
    onOpenSanctuaryAudio: () -> Unit = {},
    onOpenAstrolabe: () -> Unit = {},
    onOpenMakharijLab: () -> Unit = {},
    onOpenMuhasabah: () -> Unit = {},
    onOpenAsbabAlNuzul: () -> Unit = {},
    onOpenVoiceAnalyzer: () -> Unit = {},
    onOpenMaqamatAcademy: () -> Unit = {},
    onOpenSanadChain: () -> Unit = {},
    onOpenSacredMeeqat: () -> Unit = {},
    onOpenHifzSm2: () -> Unit = {},
    onOpenPropheticSundial: () -> Unit = {},
    onOpenYasserIraqiMaqam: () -> Unit = {},
    onOpenWaqfLab: () -> Unit = {},
    onOpenLunarObservatory: () -> Unit = {},
    onOpenSharedKhatm: () -> Unit = {},
    onOpenSpiritualWrapped: () -> Unit = {},
    onOpenLockScreenCalligraphy: () -> Unit = {},
    onOpenUmrahCompanion: () -> Unit = {},
    onOpenTravelerFiqh: () -> Unit = {},
    onOpenRawatibCrown: () -> Unit = {},
    onOpenPersonalDuaVault: () -> Unit = {},
    onOpenSilatAlRahim: () -> Unit = {},
    onOpenIstikharaJournal: () -> Unit = {},
    onOpenSunnahFastPlanner: () -> Unit = {},
    onOpenSecretSadaqah: () -> Unit = {},
    onOpenKhuffTimer: () -> Unit = {},
    onOpenRuqyah: () -> Unit = {},
    onOpenCrisisCalm: () -> Unit = {},
    onOpenWasiyyahVault: () -> Unit = {},
    onOpenJumuahMaster: () -> Unit = {},
    onOpenKhatmCatchup: () -> Unit = {},
    onOpenTawbahShield: () -> Unit = {},
    onOpenBlessedHome: () -> Unit = {},
    onOpenJanaiz: () -> Unit = {},
    onOpenRightsLedger: () -> Unit = {},
    onOpenHalalCompass: () -> Unit = {},
    onOpenTadabburLab: () -> Unit = {},
    onOpenElderlyCare: () -> Unit = {},
    onOpenForgottenSunnah: () -> Unit = {},
    onOpenSacredSeasons: () -> Unit = {},
    onOpenTongueGuard: () -> Unit = {},
    onOpenLiveDictation: () -> Unit = {},
    onOpenWhiteDaysEve: () -> Unit = {},
    onOpenContinueAyahExam: () -> Unit = {},
    onOpenShadowing: () -> Unit = {},
    onOpenMutashabihatRadar: () -> Unit = {},
    onOpenHuffazChallenge: () -> Unit = {},
    onOpenHifzHeatmap: () -> Unit = {},
    onOpenAdhkarFlow: () -> Unit = {},
    onOpenAstronomicalObservatory: () -> Unit = {},
    onOpenFajrWakeLadder: () -> Unit = {},
    onOpenBlindQiblaSonar: () -> Unit = {},
    onOpenEyesClosedTasbih: () -> Unit = {},
    onOpenSanctuaryMixer: () -> Unit = {},
    onOpenGharibQuran: () -> Unit = {},
    onOpenBalanceRadar: () -> Unit = {},
    onOpenDailyMicroQuiz: () -> Unit = {},
    onOpenSkyFlightQibla: () -> Unit = {},
    activeAdCards: List<AdCardDoc> = emptyList(),
    onAdImpression: (String) -> Unit = {},
    onAdClick: (String) -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val circles by viewModel.circles.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val books by viewModel.libraryBooks.collectAsStateWithLifecycle()
    val aiKb by viewModel.approvedAiKnowledge.collectAsStateWithLifecycle()
    val khatmPlans by viewModel.khatmPlans.collectAsStateWithLifecycle()

    val signatureCompanions = listOf(
        EcosystemModuleItem(
            "مرصد الأوقات الفلكية الدقيقة", "Astronomical Sky Observatory",
            "قرص سماوي حي للضحى والزوال وأوقات الكراهة وثلث الليل", "Live radial dial: Duha, Zawal, Makruh & Last Third",
            Icons.Rounded.WbTwilight, GoldBright, "hub_astronomical_observatory", onOpenAstronomicalObservatory
        ),
        EcosystemModuleItem(
            "سُلّم الاستيقاظ الذكي للفجر", "Smart Fajr Wake Ladder",
            "٣ مراحل تنبيه متدرجة مع وقت النوم المثالي وتحدي الذكر", "3-stage gentle wake planner, bedtime & dhikr check",
            Icons.Rounded.Alarm, EmeraldPrimary, "hub_fajr_wake_ladder", onOpenFajrWakeLadder
        ),
        EcosystemModuleItem(
            "مُوجِّه القبلة الأعمى (سونار)", "Blind Qibla Sonar",
            "نبضات صوتية واهتزازية وكشف التشويش المغناطيسي (µT)", "Acoustic pulses, haptics & magnetic interference",
            Icons.Rounded.Radar, Color(0xFF2DD4BF), "hub_blind_qibla_sonar", onOpenBlindQiblaSonar
        ),
        EcosystemModuleItem(
            "سبحة العينين المغلقتين", "Eyes-Closed Breathing Tasbih",
            "شاشة كاملة بلا وهج مع إيقاع تنفّس واهتزاز ٣٣/١٠٠", "Zero-glare full touch canvas, breath pacer & pearls",
            Icons.Rounded.VisibilityOff, EmeraldPrimary, "hub_eyes_closed_tasbih", onOpenEyesClosedTasbih
        ),
        EcosystemModuleItem(
            "خلاط التلاوة والسكينة", "Recitation Sanctuary Mixer",
            "ادمج تلاوة ٢٢ قارئاً مع المطر أو البحر ومؤقت نوم تدريجي", "Mix 22 reciters with offline rain/ocean & fade-out",
            Icons.Rounded.Spa, GoldPrimary, "hub_sanctuary_mixer", onOpenSanctuaryMixer
        ),
        EcosystemModuleItem(
            "مُفكِّك غريب القرآن", "Gharib al-Quran Decoder",
            "كلمات قرآنية نادرة مع الجذر والسياق وبطاقة العمل بالآية", "Rare Quranic words, roots, context & action card",
            Icons.Rounded.Translate, GoldBright, "hub_gharib_quran", onOpenGharibQuran
        ),
        EcosystemModuleItem(
            "رادار التوازن الإيماني الأسبوعي", "Spiritual Balance Radar",
            "مخطط خماسي للصلاة والقرآن والأذكار والصدقة والسنن", "5-axis radar chart with gentle weekly focus tip",
            Icons.Rounded.Insights, EmeraldPrimary, "hub_balance_radar", onOpenBalanceRadar
        ),
        EcosystemModuleItem(
            "تحدّي دقيقة واحدة يومياً", "Daily 1-Minute Micro-Quiz",
            "بطاقات متكررة للسيرة والفقه والتجويد مع إعادة الأسئلة الفائتة", "Spaced-repetition deck, re-queue & daily streak",
            Icons.Rounded.Quiz, GoldPrimary, "hub_daily_micro_quiz", onOpenDailyMicroQuiz
        ),
        EcosystemModuleItem(
            "رفيق الطواف والسعي", "Umrah & Tawaf Counter",
            "عدّاد ٧ أشواط بالاهتزاز + أدعية + مهام الميقات", "Haptic 7-round counter, Duas & checklist",
            Icons.Rounded.Mosque, GoldPrimary, "hub_umrah_companion", onOpenUmrahCompanion
        ),
        EcosystemModuleItem(
            "حقيبة المسافر الشرعية", "Traveler Fiqh & Qasr",
            "حساب القصر والجمع ومواقيت بلد الوصول", "Real distance, Qasr ruling & destination times",
            Icons.Rounded.FlightTakeoff, EmeraldPrimary, "hub_traveler_fiqh", onOpenTravelerFiqh
        ),
        EcosystemModuleItem(
            "السنن الرواتب الـ ١٢", "12 Sunnah Rawatib",
            "تتبع يومي مربوط بمواقيتك لبناء بيت بالجنة", "Daily 12-rak'ah tracker linked to prayers",
            Icons.Rounded.AutoAwesome, GoldBright, "hub_rawatib_crown", onOpenRawatibCrown
        ),
        EcosystemModuleItem(
            "خزنة دعائي وأوقات الإجابة", "Personal Dua Vault",
            "أدعيتك الخاصة والمواقف وأقرب وقت إجابة", "Private duas, situations & best times",
            Icons.Rounded.Schedule, EmeraldPrimary, "hub_personal_dua_vault", onOpenPersonalDuaVault
        ),
        EcosystemModuleItem(
            "رادار صلة الرحم", "Silat al-Rahim Radar",
            "تذكير لطيف بأحبّائك ورسائل دعاء جاهزة", "Gentle family reminders & ready Dua notes",
            Icons.Rounded.Diversity1, GoldPrimary, "hub_silat_al_rahim", onOpenSilatAlRahim
        ),
        EcosystemModuleItem(
            "رفيق الاستخارة والقرار", "Istikhara Journal",
            "دعاء الاستخارة بالتشكيل ودفتر خاص لقراراتك", "Authentic Dua & private decision journal",
            Icons.Rounded.PsychologyAlt, EmeraldPrimary, "hub_istikhara_journal", onOpenIstikharaJournal
        ),
        EcosystemModuleItem(
            "مخطط الصيام والأيام البيض", "Sunnah Fast Planner",
            "الإثنين والخميس و١٣-١٤-١٥ + السحور والإفطار", "Mon/Thu, White Days & Suhoor/Iftar times",
            Icons.Rounded.NightsStay, GoldBright, "hub_sunnah_fast_planner", onOpenSunnahFastPlanner
        ),
        EcosystemModuleItem(
            "الصدقة السرية والجارية", "Secret Sadaqah",
            "متتبع خير خاص مع وضع الستر لإخفاء الأرقام", "Private charity log with 1-tap privacy veil",
            Icons.Rounded.Shield, EmeraldPrimary, "hub_secret_sadaqah", onOpenSecretSadaqah
        )
    )

    val serenityAndHomeCompanions = listOf(
        EcosystemModuleItem(
            "مؤقت المسح على الخفين والوضوء", "Khuff Wiping Timer",
            "عدّاد ٢٤/٧٢ ساعة للمقيم والمسافر + دليل التيمم", "24h/72h resident & traveler timer + Tayammum",
            Icons.Rounded.Timer, EmeraldPrimary, "hub_khuff_timer", onOpenKhuffTimer
        ),
        EcosystemModuleItem(
            "الرقية الشرعية والحصن اليومي", "Ruqyah & Protection",
            "آيات وأذكار موثّقة بعدّاد التكرار والوضع الليلي", "Authentic verses, counters & calm night mode",
            Icons.Rounded.Shield, GoldPrimary, "hub_ruqyah_companion", onOpenRuqyah
        ),
        EcosystemModuleItem(
            "إسعاف السكينة والطمأنينة", "Crisis Calm First-Aid",
            "تنفس موزون 4-4-6 + آيات السكينة عند الضيق والغضب", "4-4-6 breathing halo & calm verses for distress",
            Icons.Rounded.SelfImprovement, Color(0xFF26B37E), "hub_crisis_calm", onOpenCrisisCalm
        ),
        EcosystemModuleItem(
            "خزنة الديون والأمانات والوصية", "Debts & Wasiyyah Vault",
            "سجل ما لك وما عليك والأمانات والوصية الشرعية محلياً", "Offline ledger for debts, trusts & Wasiyyah",
            Icons.Rounded.Description, GoldBright, "hub_wasiyyah_vault", onOpenWasiyyahVault
        ),
        EcosystemModuleItem(
            "رفيق يوم الجمعة المتكامل", "Jumu'ah Master Guide",
            "قائمة السنن + سورة الكهف + عدّاد ساعة الإجابة الحي", "Sunnah checklist, Al-Kahf & live Friday hour",
            Icons.Rounded.Mosque, EmeraldPrimary, "hub_jumuah_master", onOpenJumuahMaster
        ),
        EcosystemModuleItem(
            "مُصلح الختمة الذكي", "Smart Khatm Catch-Up",
            "إعادة حساب وردك التلقائية إذا فاتتك أيام دون إحباط", "Adaptive daily plan recalibration without guilt",
            Icons.Rounded.AutoStories, GoldPrimary, "hub_khatm_catchup", onOpenKhatmCatchup
        ),
        EcosystemModuleItem(
            "درع التوبة وكسر العادات", "Tawbah & Habit Shield",
            "عهودك الخاصة بالستر + عدّاد الثبات + خطة الإنقاذ", "Private streak shield & 60s urge rescue guide",
            Icons.Rounded.Favorite, Color(0xFF1A9A6F), "hub_tawbah_shield", onOpenTawbahShield
        ),
        EcosystemModuleItem(
            "البيت المبارك والألفة الأسرية", "Blessed Home & Family",
            "سنن البيت النبوية وأذكار الدخول وميثاق السكينة", "Prophetic home Sunnahs & family harmony guide",
            Icons.Rounded.Home, GoldBright, "hub_blessed_home", onOpenBlessedHome
        )
    )

    val advancedSanctuaryCompanions = listOf(
        EcosystemModuleItem(
            "رفيق الجنائز وزيارة القبور", "Jana'iz & Grave Guide",
            "حلقة التكبيرات الأربع التفاعلية + دعاء الأحباب + الآداب", "4-Takbeer radial ring, Male/Female/Child & Dua list",
            Icons.Rounded.Favorite, GoldPrimary, "hub_janaiz_companion", onOpenJanaiz
        ),
        EcosystemModuleItem(
            "حقوق العباد وردّ المظالم", "Rights & Grievances",
            "دفتر خاص بوضع الستر + حلقة إبراء الذمة + رسالة استسماح", "Private veil ledger, resolution arc & reconciliation",
            Icons.Rounded.Handshake, EmeraldPrimary, "hub_rights_ledger", onOpenRightsLedger
        ),
        EcosystemModuleItem(
            "بوصلة الرزق الحلال والورع", "Halal Sustenance Compass",
            "فحص ٥ أسئلة للشبهات المالية وسجل تطهير الكسب", "5-question fiqh clarity check & purification log",
            Icons.Rounded.Balance, GoldBright, "hub_halal_compass", onOpenHalalCompass
        ),
        EcosystemModuleItem(
            "مختبر تدبر آية اليوم", "4-Step Tadabbur Lab",
            "السياق، الكلمة المفتاحية، سؤال لقلبك، وتطبيق عملي", "4 interactive stages, Mushaf link & reflection archive",
            Icons.Rounded.AutoStories, EmeraldPrimary, "hub_tadabbur_lab", onOpenTadabburLab
        ),
        EcosystemModuleItem(
            "رفيق المرضى وكبار السن", "Elderly & Sick Care",
            "خطوط كبيرة قابلة للتكبير وأدعية الشفاء وصلاة المريض", "Resizable large type, healing counters & prayer ease",
            Icons.Rounded.AccessibilityNew, Color(0xFF26B37E), "hub_elderly_care", onOpenElderlyCare
        ),
        EcosystemModuleItem(
            "خزنة السنن المهجورة", "Forgotten Sunnah Vault",
            "حلقة إتقان حية لإحياء ١٢ سنّة وذكراً نبوياً نادراً", "Live mastery ring & 12 rare prophetic daily Sunnahs",
            Icons.Rounded.Star, GoldPrimary, "hub_forgotten_sunnah", onOpenForgottenSunnah
        ),
        EcosystemModuleItem(
            "مخطط مواسم الخير والطاعات", "Sacred Seasons Planner",
            "عدّاد هجري حي لرمضان وليلة القدر وعشر ذي الحجة", "Live Hijri countdown arc & odd-nights tracker",
            Icons.Rounded.CalendarMonth, EmeraldPrimary, "hub_sacred_seasons", onOpenSacredSeasons
        ),
        EcosystemModuleItem(
            "ميزان حفظ اللسان وكفارة المجلس", "Tongue Guard & Kaffarah",
            "مقياس صفاء اليوم + منحنى ٧ أيام + كفارة المجلس الفورية", "Animated purity gauge, 7-day trend & instant Kaffarah",
            Icons.Rounded.Spa, GoldBright, "hub_tongue_guard", onOpenTongueGuard
        ),
        EcosystemModuleItem(
            "التسميع الإملائي (يكتب من وراك)", "Live Voice Dictation Hifz",
            "لوحة فارغة تكتب كل كلمة خلف صوتك مباشرة وتصحّح حفظك", "Blank sheet writes words live behind your voice",
            Icons.Rounded.Mic, GoldPrimary, "hub_live_dictation_hifz", onOpenLiveDictation
        ),
        EcosystemModuleItem(
            "خطة ومنبّه ليلة ١٢ هجري", "White Days Eve Planner",
            "تذكير تلقائي قبل ١٣-١٤-١٥ + السحور وأدعية الإفطار", "Auto 12th-eve alarm, prep list & fasting duas",
            Icons.Rounded.NightsStay, EmeraldPrimary, "hub_white_days_eve", onOpenWhiteDaysEve
        ),
        EcosystemModuleItem(
            "امتحان الإكمال الغيبي بالصوت", "Voice Continuation Exam",
            "يعرض لك أول كلمتين فقط وتكمل الآية بصوتك مع التصحيح", "Shows first 2 words only; complete by voice",
            Icons.Rounded.RecordVoiceOver, GoldPrimary, "hub_continue_ayah_exam", onOpenContinueAyahExam
        ),
        EcosystemModuleItem(
            "المعلّم الصوتي (Shadowing)", "Quran Shadowing Studio",
            "استمع لمقطع القارئ بسرعة مخصصة وكرّر وراءه بالتقييم", "Listen at 0.75x–1.25x & echo with grading",
            Icons.Rounded.Headphones, EmeraldPrimary, "hub_quran_shadowing", onOpenShadowing
        ),
        EcosystemModuleItem(
            "رادار المتشابهات الصوتية", "Mutashabihat Radar",
            "الفروق الدقيقة بين الآيات المتشابهة + اختبار التمييز", "Subtle ayah differences, rules & quiz",
            Icons.Rounded.Radar, GoldBright, "hub_mutashabihat_radar", onOpenMutashabihatRadar
        ),
        EcosystemModuleItem(
            "تحدي الحفّاظ العشوائي", "Huffaz Random Challenge",
            "امتحان ٥ بدايات عشوائية من سورك المحفوظة مع سجل النتائج", "5-question random start exam & score log",
            Icons.Rounded.Shuffle, EmeraldPrimary, "hub_huffaz_challenge", onOpenHuffazChallenge
        ),
        EcosystemModuleItem(
            "خريطة الحفظ الحرارية (١١٤ سورة)", "114-Surah Hifz Heatmap",
            "خريطة لونية لإتقانك وحلقة نسبة حفظ ٦٢٣٦ آية", "Color-coded 114-surah mastery & 6,236 ring",
            Icons.Rounded.GridView, GoldPrimary, "hub_hifz_heatmap", onOpenHifzHeatmap
        ),
        EcosystemModuleItem(
            "الأذكار المتواصلة بشاشة كاملة", "Adhkar Flow Mode",
            "وضع خشوع خالٍ من التشتت مع انتقال تلقائي بعد كل ذكر", "Fullscreen serene reader with auto-advance",
            Icons.Rounded.AutoAwesome, Color(0xFF26B37E), "hub_adhkar_flow", onOpenAdhkarFlow
        )
    )

    val coreLearning = listOf(
        EcosystemModuleItem(
            "حلقات نور", "NOOR Halaqat",
            "إدارة الحلقات والطلاب والمعلمين والتسميع", "Circles, Students, Teachers & Assessments",
            Icons.Rounded.Groups, EmeraldPrimary, "hub_halaqat", onOpenHalaqat
        ),
        EcosystemModuleItem(
            "الحفظ الذكي", "NOOR Hifz AI",
            "تسميع مباشر واختبارات الحفظ والآيات الضعيفة", "Live Mic Check, Hidden Tests & Schedules",
            Icons.Rounded.Mic, GoldPrimary, "hub_hifz_ai", onOpenHifzAi
        ),
        EcosystemModuleItem(
            "نور الذكي المحلي", "NOOR Local AI",
            "إجابات إسلامية موثّقة ١٠٠٪ بدون إنترنت", "100% Offline Cited Islamic Q&A",
            Icons.Rounded.Psychology, Color(0xFF1A9A6F), "hub_local_ai", onOpenLocalAi
        ),
        EcosystemModuleItem(
            "مكتبة نور الإسلامية", "NOOR Library",
            "تفسير، حديث، فقه، سيرة واستيراد كتب محلية", "Tafseer, Hadith, Fiqh, Seerah & Import",
            Icons.Rounded.LocalLibrary, Color(0xFFD9B464), "hub_library", onOpenLibrary
        )
    )

    val quranAndEducation = listOf(
        EcosystemModuleItem(
            "تجويد نور", "NOOR Tajweed",
            "أحكام التجويد بأمثلة قرآنية وصوتية واختبارات", "Rules, Audio Ayahs & Quizzes",
            Icons.Rounded.RecordVoiceOver, EmeraldPrimary, "hub_tajweed", onOpenTajweed
        ),
        EcosystemModuleItem(
            "ختمة نور والصيام", "Khatm & Fasting",
            "خطط ختم القرآن وتتبع صيام السنة والقضاء", "Multiple Khatm Plans & Sunnah Fasting",
            Icons.Rounded.NightsStay, GoldPrimary, "hub_khatm", onOpenKhatm
        ),
        EcosystemModuleItem(
            "مسابقات نور الكبرى 🏆", "NOOR Competitions",
            "أسئلة شرعية قوية · نجاح ورسوب · لوحة الشرف", "Scholarly Contests · Pass/Fail · Honor Roll",
            Icons.Rounded.EmojiEvents, GoldPrimary, "hub_quiz", onOpenQuiz
        ),
        EcosystemModuleItem(
            "ملاحظات القرآن", "NOOR Notes",
            "خواطرك ومفضلاتك على الآيات دون تعديل المصحف", "Personal Ayah Notes & Collections",
            Icons.Rounded.EditNote, GoldPrimary, "hub_notes", onOpenNotes
        ),
        EcosystemModuleItem(
            "نور للأطفال", "NOOR Kids",
            "قصار السور والأدعية والقصص بإشراف الوالدين", "Short Surahs, Stories & Parent Controls",
            Icons.Rounded.ChildCare, Color(0xFF26B37E), "hub_kids", onOpenKids
        ),
        EcosystemModuleItem(
            "فيديوهات نور", "NOOR Videos",
            "دروس قرآنية وتجويد وكرتون إسلامي وقصص الأنبياء", "Quran Lessons, Tajweed & Islamic Cartoons",
            Icons.Rounded.OndemandVideo, GoldPrimary, "hub_videos", onOpenVideos
        )
    )

    val referencesAndAdmin = listOf(
        EcosystemModuleItem(
            "أحاديث نور", "NOOR Hadith",
            "مختارات الأحاديث الصحيحة وشرحها", "Verified Hadith & Explanations",
            Icons.Rounded.Book, EmeraldPrimary, "hub_hadith", onOpenHadith
        ),
        EcosystemModuleItem(
            "تفسير نور", "NOOR Tafseer",
            "تفسير ميسر للآيات وأسباب النزول", "Concise Tafseer & Asbab al-Nuzul",
            Icons.Rounded.MenuBook, GoldPrimary, "hub_tafseer", onOpenTafseer
        ),
        EcosystemModuleItem(
            "أدعية نور", "NOOR Duaa",
            "أدعية قرآنية ونبوية صحيحة وموثّقة", "Authentic Quranic & Prophetic Duas",
            Icons.Rounded.VolunteerActivism, Color(0xFF1A9A6F), "hub_duaa", onOpenDuaa
        ),
        EcosystemModuleItem(
            "إذاعة نور القرآنية", "NOOR Radio",
            "بث مباشر لإذاعات القرآن الكريم والتفسير", "Live Quran & Tafseer Radio Streams",
            Icons.Rounded.Radio, GoldPrimary, "hub_radio", onOpenRadio
        ),
        EcosystemModuleItem(
            "الإدارة العامة المحلية", "Offline Super Admin",
            "إدارة محلية كاملة وصلاحيات ونسخ احتياطي JSON", "Local RBAC Admin, KB & JSON Backup",
            Icons.Rounded.AdminPanelSettings, Color(0xFFE4AA44), "hub_offline_admin", onOpenOfflineAdmin
        )
    )

    val essentialIslamicTools = listOf(
        EcosystemModuleItem(
            "حاسبة الزكاة", "Zakat Calculator",
            "زكاة المال والذهب والفضة والتجارة وزكاة الفطر", "Wealth, Gold, Silver, Business & Zakat al-Fitr",
            Icons.Rounded.Calculate, GoldPrimary, "hub_zakat", onOpenZakat
        ),
        EcosystemModuleItem(
            "أسماء الله الحسنى", "99 Names of Allah",
            "٩٩ اسماً مع المعاني والبحث والمشاركة", "All 99 Beautiful Names with Meanings & Search",
            Icons.Rounded.AutoAwesome, EmeraldPrimary, "hub_asma_ul_husna", onOpenAsmaUlHusna
        ),
        EcosystemModuleItem(
            "دليل الوضوء والعمرة والرقية", "Wudu, Umrah & Ruqyah",
            "خطوات الوضوء ومناسك العمرة والرقية الشرعية", "Step-by-Step Wudu, Umrah Rituals & Ruqyah",
            Icons.Rounded.Mosque, Color(0xFF1A9A6F), "hub_worship_guides", onOpenWorshipGuides
        ),
        EcosystemModuleItem(
            "متابع قضاء الصلوات", "Missed Prayers (Qada)",
            "حساب الفوائت وتتبع القضاء اليومي بخطة منظمة", "Track & Complete Missed Prayers Daily",
            Icons.Rounded.EventRepeat, EmeraldPrimary, "hub_qada_tracker", onOpenQadaTracker
        ),
        EcosystemModuleItem(
            "حاسبة المواريث الشرعية", "Inheritance (Mirath)",
            "توزيع التركة وفق الفروض والعصبة والحجب والعول", "Shariah Estate Shares, Awl, Radd & Blocking",
            Icons.Rounded.Gavel, GoldPrimary, "hub_mirath", onOpenMirath
        ),
        EcosystemModuleItem(
            "مصمم البطاقات الإسلامية", "Islamic Card Designer",
            "صمّم بطاقات آيات وأدعية وتهاني وشاركها كصورة", "Create & Share Luxury Ayah & Dua Cards",
            Icons.Rounded.Palette, Color(0xFF2FC291), "hub_card_designer", onOpenCardDesigner
        )
    )

    val hubGold = noorColors.goldAccent
    val hubEmerald = noorColors.emeraldAccent
    val hubSky = if (noorColors.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val hubSkySoft = if (noorColors.isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
    val hubAmber = if (noorColors.isDark) Color(0xFFF59E0B) else Color(0xFFB45309)
    val hubTeal = if (noorColors.isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
    val hubRose = if (noorColors.isDark) Color(0xFFF472B6) else Color(0xFFBE185D)

    val liveOnlineFeatures = listOf(
        EcosystemModuleItem(
            "غرفة الختمة الجماعية للعائلة", "Shared Family Khatm Room",
            "تقاسم ٣٠ جزءاً مع الأهل والأصدقاء بتحديث حيّ وكود دعوة فوري", "Live 30-Juz Collaborative Quran Khatm with 6-Letter Invite Codes",
            Icons.Rounded.Groups, EmeraldPrimary, "hub_shared_khatm", onOpenSharedKhatm
        ),
        EcosystemModuleItem(
            "التقرير الإيماني (حصاد العبادة)", "Spiritual Wrapped Report",
            "ملخص أسبوعي وشهري فاخر لصلواتك وتلاوتك وتسبيحك قابل للمشاركة PNG", "Weekly & Monthly Shareable Worship Summary Card (1080×1350 PNG)",
            Icons.Rounded.Insights, hubGold, "hub_spiritual_wrapped", onOpenSpiritualWrapped
        ),
        EcosystemModuleItem(
            "شاشة القفل والشاشة الدائمة والودجت", "Lock-Screen, Always-On & Widget",
            "آية بالخط العربي على شاشة القفل + شاشة OLED دائمة + ودجت التسبيح", "Amiri Lock-Screen Wallpaper, OLED Always-On Mode & Home Widget",
            Icons.Rounded.Wallpaper, hubSky, "hub_lockscreen_calligraphy", onOpenLockScreenCalligraphy
        ),
        EcosystemModuleItem(
            "خاشعات ياسر الدوسري · مقام العراق", "Yasser Al-Dosari · Iraqi Maqam",
            "أشهر ١٠ تلاوات خاشعة منتشرة على يوتيوب والحرم المكي مع فتحها مباشرة في المصحف", "10 Viral YouTube & Haramain Iraqi-Maqam Recitations + Live Studio",
            Icons.Rounded.GraphicEq, hubGold, "hub_yasser_iraqi_maqam", onOpenYasserIraqiMaqam
        ),
        EcosystemModuleItem(
            "معمل الوقف والابتداء ومدرب النَّفَس", "Quranic Waqf, Ibtida & Breath Lab",
            "علامات الوقف الـ٧ في المصحف مع تلاوة الحصري + قياس طول النَّفَس واختبار المعاني", "7 Mushaf Waqf Signs, Husary Audio, Breath-Span Trainer & Quiz",
            Icons.Rounded.RecordVoiceOver, hubEmerald, "hub_quran_waqf_lab", onOpenWaqfLab
        ),
        EcosystemModuleItem(
            "مرصد القمر والكسوف وصلاة الكسوف", "Moon Phase & Eclipse Observatory",
            "أطوار القمر الحية + محاكي ٣٠ يوماً + الأيام البيض ومواعيد الكسوف (كسوف مكة ٢٠٢٧)", "Real-Time 3D-Shaded Moon, 30-Day Scrubber & Verified 2026–2028 Eclipses",
            Icons.Rounded.NightsStay, hubSkySoft, "hub_lunar_eclipse_observatory", onOpenLunarObservatory
        ),
        EcosystemModuleItem(
            "قبلة الطائرة والنجوم ✈★", "Sky & Flight Qibla Navigator",
            "تحديد اتجاه الكعبة من مقعدك في الطائرة على 35,000 قدم + القبة النجمية الحية للقبلة بلا بوصلة", "In-flight Great-Circle Seat Qibla + Live Star-to-Qibla Celestial Dome",
            Icons.Rounded.Flight, hubGold, "hub_sky_flight_qibla", onOpenSkyFlightQibla
        ),
        EcosystemModuleItem(
            "المِزْولة الشمسية النبوية والظل الحي", "Live Prophetic Sundial & Shadow Lab",
            "حساب فلكي حي لطول الظل وفيء الزوال ودخول العصر + مرصد تعامد الشمس على الكعبة", "Real Solar Altitude, Live Gnomon Shadow, Compass Align & Kaaba Zenith",
            Icons.Rounded.Explore, hubGold, "hub_prophetic_sundial", onOpenPropheticSundial
        ),
        EcosystemModuleItem(
            "شجرة الإسناد الذهبية والقرّاء العشرة", "Golden Sanad Tree & 10 Qira'at",
            "السند المتصل إلى النبي ﷺ · الأئمة العشرة ورواتهم العشرون + مقارنة صوتية حية", "Unbroken Chain to Prophet ﷺ · 10 Imams, 20 Rawis & Live Audio",
            Icons.Rounded.Hub, hubGold, "hub_quran_sanad_chain", onOpenSanadChain
        ),
        EcosystemModuleItem(
            "مقياس الثلث الأخير والمواقيت الفلكية", "Last Third of Night & Sacred Meeqat",
            "ساعة فلكية حية بالثانية لوقت النزول الإلهي والتهجد والضحى والزوال والجمعة", "Live 24h Astronomical Dial for Tahajjud, Duha, Zawal & Friday Hour",
            Icons.Rounded.NightsStay, hubSky, "hub_sacred_time_meeqat", onOpenSacredMeeqat
        ),
        EcosystemModuleItem(
            "المراجعة المتباعدة الذكية للحفظ (SM-2)", "SM-2 Spaced Repetition Hifz",
            "خوارزمية الذاكرة العلمية لترسيخ الآيات والمتشابهات مع التلاوة الصوتية", "Scientific SM-2 Memory Engine + Custom Cards & Live Ayah Audio",
            Icons.Rounded.Psychology, hubEmerald, "hub_hifz_sm2_flashcards", onOpenHifzSm2
        ),
        EcosystemModuleItem(
            "ميزان المدود والتجويد الصوتي الحي", "Live Mic Tajweed & Madd",
            "تحليل حقيقي بالميكروفون لحركات المدّ (٢، ٤–٥، ٦) والطيف الصوتي والنَّفَس", "Real Hardware Mic DSP for Madd Harakaat, Live Spectrum & Breath",
            Icons.Rounded.Mic, hubSky, "hub_tajweed_voice_analyzer", onOpenVoiceAnalyzer
        ),
        EcosystemModuleItem(
            "أكاديمية المقامات القرآنية الـ٧", "7 Quranic Maqamat Academy",
            "سلم صوتي ميكروتوني حقيقي بربع التون + تلاوات قرآنية حية + اختبار الأذن", "Real Microtonal Scale Synth (Quarter-Tone), Live Recitations & Quiz",
            Icons.Rounded.GraphicEq, hubGold, "hub_quran_maqamat_academy", onOpenMaqamatAcademy
        ),
        EcosystemModuleItem(
            "مختبر مخارج الحروف الحقيقي", "Real Anatomy Makharij Lab",
            "صورة تشريحية حقيقية واضحة للأنف والفم واللسان والحلق لـ ٢٨ حرفاً + تجويد", "Real Anatomical Vocal Tract Photo (28 Letters), Color Tajweed & Quiz",
            Icons.Rounded.RecordVoiceOver, hubEmerald, "hub_tajweed_makharij_lab", onOpenMakharijLab
        ),
        EcosystemModuleItem(
            "محاسبة النفس ومؤشر نور القلب", "Heart Noor Muhasabah Radar",
            "رادار إيماني سداسي الأبعاد + سجل ٧ أيام ووصفة قرآنية يومية", "6-Axis Golden Spiritual Radar, 7-Day Trend & Quranic Remedy",
            Icons.Rounded.Favorite, hubRose, "hub_spiritual_muhasabah", onOpenMuhasabah
        ),
        EcosystemModuleItem(
            "أطلس أسباب النزول الصحيحة", "Authentic Asbab al-Nuzul",
            "قصص نزول الآيات من الصحيحين مع العِبر والفتح الفوري للمصحف", "Verified Revelation Occasions from Bukhari & Muslim + Mushaf",
            Icons.Rounded.MenuBook, hubGold, "hub_asbab_al_nuzul", onOpenAsbabAlNuzul
        ),
        EcosystemModuleItem(
            "مرسم التذهيب والخط العربي ٣D", "Golden Calligraphy Studio",
            "تأثيرات شرارات النور باللمس + ٥ لوحات تذهيب + تلاوة وحفظ HD", "Touch Noor Sparks, 5 Gold-Leaf Themes, Live Audio & HD Art",
            Icons.Rounded.Brush, hubGold, "hub_quran_calligraphy_studio", onOpenCalligraphyStudio
        ),
        EcosystemModuleItem(
            "واحة السكينة والصوتيات الحية", "Islamic Acoustic Sanctuary",
            "مازج مطر الحرم ونسيم الفجر والماء + تلاوات السكينة ومؤقت النوم", "4-Layer Live Rain/Breeze/Stream Mixer + Sakinah Quran & Timer",
            Icons.Rounded.GraphicEq, hubTeal, "hub_islamic_sanctuary_audio", onOpenSanctuaryAudio
        ),
        EcosystemModuleItem(
            "الأسطرلاب الإسلامي الذهبي", "Golden Islamic Astrolabe",
            "خريطة السماء الحية و١٥ نجماً عربياً أصيلاً بحساب الزمن النجمي", "Interactive Brass Astrolabe & 15 Historic Arabic Stars Live",
            Icons.Rounded.Explore, hubAmber, "hub_islamic_astrolabe", onOpenAstrolabe
        ),
        EcosystemModuleItem(
            "الكرة الأرضية ٣D والقبلة بالأقمار الصناعية", "Real 3D Satellite Earth & Qibla",
            "كرة أرضية زرقاء حقيقية مع تقريب فائق للأماكن والكعبة وقوس القبلة الذهبي", "Real Blue Satellite 3D Earth, Deep Street Zoom & Golden Qibla Arc",
            Icons.Rounded.Language, hubSky, "hub_cosmic_qibla_globe", onOpenCosmicGlobe
        ),
        EcosystemModuleItem(
            "دواء القلوب من القرآن", "Quranic Soul Remedy",
            "وصفات إيمانية بالصوت الحي وجلسة السكينة والتنفس بالتسبيح", "Emotional Quranic Prescriptions, Live Audio & Dhikr Halo",
            Icons.Rounded.Favorite, hubRose, "hub_quran_soul_remedy", onOpenSoulRemedy
        ),
        EcosystemModuleItem(
            "الآيات الكونية والأنبياء ٢٥", "Cosmic Signs & 25 Prophets",
            "الإعجاز الكوني والأمثال القرآنية وأطلس الأنبياء الـ٢٥ بالصوت", "Cosmic Signs, Parables & Complete 25 Prophets Atlas",
            Icons.Rounded.Science, hubGold, "hub_quran_miracles_prophets", onOpenMiraclesProphets
        ),
        EcosystemModuleItem(
            "مجرة القرآن والقراءات العشر", "Quran Root & Qira'at Universe",
            "مجرة الجذور الحية (٦٢٣٦ آية) + القراءات المتواترة صوتاً + السند الذهبي", "Living Root Galaxy (6,236 Ayahs) + 10 Qira'at + Sanad",
            Icons.Rounded.Hub, hubGold, "hub_quran_universe", onOpenQuranUniverse
        ),
        EcosystemModuleItem(
            "البث المباشر للحرمين ٢٤/٧", "Live Makkah & Madinah",
            "بث مباشر للكعبة والمسجد النبوي مع الطقس الحي", "24/7 Live Kaaba & Nabawi Streams + Weather",
            Icons.Rounded.LiveTv, Color(0xFFE53935), "hub_haramain_live", onOpenHaramainLive
        ),
        EcosystemModuleItem(
            "الباحث القرآني ومقارنة التفاسير", "Global Quran & Tafsir",
            "بحث حي في ٦٢٣٦ آية مع الميسر والجلالين والأوزبكية", "Search All 6,236 Ayahs + Multi-Tafsir & Audio",
            Icons.Rounded.TravelExplore, GoldPrimary, "hub_global_quran_search", onOpenGlobalQuranSearch
        ),
        EcosystemModuleItem(
            "صحيح البخاري ومسلم وتحفيظ الحديث", "Bukhari, Muslim & Hadith Hifz",
            "الصحيحان كاملاً + تحفيظ لطيف بالتكرار والإخفاء والتسميع الصوتي", "Full Sahihain + Gentle Hadith Memorization & Motivation",
            Icons.Rounded.MenuBook, EmeraldPrimary, "hub_live_hadith", onOpenLiveHadith
        ),
        EcosystemModuleItem(
            "إعراب وصرف القرآن", "Quran I'rab & Sarf",
            "تحليل إعرابي وصرفي كلمة بكلمة لـ ١١٤ سورة", "Word-by-Word Grammatical I'rab & Morphology",
            Icons.Rounded.Spellcheck, hubGold, "hub_quran_irab_sarf", onOpenQuranIrabSarf
        ),
        EcosystemModuleItem(
            "مرصد الهلال والقمر الحي", "Crescent Observatory",
            "عمر الهلال والمنازل الـ٢٨ ورؤية السماء وصلاة الكسوف", "Live 3D Moon, 28 Lunar Mansions & Sighting",
            Icons.Rounded.NightsStay, hubSky, "hub_crescent_observatory", onOpenCrescentObservatory
        ),
        EcosystemModuleItem(
            "نبض الأذان والقراءات النادرة", "Global Adhan & Qira'at",
            "مواقيت ١٢ عاصمة إسلامية حية + ورش وقالون والدوري والمجوّد", "12 Islamic Cities Live Adhan + Rare Qira'at Vault",
            Icons.Rounded.Public, hubEmerald, "hub_global_ummah_pulse", onOpenGlobalUmmahPulse
        ),
        EcosystemModuleItem(
            "متشابهات القرآن والضوابط", "Quran Mutashabihat Lab",
            "فروق الآيات المتشابهة + الضوابط الذهبية + ماسح ٦٢٣٦ آية", "Word-Level Verse Diffs, Hifz Rules & Live Scanner",
            Icons.Rounded.CompareArrows, GoldPrimary, "hub_quran_mutashabihat", onOpenMutashabihat
        ),
        EcosystemModuleItem(
            "أطلس السيرة النبوية والشمائل", "Seerah Atlas & Shama'il",
            "خريطة الهجرة بالمسافات الحقيقية + الشمائل وإحياء السنن", "Interactive Hijrah GPS Map, Seerah & Sunnah Revival",
            Icons.Rounded.HistoryEdu, EmeraldPrimary, "hub_seerah_atlas", onOpenSeerahAtlas
        )
    )

    Column(modifier = Modifier.fillMaxSize()) {
        NoorScreenHeader(
            title = L10n.pick(lang, "منظومة نور المتكاملة", "NOOR Islamic Ecosystem"),
            subtitle = L10n.pick(
                lang,
                "منصة إسلامية شاملة تعمل دون إنترنت بالكامل ومجانية دون اشتراكات",
                "Complete Offline-First Islamic Platform — Zero Subscriptions"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Noor3DFeatureIconTile(
                            icon = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            accentHint = GoldPrimary,
                            size = 48.dp,
                            cornerRadius = 24.dp,
                            iconSize = 24.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "جاهز للعمل المحلي الكامل", "100% Offline-Ready Ecosystem"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "حلقات: ${circles.size} · طلاب: ${students.size} · كتب: ${books.size} · معرفة ذكية: ${aiKb.size} · ختمات: ${khatmPlans.size}",
                                    "Circles: ${circles.size} · Students: ${students.size} · Books: ${books.size} · AI KB: ${aiKb.size} · Khatm: ${khatmPlans.size}"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (activeAdCards.any { it.placement == AdPlacement.ECOSYSTEM_HUB.key }) {
                item(key = "ecosystem_hub_ad_cards") {
                    NoorAdCardBannerSection(
                        adCards = activeAdCards,
                        placement = AdPlacement.ECOSYSTEM_HUB,
                        onImpression = onAdImpression,
                        onClick = onAdClick
                    )
                }
            }

            item {
                NoorSectionHeader(
                    title = L10n.pick(lang, "الرفقاء اليوميون النادرون (العمرة، السفر، الرواتب، الرحم)", "Signature Daily Companions")
                )
            }
            item {
                ModuleGrid(items = signatureCompanions)
            }

            item {
                NoorSectionHeader(
                    title = L10n.pick(lang, "السكينة والحصن والبيت (الرقية، الخفين، الجمعة، الأسرة)", "Serenity, Shield & Blessed Home")
                )
            }
            item {
                ModuleGrid(items = serenityAndHomeCompanions)
            }

            item {
                NoorSectionHeader(
                    title = L10n.pick(lang, "المتقدمون: الإبراء والتدبر والمواسم والسنن", "Advanced: Accountability, Tadabbur & Seasons")
                )
            }
            item {
                ModuleGrid(items = advancedSanctuaryCompanions)
            }

            item {
                NoorSectionHeader(
                    title = L10n.pick(lang, "الميزات الحية بالإنترنت (الحرمين، الباحث القرآني، الموسوعة)", "Live Online Super-Features")
                )
            }
            item {
                ModuleGrid(items = liveOnlineFeatures)
            }

            item {
                NoorSectionHeader(
                    title = L10n.pick(lang, "الأدوات الإسلامية الأساسية (الزكاة، الأسماء، الأدلة)", "Essential Daily Islamic Tools")
                )
            }
            item {
                ModuleGrid(items = essentialIslamicTools)
            }

            item {
                NoorSectionHeader(
                    title = L10n.pick(lang, "الأنظمة الأساسية (الحلقات والحفظ والذكاء والمكتبة)", "Core Learning Systems")
                )
            }
            item {
                ModuleGrid(items = coreLearning)
            }

            item {
                NoorSectionHeader(
                    title = L10n.pick(lang, "التعليم والعبادات والأسرة", "Quran Education, Worship & Family")
                )
            }
            item {
                ModuleGrid(items = quranAndEducation)
            }

            item {
                NoorSectionHeader(
                    title = L10n.pick(lang, "المراجع الإسلامية والإدارة المحلية", "Islamic References & Local Admin")
                )
            }
            item {
                ModuleGrid(items = referencesAndAdmin)
            }
        }
    }
}

@Composable
private fun ModuleGrid(items: List<EcosystemModuleItem>) {
    val lang = LocalAppLanguage.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(item.testTag),
                        contentPadding = PaddingValues(14.dp),
                        onClick = item.onClick
                    ) {
                        Noor3DFeatureIconTile(
                            icon = item.icon,
                            contentDescription = item.titleEn,
                            accentHint = item.accent,
                            size = 44.dp,
                            cornerRadius = 14.dp,
                            iconSize = 23.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = L10n.pick(lang, item.titleAr, item.titleEn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = L10n.pick(lang, item.subtitleAr, item.subtitleEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
