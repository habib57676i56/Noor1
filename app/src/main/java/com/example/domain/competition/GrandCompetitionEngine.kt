package com.example.domain.competition

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Categories for NOOR Grand Islamic Competitions (مسابقات نور الكبرى).
 */
enum class CompetitionCategory(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val badgeAr: String
) {
    MIXED_SCHOLARS("MIXED_SCHOLARS", "بطولة العلماء الشاملة", "Comprehensive Scholars", "شاملة"),
    QURAN("QURAN", "القرآن وعلومه والمتشابهات", "Quran & Sciences", "القرآن"),
    HADITH("HADITH", "الصحيحان وعلوم الحديث", "Sahihain & Hadith", "الحديث"),
    FIQH_AQEEDAH("FIQH_AQEEDAH", "الفقه والعقيدة والأصول", "Fiqh & Aqeedah", "الفقه والعقيدة"),
    SEERAH_HISTORY("SEERAH_HISTORY", "السيرة والتاريخ الإسلامي", "Seerah & History", "السيرة");

    companion object {
        fun fromKey(key: String?): CompetitionCategory =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MIXED_SCHOLARS
    }
}

/**
 * Difficulty tiers with escalating strictness and point multipliers.
 */
enum class CompetitionDifficulty(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val pointsPerCorrect: Int
) {
    HARD("HARD", "قوي (متقدم)", "Hard", 100),
    EXPERT("EXPERT", "خبير (صعب جداً)", "Expert", 130),
    SCHOLAR("SCHOLAR", "نخبة العلماء (خرافي)", "Scholar Elite", 160);

    companion object {
        fun fromKey(key: String?): CompetitionDifficulty =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: HARD
    }
}

enum class CompetitionResultStatus(val key: String, val labelAr: String, val labelEn: String) {
    PASSED("PASSED", "ناجح", "PASSED"),
    FAILED("FAILED", "راسب", "FAILED");

    companion object {
        fun fromKey(key: String?): CompetitionResultStatus =
            if (key.equals("PASSED", ignoreCase = true)) PASSED else FAILED
    }
}

enum class AdminAwardStatus(val key: String, val labelAr: String, val labelEn: String) {
    PENDING("PENDING", "بانتظار مراجعة المشرف", "Pending Review"),
    APPROVED("APPROVED", "معتمد من الإدارة ✓", "Verified ✓"),
    WINNER("WINNER", "فائز متوّج 👑", "Crowned Winner 👑"),
    DISQUALIFIED("DISQUALIFIED", "مستبعد", "Disqualified");

    companion object {
        fun fromKey(key: String?): AdminAwardStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PENDING
    }
}

data class GrandCompetitionQuestion(
    val id: String,
    val category: CompetitionCategory,
    val difficulty: CompetitionDifficulty,
    val questionAr: String,
    val questionEn: String,
    val optionsAr: List<String>,
    val optionsEn: List<String>,
    val correctIndex: Int,
    val explanationAr: String,
    val explanationEn: String,
    val referenceAr: String,
    val subtopicAr: String = "",
    val subtopicEn: String = ""
)

data class CompetitionTemplate(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val prizeAr: String,
    val prizeEn: String,
    val category: CompetitionCategory,
    val difficulty: CompetitionDifficulty,
    val questionCount: Int,
    val passThresholdPercent: Int,
    val secondsPerQuestion: Int,
    val maxHearts: Int,
    val winnersCount: Int = 3,
    val rankRewards: List<String> = emptyList(),
    val isOfficialCloud: Boolean = false
)

data class CompetitionMistake(
    val question: GrandCompetitionQuestion,
    val selectedIndex: Int // -1 means time expired
)

data class CompetitionGradeResult(
    val scorePercent: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val passThresholdPercent: Int,
    val passed: Boolean,
    val heartsDepleted: Boolean,
    val resultStatus: CompetitionResultStatus,
    val gradeLabelAr: String,
    val gradeLabelEn: String,
    val verdictAr: String,
    val verdictEn: String,
    val durationSeconds: Int,
    val maxCombo: Int,
    val pointsEarned: Int,
    val mistakes: List<CompetitionMistake>
)

/**
 * High-rigor Islamic Competition Engine with 52 verified scholarly questions,
 * strict Pass / Fail grading thresholds, hearts enforcement, combo multipliers,
 * and built-in elite championships.
 */
object GrandCompetitionEngine {

    val builtInCompetitions: List<CompetitionTemplate> = listOf(
        CompetitionTemplate(
            id = "builtin_sahihain_ultra_hard",
            titleAr = "بطولة صحيح البخاري ومسلم الكبرى (صعب جداً 🔥)",
            titleEn = "Ultra-Hard Sahih al-Bukhari & Muslim Championship 🔥",
            subtitleAr = "أصعب اختبار ناري في تكملة المتون وأسماء الرواة والمُخرِّج وأفراد الصحيحين · ١٥ سؤالاً خارقاً · النجاح ٨٥٪ · قلبان فقط!",
            subtitleEn = "Master Sahihain challenge: Hadith completion, narrators, compiler/Mukhrij & uniques · 15 Qs · 85% Pass · 2 Hearts",
            prizeAr = "وسام حافظ الصحيحين الذهبي + تصدّر لوحة الشرف المعتمدة",
            prizeEn = "Golden Sahihain Hafiz Medal + Top Honor Roll Distinction",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionCount = 15,
            passThresholdPercent = 85,
            secondsPerQuestion = 20,
            maxHearts = 2,
            winnersCount = 5,
            rankRewards = listOf(
                "وسام حافظ الصحيحين الذهبي + شهادة إتقان معتمدة في المركز الأول",
                "وسام محدّث نور الفضي + شهادة تقدير رفيعة",
                "وسام السنة البرونزي + إدراج رسمي في لوحة الشرف",
                "شهادة تميّز في صحيح البخاري ومسلم — المركز الرابع",
                "شهادة إشادة وتفوق في الصحيحين — المركز الخامس"
            )
        ),
        CompetitionTemplate(
            id = "builtin_scholars_grand",
            titleAr = "بطولة نور الكبرى للنخبة والعلماء",
            titleEn = "NOOR Grand Scholars Championship",
            subtitleAr = "تحدٍ شامل في تكملة القرآن والتجويد، تكملة الحديث والراوي والمُخرِّج، والأحكام الشرعية · النجاح ٨٠٪",
            subtitleEn = "Ultimate challenge: Quran completion & Tajweed, Hadith completion/narrator/source & Shar'i Fiqh rulings · 80% Pass",
            prizeAr = "وسام نخبة نور + شهادة تميز معتمدة في لوحة الشرف",
            prizeEn = "NOOR Elite Medal + Official Honor Roll Certificate",
            category = CompetitionCategory.MIXED_SCHOLARS,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionCount = 12,
            passThresholdPercent = 80,
            secondsPerQuestion = 22,
            maxHearts = 3,
            winnersCount = 3,
            rankRewards = listOf(
                "وسام نخبة نور الذهبي + شهادة تميّز معتمدة في صدارة لوحة الشرف",
                "وسام النخبة الفضي + شهادة تقدير رفيعة",
                "وسام النخبة البرونزي + إدراج رسمي في لوحة الشرف"
            )
        ),
        CompetitionTemplate(
            id = "builtin_quran_mutashabihat",
            titleAr = "مسابقة القرآن: التكملة والتجويد والمتشابهات",
            titleEn = "Quran Completion, Tajweed & Mutashabihat Cup",
            subtitleAr = "تكملة الآيات المتشابهة، أحكام التجويد الدقيقة، المخارج والمدود والقراءات · ١٢ سؤالاً · النجاح ٨٠٪",
            subtitleEn = "Verse completion, applied Tajweed rulings, Madd/Makharij & Mutashabihat · 12 Qs · 80% Pass",
            prizeAr = "شهادة إتقان القرآن الكريم وأحكام التجويد",
            prizeEn = "Quranic Completion & Tajweed Mastery Certificate",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionCount = 12,
            passThresholdPercent = 80,
            secondsPerQuestion = 20,
            maxHearts = 3
        ),
        CompetitionTemplate(
            id = "builtin_sahihain_hadith",
            titleAr = "مسابقة الصحيحين: التكملة والراوي والمُخرِّج",
            titleEn = "Sahihain: Completion, Narrator & Mukhrij Challenge",
            subtitleAr = "إكمال الأحاديث النبوية، تمييز الصحابي الراوي، والمُخرِّج (البخاري/مسلم/متفق عليه) · ١٢ سؤالاً · النجاح ٨٠٪",
            subtitleEn = "Hadith text completion, Companion narrator & Mukhrij precision · 12 Qs · 80% Pass",
            prizeAr = "شهادة التميز في السنة النبوية وعلومها",
            prizeEn = "Prophetic Sunnah Excellence Certificate",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionCount = 12,
            passThresholdPercent = 80,
            secondsPerQuestion = 22,
            maxHearts = 2
        ),
        CompetitionTemplate(
            id = "builtin_fiqh_aqeedah",
            titleAr = "مسابقة الأحكام الشرعية والفقه المقارن والأصول",
            titleEn = "Shar'i Fiqh Rulings, Mirath & Usul Championship",
            subtitleAr = "الأحكام الشرعية الدقيقة في الطهارة والصلاة والصيام والزكاة والحج والبيوع والمواريث · ١٢ سؤالاً · النجاح ٨٠٪",
            subtitleEn = "Precision Shar'i rulings in worship, transactions, family law, Mirath & Usul · 12 Qs · 80% Pass",
            prizeAr = "شهادة الفقيه المتميّز",
            prizeEn = "Distinguished Jurisprudence Certificate",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionCount = 12,
            passThresholdPercent = 80,
            secondsPerQuestion = 24,
            maxHearts = 3
        ),
        CompetitionTemplate(
            id = "builtin_seerah_history",
            titleAr = "مسابقة السيرة النبوية والتاريخ الإسلامي",
            titleEn = "Seerah & Islamic History Olympiad",
            subtitleAr = "الغزوات، السرايا، العشرة المبشرون والخلافة الراشدة · نسبة النجاح ٧٥٪",
            subtitleEn = "Expeditions, treaties, Companions & Rightly-Guided Caliphs · 75% Pass",
            prizeAr = "شهادة باحث السيرة النبوية",
            prizeEn = "Prophetic Seerah Scholar Certificate",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.HARD,
            questionCount = 10,
            passThresholdPercent = 75,
            secondsPerQuestion = 20,
            maxHearts = 3
        )
    )

