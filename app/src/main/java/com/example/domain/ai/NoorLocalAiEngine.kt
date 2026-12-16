package com.example.domain.ai

import com.example.data.local.db.LibraryBookEntity
import com.example.data.local.db.LocalAiKnowledgeEntity
import com.example.domain.quran.QuranArabicPhoneticNormalizer
import com.example.security.LocalAdminSecurityManager
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.UUID
import kotlin.math.min

enum class AiVerificationLevel {
    VERIFIED,
    PARTIAL_MATCH,
    UNCERTAIN
}

data class AiCitedSource(
    val title: String,
    val reference: String,
    val kind: String // KNOWLEDGE_BASE, LIBRARY, QURAN_TEXT
)

data class NoorAiAnswer(
    val query: String,
    val answerAr: String,
    val answerEn: String,
    val verificationLevel: AiVerificationLevel,
    val sources: List<AiCitedSource>,
    val scholarlyNote: String,
    val disclaimerAr: String,
    val disclaimerEn: String,
    val confidencePercent: Int,
    val localizedAnswer: String? = null,
    val detectedLanguageCode: String = "ar"
)

data class ImportedKnowledgeBatch(
    val items: List<LocalAiKnowledgeEntity>,
    val skippedDuplicates: Int,
    val parseErrors: Int,
    val detectedLanguage: String = "AR",
    val detectedCategory: String = "GENERAL",
    val warningAr: String? = null,
    val warningEn: String? = null
)

data class AiIndexStats(
    val totalEntries: Int = 0,
    val approvedEntries: Int = 0,
    val pendingEntries: Int = 0,
    val indexedLibraryBooks: Int = 0,
    val uniqueTokenCount: Int = 0,
    val lastReindexedAtMillis: Long = 0L
)

/**
 * 100% Offline Multilingual Local Islamic Scholarly Intelligence & Knowledge Retrieval Engine
 * (NOOR AI — Local RAG).
 *
 * Strict Islamic Accuracy & Transparency Architecture:
 * - Operates completely locally on device without any external paid API keys or internet requirement.
 * - Understands Classical Arabic, Modern Standard Arabic, Gulf/Levantine/Egyptian/Maghrebi dialects,
 *   Arabizi, English, French, Turkish, Urdu, Persian, Indonesian/Malay, Uzbek, Spanish, German, and Russian.
 * - Cross-lingually maps queries across Sharia sciences (Aqeedah, Tafsir, Hadith Terminology,
 *   Usul al-Fiqh, Legal Maxims, Fiqh of Worship, Zakat, Zakat al-Fitr, Mawarith/Inheritance,
 *   Family & Halal Finance, Seerah, and NOOR App tools) into verified bilingual scholarly entries.
 * - Never fabricates Quranic verses, Hadith, or Fatwas.
 */
object NoorLocalAiEngine {

    private const val MUFTI_DISCLAIMER_AR =
        "تنبيه شرعي وتقني: محرك «نور الذكي المحلي» يعتمد على البحث والاسترجاع المحلي الموثّق (Local RAG) دون إنترنت، وليس مفتياً شرعياً ولا يعيد تدريب نموذج لغوي عصبي عند استيراد الملفات. في المسائل الفقهية المعقدة يُرجى الرجوع إلى العلماء والمفتين المعتمدين."

    private const val MUFTI_DISCLAIMER_EN =
        "Notice: Local NOOR AI is an offline retrieval assistant (Local RAG) powered strictly by verified local knowledge — it is NOT a Mufti and importing files updates the local search index rather than retraining a neural LLM. Please consult qualified scholars for complex Fiqh rulings."

    private val combiningMarksRegex = Regex("\\p{M}+")
    private val nonWordUnicodeRegex = Regex("[^\\p{L}\\p{N}\\s]")
    private val multiSpaceRegex = Regex("\\s+")

    private val arabicStopWords = setOf(
        "ما", "هل", "من", "في", "على", "عن", "الى", "إلى", "ان", "أن", "إن",
        "هذا", "هذه", "التي", "الذي", "كيف", "لماذا", "متى", "كم", "او", "أو",
        "هو", "هي", "هم", "مع", "كل", "بعد", "قبل", "عند", "بين", "حول",
        "the", "is", "are", "what", "how", "why", "who", "in", "of", "to", "for", "and", "a", "an",
        "le", "la", "les", "un", "une", "des", "est", "que", "qui", "quoi", "comment", "pour", "dans",
        "der", "die", "das", "ein", "eine", "ist", "wie", "was", "wer", "und", "fur",
        "el", "la", "los", "las", "un", "una", "es", "que", "como", "por", "para", "con",
        "ve", "bir", "bu", "ne", "nasil", "nedir", "mi", "mu", "icin", "ile",
        "dan", "yang", "apa", "bagaimana", "itu", "ini", "untuk", "dengan",
        "что", "как", "кто", "где", "это", "или", "для", "про", "об", "и", "в", "на"
    )

    // Colloquial Arabic -> Standard Arabic normalization (Syrian/Levantine, Gulf, Egyptian, Maghrebi)
    private val colloquialReplacements = mapOf(
        "شلون" to "كيف",
        "ازاي" to "كيف",
        "كيفاش" to "كيف",
        "شو" to "ما",
        "ايش" to "ما",
        "شنو" to "ما",
        "واش" to "ما",
        "ليش" to "لماذا",
        "عشان" to "لماذا",
        "مشان" to "من اجل",
        "بدي" to "اريد",
        "ابغى" to "اريد",
        "عايز" to "اريد",
        "نحب" to "اريد",
        "احكيلي" to "شرح",
        "قولي" to "شرح",
        "خبرني" to "شرح",
        "كلمني" to "شرح",
        "اشرحلي" to "شرح",
        "احفظ" to "حفظ القران",
        "انسى" to "نسيان الحفظ",
        "بنسى" to "نسيان الحفظ",
        "بصلي" to "الصلاه",
        "اصلي" to "الصلاه",
        "بصوم" to "الصيام",
        "اصوم" to "الصيام",
        "تجويد" to "احكام التجويد",
        "قراءه" to "تلاوه القران",
        "ميراث" to "المواريث الميراث الفرائض",
        "الميراث" to "المواريث الميراث الفرائض",
        "الورث" to "المواريث الميراث الفرائض",
        "الورثه" to "المواريث الميراث الفرائض",
        "ورث" to "المواريث الميراث الفرائض",
        "التركه" to "المواريث التركة الفرائض",
        "فطره" to "زكاه الفطر",
        "الفطره" to "زكاه الفطر",
        "البرنامج" to "تطبيق نور",
        "ابلكيشن" to "تطبيق نور",
        "ودجت" to "ويدجت مواقيت الصلاه",
        "الويدجت" to "ويدجت مواقيت الصلاه",
        "الودجت" to "ويدجت مواقيت الصلاه",
        "موشر" to "مؤشر النور"
    )

