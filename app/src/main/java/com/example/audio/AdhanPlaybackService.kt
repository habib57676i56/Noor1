package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.KeyEvent
import androidx.annotation.VisibleForTesting
import androidx.core.app.NotificationCompat
import androidx.core.content.IntentCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerName
import com.example.notifications.NoorAlarmReceiver
import com.example.notifications.NoorNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * Foreground Media Playback Service for reliable prayer-time Adhan playback
 * even when the app is closed, the phone screen is off/locked, or Do Not Disturb is active.
 * Holds a timed PARTIAL_WAKE_LOCK across preference load and MediaPlayer playback,
 * routes audio on AudioAttributes.USAGE_ALARM (DND bypass), guarantees offline fallback,
 * and exposes a 1-tap Stop action.
 */
class AdhanPlaybackService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var adhanPlayer: AdhanAudioPlayer
    private var wakeLock: PowerManager.WakeLock? = null
    private var activePlayJob: Job? = null
    private var safetyStopJob: Job? = null
    private var mediaSession: MediaSession? = null
    private var volumeProvider: VolumeProvider? = null
    @Volatile
    private var activePrayer: PrayerName? = null
    @Volatile
    private var activeIsTestAlarm: Boolean = false
    @Volatile
    private var handedOffToFallback: Boolean = false

    override fun onCreate() {
        super.onCreate()
        activeServiceInstance = this
        adhanPlayer = AdhanAudioPlayer(applicationContext)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acquirePlaybackWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "NOOR:AdhanPlaybackWakeLock"
                ).apply { setReferenceCounted(false) }
            }
            if (wakeLock?.isHeld != true) {
                wakeLock?.acquire(MAX_WAKE_LOCK_MS)
            }
        } catch (_: Exception) {
        }
    }

    private fun releasePlaybackWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    @VisibleForTesting
    internal fun dispatchRemoteVolumeAdjustForTest(direction: Int) {
        volumeProvider?.onAdjustVolume(direction)
    }

    private fun applySessionRouting(@Suppress("UNUSED_PARAMETER") routing: AdhanAudioRouting) {
        val session = mediaSession ?: return
        val remoteProvider = volumeProvider ?: return
        runCatching {
            // Always keep remote VolumeProvider active during live Adhan/reminder playback.
            // Switching to setPlaybackToLocal disables onAdjustVolume interception on mid-range volumes,
            // causing hardware Volume Up/Down presses to fail on locked/screen-off/backgrounded OEM devices.
            session.setPlaybackToRemote(remoteProvider)
            session.setPlaybackState(
                PlaybackState.Builder()
                    .setState(
                        PlaybackState.STATE_PLAYING,
                        0L,
                        1f,
                        android.os.SystemClock.elapsedRealtime()
                    )
                    .setActions(
                        PlaybackState.ACTION_STOP or
                            PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_PLAY_PAUSE
                    )
                    .build()
            )
            session.isActive = true
        }
    }

    private fun armVolumeButtonStopControls(sessionTitle: String = "NOOR Adhan") {
        _isAdhanPlaying.value = true
        QuranAudioService.yieldMediaSessionForAdhan(applicationContext)
        NoorAdhanVolumeMonitor.arm(applicationContext) {
            finishAndStop(markPlayedIfPrayer = true)
        }
        AdhanSilenceControls.start(applicationContext) {
            finishAndStop(markPlayedIfPrayer = true)
        }

        if (mediaSession == null) {
            runCatching {
                val remoteProvider = object : VolumeProvider(
                    VOLUME_CONTROL_ABSOLUTE,
                    100,
                    50
                ) {
                    override fun onAdjustVolume(direction: Int) {
                        if (direction != 0) {
                            Handler(Looper.getMainLooper()).post { finishAndStop(markPlayedIfPrayer = true) }
                        }
                    }

                    override fun onSetVolumeTo(volume: Int) {
                        if (volume != 50) {
                            Handler(Looper.getMainLooper()).post { finishAndStop(markPlayedIfPrayer = true) }
                        }
                    }
                }
                volumeProvider = remoteProvider

                val session = MediaSession(this, "NOORAdhanControlSession").apply {
                    @Suppress("DEPRECATION")
                    setFlags(
                        MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                            MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
                    )
                    setMetadata(
                        MediaMetadata.Builder()
                            .putString(MediaMetadata.METADATA_KEY_TITLE, sessionTitle)
                            .putString(MediaMetadata.METADATA_KEY_ARTIST, "NOOR")
                            .build()
                    )
                    setCallback(object : MediaSession.Callback() {
                        override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                            val keyEvent = IntentCompat.getParcelableExtra(
                                mediaButtonIntent,
                                Intent.EXTRA_KEY_EVENT,
                                KeyEvent::class.java
                            )
                            if (keyEvent != null &&
                                keyEvent.action == KeyEvent.ACTION_DOWN &&
                                keyEvent.repeatCount == 0 &&
                                AdhanLockScreenActivity.isStopKeyCode(keyEvent.keyCode)
                            ) {
                                Handler(Looper.getMainLooper()).post { finishAndStop(markPlayedIfPrayer = true) }
                                return true
                            }
                            return super.onMediaButtonEvent(mediaButtonIntent)
                        }

                        override fun onPause() {
                            val armedAt = NoorAdhanVolumeMonitor.armedElapsedTimestampMs()
                            val elapsedSinceArm = android.os.SystemClock.elapsedRealtime() - armedAt
                            if (armedAt <= 0L || elapsedSinceArm >= 600L) {
                                Handler(Looper.getMainLooper()).post { finishAndStop(markPlayedIfPrayer = true) }
                            }
                        }

                        override fun onStop() {
                            val armedAt = NoorAdhanVolumeMonitor.armedElapsedTimestampMs()
                            val elapsedSinceArm = android.os.SystemClock.elapsedRealtime() - armedAt
                            if (armedAt <= 0L || elapsedSinceArm >= 600L) {
                                Handler(Looper.getMainLooper()).post { finishAndStop(markPlayedIfPrayer = true) }
                            }
                        }
                    })
                    setPlaybackToRemote(remoteProvider)
                    setPlaybackState(
                        PlaybackState.Builder()
                            .setState(
                                PlaybackState.STATE_PLAYING,
                                0L,
                                1f,
                                android.os.SystemClock.elapsedRealtime()
                            )
                            .setActions(
                                PlaybackState.ACTION_STOP or
                                    PlaybackState.ACTION_PAUSE or
                                    PlaybackState.ACTION_PLAY_PAUSE
                            )
                            .build()
                    )
                    isActive = true
                }
                mediaSession = session
            }
        } else {
            runCatching {
                volumeProvider?.let { mediaSession?.setPlaybackToRemote(it) }
                mediaSession?.setMetadata(
                    MediaMetadata.Builder()
                        .putString(MediaMetadata.METADATA_KEY_TITLE, sessionTitle)
                        .putString(MediaMetadata.METADATA_KEY_ARTIST, "NOOR")
                        .build()
                )
                mediaSession?.setPlaybackState(
                    PlaybackState.Builder()
                        .setState(
                            PlaybackState.STATE_PLAYING,
                            0L,
                            1f,
                            android.os.SystemClock.elapsedRealtime()
                        )
                        .setActions(
                            PlaybackState.ACTION_STOP or
                                PlaybackState.ACTION_PAUSE or
                                PlaybackState.ACTION_PLAY_PAUSE
                        )
                        .build()
                )
                mediaSession?.isActive = true
            }
        }
    }

    private fun disarmVolumeButtonStopControls() {
        _isAdhanPlaying.value = false
        AdhanSilenceControls.stop()
        NoorAdhanVolumeMonitor.disarm()
        volumeProvider = null
        mediaSession?.let { session ->
            runCatching {
                session.setPlaybackState(
                    PlaybackState.Builder()
                        .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
                        .build()
                )
                session.isActive = false
                session.release()
            }
            mediaSession = null
        }
    }

    private fun armSafetyAutoStop() {
        safetyStopJob?.cancel()
        safetyStopJob = scope.launch {
            delay(MAX_PLAYBACK_SAFETY_MS)
            finishAndStop(markPlayedIfPrayer = true)
        }
    }

    private fun finishAndStop(markPlayedIfPrayer: Boolean = false) {
        if (markPlayedIfPrayer && !activeIsTestAlarm) {
            activePrayer?.let { prayer ->
                runCatching { AdhanDuplicateGuard.markPlayed(applicationContext, prayer) }
            }
        }
        activePrayer = null
        activeIsTestAlarm = false
        handedOffToFallback = false
        servicePlayGeneration.incrementAndGet()
        activePlayJob?.cancel()
        activePlayJob = null
        safetyStopJob?.cancel()
        safetyStopJob = null
        disarmVolumeButtonStopControls()
        adhanPlayer.stop()
        runCatching {
            (applicationContext as? com.example.NoorApplication)?.adhanAudioPlayer?.stop()
        }
        releasePlaybackWakeLock()
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(NOTIFICATION_ID)
        }
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        runCatching { stopSelf() }
    }

    private fun promoteToForegroundSafely(notification: Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ADHAN -> {
                finishAndStop(markPlayedIfPrayer = true)
                return START_NOT_STICKY
            }
            ACTION_PLAY_ADHAN -> {
                val prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY) ?: PrayerName.FAJR.name
                val prayer = runCatching { PrayerName.valueOf(prayerKey) }.getOrDefault(PrayerName.FAJR)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "حان وقت الأذان · Adhan"
                val body = intent.getStringExtra(EXTRA_BODY) ?: ""
                val isTestAlarm = intent.getBooleanExtra(EXTRA_IS_TEST_ALARM, false)
                val intentVoiceId = intent.getStringExtra(EXTRA_VOICE_ID).orEmpty()
                val intentLocalPath = intent.getStringExtra(EXTRA_CUSTOM_LOCAL_PATH).orEmpty()

                val alreadyPlayingActive = _isAdhanPlaying.value &&
                    (adhanPlayer.isPlayingNow || activePlayJob?.isActive == true)
                if (!isTestAlarm && alreadyPlayingActive &&
                    (activePrayer == prayer ||
                        !AdhanDuplicateGuard.shouldAllowPlayback(applicationContext, prayer, isTestAlarm = false))
                ) {
                    // Never kill an already-playing Adhan if a duplicate alarm intent arrives
                    return START_NOT_STICKY
                }

                handedOffToFallback = false
                activePrayer = prayer
                activeIsTestAlarm = isTestAlarm

                val playGen = servicePlayGeneration.incrementAndGet()
                activePlayJob?.cancel()
                acquirePlaybackWakeLock()
                armVolumeButtonStopControls(sessionTitle = title)

                ensureChannel()
                val notification = buildNotification(title, body, includeFullScreenAlarm = true)
                val inForeground = promoteToForegroundSafely(notification)
                if (!inForeground) {
                    // If OS rejected startForeground(), immediately post loud alarm banner, hand off to app player,
                    // and stopSelf() without disarming NoorAdhanVolumeMonitor for the handed-off fallback player.
                    handedOffToFallback = true
                    _isAdhanPlaying.value = false
                    NoorNotificationHelper.showNotification(
                        context = applicationContext,
                        notificationId = NOTIFICATION_ID,
                        channelId = NoorNotificationHelper.CHANNEL_PRAYER,
                        title = title,
                        body = body,
                        silentBecauseAdhanPlays = false,
                        attachFullScreenAdhan = true
                    )
                    (applicationContext as? com.example.NoorApplication)?.playFallbackAdhan(
                        prayer = prayer,
                        voiceId = intentVoiceId,
                        localPath = intentLocalPath,
                        isTestAlarm = isTestAlarm
                    )
                    releasePlaybackWakeLock()
                    runCatching { stopSelf() }
                    return START_NOT_STICKY
                }

                activePlayJob = scope.launch {
                    try {
                        val prefs = withContext(Dispatchers.IO) {
                            UserPreferencesRepository(applicationContext).getPreferencesOnce()
                        }
                        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                        val isSilentOrVibrate = audioManager != null &&
                            audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL

                        val allowedByDedup = AdhanDuplicateGuard.shouldAllowPlayback(
                            applicationContext,
                            prayer,
                            isTestAlarm = isTestAlarm
                        )
                        if (!allowedByDedup) {
                            if (!adhanPlayer.isPlayingNow) {
                                finishAndStop(markPlayedIfPrayer = false)
                            }
                            return@launch
                        }

                        // By default adhanRespectSilentMode is FALSE so Adhan plays even in Silent / Vibrate / DND.
                        // Respect mute ONLY when the user explicitly opted into adhanRespectSilentMode or notification-only mode.
                        val audioEnabled = isTestAlarm || (prefs.adhanSoundEnabled && !prefs.adhanNotificationOnly)
                        val mutedByPreference = !isTestAlarm && prefs.adhanRespectSilentMode && isSilentOrVibrate

                        if (!audioEnabled || mutedByPreference) {
                            // User chose notification-only or silent mode: post a standard prayer alert before stopping service
                            NoorNotificationHelper.showNotification(
                                context = applicationContext,
                                notificationId = 2000 + prayer.ordinal,
                                channelId = NoorNotificationHelper.CHANNEL_PRAYER,
                                title = title,
                                body = body,
                                silentBecauseAdhanPlays = mutedByPreference
                            )
                            finishAndStop(markPlayedIfPrayer = !isTestAlarm)
                            return@launch
                        }

                        // Resolve the user's chosen voice (live preference first, falling back to Intent extra)
                        val resolvedVoiceId = prefs.adhanConfig.voiceIdForPrayer(prayer)
                            .ifBlank { intentVoiceId }
                            .ifBlank { AdhanCatalog.DEFAULT_VOICE_ID }
                        var voice = withContext(Dispatchers.IO) {
                            AdhanCatalog.resolveVoice(resolvedVoiceId, prefs.customAdhanRecords, applicationContext)
                        }

                        // Guarantee custom imported/cached local file path attached at schedule time is preserved
                        if (voice.localFilePath.isNullOrBlank() &&
                            intentLocalPath.isNotBlank() &&
                            File(intentLocalPath).let { it.exists() && it.length() > 0L }
                        ) {
                            voice = voice.copy(
                                localFilePath = intentLocalPath,
                                isDownloadedOffline = true
                            )
                        }

                        val anyOfflineAdhanPath = withContext(Dispatchers.IO) {
                            AdhanCatalog.findAnyVerifiedOfflineFile(applicationContext)?.absolutePath
                        }

                        val offlineTag = if (voice.isDownloadedOffline) {
                            if (prefs.language == AppLanguage.ARABIC) " (محلي)" else " (Offline)"
                        } else ""
                        val subText = if (prefs.language == AppLanguage.ARABIC) {
                            "${voice.nameAr}$offlineTag${if (body.isNotBlank()) " · $body" else ""}"
                        } else {
                            "${voice.nameEn}$offlineTag${if (body.isNotBlank()) " · $body" else ""}"
                        }
                        runCatching {
                            val updatedNotif = buildNotification(
                                title = title,
                                subtitle = subText,
                                includeFullScreenAlarm = true,
                                onlyAlertOnce = true
                            )
                            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                            nm?.notify(NOTIFICATION_ID, updatedNotif)
                        }

                        if (!isActive || playGen != servicePlayGeneration.get()) return@launch
                        if (!isTestAlarm) {
                            AdhanDuplicateGuard.markPlayed(applicationContext, prayer)
                        }
                        armSafetyAutoStop()
                        armVolumeButtonStopControls(sessionTitle = title)
                        AdhanLockScreenActivity.launchIfScreenOffOrLocked(
                            context = applicationContext,
                            title = title,
                            subtitle = subText
                        )

                        adhanPlayer.playVoice(
                            voice = voice,
                            isAlarmPlayback = true,
                            volume = prefs.adhanVolume,
                            fallbackOfflinePath = anyOfflineAdhanPath,
                            onCompleted = { finishAndStop(markPlayedIfPrayer = false) },
                            onRoutingReady = { routing -> applySessionRouting(routing) }
                        )
                    } catch (_: kotlinx.coroutines.CancellationException) {
                        // Stopped intentionally while resolving audio source
                    } catch (_: Exception) {
                        if (!isActive || playGen != servicePlayGeneration.get()) return@launch
                        // Never silently die when DataStore or notification update fails — still play the scheduled voice!
                        val fallbackVoiceId = intentVoiceId.ifBlank { AdhanCatalog.DEFAULT_VOICE_ID }
                        var fallbackVoice = AdhanCatalog.resolveVoice(fallbackVoiceId, emptyList(), applicationContext)
                        if (fallbackVoice.localFilePath.isNullOrBlank() &&
                            intentLocalPath.isNotBlank() &&
                            File(intentLocalPath).let { it.exists() && it.length() > 0L }
                        ) {
                            fallbackVoice = fallbackVoice.copy(
                                localFilePath = intentLocalPath,
                                isDownloadedOffline = true
                            )
                        }
                        val anyOfflinePath = runCatching {
                            AdhanCatalog.findAnyVerifiedOfflineFile(applicationContext)?.absolutePath
                        }.getOrNull()
                        armSafetyAutoStop()
                        armVolumeButtonStopControls(sessionTitle = title)
                        AdhanLockScreenActivity.launchIfScreenOffOrLocked(
                            context = applicationContext,
                            title = title,
                            subtitle = body
                        )
                        adhanPlayer.playVoice(
                            voice = fallbackVoice,
                            isAlarmPlayback = true,
                            volume = 1.0f,
                            fallbackOfflinePath = anyOfflinePath,
                            onCompleted = { finishAndStop(markPlayedIfPrayer = false) },
                            onRoutingReady = { routing -> applySessionRouting(routing) }
                        )
                    }
                }
            }
            ACTION_PLAY_REMINDER_SOUND -> {
                handedOffToFallback = false
                activePrayer = null
                val voiceId = intent.getStringExtra(EXTRA_VOICE_ID).orEmpty()
                val intentLocalPath = intent.getStringExtra(EXTRA_CUSTOM_LOCAL_PATH).orEmpty()
                val reminderType = intent.getStringExtra(EXTRA_REMINDER_TYPE).orEmpty()
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "تذكير نور · NOOR Reminder"
                val body = intent.getStringExtra(EXTRA_BODY) ?: ""
                val isTestAlarm = intent.getBooleanExtra(EXTRA_IS_TEST_ALARM, false)
                activeIsTestAlarm = isTestAlarm

                val playGen = servicePlayGeneration.incrementAndGet()
                activePlayJob?.cancel()
                acquirePlaybackWakeLock()
                armVolumeButtonStopControls(sessionTitle = title)

                ensureChannel()
                val isWakeupAlarm = reminderType == "sahur" || reminderType == "tahajjud"
                val notification = buildNotification(
                    title = title,
                    subtitle = body,
                    includeFullScreenAlarm = isWakeupAlarm,
                    reminderType = reminderType
                )
                val inForeground = promoteToForegroundSafely(notification)
                if (!inForeground) {
                    NoorNotificationHelper.showNotification(
                        context = applicationContext,
                        notificationId = 2290,
                        channelId = NoorNotificationHelper.CHANNEL_REMINDER,
                        title = title,
                        body = body,
                        silentBecauseAdhanPlays = false,
                        attachFullScreenAdhan = true
                    )
                    disarmVolumeButtonStopControls()
                    releasePlaybackWakeLock()
                    runCatching { stopSelf() }
                    return START_NOT_STICKY
                }

                activePlayJob = scope.launch {
                    try {
                        val prefs = withContext(Dispatchers.IO) {
                            UserPreferencesRepository(applicationContext).getPreferencesOnce()
                        }
                        if (!isActive || playGen != servicePlayGeneration.get()) return@launch
                        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                        val isSilentOrVibrate = audioManager != null &&
                            audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL

                        val canPlayAudio = isTestAlarm || !(prefs.adhanRespectSilentMode && isSilentOrVibrate)
                        if (!canPlayAudio || voiceId == AdhanCatalog.SYSTEM_DEFAULT_ID) {
                            NoorNotificationHelper.showNotification(
                                context = applicationContext,
                                notificationId = 2290,
                                channelId = NoorNotificationHelper.CHANNEL_REMINDER,
                                title = title,
                                body = body,
                                silentBecauseAdhanPlays = false
                            )
                            finishAndStop(markPlayedIfPrayer = false)
                            return@launch
                        }

                        var voice = withContext(Dispatchers.IO) {
                            AdhanCatalog.resolveVoice(voiceId, prefs.customAdhanRecords, applicationContext)
                        }
                        if (voice.localFilePath.isNullOrBlank() &&
                            intentLocalPath.isNotBlank() &&
                            File(intentLocalPath).let { it.exists() && it.length() > 0L }
                        ) {
                            voice = voice.copy(
                                localFilePath = intentLocalPath,
                                isDownloadedOffline = true
                            )
                        }
                        val anyOfflineAdhanPath = withContext(Dispatchers.IO) {
                            AdhanCatalog.findAnyVerifiedOfflineFile(applicationContext)?.absolutePath
                        }
                        if (!isActive || playGen != servicePlayGeneration.get()) return@launch
                        val soundLabel = if (prefs.language == AppLanguage.ARABIC) voice.nameAr else voice.nameEn
                        val subText = if (body.isNotBlank()) "$soundLabel · $body" else soundLabel
                        val isWakeupAlarm = reminderType == "sahur" || reminderType == "tahajjud"
                        runCatching {
                            val updatedNotif = buildNotification(
                                title = title,
                                subtitle = subText,
                                includeFullScreenAlarm = isWakeupAlarm,
                                reminderType = reminderType,
                                onlyAlertOnce = true
                            )
                            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                            nm?.notify(NOTIFICATION_ID, updatedNotif)
                        }

                        armSafetyAutoStop()
                        armVolumeButtonStopControls(sessionTitle = title)
                        if (isWakeupAlarm) {
                            AdhanLockScreenActivity.launchIfScreenOffOrLocked(
                                context = applicationContext,
                                title = title,
                                subtitle = subText,
                                reminderType = reminderType
                            )
                        }
                        adhanPlayer.playVoice(
                            voice = voice,
                            isAlarmPlayback = true,
                            volume = prefs.adhanVolume,
                            fallbackOfflinePath = anyOfflineAdhanPath,
                            onCompleted = { finishAndStop(markPlayedIfPrayer = false) },
                            onRoutingReady = { routing -> applySessionRouting(routing) }
                        )
                    } catch (_: kotlinx.coroutines.CancellationException) {
                        // Stopped intentionally
                    } catch (_: Exception) {
                        if (!isActive || playGen != servicePlayGeneration.get()) return@launch
                        if (voiceId.isBlank() || voiceId == AdhanCatalog.SYSTEM_DEFAULT_ID) {
                            finishAndStop(markPlayedIfPrayer = false)
                            return@launch
                        }
                        var fallbackVoice = AdhanCatalog.resolveVoice(voiceId, emptyList(), applicationContext)
                        if (fallbackVoice.localFilePath.isNullOrBlank() &&
                            intentLocalPath.isNotBlank() &&
                            File(intentLocalPath).let { it.exists() && it.length() > 0L }
                        ) {
                            fallbackVoice = fallbackVoice.copy(localFilePath = intentLocalPath, isDownloadedOffline = true)
                        }
                        val isWakeupAlarm = reminderType == "sahur" || reminderType == "tahajjud"
                        armSafetyAutoStop()
                        armVolumeButtonStopControls(sessionTitle = title)
                        if (isWakeupAlarm) {
                            AdhanLockScreenActivity.launchIfScreenOffOrLocked(
                                context = applicationContext,
                                title = title,
                                subtitle = body,
                                reminderType = reminderType
                            )
                        }
                        adhanPlayer.playVoice(
                            voice = fallbackVoice,
                            isAlarmPlayback = true,
                            volume = 1.0f,
                            fallbackOfflinePath = null,
                            onCompleted = { finishAndStop(markPlayedIfPrayer = false) },
                            onRoutingReady = { routing -> applySessionRouting(routing) }
                        )
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (activeServiceInstance === this) {
            activeServiceInstance = null
        }
        activePlayJob?.cancel()
        safetyStopJob?.cancel()
        if (!handedOffToFallback) {
            disarmVolumeButtonStopControls()
            adhanPlayer.stop()
        } else {
            mediaSession?.let { session ->
                runCatching {
                    session.isActive = false
                    session.release()
                }
                mediaSession = null
            }
            volumeProvider = null
        }
        releasePlaybackWakeLock()
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "NOOR Adhan Playback",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live Adhan audio playback and Stop Adhan controls (bypasses Do Not Disturb)"
                setSound(null, null)
                enableVibration(true)
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        title: String,
        subtitle: String,
        includeFullScreenAlarm: Boolean = true,
        reminderType: String = "",
        onlyAlertOnce: Boolean = false
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SHORTCUT_ROUTE, "prayers")
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            5101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, NoorAlarmReceiver::class.java).apply {
            action = ACTION_STOP_ADHAN
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            this,
            5102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopLabel = when {
            reminderType == "sahur" -> "إيقاف السحور / Stop"
            reminderType.isNotBlank() -> "إيقاف التذكير / Stop"
            else -> "إيقاف الأذان / Stop"
        }

        val fullScreenPendingIntent = if (includeFullScreenAlarm) {
            val lockScreenIntent = AdhanLockScreenActivity.createIntent(
                context = this,
                title = title,
                subtitle = subtitle,
                reminderType = reminderType
            )
            val fsFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            runCatching {
                val balOpts = AdhanLockScreenActivity.createBalActivityOptionsBundle()
                if (balOpts != null) {
                    PendingIntent.getActivity(this, 5103, lockScreenIntent, fsFlags, balOpts)
                } else {
                    PendingIntent.getActivity(this, 5103, lockScreenIntent, fsFlags)
                }
            }.getOrElse {
                PendingIntent.getActivity(this, 5103, lockScreenIntent, fsFlags)
            }
        } else {
            null
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mediaStyle = Notification.MediaStyle()
                .setShowActionsInCompactView(0)
            mediaSession?.sessionToken?.let { mediaStyle.setMediaSession(it) }

            @Suppress("DEPRECATION")
            val platformBuilder = Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setStyle(mediaStyle)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(onlyAlertOnce)
                .setOngoing(true)
                .setContentIntent(contentPendingIntent)
                .addAction(
                    Notification.Action.Builder(
                        android.R.drawable.ic_media_pause,
                        stopLabel,
                        stopPendingIntent
                    ).build()
                )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                platformBuilder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            }
            if (fullScreenPendingIntent != null) {
                platformBuilder.setFullScreenIntent(fullScreenPendingIntent, true)
            }
            return platformBuilder.build()
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setSilent(true)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentPendingIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                stopLabel,
                stopPendingIntent
            )

        if (fullScreenPendingIntent != null) {
            builder.setFullScreenIntent(fullScreenPendingIntent, true)
        }

        return builder.build()
    }

    companion object {
        const val CHANNEL_ID = "noor_adhan_playback"
        const val NOTIFICATION_ID = 4205
        private const val MAX_WAKE_LOCK_MS = 7L * 60L * 1000L
        private const val MAX_PLAYBACK_SAFETY_MS = 6L * 60L * 1000L

        fun canUseFullScreenIntentCompat(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                return runCatching { nm?.canUseFullScreenIntent() == true }.getOrDefault(false)
            }
            return true
        }

        private val _isAdhanPlaying = MutableStateFlow(false)
        val isAdhanPlaying: StateFlow<Boolean> = _isAdhanPlaying.asStateFlow()

        @Volatile
        private var activeServiceInstance: AdhanPlaybackService? = null

        private val servicePlayGeneration = AtomicInteger(0)

        fun isAnyAdhanActive(context: Context): Boolean {
            if (_isAdhanPlaying.value || activeServiceInstance != null) return true
            val appPlayer = (context.applicationContext as? com.example.NoorApplication)?.adhanAudioPlayer
            return appPlayer?.isPlayingNow == true
        }

        const val ACTION_PLAY_ADHAN = "com.example.audio.ACTION_PLAY_ADHAN"
        const val ACTION_PLAY_REMINDER_SOUND = "com.example.audio.ACTION_PLAY_REMINDER_SOUND"
        const val ACTION_STOP_ADHAN = "com.example.audio.ACTION_STOP_ADHAN"
        const val EXTRA_PRAYER_KEY = "extra_prayer_key"
        const val EXTRA_VOICE_ID = "extra_voice_id"
        const val EXTRA_CUSTOM_LOCAL_PATH = "extra_custom_local_path"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_IS_TEST_ALARM = "extra_is_test_alarm"
        const val EXTRA_SHORTCUT_ROUTE = "extra_shortcut_route"
        const val EXTRA_REMINDER_TYPE = "extra_reminder_type"

        fun startAdhan(
            context: Context,
            prayer: PrayerName,
            title: String,
            body: String,
            isTestAlarm: Boolean = false,
            voiceId: String? = null,
            customLocalPath: String? = null
        ): Boolean {
            return try {
                val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                    action = ACTION_PLAY_ADHAN
                    putExtra(EXTRA_PRAYER_KEY, prayer.name)
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_BODY, body)
                    putExtra(EXTRA_IS_TEST_ALARM, isTestAlarm)
                    if (!voiceId.isNullOrBlank()) {
                        putExtra(EXTRA_VOICE_ID, voiceId)
                    }
                    if (!customLocalPath.isNullOrBlank()) {
                        putExtra(EXTRA_CUSTOM_LOCAL_PATH, customLocalPath)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (_: Exception) {
                false
            }
        }

        fun startReminderSound(
            context: Context,
            voiceId: String,
            title: String,
            body: String,
            isTestAlarm: Boolean = false,
            reminderType: String = "",
            customLocalPath: String? = null
        ): Boolean {
            if (voiceId.isBlank() || voiceId == AdhanCatalog.SYSTEM_DEFAULT_ID) return false
            return try {
                val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                    action = ACTION_PLAY_REMINDER_SOUND
                    putExtra(EXTRA_VOICE_ID, voiceId)
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_BODY, body)
                    putExtra(EXTRA_IS_TEST_ALARM, isTestAlarm)
                    if (reminderType.isNotBlank()) {
                        putExtra(EXTRA_REMINDER_TYPE, reminderType)
                    }
                    if (!customLocalPath.isNullOrBlank()) {
                        putExtra(EXTRA_CUSTOM_LOCAL_PATH, customLocalPath)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (_: Exception) {
                false
            }
        }

        fun stopAdhan(context: Context) {
            servicePlayGeneration.incrementAndGet()
            _isAdhanPlaying.value = false
            NoorAdhanVolumeMonitor.disarm()
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
            }
            runCatching {
                (context.applicationContext as? com.example.NoorApplication)?.adhanAudioPlayer?.stop()
            }
            val instance = activeServiceInstance
            if (instance != null) {
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    instance.finishAndStop()
                } else {
                    Handler(Looper.getMainLooper()).post {
                        activeServiceInstance?.finishAndStop()
                    }
                }
                return
            }
            runCatching {
                val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                    action = ACTION_STOP_ADHAN
                }
                context.startService(intent)
            }
        }
    }
}
