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
import com.example.notifications.NoorAlarmReceiver
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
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
    fun masterAiKnowledgeJsonAsset_parsesCleanlyAndAnswersKeyIslamicTopics() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawJson = context.assets.open("noor_ai_master_knowledge.json").bufferedReader().use { it.readText() }
        val batch = NoorLocalAiEngine.parseImportedKnowledgeText(
            rawContent = rawJson,
            fileName = "noor_ai_master_knowledge.json",
            defaultCategory = "GENERAL",
            existingHashes = emptySet()
        )
        assertTrue("Master pack should contain at least 60 Q&A entries", batch.items.size >= 60)
        assertEquals(0, batch.parseErrors)
        assertEquals(0, batch.skippedDuplicates)

        val approved = batch.items.map { it.copy(approvalStatus = "APPROVED", verificationStatus = "VERIFIED") }
        NoorLocalAiEngine.rebuildSearchIndex(approved, emptyList())

        val queries = listOf(
            "كيف أصلي صلاة الاستخارة؟" to "الاستخارة",
            "ما هي الرقية الشرعية الصحيحة؟" to "الرقية",
            "ما هي حروف القلقلة؟" to "قُطْبُ جَدٍّ",
            "ما هي أركان العمرة؟" to "الطواف",
            "كيف أخشع في الصلاة؟" to "الخشوع",
            "ما مقدار ووقت زكاة الفطر؟" to "صاعٌ من غالب قوت البلد",
            "كيف تُقسم المواريث في الإسلام؟" to "الفروض",
            "ما نصيب الزوج والزوجة في الميراث؟" to "الربع",
            "ما هو تطبيق نور ومميزاته؟" to "مواقيت الصلاة",
            "السلام عليكم كم مقدار زكاة الفطر؟" to "وعليكم السلام",
            "ما هي أركان الإيمان وأقسام التوحيد والقدر؟" to "توحيد الربوبية",
            "ما شروط الحديث الصحيح والكتب الستة؟" to "اتصال السند",
            "ما هي مصادر التشريع في أصول الفقه؟" to "الإجماع",
            "ما هي القواعد الفقهية الخمس الكبرى؟" to "اليقين لا يزول بالشك",
            "متى يكون سجود السهو قبل السلام أو بعده؟" to "سجود السهو",
            "ما هي شروط التوبة النصوح؟" to "الإقلاع"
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

        // Verify conversational small talk & greetings across Arabic, English, French, Turkish, Russian, Urdu, Spanish, German, Indonesian
        val conversationalCases = listOf(
            Triple("السلام عليكم", "ar", "وعليكم السلام"),
            Triple("مرحبا", "ar", "أهلاً وسهلاً"),
            Triple("كيفك؟", "ar", "الحمد لله بخير"),
            Triple("شكراً جزاك الله خيراً", "ar", "بارك الله فيكم"),
            Triple("من أنت؟", "ar", "ذكاء النور"),
            Triple("Bonjour, comment allez-vous ?", "fr", "NOOR"),
            Triple("Merhaba, nasılsın?", "tr", "Elhamdülillah"),
            Triple("Привет, кто ты?", "ru", "NOOR AI"),
            Triple("السلام علیکم، آپ کیسے ہیں؟", "ur", "وعلیکم السلام"),
            Triple("Hola, ¿cómo estás?", "es", "Alhamdulillah"),
            Triple("Hallo, wie geht es dir?", "de", "Alhamdulillah"),
            Triple("Apa kabar?", "id", "Alhamdulillah"),
            Triple("marhaba kifak?", "arabizi", "الحمد لله")
        )
        for ((greeting, expectedLang, expectedReply) in conversationalCases) {
            val ans = NoorLocalAiEngine.answerQuestion(
                query = greeting,
                approvedKnowledge = approved,
                approvedBooks = emptyList()
            )
            assertEquals("Greeting '$greeting' language detection", expectedLang, ans.detectedLanguageCode)
            assertEquals("Greeting '$greeting' should verify cleanly", AiVerificationLevel.VERIFIED, ans.verificationLevel)
            assertTrue(
                "Localized reply for '$greeting' was '${ans.localizedAnswer}' expected '$expectedReply'",
                (ans.localizedAnswer ?: ans.answerAr).contains(expectedReply)
            )
        }

        // Verify cross-lingual Sharia question retrieval in French, Turkish, Russian, and Urdu
        val multilingualShariaQueries = listOf(
            Triple("Qu'est-ce que la Zakat al-Fitr ?", "fr", "Zakat al-Fitr"),
            Triple("Miras ve feraiz nasıl hesaplanır?", "tr", "Inheritance"),
            Triple("Расскажи о столпах исламского вероубеждения", "ru", "Aqeedah"),
            Triple("نماز استخارہ کیسے پڑھتے ہیں؟", "ur", "الاستخارة")
        )
        for ((q, expectedLang, expectedSub) in multilingualShariaQueries) {
            val ans = NoorLocalAiEngine.answerQuestion(
                query = q,
                approvedKnowledge = approved,
                approvedBooks = emptyList()
            )
            assertEquals("Language detection for '$q'", expectedLang, ans.detectedLanguageCode)
            assertTrue("Cross-lingual query '$q' should match verified entry", ans.verificationLevel != AiVerificationLevel.UNCERTAIN)
            assertTrue(
                "Localized response for '$q' should contain '$expectedSub'",
                (ans.localizedAnswer ?: "").contains(expectedSub, ignoreCase = true)
            )
        }
    }

    @Test
    @Config(application = Application::class)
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
    @Config(application = Application::class)
    fun dailyNoorLightRingCard_rendersCleanlyWithoutTouchCirclesAndRespondsToTaps() {
        var openedGuide = false
        val summary = com.example.ui.components.DailyNoorLightRingEngine.compute(
            prayedCount = 3,
            sunnahDone = 2,
            sunnahTotal = 5,
            adhkarDone = 10,
            adhkarTotal = 20,
            tasbihDone = 50,
            tasbihGoal = 100
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            NoorTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ARABIC,
                    LocalIs24HourFormat provides false
                ) {
                    com.example.ui.components.DailyNoorLightRingCard(
                        summary = summary,
                        onOpenPrayers = {},
                        onOpenAdhkar = {},
                        onOpenTasbih = {},
                        onOpenAppGuide = { openedGuide = true }
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("daily_noor_ring_dial").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(240L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("daily_noor_ring_guide_btn").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.waitForIdle()
        assertTrue(openedGuide)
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

        // File upload / JSON buttons and quick-prompt shortcut pills must NEVER be visible to regular users
        assertTrue(composeRule.onAllNodesWithTag("local_ai_load_master_pack_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("local_ai_import_file_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("local_ai_share_pack_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("local_ai_quick_prompts").fetchSemanticsNodes().isEmpty())

        // Top tabs above chat (Chat | Quran Tafsir | Fatwas) & History button are displayed
        composeRule.onNodeWithTag("ai_mode_tab_chat").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_mode_tab_tafsir").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_mode_tab_fatwa").assertIsDisplayed()
        composeRule.onNodeWithTag("local_ai_history_btn").assertIsDisplayed()

        // Messenger composer sends query, displays WhatsApp typing indicator, and saves into History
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
        assertTrue(vm.aiChatSessions.value.isNotEmpty())

        // Pin current chat & open History sheet, then verify session appears and can be deleted
        composeRule.onNodeWithTag("local_ai_pin_current_btn").assertIsDisplayed().performClick()
        assertTrue(vm.aiChatSessions.value.first().isPinned)

        composeRule.onNodeWithTag("local_ai_history_btn").performClick()
        composeRule.onNodeWithTag("ai_history_sheet").assertIsDisplayed()
        val sessionId = vm.aiChatSessions.value.first().id
        composeRule.onNodeWithTag("ai_history_item_$sessionId").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_history_delete_$sessionId").performClick()
        composeRule.waitForIdle()
        assertTrue(vm.aiChatSessions.value.none { it.id == sessionId })
    }

    @Test
    fun noorLocalAiScreen_switchesCleanlyBetweenTafsirAndFatwaTabs() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcosystemViewModel(app)

        composeRule.setContent {
            NoorTheme(themeMode = ThemeMode.DARK) {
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

        // Switch to Quran Tafsir tab above chat
        composeRule.onNodeWithTag("ai_mode_tab_tafsir").performClick()
        composeRule.onNodeWithTag("ai_tafsir_panel").assertIsDisplayed()

        // Switch to Verified Fatwas tab above chat
        composeRule.onNodeWithTag("ai_mode_tab_fatwa").performClick()
        composeRule.onNodeWithTag("ai_fatwa_panel").assertIsDisplayed()

        // Switch back to Chat tab
        composeRule.onNodeWithTag("ai_mode_tab_chat").performClick()
        composeRule.onNodeWithTag("local_ai_query_input").assertIsDisplayed()
    }
}
