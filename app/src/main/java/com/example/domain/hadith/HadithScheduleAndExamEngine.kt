package com.example.domain.hadith

import com.example.data.local.HadithHifzProgress
import com.example.domain.model.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

// ===================== 1. SMART SCHEDULE & SPACED-REPETITION REVIEW ENGINE =====================

data class ScheduledHadithDay(
    val dayOffset: Int,
    val dateLabelAr: String,
    val dateLabelEn: String,
    val timeLabel: String,
    val hadithsToMemorize: List<SahihHadithItem>,
    val isToday: Boolean
)

data class HadithSchedulePlan(
    val dailyGoal: Int,
    val studyHour: Int,
    val studyMinute: Int,
    val reminderEnabled: Boolean,
    val upcomingDays: List<ScheduledHadithDay>,
    val remainingToMemorize: Int,
    val totalDaysNeeded: Int,
    val estimatedFinishDateAr: String,
    val estimatedFinishDateEn: String
)

data class HadithReviewItem(
    val hadith: SahihHadithItem,
    val masteryLevel: Int,       // 0..5
    val nextReviewAtMillis: Long,
    val isDueNow: Boolean,
    val isWeakPriority: Boolean,
    val daysUntilDue: Int,
    val strengthPercent: Int,
    val statusLabelAr: String,
    val statusLabelEn: String
)

object HadithScheduleEngine {

    /** Scientific spaced-repetition intervals in days: 1d -> 3d -> 7d -> 14d -> 30d -> 60d */
    val reviewIntervalDays = listOf(1, 3, 7, 14, 30, 60)

    fun nextReviewMillisForLevel(level: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val safeIdx = level.coerceIn(0, reviewIntervalDays.lastIndex)
        val days = reviewIntervalDays[safeIdx]
        return nowMillis + days * 24L * 60L * 60L * 1000L
    }