    private val coreQuestions: List<GrandCompetitionQuestion> = listOf(
        // =========================================================================
        // 1. QURAN & ULUM AL-QURAN & MUTASHABIHAT (14 Scholarly Questions)
        // =========================================================================
        GrandCompetitionQuestion(
            id = "q_01",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما السورة الوحيدة في القرآن الكريم التي ذُكر فيها لفظ الجلالة (الله) في كل آية من آياتها؟",
            questionEn = "Which is the only Surah in the Holy Quran in which the Name of Allah (الله) appears in every single verse?",
            optionsAr = listOf("سورة المجادلة", "سورة الإخلاص", "سورة الحشر", "سورة الممتحنة"),
            optionsEn = listOf("Surah Al-Mujadila", "Surah Al-Ikhlas", "Surah Al-Hashr", "Surah Al-Mumtahanah"),
            correctIndex = 0,
            explanationAr = "سورة المجادلة (٢٢ آية) هي السورة الوحيدة التي لم تخلُ أي آية فيها من لفظ الجلالة (الله).",
            explanationEn = "Surah Al-Mujadila (22 verses) is uniquely distinguished by mentioning the name Allah in every verse.",
            referenceAr = "علوم القرآن · الإتقان في علوم القرآن للسيوطي"
        ),
        GrandCompetitionQuestion(
            id = "q_02",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "في المتشابهات: ورد قوله تعالى ﴿وَآتَاكُم مِّن كُلِّ مَا سَأَلْتُمُوهُ﴾ في سورة إبراهيم، فأين وردت الآية الكريمة ﴿ذَٰلِكَ الْفَضْلُ مِنَ اللَّهِ ۚ وَكَفَىٰ بِاللَّهِ عَلِيمًا﴾؟",
            questionEn = "In which Surah does the exact verse ﴿ذَٰلِكَ الْفَضْلُ مِنَ اللَّهِ ۚ وَكَفَىٰ بِاللَّهِ عَلِيمًا﴾ appear?",
            optionsAr = listOf("سورة النساء", "سورة المائدة", "سورة الأحزاب", "سورة الحديد"),
            optionsEn = listOf("Surah An-Nisa", "Surah Al-Ma'idah", "Surah Al-Ahzab", "Surah Al-Hadid"),
            correctIndex = 0,
            explanationAr = "وردت الآية في سورة النساء (آية ٧٠) عقب ذكر من يطع الله والرسول ومرافقته للنبيين والصديقين والشهداء والصالحين.",
            explanationEn = "It appears in Surah An-Nisa (4:70) following the reward of those who obey Allah and the Messenger.",
            referenceAr = "سورة النساء: ٧٠"
        ),
        GrandCompetitionQuestion(
            id = "q_03",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في سورتي البقرة والأعراف قصة دخول القرية، كيف جاء لفظها في سورة البقرة مقارنة بسورة الأعراف؟",
            questionEn = "Comparing the entry into the town in Al-Baqarah vs Al-A'raf, how does Al-Baqarah phrase it?",
            optionsAr = listOf(
                "في البقرة: ﴿وَكُلُوا مِنْهَا حَيْثُ شِئْتُمْ رَغَدًا وَادْخُلُوا الْبَابَ سُجَّدًا وَقُولُوا حِطَّةٌ﴾",
                "في البقرة: ﴿وَاسْكُنُوا هَٰذِهِ الْقَرْيَةَ وَكُلُوا مِنْهَا حَيْثُ شِئْتُمْ﴾",
                "في البقرة: ﴿وَقُولُوا حِطَّةٌ وَادْخُلُوا الْبَابَ سُجَّدًا﴾ بتقديم حطة",
                "كلا الموضعين متطابقان لفظاً دون أي فرق"
            ),
            optionsEn = listOf(
                "Al-Baqarah: ﴿وَكُلُوا مِنْهَا حَيْثُ شِئْتُمْ رَغَدًا وَادْخُلُوا الْبَابَ سُجَّدًا وَقُولُوا حِطَّةٌ﴾",
                "Al-Baqarah starts with ﴿اسْكُنُوا هَٰذِهِ الْقَرْيَةَ﴾",
                "Al-Baqarah puts ﴿وَقُولُوا حِطَّةٌ﴾ before entering the gate",
                "Both passages are word-for-word identical"
            ),
            correctIndex = 0,
            explanationAr = "في البقرة (٥٨): ﴿ادْخُلُوا هَٰذِهِ الْقَرْيَةَ فَكُلُوا مِنْهَا حَيْثُ شِئْتُمْ رَغَدًا وَادْخُلُوا الْبَابَ سُجَّدًا وَقُولُوا حِطَّةٌ﴾، بينما في الأعراف (١٦١): ﴿اسْكُنُوا هَٰذِهِ الْقَرْيَةَ وَكُلُوا مِنْهَا حَيْثُ شِئْتُمْ وَقُولُوا حِطَّةٌ وَادْخُلُوا الْبَابَ سُجَّدًا﴾ بدون كلمة (رغداً) وبتقديم (وقولوا حطة).",
            explanationEn = "Al-Baqarah (2:58) uses 'ادخلوا', includes 'رغداً', and places entering the gate before 'وقولوا حطة', unlike Al-A'raf (7:161).",
            referenceAr = "متشابهات القرآن · سورة البقرة: ٥٨ والأعراف: ١٦١"
        ),
        GrandCompetitionQuestion(
            id = "q_04",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "ما معنى كلمة ﴿قَسْوَرَةٍ﴾ في قوله تعالى في سورة المدثر: ﴿فَرَّتْ مِن قَسْوَرَةٍ﴾ عند جمهور المفسرين؟",
            questionEn = "What does the rare Quranic word ﴿قَسْوَرَةٍ﴾ in Surah Al-Muddaththir (74:51) mean according to the majority of commentators?",
            optionsAr = listOf("الأسد أو الرماة الصيادون", "الريح العاصفة الشديدة", "الذئب المفترس", "الليل شديد الظلمة"),
            optionsEn = listOf("A lion (or hunters/archers)", "A violent storm wind", "A ravenous wolf", "Pitch-black night"),
            correctIndex = 0,
            explanationAr = "القسورة في كلام العرب تطلق على الأسد لقهره وشدته، وروي عن ابن عباس أنها أيضاً الرماة الصيادون الذين يطاردون حمر الوحش.",
            explanationEn = "Qaswarah refers to a mighty lion, and Ibn Abbas also explained it as hunters chasing wild donkeys.",
            referenceAr = "تفسير ابن كثير والطبري · سورة المدثر: ٥١"
        ),
        GrandCompetitionQuestion(
            id = "q_05",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما الآية الوحيدة في القرآن الكريم التي اجتمعت فيها جميع حروف اللغة العربية (٢٨ حرفاً)؟",
            questionEn = "Which verse in the Holy Quran famously contains all 28 letters of the Arabic alphabet (alongside Al-Imran 154)?",
            optionsAr = listOf("آخر آية في سورة الفتح (آية ٢٩)", "آية الكرسي في سورة البقرة", "آية الدَّين في سورة البقرة", "أول آية في سورة التوبة"),
            optionsEn = listOf("The final verse of Surah Al-Fath (48:29)", "Ayat Al-Kursi (2:255)", "The Verse of Debt (2:282)", "The opening of Surah At-Tawbah"),
            correctIndex = 0,
            explanationAr = "اجتمعت جميع حروف الهجاء في آيتين فقط في القرآن الكريم: آل عمران (١٥٤) وآخر آية في سورة الفتح (٢٩): ﴿مُّحَمَّدٌ رَّسُولُ اللَّهِ...﴾.",
            explanationEn = "Only two verses contain all 28 Arabic letters: Al-Imran 3:154 and Al-Fath 48:29.",
            referenceAr = "لطائف التفسير · الإتقان في علوم القرآن"
        ),
        GrandCompetitionQuestion(
            id = "q_06",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "كم عدد السجدات التلاوية في القرآن الكريم عند جمهور العلماء (ومنهم الشافعية والحنابلة والمعتمد في مصحف المدينة)؟",
            questionEn = "How many verses of prostration (Sajdah Tilawah) are marked in the standard Madinah Mushaf?",
            optionsAr = listOf("١٥ سجدة", "١٢ سجدة", "١١ سجدة", "١٦ سجدة"),
            optionsEn = listOf("15 prostrations", "12 prostrations", "11 prostrations", "16 prostrations"),
            correctIndex = 0,
            explanationAr = "عدد سجدات التلاوة المعتمدة في مصحف المدينة ١٥ سجدة (منها سجدتان في سورة الحج)، وأشار الحنفية إلى ١٤ بعدم عدّ السجدة الثانية في الحج.",
            explanationEn = "The Madinah Mushaf marks 15 prostration places (including two in Surah Al-Hajj).",
            referenceAr = "فقه التلاوة · مصحف المدينة النبوية"
        ),
        GrandCompetitionQuestion(
            id = "q_07",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في قراءة حفص عن عاصم من طريق الشاطبية، ما الكلمة الوحيدة التي فيها (تسهيل) همزتين وجوباً في القرآن الكريم؟",
            questionEn = "In Hafs 'an 'Asim via Ash-Shatibiyyah, which is the ONLY word in the Quran read obligatorily with Tasheel (softening the second Hamzah)?",
            optionsAr = listOf("﴿أَأَعْجَمِيٌّ﴾ في سورة فصلت", "﴿مَجْرَاهَا﴾ في سورة هود", "﴿لَا تَأْمَنَّا﴾ في سورة يوسف", "﴿آلذَّكَرَيْنِ﴾ في سورة الأنعام"),
            optionsEn = listOf("﴿أَأَعْجَمِيٌّ﴾ in Surah Fussilat (41:44)", "﴿مَجْرَاهَا﴾ in Surah Hud", "﴿لَا تَأْمَنَّا﴾ in Surah Yusuf", "﴿آلذَّكَرَيْنِ﴾ in Surah Al-An'am"),
            correctIndex = 0,
            explanationAr = "كلمة ﴿أَأَعْجَمِيٌّ﴾ في فصلت (٤٤) هي الموضع الوحيد للتسهيل الواجب عند حفص، بينما ﴿مَجْرَاهَا﴾ فيها إمالة كبرى، و﴿لَا تَأْمَنَّا﴾ فيها إشمام أو روم.",
            explanationEn = "A'ajamiyyun (41:44) is uniquely read with obligatory Tasheel in Hafs; Majreha has Imalah, and Ta'manna has Ishmam/Rawm.",
            referenceAr = "الشاطبية · أحكام رواية حفص عن عاصم"
        ),
        GrandCompetitionQuestion(
            id = "q_08",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "ما السورتان اللتان تبدآن بقوله تعالى ﴿وَيْلٌ لِّلْ...﴾؟",
            questionEn = "Which two Surahs in the Quran open with the warning ﴿وَيْلٌ لِّلْ...﴾?",
            optionsAr = listOf("المطففين والهمزة", "المطففين والماعون", "الهمزة والمسد", "البلد والهمزة"),
            optionsEn = listOf("Al-Mutaffifin & Al-Humazah", "Al-Mutaffifin & Al-Ma'un", "Al-Humazah & Al-Masad", "Al-Balad & Al-Humazah"),
            correctIndex = 0,
            explanationAr = "تبدأ سورة المطففين بـ﴿وَيْلٌ لِّلْمُطَفِّفِينَ﴾ وسورة الهمزة بـ﴿وَيْلٌ لِّكُلِّ هُمَزَةٍ لُّمَزَةٍ﴾، أما الماعون فـ(فويل للمصلين) في الآية الرابعة.",
            explanationEn = "Surah Al-Mutaffifin (83:1) and Surah Al-Humazah (104:1) both open directly with 'Waylun li...'.",
            referenceAr = "سورتا المطففين: ١ والهمزة: ١"
        ),
        GrandCompetitionQuestion(
            id = "q_09",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "ما السورة التي تحتوي على بسملتين، وما السورة التي تخلو من البسملة في أولها؟",
            questionEn = "Which Surah contains two Bismillahs, and which Surah has none at its beginning?",
            optionsAr = listOf("النمل (بسملتان) والتوبة (بدون بسملة)", "الفاتحة (بسملتان) والأنفال (بدون بسملة)", "البقرة (بسملتان) والتوبة (بدون بسملة)", "سبأ (بسملتان) والأنفال (بدون بسملة)"),
            optionsEn = listOf("An-Naml (two) & At-Tawbah (none)", "Al-Fatihah (two) & Al-Anfal (none)", "Al-Baqarah (two) & At-Tawbah (none)", "Saba (two) & Al-Anfal (none)"),
            correctIndex = 0,
            explanationAr = "سورة النمل تبدأ بالبسملة وفي الآية ٣٠ كتاب سليمان عليه السلام ﴿إِنَّهُ مِن سُلَيْمَانَ وَإِنَّهُ بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ﴾، وسورة التوبة نزلت بالبراءة والسيف فلم تُكتب البسملة في أولها.",
            explanationEn = "An-Naml has an extra Bismillah in verse 30 (Prophet Sulayman's letter), while At-Tawbah opens without Bismillah.",
            referenceAr = "سورة النمل: ٣٠ وسورة التوبة"
        ),
        GrandCompetitionQuestion(
            id = "q_10",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما السورة التي أُشير فيها إلى اسم صحابي جليل صراحةً بالاسم دون سائر الصحابة رضي الله عنهم؟",
            questionEn = "Which Surah explicitly mentions a Companion of the Prophet ﷺ by his personal name?",
            optionsAr = listOf("سورة الأحزاب (زيد بن حارثة)", "سورة التوبة (أبو بكر الصديق)", "سورة المجادلة (خولة بنت ثعلبة)", "سورة التحريم (عمر بن الخطاب)"),
            optionsEn = listOf("Surah Al-Ahzab (Zayd ibn Harithah)", "Surah At-Tawbah (Abu Bakr)", "Surah Al-Mujadila (Khawlah)", "Surah At-Tahrim (Umar)"),
            correctIndex = 0,
            explanationAr = "ذُكر زيد بن حارثة رضي الله عنه صراحة باسمه في سورة الأحزاب آية ٣٧: ﴿فَلَمَّا قَضَىٰ زَيْدٌ مِّنْهَا وَطَرًا زَوَّجْنَاكَهَا﴾.",
            explanationEn = "Zayd ibn Harithah (RA) is the only Companion named explicitly in the Quran (Al-Ahzab 33:37).",
            referenceAr = "سورة الأحزاب: ٣٧"
        ),
        GrandCompetitionQuestion(
            id = "q_11",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "كم سورة في القرآن الكريم افتُتحت بـ (الحروف المقطعة)؟",
            questionEn = "How many Surahs in the Holy Quran begin with the disconnected letters (Al-Huruf Al-Muqatta'ah)?",
            optionsAr = listOf("٢٩ سورة", "٢٨ سورة", "٣٠ سورة", "٢٤ سورة"),
            optionsEn = listOf("29 Surahs", "28 Surahs", "30 Surahs", "24 Surahs"),
            correctIndex = 0,
            explanationAr = "افتتحت ٢٩ سورة بالحروف المقطعة، وعدد الحروف الواردة فيها دون تكرار ١٤ حرفاً يجمعها قولهم: (نص حكيم قاطع له سر).",
            explanationEn = "Exactly 29 Surahs begin with Muqatta'ah letters, comprising 14 unique Arabic letters.",
            referenceAr = "الإتقان في علوم القرآن للسيوطي"
        ),
        GrandCompetitionQuestion(
            id = "q_12",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "في قوله تعالى ﴿وَقُل رَّبِّ أَدْخِلْنِي مُدْخَلَ صِدْقٍ وَأَخْرِجْنِي مُخْرَجَ صِدْقٍ﴾، ما سبب نزولها كما ذكر ابن كثير؟",
            questionEn = "What was the occasion of revelation of ﴿وَقُل رَّبِّ أَدْخِلْنِي مُدْخَلَ صِدْقٍ...﴾ (Al-Isra 17:80)?",
            optionsAr = listOf("عند أمر النبي ﷺ بالهجرة من مكة إلى المدينة", "يوم فتح مكة المكرمة", "عند غزوة بدر الكبرى", "ليلة الإسراء والمعراج قبل البعثة"),
            optionsEn = listOf("Upon the command to migrate (Hijrah) from Makkah to Madinah", "On the Day of the Conquest of Makkah", "Before the Battle of Badr", "Before Prophethood"),
            correctIndex = 0,
            explanationAr = "روى أحمد والترمذي عن ابن عباس رضي الله عنهما: كان النبي ﷺ بمكة ثم أُمر بالهجرة فنزلت هذه الآية: أي أدخلني المدينة مدخل صدق وأخرجني من مكة مخرج صدق.",
            explanationEn = "Ibn Abbas narrated it was revealed when the Prophet ﷺ was commanded to migrate from Makkah to Madinah.",
            referenceAr = "سنن الترمذي (٣١٣٩) وتفسير ابن كثير · الإسراء: ٨٠"
        ),
        GrandCompetitionQuestion(
            id = "q_13",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما السكتات الأربع الواجبة لحفص عن عاصم من طريق الشاطبية؟",
            questionEn = "Which four places have obligatory Sakt (brief breathless pause) in Hafs via Ash-Shatibiyyah?",
            optionsAr = listOf(
                "﴿عِوَجَا ۜ﴾ الكهف، ﴿مَرْقَدِنَا ۜ﴾ يس، ﴿مَنْ ۜ رَاقٍ﴾ القيامة، ﴿بَلْ ۜ رَانَ﴾ المطففين",
                "﴿عِوَجَا﴾ الكهف، ﴿مَالِيَهْ﴾ الحاقة، ﴿مَنْ رَاقٍ﴾ القيامة، ﴿بَلْ رَانَ﴾ المطففين",
                "﴿مَرْقَدِنَا﴾ يس، ﴿مَنْ رَاقٍ﴾ القيامة، ﴿بَلْ رَانَ﴾ المطففين، ﴿مَجْرَاهَا﴾ هود",
                "﴿عِوَجَا﴾ الكهف، ﴿لَا تَأْمَنَّا﴾ يوسف، ﴿بَلْ رَانَ﴾ المطففين، ﴿قَيِّمًا﴾ الكهف"
            ),
            optionsEn = listOf(
                "Al-Kahf (Iwaja), Ya-Sin (Marqadina), Al-Qiyamah (Man Raq), Al-Mutaffifin (Bal Ran)",
                "Al-Kahf, Al-Haqqah (Maliyah), Al-Qiyamah, Al-Mutaffifin",
                "Ya-Sin, Al-Qiyamah, Al-Mutaffifin, Hud (Majreha)",
                "Al-Kahf, Yusuf (Ta'manna), Al-Mutaffifin, Al-Kahf"
            ),
            correctIndex = 0,
            explanationAr = "السكتات الأربع الواجبة لحفص من الشاطبية هي: الكهف (١)، يس (٥٢)، القيامة (٢٧)، المطففين (١٤)؛ أما (ماليه هلك) بالحاقة وبين الأنفال والتوبة فسكتتان جائزتان لا واجبتان.",
            explanationEn = "The 4 obligatory Sakts in Hafs (Shatibiyyah) are Al-Kahf:1, Ya-Sin:52, Al-Qiyamah:27, and Al-Mutaffifin:14; Al-Haqqah:28 is optional.",
            referenceAr = "متن الشاطبية · أحكام السكت لحفص"
        ),
        GrandCompetitionQuestion(
            id = "q_14",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "ما السورة التي تُعرف بـ (سورة بني النضير) عند ابن عباس رضي الله عنهما؟",
            questionEn = "Which Surah did Ibn Abbas (RA) refer to as 'Surah Bani An-Nadir'?",
            optionsAr = listOf("سورة الحشر", "سورة الأحزاب", "سورة الأنفال", "سورة الصف"),
            optionsEn = listOf("Surah Al-Hashr", "Surah Al-Ahzab", "Surah Al-Anfal", "Surah As-Saff"),
            correctIndex = 0,
            explanationAr = "في صحيح البخاري (٤٨٨٢) عن سعيد بن جبير قال: قلت لابن عباس: سورة الحشر؟ قال: قل سورة النضير؛ لأنها نزلت في إجلاء بني النضير.",
            explanationEn = "In Sahih al-Bukhari (4882), Ibn Abbas told Sa'id ibn Jubayr to call Surah Al-Hashr 'Surah An-Nadir'.",
            referenceAr = "صحيح البخاري (٤٨٨٢)"
        ),

        // =========================================================================
        // 2. SAHIHAIN & HADITH SCIENCES (14 Scholarly Questions)
        // =========================================================================
        GrandCompetitionQuestion(
            id = "h_01",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما أول حديث افتتح به الإمام البخاري صحيحه، وما آخر حديث ختم به (الجامع الصحيح)؟",
            questionEn = "Which Hadith opens Sahih al-Bukhari, and which Hadith concludes the entire book?",
            optionsAr = listOf(
                "أوله: «إنما الأعمال بالنيات»، وآخره: «كلمتان خفيفتان على اللسان ثقيلتان في الميزان»",
                "أوله: «بني الإسلام على خمس»، وآخره: «إنما الأعمال بالنيات»",
                "أوله: «الدين النصيحة»، وآخره: «من يرد الله به خيراً يفقهه في الدين»",
                "أوله: «إنما الأعمال بالنيات»، وآخره: «لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه»"
            ),
            optionsEn = listOf(
                "First: 'Actions are by intentions'; Last: 'Two words light on the tongue, heavy on the Scale'",
                "First: 'Islam is built on five'; Last: 'Actions are by intentions'",
                "First: 'Religion is sincerity'; Last: 'Whomever Allah wills good for...'",
                "First: 'Actions are by intentions'; Last: 'None of you truly believes until he loves for his brother...'"
            ),
            correctIndex = 0,
            explanationAr = "افتتح الإمام البخاري صحيحه بحديث عمر «إنما الأعمال بالنيات» (رقم ١) وختمه في كتاب التوحيد بحديث أبي هريرة «كلمتان حبيبتان إلى الرحمن...» (رقم ٧٥٦٣).",
            explanationEn = "Al-Bukhari intentionally opened with sincerity of intention (#1) and closed with the words heavy on the Scale (#7563).",
            referenceAr = "صحيح البخاري: الحديث رقم ١ والحديث رقم ٧٥٦٣"
        ),
        GrandCompetitionQuestion(
            id = "h_02",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في علم مصطلح الحديث: ما الفرق الدقيق بين الحديث (المُرسَل) والحديث (المُعلَّق)؟",
            questionEn = "In Hadith sciences, what is the precise distinction between a 'Mursal' and a 'Mu'allaq' Hadith?",
            optionsAr = listOf(
                "المُرسل ما سقط من آخر إسناده من بعد التابعي، والمُعلق ما حُذف من مبتدأ إسناده راوٍ فأكثر ولو إلى آخره",
                "المُرسل ما حُذف من أول إسناده، والمُعلق ما حُذف من وسطه فقط",
                "المُرسل ما رواه صحابي صغير، والمُعلق ما رواه تابعي عن تابعي",
                "كلاهما مصطلح واحد للحديث الضعيف المنقطع"
            ),
            optionsEn = listOf(
                "Mursal omits the Companion after the Tabi'i; Mu'allaq omits one or more narrators from the beginning of the chain",
                "Mursal omits from the beginning; Mu'allaq omits only from the middle",
                "Mursal is narrated by a young Companion; Mu'allaq by two Tabi'in",
                "Both are synonyms for any weak broken chain"
            ),
            correctIndex = 0,
            explanationAr = "المُرسل عند المحدثين: ما أضافه التابعي إلى النبي ﷺ بسقوط الصحابي، أما المُعلّق فهو ما حُذف من مبدأ إسناده (من جهة المصنف) راوٍ أو أكثر على التوالي.",
            explanationEn = "Mursal is attributed directly to the Prophet ﷺ by a Tabi'i; Mu'allaq drops one or more narrators from the compiler's end of the chain.",
            referenceAr = "نخبة الفكر للحافظ ابن حجر العسقلاني"
        ),
        GrandCompetitionQuestion(
            id = "h_03",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "من هو الصحابي الذي يحتل المرتبة الثانية بعد أبي هريرة في كثرة رواية الحديث عن النبي ﷺ؟",
            questionEn = "Who ranks second after Abu Hurayrah (RA) among the most prolific Companion narrators (Al-Mukthirun)?",
            optionsAr = listOf("عبد الله بن عمر بن الخطاب رضي الله عنهما", "أنس بن مالك رضي الله عنه", "عائشة أم المؤمنين رضي الله عنها", "عبد الله بن عباس رضي الله عنهما"),
            optionsEn = listOf("Abdullah ibn Umar (RA)", "Anas ibn Malik (RA)", "Aishah (RA)", "Abdullah ibn Abbas (RA)"),
            correctIndex = 0,
            explanationAr = "السبعة المكثرون بالترتيب: أبو هريرة (٥٣٧٤)، ثم ابن عمر (٢٦٣٠)، ثم أنس بن مالك (٢٢٨٦)، ثم عائشة (٢٢١٠)، ثم ابن عباس (١٦٦٠)، ثم جابر (١٥٤٠)، ثم أبو سعيد الخدري (١١٧٠).",
            explanationEn = "The top narrators in order are Abu Hurayrah (5,374), Ibn Umar (2,630), Anas (2,286), Aishah (2,210), Ibn Abbas (1,660), Jabir (1,540), and Abu Sa'id al-Khudri (1,170).",
            referenceAr = "تدريب الراوي للسيوطي · المكثرون من الصحابة"
        ),
        GrandCompetitionQuestion(
            id = "h_04",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما السلسلة الذهبية التي وصفها الإمام البخاري بأنها (أصح الأسانيد كلها)؟",
            questionEn = "Which chain of narration did Imam al-Bukhari designate as 'the soundest of all chains' (Asahh al-Asanid)?",
            optionsAr = listOf(
                "مالك عن نافع عن ابن عمر رضي الله عنهما",
                "الزهري عن سالم عن أبيه ابن عمر",
                "سفيان الثوري عن منصور عن إبراهيم عن علقمة عن ابن مسعود",
                "شعبة عن قتادة عن أنس بن مالك"
            ),
            optionsEn = listOf(
                "Malik from Nafi' from Ibn Umar (RA)",
                "Az-Zuhri from Salim from Ibn Umar",
                "Sufyan ath-Thawri from Mansur from Ibrahim from Alqamah from Ibn Mas'ud",
                "Shu'bah from Qatadah from Anas ibn Malik"
            ),
            correctIndex = 0,
            explanationAr = "نص الإمام البخاري على أن أصح الأسانيد كلها: مالك عن نافع عن ابن عمر، وزاد العلماء فوقها: الشافعي عن مالك عن نافع عن ابن عمر، وأحمد عن الشافعي...",
            explanationEn = "Imam al-Bukhari famously declared 'Malik -> Nafi' -> Ibn Umar' to be the Golden Chain (Asahh al-Asanid).",
            referenceAr = "معرفة علوم الحديث للحاكم وتدريب الراوي"
        ),
        GrandCompetitionQuestion(
            id = "h_05",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "ما تعريف الحديث (الشاذّ) عند الإمام الشافعي والحافظ ابن حجر؟",
            questionEn = "How do Imam ash-Shafi'i and Ibn Hajar define a 'Shadh' (anomalous) Hadith?",
            optionsAr = listOf(
                "ما رواه المقبول (الثقة) مخالفاً لمن هو أولى منه (أوثق أو أكثر عدداً)",
                "ما رواه الضعيف مخالفاً للثقات",
                "ما تفرد به راوٍ واحد مهما كانت ثقته ولو لم يخالف أحداً",
                "ما اضطرب فيه الراوي بين الرفع والوقف"
            ),
            optionsEn = listOf(
                "What a reliable narrator reports in contradiction to someone more reliable or more numerous",
                "What a weak narrator reports contradicting reliable narrators",
                "Any solitary narration even without contradiction",
                "Any Hadith vacillating between Marfu' and Mawquf"
            ),
            correctIndex = 0,
            explanationAr = "الشاذ هو مخالفة المقبول لمن هو أرجح منه، أما مخالفة الضعيف للثقات فتسمى (المنكر)، وتفرد الثقة دون مخالفة قد يكون صحيحاً غريباً كحديث «إنما الأعمال بالنيات».",
            explanationEn = "Shadh is a trustworthy narrator contradicting a stronger/larger group; a weak narrator contradicting the trustworthy is Munkar.",
            referenceAr = "نزهة النظر بشرح نخبة الفكر لابن حجر"
        ),
        GrandCompetitionQuestion(
            id = "h_06",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "كم عدد الأحاديث في كتاب «الأربعون النووية» للإمام النووي رحمه الله بالضبط (قبل زيادة ابن رجب)؟",
            questionEn = "How many Hadiths are actually contained in Imam An-Nawawi's 'Al-Arba'un An-Nawawiyyah' (before Ibn Rajab's addition)?",
            optionsAr = listOf("٤٢ حديثاً", "٤٠ حديثاً بالضبط", "٥٠ حديثاً", "٤٥ حديثاً"),
            optionsEn = listOf("42 Hadiths", "Exactly 40 Hadiths", "50 Hadiths", "45 Hadiths"),
            correctIndex = 0,
            explanationAr = "جمع الإمام النووي ٤٢ حديثاً في الأربعين النووية، ثم زاد عليها الحافظ ابن رجب الحنبلي ٨ أحاديث فصارت ٥٠ حديثاً في شرحه «جامع العلوم والحكم».",
            explanationEn = "Imam An-Nawawi compiled 42 Hadiths; Ibn Rajab later added 8 more to make 50 in Jami' al-Ulum wal-Hikam.",
            referenceAr = "جامع العلوم والحكم لابن رجب الحنبلي"
        ),
        GrandCompetitionQuestion(
            id = "h_07",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما المقصود بـ (ثلاثيات البخاري) وكم عددها في الصحيح؟",
            questionEn = "What are 'Thulathiyyat al-Bukhari' and how many exist in Sahih al-Bukhari?",
            optionsAr = listOf(
                "الأحاديث التي بين البخاري والنبي ﷺ فيها ٣ رواة فقط، وعددها ٢٢ حديثاً",
                "الأحاديث التي رواها ٣ صحابة معاً، وعددها ٣٣ حديثاً",
                "الأحاديث التي كررها البخاري ٣ مرات فقط، وعددها ٤٠ حديثاً",
                "الأحاديث التي رواها البخاري عن ٣ من شيوخه معاً، وعددها ١٢ حديثاً"
            ),
            optionsEn = listOf(
                "Hadiths with only 3 narrators between Al-Bukhari and the Prophet ﷺ (22 Hadiths)",
                "Hadiths narrated jointly by 3 Companions (33 Hadiths)",
                "Hadiths repeated 3 times in Sahih al-Bukhari (40 Hadiths)",
                "Hadiths narrated from 3 teachers simultaneously (12 Hadiths)"
            ),
            correctIndex = 0,
            explanationAr = "الثلاثيات هي أعلى أسانيد البخاري علوّاً؛ بينه وبين النبي ﷺ ثلاثة رواة فقط (شيخه، وتابعي، وصحابي)، وعددها ٢٢ حديثاً في الصحيح.",
            explanationEn = "Thulathiyyat are Al-Bukhari's highest chains—only 3 links to the Prophet ﷺ—totaling 22 Hadiths.",
            referenceAr = "مقدمة فتح الباري للحافظ ابن حجر"
        ),
        GrandCompetitionQuestion(
            id = "h_08",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "من مؤلف أشهر شرح لصحيح البخاري «فتح الباري»، ومن مؤلف أشهر شرح لصحيح مسلم «المنهاج»؟",
            questionEn = "Who authored 'Fath al-Bari' (on Bukhari) and 'Al-Minhaj' (on Muslim)?",
            optionsAr = listOf(
                "ابن حجر العسقلاني (فتح الباري) والإمام النووي (المنهاج)",
                "الإمام النووي (فتح الباري) وابن حجر العسقلاني (المنهاج)",
                "بدر الدين العيني (فتح الباري) والقاضي عياض (المنهاج)",
                "القرطبي (فتح الباري) وابن رجب (المنهاج)"
            ),
            optionsEn = listOf(
                "Ibn Hajar al-Asqalani (Fath al-Bari) & Imam An-Nawawi (Al-Minhaj)",
                "Imam An-Nawawi (Fath al-Bari) & Ibn Hajar (Al-Minhaj)",
                "Badr al-Din al-Ayni & Qadi Iyad",
                "Al-Qurtubi & Ibn Rajab"
            ),
            correctIndex = 0,
            explanationAr = "أتمّ الحافظ ابن حجر العسقلاني «فتح الباري» في قرابة ٢٥ عاماً، وشرح الإمام يحيى بن شرف النووي صحيح مسلم في «المنهاج».",
            explanationEn = "Ibn Hajar al-Asqalani authored Fath al-Bari over ~25 years, and Imam An-Nawawi wrote Al-Minhaj on Sahih Muslim.",
            referenceAr = "تاريخ التراث الحديثي"
        ),
        GrandCompetitionQuestion(
            id = "h_09",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "في حديث «سبعة يظلهم الله في ظله يوم لا ظل إلا ظله» (متفق عليه)، من الصحابي راوي هذا الحديث؟",
            questionEn = "Which Companion narrated the agreed-upon Hadith of 'The Seven whom Allah will shade on the Day there is no shade but His'?",
            optionsAr = listOf("أبو هريرة رضي الله عنه", "أبو سعيد الخدري رضي الله عنه", "عبد الله بن مسعود رضي الله عنه", "معاذ بن جبل رضي الله عنه"),
            optionsEn = listOf("Abu Hurayrah (RA)", "Abu Sa'id al-Khudri (RA)", "Abdullah ibn Mas'ud (RA)", "Mu'adh ibn Jabal (RA)"),
            correctIndex = 0,
            explanationAr = "رواه أبو هريرة رضي الله عنه وأخرجه البخاري (٦٦٠) ومسلم (١٠٣١) متفقاً عليه.",
            explanationEn = "Narrated by Abu Hurayrah (RA) in Sahih al-Bukhari (660) and Sahih Muslim (1031).",
            referenceAr = "صحيح البخاري (٦٦٠) وصحيح مسلم (١٠٣١)"
        ),
        GrandCompetitionQuestion(
            id = "h_10",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما الفرق المشهور بين منهج البخاري ومنهج مسلم في اشتراط «المعاصرة واللقيا» في الإسناد المعنعن؟",
            questionEn = "What is the famous methodological difference between Bukhari and Muslim regarding 'Mu'asarah' and 'Luqya' in Mu'an'an chains?",
            optionsAr = listOf(
                "البخاري يشترط ثبوت اللقيا ولو مرة مع المعاصرة، ومسلم يكتفي بإمكان اللقيا مع المعاصرة وانتفاء التدليس",
                "مسلم يشترط ثبوت اللقيا، والبخاري يكتفي بالمعاصرة",
                "كلاهما لا يشترط المعاصرة في الإسناد المعنعن",
                "البخاري يقبل تدليس الشيوخ ومسلم يرفضه"
            ),
            optionsEn = listOf(
                "Bukhari requires proven meeting (Luqya) at least once; Muslim suffices with contemporaneity and possibility of meeting (without Tadlis)",
                "Muslim requires proven meeting; Bukhari suffices with contemporaneity",
                "Neither requires contemporaneity",
                "Bukhari accepts Tadlis while Muslim rejects it"
            ),
            correctIndex = 0,
            explanationAr = "اشترط البخاري وشيخه علي بن المديني ثبوت اللقاء ولو مرة واحدة، في حين دافع مسلم في مقدمة صحيحه عن الاكتفاء بالمعاصرة وإمكان اللقيا مع السلامة من التدليس.",
            explanationEn = "Al-Bukhari and Ali ibn al-Madini required proven meeting; Imam Muslim argued in his Muqaddimah that contemporaneity and non-Tadlis suffice.",
            referenceAr = "مقدمة صحيح مسلم وفتح المغيث للسخاوي"
        ),
        GrandCompetitionQuestion(
            id = "h_11",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "في حديث جبريل المشهور في تعليم الإسلام والإيمان والإحسان، من الصحابي الذي رواه في مطلع صحيح مسلم؟",
            questionEn = "Which Companion narrated the famous Hadith of Jibril placed at the very start of Kitab al-Iman in Sahih Muslim?",
            optionsAr = listOf("عمر بن الخطاب رضي الله عنه", "علي بن أبي طالب رضي الله عنه", "أبو ذر الغفاري رضي الله عنه", "أبو موسى الأشعري رضي الله عنه"),
            optionsEn = listOf("Umar ibn al-Khattab (RA)", "Ali ibn Abi Talib (RA)", "Abu Dharr al-Ghifari (RA)", "Abu Musa al-Ash'ari (RA)"),
            correctIndex = 0,
            explanationAr = "استهل الإمام مسلم كتاب الإيمان بحديث عمر بن الخطاب رضي الله عنه رقم (٨) في قصة قدوم جبريل عليه السلام في صورة رجل شديد بياض الثياب.",
            explanationEn = "Imam Muslim placed Umar ibn al-Khattab's narration of the Hadith of Jibril first in Kitab al-Iman (Sahih Muslim #8).",
            referenceAr = "صحيح مسلم (٨)"
        ),
        GrandCompetitionQuestion(
            id = "h_12",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما الاسم الكامل الدقيق لصحيح البخاري كما سمّاه الإمام البخاري بنفسه؟",
            questionEn = "What is the exact full title Imam al-Bukhari gave to his Sahih?",
            optionsAr = listOf(
                "الجامع المسند الصحيح المختصر من أمور رسول الله ﷺ وسننه وأيامه",
                "المسند الصحيح المختصر بنقل العدل عن العدل",
                "الجامع الصحيح الكبير في أحاديث البشير النذير",
                "السنن الصحيحة المسندة في الفقه والتوحيد"
            ),
            optionsEn = listOf(
                "Al-Jami' al-Musnad as-Sahih al-Mukhtasar min Umur Rasulillah ﷺ wa Sunanihi wa Ayyamihi",
                "Al-Musnad as-Sahih al-Mukhtasar bi-Naql al-'Adl 'an al-'Adl",
                "Al-Jami' as-Sahih al-Kabir",
                "As-Sunan as-Sahihah al-Musnadah"
            ),
            correctIndex = 0,
            explanationAr = "سمّاه البخاري: «الجامع المسند الصحيح المختصر من أمور رسول الله ﷺ وسننه وأيامه»، أما الاسم الثاني في الخيارات فهو اسم صحيح مسلم.",
            explanationEn = "The first title is Bukhari's exact full title; the second choice is Imam Muslim's exact title for Sahih Muslim.",
            referenceAr = "هدي الساري مقدمة فتح الباري"
        ),
        GrandCompetitionQuestion(
            id = "h_13",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "من الصحابي الملقّب بـ (حافظ الأمة في الفرائض) والذي روى عنه النبي ﷺ: «أفرض أمتي...»؟",
            questionEn = "Which Companion did the Prophet ﷺ praise as the most knowledgeable of his Ummah in inheritance law (Fara'id)?",
            optionsAr = listOf("زيد بن ثابت رضي الله عنه", "معاذ بن جبل رضي الله عنه", "أُبيّ بن كعب رضي الله عنه", "أبو عبيدة بن الجراح رضي الله عنه"),
            optionsEn = listOf("Zayd ibn Thabit (RA)", "Mu'adh ibn Jabal (RA)", "Ubayy ibn Ka'b (RA)", "Abu Ubaydah ibn al-Jarrah (RA)"),
            correctIndex = 0,
            explanationAr = "في حديث أنس رضي الله عنه (الترمذي وابن ماجه وصححه الألباني): «أفرضهم زيد بن ثابت، وأعلمهم بالحلال والحرام معاذ بن جبل، وأقرؤهم لكتاب الله أبي بن كعب».",
            explanationEn = "The Prophet ﷺ said: 'Most knowledgeable in inheritance is Zayd ibn Thabit, in halal & haram is Mu'adh, and best reciter is Ubayy.'",
            referenceAr = "سنن الترمذي (٣٧٩٠) ومسند أحمد"
        ),
        GrandCompetitionQuestion(
            id = "h_14",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "في حديث «إن الله كتب الإحسان على كل شيء» (رواه مسلم)، من الصحابي راوي الحديث؟",
            questionEn = "Which Companion narrated the Hadith 'Verily Allah has prescribed excellence (Ihsan) in all things' (Sahih Muslim)?",
            optionsAr = listOf("شدّاد بن أوس رضي الله عنه", "أبو الدرداء رضي الله عنه", "ثوبان رضي الله عنه", "النعمان بن بشير رضي الله عنه"),
            optionsEn = listOf("Shaddad ibn Aws (RA)", "Abu ad-Darda (RA)", "Thawban (RA)", "An-Nu'man ibn Bashir (RA)"),
            correctIndex = 0,
            explanationAr = "رواه الصحابي الجليل شداد بن أوس رضي الله عنه وأخرجه مسلم (١٩٥٥) وهو الحديث السابع عشر في الأربعين النووية.",
            explanationEn = "Narrated by Shaddad ibn Aws (RA) in Sahih Muslim (1955), Hadith #17 of An-Nawawi's Forty.",
            referenceAr = "صحيح مسلم (١٩٥٥)"
        ),

        // =========================================================================
        // 3. FIQH, USUL & AQEEDAH (12 Scholarly Questions)
        // =========================================================================
        GrandCompetitionQuestion(
            id = "f_01",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في فقه الحج: ما الفرق الجوهري بين (الركن) و(الواجب) في مناسك الحج عند الجمهور؟",
            questionEn = "In Hajj jurisprudence, what is the critical difference between a Pillar (Rukn) and an Obligation (Wajib)?",
            optionsAr = listOf(
                "الركن لا يصح الحج بدونه ولا يُجبر بدم، أما الواجب فيصح الحج بدونه ويُجبر بدم عند تركه",
                "الركن يُجبر بدم، والواجب لا يُجبر بدم",
                "الركن والواجب متساويان في وجوب الإعادة في العام القادم",
                "ترك الواجب يبطل الحج فوراً كالوقوف بعرفة"
            ),
            optionsEn = listOf(
                "Omitting a Rukn invalidates Hajj and cannot be compensated by a sacrifice; omitting a Wajib keeps Hajj valid with a compensatory sacrifice (Dam)",
                "A Rukn is compensated by Dam, while a Wajib is not",
                "Both require repeating Hajj the next year",
                "Omitting a Wajib immediately nullifies Hajj"
            ),
            correctIndex = 0,
            explanationAr = "أركان الحج أربعة (الإحرام، الوقوف بعرفة، طواف الإفاضة، السعي) لا يصح الحج إلا بها، أما الواجبات (كالمبيت بمزدلفة ومنى ورمي الجمار والحلق وطواف الوداع) فتُجبر بدم إذا تُركت.",
            explanationEn = "The 4 Pillars (Ihram, Arafah, Tawaf al-Ifadah, Sa'i) cannot be substituted; Wajib acts like Muzdalifah/Mina/Rami are compensated by Dam.",
            referenceAr = "المغني لابن قدامة والمجموع للنووي"
        ),
        GrandCompetitionQuestion(
            id = "f_02",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "ما نصاب زكاة الذهب الخالص عيار ٢٤ بالجرامات عند جمهور الفقهاء المعاصرين والمجامع الفقهية؟",
            questionEn = "What is the Nisab (minimum Zakat threshold) for pure 24K gold in grams according to major Islamic Fiqh academies?",
            optionsAr = listOf("٨٥ جراماً من الذهب الخالص (٢٠ مثقالاً)", "٥٠ جراماً من الذهب الخالص", "١٠٠ جرام من الذهب الخالص", "٥٩٥ جراماً من الذهب الخالص"),
            optionsEn = listOf("85 grams of pure gold (20 Mithqal)", "50 grams of pure gold", "100 grams of pure gold", "595 grams of pure gold"),
            correctIndex = 0,
            explanationAr = "نصاب الذهب ٢٠ ديناراً (مثقالاً) ويعادل ٨٥ جراماً من الذهب الخالص، أما ٥٩٥ جراماً فهو نصاب الفضة (٢٠٠ درهم).",
            explanationEn = "Gold Nisab is 20 Mithqal ≈ 85g pure gold (while 595g is the Nisab for silver).",
            referenceAr = "قرارات مجمع الفقه الإسلامي · فقه الزكاة"
        ),
        GrandCompetitionQuestion(
            id = "f_03",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في علم المواريث (الفرائض): إذا مات رجل وترك (زوجة + أماً + أباً + ابناً)، فما نصيب الزوجة والأم؟",
            questionEn = "In Islamic inheritance (Fara'id): If a man dies leaving a wife, mother, father, and a son, what are the shares of the wife and mother?",
            optionsAr = listOf("للزوجة الثمن (1/8) وللأم السدس (1/6)", "للزوجة الربع (1/4) وللأم الثلث (1/3)", "للزوجة الثمن (1/8) وللأم الثلث (1/3)", "للزوجة الربع (1/4) وللأم السدس (1/6)"),
            optionsEn = listOf("Wife gets 1/8 and Mother gets 1/6", "Wife gets 1/4 and Mother gets 1/3", "Wife gets 1/8 and Mother gets 1/3", "Wife gets 1/4 and Mother gets 1/6"),
            correctIndex = 0,
            explanationAr = "لوجود الفرع الوارث (الابن): ينزل نصيب الزوجة من الربع إلى الثمن (1/8)، وينزل نصيب الأم من الثلث إلى السدس (1/6)، وللأب السدس (1/6)، والباقي للابن تعصيباً.",
            explanationEn = "Due to the presence of a surviving child (son), the wife's share drops from 1/4 to 1/8, and each parent gets 1/6, with the remainder going to the son.",
            referenceAr = "سورة النساء: ١١-١٢ · علم الفرائض"
        ),
        GrandCompetitionQuestion(
            id = "f_04",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "في أصول الفقه: ما القاعدة الفقهية الكبرى التي يُفرّع عليها: «المشقة تجلب التيسير» و«الضرر يُزال»؟",
            questionEn = "How many Universal Legal Maxims (Al-Qawa'id Al-Fiqhiyyah Al-Kubra) are agreed upon as the five foundational pillars of Fiqh?",
            optionsAr = listOf("خمس قواعد كبرى (الأمور بمقاصدها، اليقين لا يزول بالشك، المشقة، الضرر، العادة)", "ثلاث قواعد فقط", "سبع قواعد كبرى", "قاعدتان فقط"),
            optionsEn = listOf("Five grand maxims (Intentions, Certainty, Hardship, Harm, Custom)", "Only three maxims", "Seven grand maxims", "Only two maxims"),
            correctIndex = 0,
            explanationAr = "القواعد الفقهية الخمس الكبرى التي اتفق عليها الفقهاء: الأمور بمقاصدها، اليقين لا يزول بالشك، المشقة تجلب التيسير، الضرر يزال، العادة محكّمة.",
            explanationEn = "The five universal maxims are: Matters by intentions, Certainty is not removed by doubt, Hardship begets ease, Harm is removed, and Custom is authoritative.",
            referenceAr = "الأشباه والنظائر للسيوطي وابن نجيم"
        ),
        GrandCompetitionQuestion(
            id = "f_05",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "في العقيدة الإسلامية: ما الأقسام الثلاثة المعروفة للتوحيد بالاستقراء من نصوص الكتاب والسنة؟",
            questionEn = "What are the three well-known categories of Tawheed derived inductively from the Quran and Sunnah?",
            optionsAr = listOf(
                "توحيد الربوبية، توحيد الألوهية (العبادة)، توحيد الأسماء والصفات",
                "توحيد الإيمان، توحيد الإسلام، توحيد الإحسان",
                "توحيد الفقه، توحيد التفسير، توحيد الحديث",
                "توحيد القول، توحيد الفعل، توحيد النية"
            ),
            optionsEn = listOf(
                "Tawheed ar-Rububiyyah, al-Uluhiyyah, and al-Asma' was-Sifat",
                "Tawheed al-Iman, al-Islam, and al-Ihsan",
                "Tawheed al-Fiqh, at-Tafsir, and al-Hadith",
                "Tawheed of speech, action, and intention"
            ),
            correctIndex = 0,
            explanationAr = "جمع الله الثلاثة في آية واحدة في سورة مريم (٦٥): ﴿رَّبُّ السَّمَاوَاتِ وَالْأَرْضِ وَمَا بَيْنَهُمَا فَاعْبُدْهُ وَاصْطَبِرْ لِعِبَادَتِهِ ۚ هَلْ تَعْلَمُ لَهُ سَمِيًّا﴾.",
            explanationEn = "All three appear together in Surah Maryam (19:65): Lordship (Rabb), Worship (Fa'budhu), and Uniqueness of Names/Attributes (Hal ta'lamu lahu samiyya).",
            referenceAr = "سورة مريم: ٦٥ · شرح العقيدة الطحاوية"
        ),
        GrandCompetitionQuestion(
            id = "f_06",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما حكم (سجود السهو) عند نسيان التشهد الأول في الصلاة الرباعية والقيام إلى الركعة الثالثة واستتمام القيام؟",
            questionEn = "If a worshipper forgets the first Tashahhud in a 4-rak'ah prayer and stands fully upright for the 3rd rak'ah, what is the Sunnah ruling?",
            optionsAr = listOf(
                "لا يرجع للجلوس، ويكمل صلاته ويسجد سجدتين للسهو قبل السلام",
                "يجب عليه الرجوع للجلوس فوراً ولو استتم قائماً",
                "تبطل صلاته ويلزمه إعادتها من البداية",
                "يكمل صلاته ولا شيء عليه مطلقاً"
            ),
            optionsEn = listOf(
                "Do not sit back down; complete the prayer and perform two Sujud as-Sahw before Taslim",
                "Must immediately sit back down even after standing upright",
                "The prayer is invalidated and must be restarted",
                "Continue with no Sujud as-Sahw required"
            ),
            correctIndex = 0,
            explanationAr = "في حديث عبد الله بن بحينة المتفق عليه (البخاري ٨٢٩، مسلم ٥٧٠): قام النبي ﷺ من اثنتين من الظهر ولم يجلس، فلما قضى صلاته سجد سجدتين قبل أن يسلم.",
            explanationEn = "In Bukhari (829) & Muslim (570), the Prophet ﷺ stood from the 2nd rak'ah without sitting and performed two prostrations of forgetfulness before Taslim.",
            referenceAr = "صحيح البخاري (٨٢٩) وصحيح مسلم (٥٧٠)"
        ),
        GrandCompetitionQuestion(
            id = "f_07",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "ما الأصناف الثمانية المستحقون للزكاة بنص سورة التوبة (آية ٦٠)، وأي صنف مما يلي ليس منها؟",
            questionEn = "Which of the following is NOT one of the eight Quranic categories of Zakat recipients in At-Tawbah (9:60)?",
            optionsAr = listOf("بناء المساجد والإنفاق على الأصول والفروع الأغنياء", "الغارمون", "ابن السبيل", "المؤلفة قلوبهم"),
            optionsEn = listOf("Building mosques or wealthy parents/children", "Those in debt (Al-Gharimun)", "Stranded travelers (Ibn as-Sabil)", "Those whose hearts are reconciled"),
            correctIndex = 0,
            explanationAr = "الأصناف الثمانية محصورة في آية التوبة (٦٠): الفقراء، المساكين، العاملون عليها، المؤلفة قلوبهم، وفي الرقاب، والغارمون، وفي سبيل الله، وابن السبيل.",
            explanationEn = "Surah At-Tawbah (9:60) restricts Zakat to the 8 specified categories; mosque construction is funded by general Sadaqah/Waqf according to the majority.",
            referenceAr = "سورة التوبة: ٦٠"
        ),
        GrandCompetitionQuestion(
            id = "f_08",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "ما الأيام الخمسة التي يحرم صيامها بالإجماع في السنة الهجرية؟",
            questionEn = "Which five days of the Hijri year are prohibited for fasting by consensus?",
            optionsAr = listOf(
                "يوم عيد الفطر، يوم عيد الأضحى، وأيام التشريق الثلاثة (١١، ١٢، ١٣ ذي الحجة)",
                "أيام البيض الثلاثة ويوم عرفة وعاشوراء",
                "يوم الشك ويوم الجمعة ويوم السبت وأول رمضان وآخره",
                "عيد الفطر والأضحى واليوم العاشر من محرم ويوم المولد"
            ),
            optionsEn = listOf(
                "Eid al-Fitr, Eid al-Adha, and the 3 days of Tashriq (11–13 Dhul-Hijjah)",
                "The 3 White Days, Arafah, and Ashura",
                "Day of Doubt, Friday, Saturday, start and end of Ramadan",
                "The two Eids and Ashura"
            ),
            correctIndex = 0,
            explanationAr = "نهى النبي ﷺ عن صيام العيدين (متفق عليه)، وقال في أيام التشريق: «أيام التشريق أيام أكل وشرب وذكر لله» (مسلم ١١٤١) مع استثناء المتمتع والقارن العادم للهدي.",
            explanationEn = "Fasting is forbidden on both Eids and the 3 days of Tashriq (Sahih Muslim 1141), except for the pilgrim lacking a sacrificial animal.",
            referenceAr = "صحيح مسلم (١١٤١) وصحيح البخاري (١٩٩٢)"
        ),
        GrandCompetitionQuestion(
            id = "f_09",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "من أول من دوّن علم «أصول الفقه» في كتاب مستقل، وما اسم هذا الكتاب؟",
            questionEn = "Who authored the first independent treatise on Usul al-Fiqh (Principles of Jurisprudence), and what is its title?",
            optionsAr = listOf("الإمام الشافعي · كتاب «الرسالة»", "الإمام مالك · كتاب «الموطأ»", "الإمام أبو حنيفة · «الفقه الأكبر»", "الإمام الغزالي · «المستصفى»"),
            optionsEn = listOf("Imam ash-Shafi'i · 'Ar-Risalah'", "Imam Malik · 'Al-Muwatta'", "Imam Abu Hanifah · 'Al-Fiqh al-Akbar'", "Al-Ghazali · 'Al-Mustasfa'"),
            correctIndex = 0,
            explanationAr = "الإمام محمد بن إدريس الشافعي رحمه الله هو أول من صنّف في أصول الفقه تصنيفاً مستقلاً في كتابه العظيم «الرسالة» بطلب من عبد الرحمن بن مهدي.",
            explanationEn = "Imam Muhammad ibn Idris ash-Shafi'i pioneered Usul al-Fiqh as a formal discipline with his classic work 'Ar-Risalah'.",
            referenceAr = "تاريخ التشريع الإسلامي · الرسالة للشافعي"
        ),
        GrandCompetitionQuestion(
            id = "f_10",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "في العقيدة: ما المراتب الأربع للإيمان بالقضاء والقدر التي لا يتم إيمان العبد بالقدر إلا بها؟",
            questionEn = "What are the four essential pillars (Maratib) of belief in Divine Decree (Al-Qadar)?",
            optionsAr = listOf("العلم، الكتابة (في اللوح المحفوظ)، المشيئة، الخلق", "النية، القول، العمل، الصبر", "الدعاء، التوكل، الرضا، الشكر", "السمع، البصر، الكلام، الإرادة"),
            optionsEn = listOf("Knowledge, Writing (Al-Lawh al-Mahfuz), Will, Creation", "Intention, Speech, Action, Patience", "Supplication, Reliance, Contentment, Gratitude", "Hearing, Sight, Speech, Will"),
            correctIndex = 0,
            explanationAr = "مراتب القدر الأربع: العلم الأزلي الشامل، وكتابة المقادير في اللوح المحفوظ، ومشيئة الله النافذة، وخلقه لكل شيء.",
            explanationEn = "The 4 pillars of Qadar are: Eternal Knowledge (Ilm), Recording (Kitabah), Sovereign Will (Mashi'ah), and Creation (Khalq).",
            referenceAr = "شفاء العليل لابن القيم وشرح الواسطية"
        ),
        GrandCompetitionQuestion(
            id = "f_11",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "ما المقدار الواجب في (زكاة الفطر) على كل مسلم ومسلمة كما ثبت في الصحيحين؟",
            questionEn = "What is the Prophetic measure of Zakat al-Fitr per person established in Bukhari & Muslim?",
            optionsAr = listOf("صاع من غالب قوت البلد (أربعة أمداد بنحو ٢.٥ إلى ٣ كجم تقريباً)", "نصف صاع من التمر فقط", "عُشر المال المدخر", "مدّ واحد فقط من البر"),
            optionsEn = listOf("One Sa' (4 Mudd, ~2.5–3 kg) of the local staple food", "Half a Sa' of dates only", "One-tenth of savings", "One single Mudd of wheat"),
            correctIndex = 0,
            explanationAr = "عن ابن عمر رضي الله عنهما: «فرض رسول الله ﷺ زكاة الفطر صاعاً من تمر أو صاعاً من شعير على العبد والحر والذكر والأنثى والصغير والكبير من المسلمين» (متفق عليه).",
            explanationEn = "Ibn Umar reported that the Prophet ﷺ obligated one Sa' (4 double-handfuls) of staple food per Muslim before the Eid prayer.",
            referenceAr = "صحيح البخاري (١٥٠٣) وصحيح مسلم (٩٨٤)"
        ),
        GrandCompetitionQuestion(
            id = "f_12",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في فقه الطهارة: كم مدة المسح على الخفين للمقيم وللمسافر، ومن متى يبدأ حساب المدة عند الجمهور؟",
            questionEn = "How long may a resident and a traveler wipe over leather socks (Khuffayn), and when does the duration start according to the majority?",
            optionsAr = listOf(
                "يوم وليلة للمقيم، وثلاثة أيام بلياليهن للمسافر، وتبدأ من أول مسح بعد الحدث",
                "ثلاثة أيام للمقيم، وأسبوع للمسافر، وتبدأ من وقت اللبس",
                "يوم للمقيم ويومان للمسافر، وتبدأ من الفجر التالي",
                "لا حدّ لمدة المسح ما لم ينزع الخف"
            ),
            optionsEn = listOf(
                "1 day & night for resident, 3 days & nights for traveler, starting from the first wiping after breaking Wudu",
                "3 days for resident, 1 week for traveler, starting from putting them on",
                "1 day for resident, 2 days for traveler, starting next Fajr",
                "No time limit as long as they remain worn"
            ),
            correctIndex = 0,
            explanationAr = "في صحيح مسلم (٢٧٦) عن علي رضي الله عنه: «جعل رسول الله ﷺ ثلاثة أيام ولياليهن للمسافر، ويوماً وليلة للمقيم»، والراجح عند جمهور العلماء أن المدة تبدأ من أول مسحة بعد الحدث.",
            explanationEn = "Sahih Muslim (276) establishes 24h for a resident and 72h for a traveler; the majority calculate from the first wipe after invalidating Wudu.",
            referenceAr = "صحيح مسلم (٢٧٦) والمغني لابن قدامة"
        ),

        // =========================================================================
        // 4. SEERAH & ISLAMIC HISTORY (12 Scholarly Questions)
        // =========================================================================
        GrandCompetitionQuestion(
            id = "s_01",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "في أي سنة هجرية وقعت (غزوة مؤتة)، ومن هم الأمراء الثلاثة الذين عيّنهم النبي ﷺ على الترتيب؟",
            questionEn = "In which Hijri year did the Battle of Mu'tah occur, and who were the three commanders appointed in order by the Prophet ﷺ?",
            optionsAr = listOf(
                "السنة ٨ هـ · زيد بن حارثة، ثم جعفر بن أبي طالب، ثم عبد الله بن رواحة رضي الله عنهم",
                "السنة ٥ هـ · خالد بن الوليد، ثم زيد بن حارثة، ثم جعفر بن أبي طالب",
                "السنة ٦ هـ · جعفر بن أبي طالب، ثم زيد بن حارثة، ثم أسامة بن زيد",
                "السنة ٩ هـ · أبو عبيدة، ثم زيد بن حارثة، ثم عبد الله بن رواحة"
            ),
            optionsEn = listOf(
                "8 AH · Zayd ibn Harithah, then Ja'far ibn Abi Talib, then Abdullah ibn Rawahah (RA)",
                "5 AH · Khalid ibn al-Walid, Zayd, Ja'far",
                "6 AH · Ja'far, Zayd, Usamah",
                "9 AH · Abu Ubaydah, Zayd, Ibn Rawahah"
            ),
            correctIndex = 0,
            explanationAr = "وقعت غزوة مؤتة في جمادى الأولى سنة ٨ هـ، واستشهد القادة الثلاثة على الترتيب الذي نصّ عليه النبي ﷺ، ثم أخذ الراية خالد بن الوليد رضي الله عنه وسُمّي يومئذٍ (سيف الله المسلول).",
            explanationEn = "Mu'tah took place in 8 AH; after the 3 appointed commanders were martyred in exact order, Khalid ibn al-Walid took the banner and earned the title 'Sword of Allah'.",
            referenceAr = "صحيح البخاري (٤٢٦٢) · الرحيق المختوم"
        ),
        GrandCompetitionQuestion(
            id = "s_02",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "من الصحابي الجليل الذي كتب وثيقة (صلح الحديبية) بين النبي ﷺ وسهيل بن عمرو في السنة السادسة للهجرة؟",
            questionEn = "Which Companion served as the scribe who wrote the Treaty of Hudaybiyyah in 6 AH?",
            optionsAr = listOf("علي بن أبي طالب رضي الله عنه", "زيد بن ثابت رضي الله عنه", "معاوية بن أبي سفيان رضي الله عنه", "أبو بكر الصديق رضي الله عنه"),
            optionsEn = listOf("Ali ibn Abi Talib (RA)", "Zayd ibn Thabit (RA)", "Mu'awiyah ibn Abi Sufyan (RA)", "Abu Bakr as-Siddiq (RA)"),
            correctIndex = 0,
            explanationAr = "كتبها علي بن أبي طالب رضي الله عنه، وحين اعترض سهيل بن عمرو على كتابة (محمد رسول الله) أمر النبي ﷺ علياً أن يمحوها فامتنع أدباً، فمحاها النبي ﷺ بيده الشريفة (البخاري ٢٦٩٩).",
            explanationEn = "Ali ibn Abi Talib (RA) wrote the treaty; when Suhayl objected to 'Messenger of Allah', Ali could not bring himself to erase it, so the Prophet ﷺ erased it himself.",
            referenceAr = "صحيح البخاري (٢٦٩٩) وصحيح مسلم (١٧٨٣)"
        ),
        GrandCompetitionQuestion(
            id = "s_03",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "كم كان عدد المبايعين في (بيعة العقبة الثانية / الكبرى)، وكم نقيباً اختار النبي ﷺ منهم؟",
            questionEn = "How many Ansar pledged allegiance at the Second Pledge of Aqabah, and how many leaders (Nuqaba') did the Prophet ﷺ select?",
            optionsAr = listOf("٧٣ رجلاً وامرأتان (٧٥)، واختار منهم ١٢ نقيباً", "١٢ رجلاً فقط، واختار منهم ٣ نقباء", "٤٠ رجلاً، واختار منهم ١٠ نقباء", "١٠٠ رجل و٥ نساء، واختار منهم ١٥ نقيباً"),
            optionsEn = listOf("73 men & 2 women (75 total), with 12 leaders (Nuqaba')", "12 men only, 3 leaders", "40 men, 10 leaders", "100 men & 5 women, 15 leaders"),
            correctIndex = 0,
            explanationAr = "حضر بيعة العقبة الثانية ٧٣ رجلاً وامرأتان (نسيبة بنت كعب وأسماء بنت عمرو)، واختار النبي ﷺ اثني عشر نقيباً: ٩ من الخزرج و٣ من الأوس.",
            explanationEn = "73 men and 2 women (Nusaybah bint Ka'b & Asma' bint Amr) pledged at Second Aqabah; 12 Nuqaba' were chosen (9 Khazraj, 3 Aws).",
            referenceAr = "سيرة ابن هشام · الرحيق المختوم"
        ),
        GrandCompetitionQuestion(
            id = "s_04",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "من هو أول سفير في الإسلام أرسله النبي ﷺ إلى المدينة المنورة ليعلّم أهلها القرآن ويفقههم في الدين؟",
            questionEn = "Who was the very first ambassador in Islam sent by the Prophet ﷺ to teach the Quran in Madinah?",
            optionsAr = listOf("مصعب بن عمير رضي الله عنه", "معاذ بن جبل رضي الله عنه", "أبو موسى الأشعري رضي الله عنه", "دحية الكلبي رضي الله عنه"),
            optionsEn = listOf("Mus'ab ibn Umayr (RA)", "Mu'adh ibn Jabal (RA)", "Abu Musa al-Ash'ari (RA)", "Dihyah al-Kalbi (RA)"),
            correctIndex = 0,
            explanationAr = "أرسل النبي ﷺ مصعب بن عمير رضي الله عنه بعد بيعة العقبة الأولى، فأسلم على يديه سادة المدينة كسعد بن معاذ وأسيد بن حضير رضي الله عنهما.",
            explanationEn = "Mus'ab ibn Umayr (RA) was sent after the First Pledge of Aqabah and guided Madinah's leaders Sa'd ibn Mu'adh and Usayd ibn Hudayr to Islam.",
            referenceAr = "صحيح البخاري (٣٩٢٥) وسيرة ابن هشام"
        ),
        GrandCompetitionQuestion(
            id = "s_05",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "من الذي أشار على النبي ﷺ بحفر الخندق حول المدينة في غزوة الأحزاب (٥ هـ)، وما الذي قاله النبي ﷺ في شأنه؟",
            questionEn = "Who proposed digging the trench at the Battle of Al-Ahzab (5 AH), and what honorific did the Prophet ﷺ bestow upon him?",
            optionsAr = listOf(
                "سلمان الفارسي رضي الله عنه، وقال ﷺ: «سلمان منا آل البيت»",
                "الحباب بن المنذر رضي الله عنه، وقال ﷺ: «أشرت بالرأي»",
                "سعد بن عبادة رضي الله عنه، وقال ﷺ: «سيد الخزرج»",
                "نعيم بن مسعود رضي الله عنه، وقال ﷺ: «الحرب خدعة»"
            ),
            optionsEn = listOf(
                "Salman al-Farisi (RA) — 'Salman is from us, the People of the Household'",
                "Al-Hubab ibn al-Mundhir (RA) — who advised at Badr",
                "Sa'd ibn Ubadah (RA)",
                "Nu'aym ibn Mas'ud (RA)"
            ),
            correctIndex = 0,
            explanationAr = "أشار سلمان الفارسي رضي الله عنه بحفر الخندق وكانت مكيدة لا تعرفها العرب، وتنازعه المهاجرون والأنصار فقال ﷺ: «سلمان منا آل البيت»؛ أما الحباب بن المنذر فأشار بالمنزل يوم بدر.",
            explanationEn = "Salman al-Farisi (RA) suggested the trench (whereas Al-Hubab ibn al-Mundhir advised on the strategic water position at Badr).",
            referenceAr = "الطبقات الكبرى لابن سعد وسيرة ابن هشام"
        ),
        GrandCompetitionQuestion(
            id = "s_06",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في أي معركة فاصلة فتح المسلمون بلاد فارس بقيادة سعد بن أبي وقاص رضي الله عنه في خلافة عمر بن الخطاب؟",
            questionEn = "Which decisive battle under Sa'd ibn Abi Waqqas (RA) during Umar's caliphate broke the Sassanid Persian Empire?",
            optionsAr = listOf("معركة القادسية (١٥ هـ)", "معركة اليرموك (١٥ هـ)", "معركة ذات الصواري (٣٤ هـ)", "معركة أجنادين (١٣ هـ)"),
            optionsEn = listOf("Battle of Al-Qadisiyyah (15 AH)", "Battle of Yarmouk (15 AH)", "Battle of the Masts (34 AH)", "Battle of Ajnadayn (13 AH)"),
            correctIndex = 0,
            explanationAr = "انتصر المسلمون بقيادة سعد بن أبي وقاص رضي الله عنه في القادسية سنة ١٥ هـ ضد رستم وجيش فارس، بينما كانت اليرموك ضد الروم في الشام.",
            explanationEn = "Al-Qadisiyyah (15 AH) defeated the Persian Empire under Sa'd ibn Abi Waqqas, while Yarmouk defeated the Byzantines in ash-Sham.",
            referenceAr = "البداية والنهاية لابن كثير · حوادث سنة ١٥ هـ"
        ),
        GrandCompetitionQuestion(
            id = "s_07",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "من الصحابية الجليلة التي لُقّبت بـ (ذات النطاقين) لدورها البطولي في هجرة النبي ﷺ وأبي بكر؟",
            questionEn = "Which noble female Companion earned the title 'Dhat an-Nitaqayn' (She of the Two Belts) during the Hijrah?",
            optionsAr = listOf("أسماء بنت أبي بكر الصديق رضي الله عنهما", "أم سلمة رضي الله عنها", "أم عمارة نسيبة بنت كعب رضي الله عنها", "فاطمة بنت الخطاب رضي الله عنها"),
            optionsEn = listOf("Asma' bint Abi Bakr (RA)", "Umm Salamah (RA)", "Nusaybah bint Ka'b (RA)", "Fatimah bint al-Khattab (RA)"),
            correctIndex = 0,
            explanationAr = "شقّت أسماء بنت أبي بكر رضي الله عنهما نطاقها نصفين لتربط بهما سفرة الطعام وسقاء الماء للنبي ﷺ وأبي بكر في غار ثور (صحيح البخاري ٢٩٧٩).",
            explanationEn = "Asma' bint Abi Bakr tore her waistband in two to tie the provisions and waterskin for the Hijrah (Sahih al-Bukhari 2979).",
            referenceAr = "صحيح البخاري (٢٩٧٩)"
        ),
        GrandCompetitionQuestion(
            id = "s_08",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "في أي سنة هجرية وقع (فتح مكة الأعظم)، وفي أي شهر؟",
            questionEn = "In which Hijri year and month did the Great Conquest of Makkah (Fath Makkah) occur?",
            optionsAr = listOf("شهر رمضان من السنة الثامنة للهجرة (٨ هـ)", "شهر شوال من السنة السابعة للهجرة (٧ هـ)", "شهر ذي القعدة من السنة التاسعة للهجرة (٩ هـ)", "شهر رجب من السنة السادسة للهجرة (٦ هـ)"),
            optionsEn = listOf("Ramadan, 8 AH", "Shawwal, 7 AH", "Dhul-Qa'dah, 9 AH", "Rajab, 6 AH"),
            correctIndex = 0,
            explanationAr = "دخل النبي ﷺ مكة فاتحاً متواضعاً في ٢٠ رمضان من السنة الثامنة للهجرة، وعفا عن أهلها بقوله: «اذهبوا فأنتم الطلقاء».",
            explanationEn = "The Prophet ﷺ entered Makkah peacefully on 20 Ramadan 8 AH and granted general amnesty.",
            referenceAr = "زاد المعاد لابن القيم · غزوة الفتح"
        ),
        GrandCompetitionQuestion(
            id = "s_09",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "أحد العشرة المبشرين بالجنة لُقّب بـ (أمين هذه الأمة) وولي قيادة جيوش الشام في خلافة عمر، فمن هو؟",
            questionEn = "Which of the Ten Promised Paradise was titled 'Trustworthy One of this Ummah' (Amin hadhihil-Ummah)?",
            optionsAr = listOf("أبو عبيدة عامر بن الجراح رضي الله عنه", "طلحة بن عبيد الله رضي الله عنه", "الزبير بن العوام رضي الله عنه", "سعيد بن زيد رضي الله عنه"),
            optionsEn = listOf("Abu Ubaydah Amir ibn al-Jarrah (RA)", "Talhah ibn Ubaydullah (RA)", "Az-Zubayr ibn al-Awwam (RA)", "Sa'id ibn Zayd (RA)"),
            correctIndex = 0,
            explanationAr = "في الصحيحين عن أنس رضي الله عنه قال النبي ﷺ: «لكل أمة أمين، وأمين هذه الأمة أبو عبيدة بن الجراح»، والزبير هو (حواريّ النبي ﷺ).",
            explanationEn = "In Bukhari & Muslim, the Prophet ﷺ said: 'Every nation has a trustworthy one, and the trustworthy one of this Ummah is Abu Ubaydah.'",
            referenceAr = "صحيح البخاري (٣٧٤٤) وصحيح مسلم (٢٤١٩)"
        ),
        GrandCompetitionQuestion(
            id = "s_10",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "من الصحابي الذي أشار على أبي بكر الصديق بجمع القرآن الكريم في مصحف واحد بعد استشهاد القراء في معركة اليمامة؟",
            questionEn = "Who advised Caliph Abu Bakr (RA) to compile the Quran into a single Mushaf after the Battle of Yamamah?",
            optionsAr = listOf("عمر بن الخطاب رضي الله عنه (ونفّذ الجمع زيد بن ثابت)", "عثمان بن عفان رضي الله عنه", "علي بن أبي طالب رضي الله عنه", "عبد الله بن مسعود رضي الله عنه"),
            optionsEn = listOf("Umar ibn al-Khattab (RA), with Zayd ibn Thabit leading the compilation", "Uthman ibn Affan (RA)", "Ali ibn Abi Talib (RA)", "Abdullah ibn Mas'ud (RA)"),
            correctIndex = 0,
            explanationAr = "أشار عمر بن الخطاب رضي الله عنه على أبي بكر الصديق بجمع القرآن خشية ذهاب الحفاظ، فكلّف أبو بكر زيد بن ثابت رضي الله عنه بهذه المهمة الجليلة (صحيح البخاري ٤٩٨٦).",
            explanationEn = "Umar (RA) urged Abu Bakr to compile the Quran after many memorizers fell at Yamamah, and Abu Bakr entrusted the task to Zayd ibn Thabit (Bukhari 4986).",
            referenceAr = "صحيح البخاري (٤٩٨٦)"
        ),
        GrandCompetitionQuestion(
            id = "s_11",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.HARD,
            questionAr = "ما آخر غزوة غزاها رسول الله ﷺ بنفسه الشريفة، وفي أي سنة كانت؟",
            questionEn = "Which was the final military expedition (Ghazwah) personally led by the Prophet ﷺ, and in what year?",
            optionsAr = listOf("غزوة تبوك (غزوة العسرة) · السنة ٩ هـ", "غزوة حنين · السنة ٨ هـ", "غزوة خيبر · السنة ٧ هـ", "غزوة الطائف · السنة ٨ هـ"),
            optionsEn = listOf("Expedition of Tabuk (9 AH)", "Battle of Hunayn (8 AH)", "Battle of Khaybar (7 AH)", "Siege of Ta'if (8 AH)"),
            correctIndex = 0,
            explanationAr = "غزوة تبوك في رجب سنة ٩ هـ هي آخر غزوة خرج فيها النبي ﷺ بنفسه، وسُمّيت غزوة العسرة لشدة الحر وبعد المسافة، وفيها جهّز عثمان بن عفان جيش العسرة.",
            explanationEn = "Tabuk (Rajab 9 AH) was the final Ghazwah led by the Prophet ﷺ, famously financed by Uthman ibn Affan (RA).",
            referenceAr = "سورة التوبة: ١١٧ · زاد المعاد"
        ),
        GrandCompetitionQuestion(
            id = "s_12",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.EXPERT,
            questionAr = "من هو الخليفة الراشد الذي أرسى التقويم الهجري الإسلامي وجعل بدايته شهر المحرم؟",
            questionEn = "Which Rightly-Guided Caliph formally established the Islamic Hijri calendar starting with Muharram?",
            optionsAr = listOf("عمر بن الخطاب رضي الله عنه (سنة ١٧ هـ)", "أبو بكر الصديق رضي الله عنه", "عثمان بن عفان رضي الله عنه", "علي بن أبي طالب رضي الله عنه"),
            optionsEn = listOf("Umar ibn al-Khattab (RA) in 17 AH", "Abu Bakr as-Siddiq (RA)", "Uthman ibn Affan (RA)", "Ali ibn Abi Talib (RA)"),
            correctIndex = 0,
            explanationAr = "استشار عمر بن الخطاب الصحابة سنة ١٧ هـ فأشاروا بالتأريخ من الهجرة النبوية لأنها فرّقت بين الحق والباطل، وجعلوا أول السنة المحرم منصرف الناس من حجهم.",
            explanationEn = "In 17 AH, Umar ibn al-Khattab (RA) consulted the Companions and instituted the Hijri calendar anchored to the Hijrah, beginning with Muharram.",
            referenceAr = "تاريخ الطبري وفتح الباري (٣٩٣٤)"
        )
    )

