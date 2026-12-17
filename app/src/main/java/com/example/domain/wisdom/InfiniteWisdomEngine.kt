package com.example.domain.wisdom

import android.content.Context
import com.example.data.local.catalog.AdhkarCatalog
import com.example.data.local.catalog.DailyAyahItem
import com.example.data.local.catalog.DailyNoorCalligraphyCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.data.remote.AyahMultiTafsirBundle
import com.example.data.remote.NoorLiveOnlineService
import com.example.data.remote.SahihainOnlineService
import com.example.domain.hadith.HadithCollection
import com.example.domain.hadith.SahihHadithItem
import com.example.domain.hadith.SahihainHadithCatalog
import com.example.domain.model.AppLanguage
import com.example.domain.model.AuthenticHadith
import com.example.domain.model.QuranVerse
import com.example.domain.quran.QuranMiraclesAndParablesEngine
import com.example.domain.quran.QuranicSoulRemedyEngine
import com.example.security.NoorEncryptedPrefs
import org.json.JSONObject
import kotlin.random.Random

data class DailyWisdomSnapshot<T>(
    val item: T,
    val isLiveOnline: Boolean,
    val seenCount: Int,
    val poolSize: Int
)

/**
 * Infinite / non-repeating Daily Ayah & Authentic Hadith Engine:
 * - Online: Streams unseen verses across all 6,236 Quranic Ayahs (AlQuran.cloud) and unseen
 *   Hadiths across 10,595+ Sahih al-Bukhari & Sahih Muslim records (jsDelivr Hadith CDN).
 * - Offline: Combines verified local catalogs + Room-cached Quran verses into a large
 *   deduplicated pool and guarantees 0 consecutive/cycle repeats using persistent history.
 */
object InfiniteWisdomEngine {

    const val TOTAL_QURAN_VERSES = 6236
    const val TOTAL_BUKHARI_HADITHS = 7563
    const val TOTAL_MUSLIM_HADITHS = 3032
    const val TOTAL_ONLINE_HADITH_POOL = TOTAL_BUKHARI_HADITHS + TOTAL_MUSLIM_HADITHS

    private const val PREF_FILE = "noor_infinite_wisdom_prefs"
    private const val KEY_AYAH_DATE = "ayah_date"
    private const val KEY_AYAH_JSON = "ayah_json"
    private const val KEY_AYAH_ONLINE = "ayah_online"
    private const val KEY_SEEN_OFFLINE_AYAHS = "seen_offline_ayahs"
    private const val KEY_SEEN_ONLINE_AYAHS = "seen_online_ayahs"
    private const val KEY_RECENT_AYAHS = "recent_ayahs"

    private const val KEY_HADITH_DATE = "hadith_date"
    private const val KEY_HADITH_JSON = "hadith_json"
    private const val KEY_HADITH_ONLINE = "hadith_online"
    private const val KEY_SEEN_OFFLINE_HADITHS = "seen_offline_hadiths"
    private const val KEY_SEEN_ONLINE_HADITHS = "seen_online_hadiths"
    private const val KEY_RECENT_HADITHS = "recent_hadiths"
    private const val KEY_HADITH_COLLECTION_TOGGLE = "hadith_collection_toggle"

    private const val RECENT_EXCLUSION_WINDOW = 15

    fun openPrefs(context: Context): NoorEncryptedPrefs =
        NoorEncryptedPrefs.open(context, PREF_FILE)

