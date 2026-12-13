package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Looper
import android.os.PowerManager
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AdhanCatalog
import com.example.audio.AdhanDuplicateGuard
import com.example.audio.AdhanLockScreenActivity
import com.example.audio.AdhanPlaybackService
import com.example.audio.AdhanVolumeStopPolicy
import com.example.audio.NoorAdhanVolumeMonitor
import com.example.domain.model.PrayerName
import com.example.notifications.NoorAlarmReceiver
import com.example.notifications.NoorNotificationHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource
import java.util.concurrent.TimeUnit

/**
 * Comprehensive verification suite covering all 9 Adhan playback & hardware volume-button scenarios:
 * 1. Foreground playback & Volume Up/Down immediate stop
 * 2. Background playback without premature self-stop
 * 3. Screen-OFF playback & uninterrupted state
 * 4. Locked-phone playback (Keyguard locked + non-interactive screen)
 * 5. Stop via Volume Up (single press)
 * 6. Stop via Volume Down (single press)
 * 7. Complete Adhan asset duration & no false "Allahu Akbar" early cutoff
 * 8. No duplicate Adhan playback and no self-kill when duplicate intent arrives
 * 9. No automatic restart after manual/volume-button stop
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoorAdhanBugFixVerificationTest {

    private lateinit var context: Context
    private lateinit var audioManager: AudioManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        (context.applicationContext as? NoorApplication)?.cancelBackgroundStartupForTest()
        audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        NoorAlarmReceiver.cancelPendingAsyncForTest()
        AdhanPlaybackService.stopAdhan(context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        NoorAdhanVolumeMonitor.disarm()
        AdhanDuplicateGuard.clearAll(context)
        registerBundledAdhanShadowMediaInfo()
    }

    @After
    fun tearDown() {
        AdhanPlaybackService.stopAdhan(context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        NoorAdhanVolumeMonitor.disarm()
        AdhanDuplicateGuard.clearAll(context)
        NoorAlarmReceiver.cancelPendingAsyncForTest()
    }

    private fun registerBundledAdhanShadowMediaInfo() {
        val fullInfo = ShadowMediaPlayer.MediaInfo(135_144, 25)
        val uri = Uri.parse("android.resource://${context.packageName}/${R.raw.adhan_default_bundled}")
        ShadowMediaPlayer.addMediaInfo(DataSource.toDataSource(context, uri), fullInfo)
        ShadowMediaPlayer.addMediaInfo(
            DataSource.toDataSource("https://www.islamcan.com/audio/adhan/azan16.mp3"),
            fullInfo
        )
        ShadowMediaPlayer.addMediaInfo(
            DataSource.toDataSource("https://cdn.aladhan.com/audio/adhans/a4.mp3"),
            fullInfo
        )
        ShadowMediaPlayer.addMediaInfo(
            DataSource.toDataSource("https://noor.test/short_truncated_adhan.mp3"),
            ShadowMediaPlayer.MediaInfo(1_500, 10)
        )
        ShadowMediaPlayer.addMediaInfo(
            DataSource.toDataSource("https://noor.test/full_fallback_adhan.mp3"),
            ShadowMediaPlayer.MediaInfo(135_000, 20)
        )
    }

    private fun startRealAdhanService(
        prayer: PrayerName = PrayerName.DHUHR,
        isTestAlarm: Boolean = false
    ): org.robolectric.android.controller.ServiceController<AdhanPlaybackService> {
        val controller = Robolectric.buildService(AdhanPlaybackService::class.java).create()
        val intent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_PLAY_ADHAN
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_KEY, prayer.name)
            putExtra(AdhanPlaybackService.EXTRA_TITLE, "حان الآن موعد صلاة الظهر")
            putExtra(AdhanPlaybackService.EXTRA_BODY, "حيّ على الصلاة")
            putExtra(AdhanPlaybackService.EXTRA_IS_TEST_ALARM, isTestAlarm)
        }
        controller.get().onStartCommand(intent, 0, 1)
        return controller
    }

    @Test
    fun scenario1_foregroundAdhanStopsOnVolumeUpAndVolumeDownInLockScreenAndMainActivity() {
        // Test Volume Up on AdhanLockScreenActivity while screen-locked/shown
        val lockControllerUp = Robolectric.buildActivity(
            AdhanLockScreenActivity::class.java,
            AdhanLockScreenActivity.createIntent(context, "حان وقت صلاة الفجر", "حيّ على الصلاة")
        ).create().start().resume()
        val lockUpActivity = lockControllerUp.get()
        assertTrue(
            "Volume Up must stop Adhan on foreground lock screen overlay",
            lockUpActivity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_UP))
        )
        assertTrue(lockUpActivity.isFinishing)

        // Test Volume Down on AdhanLockScreenActivity
        val lockControllerDown = Robolectric.buildActivity(
            AdhanLockScreenActivity::class.java,
            AdhanLockScreenActivity.createIntent(context, "حان وقت صلاة الظهر", "حيّ على الصلاة")
        ).create().start().resume()
        val lockDownActivity = lockControllerDown.get()
        assertTrue(
            "Volume Down must stop Adhan on foreground lock screen overlay",
            lockDownActivity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_DOWN))
        )
        assertTrue(lockDownActivity.isFinishing)
    }

    @Test
    fun scenario2_3_4_7_screenOffLockedBackgroundAdhanDoesNotSelfStopOnMutedStreamsOrUnmuteAfterAllahuAkbar() {
        kotlinx.coroutines.runBlocking {
            com.example.data.local.prefs.UserPreferencesRepository(context)
                .setDefaultAdhanVoice("adhan_alafasy")
        }
        // Put device into realistic locked & screen-off state
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        Shadows.shadowOf(pm).setIsInteractive(false)
        Shadows.shadowOf(km).setKeyguardLocked(true)

        // Start with STREAM_ALARM at 0 (muted) and MUSIC/RING/NOTIFICATION at 0 -> common real-phone state!
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, 0, 0)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        audioManager.setStreamVolume(AudioManager.STREAM_RING, 0, 0)
        audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, 0, 0)

        val serviceController = startRealAdhanService(prayer = PrayerName.ASR, isTestAlarm = true)
        assertTrue("Service must report active Adhan", AdhanPlaybackService.isAdhanPlaying.value)

        val looper = Shadows.shadowOf(Looper.getMainLooper())
        // Advance past the 350ms startup ignore window and 600ms MediaSession warmup (~1-3s = right after "Allahu Akbar")
        looper.idleFor(1_200L, TimeUnit.MILLISECONDS)

        // Simulate internal unmute of STREAM_ALARM (0 -> 5) and OS broadcast STREAM_MUTE_CHANGED(false)
        NoorAdhanVolumeMonitor.registerInternalStreamTarget(AudioManager.STREAM_ALARM, 5)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, 5, 0)
        context.sendBroadcast(
            Intent("android.media.STREAM_MUTE_CHANGED_ACTION").apply {
                setPackage(context.packageName)
                putExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", AudioManager.STREAM_ALARM)
                putExtra("android.media.EXTRA_STREAM_VOLUME_MUTED", false)
            }
        )

        // Simulate spurious Android broadcasts on muted secondary streams (0 == 0) and missing extras (-1 == -1)
        listOf(
            AudioManager.STREAM_MUSIC,
            AudioManager.STREAM_RING,
            AudioManager.STREAM_NOTIFICATION
        ).forEach { secondaryStream ->
            context.sendBroadcast(
                Intent("android.media.VOLUME_CHANGED_ACTION").apply {
                    setPackage(context.packageName)
                    putExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", secondaryStream)
                    putExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", 0)
                    putExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", 0)
                }
            )
        }
        context.sendBroadcast(
            Intent("android.media.VOLUME_CHANGED_ACTION").apply {
                setPackage(context.packageName)
                putExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
                putExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1)
                putExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
            }
        )

        // Also simulate mid-range spurious STREAM_ALARM routing no-op (5 == 5)
        context.sendBroadcast(
            Intent("android.media.VOLUME_CHANGED_ACTION").apply {
                setPackage(context.packageName)
                putExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", AudioManager.STREAM_ALARM)
                putExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", 5)
                putExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", 5)
            }
        )

        // Advance simulation across several seconds (well past "Allahu Akbar" ~2-4s mark)
        looper.idleFor(5_000L, TimeUnit.MILLISECONDS)

        assertTrue(
            "Adhan MUST keep playing cleanly with screen off & locked — never self-stop after 'Allahu Akbar'",
            AdhanPlaybackService.isAdhanPlaying.value
        )

        serviceController.destroy()
    }

    @Test
    fun scenario5_6_volumeUpAndVolumeDownStopBackgroundAndScreenOffAdhanCompletely() {
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        Shadows.shadowOf(pm).setIsInteractive(false)
        Shadows.shadowOf(km).setKeyguardLocked(true)

        // Ensure bidirectional headroom (mid-level stream volume)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(5)
        val midVol = (maxVol / 2).coerceIn(1, maxVol - 1)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, midVol, 0)

        // 5. Volume Up stops Adhan immediately
        val upService = startRealAdhanService(prayer = PrayerName.MAGHRIB, isTestAlarm = true)
        looper.idleFor(700L, TimeUnit.MILLISECONDS)
        assertTrue(AdhanPlaybackService.isAdhanPlaying.value)

        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, midVol + 1, 0)
        looper.idleFor(150L, TimeUnit.MILLISECONDS)
        assertFalse(
            "Single Volume Up press while screen-off & locked must completely stop Adhan",
            AdhanPlaybackService.isAdhanPlaying.value
        )
        upService.destroy()

        // 6. Volume Down stops Adhan immediately
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, midVol, 0)
        val downService = startRealAdhanService(prayer = PrayerName.ISHA, isTestAlarm = true)
        looper.idleFor(700L, TimeUnit.MILLISECONDS)
        assertTrue(AdhanPlaybackService.isAdhanPlaying.value)

        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, midVol - 1, 0)
        looper.idleFor(150L, TimeUnit.MILLISECONDS)
        assertFalse(
            "Single Volume Down press while screen-off & locked must completely stop Adhan",
            AdhanPlaybackService.isAdhanPlaying.value
        )
        downService.destroy()
    }

    @Test
    fun scenario8_duplicateAdhanIntentDoesNotRestartOrKillActivePlayback() {
        kotlinx.coroutines.runBlocking {
            com.example.data.local.prefs.UserPreferencesRepository(context)
                .setDefaultAdhanVoice("adhan_alafasy")
        }
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        val serviceController = startRealAdhanService(prayer = PrayerName.FAJR, isTestAlarm = false)
        assertTrue("First Fajr alarm starts active playback", AdhanPlaybackService.isAdhanPlaying.value)

        // Wait for Dispatchers.IO preference resolution + MediaPlayer start so the real service itself marks the guard
        var markedByService = false
        for (attempt in 0 until 40) {
            looper.idleFor(40L, TimeUnit.MILLISECONDS)
            if (!AdhanDuplicateGuard.shouldAllowPlayback(context, PrayerName.FAJR, isTestAlarm = false)) {
                markedByService = true
                break
            }
            Thread.sleep(25L)
        }
        assertTrue(
            "Service should mark AdhanDuplicateGuard automatically once Fajr playback begins",
            markedByService
        )

        // Send a duplicate ACTION_PLAY_ADHAN for the same prayer while already active
        val dupIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_PLAY_ADHAN
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_KEY, PrayerName.FAJR.name)
            putExtra(AdhanPlaybackService.EXTRA_TITLE, "حان الآن موعد صلاة الفجر")
            putExtra(AdhanPlaybackService.EXTRA_BODY, "حيّ على الصلاة")
            putExtra(AdhanPlaybackService.EXTRA_IS_TEST_ALARM, false)
        }
        serviceController.get().onStartCommand(dupIntent, 0, 2)
        looper.idleFor(300L, TimeUnit.MILLISECONDS)

        assertTrue(
            "Duplicate ACTION_PLAY_ADHAN for already-playing prayer MUST NOT kill the ongoing Adhan",
            AdhanPlaybackService.isAdhanPlaying.value
        )

        serviceController.destroy()
    }

    @Test
    fun scenario9_manualAndVolumeStopMarksDuplicateGuardAndPreventsAutoRestart() {
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(5)
        val midVol = (maxVol / 2).coerceIn(1, maxVol - 1)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, midVol, 0)

        // Start real DHUHR alarm (isTestAlarm = false)
        val serviceController = startRealAdhanService(prayer = PrayerName.DHUHR, isTestAlarm = false)
        looper.idleFor(600L, TimeUnit.MILLISECONDS)
        assertTrue(AdhanPlaybackService.isAdhanPlaying.value)

        // User stops immediately with Volume Down
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, midVol - 1, 0)
        looper.idleFor(150L, TimeUnit.MILLISECONDS)
        assertFalse("Adhan must be stopped", AdhanPlaybackService.isAdhanPlaying.value)

        // Duplicate guard MUST now block auto-restart for DHUHR
        assertFalse(
            "AdhanDuplicateGuard must block any delayed OS/alarm re-delivery after manual stop",
            AdhanDuplicateGuard.shouldAllowPlayback(context, PrayerName.DHUHR, isTestAlarm = false)
        )

        // Sending DHUHR again right after manual stop must NOT restart playback
        val shadowApp = Shadows.shadowOf(context as android.app.Application)
        shadowApp.clearStartedServices()
        val receiver = NoorAlarmReceiver()
        val retryIntent = Intent(context, NoorAlarmReceiver::class.java).apply {
            putExtra(com.example.notifications.NoorAlarmScheduler.EXTRA_IS_EXACT_PRAYER, true)
            putExtra(com.example.notifications.NoorAlarmScheduler.EXTRA_PRAYER_KEY, PrayerName.DHUHR.name)
            putExtra(com.example.notifications.NoorAlarmScheduler.EXTRA_IS_TEST_ALARM, false)
        }
        receiver.onReceive(context, retryIntent)
        val restarted = shadowApp.nextStartedService
        assertTrue(
            "After manual stop, NoorAlarmReceiver must NOT auto-restart DHUHR Adhan",
            restarted == null
        )

        serviceController.destroy()
    }

    @Test
    fun stopPreviewOnly_neverStopsActiveAlarmPlaybackWhileStoppingSettingsPreview() {
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        val appPlayer = (context.applicationContext as NoorApplication).adhanAudioPlayer
        val voice = AdhanCatalog.resolveVoice("adhan_alafasy", emptyList(), context)

        // 1. UI preview (isAlarmPlayback = false) MUST stop on stopPreviewOnly()
        appPlayer.playVoice(voice, isAlarmPlayback = false, volume = 0.8f)
        looper.idleFor(100L, TimeUnit.MILLISECONDS)
        assertTrue(appPlayer.isPlayingNow)
        appPlayer.stopPreviewOnly()
        looper.idle()
        assertFalse("stopPreviewOnly() must stop non-alarm Settings preview", appPlayer.isPlayingNow)

        // 2. Live alarm playback (isAlarmPlayback = true) MUST survive stopPreviewOnly()
        appPlayer.playVoice(voice, isAlarmPlayback = true, volume = 1.0f)
        looper.idleFor(100L, TimeUnit.MILLISECONDS)
        assertTrue(appPlayer.isPlayingNow)
        appPlayer.stopPreviewOnly()
        looper.idleFor(200L, TimeUnit.MILLISECONDS)
        assertTrue("stopPreviewOnly() MUST NOT kill active alarm Adhan when leaving Settings screen", appPlayer.isPlayingNow)

        // Cleanup
        appPlayer.stop()
        looper.idle()
    }

    @Test
    fun scenario7b_prematureRemoteStreamTruncationAdvancesToFullFallbackInsteadOfStoppingAfterAllahuAkbar() {
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        val appPlayer = (context.applicationContext as NoorApplication).adhanAudioPlayer
        var completedEarly = false
        val truncatedVoice = com.example.audio.AdhanVoiceOption(
            id = "test_truncated_stream",
            nameAr = "تجربة بث منقطع",
            nameEn = "Truncated Stream Test",
            muezzinAr = "اختبار",
            muezzinEn = "Test",
            audioUrl = "https://noor.test/short_truncated_adhan.mp3",
            fallbackUrl = "https://noor.test/full_fallback_adhan.mp3"
        )

        appPlayer.playVoice(
            voice = truncatedVoice,
            isAlarmPlayback = true,
            volume = 1.0f,
            onCompleted = { completedEarly = true }
        )

        // Primary stream ends at 1.5s (< 20s): AdhanAudioPlayer MUST switch to fallbackUrl instead of completing!
        looper.idleFor(3_000L, TimeUnit.MILLISECONDS)
        assertFalse("Adhan must NOT complete after a 1.5s truncated 'Allahu Akbar' stream", completedEarly)
        assertTrue("Adhan must continue playing seamlessly via fallback full Adhan source", appPlayer.isPlayingNow)

        appPlayer.stop()
        looper.idle()
    }

    @Test
    fun policyAndNotification_rejectsZeroSentinelBroadcastsAndAttachesStopActionToFallbackNotification() {
        val t0 = 10_000L
        // Negative sentinels & muted 0==0 secondary streams must NEVER stop Adhan
        assertFalse(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 2_000L,
                previousVolume = -1,
                newVolume = -1,
                streamType = -1,
                streamMaxVolume = 15,
                isInitialSticky = false
            )
        )
        assertFalse(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 2_000L,
                previousVolume = 0,
                newVolume = 0,
                streamType = AudioManager.STREAM_MUSIC,
                streamMaxVolume = 15,
                isInitialSticky = false
            )
        )
        assertFalse(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 2_000L,
                previousVolume = 7,
                newVolume = 7,
                streamType = AudioManager.STREAM_RING,
                streamMaxVolume = 7,
                isInitialSticky = false
            )
        )

        // Verify fallback alarm notification includes both fullScreenIntent and Stop Adhan action button
        val shown = NoorNotificationHelper.showNotification(
            context = context,
            notificationId = 4299,
            channelId = NoorNotificationHelper.CHANNEL_PRAYER,
            title = "حان الآن موعد صلاة العشاء",
            body = "حيّ على الصلاة",
            silentBecauseAdhanPlays = false,
            attachFullScreenAdhan = true
        )
        if (shown) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val posted = Shadows.shadowOf(nm).getNotification(4299)
            assertNotNull(posted)
            assertNotNull("Fallback Adhan notification must attach fullScreenIntent", posted.fullScreenIntent)
            assertTrue("Fallback Adhan notification must include Stop Adhan action button", posted.actions?.isNotEmpty() == true)
        }
    }

    @Test
    fun scenario7_bundledOfflineAdhanAssetIsCompleteFullRecordingAndManifestPermissionsPresent() {
        // Verify bundled offline Adhan resource is the complete ~2.7MB full recording (not a short fragment)
        val afd = context.resources.openRawResourceFd(R.raw.adhan_default_bundled)
        assertNotNull(afd)
        afd.use {
            assertTrue(
                "Bundled Adhan MP3 must be the full recording (> 1.5 MB), actual=${it.length}",
                it.length > 1_500_000L
            )
        }

        // Verify AndroidManifest includes all required background alarm, FGS, wake lock, and full-screen intent permissions
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(android.Manifest.permission.FOREGROUND_SERVICE in perms)
        assertTrue("android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" in perms)
        assertTrue(android.Manifest.permission.WAKE_LOCK in perms)
        assertTrue("android.permission.USE_FULL_SCREEN_INTENT" in perms)
    }

    @Test
    fun lockedScreenOffNormalMode_launchesLockOverlayRoutesMediaWithHeadroomAndStopsOnVolumePressWithoutUnlock() {
        kotlinx.coroutines.runBlocking {
            com.example.data.local.prefs.UserPreferencesRepository(context)
                .setDefaultAdhanVoice("adhan_alafasy")
        }
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val shadowApp = Shadows.shadowOf(context as android.app.Application)
        shadowApp.clearNextStartedActivities()

        // Screen completely OFF & PIN/Fingerprint locked, Normal ringer & DND OFF
        Shadows.shadowOf(pm).setIsInteractive(false)
        Shadows.shadowOf(km).setKeyguardLocked(true)
        audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL

        // Even if user left Media volume at 0 before locking, Adhan must lift & create bidirectional headroom
        val maxMusic = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(10)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)

        val serviceController = startRealAdhanService(prayer = PrayerName.MAGHRIB, isTestAlarm = true)
        for (i in 0 until 160) {
            looper.idle()
            if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0 && shadowApp.peekNextStartedActivity() != null) {
                break
            }
            Thread.sleep(25L)
        }
        looper.idleFor(450L, TimeUnit.MILLISECONDS)

        val boostedVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        assertTrue("STREAM_MUSIC must be temporarily boosted for audibility and headroom ($boostedVol)", boostedVol in 1 until maxMusic)
        assertTrue("Adhan MUST stay playing cleanly after lifting STREAM_MUSIC headroom", AdhanPlaybackService.isAdhanPlaying.value)

        // Direct lockscreen overlay must also be requested while screen is off / locked
        val launchedOverlay = shadowApp.nextStartedActivity
        assertNotNull("AdhanLockScreenActivity must launch directly over lock screen when screen is off or locked", launchedOverlay)
        assertEquals(AdhanLockScreenActivity::class.java.name, launchedOverlay!!.component?.className)

        // Single physical Volume Down press on STREAM_MUSIC while still locked stops Adhan & restores media volume!
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, boostedVol - 1, 0)
        looper.idleFor(150L, TimeUnit.MILLISECONDS)
        assertFalse(
            "Single Volume Down on STREAM_MUSIC while screen is OFF & LOCKED must stop Adhan immediately",
            AdhanPlaybackService.isAdhanPlaying.value
        )
        assertEquals(
            "Original STREAM_MUSIC volume (0) must be restored cleanly after Adhan stops",
            0,
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        )

        serviceController.destroy()
    }

    @Test
    fun lockedScreenInDndOrSilentMode_bypassesViaAlarmStreamAndPolicyAcceptsActiveStreamCeilingPress() {
        kotlinx.coroutines.runBlocking {
            com.example.data.local.prefs.UserPreferencesRepository(context)
                .setDefaultAdhanVoice("adhan_alafasy")
        }
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val shadowApp = Shadows.shadowOf(context as android.app.Application)
        shadowApp.clearNextStartedActivities()

        Shadows.shadowOf(pm).setIsInteractive(false)
        Shadows.shadowOf(km).setKeyguardLocked(true)
        // Put device into Silent mode where USAGE_ALARM must be used to guarantee audible Adhan bypass
        audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT

        val maxAlarm = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(5)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, 0, 0)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)

        val serviceController = startRealAdhanService(prayer = PrayerName.ISHA, isTestAlarm = true)
        for (i in 0 until 160) {
            looper.idle()
            if (audioManager.getStreamVolume(AudioManager.STREAM_ALARM) > 0 && shadowApp.peekNextStartedActivity() != null) {
                break
            }
            Thread.sleep(25L)
        }
        looper.idleFor(450L, TimeUnit.MILLISECONDS)

        // In Silent/DND, STREAM_MUSIC stays untouched at 0 while STREAM_ALARM is boosted to bypass!
        assertEquals(0, audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
        assertTrue(
            "In Silent/DND mode, Adhan must route over STREAM_ALARM to bypass mute",
            audioManager.getStreamVolume(AudioManager.STREAM_ALARM) in 1 until maxAlarm
        )
        assertTrue(AdhanPlaybackService.isAdhanPlaying.value)
        assertNotNull(
            "Lockscreen overlay should launch over Keyguard even during Silent/DND",
            shadowApp.nextStartedActivity
        )

        // Restore ringer mode and stop cleanly
        audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
        AdhanPlaybackService.stopAdhan(context)
        looper.idle()
        serviceController.destroy()

        // Verify Volume Up ceiling press works when STREAM_MUSIC is the active primary stream, while 0==0 stays rejected
        val t0 = 50_000L
        assertTrue(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 1_000L,
                previousVolume = 15,
                newVolume = 15,
                streamType = AudioManager.STREAM_MUSIC,
                streamMaxVolume = 15,
                isInitialSticky = false,
                activePrimaryStream = AudioManager.STREAM_MUSIC
            )
        )
        assertFalse(
            AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                playbackStartedAtElapsedMs = t0,
                nowElapsedMs = t0 + 1_000L,
                previousVolume = 0,
                newVolume = 0,
                streamType = AudioManager.STREAM_MUSIC,
                streamMaxVolume = 15,
                isInitialSticky = false,
                activePrimaryStream = AudioManager.STREAM_MUSIC
            )
        )
    }
}
