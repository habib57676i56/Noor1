package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext

enum class NoorPackCategoryFolder(
    val folderName: String,
    val titleAr: String,
    val titleEn: String
) {
    ALL(
        folderName = "all",
        titleAr = "الكل (٥٦)",
        titleEn = "All (56)"
    ),
    CORE_WORSHIP(
        folderName = "01_core_worship",
        titleAr = "العبادة اليومية",
        titleEn = "Core Worship"
    ),
    QURAN_SCIENCES(
        folderName = "02_quran_sciences",
        titleAr = "علوم القرآن",
        titleEn = "Quran Sciences"
    ),
    HADITH_KNOWLEDGE(
        folderName = "03_hadith_knowledge",
        titleAr = "الحديث والمعرفة",
        titleEn = "Hadith & Knowledge"
    ),
    ASTRONOMY_PLACES(
        folderName = "04_astronomy_places",
        titleAr = "الفلك والمشاعر",
        titleEn = "Astronomy & Places"
    ),
    MEDIA_TOOLS_COMMUNITY(
        folderName = "05_media_tools_community",
        titleAr = "الصوتيات والمجتمع",
        titleEn = "Media & Community"
    ),
    WORSHIP_LIFE_SYSTEM(
        folderName = "06_worship_life_system",
        titleAr = "التطوير والإدارة",
        titleEn = "Life & System"
    ),
    ADAPTIVE_LAUNCHER(
        folderName = "07_adaptive_launcher",
        titleAr = "أيقونة التشغيل",
        titleEn = "Adaptive Launcher"
    )
}

data class NoorPackIconSpec(
    val id: String,
    val number: Int,
    val folder: NoorPackCategoryFolder,
    val fileName: String,
    val assetPath: String,
    val titleAr: String,
    val titleEn: String,
    val keywords: List<String> = emptyList()
)

/**
 * Complete catalog & GPU-cached loader for the 56-icon 512x512 Transparent PNG
 * Emerald Green + Metallic Gold 3D Glassmorphism CGI Icon Pack.
 */
object NoorPremium3DIconPackCatalog {

    const val PACK_VERSION = "1.0.0"
    const val RESOLUTION_PX = 512

    private val bitmapCache = LruCache<String, ImageBitmap>(72)

