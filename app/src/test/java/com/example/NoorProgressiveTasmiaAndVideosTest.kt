package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.RecitationMistakeSoundPlayer
import com.example.data.local.catalog.IslamicVideoCatalog
import com.example.data.local.catalog.IslamicVideoCategory
import com.example.data.local.catalog.IslamicVideoItem
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.data.quran.IslamicVideoRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.QuranReciter
import com.example.domain.model.QuranVerse
import com.example.domain.quran.ProgressiveRecitationTracker
import com.example.ui.i18n.L10n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorProgressiveTasmiaAndVideosTest {

    @Test
    fun progressiveTracker_revealsWordByWord_andFreezesWithMistakeAlertOnWrongWord() {
        val fatihah = SurahCatalog.getBundledSurahVerses(1, QuranReciter.YASSER_AL_DOSARI)!!
        val tracker = ProgressiveRecitationTracker()

        val initial = tracker.loadVerses(
            verses = fatihah,
            titleAr = "سورة الفاتحة",
            titleEn = "Surah Al-Fatihah"
        )
        assertTrue(initial.totalWords >= 28)
        assertEquals(0, initial.revealedCount)
        assertEquals(0, initial.mistakeCount)
        assertFalse(initial.isCompleted)

        // Step 1: Recite Ayah 1 cleanly ("بسم الله الرحمن الرحيم")
        val afterAyah1 = tracker.processTranscript("بسم الله الرحمن الرحيم", isPartialStreaming = false)
        assertEquals(4, afterAyah1.revealedCount)
        assertEquals(0, afterAyah1.mistakeCount)
        assertFalse(afterAyah1.isMistakeActive)

        // Step 2: Recite Ayah 2 with an intentional wrong word at the end ("الحمد لله رب الكافرين")
        val afterMistake = tracker.processTranscript(
            "بسم الله الرحمن الرحيم الحمد لله رب الكافرين",
            isPartialStreaming = false
        )
        // "الحمد", "لله", "رب" succeed (4 + 3 = 7), "الكافرين" MUST NOT advance cursor beyond 7
        assertEquals(7, afterMistake.revealedCount)
        assertEquals(1, afterMistake.mistakeCount)
        assertEquals(1, afterMistake.mistakeEventId)
        assertTrue(afterMistake.isMistakeActive)
        assertEquals(2, afterMistake.lastMistakeAyah)

        // Step 3: Correct the mistake word ("العالمين") and continue writing cleanly
        val afterCorrection = tracker.processTranscript(
            "بسم الله الرحمن الرحيم الحمد لله رب الكافرين العالمين",
            isPartialStreaming = false
        )
        assertEquals(8, afterCorrection.revealedCount)
        assertFalse(afterCorrection.isMistakeActive)
        assertEquals(1, afterCorrection.mistakeCount)
    }

    @Test
    fun progressiveTracker_partialPrefixDoesNotFalseTriggerBeforeWordFinishes() {
        val fatihah = SurahCatalog.getBundledSurahVerses(1, QuranReciter.YASSER_AL_DOSARI)!!
        val tracker = ProgressiveRecitationTracker()
        tracker.loadVerses(fatihah, "سورة الفاتحة", "Al-Fatihah")

        // Streaming partial transcript stops mid-word on "الرح" before completing "الرحمن"
        val partialState = tracker.processTranscript("بسم الله الرح", isPartialStreaming = true)
        assertEquals(2, partialState.revealedCount)
        assertEquals(0, partialState.mistakeCount)

        // Once user completes "الرحمن الرحيم", it writes smoothly without false mistake alert
        val completedPartial = tracker.processTranscript("بسم الله الرحمن الرحيم", isPartialStreaming = false)
        assertEquals(4, completedPartial.revealedCount)
        assertEquals(0, completedPartial.mistakeCount)
    }

    @Test
    fun progressiveTracker_zeroLagMultiHypothesisAndQuranicPhoneticVariants_stayAccurateWithoutFalseAlerts() {
        val fatihah = SurahCatalog.getBundledSurahVerses(1, QuranReciter.YASSER_AL_DOSARI)!!
        val tracker = ProgressiveRecitationTracker()
        tracker.loadVerses(fatihah, "سورة الفاتحة", "Al-Fatihah")

        // 1) Partial frame has an unstable trailing mishearing ("بالك") while STT is mid-word -> MUST NOT beep falsely!
        val unstablePartial = tracker.processLiveRecognition(
            committedTranscript = "",
            activeHypotheses = listOf("باسم الله الرحمن الرحيم الحمد الله رب العالمين الرحمن الرحيم بالك"),
            isFinalResult = false
        )
        // All 10 preceding words ("بسم الله الرحمن الرحيم الحمد لله رب العالمين الرحمن الرحيم") write IMMEDIATELY (0ms lag)!
        assertEquals(10, unstablePartial.revealedCount)
        assertEquals(0, unstablePartial.mistakeCount)
        assertFalse(unstablePartial.isMistakeActive)

        // 2) Next segment finalizes with hypothesis #1 slightly off, hypothesis #2 accurate -> picks best candidate!
        val multiHypFinal = tracker.processLiveRecognition(
            committedTranscript = "",
            activeHypotheses = listOf(
                "بسم الله الرحمن الرحيم الحمد لله رب العالمين الرحمن الرحيم بالك يوم الدين",
                "بسم الله الرحمن الرحيم الحمد لله رب العالمين الرحمن الرحيم ملك يوم الدين"
            ),
            isFinalResult = true
        )
        assertEquals(13, multiHypFinal.revealedCount)
        assertEquals(0, multiHypFinal.mistakeCount)

        // 3) Next continuous segment continues seamlessly with common STT variants ("السراط", "الظالين")
        val nextSegment = tracker.processLiveRecognition(
            committedTranscript = "بسم الله الرحمن الرحيم الحمد لله رب العالمين الرحمن الرحيم بالك يوم الدين",
            activeHypotheses = listOf("اياك نعبد واياك نستعين اهدنا السراط المستقيم صراط الذين انعمت عليهم غير المغضوب عليهم ولا الظالين"),
            isFinalResult = true
        )
        assertTrue("Full Al-Fatihah should complete accurately", nextSegment.isCompleted)
        assertEquals(0, nextSegment.mistakeCount)
    }

    @Test
    fun progressiveTracker_supportsMultiSurahMushafPage604ToCompletion() {
        val ikhlas = SurahCatalog.getBundledSurahVerses(112, QuranReciter.YASSER_AL_DOSARI)!!
        val falaq = SurahCatalog.getBundledSurahVerses(113, QuranReciter.YASSER_AL_DOSARI)!!
        val nas = SurahCatalog.getBundledSurahVerses(114, QuranReciter.YASSER_AL_DOSARI)!!
        val page604Verses = (ikhlas + falaq + nas)

        val tracker = ProgressiveRecitationTracker()
        val loaded = tracker.loadVerses(
            verses = page604Verses,
            titleAr = "صفحة 604 — الإخلاص · الفلق · الناس",
            titleEn = "Page 604 — Al-Ikhlas · Al-Falaq · An-Nas"
        )
        // Confirm all 3 Surahs on Page 604 are flagged with Surah header markers
        val surahHeaderCount = loaded.words.count { it.isFirstWordOfSurah }
        assertEquals(3, surahHeaderCount)

        // Speak every verse cleanly (simulating full page recitation)
        val fullSpoken = page604Verses.joinToString(" ") { it.textUthmani }
        val completed = tracker.processTranscript(fullSpoken, isPartialStreaming = false)
        assertTrue(completed.isCompleted)
        assertEquals(completed.totalWords, completed.revealedCount)
        assertEquals(0, completed.mistakeCount)

        val resetState = tracker.reset()
        assertEquals(0, resetState.revealedCount)
        assertFalse(resetState.isCompleted)
    }

    @Test
    fun mushafPageCatalog_coversAll114SurahsAcrossAll604Pages() {
        assertEquals(1, SurahCatalog.allSurahs.first().number)
        assertEquals(114, SurahCatalog.allSurahs.last().number)
        assertEquals(114, SurahCatalog.allSurahs.size)

        for (page in 1..MadinahMushafPageCatalog.TOTAL_PAGES) {
            val meta = MadinahMushafPageCatalog.pageMeta(page)
            assertTrue("Page $page must map to at least one Surah", meta.surahsOnPage.isNotEmpty())
            assertTrue(meta.juzNumber in 1..30)
        }
        val page604 = MadinahMushafPageCatalog.pageMeta(604)
        assertTrue(page604.surahsOnPage.map { it.number }.containsAll(listOf(112, 113, 114)))
    }

    @Test
    fun mistakeSoundPlayer_tracksTriggersAndRespectsMuteToggle() {
        val player = RecitationMistakeSoundPlayer()
        assertEquals(0, player.playedCountForTest)
        assertFalse(player.isMuted())

        player.playMistakeAlert()
        assertEquals(1, player.playedCountForTest)

        player.setMuted(true)
        assertTrue(player.isMuted())
        Thread.sleep(240L)
        player.playMistakeAlert()
        // Should NOT play while muted
        assertEquals(1, player.playedCountForTest)
        player.release()
    }

    @Test
    fun islamicVideoRepository_parsesArchiveMetadataDirectCdnUrlsAndPersistsUserVideos() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val collection = IslamicVideoCatalog.curatedCollections.first { it.category == IslamicVideoCategory.QURAN_LESSONS }
        val sampleJson = """
            {
              "server": "ia801500.us.archive.org",
              "dir": "/19/items/${collection.archiveItemId}",
              "files": [
                {"name": "lesson_02_harakat.mp4", "length": "325"},
                {"name": "lesson_02_harakat.ia.mp4", "length": "325"},
                {"name": "lesson_01_letters.mp4", "length": "240"},
                {"name": "cover.jpg", "length": ""}
              ]
            }
        """.trimIndent()

        val episodes = IslamicVideoRepository.parseArchiveMetadataJson(collection.archiveItemId, sampleJson, collection)
        assertEquals(2, episodes.size) // Deduplicated .ia.mp4 and ignored .jpg
        assertEquals(
            "https://ia801500.us.archive.org/19/items/${collection.archiveItemId}/lesson_01_letters.mp4",
            episodes[0].streamUrl
        )
        assertEquals("4:00", episodes[0].durationLabel)
        assertEquals(
            "https://ia801500.us.archive.org/19/items/${collection.archiveItemId}/lesson_02_harakat.mp4",
            episodes[1].streamUrl
        )
        assertEquals("5:25", episodes[1].durationLabel)

        val repo = IslamicVideoRepository(context)
        val added = repo.addUserVideo(
            IslamicVideoItem(
                id = "local_vid_1",
                collectionId = "user_saved",
                titleAr = "تجويد سورة الملك",
                titleEn = "Tajweed Lesson Surah Al-Mulk",
                subtitleAr = "فيديو محلي",
                subtitleEn = "Device Video",
                category = IslamicVideoCategory.MY_VIDEOS,
                streamUrl = "content://media/external/video/media/42",
                isLocalUri = true
            )
        )
        assertEquals(1, added.size)
        assertEquals(1, IslamicVideoRepository(context).getUserVideos().size)
        val afterRemove = repo.removeUserVideo("local_vid_1")
        assertTrue(afterRemove.isEmpty())
    }

    @Test
    fun islamicVideoCatalog_containsQuranLessonsAndIslamicCartoons() {
        val cats = IslamicVideoCatalog.curatedCollections.map { it.category }.toSet()
        assertTrue(IslamicVideoCategory.QURAN_LESSONS in cats)
        assertTrue(IslamicVideoCategory.ISLAMIC_CARTOONS in cats)
        assertTrue(IslamicVideoCategory.PROPHETS_STORIES in cats)
        assertTrue(IslamicVideoCatalog.curatedCollections.all { it.archiveItemId.isNotBlank() && it.isKidsSafe })
    }

    @Test
    fun uzbekLocalization_coversNewVideosAndProgressiveTasmiaStrings() {
        assertEquals("Sahifa bo'yicha (1–604)", L10n.pick(AppLanguage.UZBEK, "حسب الصفحة", "By Page (1–604)"))
        assertEquals("Aytganda yozish", L10n.pick(AppLanguage.UZBEK, "يكتب وراي", "Write-As-Recite"))
        assertEquals("NOOR islomiy videolari", L10n.pick(AppLanguage.UZBEK, "فيديوهات نور", "NOOR Islamic Videos"))
        assertEquals("Islomiy multfilmlar", L10n.pick(AppLanguage.UZBEK, "كرتون إسلامي", "Islamic Cartoons"))
    }

    @Test
    fun smartShatibiyyah_handlesAlBaqarahMuanaqahWaqfSignsHurufMuqattaatAndPauseContinuationsWithZeroErrors() {
        val baqarahOpening = listOf(
            QuranVerse(
                globalNumber = 8,
                surahNumber = 2,
                numberInSurah = 1,
                textUthmani = "الم",
                tafsirAr = "",
                audioUrl = "",
                pageNumber = 2
            ),
            QuranVerse(
                globalNumber = 9,
                surahNumber = 2,
                numberInSurah = 2,
                textUthmani = "ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ",
                tafsirAr = "",
                audioUrl = "",
                pageNumber = 2
            ),
            QuranVerse(
                globalNumber = 10,
                surahNumber = 2,
                numberInSurah = 3,
                textUthmani = "الَّذِينَ يُؤْمِنُونَ بِالْغَيْبِ وَيُقِيمُونَ الصَّلَاةَ وَمِمَّا رَزَقْنَاهُمْ يُنفِقُونَ",
                tafsirAr = "",
                audioUrl = "",
                pageNumber = 2
            )
        )

        val tracker = ProgressiveRecitationTracker()
        val loaded = tracker.loadVerses(baqarahOpening, "سورة البقرة", "Al-Baqarah")

        // Critical Bug #1 check: standalone `ۛ` Mu'anaqah marks MUST NOT become expected words!
        // Ayah 1 (1 word) + Ayah 2 (7 real words, NOT 9!) + Ayah 3 (8 words) = 16 speakable words total
        assertEquals(16, loaded.totalWords)
        assertTrue(loaded.words[4].displayUthmani.contains("ۛ")) // visually preserved on رَيْبَ ۛ
        assertTrue(loaded.words[5].displayUthmani.contains("ۛ")) // visually preserved on فِيهِ ۛ

        // 1) Huruf Muqatta'at ("ألف لام ميم") + pause mid-ayah after "لا ريب"
        val seg1 = tracker.processLiveRecognition(
            committedTranscript = "",
            activeHypotheses = listOf("ألف لام ميم ذلك الكتاب لا ريب"),
            isFinalResult = true
        )
        assertEquals(5, seg1.revealedCount)
        assertEquals(0, seg1.mistakeCount)
        assertFalse(seg1.isMistakeActive)

        // 2) Reciter pauses (Waqf) then restarts by repeating "لا ريب" (Ibtida' overlap!) and finishing Ayah 2
        val seg2 = tracker.processLiveRecognition(
            committedTranscript = "ألف لام ميم ذلك الكتاب لا ريب",
            activeHypotheses = listOf("لا ريب فيه هدى للمتقين"),
            isFinalResult = true
        )
        assertEquals(8, seg2.revealedCount)
        assertEquals(0, seg2.mistakeCount)
        assertFalse(seg2.isMistakeActive)

        // 3) Reciter pauses again, then finishes Ayah 3 seamlessly even if Android repeats previous segment
        val seg3 = tracker.processLiveRecognition(
            committedTranscript = "ألف لام ميم ذلك الكتاب لا ريب لا ريب فيه هدى للمتقين",
            activeHypotheses = listOf("الذين يؤمنون بالغيب ويقيمون الصلاة ومما رزقناهم ينفقون"),
            isFinalResult = true
        )
        assertTrue("All 3 opening verses of Al-Baqarah should complete cleanly", seg3.isCompleted)
        assertEquals(0, seg3.mistakeCount)

        val report = tracker.finalizeStopSessionReport("ألف لام ميم ذلك الكتاب لا ريب فيه هدى للمتقين الذين يؤمنون بالغيب ويقيمون الصلاة ومما رزقناهم ينفقون")
        assertEquals(100, report.accuracyPercent)
        assertTrue(report.mistakes.isEmpty())
        assertEquals(16, report.correctCount)
    }

    @Test
    fun smartShatibiyyah_autoRecoversFromSkippedOrSubstitutedWordAndGeneratesDetailedPostStopReport() {
        val baqarahAyah2And3 = listOf(
            QuranVerse(
                globalNumber = 9,
                surahNumber = 2,
                numberInSurah = 2,
                textUthmani = "ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ",
                tafsirAr = "",
                audioUrl = "",
                pageNumber = 2
            ),
            QuranVerse(
                globalNumber = 10,
                surahNumber = 2,
                numberInSurah = 3,
                textUthmani = "الَّذِينَ يُؤْمِنُونَ بِالْغَيْبِ وَيُقِيمُونَ الصَّلَاةَ وَمِمَّا رَزَقْنَاهُمْ يُنفِقُونَ",
                tafsirAr = "",
                audioUrl = "",
                pageNumber = 2
            )
        )

        val tracker = ProgressiveRecitationTracker()
        tracker.loadVerses(baqarahAyah2And3, "سورة البقرة", "Al-Baqarah")

        // User skips "فيه" ("ذلك الكتاب لا ريب هدى للمتقين") and substitutes "بالغيب" with "باليوم" then keeps reciting!
        val state = tracker.processTranscript(
            "ذلك الكتاب لا ريب هدى للمتقين الذين يؤمنون باليوم ويقيمون الصلاة",
            isPartialStreaming = false
        )

        // Must NOT deadlock at "فيه" or "بالغيب" — must recover and reveal all the way through "الصلاة" (12 words)!
        assertEquals(12, state.revealedCount)
        assertFalse("Should not remain stuck in active mistake after recovering", state.isMistakeActive)

        // Post-Stop Report must clearly show EVERY word + the exact 2 errors (1 skipped "فيه", 1 substituted "بالغيب")
        val report = tracker.finalizeStopSessionReport(
            "ذلك الكتاب لا ريب هدى للمتقين الذين يؤمنون باليوم ويقيمون الصلاة"
        )
        assertEquals(10, report.correctCount)
        assertEquals(1, report.skippedCount)
        assertEquals(1, report.mistakeCount)
        assertEquals(2, report.mistakes.size)
        assertEquals(com.example.domain.quran.WordTasmiaStatus.SKIPPED_OMITTED, report.mistakes[0].status)
        assertTrue(report.mistakes[0].expectedUthmani.contains("فِيهِ"))
        assertEquals(com.example.domain.quran.WordTasmiaStatus.MISTAKE_SUBSTITUTED, report.mistakes[1].status)
        assertTrue(report.mistakes[1].expectedUthmani.contains("بِالْغَيْبِ"))
        assertEquals("باليوم", report.mistakes[1].spokenWord)
        assertTrue("Report accuracy should reflect 10/12 (~83%)", report.accuracyPercent in 80..85)
        // Remaining 3 words of Ayah 3 ("وَمِمَّا رَزَقْنَاهُمْ يُنفِقُونَ") included as HIDDEN context for where user stopped
        assertEquals(15, report.wordReviews.size)
        assertEquals(com.example.domain.quran.WordTasmiaStatus.HIDDEN, report.wordReviews.last().status)
    }

    @Test
    fun tajweedAndVoiceClarityEngine_detectsAuthenticRulesMakhrajMistakesAndSessionClarity() {
        val sampleVerses = listOf(
            QuranVerse(
                globalNumber = 6,
                surahNumber = 1,
                numberInSurah = 6,
                textUthmani = "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
                tafsirAr = "",
                audioUrl = "",
                pageNumber = 1
            ),
            QuranVerse(
                globalNumber = 7,
                surahNumber = 1,
                numberInSurah = 7,
                textUthmani = "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ",
                tafsirAr = "",
                audioUrl = "",
                pageNumber = 1
            ),
            QuranVerse(
                globalNumber = 9,
                surahNumber = 2,
                numberInSurah = 2,
                textUthmani = "ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ",
                tafsirAr = "",
                audioUrl = "",
                pageNumber = 2
            ),
            QuranVerse(
                globalNumber = 10,
                surahNumber = 2,
                numberInSurah = 3,
                textUthmani = "وَمِمَّا رَزَقْنَاهُمْ يُنفِقُونَ",
                tafsirAr = "",
                audioUrl = "",
                pageNumber = 2
            )
        )

        val tracker = ProgressiveRecitationTracker()
        val loaded = tracker.loadVerses(sampleVerses, "الفاتحة والبقرة", "Fatihah & Baqarah")

        // Verify authentic rule detection directly on canonical Uthmani words
        val hudaWord = loaded.words.first { it.displayUthmani.contains("هُدًى") }
        val muttaqinWord = loaded.words[hudaWord.globalIndex + 1]
        val idghamRules = com.example.domain.quran.QuranTajweedAnalyzer.detectWordRules(hudaWord, muttaqinWord)
        assertTrue(
            "Should detect Idgham between هُدًى and لِّلْمُتَّقِينَ",
            idghamRules.any { it.ruleType == com.example.domain.quran.TajweedRuleType.IDGHAM }
        )

        val mimmaWord = loaded.words.first { it.displayUthmani.contains("وَمِمَّا") }
        assertTrue(
            "Should detect Ghunnah Mushaddadah on مّ in وَمِمَّا",
            com.example.domain.quran.QuranTajweedAnalyzer.detectWordRules(mimmaWord)
                .any { it.ruleType == com.example.domain.quran.TajweedRuleType.GHUNNAH }
        )

        val yunfiqunWord = loaded.words.first { it.displayUthmani.contains("يُنفِقُونَ") }
        assertTrue(
            "Should detect Ikhfa Haqiqi on ن+ف in يُنفِقُونَ",
            com.example.domain.quran.QuranTajweedAnalyzer.detectWordRules(yunfiqunWord)
                .any { it.ruleType == com.example.domain.quran.TajweedRuleType.IKHFA }
        )

        val qalqalahWord = loaded.words.first { it.displayUthmani.contains("رَزَقْنَاهُمْ") }
        assertTrue(
            "Should detect Qalqalah on قْ in رَزَقْنَاهُمْ",
            com.example.domain.quran.QuranTajweedAnalyzer.detectWordRules(qalqalahWord)
                .any { it.ruleType == com.example.domain.quran.TajweedRuleType.QALQALAH }
        )

        // Verify Makhraj/Tafkheem mismatch detection: "السراط" instead of "الصِّرَاطَ" & "الظالين" instead of "الضَّالِّينَ"
        val siratWord = loaded.words.first { it.displayUthmani.contains("الصِّرَاطَ") }
        val sadMismatch = com.example.domain.quran.QuranTajweedAnalyzer.detectMakhrajTafkheemMismatch(siratWord, "السراط")
        assertTrue(sadMismatch != null && sadMismatch.ruleType == com.example.domain.quran.TajweedRuleType.MAKHRAJ_TAFKHEEM)

        val dallinWord = loaded.words.first { it.displayUthmani.contains("الضَّالِّينَ") }
        val dadMismatch = com.example.domain.quran.QuranTajweedAnalyzer.detectMakhrajTafkheemMismatch(dallinWord, "الظالين")
        assertTrue(dadMismatch != null && dadMismatch.ruleType == com.example.domain.quran.TajweedRuleType.MAKHRAJ_TAFKHEEM)

        // Verify live voice clarity scoring & Post-Stop Tajweed Audit attachment
        val crystalClear = com.example.domain.quran.QuranTajweedAnalyzer.evaluateLiveVoiceClarity(
            rmsNormalized = 0.65f,
            recognitionConfidence = 0.94f,
            isSpeakingActive = true
        )
        assertTrue("Good mic RMS + high confidence must produce >= 85% clarity", crystalClear.scorePercent >= 85)
        assertTrue(crystalClear.isGood)

        tracker.recordVoiceClaritySample(crystalClear.scorePercent)
        tracker.recordVoiceClaritySample(90)
        tracker.processTranscript(
            "اهدنا السراط المستقيم صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الظالين",
            isPartialStreaming = false
        )
        val report = tracker.finalizeStopSessionReport(
            "اهدنا السراط المستقيم صراط الذين أنعمت عليهم غير المغضوب عليهم ولا الظالين"
        )
        assertTrue("Session report should preserve averaged Voice Clarity %", report.tajweedAudit.voiceClarityPercent >= 85)
        assertTrue(
            "Post-stop Tajweed audit should surface Makhraj/Tafkheem cautions for السراط / الظالين",
            report.tajweedAudit.tajweedMistakesAndCautions.any {
                it.ruleType == com.example.domain.quran.TajweedRuleType.MAKHRAJ_TAFKHEEM
            }
        )
    }

    @Test
    fun appLauncherIconManager_mapsAllSixLuxuryPresetsAndPersistsSwitchCleanly() {
        assertEquals(6, com.example.util.NoorLauncherIconPreset.entries.size)
        assertEquals(
            com.example.util.NoorLauncherIconPreset.CLASSIC_EMERALD,
            com.example.util.NoorLauncherIconPreset.fromKey("unknown_key")
        )
        assertEquals(
            com.example.util.NoorLauncherIconPreset.ROYAL_KAABA,
            com.example.util.NoorLauncherIconPreset.fromKey("royal_kaaba")
        )
        assertEquals(
            com.example.util.NoorLauncherIconPreset.MADINAH_DOME,
            com.example.util.NoorLauncherIconPreset.fromKey("madinah_dome")
        )
        assertEquals(
            com.example.util.NoorLauncherIconPreset.RAMADAN_CRESCENT,
            com.example.util.NoorLauncherIconPreset.fromKey("ramadan_crescent")
        )
        assertEquals(
            com.example.util.NoorLauncherIconPreset.IMPERIAL_GOLD,
            com.example.util.NoorLauncherIconPreset.fromKey("imperial_gold")
        )
        assertEquals(
            com.example.util.NoorLauncherIconPreset.EMERALD_GOLD_STUDIO,
            com.example.util.NoorLauncherIconPreset.fromKey("emerald_gold_studio")
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(com.example.util.AppLauncherIconManager.applyPresetIfChanged(context, "royal_kaaba"))
        assertEquals(
            com.example.util.NoorLauncherIconPreset.ROYAL_KAABA,
            com.example.util.AppLauncherIconManager.getStoredPreset(context)
        )
        // Calling again with same key is a safe no-op
        assertFalse(com.example.util.AppLauncherIconManager.applyPresetIfChanged(context, "royal_kaaba"))
        // Switching to Ramadan Crescent succeeds cleanly
        assertTrue(com.example.util.AppLauncherIconManager.applyPresetIfChanged(context, "ramadan_crescent"))
        assertEquals(
            com.example.util.NoorLauncherIconPreset.RAMADAN_CRESCENT,
            com.example.util.AppLauncherIconManager.getStoredPreset(context)
        )
        // Restoring Classic Emerald works cleanly and remains default
        assertTrue(com.example.util.AppLauncherIconManager.applyPresetIfChanged(context, "classic_emerald"))
        assertEquals(
            com.example.util.NoorLauncherIconPreset.CLASSIC_EMERALD,
            com.example.util.AppLauncherIconManager.getStoredPreset(context)
        )

        // Verify Auto-Match Icon automatically switches the launch animation per icon!
        assertEquals(
            com.example.util.NoorLaunchAnimationStyle.RUB_EL_HIZB_3D,
            com.example.util.NoorLaunchAnimationStyle.resolveEffective("auto_icon", com.example.util.NoorLauncherIconPreset.CLASSIC_EMERALD)
        )
        assertEquals(
            com.example.util.NoorLaunchAnimationStyle.ROYAL_PORTAL_RAYS,
            com.example.util.NoorLaunchAnimationStyle.resolveEffective("auto_icon", com.example.util.NoorLauncherIconPreset.ROYAL_KAABA)
        )
        assertEquals(
            com.example.util.NoorLaunchAnimationStyle.MIHRAB_LOTUS_BLOOM,
            com.example.util.NoorLaunchAnimationStyle.resolveEffective("auto_icon", com.example.util.NoorLauncherIconPreset.MADINAH_DOME)
        )
        assertEquals(
            com.example.util.NoorLaunchAnimationStyle.CELESTIAL_ORBIT,
            com.example.util.NoorLaunchAnimationStyle.resolveEffective("auto_icon", com.example.util.NoorLauncherIconPreset.RAMADAN_CRESCENT)
        )
        assertEquals(
            com.example.util.NoorLaunchAnimationStyle.IMPERIAL_COIN_FLIP,
            com.example.util.NoorLaunchAnimationStyle.resolveEffective("auto_icon", com.example.util.NoorLauncherIconPreset.IMPERIAL_GOLD)
        )
        assertEquals(
            com.example.util.NoorLaunchAnimationStyle.SACRED_MANDALA,
            com.example.util.NoorLaunchAnimationStyle.resolveEffective("auto_icon", com.example.util.NoorLauncherIconPreset.EMERALD_GOLD_STUDIO)
        )

        // Verify explicit animation override & cold-start persistence
        assertEquals(7, com.example.util.NoorLaunchAnimationStyle.entries.size)
        com.example.util.AppLauncherIconManager.saveAnimationStyle(context, "sacred_mandala")
        assertEquals(
            com.example.util.NoorLaunchAnimationStyle.SACRED_MANDALA,
            com.example.util.AppLauncherIconManager.getStoredAnimationStyle(context)
        )
        assertEquals(
            com.example.util.NoorLaunchAnimationStyle.SACRED_MANDALA,
            com.example.util.NoorLaunchAnimationStyle.resolveEffective("sacred_mandala", com.example.util.NoorLauncherIconPreset.CLASSIC_EMERALD)
        )
        com.example.util.AppLauncherIconManager.resetMemoryCache()
    }
}