    /**
     * Full verified scholarly bank:
     * 52 core questions + 50 ultra-hard questions + 56 specialized questions
     * (Hadith completion + narrator & Mukhrij, Fiqh Shar'i rulings, Quran verse completion & Tajweed)
     * = 158 verified scholarly questions.
     */
    val allQuestions: List<GrandCompetitionQuestion> =
        coreQuestions +
            UltraHardScholarlyQuestions.allUltraHardQuestions +
            SpecializedScholarlyQuestionBank.allSpecializedQuestions

    /**
     * Reorders a single question's 4 options (Arabic & English in lockstep) so the correct answer lands at
     * [targetCorrectSlot] (0..3) and all distractor options are randomly shuffled.
     */
    fun shuffleQuestionOptions(
        question: GrandCompetitionQuestion,
        rng: Random,
        targetCorrectSlot: Int? = null
    ): GrandCompetitionQuestion {
        val optionCount = minOf(question.optionsAr.size, question.optionsEn.size)
        if (optionCount < 2) return question
        val origCorrect = question.correctIndex.coerceIn(0, optionCount - 1)
        val distractorIndices = (0 until optionCount).filter { it != origCorrect }.shuffled(rng)
        val desiredSlot = (targetCorrectSlot ?: rng.nextInt(optionCount)).coerceIn(0, optionCount - 1)

        val permutation = IntArray(optionCount)
        var dCursor = 0
        for (slot in 0 until optionCount) {
            permutation[slot] = if (slot == desiredSlot) origCorrect else distractorIndices[dCursor++]
        }

        val newAr = permutation.map { question.optionsAr[it] }
        val newEn = permutation.map { question.optionsEn[it] }
        return question.copy(
            optionsAr = newAr,
            optionsEn = newEn,
            correctIndex = desiredSlot
        )
    }

