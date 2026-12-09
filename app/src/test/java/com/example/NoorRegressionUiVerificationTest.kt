package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.audio.AudioPlaybackState
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.data.quran.MushafCoordinateRepository
import com.example.data.quran.MushafHighlightStyle
import com.example.data.quran.MushafPageImageManager
import com.example.data.quran.QuranLinguisticRepository
import com.example.domain.model.QuranReadingTheme
import com.example.domain.model.QuranReciter
import com.example.ui.components.AdhkarCompletedStatusBanner
import com.example.ui.components.AdhkarCompletionCelebrationOverlay
import com.example.ui.components.ChooseReciterButton
import com.example.ui.screens.MadinahMushafReaderView
import com.example.ui.screens.resolveMushafNightTheme
import com.example.ui.theme.NoorTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.FileOutputStream

/**
 * Robolectric Jetpack Compose UI verification for NOOR's simplified single "Choose Reciter" control
 * and distraction-free Madinah Mushaf 1-tap overlay behavior.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NoorRegressionUiVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun chooseReciterButton_rendersSingleButtonOpensAllRecitersUpdatesSelectionAndCloses() {
        var latestReciter = QuranReciter.YASSER_AL_DOSARI

        composeRule.setContent {
            NoorTheme {
                var selected by remember { mutableStateOf(QuranReciter.YASSER_AL_DOSARI) }
                ChooseReciterButton(
                    selectedReciter = selected,
                    onSelectReciter = { next ->
                        selected = next
                        latestReciter = next
                    }
                )
            }
        }

        // 1. Exactly ONE "Choose Reciter" button is visible; NO reciter list dialog is visible initially
        composeRule.onAllNodesWithTag("choose_reciter_button").assertCountEquals(1)
        composeRule.onNodeWithTag("choose_reciter_button").assertIsDisplayed()
        composeRule.onAllNodesWithTag("reciter_picker_dialog").assertCountEquals(0)

        // 2. Tap the single Choose Reciter button -> opens clean selection menu with active Sheikh indicated
        composeRule.onNodeWithTag("choose_reciter_button").performClick()
        composeRule.onNodeWithTag("reciter_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag(
            "reciter_selected_indicator_${QuranReciter.YASSER_AL_DOSARI.id}",
            useUnmergedTree = true
        ).assertIsDisplayed()

        // 3. Select a different reciter (Alafasy) -> updates selection and immediately closes menu
        composeRule.onNodeWithTag("reciter_option_${QuranReciter.ALAFASY.id}").performClick()
        composeRule.waitForIdle()

        assertEquals(QuranReciter.ALAFASY, latestReciter)
        composeRule.onAllNodesWithTag("reciter_picker_dialog").assertCountEquals(0)

        // 4. Re-opening shows Alafasy as the newly selected reciter
        composeRule.onNodeWithTag("choose_reciter_button").performClick()
        composeRule.onNodeWithTag(
            "reciter_selected_indicator_${QuranReciter.ALAFASY.id}",
            useUnmergedTree = true
        ).assertIsDisplayed()
    }

    @Test
    fun madinahMushafReader_distractionFreeByDefaultAndOneTapTogglesMinimalOverlayBars() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val imageManager = MushafPageImageManager(context)
        val coordRepo = MushafCoordinateRepository(context)
        val linguisticRepo = QuranLinguisticRepository(context)

        // Pre-seed valid cached PNGs for pages 1-2 (padded > MIN_VALID_IMAGE_BYTES) so offline bitmap loads cleanly
        listOf(1, 2).forEach { page ->
            val file = imageManager.pageFile(page)
            file.parentFile?.mkdirs()
            val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                // Append harmless trailing padding bytes after PNG IEND chunk if compressed 128x128 is < 4KB
                out.write(ByteArray(4500))
            }
            bmp.recycle()
        }

        composeRule.setContent {
            NoorTheme {
                var overlayVisible by remember { mutableStateOf(false) }
                var audioState by remember { mutableStateOf(AudioPlaybackState()) }
                MadinahMushafReaderView(
                    imageManager = imageManager,
                    coordinateRepository = coordRepo,
                    linguisticRepository = linguisticRepo,
                    initialPage = 1,
                    activeSyncedPage = null,
                    activeSyncedVerse = null,
                    activeRecitedAyah = null,
                    activeWordPosition = null,
                    hasVerifiedWordTiming = false,
                    isAudioPlaying = audioState.isPlaying,
                    isNightTheme = false,
                    audioState = audioState,
                    selectedReciterName = QuranReciter.YASSER_AL_DOSARI.nameAr,
                    isOverlayVisible = overlayVisible,
                    onToggleOverlay = { overlayVisible = !overlayVisible },
                    highlightStyle = MushafHighlightStyle(),
                    bookmarkedKeys = emptySet(),
                    loadPageVerses = { emptyList() },
                    onPageChanged = { _, _, _ -> },
                    onToggleAudio = {
                        audioState = if (audioState.hasActiveSession) {
                            audioState.copy(isPlaying = !audioState.isPlaying)
                        } else {
                            audioState.copy(isPlaying = true, playingSurah = 1, playingAyah = 1)
                        }
                    },
                    onStopAudio = { audioState = AudioPlaybackState() },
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

        composeRule.waitForIdle()

        // 1. Default view is pure distraction-free Mushaf page with zero overlay bars
        composeRule.onNodeWithTag("madinah_mushaf_pager").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_interactive_page_1").assertIsDisplayed()
        composeRule.onAllNodesWithTag("mushaf_top_overlay_bar").assertCountEquals(0)
        composeRule.onAllNodesWithTag("mushaf_bottom_overlay_bar").assertCountEquals(0)

        // 2. One single tap when NO Sheikh is playing shows minimal idle bottom bar: [Play | Reciter Name | Chevron]
        composeRule.onNodeWithTag("mushaf_interactive_page_1").performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mushaf_top_overlay_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_bottom_overlay_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_reader_back_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_bookmark_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_tafsir_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_more_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("mushaf_overlay_play_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_reciter_btn").assertIsDisplayed()
        composeRule.onNodeWithText(QuranReciter.YASSER_AL_DOSARI.nameAr).assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_collapse_btn").assertIsDisplayed()
        composeRule.onAllNodesWithTag("mushaf_overlay_stop_btn").assertCountEquals(0)
        composeRule.onAllNodesWithTag("mushaf_overlay_prev_btn").assertCountEquals(0)
        composeRule.onAllNodesWithTag("mushaf_overlay_next_btn").assertCountEquals(0)
        composeRule.onAllNodesWithTag("mushaf_overlay_repeat_btn").assertCountEquals(0)
        composeRule.onAllNodesWithTag("mushaf_overlay_speed_btn").assertCountEquals(0)
        composeRule.onAllNodesWithTag("mushaf_overlay_settings_btn").assertCountEquals(0)

        // 3. Tapping Play activates Sheikh playback -> bottom bar switches smoothly to 7-icon transport row
        composeRule.onNodeWithTag("mushaf_overlay_play_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mushaf_overlay_stop_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_prev_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_play_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_next_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_repeat_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_speed_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_overlay_settings_btn").assertIsDisplayed()

        // 4. Second single tap on page hides both overlay bars again cleanly
        composeRule.onNodeWithTag("mushaf_interactive_page_1").performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("mushaf_top_overlay_bar").assertCountEquals(0)
        composeRule.onAllNodesWithTag("mushaf_bottom_overlay_bar").assertCountEquals(0)
    }

    @Test
    fun adhkarCompletionCelebration_displaysOnCompletionDismissesAndReplaysFromBanner() {
        var restartTriggered = false
        composeRule.setContent {
            NoorTheme {
                var showCelebration by remember { mutableStateOf(false) }
                androidx.compose.foundation.layout.Box {
                    androidx.compose.foundation.layout.Column {
                        AdhkarCompletedStatusBanner(
                            collectionTitleAr = "أذكار الصباح",
                            collectionTitleEn = "Morning Adhkar",
                            totalCount = 12,
                            onReplayEffect = { showCelebration = true }
                        )
                        androidx.compose.material3.Button(
                            onClick = { showCelebration = true },
                            modifier = androidx.compose.ui.Modifier.testTag("trigger_finish_adhkar")
                        ) {
                            androidx.compose.material3.Text("Finish")
                        }
                    }
                    AdhkarCompletionCelebrationOverlay(
                        visible = showCelebration,
                        collectionTitleAr = "أذكار الصباح",
                        collectionTitleEn = "Morning Adhkar",
                        completedCount = 12,
                        totalCount = 12,
                        onDismiss = { showCelebration = false },
                        onRestart = {
                            restartTriggered = true
                            showCelebration = false
                        }
                    )
                }
            }
        }

        // Inline banner visible; overlay hidden initially
        composeRule.onNodeWithTag("adhkar_completed_inline_banner").assertIsDisplayed()
        composeRule.onAllNodesWithTag("adhkar_completion_celebration").assertCountEquals(0)

        // Trigger completion -> celebration overlay appears with dismiss & restart controls
        composeRule.onNodeWithTag("trigger_finish_adhkar").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_completion_celebration").assertIsDisplayed()
        composeRule.onNodeWithTag("adhkar_completion_dismiss_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("adhkar_completion_restart_btn").assertIsDisplayed()

        // Dismiss -> closes cleanly
        composeRule.onNodeWithTag("adhkar_completion_dismiss_btn").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("adhkar_completion_celebration").assertCountEquals(0)

        // Tapping inline banner replays the celebration; tapping restart fires onRestart
        composeRule.onNodeWithTag("adhkar_completed_inline_banner").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_completion_celebration").assertIsDisplayed()

        composeRule.onNodeWithTag("adhkar_completion_restart_btn").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        assertEquals(true, restartTriggered)
        composeRule.onAllNodesWithTag("adhkar_completion_celebration").assertCountEquals(0)
    }

    @Test
    fun madinahMushafDayNightToggle_persistsInUserPreferencesAndSurvivesExitAndReentry() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = UserPreferencesRepository(context)
        val imageManager = MushafPageImageManager(context)
        val coordRepo = MushafCoordinateRepository(context)
        val linguisticRepo = QuranLinguisticRepository(context)

        val file1 = imageManager.pageFile(1)
        file1.parentFile?.mkdirs()
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        FileOutputStream(file1).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.write(ByteArray(4500))
        }
        bmp.recycle()

        // App defaults to dark mode + AUTO reading theme (starts Mushaf in Night mode)
        runBlocking { prefsRepo.setQuranReadingTheme(QuranReadingTheme.AUTO) }
        val initialResolvedNight = resolveMushafNightTheme(
            readingTheme = runBlocking { prefsRepo.getPreferencesOnce().quranReadingTheme },
            appIsDark = true
        )
        assertTrue(initialResolvedNight)

        var latestSavedNight = initialResolvedNight
        composeRule.setContent {
            NoorTheme {
                var overlayVisible by remember { mutableStateOf(true) }
                var isNight by remember { mutableStateOf(initialResolvedNight) }
                MadinahMushafReaderView(
                    imageManager = imageManager,
                    coordinateRepository = coordRepo,
                    linguisticRepository = linguisticRepo,
                    initialPage = 1,
                    activeSyncedPage = null,
                    activeSyncedVerse = null,
                    activeRecitedAyah = null,
                    activeWordPosition = null,
                    hasVerifiedWordTiming = false,
                    isAudioPlaying = false,
                    isNightTheme = isNight,
                    onToggleNightTheme = { nextNight ->
                        isNight = nextNight
                        latestSavedNight = nextNight
                        runBlocking {
                            prefsRepo.setQuranReadingTheme(
                                if (nextNight) QuranReadingTheme.NIGHT else QuranReadingTheme.LIGHT
                            )
                        }
                    },
                    isOverlayVisible = overlayVisible,
                    onToggleOverlay = { overlayVisible = !overlayVisible },
                    highlightStyle = MushafHighlightStyle(),
                    bookmarkedKeys = emptySet(),
                    loadPageVerses = { emptyList() },
                    onPageChanged = { _, _, _ -> },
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
        composeRule.waitForIdle()

        // Open overflow menu and switch from Night mode to Daylight Parchment
        composeRule.onNodeWithTag("mushaf_overlay_more_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_overlay_theme_toggle_btn").performClick()
        composeRule.waitForIdle()

        assertFalse(latestSavedNight)
        val reloadedAfterDay = runBlocking { prefsRepo.getPreferencesOnce() }
        assertEquals(QuranReadingTheme.LIGHT, reloadedAfterDay.quranReadingTheme)
        // Re-entering Mushaf even while app theme is DARK must stay in Daylight mode
        assertFalse(resolveMushafNightTheme(reloadedAfterDay.quranReadingTheme, appIsDark = true))

        // Switch back to Night mode and verify it persists too (even if app theme is LIGHT)
        composeRule.onNodeWithTag("mushaf_overlay_more_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_overlay_theme_toggle_btn").performClick()
        composeRule.waitForIdle()

        assertTrue(latestSavedNight)
        val reloadedAfterNight = runBlocking { prefsRepo.getPreferencesOnce() }
        assertEquals(QuranReadingTheme.NIGHT, reloadedAfterNight.quranReadingTheme)
        assertTrue(resolveMushafNightTheme(reloadedAfterNight.quranReadingTheme, appIsDark = false))
    }
}
