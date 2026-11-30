package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HadithMemorizationStore
import com.example.data.remote.SahihainOnlineService
import com.example.domain.hadith.HadithCollection
import com.example.domain.hadith.HadithMotivationEngine
import com.example.domain.hadith.SahihainHadithCatalog
import com.example.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorSahihainAndHadithHifzTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        HadithMemorizationStore.clearAll(context)
    }

    @Test
    fun curatedSahihainCatalog_hasCompleteVerifiedBukhariAndMuslimGems() {
        val all = SahihainHadithCatalog.curatedMemorizationHadiths
        assertTrue("Expected at least 20 curated Sahihain hadiths", all.size >= 20)
        assertTrue(all.any { it.collection == HadithCollection.BUKHARI })
        assertTrue(all.any { it.collection == HadithCollection.MUSLIM })

        all.forEach { item ->
            assertTrue("Arabic text missing for ${item.id}", item.arabicText.isNotBlank())
            assertTrue("Arabic title missing for ${item.id}", item.titleAr.isNotBlank())
            assertTrue("English translation missing for ${item.id}", item.translationEn.isNotBlank())
            assertTrue("Uzbek translation missing for ${item.id}", item.translationUz.isNotBlank())
            assertTrue("Russian translation missing for ${item.id}", item.translationRu.isNotBlank())
            assertTrue("Hadith number must be positive for ${item.id}", item.hadithNumber > 0)
            assertTrue(SahihainHadithCatalog.splitIntoGentlePhrases(item.arabicText).isNotEmpty())
        }
    }

    @Test
    fun sahihainOnlineService_parsesSectionAndPairsTranslations() {
        val arJson = """
            {
              "metadata": { "section": { "1": "كتاب بدء الوحي" } },
              "hadiths": [
                { "hadithnumber": 1, "text": "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ" },
                { "hadithnumber": 2, "text": "أَحْيَانًا يَأْتِينِي مِثْلَ صَلْصَلَةِ الجَرَسِ" }
              ]
            }
        """.trimIndent()
        val enJson = """
            {
              "hadiths": [
                { "hadithnumber": 1, "text": "Actions are judged by intentions." },
                { "hadithnumber": 2, "text": "Sometimes revelation comes like the ringing of a bell." }
              ]
            }
        """.trimIndent()

        val parsed = SahihainOnlineService.parseSectionJson(
            collection = HadithCollection.BUKHARI,
            bookNumber = 1,
            defaultBookTitleAr = "كتاب بدء الوحي",
            arJson = arJson,
            transJson = enJson,
            lang = AppLanguage.ENGLISH
        )

        assertEquals(2, parsed.size)
        assertEquals("bukhari_1", parsed[0].id)
        assertEquals(1, parsed[0].hadithNumber)
        assertEquals("كتاب بدء الوحي", parsed[0].bookTitleAr)
        assertEquals("Actions are judged by intentions.", parsed[0].translationEn)
    }

    @Test
    fun motivationEngine_buildsClozeQuizEvaluatesRecitationAndAdvancesRanks() {
        val sample = SahihainHadithCatalog.curatedMemorizationHadiths.first { it.id == "bukhari_5027" }
        val quiz = HadithMotivationEngine.buildClozeQuiz(sample.arabicText)
        assertTrue(quiz.blankIndices.isNotEmpty())
        assertTrue(quiz.optionBank.size >= quiz.expectedWords.size)

        val exactEval = HadithMotivationEngine.evaluateRecitation(
            expectedArabic = sample.arabicText,
            spokenArabic = "خيركم من تعلم القران وعلمه"
        )
        assertEquals(100, exactEval.accuracyPercent)
        assertTrue(exactEval.isPassed)

        val partialEval = HadithMotivationEngine.evaluateRecitation(
            expectedArabic = sample.arabicText,
            spokenArabic = "خيركم"
        )
        assertFalse(partialEval.isPassed)
        assertTrue(partialEval.praiseAr.isNotBlank())

        assertEquals("بذرة السُّنة", HadithMotivationEngine.resolveRank(0).titleAr)
        assertEquals("طالب الحديث اللطيف", HadithMotivationEngine.resolveRank(4).titleAr)
        assertEquals("نجم حُفّاظ الصحيحين", HadithMotivationEngine.resolveRank(24).titleAr)
    }

    @Test
    fun hadithMemorizationStore_persistsProgressStreaksXpAndCustomBookmarks() {
        val hadith = SahihainHadithCatalog.curatedMemorizationHadiths.first { it.id == "muslim_2699" }
        val saved = HadithMemorizationStore.saveToPersonalMemorizationList(context, hadith)
        assertEquals(1, saved.customSavedHadiths.size)
        assertEquals("muslim_2699", saved.customSavedHadiths.first().id)

        val goalUpdated = HadithMemorizationStore.setDailyGoal(context, 3)
        assertEquals(3, goalUpdated.dailyGoal)

        val afterMem = HadithMemorizationStore.markMemorizedOrReviewed(context, hadith, earnedStars = 3)
        assertTrue("muslim_2699" in afterMem.memorizedIds)
        assertEquals(3, afterMem.masteryStars["muslim_2699"])
        assertEquals(1, afterMem.streakDays)
        assertEquals(1, afterMem.todayMemorizedCount)
        assertEquals(hadith.difficulty.xpReward, afterMem.totalXp)

        // Reviewing again awards +15 XP
        val afterReview = HadithMemorizationStore.markMemorizedOrReviewed(context, hadith, earnedStars = 3)
        assertEquals(hadith.difficulty.xpReward + 15, afterReview.totalXp)
        assertEquals(2, afterReview.reviewCounts["muslim_2699"])
    }

    @Test
    fun hadithScheduleAndReviewEngine_buildsTimedPlanAndSpacedRepetitionQueue() {
        val now = 1_730_000_000_000L
        val pool = SahihainHadithCatalog.curatedMemorizationHadiths

        // Configure schedule: 2 Hadiths/day at 05:45 with daily reminder ON
        val schedProgress = HadithMemorizationStore.updateStudySchedule(
            context = context,
            dailyGoal = 2,
            studyHour = 5,
            studyMinute = 45,
            reminderEnabled = true
        )
        assertEquals(2, schedProgress.dailyGoal)
        assertEquals(5, schedProgress.studyHour)
        assertEquals(45, schedProgress.studyMinute)
        assertTrue(schedProgress.studyReminderEnabled)

        val plan = com.example.domain.hadith.HadithScheduleEngine.buildMemorizationSchedule(
            pool = pool,
            progress = schedProgress,
            nowMillis = now
        )
        assertEquals(pool.size, plan.remainingToMemorize)
        assertEquals("05:45", plan.upcomingDays.first().timeLabel)
        assertEquals(2, plan.upcomingDays.first().hadithsToMemorize.size)
        assertTrue(plan.upcomingDays.first().isToday)

        // Add custom user extra Hadith / Sunnah Matn
        val withCustom = HadithMemorizationStore.addUserCustomHadith(
            context = context,
            titleAr = "دعاء سيد الاستغفار",
            arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ خَلَقْتَنِي وَأَنَا عَبْدُكَ",
            narratorAr = "شداد بن أوس رضي الله عنه",
            sourceAr = "صحيح البخاري"
        )
        assertEquals(1, withCustom.customSavedHadiths.size)
        assertEquals("دعاء سيد الاستغفار", withCustom.customSavedHadiths.first().titleAr)

        // Memorize first Hadith, then fail a review check -> flagged as urgent priority
        val first = pool.first()
        HadithMemorizationStore.markMemorizedOrReviewed(context, first, earnedStars = 3, nowMillis = now)
        val afterWeak = HadithMemorizationStore.recordReviewCheck(context, first.id, rememberedWell = false, nowMillis = now)
        assertTrue(first.id in afterWeak.weakIds)

        val queue = com.example.domain.hadith.HadithScheduleEngine.computeReviewQueue(pool, afterWeak, nowMillis = now)
        assertEquals(1, queue.size)
        assertTrue(queue.first().isWeakPriority)
        assertTrue(queue.first().isDueNow)

        // Master it on review -> clears weak flag & advances mastery level
        val afterSolid = HadithMemorizationStore.recordReviewCheck(context, first.id, rememberedWell = true, nowMillis = now)
        assertFalse(first.id in afterSolid.weakIds)
        assertTrue((afterSolid.masteryLevels[first.id] ?: 0) >= 2)

        // Verify localized reminder copy for hadith_hifz alarm
        val (arTitle, arBody) = com.example.notifications.NoorAlarmScheduler.reminderCopy("hadith_hifz", AppLanguage.ARABIC)
        assertTrue(arTitle.contains("الحديث"))
        assertTrue(arBody.isNotBlank())
    }

    @Test
    fun hadithHardExamEngine_generatesAllTiersAndRecordsMissedItemsForUrgentReview() {
        val pool = SahihainHadithCatalog.curatedMemorizationHadiths

        com.example.domain.hadith.ExamDifficultyTier.entries.forEach { tier ->
            val questions = com.example.domain.hadith.HadithHardExamEngine.generateExam(
                pool = pool,
                tier = tier,
                seed = 42L
            )
            assertEquals("Wrong question count for ${tier.key}", tier.questionCount, questions.size)
            questions.forEach { q ->
                if (q.type == com.example.domain.hadith.HardQuestionType.STRICT_MEMORY_RECALL) {
                    assertTrue(q.expectedRecallText.isNotBlank())
                } else {
                    assertTrue("MCQ must have >= 3 options", q.options.size >= 3)
                    assertTrue(q.correctOptionIndex in q.options.indices)
                }
            }
        }

        val hardQuestions = com.example.domain.hadith.HadithHardExamEngine.generateExam(
            pool = pool,
            tier = com.example.domain.hadith.ExamDifficultyTier.HARD_HAFIZ,
            seed = 99L
        )
        assertTrue(hardQuestions.any { it.type == com.example.domain.hadith.HardQuestionType.SPOT_TAMPERED_WORD })
        assertTrue(hardQuestions.any { it.type == com.example.domain.hadith.HardQuestionType.STRICT_MEMORY_RECALL })

        val sampleMistake = com.example.domain.hadith.HardExamMistake(
            question = hardQuestions.first(),
            userAnswerLabel = "إجابة خاطئة",
            correctAnswerLabel = "الصواب"
        )
        val summary = com.example.domain.hadith.HadithHardExamEngine.evaluateSummary(
            tier = com.example.domain.hadith.ExamDifficultyTier.HARD_HAFIZ,
            correctCount = 9,
            totalAnswered = 10,
            mistakes = listOf(sampleMistake)
        )
        assertEquals(90, summary.scorePercent)
        assertTrue(summary.passed)

        val stored = HadithMemorizationStore.recordHardExamResult(
            context = context,
            scorePercent = summary.scorePercent,
            passed = summary.passed,
            xpEarned = summary.xpEarned,
            missedHadithIds = setOf(sampleMistake.question.hadith.id)
        )
        assertEquals(90, stored.bestHardExamScore)
        assertEquals(1, stored.hardExamsPassed)
        assertTrue(sampleMistake.question.hadith.id in stored.weakIds)
    }

    @Test
    fun masterMemorizerCustomExam_honorsManualHadithPicksTypesCountAndZeroMistakeMode() {
        val pool = SahihainHadithCatalog.curatedMemorizationHadiths
        val picked = setOf("bukhari_1", "muslim_223", "bukhari_6018")
        val config = com.example.domain.hadith.MasterExamConfig(
            tier = com.example.domain.hadith.ExamDifficultyTier.IJAZAH_EXTREME,
            scope = com.example.domain.hadith.MasterExamScope.CUSTOM_PICKED,
            selectedHadithIds = picked,
            allowedQuestionTypes = setOf(
                com.example.domain.hadith.HardQuestionType.SPOT_TAMPERED_WORD,
                com.example.domain.hadith.HardQuestionType.STRICT_MEMORY_RECALL
            ),
            customQuestionCount = 6,
            timerEnabled = false,
            strictZeroMistakeMode = true
        )

        assertEquals(1, config.effectiveHearts)
        assertEquals(95, config.effectivePassThreshold)

        val generated = com.example.domain.hadith.HadithHardExamEngine.generateCustomExam(
            allPool = pool,
            memorizedIds = emptySet(),
            config = config,
            seed = 77L
        )
        assertEquals(6, generated.size)
        generated.forEach { q ->
            assertTrue("Question hadith ${q.hadith.id} must be in manual picks", q.hadith.id in picked)
            assertTrue(
                "Question type ${q.type} must be in allowed set",
                q.type in config.allowedQuestionTypes
            )
        }

        val bukhariOnly = com.example.domain.hadith.HadithHardExamEngine.generateCustomExam(
            allPool = pool,
            memorizedIds = emptySet(),
            config = com.example.domain.hadith.MasterExamConfig(
                scope = com.example.domain.hadith.MasterExamScope.BUKHARI_ONLY,
                customQuestionCount = 5
            ),
            seed = 11L
        )
        assertEquals(5, bukhariOnly.size)
        assertTrue(bukhariOnly.all { it.hadith.collection == HadithCollection.BUKHARI })
    }

    @Test
    fun sheikhHumanAudioService_resolvesRealHumanMp3TracksWithoutTts() {
        val metadataJson = """
            {
              "files": [
                { "name": "01_الحديث_الأول.mp3" },
                { "name": "03_بني_الإسلام.mp3" },
                { "name": "16_لا_تغضب.mp3" },
                { "name": "23_الطهور_شطر_الإيمان.mp3" },
                { "name": "cover.jpg" },
                { "name": "01_الحديث_الأول_64kb.mp3" }
              ]
            }
        """.trimIndent()
        val parsed = com.example.data.remote.SheikhHadithAudioService.parseMp3FilesFromArchiveMetadata(metadataJson)
        assertEquals(4, parsed.size)
        assertFalse(parsed.any { it.contains("_64kb") })

        val bukhari1 = SahihainHadithCatalog.curatedMemorizationHadiths.first { it.id == "bukhari_1" }
        assertEquals(
            com.example.data.remote.SheikhHadithReciter.NAWAWI_PER_HADITH,
            com.example.data.remote.SheikhHadithAudioService.recommendedReciterFor(bukhari1)
        )
        val track1 = com.example.data.remote.SheikhHadithAudioService.selectBestTrack(
            hadith = bukhari1,
            reciter = com.example.data.remote.SheikhHadithReciter.NAWAWI_PER_HADITH,
            availableMp3Files = parsed
        )
        assertTrue(track1 != null && track1.isExactHadithMatch)
        assertTrue(track1!!.fileName.startsWith("01_"))
        assertTrue(track1.streamUrl.startsWith("https://archive.org/download/nawawi_Book-audio-mp3/"))

        val muslim223 = SahihainHadithCatalog.curatedMemorizationHadiths.first { it.id == "muslim_223" }
        val track23 = com.example.data.remote.SheikhHadithAudioService.selectBestTrack(
            hadith = muslim223,
            reciter = com.example.data.remote.SheikhHadithReciter.NAWAWI_PER_HADITH,
            availableMp3Files = parsed
        )
        assertTrue(track23 != null && track23.fileName.startsWith("23_"))
    }
}
