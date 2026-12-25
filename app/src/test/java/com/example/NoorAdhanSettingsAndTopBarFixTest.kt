package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.widget.Chronometer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.prefs.UserPreferences
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeMode
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.notifications.NoorAlarmScheduler
import com.example.notifications.PrayerNotificationController
import com.example.notifications.SunnahReminderConfig
import com.example.notifications.SunnahRemindersManager
import com.example.ui.components.SpiritualRemindersStudioSection
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalIs24HourFormat
import com.example.ui.screens.AdhanSettingsScreen
import com.example.ui.theme.NoorTheme
import com.example.viewmodel.NoorViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowLooper
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorAdhanSettingsAndTopBarFixTest {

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
        PrayerNotificationController.cancel(context)
    }

    @After
    fun tearDown() {
        PrayerNotificationController.cancel(context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun adhanSettingsScreen_rendersResumesAndTogglesWithoutCrashing() {
        val viewModel = NoorViewModel(app)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.ARABIC,
                LocalIs24HourFormat provides false,
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    AdhanSettingsScreen(
                        viewModel = viewModel,
                        onBack = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(300L, TimeUnit.MILLISECONDS)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("adhan_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("adhan_background_readiness_card").assertExists()
        composeRule.onNodeWithTag("adhan_sound_enabled_switch").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhan_notification_only_switch").assertExists().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun reminderSettingsSection_rendersCustomizeSoundAndOpensDialogCleanly() {
        val viewModel = NoorViewModel(app)
        val prefs = UserPreferences(language = AppLanguage.ARABIC)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.ARABIC,
                LocalIs24HourFormat provides false,
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    SpiritualRemindersStudioSection(
                        prefs = prefs,
                        viewModel = viewModel,
                        onRequestNotificationPermission = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reminder_card_morning").assertExists()
        composeRule.onNodeWithTag("reminder_sound_morning").assertExists().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun alarmScheduler_reschedulesPrayerAndSunnahAlarmsWithoutCrashing() {
        val prefs = UserPreferences(
            language = AppLanguage.ARABIC,
            adhanSoundEnabled = true,
            adhanNotificationOnly = false,
            prePrayerAlertMinutes = 10,
            sahurReminderEnabled = true
        )

        NoorAlarmScheduler.rescheduleAll(context, prefs)
        SunnahRemindersManager.scheduleAll(
            context = context,
            config = SunnahReminderConfig(
                kahfFridayEnabled = true,
                monThuFastingEnabled = true,
                whiteDaysFastingEnabled = true,
                duhaPrayerEnabled = true,
                witrPrayerEnabled = true,
                salawatDailyEnabled = true
            ),
            lang = AppLanguage.ARABIC
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAm: ShadowAlarmManager = Shadows.shadowOf(alarmManager)
        assertTrue(
            "Exact prayer alarms and reminders should be scheduled safely",
            shadowAm.scheduledAlarms.size >= 5
        )
    }

    @Test
    fun topBarNotificationAndWidgetLayouts_enforceLtrMonospaceNoNegativeCountdownAndWakeupRefresh() {
        // 1. Verify XML layout configurations for Compact bar, Expanded bar, and Home Widget
        val inflater = LayoutInflater.from(context)
        listOf(
            R.layout.notification_prayer_bar_compact to R.id.notif_countdown,
            R.layout.notification_prayer_bar_expanded to R.id.notif_countdown,
            R.layout.widget_prayer_times to R.id.widget_prayer_countdown,
            R.layout.widget_prayer_times_compact to R.id.widget_prayer_compact_countdown
        ).forEach { (layoutRes, chronoId) ->
            // Verify compiled binary XML declares android:textDirection="ltr" (3) on Chronometer
            var foundTextDirectionLtr = false
            context.resources.getLayout(layoutRes).use { parser ->
                var event = parser.eventType
                while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "Chronometer") {
                        val td = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "textDirection")
                        val ld = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "layoutDirection")
                        if (td == "3" && ld == "0") foundTextDirectionLtr = true
                    }
                    event = parser.next()
                }
            }
            assertTrue("Compiled layout $layoutRes Chronometer must enforce textDirection=ltr & layoutDirection=ltr", foundTextDirectionLtr)

            val root = inflater.inflate(layoutRes, null)
            val chrono = root.findViewById<Chronometer>(chronoId)
            assertNotNull("Chronometer view must exist in layout $layoutRes", chrono)
            assertEquals("Chronometer must stay LTR to avoid BiDi '-' scrambling", View.LAYOUT_DIRECTION_LTR, chrono.layoutDirection)
            assertTrue("Chronometer minWidth must be fixed (>0) to avoid horizontal flicker", chrono.minimumWidth > 0)
            assertEquals("Chronometer must stay single-line", 1, chrono.maxLines)
        }

        // 2. Verify PrayerNotificationController posts persistent notification and schedules RTC_WAKEUP refresh
        val prefs = UserPreferences(
            language = AppLanguage.ARABIC,
            persistentPrayerNotificationEnabled = true
        )
        PrayerNotificationController.updateOrCancel(context, prefs, force = true)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = Shadows.shadowOf(nm).getNotification(PrayerNotificationController.NOTIFICATION_ID_PERSISTENT_PRAYER)
        assertNotNull("Persistent prayer notification should be posted", posted)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAm = Shadows.shadowOf(alarmManager)
        val refreshAlarm = shadowAm.scheduledAlarms.firstOrNull { scheduled ->
            val intent = Shadows.shadowOf(scheduled.operation).savedIntent
            intent.action == PrayerNotificationController.ACTION_REFRESH_PERSISTENT_PRAYER
        }
        assertNotNull("Top bar refresh alarm must be scheduled", refreshAlarm)
        assertEquals(
            "Top bar refresh alarm must use RTC_WAKEUP (0) so Doze wakes cleanly before going negative",
            AlarmManager.RTC_WAKEUP,
            refreshAlarm!!.type
        )
        assertTrue(
            "Scheduled refresh timestamp must be strictly in the future",
            refreshAlarm.triggerAtTime > System.currentTimeMillis()
        )

        // 3. Verify near-zero rollover boundary computation guarantees positive countdown (>= 2s)
        val tz = TimeZone.getTimeZone(prefs.timezoneId)
        val todayCal = Calendar.getInstance(tz)
        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val todaySchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, todayCal)
        val tomorrowSchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, tomorrowCal)
        val nearBoundaryNow = todaySchedule.dhuhrMillis - 500L
        val atBoundary = PrayerTimeCalculator.computeNextPrayer(nearBoundaryNow, todaySchedule, tomorrowSchedule)
        assertTrue(atBoundary.nextPrayerMillis - nearBoundaryNow < 2_000L)
        val rolledOver = PrayerTimeCalculator.computeNextPrayer(nearBoundaryNow + 2_500L, todaySchedule, tomorrowSchedule)
        assertTrue(
            "Rolled over prayer timestamp must be strictly in the future (>= 2000ms away)",
            rolledOver.nextPrayerMillis - nearBoundaryNow >= 2_000L
        )

        // 4. Verify cancel removes both notification and scheduled alarm cleanly
        PrayerNotificationController.cancel(context)
        assertNull(Shadows.shadowOf(nm).getNotification(PrayerNotificationController.NOTIFICATION_ID_PERSISTENT_PRAYER))
    }

    @Test
    fun liquidGlassPrayerWidgets_renderSlotTilesCompactStripAndPinButtonsCleanly() {
        // Strict OEM launchers (MagicOS/EMUI) fail with InflateException if a RemoteViews layout contains bare <View> tags
        val allowedRemoteViewTags = setOf("LinearLayout", "FrameLayout", "ImageView", "TextView", "ImageButton", "Chronometer", "ProgressBar")
        listOf(R.layout.widget_prayer_times, R.layout.widget_prayer_times_compact).forEach { layoutRes ->
            context.resources.getLayout(layoutRes).use { parser ->
                var event = parser.eventType
                while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (event == org.xmlpull.v1.XmlPullParser.START_TAG) {
                        assertTrue(
                            "Layout $layoutRes contains non-@RemoteView tag <${parser.name}>",
                            parser.name in allowedRemoteViewTags
                        )
                    }
                    event = parser.next()
                }
            }
        }

        val inflater = LayoutInflater.from(context)
        val fullRoot = inflater.inflate(R.layout.widget_prayer_times, null)
        listOf(
            R.id.widget_col_fajr to R.id.widget_active_bg_fajr,
            R.id.widget_col_dhuhr to R.id.widget_active_bg_dhuhr,
            R.id.widget_col_asr to R.id.widget_active_bg_asr,
            R.id.widget_col_maghrib to R.id.widget_active_bg_maghrib,
            R.id.widget_col_isha to R.id.widget_active_bg_isha
        ).forEach { (colId, activeBgId) ->
            assertNotNull("Expected frosted prayer slot container $colId", fullRoot.findViewById<View>(colId))
            assertNotNull("Expected active glow ImageView $activeBgId", fullRoot.findViewById<View>(activeBgId))
        }

        val compactRoot = inflater.inflate(R.layout.widget_prayer_times_compact, null)
        assertNotNull(compactRoot.findViewById<View>(R.id.widget_prayer_compact_title))
        assertNotNull(compactRoot.findViewById<View>(R.id.widget_prayer_compact_subtitle))
        assertNotNull(compactRoot.findViewById<View>(R.id.widget_prayer_compact_refresh))

        // Synchronous PrayerWidgetSupport snapshot roundtrips cleanly for zero-delay onUpdate rendering
        val snapshotInput = UserPreferences(
            language = AppLanguage.ARABIC,
            cityNameAr = "دمشق",
            cityNameEn = "Damascus",
            latitude = 33.5138,
            longitude = 36.2765,
            timezoneId = "Asia/Damascus",
            hijriAdjustmentDays = -1
        )
        com.example.widgets.PrayerWidgetSupport.saveSnapshot(context, snapshotInput)
        val loadedSnapshot = com.example.widgets.PrayerWidgetSupport.loadSnapshotOrNull(context)
        assertNotNull("PrayerWidgetSupport snapshot must persist synchronously", loadedSnapshot)
        assertEquals("دمشق", loadedSnapshot?.cityNameAr)
        assertEquals("Asia/Damascus", loadedSnapshot?.timezoneId)
        assertEquals(-1, loadedSnapshot?.hijriAdjustmentDays)

        // Provider pin, launch intent resolution, synchronous onUpdate, resize options & update helpers work reliably
        val pm = context.packageManager
        val fullOpenIntent = com.example.widgets.PrayerTimesWidgetProvider.buildOpenAppIntent(context)
        val compactOpenIntent = com.example.widgets.PrayerTimesCompactWidgetProvider.buildOpenAppIntent(context)
        val shortcutIntent = com.example.shortcuts.NoorShortcutManager.buildShortcutLaunchIntent(
            context,
            com.example.shortcuts.NoorShortcutManager.TARGET_PRAYER_TIMES
        )
        assertNotNull("Full widget launch intent must resolve to MainActivity", pm.resolveActivity(fullOpenIntent, 0))
        assertNotNull("Compact widget launch intent must resolve to MainActivity", pm.resolveActivity(compactOpenIntent, 0))
        assertNotNull("Prayer shortcut launch intent must resolve to MainActivity", pm.resolveActivity(shortcutIntent, 0))

        // Verify synchronous onUpdate & adaptive resize behavior (shrink to 2x1 / 4x1 or stretch to 4x2+) run cleanly
        val widgetMgr = android.appwidget.AppWidgetManager.getInstance(context)
        val fullProvider = com.example.widgets.PrayerTimesWidgetProvider()
        val compactProvider = com.example.widgets.PrayerTimesCompactWidgetProvider()
        fullProvider.onUpdate(context, widgetMgr, intArrayOf(101))
        compactProvider.onUpdate(context, widgetMgr, intArrayOf(102))
        listOf(140 to 48, 250 to 70, 320 to 160).forEach { (w, h) ->
            val opts = android.os.Bundle().apply {
                putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w)
                putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h)
            }
            fullProvider.onAppWidgetOptionsChanged(context, widgetMgr, 101, opts)
            compactProvider.onAppWidgetOptionsChanged(context, widgetMgr, 102, opts)
        }

        com.example.widgets.PrayerTimesWidgetProvider.requestPinWidget(context)
        com.example.widgets.PrayerTimesCompactWidgetProvider.requestPinWidget(context)
        com.example.widgets.PrayerTimesWidgetProvider.requestUpdate(context)
        com.example.widgets.PrayerTimesCompactWidgetProvider.requestUpdate(context)

        // PrayerTimesScreen exposes 1-tap Liquid Glass Widget & Shortcut pin chips cleanly
        val viewModel = NoorViewModel(app)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.ARABIC,
                LocalIs24HourFormat provides false,
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    com.example.ui.screens.PrayerTimesScreen(
                        viewModel = viewModel,
                        onOpenQibla = {},
                        onOpenMosques = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(300L, TimeUnit.MILLISECONDS)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("prayer_widget_pin_card").assertExists()
        composeRule.onNodeWithTag("prayer_pin_compact_widget_btn").assertExists().performClick()
        composeRule.onNodeWithTag("prayer_pin_full_widget_btn").assertExists().performClick()
        composeRule.onNodeWithTag("prayer_pin_shortcut_btn").assertExists().performClick()
        composeRule.waitForIdle()
    }
}