    // Cross-lingual Sharia & App concept expansion across EN, FR, TR, ID, UZ, ES, DE, RU, UR, FA, Arabizi
    private val multilingualConceptMap = mapOf(
        // App & Features
        "noor" to "نور تطبيق noor",
        "نور" to "تطبيق نور noor",
        "app" to "تطبيق نور noor app",
        "application" to "تطبيق نور app",
        "uygulama" to "تطبيق نور app",
        "ilova" to "تطبيق نور app",
        "aplikasi" to "تطبيق نور app",
        "aplicacion" to "تطبيق نور app",
        "anwendung" to "تطبيق نور app",
        "приложение" to "تطبيق نور app",
        "приложении" to "تطبيق نور app",
        "приложения" to "تطبيق نور app",
        "нур" to "تطبيق نور noor app",
        "برنامه" to "تطبيق نور app",
        "اپلیکیشن" to "تطبيق نور app",
        "widget" to "ويدجت مواقيت الصلاه widget",
        "tasbih" to "مسبحه تسبيح tasbih",
        "tesbih" to "مسبحه تسبيح tasbih",
        "zikirmatik" to "مسبحه تسبيح",
        "zikir" to "اذكار ذكر adhkar",
        "dhikr" to "اذكار ذكر adhkar",
        "adhkar" to "اذكار الصباح والمساء",
        "azkar" to "اذكار الصباح والمساء",
        "qibla" to "القبلة البوصلة qibla",
        "kible" to "القبلة qibla",
        "kiblat" to "القبلة qibla",
        "кибла" to "القبلة qibla",

        // Aqeedah & Iman
        "aqeedah" to "العقيدة التوحيد أركان الإيمان القدر",
        "aqidah" to "العقيدة التوحيد أركان الإيمان القدر",
        "creed" to "العقيدة التوحيد أركان الإيمان",
        "tawhid" to "التوحيد العقيدة",
        "tevhid" to "التوحيد العقيدة",
        "iman" to "أركان الإيمان العقيدة",
        "foi" to "أركان الإيمان العقيدة",
        "croyance" to "العقيدة التوحيد أركان الإيمان",
        "glaube" to "العقيدة التوحيد أركان الإيمان",
        "вероубеждение" to "العقيدة التوحيد أركان الإيمان",
        "вероубеждения" to "العقيدة التوحيد أركان الإيمان",
        "вера" to "أركان الإيمان العقيدة",
        "عقیدہ" to "العقيدة التوحيد أركان الإيمان",
        "عقیده" to "العقيدة التوحيد أركان الإيمان",
        "ایمان" to "أركان الإيمان العقيدة",
        "توحید" to "التوحيد العقيدة",
        "qadar" to "القدر الإيمان",
        "kader" to "القدر الإيمان",

        // Quran & Tajweed & Tafsir
        "quran" to "القران الكريم حفظ تجويد",
        "coran" to "القران الكريم حفظ تجويد",
        "kuran" to "القران الكريم حفظ تجويد",
        "koran" to "القران الكريم حفظ تجويد",
        "quron" to "القران الكريم حفظ تجويد",
        "коран" to "القران الكريم حفظ تجويد",
        "قرآن" to "القران الكريم",
        "tajweed" to "احكام التجويد القلقلة",
        "tajwid" to "احكام التجويد القلقلة",
        "tecvid" to "احكام التجويد القلقلة",
        "qalqalah" to "القلقلة تجويد",
        "tafsir" to "علوم القران التفسير أسباب النزول",
        "tefsir" to "علوم القران التفسير أسباب النزول",
        "тафсир" to "علوم القران التفسير أسباب النزول",
        "تفسیر" to "علوم القران التفسير أسباب النزول",
        "hifz" to "حفظ القران نسيان",
        "memorize" to "حفظ القران",
        "ezber" to "حفظ القران",
        "hafizlik" to "حفظ القران",

        // Hadith Sciences
        "hadith" to "علم مصطلح الحديث الصحيح الحسن الضعيف",
        "hadis" to "علم مصطلح الحديث الصحيح الحسن الضعيف",
        "хадис" to "علم مصطلح الحديث الصحيح الحسن الضعيف",
        "حدیث" to "علم مصطلح الحديث الصحيح الحسن الضعيف",
        "sahih" to "الصحيح مصطلح الحديث",
        "bukhari" to "صحيح البخاري مصطلح الحديث",
        "isnad" to "مصطلح الحديث الإسناد",

        // Usul al-Fiqh & Maxims
        "usul" to "أصول الفقه مصادر التشريع",
        "fiqh" to "أصول الفقه القواعد الفقهية الفقه",
        "fikh" to "أصول الفقه القواعد الفقهية الفقه",
        "фикх" to "أصول الفقه القواعد الفقهية الفقه",
        "فقہ" to "أصول الفقه القواعد الفقهية الفقه",
        "qawaid" to "القواعد الفقهية الخمس",
        "maxims" to "القواعد الفقهية الخمس",
        "kaide" to "القواعد الفقهية الخمس",
        "ijma" to "الإجماع أصول الفقه",
        "qiyas" to "القياس أصول الفقه",

        // Purification & Prayer
        "taharah" to "الطهارة الوضوء الغسل التيمم",
        "wudu" to "الوضوء الطهارة المسح التيمم",
        "abdest" to "الوضوء الطهارة الغسل",
        "ablution" to "الوضوء الطهارة الغسل",
        "وضو" to "الوضوء الطهارة الغسل",
        "ghusl" to "الغسل موجبات الطهارة",
        "gusul" to "الغسل موجبات الطهارة",
        "غسل" to "الغسل الطهارة",
        "tayammum" to "التيمم الطهارة",
        "teyemmum" to "التيمم الطهارة",
        "تیمم" to "التيمم الطهارة",
        "salah" to "الصلاه اركان الصلاه مواقيت",
        "salat" to "الصلاه اركان الصلاه مواقيت",
        "prayer" to "الصلاه اركان الصلاه",
        "namaz" to "الصلاه اركان الصلاه",
        "namoz" to "الصلاه اركان الصلاه",
        "sholat" to "الصلاه اركان الصلاه",
        "priere" to "الصلاه اركان الصلاه",
        "gebet" to "الصلاه اركان الصلاه",
        "oracion" to "الصلاه اركان الصلاه",
        "молитва" to "الصلاه اركان الصلاه",
        "намаз" to "الصلاه اركان الصلاه",
        "نماز" to "الصلاه اركان الصلاه",
        "istikharah" to "صلاه الاستخاره",
        "istikhara" to "صلاه الاستخاره",
        "istixora" to "صلاه الاستخاره",
        "истихара" to "صلاه الاستخاره",
        "استخاره" to "صلاه الاستخاره",
        "sahw" to "سجود السهو",
        "sehiv" to "سجود السهو",
        "traveler" to "صلاه المسافر القصر الجمع",
        "seferi" to "صلاه المسافر القصر الجمع",
        "voyageur" to "صلاه المسافر القصر الجمع",
        "jumuah" to "يوم الجمعة سنن الجمعة",
        "cuma" to "يوم الجمعة سنن الجمعة",
        "пятница" to "يوم الجمعة سنن الجمعة",
        "جمعه" to "يوم الجمعة سنن الجمعة",
        "eid" to "صلاه العيد تكبيرات العيد",
        "bayram" to "صلاه العيد تكبيرات العيد",
        "khushu" to "الخشوع في الصلاه",

        // Fasting, Zakat, Zakat al-Fitr
        "fasting" to "الصيام رمضان قضاء الفدية",
        "ramadan" to "رمضان الصيام القضاء الكفارة",
        "ramazan" to "رمضان الصيام القضاء الكفارة",
        "oruc" to "الصيام رمضان قضاء الفدية",
        "roza" to "الصيام رمضان قضاء الفدية",
        "puasa" to "الصيام رمضان قضاء الفدية",
        "jeune" to "الصيام رمضان قضاء الفدية",
        "fasten" to "الصيام رمضان قضاء الفدية",
        "ayuno" to "الصيام رمضان قضاء الفدية",
        "пост" to "الصيام رمضان قضاء الفدية",
        "روزه" to "الصيام رمضان قضاء الفدية",
        "روزہ" to "الصيام رمضان قضاء الفدية",
        "fidyah" to "الفدية الكفارة قضاء الصيام",
        "kaffarah" to "الكفارة الفدية قضاء الصيام",
        "kefaret" to "الكفارة الفدية قضاء الصيام",
        "zakat" to "الزكاه النصاب مصارف",
        "zakah" to "الزكاه النصاب مصارف",
        "zekat" to "الزكاه النصاب مصارف",
        "zakot" to "الزكاه النصاب مصارف",
        "закят" to "الزكاه النصاب مصارف",
        "زکات" to "الزكاه النصاب مصارف",
        "زکوۃ" to "الزكاه النصاب مصارف",
        "fitr" to "زكاه الفطر صاع مقدار وقت",
        "fitrah" to "زكاه الفطر صاع مقدار وقت",
        "fitre" to "زكاه الفطر صاع مقدار وقت",
        "фитр" to "زكاه الفطر صاع مقدار وقت",
        "فطره" to "زكاه الفطر صاع مقدار وقت",
        "فطرانه" to "زكاه الفطر صاع مقدار وقت",

        // Inheritance / Mawarith
        "inheritance" to "المواريث الميراث الفرائض الحجب العول",
        "mawarith" to "المواريث الميراث الفرائض",
        "mirath" to "المواريث الميراث الفرائض",
        "miras" to "المواريث الميراث الفرائض",
        "meros" to "المواريث الميراث الفرائض",
        "warisan" to "المواريث الميراث الفرائض",
        "heritage" to "المواريث الميراث الفرائض",
        "succession" to "المواريث الميراث الفرائض",
        "erbrecht" to "المواريث الميراث الفرائض",
        "herencia" to "المواريث الميراث الفرائض",
        "наследство" to "المواريث الميراث الفرائض",
        "наследие" to "المواريث الميراث الفرائض",
        "وراثت" to "المواريث الميراث الفرائض",
        "میراث" to "المواريث الميراث الفرائض",
        "ارث" to "المواريث الميراث الفرائض",

        // Hajj, Umrah, Ruqyah, Family & Finance
        "hajj" to "الحج العمرة أركان الحج المناسك",
        "hac" to "الحج العمرة أركان الحج المناسك",
        "хадж" to "الحج العمرة أركان الحج المناسك",
        "حج" to "الحج العمرة أركان الحج",
        "umrah" to "العمرة أركان العمرة الحج",
        "umre" to "العمرة أركان العمرة الحج",
        "умра" to "العمرة أركان العمرة الحج",
        "عمره" to "العمرة أركان العمرة",
        "ruqyah" to "الرقية الشرعية",
        "rukye" to "الرقية الشرعية",
        "رقیه" to "الرقية الشرعية",
        "marriage" to "الزواج حقوق الزوجين تربية الأبناء",
        "nikah" to "الزواج حقوق الزوجين تربية الأبناء",
        "mariage" to "الزواج حقوق الزوجين",
        "evlilik" to "الزواج حقوق الزوجين",
        "divorce" to "الطلاق الخلع العدة الرجعة",
        "talaq" to "الطلاق الخلع العدة الرجعة",
        "bosanma" to "الطلاق الخلع العدة الرجعة",
        "iddah" to "العدة الطلاق الخلع",
        "طلاق" to "الطلاق الخلع العدة",
        "riba" to "الربا المعاملات المالية الحلال",
        "faiz" to "الربا المعاملات المالية الحلال",
        "usury" to "الربا المعاملات المالية الحلال",
        "ربا" to "الربا المعاملات المالية الحلال",
        "seerah" to "السيرة النبوية النبي",
        "siyer" to "السيرة النبوية النبي",
        "prophet" to "السيرة النبوية النبي"
    )

    private val greetingTokensToStrip = setOf(
        "السلام", "عليكم", "ورحمه", "الله", "وبركاته", "سلام",
        "مرحبا", "اهلا", "هلا", "اهلين", "مراحب",
        "صباح", "مساء", "الخير", "النور",
        "كيفك", "شلونك", "حالك", "اخبارك", "عامل", "ازيك", "طمنا",
        "لو", "سمحت", "من", "فضلك", "ممكن",
        "hello", "hi", "hey", "salam", "assalamu", "alaikum", "please", "you", "doing", "today",
        "bonjour", "salut", "bonsoir", "merci", "stp", "svp", "comment", "allez", "vous", "tu", "vas", "ca", "va",
        "merhaba", "selam", "selamun", "aleykum", "nasilsin", "nasilsiniz", "hocam", "lutfen", "sen",
        "hola", "buenos", "buenas", "gracias", "como", "estas", "esta",
        "hallo", "guten", "morgen", "abend", "danke", "bitte", "wie", "geht", "es", "dir", "ihnen", "wer", "bist", "du",
        "apa", "kabar", "terima", "kasih", "assalamualaikum", "kamu", "siapa",
        "assalomu", "rahmat", "qandaysiz", "qanday", "siz",
        "привет", "здравствуйте", "ассаляму", "алейкум", "спасибо", "пожалуйста", "как", "дела", "ты", "вы", "кто",
        "علیکم", "چطوری", "ممنون", "سپاس", "شکریہ", "خوش", "آپ", "اپ", "کیسے", "كيسے", "ہیں", "هيں", "کیا", "كيا", "حال", "شما",
        "marhaba", "mar7aba", "kifak", "keefak", "kifik", "shlonak", "shlonik", "ahlan", "ahlein", "shukran", "choukran"
    )

    fun rebuildSearchIndex(
        allKnowledge: List<LocalAiKnowledgeEntity>,
        books: List<LibraryBookEntity>
    ): AiIndexStats {
        val vocab = HashSet<String>(1024)
        for (entry in allKnowledge) {
            val combined = "${entry.titleAr} ${entry.titleEn} ${entry.questionAr} ${entry.questionEn} ${entry.answerAr} ${entry.answerEn} ${entry.keywords} ${entry.category}"
            vocab.addAll(extractSearchTokens(combined))
        }
        val approvedBooks = books.filter { it.approvalStatus == "APPROVED" }
        for (book in approvedBooks) {
            val combined = "${book.titleAr} ${book.titleEn} ${book.summaryAr} ${book.contentText.take(3000)}"
            vocab.addAll(extractSearchTokens(combined))
        }
        return AiIndexStats(
            totalEntries = allKnowledge.size,
            approvedEntries = allKnowledge.count { it.approvalStatus == "APPROVED" },
            pendingEntries = allKnowledge.count { it.approvalStatus == "PENDING" },
            indexedLibraryBooks = approvedBooks.size,
            uniqueTokenCount = vocab.size,
            lastReindexedAtMillis = System.currentTimeMillis()
        )
    }

