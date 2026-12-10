package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.notifications.NoorAlarmReceiver
import com.example.security.NoorBiometricLockManager
import com.example.security.NoorEncryptedPrefs
import com.example.security.NoorSecurityGuard
import com.example.security.PrivateDuaVault
import com.example.ui.components.PrivateDuaVaultDialog
import com.example.ui.components.SacredDhikrPulseCard
import com.example.ui.components.SacredDhikrPulseStore
import com.example.ui.components.SecurityAuditDialog
import com.example.ui.theme.NoorTheme
import org.json.JSONObject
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorEncryptionAndWorshipUpgradesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        (context.applicationContext as? NoorApplication)?.cancelBackgroundStartupForTest()
        NoorAlarmReceiver.cancelPendingAsyncForTest()
        PrivateDuaVault.clearAll(context)
        NoorEncryptedPrefs.open(context, "noor_sacred_pulse").clear()
    }

    @After
    fun tearDown() {
        NoorAlarmReceiver.cancelPendingAsyncForTest()
        PrivateDuaVault.clearAll(context)
        NoorEncryptedPrefs.open(context, "noor_sacred_pulse").clear()
        NoorBiometricLockManager.setWipeOnExtremeBruteForce(context, false)
        NoorBiometricLockManager.clearCustomPin(context)
    }

    @Test
    fun liveCryptoSelfTest_verifiesNonceUniquenessAndHkdfDomainIsolation() {
        val report = NoorSecurityGuard.runLiveCryptoSelfTest(context)
        assertTrue("AES-256-GCM roundtrip must pass", report.aesGcmRoundtripPassed)
        assertTrue("AAD tamper rejection must pass", report.aadTamperRejectionPassed)
        assertTrue("HMAC seal verification must pass", report.hmacSealVerificationPassed)
        assertTrue("Audit chain integrity must pass", report.auditChainIntegrityPassed)
        assertTrue("TLS HTTPS guard must pass", report.tlsHttpsGuardPassed)
        assertTrue("CSPRNG 96-bit nonce uniqueness must pass", report.nonceUniquenessPassed)
        assertTrue("RFC-5869 HKDF domain isolation must pass", report.hkdfDomainIsolationPassed)
        assertTrue("Overall self-test must pass", report.allCryptographicChecksPassed)
    }

    @Test
    fun securityAuditDialog_displaysHkdfAndNonceChecks() {
        composeRule.setContent {
            NoorTheme {
                SecurityAuditDialog(onDismiss = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("RFC-5869 HKDF Domain Subkey Isolation")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("CSPRNG 96-bit Nonce Uniqueness")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun privateDuaVault_encryptsPersistsDetectsTamperingAndTogglesFavorite() {
        val added = PrivateDuaVault.addDua(
            context = context,
            title = "دعاء للوالدين",
            text = "رب ارحمهما كما ربياني صغيرا",
            categoryTag = "للوالدين"
        )
        assertNotNull(added)
        val entry = added!!
        assertTrue(entry.integrityVerified)

        val loaded = PrivateDuaVault.loadAll(context)
        assertEquals(1, loaded.size)
        assertEquals("دعاء للوالدين", loaded.first().title)
        assertEquals("رب ارحمهما كما ربياني صغيرا", loaded.first().text)
        assertTrue(loaded.first().integrityVerified)

        val toggled = PrivateDuaVault.toggleFavorite(context, entry.id)
        assertTrue(toggled.first().isFavorite)

        // Verify stored payload is encrypted and detect metadata tamper via HKDF HMAC seal
        val prefs = NoorEncryptedPrefs.open(context, "noor_private_duas_vault")
        val rawObj = JSONObject(prefs.getString("entry_${entry.id}", "{}").orEmpty())
        assertFalse(rawObj.optString("encText").contains("رب ارحمهما"))
        rawObj.put("categoryTag", "tampered_tag")
        prefs.putString("entry_${entry.id}", rawObj.toString())

        val afterTamper = PrivateDuaVault.loadAll(context)
        assertEquals(1, afterTamper.size)
        assertFalse(
            "Tampering metadata without valid HKDF seal must flag integrityVerified=false",
            afterTamper.first().integrityVerified
        )

        val afterDelete = PrivateDuaVault.deleteDua(context, entry.id)
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun privateDuaVaultDialog_addsAndRendersEncryptedDuaViaUi() {
        composeRule.setContent {
            NoorTheme {
                PrivateDuaVaultDialog(onDismiss = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("private_dua_vault_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("private_dua_title_input")
            .performTextInput("دعاء السكينة")
        composeRule.onNodeWithTag("private_dua_body_input")
            .performTextInput("اللهم اشرح صدري ويسر أمري")
        composeRule.onNodeWithTag("private_dua_add_btn")
            .performClick()
        composeRule.waitForIdle()

        val saved = PrivateDuaVault.loadAll(context)
        assertEquals(1, saved.size)
        val itemTag = "private_dua_item_${saved.first().id}"
        composeRule.onNodeWithTag("private_dua_list")
            .performScrollToNode(hasTestTag(itemTag))
        composeRule.onNodeWithTag(itemTag).assertIsDisplayed()
    }

    @Test
    fun sacredDhikrPulseCard_tracksTapsSelectsFormulaAndResetsTodayPreservingLifetime() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            NoorTheme {
                SacredDhikrPulseCard()
            }
        }
        composeRule.mainClock.advanceTimeBy(120L)

        composeRule.onNodeWithTag("sacred_dhikr_pulse_card").assertIsDisplayed()
        composeRule.onNodeWithTag("sacred_dhikr_pulse_count", useUnmergedTree = true).assertTextEquals("0")

        repeat(3) {
            composeRule.onNodeWithTag("sacred_dhikr_pulse_orb").performClick()
            composeRule.mainClock.advanceTimeBy(550L)
        }

        composeRule.onNodeWithTag("sacred_dhikr_pulse_count", useUnmergedTree = true).assertTextEquals("3")
        composeRule.onNodeWithTag("sacred_pulse_formula_1").performClick()
        composeRule.mainClock.advanceTimeBy(120L)

        val snapBeforeReset = SacredDhikrPulseStore.load(context)
        assertEquals(3, snapBeforeReset.todayCount)
        assertEquals(3, snapBeforeReset.lifetimeCount)
        assertEquals(1, snapBeforeReset.formulaIndex)
        assertTrue(snapBeforeReset.sealVerified)

        composeRule.onNodeWithTag("sacred_dhikr_pulse_reset").performClick()
        composeRule.mainClock.advanceTimeBy(400L)

        composeRule.onNodeWithTag("sacred_dhikr_pulse_count", useUnmergedTree = true).assertTextEquals("0")
        val snapAfterReset = SacredDhikrPulseStore.load(context)
        assertEquals(0, snapAfterReset.todayCount)
        assertEquals(3, snapAfterReset.lifetimeCount)
        assertTrue(snapAfterReset.sealVerified)
    }

    @Test
    fun bruteForceWipe_clearsPrivateDuasAndSacredPulseStores() {
        PrivateDuaVault.addDua(context, "سري", "دعاء خاص", "عام")
        SacredDhikrPulseStore.recordTap(context)
        assertEquals(1, PrivateDuaVault.loadAll(context).size)
        assertEquals(1, SacredDhikrPulseStore.load(context).todayCount)

        assertTrue(NoorBiometricLockManager.setCustomPin(context, "4826"))
        NoorBiometricLockManager.setWipeOnExtremeBruteForce(context, true)

        var now = 5_000_000L
        repeat(NoorBiometricLockManager.MAX_WIPE_PIN_ATTEMPTS) {
            NoorBiometricLockManager.verifyCustomPinAt(context, "1111", now)
            now += 130_000L
        }

        assertTrue(PrivateDuaVault.loadAll(context).isEmpty())
        assertEquals(0, SacredDhikrPulseStore.load(context).todayCount)
    }
}
