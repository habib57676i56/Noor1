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
        assertEquals(6, GrandCompetitionEngine.builtInCompetitions.size)
        val sahihainUltra = GrandCompetitionEngine.builtInCompetitions.first()
        assertEquals("builtin_sahihain_ultra_hard", sahihainUltra.id)
        assertEquals(CompetitionCategory.HADITH, sahihainUltra.category)
        assertEquals(CompetitionDifficulty.SCHOLAR, sahihainUltra.difficulty)
        assertEquals(15, sahihainUltra.questionCount)
        assertEquals(85, sahihainUltra.passThresholdPercent)
        for (tpl in GrandCompetitionEngine.builtInCompetitions) {
            assertTrue(tpl.passThresholdPercent in 70..95)
            assertTrue(tpl.questionCount in 8..20)
            assertTrue(tpl.secondsPerQuestion in 15..30)
            assertTrue(tpl.maxHearts in 2..4)
        }
        assertEquals(AdminAwardStatus.WINNER, AdminAwardStatus.fromKey("WINNER"))
        assertEquals(AdminAwardStatus.PENDING, AdminAwardStatus.fromKey("unknown"))
    }

    @Test
    fun ultraHardSahihainBankHasOver155TotalAndAllSpecializedDisciplines() {
        val all = GrandCompetitionEngine.allQuestions
        assertTrue("Expected >= 155 total scholarly questions, got ${all.size}", all.size >= 155)
        assertEquals("All question IDs must be unique", all.size, all.map { it.id }.toSet().size)

        val hadithCount = all.count { it.category == CompetitionCategory.HADITH }
        val quranCount = all.count { it.category == CompetitionCategory.QURAN }
        val fiqhCount = all.count { it.category == CompetitionCategory.FIQH_AQEEDAH }
        assertTrue("Expected >= 60 Sahihain/Hadith questions, got $hadithCount", hadithCount >= 60)
        assertTrue("Expected >= 40 Quran/Tajweed questions, got $quranCount", quranCount >= 40)
        assertTrue("Expected >= 32 Fiqh/Shar'i rulings questions, got $fiqhCount", fiqhCount >= 32)

        // Verify all 5 requested specialized sub-banks are present
        assertTrue(all.count { it.id.startsWith("hd_cmp_") } >= 10)
        assertTrue(all.count { it.id.startsWith("hd_nm_") } >= 8)
        assertTrue(all.count { it.id.startsWith("fq_hk_") } >= 16)
        assertTrue(all.count { it.id.startsWith("qr_cmp_") } >= 10)
        assertTrue(all.count { it.id.startsWith("qr_tjw_") } >= 12)

        // Verify buildQuestionSet actively draws from specialized subtopics in Quran, Hadith, and Fiqh
        val quranQuiz = GrandCompetitionEngine.buildQuestionSet(CompetitionCategory.QURAN, CompetitionDifficulty.SCHOLAR, 12, seed = 77L)
        assertTrue("Quran quiz must include verse completion", quranQuiz.any { it.id.startsWith("qr_cmp_") })
        assertTrue("Quran quiz must include Tajweed rulings", quranQuiz.any { it.id.startsWith("qr_tjw_") })

        val hadithQuiz = GrandCompetitionEngine.buildQuestionSet(CompetitionCategory.HADITH, CompetitionDifficulty.SCHOLAR, 15, seed = 88L)
        assertTrue("Hadith quiz must include Hadith completion", hadithQuiz.any { it.id.startsWith("hd_cmp_") })
        assertTrue("Hadith quiz must include narrator & Mukhrij", hadithQuiz.any { it.id.startsWith("hd_nm_") })

        val fiqhQuiz = GrandCompetitionEngine.buildQuestionSet(CompetitionCategory.FIQH_AQEEDAH, CompetitionDifficulty.SCHOLAR, 12, seed = 99L)
        assertTrue("Fiqh quiz must include Shar'i legal rulings", fiqhQuiz.any { it.id.startsWith("fq_hk_") })
    }

    @Test
    fun buildQuestionSetAutomaticallyShufflesOptionsAcrossAllFourRowsWithoutCorruptingAnswers() {
        val origById = GrandCompetitionEngine.allQuestions.associateBy { it.id }

        val setA = GrandCompetitionEngine.buildQuestionSet(
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            count = 16,
            seed = 123456L
        )
        assertEquals(16, setA.size)

        // 1. All 4 answer slots (0, 1, 2, 3) MUST be used — never stuck on row 0!
        val slotSet = setA.map { it.correctIndex }.toSet()
        assertEquals("Correct answers must be automatically balanced across all 4 slots", setOf(0, 1, 2, 3), slotSet)
        val slotCounts = setA.groupingBy { it.correctIndex }.eachCount()
        assertEquals(4, slotCounts[0])
        assertEquals(4, slotCounts[1])
        assertEquals(4, slotCounts[2])
        assertEquals(4, slotCounts[3])

        // 2. Exact correct Arabic & English option text MUST remain aligned with correctIndex
        for (q in setA) {
            val orig = origById.getValue(q.id)
            assertEquals(orig.optionsAr[orig.correctIndex], q.optionsAr[q.correctIndex])
            assertEquals(orig.optionsEn[orig.correctIndex], q.optionsEn[q.correctIndex])
            assertEquals(orig.optionsAr.toSet(), q.optionsAr.toSet())
            assertEquals(orig.optionsEn.toSet(), q.optionsEn.toSet())
        }

        // 3. Different seeds produce different correctIndex patterns
        val setB = GrandCompetitionEngine.buildQuestionSet(
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            count = 16,
            seed = 987654L
        )
        assertFalse(
            "Different attempts should shuffle differently",
            setA.map { it.id to it.correctIndex } == setB.map { it.id to it.correctIndex }
        )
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