    /**
     * Detects the user's message language cleanly across Arabic (MSA & Dialects), Arabizi,
     * English, French, Turkish, Urdu, Persian, Indonesian/Malay, Uzbek, Spanish, German, and Russian.
     */
    internal fun detectUserLanguage(rawQuery: String): String {
        val text = rawQuery.trim()
        if (text.isBlank()) return "ar"

        if (text.any { it in '\u0400'..'\u04FF' }) return "ru"

        val urduSpecificChars = setOf('ٹ', 'ڈ', 'ڑ', 'ں', 'ے', 'ھ', 'ہ', 'ۃ')
        val persianUrduChars = setOf('پ', 'چ', 'ژ', 'گ')
        val lower = text.lowercase()

        if (text.any { it in urduSpecificChars } ||
            lower.contains("شکریہ") || lower.contains("زکوۃ") || lower.contains("وراثت") ||
            lower.contains("فطرانہ") || lower.contains("کیا حال") || lower.contains("آپ کون")
        ) {
            return "ur"
        }
        if (text.any { it in persianUrduChars } ||
            lower.contains("چگونه") || lower.contains("ممنون") || lower.contains("سپاس") ||
            lower.contains("خداحافظ") || lower.contains("ارث") || lower.contains("زکات فطره")
        ) {
            return "fa"
        }
        if (text.any { it in '\u0600'..'\u06FF' }) return "ar"

        val normalizedLatin = Normalizer.normalize(lower, Normalizer.Form.NFD)
            .replace(combiningMarksRegex, "")
            .replace('ı', 'i')
        val words = normalizedLatin
            .replace(nonWordUnicodeRegex, " ")
            .split(' ')
            .filter { it.isNotBlank() }
            .toSet()

        val hasTurkishSpecial = lower.any { it in setOf('ğ', 'ş', 'ı', 'İ') }
        val turkishWords = setOf(
            "merhaba", "selamun", "nasilsin", "nasilsiniz", "tesekkur", "tesekkurler",
            "gunaydin", "aksamlar", "nedir", "nasil", "kimsin", "zekat", "fitre",
            "oruc", "miras", "kuran", "namaz", "hocam", "tesekkurler"
        )
        if (hasTurkishSpecial || words.any { it in turkishWords }) return "tr"

        val frenchWords = setOf(
            "bonjour", "salut", "bonsoir", "merci", "comment", "allez", "priere",
            "jeune", "aumone", "heritage", "succession", "coran", "pardon",
            "pourquoi", "pouvez", "qu", "est", "avec"
        ).filter { it !in setOf("est") }.toSet()
        if (words.any { it in frenchWords } || normalizedLatin.contains("qu est ce") ||
            normalizedLatin.contains("s il vous plait") || normalizedLatin.contains("qui es tu") ||
            normalizedLatin.contains("ca va")
        ) {
            return "fr"
        }

        val spanishWords = setOf(
            "hola", "gracias", "buenos", "buenas", "dias", "noches", "oracion",
            "ayuno", "herencia", "coran", "quien", "como", "estas", "necesito"
        )
        if (words.any { it in spanishWords } || lower.contains("¿") || lower.contains("¡")) return "es"

        val germanWords = setOf(
            "hallo", "guten", "morgen", "abend", "danke", "gebet", "fasten",
            "erbrecht", "spende", "koran", "warum", "wie", "geht", "wer"
        ).filter { it !in setOf("wie") }.toSet()
        if (words.any { it in germanWords } || normalizedLatin.contains("wie geht") ||
            normalizedLatin.contains("wer bist du") || normalizedLatin.contains("was ist")
        ) {
            return "de"
        }

        val indonesianWords = setOf(
            "assalamualaikum", "kabar", "terima", "kasih", "sholat", "puasa",
            "warisan", "bagaimana", "siapa", "kamu", "selamat", "pagi", "malam", "fitrah"
        )
        if (words.any { it in indonesianWords } || normalizedLatin.contains("apa kabar") ||
            normalizedLatin.contains("terima kasih")
        ) {
            return "id"
        }

        val uzbekWords = setOf(
            "assalomu", "qanday", "rahmat", "yaxshi", "namoz", "roza", "meros",
            "haqida", "xayrli", "quron", "ilova", "istixora", "miqdori", "qancha"
        )
        if (words.any { it in uzbekWords } || lower.contains("o'") || lower.contains("g'") ||
            lower.contains("o‘") || lower.contains("g‘")
        ) {
            return "uz"
        }

        val englishMarkerWords = setOf(
            "hello", "hi", "hey", "what", "how", "who", "when", "where", "why",
            "tell", "please", "thank", "thanks", "morning", "evening", "can", "about"
        )
        val arabiziWords = setOf(
            "marhaba", "mar7aba", "kifak", "keefak", "kifik", "shlonak", "shlonik",
            "ahlan", "ahlein", "shukran", "choukran", "saba7", "masa2", "eshtaqna",
            "mirath", "mawarith", "zakat", "fitr", "istikharah", "noor"
        )
        if (words.none { it in englishMarkerWords } &&
            words.any { it in arabiziWords.filter { a -> a !in setOf("noor", "zakat", "fitr", "mirath", "mawarith", "istikharah") } }
        ) {
            return "arabizi"
        }

        return "en"
    }

    fun answerQuestion(
        query: String,
        approvedKnowledge: List<LocalAiKnowledgeEntity>,
        approvedBooks: List<LibraryBookEntity>,
        conversationHistory: List<NoorAiAnswer> = emptyList(),
        minConfidenceThreshold: Float = 0.25f
    ): NoorAiAnswer {
        val trimmed = query.trim()
        val langCode = detectUserLanguage(trimmed)
        if (trimmed.isBlank()) {
            return NoorAiAnswer(
                query = trimmed,
                answerAr = "يرجى كتابة سؤالك أو تحيتك للتحدث مع ذكاء النور والبحث في قاعدة المعرفة الموثّقة.",
                answerEn = "Please type a greeting or an Islamic/app question to chat with NOOR AI.",
                verificationLevel = AiVerificationLevel.UNCERTAIN,
                sources = emptyList(),
                scholarlyNote = "",
                disclaimerAr = MUFTI_DISCLAIMER_AR,
                disclaimerEn = MUFTI_DISCLAIMER_EN,
                confidencePercent = 0,
                localizedAnswer = formatBlankLocalized(langCode),
                detectedLanguageCode = langCode
            )
        }

        val greetingOutcome = detectConversationalIntent(trimmed, langCode)
        if (greetingOutcome.pureConversationalReply != null) {
            return greetingOutcome.pureConversationalReply
        }

        val effectiveQueryText = greetingOutcome.remainingQuestionQuery ?: trimmed
        val greetingPrefixAr = greetingOutcome.replyPrefixAr
        val greetingPrefixEn = greetingOutcome.replyPrefixEn
        val greetingPrefixLocalized = greetingOutcome.replyPrefixLocalized

        // Expand colloquial Arabic, cross-lingual terms, and conversation context
        val expandedQuery = expandColloquialAndContext(effectiveQueryText, conversationHistory)
        val queryTokens = extractSearchTokens(expandedQuery)
        val queryTrigrams = buildTrigrams(normalizeMixed(expandedQuery))

        val totalDocs = approvedKnowledge.size.coerceAtLeast(1)
        val tokenWeights: Map<String, Float> = queryTokens.associateWith { qt ->
            val df = approvedKnowledge.count { entry ->
                val haystack = normalizeMixed("${entry.titleAr} ${entry.titleEn} ${entry.questionAr} ${entry.questionEn} ${entry.keywords} ${entry.answerAr}")
                haystack.contains(qt)
            }
            kotlin.math.ln(1.0 + (totalDocs.toDouble() / (df + 1))).toFloat().coerceIn(1.0f, 3.4f)
        }

        val scoredKnowledge = approvedKnowledge.map { entry ->
            val docText = "${entry.titleAr} ${entry.titleEn} ${entry.questionAr} ${entry.questionEn} ${entry.answerAr} ${entry.answerEn} ${entry.keywords} ${entry.category} ${entry.sourceRef}"
            val titleAndKeywords = "${entry.titleAr} ${entry.titleEn} ${entry.questionAr} ${entry.questionEn} ${entry.keywords}"
            val score = scoreMatch(queryTokens, queryTrigrams, docText, titleBoostText = titleAndKeywords, tokenWeights = tokenWeights)
            entry to score
        }.filter { it.second >= 0.14f }.sortedByDescending { it.second }

        val scoredBooks = approvedBooks.filter { it.approvalStatus == "APPROVED" }.map { book ->
            val docText = "${book.titleAr} ${book.titleEn} ${book.summaryAr} ${book.contentText.take(3000)}"
            val score = scoreMatch(queryTokens, queryTrigrams, docText, titleBoostText = "${book.titleAr} ${book.titleEn} ${book.summaryAr}")
            book to score
        }.filter { it.second >= 0.16f }.sortedByDescending { it.second }

        val topKb = scoredKnowledge.firstOrNull()
        val topBook = scoredBooks.firstOrNull()

        if (topKb != null && topKb.second >= minConfidenceThreshold) {
            val item = topKb.first
            val sources = mutableListOf<AiCitedSource>()
            sources.add(
                AiCitedSource(
                    title = item.titleAr,
                    reference = item.sourceRef.ifBlank { "قاعدة المعرفة المحلية" },
                    kind = "KNOWLEDGE_BASE"
                )
            )
            scoredKnowledge.drop(1).take(2).filter { it.second >= (minConfidenceThreshold - 0.04f).coerceAtLeast(0.18f) }
                .forEach { (extra, _) ->
                    sources.add(AiCitedSource(title = extra.titleAr, reference = extra.sourceRef, kind = "KNOWLEDGE_BASE"))
                }
            if (topBook != null && topBook.second >= 0.24f) {
                sources.add(
                    AiCitedSource(
                        title = topBook.first.titleAr,
                        reference = topBook.first.sourceReference.ifBlank { topBook.first.authorAr },
                        kind = "LIBRARY"
                    )
                )
            }
            val level = if (item.verificationStatus == "VERIFIED" && topKb.second >= 0.36f) {
                AiVerificationLevel.VERIFIED
            } else {
                AiVerificationLevel.PARTIAL_MATCH
            }
            val fullAr = greetingPrefixAr + item.answerAr
            val fullEn = greetingPrefixEn + item.answerEn.ifBlank { item.answerAr }
            return NoorAiAnswer(
                query = trimmed,
                answerAr = fullAr,
                answerEn = fullEn,
                verificationLevel = level,
                sources = sources,
                scholarlyNote = item.scholarlyNotes,
                disclaimerAr = MUFTI_DISCLAIMER_AR,
                disclaimerEn = MUFTI_DISCLAIMER_EN,
                confidencePercent = (topKb.second * 100).toInt().coerceIn(38, 98),
                localizedAnswer = formatMultilingualScholarlyAnswer(
                    langCode = langCode,
                    greetingPrefix = greetingPrefixLocalized,
                    item = item
                ),
                detectedLanguageCode = langCode
            )
        }

        if (topBook != null && topBook.second >= (minConfidenceThreshold - 0.05f).coerceAtLeast(0.20f)) {
            val book = topBook.first
            val excerpt = extractBestExcerpt(book.contentText, queryTokens)
            val fullAr = greetingPrefixAr + "من المكتبة الإسلامية المحلية (${book.titleAr}):\n\n$excerpt"
            val fullEn = greetingPrefixEn + "From Local Islamic Library (${book.titleEn}):\n\n$excerpt"
            val localized = when (langCode) {
                "ar", "arabizi" -> fullAr
                "en" -> fullEn
                else -> "${greetingPrefixLocalized}${localizedBookHeader(langCode, book.titleEn.ifBlank { book.titleAr })}\n\n$excerpt"
            }
            return NoorAiAnswer(
                query = trimmed,
                answerAr = fullAr,
                answerEn = fullEn,
                verificationLevel = AiVerificationLevel.PARTIAL_MATCH,
                sources = listOf(
                    AiCitedSource(
                        title = book.titleAr,
                        reference = book.sourceReference.ifBlank { book.authorAr },
                        kind = "LIBRARY"
                    )
                ),
                scholarlyNote = "هذا مقتطف مباشر من كتاب مخزّن محلياً؛ راجع الكتاب كاملاً في «مكتبة نور» أو اسأل أهل العلم للتفصيل.",
                disclaimerAr = MUFTI_DISCLAIMER_AR,
                disclaimerEn = MUFTI_DISCLAIMER_EN,
                confidencePercent = (topBook.second * 100).toInt().coerceIn(28, 82),
                localizedAnswer = localized,
                detectedLanguageCode = langCode
            )
        }

        val uncertainAr = greetingPrefixAr +
            "لم يتم العثور على إجابة موثّقة مطابقة لهذا السؤال في قاعدة المعرفة المحلية الحالية.\n\nالتزاماً بالأمانة العلمية، لا يقوم «ذكاء النور» بتأليف آيات أو أحاديث أو فتاوى دون مصدر موثّق. يمكنك:\n• صياغة السؤال بكلمات واضحة (مثل: العقيدة، مصطلح الحديث، أصول الفقه، القواعد الفقهية، الصلاة، الزكاة، زكاة الفطر، المواريث، الصيام، الحج، التجويد، أو مميزات تطبيق نور).\n• استخدام حاسبة الزكاة وحاسبة المواريث المدمجة في التطبيق للحسابات الدقيقة.\n• الرجوع إلى أهل العلم والفتوى المعتمدين في المسائل الخاصة."
        val uncertainEn = greetingPrefixEn +
            "No exact verified match was found in the current offline knowledge base. To uphold scholarly integrity, NOOR AI never invents verses, Hadith, or rulings. Try clear keywords (Aqeedah, Hadith science, Usul al-Fiqh, Legal Maxims, Salah, Zakah, Zakat al-Fitr, Inheritance/Mawarith, Fasting, Hajj, Tajweed, or NOOR app features) or consult qualified scholars."
        return NoorAiAnswer(
            query = trimmed,
            answerAr = uncertainAr,
            answerEn = uncertainEn,
            verificationLevel = AiVerificationLevel.UNCERTAIN,
            sources = emptyList(),
            scholarlyNote = "الوقوف عند حد العلم الموثّق أمانة؛ ومن قال لا أعلم فقد أفتى.",
            disclaimerAr = MUFTI_DISCLAIMER_AR,
            disclaimerEn = MUFTI_DISCLAIMER_EN,
            confidencePercent = 0,
            localizedAnswer = formatUncertainLocalized(langCode, greetingPrefixLocalized, uncertainAr, uncertainEn),
            detectedLanguageCode = langCode
        )
    }

