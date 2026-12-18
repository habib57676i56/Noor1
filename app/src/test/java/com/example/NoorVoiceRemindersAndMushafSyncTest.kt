package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AdhanCatalog
import com.example.data.local.prefs.UserPreferences
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.data.quran.MushafCoordinateRepository
import com.example.data.quran.MushafHighlightStyle
import com.example.data.quran.MushafPageImageManager
import com.example.data.quran.QuranLinguisticRepository
import com.example.data.quran.QuranWordTimingRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.QuranReciter
import com.example.domain.model.ThemeMode
import com.example.notifications.NoorAlarmScheduler
import com.example.ui.components.SpiritualRemindersStudioSection
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalIs24HourFormat
import com.example.ui.screens.MadinahMushafReaderView
import com.example.ui.theme.NoorTheme
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorVoiceRemindersAndMushafSyncTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var context: Context

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        (app as? NoorApplication)?.cancelBackgroundStartupForTest()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun mushafOverlay_whenVisible_framesPageStrictlyBetweenTopAndBottomBars() {
        val imageManager = MushafPageImageManager(context)
        val coordRepo = MushafCoordinateRepository(context)
        val lingRepo = QuranLinguisticRepository(context)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.ARABIC,
                LocalIs24HourFormat provides false,
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    MadinahMushafReaderView(
                        imageManager = imageManager,
                        coordinateRepository = coordRepo,
                        linguisticRepository = lingRepo,
                        initialPage = 1,
                        activeSyncedPage = 1,
                        activeSyncedVerse = null,
                        activeRecitedAyah = null,
                        activeWordPosition = null,
                        hasVerifiedWordTiming = false,
                        isAudioPlaying = false,
                        isNightTheme = false,
                        isOverlayVisible = true,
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
                        onSwitchToTextMushaf = {},
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Advance past the 200ms inset animation so layout settles cleanly
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()

        val topBounds = composeRule.onNodeWithTag("mushaf_top_overlay_bar")
            .assertExists()
            .getUnclippedBoundsInRoot()
        val bottomBounds = composeRule.onNodeWithTag("mushaf_bottom_overlay_bar")
            .assertExists()
            .getUnclippedBoundsInRoot()
        val pageBounds = composeRule.onNodeWithTag("mushaf_interactive_page_1")
            .assertExists()
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Top overlay bar height must be compact single row (got ${topBounds.bottom - topBounds.top})",
            (topBounds.bottom - topBounds.top).value in 40f..110f
        )
        assertTrue(
            "Bottom overlay bar height must be compact without page slider (got ${bottomBounds.bottom - bottomBounds.top})",
            (bottomBounds.bottom - bottomBounds.top).value in 40f..110f
        )
        assertEquals(
            "Mushaf page must stay full-screen and stationary at top",
            0f,
            pageBounds.top.value,
            1f
        )
        composeRule.onNodeWithTag("mushaf_page_scrubber_strip").assertDoesNotExist()

        // Open compact top settings button -> shows themes & tools inside settings dialog
        composeRule.onNodeWithTag("mushaf_top_settings_btn").assertExists().performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_settings_dialog").assertExists()
        composeRule.onNodeWithTag("mushaf_paper_theme_row").assertExists()
        composeRule.onNodeWithTag("mushaf_in_page_tools_strip").assertExists()
    }

    @Test
    fun wordTimingRepository_normalizesHttpToHttps_andExcludesNonMurattalVariants() {
        assertEquals(
            "https://server11.mp3quran.net/yasser",
            QuranWordTimingRepository.normalizeHttpsUrl("http://server11.mp3quran.net/yasser")
        )
        assertEquals(
            "https://server11.mp3quran.net/yasser",
            QuranWordTimingRepository.normalizeHttpsUrl("  https://server11.mp3quran.net/yasser  ")
        )

        val mixedReads = listOf(
            QuranWordTimingRepository.Mp3QuranTimingRead(
                id = 10,
                name = "عبد الباسط عبد الصمد - مجود",
                folderUrl = "https://server7.mp3quran.net/basit_mjwd/"
            ),
            QuranWordTimingRepository.Mp3QuranTimingRead(
                id = 11,
                name = "عبد الباسط عبد الصمد - ورش عن نافع",
                folderUrl = "https://server7.mp3quran.net/basit_warsh/"
            ),
            QuranWordTimingRepository.Mp3QuranTimingRead(
                id = 12,
                name = "عبد الباسط عبد الصمد - مرتل حفص",
                folderUrl = "https://server7.mp3quran.net/basit_murattal/"
            ),
            QuranWordTimingRepository.Mp3QuranTimingRead(
                id = 20,
                name = "محمود خليل الحصري - معلم",
                folderUrl = "https://server13.mp3quran.net/husr_teacher/"
            ),
            QuranWordTimingRepository.Mp3QuranTimingRead(
                id = 21,
                name = "محمود خليل الحصري - قالون",
                folderUrl = "https://server13.mp3quran.net/husr_qaloon/"
            ),
            QuranWordTimingRepository.Mp3QuranTimingRead(
                id = 22,
                name = "محمود خليل الحصري - مرتل",
                folderUrl = "https://server13.mp3quran.net/husr_hafs/"
            ),
            QuranWordTimingRepository.Mp3QuranTimingRead(
                id = 30,
                name = "ياسر الدوسري - Mujawwad",
                folderUrl = "https://server11.mp3quran.net/yasser_mjwd/"
            ),
            QuranWordTimingRepository.Mp3QuranTimingRead(
                id = 31,
                name = "ياسر الدوسري",
                folderUrl = "https://server11.mp3quran.net/yasser/"
            )
        )

        val basitPick = QuranWordTimingRepository.resolveMp3QuranTimingReadFromList(
            QuranReciter.ABDUL_BASIT,
            mixedReads
        )
        assertEquals(12, basitPick?.id)

        val husaryPick = QuranWordTimingRepository.resolveMp3QuranTimingReadFromList(
            QuranReciter.HUSARY,
            mixedReads
        )
        assertEquals(22, husaryPick?.id)

        val dosariPick = QuranWordTimingRepository.resolveMp3QuranTimingReadFromList(
            QuranReciter.YASSER_AL_DOSARI,
            mixedReads
        )
        assertEquals(31, dosariPick?.id)

        assertTrue(
            QuranWordTimingRepository.isAudioUrlAuthenticForReciter(
                QuranReciter.YASSER_AL_DOSARI,
                "https://server11.mp3quran.net/yasser/001.mp3"
            )
        )
        assertFalse(
            QuranWordTimingRepository.isAudioUrlAuthenticForReciter(
                QuranReciter.ABDUL_BASIT,
                "https://server7.mp3quran.net/basit_mjwd/001.mp3"
            )
        )
        assertFalse(
            QuranWordTimingRepository.isAudioUrlAuthenticForReciter(
                QuranReciter.HUSARY,
                "https://server13.mp3quran.net/husr_warsh/001.mp3"
            )
        )
    }

    @Test
    fun adhanCatalog_exposesAllFiveRemasteredStudioVoicesAsBundledOffline() {
        val voices = AdhanCatalog.reminderVoices(emptyList(), context)
        val expectedIds = listOf(
            AdhanCatalog.VOICE_MORNING_ADHKAR_ID,
            AdhanCatalog.VOICE_EVENING_ADHKAR_ID,
            AdhanCatalog.VOICE_FRIDAY_SALAWAT_ID,
            AdhanCatalog.VOICE_FRIDAY_SALAWAT_SHARE_ID,
            AdhanCatalog.VOICE_TASBIH_BAQIYAT_ID
        )
        expectedIds.forEach { id ->
            val voice = voices.firstOrNull { it.id == id }
            assertNotNull("Expected bundled studio voice $id in reminderVoices", voice)
            assertTrue("Studio voice $id must be bundled offline", voice!!.isBundledOffline)
            assertTrue("Studio voice $id must have valid rawResId", voice.rawResId != 0)
        }
    }

    @Test
    fun alarmScheduler_computesPeriodicTasbihAndFridaySalawatVariantsAndSchedulesBoth() {
        val tz = TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 18, 10, 10, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val nextHourly = NoorAlarmScheduler.computeNextPeriodicIntervalTriggerMillis(
            intervalMinutes = 60,
            anchorHour = 10,
            anchorMinute = 0,
            nowMillis = now,
            timeZone = tz
        )
        assertTrue(
            "Periodic trigger must be strictly in the future (> now + 15s)",
            nextHourly > now + 15_000L
        )
        val nextCal = Calendar.getInstance(tz).apply { timeInMillis = nextHourly }
        assertEquals(11, nextCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, nextCal.get(Calendar.MINUTE))

        assertEquals(
            AdhanCatalog.VOICE_FRIDAY_SALAWAT_ID,
            NoorAlarmScheduler.fridaySalawatVoiceId(UserPreferences.FRIDAY_SALAWAT_VARIANT_ONLY)
        )
        assertEquals(
            AdhanCatalog.VOICE_FRIDAY_SALAWAT_SHARE_ID,
            NoorAlarmScheduler.fridaySalawatVoiceId(UserPreferences.FRIDAY_SALAWAT_VARIANT_SHARE)
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)

        val prefs = UserPreferences(
            language = AppLanguage.ARABIC,
            tasbihReminderEnabled = true,
            tasbihReminderHour = 10,
            tasbihReminderMinute = 0,
            tasbihReminderIntervalMinutes = 60,
            tasbihReminderSoundId = AdhanCatalog.VOICE_TASBIH_BAQIYAT_ID,
            fridaySalawatEnabled = true,
            fridaySalawatHour = 10,
            fridaySalawatMinute = 0,
            fridaySalawatVariant = UserPreferences.FRIDAY_SALAWAT_VARIANT_ONLY
        )
        NoorAlarmScheduler.rescheduleAll(context, prefs)

        val scheduledIntents = shadowAlarmManager.scheduledAlarms.mapNotNull { alarm ->
            Shadows.shadowOf(alarm.operation).savedIntent
        }
        val tasbihIntent = scheduledIntents.firstOrNull {
            it.getStringExtra(NoorAlarmScheduler.EXTRA_REMINDER_TYPE) == "tasbih"
        }
        val fridayIntent = scheduledIntents.firstOrNull {
            it.getStringExtra(NoorAlarmScheduler.EXTRA_REMINDER_TYPE) == "friday_salawat_only"
        }
        assertNotNull("Tasbih periodic voice alarm should be scheduled", tasbihIntent)
        assertEquals(
            AdhanCatalog.VOICE_TASBIH_BAQIYAT_ID,
            tasbihIntent?.getStringExtra(NoorAlarmScheduler.EXTRA_CUSTOM_VOICE_ID)
        )
        assertNotNull("Optional Friday Salawat alarm should be scheduled", fridayIntent)
        assertEquals(
            AdhanCatalog.VOICE_FRIDAY_SALAWAT_ID,
            fridayIntent?.getStringExtra(NoorAlarmScheduler.EXTRA_CUSTOM_VOICE_ID)
        )
    }

    @Test
    fun userPreferencesRepository_persistsTasbihIntervalSoundAndFridaySalawat() = runBlocking {
        val repo = UserPreferencesRepository(context)
        repo.setTasbihReminderConfig(enabled = true, hour = 14, minute = 30, intervalMinutes = 120)
        repo.setReminderSound("tasbih", AdhanCatalog.VOICE_TASBIH_BAQIYAT_ID)
        repo.setFridaySalawatReminder(
            enabled = true,
            hour = 11,
            minute = 15,
            variant = UserPreferences.FRIDAY_SALAWAT_VARIANT_ONLY
        )

        val saved = repo.getPreferencesOnce()
        assertTrue(saved.tasbihReminderEnabled)
        assertEquals(14, saved.tasbihReminderHour)
        assertEquals(30, saved.tasbihReminderMinute)
        assertEquals(120, saved.tasbihReminderIntervalMinutes)
        assertEquals(AdhanCatalog.VOICE_TASBIH_BAQIYAT_ID, saved.tasbihReminderSoundId)

        assertTrue(saved.fridaySalawatEnabled)
        assertEquals(11, saved.fridaySalawatHour)
        assertEquals(15, saved.fridaySalawatMinute)
        assertEquals(UserPreferences.FRIDAY_SALAWAT_VARIANT_ONLY, saved.fridaySalawatVariant)
    }

    @Test
    fun spiritualRemindersStudio_rendersTasbihAndFridaySalawatCardsAndHandlesClicks() {
        val viewModel = NoorViewModel(app)
        val prefs = UserPreferences(
            language = AppLanguage.ARABIC,
            tasbihReminderEnabled = true,
            tasbihReminderIntervalMinutes = 0,
            fridaySalawatEnabled = true,
            fridaySalawatVariant = UserPreferences.FRIDAY_SALAWAT_VARIANT_SHARE
        )

        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.ARABIC,
                LocalIs24HourFormat provides false,
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        SpiritualRemindersStudioSection(
                            prefs = prefs,
                            viewModel = viewModel,
                            onRequestNotificationPermission = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(150L, TimeUnit.MILLISECONDS)

        composeRule.onNodeWithTag("reminder_card_tasbih").performScrollTo().assertExists()
        composeRule.onNodeWithTag("tasbih_interval_60").performScrollTo().assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reminder_card_friday_salawat").performScrollTo().assertExists()
        composeRule.onNodeWithTag("friday_salawat_variant_only").performScrollTo().assertExists().performClick()
        composeRule.onNodeWithTag("friday_salawat_variant_share").performScrollTo().assertExists().performClick()
        composeRule.waitForIdle()
    }
}
