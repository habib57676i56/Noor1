package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.prefs.UserPreferences
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HijriDateModel
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.PrayerName
import com.example.domain.model.ThemeMode
import com.example.security.PrivateDuaVault
import com.example.ui.components.CelestialHorizonMath
import com.example.ui.components.DailyNoorLightRingCard
import com.example.ui.components.DailyNoorLightRingEngine
import com.example.ui.components.HeroPrayerGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiveSacredMomentCard
import com.example.ui.components.LiveSacredMomentEngine
import com.example.ui.components.Noor3DLaunchSplashOverlay
import com.example.ui.components.PrivateWishFulfilledStore
import com.example.ui.components.PrivateWishesAndDuaHomeCard
import com.example.ui.components.SacredDhikrPulseCard
import com.example.ui.components.SacredMomentActionType
import com.example.ui.components.SunnahDailyTrackerCard
import com.example.ui.components.SunnahDailyTrackerStore
import com.example.ui.components.SunnahTimeGate
import com.example.ui.components.noor3dCardEntrance
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalIs24HourFormat
import com.example.ui.screens.NoorAppGuideScreen
import com.example.ui.screens.NoorWelcomeTourOverlay
import com.example.ui.theme.NoorTheme
import com.example.ui.theme.NoorVisualSettings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class Noor3DEffectsStudioAndHifzRestoreTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun userPreferences_3dEffectsDefaultsAndTogglesPersistCleanly() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val repo = UserPreferencesRepository(context)
        repo.clearAll()

        val defaults = UserPreferences()
        assertFalse(defaults.backgroundStarsEnabled)
        assertFalse(defaults.backgroundAuroraEnabled)
        assertTrue(defaults.effects3dLaunchEnabled)
        assertTrue(defaults.effects3dTransitionsEnabled)
        assertTrue(defaults.effects3dCardsEnabled)
        assertTrue(defaults.effectsGoldShimmerEnabled)
        assertTrue(defaults.effects3dHeroParallaxEnabled)
        assertTrue(defaults.effectsCelebrationsEnabled)
        assertTrue(defaults.effectsGlassRefractionEnabled)
        assertTrue(defaults.effects3dFloatingTilesEnabled)
        assertTrue(defaults.effectsHolographicBordersEnabled)
        assertTrue(defaults.effects3dScrollRevealEnabled)
        assertEquals(1.25f, defaults.effectsIntensityScale, 0.01f)

        repo.setEffectsIntensityScale(1.45f)
        assertEquals(1.45f, repo.getPreferencesOnce().effectsIntensityScale, 0.01f)
        repo.setEffectsIntensityScale(0.6f)
        assertEquals(0.6f, repo.getPreferencesOnce().effectsIntensityScale, 0.01f)

        repo.setAllVisualEffectsEnabled(false)
        val allOff = repo.getPreferencesOnce()
        assertFalse(allOff.backgroundStarsEnabled)
        assertFalse(allOff.backgroundAuroraEnabled)
        assertFalse(allOff.effects3dLaunchEnabled)
        assertFalse(allOff.effects3dTransitionsEnabled)
        assertFalse(allOff.effects3dCardsEnabled)
        assertFalse(allOff.effectsGoldShimmerEnabled)
        assertFalse(allOff.effects3dHeroParallaxEnabled)
        assertFalse(allOff.effectsCelebrationsEnabled)
        assertFalse(allOff.effectsGlassRefractionEnabled)
        assertFalse(allOff.effects3dFloatingTilesEnabled)
        assertFalse(allOff.effectsHolographicBordersEnabled)
        assertFalse(allOff.effects3dScrollRevealEnabled)

        repo.setEffects3dLaunchEnabled(true)
        repo.setEffectsGoldShimmerEnabled(true)
        repo.setEffects3dHeroParallaxEnabled(true)
        repo.setEffectsCelebrationsEnabled(true)
        repo.setEffectsGlassRefractionEnabled(true)
        repo.setEffectsHolographicBordersEnabled(true)
        repo.setEffects3dScrollRevealEnabled(true)
        val selective = repo.getPreferencesOnce()
        assertTrue(selective.effects3dLaunchEnabled)
        assertTrue(selective.effectsGoldShimmerEnabled)
        assertTrue(selective.effects3dHeroParallaxEnabled)
        assertTrue(selective.effectsCelebrationsEnabled)
        assertTrue(selective.effectsGlassRefractionEnabled)
        assertTrue(selective.effectsHolographicBordersEnabled)
        assertTrue(selective.effects3dScrollRevealEnabled)
        assertFalse(selective.effects3dTransitionsEnabled)
        assertFalse(selective.effects3dCardsEnabled)
        assertFalse(selective.effects3dFloatingTilesEnabled)

        repo.setAllVisualEffectsEnabled(true)
        val restored = repo.getPreferencesOnce()
        assertFalse(restored.backgroundStarsEnabled)
        assertFalse(restored.backgroundAuroraEnabled)
        assertTrue(restored.effects3dLaunchEnabled)
        assertTrue(restored.effects3dTransitionsEnabled)
        assertTrue(restored.effects3dCardsEnabled)
        assertTrue(restored.effectsGoldShimmerEnabled)
        assertTrue(restored.effects3dHeroParallaxEnabled)
        assertTrue(restored.effectsCelebrationsEnabled)
        assertTrue(restored.effectsGlassRefractionEnabled)
        assertTrue(restored.effects3dFloatingTilesEnabled)
        assertTrue(restored.effectsHolographicBordersEnabled)
        assertTrue(restored.effects3dScrollRevealEnabled)
    }

    @Test
    fun noor3dLaunchSplashOverlay_displaysAndInvokesOnFinishedOnTap() {
        var finishedCount = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    Noor3DLaunchSplashOverlay(
                        visible = true,
                        appNameAr = "نور",
                        appNameEn = "NOOR",
                        onFinished = { finishedCount += 1 }
                    )
                }
            }
        }
        repeat(5) {
            composeRule.mainClock.advanceTimeBy(220)
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("noor_3d_launch_splash").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_dua_message", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("noor_3d_launch_splash").performClick()
        composeRule.waitForIdle()
        assertEquals(1, finishedCount)
    }

    @Test
    fun liquidGlassCard_supportsToggling3dTiltAndGoldShimmerOnAndOff() {
        var clicks3d = 0
        var clicksFlat = 0
        composeRule.setContent {
            Column(modifier = Modifier.padding(12.dp)) {
                NoorTheme(
                    themeMode = ThemeMode.DARK,
                    visualSettings = NoorVisualSettings(
                        effects3dCardsEnabled = true,
                        effectsGoldShimmerEnabled = true,
                        effects3dTransitionsEnabled = true
                    )
                ) {
                    LiquidGlassCard(
                        goldBorder = true,
                        onClick = { clicks3d += 1 },
                        modifier = Modifier.testTag("card_3d_enabled")
                    ) {
                        Text("بطاقة 3D مفعلة")
                    }
                }
                NoorTheme(
                    themeMode = ThemeMode.DARK,
                    visualSettings = NoorVisualSettings(
                        effects3dCardsEnabled = false,
                        effectsGoldShimmerEnabled = false,
                        effects3dTransitionsEnabled = false
                    )
                ) {
                    LiquidGlassCard(
                        goldBorder = true,
                        onClick = { clicksFlat += 1 },
                        modifier = Modifier.testTag("card_3d_disabled")
                    ) {
                        Text("بطاقة هادئة بدون مؤثرات")
                    }
                }
            }
        }
        composeRule.onNodeWithText("بطاقة 3D مفعلة").assertIsDisplayed()
        composeRule.onNodeWithText("بطاقة هادئة بدون مؤثرات").assertIsDisplayed()
        composeRule.onNodeWithTag("card_3d_enabled").performClick()
        composeRule.onNodeWithTag("card_3d_disabled").performClick()
        assertEquals(1, clicks3d)
        assertEquals(1, clicksFlat)
    }

    @Test
    fun heroPrayerGlassCardAndSacredDhikrPulseCard_workWith3dParallaxAndStarburstsOnAndOff() {
        val nowMs = System.currentTimeMillis()
        val nextInfo = NextPrayerInfo(
            nextPrayer = PrayerName.MAGHRIB,
            nextPrayerMillis = nowMs + 3_600_000L,
            previousPrayer = PrayerName.ASR,
            previousPrayerMillis = nowMs - 3_600_000L,
            remainingMillis = 3_600_000L,
            progress = 0.62f
        )
        var prayerClicks = 0
        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.ARABIC,
                LocalIs24HourFormat provides false
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    NoorTheme(
                        themeMode = ThemeMode.DARK,
                        visualSettings = NoorVisualSettings(
                            effects3dHeroParallaxEnabled = true,
                            effectsGoldShimmerEnabled = true,
                            effectsCelebrationsEnabled = true
                        )
                    ) {
                        HeroPrayerGlassCard(
                            nextInfo = nextInfo,
                            timezoneId = "Asia/Riyadh",
                            iqamahDelayMinutes = 10,
                            tahajjudHour = 2,
                            tahajjudMinute = 30,
                            lang = AppLanguage.ARABIC,
                            onOpenPrayers = { prayerClicks += 1 },
                            onOpenTahajjudReminders = {}
                        )
                        SacredDhikrPulseCard()
                    }
                }
            }
        }
        composeRule.onNodeWithTag("hero_next_prayer_card").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("sacred_dhikr_pulse_card").assertIsDisplayed()
        composeRule.onNodeWithTag("sacred_dhikr_pulse_orb").performClick()
        assertEquals(1, prayerClicks)
    }

    @Test
    fun sunnahDailyTracker_storeAndCardPersistWithCleanBackgroundSettings() {
        val visuals = NoorVisualSettings()
        assertFalse(visuals.effectsStarlightEnabled)
        assertFalse(visuals.effectsAuroraEnabled)
        assertTrue(visuals.effectsGoldShimmerEnabled)
        assertTrue(visuals.effectsGlassRefractionEnabled)
        assertTrue(visuals.effects3dFloatingTilesEnabled)

        val context: Context = ApplicationProvider.getApplicationContext()
        val initial = SunnahDailyTrackerStore.load(context)
        assertTrue(initial.sealVerified)
        assertEquals(5, initial.totalActs)

        SunnahDailyTrackerStore.acts.forEach { act ->
            val snap = SunnahDailyTrackerStore.toggleAct(context, act)
            assertTrue(snap.sealVerified)
        }
        val completedAll = SunnahDailyTrackerStore.load(context)
        assertEquals(5, completedAll.completedCount)
        assertTrue(completedAll.streakDays >= 1)

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    SunnahDailyTrackerCard()
                }
            }
        }
        composeRule.onNodeWithTag("home_sunnah_daily_tracker_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_sunnah_tracker_expand_btn").performClick()
        composeRule.onNodeWithTag("sunnah_act_row_0").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(4, SunnahDailyTrackerStore.load(context).completedCount)
    }

    @Test
    fun privateWishesCardAndHolographic3dEffects_saveMarkAnsweredAndPersist() {
        val context: Context = ApplicationProvider.getApplicationContext()
        PrivateDuaVault.clearAll(context)
        PrivateWishFulfilledStore.clearAll(context)

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(
                    themeMode = ThemeMode.DARK,
                    visualSettings = NoorVisualSettings(
                        effectsHolographicBordersEnabled = true,
                        effects3dScrollRevealEnabled = true,
                        effectsCelebrationsEnabled = true
                    )
                ) {
                    Column(modifier = Modifier.noor3dCardEntrance()) {
                        PrivateWishesAndDuaHomeCard()
                    }
                }
            }
        }
        composeRule.onNodeWithTag("home_private_wishes_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_wishes_expand_btn").performClick()
        composeRule.onNodeWithTag("home_wish_text_input").performTextInput("اللهم ارزقنا حفظ القرآن وتيسير الأمور")
        composeRule.onNodeWithTag("home_wish_save_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            PrivateDuaVault.loadAll(context).isNotEmpty()
        }
        val savedEntry = PrivateDuaVault.loadAll(context).first()
        assertEquals("اللهم ارزقنا حفظ القرآن وتيسير الأمور", savedEntry.text)
        assertTrue(savedEntry.integrityVerified)

        composeRule.onNodeWithTag("home_wish_item_${savedEntry.id}").assertIsDisplayed()
        composeRule.onNodeWithTag("home_wish_answered_btn_${savedEntry.id}").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            PrivateWishFulfilledStore.loadFulfilledIds(context).contains(savedEntry.id)
        }
        assertTrue(PrivateWishFulfilledStore.loadFulfilledIds(context).contains(savedEntry.id))
    }

    @Test
    @Config(qualifiers = "w411dp-h1200dp")
    fun sunnahTimeGate_strictlyBlocksUnenteredSunnahsAndRevealsLockedNoticeBanner() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val baseCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayStart = baseCal.timeInMillis
        val h = 3_600_000L
        val schedule = DailyPrayerSchedule(
            dateKey = "2026-12-14",
            epochDay = 20801L,
            fajrMillis = dayStart + 5 * h,
            sunriseMillis = dayStart + 6 * h + 20 * 60_000L,
            dhuhrMillis = dayStart + 12 * h + 15 * 60_000L,
            asrMillis = dayStart + 15 * h + 30 * 60_000L,
            maghribMillis = dayStart + 18 * h,
            ishaMillis = dayStart + 19 * h + 30 * 60_000L
        )
        val acts = SunnahDailyTrackerStore.acts

        // 1. Before Fajr (03:00): all 5 Sunnah acts are locked and toggleAct refuses to mark any
        val beforeFajr = dayStart + 3 * h
        acts.forEach { act ->
            assertFalse(SunnahTimeGate.hasEntered(act, schedule, beforeFajr))
            val snap = SunnahDailyTrackerStore.toggleAct(context, act, schedule, beforeFajr)
            assertEquals(0, snap.completedCount)
        }

        // 2. Afternoon before Isha (13:00): Fajr Sunnah & Duha are unlocked; Rawatib, Mulk, Witr remain locked
        val afternoon = dayStart + 13 * h
        assertTrue(SunnahTimeGate.hasEntered(acts[0], schedule, afternoon))
        assertTrue(SunnahTimeGate.hasEntered(acts[1], schedule, afternoon))
        assertFalse(SunnahTimeGate.hasEntered(acts[2], schedule, afternoon))
        assertFalse(SunnahTimeGate.hasEntered(acts[3], schedule, afternoon))
        assertFalse(SunnahTimeGate.hasEntered(acts[4], schedule, afternoon))

        // Locked Witr (id=4) cannot be checked via toggleAct before Isha
        assertEquals(0, SunnahDailyTrackerStore.toggleAct(context, acts[4], schedule, afternoon).completedCount)
        // Unlocked Fajr Sunnah (id=0) checks cleanly
        assertEquals(1, SunnahDailyTrackerStore.toggleAct(context, acts[0], schedule, afternoon).completedCount)

        // UI Verification: clicking locked Witr row (4) shows locked notice banner and does not check it
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    SunnahDailyTrackerCard(
                        schedule = schedule,
                        timezoneId = "Asia/Riyadh",
                        nowMillis = afternoon
                    )
                }
            }
        }
        composeRule.onNodeWithTag("home_sunnah_tracker_expand_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sunnah_act_row_4").assertIsDisplayed()
        composeRule.onNodeWithTag("sunnah_act_lock_badge_4", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("sunnah_act_hint_4", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("sunnah_act_row_4").performClick()
        composeRule.waitForIdle()
        assertEquals(1, SunnahDailyTrackerStore.load(context).completedCount)

        // 3. After Isha (21:00): all 5 Sunnah acts are unlocked and toggle cleanly
        val afterIsha = dayStart + 21 * h
        acts.forEach { act ->
            assertTrue(SunnahTimeGate.hasEntered(act, schedule, afterIsha))
        }
        assertEquals(2, SunnahDailyTrackerStore.toggleAct(context, acts[4], schedule, afterIsha).completedCount)
    }

    @Test
    fun liveSacredMomentEngine_andCelestialScrubberMath_evaluateWindowsAndRespondToTaps() {
        val h = 3_600_000L
        val fridayBase = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 0, 0, 0) // Friday Dec 11, 2026
            set(Calendar.MILLISECOND, 0)
        }
        val dayStart = fridayBase.timeInMillis
        val schedule = DailyPrayerSchedule(
            dateKey = "2026-12-11",
            epochDay = 20798L,
            fajrMillis = dayStart + 5 * h,
            sunriseMillis = dayStart + 6 * h + 20 * 60_000L,
            dhuhrMillis = dayStart + 12 * h,
            asrMillis = dayStart + 15 * h,
            maghribMillis = dayStart + 17 * h + 30 * 60_000L,
            ishaMillis = dayStart + 19 * h
        )
        val hijri = HijriDateModel(year = 1448, month = 6, day = 1, monthNameAr = "جمادى الآخرة", monthNameEn = "Jumada al-Akhirah")

        // Friday Hour of Dua between Asr and Maghrib
        val fridayHourCal = (fridayBase.clone() as Calendar).apply { timeInMillis = dayStart + 16 * h }
        val fridayInsight = LiveSacredMomentEngine.evaluate(schedule, hijri, fridayHourCal)
        assertEquals("friday_hour", fridayInsight.phaseId)
        assertTrue(fridayInsight.isGoldenMoment)
        assertEquals(SacredMomentActionType.EVENING_ADHKAR, fridayInsight.actionType)

        // Duha Sunnah window (09:00)
        val duhaCal = (fridayBase.clone() as Calendar).apply { timeInMillis = dayStart + 9 * h }
        val duhaInsight = LiveSacredMomentEngine.evaluate(schedule, hijri, duhaCal)
        assertEquals("duha_sunnah", duhaInsight.phaseId)
        assertEquals(SacredMomentActionType.MORNING_ADHKAR, duhaInsight.actionType)

        // Celestial Horizon time-travel scrubber midpoint equals average of sunrise and maghrib
        val midDayPreview = CelestialHorizonMath.previewTimestampForArc(
            schedule = schedule,
            isDaytime = true,
            progress = 0.5f,
            nowMillis = dayStart + 10 * h
        )
        assertEquals((schedule.sunriseMillis + schedule.maghribMillis) / 2L, midDayPreview)

        // Compose UI test for LiveSacredMomentCard quick dhikr & worship CTA buttons
        var dhikrTaps = 0
        var lastAction: SacredMomentActionType? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    LiveSacredMomentCard(
                        schedule = schedule,
                        hijriDate = hijri,
                        nowCal = fridayHourCal,
                        onAction = { lastAction = it },
                        onQuickDhikrTap = { dhikrTaps += 1 }
                    )
                }
            }
        }
        composeRule.onNodeWithTag("home_live_sacred_moment_card").assertIsDisplayed()
        composeRule.onNodeWithTag("live_sacred_moment_dhikr_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("live_sacred_moment_cta_btn").assertIsDisplayed().performClick()
        assertEquals(1, dhikrTaps)
        assertEquals(SacredMomentActionType.EVENING_ADHKAR, lastAction)
    }

    @Test
    @Config(qualifiers = "w411dp-h1200dp")
    fun welcomeTourOverlay_8StepDetailedMasterclassAndTryLinksWorkEndToEnd() {
        var finished = 0
        var triedRoute: String? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    NoorWelcomeTourOverlay(
                        visible = true,
                        onFinish = { finished += 1 },
                        onTryFeatureRoute = { triedRoute = it }
                    )
                }
            }
        }
        composeRule.onNodeWithTag("noor_welcome_tour_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_tour_steps_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_tour_dot_7").assertExists()

        // Navigate across slides using Next and test try-feature deep link on Step 2 (prayers)
        composeRule.onNodeWithTag("welcome_tour_next_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_tour_try_btn_prayers").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, finished)
        assertEquals("prayers", triedRoute)

        // Rapidly step through all 8 slides including extra clicks past final slide (must never throw ArrayIndexOutOfBoundsException)
        repeat(10) {
            composeRule.onNodeWithTag("welcome_tour_next_btn").performClick()
        }
        composeRule.waitForIdle()
        assertTrue(finished >= 2)
    }

    @Test
    @Config(qualifiers = "w411dp-h1200dp")
    fun dailyNoorLightRing_engineComputesWeightedScoreAndGuideButtonRoutesCleanly() {
        val empty = DailyNoorLightRingEngine.compute(0, 0, 5, 0, 10, 0, 100)
        assertEquals(0, empty.overallPercent)

        val full = DailyNoorLightRingEngine.compute(5, 5, 5, 10, 10, 100, 100)
        assertEquals(100, full.overallPercent)

        val mid = DailyNoorLightRingEngine.compute(5, 0, 5, 0, 10, 0, 100)
        assertEquals(40, mid.overallPercent)

        var openedPrayers = 0
        var openedTasbih = 0
        var openedGuide = 0
        var replayedTour = 0
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    Column {
                        DailyNoorLightRingCard(
                            summary = mid,
                            onOpenPrayers = { openedPrayers += 1 },
                            onOpenAdhkar = {},
                            onOpenTasbih = { openedTasbih += 1 },
                            onOpenAppGuide = { openedGuide += 1 }
                        )
                        NoorAppGuideScreen(
                            onBack = {},
                            onReplayWelcomeTour = { replayedTour += 1 },
                            onOpenAction = {}
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithTag("home_daily_noor_ring_card").assertIsDisplayed()
        composeRule.onNodeWithTag("noor_ring_pillar_prayers").performClick()
        composeRule.onNodeWithTag("noor_ring_pillar_tasbih").performClick()
        composeRule.onNodeWithTag("daily_noor_ring_guide_btn").performClick()
        composeRule.onNodeWithTag("guide_replay_tour_btn").performClick()
        assertEquals(1, openedPrayers)
        assertEquals(1, openedTasbih)
        assertEquals(1, openedGuide)
        assertEquals(1, replayedTour)
    }
}
