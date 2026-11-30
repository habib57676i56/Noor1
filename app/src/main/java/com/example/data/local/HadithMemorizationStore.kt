package com.example.data.local

import android.content.Context
import com.example.domain.hadith.HadithCollection
import com.example.domain.hadith.HadithDifficulty
import com.example.domain.hadith.HadithMemorizationTrack
import com.example.domain.hadith.SahihHadithItem
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HadithHifzProgress(
    val memorizedIds: Set<String> = emptySet(),
    val masteryStars: Map<String, Int> = emptyMap(),
    val reviewCounts: Map<String, Int> = emptyMap(),
    val streakDays: Int = 0,
    val todayMemorizedCount: Int = 0,
    val dailyGoal: Int = 1,
    val totalXp: Int = 0,
    val customSavedHadiths: List<SahihHadithItem> = emptyList()
)

/**
 * Fast, 100% offline-reliable persistent store for Hadith memorization progress,
 * gentle daily goals, mastery stars, streaks, XP, and custom Hadiths bookmarked
 * from Sahih al-Bukhari, Sahih Muslim, or the Live Hadith Encyclopedia.
 */
object HadithMemorizationStore {

    private const val PREFS_NAME = "noor_hadith_hifz_store"
    private const val KEY_MEMORIZED_IDS = "memorized_ids"
    private const val KEY_STARS_JSON = "mastery_stars_json"
    private const val KEY_REVIEWS_JSON = "review_counts_json"
    private const val KEY_STREAK_DAYS = "streak_days"
    private const val KEY_LAST_ACTIVE_DAY = "last_active_day"
    private const val KEY_TODAY_COUNT = "today_count"
    private const val KEY_DAILY_GOAL = "daily_goal"
    private const val KEY_TOTAL_XP = "total_xp"
    private const val KEY_CUSTOM_SAVED = "custom_saved_hadiths_json"

