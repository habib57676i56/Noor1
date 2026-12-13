package com.example.audio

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
    @Volatile
    private var alarmStartedAtElapsedMs: Long = 0L
    private var savedAlarmStreamVolume: Int? = null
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
        onRoutingReady: ((hasBidirectionalHeadroom: Boolean) -> Unit)? = null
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
        onRoutingReady: ((hasBidirectionalHeadroom: Boolean) -> Unit)?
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
            val hasBidirectionalHeadroom = ensureAudibleAlarmStream(clampedVol)
            onRoutingReady?.invoke(hasBidirectionalHeadroom)
        } else {
            onRoutingReady?.invoke(false)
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
            val usage = if (isAlarmPlayback) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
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
            val usage = if (isAlarmPlayback) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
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
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(if (isAlarmPlayback) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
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

    /**
     * USAGE_ALARM bypasses Do Not Disturb & Silent/Vibrate mode on Android.
     * If the user's ALARM stream was accidentally left at 0 or near-silent, temporarily lift it to an audible level
     * and restore the previous level cleanly once Adhan finishes or is stopped.
     */
    private fun ensureAudibleAlarmStream(targetFraction: Float): Boolean {
        val am = audioManager ?: return false
        return try {
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            if (maxVol <= 0) return false
            val minVol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { am.getStreamMinVolume(AudioManager.STREAM_ALARM) }.getOrDefault(0)
            } else {
                0
            }.coerceIn(0, maxVol - 1)
            val currentVol = am.getStreamVolume(AudioManager.STREAM_ALARM)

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
                val hadSavedVolume = savedAlarmStreamVolume != null
                NoorAdhanVolumeMonitor.registerInternalStreamTarget(AudioManager.STREAM_ALARM, desired)
                runCatching {
                    am.setStreamVolume(AudioManager.STREAM_ALARM, desired, 0)
                }
                val actualAfter = runCatching {
                    am.getStreamVolume(AudioManager.STREAM_ALARM)
                }.getOrDefault(currentVol)
                finalVol = actualAfter

                if (actualAfter != currentVol) {
                    if (!hadSavedVolume) {
                        savedAlarmStreamVolume = currentVol
                    }
                    if (actualAfter != desired) {
                        NoorAdhanVolumeMonitor.registerInternalStreamTarget(AudioManager.STREAM_ALARM, actualAfter)
                    }
                } else {
                    NoorAdhanVolumeMonitor.clearInternalStreamTarget(AudioManager.STREAM_ALARM)
                }
                NoorAdhanVolumeMonitor.refreshStreamBaseline(appContext, AudioManager.STREAM_ALARM)
            }
            finalVol > minVol && finalVol < maxVol
        } catch (_: SecurityException) {
            NoorAdhanVolumeMonitor.clearInternalStreamTarget(AudioManager.STREAM_ALARM)
            NoorAdhanVolumeMonitor.refreshStreamBaseline(appContext, AudioManager.STREAM_ALARM)
            false
        } catch (_: Exception) {
            NoorAdhanVolumeMonitor.clearInternalStreamTarget(AudioManager.STREAM_ALARM)
            NoorAdhanVolumeMonitor.refreshStreamBaseline(appContext, AudioManager.STREAM_ALARM)
            false
        }
    }

    private fun restoreAlarmStreamIfAdjusted() {
        val prev = savedAlarmStreamVolume ?: return
        savedAlarmStreamVolume = null
        val am = audioManager ?: return
        try {
            NoorAdhanVolumeMonitor.registerInternalStreamTarget(AudioManager.STREAM_ALARM, prev)
            am.setStreamVolume(AudioManager.STREAM_ALARM, prev, 0)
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
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(if (isAlarmPlayback) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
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
                    if (isAlarmPlayback) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC,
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
        alarmStartedAtElapsedMs = 0L
        _playingVoiceId.value = null
        _isBuffering.value = false
        runOnMain { stopOnMain(clearPlaybackState = true) }
    }

    private fun stopOnMain(clearPlaybackState: Boolean = true) {
        cancelWatchdogs()
        releaseMediaPlayerOnly()
        abandonFocus()
        restoreAlarmStreamIfAdjusted()
        isCurrentPlaybackAlarm = false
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