    private fun formatBlankLocalized(langCode: String): String = when (langCode) {
        "en" -> "Please type a greeting or an Islamic/app question to chat with NOOR AI."
        "fr" -> "Veuillez écrire une salutation ou une question islamique pour discuter avec NOOR AI."
        "tr" -> "NOOR AI ile sohbet etmek için lütfen bir selam veya İslami bir soru yazın."
        "ur" -> "نور اے آئی سے گفتگو کے لیے براہِ کرم سلام یا اپنا شرعی سوال تحریر کریں۔"
        "fa" -> "لطفاً برای گفتگو با هوش مصنوعی نور، سلام یا پرسش شرعی خود را بنویسید."
        "id" -> "Silakan ketik salam atau pertanyaan keislaman untuk mengobrol dengan NOOR AI."
        "uz" -> "NOOR AI bilan suhbatlashish uchun salom yoki shar'iy savolingizni yozing."
        "es" -> "Por favor escribe un saludo o pregunta islámica para conversar con NOOR AI."
        "de" -> "Bitte schreibe einen Gruß oder eine islamische Frage an NOOR AI."
        "ru" -> "Пожалуйста, напишите приветствие или исламский вопрос для NOOR AI."
        else -> "يرجى كتابة سؤالك أو تحيتك للتحدث مع ذكاء النور والبحث في قاعدة المعرفة الموثّقة."
    }

    private fun formatMultilingualScholarlyAnswer(
        langCode: String,
        greetingPrefix: String,
        item: LocalAiKnowledgeEntity
    ): String {
        val enBody = item.answerEn.ifBlank { item.answerAr }
        val src = item.sourceRef.ifBlank { "Verified Local Sharia Knowledge Base" }
        return when (langCode) {
            "ar", "arabizi" -> greetingPrefix + item.answerAr
            "en" -> greetingPrefix + enBody
            "fr" -> "${greetingPrefix}Réponse vérifiée — ${item.titleEn.ifBlank { item.titleAr }} :\n\n$enBody\n\n📖 Source : $src\n🌿 النص الموثّق : ${item.answerAr}"
            "tr" -> "${greetingPrefix}Güvenilir İslami Kaynak — ${item.titleEn.ifBlank { item.titleAr }}:\n\n$enBody\n\n📖 Kaynak: $src\n🌿 Arapça Metin: ${item.answerAr}"
            "ur" -> "${greetingPrefix}مستند شرعی جواب — ${item.titleAr}:\n\n${item.answerAr}\n\n📖 حوالہ: $src\n🌐 English Summary: $enBody"
            "fa" -> "${greetingPrefix}پاسخ مستند شرعی — ${item.titleAr}:\n\n${item.answerAr}\n\n📖 منبع: $src\n🌐 English Summary: $enBody"
            "id" -> "${greetingPrefix}Jawaban Terverifikasi — ${item.titleEn.ifBlank { item.titleAr }}:\n\n$enBody\n\n📖 Sumber: $src\n🌿 Teks Arab: ${item.answerAr}"
            "uz" -> "${greetingPrefix}Ishonchli shar'iy javob — ${item.titleEn.ifBlank { item.titleAr }}:\n\n$enBody\n\n📖 Manba: $src\n🌿 Arabcha matn: ${item.answerAr}"
            "es" -> "${greetingPrefix}Respuesta verificada — ${item.titleEn.ifBlank { item.titleAr }}:\n\n$enBody\n\n📖 Fuente: $src\n🌿 Texto en árabe: ${item.answerAr}"
            "de" -> "${greetingPrefix}Geprüfte islamische Antwort — ${item.titleEn.ifBlank { item.titleAr }}:\n\n$enBody\n\n📖 Quelle: $src\n🌿 Arabischer Text: ${item.answerAr}"
            "ru" -> "${greetingPrefix}Достоверный ответ — ${item.titleEn.ifBlank { item.titleAr }}:\n\n$enBody\n\n📖 Источник: $src\n🌿 Арабский текст: ${item.answerAr}"
            else -> greetingPrefix + enBody
        }
    }

    private fun localizedBookHeader(langCode: String, title: String): String = when (langCode) {
        "fr" -> "Extrait vérifié de la bibliothèque islamique ($title) :"
        "tr" -> "İslami Kütüphaneden Doğrulanmış Alıntı ($title):"
        "ur" -> "مقامی اسلامی کتب خانے سے مستند اقتباس ($title):"
        "fa" -> "گزیده معتبر از کتابخانه اسلامی ($title):"
        "id" -> "Kutipan Terverifikasi dari Perpustakaan Islam ($title):"
        "uz" -> "Islomiy kutubxonadan ishonchli iqtibos ($title):"
        "es" -> "Extracto verificado de la Biblioteca Islámica ($title):"
        "de" -> "Geprüfter Auszug aus der Islamischen Bibliothek ($title):"
        "ru" -> "Проверенная выдержка из Исламской библиотеки ($title):"
        else -> "From Local Islamic Library ($title):"
    }

    private fun formatUncertainLocalized(
        langCode: String,
        greetingPrefix: String,
        uncertainAr: String,
        uncertainEn: String
    ): String = when (langCode) {
        "ar", "arabizi" -> uncertainAr
        "en" -> uncertainEn
        "fr" -> "${greetingPrefix}Aucune correspondance exacte trouvée dans la base locale. NOOR AI n'invente jamais de versets, hadiths ou fatwas. Essayez des mots-clés simples (Prière, Zakat, Zakat al-Fitr, Héritage, Aqida, Hadith, Jeûne, Coran) ou consultez un savant qualifié."
        "tr" -> "${greetingPrefix}Yerel bilgi bankasında tam eşleşme bulunamadı. NOOR AI asla ayet, hadis veya fetva uydurmaz. Lütfen açık kelimelerle tekrar sorun (Namaz, Zekat, Fitre, Miras, Akaid, Hadis, Fıkıh, Oruç) veya yetkili alimlere danışın."
        "ur" -> "${greetingPrefix}مقامی علمی ذخیرے میں اس سوال کا بالکل مطابق مستند جواب نہیں ملا۔ ذکاء النور کبھی کوئی آیت، حدیث یا فتویٰ خود سے نہیں بناتا۔ براہِ کرم واضح الفاظ لکھیں (نماز، زکوٰۃ، فطرانہ، میراث، عقیدہ، حدیث، روزہ) یا مستند علماء سے رجوع کریں۔"
        "fa" -> "${greetingPrefix}پاسخ دقیقی در پایگاه دانش محلی یافت نشد. هوش مصنوعی نور هرگز آیه، حدیث یا فتوا نمی‌سازد. لطفاً با کلیدواژه‌های روشن بپرسید (نماز، زکات، فطریه، ارث، عقیده، حدیث، روزه) یا از عالمان معتبر بپرسید."
        "id" -> "${greetingPrefix}Tidak ditemukan kecocokan persis di basis pengetahuan lokal. NOOR AI tidak pernah mengarang ayat, hadis, atau fatwa. Coba kata kunci jelas (Sholat, Zakat, Zakat Fitrah, Warisan, Aqidah, Hadis, Puasa) atau konsultasikan dengan ulama."
        "uz" -> "${greetingPrefix}Mahalliy bilim bazasida aniq moslik topilmadi. NOOR AI hech qachon oyat, hadis yoki fatvo to'qimaydi. Aniqroq kalit so'zlar bilan so'rang (Namoz, Zakot, Fitr, Meros, Aqida, Hadis, Ro'za) yoki ulamolarga murojaat qiling."
        "es" -> "${greetingPrefix}No se encontró una coincidencia exacta en la base local. NOOR AI nunca inventa versículos, hadices ni fatwas. Prueba palabras clave claras (Oración, Zakat, Zakat al-Fitr, Herencia, Aqida, Hadiz, Ayuno) o consulta a eruditos calificados."
        "de" -> "${greetingPrefix}Keine exakte Übereinstimmung in der lokalen Wissensbasis gefunden. NOOR AI erfindet niemals Verse, Hadithe oder Fatwas. Nutze klare Begriffe (Gebet, Zakat, Zakat al-Fitr, Erbrecht, Aqida, Hadith, Fasten) oder frage Gelehrte."
        "ru" -> "${greetingPrefix}Точного совпадения в локальной базе не найдено. NOOR AI никогда не выдумывает аяты, хадисы или фетвы. Попробуйте уточнить запрос (Намаз, Закят, Закят аль-Фитр, Наследство, Акыда, Хадис, Пост, Фикх) или обратитесь к учёным."
        else -> uncertainEn
    }

    private data class ConversationalDetection(
        val pureConversationalReply: NoorAiAnswer? = null,
        val remainingQuestionQuery: String? = null,
        val replyPrefixAr: String = "",
        val replyPrefixEn: String = "",
        val replyPrefixLocalized: String = ""
    )

