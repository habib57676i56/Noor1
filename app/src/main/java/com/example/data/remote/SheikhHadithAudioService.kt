package com.example.data.remote

import android.content.Context
import com.example.domain.hadith.HadithCollection
import com.example.domain.hadith.SahihHadithItem
import com.example.security.NoorSecurityGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Verified human Sheikh / Scholar audio libraries hosted on Internet Archive (100% real human voice,
 * zero AI / zero robotic TTS).
 */
enum class SheikhHadithReciter(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val roleAr: String,
    val roleEn: String,
    val archiveIdentifier: String
) {
    NAWAWI_PER_HADITH(
        id = "nawawi_sheikh",
        nameAr = "الشيخ قارئ متن الأربعين النووية",
        nameEn = "Sheikh Matn Al-Arba'in (Per-Hadith)",
        roleAr = "قراءة بشرية فصيحة مقسّمة حديثاً بحديث",
        roleEn = "Clear human Arabic reading per Hadith",
        archiveIdentifier = "nawawi_Book-audio-mp3"
    ),
    SHEIKH_ALQASIM(
        id = "sheikh_alqasim",
        nameAr = "الشيخ د. عبد المحسن القاسم",
        nameEn = "Sheikh Dr. Abdul-Muhsin al-Qasim",
        roleAr = "إمام وخطيب المسجد النبوي — قراءة متون الحديث",
        roleEn = "Imam of Masjid an-Nabawi — Hadith Mutun",
        archiveIdentifier = "Mottoon_Talib_Elm"
    ),
    SAHIH_BUKHARI_AUDIO(
        id = "bukhari_sheikh",
        nameAr = "قارئ صحيح البخاري المسموع",
        nameEn = "Sahih al-Bukhari Human Audio",
        roleAr = "قراءة بشرية واضحة لكتب صحيح البخاري",
        roleEn = "Human Sheikh recitation of Sahih al-Bukhari",
        archiveIdentifier = "Bokharee_up_by_ayoub-islam"
    ),
    SAHIH_MUSLIM_AUDIO(
        id = "muslim_sheikh",
        nameAr = "قارئ صحيح مسلم المسموع",
        nameEn = "Sahih Muslim Human Audio",
        roleAr = "قراءة بشرية واضحة لكتب صحيح مسلم",
        roleEn = "Human Sheikh recitation of Sahih Muslim",
        archiveIdentifier = "saheh-muslim-mp3"
    ),
    SHEIKH_AL_DURAIHIM(
        id = "sheikh_duraihim",
        nameAr = "الشيخ حمد الدريهم",
        nameEn = "Sheikh Hamad al-Duraihim",
        roleAr = "قراءة صوتية فصيحة لرياض الصالحين",
        roleEn = "Clear human reading of Riyad as-Salihin",
        archiveIdentifier = "Riad_Alsalheen__AlDuraihim"
    )
}

data class SheikhAudioTrack(
    val reciter: SheikhHadithReciter,
    val fileName: String,
    val displayTitleAr: String,
    val streamUrl: String,
    val isExactHadithMatch: Boolean
)

/**
 * Resolves verified human Sheikh MP3 audio tracks directly from Internet Archive's official
 * JSON metadata API (`https://archive.org/metadata/<id>`) and caches MP3 files locally for smooth
 * offline-friendly repetition without robotic TTS.
 */
object SheikhHadithAudioService {

    private val archiveFilesCache = ConcurrentHashMap<String, List<String>>()
    private const val TIMEOUT_MS = 12_000

    /**
     * Exact mapping from our curated Sahihain Hadith IDs to their corresponding Hadith number in
     * Al-Arba'in An-Nawawiyyah (for 1-to-1 single-hadith human Sheikh recitation).
     */
    private val sahihainToNawawiNumber: Map<String, Int> = mapOf(
        "bukhari_1" to 1,     // إنما الأعمال بالنيات
        "bukhari_8" to 3,     // بني الإسلام على خمس
        "muslim_55" to 7,     // الدين النصيحة
        "bukhari_13" to 13,   // لا يؤمن أحدكم حتى يحب لأخيه
        "bukhari_6018" to 15, // من كان يؤمن بالله واليوم الآخر فليقل خيراً
        "bukhari_6116" to 16, // لا تغضب
        "muslim_223" to 23,   // الطهور شطر الإيمان
        "muslim_2699" to 36   // من سلك طريقاً يلتمس فيه علماً
    )

    fun nawawiNumberFor(hadith: SahihHadithItem): Int? = sahihainToNawawiNumber[hadith.id]

