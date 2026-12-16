package com.example.domain.ai

import com.example.data.local.db.LocalAiKnowledgeEntity
import com.example.data.remote.LiveHadithDetail
import com.example.data.remote.QuranSearchHit
import org.json.JSONArray
import org.json.JSONObject

enum class NoorAiWorkspaceMode {
    CHAT,
    TAFSIR,
    FATWA
}

enum class NoorFatwaTopic(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    ALL("ALL", "الكل", "All"),
    WORSHIP("WORSHIP", "الصلاة والطهارة", "Prayer & Purity"),
    ZAKAT("ZAKAT", "الزكاة والفطر", "Zakat & Charity"),
    MAWARITH("MAWARITH", "المواريث", "Inheritance"),
    FASTING_HAJJ("FASTING_HAJJ", "الصيام والحج", "Fasting & Hajj"),
    FAMILY("FAMILY", "الأسرة والمعاملات", "Family & Finance"),
    AQEEDAH("AQEEDAH", "العقيدة والقرآن", "Creed & Quran")
}

data class AiChatSession(
    val id: String,
    val title: String,
    val messages: List<NoorAiAnswer>,
    val isPinned: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class AiTafsirUiState(
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1,
    val surahNameAr: String = "الفاتحة",
    val surahNameEn: String = "Al-Fatihah",
    val maxAyahsInSurah: Int = 7,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isSearchingQuran: Boolean = false,
    val isOnlineResult: Boolean = false,
    val uthmaniText: String = "",
    val tafsirMuyassarAr: String = "",
    val tafsirJalalaynAr: String = "",
    val translationText: String = "",
    val audioUrl: String = "",
    val searchHits: List<QuranSearchHit> = emptyList(),
    val sourceLabelAr: String = "التفسير الميسّر وتفسير الجلالين",
    val errorMessage: String? = null
)

data class AiFatwaUiState(
    val searchQuery: String = "",
    val selectedTopic: NoorFatwaTopic = NoorFatwaTopic.ALL,
    val isLoadingOnline: Boolean = false,
    val onlineQuranHits: List<QuranSearchHit> = emptyList(),
    val onlineHadithEvidence: List<LiveHadithDetail> = emptyList(),
    val onlineLoadedForQuery: String = "",
    val errorMessage: String? = null
)

object AiChatHistorySerializer {

    private const val MAX_STORED_SESSIONS = 60
    private const val MAX_MESSAGES_PER_SESSION = 30

    fun encodeSessions(sessions: List<AiChatSession>): String {
        val trimmed = normalizeAndSort(sessions).take(MAX_STORED_SESSIONS)
        val arr = JSONArray()
        trimmed.forEach { session ->
            val msgArr = JSONArray()
            session.messages.takeLast(MAX_MESSAGES_PER_SESSION).forEach { ans ->
                val sourcesArr = JSONArray()
                ans.sources.forEach { src ->
                    sourcesArr.put(
                        JSONObject().apply {
                            put("title", src.title)
                            put("reference", src.reference)
                            put("kind", src.kind)
                        }
                    )
                }
                msgArr.put(
                    JSONObject().apply {
                        put("query", ans.query)
                        put("answerAr", ans.answerAr)
                        put("answerEn", ans.answerEn)
                        put("verificationLevel", ans.verificationLevel.name)
                        put("sources", sourcesArr)
                        put("scholarlyNote", ans.scholarlyNote)
                        put("disclaimerAr", ans.disclaimerAr)
                        put("disclaimerEn", ans.disclaimerEn)
                        put("confidencePercent", ans.confidencePercent)
                        put("localizedAnswer", ans.localizedAnswer ?: "")
                        put("detectedLanguageCode", ans.detectedLanguageCode)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", session.id)
                    put("title", session.title)
                    put("isPinned", session.isPinned)
                    put("createdAtMillis", session.createdAtMillis)
                    put("updatedAtMillis", session.updatedAtMillis)
                    put("messages", msgArr)
                }
            )
        }
        return arr.toString()
    }

    fun decodeSessions(rawJson: String?): List<AiChatSession> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    if (id.isBlank()) continue
                    val msgArr = obj.optJSONArray("messages") ?: JSONArray()
                    val messages = buildList {
                        for (mIdx in 0 until msgArr.length()) {
                            val m = msgArr.optJSONObject(mIdx) ?: continue
                            val srcArr = m.optJSONArray("sources") ?: JSONArray()
                            val sources = buildList {
                                for (sIdx in 0 until srcArr.length()) {
                                    val s = srcArr.optJSONObject(sIdx) ?: continue
                                    add(
                                        AiCitedSource(
                                            title = s.optString("title", ""),
                                            reference = s.optString("reference", ""),
                                            kind = s.optString("kind", "KNOWLEDGE_BASE")
                                        )
                                    )
                                }
                            }
                            val levelName = m.optString("verificationLevel", AiVerificationLevel.VERIFIED.name)
                            val level = AiVerificationLevel.entries.firstOrNull { it.name == levelName }
                                ?: AiVerificationLevel.VERIFIED
                            val locAns = m.optString("localizedAnswer", "").ifBlank { null }
                            add(
                                NoorAiAnswer(
                                    query = m.optString("query", ""),
                                    answerAr = m.optString("answerAr", ""),
                                    answerEn = m.optString("answerEn", ""),
                                    verificationLevel = level,
                                    sources = sources,
                                    scholarlyNote = m.optString("scholarlyNote", ""),
                                    disclaimerAr = m.optString("disclaimerAr", ""),
                                    disclaimerEn = m.optString("disclaimerEn", ""),
                                    confidencePercent = m.optInt("confidencePercent", 90),
                                    localizedAnswer = locAns,
                                    detectedLanguageCode = m.optString("detectedLanguageCode", "ar")
                                )
                            )
                        }
                    }
                    if (messages.isEmpty()) continue
                    add(
                        AiChatSession(
                            id = id,
                            title = obj.optString("title", messages.first().query).ifBlank { messages.first().query },
                            messages = messages,
                            isPinned = obj.optBoolean("isPinned", false),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }.let(::normalizeAndSort)
        }.getOrDefault(emptyList())
    }

    fun normalizeAndSort(sessions: List<AiChatSession>): List<AiChatSession> {
        val sorted = sessions
            .filter { it.messages.isNotEmpty() }
            .sortedWith(
                compareByDescending<AiChatSession> { it.isPinned }
                    .thenByDescending { it.updatedAtMillis }
            )
        if (sorted.size <= MAX_STORED_SESSIONS) return sorted
        val pinned = sorted.filter { it.isPinned }
        val remainingSlots = (MAX_STORED_SESSIONS - pinned.size).coerceAtLeast(0)
        val unpinned = sorted.filterNot { it.isPinned }.take(remainingSlots)
        return (pinned + unpinned).sortedWith(
            compareByDescending<AiChatSession> { it.isPinned }
                .thenByDescending { it.updatedAtMillis }
        )
    }
}

object NoorFatwaTopicClassifier {

    fun topicFor(entry: LocalAiKnowledgeEntity): NoorFatwaTopic {
        val blob = "${entry.category} ${entry.titleAr} ${entry.questionAr} ${entry.keywords}".lowercase()
        return when {
            blob.contains("ميراث") || blob.contains("مواريث") || blob.contains("فرائض") ||
                blob.contains("inheritance") || blob.contains("تركة") || blob.contains("عول") -> NoorFatwaTopic.MAWARITH
            blob.contains("زكاة") || blob.contains("الفطر") || blob.contains("نصاب") ||
                blob.contains("zakat") || blob.contains("صدقة") -> NoorFatwaTopic.ZAKAT
            blob.contains("صيام") || blob.contains("رمضان") || blob.contains("فطر") && blob.contains("صوم") ||
                blob.contains("حج") || blob.contains("عمرة") || blob.contains("hajj") || blob.contains("umrah") ||
                blob.contains("fasting") -> NoorFatwaTopic.FASTING_HAJJ
            blob.contains("طلاق") || blob.contains("عدة") || blob.contains("نكاح") || blob.contains("يمين") ||
                blob.contains("كفارة") || blob.contains("بيع") || blob.contains("ربا") ||
                blob.contains("divorce") || blob.contains("oath") || blob.contains("family") -> NoorFatwaTopic.FAMILY
            blob.contains("عقيدة") || blob.contains("توحيد") || blob.contains("إيمان") ||
                blob.contains("تفسير") || blob.contains("تجويد") || blob.contains("قرآن") ||
                blob.contains("aqeedah") || blob.contains("توبة") -> NoorFatwaTopic.AQEEDAH
            blob.contains("صلاة") || blob.contains("وضوء") || blob.contains("طهارة") || blob.contains("غسل") ||
                blob.contains("تيمم") || blob.contains("سجود") || blob.contains("سفر") ||
                blob.contains("استخارة") || blob.contains("salah") || blob.contains("prayer") -> NoorFatwaTopic.WORSHIP
            else -> NoorFatwaTopic.WORSHIP
        }
    }

    fun isFatwaEligible(entry: LocalAiKnowledgeEntity): Boolean {
        val cat = entry.category.uppercase()
        if (cat in setOf("FIQH", "MAWARITH", "ZAKAT", "WORSHIP", "SALAH", "FAMILY", "AQEEDAH", "HADITH", "GENERAL", "TAFSIR")) {
            val title = entry.titleAr.lowercase()
            return !title.contains("تطبيق نور") && !title.contains("noor app")
        }
        return false
    }

    fun defaultHadithCategoryForTopic(topic: NoorFatwaTopic): String = when (topic) {
        NoorFatwaTopic.WORSHIP -> "3"
        NoorFatwaTopic.ZAKAT -> "4"
        NoorFatwaTopic.MAWARITH -> "5"
        NoorFatwaTopic.FASTING_HAJJ -> "4"
        NoorFatwaTopic.FAMILY -> "5"
        NoorFatwaTopic.AQEEDAH -> "1"
        NoorFatwaTopic.ALL -> "3"
    }
}