    private fun detectConversationalIntent(rawQuery: String, langCode: String): ConversationalDetection {
        val norm = normalizeMixed(rawQuery)
        val tokens = norm.split(' ').filter { it.isNotBlank() }.distinct()
        if (tokens.isEmpty()) return ConversationalDetection()

        val hasSalam = norm.contains("السلام عليكم") || norm.contains("سلام عليكم") || norm == "سلام" ||
            norm.contains("وعليكم السلام") || norm.contains("assalamu alaikum") || norm.contains("assalamualaikum") ||
            norm.contains("assalomu alaykum") || norm.contains("selamun aleykum") || norm.contains("ассаляму алейкум") ||
            norm == "salam" || norm == "selam"
        val hasMorning = norm.contains("صباح الخير") || norm.contains("صباح النور") || norm.contains("good morning") ||
            norm.contains("bonjour") || norm.contains("gunaydin") || norm.contains("buenos dias") ||
            norm.contains("guten morgen") || norm.contains("selamat pagi") || norm.contains("dobroe utro") ||
            norm.contains("доброе утро") || norm.contains("صبح بخیر") || norm.contains("xayrli tong")
        val hasEvening = norm.contains("مساء الخير") || norm.contains("مساء النور") || norm.contains("good evening") ||
            norm.contains("bonsoir") || norm.contains("iyi aksamlar") || norm.contains("buenas noches") ||
            norm.contains("guten abend") || norm.contains("selamat malam") || norm.contains("добрый вечер")
        val hasWelcome = tokens.any {
            it in setOf(
                "مرحبا", "اهلا", "هلا", "اهلين", "مراحب",
                "hello", "hi", "hey", "salut", "merhaba", "hola", "hallo",
                "привет", "здравствуйте", "marhaba", "mar7aba", "ahlan"
            )
        }
        val hasHowAreYou = norm.contains("كيفك") || norm.contains("شلونك") || norm.contains("كيف حالك") ||
            norm.contains("شو اخبارك") || norm.contains("اخبارك") || norm.contains("عامل ايه") ||
            norm.contains("ازيك") || norm.contains("how are you") || norm.contains("how r u") ||
            norm.contains("ca va") || norm.contains("comment allez") || norm.contains("comment vas") ||
            norm.contains("nasilsin") || norm.contains("apa kabar") || norm.contains("qandaysiz") ||
            norm.contains("como estas") || norm.contains("wie geht") || norm.contains("как дела") ||
            norm.contains("چطوری") || norm.contains("حال شما") || norm.contains("کیا حال") ||
            norm.contains("كيا حال") || norm.contains("كيسے هيں") || norm.contains("کیسے ہیں") ||
            norm.contains("kifak") || norm.contains("shlonak")
        val hasThanks = tokens.any {
            it in setOf(
                "شكرا", "مشكور", "تسلم", "يسلمو", "thanks", "thank", "jazakallah",
                "merci", "tesekkur", "tesekkurler", "gracias", "danke", "rahmat",
                "спасибо", "ممنون", "سپاس", "شکریہ", "shukran", "choukran"
            )
        } || norm.contains("يعطيك العافيه") || norm.contains("جزاك الله") || norm.contains("بارك الله فيك") ||
            norm.contains("terima kasih") || norm.contains("allah razi olsun")
        val hasFarewell = norm.contains("مع السلامه") || norm.contains("في امان الله") ||
            norm.contains("الى اللقاء") || norm.contains("au revoir") || norm.contains("gule gule") ||
            norm.contains("adios") || norm.contains("tschuss") || norm.contains("до свидания") ||
            norm.contains("خداحافظ") || norm.contains("خدا حافظ") || tokens.any { it in setOf("bye", "goodbye") }
        val hasIdentity = norm.contains("من انت") || norm.contains("مين انت") || norm.contains("عرفني عن نفسك") ||
            norm.contains("شو بتعرف") || norm.contains("ماذا تعرف") || norm.contains("ماذا تستطيع") ||
            norm.contains("ايش تقدر") || norm.contains("who are you") || norm.contains("what can you do") ||
            norm.contains("qui es tu") || norm.contains("sen kimsin") || norm.contains("siapa kamu") ||
            norm.contains("quien eres") || norm.contains("wer bist du") || norm.contains("кто ты") ||
            norm.contains("آپ کون") || norm.contains("تو کیستی") || norm.contains("kim siz")

        val meaningfulRemaining = tokens.filter { t ->
            t.length >= 2 && t !in arabicStopWords && t !in greetingTokensToStrip
        }

        val hasGreetingSignal = hasSalam || hasMorning || hasEvening || hasWelcome || hasHowAreYou
        if (hasGreetingSignal && meaningfulRemaining.size >= 2) {
            val prefixAr = when {
                hasSalam -> "وعليكم السلام ورحمة الله وبركاته 🌿\n\n"
                hasMorning -> "صباح النور والبركة 🌸\n\n"
                hasEvening -> "مساء الخير والطمأنينة 🌙\n\n"
                hasHowAreYou -> "الحمد لله بخير وعافية، أسعدني سؤالك 🌸\n\n"
                else -> "أهلاً ومرحباً بك 🌿\n\n"
            }
            val prefixEn = when {
                hasSalam -> "Wa alaykum as-salam wa rahmatullahi wa barakatuh 🌿\n\n"
                hasMorning -> "Good morning! 🌸\n\n"
                hasEvening -> "Good evening! 🌙\n\n"
                else -> "Welcome! 🌿\n\n"
            }
            val prefixLoc = buildLocalizedGreetingPrefix(langCode, hasSalam, hasMorning, hasEvening, hasHowAreYou)
            return ConversationalDetection(
                remainingQuestionQuery = meaningfulRemaining.joinToString(" "),
                replyPrefixAr = prefixAr,
                replyPrefixEn = prefixEn,
                replyPrefixLocalized = prefixLoc
            )
        }

        fun chatReply(ar: String, en: String, note: String, loc: String): ConversationalDetection {
            return ConversationalDetection(
                pureConversationalReply = NoorAiAnswer(
                    query = rawQuery,
                    answerAr = ar,
                    answerEn = en,
                    verificationLevel = AiVerificationLevel.VERIFIED,
                    sources = listOf(
                        AiCitedSource(
                            title = "مساعد ذكاء النور التفاعلي متعدد اللغات",
                            reference = "محادثة ترحيبية وشرعية موثّقة · دون إنترنت",
                            kind = "KNOWLEDGE_BASE"
                        )
                    ),
                    scholarlyNote = note,
                    disclaimerAr = MUFTI_DISCLAIMER_AR,
                    disclaimerEn = MUFTI_DISCLAIMER_EN,
                    confidencePercent = 98,
                    localizedAnswer = loc,
                    detectedLanguageCode = langCode
                )
            )
        }

        return when {
            hasSalam && hasHowAreYou -> {
                val ar = "وعليكم السلام ورحمة الله وبركاته، وأنا بخير والحمد لله على نعمائه 🌸\nأهلاً بك في «ذكاء النور»! يسعدني أن تسألني الآن في:\n• العلوم الشرعية: العقيدة والتوحيد، علوم القرآن والتفسير، مصطلح الحديث، أصول الفقه والقواعد الفقهية\n• العبادات والمعاملات: الطهارة، الصلاة وسجود السهو، الصيام، الزكاة وزكاة الفطر، الحج والعمرة، المواريث، والأسرة\n• أو أي استفسار عن مميزات تطبيق «نور» وطريقة استخدامها."
                val en = "Wa alaykum as-salam wa rahmatullahi wa barakatuh! Alhamdulillah, I am doing well 🌸 Ask me about Aqeedah, Tafsir, Hadith sciences, Usul al-Fiqh, Legal Maxims, Salah, Fasting, Zakah, Zakat al-Fitr, Mawarith/Inheritance, or NOOR app features."
                chatReply(
                    ar = ar,
                    en = en,
                    note = "إفشاء السلام وردّه بأحسن منه من سنن الإسلام المباركة.",
                    loc = localizedSmallTalk(langCode, SmallTalkKind.SALAM_HOW_ARE_YOU, ar, en)
                )
            }
            hasSalam -> {
                val ar = "وعليكم السلام ورحمة الله وبركاته 🌿\nأهلاً بك في «ذكاء النور»! كيف أستطيع أن أخدمك اليوم؟\nيمكنك سؤالي بالعربية أو بأي لغة أخرى عن العلوم الشرعية (العقيدة، التفسير، الحديث، أصول الفقه، القواعد الفقهية)، الصلاة، الصيام، الزكاة وزكاة الفطر، المواريث، الحج، أو عن تطبيق نور."
                val en = "Wa alaykum as-salam wa rahmatullahi wa barakatuh 🌿 Welcome to NOOR AI! Ask me in any language about Islamic sciences (Aqeedah, Tafsir, Hadith, Usul al-Fiqh, Legal Maxims), Prayer, Fasting, Zakah, Zakat al-Fitr, Inheritance, or NOOR app features."
                chatReply(
                    ar = ar,
                    en = en,
                    note = "«وَإِذَا حُيِّيتُم بِتَحِيَّةٍ فَحَيُّوا بِأَحْسَنَ مِنْهَا أَوْ رُدُّوهَا».",
                    loc = localizedSmallTalk(langCode, SmallTalkKind.SALAM, ar, en)
                )
            }
            hasHowAreYou -> {
                val ar = "الحمد لله بخير وعافية، حفظك الله وبارك في وقتك 🌸\nأنا جاهز الآن للإجابة عن أي سؤال في العلوم الشرعية أو تطبيق «نور» بكل اللغات، سواء في العقيدة أو الفقه أو الزكاة وزكاة الفطر أو المواريث أو حفظ القرآن."
                val en = "Alhamdulillah, I am doing great 🌸 Ready to assist you in any language on Islamic sciences, Aqeedah, Fiqh, Zakah, Zakat al-Fitr, Inheritance, Quran, or the NOOR app!"
                chatReply(
                    ar = ar,
                    en = en,
                    note = "أهلاً بحوارك الدائم مع ذكاء النور.",
                    loc = localizedSmallTalk(langCode, SmallTalkKind.HOW_ARE_YOU, ar, en)
                )
            }
            hasIdentity -> {
                val ar = "أنا «ذكاء النور»، مساعدك الإسلامي المحلي الذكي متعدد اللغات داخل تطبيق نور (NOOR) ✨\nأعمل مباشرة على جهازك دون الحاجة للإنترنت، وأجيبك من قاعدة معرفة شرعية موثّقة حول:\n• العلوم الشرعية: العقيدة والتوحيد، علوم القرآن والتفسير، مصطلح الحديث، أصول الفقه والقواعد الفقهية.\n• العبادات: الطهارة، الصلاة وسجود السهو وصلاة المسافر، الصيام، الزكاة، زكاة الفطر، والحج والعمرة.\n• المعاملات والأسرة: المواريث والحجب والعول، البيوع الحلال والربا، والزواج والطلاق والعدة.\n• دليل تطبيق نور: مواقيت الصلاة، الويدجت، مؤشر النور، السنن، والمسبحة."
                val en = "I am NOOR AI, your multilingual offline Islamic scholarly companion inside NOOR ✨ I retrieve verified answers covering Aqeedah, Tafsir, Hadith sciences, Usul al-Fiqh, Legal Maxims, Worship (Salah, Fasting, Zakah, Zakat al-Fitr, Hajj), Inheritance (Mawarith), Halal Finance, Family Fiqh, and NOOR app tools."
                chatReply(
                    ar = ar,
                    en = en,
                    note = "لا يختلق ذكاء النور آيات أو أحاديث ويُحيل إلى المصادر الموثّقة.",
                    loc = localizedSmallTalk(langCode, SmallTalkKind.IDENTITY, ar, en)
                )
            }
            hasMorning -> {
                val ar = "صباح النور والبركة والتوفيق من الله ☀️🌿\nلا تنسَ أذكار الصباح وصلاة الضحى في وقتها! تفضّل بسؤالك في الدين أو عن تطبيق نور."
                val en = "Good morning, filled with light and blessings ☀️🌿 Don't forget Morning Adhkar and Duha prayer! Ask me anything."
                chatReply(
                    ar = ar,
                    en = en,
                    note = "«اللهم بارك لأمتي في بكورها».",
                    loc = localizedSmallTalk(langCode, SmallTalkKind.MORNING, ar, en)
                )
            }
            hasEvening -> {
                val ar = "مساء الخير والسكينة والذكر 🌙✨\nطابت أوقاتك بذكر الله! تفضّل بسؤالك عن الصلاة أو الأذكار أو العلوم الشرعية أو ميزات التطبيق."
                val en = "Good evening filled with peace and remembrance 🌙✨ How may I help you tonight?"
                chatReply(
                    ar = ar,
                    en = en,
                    note = "مساؤك عامر بذكر الله وطمأنينته.",
                    loc = localizedSmallTalk(langCode, SmallTalkKind.EVENING, ar, en)
                )
            }
            hasWelcome -> {
                val ar = "أهلاً وسهلاً ومرحباً بك 🌿✨\nتفضّل بطرح ما يدور في بالك بأي لغة: تحية، سؤال في العلوم الشرعية (العقيدة، التفسير، مصطلح الحديث، أصول الفقه، الزكاة، زكاة الفطر، المواريث، الصيام، الحج)، أو شرح أي ميزة في تطبيق «نور»."
                val en = "Welcome! 🌿✨ Ask me in any language about Aqeedah, Tafsir, Hadith, Usul al-Fiqh, Zakah, Zakat al-Fitr, Inheritance, Prayer, Quran, or NOOR app tools."
                chatReply(
                    ar = ar,
                    en = en,
                    note = "مساعد ذكاء النور يعمل معك محلياً بسرعة وأمانة علمية.",
                    loc = localizedSmallTalk(langCode, SmallTalkKind.WELCOME, ar, en)
                )
            }
            hasThanks -> {
                val ar = "وإياكم بارك الله فيكم وجعلنا وإياكم من أهل العلم النافع والعمل الصالح 🤲✨\nأنا هنا في خدمتك متى احتجت لأي سؤال آخر."
                val en = "You are very welcome! May Allah bless you with beneficial knowledge 🤲✨ Feel free to ask anytime."
                chatReply(
                    ar = ar,
                    en = en,
                    note = "«من صُنع إليه معروف فقال لفاعله جزاك الله خيراً فقد أبلغ في الثناء».",
                    loc = localizedSmallTalk(langCode, SmallTalkKind.THANKS, ar, en)
                )
            }
            hasFarewell -> {
                val ar = "في أمان الله وحفظه ورعايته 🌿 نسأل الله أن يتقبل طاعاتكم ويحفظكم أينما كنتم."
                val en = "May Allah protect you and keep you in His care 🌿"
                chatReply(
                    ar = ar,
                    en = en,
                    note = "أستودع الله دينك وأمانتك وخواتيم عملك.",
                    loc = localizedSmallTalk(langCode, SmallTalkKind.FAREWELL, ar, en)
                )
            }
            else -> ConversationalDetection()
        }
    }