    /**
     * Selects a balanced, shuffled set of scholarly questions tailored to the competition's
     * category and difficulty, ensuring zero duplicates AND automatic balanced randomization
     * of answer positions across all 4 choices (never stuck on row 1!).
     */
    fun buildQuestionSet(
        category: CompetitionCategory,
        difficulty: CompetitionDifficulty,
        count: Int,
        seed: Long = System.nanoTime() xor System.currentTimeMillis()
    ): List<GrandCompetitionQuestion> {
        val rng = Random(seed)
        val primaryPool = when (category) {
            CompetitionCategory.MIXED_SCHOLARS -> allQuestions
            else -> allQuestions.filter { it.category == category }
        }
        val preferredByDiff = when (difficulty) {
            CompetitionDifficulty.SCHOLAR -> primaryPool.sortedByDescending {
                when (it.difficulty) {
                    CompetitionDifficulty.SCHOLAR -> 3
                    CompetitionDifficulty.EXPERT -> 2
                    CompetitionDifficulty.HARD -> 1
                }
            }
            CompetitionDifficulty.EXPERT -> primaryPool.sortedByDescending {
                when (it.difficulty) {
                    CompetitionDifficulty.EXPERT -> 3
                    CompetitionDifficulty.SCHOLAR -> 2
                    CompetitionDifficulty.HARD -> 1
                }
            }
            CompetitionDifficulty.HARD -> primaryPool.shuffled(rng)
        }

        // Group by priority tier and shuffle within each tier so repeats feel fresh while keeping rigor ultra-high.
        // For EXPERT, include SCHOLAR alongside EXPERT so specialized ultra-hard questions always participate.
        val prioritized = when (difficulty) {
            CompetitionDifficulty.HARD -> preferredByDiff
            CompetitionDifficulty.EXPERT -> {
                val topTier = preferredByDiff.filter {
                    it.difficulty == CompetitionDifficulty.EXPERT || it.difficulty == CompetitionDifficulty.SCHOLAR
                }.shuffled(rng)
                val restTier = preferredByDiff.filter {
                    it.difficulty != CompetitionDifficulty.EXPERT && it.difficulty != CompetitionDifficulty.SCHOLAR
                }.shuffled(rng)
                topTier + restTier
            }
            CompetitionDifficulty.SCHOLAR -> {
                val topTier = preferredByDiff.filter { it.difficulty == CompetitionDifficulty.SCHOLAR }.shuffled(rng)
                val restTier = preferredByDiff.filter { it.difficulty != CompetitionDifficulty.SCHOLAR }.shuffled(rng)
                topTier + restTier
            }
        }

        val targetCount = count.coerceIn(5, allQuestions.size)
        val picked = LinkedHashMap<String, GrandCompetitionQuestion>()

        // Guarantee strong representation of the specialized subtopics (Hadith completion + narrator/mukhrij,
        // Quran verse completion + Tajweed, Fiqh Shar'i rulings) on every attempt!
        val specializedPool = primaryPool.filter { it.subtopicAr.isNotBlank() }.shuffled(rng)
        val specializedQuota = (targetCount / 2).coerceAtMost(specializedPool.size)
        if (specializedQuota > 0) {
            // Pull round-robin across distinct subtopics so e.g. Quran always mixes Completion + Tajweed,
            // and Hadith always mixes Completion + Narrator/Mukhrij.
            val bySubtopic = specializedPool.groupBy { it.subtopicAr }.values.map { it.toMutableList() }.shuffled(rng)
            var addedSpecialized = 0
            var round = 0
            while (addedSpecialized < specializedQuota && round < 20) {
                var progress = false
                for (bucket in bySubtopic) {
                    if (addedSpecialized >= specializedQuota) break
                    if (bucket.isNotEmpty()) {
                        val q = bucket.removeAt(0)
                        if (picked.putIfAbsent(q.id, q) == null) {
                            addedSpecialized++
                            progress = true
                        }
                    }
                }
                if (!progress) break
                round++
            }
        }

        for (q in prioritized) {
            if (picked.size >= targetCount) break
            picked.putIfAbsent(q.id, q)
        }
        // Fallback fill from allQuestions if a category has fewer items than requested count
        if (picked.size < targetCount) {
            for (q in allQuestions.shuffled(rng)) {
                if (picked.size >= targetCount) break
                picked.putIfAbsent(q.id, q)
            }
        }

        // Build a balanced random slot schedule over [0, 1, 2, 3] so correct answers are spread evenly across all 4 rows
        val orderedQuestions = picked.values.toList().shuffled(rng)
        val slotSchedule = ArrayList<Int>(orderedQuestions.size)
        var lastSlot = -1
        while (slotSchedule.size < orderedQuestions.size) {
            val block = mutableListOf(0, 1, 2, 3).apply { shuffle(rng) }
            if (block.first() == lastSlot) {
                val swapIdx = rng.nextInt(1, 4)
                val tmp = block[0]
                block[0] = block[swapIdx]
                block[swapIdx] = tmp
            }
            for (slot in block) {
                if (slotSchedule.size >= orderedQuestions.size) break
                slotSchedule.add(slot)
                lastSlot = slot
            }
        }

        return orderedQuestions.mapIndexed { idx, q ->
            shuffleQuestionOptions(q, rng, targetCorrectSlot = slotSchedule[idx])
        }
    }

