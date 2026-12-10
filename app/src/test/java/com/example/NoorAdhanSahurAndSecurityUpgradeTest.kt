package com.example

import android.app.AlarmManager
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AdhanCatalog
import com.example.audio.AdhanDuplicateGuard
import com.example.audio.AdhanLockScreenActivity
import com.example.audio.AdhanVolumeStopPolicy
import com.example.audio.NoorAdhanVolumeMonitor
import com.example.data.local.prefs.UserPreferences
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HijriDateModel
import com.example.notifications.NoorAlarmReceiver
import com.example.notifications.NoorAlarmScheduler
import com.example.security.NoorBiometricLockManager
import com.example.security.NoorEncryptedPrefs
import com.example.security.NoorSecurityGuard
import com.example.ui.components.SecurityAuditDialog
import com.example.ui.components.SunnahFastingAdvisor
import com.example.ui.components.SunnahFastingCompanionCard
import com.example.ui.components.SunnahFastingTracker
import com.example.ui.theme.NoorTheme
import kotlinx.coroutines.flow.first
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
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorAdhanSahurAndSecurityUpgradeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        (context.applicationContext as? NoorApplication)?.cancelBackgroundStartupForTest()
        NoorAlarmReceiver.cancelPendingAsyncForTest()
        AdhanDuplicateGuard.clearAll(context)
        NoorAdhanVolumeMonitor.disarm()
    }

    @After
    fun tearDown() {
        NoorAdhanVolumeMonitor.disarm()
        NoorAlarmReceiver.cancelPendingAsyncForTest()
        NoorBiometricLockManager.setWipeOnExtremeBruteForce(context, false)
        NoorBiometricLockManager.clearCustomPin(context)
    }

    @Test
    fun adhanVolumeStopPolicy_preventsLockscreenFalseCutoffsWhileAllowingRealButtonStops() {
        val t0 = 100_000L

        // 1. Sticky broadcasts replayed when registering receiver must never stop Adhan
        assertFalse(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 1_200L,
                previousVolume = 6,
                newVolume = 5,
                streamType = AudioManager.STREAM_ALARM,
                streamMaxVolume = 7,
                isInitialSticky = true
            )
        )

        // 2. Non-user-button system/voice/accessibility streams must never stop Adhan
        assertFalse(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 1_200L,
                previousVolume = 5,
                newVolume = 4,
                streamType = AudioManager.STREAM_SYSTEM,
                streamMaxVolume = 7,
                isInitialSticky = false
            )
        )

        // 3. Mid-range no-op broadcasts (prev == new when NOT at 0 and NOT at max) on screen wake must NOT cut off Adhan
        assertFalse(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 1_200L,
                previousVolume = 5,
                newVolume = 5,
                streamType = AudioManager.STREAM_ALARM,
                streamMaxVolume = 7,
                isInitialSticky = false
            )
        )

        // 4. Genuine volume button delta on STREAM_ALARM after startup must stop Adhan
        assertTrue(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 1_200L,
                previousVolume = 7,
                newVolume = 6,
                streamType = AudioManager.STREAM_ALARM,
                streamMaxVolume = 7,
                isInitialSticky = false
            )
        )

        // 5. Clamped Volume Up at max boundary (max == max) must still stop Adhan
        assertTrue(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 1_200L,
                previousVolume = 7,
                newVolume = 7,
                streamType = AudioManager.STREAM_ALARM,
                streamMaxVolume = 7,
                isInitialSticky = false
            )
        )
    }

    @Test
    fun noorAdhanVolumeMonitor_ignoresSpuriousLockscreenObserverZeroDeltaThenStopsOnButtonDelta() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.setStreamVolume(AudioManager.STREAM_ALARM, 5, 0)

        var stopCount = 0
        NoorAdhanVolumeMonitor.arm(context) { stopCount++ }
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(600, TimeUnit.MILLISECONDS)

        // Simulate OS touching volume_alarm URI during lockscreen wake with NO actual volume change
        context.contentResolver.notifyChange(
            Uri.withAppendedPath(Settings.System.CONTENT_URI, "volume_alarm"),
            null
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Zero-delta Settings.System notification must NOT stop Adhan", 0, stopCount)

        // Simulate mid-range no-op broadcast for STREAM_ALARM (5 == 5 < max) -> still keep playing
        val noopIntent = android.content.Intent("android.media.VOLUME_CHANGED_ACTION").apply {
            setPackage(context.packageName)
            putExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", AudioManager.STREAM_ALARM)
            putExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", 5)
            putExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", 5)
        }
        context.sendBroadcast(noopIntent)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Mid-range no-op broadcast must NOT cut off Adhan", 0, stopCount)

        // Now user presses Volume Down -> real delta 5 -> 4 stops Adhan exactly once
        val realVolDownIntent = android.content.Intent("android.media.VOLUME_CHANGED_ACTION").apply {
            setPackage(context.packageName)
            putExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", AudioManager.STREAM_ALARM)
            putExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", 5)
            putExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", 4)
        }
        context.sendBroadcast(realVolDownIntent)
        context.sendBroadcast(realVolDownIntent) // duplicate delivery within same session
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Genuine volume button press must stop Adhan cleanly once", 1, stopCount)
    }

    @Test
    fun sahurCatalogAndPrefs_provideOfflinePresetsAndRouteSahurAlarmCorrectly() = runBlocking {
        // Verify 4 bundled offline Sahur chimes + curated Islamic calls exist
        val bundledSahur = AdhanCatalog.sahurBuiltInVoices.filter { it.isBundledOffline }
        assertTrue("Expected at least 4 bundled offline Sahur presets", bundledSahur.size >= 4)
        bundledSahur.forEach { preset ->
            assertTrue("${preset.id} should be marked downloaded offline", preset.isDownloadedOffline)
            assertTrue("${preset.id} should have valid rawResId", preset.rawResId != 0)
        }

        val resolvedDefault = AdhanCatalog.resolveVoice(AdhanCatalog.DEFAULT_SAHUR_SOUND_ID, emptyList(), context)
        assertEquals(AdhanCatalog.DEFAULT_SAHUR_SOUND_ID, resolvedDefault.id)
        assertTrue(resolvedDefault.isBundledOffline)

        // Verify UserPreferences default remains false for sahurReminderEnabled & persists dedicated sound
        val repo = UserPreferencesRepository(context)
        val initial = repo.preferencesFlow.first()
        assertFalse("Sahur reminder must default to OFF", initial.sahurReminderEnabled)
        assertEquals(AdhanCatalog.DEFAULT_SAHUR_SOUND_ID, initial.sahurReminderSoundId)

        repo.setReminderSound("sahur", "sahur_crystal_bells")
        val updated = repo.preferencesFlow.first()
        assertEquals("sahur_crystal_bells", updated.sahurReminderSoundId)

        // Verify NoorAlarmScheduler attaches the dedicated Sahur voice onto Sahur PendingIntent
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)
        shadowAlarm.scheduledAlarms.clear()

        val testPrefs = UserPreferences(
            sahurReminderEnabled = true,
            sahurMinutesBeforeFajr = 45,
            sahurReminderSoundId = "sahur_dawn_chime"
        )
        NoorAlarmScheduler.rescheduleAll(context, testPrefs)

        val sahurIntent = shadowAlarm.scheduledAlarms
            .mapNotNull { Shadows.shadowOf(it.operation).savedIntent }
            .lastOrNull { it.getStringExtra(NoorAlarmScheduler.EXTRA_REMINDER_TYPE) == "sahur" }
        assertNotNull("Sahur alarm PendingIntent should be scheduled when enabled", sahurIntent)
        assertEquals("sahur_dawn_chime", sahurIntent?.getStringExtra(NoorAlarmScheduler.EXTRA_CUSTOM_VOICE_ID))

        // Verify Lock Screen Activity supports Sahur reminderType and stops on volume key press
        val lockController = Robolectric.buildActivity(
            AdhanLockScreenActivity::class.java,
            AdhanLockScreenActivity.createIntent(
                context = context,
                title = "تذكير السحور المبارك",
                subtitle = "الفجر بعد 45 دقيقة",
                reminderType = "sahur"
            )
        ).create().start().resume()
        val lockActivity = lockController.get()
        val handled = lockActivity.dispatchKeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_VOLUME_UP)
        )
        assertTrue(handled)
        assertTrue(lockActivity.isFinishing)
    }

    @Test
    fun securityUpgrades_vaultSealShredderAndBruteForceWipeWorkEndToEnd() {
        val report = NoorSecurityGuard.runLiveCryptoSelfTest(context)
        val fp = NoorSecurityGuard.computeVaultFingerprint(context)
        assertTrue(fp.isNotBlank())
        assertEquals(fp, report.vaultFingerprintPrefix)
        assertTrue(fp.length == 16 || fp == "AES256-GCM")

        // Create temporary files & legitimate files to test selective CSPRNG shredder
        val tempFile = File(context.cacheDir, "noor_export_test.tmp").apply {
            writeBytes(ByteArray(2048) { 0x42 })
        }
        val audioDir = File(context.cacheDir, "audio_keep").apply { mkdirs() }
        val keepAudio = File(audioDir, "surah_001.mp3").apply { writeBytes(ByteArray(512) { 0x11 }) }

        val shredReport = NoorSecurityGuard.shredEphemeralCaches(context)
        assertTrue("Expected at least 1 shredded temp file", shredReport.filesShredded >= 1)
        assertTrue("Expected shredded bytes >= 2048", shredReport.bytesShredded >= 2048L)
        assertFalse("Temp .tmp file should be deleted after shredding", tempFile.exists())
        assertTrue("Non-ephemeral audio file must remain intact", keepAudio.exists())
        keepAudio.delete()
        audioDir.delete()

        // Test extreme brute-force wipe on 8 wrong PIN attempts
        NoorEncryptedPrefs.open(context, "noor_private_notes").putString("secret_note", "keep safe")
        NoorEncryptedPrefs.open(context, "noor_fasting_companion").putString("fasted_date_keys_csv", "2026-12-01")
        NoorBiometricLockManager.setCustomPin(context, "2580")
        NoorBiometricLockManager.setWipeOnExtremeBruteForce(context, true)

        var now = 1_000_000L
        repeat(NoorBiometricLockManager.MAX_WIPE_PIN_ATTEMPTS) {
            NoorBiometricLockManager.verifyCustomPinAt(context, "9999", now)
            now += 300_000L // step past any lockout cooldown so next attempt counts
        }

        assertEquals(
            "Sensitive notes should be wiped after 8 failed attempts when enabled",
            "",
            NoorEncryptedPrefs.open(context, "noor_private_notes").getString("secret_note", "").orEmpty()
        )
        assertEquals(
            "Fasting companion log should also be cleared on brute-force wipe",
            "",
            NoorEncryptedPrefs.open(context, "noor_fasting_companion").getString("fasted_date_keys_csv", "").orEmpty()
        )
    }

    @Test
    fun securityAuditDialog_shredButtonDisplaysLiveShredReport() {
        File(context.cacheDir, "audit_test_cache.bak").writeBytes(ByteArray(1024) { 0x55 })

        composeRule.setContent {
            NoorTheme {
                SecurityAuditDialog(onDismiss = {})
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("security_audit_shred_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("security_audit_shred_result")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun sunnahFastingAdvisorAndCard_detectFastingDaysAndPersistEncryptedLog() {
        val monCal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 7) } // Monday
        val whiteHijri = HijriDateModel(1448, 6, 14, "جمادى الآخرة", "Jumada II")
        val nextHijri = HijriDateModel(1448, 6, 15, "جمادى الآخرة", "Jumada II")
        val whiteRec = SunnahFastingAdvisor.evaluate(monCal, whiteHijri, nextHijri)
        assertTrue(whiteRec.isRecommended)
        assertFalse(whiteRec.isForbidden)

        val arafahRec = SunnahFastingAdvisor.evaluate(
            monCal,
            HijriDateModel(1447, 12, 9, "ذو الحجة", "Dhu al-Hijjah"),
            HijriDateModel(1447, 12, 10, "ذو الحجة", "Dhu al-Hijjah")
        )
        assertTrue(arafahRec.isRecommended)
        assertTrue(arafahRec.titleAr.contains("عرفة"))

        val eidRec = SunnahFastingAdvisor.evaluate(
            monCal,
            HijriDateModel(1447, 10, 1, "شوّال", "Shawwal"),
            HijriDateModel(1447, 10, 2, "شوّال", "Shawwal")
        )
        assertTrue(eidRec.isForbidden)

        // Clear any leftover fasting state
        NoorEncryptedPrefs.open(context, "noor_fasting_companion").clear()

        val base = 1_765_000_000_000L
        val schedule = DailyPrayerSchedule(
            dateKey = "2026-12-07",
            epochDay = 20794L,
            fajrMillis = base + 5 * 3_600_000L,
            sunriseMillis = base + 6 * 3_600_000L,
            dhuhrMillis = base + 12 * 3_600_000L,
            asrMillis = base + 15 * 3_600_000L,
            maghribMillis = base + 17 * 3_600_000L,
            ishaMillis = base + 19 * 3_600_000L
        )
        val hijriToday = HijriCalendarEngine.gregorianToHijri(2026, 12, 7)

        var sahurToggledValue: Boolean? = null
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            NoorTheme {
                SunnahFastingCompanionCard(
                    schedule = schedule,
                    gregorianCal = monCal,
                    hijriToday = hijriToday,
                    prefs = UserPreferences(sahurReminderEnabled = false),
                    lang = AppLanguage.ARABIC,
                    is24Hour = false,
                    onToggleSahur = { sahurToggledValue = it }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(120L)

        composeRule.onNodeWithTag("sunnah_fasting_companion_card").assertIsDisplayed()
        composeRule.onNodeWithTag("fasting_sync_sahur_chip").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(80L)
        assertEquals(true, sahurToggledValue)

        composeRule.onNodeWithTag("fasting_log_today_chip").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(80L)
        assertTrue(SunnahFastingTracker.isDateFasted(context, "2026-12-07"))
        assertEquals(1, SunnahFastingTracker.getTotalFastedDays(context))
    }
}