    private enum class SmallTalkKind {
        SALAM_HOW_ARE_YOU, SALAM, HOW_ARE_YOU, MORNING, EVENING, WELCOME, THANKS, FAREWELL, IDENTITY
    }

    private fun buildLocalizedGreetingPrefix(
        langCode: String,
        hasSalam: Boolean,
        hasMorning: Boolean,
        hasEvening: Boolean,
        hasHowAreYou: Boolean
    ): String = when (langCode) {
        "ar", "arabizi" -> when {
            hasSalam -> "وعليكم السلام ورحمة الله وبركاته 🌿\n\n"
            hasMorning -> "صباح النور والبركة 🌸\n\n"
            hasEvening -> "مساء الخير والطمأنينة 🌙\n\n"
            hasHowAreYou -> "الحمد لله بخير وعافية 🌸\n\n"
            else -> "أهلاً ومرحباً بك 🌿\n\n"
        }
        "fr" -> when {
            hasSalam -> "Wa alaykum as-salam wa rahmatullahi wa barakatuh 🌿\n\n"
            hasMorning -> "Bonjour ! 🌸\n\n"
            hasEvening -> "Bonsoir ! 🌙\n\n"
            else -> "Bienvenue ! 🌿\n\n"
        }
        "tr" -> when {
            hasSalam -> "Ve aleyküm selam ve rahmetullahi ve berekatuh 🌿\n\n"
            hasMorning -> "Hayırlı sabahlar! 🌸\n\n"
            hasEvening -> "Hayırlı akşamlar! 🌙\n\n"
            else -> "Hoş geldiniz! 🌿\n\n"
        }
        "ur" -> if (hasSalam) "وعلیکم السلام ورحمۃ اللہ وبرکاتہ 🌿\n\n" else "خوش آمدید 🌸\n\n"
        "fa" -> if (hasSalam) "علیکم السلام و رحمت الله و برکاته 🌿\n\n" else "خوش آمدید 🌸\n\n"
        "id" -> if (hasSalam) "Wa'alaikumussalam warahmatullahi wabarakatuh 🌿\n\n" else "Selamat datang! 🌿\n\n"
        "uz" -> if (hasSalam) "Va alaykum assalom va rahmatullohi va barokatuh 🌿\n\n" else "Xush kelibsiz! 🌿\n\n"
        "es" -> if (hasSalam) "Wa alaykum as-salam wa rahmatullahi wa barakatuh 🌿\n\n" else "¡Bienvenido! 🌿\n\n"
        "de" -> if (hasSalam) "Wa alaykum as-salam wa rahmatullahi wa barakatuh 🌿\n\n" else "Herzlich willkommen! 🌿\n\n"
        "ru" -> if (hasSalam) "Ва алейкум ассалям ва рахматуллахи ва баракятух 🌿\n\n" else "Добро пожаловать! 🌿\n\n"
        else -> when {
            hasSalam -> "Wa alaykum as-salam wa rahmatullahi wa barakatuh 🌿\n\n"
            hasMorning -> "Good morning! 🌸\n\n"
            hasEvening -> "Good evening! 🌙\n\n"
            else -> "Welcome! 🌿\n\n"
        }
    }

