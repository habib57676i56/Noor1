package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.security.NoorSecurityGuard
import com.example.ui.admin.AdminConsoleDesignPrefs
import com.example.ui.components.CelestialHorizonMath
import com.example.ui.components.CelestialPrayerHorizonCard
import com.example.ui.components.SecurityAuditDialog
import com.example.ui.components.SerenityBreathingDhikrDialog
import com.example.ui.components.UserThemeStudioSection
import com.example.ui.theme.NoorShapeStyle
import com.example.ui.theme.NoorTheme
import com.example.ui.theme.NoorThemePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class)
class NoorDesignEffectsAndAuditSuiteTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun royalThemeStudio_updatesPaletteShapeAndResetsCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AdminConsoleDesignPrefs.setLocalAppVisualOverride(context, "", "", "")

        composeRule.setContent {
            NoorTheme {
                UserThemeStudioSection()
            }
        }

        composeRule.onNodeWithTag("user_theme_studio_section").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_preset_swatch_${NoorThemePreset.ROYAL_AMETHYST.key}")
            .performClick()
        assertEquals(
            NoorThemePreset.ROYAL_AMETHYST.key,
            AdminConsoleDesignPrefs.state.value.localAppThemeKey
        )

        composeRule.onNodeWithTag("shape_style_chip_${NoorShapeStyle.ROYAL_CHAMFER.key}")
            .performClick()
        assertEquals(
            NoorShapeStyle.ROYAL_CHAMFER.key,
            AdminConsoleDesignPrefs.state.value.localAppShapeKey
        )

        composeRule.onNodeWithTag("theme_studio_reset_btn").assertIsDisplayed().performClick()
        assertEquals("", AdminConsoleDesignPrefs.state.value.localAppThemeKey)
        assertEquals("", AdminConsoleDesignPrefs.state.value.localAppShapeKey)
    }

    @Test
    fun liveCryptoSelfTest_verifiesAllVaultTamperAndTlsGuards() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val report = NoorSecurityGuard.runLiveCryptoSelfTest(context)
        assertTrue("AES-256-GCM roundtrip failed", report.aesGcmRoundtripPassed)
        assertTrue("AAD tamper rejection failed", report.aadTamperRejectionPassed)
        assertTrue("HMAC seal verification failed", report.hmacSealVerificationPassed)
        assertTrue("HKDF chained audit verification failed", report.auditChainIntegrityPassed)
        assertTrue("TLS HTTPS/SSRF guard failed", report.tlsHttpsGuardPassed)
        assertTrue("All cryptographic checks should pass", report.allCryptographicChecksPassed)
    }

    @Test
    fun securityAuditDialog_rendersAndClosesCleanly() {
        var dismissed = false
        composeRule.setContent {
            NoorTheme {
                SecurityAuditDialog(onDismiss = { dismissed = true })
            }
        }

        composeRule.onNodeWithTag("security_audit_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("security_audit_close_btn").assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }

    @Test
    fun celestialHorizonMath_computesAccurateDayNightArcAndSacredWindows() {
        val base = 1_700_000_000_000L
        val h = 3_600_000L
        val schedule = DailyPrayerSchedule(
            dateKey = "2026-12-10",
            epochDay = 20797L,
            fajrMillis = base + 5 * h,
            sunriseMillis = base + 6 * h,
            dhuhrMillis = base + 12 * h,
            asrMillis = base + 15 * h,
            maghribMillis = base + 18 * h,
            ishaMillis = base + 19 * h
        )

        // Midday (12:00 between 6:00 sunrise and 18:00 maghrib -> progress 0.5, daytime)
        val middayPos = CelestialHorizonMath.computeArcPosition(schedule, base + 12 * h)
        assertTrue(middayPos.isDaytime)
        assertEquals(0.5f, middayPos.progress, 0.01f)

        // Duha check at 8:00 (after 6:15, before 11:50)
        val duhaWindows = CelestialHorizonMath.computeSacredWindows(schedule, base + 8 * h)
        assertEquals(schedule.sunriseMillis + 15L * 60_000L, duhaWindows.duhaStartMillis)
        assertTrue(duhaWindows.isInDuhaNow)
        assertFalse(duhaWindows.isInLastThirdNow)

        // Nighttime check at 4:00 AM next day (last third of night before Fajr at base + 29h)
        val nightNow = base + 27 * h
        val nightPos = CelestialHorizonMath.computeArcPosition(schedule, nightNow)
        assertFalse(nightPos.isDaytime)
        assertTrue(nightPos.progress in 0.5f..1.0f)

        val nightWindows = CelestialHorizonMath.computeSacredWindows(schedule, nightNow)
        assertTrue(nightWindows.isInLastThirdNow)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            NoorTheme {
                CelestialPrayerHorizonCard(
                    schedule = schedule,
                    nowMillis = base + 12 * h,
                    timezoneId = "UTC",
                    lang = AppLanguage.ARABIC,
                    is24Hour = false
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("celestial_prayer_horizon_card").assertIsDisplayed()
    }

    @Test
    fun serenityBreathingDhikrDialog_rendersInteractiveOrbAndControls() {
        var closed = false
        composeRule.setContent {
            NoorTheme {
                SerenityBreathingDhikrDialog(
                    dhikrTextAr = "سبحان الله وبحمده",
                    onCycleCompleted = {},
                    onDismiss = { closed = true }
                )
            }
        }

        composeRule.onNodeWithTag("serenity_breath_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("serenity_breath_orb").assertIsDisplayed()
        composeRule.onNodeWithTag("serenity_breath_phase_label").assertIsDisplayed()
        composeRule.onNodeWithTag("serenity_breath_toggle_btn").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("serenity_breath_close_btn").assertIsDisplayed().performClick()
        assertTrue(closed)
    }
}