    fun formatStudyTime(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun buildMemorizationSchedule(
        pool: List<SahihHadithItem>,
        progress: HadithHifzProgress,
        nowMillis: Long = System.currentTimeMillis(),
        previewDays: Int = 7
    ): HadithSchedulePlan {
        val unmemorized = pool.filter { it.id !in progress.memorizedIds }
        val dailyGoal = progress.dailyGoal.coerceIn(1, 5)
        val timeLabel = formatStudyTime(progress.studyHour, progress.studyMinute)
        val totalDaysNeeded = if (unmemorized.isEmpty()) 0 else ((unmemorized.size + dailyGoal - 1) / dailyGoal)

        val arFmt = SimpleDateFormat("EEEE d MMM", Locale("ar"))
        val enFmt = SimpleDateFormat("EEE, MMM d", Locale.US)

        val upcoming = mutableListOf<ScheduledHadithDay>()
        val chunks = unmemorized.chunked(dailyGoal)
        val count = minOf(previewDays, chunks.size)
        for (dayIdx in 0 until count) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_MONTH, dayIdx)
            }
            val labelAr = when (dayIdx) {
                0 -> "اليوم · ${arFmt.format(cal.time)}"
                1 -> "غداً · ${arFmt.format(cal.time)}"
                else -> arFmt.format(cal.time)
            }
            val labelEn = when (dayIdx) {
                0 -> "Today · ${enFmt.format(cal.time)}"
                1 -> "Tomorrow · ${enFmt.format(cal.time)}"
                else -> enFmt.format(cal.time)
            }
            upcoming += ScheduledHadithDay(
                dayOffset = dayIdx,
                dateLabelAr = labelAr,
                dateLabelEn = labelEn,
                timeLabel = timeLabel,
                hadithsToMemorize = chunks[dayIdx],
                isToday = dayIdx == 0
            )
        }

        val finishCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_MONTH, maxOf(0, totalDaysNeeded - 1))
        }
        val finishAr = if (totalDaysNeeded == 0) "مكتمل بحمد الله 🌟" else arFmt.format(finishCal.time)
        val finishEn = if (totalDaysNeeded == 0) "Completed Alhamdulillah 🌟" else enFmt.format(finishCal.time)

        return HadithSchedulePlan(
            dailyGoal = dailyGoal,
            studyHour = progress.studyHour,
            studyMinute = progress.studyMinute,
            reminderEnabled = progress.studyReminderEnabled,
            upcomingDays = upcoming,
            remainingToMemorize = unmemorized.size,
            totalDaysNeeded = totalDaysNeeded,
            estimatedFinishDateAr = finishAr,
            estimatedFinishDateEn = finishEn
        )
    }

    fun computeReviewQueue(
        pool: List<SahihHadithItem>,
        progress: HadithHifzProgress,
        nowMillis: Long = System.currentTimeMillis()
    ): List<HadithReviewItem> {
        val memorizedItems = pool.filter { it.id in progress.memorizedIds || it.id in progress.weakIds }
        val dayMs = 24L * 60L * 60L * 1000L
        return memorizedItems.map { item ->
            val level = (progress.masteryLevels[item.id] ?: if (item.id in progress.memorizedIds) 1 else 0).coerceIn(0, 5)
            val isWeak = item.id in progress.weakIds
            val nextAt = progress.nextReviewAtMillis[item.id] ?: nowMillis
            val diffMs = nextAt - nowMillis
            val isDue = isWeak || diffMs <= 0L
            val daysUntil = if (diffMs <= 0L) 0 else ((diffMs + dayMs - 1L) / dayMs).toInt()
            val strength = when {
                isWeak -> 35
                level >= 5 -> 100
                level == 4 -> 88
                level == 3 -> 75
                level == 2 -> 60
                level == 1 -> 45
                else -> 25
            }
            val (lblAr, lblEn) = when {
                isWeak -> "يحتاج تثبيت عاجل 🔥" to "Needs Urgent Review 🔥"
                isDue -> "مستحق للمراجعة اليوم ⏰" to "Due for Review Today ⏰"
                level >= 4 -> "حفظ راسخ متقن 👑" to "Firm Mastery 👑"
                level >= 2 -> "مثبّت (بعد $daysUntil أيام)" to "Solid (in ${daysUntil}d)"
                else -> "قيد التثبيت (بعد $daysUntil يوم)" to "Building (in ${daysUntil}d)"
            }
            HadithReviewItem(
                hadith = item,
                masteryLevel = level,
                nextReviewAtMillis = nextAt,
                isDueNow = isDue,
                isWeakPriority = isWeak,
                daysUntilDue = daysUntil,
                strengthPercent = strength,
                statusLabelAr = lblAr,
                statusLabelEn = lblEn
            )
        }.sortedWith(
            compareByDescending<HadithReviewItem> { it.isWeakPriority }
                .thenByDescending { it.isDueNow }
                .thenBy { it.nextReviewAtMillis }
        )
    }
}

// ===================== 2. HARD / ADVANCED EXAM ENGINE FOR HADITH MEMORIZERS =====================

enum class ExamDifficultyTier(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val questionCount: Int,
    val secondsPerQuestion: Int,
    val maxHearts: Int,
    val passThresholdPercent: Int,
    val xpBonus: Int
) {
    ADVANCED(
        key = "advanced",
        titleAr = "اختبار متقن",
        titleEn = "Advanced Exam",
        subtitleAr = "8 أسئلة متنوعة · 35 ثانية للسؤال · 4 قلوب",
        subtitleEn = "8 mixed questions · 35s timer · 4 hearts",
        questionCount = 8,
        secondsPerQuestion = 35,
        maxHearts = 4,
        passThresholdPercent = 75,
        xpBonus = 80
    ),
    HARD_HAFIZ(
        key = "hard_hafiz",
        titleAr = "اختبار الحُفّاظ الصعب 🔥",
        titleEn = "Hard Hafiz Exam 🔥",
        subtitleAr = "10 أسئلة صعبة (كشف التحريف + الرواة + التخريج + التكميل) · 25ث · 3 قلوب",
        subtitleEn = "10 hard questions (tamper detection, narrators, grading, completion) · 25s · 3 hearts",
        questionCount = 10,
        secondsPerQuestion = 25,
        maxHearts = 3,
        passThresholdPercent = 80,
        xpBonus = 140
    ),
    IJAZAH_EXTREME(
        key = "ijazah_extreme",
        titleAr = "اختبار الإجازة الشديد 👑",
        titleEn = "Master Ijazah Challenge 👑",
        subtitleAr = "12 سؤالاً شديد الدقة + استحضار من الذاكرة · 18ث · قلبان فقط!",
        subtitleEn = "12 strict questions + pure memory recall · 18s · only 2 hearts!",
        questionCount = 12,
        secondsPerQuestion = 18,
        maxHearts = 2,
        passThresholdPercent = 85,
        xpBonus = 220
    )
}

