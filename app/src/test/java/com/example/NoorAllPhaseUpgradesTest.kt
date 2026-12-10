package com.example

import android.app.AlarmManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.data.local.prefs.UserPreferences
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.QuranReadingTheme
import com.example.domain.model.QuranVerse
import com.example.notifications.NoorAlarmScheduler
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.screens.MushafSplitTafsirPane
import com.example.ui.screens.MushafThemeQuickPickerRow
import com.example.ui.screens.resolveMushafNightTheme
import com.example.ui.theme.NoorTheme
import com.example.widgets.AdhkarWirdWidgetProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class NoorAllPhaseUpgradesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun madinahMushafSpreadPairing_returnsRtlOddRightEvenLeftPairs() {
        assertEquals(1 to 2, MadinahMushafPageCatalog.spreadPairForPage(1))
        assertEquals(1 to 2, MadinahMushafPageCatalog.spreadPairForPage(2))
        assertEquals(3 to 4, MadinahMushafPageCatalog.spreadPairForPage(3))
        assertEquals(3 to 4, MadinahMushafPageCatalog.spreadPairForPage(4))
        assertEquals(603 to 604, MadinahMushafPageCatalog.spreadPairForPage(603))
        assertEquals(603 to 604, MadinahMushafPageCatalog.spreadPairForPage(604))
    }

    @Test
    fun emeraldComfortTheme_persistsAcrossReloadAndResolvesDaylight() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = UserPreferencesRepository(context)
        repo.setQuranReadingTheme(QuranReadingTheme.EMERALD_COMFORT)

        val reloaded = repo.getPreferencesOnce()
        assertEquals(QuranReadingTheme.EMERALD_COMFORT, reloaded.quranReadingTheme)
        assertFalse(resolveMushafNightTheme(reloaded.quranReadingTheme, appIsDark = true))
        assertFalse(resolveMushafNightTheme(QuranReadingTheme.SEPIA, appIsDark = true))
        assertTrue(resolveMushafNightTheme(QuranReadingTheme.NIGHT, appIsDark = false))
    }

    @Test
    fun sahurReminder_defaultsDisabledUntilEnabledAndComputesPreFajrTrigger() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = shadowOf(alarmManager)

        val defaults = UserPreferences()
        assertFalse(defaults.sahurReminderEnabled)
        assertEquals(45, defaults.sahurMinutesBeforeFajr)

        shadowAlarmManager.scheduledAlarms.clear()
        NoorAlarmScheduler.rescheduleAll(context, defaults)
        val defaultTypes = shadowAlarmManager.scheduledAlarms.mapNotNull { alarm ->
            shadowOf(alarm.operation).savedIntent?.getStringExtra(NoorAlarmScheduler.EXTRA_REMINDER_TYPE)
        }
        assertFalse("Sahur must NOT be scheduled by default", "sahur" in defaultTypes)

        // Verify trigger timing math relative to Fajr
        val now = 1_700_000_000_000L
        val todayFajr = now + 5 * 3600_000L
        val tomorrowFajr = todayFajr + 24 * 3600_000L
        assertEquals(
            todayFajr - 45 * 60_000L,
            NoorAlarmScheduler.computeNextSahurTriggerMillis(todayFajr, tomorrowFajr, 45, now)
        )
        // If today's Fajr - 60m already passed, roll to tomorrow's Fajr - 60m
        assertEquals(
            tomorrowFajr - 60 * 60_000L,
            NoorAlarmScheduler.computeNextSahurTriggerMillis(now + 20 * 60_000L, tomorrowFajr, 60, now)
        )

        val repo = UserPreferencesRepository(context)
        repo.setSahurReminder(enabled = true, minutesBeforeFajr = 60)
        val enabledPrefs = repo.getPreferencesOnce()
        assertTrue(enabledPrefs.sahurReminderEnabled)
        assertEquals(60, enabledPrefs.sahurMinutesBeforeFajr)

        shadowAlarmManager.scheduledAlarms.clear()
        NoorAlarmScheduler.rescheduleAll(context, enabledPrefs)
        val sahurIntent = shadowAlarmManager.scheduledAlarms
            .mapNotNull { shadowOf(it.operation).savedIntent }
            .firstOrNull { it.getStringExtra(NoorAlarmScheduler.EXTRA_REMINDER_TYPE) == "sahur" }
        assertNotNull("Sahur alarm must schedule once user enables it", sahurIntent)

        val (arTitle, _) = NoorAlarmScheduler.reminderCopy("sahur", AppLanguage.ARABIC)
        assertTrue(arTitle.contains("السحور"))
    }

    @Test
    fun adhkarWirdWidget_incrementsCounterAndCyclesDhikr() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val beforeCount = AdhkarWirdWidgetProvider.getTodayWirdCount(context)
        val beforeDhikr = AdhkarWirdWidgetProvider.getCurrentDhikrIndex(context)

        assertTrue(AdhkarWirdWidgetProvider.handleWidgetAction(context, AdhkarWirdWidgetProvider.ACTION_WIRD_PLUS_ONE))
        assertEquals(beforeCount + 1, AdhkarWirdWidgetProvider.getTodayWirdCount(context))

        assertTrue(AdhkarWirdWidgetProvider.handleWidgetAction(context, AdhkarWirdWidgetProvider.ACTION_NEXT_DHIKR))
        val expectedNext = (beforeDhikr + 1) % AdhkarWirdWidgetProvider.DHIKR_ITEMS.size
        assertEquals(expectedNext, AdhkarWirdWidgetProvider.getCurrentDhikrIndex(context))
    }

    @Test
    fun uiEnhancements_renderWaveformPaperPickerAndSplitTafsirCleanly() {
        var chosenTheme = QuranReadingTheme.LIGHT
        composeRule.setContent {
            NoorTheme {
                var selectedTheme by remember { mutableStateOf(QuranReadingTheme.LIGHT) }
                androidx.compose.foundation.layout.Column {
                    AudioWaveformVisualizer(isPlaying = true)
                    MushafThemeQuickPickerRow(
                        selectedTheme = selectedTheme,
                        effectiveNight = false,
                        onSelectTheme = {
                            selectedTheme = it
                            chosenTheme = it
                        }
                    )
                    MushafSplitTafsirPane(
                        pageNumber = 1,
                        surahNameAr = "الفاتحة",
                        verses = listOf(
                            QuranVerse(
                                surahNumber = 1,
                                numberInSurah = 1,
                                globalNumber = 1,
                                textUthmani = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                tafsirAr = "تفسير البسملة",
                                audioUrl = "",
                                translationEn = "In the name of Allah",
                                pageNumber = 1,
                                juzNumber = 1,
                                hizbQuarter = 1
                            )
                        ),
                        activeRecitedAyah = 1 to 1,
                        selectedAyahKey = null,
                        isOverlayBottomBarVisible = false,
                        isDark = false,
                        onPlayAyah = { _, _, _ -> },
                        onClose = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("audio_live_waveform").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_paper_theme_emerald_comfort").assertIsDisplayed().performClick()
        assertEquals(QuranReadingTheme.EMERALD_COMFORT, chosenTheme)
        composeRule.onNodeWithTag("mushaf_split_tafsir_pane").assertIsDisplayed()
    }
}
