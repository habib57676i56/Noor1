package com.example.data.local

import android.content.Context
import com.example.domain.hadith.HadithCollection
import com.example.domain.hadith.HadithDifficulty
import com.example.domain.hadith.HadithMemorizationTrack
import com.example.domain.hadith.HadithScheduleEngine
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
    val masteryLevels: Map<String, Int> = emptyMap(),
    val nextReviewAtMillis: Map<String, Long> = emptyMap(),
    val weakIds: Set<String> = emptySet(),
    val reviewCounts: Map<String, Int> = emptyMap(),
    val streakDays: Int = 0,
    val todayMemorizedCount: Int = 0,
    val dailyGoal: Int = 1,
    val studyHour: Int = 6,
    val studyMinute: Int = 0,
    val studyReminderEnabled: Boolean = false,
    val totalXp: Int = 0,
    val bestHardExamScore: Int = 0,
    val hardExamsPassed: Int = 0,
    val customSavedHadiths: List<SahihHadithItem> = emptyList()
)

/**
 * Fast, 100% offline-reliable persistent store for Hadith memorization progress,
 * spaced-repetition review intervals, daily study time schedule, hard exam records,
 * and custom user-added or bookmarked Hadiths from Sahih al-Bukhari & Sahih Muslim.
 */
object HadithMemorizationStore {

    private const val PREFS_NAME = "noor_hadith_hifz_store"
    private const val KEY_MEMORIZED_IDS = "memorized_ids"
    private const val KEY_STARS_JSON = "mastery_stars_json"
    private const val KEY_LEVELS_JSON = "mastery_levels_json"
    private const val KEY_NEXT_REVIEW_JSON = "next_review_millis_json"
    private const val KEY_WEAK_IDS = "weak_hadith_ids"
    private const val KEY_REVIEWS_JSON = "review_counts_json"
    private const val KEY_STREAK_DAYS = "streak_days"
    private const val KEY_LAST_ACTIVE_DAY = "last_active_day"
    private const val KEY_TODAY_COUNT = "today_count"
    private const val KEY_DAILY_GOAL = "daily_goal"
    private const val KEY_STUDY_HOUR = "study_hour"
    private const val KEY_STUDY_MINUTE = "study_minute"
    private const val KEY_STUDY_REMINDER_ENABLED = "study_reminder_enabled"
    private const val KEY_TOTAL_XP = "total_xp"
    private const val KEY_BEST_HARD_EXAM = "best_hard_exam_score"
    private const val KEY_HARD_EXAMS_PASSED = "hard_exams_passed"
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
        val levels = decodeIntMap(sp.getString(KEY_LEVELS_JSON, "{}").orEmpty())
        val nextReviews = decodeLongMap(sp.getString(KEY_NEXT_REVIEW_JSON, "{}").orEmpty())
        val weakIds = sp.getStringSet(KEY_WEAK_IDS, emptySet()).orEmpty().toSet()
        val reviews = decodeIntMap(sp.getString(KEY_REVIEWS_JSON, "{}").orEmpty())
        val lastDay = sp.getString(KEY_LAST_ACTIVE_DAY, "").orEmpty()
        val today = todayKey(nowMillis)
        val yesterday = yesterdayKey(nowMillis)

        val storedStreak = sp.getInt(KEY_STREAK_DAYS, 0)
        val effectiveStreak = if (lastDay == today || lastDay == yesterday) storedStreak else 0
        val todayCount = if (lastDay == today) sp.getInt(KEY_TODAY_COUNT, 0) else 0
        val dailyGoal = sp.getInt(KEY_DAILY_GOAL, 1).coerceIn(1, 5)
        val studyHour = sp.getInt(KEY_STUDY_HOUR, 6).coerceIn(0, 23)
        val studyMinute = sp.getInt(KEY_STUDY_MINUTE, 0).coerceIn(0, 59)
        val studyReminderEnabled = sp.getBoolean(KEY_STUDY_REMINDER_ENABLED, false)
        val totalXp = sp.getInt(KEY_TOTAL_XP, 0)
        val bestHardExam = sp.getInt(KEY_BEST_HARD_EXAM, 0)
        val hardExamsPassed = sp.getInt(KEY_HARD_EXAMS_PASSED, 0)
        val customSaved = decodeCustomHadiths(sp.getString(KEY_CUSTOM_SAVED, "[]").orEmpty())