enum class HardQuestionType(
    val badgeAr: String,
    val badgeEn: String
) {
    EXACT_MATN_COMPLETION("إكمال المتن الدقيق", "Exact Matn Completion"),
    COMPANION_NARRATOR("تحقيق الصحابي الراوي", "Narrator Verification"),
    SOURCE_VERIFICATION("تخريج الصحيحين", "Sahihain Attribution"),
    SPOT_TAMPERED_WORD("كشف التبديل في اللفظ 🔥", "Spot Wording Alteration 🔥"),
    STRICT_MEMORY_RECALL("استحضار من الذاكرة الصافية 👑", "Strict Memory Recall 👑")
}

data class HardExamQuestion(
    val id: String,
    val hadith: SahihHadithItem,
    val type: HardQuestionType,
    val promptAr: String,
    val promptEn: String,
    val displayExcerptAr: String,
    val options: List<String>,          // Empty for STRICT_MEMORY_RECALL (user types/recites!)
    val correctOptionIndex: Int,        // -1 for STRICT_MEMORY_RECALL
    val expectedRecallText: String = "",
    val explanationAr: String,
    val explanationEn: String
)

data class HardExamMistake(
    val question: HardExamQuestion,
    val userAnswerLabel: String,
    val correctAnswerLabel: String
)

enum class MasterExamScope(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    ALL_SAHIHAIN("all", "الصحيحان + إضافاتي", "All Sahihain + Custom"),
    MY_MEMORIZED("memorized", "محفوظاتي فقط", "My Memorized"),
    BUKHARI_ONLY("bukhari", "صحيح البخاري فقط", "Bukhari Only"),
    MUSLIM_ONLY("muslim", "صحيح مسلم فقط", "Muslim Only"),
    CUSTOM_PICKED("custom_picked", "اختيار أحاديث محددة ✓", "Pick Specific Hadiths ✓")
}

data class MasterExamConfig(
    val tier: ExamDifficultyTier = ExamDifficultyTier.HARD_HAFIZ,
    val scope: MasterExamScope = MasterExamScope.ALL_SAHIHAIN,
    val selectedHadithIds: Set<String> = emptySet(),
    val allowedQuestionTypes: Set<HardQuestionType> = HardQuestionType.entries.toSet(),
    val customQuestionCount: Int = 10,
    val timerEnabled: Boolean = true,
    val strictZeroMistakeMode: Boolean = false
) {
    val effectiveHearts: Int
        get() = if (strictZeroMistakeMode) 1 else tier.maxHearts

    val effectivePassThreshold: Int
        get() = if (strictZeroMistakeMode) 95 else tier.passThresholdPercent
}

data class HardExamSummary(
    val tier: ExamDifficultyTier,
    val correctCount: Int,
    val totalAnswered: Int,
    val scorePercent: Int,
    val passed: Boolean,
    val xpEarned: Int,
    val rankVerdictAr: String,
    val rankVerdictEn: String,
    val mistakes: List<HardExamMistake>
)

object HadithHardExamEngine {