    /**
     * Strict Pass / Fail evaluator for NOOR Grand Competitions.
     * - Failing heartsDepleted ALWAYS results in FAILED (رسوب فوري بنفاد القلوب).
     * - Otherwise requires scorePercent >= passThresholdPercent.
     */
    fun evaluateAttempt(
        correctCount: Int,
        totalQuestions: Int,
        passThresholdPercent: Int,
        difficulty: CompetitionDifficulty,
        heartsDepleted: Boolean,
        durationSeconds: Int,
        maxCombo: Int,
        mistakes: List<CompetitionMistake>
    ): CompetitionGradeResult {
        val safeTotal = totalQuestions.coerceAtLeast(1)
        val safeCorrect = correctCount.coerceIn(0, safeTotal)
        val safeThreshold = passThresholdPercent.coerceIn(50, 100)
        val scorePercent = ((safeCorrect * 100.0) / safeTotal).roundToInt().coerceIn(0, 100)
        val passed = !heartsDepleted && scorePercent >= safeThreshold
        val status = if (passed) CompetitionResultStatus.PASSED else CompetitionResultStatus.FAILED

        val (gradeAr, gradeEn) = when {
            !passed && heartsDepleted -> "راسب (نفاد القلوب) ❌" to "Failed (Hearts Depleted)"
            !passed -> "راسب ❌" to "Failed"
            scorePercent >= 95 -> "ممتاز مع مرتبة الشرف 🏆" to "Distinction with Honors"
            scorePercent >= 85 -> "ممتاز ⭐" to "Excellent"
            scorePercent >= 75 -> "جيد جداً ✓" to "Very Good"
            else -> "ناجح ✓" to "Passed"
        }

        val (verdictAr, verdictEn) = when {
            passed && scorePercent >= 95 ->
                "مبارك! اجتزت المسابقة بامتياز مع مرتبة الشرف وسُجّلت نتيجتك في لوحة الشرف وإدارة نور." to
                    "Congratulations! Passed with Distinction & Honors. Your score is submitted to the Honor Roll & Admin."
            passed ->
                "أحسنت! حققت شرط النجاح ($safeThreshold٪) بنجاح وتأهّلت للاعتماد والتتويج من الإدارة." to
                    "Well done! You passed the $safeThreshold% threshold and qualified for official Admin review."
            heartsDepleted ->
                "للأسف راسب! نفدت جميع القلوب قبل إكمال المسابقة. راجع أخطاءك وحاول مجدداً بقوة." to
                    "Failed — all hearts depleted before completion. Review your mistakes and try again."
            else ->
                "للأسف راسب! نتيجتك ($scorePercent٪) أقل من نسبة النجاح المطلوبة ($safeThreshold٪). راجع الإجابات الصحيحة وأعد المحاولة." to
                    "Failed — your score ($scorePercent%) is below the required $safeThreshold% pass mark. Review explanations and retry."
        }

        val speedBonus = if (passed && durationSeconds in 1..(safeTotal * 12)) 150 else if (passed) 60 else 0
        val comboBonus = if (passed) maxCombo * 35 else 0
        val pointsEarned = if (passed) {
            (safeCorrect * difficulty.pointsPerCorrect) + speedBonus + comboBonus
        } else {
            safeCorrect * 25
        }

        return CompetitionGradeResult(
            scorePercent = scorePercent,
            correctCount = safeCorrect,
            totalQuestions = safeTotal,
            passThresholdPercent = safeThreshold,
            passed = passed,
            heartsDepleted = heartsDepleted,
            resultStatus = status,
            gradeLabelAr = gradeAr,
            gradeLabelEn = gradeEn,
            verdictAr = verdictAr,
            verdictEn = verdictEn,
            durationSeconds = durationSeconds.coerceAtLeast(1),
            maxCombo = maxCombo.coerceAtLeast(0),
            pointsEarned = pointsEarned.coerceIn(0, 50000),
            mistakes = mistakes
        )
    }

