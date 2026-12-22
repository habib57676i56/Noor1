package com.example.domain.model

import java.util.Locale

enum class AppLanguage(val code: String) {
    ARABIC("ar"),
    ENGLISH("en"),
    UZBEK("uz"),
    RUSSIAN("ru");

    val isRtl: Boolean get() = this == ARABIC

    companion object {
        fun fromSystemLocale(locale: Locale = Locale.getDefault()): AppLanguage {
            val lang = locale.language.lowercase(Locale.US)
            return when {
                lang == "ar" || lang.startsWith("ar-") || lang.startsWith("ar_") -> ARABIC
                lang == "uz" || lang.startsWith("uz-") || lang.startsWith("uz_") -> UZBEK
                lang == "ru" || lang.startsWith("ru-") || lang.startsWith("ru_") -> RUSSIAN
                else -> ENGLISH
            }
        }

        fun fromCode(code: String?): AppLanguage {
            if (code.isNullOrBlank()) return fromSystemLocale()
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
                ?: fromSystemLocale()
        }
    }
}

enum class ThemeMode(val key: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class PrayerName(val key: String, val isFard: Boolean) {
    FAJR("fajr", true),
    SUNRISE("sunrise", false),
    DHUHR("dhuhr", true),
    ASR("asr", true),
    MAGHRIB("maghrib", true),
    ISHA("isha", true);

    companion object {
        val fardPrayers: List<PrayerName> = entries.filter { it.isFard }
        fun fromKey(key: String): PrayerName =
            entries.firstOrNull { it.key == key } ?: FAJR
    }
}

enum class CalculationMethod(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaIntervalMinutes: Int = 0,
    val aladhanMethodId: Int = 3,
    val defaultOffsets: PrayerMinuteOffsets = PrayerMinuteOffsets(),
    val aladhanMethodSettings: String? = null,
    val aladhanTune: String? = null
) {
    SYRIA(
        "syria",
        "وزارة الأوقاف السورية",
        "Syrian Ministry of Endowments",
        18.0,
        17.0,
        0,
        3,
        PrayerMinuteOffsets(fajr = 0, sunrise = 0, dhuhr = 1, asr = 1, maghrib = 3, isha = 0),
        aladhanTune = "0,0,0,1,1,3,0,0,0"
    ),
    UMM_AL_QURA("umm_al_qura", "أم القرى (مكة المكرمة)", "Umm al-Qura (Makkah)", 18.5, 0.0, 90, 4),
    MWL("mwl", "رابطة العالم الإسلامي", "Muslim World League", 18.0, 17.0, 0, 3),
    EGYPT("egypt", "الهيئة المصرية العامة للمساحة", "Egyptian General Authority", 19.5, 17.5, 0, 5),
    JORDAN("jordan", "وزارة الأوقاف الأردنية", "Ministry of Awqaf, Jordan", 18.0, 18.0, 0, 23),
    KARACHI("karachi", "جامعة العلوم الإسلامية بكراتشي", "Univ. of Islamic Sciences, Karachi", 18.0, 18.0, 0, 1),
    ISNA("isna", "الجمعية الإسلامية لأمريكا الشمالية", "ISNA (North America)", 15.0, 15.0, 0, 2),
    DUBAI("dubai", "دائرة الشؤون الإسلامية بدبي", "Dubai / UAE", 18.2, 18.2, 0, 16),
    QATAR("qatar", "قطر", "Qatar", 18.0, 0.0, 90, 10),
    KUWAIT("kuwait", "الكويت", "Kuwait", 18.0, 17.5, 0, 9),
    TURKEY(
        "turkey",
        "رئاسة الشؤون الدينية التركية (ديانت)",
        "Diyanet (Turkey)",
        18.0,
        17.0,
        0,
        13,
        PrayerMinuteOffsets(sunrise = -7, dhuhr = 5, asr = 4, maghrib = 7)
    ),
    RUSSIA("russia", "الإدارة الدينية لمسلمي روسيا", "Spiritual Admin. of Muslims of Russia", 16.0, 15.0, 0, 14),
    UZBEKISTAN(
        "uzbekistan",
        "إدارة مسلمي أوزبكستان وآسيا الوسطى",
        "Muslim Board of Uzbekistan",
        15.0,
        15.0,
        0,
        99,
        aladhanMethodSettings = "15,null,15"
    ),
    MOROCCO("morocco", "وزارة الأوقاف والشؤون الإسلامية (المغرب)", "Morocco Ministry of Habous", 19.0, 17.0, 0, 21),
    ALGERIA("algeria", "وزارة الشؤون الدينية (الجزائر)", "Algeria Ministry of Religious Affairs", 18.0, 17.0, 0, 19),
    TUNISIA("tunisia", "وزارة الشؤون الدينية (تونس)", "Tunisia Ministry of Religious Affairs", 18.0, 18.0, 0, 18),
    INDONESIA("indonesia", "وزارة الشؤون الدينية (إندونيسيا)", "KEMENAG (Indonesia)", 20.0, 18.0, 0, 20),
    MALAYSIA("malaysia", "جاكيم (ماليزيا)", "JAKIM (Malaysia)", 20.0, 18.0, 0, 17),
    SINGAPORE("singapore", "المجلس الإسلامي السنغافوري (MUIS)", "MUIS (Singapore)", 20.0, 18.0, 0, 11),
    FRANCE("france", "اتحاد المنظمات الإسلامية بفرنسا (UOIF)", "UOIF (France)", 12.0, 12.0, 0, 12);

    companion object {
        fun fromKey(key: String?): CalculationMethod =
            entries.firstOrNull { it.key == key } ?: UMM_AL_QURA
    }
}

enum class AsrMadhhab(
    val key: String,
    val shadowFactor: Double,
    val aladhanSchool: Int,
    val nameAr: String,
    val nameEn: String
) {
    SHAFI("shafi", 1.0, 0, "الجمهور (الشافعي والمالكي والحنبلي)", "Standard (Shafi'i, Maliki, Hanbali)"),
    HANAFI("hanafi", 2.0, 1, "المذهب الحنفي", "Hanafi");

    companion object {
        fun fromKey(key: String?): AsrMadhhab =
            entries.firstOrNull { it.key == key } ?: SHAFI
    }
}

data class CityLocation(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val countryAr: String,
    val countryEn: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    val countryCode: String = "",
    val elevationMeters: Double = 0.0,
    val accuracyMeters: Float = 0f
)

data class PrayerMinuteOffsets(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
)

data class IqamahDelays(
    val enabled: Boolean = false,
    val mosqueName: String = "",
    val fajr: Int = 20,
    val dhuhr: Int = 15,
    val asr: Int = 15,
    val maghrib: Int = 10,
    val isha: Int = 15
) {
    fun delayFor(prayer: PrayerName): Int = when (prayer) {
        PrayerName.FAJR -> fajr
        PrayerName.DHUHR -> dhuhr
        PrayerName.ASR -> asr
        PrayerName.MAGHRIB -> maghrib
        PrayerName.ISHA -> isha
        PrayerName.SUNRISE -> 0
    }
}

data class DailyPrayerSchedule(
    val dateKey: String,
    val epochDay: Long,
    val fajrMillis: Long,
    val sunriseMillis: Long,
    val dhuhrMillis: Long,
    val asrMillis: Long,
    val maghribMillis: Long,
    val ishaMillis: Long
) {
    fun timeFor(prayer: PrayerName): Long = when (prayer) {
        PrayerName.FAJR -> fajrMillis
        PrayerName.SUNRISE -> sunriseMillis
        PrayerName.DHUHR -> dhuhrMillis
        PrayerName.ASR -> asrMillis
        PrayerName.MAGHRIB -> maghribMillis
        PrayerName.ISHA -> ishaMillis
    }

    fun allOrdered(): List<Pair<PrayerName, Long>> = listOf(
        PrayerName.FAJR to fajrMillis,
        PrayerName.SUNRISE to sunriseMillis,
        PrayerName.DHUHR to dhuhrMillis,
        PrayerName.ASR to asrMillis,
        PrayerName.MAGHRIB to maghribMillis,
        PrayerName.ISHA to ishaMillis
    )
}

data class NextPrayerInfo(
    val nextPrayer: PrayerName,
    val nextPrayerMillis: Long,
    val previousPrayer: PrayerName,
    val previousPrayerMillis: Long,
    val remainingMillis: Long,
    val progress: Float
)

/**
 * All 24 Authentic Islamic Adhkar & Supplication Categories (NOOR 2.0)
 */
enum class AdhkarCategory(val id: String, val nameAr: String, val nameEn: String) {
    MORNING("morning", "أذكار الصباح", "Morning Adhkar"),
    EVENING("evening", "أذكار المساء", "Evening Adhkar"),
    AFTER_PRAYER("after_prayer", "أذكار بعد الصلاة", "After-Prayer Adhkar"),
    SLEEP("sleep", "أذكار النوم", "Sleeping Adhkar"),
    WAKING("waking", "أذكار الاستيقاظ", "Waking-Up Adhkar"),
    WUDU("wudu", "أذكار الوضوء", "Wudu Adhkar"),
    MOSQUE("mosque", "دخول وخروج المسجد", "Entering & Leaving the Mosque"),
    HOME("home", "دخول وخروج المنزل", "Entering & Leaving the Home"),
    FOOD_DRINK("food_drink", "أذكار الطعام والشراب", "Food & Drink Adhkar"),
    TRAVEL("travel", "أذكار السفر", "Travel Adhkar"),
    RIDING("riding", "أذكار الركوب والمواصلات", "Riding & Transportation"),
    ANXIETY("anxiety", "أدعية الكرب والهم والحزن", "Anxiety & Distress Duas"),
    ISTIGHFAR("istighfar", "الاستغفار والتوبة", "Istighfar & Repentance"),
    TASBEEH_DHIKR("tasbeeh_dhikr", "التسبيح والتحميد والتكبير والتهليل", "Tasbeeh, Tahmeed, Takbeer & Tahlil"),
    QURANIC_DUA("quranic_dua", "الأدعية القرآنية", "Quranic Duas"),
    PROPHETIC_DUA("prophetic_dua", "الأدعية النبوية الصحيحة", "Prophetic Duas"),
    FRIDAY("friday", "أذكار وسنن يوم الجمعة", "Friday Adhkar"),
    HAJJ_UMRAH("hajj_umrah", "أدعية الحج والعمرة", "Hajj & Umrah Duas"),
    RAIN_WEATHER("rain_weather", "أذكار المطر والريح والرعد", "Rain & Weather Adhkar"),
    VISITING_SICK("visiting_sick", "أذكار عيادة المريض", "Visiting the Sick"),
    CONDOLENCE("condolence", "أدعية التعزية والجنازة", "Condolence Duas"),
    BATHROOM("bathroom", "دخول وخروج الخلاء", "Entering & Leaving the Bathroom"),
    ADHAN("adhan", "أذكار سماع الأذان", "Hearing the Adhan"),
    GENERAL_SUPPLICATIONS("general_supplications", "أدعية إسلامية جامعة", "General Authentic Supplications");

    companion object {
        fun fromId(id: String): AdhkarCategory = when (id) {
            // Backward compatibility with v1.0 route id
            "home_mosque" -> HOME
            else -> entries.firstOrNull { it.id == id } ?: MORNING
        }
    }
}

data class DhikrItem(
    val id: String,
    val category: AdhkarCategory,
    val textAr: String,
    val targetCount: Int,
    val sourceAr: String,
    val sourceEn: String,
    val gradingAr: String = "صحيح",
    val gradingEn: String = "Sahih",
    val meaningAr: String,
    val meaningEn: String,
    val transliteration: String = ""
)

data class AuthenticHadith(
    val id: String,
    val textAr: String,
    val textEn: String,
    val narratorAr: String,
    val narratorEn: String,
    val sourceAr: String,
    val sourceEn: String,
    val gradingAr: String,
    val gradingEn: String
)

data class TasbihPreset(
    val id: String,
    val textAr: String,
    val textEn: String,
    val defaultTarget: Int,
    val isCustom: Boolean = false
)

enum class QuranReadingTheme(val key: String) {
    AUTO("auto"),
    SEPIA("sepia"),
    EMERALD_COMFORT("emerald_comfort"),
    NIGHT("night"),
    LIGHT("light");

    companion object {
        fun fromKey(key: String?): QuranReadingTheme =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class QuranDisplayMode(val key: String) {
    STUDY("study"),
    MUSHAF("mushaf"),
    MEMORIZE("memorize");

    companion object {
        fun fromKey(key: String?): QuranDisplayMode =
            entries.firstOrNull { it.key == key } ?: MUSHAF
    }
}

enum class QuranReciter(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val styleAr: String,
    val styleEn: String,
    val cdnSlug: String,
    val everyAyahFolder: String,
    val mp3QuranBaseUrl: String,
    val isFeatured: Boolean = false
) {
    YASSER_AL_DOSARI(
        id = "yasser_dosari",
        nameAr = "الشيخ ياسر الدوسري",
        nameEn = "Sheikh Yasser Al-Dosari",
        styleAr = "إمام المسجد الحرام · مرتل",
        styleEn = "Imam of Masjid al-Haram · Murattal",
        cdnSlug = "ar.yasseraddossari",
        everyAyahFolder = "Yasser_Ad-Dussary_128kbps",
        mp3QuranBaseUrl = "https://server11.mp3quran.net/yasser",
        isFeatured = true
    ),
    YASSER_AL_DOSARI_IRAQI_MAQAM(
        id = "yasser_dosari_iraqi",
        nameAr = "الشيخ ياسر الدوسري (مقام العراق)",
        nameEn = "Yasser Al-Dosari (Iraqi Maqam)",
        styleAr = "مقام العراق والتلاوات الخاشعة · الحرم المكي",
        styleEn = "Iraqi Maqam & Emotional Tarawih · Makkah",
        cdnSlug = "ar.yasseraddossari",
        everyAyahFolder = "Yasser_Ad-Dussary_128kbps",
        mp3QuranBaseUrl = "https://server11.mp3quran.net/yasser",
        isFeatured = true
    ),
    ALAFASY(
        id = "alafasy",
        nameAr = "مشاري راشد العفاسي",
        nameEn = "Mishary Rashid Alafasy",
        styleAr = "تلاوة مرتلة · الكويت",
        styleEn = "Murattal · Kuwait",
        cdnSlug = "ar.alafasy",
        everyAyahFolder = "Alafasy_128kbps",
        mp3QuranBaseUrl = "https://server8.mp3quran.net/afs"
    ),
    HUSARY(
        id = "husary",
        nameAr = "محمود خليل الحصري",
        nameEn = "Mahmoud Khalil Al-Husary",
        styleAr = "المصحف المرتل · مصر",
        styleEn = "Classic Murattal · Egypt",
        cdnSlug = "ar.husary",
        everyAyahFolder = "Husary_128kbps",
        mp3QuranBaseUrl = "https://server13.mp3quran.net/husr"
    ),
    MINSHAWI(
        id = "minshawi",
        nameAr = "محمد صديق المنشاوي",
        nameEn = "Muhammad Siddiq Al-Minshawi",
        styleAr = "المصحف المرتل · مصر",
        styleEn = "Murattal · Egypt",
        cdnSlug = "ar.minshawi",
        everyAyahFolder = "Minshawy_Murattal_128kbps",
        mp3QuranBaseUrl = "https://server10.mp3quran.net/minsh"
    ),
    MAHER_AL_MUAIQLY(
        id = "maher",
        nameAr = "ماهر المعيقلي",
        nameEn = "Maher Al-Muaiqly",
        styleAr = "إمام المسجد الحرام · مرتل",
        styleEn = "Imam of Masjid al-Haram · Murattal",
        cdnSlug = "ar.mahermuaiqly",
        everyAyahFolder = "MaherAlMuaiqly128kbps",
        mp3QuranBaseUrl = "https://server12.mp3quran.net/maher"
    ),
    ABDUL_BASIT(
        id = "abdul_basit",
        nameAr = "عبد الباسط عبد الصمد",
        nameEn = "Abdul Basit Abdus Samad",
        styleAr = "المصحف المرتل · مصر",
        styleEn = "Murattal · Egypt",
        cdnSlug = "ar.abdulbasitmurattal",
        everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
        mp3QuranBaseUrl = "https://server7.mp3quran.net/basit"
    ),
    SUDAIS(
        id = "sudais",
        nameAr = "عبد الرحمن السديس",
        nameEn = "Abdul Rahman Al-Sudais",
        styleAr = "إمام المسجد الحرام · مرتل",
        styleEn = "Imam of Masjid al-Haram · Murattal",
        cdnSlug = "ar.abdurrahmaanasudais",
        everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
        mp3QuranBaseUrl = "https://server11.mp3quran.net/sds",
        isFeatured = true
    ),
    SHURAIM(
        id = "shuraim",
        nameAr = "سعود الشريم",
        nameEn = "Saud Al-Shuraim",
        styleAr = "إمام المسجد الحرام · مرتل",
        styleEn = "Imam of Masjid al-Haram · Murattal",
        cdnSlug = "ar.saoodshuraym",
        everyAyahFolder = "Saood_ash-Shuraym_128kbps",
        mp3QuranBaseUrl = "https://server7.mp3quran.net/shur"
    ),
    SAAD_AL_GHAMDI(
        id = "ghamdi",
        nameAr = "سعد الغامدي",
        nameEn = "Saad Al-Ghamdi",
        styleAr = "تلاوة هادئة مرتلة · السعودية",
        styleEn = "Serene Murattal · Saudi Arabia",
        cdnSlug = "ar.saadalghamdi",
        everyAyahFolder = "Ghamadi_40kbps",
        mp3QuranBaseUrl = "https://server7.mp3quran.net/s_gmd"
    ),
    MUHAMMAD_AYYUB(
        id = "ayyub",
        nameAr = "محمد أيوب",
        nameEn = "Muhammad Ayyub",
        styleAr = "إمام المسجد النبوي · الحجازية",
        styleEn = "Imam of Masjid an-Nabawi · Hijazi",
        cdnSlug = "ar.muhammadayyoub",
        everyAyahFolder = "Muhammad_Ayyoub_128kbps",
        mp3QuranBaseUrl = "https://server8.mp3quran.net/ayyub"
    ),
    HUDHAIFY(
        id = "hudhaify",
        nameAr = "علي الحذيفي",
        nameEn = "Ali Al-Hudhaify",
        styleAr = "إمام المسجد النبوي · مرتل",
        styleEn = "Imam of Masjid an-Nabawi · Murattal",
        cdnSlug = "ar.hudhaify",
        everyAyahFolder = "Hudhaify_128kbps",
        mp3QuranBaseUrl = "https://server9.mp3quran.net/hthfi"
    ),
    AJMY(
        id = "ajmy",
        nameAr = "أحمد بن علي العجمي",
        nameEn = "Ahmed ibn Ali Al-Ajmy",
        styleAr = "تلاوة خاشعة مؤثرة · السعودية",
        styleEn = "Reverent Murattal · Saudi Arabia",
        cdnSlug = "ar.ahmedajamy",
        everyAyahFolder = "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net",
        mp3QuranBaseUrl = "https://server10.mp3quran.net/ajm"
    ),
    ALI_JABER(
        id = "ali_jaber",
        nameAr = "علي عبد الله جابر",
        nameEn = "Ali Abdullah Jaber",
        styleAr = "إمام المسجد الحرام الأسبق · مرتل",
        styleEn = "Former Imam of Masjid al-Haram",
        cdnSlug = "ar.alijaber",
        everyAyahFolder = "Ali_Jaber_64kbps",
        mp3QuranBaseUrl = "https://server11.mp3quran.net/a_jbr"
    ),
    NASSER_AL_QATAMI(
        id = "qatami",
        nameAr = "ناصر القطامي",
        nameEn = "Nasser Al-Qatami",
        styleAr = "تلاوات خاشعة · الرياض",
        styleEn = "Heart-Moving Recitation · Riyadh",
        cdnSlug = "ar.nasseralqatami",
        everyAyahFolder = "Nasser_Alqatami_128kbps",
        mp3QuranBaseUrl = "https://server6.mp3quran.net/qtm",
        isFeatured = true
    ),
    ABDULLAH_JUHANY(
        id = "juhany",
        nameAr = "عبد الله عواد الجهني",
        nameEn = "Abdullah Awad Al-Juhany",
        styleAr = "إمام المسجد الحرام · مرتل",
        styleEn = "Imam of Masjid al-Haram · Murattal",
        cdnSlug = "ar.abdullahjuhany",
        everyAyahFolder = "Abdullaah_3awwaad_Al-Juhaynee_128kbps",
        mp3QuranBaseUrl = "https://server13.mp3quran.net/jhn",
        isFeatured = true
    ),
    ABU_BAKR_ASH_SHAATREE(
        id = "shatri",
        nameAr = "أبو بكر الشاطري",
        nameEn = "Abu Bakr Ash-Shaatree",
        styleAr = "تلاوة ندية خاشعة · السعودية",
        styleEn = "Warm Emotional Murattal · Jeddah",
        cdnSlug = "ar.shaatree",
        everyAyahFolder = "Abu_Bakr_Ash-Shaatree_128kbps",
        mp3QuranBaseUrl = "https://server11.mp3quran.net/shatri",
        isFeatured = true
    ),
    FARES_ABBAD(
        id = "fares_abbad",
        nameAr = "فارس عباد",
        nameEn = "Fares Abbad",
        styleAr = "تلاوة عذبة مؤثرة · اليمن",
        styleEn = "Expressive Murattal · Yemen",
        cdnSlug = "ar.faresabbad",
        everyAyahFolder = "Fares_Abbad_64kbps",
        mp3QuranBaseUrl = "https://server8.mp3quran.net/frs_a",
        isFeatured = true
    ),
    HANI_RIFAI(
        id = "hani_rifai",
        nameAr = "هاني الرفاعي",
        nameEn = "Hani Ar-Rifai",
        styleAr = "صوت خاشع ومبكٍ · جدة",
        styleEn = "Soulful Reverent Murattal · Jeddah",
        cdnSlug = "ar.hanirifai",
        everyAyahFolder = "Hani_Rifai_192kbps",
        mp3QuranBaseUrl = "https://server8.mp3quran.net/hani"
    ),
    SALAH_BUKHATIR(
        id = "bukhatir",
        nameAr = "صلاح بو خاطر",
        nameEn = "Salah Bukhatir",
        styleAr = "تلاوة هادئة ومطمئنة · الإمارات",
        styleEn = "Calm Serene Murattal · UAE",
        cdnSlug = "ar.salahbukhatir",
        everyAyahFolder = "Salaah_AbdulRahman_Bukhatir_128kbps",
        mp3QuranBaseUrl = "https://server8.mp3quran.net/bu_khtr"
    ),
    ABDULLAH_BASFAR(
        id = "basfar",
        nameAr = "عبد الله بصفر",
        nameEn = "Abdullah Basfar",
        styleAr = "تلاوة متقنة مرتلة · السعودية",
        styleEn = "Clear Measured Murattal · Saudi Arabia",
        cdnSlug = "ar.abdullahbasfar",
        everyAyahFolder = "Abdullah_Basfar_192kbps",
        mp3QuranBaseUrl = "https://server6.mp3quran.net/bsfr"
    ),
    IBRAHIM_AKHDAR(
        id = "akhdar",
        nameAr = "إبراهيم الأخضر",
        nameEn = "Ibrahim Al-Akhdar",
        styleAr = "شيخ القراء · المدينة المنورة",
        styleEn = "Master Reciter · Madinah",
        cdnSlug = "ar.ibrahimakhdar",
        everyAyahFolder = "Ibrahim_Akhdar_64kbps",
        mp3QuranBaseUrl = "https://server6.mp3quran.net/akdr"
    ),
    MUHAMMAD_JIBREEL(
        id = "jibreel",
        nameAr = "محمد جبريل",
        nameEn = "Muhammad Jibreel",
        styleAr = "تلاوات روحانية · مصر",
        styleEn = "Spiritual Murattal · Egypt",
        cdnSlug = "ar.muhammadjibreel",
        everyAyahFolder = "Muhammad_Jibreel_128kbps",
        mp3QuranBaseUrl = "https://server8.mp3quran.net/jbrl"
    ),
    KHALID_QAHTANI(
        id = "qahtani",
        nameAr = "خالد القحطاني",
        nameEn = "Khalid Al-Qahtani",
        styleAr = "نبرة دافئة ومؤثرة · السعودية",
        styleEn = "Warm Reverent Recitation · Saudi Arabia",
        cdnSlug = "ar.khalidqahtani",
        everyAyahFolder = "Khaalid_Abdullaah_al-Qahtaanee_192kbps",
        mp3QuranBaseUrl = "https://server10.mp3quran.net/qht"
    );

    fun fullSurahUrl(surahNumber: Int): String {
        val padded = surahNumber.toString().padStart(3, '0')
        return "$mp3QuranBaseUrl/$padded.mp3"
    }

    fun ayahAudioUrl(surahNumber: Int, ayahNumber: Int): String {
        val s = surahNumber.toString().padStart(3, '0')
        val a = ayahNumber.toString().padStart(3, '0')
        return "https://everyayah.com/data/$everyAyahFolder/${s}${a}.mp3"
    }

    companion object {
        fun fromId(id: String?): QuranReciter =
            entries.firstOrNull { it.id == id } ?: YASSER_AL_DOSARI
    }
}

enum class AudioCategory(val key: String, val nameAr: String, val nameEn: String) {
    YASSER_RECITATIONS("yasser", "تلاوات ياسر الدوسري", "Yasser Al-Dosari"),
    QURAN_RECITERS("reciters", "قراء القرآن", "Quran Reciters"),
    ADHAN_TAKBEERAT("adhan", "الأذان والتكبيرات", "Adhan & Takbeerat"),
    DUAS_DHIKR("duas", "الأدعية والأذكار الصوتية", "Supplications & Dhikr")
}

data class AudioTrackItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val audioUrl: String,
    val category: AudioCategory,
    val surahNumber: Int? = null,
    val ayahNumber: Int? = null,
    val pageNumber: Int? = null,
    val reciterId: String? = null,
    val sourceAttribution: String = "MP3Quran / EveryAyah Open Archive",
    val allowOfflineCache: Boolean = true
)

enum class AudioRepeatMode {
    OFF,
    REPEAT_ONE,
    REPEAT_ALL
}

data class SurahMeta(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val meaningEn: String,
    val verseCount: Int,
    val isMeccan: Boolean,
    val startJuz: Int,
    val startHizb: Int,
    val startPage: Int = 1
)

data class QuranVerse(
    val surahNumber: Int,
    val numberInSurah: Int,
    val globalNumber: Int,
    val textUthmani: String,
    val tafsirAr: String,
    val audioUrl: String,
    val translationEn: String = "",
    val pageNumber: Int = 1,
    val juzNumber: Int = 1,
    val hizbQuarter: Int = 1,
    val wordMeaningsAr: String = "",
    val asbabAlNuzulAr: String = "",
    val asbabAlNuzulEn: String = ""
)

data class HijriDateModel(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..30
    val monthNameAr: String,
    val monthNameEn: String
)

data class IslamicOccasion(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val daysUntil: Int,
    val isFastingRecommended: Boolean = false
)

data class AchievementItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val unlocked: Boolean,
    val progress: Float
)

data class NearbyMosque(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Double,
    val bearingDegrees: Double,
    val address: String = ""
)

data class HomeDashboardConfig(
    val showDiscoveryHub: Boolean = true,
    val showPrayerStrip: Boolean = true,
    val showAdhkarShortcut: Boolean = true,
    val showQuranProgress: Boolean = true,
    val showDailyAyah: Boolean = true,
    val showDailyHadith: Boolean = true,
    val showRecentAudio: Boolean = true,
    val showUpcomingEvent: Boolean = true,
    val showSunnahTracker: Boolean = true,
    val showPrivateWishesCard: Boolean = true,
    val showSupporterCard: Boolean = true,
    val compactMode: Boolean = false
)