    private val decoyNarrators = listOf(
        "أبو هريرة رضي الله عنه",
        "عمر بن الخطاب رضي الله عنه",
        "أنس بن مالك رضي الله عنه",
        "عبد الله بن عمر رضي الله عنهما",
        "عائشة رضي الله عنها",
        "عثمان بن عفان رضي الله عنه",
        "أبو موسى الأشعري رضي الله عنه",
        "النعمان بن بشير رضي الله عنهما",
        "أبو ذر الغفاري رضي الله عنه",
        "عبد الله بن مسعود رضي الله عنه",
        "صهيب الرومي رضي الله عنه",
        "تميم الداري رضي الله عنه"
    )

    private val subtleSwapWords = listOf(
        "الصَّلاةِ", "الصِّيَامِ", "الجَنَّةِ", "النَّاسِ", "القُلُوبِ",
        "المِيزَانِ", "الأَعْمَالِ", "الإِيمَانِ", "الصَّدَقَةِ", "العِلْمِ",
        "الرَّحْمَةِ", "المُؤْمِنِينَ", "الأَرْضِ", "النُّورِ", "الصَّبْرِ"
    )

    fun generateExam(
        pool: List<SahihHadithItem>,
        tier: ExamDifficultyTier,
        seed: Long = System.currentTimeMillis()
    ): List<HardExamQuestion> {
        val usablePool = if (pool.size >= 3) pool else SahihainHadithCatalog.curatedMemorizationHadiths
        val rng = Random(seed)
        val shuffled = usablePool.shuffled(rng)
        val questions = mutableListOf<HardExamQuestion>()

        val typeCycle = when (tier) {
            ExamDifficultyTier.ADVANCED -> listOf(
                HardQuestionType.EXACT_MATN_COMPLETION,
                HardQuestionType.COMPANION_NARRATOR,
                HardQuestionType.SOURCE_VERIFICATION,
                HardQuestionType.SPOT_TAMPERED_WORD
            )
            ExamDifficultyTier.HARD_HAFIZ -> listOf(
                HardQuestionType.SPOT_TAMPERED_WORD,
                HardQuestionType.EXACT_MATN_COMPLETION,
                HardQuestionType.COMPANION_NARRATOR,
                HardQuestionType.SOURCE_VERIFICATION,
                HardQuestionType.STRICT_MEMORY_RECALL
            )
            ExamDifficultyTier.IJAZAH_EXTREME -> listOf(
                HardQuestionType.SPOT_TAMPERED_WORD,
                HardQuestionType.STRICT_MEMORY_RECALL,
                HardQuestionType.EXACT_MATN_COMPLETION,
                HardQuestionType.COMPANION_NARRATOR,
                HardQuestionType.SOURCE_VERIFICATION
            )
        }

        for (i in 0 until tier.questionCount) {
            val item = shuffled[i % shuffled.size]
            val preferredType = typeCycle[i % typeCycle.size]
            val q = buildQuestion(item, preferredType, usablePool, rng, i)
            questions += q
        }
        return questions
    }

    /**
     * Generates a fully customized exam for Master Memorizers (الحُفّاظ المتقنون), honoring
     * selected Hadith scope/manual picks, chosen question types, and custom question count.
     */
    fun generateCustomExam(
        allPool: List<SahihHadithItem>,
        memorizedIds: Set<String>,
        config: MasterExamConfig,
        seed: Long = System.currentTimeMillis()
    ): List<HardExamQuestion> {
        val scopedPool = when (config.scope) {
            MasterExamScope.ALL_SAHIHAIN -> allPool
            MasterExamScope.MY_MEMORIZED -> allPool.filter { it.id in memorizedIds }
            MasterExamScope.BUKHARI_ONLY -> allPool.filter { it.collection == HadithCollection.BUKHARI }
            MasterExamScope.MUSLIM_ONLY -> allPool.filter { it.collection == HadithCollection.MUSLIM }
            MasterExamScope.CUSTOM_PICKED -> allPool.filter { it.id in config.selectedHadithIds }
        }
        val usablePool = scopedPool.ifEmpty {
            allPool.ifEmpty { SahihainHadithCatalog.curatedMemorizationHadiths }
        }
        val distractorPool = if (allPool.size >= 4) allPool else SahihainHadithCatalog.curatedMemorizationHadiths

        val allowedTypes = config.allowedQuestionTypes.ifEmpty { HardQuestionType.entries.toSet() }.toList()
        val count = config.customQuestionCount.coerceIn(3, 25)
        val rng = Random(seed)
        val shuffled = usablePool.shuffled(rng)
        val questions = mutableListOf<HardExamQuestion>()

        for (i in 0 until count) {
            val item = shuffled[i % shuffled.size]
            val preferredType = allowedTypes[i % allowedTypes.size]
            questions += buildQuestion(item, preferredType, distractorPool, rng, i)
        }
        return questions
    }