    /**
     * Formats winner rank labels cleanly in Arabic (e.g. المركز الأول 🥇, المركز الرابع 🏅).
     */
    fun formatRankLabelAr(rank: Int): String = when (rank) {
        1 -> "المركز الأول 🥇"
        2 -> "المركز الثاني 🥈"
        3 -> "المركز الثالث 🥉"
        4 -> "المركز الرابع 🏅"
        5 -> "المركز الخامس 🏅"
        6 -> "المركز السادس 🏅"
        7 -> "المركز السابع 🏅"
        8 -> "المركز الثامن 🏅"
        9 -> "المركز التاسع 🏅"
        10 -> "المركز العاشر 🏅"
        else -> "المركز $rank 🏅"
    }

    /**
     * Resolves an ordered list of reward descriptions for ranks 1..winnersCount.
     */
    fun resolveRankRewards(
        winnersCount: Int,
        customRewards: List<String>,
        fallbackPrize: String
    ): List<String> {
        val count = winnersCount.coerceIn(1, 20)
        return (1..count).map { rank ->
            val explicit = customRewards.getOrNull(rank - 1)?.trim().orEmpty()
            if (explicit.isNotBlank()) explicit
            else if (rank == 1 && fallbackPrize.isNotBlank()) fallbackPrize.trim()
            else when (rank) {
                1 -> "جائزة المركز الأول الذهبية + شهادة تميز معتمدة"
                2 -> "جائزة المركز الثاني الفضية + شهادة تقدير"
                3 -> "جائزة المركز الثالث البرونزية + إدراج في لوحة الشرف"
                else -> "جائزة ومكافأة ${formatRankLabelAr(rank)}"
            }
        }
    }

