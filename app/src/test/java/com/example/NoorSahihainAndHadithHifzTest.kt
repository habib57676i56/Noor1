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
}
