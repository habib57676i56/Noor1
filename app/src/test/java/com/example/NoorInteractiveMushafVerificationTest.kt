package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.media.AudioManager
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.audio.QuranAudioPlayer
import com.example.audio.QuranLiveRecitationListener
import com.example.audio.QuranRecitationRecorder
import com.example.audio.RecitationRecordingStatus
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.data.quran.CoordinatePrecision
import com.example.data.quran.LinguisticVerificationStatus
import com.example.data.quran.MushafCoordinateRepository
import com.example.data.quran.MushafCoordinateTransform
import com.example.data.quran.QuranLinguisticRepository
import com.example.data.quran.QuranWordTimingRepository
import com.example.domain.model.AudioCategory
import com.example.domain.model.AudioRepeatMode
import com.example.domain.model.AudioTrackItem
import com.example.domain.model.QuranReciter
import com.example.domain.model.QuranVerse
import com.example.domain.quran.QuranRecitationAssessmentEngine
import com.example.domain.quran.RecitationOverallLevel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.abs

/**
 * Comprehensive verification suite for NOOR's Interactive Madinah Mushaf Image System:
 * 1. Accurate Ayah & Word Coordinate Hit-Testing (Pages 1, 2, 597 Sajdah, 604 multi-Surah, zoom/pan/resize, SQLite DB).
 * 2. Contextual Menu non-overlapping placement (auto-flip above/below).
 * 3. Audio playback sync, page-turn boundary updates, repeat-one, repeat-range looping, pause/resume, audio focus interruptions.
 * 4. Verified Word-by-Word millisecond timing parsing & strict no-fake-timer honesty.
 * 5. Structured I'rab & Sarf lookup, immutable Uthmani text separation, honest UNAVAILABLE fallback, and offline JSON pack import.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NoorInteractiveMushafVerificationTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    // ============================================================================================
    // 1. MUSHAF INTERACTION & COORDINATE HIT-TESTING TESTS
    // ============================================================================================

    @Test
    fun page1_specialOpeningLayout_hitsFirstMiddleAndLastAyahAccurately() = runBlocking {
        val repo = MushafCoordinateRepository(context)
        val layout = repo.getPageLayout(pageNumber = 1)

        assertTrue("Page 1 must be marked as special opening page", layout.isSpecialOpeningPage)
        assertEquals(7, layout.ayahs.size)

        // First Ayah (1:1)
        val first = layout.findAyah(1, 1)!!
        val hitFirst = MushafCoordinateTransform.hitTestAyah(
            layout,
            first.lineRegions.first().bounds.centerX,
            first.lineRegions.first().bounds.centerY
        )
        assertEquals("1:1", hitFirst?.key)

        // Middle Ayah (1:4)
        val middle = layout.findAyah(1, 4)!!
        val hitMiddle = MushafCoordinateTransform.hitTestAyah(
            layout,
            middle.lineRegions.first().bounds.centerX,
            middle.lineRegions.first().bounds.centerY
        )
        assertEquals("1:4", hitMiddle?.key)

        // Last Ayah (1:7 — spans multiple lines)
        val last = layout.findAyah(1, 7)!!
        assertTrue("Al-Fatiha 1:7 spans multiple lines on Page 1", last.lineRegions.size >= 2)
        for (seg in last.lineRegions) {
            val hitSeg = MushafCoordinateTransform.hitTestAyah(layout, seg.bounds.centerX, seg.bounds.centerY)
            assertEquals("Every line segment of 1:7 must resolve to 1:7", "1:7", hitSeg?.key)
        }

        // Outer ornamental margin must NOT accidentally select an Ayah
        val marginHit = MushafCoordinateTransform.hitTestAyah(layout, 0.03f, 0.05f)
        assertNull("Ornamental page margin must return null", marginHit)
    }

    @Test
    fun page2_alBaqarahSpecialOpeningLayout_hitsFirstMiddleAndLastAyahAccurately() = runBlocking {
        val repo = MushafCoordinateRepository(context)
        val layout = repo.getPageLayout(pageNumber = 2)

        assertTrue(layout.isSpecialOpeningPage)
        assertEquals(5, layout.ayahs.size)

        val hit1 = layout.findAyah(2, 1)!!.let {
            MushafCoordinateTransform.hitTestAyah(layout, it.lineRegions.first().bounds.centerX, it.lineRegions.first().bounds.centerY)
        }
        val hit3 = layout.findAyah(2, 3)!!.let {
            MushafCoordinateTransform.hitTestAyah(layout, it.lineRegions.first().bounds.centerX, it.lineRegions.first().bounds.centerY)
        }
        val hit5 = layout.findAyah(2, 5)!!.let {
            MushafCoordinateTransform.hitTestAyah(layout, it.lineRegions.last().bounds.centerX, it.lineRegions.last().bounds.centerY)
        }

        assertEquals("2:1", hit1?.key)
        assertEquals("2:3", hit3?.key)
        assertEquals("2:5", hit5?.key)
    }

    @Test
    fun page604_multiSurahPage_distinguishesSurahs112_113_114AndIgnoresSurahHeaders() = runBlocking {
        val repo = MushafCoordinateRepository(context)
        val layout = repo.getPageLayout(pageNumber = 604)

        // Page 604 contains Al-Ikhlas (4) + Al-Falaq (5) + An-Nas (6) = 15 Ayahs
        assertEquals(15, layout.ayahs.size)
        assertEquals(setOf(112, 113, 114), layout.ayahs.map { it.surahNumber }.toSet())

        // Every single Ayah on Page 604 must hit ONLY itself (never a neighbor!)
        for (ayah in layout.ayahs) {
            for (seg in ayah.lineRegions) {
                val hit = MushafCoordinateTransform.hitTestAyah(layout, seg.bounds.centerX, seg.bounds.centerY)
                assertEquals(
                    "Segment on line ${seg.lineNumber} must hit exact Ayah ${ayah.key}",
                    ayah.key,
                    hit?.key
                )
            }
        }

        // Touching Surah header / Bismillah lines (e.g. Line 1 top header of Al-Ikhlas, Line 5 header of Al-Falaq)
        // must NOT accidentally select an Ayah!
        val topHeaderY = 0.055f + 0.5f * ((0.945f - 0.055f) / 15f) // Center of line 1
        assertNull("Surah header banner on Line 1 must return null", MushafCoordinateTransform.hitTestAyah(layout, 0.50f, topHeaderY))
    }

    @Test
    fun sajdahVerses_page597AndCanonical15SajdahSet_verified() = runBlocking {
        assertEquals("All 15 Quranic Sajdah verses must be registered", 15, MushafCoordinateRepository.SAJDAH_VERSES.size)
        assertTrue(MushafCoordinateRepository.SAJDAH_VERSES.contains(96 to 19))
        assertTrue(MushafCoordinateRepository.SAJDAH_VERSES.contains(32 to 15))
        assertTrue(MushafCoordinateRepository.SAJDAH_VERSES.contains(53 to 62))

        val repo = MushafCoordinateRepository(context)
        val layout597 = repo.getPageLayout(pageNumber = 597)
        val sajdahAyah = layout597.findAyah(96, 19)
        assertNotNull("96:19 must exist on Page 597", sajdahAyah)
        assertTrue("96:19 must be flagged with hasSajdah=true", sajdahAyah!!.hasSajdah)

        val seg = sajdahAyah.lineRegions.first()
        val hit = MushafCoordinateTransform.hitTestAyah(layout597, seg.bounds.centerX, seg.bounds.centerY)
        assertEquals("96:19", hit?.key)
    }

    @Test
    fun zoomPanAndScreenResize_coordinateTransformRoundTripAndHitTestingExact() = runBlocking {
        val repo = MushafCoordinateRepository(context)
        val layout = repo.getPageLayout(pageNumber = 604)
        val targetAyah = layout.findAyah(113, 3)!! // Middle Surah Al-Falaq Ayah 3
        val targetX = targetAyah.lineRegions.first().bounds.centerX
        val targetY = targetAyah.lineRegions.first().bounds.centerY

        // Test across multiple screen sizes & zoom/pan combinations:
        // (narrow phone, standard phone, wide tablet, zoomed + panned)
        val viewports = listOf(
            Triple(360f to 780f, 1.0f, 0f to 0f),
            Triple(1080f to 1600f, 2.0f, 120f to -85f),
            Triple(900f to 1100f, 1.65f, -95f to 110f)
        )

        for ((dims, scale, offset) in viewports) {
            val (containerW, containerH) = dims
            val (offX, offY) = offset
            val (screenX, screenY) = MushafCoordinateTransform.normalizedPointToScreen(
                nx = targetX,
                ny = targetY,
                containerWidth = containerW,
                containerHeight = containerH,
                imageWidth = layout.imageWidth.toFloat(),
                imageHeight = layout.imageHeight.toFloat(),
                zoomScale = scale,
                zoomOffsetX = offX,
                zoomOffsetY = offY
            )
            val recovered = MushafCoordinateTransform.screenPointToNormalizedPage(
                tapX = screenX,
                tapY = screenY,
                containerWidth = containerW,
                containerHeight = containerH,
                imageWidth = layout.imageWidth.toFloat(),
                imageHeight = layout.imageHeight.toFloat(),
                zoomScale = scale,
                zoomOffsetX = offX,
                zoomOffsetY = offY
            )
            assertNotNull("Inverse transform must succeed for viewport $dims scale=$scale", recovered)
            assertTrue(abs(recovered!!.first - targetX) < 0.0005f)
            assertTrue(abs(recovered.second - targetY) < 0.0005f)

            val hit = MushafCoordinateTransform.hitTestAyah(layout, recovered.first, recovered.second)
            assertEquals("Hit after zoom=$scale pan=$offset must stay locked to 113:3", "113:3", hit?.key)
        }
    }

    @Test
    fun contextualMenuPlacement_autoFlipsAboveOrBelowSoAyahIsNeverCovered() = runBlocking {
        val repo = MushafCoordinateRepository(context)
        val layout604 = repo.getPageLayout(pageNumber = 604)

        // Top Ayah on page (112:1 on line 3, top ~0.17 < 0.24) -> MUST place BELOW
        val topAyah = layout604.findAyah(112, 1)!!
        val topPlacement = MushafCoordinateTransform.computeContextualMenuPlacement(topAyah)
        assertFalse("Top-of-page Ayah must place contextual menu BELOW", topPlacement.placeAboveAyah)

        // Bottom Ayah on page (114:6 on line 15, top ~0.88 >= 0.24) -> MUST place ABOVE
        val bottomAyah = layout604.findAyah(114, 6)!!
        val bottomPlacement = MushafCoordinateTransform.computeContextualMenuPlacement(bottomAyah)
        assertTrue("Bottom-of-page Ayah must place contextual menu ABOVE", bottomPlacement.placeAboveAyah)
    }

    @Test
    fun exactGlyphSqliteDatabase_importAndQueryReturnsExactWordAndLineBounds() = runBlocking {
        val tempDbFile = File(context.cacheDir, "test_ayahinfo_1024.db")
        if (tempDbFile.exists()) tempDbFile.delete()

        val db = SQLiteDatabase.openOrCreateDatabase(tempDbFile, null)
        db.execSQL(
            """
            CREATE TABLE glyphs (
                glyph_id INTEGER PRIMARY KEY,
                page_number INTEGER,
                line_number INTEGER,
                sura_number INTEGER,
                ayah_number INTEGER,
                position INTEGER,
                min_x INTEGER,
                max_x INTEGER,
                min_y INTEGER,
                max_y INTEGER
            )
            """.trimIndent()
        )
        // Insert exact 1024x1656 glyph coordinates for Page 3 (Al-Baqarah 2:6 & 2:7)
        db.execSQL("INSERT INTO glyphs VALUES (1, 3, 1, 2, 6, 1, 700, 920, 120, 210)")
        db.execSQL("INSERT INTO glyphs VALUES (2, 3, 1, 2, 6, 2, 420, 690, 120, 210)")
        db.execSQL("INSERT INTO glyphs VALUES (3, 3, 2, 2, 7, 1, 680, 920, 230, 320)")
        // Pad table slightly so file exceeds 100KB minimum size validation (real ayahinfo_1024.db is ~15MB)
        db.beginTransaction()
        try {
            val stmt = db.compileStatement("INSERT INTO glyphs VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")
            for (i in 4..4500) {
                stmt.clearBindings()
                stmt.bindLong(1, i.toLong())
                stmt.bindLong(2, 10L)
                stmt.bindLong(3, ((i % 15) + 1).toLong())
                stmt.bindLong(4, 2L)
                stmt.bindLong(5, (i % 50 + 1).toLong())
                stmt.bindLong(6, (i % 10 + 1).toLong())
                stmt.bindLong(7, 100L)
                stmt.bindLong(8, 200L)
                stmt.bindLong(9, 100L)
                stmt.bindLong(10, 180L)
                stmt.executeInsert()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        db.close()

        val repo = MushafCoordinateRepository(context)
        val imported = repo.importGlyphDatabaseFromUri(Uri.fromFile(tempDbFile))
        assertTrue("Valid SQLite glyph DB must import cleanly", imported)
        assertTrue(repo.hasExactGlyphDb())

        val layout3 = repo.getPageLayout(pageNumber = 3)
        assertEquals(CoordinatePrecision.EXACT_GLYPH_DB, layout3.precision)
        assertEquals(2, layout3.ayahs.size)

        val ayah2_6 = layout3.findAyah(2, 6)!!
        assertEquals(2, ayah2_6.words.size)

        // Hit-test exact word 2 of 2:6 (x=555/1024, y=165/1656)
        val wordHit = MushafCoordinateTransform.hitTestWord(layout3, 555f / 1024f, 165f / 1656f)
        assertNotNull(wordHit)
        assertEquals(2, wordHit!!.surahNumber)
        assertEquals(6, wordHit.ayahNumber)
        assertEquals(2, wordHit.wordPosition)
    }

    // ============================================================================================
    // 2. AUDIO PLAYBACK, PAGE TRANSITION, REPEAT RANGE & FOCUS INTERRUPTION TESTS
    // ============================================================================================

    @Test
    fun quranAudioPlayer_continuousTransitionPageFlipRepeatRangeAndInterruptions() {
        val player = QuranAudioPlayer(context)

        // Build a 4-Ayah queue spanning Page 1 (1:6, 1:7) -> Page 2 (2:1, 2:2)
        val queue = listOf(
            AudioTrackItem("t1", "الفاتحة 6", "Fatiha 6", "العفاسي", "Alafasy", "https://everyayah.com/data/Alafasy_128kbps/001006.mp3", AudioCategory.QURAN_RECITERS, 1, 6, pageNumber = 1),
            AudioTrackItem("t2", "الفاتحة 7", "Fatiha 7", "العفاسي", "Alafasy", "https://everyayah.com/data/Alafasy_128kbps/001007.mp3", AudioCategory.QURAN_RECITERS, 1, 7, pageNumber = 1),
            AudioTrackItem("t3", "البقرة 1", "Baqarah 1", "العفاسي", "Alafasy", "https://everyayah.com/data/Alafasy_128kbps/002001.mp3", AudioCategory.QURAN_RECITERS, 2, 1, pageNumber = 2),
            AudioTrackItem("t4", "البقرة 2", "Baqarah 2", "العفاسي", "Alafasy", "https://everyayah.com/data/Alafasy_128kbps/002002.mp3", AudioCategory.QURAN_RECITERS, 2, 2, pageNumber = 2)
        )

        // A. Start from selected Ayah (1:6 on Page 1)
        player.playTrackQueue(queue, startIndex = 0, initialSpeed = 1.0f)
        assertEquals(1, player.state.value.playingSurah)
        assertEquals(6, player.state.value.playingAyah)
        assertEquals(1, player.state.value.playingPageNumber)

        // B. Transition to next Ayah (1:7 on Page 1) -> replaces previous Ayah highlight target
        player.handleTrackCompletion()
        assertEquals(1, player.state.value.playingSurah)
        assertEquals(7, player.state.value.playingAyah)
        assertEquals(1, player.state.value.playingPageNumber)

        // C. Transition across Page & Surah boundary -> automatically advances to Surah 2 Ayah 1 on Page 2!
        player.handleTrackCompletion()
        assertEquals(2, player.state.value.playingSurah)
        assertEquals(1, player.state.value.playingAyah)
        assertEquals(2, player.state.value.playingPageNumber)

        // D. Pause, Resume, Speed & Audio Focus Interruption handling
        player.simulatePreparedPlayingForTest(4000L)
        assertTrue(player.state.value.isPlaying)

        player.setPlaybackSpeed(1.25f)
        assertEquals(1.25f, player.state.value.playbackSpeed, 0.001f)

        // Transient interruption (e.g. incoming notification/call) pauses & resumes cleanly on GAIN
        player.onAudioFocusChanged(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertFalse("Transient focus loss must pause playback", player.state.value.isPlaying)
        player.onAudioFocusChanged(AudioManager.AUDIOFOCUS_GAIN)
        assertTrue("Focus regain after transient loss must resume playback", player.state.value.isPlaying)

        // Permanent audio focus loss pauses and does NOT auto-resume on subsequent GAIN
        player.onAudioFocusChanged(AudioManager.AUDIOFOCUS_LOSS)
        assertFalse("Permanent focus loss must pause playback", player.state.value.isPlaying)
        player.onAudioFocusChanged(AudioManager.AUDIOFOCUS_GAIN)
        assertFalse("Permanent focus loss must NOT auto-resume", player.state.value.isPlaying)

        // E. Repeat One mode loops same Ayah
        assertEquals(AudioRepeatMode.REPEAT_ONE, player.cycleRepeatMode())
        player.handleTrackCompletion()
        assertEquals(2, player.state.value.playingSurah)
        assertEquals(1, player.state.value.playingAyah)

        // Reset repeat mode back to OFF
        player.cycleRepeatMode() // REPEAT_ALL
        assertEquals(AudioRepeatMode.OFF, player.cycleRepeatMode())

        // F. Repeat Ayah Range loops seamlessly across indices [1..2] (1:7 -> 2:1 -> 1:7)
        player.playAyahRange(queue, rangeStartIndex = 1, rangeEndIndex = 2, rangeLabel = "Loop 1:7-2:1")
        assertEquals(7, player.state.value.playingAyah)
        assertEquals("Loop 1:7-2:1", player.state.value.repeatRangeLabel)
        player.handleTrackCompletion()
        assertEquals(1, player.state.value.playingAyah)
        assertEquals(2, player.state.value.playingSurah)
        player.handleTrackCompletion()
        assertEquals("Range loop must wrap back to start Ayah 1:7", 7, player.state.value.playingAyah)
        assertEquals(1, player.state.value.playingSurah)

        player.stop()
        assertFalse(player.state.value.hasActiveSession)
        assertNull(player.state.value.playingAyah)
    }

    @Test
    fun quranAudioPlayer_playbackSpeedPresetsAndClampingCoverFullRange() {
        val player = QuranAudioPlayer(context)
        assertEquals(
            listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f, 3.0f),
            QuranAudioPlayer.SUPPORTED_PLAYBACK_SPEEDS
        )

        player.setPlaybackSpeed(0.10f)
        assertEquals(0.25f, player.state.value.playbackSpeed, 0.001f)

        player.setPlaybackSpeed(0.75f)
        assertEquals(0.75f, player.state.value.playbackSpeed, 0.001f)

        player.setPlaybackSpeed(1.5f)
        assertEquals(1.5f, player.state.value.playbackSpeed, 0.001f)

        player.setPlaybackSpeed(5.0f)
        assertEquals(3.0f, player.state.value.playbackSpeed, 0.001f)

        assertEquals(1.0f, QuranAudioPlayer.nextPlaybackSpeed(0.75f), 0.001f)
        assertEquals(0.25f, QuranAudioPlayer.nextPlaybackSpeed(3.0f), 0.001f)
        assertEquals("0.25x", QuranAudioPlayer.formatSpeedLabel(0.25f))
        assertEquals("0.75x", QuranAudioPlayer.formatSpeedLabel(0.75f))
        assertEquals("1.5x", QuranAudioPlayer.formatSpeedLabel(1.5f))
        assertEquals("3.0x", QuranAudioPlayer.formatSpeedLabel(3.0f))
    }

    @Test
    fun wordTimingRepository_parsesVerifiedSegmentsAndRefusesUnsupportedRecitersHonestly() {
        // Supported reciters with verified Quran.com v4 word timestamps
        assertTrue(QuranWordTimingRepository.quranComReciterIdFor(QuranReciter.ALAFASY) == 7)
        assertTrue(QuranWordTimingRepository.quranComReciterIdFor(QuranReciter.HUSARY) == 6)

        // Reciters without published word segments MUST return null (never fake timers!)
        assertNull(QuranWordTimingRepository.quranComReciterIdFor(QuranReciter.YASSER_AL_DOSARI))
        assertNull(QuranWordTimingRepository.quranComReciterIdFor(QuranReciter.MAHER_AL_MUAIQLY))

        val sampleQuranComJson = """
            {
              "audio_file": {
                "timestamps": [
                  {
                    "verse_key": "112:1",
                    "timestamp_from": 1000,
                    "timestamp_to": 4200,
                    "segments": [
                      [1, 1000, 1600],
                      [2, 1650, 2300],
                      [3, 2350, 3200],
                      [4, 3250, 4150]
                    ]
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = QuranWordTimingRepository.parseQuranComSegmentsJson(
            reciterId = QuranReciter.ALAFASY.id,
            surahNumber = 112,
            rawJson = sampleQuranComJson
        )
        val timings112_1 = parsed[1]
        assertNotNull(timings112_1)
        assertEquals(4, timings112_1!!.segments.size)

        // Verify Ayah-relative millisecond resolution (timestamp_from=1000 subtracted)
        assertEquals(1, timings112_1.findWordPositionAt(250L))   // 0..600ms -> Word 1 (قُلْ)
        assertNull("Silence gap between words must return null", timings112_1.findWordPositionAt(625L))
        assertEquals(2, timings112_1.findWordPositionAt(900L))   // 650..1300ms -> Word 2 (هُوَ)
        assertEquals(3, timings112_1.findWordPositionAt(1800L))  // 1350..2200ms -> Word 3 (ٱللَّهُ)
        assertEquals(4, timings112_1.findWordPositionAt(2700L))  // 2250..3150ms -> Word 4 (أَحَدٌ)
        assertNull("Beyond final segment must return null", timings112_1.findWordPositionAt(4500L))
    }

    // ============================================================================================
    // 3. STRUCTURED LINGUISTIC (I'RAB & SARF) VERIFICATION TESTS
    // ============================================================================================

    @Test
    fun linguisticRepository_verifiedIrabAndSarfForFatihaKursiAndPage604_andHonestMissingFallback() = runBlocking {
        val repo = QuranLinguisticRepository(context)

        // 1. Al-Fatiha 1:5 verified I'rab + Sarf
        val exactUthmani1_5 = "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ"
        val analysis1_5 = repo.getAyahLinguisticAnalysis(
            surahNumber = 1,
            ayahNumber = 5,
            exactImmutableUthmaniText = exactUthmani1_5,
            cachedTafsirAr = "نخصك وحدك بالعبادة والاستعانة"
        )
        assertEquals(LinguisticVerificationStatus.VERIFIED_SCHOLARLY_CATALOG, analysis1_5.verificationStatus)
        assertEquals("Immutable Uthmani text must remain completely unaltered", exactUthmani1_5, analysis1_5.exactUthmaniAyahText)
        assertEquals(4, analysis1_5.words.size)
        assertEquals(listOf(1, 2, 3, 4), analysis1_5.words.map { it.wordPosition })
        assertTrue(analysis1_5.words[1].sarf!!.rootAr.contains("ع ب د"))
        assertTrue(analysis1_5.words[3].sarf!!.rootAr.contains("ع و ن"))
        assertTrue(analysis1_5.words[0].irab!!.grammaticalRoleAr.contains("مفعول به"))

        // 2. Complete Page 604 coverage: Al-Ikhlas (112:1-4), Al-Falaq (113:1-5), An-Nas (114:1-6)
        for (a in 1..4) {
            val res = repo.getAyahLinguisticAnalysis(112, a, "")
            assertEquals("112:$a must be verified", LinguisticVerificationStatus.VERIFIED_SCHOLARLY_CATALOG, res.verificationStatus)
            assertTrue(res.words.all { it.irab != null && it.sarf != null })
        }
        for (a in 1..5) {
            val res = repo.getAyahLinguisticAnalysis(113, a, "")
            assertEquals("113:$a must be verified", LinguisticVerificationStatus.VERIFIED_SCHOLARLY_CATALOG, res.verificationStatus)
        }
        for (a in 1..6) {
            val res = repo.getAyahLinguisticAnalysis(114, a, "")
            assertEquals("114:$a must be verified", LinguisticVerificationStatus.VERIFIED_SCHOLARLY_CATALOG, res.verificationStatus)
        }

        // 3. Ayat al-Kursi (2:255) verified
        val kursi = repo.getAyahLinguisticAnalysis(2, 255, "")
        assertEquals(LinguisticVerificationStatus.VERIFIED_SCHOLARLY_CATALOG, kursi.verificationStatus)
        assertTrue(kursi.words.isNotEmpty())

        // 4. Missing Ayah (18:50) -> MUST return UNAVAILABLE honestly without fabricating I'rab or Sarf!
        val missingText = "وَإِذْ قُلْنَا لِلْمَلَائِكَةِ اسْجُدُوا لِآدَمَ"
        val missing = repo.getAyahLinguisticAnalysis(
            surahNumber = 18,
            ayahNumber = 50,
            exactImmutableUthmaniText = missingText,
            cachedTafsirAr = "تفسير ميسر محفوظ للآية"
        )
        assertEquals(LinguisticVerificationStatus.UNAVAILABLE, missing.verificationStatus)
        assertEquals("Immutable Uthmani text preserved even when unavailable", missingText, missing.exactUthmaniAyahText)
        assertEquals("Tafsir preserved separately", "تفسير ميسر محفوظ للآية", missing.tafsirMuyassarAr)
        assertTrue("Must NEVER fabricate I'rab when unavailable", missing.words.all { it.irab == null })
        assertTrue("Must NEVER fabricate Sarf when unavailable", missing.words.all { it.sarf == null })
    }

    @Test
    fun linguisticRepository_offlineJsonPackImportResolvesCustomAyahCleanly() = runBlocking {
        val packJson = """
            {
              "sourceAr": "الجدول في إعراب القرآن (حزمة مستوردة)",
              "sourceEn": "Al-Jadwal Imported Offline Pack",
              "ayahs": [
                {
                  "surahNumber": 103,
                  "ayahNumber": 1,
                  "exactUthmaniAyahText": "وَٱلْعَصْرِ",
                  "sentenceSummaryAr": "جملة قسم وجواب القسم في الآية الثانية.",
                  "words": [
                    {
                      "wordPosition": 1,
                      "word": "وَٱلْعَصْرِ",
                      "irab": {
                        "roleAr": "الواو حرف جر وقسم، والعصر اسم مجرور",
                        "roleEn": "Oath Preposition + Genitive Noun",
                        "caseAr": "مجرور وعلامة جره الكسرة الظاهرة",
                        "relationshipAr": "متعلق بفعل قسم محذوف تقديره أقسم",
                        "explanationAr": "أقسم الله تعالى بالدهر والزمان تنبيهاً على قيمته."
                      },
                      "sarf": {
                        "rootAr": "ع ص ر",
                        "patternAr": "فَعْل",
                        "posAr": "اسم",
                        "posEn": "Noun",
                        "verbFormAr": "—",
                        "tenseAr": "—",
                        "numberGenderAr": "مفرد مذكر",
                        "derivationAr": "اسم جامد",
                        "notesAr": "مقترن بأل التعريف وواو القسم."
                      }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val tempJson = File(context.cacheDir, "test_irab_pack.json").apply { writeText(packJson) }
        val repo = QuranLinguisticRepository(context)
        val count = repo.importOfflineLinguisticPack(Uri.fromFile(tempJson))
        assertEquals(1, count)

        val imported = repo.getAyahLinguisticAnalysis(103, 1, "وَٱلْعَصْرِ")
        assertEquals(LinguisticVerificationStatus.IMPORTED_LOCAL_PACK, imported.verificationStatus)
        assertEquals(1, imported.words.size)
        assertEquals("ع ص ر", imported.words.first().sarf?.rootAr)
        assertTrue(imported.words.first().irab!!.grammaticalRoleAr.contains("قسم"))
    }

    // ============================================================================================
    // 4. CONTINUOUS UNINTERRUPTED SURAH STREAM + TIMESTAMP SYNC (ZERO PLAYER RE-CREATION)
    // ============================================================================================

    @Test
    fun continuousSurahAudio_advancesAyah1To4AndPagesWithoutRecreatingMediaPlayer() {
        val sampleManifestJson = """
            {
              "audio_file": {
                "audio_url": "https://download.quranicaudio.com/qdc/mishari_al_afasy/murattal/112.mp3",
                "timestamps": [
                  {
                    "verse_key": "112:1",
                    "timestamp_from": 0,
                    "timestamp_to": 3000,
                    "segments": [[1, 100, 700], [2, 800, 1400], [3, 1500, 2200], [4, 2300, 2900]]
                  },
                  {
                    "verse_key": "112:2",
                    "timestamp_from": 3100,
                    "timestamp_to": 5800,
                    "segments": [[1, 3200, 4400], [2, 4500, 5700]]
                  },
                  {
                    "verse_key": "112:3",
                    "timestamp_from": 6000,
                    "timestamp_to": 9000,
                    "segments": [[1, 6100, 7200], [2, 7400, 8900]]
                  },
                  {
                    "verse_key": "112:4",
                    "timestamp_from": 9100,
                    "timestamp_to": 13500,
                    "segments": [[1, 9200, 10800], [2, 11000, 13400]]
                  }
                ]
              }
            }
        """.trimIndent()

        val manifest = QuranWordTimingRepository.parseQuranComContinuousManifestJson(
            reciterId = QuranReciter.ALAFASY.id,
            quranComReciterId = 7,
            surahNumber = 112,
            rawJson = sampleManifestJson
        )
        assertNotNull("Continuous Surah manifest must parse audio_url and timestamps", manifest)
        assertEquals(4, manifest!!.ayahs.size)

        // Verify monotonic timestamp lookup including inter-Ayah silence gap (3050ms holds Ayah 1 cleanly!)
        assertEquals(1, manifest.findAyahAt(500L)?.ayahNumber)
        assertEquals(1, manifest.findAyahAt(3050L)?.ayahNumber)
        assertEquals(2, manifest.findAyahAt(3500L)?.ayahNumber)
        assertEquals(3, manifest.findAyahAt(7500L)?.ayahNumber)
        assertEquals(4, manifest.findAyahAt(11500L)?.ayahNumber)
        assertEquals(3, manifest.findAyahRange(1)?.findWordPositionAtStreamMs(1800L))

        // Start continuous playback in QuranAudioPlayer
        val player = QuranAudioPlayer(context)
        val observedAyahChanges = mutableListOf<Int>()
        player.playContinuousSurahManifest(
            manifest = manifest,
            surahTitleAr = "سورة الإخلاص",
            surahTitleEn = "Al-Ikhlas",
            reciterNameAr = QuranReciter.ALAFASY.nameAr,
            reciterNameEn = QuranReciter.ALAFASY.nameEn,
            pageResolver = { _, ayah -> if (ayah <= 2) 604 else 605 },
            startAyah = 1,
            initialSpeed = 1.0f,
            onAyahChanged = { _, ayah, _ -> observedAyahChanges += ayah }
        )

        assertTrue("Continuous stream flag must be true", player.state.value.isContinuousStream)
        assertEquals("MediaPlayer must be created ONCE for the continuous Surah", 1, player.playerCreationCountForTest)
        assertEquals(1, player.state.value.playingAyah)
        assertEquals(604, player.state.value.playingPageNumber)

        // Simulate continuous audio progression across Ayah 1 -> 2 -> 3 -> 4
        player.simulateContinuousPositionForTest(1800L)
        assertEquals(1, player.state.value.playingAyah)
        assertEquals(3, player.state.value.activeWordPosition)

        player.simulateContinuousPositionForTest(4000L)
        assertEquals(2, player.state.value.playingAyah)
        assertEquals(1, player.state.value.activeWordPosition)
        assertEquals(604, player.state.value.playingPageNumber)

        player.simulateContinuousPositionForTest(7600L)
        assertEquals(3, player.state.value.playingAyah)
        assertEquals(2, player.state.value.activeWordPosition)
        assertEquals("Page must advance automatically at page boundary", 605, player.state.value.playingPageNumber)

        player.simulateContinuousPositionForTest(11500L)
        assertEquals(4, player.state.value.playingAyah)
        assertEquals(2, player.state.value.activeWordPosition)

        // CRITICAL GUARANTEE: MediaPlayer was NEVER torn down or recreated across Ayahs 1 -> 2 -> 3 -> 4!
        assertEquals("Zero MediaPlayer re-creations across Ayah transitions", 1, player.playerCreationCountForTest)
        assertEquals(listOf(1, 2, 3, 4), observedAyahChanges)

        // Instant in-stream jump/previous/next must NOT recreate MediaPlayer either
        assertTrue(player.jumpToAyahInQueue(112, 2))
        assertEquals(2, player.state.value.playingAyah)
        player.playNext()
        assertEquals(3, player.state.value.playingAyah)
        player.playPrevious()
        assertEquals(2, player.state.value.playingAyah)
        assertEquals("In-stream seek/next/prev must reuse single MediaPlayer", 1, player.playerCreationCountForTest)

        // In-stream Repeat-One stays locked to Ayah 2
        assertEquals(AudioRepeatMode.REPEAT_ONE, player.cycleRepeatMode())
        player.simulateContinuousPositionForTest(5900L)
        assertEquals("REPEAT_ONE must loop back to Ayah 2 without advancing to 3", 2, player.state.value.playingAyah)

        player.stop()
        assertFalse(player.state.value.isContinuousStream)
    }

    @Test
    fun continuousSurahAudio_repeatAyahRangeLoopsWithinSingleStream() {
        val sampleManifestJson = """
            {
              "audio_file": {
                "audio_url": "https://download.quranicaudio.com/qdc/mishari_al_afasy/murattal/112.mp3",
                "timestamps": [
                  { "verse_key": "112:1", "timestamp_from": 0, "timestamp_to": 3000, "segments": [] },
                  { "verse_key": "112:2", "timestamp_from": 3000, "timestamp_to": 6000, "segments": [] },
                  { "verse_key": "112:3", "timestamp_from": 6000, "timestamp_to": 9000, "segments": [] },
                  { "verse_key": "112:4", "timestamp_from": 9000, "timestamp_to": 12000, "segments": [] }
                ]
              }
            }
        """.trimIndent()
        val manifest = QuranWordTimingRepository.parseQuranComContinuousManifestJson(
            reciterId = QuranReciter.ALAFASY.id,
            quranComReciterId = 7,
            surahNumber = 112,
            rawJson = sampleManifestJson
        )!!
        val player = QuranAudioPlayer(context)
        player.playContinuousSurahManifest(
            manifest = manifest,
            surahTitleAr = "سورة الإخلاص",
            surahTitleEn = "Al-Ikhlas",
            reciterNameAr = QuranReciter.ALAFASY.nameAr,
            reciterNameEn = QuranReciter.ALAFASY.nameEn,
            pageResolver = { _, _ -> 604 },
            startAyah = 2,
            repeatRangeStartAyah = 2,
            repeatRangeEndAyah = 3,
            repeatRangeLabel = "Loop 2-3"
        )
        assertEquals(2, player.state.value.playingAyah)
        player.simulateContinuousPositionForTest(7200L)
        assertEquals(3, player.state.value.playingAyah)
        // Passing end of Ayah 3 (9000ms) must wrap seamlessly back to Ayah 2 without recreating MediaPlayer
        player.simulateContinuousPositionForTest(9050L)
        assertEquals(2, player.state.value.playingAyah)
        assertEquals(1, player.playerCreationCountForTest)
        player.stop()
    }

    // ============================================================================================
    // 5. VOICE RECORDER, ARABIC STT HONESTY, MEMORIZATION ASSESSMENT & LAST-READ PERSISTENCE
    // ============================================================================================

    @Test
    fun voiceRecorder_rejectsMissingPermissionAndCorruptFilesWithoutFakeWaveforms() {
        val recorder = QuranRecitationRecorder(context)

        // Without RECORD_AUDIO permission, startRecording MUST fail cleanly and keep amplitude == 0f
        val started = recorder.startRecording("test_112_1_4")
        assertFalse("Recording without RECORD_AUDIO permission must fail honestly", started)
        assertEquals(RecitationRecordingStatus.ERROR, recorder.recordingState.value.status)
        assertEquals(0f, recorder.recordingState.value.amplitudeNormalized, 0.0001f)

        // Playing a missing or 0-byte audio file must be rejected cleanly
        val emptyFile = File(context.cacheDir, "empty_recitation.m4a").apply { writeBytes(ByteArray(0)) }
        assertFalse("Zero-byte file must be rejected", recorder.playRecording(emptyFile.absolutePath))
        assertNotNull(recorder.playbackState.value.errorAr)
        recorder.release()
    }

    @Test
    fun liveRecitationListenerAndAssessment_hybridArabicDefaultAndWordLevelEvaluation() {
        val listener = QuranLiveRecitationListener(context)

        // Default MUST be hybrid Arabic (offline-preferred = false) so real devices don't fail without offline pack
        assertFalse("Default STT mode must be hybrid Arabic (not forced offline-only)", listener.state.value.isOfflinePreferred)

        listener.injectRecognizedText("قل هو الله احد الله الصمد")
        assertTrue(listener.state.value.accumulatedTranscript.contains("قل هو الله"))
        listener.stopListening()

        // Evaluate recognized Arabic text against verified Surah Al-Ikhlas Ayahs 1-2 (with deliberate omission)
        val verses = listOf(
            QuranVerse(112, 1, 6222, "قُلْ هُوَ اللَّهُ أَحَدٌ", "", "", pageNumber = 604),
            QuranVerse(112, 2, 6223, "اللَّهُ الصَّمَدُ", "", "", pageNumber = 604)
        )
        val exactReport = QuranRecitationAssessmentEngine.evaluate(verses, "قل هو الله احد الله الصمد")
        assertEquals(RecitationOverallLevel.EXCELLENT, exactReport.overallLevel)
        assertTrue("Exact match must score >= 90%", exactReport.accuracyPercent >= 90)
        assertTrue(exactReport.omittedWords.isEmpty())

        val omittedReport = QuranRecitationAssessmentEngine.evaluate(verses, "قل هو الله الصمد")
        assertTrue("Omitted word 'أَحَدٌ' must be detected", omittedReport.omittedWords.isNotEmpty())
        assertTrue("Omission must reduce accuracy below 100%", omittedReport.accuracyPercent < 100)
    }

    @Test
    fun readingPositionPersistence_preservesExactLastReadAyahAcrossReload() = runBlocking {
        val prefsRepo = UserPreferencesRepository(context)
        prefsRepo.saveLastRead(surahNumber = 18, ayahNumber = 10)
        val saved = prefsRepo.getPreferencesOnce()
        assertEquals("Saved Surah must persist accurately", 18, saved.lastReadSurah)
        assertEquals("Saved Ayah must remain 10 and never reset to 1", 10, saved.lastReadAyah)
    }

    // ============================================================================================
    // 6. CRITICAL REGRESSION TESTS: SINGLE AUDIO SESSION, START FROM AYAH 3, MARKER PRESERVATION
    // ============================================================================================

    @Test
    fun singleAudioEngine_startingFromAyah3_neverJumpsBackToAyah1AndFlows3To6Continuously() {
        val manifestJson = """
            {
              "audio_file": {
                "audio_url": "https://download.quranicaudio.com/qdc/mishari_al_afasy/murattal/1.mp3",
                "timestamps": [
                  { "verse_key": "1:1", "timestamp_from": 0, "timestamp_to": 3000, "segments": [] },
                  { "verse_key": "1:2", "timestamp_from": 3000, "timestamp_to": 6000, "segments": [] },
                  { "verse_key": "1:3", "timestamp_from": 6000, "timestamp_to": 9000, "segments": [] },
                  { "verse_key": "1:4", "timestamp_from": 9000, "timestamp_to": 12000, "segments": [] },
                  { "verse_key": "1:5", "timestamp_from": 12000, "timestamp_to": 15000, "segments": [] },
                  { "verse_key": "1:6", "timestamp_from": 15000, "timestamp_to": 18000, "segments": [] }
                ]
              }
            }
        """.trimIndent()
        val manifest = QuranWordTimingRepository.parseQuranComContinuousManifestJson(
            reciterId = QuranReciter.ALAFASY.id,
            quranComReciterId = 7,
            surahNumber = 1,
            rawJson = manifestJson
        )!!

        val observedAyahs = mutableListOf<Int>()
        val player = QuranAudioPlayer(context)
        player.playContinuousSurahManifest(
            manifest = manifest,
            surahTitleAr = "سورة الفاتحة",
            surahTitleEn = "Al-Fatiha",
            reciterNameAr = QuranReciter.ALAFASY.nameAr,
            reciterNameEn = QuranReciter.ALAFASY.nameEn,
            pageResolver = { _, _ -> 1 },
            startAyah = 3,
            onAyahChanged = { _, ayah, _ -> observedAyahs += ayah }
        )

        // Immediately starts at Ayah 3 (6000ms), NEVER Ayah 1
        assertEquals(3, player.state.value.playingAyah)
        assertEquals(6000L, player.state.value.currentPositionMs)

        // Simulate stale pre-seek MediaPlayer position poll at 0ms -> MUST NOT jump back to Ayah 1!
        player.simulateContinuousPositionForTest(0L)
        assertEquals("Pre-seek 0ms poll must NEVER snap back to Ayah 1", 3, player.state.value.playingAyah)
        player.simulateContinuousPositionForTest(500L)
        assertEquals("Pre-seek low position must stay locked on Ayah 3", 3, player.state.value.playingAyah)

        // Once seek settles at Ayah 3 (6100ms), progression flows smoothly 3 -> 4 -> 5 -> 6 with ONE player
        player.simulateContinuousPositionForTest(6100L)
        assertEquals(3, player.state.value.playingAyah)
        player.simulateContinuousPositionForTest(9500L)
        assertEquals(4, player.state.value.playingAyah)
        player.simulateContinuousPositionForTest(12500L)
        assertEquals(5, player.state.value.playingAyah)
        player.simulateContinuousPositionForTest(15500L)
        assertEquals(6, player.state.value.playingAyah)

        assertEquals(listOf(3, 4, 5, 6), observedAyahs)
        assertEquals("Single MediaPlayer must remain unbroken across Ayahs 3->4->5->6", 1, player.playerCreationCountForTest)
        player.stop()
    }

    @Test
    fun singleAudioEngine_reciterSwitchAndRapidPlay_enforcesSingleActiveSessionAndNeverPreStartsNextPlayer() {
        val player = QuranAudioPlayer(context)
        val queueAlafasy = listOf(
            AudioTrackItem("a1", "الفاتحة 1", "Fatiha 1", "العفاسي", "Alafasy", "https://everyayah.com/data/Alafasy_128kbps/001001.mp3", AudioCategory.QURAN_RECITERS, 1, 1, pageNumber = 1, reciterId = QuranReciter.ALAFASY.id),
            AudioTrackItem("a2", "الفاتحة 2", "Fatiha 2", "العفاسي", "Alafasy", "https://everyayah.com/data/Alafasy_128kbps/001002.mp3", AudioCategory.QURAN_RECITERS, 1, 2, pageNumber = 1, reciterId = QuranReciter.ALAFASY.id)
        )
        val queueDosari = listOf(
            AudioTrackItem("d1", "الفاتحة 1", "Fatiha 1", "الدوسري", "Dosari", "https://everyayah.com/data/Yasser_Ad-Dussary_128kbps/001001.mp3", AudioCategory.QURAN_RECITERS, 1, 1, pageNumber = 1, reciterId = QuranReciter.YASSER_AL_DOSARI.id),
            AudioTrackItem("d2", "الفاتحة 2", "Fatiha 2", "الدوسري", "Dosari", "https://everyayah.com/data/Yasser_Ad-Dussary_128kbps/001002.mp3", AudioCategory.QURAN_RECITERS, 1, 2, pageNumber = 1, reciterId = QuranReciter.YASSER_AL_DOSARI.id)
        )

        // Start Reciter 1
        player.playTrackQueue(queueAlafasy, startIndex = 0)
        val session1 = player.currentSessionIdForTest
        assertEquals(QuranReciter.ALAFASY.id, player.state.value.currentTrack?.reciterId)

        // Switch immediately to Reciter 2 -> must invalidate session1 and replace cleanly
        player.playTrackQueue(queueDosari, startIndex = 0)
        val session2 = player.currentSessionIdForTest
        assertTrue("Switching reciter must advance monotonic session ID", session2 > session1)
        assertEquals(QuranReciter.YASSER_AL_DOSARI.id, player.state.value.currentTrack?.reciterId)

        // Changing playback speed must NEVER apply playbackParams to an unstarted nextPreparedPlayer
        player.setPlaybackSpeed(1.25f)
        assertEquals(0, player.nextPreparedPlaybackParamsAppliedForTest)

        // Stop must clean up both primary and pre-prepared players completely
        player.stop()
        assertFalse(player.hasNextPreparedPlayerForTest)
        assertFalse(player.state.value.hasActiveSession)
        assertTrue("Stop must invalidate prior session ID", player.currentSessionIdForTest > session2)
    }

    @Test
    fun mushafHighlighting_neverCoversOriginalDecorativeAyahNumberCirclesAcrossPagesAndSqliteDb() = runBlocking {
        val repo = MushafCoordinateRepository(context)

        // 1. Verify bundled Madinah layouts (Pages 1, 2, 604) exclude endMarkerBounds from text-only lineRegions
        //    (merged cleanly into highlight block by buildSeamlessConnectedHighlightRects) & remain tappable on circles
        for (page in listOf(1, 2, 604)) {
            val layout = MushafCoordinateRepository.buildVerifiedBundledPageLayout(pageNumber = page)!!
            assertTrue("Page $page must have Ayahs", layout.ayahs.isNotEmpty())
            for (ayah in layout.ayahs) {
                val marker = ayah.endMarkerBounds
                assertNotNull("Ayah ${ayah.key} on page $page must track endMarkerBounds separately", marker)
                for (seg in ayah.lineRegions) {
                    val vOverlap = minOf(seg.bounds.bottom, marker!!.bottom) - maxOf(seg.bounds.top, marker.top)
                    if (vOverlap > 0.001f) {
                        assertTrue(
                            "Highlight on ${ayah.key} line ${seg.lineNumber} (left=${seg.bounds.left}) must stop before decorative circle (right=${marker.right})",
                            seg.bounds.left >= marker.right - 0.0005f
                        )
                    }
                }
                // Tapping directly on the decorative circle must still select its owning Ayah!
                val tapOnMarker = MushafCoordinateTransform.hitTestAyah(layout, marker!!.centerX, marker.centerY)
                assertEquals("Tapping Ayah ${ayah.key} circle must resolve to ${ayah.key}", ayah.key, tapOnMarker?.key)
            }
        }

        // 2. Verify SQLite ayahinfo_1024.db (Tier 1) separates compact circular Ayah rosette marker
        val tempDbFile = File(context.cacheDir, "test_marker_preservation_1024.db")
        if (tempDbFile.exists()) tempDbFile.delete()
        val db = SQLiteDatabase.openOrCreateDatabase(tempDbFile, null)
        db.execSQL(
            """
            CREATE TABLE glyphs (
                glyph_id INTEGER PRIMARY KEY,
                page_number INTEGER,
                line_number INTEGER,
                sura_number INTEGER,
                ayah_number INTEGER,
                position INTEGER,
                min_x INTEGER,
                max_x INTEGER,
                min_y INTEGER,
                max_y INTEGER
            )
            """.trimIndent()
        )
        // Page 4, Line 1, Ayah 2:10: Word 1 (740..920), Word 2 (500..720), Circular Ayah Marker (415..480, w=65, h=85)
        db.execSQL("INSERT INTO glyphs VALUES (1, 4, 1, 2, 10, 1, 740, 920, 120, 205)")
        db.execSQL("INSERT INTO glyphs VALUES (2, 4, 1, 2, 10, 2, 500, 720, 120, 205)")
        db.execSQL("INSERT INTO glyphs VALUES (3, 4, 1, 2, 10, 3, 415, 480, 120, 205)")
        db.beginTransaction()
        try {
            val stmt = db.compileStatement("INSERT INTO glyphs VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")
            for (i in 4..4500) {
                stmt.clearBindings()
                stmt.bindLong(1, i.toLong())
                stmt.bindLong(2, 12L)
                stmt.bindLong(3, ((i % 15) + 1).toLong())
                stmt.bindLong(4, 2L)
                stmt.bindLong(5, (i % 50 + 1).toLong())
                stmt.bindLong(6, (i % 10 + 1).toLong())
                stmt.bindLong(7, 100L)
                stmt.bindLong(8, 220L)
                stmt.bindLong(9, 100L)
                stmt.bindLong(10, 180L)
                stmt.executeInsert()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        db.close()

        assertTrue(repo.importGlyphDatabaseFromUri(Uri.fromFile(tempDbFile)))
        val layout4 = repo.getPageLayout(pageNumber = 4)
        val ayah2_10 = layout4.findAyah(2, 10)!!
        val marker2_10 = ayah2_10.endMarkerBounds
        assertNotNull("Compact final glyph must be separated into endMarkerBounds", marker2_10)
        assertEquals("Only the 2 Quran words should be in wordRegions (marker excluded)", 2, ayah2_10.words.size)
        val seg = ayah2_10.lineRegions.single()
        assertEquals(
            "SQLite highlight left edge must align flush with rosette circle left edge (from first letter through end circle)",
            marker2_10!!.left,
            seg.bounds.left,
            0.0005f
        )
        assertTrue(
            "Word boxes must stop before decorative rosette circle",
            ayah2_10.words.all { it.bounds.left >= marker2_10.right - 0.0005f }
        )

        // 3. Verify defensive clipper trims any overlapping highlight rect cleanly away from endMarkerBounds
        val overlapping = com.example.data.quran.NormalizedRect(0.40f, 0.07f, 0.90f, 0.13f)
        val clipped = MushafCoordinateTransform.clipBoundsExcludingEndMarker(overlapping, marker2_10)
        assertNotNull(clipped)
        assertTrue(
            "Defensive clipper must push highlight left past marker right",
            clipped!!.left > marker2_10.right
        )
    }

    @Test
    fun mushafV4_mp3QuranAndQdcContinuousParsersAndNaturalOpeningBismillahPlayback() {
        // 1. MP3Quran.net v3 ayat_timing JSON parser skips ayah=0 (Bismillah) so Ayah 1 starts cleanly after Bismillah
        val mp3QuranJson = """
            [
              {"ayah": 0, "polygon": "", "start_time": 0, "end_time": 4300},
              {"ayah": 1, "polygon": "", "start_time": 4300, "end_time": 9100},
              {"ayah": 2, "polygon": "", "start_time": 9100, "end_time": 16400}
            ]
        """.trimIndent()
        val mp3Manifest = QuranWordTimingRepository.parseMp3QuranAyatTimingJson(
            reciterId = QuranReciter.YASSER_AL_DOSARI.id,
            surahNumber = 2,
            audioUrl = "https://server11.mp3quran.net/yasser/002.mp3",
            rawJson = mp3QuranJson
        )!!
        assertEquals(2, mp3Manifest.ayahs.size)
        assertEquals(1, mp3Manifest.ayahs.first().ayahNumber)
        assertEquals(4300L, mp3Manifest.ayahs.first().startMs)
        assertNull(mp3Manifest.findAyahAt(2000L))
        assertEquals(1, mp3Manifest.findAyahAt(6000L)?.ayahNumber)
        assertEquals(2, mp3Manifest.findAyahAt(12000L)?.ayahNumber)

        // Verify QuranAudioPlayer starts at 0ms for natural opening Bismillah on Surah 2 Ayah 1,
        // keeps playingAyah == null during Bismillah (0..4300ms), then smoothly highlights Ayah 1 at 4300ms+!
        val player = QuranAudioPlayer(context)
        player.playContinuousSurahManifest(
            manifest = mp3Manifest,
            surahTitleAr = "سورة البقرة",
            surahTitleEn = "Al-Baqarah",
            reciterNameAr = QuranReciter.YASSER_AL_DOSARI.nameAr,
            reciterNameEn = QuranReciter.YASSER_AL_DOSARI.nameEn,
            pageResolver = { _, _ -> 2 },
            startAyah = 1
        )
        assertEquals(0L, player.state.value.currentPositionMs)
        assertNull("Opening Bismillah on Surah 2 must NOT pre-highlight Ayah 1", player.state.value.playingAyah)
        player.simulateContinuousPositionForTest(2000L)
        assertNull(player.state.value.playingAyah)
        player.simulateContinuousPositionForTest(5000L)
        assertEquals(1, player.state.value.playingAyah)
        player.simulateContinuousPositionForTest(11000L)
        assertEquals(2, player.state.value.playingAyah)
        assertEquals(1, player.playerCreationCountForTest)
        player.stop()

        // 2. Quran.com QDC audio_files JSON parser handles verse_timings + word segments
        val qdcJson = """
            {
              "audio_files": [
                {
                  "audio_url": "https://download.quranicaudio.com/qdc/yasser_ad_dussary/murattal/002.mp3",
                  "verse_timings": [
                    {
                      "verse_key": "2:1",
                      "timestamp_from": 4500,
                      "timestamp_to": 8500,
                      "segments": [[1, 4500, 8500]]
                    },
                    {
                      "verse_key": "2:2",
                      "timestamp_from": 8500,
                      "timestamp_to": 15000,
                      "segments": [[1, 8500, 11000], [2, 11000, 15000]]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val qdcManifest = QuranWordTimingRepository.parseQdcAudioFilesJson(
            reciterId = QuranReciter.YASSER_AL_DOSARI.id,
            qdcReciterId = 174,
            surahNumber = 2,
            rawJson = qdcJson
        )!!
        assertEquals(2, qdcManifest.ayahs.size)
        assertEquals(4500L, qdcManifest.ayahs.first().startMs)
        assertEquals(2, qdcManifest.ayahs[1].segments.size)
    }

    @Test
    fun openingPages1And2_bitmapCalibratorLocksExactCalligraphyLinesAndNeverHighlightsBlankPaper() {
        fun fillRectPixels(bmp: android.graphics.Bitmap, l: Int, t: Int, r: Int, b: Int, color: Int) {
            val x0 = l.coerceIn(0, bmp.width - 1)
            val x1 = r.coerceIn(x0, bmp.width - 1)
            val y0 = t.coerceIn(0, bmp.height - 1)
            val y1 = b.coerceIn(y0, bmp.height - 1)
            val rw = x1 - x0 + 1
            val rh = y1 - y0 + 1
            val block = IntArray(rw * rh) { color }
            bmp.setPixels(block, 0, rw, x0, y0, rw, rh)
        }

        // Case A: Synthetic King Fahd `width_1024` top-aligned transparent PNG (512x828):
        // Surah banner at y = 40..84, 7 Arabic lines at y = 132..486 (deliberately different from
        // static SPECIAL_P12_TOP = 0.105!), bottom region (495..828) COMPLETELY BLANK!
        val w = 512
        val h = 828
        val topAlignedBmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        // Line 1: Surah Header Banner
        fillRectPixels(topAlignedBmp, 30, 40, 482, 84, android.graphics.Color.BLACK)
        // Lines 2..8 (7 Arabic calligraphy lines in the UPPER HALF ONLY)
        val expectedLineTops = IntArray(7)
        val expectedLineBottoms = IntArray(7)
        for (i in 0 until 7) {
            val topY = 132 + i * 54
            val botY = topY + 28
            expectedLineTops[i] = topY
            expectedLineBottoms[i] = botY
            val leftX = if (i == 6) 140 else 36
            val rightX = if (i == 6) 372 else 476
            var x = leftX
            while (x < rightX - 18) {
                fillRectPixels(topAlignedBmp, x, topY, x + 15, botY, android.graphics.Color.BLACK)
                x += 26
            }
        }

        // Page 1 (Al-Fatihah): lines 2..8 must snap directly onto expectedLineTops[0..6]
        val rawPage1 = MushafCoordinateRepository.buildVerifiedBundledPageLayout(1)!!
        val calPage1 = com.example.data.quran.OpeningPageBitmapCalibrator.calibrateIfNeeded(rawPage1, topAlignedBmp)
        val cal1_1 = calPage1.findAyah(1, 1)!!.lineRegions.first().bounds
        val cal1_7Final = calPage1.findAyah(1, 7)!!.lineRegions.last().bounds
        assertEquals(expectedLineTops[0] / h.toFloat(), cal1_1.top, 0.015f)
        assertEquals(expectedLineBottoms[0] / h.toFloat(), cal1_1.bottom, 0.015f)
        assertEquals(expectedLineTops[6] / h.toFloat(), cal1_7Final.top, 0.015f)
        assertEquals(expectedLineBottoms[6] / h.toFloat(), cal1_7Final.bottom, 0.015f)
        // ZERO highlights may ever spill into the blank lower half (y > 0.61f)!
        assertTrue(calPage1.ayahs.flatMap { it.lineRegions }.all { it.bounds.bottom < 0.61f })

        // Page 2 (Al-Baqarah 2:1-5): line 2 is unhighlighted Bismillah (slot 0), so Ayah 2:1 (الم) MUST
        // snap onto expectedLineTops[1] (NOT Bismillah slot 0 and NOT blank lower half!)
        val rawPage2 = MushafCoordinateRepository.buildVerifiedBundledPageLayout(2)!!
        val calPage2 = com.example.data.quran.OpeningPageBitmapCalibrator.calibrateIfNeeded(rawPage2, topAlignedBmp)
        val cal2_1 = calPage2.findAyah(2, 1)!!.lineRegions.first().bounds
        val cal2_5Final = calPage2.findAyah(2, 5)!!.lineRegions.last().bounds
        assertEquals(expectedLineTops[1] / h.toFloat(), cal2_1.top, 0.015f)
        assertEquals(expectedLineBottoms[1] / h.toFloat(), cal2_1.bottom, 0.015f)
        assertEquals(expectedLineTops[6] / h.toFloat(), cal2_5Final.top, 0.015f)
        assertTrue(calPage2.ayahs.flatMap { it.lineRegions }.all { it.bounds.bottom < 0.61f })

        // Case B: Synthetic ornate-framed Page 1 (cream paper + top/bottom/side borders + Surah banner + 7 centered inner lines!)
        val framedBmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        fillRectPixels(framedBmp, 0, 0, w - 1, h - 1, android.graphics.Color.rgb(253, 247, 226))
        // Outer decorative top, bottom, left, and right borders
        fillRectPixels(framedBmp, 20, 20, 492, 120, android.graphics.Color.BLACK)   // Top ornate border
        fillRectPixels(framedBmp, 20, 700, 492, 805, android.graphics.Color.BLACK)  // Bottom ornate border
        fillRectPixels(framedBmp, 20, 20, 70, 805, android.graphics.Color.BLACK)    // Left vertical pillar
        fillRectPixels(framedBmp, 442, 20, 492, 805, android.graphics.Color.BLACK)  // Right vertical pillar
        // Inner Surah banner at y = 165..205
        fillRectPixels(framedBmp, 100, 165, 412, 205, android.graphics.Color.BLACK)
        // 7 inner Arabic calligraphy lines at y = 240..602
        val innerTops = IntArray(7)
        for (i in 0 until 7) {
            val topY = 240 + i * 56
            innerTops[i] = topY
            var x = 105
            while (x < 405) {
                fillRectPixels(framedBmp, x, topY, x + 13, topY + 26, android.graphics.Color.BLACK)
                x += 26
            }
        }
        val calFramedPage1 = com.example.data.quran.OpeningPageBitmapCalibrator.calibrateIfNeeded(rawPage1, framedBmp)
        val framed1_1 = calFramedPage1.findAyah(1, 1)!!.lineRegions.first().bounds
        val framed1_7 = calFramedPage1.findAyah(1, 7)!!.lineRegions.last().bounds
        assertEquals(innerTops[0] / h.toFloat(), framed1_1.top, 0.02f)
        assertEquals(innerTops[6] / h.toFloat(), framed1_7.top, 0.02f)
        assertTrue("Inner horizontal bounds must stay inside vertical border pillars", framed1_1.left > 0.14f && framed1_1.right < 0.86f)

        // Case C: Realistic King Fahd width_1024 Page 2 (hollow outlined Surah banner + centered Bismillah
        // + lines 3..8 where two lines kiss lightly via tashkeel to form 7 runs): Ayah 2:2 MUST start BELOW
        // Bismillah (never covering Bismillah!) and end cleanly on Line 4 including `(٢)`.
        val p2Bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        fillRectPixels(p2Bmp, 0, 0, w - 1, h - 1, android.graphics.Color.WHITE)
        // Hollow Surah Al-Baqarah banner (thin outer frame lines + short title -> low avgInkDensity < 0.35!)
        fillRectPixels(p2Bmp, 36, 138, 476, 141, android.graphics.Color.BLACK)
        fillRectPixels(p2Bmp, 36, 174, 476, 177, android.graphics.Color.BLACK)
        fillRectPixels(p2Bmp, 36, 138, 40, 177, android.graphics.Color.BLACK)
        fillRectPixels(p2Bmp, 472, 138, 476, 177, android.graphics.Color.BLACK)
        fillRectPixels(p2Bmp, 220, 148, 292, 168, android.graphics.Color.BLACK)
        // 7 text lines (`lines 2..8`): line 2 (Bismillah) narrower & centered [165..347]; lines 3..7 wider; line 8 centered
        val p2Tops = IntArray(7)
        for (i in 0 until 7) {
            val topY = 192 + i * 32
            p2Tops[i] = topY
            val lx = when (i) {
                0 -> 165
                6 -> 195
                else -> 115
            }
            val rx = when (i) {
                0 -> 347
                6 -> 317
                else -> 397
            }
            var x = lx
            while (x < rx - 12) {
                fillRectPixels(p2Bmp, x, topY, x + 10, topY + 20, android.graphics.Color.BLACK)
                x += 18
            }
        }
        // Bridge lines 7 & 8 lightly via a single center tashkeel speck so total raw runs == 7!
        fillRectPixels(p2Bmp, 250, p2Tops[5] + 20, 262, p2Tops[6], android.graphics.Color.BLACK)

        val calP2 = com.example.data.quran.OpeningPageBitmapCalibrator.calibrateIfNeeded(rawPage2, p2Bmp)
        val ay2_1 = calP2.findAyah(2, 1)!!
        val ay2_2 = calP2.findAyah(2, 2)!!
        val bismillahBottomNorm = (p2Tops[0] + 20) / h.toFloat()
        assertTrue(
            "Ayah 2:1 (الم) MUST sit below Bismillah (got top=${ay2_1.lineRegions.first().bounds.top}, bismillahBot=$bismillahBottomNorm)",
            ay2_1.lineRegions.first().bounds.top > bismillahBottomNorm - 0.005f
        )
        assertTrue(
            "Ayah 2:2 (ذلك) MUST NEVER spill up onto Bismillah (got top=${ay2_2.lineRegions.first().bounds.top}, bismillahBot=$bismillahBottomNorm)",
            ay2_2.lineRegions.first().bounds.top > bismillahBottomNorm - 0.005f
        )
        assertEquals("2:2 spans lines 3 and 4", 2, ay2_2.lineRegions.size)
        assertEquals("2:1 sits strictly to the right of 2:2 on line 3", true, ay2_1.lineRegions.first().bounds.left >= ay2_2.lineRegions.first().bounds.right - 0.01f)
    }

    @Test
    fun exactGlyphDb_openingPageCalibratorPreservesSparseCalligraphyWithoutOverwriting() {
        fun fillBandInk(bmp: android.graphics.Bitmap, rect: com.example.data.quran.NormalizedRect) {
            val l = (rect.left * bmp.width).toInt().coerceIn(0, bmp.width - 1)
            val r = (rect.right * bmp.width).toInt().coerceIn(l, bmp.width - 1)
            val t = (rect.top * bmp.height).toInt().coerceIn(0, bmp.height - 1)
            val b = (rect.bottom * bmp.height).toInt().coerceIn(t, bmp.height - 1)
            // Draw sparse strokes (~3% ink density) simulating thin Uthmani calligraphy on Alif-Lam-Meem
            var x = l + 2
            while (x < r - 2) {
                for (y in (t + 4)..(b - 4) step 3) {
                    bmp.setPixel(x, y, android.graphics.Color.BLACK)
                }
                x += 22
            }
        }

        val w = 512
        val h = 828
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)

        val exactLayout = MushafCoordinateRepository.buildVerifiedBundledPageLayout(2)!!
            .copy(precision = CoordinatePrecision.EXACT_GLYPH_DB, imageWidth = w, imageHeight = h)
        // Paint sparse calligraphy ink inside every Ayah region of Page 2
        exactLayout.ayahs.flatMap { it.lineRegions }.forEach { seg ->
            fillBandInk(bmp, seg.bounds)
        }

        val result = com.example.data.quran.OpeningPageBitmapCalibrator.calibrateIfNeeded(exactLayout, bmp)
        assertEquals(CoordinatePrecision.EXACT_GLYPH_DB, result.precision)
        assertEquals(
            "EXACT_GLYPH_DB sparse calligraphy on Page 2 must be preserved untouched",
            exactLayout.findAyah(2, 1)!!.lineRegions.first().bounds,
            result.findAyah(2, 1)!!.lineRegions.first().bounds
        )
        assertEquals(
            exactLayout.findAyah(2, 2)!!.lineRegions,
            result.findAyah(2, 2)!!.lineRegions
        )
    }

    @Test
    fun page2BundledWeights_keepAyah2_2CleanlyLeftOfMarker1AndKeepMarker2OutsideAyah2_3() {
        val layout2 = MushafCoordinateRepository.buildVerifiedBundledPageLayout(2)!!
        val ay1 = layout2.findAyah(2, 1)!!
        val ay2 = layout2.findAyah(2, 2)!!
        val ay3 = layout2.findAyah(2, 3)!!

        val line3FullSpan = MushafCoordinateRepository.SPECIAL_P12_RIGHT - MushafCoordinateRepository.SPECIAL_P12_LEFT
        val marker1 = ay1.endMarkerBounds!!
        val ay1PlusMarkerShare = (ay1.lineRegions.first().bounds.right - marker1.left) / line3FullSpan
        assertTrue(
            "الم + (١) must reserve >= 20% of Line 3 width so ذَٰلِكَ starts cleanly left of (١) (got ${(ay1PlusMarkerShare * 100).toInt()}%)",
            ay1PlusMarkerShare >= 0.20f
        )
        assertTrue(
            "ذَٰلِكَ (2:2 seg 1) right edge must stop left of or at marker (١) left edge",
            ay2.lineRegions.first().bounds.right <= marker1.left + 0.001f
        )

        val marker2 = ay2.endMarkerBounds!!
        assertTrue(
            "لِّلْمُتَّقِينَ (2:2 seg 2) left edge must stop right of marker (٢) right edge",
            ay2.lineRegions.last().bounds.left >= marker2.right - 0.001f
        )
        assertTrue(
            "ٱلَّذِينَ (2:3 seg 1) right edge must stop left of marker (٢) left edge",
            ay3.lineRegions.first().bounds.right <= marker2.left + 0.001f
        )
    }

    @Test
    fun animatedSweepPath_producesUnifiedMultiLineSweepWithoutThrows() {
        val rects = listOf(
            com.example.data.quran.FittedImageRect(left = 100f, top = 200f, width = 260f, height = 42f),
            com.example.data.quran.FittedImageRect(left = 240f, top = 240f, width = 120f, height = 42f)
        )
        assertTrue(com.example.ui.screens.buildAnimatedSweepPath(rects, 0f).isEmpty)
        val midPath = com.example.ui.screens.buildAnimatedSweepPath(rects, 0.45f)
        assertFalse(midPath.isEmpty)
        val endPath = com.example.ui.screens.buildAnimatedSweepPath(rects, 1.0f)
        assertFalse(endPath.isEmpty)
        val bounds = endPath.getBounds()
        assertEquals(100f, bounds.left, 0.5f)
        assertEquals(360f, bounds.right, 0.5f)
        assertEquals(200f, bounds.top, 0.5f)
        assertEquals(282f, bounds.bottom, 0.5f)
    }

    @Test
    fun bitmapHorizontalAyahSplit_snapsCircleAndNextFirstLetterToExactInkGutterWithoutExtraLetter() {
        fun fillRect(bmp: android.graphics.Bitmap, l: Int, t: Int, r: Int, b: Int, color: Int) {
            val x0 = l.coerceIn(0, bmp.width - 1)
            val x1 = r.coerceIn(x0, bmp.width - 1)
            val y0 = t.coerceIn(0, bmp.height - 1)
            val y1 = b.coerceIn(y0, bmp.height - 1)
            val rw = x1 - x0 + 1
            val rh = y1 - y0 + 1
            bmp.setPixels(IntArray(rw * rh) { color }, 0, rw, x0, y0, rw, rh)
        }

        // Standard 15-line Page 604 (Line 3 contains 112:1 (١) | 112:2 (٢) | 112:3):
        // Deliberately offset the true rosette circle `(١)` & next Ayah `ٱللَّهُ` left of the
        // proportional estimate so ONLY real bitmap blob/gutter detection can snap cleanly!
        val w = 512
        val h = 828
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)

        val lineH = ((MushafCoordinateRepository.STANDARD_BOTTOM - MushafCoordinateRepository.STANDARD_TOP) * h / 15f)
        val line3Top = (MushafCoordinateRepository.STANDARD_TOP * h + 2f * lineH).toInt() + 4
        val line3Bot = line3Top + (lineH * 0.72f).toInt()
        val roHeight = line3Bot - line3Top
        val roWidth = (roHeight * 0.90f).toInt()

        // Line 3 ink layout (RTL, actual extents narrower than default margin!):
        // Text 112:1 -> [345..455]
        fillRect(bmp, 345, line3Top + 3, 455, line3Bot - 3, android.graphics.Color.BLACK)
        // Rosette (١) for 112:1 -> [310..(310+roWidth-1)] (e.g. 310..338), separated by blank gutters!
        val marker1L = 308
        val marker1R = marker1L + roWidth - 1
        fillRect(bmp, marker1L, line3Top + 1, marker1R, line3Bot - 1, android.graphics.Color.BLACK)
        // First letter of 112:2 starts cleanly at x = 300 (8px blank gutter left of circle!)
        val nextAyahFirstLetterR = 300
        fillRect(bmp, 220, line3Top + 3, nextAyahFirstLetterR, line3Bot - 3, android.graphics.Color.BLACK)
        // Rosette (٢) for 112:2 -> [176..204]
        val marker2L = 176
        val marker2R = marker2L + roWidth - 1
        fillRect(bmp, marker2L, line3Top + 1, marker2R, line3Bot - 1, android.graphics.Color.BLACK)
        // 112:3 text -> [72..166]
        fillRect(bmp, 72, line3Top + 3, 166, line3Bot - 3, android.graphics.Color.BLACK)

        val raw604 = MushafCoordinateRepository.buildVerifiedBundledPageLayout(604)!!
        val snapped604 = com.example.data.quran.OpeningPageBitmapCalibrator.calibrateIfNeeded(raw604, bmp)

        val ay112_1 = snapped604.findAyah(112, 1)!!
        val ay112_2 = snapped604.findAyah(112, 2)!!
        val ay112_3 = snapped604.findAyah(112, 3)!!

        // 112:1 ends at exact left pixel of rosette (١)
        assertEquals(marker1L / w.toFloat(), ay112_1.endMarkerBounds!!.left, 0.004f)
        // 112:2 starts at exact rightmost pixel of its first letter (300), ZERO overlap on (١)!
        assertEquals((nextAyahFirstLetterR + 1) / w.toFloat(), ay112_2.lineRegions.first().bounds.right, 0.004f)
        assertTrue(ay112_2.lineRegions.first().bounds.right < ay112_1.endMarkerBounds!!.left)
        // 112:2 ends at exact left pixel of rosette (٢), ZERO overlap on 112:3!
        assertEquals(marker2L / w.toFloat(), ay112_2.endMarkerBounds!!.left, 0.004f)
        assertTrue(ay112_3.lineRegions.first().bounds.right < ay112_2.endMarkerBounds!!.left)
    }

    @Test
    fun buildSeamlessConnectedHighlightRects_keepsExactFlushBoundsWithoutHorizontalOvershoot() {
        val fitted = com.example.data.quran.FittedImageRect(left = 0f, top = 0f, width = 1000f, height = 1600f)
        val seg = com.example.data.quran.AyahLineRegion(
            surahNumber = 2,
            ayahNumber = 2,
            lineNumber = 4,
            bounds = com.example.data.quran.NormalizedRect(left = 0.720f, top = 0.310f, right = 0.860f, bottom = 0.350f)
        )
        val endCircle = com.example.data.quran.NormalizedRect(left = 0.675f, top = 0.310f, right = 0.718f, bottom = 0.350f)

        val rects = com.example.ui.screens.buildSeamlessConnectedHighlightRects(
            lineRegions = listOf(seg),
            endMarkerBounds = endCircle,
            fitted = fitted
        )
        val r = rects.single()
        assertEquals("Highlight left must stop flush at end circle left without bleeding onto next letter", 675f, r.left, 0.01f)
        assertEquals("Highlight right must start flush at first letter right without bleeding onto previous circle", 860f, r.right, 0.01f)
    }

    @Test
    fun standardPages3to604_full15LineVerticalAndMultiRosetteCalibrationWithShortFinalLine() {
        fun fillRect(bmp: android.graphics.Bitmap, l: Int, t: Int, r: Int, b: Int, color: Int) {
            val x0 = l.coerceIn(0, bmp.width - 1)
            val x1 = r.coerceIn(x0, bmp.width - 1)
            val y0 = t.coerceIn(0, bmp.height - 1)
            val y1 = b.coerceIn(y0, bmp.height - 1)
            val rw = x1 - x0 + 1
            val rh = y1 - y0 + 1
            bmp.setPixels(IntArray(rw * rh) { color }, 0, rw, x0, y0, rw, rh)
        }

        // Full 15-line standard Page 604 bitmap (512x828) with SHIFTED vertical span [0.075..0.925]
        // (distinct from static STANDARD_TOP=0.024..STANDARD_BOTTOM=0.976):
        // - Lines 1..15 all contain ink bands
        // - Line 3 has 2 kashida-shifted hollow rosettes (112:1 & 112:2) + decoy narrow Arabic word fragment
        // - Line 9 (113:5 ends Surah Al-Falaq) has a SHORT centered line (< 11% width -> must NOT be skipped!)
        val w = 512
        val h = 828
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)

        val gridTop = (h * 0.075f).toInt()
        val gridBot = (h * 0.925f).toInt()
        val slotH = (gridBot - gridTop) / 15f

        val bandTops = IntArray(15)
        val bandBots = IntArray(15)
        for (lineIdx in 0 until 15) {
            val bTop = (gridTop + lineIdx * slotH + slotH * 0.14f).toInt()
            val bBot = (gridTop + (lineIdx + 1) * slotH - slotH * 0.14f).toInt()
            bandTops[lineIdx] = bTop
            bandBots[lineIdx] = bBot
            if (lineIdx != 2 && lineIdx != 8) {
                fillRect(bmp, 36, bTop, 476, bBot, android.graphics.Color.BLACK)
            }
        }

        // Line 3 (index 2): 112:1 (١) | 112:2 (٢) | 112:3
        // Place hollow rosette (١) far left of naive estimate (~28% of lineSpan away!) and a narrow solid
        // Arabic letter blob near the naive estimate (~360) so only hollow/gutter scoring picks the true rosette!
        val l3Top = bandTops[2]
        val l3Bot = bandBots[2]
        val roH = l3Bot - l3Top
        val roW = (roH * 0.92f).toInt().coerceAtLeast(18)

        // 112:1 text split into word + small narrow decoy blob near x=362
        fillRect(bmp, 390, l3Top + 2, 472, l3Bot - 2, android.graphics.Color.BLACK)
        fillRect(bmp, 360, l3Top + 6, 376, l3Bot - 4, android.graphics.Color.BLACK) // narrow short word
        // Hollow ring rosette (١) at x=230..230+roW-1 (shifted ~26% left of naive estimate!)
        val m1L = 230
        val m1R = m1L + roW - 1
        fillRect(bmp, m1L, l3Top, m1R, l3Top + 2, android.graphics.Color.BLACK) // top ring
        fillRect(bmp, m1L, l3Bot - 2, m1R, l3Bot, android.graphics.Color.BLACK) // bottom ring
        fillRect(bmp, m1L, l3Top, m1L + 2, l3Bot, android.graphics.Color.BLACK) // left ring
        fillRect(bmp, m1R - 2, l3Top, m1R, l3Bot, android.graphics.Color.BLACK) // right ring
        fillRect(bmp, (m1L + m1R) / 2 - 1, l3Top + 6, (m1L + m1R) / 2 + 1, l3Bot - 6, android.graphics.Color.BLACK) // digit

        // First letter of 112:2 starts strictly at x=216
        val first112_2R = 216
        fillRect(bmp, 155, l3Top + 2, first112_2R, l3Bot - 2, android.graphics.Color.BLACK)
        // Hollow ring rosette (٢) at x=112..112+roW-1
        val m2L = 112
        val m2R = m2L + roW - 1
        fillRect(bmp, m2L, l3Top, m2R, l3Top + 2, android.graphics.Color.BLACK)
        fillRect(bmp, m2L, l3Bot - 2, m2R, l3Bot, android.graphics.Color.BLACK)
        fillRect(bmp, m2L, l3Top, m2L + 2, l3Bot, android.graphics.Color.BLACK)
        fillRect(bmp, m2R - 2, l3Top, m2R, l3Bot, android.graphics.Color.BLACK)
        // First letter of 112:3 starts strictly at x=98
        val first112_3R = 98
        fillRect(bmp, 40, l3Top + 2, first112_3R, l3Bot - 2, android.graphics.Color.BLACK)

        // Line 9 (index 8): short final segment of 113:4 + 113:5 spanning ONLY ~10% of width ([230..280])
        val l9Top = bandTops[8]
        val l9Bot = bandBots[8]
        fillRect(bmp, 232, l9Top + 2, 280, l9Bot - 2, android.graphics.Color.BLACK)

        val raw604 = MushafCoordinateRepository.buildVerifiedBundledPageLayout(604)!!
        val calibrated = com.example.data.quran.OpeningPageBitmapCalibrator.calibrateIfNeeded(raw604, bmp)

        // Verify shifted vertical alignment on Line 3 and Line 15
        val seg112_1 = calibrated.findAyah(112, 1)!!.lineRegions.first().bounds
        assertEquals(l3Top / h.toFloat(), seg112_1.top, 0.015f)
        assertEquals(l3Bot / h.toFloat(), seg112_1.bottom, 0.015f)
        val seg114_6 = calibrated.findAyah(114, 6)!!.lineRegions.single().bounds
        assertEquals(bandTops[14] / h.toFloat(), seg114_6.top, 0.015f)

        // Verify wide kashida rosette (١) & (٢) matched accurately (NOT stolen by narrow decoy word!)
        val ay1 = calibrated.findAyah(112, 1)!!
        val ay2 = calibrated.findAyah(112, 2)!!
        val ay3 = calibrated.findAyah(112, 3)!!
        assertEquals(m1L / w.toFloat(), ay1.endMarkerBounds!!.left, 0.005f)
        assertEquals((first112_2R + 1) / w.toFloat(), ay2.lineRegions.first().bounds.right, 0.005f)
        assertTrue(ay2.lineRegions.first().bounds.right < ay1.endMarkerBounds!!.left)
        assertEquals(m2L / w.toFloat(), ay2.endMarkerBounds!!.left, 0.005f)
        assertEquals((first112_3R + 1) / w.toFloat(), ay3.lineRegions.first().bounds.right, 0.005f)

        // Verify short Line 9 (< 11% page width) was trimmed cleanly instead of spanning 90% width!
        val ay113_5 = calibrated.findAyah(113, 5)!!.lineRegions.single().bounds
        assertTrue("Short Line 9 must trim left >= 225px", ay113_5.left >= 225f / w.toFloat())
    }

    @Test
    fun exactGlyphDb_clampAdjacentSameLineAyahsPreventsPaddingOverlapAcrossAllPages() = runBlocking {
        val tempDbFile = File(context.cacheDir, "test_overlap_clamp_1024.db")
        if (tempDbFile.exists()) tempDbFile.delete()

        val db = SQLiteDatabase.openOrCreateDatabase(tempDbFile, null)
        db.execSQL(
            """
            CREATE TABLE glyphs (
                glyph_id INTEGER PRIMARY KEY,
                page_number INTEGER,
                line_number INTEGER,
                sura_number INTEGER,
                ayah_number INTEGER,
                position INTEGER,
                min_x INTEGER,
                max_x INTEGER,
                min_y INTEGER,
                max_y INTEGER
            )
            """.trimIndent()
        )
        // Page 511, Line 14: 48:8 rosette at [520..570], 48:9 first word padded to [400..526] (6px overlap!)
        db.execSQL("INSERT INTO glyphs VALUES (1, 511, 14, 48, 8, 1, 580, 950, 1400, 1490)")
        db.execSQL("INSERT INTO glyphs VALUES (2, 511, 14, 48, 8, 2, 520, 570, 1400, 1490)")
        db.execSQL("INSERT INTO glyphs VALUES (3, 511, 14, 48, 9, 1, 400, 526, 1400, 1490)")
        db.beginTransaction()
        try {
            val stmt = db.compileStatement("INSERT INTO glyphs VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")
            for (i in 4..4500) {
                stmt.clearBindings()
                stmt.bindLong(1, i.toLong())
                stmt.bindLong(2, 15L)
                stmt.bindLong(3, ((i % 15) + 1).toLong())
                stmt.bindLong(4, 2L)
                stmt.bindLong(5, (i % 50 + 1).toLong())
                stmt.bindLong(6, (i % 10 + 1).toLong())
                stmt.bindLong(7, 100L)
                stmt.bindLong(8, 200L)
                stmt.bindLong(9, 100L)
                stmt.bindLong(10, 180L)
                stmt.executeInsert()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        db.close()

        val repo = MushafCoordinateRepository(context)
        assertTrue(repo.importGlyphDatabaseFromUri(Uri.fromFile(tempDbFile)))
        val layout511 = repo.getPageLayout(pageNumber = 511)
        val ay8 = layout511.findAyah(48, 8)!!
        val ay9 = layout511.findAyah(48, 9)!!
        assertTrue(
            "48:9 right edge (${ay9.lineRegions.single().bounds.right}) must clamp cleanly <= 48:8 circle left (${ay8.endMarkerBounds!!.left})",
            ay9.lineRegions.single().bounds.right <= ay8.endMarkerBounds!!.left + 0.0001f
        )
    }

    @Test
    fun bundled604PageExactGlyphDb_autoExtractsZeroSameLineOverlapsAndExactWordsAndLoneRosettes() = runBlocking {
        val repo = MushafCoordinateRepository(context)
        // Fresh repository state (remove any synthetic test DB so bundled assets/mushaf/ayahinfo_1024.zip extracts)
        val existingDb = File(context.filesDir, "mushaf_coords/ayahinfo_1024.db")
        if (existingDb.exists()) existingDb.delete()

        assertTrue(repo.ensureExactGlyphDbInBackground())
        assertTrue(repo.hasExactGlyphDb())

        // 1. Page 2: Waqf marks excluded so word counts align 1-to-1 with Quran.com recitation word segments
        val p2 = repo.getPageLayout(2)
        assertEquals(CoordinatePrecision.EXACT_GLYPH_DB, p2.precision)
        assertEquals(1, p2.findAyah(2, 1)!!.words.size)
        assertEquals(7, p2.findAyah(2, 2)!!.words.size)
        assertEquals(8, p2.findAyah(2, 3)!!.words.size)
        assertEquals(12, p2.findAyah(2, 4)!!.words.size)
        assertEquals(8, p2.findAyah(2, 5)!!.words.size)
        assertTrue(p2.ayahs.flatMap { it.words }.all { it.bounds.left < it.bounds.right && it.bounds.width > 0.01f })

        // 2. Page 6: 2:30 whose rosette wraps alone onto Line 4 must include Line 4 in lineRegions!
        val p6 = repo.getPageLayout(6)
        val ay2_30 = p6.findAyah(2, 30)!!
        assertEquals("2:30 spans lines 1..4 including lone end rosette on line 4", listOf(1, 2, 3, 4), ay2_30.lineRegions.map { it.lineNumber })

        // 3. Pages 164 & 454: Upstream wide-rosette bleeds (7:111 vs 7:112, 38:18 vs 38:19) must clamp cleanly with ZERO bleed!
        val p164 = repo.getPageLayout(164)
        val ay7_111 = p164.findAyah(7, 111)!!
        val ay7_112 = p164.findAyah(7, 112)!!
        assertTrue(
            "7:111 left edge (${ay7_111.lineRegions.last().bounds.left}) must stop cleanly >= 7:112 right (${ay7_112.lineRegions.first().bounds.right})",
            ay7_111.lineRegions.last().bounds.left >= ay7_112.lineRegions.first().bounds.right
        )

        val p454 = repo.getPageLayout(454)
        val ay38_18 = p454.findAyah(38, 18)!!
        val ay38_19 = p454.findAyah(38, 19)!!
        assertTrue(
            "38:18 left edge (${ay38_18.lineRegions.last().bounds.left}) must stop cleanly >= 38:19 right (${ay38_19.lineRegions.first().bounds.right})",
            ay38_18.lineRegions.last().bounds.left >= ay38_19.lineRegions.first().bounds.right
        )

        // 4. Exhaustive invariant across ALL 604 pages: ZERO missing pages, ZERO same-line RTL overlaps!
        for (page in 1..604) {
            val layout = repo.getPageLayout(page)
            assertEquals("Page $page must resolve as EXACT_GLYPH_DB", CoordinatePrecision.EXACT_GLYPH_DB, layout.precision)
            assertTrue("Page $page must contain Ayahs", layout.ayahs.isNotEmpty())

            val byLine = layout.ayahs.flatMap { it.lineRegions }.groupBy { it.lineNumber }
            for ((lineNum, segs) in byLine) {
                val sorted = segs.sortedWith(compareBy({ it.surahNumber }, { it.ayahNumber }))
                for (i in 0 until sorted.lastIndex) {
                    val prev = sorted[i]
                    val next = sorted[i + 1]
                    assertTrue(
                        "Page $page line $lineNum: ${prev.surahNumber}:${prev.ayahNumber} (left=${prev.bounds.left}) overlapped ${next.surahNumber}:${next.ayahNumber} (right=${next.bounds.right})",
                        next.bounds.right <= prev.bounds.left + 0.0005f
                    )
                }
            }
        }
    }

    @Test
    fun animatedRetractAndSweepFrontiers_stayWithinExactBoundsAndAnimateSmoothly() {
        val rects = listOf(
            com.example.data.quran.FittedImageRect(left = 100f, top = 200f, width = 260f, height = 42f),
            com.example.data.quran.FittedImageRect(left = 240f, top = 240f, width = 120f, height = 42f)
        )

        val startRetract = com.example.ui.screens.buildAnimatedRetractPath(rects, 0f)
        assertFalse(startRetract.isEmpty)
        val midRetract = com.example.ui.screens.buildAnimatedRetractPath(rects, 0.50f)
        assertFalse(midRetract.isEmpty)
        assertTrue(midRetract.getBounds().right < startRetract.getBounds().right)
        assertEquals(100f, midRetract.getBounds().left, 0.5f)
        assertTrue(com.example.ui.screens.buildAnimatedRetractPath(rects, 1.0f).isEmpty)

        assertTrue(com.example.ui.screens.computeSweepFrontiers(rects, 0f).isEmpty())
        assertTrue(com.example.ui.screens.computeSweepFrontiers(rects, 1.0f).isEmpty())
        val midFrontiers = com.example.ui.screens.computeSweepFrontiers(rects, 0.45f)
        assertTrue(midFrontiers.isNotEmpty())
        midFrontiers.forEach { f ->
            assertTrue("Frontier x (${f.x}) must stay inside rect [${f.rect.left}..${f.rect.right}]", f.x in f.rect.left..f.rect.right)
            assertTrue("Frontier strength (${f.edgeStrength}) must be in 0..1", f.edgeStrength in 0f..1f)
        }
    }

    @Test
    fun offlineAudioCache_unifiesContinuousAndSurahAndSingleAyahPlayback() = runBlocking {
        val db = com.example.data.local.db.NoorDatabase.getInstance(context)
        val prefs = UserPreferencesRepository(context)
        val repo = com.example.data.repository.NoorRepository(
            dao = db.noorDao(),
            prefs = prefs,
            quranApi = com.example.data.remote.QuranApiService.create(),
            appContext = context
        )
        val cacheDir = File(context.filesDir, "audio_cache").apply { mkdirs() }
        val surahFile = File(cacheDir, "alafasy_surah_112.mp3")
        val yasserDuaFile = File(cacheDir, "dua_ikhlas_yasser.mp3")
        val ayahFile = File(cacheDir, "ayah_alafasy_112_2.mp3")
        try {
            surahFile.writeBytes(ByteArray(2048) { 0x1A })
            yasserDuaFile.writeBytes(ByteArray(2048) { 0x2B })
            ayahFile.writeBytes(ByteArray(2048) { 0x3C })

            // Continuous manifest ID resolves cleanly to Audio Library surah download file & vice versa
            assertNotNull(repo.getCachedAudioPath("continuous_alafasy_s112"))
            assertNotNull(repo.getCachedAudioPath("alafasy_surah_112"))
            assertTrue(repo.isSurahAudioCachedOffline("alafasy", 112))
            assertTrue(repo.isSurahAudioCachedOffline("yasser_dosari", 112))

            // Single-Ayah offline playback resolves local file directly with isOfflineFile = true
            val player = QuranAudioPlayer(context).apply {
                configureCallbacks(
                    resolveLocalFile = { id -> repo.getCachedAudioPath(id) },
                    onTrackStarted = {}
                )
            }
            player.playAyah(
                surahNumber = 112,
                ayahNumber = 2,
                audioUrl = "https://everyayah.com/data/Alafasy_128kbps/112002.mp3",
                titleAr = "سورة الإخلاص · آية 2",
                titleEn = "Al-Ikhlas · Ayah 2",
                reciterNameAr = QuranReciter.ALAFASY.nameAr,
                reciterNameEn = QuranReciter.ALAFASY.nameEn,
                pageNumber = 604,
                trackId = "ayah_alafasy_112_2"
            )
            assertTrue("Cached Ayah must be marked offline", player.state.value.isOfflineFile)
            assertEquals(112, player.state.value.playingSurah)
            assertEquals(2, player.state.value.playingAyah)

            // Single-Ayah excerpt inside downloaded continuous full-Surah MP3 stops cleanly at Ayah end
            val manifest = QuranWordTimingRepository.buildProportionalSurahManifest(
                reciterId = "alafasy",
                surahNumber = 112,
                audioSource = "https://download.quranicaudio.com/quran/mishaari_raashid_al_afaasee/112.mp3",
                ayahWeights = listOf(1 to 20, 2 to 20, 3 to 20, 4 to 20),
                totalDurationMs = 12_000L
            )
            player.playContinuousSurahManifest(
                manifest = manifest,
                surahTitleAr = "سورة الإخلاص",
                surahTitleEn = "Al-Ikhlas",
                reciterNameAr = QuranReciter.ALAFASY.nameAr,
                reciterNameEn = QuranReciter.ALAFASY.nameEn,
                pageResolver = { _, _ -> 604 },
                startAyah = 2,
                repeatRangeStartAyah = 2,
                repeatRangeEndAyah = 2,
                stopAfterRangeEnd = true
            )
            assertTrue("Cached full-Surah manifest must run offline", player.state.value.isOfflineFile)
            player.simulateContinuousPositionForTest(manifest.findAyahRange(2)!!.endMs + 250L)
            assertFalse("Single-Ayah excerpt must stop cleanly after its end boundary", player.state.value.hasActiveSession)
        } finally {
            surahFile.delete()
            yasserDuaFile.delete()
            ayahFile.delete()
        }
    }

    @Test
    fun coordinateRepository_resolvesSurahPagesOfflineFromBundledGlyphDb() {
        val repo = MushafCoordinateRepository(context)
        val baqarahPages = repo.findPagesForSurahOffline(2)
        assertEquals(2, baqarahPages[1])
        assertEquals(42, baqarahPages[255])
        assertEquals(49, baqarahPages[286])
    }

    @Test
    fun continuousAyahProgressionPastThreeAyahs_andSeekSettleGuard_neverFreezeOrSnapBack() {
        val reportedAyahChanges = mutableListOf<Int>()
        val player = QuranAudioPlayer(context)
        val manifest = QuranWordTimingRepository.buildProportionalSurahManifest(
            reciterId = "alafasy",
            surahNumber = 1,
            audioSource = "https://download.quranicaudio.com/quran/mishaari_raashid_al_afaasee/001.mp3",
            ayahWeights = listOf(1 to 20, 2 to 20, 3 to 20, 4 to 20, 5 to 20, 6 to 20, 7 to 20),
            totalDurationMs = 21_000L
        )
        player.playContinuousSurahManifest(
            manifest = manifest,
            surahTitleAr = "سورة الفاتحة",
            surahTitleEn = "Al-Fatihah",
            reciterNameAr = QuranReciter.ALAFASY.nameAr,
            reciterNameEn = QuranReciter.ALAFASY.nameEn,
            pageResolver = { _, _ -> 1 },
            startAyah = 1,
            onAyahChanged = { _, ayah, _ -> reportedAyahChanges += ayah }
        )

        // Advance smoothly across Ayahs 1 -> 2 -> 3 -> 4 -> 5 -> 6 -> 7 (must never freeze at Ayah 3/4)
        for (ayah in 1..7) {
            val midMs = manifest.findAyahRange(ayah)!!.let { (it.startMs + it.endMs) / 2L }
            player.simulateContinuousPollForTest(midMs)
            assertEquals("Active Ayah must match position at Ayah $ayah", ayah, player.state.value.playingAyah)
        }
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), reportedAyahChanges.distinct())

        // Jump backward to Ayah 2, then feed a stale poll from Ayah 7 -> must NOT snap back to Ayah 7
        assertTrue(player.jumpToAyahInQueue(1, 2))
        assertEquals(2, player.state.value.playingAyah)
        val ay2Start = manifest.findAyahRange(2)!!.startMs
        val ay7Mid = manifest.findAyahRange(7)!!.let { (it.startMs + it.endMs) / 2L }
        player.simulateContinuousPollForTest(ay7Mid)
        assertEquals("Stale backward poll must not snap playingAyah back to Ayah 7", 2, player.state.value.playingAyah)

        // Once settled near Ayah 2 target, subsequent progression to Ayah 3 works immediately
        player.simulateContinuousPollForTest(ay2Start + 100L)
        assertEquals(2, player.state.value.playingAyah)
        player.playNext()
        assertEquals(3, player.state.value.playingAyah)
        // Stale poll from Ayah 2 while seeking forward to Ayah 3 must NOT snap back to Ayah 2
        player.simulateContinuousPollForTest(ay2Start + 100L)
        assertEquals("Stale forward poll must not snap playingAyah back to Ayah 2", 3, player.state.value.playingAyah)
    }

    @Test
    fun yasserAlDosari_audioUrlsAndTimingResolution_strictlyMatchAuthenticReciterAndRejectDecoys() {
        val yasserReciters = listOf(
            QuranReciter.YASSER_AL_DOSARI,
            QuranReciter.YASSER_AL_DOSARI_IRAQI_MAQAM
        )
        for (reciter in yasserReciters) {
            assertFalse("Yasser cdnSlug must never point to Alafasy", reciter.cdnSlug.contains("alafasy", ignoreCase = true))
            val ayahUrl = reciter.ayahAudioUrl(2, 255)
            val fullUrl = reciter.fullSurahUrl(2)
            val globalUrl = com.example.data.local.catalog.SurahCatalog.audioUrlForGlobalAyah(262, reciter)
            assertTrue("Yasser ayah URL must use Yasser_Ad-Dussary_128kbps: $ayahUrl", ayahUrl.contains("Yasser_Ad-Dussary_128kbps"))
            assertTrue("Yasser full Surah URL must use server11.mp3quran.net/yasser: $fullUrl", fullUrl.contains("server11.mp3quran.net/yasser/"))
            assertTrue("Global Ayah URL must resolve to authentic Yasser folder: $globalUrl", globalUrl.contains("Yasser_Ad-Dussary_128kbps"))
            assertFalse("Global Ayah URL must never fall back to ar.alafasy", globalUrl.contains("alafasy", ignoreCase = true))
        }

        // MP3Quran decoy resolution: bare "yasser" reciters must be ignored in favor of Al-Dosari / slug "yasser"
        val decoyReads = listOf(
            QuranWordTimingRepository.Mp3QuranTimingRead(11, "ياسر سلامة", "https://server12.mp3quran.net/salama/"),
            QuranWordTimingRepository.Mp3QuranTimingRead(22, "ياسر المزروعي", "https://server8.mp3quran.net/mazrouy/"),
            QuranWordTimingRepository.Mp3QuranTimingRead(33, "ياسر القرشي", "https://server9.mp3quran.net/qurashi/"),
            QuranWordTimingRepository.Mp3QuranTimingRead(92, "ياسر الدوسري", "https://server11.mp3quran.net/yasser/")
        )
        val matchedRead = QuranWordTimingRepository.resolveMp3QuranTimingReadFromList(
            QuranReciter.YASSER_AL_DOSARI,
            decoyReads
        )
        assertNotNull(matchedRead)
        assertEquals(92, matchedRead!!.id)
        assertTrue(matchedRead.folderUrl.endsWith("/yasser/"))

        // If only decoys exist, resolution must return null instead of picking the wrong Yasser!
        assertNull(
            QuranWordTimingRepository.resolveMp3QuranTimingReadFromList(
                QuranReciter.YASSER_AL_DOSARI,
                decoyReads.filter { it.id != 92 }
            )
        )

        // QDC catalog decoy check
        val qdcCatalog = mapOf(
            "yasser salama" to 301,
            "yasser al-mazrouy" to 302,
            "yasser ad-dussary" to 174
        )
        assertEquals(174, QuranWordTimingRepository.resolveQdcReciterIdFromCatalog(QuranReciter.YASSER_AL_DOSARI, qdcCatalog))

        // URL authenticity validation rejects wrong reciters & accepts genuine Yasser CDNs
        assertTrue(QuranWordTimingRepository.isAudioUrlAuthenticForReciter(QuranReciter.YASSER_AL_DOSARI, "https://server11.mp3quran.net/yasser/001.mp3"))
        assertTrue(QuranWordTimingRepository.isAudioUrlAuthenticForReciter(QuranReciter.YASSER_AL_DOSARI, "https://download.quranicaudio.com/qdc/yasser_ad-dussary/murattal/1.mp3"))
        assertFalse(QuranWordTimingRepository.isAudioUrlAuthenticForReciter(QuranReciter.YASSER_AL_DOSARI, "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3"))
        assertFalse(QuranWordTimingRepository.isAudioUrlAuthenticForReciter(QuranReciter.YASSER_AL_DOSARI, "https://server12.mp3quran.net/salama/001.mp3"))
    }

    @Test
    fun continuousSingleAyahFiniteRepeatCount_loopsRequestedCountBeforeStopping() {
        val player = QuranAudioPlayer(context)
        val manifest = QuranWordTimingRepository.buildProportionalSurahManifest(
            reciterId = QuranReciter.YASSER_AL_DOSARI.id,
            surahNumber = 112,
            audioSource = QuranReciter.YASSER_AL_DOSARI.fullSurahUrl(112),
            ayahWeights = listOf(1 to 20, 2 to 20, 3 to 20, 4 to 20),
            totalDurationMs = 12_000L
        )
        player.playContinuousSurahManifest(
            manifest = manifest,
            surahTitleAr = "سورة الإخلاص",
            surahTitleEn = "Al-Ikhlas",
            reciterNameAr = QuranReciter.YASSER_AL_DOSARI.nameAr,
            reciterNameEn = QuranReciter.YASSER_AL_DOSARI.nameEn,
            pageResolver = { _, _ -> 604 },
            startAyah = 2,
            repeatRangeStartAyah = 2,
            repeatRangeEndAyah = 2,
            repeatRangeLabel = "آية 2 ×3",
            stopAfterRangeEnd = true,
            repeatCount = 3
        )
        val endMs = manifest.findAyahRange(2)!!.endMs + 200L

        // Pass 1 end -> loops back (still active!)
        player.simulateContinuousPositionForTest(endMs)
        assertTrue("After pass 1 of 3, playback must stay active", player.state.value.hasActiveSession)
        assertEquals(2, player.state.value.playingAyah)

        // Pass 2 end -> loops back (still active!)
        player.simulateContinuousPositionForTest(endMs)
        assertTrue("After pass 2 of 3, playback must stay active", player.state.value.hasActiveSession)
        assertEquals(2, player.state.value.playingAyah)

        // Pass 3 end -> stops cleanly
        player.simulateContinuousPositionForTest(endMs)
        assertFalse("After pass 3 of 3, playback must stop cleanly", player.state.value.hasActiveSession)
    }
}
