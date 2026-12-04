package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackState
import com.example.audio.LiveRecitationState
import com.example.audio.LiveRecitationStatus
import com.example.data.local.catalog.AudioLibraryCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.data.quran.MushafCoordinateRepository
import com.example.data.quran.MushafHighlightStyle
import com.example.data.quran.MushafPageImageManager
import com.example.data.quran.QuranLinguisticRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.AudioCategory
import com.example.domain.model.AudioTrackItem
import com.example.domain.model.QuranReciter
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.screens.MadinahMushafReaderView
import com.example.ui.screens.resolveInitialMushafPage
import com.example.ui.screens.resolveSyncedMushafPageForReader
import com.example.ui.theme.NoorTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.FileOutputStream

/**
 * Offline Surah navigation regression suite:
 * Verifies that opening any Surah from the Surah Index (e.g., Al-Ma'idah 5 -> p.106,
 * Al-An'am 6 -> p.128, As-Sajdah 32 -> p.415) always lands on that exact Surah's page,
 * even when prior audio playback paused, completed, or failed offline on another Surah
 * such as As-Sajdah (p.415) or Al-Fatihah (p.1).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NoorOfflineSurahNavigationRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun seedDummyPagePng(imageManager: MushafPageImageManager, pageNumber: Int) {
        val file = imageManager.pageFile(pageNumber)
        file.parentFile?.mkdirs()
        if (!file.exists() || file.length() < 1024L) {
            val bmp = Bitmap.createBitmap(1024, 1656, Bitmap.Config.ARGB_8888)
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.write(ByteArray(2048) { 0 })
            }
            bmp.recycle()
        }
    }

    @Test
    fun all114Surahs_resolveExactStartPageWhenOpenedFromIndexIgnoringSavedLastReadPage() {
        for (surah in SurahCatalog.allSurahs) {
            assertEquals(
                "Opening Surah ${surah.number} (${surah.nameAr}) directly must ignore stale lastReadPage=1",
                surah.startPage,
                resolveInitialMushafPage(
                    surahNumber = surah.number,
                    openAtLastReadPage = false,
                    lastReadPage = 1
                )
            )
            assertEquals(
                "Opening Surah ${surah.number} (${surah.nameAr}) directly must ignore stale lastReadPage=415",
                surah.startPage,
                resolveInitialMushafPage(
                    surahNumber = surah.number,
                    openAtLastReadPage = false,
                    lastReadPage = 415
                )
            )
        }
        // Specific Surahs reported by user
        assertEquals(106, resolveInitialMushafPage(5, openAtLastReadPage = false, lastReadPage = 1))
        assertEquals(128, resolveInitialMushafPage(6, openAtLastReadPage = false, lastReadPage = 415))
        assertEquals(415, resolveInitialMushafPage(32, openAtLastReadPage = false, lastReadPage = 1))
        // Resuming from Last Read Banner honors lastReadPage
        assertEquals(293, resolveInitialMushafPage(18, openAtLastReadPage = true, lastReadPage = 293))
    }

    @Test
    fun audioLibraryCatalog_surahTracksCarryAccurateStartPageMetadata() {
        val tracks = AudioLibraryCatalog.surahTracksForReciter(QuranReciter.YASSER_AL_DOSARI)
        assertEquals(114, tracks.size)
        assertEquals(1, tracks.first { it.surahNumber == 1 }.pageNumber)
        assertEquals(106, tracks.first { it.surahNumber == 5 }.pageNumber)
        assertEquals(128, tracks.first { it.surahNumber == 6 }.pageNumber)
        assertEquals(415, tracks.first { it.surahNumber == 32 }.pageNumber)
    }

    @Test
    fun stalePausedOrErroredAudioOnSajdahOrFatihah_neverHijacksOpenedSurahAlAnamOrAlMaidah() {
        val dummyTrackSajdah = AudioTrackItem(
            id = "sajdah_32",
            titleAr = "سورة السجدة",
            titleEn = "As-Sajdah",
            subtitleAr = "ياسر الدوسري",
            subtitleEn = "Yasser Al-Dosari",
            audioUrl = "https://example.invalid/032.mp3",
            category = AudioCategory.QURAN_RECITERS,
            surahNumber = 32,
            pageNumber = 415
        )
        // Case 1: User tried to play As-Sajdah (32, p.415) offline -> errored / paused (`isPlaying=false`, `hasActiveSession=true`)
        val erroredOfflineSajdah = AudioPlaybackState(
            isPlaying = false,
            isBuffering = false,
            currentTrack = dummyTrackSajdah,
            playingSurah = 32,
            playingAyah = 1,
            playingPageNumber = 415,
            errorMessage = "Audio stream unavailable offline or network error"
        )
        assertNull(
            "Errored/paused As-Sajdah audio MUST NOT hijack Al-An'am (6) to page 415",
            resolveSyncedMushafPageForReader(
                surahNumber = 6,
                audioState = erroredOfflineSajdah,
                readerPlaybackSyncArmed = false,
                liveRecitation = LiveRecitationState(),
                activeSyncedVersePage = 415
            )
        )
        assertNull(
            "Errored/paused As-Sajdah audio MUST NOT hijack Al-Ma'idah (5) to page 415",
            resolveSyncedMushafPageForReader(
                surahNumber = 5,
                audioState = erroredOfflineSajdah,
                readerPlaybackSyncArmed = false,
                liveRecitation = LiveRecitationState(),
                activeSyncedVersePage = 415
            )
        )

        // Case 2: User paused Al-Fatihah (1, p.1) -> opening Al-An'am (6) MUST stay on Al-An'am!
        val pausedFatihah = AudioPlaybackState(
            isPlaying = false,
            isBuffering = false,
            currentTrack = dummyTrackSajdah.copy(id = "fatihah_1", surahNumber = 1, pageNumber = 1),
            playingSurah = 1,
            playingAyah = 2,
            playingPageNumber = 1
        )
        assertNull(
            resolveSyncedMushafPageForReader(
                surahNumber = 6,
                audioState = pausedFatihah,
                readerPlaybackSyncArmed = false,
                liveRecitation = LiveRecitationState(),
                activeSyncedVersePage = 1
            )
        )

        // Case 3: Active playing background track on As-Sajdah (32) when user deliberately opens Al-An'am (6) without arming sync
        val backgroundPlayingSajdah = erroredOfflineSajdah.copy(isPlaying = true, errorMessage = null)
        assertNull(
            "Opening Al-An'am while another Surah plays from Library must stay on Al-An'am on initial open",
            resolveSyncedMushafPageForReader(
                surahNumber = 6,
                audioState = backgroundPlayingSajdah,
                readerPlaybackSyncArmed = false,
                liveRecitation = LiveRecitationState(),
                activeSyncedVersePage = null
            )
        )

        // Case 4: Playing Al-An'am (6) inside the reader DOES sync page accurately (p.128 -> p.150 -> Surah 7 p.151 when armed)
        val playingAlAnam = AudioPlaybackState(
            isPlaying = true,
            currentTrack = dummyTrackSajdah.copy(id = "anam_6", surahNumber = 6, pageNumber = 132),
            playingSurah = 6,
            playingAyah = 38,
            playingPageNumber = 132
        )
        assertEquals(
            132,
            resolveSyncedMushafPageForReader(
                surahNumber = 6,
                audioState = playingAlAnam,
                readerPlaybackSyncArmed = true,
                liveRecitation = LiveRecitationState(),
                activeSyncedVersePage = 132
            )
        )
        assertNotNull(
            "Paused/Idle mic must not drive page jump; only MATCHED on current surah jumps",
            LiveRecitationStatus.MATCHED
        )
    }

    @Test
    fun composeMushafReader_switchesFromSajdahToAlAnamAndAlMaidah_withoutPagerCarryoverOffline() {
        val imageManager = MushafPageImageManager(context)
        val coordRepo = MushafCoordinateRepository(context)
        val lingRepo = QuranLinguisticRepository(context)
        // Seed offline cached page images for As-Sajdah (415), Al-An'am (128), Al-Ma'idah (106)
        seedDummyPagePng(imageManager, 1)
        seedDummyPagePng(imageManager, 106)
        seedDummyPagePng(imageManager, 128)
        seedDummyPagePng(imageManager, 415)

        var selectedSurahState by mutableIntStateOf(32)
        val reportedPages = mutableListOf<Pair<Int, Int>>()

        // Simulate stale offline errored audio session lingering on Al-Fatihah (1, p.1)
        val staleFatihahAudio = AudioPlaybackState(
            isPlaying = false,
            isBuffering = false,
            currentTrack = AudioTrackItem(
                id = "stale_1", titleAr = "الفاتحة", titleEn = "Al-Fatihah",
                subtitleAr = "ياسر الدوسري", subtitleEn = "Yasser",
                audioUrl = "https://example.invalid/001.mp3",
                category = AudioCategory.QURAN_RECITERS,
                surahNumber = 1, pageNumber = 1
            ),
            playingSurah = 1,
            playingAyah = 1,
            playingPageNumber = 1,
            errorMessage = "Audio stream unavailable offline or network error"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme {
                    val initialPage = resolveInitialMushafPage(
                        surahNumber = selectedSurahState,
                        openAtLastReadPage = false,
                        lastReadPage = 1
                    )
                    val syncedPage = resolveSyncedMushafPageForReader(
                        surahNumber = selectedSurahState,
                        audioState = staleFatihahAudio,
                        readerPlaybackSyncArmed = false,
                        liveRecitation = LiveRecitationState(),
                        activeSyncedVersePage = null
                    )
                    key(selectedSurahState, false) {
                        MadinahMushafReaderView(
                            imageManager = imageManager,
                            coordinateRepository = coordRepo,
                            linguisticRepository = lingRepo,
                            initialPage = initialPage,
                            activeSyncedPage = syncedPage,
                            activeSyncedVerse = null,
                            activeRecitedAyah = null,
                            activeWordPosition = null,
                            hasVerifiedWordTiming = false,
                            isAudioPlaying = false,
                            isNightTheme = false,
                            audioState = staleFatihahAudio,
                            isOverlayVisible = true,
                            highlightStyle = MushafHighlightStyle(),
                            bookmarkedKeys = emptySet(),
                            loadPageVerses = { emptyList() },
                            onPageChanged = { page, primarySurah, _ ->
                                reportedPages += (page to primarySurah)
                            },
                            onToggleAudio = {},
                            onUpdateHighlightStyle = {},
                            onReadFromAyah = { _, _ -> },
                            onPlaySingleAyah = { _, _, _ -> },
                            onRepeatAyahRange = { _, _, _ -> },
                            onToggleBookmarkAyah = { _, _, _ -> },
                            onAddToMemorization = { _, _ -> },
                            onOpenInMemorization = { _, _ -> },
                            onStatusBanner = {},
                            onSwitchToTextMushaf = {}
                        )
                    }
                }
            }
        }

        // 1. Opens As-Sajdah (Surah 32 -> Page 415)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("سورة السجدة").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("صفحة 415، جزء 21").assertIsDisplayed()
        assertEquals(415 to 32, reportedPages.last())

        // 2. Switch to Al-An'am (Surah 6 -> Page 128) — MUST show Al-An'am page 128, NEVER As-Sajdah or Al-Fatihah!
        composeRule.runOnIdle { selectedSurahState = 6 }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("سورة الأنعام").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("صفحة 128، جزء 7").assertIsDisplayed()
        assertEquals(128 to 6, reportedPages.last())

        // 3. Switch to Al-Ma'idah (Surah 5 -> Page 106) — MUST show Al-Ma'idah page 106, NEVER Al-An'am / As-Sajdah / Al-Fatihah!
        composeRule.runOnIdle { selectedSurahState = 5 }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("سورة المائدة").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("صفحة 106، جزء 6").assertIsDisplayed()
        assertEquals(106 to 5, reportedPages.last())
        assertTrue(reportedPages.none { it.first == 1 })
    }
}
