package com.example

import com.example.domain.competition.AdminAwardStatus
import com.example.domain.competition.CompetitionCategory
import com.example.domain.competition.CompetitionDifficulty
import com.example.domain.competition.CompetitionResultStatus
import com.example.domain.competition.GrandCompetitionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoorGrandCompetitionsTest {

    @Test
    fun scholarlyQuestionBankHas52ValidDistinctQuestionsAcrossAllDomains() {
        val all = GrandCompetitionEngine.allQuestions
        assertTrue("Expected at least 50 scholarly questions, found ${all.size}", all.size >= 50)
        assertEquals("Question IDs must be unique", all.size, all.map { it.id }.toSet().size)

        val expectedDomains = listOf(
            CompetitionCategory.QURAN,
            CompetitionCategory.HADITH,
            CompetitionCategory.FIQH_AQEEDAH,
            CompetitionCategory.SEERAH_HISTORY
        )
        for (domain in expectedDomains) {
            val count = all.count { it.category == domain }
            assertTrue("Domain $domain should have at least 12 questions, got $count", count >= 12)
        }

        for (q in all) {
            assertTrue(q.questionAr.isNotBlank())
            assertTrue(q.questionEn.isNotBlank())
            assertEquals("Each question must have 4 Arabic options: ${q.id}", 4, q.optionsAr.size)
            assertEquals("Each question must have 4 English options: ${q.id}", 4, q.optionsEn.size)
            assertTrue("Valid correctIndex for ${q.id}", q.correctIndex in 0..3)
            assertTrue("Explanation required for ${q.id}", q.explanationAr.isNotBlank())
            assertTrue("Reference required for ${q.id}", q.referenceAr.isNotBlank())
        }
    }

    @Test
    fun buildQuestionSetReturnsExactUniqueCountPerCategory() {
        val quranSet = GrandCompetitionEngine.buildQuestionSet(
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.EXPERT,
            count = 10,
            seed = 42L
        )
        assertEquals(10, quranSet.size)
        assertEquals(10, quranSet.map { it.id }.toSet().size)
        assertTrue(quranSet.all { it.category == CompetitionCategory.QURAN })

        val mixedSet = GrandCompetitionEngine.buildQuestionSet(
            category = CompetitionCategory.MIXED_SCHOLARS,
            difficulty = CompetitionDifficulty.SCHOLAR,
            count = 12,
            seed = 99L
        )
        assertEquals(12, mixedSet.size)
        assertEquals(12, mixedSet.map { it.id }.toSet().size)
    }

    @Test
    fun strictPassFailGradingEnforcesThresholdAndHeartsDepletion() {
        // 1. Passing with honors (12/12 = 100% >= 80%)
        val honors = GrandCompetitionEngine.evaluateAttempt(
            correctCount = 12,
            totalQuestions = 12,
            passThresholdPercent = 80,
            difficulty = CompetitionDifficulty.SCHOLAR,
            heartsDepleted = false,
            durationSeconds = 95,
            maxCombo = 12,
            mistakes = emptyList()
        )
        assertTrue(honors.passed)
        assertEquals(CompetitionResultStatus.PASSED, honors.resultStatus)
        assertEquals(100, honors.scorePercent)
        assertTrue(honors.gradeLabelAr.contains("مرتبة الشرف"))
        assertTrue(honors.pointsEarned > 1500)

        // 2. Failing due to score below threshold (7/10 = 70% < 80%)
        val failedScore = GrandCompetitionEngine.evaluateAttempt(
            correctCount = 7,
            totalQuestions = 10,
            passThresholdPercent = 80,
            difficulty = CompetitionDifficulty.EXPERT,
            heartsDepleted = false,
            durationSeconds = 120,
            maxCombo = 3,
            mistakes = emptyList()
        )
        assertFalse(failedScore.passed)
        assertEquals(CompetitionResultStatus.FAILED, failedScore.resultStatus)
        assertEquals(70, failedScore.scorePercent)
        assertTrue(failedScore.gradeLabelAr.contains("راسب"))

        // 3. Failing automatically when hearts depleted even with high score
        val failedHearts = GrandCompetitionEngine.evaluateAttempt(
            correctCount = 9,
            totalQuestions = 10,
            passThresholdPercent = 80,
            difficulty = CompetitionDifficulty.HARD,
            heartsDepleted = true,
            durationSeconds = 80,
            maxCombo = 5,
            mistakes = emptyList()
        )
        assertFalse(failedHearts.passed)
        assertEquals(CompetitionResultStatus.FAILED, failedHearts.resultStatus)
        assertTrue(failedHearts.heartsDepleted)
        assertTrue(failedHearts.gradeLabelAr.contains("راسب"))
    }

    @Test
    fun builtInChampionshipsAndAwardStatusesAreWellFormed() {
        assertEquals(5, GrandCompetitionEngine.builtInCompetitions.size)
        for (tpl in GrandCompetitionEngine.builtInCompetitions) {
            assertTrue(tpl.passThresholdPercent in 70..95)
            assertTrue(tpl.questionCount in 8..15)
            assertTrue(tpl.secondsPerQuestion in 15..30)
            assertTrue(tpl.maxHearts in 2..4)
        }
        assertEquals(AdminAwardStatus.WINNER, AdminAwardStatus.fromKey("WINNER"))
        assertEquals(AdminAwardStatus.PENDING, AdminAwardStatus.fromKey("unknown"))
    }

    @Test
    fun contestantRegistrationRequiresValidNamePhoneAndEmail() {
        // Missing name
        assertTrue(GrandCompetitionEngine.validateContestantRegistration("", "+963984215420", "user@example.com") != null)
        // Missing or too-short phone
        assertTrue(GrandCompetitionEngine.validateContestantRegistration("أحمد", "1234", "user@example.com") != null)
        // Invalid email
        assertTrue(GrandCompetitionEngine.validateContestantRegistration("أحمد", "+963984215420", "not-an-email") != null)
        assertTrue(GrandCompetitionEngine.validateContestantRegistration("أحمد", "+963984215420", "user@domain") != null)
        // Valid registration with international phone & email
        assertEquals(
            null,
            GrandCompetitionEngine.validateContestantRegistration("أحمد محمد", "+963 984 215 420", "ahmad@noor.app")
        )
    }

    @Test
    fun winnerRanksAndCustomRewardsResolveCorrectly() {
        assertEquals("المركز الأول 🥇", GrandCompetitionEngine.formatRankLabelAr(1))
        assertEquals("المركز الثاني 🥈", GrandCompetitionEngine.formatRankLabelAr(2))
        assertEquals("المركز الثالث 🥉", GrandCompetitionEngine.formatRankLabelAr(3))
        assertEquals("المركز 12 🏅", GrandCompetitionEngine.formatRankLabelAr(12))

        val resolved = GrandCompetitionEngine.resolveRankRewards(
            winnersCount = 5,
            customRewards = listOf("٥٠٠ دولار", "٣٠٠ دولار"),
            fallbackPrize = "وسام التميز"
        )
        assertEquals(5, resolved.size)
        assertEquals("٥٠٠ دولار", resolved[0])
        assertEquals("٣٠٠ دولار", resolved[1])
        assertTrue(resolved[2].isNotBlank())
        assertTrue(resolved[4].contains("المركز الخامس"))
    }
}
