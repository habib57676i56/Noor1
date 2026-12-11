package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.audio.LiveRecitationState
import com.example.audio.RecitationRecordingState
import com.example.audio.RecordingPlaybackState
import com.example.data.quran.AyahLineRegion
import com.example.data.quran.AyahPageRegion
import com.example.data.quran.CoordinatePrecision
import com.example.data.quran.MushafPageLayout
import com.example.data.quran.NormalizedRect
import com.example.data.quran.WordRegion
import com.example.domain.model.AppLanguage
import com.example.domain.quran.ExpectedPageWord
import com.example.domain.quran.MadinahMushafHifzVault
import com.example.domain.quran.MadinahMushafWordMapper
import com.example.domain.quran.MushafBlankMaskMode
import com.example.domain.quran.MushafHifzPageRecord
import com.example.domain.quran.MushafWordSlotStatus
import com.example.domain.quran.ProgressiveRecitationState
import com.example.domain.quran.ProgressiveSessionReport
import com.example.domain.quran.TasmiaMistakeEntry
import com.example.domain.quran.WordTasmiaStatus
import com.example.notifications.NoorAlarmReceiver
import com.example.security.NoorBiometricLockManager
import com.example.security.NoorEncryptedPrefs
import com.example.ui.i18n.LocalAppLanguage
import androidx.compose.ui.test.performTextReplacement
import com.example.domain.quran.MushafHifzPageNote
import com.example.domain.quran.MushafHifzSessionRecord
import com.example.domain.quran.MushafHifzVaultSecuritySummary
import com.example.ui.screens.MadinahMushafEncryptedNoteDialog
import com.example.ui.screens.MadinahMushafHifzBlankOverlay
import com.example.ui.screens.MadinahMushafHifzHud
import com.example.ui.screens.MadinahMushafHifzReportDialog
import com.example.ui.screens.MadinahMushafSessionHistoryDialog
import com.example.ui.screens.ecosystem.ProgressiveMushafDictationSection
import com.example.ui.theme.NoorTheme
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorMadinahMushafHifzTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        (context.applicationContext as? NoorApplication)?.cancelBackgroundStartupForTest()
        NoorAlarmReceiver.cancelPendingAsyncForTest()
        MadinahMushafHifzVault.clearAll(context)
    }

    @After
    fun tearDown() {
        NoorAlarmReceiver.cancelPendingAsyncForTest()
        MadinahMushafHifzVault.clearAll(context)
        NoorBiometricLockManager.setWipeOnExtremeBruteForce(context, false)
        NoorBiometricLockManager.clearCustomPin(context)
    }

    private fun sampleWordLayout(): MushafPageLayout {
        val header = AyahPageRegion(
            surahNumber = 112,
            ayahNumber = 0, // Decorative Surah header — must be skipped by Hifz mapper
            pageNumber = 604,
            lineRegions = listOf(
                AyahLineRegion(112, 0, 1, NormalizedRect(0.15f, 0.10f, 0.85f, 0.15f))
            )
        )
        val ayah1 = AyahPageRegion(
            surahNumber = 112,
            ayahNumber = 1,
            pageNumber = 604,
            lineRegions = listOf(
                AyahLineRegion(112, 1, 2, NormalizedRect(0.20f, 0.20f, 0.88f, 0.25f))
            ),
            words = listOf(
                WordRegion(112, 1, 1, "قُلْ", 2, NormalizedRect(0.74f, 0.20f, 0.88f, 0.25f)),
                WordRegion(112, 1, 2, "هُوَ", 2, NormalizedRect(0.58f, 0.20f, 0.72f, 0.25f)),
                WordRegion(112, 1, 3, "اللَّهُ", 2, NormalizedRect(0.40f, 0.20f, 0.56f, 0.25f)),
                WordRegion(112, 1, 4, "أَحَدٌ", 2, NormalizedRect(0.22f, 0.20f, 0.38f, 0.25f))
            ),
            endMarkerBounds = NormalizedRect(0.14f, 0.20f, 0.20f, 0.25f)
        )
        return MushafPageLayout(
            pageNumber = 604,
            imageWidth = 1024,
            imageHeight = 1656,
            precision = CoordinatePrecision.EXACT_GLYPH_DB,
            sourceLabelAr = "إحداثيات حروف المصحف الدقيقة",
            sourceLabelEn = "Exact Glyph Coordinates",
            ayahs = listOf(header, ayah1)
        )
    }

    private fun sampleExpectedWords(): List<ExpectedPageWord> = listOf(
        ExpectedPageWord(0, 112, 1, 0, "قُلْ", "قل", isLastWordOfAyah = false, isFirstWordOfSurah = true),
        ExpectedPageWord(1, 112, 1, 1, "هُوَ", "هو", isLastWordOfAyah = false, isFirstWordOfSurah = false),
        ExpectedPageWord(2, 112, 1, 2, "اللَّهُ", "الله", isLastWordOfAyah = false, isFirstWordOfSurah = false),
        ExpectedPageWord(3, 112, 1, 3, "أَحَدٌ", "احد", isLastWordOfAyah = true, isFirstWordOfSurah = false)
    )

    @Test
    fun wordMapper_smartGapsKeepsFirstWordAnchorAndSkipsHeaders() {
        val mixedAyahWords = listOf(
            ExpectedPageWord(0, 112, 2, 0, "اللَّهُ", "الله", isLastWordOfAyah = false, isFirstWordOfSurah = false),
            ExpectedPageWord(1, 112, 2, 1, "الصَّمَدُ", "الصمد", isLastWordOfAyah = false, isFirstWordOfSurah = false),
            ExpectedPageWord(2, 112, 2, 2, "اللَّهُ", "الله", isLastWordOfAyah = false, isFirstWordOfSurah = false),
            ExpectedPageWord(3, 112, 2, 3, "كَفُوًا", "كفوا", isLastWordOfAyah = true, isFirstWordOfSurah = false)
        )
        val mixedLayout = sampleWordLayout().let { base ->
            base.copy(
                ayahs = base.ayahs.map { reg ->
                    if (reg.ayahNumber == 1) {
                        reg.copy(
                            ayahNumber = 2,
                            words = reg.words.mapIndexed { idx, wr ->
                                wr.copy(ayahNumber = 2, textUthmani = mixedAyahWords[idx].displayUthmani)
                            }
                        )
                    } else reg
                }
            )
        }
        val slots = MadinahMushafWordMapper.mapPageToWordSlots(
            layout = mixedLayout,
            expectedWords = mixedAyahWords,
            mode = MushafBlankMaskMode.SMART_GAPS,
            progressiveState = ProgressiveRecitationState(words = mixedAyahWords, totalWords = 4)
        )
        assertEquals(4, slots.size)
        // First word of each ayah always remains visible as memory anchor
        assertEquals(MushafWordSlotStatus.VISIBLE, slots[0].status)
        // Key sacred anchor word "اللَّهُ" must never be masked even in SMART_GAPS
        assertEquals(MushafWordSlotStatus.VISIBLE, slots[2].status)
        // Non-anchor middle/ending words can still carry smart gaps
        assertTrue(slots.drop(1).any { it.status == MushafWordSlotStatus.VEILED_BLANK })
        // Decorative Surah header (ayah 0) was excluded
        assertTrue(slots.none { it.ayahNumber <= 0 })
    }

    @Test
    fun wordMapper_openBlanksModeNeverHidesMadaniScriptWords() {
        val progState = ProgressiveRecitationState(
            words = sampleExpectedWords(),
            revealedCount = 1,
            totalWords = 4,
            wordStatuses = mapOf(0 to WordTasmiaStatus.CORRECT)
        )
        val slots = MadinahMushafWordMapper.mapPageToWordSlots(
            layout = sampleWordLayout(),
            expectedWords = sampleExpectedWords(),
            mode = MushafBlankMaskMode.OPEN_BLANKS,
            progressiveState = progState,
            isLiveVoiceCursorActive = false
        )
        assertEquals(4, slots.size)
        assertEquals(MushafWordSlotStatus.REVEALED_CORRECT, slots[0].status)
        assertEquals(MushafWordSlotStatus.CURSOR_TARGET, slots[1].status)
        assertEquals(MushafWordSlotStatus.OPEN_TRACK_SLOT, slots[2].status)
        assertEquals(MushafWordSlotStatus.OPEN_TRACK_SLOT, slots[3].status)
        // OPEN_BLANKS guarantees zero solid veils over any word on the page
        assertTrue(slots.none { it.isMaskingText })
        assertTrue(slots[1].isNonBlockingMode)
        assertTrue(slots[2].isNonBlockingMode)
    }

    @Test
    fun wordMapper_progressiveModeTracksCorrectCursorMistakeAndTapPeek() {
        val progState = ProgressiveRecitationState(
            words = sampleExpectedWords(),
            revealedCount = 2,
            totalWords = 4,
            wordStatuses = mapOf(
                0 to WordTasmiaStatus.CORRECT,
                1 to WordTasmiaStatus.MISTAKE_SUBSTITUTED
            )
        )
        val slots = MadinahMushafWordMapper.mapPageToWordSlots(
            layout = sampleWordLayout(),
            expectedWords = sampleExpectedWords(),
            mode = MushafBlankMaskMode.PROGRESSIVE_WORDS,
            progressiveState = progState,
            peekedWordIndices = setOf(3),
            isLiveVoiceCursorActive = true
        )
        assertEquals(4, slots.size)
        assertEquals(MushafWordSlotStatus.REVEALED_CORRECT, slots[0].status)
        assertEquals(MushafWordSlotStatus.MISTAKE_ALERT, slots[1].status)
        assertEquals(MushafWordSlotStatus.CURSOR_TARGET, slots[2].status)
        assertEquals(MushafWordSlotStatus.REVEALED_HINT, slots[3].status)
        assertTrue(slots[3].isTapPeeked)

        // Tap hit-testing finds exact veiled word box at center of slot 2 ("اللَّهُ")
        val tapped = MadinahMushafWordMapper.findTappedWordSlot(slots, 0.48f, 0.225f)
        assertNotNull(tapped)
        assertEquals(2, tapped!!.globalIndex)
    }

    @Test
    fun wordMapper_offlineFallbackSlicesLineRegionsRtlWithoutTouchingEndMarker() {
        val endMarker = NormalizedRect(0.10f, 0.30f, 0.18f, 0.36f)
        val lineOnlyLayout = MushafPageLayout(
            pageNumber = 112,
            imageWidth = 1024,
            imageHeight = 1656,
            precision = CoordinatePrecision.EXACT_LINE_LAYOUT_API,
            sourceLabelAr = "تخطيط الأسطر",
            sourceLabelEn = "Line Layout",
            ayahs = listOf(
                AyahPageRegion(
                    surahNumber = 112,
                    ayahNumber = 1,
                    pageNumber = 112,
                    lineRegions = listOf(
                        AyahLineRegion(112, 1, 3, NormalizedRect(0.11f, 0.30f, 0.88f, 0.36f))
                    ),
                    words = emptyList(),
                    endMarkerBounds = endMarker
                )
            )
        )
        val slots = MadinahMushafWordMapper.mapPageToWordSlots(
            layout = lineOnlyLayout,
            expectedWords = sampleExpectedWords(),
            mode = MushafBlankMaskMode.HIDE_ALL_WORDS,
            progressiveState = ProgressiveRecitationState(words = sampleExpectedWords(), totalWords = 4)
        )
        assertEquals(4, slots.size)
        // RTL ordering: word 0 sits furthest right, decreasing leftward
        for (i in 0 until slots.lastIndex) {
            assertTrue("Word $i should be to the right of word ${i + 1}", slots[i].bounds.centerX > slots[i + 1].bounds.centerX)
        }
        // Must not cover end-of-Ayah medallion circle
        assertTrue(slots.all { it.bounds.left >= endMarker.right - 0.005f })
    }

    @Test
    fun madinahMushafHifzVault_sealsAndDetectsTamperingAndWipesOnBruteForce() {
        val rec = MadinahMushafHifzVault.recordPageMastery(
            context = context,
            pageNumber = 604,
            accuracyPercent = 94,
            modeKey = MushafBlankMaskMode.PROGRESSIVE_WORDS.key,
            completedAtMillis = 1_765_000_000_000L
        )
        assertTrue(rec.integrityVerified)
        assertEquals(94, rec.bestAccuracyPercent)
        assertEquals(1, MadinahMushafHifzVault.getMasteredPageCount(context))

        // Tamper JSON without updating HMAC
        val prefs = NoorEncryptedPrefs.open(context, MadinahMushafHifzVault.PREF_FILE)
        val raw = prefs.getString("mastered_pages_json_v1", "")
        val arr = JSONArray(raw)
        arr.getJSONObject(0).put("acc", 100)
        prefs.putString("mastered_pages_json_v1", arr.toString())

        val tampered = MadinahMushafHifzVault.getPageRecord(context, 604)
        assertNotNull(tampered)
        assertFalse("Tampered accuracy must invalidate HKDF HMAC seal", tampered!!.integrityVerified)
        assertEquals(0, MadinahMushafHifzVault.getMasteredPageCount(context))

        // Restore valid record and trigger brute-force PIN wipe
        MadinahMushafHifzVault.recordPageMastery(context, 1, 98, "SMART_GAPS", 1_765_000_001_000L)
        assertEquals(1, MadinahMushafHifzVault.getMasteredPageCount(context))

        NoorBiometricLockManager.setCustomPin(context, "2468")
        NoorBiometricLockManager.setWipeOnExtremeBruteForce(context, true)
        val now = 1_770_000_000_000L
        repeat(NoorBiometricLockManager.MAX_WIPE_PIN_ATTEMPTS) { i ->
            NoorBiometricLockManager.verifyCustomPinAt(context, "9999", now + i * 200_000L)
        }
        assertNull(
            "Brute-force wipe must clear noor_mushaf_hifz_vault",
            MadinahMushafHifzVault.getPageRecord(context, 1)
        )
    }

    @Test
    fun madinahMushafHifzVault_encryptedNotesDetectTamperAndDeleteCleanly() {
        val saved = MadinahMushafHifzVault.savePageNote(
            context = context,
            pageNumber = 604,
            noteText = "انتبه لمدّ الصلة والقلقلة في أَحَدٌ",
            updatedAtMillis = 1_766_000_000_000L
        )
        assertNotNull(saved)
        assertTrue(saved!!.integrityVerified)
        assertEquals("انتبه لمدّ الصلة والقلقلة في أَحَدٌ", MadinahMushafHifzVault.getPageNote(context, 604)?.noteText)

        // Tamper JSON note text without recalculating HKDF HMAC
        val prefs = NoorEncryptedPrefs.open(context, MadinahMushafHifzVault.PREF_FILE)
        val raw = prefs.getString("mushaf_page_notes_json_v1", "")
        val arr = JSONArray(raw)
        arr.getJSONObject(0).put("txt", "tampered text")
        prefs.putString("mushaf_page_notes_json_v1", arr.toString())

        val tampered = MadinahMushafHifzVault.getPageNote(context, 604)
        assertNotNull(tampered)
        assertFalse("Tampered note must invalidate HKDF HMAC seal", tampered!!.integrityVerified)

        // Clearing note deletes entry
        assertNull(MadinahMushafHifzVault.savePageNote(context, 604, ""))
        assertNull(MadinahMushafHifzVault.getPageNote(context, 604))
    }

    @Test
    fun madinahMushafHifzHudAndOverlay_switchModesTriggerHintAndRenderReport() {
        var activeMode = MushafBlankMaskMode.OPEN_BLANKS
        var hintCount = 0
        var closeCount = 0
        var recCount = 0
        var playRecCount = 0
        var noteDialogCount = 0

        composeRule.mainClock.autoAdvance = false
        val slots = MadinahMushafWordMapper.mapPageToWordSlots(
            layout = sampleWordLayout(),
            expectedWords = sampleExpectedWords(),
            mode = MushafBlankMaskMode.OPEN_BLANKS,
            progressiveState = ProgressiveRecitationState(words = sampleExpectedWords(), totalWords = 4),
            isLiveVoiceCursorActive = true
        )

        composeRule.setContent {
            NoorTheme {
                CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                    Box(modifier = Modifier.size(412.dp, 820.dp)) {
                        MadinahMushafHifzBlankOverlay(
                            wordSlots = slots,
                            layout = sampleWordLayout(),
                            imageWidth = 1024,
                            imageHeight = 1656,
                            nightMode = false,
                            paperTintColor = Color(0xFFFAF0CA)
                        )
                        MadinahMushafHifzHud(
                            pageNumber = 604,
                            maskMode = activeMode,
                            progressiveState = ProgressiveRecitationState(
                                words = sampleExpectedWords(),
                                revealedCount = 1,
                                totalWords = 4,
                                currentSurahNumber = 112,
                                currentAyahNumber = 1
                            ),
                            liveState = LiveRecitationState(),
                            recState = RecitationRecordingState(),
                            playbackState = RecordingPlaybackState(),
                            latestRecordingPath = "/tmp/sample.m4a",
                            latestRecordingLabel = "تشغيل آخر تسجيل",
                            mistakeSoundEnabled = true,
                            masteredRecord = MushafHifzPageRecord(604, 95, "OPEN_BLANKS", 1_000L, true),
                            masteredPagesCount = 3,
                            revealedInMaskCount = 1,
                            totalVeilableCount = 4,
                            isLoadingVerses = false,
                            pageNote = MushafHifzPageNote(604, "تنبيه قلقلة", 1_000L, true),
                            onOpenPageNoteDialog = { noteDialogCount++ },
                            onSelectMode = { activeMode = it },
                            onToggleLiveMic = {},
                            onToggleRecord = { recCount++ },
                            onPlayLatestRecording = { playRecCount++ },
                            onHintOneWord = { hintCount++ },
                            onToggleMistakeSound = {},
                            onResetSession = {},
                            onClose = { closeCount++ }
                        )
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithTag("madinah_mushaf_hifz_blank_overlay", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("madinah_mushaf_hifz_hud", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("mushaf_hifz_mode_hide", useUnmergedTree = true).performClick()
        assertEquals(MushafBlankMaskMode.HIDE_ALL_WORDS, activeMode)

        composeRule.onNodeWithTag("mushaf_hifz_mode_open", useUnmergedTree = true).performClick()
        assertEquals(MushafBlankMaskMode.OPEN_BLANKS, activeMode)

        composeRule.onNodeWithTag("mushaf_hifz_mode_progressive", useUnmergedTree = true).performClick()
        assertEquals(MushafBlankMaskMode.PROGRESSIVE_WORDS, activeMode)

        composeRule.onNodeWithTag("mushaf_hifz_note_btn", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("mushaf_hifz_hint_btn", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("mushaf_hifz_rec_btn", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("mushaf_hifz_play_rec_btn", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("mushaf_hifz_close_btn", useUnmergedTree = true).performClick()

        assertEquals(1, noteDialogCount)
        assertEquals(1, hintCount)
        assertEquals(1, recCount)
        assertEquals(1, playRecCount)
        assertEquals(1, closeCount)
    }

    @Test
    fun madinahMushafEncryptedNoteDialog_editsAndSubmitsEncryptedNote() {
        var savedText: String? = null
        composeRule.setContent {
            NoorTheme {
                CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                    MadinahMushafEncryptedNoteDialog(
                        pageNumber = 604,
                        existingNote = MushafHifzPageNote(604, "ملاحظة قديمة", 1_000L, true),
                        onSaveNote = { savedText = it },
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_hifz_note_input").performTextReplacement("مراجعة المتشابهات")
        composeRule.onNodeWithTag("mushaf_hifz_note_save_btn").performClick()
        assertEquals("مراجعة المتشابهات", savedText)
    }

    @Test
    fun madinahMushafHifzReportDialog_displaysMasterySealAndMistakes() {
        val report = ProgressiveSessionReport(
            scopeTitleAr = "صفحة 604",
            scopeTitleEn = "Page 604",
            surahNumber = 112,
            fromAyah = 1,
            toAyah = 4,
            totalWordsInScope = 15,
            reachedWordCount = 15,
            correctCount = 14,
            mistakeCount = 1,
            skippedCount = 0,
            hintCount = 0,
            accuracyPercent = 93,
            gradeAr = "ممتاز متقن",
            gradeEn = "Excellent Mastery",
            summaryAr = "أداء ممتاز",
            summaryEn = "Excellent performance",
            wordReviews = emptyList(),
            mistakes = listOf(
                TasmiaMistakeEntry(
                    wordGlobalIndex = 2,
                    surahNumber = 112,
                    ayahNumber = 1,
                    expectedUthmani = "اللَّهُ",
                    spokenWord = "ربنا",
                    status = WordTasmiaStatus.MISTAKE_SUBSTITUTED
                )
            ),
            fullSpokenTranscript = "قل هو الله احد",
            isCompleted = true
        )

        var dismissed = false
        composeRule.setContent {
            NoorTheme {
                CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                    MadinahMushafHifzReportDialog(
                        pageNumber = 604,
                        report = report,
                        isMasteryRecorded = true,
                        onRetryMistakeAyah = { _, _ -> },
                        onResetAndRepeat = {},
                        onDismiss = { dismissed = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_hifz_report_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("93%").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_hifz_report_done_btn").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun madinahMushafHifzVault_sessionsSealIntegrityTamperAndSecuritySummary() {
        MadinahMushafHifzVault.recordPageMastery(context, 50, 96, "PROGRESSIVE_TEXT", 1_767_000_000_000L)
        MadinahMushafHifzVault.savePageNote(context, 50, "انتبه للمد اللازم", 1_767_000_000_100L)
        val savedSession = MadinahMushafHifzVault.recordTasmeeSession(
            context = context,
            scopeTitleAr = "سورة آل عمران",
            scopeTitleEn = "Aal-i-Imran",
            surahNumber = 3,
            pageNumber = 50,
            revealedWords = 28,
            totalWords = 35,
            mistakeCount = 1,
            hintCount = 2,
            durationSeconds = 42,
            accuracyPercent = 91,
            modeKey = "PROGRESSIVE_TEXT",
            recordedAtMillis = 1_767_000_000_200L
        )
        assertTrue(savedSession.integrityVerified)

        val initialSummary = MadinahMushafHifzVault.getVaultSecuritySummary(context)
        assertTrue(initialSummary.allVerified)
        assertEquals(1, initialSummary.totalMasteredPages)
        assertEquals(1, initialSummary.totalNotes)
        assertEquals(1, initialSummary.totalSessions)
        assertEquals(3, initialSummary.verifiedSeals)
        assertEquals(0, initialSummary.tamperedSeals)

        // Tamper accuracy in encrypted session JSON without recalculating HKDF HMAC
        val prefs = NoorEncryptedPrefs.open(context, MadinahMushafHifzVault.PREF_FILE)
        val raw = prefs.getString("mushaf_hifz_sessions_json_v1", "")
        val arr = JSONArray(raw)
        arr.getJSONObject(0).put("acc", 100)
        prefs.putString("mushaf_hifz_sessions_json_v1", arr.toString())

        val reloaded = MadinahMushafHifzVault.loadAllSessionRecords(context)
        assertEquals(1, reloaded.size)
        assertFalse("Tampered session accuracy must invalidate HKDF seal", reloaded.first().integrityVerified)

        val tamperedSummary = MadinahMushafHifzVault.getVaultSecuritySummary(context)
        assertFalse(tamperedSummary.allVerified)
        assertEquals(1, tamperedSummary.tamperedSeals)
    }

    @Test
    fun madinahMushafSessionHistoryDialog_displaysVaultSummaryAndSessions() {
        var cleared = false
        var closed = false
        val session = MushafHifzSessionRecord(
            id = "sess_ui_1",
            scopeTitleAr = "سورة الإخلاص",
            scopeTitleEn = "Al-Ikhlas",
            surahNumber = 112,
            pageNumber = 604,
            revealedWords = 12,
            totalWords = 15,
            mistakeCount = 1,
            hintCount = 1,
            durationSeconds = 26,
            accuracyPercent = 92,
            modeKey = "PROGRESSIVE_TEXT",
            recordedAtMillis = 1_767_000_000_000L,
            integrityVerified = true
        )
        val summary = MushafHifzVaultSecuritySummary(
            totalMasteredPages = 2,
            totalNotes = 1,
            totalSessions = 1,
            verifiedSeals = 4,
            tamperedSeals = 0
        )

        composeRule.setContent {
            NoorTheme {
                CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                    MadinahMushafSessionHistoryDialog(
                        sessions = listOf(session),
                        securitySummary = summary,
                        onClearHistory = { cleared = true },
                        onDismiss = { closed = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_hifz_history_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_hifz_vault_security_card").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_hifz_session_item_sess_ui_1").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_hifz_history_clear_btn").performClick()
        assertTrue(cleared)
        composeRule.onNodeWithTag("mushaf_hifz_history_close_btn").performClick()
        assertTrue(closed)
    }

    @Test
    fun progressiveMushafDictationSection_rendersShatibiyyahParchmentCanvasAndStats() {
        val state = ProgressiveRecitationState(
            scopeTitleAr = "سورة الإخلاص",
            scopeTitleEn = "Al-Ikhlas",
            words = sampleExpectedWords(),
            revealedCount = 2,
            totalWords = 4,
            currentSurahNumber = 112,
            currentAyahNumber = 1,
            correctCount = 1,
            mistakeCount = 0,
            wordStatuses = mapOf(
                0 to WordTasmiaStatus.CORRECT,
                1 to WordTasmiaStatus.NUDGED_HINT
            )
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            NoorTheme {
                CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                    ProgressiveMushafDictationSection(
                        state = state,
                        isPageMode = true,
                        selectedPage = 604,
                        isLoading = false,
                        loadError = null,
                        mistakeSoundEnabled = true,
                        onToggleMistakeSound = {},
                        onReset = {},
                        onNudgeWord = {},
                        onJumpToAyah = { _, _ -> },
                        onPrevPage = {},
                        onNextPage = {},
                        onRetryLoad = {},
                        ghostPreviewEnabled = true,
                        elapsedSeconds = 26
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.onNodeWithTag("hifz_shatibiyyah_stats_strip", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_shatibiyyah_timer_text", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_shatibiyyah_parchment_card", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_shatibiyyah_surah_banner", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_progressive_page_canvas", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_progressive_cursor_slot", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_ayah_medallion_1", useUnmergedTree = true).assertIsDisplayed()
    }
}