    private fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    private fun yesterdayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_MONTH, -1)
        }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun load(context: Context, nowMillis: Long = System.currentTimeMillis()): HadithHifzProgress {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val memIds = sp.getStringSet(KEY_MEMORIZED_IDS, emptySet()).orEmpty().toSet()
        val stars = decodeIntMap(sp.getString(KEY_STARS_JSON, "{}").orEmpty())
        val reviews = decodeIntMap(sp.getString(KEY_REVIEWS_JSON, "{}").orEmpty())
        val lastDay = sp.getString(KEY_LAST_ACTIVE_DAY, "").orEmpty()
        val today = todayKey(nowMillis)
        val yesterday = yesterdayKey(nowMillis)

        val storedStreak = sp.getInt(KEY_STREAK_DAYS, 0)
        val effectiveStreak = if (lastDay == today || lastDay == yesterday) storedStreak else 0
        val todayCount = if (lastDay == today) sp.getInt(KEY_TODAY_COUNT, 0) else 0
        val dailyGoal = sp.getInt(KEY_DAILY_GOAL, 1).coerceIn(1, 5)
        val totalXp = sp.getInt(KEY_TOTAL_XP, 0)
        val customSaved = decodeCustomHadiths(sp.getString(KEY_CUSTOM_SAVED, "[]").orEmpty())

        return HadithHifzProgress(
            memorizedIds = memIds,
            masteryStars = stars,
            reviewCounts = reviews,
            streakDays = effectiveStreak,
            todayMemorizedCount = todayCount,
            dailyGoal = dailyGoal,
            totalXp = totalXp,
            customSavedHadiths = customSaved
        )
    }

    fun markMemorizedOrReviewed(
        context: Context,
        hadith: SahihHadithItem,
        earnedStars: Int = 3,
        nowMillis: Long = System.currentTimeMillis()
    ): HadithHifzProgress {
        val current = load(context, nowMillis)
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayKey(nowMillis)
        val yesterday = yesterdayKey(nowMillis)
        val lastDay = sp.getString(KEY_LAST_ACTIVE_DAY, "").orEmpty()

        val wasAlreadyMemorized = hadith.id in current.memorizedIds
        val updatedIds = current.memorizedIds + hadith.id
        val prevStars = current.masteryStars[hadith.id] ?: 0
        val newStars = maxOf(prevStars, earnedStars.coerceIn(1, 3))
        val updatedStars = current.masteryStars + (hadith.id to newStars)
        val updatedReviews = current.reviewCounts + (hadith.id to ((current.reviewCounts[hadith.id] ?: 0) + 1))

        val nextStreak = when (lastDay) {
            today -> maxOf(1, current.streakDays)
            yesterday -> current.streakDays + 1
            else -> 1
        }
        val nextTodayCount = if (lastDay == today) {
            current.todayMemorizedCount + 1
        } else {
            1
        }
        val xpGain = if (wasAlreadyMemorized) 15 else hadith.difficulty.xpReward
        val nextXp = current.totalXp + xpGain

        sp.edit()
            .putStringSet(KEY_MEMORIZED_IDS, updatedIds)
            .putString(KEY_STARS_JSON, encodeIntMap(updatedStars))
            .putString(KEY_REVIEWS_JSON, encodeIntMap(updatedReviews))
            .putInt(KEY_STREAK_DAYS, nextStreak)
            .putString(KEY_LAST_ACTIVE_DAY, today)
            .putInt(KEY_TODAY_COUNT, nextTodayCount)
            .putInt(KEY_TOTAL_XP, nextXp)
            .apply()

        return load(context, nowMillis)
    }

    fun setDailyGoal(context: Context, goal: Int): HadithHifzProgress {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putInt(KEY_DAILY_GOAL, goal.coerceIn(1, 5)).apply()
        return load(context)
    }

    fun saveToPersonalMemorizationList(context: Context, hadith: SahihHadithItem): HadithHifzProgress {
        val current = load(context)
        val updated = (listOf(hadith) + current.customSavedHadiths.filterNot { it.id == hadith.id }).take(60)
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putString(KEY_CUSTOM_SAVED, encodeCustomHadiths(updated)).apply()
        return load(context)
    }

    fun removeFromPersonalMemorizationList(context: Context, hadithId: String): HadithHifzProgress {
        val current = load(context)
        val updated = current.customSavedHadiths.filterNot { it.id == hadithId }
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putString(KEY_CUSTOM_SAVED, encodeCustomHadiths(updated)).apply()
        return load(context)
    }

    fun clearAll(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun encodeIntMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeIntMap(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, Int>()
            val iter = obj.keys()
            while (iter.hasNext()) {
                val k = iter.next()
                out[k] = obj.optInt(k, 0)
            }
            out
        }.getOrDefault(emptyMap())
    }

    private fun encodeCustomHadiths(list: List<SahihHadithItem>): String {
        val arr = JSONArray()
        list.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("collection", h.collection.name)
                    put("hadithNumber", h.hadithNumber)
                    put("bookNumber", h.bookNumber)
                    put("bookTitleAr", h.bookTitleAr)
                    put("titleAr", h.titleAr)
                    put("titleEn", h.titleEn)
                    put("arabicText", h.arabicText)
                    put("translationEn", h.translationEn)
                    put("translationUz", h.translationUz)
                    put("translationRu", h.translationRu)
                    put("narratorAr", h.narratorAr)
                    put("gradeAr", h.gradeAr)
                    put("benefitAr", h.benefitAr)
                    put("track", h.track.name)
                    put("difficulty", h.difficulty.name)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeCustomHadiths(raw: String): List<SahihHadithItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<SahihHadithItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val col = runCatching { HadithCollection.valueOf(o.optString("collection", "BUKHARI")) }
                    .getOrDefault(HadithCollection.BUKHARI)
                val track = runCatching { HadithMemorizationTrack.valueOf(o.optString("track", "CHARACTER")) }
                    .getOrDefault(HadithMemorizationTrack.CHARACTER)
                val diff = runCatching { HadithDifficulty.valueOf(o.optString("difficulty", "EASY")) }
                    .getOrDefault(HadithDifficulty.EASY)
                out += SahihHadithItem(
                    id = o.optString("id", "custom_$i"),
                    collection = col,
                    hadithNumber = o.optInt("hadithNumber", 0),
                    bookNumber = o.optInt("bookNumber", 0),
                    bookTitleAr = o.optString("bookTitleAr", col.nameAr),
                    titleAr = o.optString("titleAr", ""),
                    titleEn = o.optString("titleEn", ""),
                    arabicText = o.optString("arabicText", ""),
                    translationEn = o.optString("translationEn", ""),
                    translationUz = o.optString("translationUz", ""),
                    translationRu = o.optString("translationRu", ""),
                    narratorAr = o.optString("narratorAr", ""),
                    gradeAr = o.optString("gradeAr", "صحيح"),
                    benefitAr = o.optString("benefitAr", ""),
                    track = track,
                    difficulty = diff
                )
            }
            out
        }.getOrDefault(emptyList())
    }
}
