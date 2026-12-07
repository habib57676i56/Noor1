package com.example.data.remote

import com.example.domain.hadith.HadithCollection
import com.example.domain.hadith.HadithDifficulty
import com.example.domain.hadith.HadithMemorizationTrack
import com.example.domain.hadith.SahihHadithItem
import com.example.domain.hadith.SahihainHadithCatalog
import com.example.domain.model.AppLanguage
import com.example.security.NoorSecurityGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Live CDN client for complete Sahih al-Bukhari (97 Books / ~7,563 Hadiths)
 * and complete Sahih Muslim (56 Books / ~7,563 Hadiths) using the open-source
 * jsDelivr Hadith CDN with automatic GitHub raw fallback and in-memory 24-hour cache.
 */
object SahihainOnlineService {

    private const val JSDELIVR_BASE = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions"
    private const val GITHUB_FALLBACK_BASE = "https://raw.githubusercontent.com/fawazahmed0/hadith-api/1/editions"
    private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L

    private data class CachedEntry(val body: String, val storedAt: Long)

    private val memoryCache = ConcurrentHashMap<String, CachedEntry>()

    private val httpClient: OkHttpClient by lazy {
        NoorSecurityGuard.hardenOkHttpClient(
            OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
        ).build()
    }

    private fun fetchPathWithFallback(relativePath: String): String {
        val now = System.currentTimeMillis()
        val cached = memoryCache[relativePath]
        if (cached != null && now - cached.storedAt < CACHE_TTL_MS) {
            return cached.body
        }
        val urls = listOf(
            "$JSDELIVR_BASE/$relativePath",
            "$GITHUB_FALLBACK_BASE/$relativePath"
        )
        var lastError: Throwable? = null
        for (url in urls) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("User-Agent", "NOOR-Islamic-App/4.2 (Android)")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("HTTP ${resp.code} for $url")
                    }
                    val body = resp.body?.string() ?: throw IOException("Empty body for $url")
                    memoryCache[relativePath] = CachedEntry(body, now)
                    return body
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IOException("Unable to load $relativePath")
    }

    /**
     * Fetches a full book (section) of Sahih al-Bukhari or Sahih Muslim in Arabic,
     * paired with English or Russian translation when the user's UI language is non-Arabic.
     */
    suspend fun fetchBookHadiths(
        collection: HadithCollection,
        bookNumber: Int,
        lang: AppLanguage
    ): Result<List<SahihHadithItem>> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val arDeferred = async {
                    fetchPathWithFallback("${collection.apiEditionAr}/sections/$bookNumber.min.json")
                }
                val transEdition = when (lang) {
                    AppLanguage.ARABIC -> null
                    AppLanguage.RUSSIAN -> collection.apiEditionRu
                    AppLanguage.ENGLISH, AppLanguage.UZBEK -> collection.apiEditionEn
                }
                val transDeferred = if (transEdition != null) {
                    async {
                        runCatching {
                            fetchPathWithFallback("$transEdition/sections/$bookNumber.min.json")
                        }.getOrNull()
                    }
                } else {
                    null
                }

                val arJson = arDeferred.await()
                val transJson = transDeferred?.await()
                val bookMeta = SahihainHadithCatalog.booksFor(collection).firstOrNull { it.number == bookNumber }
                parseSectionJson(
                    collection = collection,
                    bookNumber = bookNumber,
                    defaultBookTitleAr = bookMeta?.nameAr ?: "كتاب رقم $bookNumber",
                    arJson = arJson,
                    transJson = transJson,
                    lang = lang
                )
            }
        }
    }

    /**
     * Fetches any individual Hadith by exact number (1..7563) from Sahih al-Bukhari or Sahih Muslim.
     */
    suspend fun fetchHadithByNumber(
        collection: HadithCollection,
        hadithNumber: Int,
        lang: AppLanguage
    ): Result<SahihHadithItem> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val arDeferred = async {
                    fetchPathWithFallback("${collection.apiEditionAr}/$hadithNumber.min.json")
                }
                val transEdition = when (lang) {
                    AppLanguage.ARABIC -> null
                    AppLanguage.RUSSIAN -> collection.apiEditionRu
                    AppLanguage.ENGLISH, AppLanguage.UZBEK -> collection.apiEditionEn
                }
                val transDeferred = if (transEdition != null) {
                    async {
                        runCatching {
                            fetchPathWithFallback("$transEdition/$hadithNumber.min.json")
                        }.getOrNull()
                    }
                } else {
                    null
                }

                val arJson = arDeferred.await()
                val transJson = transDeferred?.await()
                parseSingleHadithJson(collection, hadithNumber, arJson, transJson, lang)
            }
        }
    }

    internal fun parseSectionJson(
        collection: HadithCollection,
        bookNumber: Int,
        defaultBookTitleAr: String,
        arJson: String,
        transJson: String? = null,
        lang: AppLanguage = AppLanguage.ARABIC
    ): List<SahihHadithItem> {
        val arRoot = JSONObject(arJson)
        val metadata = arRoot.optJSONObject("metadata")
        val sectionMap = metadata?.optJSONObject("section")
        val resolvedBookTitle = sectionMap?.optString(bookNumber.toString(), "")
            ?.takeIf { it.isNotBlank() }
            ?: defaultBookTitleAr

        val transByNum = mutableMapOf<Int, String>()
        if (!transJson.isNullOrBlank()) {
            runCatching {
                val tArr = JSONObject(transJson).optJSONArray("hadiths")
                if (tArr != null) {
                    for (i in 0 until tArr.length()) {
                        val obj = tArr.optJSONObject(i) ?: continue
                        val num = obj.optInt("hadithnumber", -1)
                        val text = obj.optString("text", "").trim()
                        if (num > 0 && text.isNotBlank()) {
                            transByNum[num] = text
                        }
                    }
                }
            }
        }

        val hadithsArr = arRoot.optJSONArray("hadiths") ?: return emptyList()
        val result = mutableListOf<SahihHadithItem>()
        for (i in 0 until hadithsArr.length()) {
            val obj = hadithsArr.optJSONObject(i) ?: continue
            val text = obj.optString("text", "").trim()
            if (text.isBlank()) continue
            val number = obj.optInt("hadithnumber", i + 1)
            val trans = transByNum[number].orEmpty()
            val wordCount = text.split(Regex("\\s+")).size
            val diff = when {
                wordCount <= 22 -> HadithDifficulty.EASY
                wordCount <= 48 -> HadithDifficulty.MEDIUM
                else -> HadithDifficulty.ADVANCED
            }
            val shortTitle = text.split(Regex("[،:.؟!]")).firstOrNull()?.trim()?.take(68)
                ?.ifBlank { "${collection.nameAr} · حديث $number" }
                ?: "${collection.nameAr} · حديث $number"
            result += SahihHadithItem(
                id = "${collection.key}_$number",
                collection = collection,
                hadithNumber = number,
                bookNumber = bookNumber,
                bookTitleAr = resolvedBookTitle,
                titleAr = shortTitle,
                titleEn = "${collection.nameEn} #$number",
                arabicText = text,
                translationEn = if (lang == AppLanguage.RUSSIAN) "" else trans,
                translationRu = if (lang == AppLanguage.RUSSIAN) trans else "",
                gradeAr = "صحيح · ${collection.nameAr}",
                gradeEn = "Sahih · ${collection.nameEn}",
                track = guessTrackForBook(bookNumber),
                difficulty = diff
            )
        }
        return result
    }

    internal fun parseSingleHadithJson(
        collection: HadithCollection,
        hadithNumber: Int,
        arJson: String,
        transJson: String? = null,
        lang: AppLanguage = AppLanguage.ARABIC
    ): SahihHadithItem {
        val list = parseSectionJson(
            collection = collection,
            bookNumber = 0,
            defaultBookTitleAr = collection.nameAr,
            arJson = arJson,
            transJson = transJson,
            lang = lang
        )
        return list.firstOrNull()
            ?: throw IOException("Hadith #$hadithNumber not found in ${collection.nameEn}")
    }

    private fun guessTrackForBook(bookNumber: Int): HadithMemorizationTrack = when (bookNumber) {
        1, 2, 46, 97 -> HadithMemorizationTrack.FAITH
        3, 47, 65, 66 -> HadithMemorizationTrack.KNOWLEDGE
        4, 8, 9, 10, 11, 12, 13, 15, 19, 24, 25, 30, 48, 49, 80 -> HadithMemorizationTrack.WORSHIP
        else -> HadithMemorizationTrack.CHARACTER
    }
}