    private fun buildQuestion(
        item: SahihHadithItem,
        preferredType: HardQuestionType,
        pool: List<SahihHadithItem>,
        rng: Random,
        index: Int
    ): HardExamQuestion {
        val tokens = item.arabicText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }

        // Fallback if narrator is missing on a live-fetched hadith
        val actualType = when {
            preferredType == HardQuestionType.COMPANION_NARRATOR && item.narratorAr.isBlank() ->
                HardQuestionType.EXACT_MATN_COMPLETION
            preferredType == HardQuestionType.SPOT_TAMPERED_WORD && tokens.size < 6 ->
                HardQuestionType.EXACT_MATN_COMPLETION
            else -> preferredType
        }

        return when (actualType) {
            HardQuestionType.EXACT_MATN_COMPLETION -> buildMatnCompletionQuestion(item, tokens, pool, rng, index)
            HardQuestionType.COMPANION_NARRATOR -> buildNarratorQuestion(item, rng, index)
            HardQuestionType.SOURCE_VERIFICATION -> buildSourceQuestion(item, rng, index)
            HardQuestionType.SPOT_TAMPERED_WORD -> buildTamperDetectionQuestion(item, tokens, rng, index)
            HardQuestionType.STRICT_MEMORY_RECALL -> buildStrictRecallQuestion(item, tokens, index)
        }
    }

    private fun buildMatnCompletionQuestion(
        item: SahihHadithItem,
        tokens: List<String>,
        pool: List<SahihHadithItem>,
        rng: Random,
        index: Int
    ): HardExamQuestion {
        val contentIndices = tokens.indices.filter { idx ->
            idx > 0 && HadithMotivationEngine.normalizeArabicWord(tokens[idx]).length >= 3
        }
        val targetIdx = if (contentIndices.isNotEmpty()) {
            contentIndices[rng.nextInt(contentIndices.size)]
        } else {
            tokens.lastIndex.coerceAtLeast(0)
        }
        val expectedWord = tokens.getOrElse(targetIdx) { "" }
        val masked = tokens.mapIndexed { idx, w -> if (idx == targetIdx) "【 ...... 】" else w }.joinToString(" ")

        // Gather tricky distractors from other Hadiths in the pool + subtleSwapWords
        val poolWords = pool
            .filter { it.id != item.id }
            .flatMap { it.arabicText.split(Regex("\\s+")) }
            .filter { HadithMotivationEngine.normalizeArabicWord(it).length >= 3 }
            .shuffled(rng)
        val distractors = (poolWords + subtleSwapWords.shuffled(rng))
            .filter { HadithMotivationEngine.normalizeArabicWord(it) != HadithMotivationEngine.normalizeArabicWord(expectedWord) }
            .distinctBy { HadithMotivationEngine.normalizeArabicWord(it) }
            .take(3)

        val options = (listOf(expectedWord) + distractors).shuffled(rng)
        val correctIdx = options.indexOf(expectedWord).coerceAtLeast(0)

        return HardExamQuestion(
            id = "q_${index}_${item.id}_matn",
            hadith = item,
            type = HardQuestionType.EXACT_MATN_COMPLETION,
            promptAr = "أكمل الكلمة الدقيقة الناقصة في متن هذا الحديث الصحيح:",
            promptEn = "Choose the exact missing Arabic word in this authentic Hadith:",
            displayExcerptAr = masked,
            options = options,
            correctOptionIndex = correctIdx,
            explanationAr = "اللفظ الصحيح: «$expectedWord» — ${item.gradeAr}",
            explanationEn = "Exact wording: \"$expectedWord\" — ${item.gradeEn}"
        )
    }

    private fun buildNarratorQuestion(
        item: SahihHadithItem,
        rng: Random,
        index: Int
    ): HardExamQuestion {
        val correct = item.narratorAr
        val distractors = decoyNarrators
            .filter { it != correct }
            .shuffled(rng)
            .take(3)
        val options = (listOf(correct) + distractors).shuffled(rng)
        val correctIdx = options.indexOf(correct).coerceAtLeast(0)

        return HardExamQuestion(
            id = "q_${index}_${item.id}_narrator",
            hadith = item,
            type = HardQuestionType.COMPANION_NARRATOR,
            promptAr = "من الصحابي الجليل راوي هذا الحديث في الصحيح؟",
            promptEn = "Which noble Companion narrated this authentic Hadith?",
            displayExcerptAr = item.arabicText,
            options = options,
            correctOptionIndex = correctIdx,
            explanationAr = "راوي الحديث: $correct (${item.gradeAr})",
            explanationEn = "Narrated by: ${item.narratorEn.ifBlank { correct }}"
        )
    }

    private fun buildSourceQuestion(
        item: SahihHadithItem,
        rng: Random,
        index: Int
    ): HardExamQuestion {
        val isAgreedUpon = item.gradeAr.contains("متفق عليه") ||
            (item.gradeAr.contains("البخاري") && item.gradeAr.contains("مسلم"))
        val correctLabel = when {
            isAgreedUpon -> "متفق عليه (رواه البخاري ومسلم)"
            item.collection == HadithCollection.BUKHARI -> "رواه الإمام البخاري في صحيحه"
            else -> "رواه الإمام مسلم في صحيحه"
        }
        val allChoices = listOf(
            "متفق عليه (رواه البخاري ومسلم)",
            "رواه الإمام البخاري في صحيحه",
            "رواه الإمام مسلم في صحيحه",
            "ليس في الصحيحين (من غير البخاري ومسلم)"
        ).shuffled(rng)
        val correctIdx = allChoices.indexOf(correctLabel).coerceAtLeast(0)

        return HardExamQuestion(
            id = "q_${index}_${item.id}_source",
            hadith = item,
            type = HardQuestionType.SOURCE_VERIFICATION,
            promptAr = "ما التخريج الدقيق لهذا الحديث في الصحيحين؟",
            promptEn = "What is the exact Sahihain attribution for this Hadith?",
            displayExcerptAr = item.arabicText,
            options = allChoices,
            correctOptionIndex = correctIdx,
            explanationAr = "التخريج الدقيق: ${item.gradeAr}",
            explanationEn = "Verified attribution: ${item.gradeEn}"
        )
    }

    private fun buildTamperDetectionQuestion(
        item: SahihHadithItem,
        tokens: List<String>,
        rng: Random,
        index: Int
    ): HardExamQuestion {
        val candidateIndices = tokens.indices.filter { idx ->
            idx in 1 until tokens.size && HadithMotivationEngine.normalizeArabicWord(tokens[idx]).length >= 4
        }
        val tamperIdx = if (candidateIndices.isNotEmpty()) {
            candidateIndices[rng.nextInt(candidateIndices.size)]
        } else {
            (tokens.size / 2).coerceIn(0, tokens.lastIndex)
        }
        val originalWord = tokens[tamperIdx]
        val decoyWord = subtleSwapWords.firstOrNull {
            HadithMotivationEngine.normalizeArabicWord(it) != HadithMotivationEngine.normalizeArabicWord(originalWord)
        } ?: "العَمَلِ"

        val alteredText = tokens.mapIndexed { idx, w -> if (idx == tamperIdx) decoyWord else w }.joinToString(" ")
        val otherWords = tokens.filterIndexed { idx, w ->
            idx != tamperIdx && HadithMotivationEngine.normalizeArabicWord(w).length >= 3
        }.distinct().shuffled(rng).take(2)

        val noErrorChoice = "النص سليم ١٠٠٪ ولا يوجد أي تبديل"
        val options = (listOf(decoyWord) + otherWords + listOf(noErrorChoice)).distinct().shuffled(rng)
        val correctIdx = options.indexOf(decoyWord).coerceAtLeast(0)

        return HardExamQuestion(
            id = "q_${index}_${item.id}_tamper",
            hadith = item,
            type = HardQuestionType.SPOT_TAMPERED_WORD,
            promptAr = "تحدّي الدقة للحُفّاظ: أُدخل تبديل خفيّ في لفظ واحد من هذا الحديث — اكتشف الكلمة المُبدّلة!",
            promptEn = "Hafiz Precision Challenge: One Arabic word below was subtly altered — spot the altered word!",
            displayExcerptAr = alteredText,
            options = options,
            correctOptionIndex = correctIdx,
            explanationAr = "الكلمة المُبدّلة هي «$decoyWord»، والصواب في المتن النبوي: «$originalWord»",
            explanationEn = "Altered word: \"$decoyWord\" — Authentic wording is \"$originalWord\""
        )
    }

    private fun buildStrictRecallQuestion(
        item: SahihHadithItem,
        tokens: List<String>,
        index: Int
    ): HardExamQuestion {
        val cueCount = minOf(3, maxOf(1, tokens.size / 3))
        val cueStart = tokens.take(cueCount).joinToString(" ")
        val remainingExpected = tokens.drop(cueCount).joinToString(" ").ifBlank { item.arabicText }

        return HardExamQuestion(
            id = "q_${index}_${item.id}_recall",
            hadith = item,
            type = HardQuestionType.STRICT_MEMORY_RECALL,
            promptAr = "أكمل الحديث من ذاكرتك الصافية كتابةً أو بالمايكروفون (تُشترط دقة 75% فأكثر):",
            promptEn = "Complete the rest of this Hadith from pure memory (type or speak — 75%+ required):",
            displayExcerptAr = "$cueStart ...",
            options = emptyList(),
            correctOptionIndex = -1,
            expectedRecallText = remainingExpected,
            explanationAr = "النص الكامل الصحيح:\n${item.arabicText}",
            explanationEn = "Full authentic Arabic text:\n${item.arabicText}"
        )
    }

    fun evaluateSummary(
        tier: ExamDifficultyTier,
        correctCount: Int,
        totalAnswered: Int,
        mistakes: List<HardExamMistake>,
        passThresholdOverride: Int? = null
    ): HardExamSummary {
        val safeTotal = totalAnswered.coerceAtLeast(1)
        val pct = ((correctCount.toFloat() / safeTotal.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val threshold = passThresholdOverride ?: tier.passThresholdPercent
        val passed = pct >= threshold
        val xp = if (passed) tier.xpBonus + correctCount * 10 else correctCount * 8
        val (verdictAr, verdictEn) = when {
            pct >= 95 -> "إتقان فائق — درجة حافظ الصحيحين الممتاز 🏆" to "Exceptional Mastery — Distinction Hafiz 🏆"
            pct >= threshold -> "مبارك لك النجاح في الاختبار الصعب! حفظك متين وراسخ 🌟" to "Congratulations! You passed the Hard Hafiz Exam 🌟"
            pct >= 55 -> "أداء طيب وقريب من الاجتياز 🌿 أضفنا أخطاءك لمركز المراجعة العاجلة لتتقنها سريعاً" to "Solid effort 🌿 Missed Hadiths were added to your Urgent Review queue!"
            else -> "لا بأس أبداً 🤍 الاختبار الصعب يكشف المواضع التي تحتاج مراجعة؛ راجع الأخطاء وعاود التحدي!" to "Keep going 🤍 Hard exams reveal what to review; strengthen them and retry!"
        }
        return HardExamSummary(
            tier = tier,
            correctCount = correctCount,
            totalAnswered = totalAnswered,
            scorePercent = pct,
            passed = passed,
            xpEarned = xp,
            rankVerdictAr = verdictAr,
            rankVerdictEn = verdictEn,
            mistakes = mistakes
        )
    }
}