    /**
     * Validates mandatory contestant registration details (Full Name, Phone Number, Email)
     * before allowing entry into a Grand Competition. Returns null when valid, or an Arabic error message.
     */
    fun validateContestantRegistration(
        fullName: String,
        phoneNumber: String,
        email: String
    ): String? {
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return "يرجى كتابة الاسم الكامل للمتسابق (حرفان على الأقل)"
        }
        val cleanPhone = phoneNumber.trim()
        val digitCount = cleanPhone.count { it.isDigit() || it in '٠'..'٩' || it in '۰'..'۹' }
        if (digitCount < 7 || cleanPhone.length > 32) {
            return "يرجى إدخال رقم هاتف صحيح مع رمز الدولة (٧ أرقام على الأقل)"
        }
        val cleanEmail = email.trim()
        val atIdx = cleanEmail.indexOf('@')
        val dotAfterAt = if (atIdx > 0) cleanEmail.indexOf('.', startIndex = atIdx + 2) else -1
        if (cleanEmail.length < 5 || cleanEmail.length > 254 || atIdx <= 0 || dotAfterAt <= atIdx + 1 || dotAfterAt >= cleanEmail.length - 1 || cleanEmail.contains(" ")) {
            return "يرجى إدخال بريد إلكتروني صحيح للتواصل مع الفائزين"
        }
        return null
    }
}