        return HadithHifzProgress(
            memorizedIds = memIds,
            masteryStars = stars,
            masteryLevels = levels,
            nextReviewAtMillis = nextReviews,
            weakIds = weakIds,
            reviewCounts = reviews,
            streakDays = effectiveStreak,
            todayMemorizedCount = todayCount,
            dailyGoal = dailyGoal,
            studyHour = studyHour,
            studyMinute = studyMinute,
            studyReminderEnabled = studyReminderEnabled,
            totalXp = totalXp,
            bestHardExamScore = bestHardExam,
            hardExamsPassed = hardExamsPassed,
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

        val prevLevel = current.masteryLevels[hadith.id] ?: 0
        val nextLevel = (prevLevel + 1).coerceIn(1, 5)
        val updatedLevels = current.masteryLevels + (hadith.id to nextLevel)
        val nextReviewTime = HadithScheduleEngine.nextReviewMillisForLevel(nextLevel - 1, nowMillis)
        val updatedNextReview = current.nextReviewAtMillis + (hadith.id to nextReviewTime)
        val updatedWeak = current.weakIds - hadith.id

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
            .putString(KEY_LEVELS_JSON, encodeIntMap(updatedLevels))
            .putString(KEY_NEXT_REVIEW_JSON, encodeLongMap(updatedNextReview))
            .putStringSet(KEY_WEAK_IDS, updatedWeak)
            .putString(KEY_REVIEWS_JSON, encodeIntMap(updatedReviews))
            .putInt(KEY_STREAK_DAYS, nextStreak)
            .putString(KEY_LAST_ACTIVE_DAY, today)
            .putInt(KEY_TODAY_COUNT, nextTodayCount)
            .putInt(KEY_TOTAL_XP, nextXp)
            .apply()

        return load(context, nowMillis)
    }

    /**
     * Records a spaced-repetition review check for a memorized Hadith.
     * If rememberedWell = true, extends the next review interval (1d -> 3d -> 7d -> 14d -> 30d).
     * If rememberedWell = false, schedules it for tomorrow and flags it as urgent review.
     */
    fun recordReviewCheck(
        context: Context,
        hadithId: String,
        rememberedWell: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): HadithHifzProgress {
        val current = load(context, nowMillis)
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevLevel = current.masteryLevels[hadithId] ?: 1
        val nextLevel = if (rememberedWell) (prevLevel + 1).coerceAtMost(5) else 1
        val nextAt = if (rememberedWell) {
            HadithScheduleEngine.nextReviewMillisForLevel(nextLevel - 1, nowMillis)
        } else {
            HadithScheduleEngine.nextReviewMillisForLevel(0, nowMillis)
        }
        val updatedLevels = current.masteryLevels + (hadithId to nextLevel)
        val updatedNextReview = current.nextReviewAtMillis + (hadithId to nextAt)
        val updatedWeak = if (rememberedWell) current.weakIds - hadithId else current.weakIds + hadithId
        val updatedReviews = current.reviewCounts + (hadithId to ((current.reviewCounts[hadithId] ?: 0) + 1))
        val xpGain = if (rememberedWell) 20 else 5

        sp.edit()
            .putString(KEY_LEVELS_JSON, encodeIntMap(updatedLevels))
            .putString(KEY_NEXT_REVIEW_JSON, encodeLongMap(updatedNextReview))
            .putStringSet(KEY_WEAK_IDS, updatedWeak)
            .putString(KEY_REVIEWS_JSON, encodeIntMap(updatedReviews))
            .putInt(KEY_TOTAL_XP, current.totalXp + xpGain)
            .apply()

        return load(context, nowMillis)
    }

