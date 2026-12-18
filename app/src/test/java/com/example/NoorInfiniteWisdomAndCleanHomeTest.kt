package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.AppLanguage
import com.example.domain.model.QuranReciter
import com.example.domain.model.ThemeMode
import com.example.domain.wisdom.InfiniteWisdomEngine
import com.example.notifications.NoorAlarmReceiver
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalIs24HourFormat
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.theme.NoorTheme
import com.example.viewmodel.NoorViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1200dp")
class NoorInfiniteWisdomAndCleanHomeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        (ctx.applicationContext as? NoorApplication)?.cancelBackgroundStartupForTest()
        NoorAlarmReceiver.cancelPendingAsyncForTest()
    }

    @After
    fun tearDown() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        (ctx.applicationContext as? NoorApplication)?.cancelBackgroundStartupForTest()
        NoorAlarmReceiver.cancelPendingAsyncForTest()
    }

    @Test
    @Config(application = Application::class)
    fun infiniteWisdomEngine_neverRepeatsAyahsOrHadithsAcrossFullCyclesAndDayRollovers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = InfiniteWisdomEngine.openPrefs(context)
        prefs.clear()

        val ayahPoolSize = InfiniteWisdomEngine.buildOfflineAyahPool().size
        assertTrue("Offline Ayah pool must have >= 40 verses", ayahPoolSize >= 40)

        val drawnAyahKeys = linkedSetOf<String>()
        repeat(ayahPoolSize) { i ->
            val snap = InfiniteWisdomEngine.advanceAyahOffline(prefs, "2026-12-${10 + (i % 20)}")
            assertTrue("Repeat detected before completing full offline Ayah cycle at draw $i: ${snap.item.key}", drawnAyahKeys.add(snap.item.key))
        }
        assertEquals(ayahPoolSize, drawnAyahKeys.size)

        // Wrap-around draw must NOT immediately repeat the last drawn Ayah
        val lastBeforeWrap = drawnAyahKeys.last()
        val afterWrap = InfiniteWisdomEngine.advanceAyahOffline(prefs, "2027-01-05")
        assertNotEquals(lastBeforeWrap, afterWrap.item.key)

        // Same-day reload returns exact stable Ayah; next-day rollover advances automatically
        val (sameDay, shouldFetchSameDay) = InfiniteWisdomEngine.loadOrInitializeDailyAyah(prefs, "2027-01-05")
        assertFalse(shouldFetchSameDay)
        assertEquals(afterWrap.item.key, sameDay.item.key)

        val (nextDay, shouldFetchNextDay) = InfiniteWisdomEngine.loadOrInitializeDailyAyah(prefs, "2027-01-06")
        assertTrue(shouldFetchNextDay)
        assertNotEquals(afterWrap.item.key, nextDay.item.key)

        // Offline Hadith pool cycle
        val hadithPoolSize = InfiniteWisdomEngine.buildOfflineHadithPool().size
        assertTrue("Offline Hadith pool must have >= 25 narrations", hadithPoolSize >= 25)
        val drawnHadithIds = linkedSetOf<String>()
        repeat(hadithPoolSize) { i ->
            val snap = InfiniteWisdomEngine.advanceHadithOffline(prefs, "2026-12-${10 + (i % 20)}")
            assertTrue("Repeat detected before completing full offline Hadith cycle at draw $i: ${snap.item.id}", drawnHadithIds.add(snap.item.id))
        }
        assertEquals(hadithPoolSize, drawnHadithIds.size)

        val lastHadithBeforeWrap = drawnHadithIds.last()
        val wrappedHadith = InfiniteWisdomEngine.advanceHadithOffline(prefs, "2027-01-05")
        assertNotEquals(lastHadithBeforeWrap, wrappedHadith.item.id)

        // Online unseen selectors respect range bounds 1..6236 and Bukhari/Muslim pools
        val seenNums = mutableSetOf<Int>()
        repeat(120) {
            val num = InfiniteWisdomEngine.pickNextUnseenGlobalAyahNumber(prefs)
            assertTrue(num in 1..InfiniteWisdomEngine.TOTAL_QURAN_VERSES)
            seenNums.add(num)
        }
        assertTrue(seenNums.size >= 100)

        val targets = mutableSetOf<String>()
        repeat(40) {
            val (col, num) = InfiniteWisdomEngine.pickNextUnseenOnlineHadithTarget(prefs)
            targets.add("${col.key}_$num")
        }
        assertTrue("Online targets should cover both Bukhari and Muslim", targets.any { it.startsWith("bukhari_") } && targets.any { it.startsWith("muslim_") })
    }

    @Test
    fun homeScreen_keepsOnlyDailyRingRemovedRestoresOtherCardsAndCyclesInfiniteAyahAndHadith() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NoorViewModel(app)

        composeRule.setContent {
            NoorTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ARABIC,
                    LocalIs24HourFormat provides false
                ) {
                    HomeScreen(
                        viewModel = vm,
                        onOpenPrayers = {},
                        onOpenQibla = {},
                        onOpenAdhkar = {},
                        onOpenMorningAdhkar = {},
                        onOpenEveningAdhkar = {},
                        onOpenAdhkarCategory = {},
                        onOpenTasbih = {},
                        onOpenQuran = {},
                        onOpenSurah = {},
                        onOpenAudioLibrary = {},
                        onOpenMosques = {},
                        onOpenCalendar = {},
                        onOpenStats = {},
                        onOpenSettings = {},
                        onOpenFounderProfile = {},
                        onOpenSupport = {},
                        onOpenNotifications = {},
                        onOpenAdminCenter = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // Removed clutter, Tasbih/Quick Dhikr, Share App & Certificates Hub cards MUST NOT appear on HomeScreen
        assertTrue(composeRule.onAllNodesWithTag("home_daily_noor_ring_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("daily_noor_ring_dial").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("home_live_sacred_moment_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("sacred_dhikr_pulse_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("home_private_wishes_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("home_supporter_sadaqah_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("home_growth_hub_card").fetchSemanticsNodes().isEmpty())

        // Kept essential cards: Prayer Hero, Endless Ayah, Sunnah Tracker, Adhkar & Endless Hadith
        composeRule.onNodeWithTag("home_screen").performScrollToNode(hasTestTag("hero_next_prayer_card"))
        composeRule.onNodeWithTag("hero_next_prayer_card").assertIsDisplayed()

        composeRule.onNodeWithTag("home_screen").performScrollToNode(hasTestTag("home_sunnah_daily_tracker_card"))
        composeRule.onNodeWithTag("home_sunnah_daily_tracker_card").assertIsDisplayed()

        composeRule.onNodeWithTag("home_screen").performScrollToNode(hasTestTag("home_morning_adhkar_card"))
        composeRule.onNodeWithTag("home_morning_adhkar_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_evening_adhkar_card").assertIsDisplayed()

        // Endless Ayah card cycles without repeat
        composeRule.onNodeWithTag("home_screen").performScrollToNode(hasTestTag("home_daily_ayah_card"))
        composeRule.onNodeWithTag("home_daily_ayah_card").assertIsDisplayed()
        val firstAyahKey = vm.infiniteDailyAyah.value.item.key
        composeRule.onNodeWithTag("home_next_ayah_btn").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            vm.infiniteDailyAyah.value.item.key != firstAyahKey && !vm.isRefreshingDailyAyah.value
        }
        assertNotEquals(firstAyahKey, vm.infiniteDailyAyah.value.item.key)

        // Endless Hadith card cycles without repeat
        composeRule.onNodeWithTag("home_screen").performScrollToNode(hasTestTag("home_daily_hadith_card"))
        composeRule.onNodeWithTag("home_daily_hadith_card").assertIsDisplayed()
        val firstHadithId = vm.infiniteDailyHadith.value.item.id
        composeRule.onNodeWithTag("home_next_hadith_btn").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            vm.infiniteDailyHadith.value.item.id != firstHadithId && !vm.isRefreshingDailyHadith.value
        }
        assertNotEquals(firstHadithId, vm.infiniteDailyHadith.value.item.id)
    }

    @Test
    fun quranScreen_removesEcosystemHubAndProvidesPureQuranPillarsTelemetryAndFilters() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NoorViewModel(app)
        var tafseerOpened = 0
        var tajweedOpened = 0
        var hifzOpened = 0
        var khatmOpened = 0
        var searchOpened = 0

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    QuranScreen(
                        viewModel = vm,
                        onOpenSurah = {},
                        onOpenTafseer = { tafseerOpened += 1 },
                        onOpenTajweed = { tajweedOpened += 1 },
                        onOpenHifzAi = { hifzOpened += 1 },
                        onOpenKhatm = { khatmOpened += 1 },
                        onOpenGlobalQuranSearch = { searchOpened += 1 }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("quran_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("continue_reading_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_hero_khatm_telemetry", useUnmergedTree = true).assertIsDisplayed()

        // Ecosystem hub / drawer MUST be completely absent from the Quran tab
        assertTrue(composeRule.onAllNodesWithTag("quran_features_hub_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("quran_features_expanded_grid").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("quran_features_more_pill").fetchSemanticsNodes().isEmpty())

        // Sleek 1-row pure Quran pillars work smoothly
        composeRule.onNodeWithTag("quran_quick_pillars_row").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_pillar_tafseer").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("quran_pillar_tajweed").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("quran_pillar_hifz").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("quran_pillar_khatm").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("quran_quick_pillars_row")
            .performScrollToNode(hasTestTag("quran_pillar_search"))
        composeRule.onNodeWithTag("quran_pillar_search").assertIsDisplayed().performClick()

        assertEquals(1, tafseerOpened)
        assertEquals(1, tajweedOpened)
        assertEquals(1, hifzOpened)
        assertEquals(1, khatmOpened)
        assertEquals(1, searchOpened)

        // Revelation filter strips allow instant filtering (e.g. Juz Amma hides Al-Baqarah)
        composeRule.onNodeWithTag("quran_surah_filter_row").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_surah_filter_short").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("surah_item_2").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("quran_surah_filter_all").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_lazy_list").performScrollToNode(hasTestTag("surah_item_2"))
        composeRule.onNodeWithTag("surah_item_2").assertIsDisplayed()
    }

    @Test
    fun quranScreen_quickMashayikhStripIncludes15RecitersAndUpdatesActiveReciter() {
        assertEquals(15, QuranReciter.entries.size)
        QuranReciter.entries.forEach { reciter ->
            val surahUrl = reciter.fullSurahUrl(1)
            val ayahUrl = reciter.ayahAudioUrl(1, 1)
            assertTrue("Expected HTTPS surah URL for ${reciter.id}", surahUrl.startsWith("https://"))
            assertTrue("Expected HTTPS ayah URL for ${reciter.id}", ayahUrl.startsWith("https://"))
        }

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NoorViewModel(app)

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    QuranScreen(
                        viewModel = vm,
                        onOpenSurah = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("quran_screen_reciters_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_screen_reciters_strip")
            .performScrollToNode(hasTestTag("quran_quick_reciter_${QuranReciter.SUDAIS.id}"))
        composeRule.onNodeWithTag("quran_quick_reciter_${QuranReciter.SUDAIS.id}").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        val deadline = System.currentTimeMillis() + 6_000L
        while (vm.preferences.value.quranReciter != QuranReciter.SUDAIS && System.currentTimeMillis() < deadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
            Thread.sleep(50L)
        }
        assertEquals(
            "Expected active reciter SUDAIS after tapping strip, but was ${vm.preferences.value.quranReciter}",
            QuranReciter.SUDAIS,
            vm.preferences.value.quranReciter
        )
    }
}