    val allIcons: List<NoorPackIconSpec> = listOf(
        // 01_core_worship (8 icons)
        NoorPackIconSpec("quran", 1, NoorPackCategoryFolder.CORE_WORSHIP, "ic_pack_01_quran.png", "noor_3d_icon_pack/01_core_worship/ic_pack_01_quran.png", "القرآن الكريم", "Holy Quran", listOf("menubook", "autostories", "quran", "mushaf")),
        NoorPackIconSpec("prayer_times", 2, NoorPackCategoryFolder.CORE_WORSHIP, "ic_pack_02_prayer_times.png", "noor_3d_icon_pack/01_core_worship/ic_pack_02_prayer_times.png", "مواقيت الصلاة", "Prayer Times", listOf("schedule", "accesstime", "timer", "prayer")),
        NoorPackIconSpec("qibla_compass", 3, NoorPackCategoryFolder.CORE_WORSHIP, "ic_pack_03_qibla_compass.png", "noor_3d_icon_pack/01_core_worship/ic_pack_03_qibla_compass.png", "اتجاه القبلة", "Qibla Compass", listOf("explore", "compasscalibration", "directions", "qibla")),
        NoorPackIconSpec("tasbih", 4, NoorPackCategoryFolder.CORE_WORSHIP, "ic_pack_04_tasbih.png", "noor_3d_icon_pack/01_core_worship/ic_pack_04_tasbih.png", "المسبحة ٣D", "Tasbih Beads", listOf("touchapp", "tasbih", "beads")),
        NoorPackIconSpec("adhkar", 5, NoorPackCategoryFolder.CORE_WORSHIP, "ic_pack_05_adhkar.png", "noor_3d_icon_pack/01_core_worship/ic_pack_05_adhkar.png", "حصن المسلم والأذكار", "Daily Adhkar", listOf("shield", "verifieduser", "home", "adhkar")),
        NoorPackIconSpec("morning_adhkar", 6, NoorPackCategoryFolder.CORE_WORSHIP, "ic_pack_06_morning_adhkar.png", "noor_3d_icon_pack/01_core_worship/ic_pack_06_morning_adhkar.png", "أذكار الصباح", "Morning Adhkar", listOf("wbsunny", "lightmode", "brightness5", "brightness6", "wbtwilight")),
        NoorPackIconSpec("evening_adhkar", 7, NoorPackCategoryFolder.CORE_WORSHIP, "ic_pack_07_evening_adhkar.png", "noor_3d_icon_pack/01_core_worship/ic_pack_07_evening_adhkar.png", "أذكار المساء", "Evening Adhkar", listOf("nightsstay", "bedtime", "darkmode", "brightness2", "brightness3")),
        NoorPackIconSpec("adhan_alerts", 8, NoorPackCategoryFolder.CORE_WORSHIP, "ic_pack_08_adhan_alerts.png", "noor_3d_icon_pack/01_core_worship/ic_pack_08_adhan_alerts.png", "تنبيهات الأذان", "Adhan & Alerts", listOf("notifications", "notificationsactive", "alarm", "campaign")),

        // 02_quran_sciences (12 icons)
        NoorPackIconSpec("tafseer", 9, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_09_tafseer.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_09_tafseer.png", "التفسير الميسر", "Quran Tafseer", listOf("factcheck", "description", "tafseer")),
        NoorPackIconSpec("tajweed", 10, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_10_tajweed.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_10_tajweed.png", "أحكام التجويد", "Tajweed Rules", listOf("recordvoiceover", "tajweed")),
        NoorPackIconSpec("hifz_ai", 11, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_11_hifz_ai.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_11_hifz_ai.png", "الحفظ والتسميع الذكي", "Smart Hifz", listOf("mic", "hifz")),
        NoorPackIconSpec("hifz_sm2", 12, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_12_hifz_sm2.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_12_hifz_sm2.png", "المراجعة المتباعدة SM-2", "Spaced Repetition", listOf("timeline", "speed", "sm2")),
        NoorPackIconSpec("makharij", 13, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_13_makharij.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_13_makharij.png", "مخارج الحروف", "Makharij Lab", listOf("school", "makharij")),
        NoorPackIconSpec("maqamat", 14, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_14_maqamat.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_14_maqamat.png", "أكاديمية المقامات", "Maqamat Academy", listOf("graphiceq", "musicnote", "maqamat")),
        NoorPackIconSpec("waqf_breath", 15, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_15_waqf_breath.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_15_waqf_breath.png", "معمل الوقف والنَّفَس", "Waqf & Breath Lab", listOf("air", "waves", "waqf")),
        NoorPackIconSpec("mutashabihat", 16, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_16_mutashabihat.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_16_mutashabihat.png", "متشابهات القرآن", "Mutashabihat", listOf("comparearrows", "swaphoriz", "swapvert")),
        NoorPackIconSpec("irab_sarf", 17, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_17_irab_sarf.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_17_irab_sarf.png", "إعراب وصرف القرآن", "Quran I'rab & Sarf", listOf("spellcheck", "textfields", "irab")),
        NoorPackIconSpec("asbab_nuzul", 18, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_18_asbab_nuzul.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_18_asbab_nuzul.png", "أسباب النزول", "Asbab al-Nuzul", listOf("history", "asbab")),
        NoorPackIconSpec("sanad_tree", 19, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_19_sanad_tree.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_19_sanad_tree.png", "الإسناد والقراءات العشر", "Sanad & 10 Qira'at", listOf("accounttree", "hub", "sanad")),
        NoorPackIconSpec("global_search", 20, NoorPackCategoryFolder.QURAN_SCIENCES, "ic_pack_20_global_search.png", "noor_3d_icon_pack/02_quran_sciences/ic_pack_20_global_search.png", "الباحث القرآني الشامل", "Global Quran Search", listOf("search", "travelexplore")),

        // 03_hadith_knowledge (8 icons)
        NoorPackIconSpec("hadith", 21, NoorPackCategoryFolder.HADITH_KNOWLEDGE, "ic_pack_21_hadith.png", "noor_3d_icon_pack/03_hadith_knowledge/ic_pack_21_hadith.png", "الأحاديث النبوية", "Authentic Hadith", listOf("book", "librarybooks", "hadith")),
        NoorPackIconSpec("sahihain", 22, NoorPackCategoryFolder.HADITH_KNOWLEDGE, "ic_pack_22_sahihain.png", "noor_3d_icon_pack/03_hadith_knowledge/ic_pack_22_sahihain.png", "صحيح البخاري ومسلم", "Sahihain Vault", listOf("verified", "sahihain")),
        NoorPackIconSpec("duaa", 23, NoorPackCategoryFolder.HADITH_KNOWLEDGE, "ic_pack_23_duaa.png", "noor_3d_icon_pack/03_hadith_knowledge/ic_pack_23_duaa.png", "الأدعية المأثورة", "Prophetic Duas", listOf("volunteeractivism", "duaa")),
        NoorPackIconSpec("asma_ul_husna", 24, NoorPackCategoryFolder.HADITH_KNOWLEDGE, "ic_pack_24_asma_ul_husna.png", "noor_3d_icon_pack/03_hadith_knowledge/ic_pack_24_asma_ul_husna.png", "أسماء الله الحسنى", "99 Names of Allah", listOf("autoawesome", "diamond", "star")),
        NoorPackIconSpec("islamic_library", 25, NoorPackCategoryFolder.HADITH_KNOWLEDGE, "ic_pack_25_islamic_library.png", "noor_3d_icon_pack/03_hadith_knowledge/ic_pack_25_islamic_library.png", "المكتبة الإسلامية", "Islamic Library", listOf("locallibrary", "library")),
        NoorPackIconSpec("seerah_atlas", 26, NoorPackCategoryFolder.HADITH_KNOWLEDGE, "ic_pack_26_seerah_atlas.png", "noor_3d_icon_pack/03_hadith_knowledge/ic_pack_26_seerah_atlas.png", "أطلس السيرة النبوية", "Seerah Atlas", listOf("historyedu", "map", "seerah")),
        NoorPackIconSpec("prophets_miracles", 27, NoorPackCategoryFolder.HADITH_KNOWLEDGE, "ic_pack_27_prophets_miracles.png", "noor_3d_icon_pack/03_hadith_knowledge/ic_pack_27_prophets_miracles.png", "الآيات الكونية والأنبياء", "Prophets & Signs", listOf("science", "lightbulb", "tipsandupdates")),
        NoorPackIconSpec("local_ai", 28, NoorPackCategoryFolder.HADITH_KNOWLEDGE, "ic_pack_28_local_ai.png", "noor_3d_icon_pack/03_hadith_knowledge/ic_pack_28_local_ai.png", "نور الذكي المحلي", "Offline Smart AI", listOf("psychology", "autofixhigh", "chat", "forum")),

        // 04_astronomy_places (8 icons)
        NoorPackIconSpec("mosques", 29, NoorPackCategoryFolder.ASTRONOMY_PLACES, "ic_pack_29_mosques.png", "noor_3d_icon_pack/04_astronomy_places/ic_pack_29_mosques.png", "المساجد القريبة", "Nearby Mosques", listOf("mosque", "locationon", "mylocation", "locationcity")),
        NoorPackIconSpec("haramain_live", 30, NoorPackCategoryFolder.ASTRONOMY_PLACES, "ic_pack_30_haramain_live.png", "noor_3d_icon_pack/04_astronomy_places/ic_pack_30_haramain_live.png", "البث المباشر للحرمين", "Live Haramain", listOf("livetv", "videocall")),
        NoorPackIconSpec("hijri_calendar", 31, NoorPackCategoryFolder.ASTRONOMY_PLACES, "ic_pack_31_hijri_calendar.png", "noor_3d_icon_pack/04_astronomy_places/ic_pack_31_hijri_calendar.png", "التقويم الهجري", "Hijri Calendar", listOf("calendarmonth", "event")),
        NoorPackIconSpec("crescent_moon", 32, NoorPackCategoryFolder.ASTRONOMY_PLACES, "ic_pack_32_crescent_moon.png", "noor_3d_icon_pack/04_astronomy_places/ic_pack_32_crescent_moon.png", "مرصد الهلال والكسوف", "Crescent & Eclipse", listOf("crescent", "eclipse")),
        NoorPackIconSpec("sundial_shadow", 33, NoorPackCategoryFolder.ASTRONOMY_PLACES, "ic_pack_33_sundial_shadow.png", "noor_3d_icon_pack/04_astronomy_places/ic_pack_33_sundial_shadow.png", "المزولة الشمسية النبوية", "Prophetic Sundial", listOf("sundial", "shadow", "thermostat")),
        NoorPackIconSpec("astrolabe", 34, NoorPackCategoryFolder.ASTRONOMY_PLACES, "ic_pack_34_astrolabe.png", "noor_3d_icon_pack/04_astronomy_places/ic_pack_34_astrolabe.png", "الأسطرلاب الذهبي", "Golden Astrolabe", listOf("astrolabe", "architecture")),
        NoorPackIconSpec("cosmic_globe", 35, NoorPackCategoryFolder.ASTRONOMY_PLACES, "ic_pack_35_cosmic_globe.png", "noor_3d_icon_pack/04_astronomy_places/ic_pack_35_cosmic_globe.png", "الكرة الأرضية ٣D", "3D Satellite Qibla", listOf("public", "language", "satellitealt", "translate")),
        NoorPackIconSpec("sacred_meeqat", 36, NoorPackCategoryFolder.ASTRONOMY_PLACES, "ic_pack_36_sacred_meeqat.png", "noor_3d_icon_pack/04_astronomy_places/ic_pack_36_sacred_meeqat.png", "مقياس الثلث الأخير", "Sacred Meeqat", listOf("meeqat", "lockclock")),

        // 05_media_tools_community (10 icons)
        NoorPackIconSpec("audio_library", 37, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_37_audio_library.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_37_audio_library.png", "المكتبة الصوتية", "Audio Recitations", listOf("headphones", "audiofile", "playlistplay")),
        NoorPackIconSpec("quran_radio", 38, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_38_quran_radio.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_38_quran_radio.png", "إذاعة القرآن الكريم", "Quran Radio", listOf("radio")),
        NoorPackIconSpec("sanctuary_audio", 39, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_39_sanctuary_audio.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_39_sanctuary_audio.png", "واحة السكينة الصوتية", "Acoustic Sanctuary", listOf("spa", "selfimprovement")),
        NoorPackIconSpec("halaqat", 40, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_40_halaqat.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_40_halaqat.png", "حلقات نور القرآنية", "Quran Circles", listOf("groups", "group", "people")),
        NoorPackIconSpec("shared_khatm", 41, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_41_shared_khatm.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_41_shared_khatm.png", "الختمة الجماعية", "Family Khatm", listOf("groupadd", "personadd")),
        NoorPackIconSpec("khatm_fasting", 42, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_42_khatm_fasting.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_42_khatm_fasting.png", "الختمة وصيام السنة", "Khatm & Fasting", listOf("doneall", "checklist", "restaurant")),
        NoorPackIconSpec("zakat_calc", 43, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_43_zakat_calc.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_43_zakat_calc.png", "حاسبة الزكاة", "Zakat Calculator", listOf("calculate", "accountbalancewallet")),
        NoorPackIconSpec("mirath_calc", 44, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_44_mirath_calc.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_44_mirath_calc.png", "حاسبة المواريث", "Mirath Calculator", listOf("gavel", "mirath")),
        NoorPackIconSpec("kids_noor", 45, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_45_kids_noor.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_45_kids_noor.png", "نور للأطفال", "NOOR Kids", listOf("childcare", "kids")),
        NoorPackIconSpec("videos_noor", 46, NoorPackCategoryFolder.MEDIA_TOOLS_COMMUNITY, "ic_pack_46_videos_noor.png", "noor_3d_icon_pack/05_media_tools_community/ic_pack_46_videos_noor.png", "مرئيات نور", "NOOR Videos", listOf("ondemandvideo", "videolibrary")),

        // 06_worship_life_system (10 icons)
        NoorPackIconSpec("qada_prayers", 47, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_47_qada_prayers.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_47_qada_prayers.png", "قضاء الصلوات", "Missed Prayers", listOf("eventrepeat", "restore")),
        NoorPackIconSpec("worship_guides", 48, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_48_worship_guides.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_48_worship_guides.png", "الوضوء والعمرة والرقية", "Worship Guides", listOf("waterdrop", "flighttakeoff", "healing", "healthandsafety")),
        NoorPackIconSpec("soul_remedy", 49, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_49_soul_remedy.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_49_soul_remedy.png", "دواء القلوب", "Soul Remedy", listOf("favorite", "favoriteborder", "localhospital")),
        NoorPackIconSpec("muhasabah", 50, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_50_muhasabah.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_50_muhasabah.png", "محاسبة النفس", "Heart Muhasabah", listOf("insights", "assessment")),
        NoorPackIconSpec("card_calligraphy", 51, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_51_card_calligraphy.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_51_card_calligraphy.png", "الخط العربي والبطاقات", "Calligraphy Studio", listOf("brush", "palette", "style", "wallpaper", "image")),
        NoorPackIconSpec("stats_wrapped", 52, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_52_stats_wrapped.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_52_stats_wrapped.png", "إحصائيات العبادة", "Worship Analytics", listOf("trendingup", "localfiredepartment")),
        NoorPackIconSpec("competitions", 53, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_53_competitions.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_53_competitions.png", "المسابقات والشهادات", "Competitions", listOf("emojievents", "workspacepremium", "militarytech", "quiz")),
        NoorPackIconSpec("notes_bookmarks", 54, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_54_notes_bookmarks.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_54_notes_bookmarks.png", "الملاحظات والمرجعيات", "Notes & Bookmarks", listOf("editnote", "edit", "bookmark", "bookmarkadd", "bookmarkadded", "bookmarkborder", "pushpin")),
        NoorPackIconSpec("settings_security", 55, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_55_settings_security.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_55_settings_security.png", "الإعدادات والحماية", "Settings & Security", listOf("settings", "lock", "security", "tune", "backup", "storage", "clouddone", "clouddownload", "systemupdate", "download")),
        NoorPackIconSpec("super_admin", 56, NoorPackCategoryFolder.WORSHIP_LIFE_SYSTEM, "ic_pack_56_super_admin.png", "noor_3d_icon_pack/06_worship_life_system/ic_pack_56_super_admin.png", "استوديو السوبر أدمن", "Super Admin Studio", listOf("adminpanelsettings", "dashboard", "dashboardcustomize", "widgets", "layers", "build", "flag", "supportagent"))
    )

    val adaptiveLauncherAssets: List<NoorPackIconSpec> = listOf(
        NoorPackIconSpec("launcher_fg", 57, NoorPackCategoryFolder.ADAPTIVE_LAUNCHER, "ic_launcher_foreground_512.png", "noor_3d_icon_pack/07_adaptive_launcher/ic_launcher_foreground_512.png", "طبقة الأيقونة الأمامية", "Adaptive Foreground", emptyList()),
        NoorPackIconSpec("launcher_bg", 58, NoorPackCategoryFolder.ADAPTIVE_LAUNCHER, "ic_launcher_background_512.png", "noor_3d_icon_pack/07_adaptive_launcher/ic_launcher_background_512.png", "خلفية الزمرد الذهبية", "Adaptive Background", emptyList()),
        NoorPackIconSpec("launcher_round", 59, NoorPackCategoryFolder.ADAPTIVE_LAUNCHER, "ic_launcher_round_preview_512.png", "noor_3d_icon_pack/07_adaptive_launcher/ic_launcher_round_preview_512.png", "معاينة الأيقونة الدائرية", "Adaptive Round Icon", emptyList())
    )

    private val keywordLookup: Map<String, String> by lazy {
        buildMap {
            allIcons.forEach { spec ->
                spec.keywords.forEach { kw ->
                    putIfAbsent(kw.lowercase(), spec.assetPath)
                }
                putIfAbsent(spec.id.lowercase(), spec.assetPath)
            }
        }
    }

    private val microUiControls = setOf(
        "arrowback", "arrowforward", "keyboardarrowleft", "keyboardarrowright",
        "keyboardarrowup", "keyboardarrowdown", "expandless", "expandmore",
        "close", "cancel", "add", "remove", "morevert", "check", "playarrow",
        "pause", "stop", "skipnext", "skipprevious", "fastforward", "fastrewind",
        "forward10", "replay", "replay10", "volumeup", "volumeoff", "fullscreen",
        "fullscreenexit", "zoomin", "zoomout", "contentcopy", "radiobuttonunchecked",
        "visibility", "visibilityoff", "textincrease", "textdecrease", "clear",
        "openinnew", "send", "reply", "delete", "deleteoutline", "deleteforever",
        "deletesweep", "cleaningservices", "refresh", "sync", "logout", "login"
    )

    /**
     * Resolves an inline Material Icon vector name to one of the 56 CGI 512x512 PNG paths.
     * Returns `null` for tiny directional chevrons / transport controls so buttons keep high-legibility controls.
     */
    fun resolveInlineIconAssetPath(iconName: String): String? {
        val norm = normalizeIconToken(iconName)
        if (norm.isEmpty() || norm in microUiControls) return null
        return lookupByNormalizedName(norm)
    }

    /**
     * Resolves any Feature Card / Hub Tile vector icon to one of the 56 CGI 512x512 PNG paths (always non-null).
     */
    fun resolveFeatureTileAssetPath(iconName: String): String {
        val norm = normalizeIconToken(iconName)
        return lookupByNormalizedName(norm) ?: allIcons.first().assetPath
    }

    private fun lookupByNormalizedName(norm: String): String? {
        keywordLookup[norm]?.let { return it }
        return when {
            norm.contains("quran") || norm.contains("menubook") || norm.contains("stories") -> allIcons[0].assetPath
            norm.contains("schedule") || norm.contains("time") -> allIcons[1].assetPath
            norm.contains("explore") || norm.contains("compass") || norm.contains("direction") -> allIcons[2].assetPath
            norm.contains("touch") || norm.contains("beads") -> allIcons[3].assetPath
            norm.contains("sun") || norm.contains("twilight") || norm.contains("lightmode") -> allIcons[5].assetPath
            norm.contains("night") || norm.contains("moon") || norm.contains("bedtime") || norm.contains("darkmode") -> allIcons[6].assetPath
            norm.contains("notif") || norm.contains("alarm") || norm.contains("campaign") -> allIcons[7].assetPath
            norm.contains("factcheck") || norm.contains("tafs") -> allIcons[8].assetPath
            norm.contains("recordvoice") || norm.contains("tajweed") -> allIcons[9].assetPath
            norm.contains("mic") -> allIcons[10].assetPath
            norm.contains("timeline") || norm.contains("speed") -> allIcons[11].assetPath
            norm.contains("school") -> allIcons[12].assetPath
            norm.contains("graphic") || norm.contains("music") -> allIcons[13].assetPath
            norm.contains("air") || norm.contains("wave") -> allIcons[14].assetPath
            norm.contains("compare") || norm.contains("swap") -> allIcons[15].assetPath
            norm.contains("spell") || norm.contains("text") -> allIcons[16].assetPath
            norm.contains("history") && !norm.contains("edu") -> allIcons[17].assetPath
            norm.contains("tree") || norm.contains("hub") -> allIcons[18].assetPath
            norm.contains("search") -> allIcons[19].assetPath
            norm.contains("book") && !norm.contains("mark") -> allIcons[20].assetPath
            norm.contains("verified") -> allIcons[21].assetPath
            norm.contains("volunteer") -> allIcons[22].assetPath
            norm.contains("awesome") || norm.contains("star") || norm.contains("diamond") -> allIcons[23].assetPath
            norm.contains("library") -> allIcons[24].assetPath
            norm.contains("historyedu") || norm.contains("map") -> allIcons[25].assetPath
            norm.contains("science") || norm.contains("bulb") || norm.contains("tips") -> allIcons[26].assetPath
            norm.contains("psych") || norm.contains("chat") || norm.contains("forum") -> allIcons[27].assetPath
            norm.contains("mosque") || norm.contains("location") -> allIcons[28].assetPath
            norm.contains("livetv") -> allIcons[29].assetPath
            norm.contains("calendar") || norm.contains("event") && !norm.contains("repeat") -> allIcons[30].assetPath
            norm.contains("public") || norm.contains("language") || norm.contains("satellite") || norm.contains("translate") -> allIcons[34].assetPath
            norm.contains("headphone") || norm.contains("audio") || norm.contains("playlist") -> allIcons[36].assetPath
            norm.contains("radio") -> allIcons[37].assetPath
            norm.contains("spa") || norm.contains("selfimprovement") -> allIcons[38].assetPath
            norm.contains("group") || norm.contains("people") || norm.contains("person") -> allIcons[39].assetPath
            norm.contains("calc") || norm.contains("wallet") -> allIcons[42].assetPath
            norm.contains("gavel") -> allIcons[43].assetPath
            norm.contains("child") -> allIcons[44].assetPath
            norm.contains("video") -> allIcons[45].assetPath
            norm.contains("repeat") || norm.contains("restore") -> allIcons[46].assetPath
            norm.contains("water") || norm.contains("flight") || norm.contains("heal") || norm.contains("health") -> allIcons[47].assetPath
            norm.contains("favorite") || norm.contains("heart") -> allIcons[48].assetPath
            norm.contains("insight") || norm.contains("assess") -> allIcons[49].assetPath
            norm.contains("brush") || norm.contains("palette") || norm.contains("style") || norm.contains("wallpaper") -> allIcons[50].assetPath
            norm.contains("trend") || norm.contains("fire") -> allIcons[51].assetPath
            norm.contains("emoji") || norm.contains("trophy") || norm.contains("quiz") || norm.contains("military") || norm.contains("workspace") -> allIcons[52].assetPath
            norm.contains("edit") || norm.contains("note") || norm.contains("bookmark") -> allIcons[53].assetPath
            norm.contains("setting") || norm.contains("lock") || norm.contains("security") || norm.contains("tune") || norm.contains("cloud") || norm.contains("storage") -> allIcons[54].assetPath
            norm.contains("admin") || norm.contains("dashboard") || norm.contains("widget") || norm.contains("layer") || norm.contains("build") -> allIcons[55].assetPath
            else -> null
        }
    }

    private fun normalizeIconToken(iconName: String): String =
        iconName.substringAfterLast('.').lowercase().replace("_", "").replace("-", "").trim()

    fun loadBitmapFromAssets(
        context: Context,
        assetPath: String,
        sampleSize: Int = 2
    ): ImageBitmap? {
        val key = "$assetPath|s$sampleSize"
        bitmapCache.get(key)?.let { return it }
        return runCatching {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize.coerceAtLeast(1)
            }
            val bmp = context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@runCatching null
            val imageBitmap = bmp.asImageBitmap()
            imageBitmap.prepareToDraw()
            bitmapCache.put(key, imageBitmap)
            imageBitmap
        }.getOrNull()
    }

    @Composable
    fun rememberPackIconBitmap(
        assetPath: String,
        sampleSize: Int = 2
    ): ImageBitmap? {
        val context = LocalContext.current
        return remember(assetPath, sampleSize) {
            loadBitmapFromAssets(context, assetPath, sampleSize)
        }
    }

    fun iconsForFolder(folder: NoorPackCategoryFolder): List<NoorPackIconSpec> = when (folder) {
        NoorPackCategoryFolder.ALL -> allIcons
        NoorPackCategoryFolder.ADAPTIVE_LAUNCHER -> adaptiveLauncherAssets
        else -> allIcons.filter { it.folder == folder }
    }
}
