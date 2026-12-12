package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AdhanCatalog
import com.example.audio.AdhanDuplicateGuard
import com.example.audio.AdhanPlaybackService
import com.example.audio.PerPrayerAdhanConfig
import com.example.data.local.prefs.UserPreferences
import com.example.domain.model.PrayerName
import com.example.notifications.NoorAlarmReceiver
import com.example.notifications.NoorAlarmScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorBackgroundAdhanReliabilityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        (context.applicationContext as? NoorApplication)?.cancelBackgroundStartupForTest()
        NoorAlarmReceiver.cancelPendingAsyncForTest()
        AdhanDuplicateGuard.clearAll(context)
    }

    @org.junit.After
    fun tearDown() {
        NoorAlarmReceiver.cancelPendingAsyncForTest()
    }

    private fun createValidDummyMp3(file: File) {
        file.parentFile?.mkdirs()
        val bytes = ByteArray(24_000)
        bytes[0] = 'I'.code.toByte()
        bytes[1] = 'D'.code.toByte()
        bytes[2] = '3'.code.toByte()
        bytes[3] = 3
        file.writeBytes(bytes)
    }

    @Test
    fun rescheduleAll_schedulesExactAlarmClockWithSelectedVoiceAndLocalOfflinePath() {
        val chosenVoiceId = "adhan_alafasy"
        val offlineFile = AdhanCatalog.offlineFileFor(context, chosenVoiceId)
        createValidDummyMp3(offlineFile)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)

        val prefs = UserPreferences(
            adhanSoundEnabled = true,
            adhanNotificationOnly = false,
            prePrayerAlertMinutes = 10,
            adhanConfig = PerPrayerAdhanConfig(
                defaultVoiceId = AdhanCatalog.DEFAULT_VOICE_ID,
                asrVoiceId = chosenVoiceId
            )
        )

        shadowAlarm.scheduledAlarms.clear()
        NoorAlarmScheduler.rescheduleAll(context, prefs)

        val scheduledAlarms = shadowAlarm.scheduledAlarms
        val asrExactIntent = scheduledAlarms
            .mapNotNull { Shadows.shadowOf(it.operation).savedIntent }
            .lastOrNull {
                it.getBooleanExtra(NoorAlarmScheduler.EXTRA_IS_EXACT_PRAYER, false) &&
                    it.getStringExtra(NoorAlarmScheduler.EXTRA_PRAYER_KEY) == PrayerName.ASR.name
            }

        assertNotNull("Exact Asr Adhan alarm must be scheduled", asrExactIntent)
        assertEquals(chosenVoiceId, asrExactIntent?.getStringExtra(NoorAlarmScheduler.EXTRA_CUSTOM_VOICE_ID))
        assertEquals(offlineFile.absolutePath, asrExactIntent?.getStringExtra(NoorAlarmScheduler.EXTRA_CUSTOM_LOCAL_PATH))

        // Verify findAnyVerifiedOfflineFile locates the cached MP3 for Doze fallback
        val fallbackOffline = AdhanCatalog.findAnyVerifiedOfflineFile(context)
        assertNotNull(fallbackOffline)
        assertTrue(fallbackOffline!!.exists())
    }

    @Test
    fun prePrayerNotificationDoesNotBlockExactAsrAdhanServiceLaunch() {
        val chosenVoiceId = "adhan_makkah"
        val offlineFile = AdhanCatalog.offlineFileFor(context, chosenVoiceId)
        createValidDummyMp3(offlineFile)

        val receiver = NoorAlarmReceiver()
        val shadowApp = Shadows.shadowOf(context as android.app.Application)

        // 1. Fire 10-minute pre-prayer Asr reminder first
        val preIntent = Intent(context, NoorAlarmReceiver::class.java).apply {
            putExtra(NoorAlarmScheduler.EXTRA_TITLE, "تذكير قبل صلاة العصر")
            putExtra(NoorAlarmScheduler.EXTRA_BODY, "متبقي 10 دقيقة على دخول وقت صلاة العصر")
            putExtra(NoorAlarmScheduler.EXTRA_NOTIFICATION_ID, 2102)
            putExtra(NoorAlarmScheduler.EXTRA_IS_EXACT_PRAYER, false)
        }
        receiver.onReceive(context, preIntent)

        // 2. Now fire exact Asr Adhan alarm
        val exactIntent = Intent(context, NoorAlarmReceiver::class.java).apply {
            putExtra(NoorAlarmScheduler.EXTRA_TITLE, "حان الآن موعد صلاة العصر")
            putExtra(NoorAlarmScheduler.EXTRA_BODY, "حيّ على الصلاة")
            putExtra(NoorAlarmScheduler.EXTRA_NOTIFICATION_ID, 2002)
            putExtra(NoorAlarmScheduler.EXTRA_IS_EXACT_PRAYER, true)
            putExtra(NoorAlarmScheduler.EXTRA_PRAYER_KEY, PrayerName.ASR.name)
            putExtra(NoorAlarmScheduler.EXTRA_CUSTOM_VOICE_ID, chosenVoiceId)
            putExtra(NoorAlarmScheduler.EXTRA_CUSTOM_LOCAL_PATH, offlineFile.absolutePath)
        }
        receiver.onReceive(context, exactIntent)

        // Verify AdhanPlaybackService was started with the exact user-selected voice & local file path
        val startedService = shadowApp.nextStartedService
        assertNotNull("AdhanPlaybackService must start at exact Asr time", startedService)
        assertEquals(AdhanPlaybackService::class.java.name, startedService.component?.className)
        assertEquals(AdhanPlaybackService.ACTION_PLAY_ADHAN, startedService.action)
        assertEquals(PrayerName.ASR.name, startedService.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER_KEY))
        assertEquals(chosenVoiceId, startedService.getStringExtra(AdhanPlaybackService.EXTRA_VOICE_ID))
        assertEquals(offlineFile.absolutePath, startedService.getStringExtra(AdhanPlaybackService.EXTRA_CUSTOM_LOCAL_PATH))
    }

    @Test
    fun bundledDefaultAdhan_isPreloadedOfflineInsideAppWithoutNetworkDownload() {
        val defaultVoice = AdhanCatalog.resolveVoice(AdhanCatalog.DEFAULT_VOICE_ID, emptyList(), context)
        assertEquals(AdhanCatalog.DEFAULT_VOICE_ID, defaultVoice.id)
        assertEquals(R.raw.adhan_default_bundled, defaultVoice.rawResId)
        assertTrue(defaultVoice.isBundledOffline)
        assertTrue(defaultVoice.isDownloadedOffline)

        val scanStates = AdhanCatalog.scanOfflineDownloadStates(context)
        val bundledState = scanStates[AdhanCatalog.DEFAULT_VOICE_ID]
        assertTrue(bundledState is com.example.audio.AdhanDownloadState.VerifiedOffline)
    }

    @Test
    fun adhanVolumeStopPolicy_silencesOnVolumeUpOrDownAfterStartupWindow() {
        val t0 = 10_000L
        // Ignore volume changes immediately during alarm startup warmup window
        org.junit.Assert.assertFalse(
            com.example.audio.AdhanVolumeStopPolicy.shouldStopOnVolumeChange(t0, t0 + 200L, 4, 5)
        )
        // Volume Down triggers immediate stop after warmup
        assertTrue(
            com.example.audio.AdhanVolumeStopPolicy.shouldStopOnVolumeChange(t0, t0 + 900L, 5, 4)
        )
        // Volume Up triggers immediate stop after warmup
        assertTrue(
            com.example.audio.AdhanVolumeStopPolicy.shouldStopOnVolumeChange(t0, t0 + 1_200L, 4, 5)
        )
    }

    @Test
    fun launcherEntryPoint_alwaysResolvesLaunchIntentAndNeverDisablesMainActivity() {
        com.example.util.AppLauncherIconManager.ensureLaunchableEntryPoint(context)
        com.example.util.AppLauncherIconManager.applyPresetForce(
            context,
            com.example.util.NoorLauncherIconPreset.ROYAL_KAABA
        )
        val mainComp = android.content.ComponentName(context.packageName, "com.example.MainActivity")
        val mainState = context.packageManager.getComponentEnabledSetting(mainComp)
        assertTrue(mainState != android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED)

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        assertNotNull("Package launch intent must remain valid after install and preset changes", launchIntent)

        com.example.util.AppLauncherIconManager.applyPresetForce(
            context,
            com.example.util.NoorLauncherIconPreset.CLASSIC_EMERALD
        )
        assertEquals(
            com.example.util.NoorLauncherIconPreset.CLASSIC_EMERALD,
            com.example.util.AppLauncherIconManager.getStoredPreset(context)
        )
        com.example.util.AppLauncherIconManager.resetMemoryCache()
    }

    @Test
    fun adhanImmediateStopAndStopBroadcast_silenceCleanlyWithZeroRaceOrErrors() {
        val player = com.example.audio.AdhanAudioPlayer(context)
        val bundledVoice = AdhanCatalog.resolveVoice(AdhanCatalog.DEFAULT_VOICE_ID, emptyList(), context)

        // Start playback and immediately call stop() before main looper drains (mid-prepare race scenario)
        player.playVoice(bundledVoice, isAlarmPlayback = true, volume = 1.0f)
        player.stop()
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        org.junit.Assert.assertFalse(
            "AdhanAudioPlayer must remain stopped after idling looper following immediate stop()",
            player.isPlayingNow
        )
        org.junit.Assert.assertNull(player.playingVoiceId.value)
        org.junit.Assert.assertFalse(player.isBuffering.value)

        // Sending ACTION_STOP_ADHAN via broadcast receiver must silence cleanly without throwing
        val receiver = NoorAlarmReceiver()
        val stopIntent = Intent(context, NoorAlarmReceiver::class.java).apply {
            action = AdhanPlaybackService.ACTION_STOP_ADHAN
        }
        receiver.onReceive(context, stopIntent)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        org.junit.Assert.assertFalse(AdhanPlaybackService.isAdhanPlaying.value)
    }

    @Test
    fun emeraldGoldTheme_keepsRichEmeraldEdgesWithoutPitchBlackBands() {
        val preset = com.example.ui.theme.NoorThemePreset.EMERALD_GOLD
        assertTrue(preset.darkBgMid.green > 0.08f)
        assertTrue(preset.darkBgTop.green > 0.12f)
        assertTrue(preset.darkBgBottom.green > 0.14f)
        // Verify darker background deepening stays noticeably darker than mid-brightness
        assertTrue(preset.darkBgMid.red < 0.03f)
        assertTrue(preset.darkBgMid.blue < 0.10f)
    }

    @Test
    fun pinAndBiometricDualLock_validatesHashesDualModeAndManualLockCleanly() {
        val mgr = com.example.security.NoorBiometricLockManager
        // Format checks (4 to 6 digits only)
        org.junit.Assert.assertFalse(mgr.isValidPinFormat("123"))
        org.junit.Assert.assertFalse(mgr.isValidPinFormat("12ab"))
        org.junit.Assert.assertFalse(mgr.isValidPinFormat("1234567"))
        assertTrue(mgr.isValidPinFormat("2580"))
        assertTrue(mgr.isValidPinFormat("258046"))

        // Set custom 6-digit PIN and verify PBKDF2 hash comparison
        assertTrue(mgr.setCustomPin(context, "491732"))
        assertTrue(mgr.state.value.hasCustomPin)
        assertEquals(6, mgr.state.value.pinLength)
        assertTrue(mgr.verifyCustomPin(context, "491732"))
        org.junit.Assert.assertFalse(mgr.verifyCustomPin(context, "000000"))

        // Enable app lock + biometric alongside PIN + dual-factor mode
        mgr.setRequireAppLock(context, true)
        mgr.setBiometricWithPinEnabled(context, true)
        mgr.setRequireDualPinAndBiometric(context, true)
        assertTrue(mgr.state.value.requireAppLock)
        assertTrue(mgr.state.value.biometricWithPinEnabled)
        assertTrue(mgr.state.value.requireDualPinAndBiometric)

        // Turning off biometric also turns off dual-factor requirement safely
        mgr.setBiometricWithPinEnabled(context, false)
        org.junit.Assert.assertFalse(mgr.state.value.requireDualPinAndBiometric)

        // Requesting immediate app lock sets and clears state
        mgr.requestImmediateAppLock()
        assertTrue(mgr.isManualLockRequested.value)
        mgr.clearManualLockRequest()
        org.junit.Assert.assertFalse(mgr.isManualLockRequested.value)

        // Reset clean state
        mgr.clearCustomPin(context)
        mgr.setRequireAppLock(context, false)
        mgr.setBiometricWithPinEnabled(context, true)
        org.junit.Assert.assertFalse(mgr.state.value.hasCustomPin)
        org.junit.Assert.assertFalse(mgr.state.value.requireDualPinAndBiometric)
    }

    @Test
    fun audioBatchDownloadState_calculatesProgressSafely() {
        val empty = com.example.viewmodel.AudioBatchDownloadState()
        assertEquals(0f, empty.progress, 0.0001f)

        val halfway = com.example.viewmodel.AudioBatchDownloadState(
            isDownloading = true,
            completedCount = 50,
            totalCount = 100
        )
        assertEquals(0.5f, halfway.progress, 0.0001f)

        val complete = com.example.viewmodel.AudioBatchDownloadState(
            isDownloading = false,
            completedCount = 120,
            totalCount = 100
        )
        assertEquals(1.0f, complete.progress, 0.0001f)
    }

    @Test
    fun adhanVolumeStopPolicy_stopsEvenAtClampedMaxVolumeAndIgnoresInternalHeadroomAdjustment() {
        val t0 = 50_000L
        // Even if volume is clamped at max (7 == 7), pressing Volume Up after startup window must stop Adhan
        assertTrue(
            com.example.audio.AdhanVolumeStopPolicy.shouldStopOnVolumeChange(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 900L,
                previousVolume = 7,
                newVolume = 7
            )
        )
        // Internal headroom adjustment right at startup must NOT self-stop Adhan
        org.junit.Assert.assertFalse(
            com.example.audio.AdhanVolumeStopPolicy.shouldStopOnVolumeChange(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 500L,
                previousVolume = 7,
                newVolume = 6,
                lastInternalAdjustmentElapsedMs = t0 + 420L
            )
        )
    }

    @Test
    fun adhanLockScreenActivity_identifiesStopKeysAndStopsActiveAdhanOnVolumeKeyPress() {
        assertTrue(com.example.audio.AdhanLockScreenActivity.isStopKeyCode(android.view.KeyEvent.KEYCODE_VOLUME_UP))
        assertTrue(com.example.audio.AdhanLockScreenActivity.isStopKeyCode(android.view.KeyEvent.KEYCODE_VOLUME_DOWN))
        assertTrue(com.example.audio.AdhanLockScreenActivity.isStopKeyCode(android.view.KeyEvent.KEYCODE_VOLUME_MUTE))
        assertTrue(com.example.audio.AdhanLockScreenActivity.isStopKeyCode(android.view.KeyEvent.KEYCODE_MEDIA_STOP))
        org.junit.Assert.assertFalse(com.example.audio.AdhanLockScreenActivity.isStopKeyCode(android.view.KeyEvent.KEYCODE_BACK))

        val controller = org.robolectric.Robolectric.buildActivity(
            com.example.audio.AdhanLockScreenActivity::class.java,
            com.example.audio.AdhanLockScreenActivity.createIntent(context, "حان وقت صلاة العصر", "حيّ على الصلاة")
        ).create().start().resume()
        val activity = controller.get()

        // Pressing hardware Volume Down on lock screen activity consumes the event cleanly and stops Adhan
        val handled = activity.dispatchKeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_VOLUME_DOWN)
        )
        assertTrue("Volume Down key must be intercepted on AdhanLockScreenActivity", handled)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun noorAdhanVolumeMonitor_stopsPlaybackOnVolumeBroadcastAndSettingsObserverWhileLocked() {
        var stoppedCount = 0
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_ALARM, 7, 0)

        com.example.audio.NoorAdhanVolumeMonitor.arm(context) {
            stoppedCount++
        }
        // Advance past STARTUP_IGNORE_WINDOW_MS (350ms)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(600, java.util.concurrent.TimeUnit.MILLISECONDS)

        val volBroadcast = Intent("android.media.VOLUME_CHANGED_ACTION").apply {
            setPackage(context.packageName)
            putExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", android.media.AudioManager.STREAM_ALARM)
            putExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", 7)
            putExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", 6)
        }
        context.sendBroadcast(volBroadcast)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue("BroadcastReceiver must trigger Adhan stop when armed", stoppedCount == 1)

        // Re-arm for Settings.System ContentObserver verification and mutate real AudioManager stream volume
        com.example.audio.NoorAdhanVolumeMonitor.disarm()
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_ALARM, 5, 0)
        com.example.audio.NoorAdhanVolumeMonitor.arm(context) {
            stoppedCount++
        }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(600, java.util.concurrent.TimeUnit.MILLISECONDS)

        val countBeforeObserver = stoppedCount
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_ALARM, 4, 0)
        context.contentResolver.notifyChange(
            android.net.Uri.withAppendedPath(android.provider.Settings.System.CONTENT_URI, "volume_alarm"),
            null
        )
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue("Settings.System ContentObserver must trigger Adhan stop on real volume delta", stoppedCount > countBeforeObserver)

        com.example.audio.NoorAdhanVolumeMonitor.disarm()
    }

    @Test
    fun noorAdhanVolumeMonitor_tracksExactInternalHeadroomAndCatchesSilentLivePollDelta() {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        val maxVol = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM).coerceAtLeast(5)
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_ALARM, maxVol, 0)

        var stoppedCount = 0
        com.example.audio.NoorAdhanVolumeMonitor.arm(context) { stoppedCount++ }

        // Internal headroom step-down (max -> max - 1) must NEVER cause self-stop
        val headroomLevel = maxVol - 1
        com.example.audio.NoorAdhanVolumeMonitor.registerInternalStreamTarget(
            android.media.AudioManager.STREAM_ALARM,
            headroomLevel
        )
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_ALARM, headroomLevel, 0)
        com.example.audio.NoorAdhanVolumeMonitor.refreshStreamBaseline(context, android.media.AudioManager.STREAM_ALARM)

        val mainLooperShadow = Shadows.shadowOf(android.os.Looper.getMainLooper())
        mainLooperShadow.idleFor(500, java.util.concurrent.TimeUnit.MILLISECONDS)

        val internalBroadcast = Intent("android.media.VOLUME_CHANGED_ACTION").apply {
            setPackage(context.packageName)
            putExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", android.media.AudioManager.STREAM_ALARM)
            putExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", maxVol)
            putExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", headroomLevel)
        }
        context.sendBroadcast(internalBroadcast)
        mainLooperShadow.idle()
        assertEquals("Internal headroom adjustment must not self-stop Adhan", 0, stoppedCount)

        // Simulate OEM ROM suppressing broadcasts/ContentObserver while changing live volume on Volume Up press (headroom -> maxVol)
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_ALARM, maxVol, 0)
        mainLooperShadow.idleFor(250, java.util.concurrent.TimeUnit.MILLISECONDS)
        assertEquals("120ms live AudioManager poll must catch silent volume button press at max boundary", 1, stoppedCount)

        com.example.audio.NoorAdhanVolumeMonitor.disarm()
    }

    @Test
    fun adhanPlaybackService_volumeProviderStopsActiveAdhanWhenScreenOffOrLocked() {
        val serviceController = org.robolectric.Robolectric.buildService(AdhanPlaybackService::class.java).create()
        val startIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_PLAY_ADHAN
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_KEY, PrayerName.ASR.name)
            putExtra(AdhanPlaybackService.EXTRA_TITLE, "حان الآن موعد صلاة العصر")
            putExtra(AdhanPlaybackService.EXTRA_BODY, "حيّ على الصلاة")
            putExtra(AdhanPlaybackService.EXTRA_IS_TEST_ALARM, true)
        }
        serviceController.startCommand(0, 0)
        serviceController.get().onStartCommand(startIntent, 0, 1)
        assertTrue("Service should mark Adhan active immediately", AdhanPlaybackService.isAdhanPlaying.value)

        // Simulate MediaSession VolumeProvider receiving hardware Volume Down while screen is OFF/locked
        serviceController.get().dispatchRemoteVolumeAdjustForTest(-1)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        org.junit.Assert.assertFalse(
            "VolumeProvider hardware volume press must immediately silence AdhanPlaybackService",
            AdhanPlaybackService.isAdhanPlaying.value
        )
        serviceController.destroy()
    }

    @Test
    fun noorAdhanVolumeMonitor_doesNotSelfStopWhenSystemBlocksAlarmVolumeMutation() {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        val maxVol = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM).coerceAtLeast(5)
        // Put ALARM stream at maxVol so AdhanAudioPlayer requests headroom (maxVol - 1)
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_ALARM, maxVol, 0)

        var stoppedCount = 0
        com.example.audio.NoorAdhanVolumeMonitor.arm(context) { stoppedCount++ }

        // Suppose AdhanAudioPlayer tries to lower ALARM volume to (maxVol - 1), registers internal target,
        // but DND / OEM keeps ALARM stream at maxVol. Our fix clears internal target & refreshes baseline:
        com.example.audio.NoorAdhanVolumeMonitor.registerInternalStreamTarget(
            android.media.AudioManager.STREAM_ALARM,
            maxVol - 1
        )
        com.example.audio.NoorAdhanVolumeMonitor.clearInternalStreamTarget(android.media.AudioManager.STREAM_ALARM)
        com.example.audio.NoorAdhanVolumeMonitor.refreshStreamBaseline(context, android.media.AudioManager.STREAM_ALARM)

        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(700, java.util.concurrent.TimeUnit.MILLISECONDS)
        assertEquals(
            "Adhan must NOT self-stop after 350ms when DND/OEM keeps hardware stream volume unchanged",
            0,
            stoppedCount
        )

        com.example.audio.NoorAdhanVolumeMonitor.disarm()
    }

    @Test
    fun rescheduleAll_doesNotSkipPrayerOccurringWithinTenSeconds() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)
        shadowAlarm.scheduledAlarms.clear()

        val prefs = UserPreferences()
        val now = System.currentTimeMillis()
        val tz = java.util.TimeZone.getTimeZone(prefs.timezoneId)
        val cal = java.util.Calendar.getInstance(tz).apply { timeInMillis = now }
        val dateKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            timeZone = tz
        }.format(cal.time)

        val upcomingAsr = now + 10_000L
        val todayOfficial = com.example.domain.model.DailyPrayerSchedule(
            dateKey = dateKey,
            epochDay = now / 86_400_000L,
            fajrMillis = now - 36_000_000L,
            sunriseMillis = now - 30_000_000L,
            dhuhrMillis = now - 10_000_000L,
            asrMillis = upcomingAsr,
            maghribMillis = now + 10_000_000L,
            ishaMillis = now + 15_000_000L
        )
        NoorAlarmScheduler.saveOfficialSchedules(context, prefs, todayOfficial, null)
        NoorAlarmScheduler.rescheduleAll(context, prefs)

        val asrAlarm = shadowAlarm.scheduledAlarms.lastOrNull {
            val saved = Shadows.shadowOf(it.operation).savedIntent
            saved?.getBooleanExtra(NoorAlarmScheduler.EXTRA_IS_EXACT_PRAYER, false) == true &&
                saved.getStringExtra(NoorAlarmScheduler.EXTRA_PRAYER_KEY) == PrayerName.ASR.name
        }
        assertNotNull("Asr alarm must be scheduled", asrAlarm)
        assertTrue(
            "Prayer occurring 10s from now must stay scheduled for today (not skipped 24h to tomorrow)",
            asrAlarm!!.triggerAtTime <= now + 60_000L
        )
    }
}