    private val extraOfflineAyahs: List<DailyAyahItem> = listOf(
        DailyAyahItem(1, 2, "الفاتحة", "Al-Fatihah", "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "All praise is due to Allah, Lord of the worlds."),
        DailyAyahItem(2, 255, "البقرة", "Al-Baqarah", "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ", "Allah — there is no deity except Him, the Ever-Living, the Sustainer of all existence."),
        DailyAyahItem(2, 201, "البقرة", "Al-Baqarah", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "Our Lord, give us in this world good and in the Hereafter good and protect us from the punishment of the Fire."),
        DailyAyahItem(3, 8, "آل عمران", "Aal-E-Imran", "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ الْوَهَّابُ", "Our Lord, let not our hearts deviate after You have guided us and grant us from Yourself mercy."),
        DailyAyahItem(3, 159, "آل عمران", "Aal-E-Imran", "فَإِذَا عَزَمْتَ فَتَوَكَّلْ عَلَى اللَّهِ ۚ إِنَّ اللَّهَ يُحِبُّ الْمُتَوَكِّلِينَ", "And when you have decided, then rely upon Allah. Indeed, Allah loves those who rely upon Him."),
        DailyAyahItem(3, 173, "آل عمران", "Aal-E-Imran", "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ", "Sufficient for us is Allah, and He is the best Disposer of affairs."),
        DailyAyahItem(7, 156, "الأعراف", "Al-A'raf", "وَرَحْمَتِي وَسِعَتْ كُلَّ شَيْءٍ", "My mercy encompasses all things."),
        DailyAyahItem(9, 51, "التوبة", "At-Tawbah", "قُل لَّن يُصِيبَنَا إِلَّا مَا كَتَبَ اللَّهُ لَنَا هُوَ مَوْلَانَا ۚ وَعَلَى اللَّهِ فَلْيَتَوَكَّلِ الْمُؤْمِنُونَ", "Say: Never will we be struck except by what Allah has decreed for us; He is our protector."),
        DailyAyahItem(10, 62, "يونس", "Yunus", "أَلَا إِنَّ أَوْلِيَاءَ اللَّهِ لَا خَوْفٌ عَلَيْهِمْ وَلَا هُمْ يَحْزَنُونَ", "Unquestionably, for the allies of Allah there will be no fear concerning them, nor will they grieve."),
        DailyAyahItem(11, 88, "هود", "Hud", "وَمَا تَوْفِيقِي إِلَّا بِاللَّهِ ۚ عَلَيْهِ تَوَكَّلْتُ وَإِلَيْهِ أُنِيبُ", "And my success is not but through Allah. Upon Him I have relied, and to Him I return."),
        DailyAyahItem(16, 97, "النحل", "An-Nahl", "مَنْ عَمِلَ صَالِحًا مِّن ذَكَرٍ أَوْ أُنثَىٰ وَهُوَ مُؤْمِنٌ فَلَنُحْيِيَنَّهُ حَيَاةً طَيِّبَةً", "Whoever does righteousness while a believer — We will surely cause him to live a good life."),
        DailyAyahItem(17, 9, "الإسراء", "Al-Isra", "إِنَّ هَٰذَا الْقُرْآنَ يَهْدِي لِلَّتِي هِيَ أَقْوَمُ", "Indeed, this Quran guides to that which is most suitable."),
        DailyAyahItem(18, 10, "الكهف", "Al-Kahf", "رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا", "Our Lord, grant us from Yourself mercy and prepare for us from our affair right guidance."),
        DailyAyahItem(20, 114, "طه", "Ta-Ha", "وَقُل رَّبِّ زِدْنِي عِلْمًا", "And say: My Lord, increase me in knowledge."),
        DailyAyahItem(21, 87, "الأنبياء", "Al-Anbiya", "لَّا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ", "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers."),
        DailyAyahItem(23, 1, "المؤمنون", "Al-Mu'minun", "قَدْ أَفْلَحَ الْمُؤْمِنُونَ ۝ الَّذِينَ هُمْ فِي صَلَاتِهِمْ خَاشِعُونَ", "Certainly will the believers have succeeded: those who are during their prayer humbly submissive."),
        DailyAyahItem(25, 74, "الفرقان", "Al-Furqan", "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا", "Our Lord, grant us from among our spouses and offspring comfort to our eyes and make us an example for the righteous."),
        DailyAyahItem(29, 69, "العنكبوت", "Al-Ankabut", "وَالَّذِينَ جَاهَدُوا فِينَا لَنَهْدِيَنَّهُمْ سُبُلَنَا ۚ وَإِنَّ اللَّهَ لَمَعَ الْمُحْسِنِينَ", "And those who strive for Us — We will surely guide them to Our ways."),
        DailyAyahItem(33, 56, "الأحزاب", "Al-Ahzab", "إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ ۚ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا", "Indeed, Allah confers blessing upon the Prophet, and His angels ask Him to do so. O you who have believed, ask Allah to bless him."),
        DailyAyahItem(40, 60, "غافر", "Ghafir", "وَقَالَ رَبُّكُمُ ادْعُونِي أَسْتَجِبْ لَكُمْ", "And your Lord says: Call upon Me; I will respond to you."),
        DailyAyahItem(42, 30, "الشورى", "Ash-Shura", "وَمَا أَصَابَكُم مِّن مُّصِيبَةٍ فَبِمَا كَسَبَتْ أَيْدِيكُمْ وَيَعْفُو عَن كَثِيرٍ", "And whatever strikes you of disaster — it is for what your hands have earned; but He pardons much."),
        DailyAyahItem(49, 13, "الحجرات", "Al-Hujurat", "إِنَّ أَكْرَمَكُمْ عِندَ اللَّهِ أَتْقَاكُمْ", "Indeed, the most noble of you in the sight of Allah is the most righteous of you."),
        DailyAyahItem(50, 16, "ق", "Qaf", "وَنَحْنُ أَقْرَبُ إِلَيْهِ مِنْ حَبْلِ الْوَرِيدِ", "And We are closer to him than his jugular vein."),
        DailyAyahItem(55, 60, "الرحمن", "Ar-Rahman", "هَلْ جَزَاءُ الْإِحْسَانِ إِلَّا الْإِحْسَانُ", "Is the reward for good anything but good?"),
        DailyAyahItem(57, 4, "الحديد", "Al-Hadid", "وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ", "And He is with you wherever you are."),
        DailyAyahItem(59, 18, "الحشر", "Al-Hashr", "يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ وَلْتَنظُرْ نَفْسٌ مَّا قَدَّمَتْ لِغَدٍ", "O you who have believed, fear Allah. And let every soul look to what it has put forth for tomorrow."),
        DailyAyahItem(64, 11, "التغابن", "At-Taghabun", "وَمَن يُؤْمِن بِاللَّهِ يَهْدِ قَلْبَهُ", "And whoever believes in Allah — He will guide his heart."),
        DailyAyahItem(87, 14, "الأعلى", "Al-A'la", "قَدْ أَفْلَحَ مَن تَزَكَّىٰ ۝ وَذَكَرَ اسْمَ رَبِّهِ فَصَلَّىٰ", "He has certainly succeeded who purifies himself, and mentions the name of his Lord and prays."),
        DailyAyahItem(93, 5, "الضحى", "Ad-Duhaa", "وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ", "And your Lord is going to give you, and you will be satisfied."),
        DailyAyahItem(103, 1, "العصر", "Al-Asr", "وَالْعَصْرِ ۝ إِنَّ الْإِنسَانَ لَفِي خُسْرٍ ۝ إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ", "By time, indeed mankind is in loss, except for those who have believed and done righteous deeds.")
    )

    fun buildOfflineAyahPool(cachedVerses: List<QuranVerse> = emptyList()): List<DailyAyahItem> {
        val map = LinkedHashMap<String, DailyAyahItem>()
        for (item in AdhkarCatalog.dailyAyahs) {
            map[item.key] = item
        }
        for (item in extraOfflineAyahs) {
            map.putIfAbsent(item.key, item)
        }
        for (rx in QuranicSoulRemedyEngine.prescriptions) {
            val k = "${rx.surahNumber}:${rx.ayahNumber}"
            val meta = SurahCatalog.findSurah(rx.surahNumber)
            map.putIfAbsent(
                k,
                DailyAyahItem(
                    surahNumber = rx.surahNumber,
                    ayahNumber = rx.ayahNumber,
                    surahNameAr = meta.nameAr,
                    surahNameEn = meta.nameEn,
                    textAr = rx.ayahTextAr,
                    meaningEn = rx.ayahReflectionEn,
                    meaningUz = rx.ayahReflectionUz,
                    tafsirAr = rx.ayahReflectionAr,
                    globalAyahNumber = rx.globalAyahNumber
                )
            )
        }
        for (sign in QuranMiraclesAndParablesEngine.cosmicSigns) {
            val k = "${sign.surahNumber}:${sign.ayahNumber}"
            val meta = SurahCatalog.findSurah(sign.surahNumber)
            map.putIfAbsent(
                k,
                DailyAyahItem(
                    surahNumber = sign.surahNumber,
                    ayahNumber = sign.ayahNumber,
                    surahNameAr = meta.nameAr,
                    surahNameEn = meta.nameEn,
                    textAr = sign.ayahTextAr,
                    meaningEn = sign.reflectionEn,
                    meaningUz = sign.reflectionUz,
                    tafsirAr = sign.reflectionAr,
                    globalAyahNumber = sign.globalAyahNumber
                )
            )
        }
        for (v in cachedVerses) {
            val k = "${v.surahNumber}:${v.numberInSurah}"
            val meta = SurahCatalog.findSurah(v.surahNumber)
            map.putIfAbsent(
                k,
                DailyAyahItem(
                    surahNumber = v.surahNumber,
                    ayahNumber = v.numberInSurah,
                    surahNameAr = meta.nameAr,
                    surahNameEn = meta.nameEn,
                    textAr = v.textUthmani,
                    meaningEn = v.translationEn,
                    tafsirAr = v.tafsirAr,
                    globalAyahNumber = v.globalNumber
                )
            )
        }
        return map.values.toList()
    }

    fun buildOfflineHadithPool(): List<AuthenticHadith> {
        val out = LinkedHashMap<String, AuthenticHadith>()
        for (h in AdhkarCatalog.dailyHadiths) {
            out[h.id] = h
        }
        val existingTexts = out.values.map { normalizeShortSignature(it.textAr) }.toMutableSet()
        for (s in SahihainHadithCatalog.curatedMemorizationHadiths) {
            val sig = normalizeShortSignature(s.arabicText)
            if (existingTexts.add(sig)) {
                out[s.id] = s.toAuthenticHadith()
            }
        }
        for (w in DailyNoorCalligraphyCatalog.items) {
            if (w.id.startsWith("hadith_")) {
                val sig = normalizeShortSignature(w.arabicText)
                if (existingTexts.add(sig)) {
                    out[w.id] = AuthenticHadith(
                        id = w.id,
                        textAr = w.arabicText,
                        textEn = w.englishText,
                        narratorAr = "رواية صحيحة موثّقة",
                        narratorEn = "Verified Authentic Narration",
                        sourceAr = w.sourceAr,
                        sourceEn = w.sourceEn,
                        gradingAr = "صحيح",
                        gradingEn = "Sahih"
                    )
                }
            }
        }
        return out.values.toList()
    }

    private fun normalizeShortSignature(text: String): String =
        text.replace(Regex("[\\s«»\"'،.؛:؟!\\u064B-\\u065F]"), "").take(28)

    fun SahihHadithItem.toAuthenticHadith(): AuthenticHadith = AuthenticHadith(
        id = id,
        textAr = "«${arabicText.trim()}»",
        textEn = translationEn.ifBlank { titleEn },
        narratorAr = narratorAr.ifBlank { collection.nameAr },
        narratorEn = narratorEn.ifBlank { collection.nameEn },
        sourceAr = sourceCitation(AppLanguage.ARABIC),
        sourceEn = sourceCitation(AppLanguage.ENGLISH),
        gradingAr = gradeAr.ifBlank { "صحيح" },
        gradingEn = gradeEn.ifBlank { "Sahih" }
    )

    // ---------- PERSISTENT NON-REPEATING STATE ----------

    fun loadOrInitializeDailyAyah(
        prefs: NoorEncryptedPrefs,
        todayDateKey: String,
        cachedVerses: List<QuranVerse> = emptyList()
    ): Pair<DailyWisdomSnapshot<DailyAyahItem>, Boolean> {
        val savedDate = prefs.getString(KEY_AYAH_DATE, "")
        val savedJson = prefs.getString(KEY_AYAH_JSON, null)
        if (savedDate == todayDateKey && !savedJson.isNullOrBlank()) {
            deserializeAyah(savedJson)?.let { item ->
                val isOnline = prefs.getBoolean(KEY_AYAH_ONLINE, false)
                val seenCount = readCsvSet(prefs, if (isOnline) KEY_SEEN_ONLINE_AYAHS else KEY_SEEN_OFFLINE_AYAHS).size
                val poolSize = if (isOnline) TOTAL_QURAN_VERSES else buildOfflineAyahPool(cachedVerses).size
                return DailyWisdomSnapshot(item, isOnline, seenCount, poolSize) to false
            }
        }
        return advanceAyahOffline(prefs, todayDateKey, cachedVerses) to true
    }

    fun advanceAyahOffline(
        prefs: NoorEncryptedPrefs,
        todayDateKey: String,
        cachedVerses: List<QuranVerse> = emptyList(),
        random: Random = Random.Default
    ): DailyWisdomSnapshot<DailyAyahItem> {
        val pool = buildOfflineAyahPool(cachedVerses)
        val recent = readRecentList(prefs, KEY_RECENT_AYAHS)
        val seen = readCsvSet(prefs, KEY_SEEN_OFFLINE_AYAHS).toMutableSet()

        var candidates = pool.filter { it.key !in seen && it.key !in recent }
        if (candidates.isEmpty()) {
            // Reset offline cycle only after all items were seen, while excluding the recent window
            seen.clear()
            candidates = pool.filter { it.key !in recent }.ifEmpty { pool }
        }
        val chosen = candidates[random.nextInt(candidates.size)]
        seen.add(chosen.key)
        val updatedRecent = appendRecent(recent, chosen.key)

        prefs.putString(KEY_AYAH_DATE, todayDateKey)
        prefs.putString(KEY_AYAH_JSON, serializeAyah(chosen))
        prefs.putBoolean(KEY_AYAH_ONLINE, false)
        prefs.putString(KEY_SEEN_OFFLINE_AYAHS, seen.joinToString(","))
        prefs.putString(KEY_RECENT_AYAHS, updatedRecent.joinToString(","))

        return DailyWisdomSnapshot(
            item = chosen,
            isLiveOnline = false,
            seenCount = seen.size,
            poolSize = pool.size
        )
    }

    fun pickNextUnseenGlobalAyahNumber(
        prefs: NoorEncryptedPrefs,
        random: Random = Random.Default
    ): Int {
        val seenOnline = readCsvSet(prefs, KEY_SEEN_ONLINE_AYAHS)
            .mapNotNull { it.toIntOrNull() }
            .toMutableSet()
        if (seenOnline.size >= TOTAL_QURAN_VERSES - 10) {
            seenOnline.clear()
            prefs.remove(KEY_SEEN_ONLINE_AYAHS)
        }
        // Sample random candidates first for O(1) instant selection over 6,236 verses
        repeat(64) {
            val candidate = random.nextInt(1, TOTAL_QURAN_VERSES + 1)
            if (candidate !in seenOnline) return candidate
        }
        // Linear fallback with random start if almost full cycle completed
        val start = random.nextInt(1, TOTAL_QURAN_VERSES + 1)
        for (offset in 0 until TOTAL_QURAN_VERSES) {
            val candidate = ((start - 1 + offset) % TOTAL_QURAN_VERSES) + 1
            if (candidate !in seenOnline) return candidate
        }
        return start
    }

    fun saveOnlineAyah(
        prefs: NoorEncryptedPrefs,
        todayDateKey: String,
        bundle: AyahMultiTafsirBundle,
        globalAyahNumber: Int
    ): DailyWisdomSnapshot<DailyAyahItem> {
        val meta = SurahCatalog.findSurah(bundle.surahNumber)
        val item = DailyAyahItem(
            surahNumber = bundle.surahNumber,
            ayahNumber = bundle.ayahNumber,
            surahNameAr = meta.nameAr,
            surahNameEn = meta.nameEn,
            textAr = bundle.uthmaniText,
            meaningEn = bundle.englishSahih,
            meaningUz = bundle.uzbekSodik,
            meaningRu = bundle.russianKuliev,
            tafsirAr = bundle.tafsirMuyassarAr.ifBlank { bundle.tafsirJalalaynAr },
            globalAyahNumber = globalAyahNumber
        )
        val seenOnline = readCsvSet(prefs, KEY_SEEN_ONLINE_AYAHS).toMutableSet()
        seenOnline.add(globalAyahNumber.toString())
        val updatedRecent = appendRecent(readRecentList(prefs, KEY_RECENT_AYAHS), item.key)

        prefs.putString(KEY_AYAH_DATE, todayDateKey)
        prefs.putString(KEY_AYAH_JSON, serializeAyah(item))
        prefs.putBoolean(KEY_AYAH_ONLINE, true)
        prefs.putString(KEY_SEEN_ONLINE_AYAHS, seenOnline.joinToString(","))
        prefs.putString(KEY_RECENT_AYAHS, updatedRecent.joinToString(","))

        return DailyWisdomSnapshot(
            item = item,
            isLiveOnline = true,
            seenCount = seenOnline.size,
            poolSize = TOTAL_QURAN_VERSES
        )
    }

    fun loadOrInitializeDailyHadith(
        prefs: NoorEncryptedPrefs,
        todayDateKey: String
    ): Pair<DailyWisdomSnapshot<AuthenticHadith>, Boolean> {
        val savedDate = prefs.getString(KEY_HADITH_DATE, "")
        val savedJson = prefs.getString(KEY_HADITH_JSON, null)
        if (savedDate == todayDateKey && !savedJson.isNullOrBlank()) {
            deserializeHadith(savedJson)?.let { item ->
                val isOnline = prefs.getBoolean(KEY_HADITH_ONLINE, false)
                val seenCount = readCsvSet(prefs, if (isOnline) KEY_SEEN_ONLINE_HADITHS else KEY_SEEN_OFFLINE_HADITHS).size
                val poolSize = if (isOnline) TOTAL_ONLINE_HADITH_POOL else buildOfflineHadithPool().size
                return DailyWisdomSnapshot(item, isOnline, seenCount, poolSize) to false
            }
        }
        return advanceHadithOffline(prefs, todayDateKey) to true
    }

    fun advanceHadithOffline(
        prefs: NoorEncryptedPrefs,
        todayDateKey: String,
        random: Random = Random.Default
    ): DailyWisdomSnapshot<AuthenticHadith> {
        val pool = buildOfflineHadithPool()
        val recent = readRecentList(prefs, KEY_RECENT_HADITHS)
        val seen = readCsvSet(prefs, KEY_SEEN_OFFLINE_HADITHS).toMutableSet()

        var candidates = pool.filter { it.id !in seen && it.id !in recent }
        if (candidates.isEmpty()) {
            seen.clear()
            candidates = pool.filter { it.id !in recent }.ifEmpty { pool }
        }
        val chosen = candidates[random.nextInt(candidates.size)]
        seen.add(chosen.id)
        val updatedRecent = appendRecent(recent, chosen.id)

        prefs.putString(KEY_HADITH_DATE, todayDateKey)
        prefs.putString(KEY_HADITH_JSON, serializeHadith(chosen))
        prefs.putBoolean(KEY_HADITH_ONLINE, false)
        prefs.putString(KEY_SEEN_OFFLINE_HADITHS, seen.joinToString(","))
        prefs.putString(KEY_RECENT_HADITHS, updatedRecent.joinToString(","))

        return DailyWisdomSnapshot(
            item = chosen,
            isLiveOnline = false,
            seenCount = seen.size,
            poolSize = pool.size
        )
    }

    fun pickNextUnseenOnlineHadithTarget(
        prefs: NoorEncryptedPrefs,
        random: Random = Random.Default
    ): Pair<HadithCollection, Int> {
        val useMuslim = prefs.getBoolean(KEY_HADITH_COLLECTION_TOGGLE, false)
        prefs.putBoolean(KEY_HADITH_COLLECTION_TOGGLE, !useMuslim)

        val collection = if (useMuslim) HadithCollection.MUSLIM else HadithCollection.BUKHARI
        val maxNumber = if (collection == HadithCollection.MUSLIM) TOTAL_MUSLIM_HADITHS else TOTAL_BUKHARI_HADITHS
        val prefix = if (collection == HadithCollection.MUSLIM) "m_" else "b_"

        val seenOnline = readCsvSet(prefs, KEY_SEEN_ONLINE_HADITHS).toMutableSet()
        if (seenOnline.size >= TOTAL_ONLINE_HADITH_POOL - 25) {
            seenOnline.clear()
            prefs.remove(KEY_SEEN_ONLINE_HADITHS)
        }
        repeat(64) {
            val num = random.nextInt(1, maxNumber + 1)
            if ("$prefix$num" !in seenOnline) return collection to num
        }
        val start = random.nextInt(1, maxNumber + 1)
        for (offset in 0 until maxNumber) {
            val num = ((start - 1 + offset) % maxNumber) + 1
            if ("$prefix$num" !in seenOnline) return collection to num
        }
        return collection to start
    }

    fun saveOnlineHadith(
        prefs: NoorEncryptedPrefs,
        todayDateKey: String,
        collection: HadithCollection,
        hadithNumber: Int,
        hadith: AuthenticHadith
    ): DailyWisdomSnapshot<AuthenticHadith> {
        val prefix = if (collection == HadithCollection.MUSLIM) "m_" else "b_"
        val targetKey = "$prefix$hadithNumber"
        val seenOnline = readCsvSet(prefs, KEY_SEEN_ONLINE_HADITHS).toMutableSet()
        seenOnline.add(targetKey)
        val updatedRecent = appendRecent(readRecentList(prefs, KEY_RECENT_HADITHS), hadith.id)

        prefs.putString(KEY_HADITH_DATE, todayDateKey)
        prefs.putString(KEY_HADITH_JSON, serializeHadith(hadith))
        prefs.putBoolean(KEY_HADITH_ONLINE, true)
        prefs.putString(KEY_SEEN_ONLINE_HADITHS, seenOnline.joinToString(","))
        prefs.putString(KEY_RECENT_HADITHS, updatedRecent.joinToString(","))

        return DailyWisdomSnapshot(
            item = hadith,
            isLiveOnline = true,
            seenCount = seenOnline.size,
            poolSize = TOTAL_ONLINE_HADITH_POOL
        )
    }

    suspend fun fetchLiveUnseenAyah(
        prefs: NoorEncryptedPrefs,
        todayDateKey: String
    ): Result<DailyWisdomSnapshot<DailyAyahItem>> {
        val globalNumber = pickNextUnseenGlobalAyahNumber(prefs)
        val res = NoorLiveOnlineService.fetchAyahByGlobalNumber(globalNumber)
        return res.mapCatching { bundle ->
            if (bundle.uthmaniText.isBlank()) error("Empty online ayah text")
            saveOnlineAyah(prefs, todayDateKey, bundle, globalNumber)
        }
    }

    suspend fun fetchLiveUnseenHadith(
        prefs: NoorEncryptedPrefs,
        todayDateKey: String,
        lang: AppLanguage
    ): Result<DailyWisdomSnapshot<AuthenticHadith>> {
        val fetchLang = if (lang == AppLanguage.ARABIC) AppLanguage.ENGLISH else lang
        var lastErr: Throwable? = null
        repeat(3) {
            val (collection, num) = pickNextUnseenOnlineHadithTarget(prefs)
            val res = SahihainOnlineService.fetchHadithByNumber(collection, num, fetchLang)
            val item = res.getOrNull()
            if (item != null && item.arabicText.isNotBlank()) {
                return Result.success(saveOnlineHadith(prefs, todayDateKey, collection, num, item.toAuthenticHadith()))
            }
            lastErr = res.exceptionOrNull()
        }
        return Result.failure(lastErr ?: IllegalStateException("Unable to load live hadith"))
    }

    private fun readCsvSet(prefs: NoorEncryptedPrefs, key: String): Set<String> =
        prefs.getString(key, "")
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()

    private fun readRecentList(prefs: NoorEncryptedPrefs, key: String): List<String> =
        prefs.getString(key, "")
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

    private fun appendRecent(current: List<String>, newKey: String): List<String> =
        (current.filterNot { it == newKey } + newKey).takeLast(RECENT_EXCLUSION_WINDOW)

    private fun serializeAyah(item: DailyAyahItem): String = JSONObject().apply {
        put("surahNumber", item.surahNumber)
        put("ayahNumber", item.ayahNumber)
        put("surahNameAr", item.surahNameAr)
        put("surahNameEn", item.surahNameEn)
        put("textAr", item.textAr)
        put("meaningEn", item.meaningEn)
        put("meaningUz", item.meaningUz)
        put("meaningRu", item.meaningRu)
        put("tafsirAr", item.tafsirAr)
        put("globalAyahNumber", item.globalAyahNumber)
    }.toString()

    private fun deserializeAyah(raw: String): DailyAyahItem? = runCatching {
        val obj = JSONObject(raw)
        val text = obj.getString("textAr")
        if (text.isBlank()) return@runCatching null
        DailyAyahItem(
            surahNumber = obj.getInt("surahNumber"),
            ayahNumber = obj.getInt("ayahNumber"),
            surahNameAr = obj.getString("surahNameAr"),
            surahNameEn = obj.getString("surahNameEn"),
            textAr = text,
            meaningEn = obj.optString("meaningEn", ""),
            meaningUz = obj.optString("meaningUz", ""),
            meaningRu = obj.optString("meaningRu", ""),
            tafsirAr = obj.optString("tafsirAr", ""),
            globalAyahNumber = obj.optInt("globalAyahNumber", 0)
        )
    }.getOrNull()

    private fun serializeHadith(item: AuthenticHadith): String = JSONObject().apply {
        put("id", item.id)
        put("textAr", item.textAr)
        put("textEn", item.textEn)
        put("narratorAr", item.narratorAr)
        put("narratorEn", item.narratorEn)
        put("sourceAr", item.sourceAr)
        put("sourceEn", item.sourceEn)
        put("gradingAr", item.gradingAr)
        put("gradingEn", item.gradingEn)
    }.toString()

    private fun deserializeHadith(raw: String): AuthenticHadith? = runCatching {
        val obj = JSONObject(raw)
        val text = obj.getString("textAr")
        if (text.isBlank()) return@runCatching null
        AuthenticHadith(
            id = obj.getString("id"),
            textAr = text,
            textEn = obj.optString("textEn", ""),
            narratorAr = obj.optString("narratorAr", ""),
            narratorEn = obj.optString("narratorEn", ""),
            sourceAr = obj.optString("sourceAr", ""),
            sourceEn = obj.optString("sourceEn", ""),
            gradingAr = obj.optString("gradingAr", "صحيح"),
            gradingEn = obj.optString("gradingEn", "Sahih")
        )
    }.getOrNull()
}