    private fun localizedSmallTalk(
        langCode: String,
        kind: SmallTalkKind,
        ar: String,
        en: String
    ): String {
        return when (langCode) {
            "ar", "arabizi" -> ar
            "en" -> en
            "fr" -> when (kind) {
                SmallTalkKind.SALAM_HOW_ARE_YOU -> "Wa alaykum as-salam wa rahmatullahi wa barakatuh ! Alhamdulillah, je vais très bien 🌸 Posez-moi vos questions sur les sciences islamiques (Aqida, Tafsir, Hadith, Usul al-Fiqh), la prière, le jeûne, la Zakat, l'héritage ou l'application NOOR."
                SmallTalkKind.SALAM -> "Wa alaykum as-salam wa rahmatullahi wa barakatuh 🌿 Bienvenue dans NOOR AI ! Comment puis-je vous aider aujourd'hui ?"
                SmallTalkKind.HOW_ARE_YOU -> "Alhamdulillah, je vais très bien 🌸 Je suis prêt à répondre à toutes vos questions en sciences islamiques ou sur l'application NOOR."
                SmallTalkKind.MORNING -> "Bonjour rempli de lumière et de bénédictions ☀️🌿 N'oubliez pas les invocations du matin !"
                SmallTalkKind.EVENING -> "Bonsoir empli de paix et de sérénité 🌙✨ Comment puis-je vous aider ce soir ?"
                SmallTalkKind.WELCOME -> "Soyez le bienvenu 🌿✨ Posez votre question sur le Fiqh, le Coran, les Hadiths, l'héritage ou l'application NOOR."
                SmallTalkKind.THANKS -> "Avec grand plaisir ! Qu'Allah vous bénisse et augmente votre science 🤲✨"
                SmallTalkKind.FAREWELL -> "Qu'Allah vous protège et vous garde sous Sa bienveillance 🌿"
                SmallTalkKind.IDENTITY -> "Je suis NOOR AI, votre assistant islamique hors ligne et multilingue ✨ Je réponds à partir de sources vérifiées sur l'Aqida, le Tafsir, les Hadiths, Usul al-Fiqh, la prière, la Zakat, l'héritage et l'application NOOR."
            }
            "tr" -> when (kind) {
                SmallTalkKind.SALAM_HOW_ARE_YOU -> "Ve aleyküm selam ve rahmetullahi ve berekatuh! Elhamdülillah çok iyiyim 🌸 İslami ilimler (Akaid, Tefsir, Hadis, Fıkıh Usulü), Namaz, Zekat, Fitre, Miras veya NOOR uygulaması hakkında sorabilirsiniz."
                SmallTalkKind.SALAM -> "Ve aleyküm selam ve rahmetullahi ve berekatuh 🌿 NOOR AI'a hoş geldiniz! Size nasıl yardımcı olabilirim?"
                SmallTalkKind.HOW_ARE_YOU -> "Elhamdülillah çok iyiyim, Allah sizden razı olsun 🌸 İslami konularda veya NOOR uygulaması hakkında sormaya hazırım."
                SmallTalkKind.MORNING -> "Hayırlı ve bereketli sabahlar ☀️🌿 Sabah zikirlerini unutmayın!"
                SmallTalkKind.EVENING -> "Hayırlı ve huzurlu akşamlar 🌙✨ Bu akşam size nasıl yardımcı olabilirim?"
                SmallTalkKind.WELCOME -> "Hoş geldiniz, sefalar getirdiniz 🌿✨ İslami ilimler veya NOOR uygulaması hakkında sorabilirsiniz."
                SmallTalkKind.THANKS -> "Rica ederim, Allah ilminizi ve bereketinizi artırsın 🤲✨"
                SmallTalkKind.FAREWELL -> "Allah'a emanet olun, Rabbim sizi korusun 🌿"
                SmallTalkKind.IDENTITY -> "Ben NOOR AI, çevrimdışı ve çok dilli İslami bilgi asistanınızım ✨ Akaid, Tefsir, Hadis usulü, Fıkıh kaideleri, Namaz, Zekat, Fitre, Miras ve NOOR uygulaması hakkında güvenilir yanıtlar sunarım."
            }
            "ur" -> when (kind) {
                SmallTalkKind.SALAM_HOW_ARE_YOU -> "وعلیکم السلام ورحمۃ اللہ وبرکاتہ! الحمد للہ میں بالکل خیریت سے ہوں 🌸 آپ عقیدہ، تفسیر، اصولِ حدیث، فقہ، نماز، روزہ، زکوٰۃ، فطرانہ، وراثت یا نور ایپ کے بارے میں کوئی بھی سوال پوچھ سکتے ہیں۔"
                SmallTalkKind.SALAM -> "وعلیکم السلام ورحمۃ اللہ وبرکاتہ 🌿 نور اے آئی میں خوش آمدید! آج میں آپ کی کیا رہنمائی کروں؟"
                SmallTalkKind.HOW_ARE_YOU -> "الحمد للہ خیریت سے ہوں 🌸 شرعی علوم یا نور ایپ سے متعلق کوئی بھی سوال پوچھیں۔"
                SmallTalkKind.MORNING -> "صبح بخیر! اللہ آپ کے دن میں برکت عطا فرمائے ☀️🌿 صبح کے اذکار ضرور پڑھیں۔"
                SmallTalkKind.EVENING -> "شام بخیر! اللہ آپ کو سکون اور عافیت عطا فرمائے 🌙✨"
                SmallTalkKind.WELCOME -> "خوش آمدید 🌿✨ آپ دینی علوم یا نور ایپ کے بارے میں پوچھ سکتے ہیں۔"
                SmallTalkKind.THANKS -> "جزاک اللہ خیراً! اللہ آپ کے علم و عمل میں برکت دے 🤲✨"
                SmallTalkKind.FAREWELL -> "اللہ حافظ و ناصر! اللہ آپ کی حفاظت فرمائے 🌿"
                SmallTalkKind.IDENTITY -> "میں نور اے آئی ہوں — آپ کا آف لائن اور کثیر اللسانی اسلامی علمی معاون ✨ عقیدہ، تفسیر، حدیث، اصولِ فقہ، عبادات، زکوٰۃ، وراثت اور نور ایپ کے مستند جوابات کے لیے حاضر ہوں۔"
            }
            "fa" -> when (kind) {
                SmallTalkKind.SALAM_HOW_ARE_YOU -> "علیکم السلام و رحمت الله و برکاته! الحمدلله خوبم 🌸 می‌توانید درباره علوم شرعی (عقیده، تفسیر، حدیث، اصول فقه)، نماز، روزه، زکات، ارث یا اپلیکیشن نور بپرسید."
                SmallTalkKind.SALAM -> "علیکم السلام و رحمت الله و برکاته 🌿 به هوش مصنوعی نور خوش آمدید! چطور می‌توانم کمکتان کنم؟"
                SmallTalkKind.HOW_ARE_YOU -> "الحمدلله خوب و سلامت هستم 🌸 آماده پاسخگویی به پرسش‌های شرعی شما هستم."
                SmallTalkKind.MORNING -> "صبح بخیر و پربرکت باد ☀️🌿 اذکار صبحگاهی فراموش نشود!"
                SmallTalkKind.EVENING -> "عصر و شب شما بخیر و آرامش 🌙✨ چه پرسشی دارید؟"
                SmallTalkKind.WELCOME -> "خوش آمدید 🌿✨ پرسش دینی یا درباره برنامه نور را مطرح کنید."
                SmallTalkKind.THANKS -> "خواهش می‌کنم! خداوند به علم و عمر شما برکت دهد 🤲✨"
                SmallTalkKind.FAREWELL -> "در پناه خداوند باشید 🌿"
                SmallTalkKind.IDENTITY -> "من هوش مصنوعی نور هستم؛ دستیار اسلامی آفلاین و چندزبانه شما ✨ برای پاسخ‌های مستند در عقیده، تفسیر، حدیث، فقه، زکات، ارث و امکانات نور در خدمت شما هستم."
            }
            "id" -> when (kind) {
                SmallTalkKind.SALAM_HOW_ARE_YOU -> "Wa'alaikumussalam warahmatullahi wabarakatuh! Alhamdulillah baik 🌸 Silakan tanya tentang ilmu syariah (Aqidah, Tafsir, Hadis, Ushul Fiqh), Sholat, Puasa, Zakat, Warisan, atau fitur aplikasi NOOR."
                SmallTalkKind.SALAM -> "Wa'alaikumussalam warahmatullahi wabarakatuh 🌿 Selamat datang di NOOR AI! Ada yang bisa saya bantu hari ini?"
                SmallTalkKind.HOW_ARE_YOU -> "Alhamdulillah kabar baik 🌸 Saya siap membantu menjawab pertanyaan agama atau tentang aplikasi NOOR."
                SmallTalkKind.MORNING -> "Selamat pagi penuh berkah ☀️🌿 Jangan lupa dzikir pagi!"
                SmallTalkKind.EVENING -> "Selamat malam penuh ketenangan 🌙✨ Ada yang ingin ditanyakan?"
                SmallTalkKind.WELCOME -> "Selamat datang! 🌿✨ Silakan ajukan pertanyaan seputar syariah atau aplikasi NOOR."
                SmallTalkKind.THANKS -> "Sama-sama, semoga Allah memberkahi ilmu dan amal Anda 🤲✨"
                SmallTalkKind.FAREWELL -> "Semoga Allah senantiasa melindungi Anda 🌿"
                SmallTalkKind.IDENTITY -> "Saya adalah NOOR AI, asisten Islami offline multibahasa di aplikasi NOOR ✨ Membantu menjawab seputar Aqidah, Tafsir, Hadis, Ushul Fiqh, Ibadah, Zakat, Warisan, dan panduan NOOR."
            }
            "uz" -> when (kind) {
                SmallTalkKind.SALAM_HOW_ARE_YOU -> "Va alaykum assalom va rahmatullohi va barokatuh! Alhamdulillah yaxshiman 🌸 Aqida, Tafsir, Hadis ilmi, Fiqh usuli, Namoz, Zakot, Meros yoki NOOR ilovasi haqida so'rashingiz mumkin."
                SmallTalkKind.SALAM -> "Va alaykum assalom va rahmatullohi va barokatuh 🌿 NOOR AI ga xush kelibsiz! Sizga qanday yordam bera olaman?"
                SmallTalkKind.HOW_ARE_YOU -> "Alhamdulillah yaxshiman 🌸 Islomiy ilmlar yoki NOOR ilovasi bo'yicha savolingizni bering."
                SmallTalkKind.MORNING -> "Xayrli tong! Kuningiz barakali bo'lsin ☀️🌿"
                SmallTalkKind.EVENING -> "Xayrli kech! Tinchlik va baraka tilayman 🌙✨"
                SmallTalkKind.WELCOME -> "Xush kelibsiz! 🌿✨ Savolingizni yozishingiz mumkin."
                SmallTalkKind.THANKS -> "Arzimaydi, Alloh ilmingizni ziyoda qilsin 🤲✨"
                SmallTalkKind.FAREWELL -> "Alloh panohida asrasin 🌿"
                SmallTalkKind.IDENTITY -> "Men NOOR AI — oflayn va ko'p tilli islomiy bilim yordamchingizman ✨"
            }
            "es" -> when (kind) {
                SmallTalkKind.SALAM_HOW_ARE_YOU -> "Wa alaykum as-salam wa rahmatullahi wa barakatuh! Alhamdulillah, estoy bien 🌸 Pregúntame sobre Aqida, Tafsir, Hadices, Usul al-Fiqh, Oración, Ayuno, Zakat, Herencia o la app NOOR."
                SmallTalkKind.SALAM -> "Wa alaykum as-salam wa rahmatullahi wa barakatuh 🌿 ¡Bienvenido a NOOR AI! ¿Cómo puedo ayudarte?"
                SmallTalkKind.HOW_ARE_YOU -> "Alhamdulillah, muy bien 🌸 Listo para responder tus preguntas islámicas o sobre la aplicación NOOR."
                SmallTalkKind.MORNING -> "¡Buenos días llenos de luz y bendiciones! ☀️🌿"
                SmallTalkKind.EVENING -> "¡Buenas noches llenas de paz! 🌙✨"
                SmallTalkKind.WELCOME -> "¡Bienvenido! 🌿✨ Pregúntame lo que necesites sobre ciencias islámicas o NOOR."
                SmallTalkKind.THANKS -> "¡De nada! Que Allah te bendiga con conocimiento beneficioso 🤲✨"
                SmallTalkKind.FAREWELL -> "Que Allah te proteja y cuide 🌿"
                SmallTalkKind.IDENTITY -> "Soy NOOR AI, tu asistente islámico multilingüe sin conexión ✨"
            }
            "de" -> when (kind) {
                SmallTalkKind.SALAM_HOW_ARE_YOU -> "Wa alaykum as-salam wa rahmatullahi wa barakatuh! Alhamdulillah, mir geht es gut 🌸 Frage mich zu Aqida, Tafsir, Hadith-Wissenschaft, Usul al-Fiqh, Gebet, Fasten, Zakat, Erbrecht oder der NOOR-App."
                SmallTalkKind.SALAM -> "Wa alaykum as-salam wa rahmatullahi wa barakatuh 🌿 Willkommen bei NOOR AI! Wie kann ich helfen?"
                SmallTalkKind.HOW_ARE_YOU -> "Alhamdulillah, sehr gut 🌸 Bereit für deine Fragen zu islamischen Wissenschaften oder der NOOR-App."
                SmallTalkKind.MORNING -> "Guten Morgen voller Licht und Segen ☀️🌿"
                SmallTalkKind.EVENING -> "Guten Abend voller Frieden 🌙✨"
                SmallTalkKind.WELCOME -> "Herzlich willkommen! 🌿✨ Stelle gerne deine Frage."
                SmallTalkKind.THANKS -> "Sehr gerne! Möge Allah dich segnen 🤲✨"
                SmallTalkKind.FAREWELL -> "Möge Allah dich schützen und behüten 🌿"
                SmallTalkKind.IDENTITY -> "Ich bin NOOR AI, dein mehrsprachiger Offline-Assistent für islamisches Wissen ✨"
            }
            "ru" -> when (kind) {
                SmallTalkKind.SALAM_HOW_ARE_YOU -> "Ва алейкум ассалям ва рахматуллахи ва баракятух! Альхамдулиллях, я в порядке 🌸 Спрашивайте об исламских науках (Акыда, Тафсир, Хадисоведение, Усуль аль-Фикх), Намазе, Посте, Закяте, Наследстве или о приложении NOOR."
                SmallTalkKind.SALAM -> "Ва алейкум ассалям ва рахматуллахи ва баракятух 🌿 Добро пожаловать в NOOR AI! Чем я могу помочь?"
                SmallTalkKind.HOW_ARE_YOU -> "Альхамдулиллях, всё хорошо 🌸 Готов ответить на ваши вопросы по исламским наукам и приложению NOOR."
                SmallTalkKind.MORNING -> "Доброе и благодатное утро ☀️🌿 Не забудьте утренние азкары!"
                SmallTalkKind.EVENING -> "Добрый и спокойный вечер 🌙✨ Чем могу помочь?"
                SmallTalkKind.WELCOME -> "Добро пожаловать! 🌿✨ Задайте вопрос об исламских науках или приложении NOOR."
                SmallTalkKind.THANKS -> "Пожалуйста! Да благословит вас Аллах полезным знанием 🤲✨"
                SmallTalkKind.FAREWELL -> "Да хранит вас Аллах 🌿"
                SmallTalkKind.IDENTITY -> "Я NOOR AI — ваш многоязычный офлайн-помощник по достоверным исламским наукам (Акыда, Тафсир, Хадисы, Фикх, Закят, Наследство) и приложению NOOR ✨"
            }
            else -> en
        }
    }

