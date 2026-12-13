package com.example.audio

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

data class AdhanAudioRouting(
    val usage: Int,
    val streamType: Int,
    val hasBidirectionalHeadroom: Boolean
)

/**
 * Dedicated Adhan Audio Player supporting:
 * - Instant preview in Adhan Settings
 * - Full Adhan playback from background prayer alarm service (with CPU WakeLock + DND bypass via USAGE_ALARM)
 * - Main-Looper thread safety so MediaPlayer callbacks always fire reliably even when triggered from background threads
 * - 6-second remote prepare watchdog so Doze/offline stalls immediately cascade to verified offline Adhan or device alarm
 * - Reliable local custom/offline file descriptor playback
 * - Proper Android AudioFocus management without letting notification chimes abort live Adhan
 */
class AdhanAudioPlayer(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var isCurrentPlaybackAlarm: Boolean = false
    private var activePlaybackUsage: Int = AudioAttributes.USAGE_ALARM
    private var activeStreamType: Int = AudioManager.STREAM_ALARM
    @Volatile
    private var alarmStartedAtElapsedMs: Long = 0L
    private var savedStreamAdjustment: Pair<Int, Int>? = null
    private var prepareTimeoutRunnable: Runnable? = null
    private var fallbackAutoStopRunnable: Runnable? = null
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val playbackGeneration = AtomicInteger(0)
    private val activePlaybackRequested = AtomicBoolean(false)

    private val _playingVoiceId = MutableStateFlow<String?>(null)
    val playingVoiceId: StateFlow<String?> = _playingVoiceId.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    val isPlayingNow: Boolean
        get() = activePlaybackRequested.get() || _playingVoiceId.value != null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (isCurrentPlaybackAlarm) {
            // During live prayer Adhan, ignore transient notification dips and initial routing transitions;
            // stop only on active calls/ringtone or genuine permanent takeover after warmup.
            if (change == AudioManager.AUDIOFOCUS_LOSS) {
                val mode = audioManager?.mode ?: AudioManager.MODE_NORMAL
                val inCallOrRing = mode == AudioManager.MODE_IN_CALL ||
                    mode == AudioManager.MODE_IN_COMMUNICATION ||
                    mode == AudioManager.MODE_RINGTONE
                val pastWarmup = SystemClock.elapsedRealtime() - alarmStartedAtElapsedMs >= 1_500L
                if (inCallOrRing || pastWarmup) {
                    stop()
                }
            }
        } else if (change == AudioManager.AUDIOFOCUS_LOSS ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            stop()
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    fun playVoice(
        voice: AdhanVoiceOption,
        isAlarmPlayback: Boolean = false,
        volume: Float = 1.0f,
        fallbackOfflinePath: String? = null,
        onStarted: (() -> Unit)? = null,
        onCompleted: (() -> Unit)? = null,
        onFallbackNotice: ((String) -> Unit)? = null,
        onRoutingReady: ((AdhanAudioRouting) -> Unit)? = null
    ) {
        if (!isAlarmPlayback && activePlaybackRequested.get() && _playingVoiceId.value == voice.id) {
            stop()
            return
        }
        val requestGen = playbackGeneration.incrementAndGet()
        activePlaybackRequested.set(true)
        _playingVoiceId.value = voice.id
        runOnMain {
            if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) {
                return@runOnMain
            }
            playVoiceOnMain(
                requestGen = requestGen,
                voice = voice,
                isAlarmPlayback = isAlarmPlayback,
                volume = volume,
                fallbackOfflinePath = fallbackOfflinePath,
                onStarted = onStarted,
                onCompleted = onCompleted,
                onFallbackNotice = onFallbackNotice,
                onRoutingReady = onRoutingReady
            )
        }
    }

    private fun playVoiceOnMain(
        requestGen: Int,
        voice: AdhanVoiceOption,
        isAlarmPlayback: Boolean,
        volume: Float,
        fallbackOfflinePath: String?,
        onStarted: (() -> Unit)?,
        onCompleted: (() -> Unit)?,
        onFallbackNotice: ((String) -> Unit)?,
        onRoutingReady: ((AdhanAudioRouting) -> Unit)?
    ) {
        if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) {
            return
        }
        stopOnMain(clearPlaybackState = false)
        _playingVoiceId.value = voice.id

        isCurrentPlaybackAlarm = isAlarmPlayback
        val clampedVol = volume.coerceIn(0.05f, 1.0f)

        if (isAlarmPlayback) {
            alarmStartedAtElapsedMs = SystemClock.elapsedRealtime()
            NoorAdhanVolumeMonitor.arm(appContext) {
                AdhanPlaybackService.stopAdhan(appContext)
            }
            val routing = resolveAlarmRouting(clampedVol)
            activePlaybackUsage = routing.usage
            activeStreamType = routing.streamType
            NoorAdhanVolumeMonitor.setActivePrimaryStream(routing.streamType)
            onRoutingReady?.invoke(routing)
        } else {
            activePlaybackUsage = AudioAttributes.USAGE_MEDIA
            activeStreamType = AudioManager.STREAM_MUSIC
            onRoutingReady?.invoke(
                AdhanAudioRouting(
                    usage = AudioAttributes.USAGE_MEDIA,
                    streamType = AudioManager.STREAM_MUSIC,
                    hasBidirectionalHeadroom = false
                )
            )
        }

        if (voice.isSystemDefault) {
            playSystemFallback(requestGen, voice.id, isAlarmPlayback, clampedVol, onStarted, onCompleted)
            return
        }

        if (voice.rawResId != 0) {
            startRawResourcePlayback(
                requestGen = requestGen,
                voiceId = voice.id,
                rawResId = voice.rawResId,
                isAlarmPlayback = isAlarmPlayback,
                volume = clampedVol,
                onStarted = onStarted,
                onCompleted = onCompleted
            )
            return
        }

        val localPath = voice.localFilePath
        val verifiedLocal = localPath?.takeIf { File(it).exists() && File(it).length() > 0L }
        val verifiedFallbackLocal = fallbackOfflinePath
            ?.takeIf { it != verifiedLocal && File(it).exists() && File(it).length() > 0L }

        val source: String? = when {
            verifiedLocal != null -> verifiedLocal
            voice.audioUrl.isNotBlank() -> voice.audioUrl
            voice.fallbackUrl.isNotBlank() -> voice.fallbackUrl
            verifiedFallbackLocal != null -> verifiedFallbackLocal
            else -> null
        }

        if (source == null) {
            startRawResourcePlayback(
                requestGen = requestGen,
                voiceId = voice.id,
                rawResId = R.raw.adhan_default_bundled,
                isAlarmPlayback = isAlarmPlayback,
                volume = clampedVol,
                onStarted = onStarted,
                onCompleted = onCompleted
            )
            return
        }

        val isLocal = (source == verifiedLocal || source == verifiedFallbackLocal)
        val secondaryUrl = when {
            verifiedLocal == null && source == voice.audioUrl -> voice.fallbackUrl
            else -> ""
        }

        startMediaSource(
            requestGen = requestGen,
            voice = voice,
            source = source,
            secondaryUrl = secondaryUrl,
            fallbackOfflinePath = if (source == verifiedFallbackLocal) null else verifiedFallbackLocal,
            isLocal = isLocal,
            isAlarmPlayback = isAlarmPlayback,
            volume = clampedVol,
            onStarted = onStarted,
            onCompleted = onCompleted,
            onFallbackNotice = onFallbackNotice
        )
    }

    private fun startRawResourcePlayback(
        requestGen: Int,
        voiceId: String,
        rawResId: Int,
        isAlarmPlayback: Boolean,
        volume: Float,
        repeatRemaining: Int = if (isAlarmPlayback && voiceId.startsWith("sahur_")) 2 else 0,
        onStarted: (() -> Unit)?,
        onCompleted: (() -> Unit)?
    ) {
        if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) return
        cancelWatchdogs()
        releaseMediaPlayerOnly()
        requestFocus(isAlarmPlayback)
        _playingVoiceId.value = voiceId
        _isBuffering.value = false
        try {
            val usage = if (isAlarmPlayback) activePlaybackUsage else AudioAttributes.USAGE_MEDIA
            val mp = MediaPlayer().apply {
                if (isAlarmPlayback) {
                    runCatching { setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK) }
                }
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(usage)
                        .build()
                )
                val afd = runCatching { appContext.resources.openRawResourceFd(rawResId) }.getOrNull()
                if (afd != null) {
                    afd.use {
                        setDataSource(it.fileDescriptor, it.startOffset, it.length)
                    }
                } else {
                    val uri = Uri.parse("android.resource://${appContext.packageName}/$rawResId")
                    setDataSource(appContext, uri)
                }
                setOnPreparedListener { player ->
                    if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get() || mediaPlayer !== player) {
                        safelyDisposeDetachedPlayer(player)
                        return@setOnPreparedListener
                    }
                    player.setVolume(volume, volume)
                    player.start()
                    onStarted?.invoke()
                }
                setOnCompletionListener { player ->
                    if (requestGen != playbackGeneration.get() ||
                        !activePlaybackRequested.get() ||
                        mediaPlayer !== player
                    ) {
                        return@setOnCompletionListener
                    }
                    if (repeatRemaining > 0) {
                        startRawResourcePlayback(
                            requestGen = requestGen,
                            voiceId = voiceId,
                            rawResId = rawResId,
                            isAlarmPlayback = isAlarmPlayback,
                            volume = volume,
                            repeatRemaining = repeatRemaining - 1,
                            onStarted = null,
                            onCompleted = onCompleted
                        )
                    } else {
                        cancelWatchdogs()
                        stopOnMain(clearPlaybackState = true)
                        onCompleted?.invoke()
                    }
                }
                setOnErrorListener { player, _, _ ->
                    if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) {
                        safelyDisposeDetachedPlayer(player)
                        return@setOnErrorListener true
                    }
                    cancelWatchdogs()
                    playSystemFallback(requestGen, voiceId, isAlarmPlayback, volume, onStarted, onCompleted)
                    true
                }
                prepareAsync()
            }
            if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) {
                safelyDisposeDetachedPlayer(mp)
                return
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            if (requestGen == playbackGeneration.get() && activePlaybackRequested.get()) {
                playSystemFallback(requestGen, voiceId, isAlarmPlayback, volume, onStarted, onCompleted)
            }
        }
    }

    private fun cancelWatchdogs() {
        prepareTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        prepareTimeoutRunnable = null
        fallbackAutoStopRunnable?.let { mainHandler.removeCallbacks(it) }
        fallbackAutoStopRunnable = null
    }

    private fun advanceAfterFailure(
        requestGen: Int,
        voice: AdhanVoiceOption,
        secondaryUrl: String,
        fallbackOfflinePath: String?,
        isLocal: Boolean,
        isAlarmPlayback: Boolean,
        volume: Float,
        onStarted: (() -> Unit)?,
        onCompleted: (() -> Unit)?,
        onFallbackNotice: ((String) -> Unit)?
    ) {
        if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) return
        when {
            secondaryUrl.isNotBlank() -> {
                startMediaSource(
                    requestGen = requestGen,
                    voice = voice,
                    source = secondaryUrl,
                    secondaryUrl = "",
                    fallbackOfflinePath = fallbackOfflinePath,
                    isLocal = false,
                    isAlarmPlayback = isAlarmPlayback,
                    volume = volume,
                    onStarted = onStarted,
                    onCompleted = onCompleted,
                    onFallbackNotice = onFallbackNotice
                )
            }
            isLocal && voice.audioUrl.isNotBlank() -> {
                startMediaSource(
                    requestGen = requestGen,
                    voice = voice,
                    source = voice.audioUrl,
                    secondaryUrl = voice.fallbackUrl,
                    fallbackOfflinePath = fallbackOfflinePath,
                    isLocal = false,
                    isAlarmPlayback = isAlarmPlayback,
                    volume = volume,
                    onStarted = onStarted,
                    onCompleted = onCompleted,
                    onFallbackNotice = onFallbackNotice
                )
            }
            !fallbackOfflinePath.isNullOrBlank() && File(fallbackOfflinePath).let { it.exists() && it.length() > 0L } -> {
                startMediaSource(
                    requestGen = requestGen,
                    voice = voice,
                    source = fallbackOfflinePath,
                    secondaryUrl = "",
                    fallbackOfflinePath = null,
                    isLocal = true,
                    isAlarmPlayback = isAlarmPlayback,
                    volume = volume,
                    onStarted = onStarted,
                    onCompleted = onCompleted,
                    onFallbackNotice = onFallbackNotice
                )
            }
            else -> {
                startRawResourcePlayback(
                    requestGen = requestGen,
                    voiceId = voice.id,
                    rawResId = R.raw.adhan_default_bundled,
                    isAlarmPlayback = isAlarmPlayback,
                    volume = volume,
                    onStarted = onStarted,
                    onCompleted = onCompleted
                )
            }
        }
    }

    private fun startMediaSource(
        requestGen: Int,
        voice: AdhanVoiceOption,
        source: String,
        secondaryUrl: String,
        fallbackOfflinePath: String?,
        isLocal: Boolean,
        isAlarmPlayback: Boolean,
        volume: Float,
        onStarted: (() -> Unit)?,
        onCompleted: (() -> Unit)?,
        onFallbackNotice: ((String) -> Unit)?
    ) {
        if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) return
        cancelWatchdogs()
        releaseMediaPlayerOnly()
        requestFocus(isAlarmPlayback)
        _playingVoiceId.value = voice.id
        _isBuffering.value = !isLocal

        try {
            val usage = if (isAlarmPlayback) activePlaybackUsage else AudioAttributes.USAGE_MEDIA
            var handledFailure = false
            var playbackStartedAtElapsedMs = 0L
            val mp = MediaPlayer().apply {
                if (isAlarmPlayback) {
                    runCatching { setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK) }
                }
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(usage)
                        .build()
                )
                if (isLocal) {
                    val file = File(source)
                    val setViaFd = runCatching {
                        FileInputStream(file).use { fis ->
                            setDataSource(fis.fd, 0L, file.length())
                        }
                    }.isSuccess
                    if (!setViaFd) {
                        setDataSource(file.absolutePath)
                    }
                } else {
                    setDataSource(source)
                }
                setOnPreparedListener { player ->
                    if (handledFailure || requestGen != playbackGeneration.get() || !activePlaybackRequested.get() || mediaPlayer !== player) {
                        safelyDisposeDetachedPlayer(player)
                        return@setOnPreparedListener
                    }
                    cancelWatchdogs()
                    _isBuffering.value = false
                    player.setVolume(volume, volume)
                    playbackStartedAtElapsedMs = SystemClock.elapsedRealtime()
                    player.start()
                    onStarted?.invoke()
                }
                setOnCompletionListener { player ->
                    if (handledFailure ||
                        requestGen != playbackGeneration.get() ||
                        !activePlaybackRequested.get() ||
                        mediaPlayer !== player
                    ) {
                        return@setOnCompletionListener
                    }
                    // Guard against remote HTTPS Adhan streams truncating right after "Allahu Akbar" (< 20s)
                    // on TCP drop/Doze socket close: automatically fall back to verified offline Adhan.
                    val playedMs = if (playbackStartedAtElapsedMs > 0L) {
                        SystemClock.elapsedRealtime() - playbackStartedAtElapsedMs
                    } else {
                        0L
                    }
                    if (!isLocal && isAlarmPlayback && playedMs < MIN_FULL_ADHAN_DURATION_MS) {
                        handledFailure = true
                        cancelWatchdogs()
                        advanceAfterFailure(
                            requestGen = requestGen,
                            voice = voice,
                            secondaryUrl = secondaryUrl,
                            fallbackOfflinePath = fallbackOfflinePath,
                            isLocal = false,
                            isAlarmPlayback = true,
                            volume = volume,
                            onStarted = onStarted,
                            onCompleted = onCompleted,
                            onFallbackNotice = onFallbackNotice
                        )
                        return@setOnCompletionListener
                    }
                    cancelWatchdogs()
                    stopOnMain(clearPlaybackState = true)
                    onCompleted?.invoke()
                }
                setOnErrorListener { player, _, _ ->
                    if (handledFailure || requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) {
                        safelyDisposeDetachedPlayer(player)
                        return@setOnErrorListener true
                    }
                    handledFailure = true
                    cancelWatchdogs()
                    advanceAfterFailure(
                        requestGen = requestGen,
                        voice = voice,
                        secondaryUrl = secondaryUrl,
                        fallbackOfflinePath = fallbackOfflinePath,
                        isLocal = isLocal,
                        isAlarmPlayback = isAlarmPlayback,
                        volume = volume,
                        onStarted = onStarted,
                        onCompleted = onCompleted,
                        onFallbackNotice = onFallbackNotice
                    )
                    true
                }
                prepareAsync()
            }
            if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) {
                safelyDisposeDetachedPlayer(mp)
                return
            }
            mediaPlayer = mp

            // Watchdog for remote URLs: if Doze or captive Wi-Fi stalls prepareAsync() beyond 6 seconds,
            // immediately advance to fallback mirror / verified offline Adhan / system alarm tone.
            if (!isLocal) {
                val timeoutMs = if (isAlarmPlayback) REMOTE_ALARM_PREPARE_TIMEOUT_MS else REMOTE_PREVIEW_PREPARE_TIMEOUT_MS
                val watchdog = Runnable {
                    if (mediaPlayer === mp && !handledFailure && requestGen == playbackGeneration.get() && activePlaybackRequested.get()) {
                        handledFailure = true
                        advanceAfterFailure(
                            requestGen = requestGen,
                            voice = voice,
                            secondaryUrl = secondaryUrl,
                            fallbackOfflinePath = fallbackOfflinePath,
                            isLocal = false,
                            isAlarmPlayback = isAlarmPlayback,
                            volume = volume,
                            onStarted = onStarted,
                            onCompleted = onCompleted,
                            onFallbackNotice = onFallbackNotice
                        )
                    }
                }
                prepareTimeoutRunnable = watchdog
                mainHandler.postDelayed(watchdog, timeoutMs)
            }
        } catch (_: Exception) {
            if (requestGen == playbackGeneration.get() && activePlaybackRequested.get()) {
                advanceAfterFailure(
                    requestGen = requestGen,
                    voice = voice,
                    secondaryUrl = secondaryUrl,
                    fallbackOfflinePath = fallbackOfflinePath,
                    isLocal = isLocal,
                    isAlarmPlayback = isAlarmPlayback,
                    volume = volume,
                    onStarted = onStarted,
                    onCompleted = onCompleted,
                    onFallbackNotice = onFallbackNotice
                )
            }
        }
    }

    private fun playSystemFallback(
        requestGen: Int,
        voiceId: String,
        isAlarmPlayback: Boolean,
        volume: Float = 1.0f,
        onStarted: (() -> Unit)?,
        onCompleted: (() -> Unit)?
    ) {
        if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) return
        cancelWatchdogs()
        releaseMediaPlayerOnly()
        requestFocus(isAlarmPlayback)
        _playingVoiceId.value = voiceId
        _isBuffering.value = false
        try {
            val uri = if (isAlarmPlayback) {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            }
            if (uri == null) {
                stopOnMain(clearPlaybackState = true)
                onCompleted?.invoke()
                return
            }
            val mp = MediaPlayer().apply {
                if (isAlarmPlayback) {
                    runCatching { setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK) }
                }
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(
                            if (isAlarmPlayback && activePlaybackUsage == AudioAttributes.USAGE_MEDIA) {
                                AudioAttributes.CONTENT_TYPE_MUSIC
                            } else {
                                AudioAttributes.CONTENT_TYPE_SONIFICATION
                            }
                        )
                        .setUsage(if (isAlarmPlayback) activePlaybackUsage else AudioAttributes.USAGE_NOTIFICATION)
                        .build()
                )
                isLooping = false
                setDataSource(appContext, uri)
                setOnPreparedListener { player ->
                    if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get() || mediaPlayer !== player) {
                        safelyDisposeDetachedPlayer(player)
                        return@setOnPreparedListener
                    }
                    player.setVolume(volume, volume)
                    player.start()
                    onStarted?.invoke()
                }
                setOnCompletionListener { player ->
                    if (requestGen != playbackGeneration.get() ||
                        !activePlaybackRequested.get() ||
                        mediaPlayer !== player
                    ) {
                        return@setOnCompletionListener
                    }
                    cancelWatchdogs()
                    stopOnMain(clearPlaybackState = true)
                    onCompleted?.invoke()
                }
                setOnErrorListener { player, _, _ ->
                    if (requestGen != playbackGeneration.get()) {
                        safelyDisposeDetachedPlayer(player)
                        return@setOnErrorListener true
                    }
                    cancelWatchdogs()
                    stopOnMain(clearPlaybackState = true)
                    onCompleted?.invoke()
                    true
                }
                prepareAsync()
            }
            if (requestGen != playbackGeneration.get() || !activePlaybackRequested.get()) {
                safelyDisposeDetachedPlayer(mp)
                return
            }
            mediaPlayer = mp
            // Safety cap so device alarm ringtones that ignore isLooping=false never ring forever
            val autoStop = Runnable {
                if (mediaPlayer === mp && requestGen == playbackGeneration.get()) {
                    stopOnMain(clearPlaybackState = true)
                    onCompleted?.invoke()
                }
            }
            fallbackAutoStopRunnable = autoStop
            mainHandler.postDelayed(autoStop, SYSTEM_FALLBACK_MAX_MS)
        } catch (_: Exception) {
            stopOnMain(clearPlaybackState = true)
            onCompleted?.invoke()
        }
    }

    private fun resolveAlarmRouting(targetFraction: Float): AdhanAudioRouting {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val isDndActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && nm != null) {
            runCatching {
                nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            }.getOrDefault(false)
        } else {
            false
        }
        val am = audioManager
        val isRingerSilent = runCatching { am?.ringerMode }.getOrNull() == AudioManager.RINGER_MODE_SILENT

        // When DND and Silent mode are NOT active, play on USAGE_MEDIA (STREAM_MUSIC) with headroom.
        // On locked / screen-off Android 12–16 devices, Keyguard / OEM policies commonly block hardware
        // Volume buttons from adjusting STREAM_ALARM without unlocking, whereas active USAGE_MEDIA +
        // MediaSession is controllable immediately with Volume Up/Down WITHOUT unlocking the screen.
        if (!isDndActive && !isRingerSilent && am != null) {
            val hasMediaHeadroom = ensureAudibleStreamWithHeadroom(AudioManager.STREAM_MUSIC, targetFraction)
            val mediaMuted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching { am.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(false)
            } else {
                false
            }
            val mediaVol = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
            if (!mediaMuted && mediaVol > 0) {
                return AdhanAudioRouting(
                    usage = AudioAttributes.USAGE_MEDIA,
                    streamType = AudioManager.STREAM_MUSIC,
                    hasBidirectionalHeadroom = hasMediaHeadroom
                )
            }
            restoreAdjustedStreamIfNeeded()
        }

        val hasAlarmHeadroom = ensureAudibleStreamWithHeadroom(AudioManager.STREAM_ALARM, targetFraction)
        return AdhanAudioRouting(
            usage = AudioAttributes.USAGE_ALARM,
            streamType = AudioManager.STREAM_ALARM,
            hasBidirectionalHeadroom = hasAlarmHeadroom
        )
    }

    /**
     * Ensures the target playback stream has an audible volume inside [min+1 .. max-1] so both
     * Volume Up and Volume Down produce an immediate hardware delta, and restores the prior level on stop.
     */
    private fun ensureAudibleStreamWithHeadroom(streamType: Int, targetFraction: Float): Boolean {
        val am = audioManager ?: return false
        return try {
            val maxVol = am.getStreamMaxVolume(streamType)
            if (maxVol <= 0) return false
            val minVol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { am.getStreamMinVolume(streamType) }.getOrDefault(0)
            } else {
                0
            }.coerceIn(0, maxVol - 1)
            val currentVol = am.getStreamVolume(streamType)

            val desired: Int? = if (maxVol >= 3 && maxVol - minVol >= 2) {
                val lowHeadroom = (minVol + 1).coerceAtMost(maxVol - 1)
                val highHeadroom = maxVol - 1
                when {
                    currentVol <= minVol -> {
                        val minAudible = (maxVol * 0.30f).roundToInt().coerceAtLeast(lowHeadroom)
                        (maxVol * targetFraction.coerceIn(0.45f, 0.85f)).roundToInt()
                            .coerceIn(minAudible.coerceAtMost(highHeadroom), highHeadroom)
                    }
                    currentVol >= maxVol -> highHeadroom
                    else -> null
                }
            } else if (currentVol == 0) {
                1.coerceAtMost(maxVol)
            } else {
                null
            }

            var finalVol = currentVol
            if (desired != null && desired != currentVol) {
                val hadSavedVolume = savedStreamAdjustment != null
                NoorAdhanVolumeMonitor.registerInternalStreamTarget(streamType, desired)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    runCatching { am.isStreamMute(streamType) }.getOrDefault(false)
                ) {
                    runCatching { am.adjustStreamVolume(streamType, AudioManager.ADJUST_UNMUTE, 0) }
                }
                runCatching {
                    am.setStreamVolume(streamType, desired, 0)
                }
                val actualAfter = runCatching {
                    am.getStreamVolume(streamType)
                }.getOrDefault(currentVol)
                finalVol = actualAfter

                if (actualAfter != currentVol) {
                    if (!hadSavedVolume) {
                        savedStreamAdjustment = streamType to currentVol
                    }
                    if (actualAfter != desired) {
                        NoorAdhanVolumeMonitor.registerInternalStreamTarget(streamType, actualAfter)
                    }
                } else {
                    NoorAdhanVolumeMonitor.clearInternalStreamTarget(streamType)
                }
                NoorAdhanVolumeMonitor.refreshStreamBaseline(appContext, streamType)
            } else {
                NoorAdhanVolumeMonitor.refreshStreamBaseline(appContext, streamType)
            }
            finalVol > minVol && finalVol < maxVol
        } catch (_: SecurityException) {
            NoorAdhanVolumeMonitor.clearInternalStreamTarget(streamType)
            NoorAdhanVolumeMonitor.refreshStreamBaseline(appContext, streamType)
            false
        } catch (_: Exception) {
            NoorAdhanVolumeMonitor.clearInternalStreamTarget(streamType)
            NoorAdhanVolumeMonitor.refreshStreamBaseline(appContext, streamType)
            false
        }
    }

    private fun restoreAdjustedStreamIfNeeded() {
        val (streamType, prev) = savedStreamAdjustment ?: return
        savedStreamAdjustment = null
        val am = audioManager ?: return
        try {
            NoorAdhanVolumeMonitor.registerInternalStreamTarget(streamType, prev)
            am.setStreamVolume(streamType, prev, 0)
        } catch (_: Exception) {
        }
    }

    private fun requestFocus(isAlarmPlayback: Boolean) {
        val am = audioManager ?: return
        val focusGain = if (isAlarmPlayback) {
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
        } else {
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        }
        val usage = if (isAlarmPlayback) activePlaybackUsage else AudioAttributes.USAGE_MEDIA
        val legacyStream = if (isAlarmPlayback) activeStreamType else AudioManager.STREAM_MUSIC
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(usage)
                    .build()
                val req = AudioFocusRequest.Builder(focusGain)
                    .setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusListener,
                    legacyStream,
                    focusGain
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusListener)
            }
        } catch (_: Exception) {
        }
    }

    private fun safelyDisposeDetachedPlayer(mp: MediaPlayer?) {
        if (mp == null) return
        runCatching { mp.setOnPreparedListener(null) }
        runCatching { mp.setOnCompletionListener(null) }
        runCatching { mp.setOnErrorListener(null) }
        runCatching { mp.stop() }
        runCatching { mp.reset() }
        runCatching { mp.release() }
    }

    private fun releaseMediaPlayerOnly() {
        val mp = mediaPlayer
        mediaPlayer = null
        safelyDisposeDetachedPlayer(mp)
    }

    fun stopPreviewOnly() {
        if (!isCurrentPlaybackAlarm) {
            stop()
        }
    }

    fun stop() {
        playbackGeneration.incrementAndGet()
        activePlaybackRequested.set(false)
        isCurrentPlaybackAlarm = false
        activePlaybackUsage = AudioAttributes.USAGE_ALARM
        activeStreamType = AudioManager.STREAM_ALARM
        alarmStartedAtElapsedMs = 0L
        _playingVoiceId.value = null
        _isBuffering.value = false
        runOnMain { stopOnMain(clearPlaybackState = true) }
    }

    private fun stopOnMain(clearPlaybackState: Boolean = true) {
        cancelWatchdogs()
        releaseMediaPlayerOnly()
        abandonFocus()
        restoreAdjustedStreamIfNeeded()
        isCurrentPlaybackAlarm = false
        activePlaybackUsage = AudioAttributes.USAGE_ALARM
        activeStreamType = AudioManager.STREAM_ALARM
        alarmStartedAtElapsedMs = 0L
        if (clearPlaybackState) {
            activePlaybackRequested.set(false)
            _playingVoiceId.value = null
            _isBuffering.value = false
            if (!AdhanPlaybackService.isAdhanPlaying.value) {
                NoorAdhanVolumeMonitor.disarm()
            }
        }
    }

    companion object {
        private const val REMOTE_ALARM_PREPARE_TIMEOUT_MS = 6_000L
        private const val REMOTE_PREVIEW_PREPARE_TIMEOUT_MS = 12_000L
        private const val SYSTEM_FALLBACK_MAX_MS = 25_000L
        private const val MIN_FULL_ADHAN_DURATION_MS = 20_000L
    }
}