    fun recordHardExamResult(
        context: Context,
        scorePercent: Int,
        passed: Boolean,
        xpEarned: Int,
        missedHadithIds: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): HadithHifzProgress {
        val current = load(context, nowMillis)
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updatedWeak = current.weakIds + missedHadithIds
        val updatedNextReview = current.nextReviewAtMillis.toMutableMap()
        missedHadithIds.forEach { id -> updatedNextReview[id] = nowMillis }

        sp.edit()
            .putInt(KEY_BEST_HARD_EXAM, maxOf(current.bestHardExamScore, scorePercent))
            .putInt(KEY_HARD_EXAMS_PASSED, current.hardExamsPassed + if (passed) 1 else 0)
            .putInt(KEY_TOTAL_XP, current.totalXp + xpEarned)
            .putStringSet(KEY_WEAK_IDS, updatedWeak)
            .putString(KEY_NEXT_REVIEW_JSON, encodeLongMap(updatedNextReview))
            .apply()

        return load(context, nowMillis)
    }

    fun setDailyGoal(context: Context, goal: Int): HadithHifzProgress {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putInt(KEY_DAILY_GOAL, goal.coerceIn(1, 5)).apply()
        return load(context)
    }

    fun updateStudySchedule(
        context: Context,
        dailyGoal: Int,
        studyHour: Int,
        studyMinute: Int,
        reminderEnabled: Boolean
    ): HadithHifzProgress {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putInt(KEY_DAILY_GOAL, dailyGoal.coerceIn(1, 5))
            .putInt(KEY_STUDY_HOUR, studyHour.coerceIn(0, 23))
            .putInt(KEY_STUDY_MINUTE, studyMinute.coerceIn(0, 59))
            .putBoolean(KEY_STUDY_REMINDER_ENABLED, reminderEnabled)
            .apply()
        return load(context)
    }

    /**
     * Allows the user to add any extra Hadith, Prophetic Dua, or Sunnah Matn directly
     * into their personal memorization schedule, review queue, and hard exams.
     */
    fun addUserCustomHadith(
        context: Context,
        titleAr: String,
        arabicText: String,
        narratorAr: String = "",
        sourceAr: String = "حديث مضاف للحفظ الشخصي"
    ): HadithHifzProgress {
        val cleanText = arabicText.trim()
        if (cleanText.isBlank()) return load(context)
        val cleanTitle = titleAr.trim().ifBlank { cleanText.take(40) }
        val wordCount = cleanText.split(Regex("\\s+")).size
        val diff = when {
            wordCount <= 18 -> HadithDifficulty.EASY
            wordCount <= 40 -> HadithDifficulty.MEDIUM
            else -> HadithDifficulty.ADVANCED
        }
        val item = SahihHadithItem(
            id = "user_hadith_${System.currentTimeMillis()}",
            collection = if (sourceAr.contains("مسلم")) HadithCollection.MUSLIM else HadithCollection.BUKHARI,
            hadithNumber = 0,
            bookNumber = 0,
            bookTitleAr = sourceAr.trim().ifBlank { "حفظ إضافي شخصي" },
            titleAr = cleanTitle,
            titleEn = cleanTitle,
            arabicText = cleanText,
            narratorAr = narratorAr.trim(),
            narratorEn = narratorAr.trim(),
            gradeAr = sourceAr.trim().ifBlank { "إضافة شخصية للحفظ" },
            gradeEn = sourceAr.trim().ifBlank { "Personal Hifz Addition" },
            track = HadithMemorizationTrack.KNOWLEDGE,
            difficulty = diff
        )
        return saveToPersonalMemorizationList(context, item)
    }

    fun saveToPersonalMemorizationList(context: Context, hadith: SahihHadithItem): HadithHifzProgress {
        val current = load(context)
        val updated = (listOf(hadith) + current.customSavedHadiths.filterNot { it.id == hadith.id }).take(80)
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

    private fun encodeLongMap(map: Map<String, Long>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeLongMap(raw: String): Map<String, Long> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, Long>()
            val iter = obj.keys()
            while (iter.hasNext()) {
                val k = iter.next()
                out[k] = obj.optLong(k, 0L)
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