    /**
     * Converts an ExtractedDocumentResult (TXT, JSON, DOCX, or PDF) into deduplicated searchable
     * LocalAiKnowledgeEntity entries ready for local RAG retrieval.
     */
    fun parseExtractedDocumentToKnowledge(
        extracted: ExtractedDocumentResult,
        existingHashes: Set<String>,
        autoApprove: Boolean
    ): ImportedKnowledgeBatch {
        if (extracted.format == DocumentFileFormat.JSON) {
            val base = parseImportedKnowledgeText(
                rawContent = extracted.extractedText,
                fileName = extracted.fileName,
                defaultCategory = extracted.detectedCategory,
                existingHashes = existingHashes
            )
            val items = if (autoApprove) base.items.map { it.copy(approvalStatus = "APPROVED") } else base.items
            return base.copy(
                items = items,
                detectedLanguage = extracted.detectedLanguage,
                detectedCategory = extracted.detectedCategory,
                warningAr = extracted.warningAr,
                warningEn = extracted.warningEn
            )
        }

        if (extracted.format == DocumentFileFormat.TXT &&
            (extracted.extractedText.contains("س:") || extracted.extractedText.contains("Q:") || extracted.extractedText.contains("السؤال:"))
        ) {
            val qa = parseImportedKnowledgeText(
                rawContent = extracted.extractedText,
                fileName = extracted.fileName,
                defaultCategory = extracted.detectedCategory,
                existingHashes = existingHashes
            )
            val items = if (autoApprove) qa.items.map { it.copy(approvalStatus = "APPROVED") } else qa.items
            return qa.copy(
                items = items,
                detectedLanguage = extracted.detectedLanguage,
                detectedCategory = extracted.detectedCategory,
                warningAr = extracted.warningAr,
                warningEn = extracted.warningEn
            )
        }

        val parsed = mutableListOf<LocalAiKnowledgeEntity>()
        val seenHashes = existingHashes.toMutableSet()
        var duplicates = 0
        val approval = if (autoApprove) "APPROVED" else "PENDING"

        for (chunk in extracted.chunks) {
            val hash = LocalAdminSecurityManager.sha256Hex("${chunk.title}|${chunk.content}")
            if (!seenHashes.add(hash)) {
                duplicates++
                continue
            }
            parsed.add(
                LocalAiKnowledgeEntity(
                    id = "ai_doc_${UUID.randomUUID().toString().take(10)}",
                    category = extracted.detectedCategory,
                    titleAr = chunk.title,
                    titleEn = chunk.title,
                    questionAr = chunk.title,
                    questionEn = if (extracted.detectedLanguage != "AR") chunk.title else "",
                    answerAr = chunk.content,
                    answerEn = if (extracted.detectedLanguage != "AR") chunk.content else "",
                    sourceRef = "مستند مستورد (${extracted.format.label}): ${extracted.fileName} #${chunk.index + 1}",
                    verificationStatus = if (autoApprove) "VERIFIED" else "REVIEW",
                    scholarlyNotes = "مستخرج تلقائياً من مستند محلي للفهرسة المحلية (Local RAG).",
                    keywords = chunk.keywords.joinToString(", "),
                    contentHash = hash,
                    approvalStatus = approval,
                    isUserAdded = true
                )
            )
        }

        return ImportedKnowledgeBatch(
            items = parsed,
            skippedDuplicates = duplicates,
            parseErrors = if (parsed.isEmpty() && duplicates == 0) 1 else 0,
            detectedLanguage = extracted.detectedLanguage,
            detectedCategory = extracted.detectedCategory,
            warningAr = extracted.warningAr,
            warningEn = extracted.warningEn
        )
    }

    /**
     * Parses local TXT or JSON files imported by Super Admin via Storage Access Framework.
     */
    fun parseImportedKnowledgeText(
        rawContent: String,
        fileName: String,
        defaultCategory: String,
        existingHashes: Set<String>
    ): ImportedKnowledgeBatch {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return ImportedKnowledgeBatch(emptyList(), 0, 1)

        val parsed = mutableListOf<LocalAiKnowledgeEntity>()
        val seenHashes = existingHashes.toMutableSet()
        var duplicates = 0
        var errors = 0
        val effectiveDefaultCategory = if (defaultCategory.equals("AUTO", true) || defaultCategory.isBlank()) {
            DocumentContentExtractor.detectCategory(trimmed, fileName)
        } else {
            defaultCategory.uppercase()
        }

        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            try {
                val array = if (trimmed.startsWith("[")) {
                    JSONArray(trimmed)
                } else {
                    val obj = JSONObject(trimmed)
                    obj.optJSONArray("items") ?: obj.optJSONArray("knowledge") ?: JSONArray().put(obj)
                }
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val qAr = obj.optString("questionAr", obj.optString("question", "")).trim()
                    val aAr = obj.optString("answerAr", obj.optString("answer", "")).trim()
                    if (qAr.isBlank() || aAr.isBlank()) {
                        errors++
                        continue
                    }
                    val hash = LocalAdminSecurityManager.sha256Hex("$qAr|$aAr")
                    if (!seenHashes.add(hash)) {
                        duplicates++
                        continue
                    }
                    val kw = obj.optString("keywords", "").trim().ifBlank {
                        DocumentContentExtractor.extractTopKeywords("$qAr $aAr", 6).joinToString(", ")
                    }
                    parsed.add(
                        LocalAiKnowledgeEntity(
                            id = "ai_imp_${UUID.randomUUID().toString().take(10)}",
                            category = obj.optString("category", effectiveDefaultCategory).uppercase(),
                            titleAr = obj.optString("titleAr", obj.optString("title", qAr.take(60))).trim(),
                            titleEn = obj.optString("titleEn", "").trim(),
                            questionAr = qAr,
                            questionEn = obj.optString("questionEn", "").trim(),
                            answerAr = aAr,
                            answerEn = obj.optString("answerEn", "").trim(),
                            sourceRef = obj.optString("sourceRef", obj.optString("source", fileName)).trim(),
                            verificationStatus = obj.optString("verificationStatus", "REVIEW").uppercase(),
                            scholarlyNotes = obj.optString("scholarlyNotes", "").trim(),
                            keywords = kw,
                            contentHash = hash,
                            approvalStatus = "PENDING",
                            isUserAdded = true
                        )
                    )
                }
                return ImportedKnowledgeBatch(parsed, duplicates, errors, detectedCategory = effectiveDefaultCategory)
            } catch (_: Exception) {
                // Fall through to plain TXT parser
            }
        }

        val blocks = trimmed.split(Regex("\\r?\\n\\s*\\r?\\n")).map { it.trim() }.filter { it.isNotBlank() }
        for ((idx, block) in blocks.withIndex()) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            val question = lines.first().removePrefix("س:").removePrefix("Q:").removePrefix("السؤال:").trim()
            val answer = if (lines.size > 1) {
                lines.drop(1).joinToString("\n").removePrefix("ج:").removePrefix("A:").removePrefix("الجواب:").trim()
            } else {
                block
            }
            val title = question.take(65).ifBlank { "$fileName #${idx + 1}" }
            val hash = LocalAdminSecurityManager.sha256Hex("$question|$answer")
            if (!seenHashes.add(hash)) {
                duplicates++
                continue
            }
            val kw = DocumentContentExtractor.extractTopKeywords("$question $answer", 6).joinToString(", ")
            parsed.add(
                LocalAiKnowledgeEntity(
                    id = "ai_txt_${UUID.randomUUID().toString().take(10)}",
                    category = effectiveDefaultCategory,
                    titleAr = title,
                    titleEn = title,
                    questionAr = question,
                    answerAr = answer,
                    sourceRef = "ملف مستورد: $fileName",
                    verificationStatus = "REVIEW",
                    keywords = kw,
                    contentHash = hash,
                    approvalStatus = "PENDING",
                    isUserAdded = true
                )
            )
        }

        return ImportedKnowledgeBatch(parsed, duplicates, errors, detectedCategory = effectiveDefaultCategory)
    }

    fun exportKnowledgeBaseJson(entries: List<LocalAiKnowledgeEntity>): String {
        val arr = JSONArray()
        for (e in entries) {
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("category", e.category)
                    put("titleAr", e.titleAr)
                    put("titleEn", e.titleEn)
                    put("questionAr", e.questionAr)
                    put("questionEn", e.questionEn)
                    put("answerAr", e.answerAr)
                    put("answerEn", e.answerEn)
                    put("sourceRef", e.sourceRef)
                    put("verificationStatus", e.verificationStatus)
                    put("scholarlyNotes", e.scholarlyNotes)
                    put("keywords", e.keywords)
                    put("approvalStatus", e.approvalStatus)
                }
            )
        }
        return JSONObject().apply {
            put("schema", "noor_local_ai_kb_v2")
            put("exportedAtMillis", System.currentTimeMillis())
            put("count", entries.size)
            put("items", arr)
        }.toString(2)
    }

    private fun expandColloquialAndContext(
        query: String,
        history: List<NoorAiAnswer>
    ): String {
        val rawTokens = normalizeMixed(query).split(' ').filter { it.isNotBlank() }
        val expanded = mutableListOf<String>()
        for (w in rawTokens) {
            expanded.add(w)
            colloquialReplacements[w]?.let { expanded.add(it) }
            multilingualConceptMap[w]?.let { expanded.add(it) }
        }
        val base = expanded.joinToString(" ")
        val meaningful = rawTokens.filter { it.length >= 2 && it !in arabicStopWords }
        if (meaningful.size <= 2 && history.isNotEmpty()) {
            val prev = history.last()
            return "$base ${prev.query}"
        }
        return base
    }

    internal fun normalizeMixed(input: String): String {
        val unifiedScript = input
            .replace('\u06CC', '\u064A') // Farsi/Urdu Yeh -> Arabic Yeh
            .replace('\u06A9', '\u0643') // Farsi/Urdu Kaf -> Arabic Kaf
            .replace('\u06C1', '\u0647') // Urdu Heh Goal -> Heh
        val arabicNorm = QuranArabicPhoneticNormalizer.normalize(unifiedScript)
        val decomposed = Normalizer.normalize(unifiedScript.lowercase(), Normalizer.Form.NFD)
            .replace(combiningMarksRegex, "")
            .replace('ı', 'i')
        val unicodeNorm = decomposed
            .replace(nonWordUnicodeRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim()
        return "$arabicNorm $unicodeNorm".replace(multiSpaceRegex, " ").trim()
    }

    private fun extractSearchTokens(input: String): List<String> {
        return normalizeMixed(input)
            .split(' ')
            .map { it.trim() }
            .filter { it.length >= 2 && it !in arabicStopWords }
            .distinct()
    }

    private fun scoreMatch(
        queryTokens: List<String>,
        queryTrigrams: Set<String>,
        docText: String,
        titleBoostText: String,
        tokenWeights: Map<String, Float> = emptyMap()
    ): Float {
        if (queryTokens.isEmpty()) return 0f
        val docNorm = normalizeMixed(docText)
        val docTokens = docNorm.split(' ').filter { it.length >= 2 }.toSet()
        val titleNorm = normalizeMixed(titleBoostText)

        var totalWeight = 0f
        var tokenHits = 0f
        var titleHits = 0f
        for (qt in queryTokens) {
            val w = tokenWeights[qt] ?: 1.0f
            totalWeight += w
            when {
                qt in docTokens -> tokenHits += 1.0f * w
                docNorm.contains(qt) -> tokenHits += 0.80f * w
                qt.length >= 4 && docTokens.any { it.startsWith(qt.take(4)) || qt.startsWith(it.take(4)) } -> tokenHits += 0.52f * w
            }
            if (titleNorm.contains(qt)) {
                titleHits += 1.0f * w
            }
        }
        val denom = totalWeight.coerceAtLeast(1f)
        val tokenScore = (tokenHits / denom).coerceAtMost(1f)
        val titleScore = (titleHits / denom).coerceAtMost(1f)

        val docTrigrams = buildTrigrams(docNorm.take(700))
        val trigramScore = if (queryTrigrams.isEmpty() || docTrigrams.isEmpty()) {
            0f
        } else {
            val overlap = queryTrigrams.count { it in docTrigrams }
            overlap.toFloat() / min(queryTrigrams.size, docTrigrams.size).coerceAtLeast(1)
        }

        return (0.48f * tokenScore) + (0.34f * titleScore) + (0.18f * trigramScore)
    }

    private fun extractBestExcerpt(content: String, queryTokens: List<String>): String {
        val paragraphs = content.split(Regex("\\r?\\n\\s*\\r?\\n")).map { it.trim() }.filter { it.isNotBlank() }
        if (paragraphs.isEmpty()) return content.take(400)
        val best = paragraphs.maxByOrNull { p ->
            val norm = normalizeMixed(p)
            queryTokens.count { norm.contains(it) }
        } ?: paragraphs.first()
        return best.take(550)
    }

    private fun buildTrigrams(norm: String): Set<String> {
        val compact = norm.replace(" ", "")
        if (compact.length < 3) return emptySet()
        val set = HashSet<String>(compact.length)
        for (i in 0..compact.length - 3) {
            set.add(compact.substring(i, i + 3))
        }
        return set
    }
}
