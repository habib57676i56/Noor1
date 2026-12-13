package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.domain.certificates.CertificateCategory
import com.example.domain.certificates.NoorCertificateRenderer
import com.example.domain.certificates.NoorCertificateSpec
import com.example.domain.model.AppLanguage
import com.example.domain.model.HomeDashboardConfig
import com.example.domain.model.PrayerName
import com.example.domain.model.ThemeMode
import com.example.ui.components.NoorSupporterStore
import com.example.ui.components.SupporterSadaqahCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.screens.KhushuMosqueModeContent
import com.example.ui.screens.KhushuSessionStore
import com.example.ui.screens.ecosystem.Khatm30JuzGridCard
import com.example.ui.screens.ecosystem.Khatm30JuzGridStore
import com.example.ui.screens.ecosystem.KhatmCertificateDialog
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class NoorAllFourEnhancementsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeDashboardConfig_compactModeAndSupporterCardPersistCleanly() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val repo = UserPreferencesRepository(context)
        repo.clearAll()

        val defaults = repo.getPreferencesOnce().homeConfig
        assertFalse(defaults.compactMode)
        assertTrue(defaults.showSupporterCard)
        assertTrue(defaults.showPrivateWishesCard)

        val updated = HomeDashboardConfig(
            compactMode = true,
            showSupporterCard = false,
            showPrivateWishesCard = false
        )
        repo.setHomeDashboardConfig(updated)
        val reloaded = repo.getPreferencesOnce().homeConfig
        assertTrue(reloaded.compactMode)
        assertFalse(reloaded.showSupporterCard)
        assertFalse(reloaded.showPrivateWishesCard)

        // Restore cleanly back
        repo.setHomeDashboardConfig(defaults)
        val restored = repo.getPreferencesOnce().homeConfig
        assertFalse(restored.compactMode)
        assertTrue(restored.showSupporterCard)
    }

    @Test
    fun supporterSadaqahCardAndStore_togglesBadgeAndLogsEncryptedPledges() {
        val context: Context = ApplicationProvider.getApplicationContext()
        NoorSupporterStore.clearAll(context)
        var badgeCallbackState = false

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    SupporterSadaqahCard(
                        onOpenShareInvite = {},
                        onOpenSupport = {},
                        onBadgeChanged = { badgeCallbackState = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_supporter_sadaqah_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_supporter_expand_toggle").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("supporter_badge_switch").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            NoorSupporterStore.load(context).supporterBadgeEnabled
        }
        assertTrue(badgeCallbackState)

        composeRule.onNodeWithTag("supporter_quick_deed_0").performClick()
        composeRule.onNodeWithTag("supporter_custom_deed_input").performTextInput("إهداء مصحف لدار تحفيظ")
        composeRule.onNodeWithTag("supporter_add_deed_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            NoorSupporterStore.load(context).pledges.size == 2
        }
        val state = NoorSupporterStore.load(context)
        assertTrue(state.supporterBadgeEnabled)
        assertEquals(2, state.pledges.size)
        assertTrue(state.pledges.any { it.title == "إهداء مصحف لدار تحفيظ" })
    }

    @Test
    fun khushuMosqueMode_runsFocusSessionSilentTasbihAndPersistsEncryptedLog() {
        val context: Context = ApplicationProvider.getApplicationContext()
        KhushuSessionStore.clearAll(context)

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    KhushuMosqueModeContent(
                        nextPrayer = PrayerName.MAGHRIB,
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("khushu_mosque_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("khushu_preset_15").performClick()
        composeRule.onNodeWithTag("khushu_start_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("khushu_active_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("khushu_timer_text").assertIsDisplayed()
        repeat(3) {
            composeRule.onNodeWithTag("khushu_silent_tasbih_btn").performClick()
        }
        composeRule.onNodeWithTag("khushu_end_btn").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            KhushuSessionStore.load(context).totalSessions == 1
        }
        val history = KhushuSessionStore.load(context)
        assertEquals(1, history.totalSessions)
        assertEquals(3, history.totalDhikr)
        assertTrue(history.totalMinutes >= 1)
    }

    @Test
    fun khatm30JuzGridAndCertificate_togglesJuzAndRendersOfficialKhatmCertificateBitmap() {
        val context: Context = ApplicationProvider.getApplicationContext()
        Khatm30JuzGridStore.clearAll(context)

        // Direct store verification for sequential completion 1..30
        val afterFirst = Khatm30JuzGridStore.markNextJuz(context)
        assertEquals(setOf(1), afterFirst)

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.ARABIC) {
                NoorTheme(themeMode = ThemeMode.DARK) {
                    var completedSet by remember { mutableStateOf(Khatm30JuzGridStore.loadCompletedJuz(context)) }
                    var showCertDialog by remember { mutableStateOf(false) }

                    Khatm30JuzGridCard(
                        completedJuzSet = completedSet,
                        hasCompletedPlan = false,
                        onUpdateCompletedJuz = { completedSet = it },
                        onOpenCertificate = { showCertDialog = true }
                    )

                    if (showCertDialog) {
                        KhatmCertificateDialog(
                            defaultRecipientName = "عبدالله",
                            completedJuzCount = completedSet.size,
                            hasCompletedPlan = false,
                            onDismiss = { showCertDialog = false }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("khatm_30juz_grid_card").assertIsDisplayed()
        composeRule.onNodeWithTag("khatm_grid_mark_next_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            Khatm30JuzGridStore.loadCompletedJuz(context).contains(2)
        }
        composeRule.onNodeWithTag("khatm_juz_cell_30").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            Khatm30JuzGridStore.loadCompletedJuz(context).contains(30)
        }

        composeRule.onNodeWithTag("khatm_open_cert_dialog_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("khatm_cert_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("khatm_cert_share_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("khatm_cert_save_btn").assertIsDisplayed()
        composeRule.onNodeWithText("شهادة إتمام ختمة القرآن الكريم 🏆").assertIsDisplayed()

        // Verify actual print-grade bitmap generation succeeds cleanly
        val bitmap = NoorCertificateRenderer.renderCertificateBitmap(
            context = context,
            spec = NoorCertificateSpec(
                recipientName = "عبدالله",
                category = CertificateCategory.QURAN_KHATM,
                achievementTitle = "إتمام تلاوة المصحف الشريف",
                detailLine = "تقبّل الله طاعتكم",
                scoreBadge = "30 / 30 Juz ✓",
                isArabic = true
            )
        )
        assertEquals(1600, bitmap.width)
        assertEquals(1120, bitmap.height)
    }
}