    /**
     * Picks the best human Sheikh library automatically for any Hadith:
     * - If it matches a 1-to-1 Nawawi single-hadith recording -> NAWAWI_PER_HADITH
     * - Else if it's from Sahih al-Bukhari -> SAHIH_BUKHARI_AUDIO
     * - Else -> SAHIH_MUSLIM_AUDIO
     */
    fun recommendedReciterFor(hadith: SahihHadithItem): SheikhHadithReciter {
        if (nawawiNumberFor(hadith) != null) return SheikhHadithReciter.NAWAWI_PER_HADITH
        return when (hadith.collection) {
            HadithCollection.BUKHARI -> SheikhHadithReciter.SAHIH_BUKHARI_AUDIO
            HadithCollection.MUSLIM -> SheikhHadithReciter.SAHIH_MUSLIM_AUDIO
        }
    }

    /**
     * Pure deterministic parser for Internet Archive metadata JSON (`files` array -> sorted `.mp3` list).
     */
    fun parseMp3FilesFromArchiveMetadata(jsonText: String): List<String> {
        if (jsonText.isBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(jsonText)
            val files = root.optJSONArray("files") ?: return emptyList()
            val mp3s = mutableListOf<String>()
            for (i in 0 until files.length()) {
                val obj = files.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.endsWith(".mp3", ignoreCase = true) && !name.contains("_64kb", ignoreCase = true)) {
                    mp3s += name
                }
            }
            if (mp3s.isEmpty()) {
                // Fallback to any mp3 if only 64kb variants exist
                for (i in 0 until files.length()) {
                    val obj = files.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.endsWith(".mp3", ignoreCase = true)) {
                        mp3s += name
                    }
                }
            }
            mp3s.distinct().sortedWith(naturalFileComparator)
        }.getOrDefault(emptyList())
    }

    /**
     * Selects the closest matching MP3 track for a given Hadith & Sheikh reciter from the archive's real file list.
     */
    fun selectBestTrack(
        hadith: SahihHadithItem,
        reciter: SheikhHadithReciter,
        availableMp3Files: List<String>
    ): SheikhAudioTrack? {
        if (availableMp3Files.isEmpty()) return null

        val nawawiNum = nawawiNumberFor(hadith)
        var exactMatch = false

        val chosenFile: String = when (reciter) {
            SheikhHadithReciter.NAWAWI_PER_HADITH -> {
                if (nawawiNum != null) {
                    val padded2 = nawawiNum.toString().padStart(2, '0')
                    val padded3 = nawawiNum.toString().padStart(3, '0')
                    val byNumber = availableMp3Files.firstOrNull { f ->
                        val base = f.substringAfterLast('/').substringBeforeLast('.')
                        Regex("(^|[^0-9])(0*$nawawiNum|$padded2|$padded3)([^0-9]|$)").containsMatchIn(base)
                    }
                    if (byNumber != null) {
                        exactMatch = true
                        byNumber
                    } else {
                        availableMp3Files.getOrElse((nawawiNum - 1).coerceIn(0, availableMp3Files.lastIndex)) {
                            availableMp3Files.first()
                        }
                    }
                } else {
                    matchByArabicBookOrIndex(hadith, availableMp3Files)
                }
            }

            SheikhHadithReciter.SHEIKH_ALQASIM -> {
                val nawawiTrack = availableMp3Files.firstOrNull { f ->
                    f.contains("النووية") || f.contains("الأربع") || f.contains("الاربع") ||
                        f.contains("nawawi", ignoreCase = true) || f.contains("arba", ignoreCase = true)
                }
                if (nawawiTrack != null) {
                    exactMatch = nawawiNum != null
                    nawawiTrack
                } else {
                    availableMp3Files.first()
                }
            }

            SheikhHadithReciter.SAHIH_BUKHARI_AUDIO,
            SheikhHadithReciter.SAHIH_MUSLIM_AUDIO,
            SheikhHadithReciter.SHEIKH_AL_DURAIHIM -> {
                matchByArabicBookOrIndex(hadith, availableMp3Files)
            }
        }

        val cleanTitle = chosenFile
            .substringAfterLast('/')
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()

        return SheikhAudioTrack(
            reciter = reciter,
            fileName = chosenFile,
            displayTitleAr = cleanTitle.ifBlank { reciter.nameAr },
            streamUrl = buildArchiveDownloadUrl(reciter.archiveIdentifier, chosenFile),
            isExactHadithMatch = exactMatch
        )
    }

    private fun matchByArabicBookOrIndex(hadith: SahihHadithItem, files: List<String>): String {
        val keywords = buildList {
            val cleanBook = hadith.bookTitleAr
                .replace("كتاب", "")
                .replace("أ", "ا")
                .replace("إ", "ا")
                .trim()
            cleanBook.split(Regex("\\s+")).filter { it.length >= 3 }.forEach { add(it) }
            val cleanTitle = hadith.titleAr
                .replace("أ", "ا")
                .replace("إ", "ا")
                .trim()
            cleanTitle.split(Regex("\\s+")).filter { it.length >= 4 }.forEach { add(it) }
        }

        if (keywords.isNotEmpty()) {
            val byKeyword = files.firstOrNull { file ->
                val normFile = file.replace("أ", "ا").replace("إ", "ا")
                keywords.any { kw -> normFile.contains(kw, ignoreCase = true) }
            }
            if (byKeyword != null) return byKeyword
        }

        if (hadith.bookNumber > 0) {
            val idx = (hadith.bookNumber - 1).coerceIn(0, files.lastIndex)
            return files[idx]
        }
        return files.first()
    }

    fun buildArchiveDownloadUrl(archiveIdentifier: String, fileName: String): String {
        val encodedPath = fileName.split("/").joinToString("/") { segment ->
            URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }
        return "https://archive.org/download/$archiveIdentifier/$encodedPath"
    }

    suspend fun resolveHumanSheikhTrack(
        context: Context,
        hadith: SahihHadithItem,
        reciter: SheikhHadithReciter
    ): Result<SheikhAudioTrack> = withContext(Dispatchers.IO) {
        runCatching {
            val files = fetchArchiveMp3List(context, reciter.archiveIdentifier)
            selectBestTrack(hadith, reciter, files)
                ?: error("No human MP3 tracks found for ${reciter.archiveIdentifier}")
        }
    }

    /**
     * Resolves a locally cached MP3 file if previously downloaded, otherwise downloads & caches it
     * for instant glitch-free playback and Repeat 3x looping.
     */
    suspend fun getOrDownloadLocalAudio(
        context: Context,
        track: SheikhAudioTrack
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "sheikh_hadith_audio").apply { mkdirs() }
            val safeKey = "${track.reciter.id}_${track.fileName.hashCode().toUInt()}.mp3"
            val target = File(dir, safeKey)
            if (target.exists() && target.length() > 8_192L) {
                return@runCatching target
            }
            val tmp = File(dir, "$safeKey.tmp")
            if (!NoorSecurityGuard.isStrictHttpsUrl(track.streamUrl)) {
                error("Blocked non-HTTPS audio stream URL")
            }
            val conn = (URL(track.streamUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = 25_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "NOOR-Islamic-App/4.2.17")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Audio HTTP $code")
                }
                conn.inputStream.use { input ->
                    tmp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (tmp.length() < 4_096L) {
                    tmp.delete()
                    error("Downloaded audio too small")
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                target
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun fetchArchiveMp3List(context: Context, archiveIdentifier: String): List<String> {
        archiveFilesCache[archiveIdentifier]?.let { if (it.isNotEmpty()) return it }

        val cacheDir = File(context.cacheDir, "sheikh_archive_meta").apply { mkdirs() }
        val metaFile = File(cacheDir, "$archiveIdentifier.json")

        // Use cached archive metadata if under 7 days old
        if (metaFile.exists() && (System.currentTimeMillis() - metaFile.lastModified()) < 7L * 24L * 3600_000L) {
            val cached = parseMp3FilesFromArchiveMetadata(runCatching { metaFile.readText() }.getOrDefault(""))
            if (cached.isNotEmpty()) {
                archiveFilesCache[archiveIdentifier] = cached
                return cached
            }
        }

        val url = URL("https://archive.org/metadata/$archiveIdentifier")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", "NOOR-Islamic-App/4.2.17")
            setRequestProperty("Accept", "application/json")
        }
        val body = try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                ""
            }
        } finally {
            conn.disconnect()
        }

        val parsed = parseMp3FilesFromArchiveMetadata(body)
        if (parsed.isNotEmpty()) {
            archiveFilesCache[archiveIdentifier] = parsed
            runCatching { metaFile.writeText(body) }
            return parsed
        }

        // Last resort: fall back to stale disk cache if offline
        if (metaFile.exists()) {
            val stale = parseMp3FilesFromArchiveMetadata(runCatching { metaFile.readText() }.getOrDefault(""))
            if (stale.isNotEmpty()) {
                archiveFilesCache[archiveIdentifier] = stale
                return stale
            }
        }
        return emptyList()
    }

    private val naturalFileComparator = Comparator<String> { a, b ->
        val numA = Regex("(\\d+)").find(a.substringAfterLast('/'))?.groupValues?.get(1)?.toIntOrNull()
        val numB = Regex("(\\d+)").find(b.substringAfterLast('/'))?.groupValues?.get(1)?.toIntOrNull()
        when {
            numA != null && numB != null && numA != numB -> numA.compareTo(numB)
            else -> a.compareTo(b, ignoreCase = true)
        }
    }
}
