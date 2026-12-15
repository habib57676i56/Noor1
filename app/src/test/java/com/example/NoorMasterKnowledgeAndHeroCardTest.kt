package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.domain.ai.AiVerificationLevel
import com.example.domain.ai.NoorLocalAiEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.PrayerName
import com.example.domain.model.ThemeMode
import com.example.ui.components.HeroPrayerGlassCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalIs24HourFormat
import com.example.ui.screens.ecosystem.NoorLocalAiScreen
import com.example.ui.theme.NoorTheme
import com.example.viewmodel.EcosystemViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1200dp")
class NoorMasterKnowledgeAndHeroCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun masterAiKnowledgeJsonAsset_parsesCleanlyAndAnswersKeyIslamicTopics() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawJson = context.assets.open("noor_ai_master_knowledge.json").bufferedReader().use { it.readText() }
        val batch = NoorLocalAiEngine.parseImportedKnowledgeText(
            rawContent = rawJson,
            fileName = "noor_ai_master_knowledge.json",
            defaultCategory = "GENERAL",
            existingHashes = emptySet()
        )
        assertTrue("Master pack should contain at least 40 Q&A entries", batch.items.size >= 40)
        assertEquals(0, batch.parseErrors)
        assertEquals(0, batch.skippedDuplicates)

        val approved = batch.items.map { it.copy(approvalStatus = "APPROVED", verificationStatus = "VERIFIED") }
        NoorLocalAiEngine.rebuildSearchIndex(approved, emptyList())

        val queries = listOf(
            "كيف أصلي صلاة الاستخارة؟" to "الاستخارة",
            "ما هي الرقية الشرعية الصحيحة؟" to "الرقية",
            "ما هي حروف القلقلة؟" to "قُطْبُ جَدٍّ",
            "ما هي أركان العمرة؟" to "الطواف",
            "كيف أخشع في الصلاة؟" to "الخشوع"
        )
        for ((query, expectedSubstring) in queries) {
            val ans = NoorLocalAiEngine.answerQuestion(
                query = query,
                approvedKnowledge = approved,
                approvedBooks = emptyList()
            )
            assertTrue("Query '$query' should return a verified or partial match", ans.verificationLevel != AiVerificationLevel.UNCERTAIN)
            assertTrue("Answer for '$query' should mention '$expectedSubstring'", ans.answerAr.contains(expectedSubstring))
        }
    }

    @Test
    fun heroPrayerGlassCard_rendersFull3dCardAndRespondsToTap() {
        var openedPrayers = false
        val nowMs = System.currentTimeMillis()
        val sampleNext = NextPrayerInfo(
            nextPrayer = PrayerName.MAGHRIB,
            nextPrayerMillis = nowMs + 3_600_000L,
            previousPrayer = PrayerName.ASR,
            previousPrayerMillis = nowMs - 3_600_000L,
            remainingMillis = 3_600_000L,
            progress = 0.62f
        )

        composeRule.setContent {
            NoorTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ARABIC,
                    LocalIs24HourFormat provides false
                ) {
                    HeroPrayerGlassCard(
                        nextInfo = sampleNext,
                        timezoneId = "Asia/Riyadh",
                        iqamahDelayMinutes = 15,
                        tahajjudHour = 3,
                        tahajjudMinute = 30,
                        lang = AppLanguage.ARABIC,
                        onOpenPrayers = { openedPrayers = true },
                        onOpenTahajjudReminders = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("hero_next_prayer_card").assertIsDisplayed().performClick()
        assertTrue(openedPrayers)
    }

    @Test
    fun noorLocalAiScreen_hidesFileUploadsAndShowsWhatsAppTypingIndicatorBeforeReply() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcosystemViewModel(app)

        composeRule.setContent {
            NoorTheme(themeMode = ThemeMode.LIGHT) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ARABIC,
                    LocalIs24HourFormat provides false
                ) {
                    NoorLocalAiScreen(
                        viewModel = vm,
                        onBack = {}
                    )
                }
            }
        }

        // File upload / JSON buttons must NEVER be visible to regular users on NoorLocalAiScreen
        assertTrue(composeRule.onAllNodesWithTag("local_ai_load_master_pack_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("local_ai_import_file_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("local_ai_share_pack_btn").fetchSemanticsNodes().isEmpty())

        // Modern messenger composer & quick prompts are displayed
        composeRule.onNodeWithTag("local_ai_quick_prompts").assertIsDisplayed()
        composeRule.onNodeWithTag("local_ai_query_input").performTextInput("كيف أصلي صلاة الاستخارة؟")
        composeRule.onNodeWithTag("local_ai_send_btn").performClick()

        // Wait briefly so typing indicator becomes visible, then confirm thinking state finishes cleanly
        composeRule.waitUntil(timeoutMillis = 2000L) { vm.isAiThinking.value }
        composeRule.onNodeWithTag("local_ai_typing_bubble").assertIsDisplayed()

        composeRule.waitUntil(timeoutMillis = 6000L) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            vm.aiConversation.value.isNotEmpty() && !vm.isAiThinking.value
        }
        assertEquals(1, vm.aiConversation.value.size)
    }
}
