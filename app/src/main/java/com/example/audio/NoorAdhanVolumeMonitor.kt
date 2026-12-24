package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Pure policy for deciding whether a volume change / volume button event should stop active Adhan playback.
 */
object AdhanVolumeStopPolicy {
    const val STARTUP_IGNORE_WINDOW_MS = 350L
    const val INTERNAL_ADJUSTMENT_IGNORE_MS = 1_500L

    private val userButtonStreams = setOf(
        AudioManager.STREAM_ALARM,
        AudioManager.STREAM_MUSIC,
        AudioManager.STREAM_RING,
        AudioManager.STREAM_NOTIFICATION
    )

    fun isButtonAdjustableStream(streamType: Int): Boolean =
        streamType == -1 || streamType in userButtonStreams

    fun shouldStopOnVolumeChange(
        playbackStartedAtElapsedMs: Long,
        nowElapsedMs: Long,
        previousVolume: Int,
        newVolume: Int,
        lastInternalAdjustmentElapsedMs: Long = 0L
    ): Boolean {
        if (playbackStartedAtElapsedMs <= 0L) return false
        if (nowElapsedMs - playbackStartedAtElapsedMs < STARTUP_IGNORE_WINDOW_MS) return false
        if (lastInternalAdjustmentElapsedMs > 0L &&
            nowElapsedMs - lastInternalAdjustmentElapsedMs < INTERNAL_ADJUSTMENT_IGNORE_MS
        ) {
            return false
        }
        if (previousVolume < 0 || newVolume < 0) return false
        // Trigger on any stream volume delta, or clamped ceiling press (vol > 0 && prev == new)
        return previousVolume != newVolume || (previousVolume > 0 && newVolume > 0)
    }

    fun shouldStopOnVolumeBroadcast(
        playbackStartedAtElapsedMs: Long,
        nowElapsedMs: Long,
        previousVolume: Int,
        newVolume: Int,
        streamType: Int,
        streamMaxVolume: Int,
        isInitialSticky: Boolean,
        lastInternalAdjustmentElapsedMs: Long = 0L,
        activePrimaryStream: Int = AudioManager.STREAM_ALARM,
        streamMinVolume: Int = 0,
        allowMissingPreviousVolume: Boolean = false
    ): Boolean {
        if (isInitialSticky) return false
        if (!isButtonAdjustableStream(streamType)) return false
        if (newVolume < 0) return false
        if (previousVolume < 0) {
            if (!allowMissingPreviousVolume) return false
            // Some OEM builds (Xiaomi/Oppo/Realme/Vivo) omit EXTRA_PREV_VOLUME_STREAM_VALUE.
            // Past startup and internal-adjustment guards, accept a valid volume broadcast on a user-button stream.
            return shouldStopOnVolumeChange(
                playbackStartedAtElapsedMs = playbackStartedAtElapsedMs,
                nowElapsedMs = nowElapsedMs,
                previousVolume = newVolume + 1,
                newVolume = newVolume,
                lastInternalAdjustmentElapsedMs = lastInternalAdjustmentElapsedMs
            )
        }
        if (!shouldStopOnVolumeChange(
                playbackStartedAtElapsedMs = playbackStartedAtElapsedMs,
                nowElapsedMs = nowElapsedMs,
                previousVolume = previousVolume,
                newVolume = newVolume,
                lastInternalAdjustmentElapsedMs = lastInternalAdjustmentElapsedMs
            )
        ) {
            return false
        }
        // Only allow equal previous==new broadcasts when the active Adhan stream is clamped at max
        // or at a non-zero hardware minimum (e.g., STREAM_ALARM min=1 on Samsung/Pixel/Xiaomi).
        // Ignore equal broadcasts on muted streams (0==0), mid-range levels, or secondary streams.
        if (previousVolume == newVolume) {
            val isTrackedPrimary = streamType == AudioManager.STREAM_ALARM ||
                (activePrimaryStream != -1 && streamType == activePrimaryStream)
            val isClampedAtMax = streamMaxVolume > 0 && newVolume == streamMaxVolume
            val isClampedAtNonZeroMin = streamMinVolume > 0 && newVolume == streamMinVolume
            if (!isTrackedPrimary || (!isClampedAtMax && !isClampedAtNonZeroMin)) {
                return false
            }
        }
        return true
    }
}

/**
 * Hardware Volume Button Stop Monitor that works across ALL Android device states:
 * - Screen completely OFF (Doze / pocket / bedside)
 * - Lock Screen active (PIN / Pattern / Biometric locked — no unlock required)
 * - Background / other apps / Launcher
 * - Foreground inside NOOR
 *
 * Uses three simultaneous OS-level monitors with strict false-positive filtering:
 * 1) Non-sticky volume & ringer broadcast receiver checking EXTRA_VOLUME_STREAM_TYPE, deltas, clamped min/max, and OEM missing-prev fallback
 * 2) ContentObserver on Settings.System.CONTENT_URI tracking genuine AudioManager stream volume/mute deltas
 * 3) Fast 60ms live AudioManager polling fallback for OEM ROMs that suppress broadcasts/observers
 */
object NoorAdhanVolumeMonitor {

    private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
    private const val ACTION_STREAM_MUTE_CHANGED = "android.media.STREAM_MUTE_CHANGED_ACTION"
    private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
    private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
    private const val EXTRA_PREV_VOLUME_STREAM_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"
    private const val EXTRA_STREAM_VOLUME_MUTED = "android.media.EXTRA_STREAM_VOLUME_MUTED"
    private const val INTERNAL_TARGET_WINDOW_MS = 2_500L
    private const val VOLUME_POLL_INTERVAL_MS = 60L

    private data class InternalStreamTarget(
        val expectedVolume: Int,
        val expectedMuted: Boolean,
        val expiresAtElapsedMs: Long
    )

    private val monitoredStreams = intArrayOf(
        AudioManager.STREAM_ALARM,
        AudioManager.STREAM_MUSIC,
        AudioManager.STREAM_RING,
        AudioManager.STREAM_NOTIFICATION
    )

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var armedAtElapsedMs: Long = 0L

    @Volatile
    private var lastInternalAdjustmentElapsedMs: Long = 0L

    @Volatile
    private var activePrimaryStream: Int = AudioManager.STREAM_ALARM

    @Volatile
    private var stopDispatchedForCurrentSession: Boolean = false

    @Volatile
    private var stopCallback: (() -> Unit)? = null

    private var registeredContext: Context? = null
    private var volumeReceiver: BroadcastReceiver? = null
    private var settingsObserver: ContentObserver? = null
    private var pollRunnable: Runnable? = null
    private val baselineVolumes = mutableMapOf<Int, Int>()
    private val baselineMutes = mutableMapOf<Int, Boolean>()
    private val internalStreamTargets = mutableMapOf<Int, InternalStreamTarget>()
    private var baselineRingerMode: Int = -1

    fun armedElapsedTimestampMs(): Long = armedAtElapsedMs

    fun setActivePrimaryStream(streamType: Int) {
        activePrimaryStream = streamType
    }

    fun markInternalVolumeAdjustment() {
        lastInternalAdjustmentElapsedMs = SystemClock.elapsedRealtime()
    }

    fun registerInternalStreamTarget(
        streamType: Int,
        expectedVolume: Int,
        windowMs: Long = INTERNAL_TARGET_WINDOW_MS
    ) {
        val now = SystemClock.elapsedRealtime()
        val expectedMuted = expectedVolume <= 0
        synchronized(lock) {
            internalStreamTargets[streamType] = InternalStreamTarget(
                expectedVolume = expectedVolume,
                expectedMuted = expectedMuted,
                expiresAtElapsedMs = now + windowMs
            )
            baselineVolumes[streamType] = expectedVolume
            baselineMutes[streamType] = expectedMuted
        }
    }

    fun clearInternalStreamTarget(streamType: Int) {
        synchronized(lock) {
            internalStreamTargets.remove(streamType)
        }
    }

    fun refreshBaseline(context: Context) {
        synchronized(lock) {
            captureBaselinesLocked(context.applicationContext)
        }
    }

    fun refreshStreamBaseline(context: Context, streamType: Int) {
        val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        synchronized(lock) {
            runCatching {
                baselineVolumes[streamType] = am.getStreamVolume(streamType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    baselineMutes[streamType] = am.isStreamMute(streamType)
                }
            }
        }
    }

    fun arm(context: Context, onStopRequested: () -> Unit) {
        val appCtx = context.applicationContext
        synchronized(lock) {
            val alreadyArmedActive = armedAtElapsedMs > 0L && !stopDispatchedForCurrentSession
            stopCallback = onStopRequested
            if (!alreadyArmedActive) {
                armedAtElapsedMs = SystemClock.elapsedRealtime()
                stopDispatchedForCurrentSession = false
                internalStreamTargets.clear()
                captureBaselinesLocked(appCtx)
            }

            if (volumeReceiver == null) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        val action = intent?.action ?: return
                        if (isInitialStickyBroadcast) return
                        val now = SystemClock.elapsedRealtime()
                        when (action) {
                            ACTION_VOLUME_CHANGED -> {
                                val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
                                val rawPrevVol = intent.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)
                                val newVol = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
                                if (consumeIfInternalTargetLocked(streamType, newVol, now)) {
                                    return
                                }
                                val effectivePrevVol = if (rawPrevVol >= 0) {
                                    rawPrevVol
                                } else {
                                    synchronized(lock) {
                                        baselineVolumes[streamType]
                                            ?: baselineVolumes[activePrimaryStream]
                                            ?: -1
                                    }
                                }
                                val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                val maxCheckStream = if (streamType != -1) streamType else activePrimaryStream
                                val streamMax = runCatching { am?.getStreamMaxVolume(maxCheckStream) ?: 0 }.getOrDefault(0)
                                val streamMin = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && am != null) {
                                    runCatching { am.getStreamMinVolume(maxCheckStream) }.getOrDefault(0)
                                } else {
                                    0
                                }
                                if (AdhanVolumeStopPolicy.shouldStopOnVolumeBroadcast(
                                        playbackStartedAtElapsedMs = armedAtElapsedMs,
                                        nowElapsedMs = now,
                                        previousVolume = effectivePrevVol,
                                        newVolume = newVol,
                                        streamType = streamType,
                                        streamMaxVolume = streamMax,
                                        isInitialSticky = false,
                                        lastInternalAdjustmentElapsedMs = lastInternalAdjustmentElapsedMs,
                                        activePrimaryStream = activePrimaryStream,
                                        streamMinVolume = streamMin,
                                        allowMissingPreviousVolume = rawPrevVol < 0 && newVol >= 0 && streamType != -1
                                    )
                                ) {
                                    triggerStop()
                                }
                            }
                            ACTION_STREAM_MUTE_CHANGED -> {
                                val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
                                if (!AdhanVolumeStopPolicy.isButtonAdjustableStream(streamType)) return
                                val hasMutedExtra = intent.hasExtra(EXTRA_STREAM_VOLUME_MUTED)
                                val newMuted = intent.getBooleanExtra(EXTRA_STREAM_VOLUME_MUTED, false)
                                val changedVsBaseline = synchronized(lock) {
                                    if (!hasMutedExtra || streamType == -1) {
                                        false
                                    } else {
                                        val target = internalStreamTargets[streamType]
                                        if (target != null && now <= target.expiresAtElapsedMs &&
                                            newMuted == target.expectedMuted
                                        ) {
                                            baselineMutes[streamType] = newMuted
                                            false
                                        } else {
                                            baselineMutes[streamType]?.let { it != newMuted } ?: false
                                        }
                                    }
                                }
                                if (changedVsBaseline &&
                                    AdhanVolumeStopPolicy.shouldStopOnVolumeChange(
                                        playbackStartedAtElapsedMs = armedAtElapsedMs,
                                        nowElapsedMs = now,
                                        previousVolume = 1,
                                        newVolume = 0,
                                        lastInternalAdjustmentElapsedMs = lastInternalAdjustmentElapsedMs
                                    )
                                ) {
                                    triggerStop()
                                }
                            }
                            AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                                val newMode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
                                val ringerChanged = synchronized(lock) {
                                    baselineRingerMode != -1 && newMode != -1 && newMode != baselineRingerMode
                                }
                                if (ringerChanged &&
                                    AdhanVolumeStopPolicy.shouldStopOnVolumeChange(
                                        playbackStartedAtElapsedMs = armedAtElapsedMs,
                                        nowElapsedMs = now,
                                        previousVolume = baselineRingerMode,
                                        newVolume = newMode,
                                        lastInternalAdjustmentElapsedMs = lastInternalAdjustmentElapsedMs
                                    )
                                ) {
                                    triggerStop()
                                }
                            }
                        }
                    }
                }
                val filter = IntentFilter().apply {
                    addAction(ACTION_VOLUME_CHANGED)
                    addAction(ACTION_STREAM_MUTE_CHANGED)
                    addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                }
                val registered = runCatching {
                    ContextCompat.registerReceiver(
                        appCtx,
                        receiver,
                        filter,
                        ContextCompat.RECEIVER_EXPORTED
                    )
                }.isSuccess
                if (registered) {
                    volumeReceiver = receiver
                    registeredContext = appCtx
                }
            }

            if (settingsObserver == null) {
                val observer = object : ContentObserver(mainHandler) {
                    override fun onChange(selfChange: Boolean) {
                        onChange(selfChange, null)
                    }

                    override fun onChange(selfChange: Boolean, uri: Uri?) {
                        checkLiveAudioDelta(appCtx)
                    }
                }
                val registeredObserver = runCatching {
                    appCtx.contentResolver.registerContentObserver(
                        Settings.System.CONTENT_URI,
                        true,
                        observer
                    )
                }.isSuccess
                if (registeredObserver) {
                    settingsObserver = observer
                    registeredContext = appCtx
                }
            }

            startVolumePollLocked(appCtx)
        }
    }

    fun disarm() {
        synchronized(lock) {
            armedAtElapsedMs = 0L
            lastInternalAdjustmentElapsedMs = 0L
            activePrimaryStream = AudioManager.STREAM_ALARM
            stopDispatchedForCurrentSession = false
            stopCallback = null
            baselineVolumes.clear()
            baselineMutes.clear()
            internalStreamTargets.clear()
            baselineRingerMode = -1
            stopVolumePollLocked()
            val ctx = registeredContext
            volumeReceiver?.let { receiver ->
                if (ctx != null) {
                    runCatching { ctx.unregisterReceiver(receiver) }
                }
                volumeReceiver = null
            }
            settingsObserver?.let { observer ->
                if (ctx != null) {
                    runCatching { ctx.contentResolver.unregisterContentObserver(observer) }
                }
                settingsObserver = null
            }
            registeredContext = null
        }
    }

    private fun startVolumePollLocked(appCtx: Context) {
        if (pollRunnable != null) return
        val runnable = object : Runnable {
            override fun run() {
                val shouldContinue = synchronized(lock) {
                    armedAtElapsedMs > 0L && !stopDispatchedForCurrentSession
                }
                if (!shouldContinue) {
                    synchronized(lock) { pollRunnable = null }
                    return
                }
                checkLiveAudioDelta(appCtx)
                val stillActive = synchronized(lock) {
                    armedAtElapsedMs > 0L && !stopDispatchedForCurrentSession
                }
                if (stillActive) {
                    mainHandler.postDelayed(this, VOLUME_POLL_INTERVAL_MS)
                } else {
                    synchronized(lock) { pollRunnable = null }
                }
            }
        }
        pollRunnable = runnable
        mainHandler.postDelayed(runnable, VOLUME_POLL_INTERVAL_MS)
    }

    private fun stopVolumePollLocked() {
        pollRunnable?.let { mainHandler.removeCallbacks(it) }
        pollRunnable = null
    }

    private fun consumeIfInternalTargetLocked(
        streamType: Int,
        newVolume: Int,
        nowElapsedMs: Long
    ): Boolean {
        if (streamType == -1 || newVolume < 0) return false
        synchronized(lock) {
            val target = internalStreamTargets[streamType] ?: return false
            if (nowElapsedMs > target.expiresAtElapsedMs) {
                internalStreamTargets.remove(streamType)
                return false
            }
            if (newVolume == target.expectedVolume) {
                baselineVolumes[streamType] = newVolume
                return true
            }
            internalStreamTargets.remove(streamType)
            return false
        }
    }

    private fun checkLiveAudioDelta(context: Context) {
        val now = SystemClock.elapsedRealtime()
        if (armedAtElapsedMs <= 0L || stopDispatchedForCurrentSession) return
        if (now - armedAtElapsedMs < AdhanVolumeStopPolicy.STARTUP_IGNORE_WINDOW_MS) return
        if (lastInternalAdjustmentElapsedMs > 0L &&
            now - lastInternalAdjustmentElapsedMs < AdhanVolumeStopPolicy.INTERNAL_ADJUSTMENT_IGNORE_MS
        ) {
            synchronized(lock) { captureBaselinesLocked(context) }
            return
        }

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val changed = synchronized(lock) {
            if (armedAtElapsedMs <= 0L || stopDispatchedForCurrentSession) return
            var streamChanged = false
            if (AdhanSilenceControls.isCallAutoSilenceEnabled(context)) {
                val audioMode = runCatching { am.mode }.getOrDefault(AudioManager.MODE_NORMAL)
                if (audioMode == AudioManager.MODE_RINGTONE ||
                    audioMode == AudioManager.MODE_IN_CALL ||
                    audioMode == AudioManager.MODE_IN_COMMUNICATION
                ) {
                    streamChanged = true
                }
            }
            val liveRinger = runCatching { am.ringerMode }.getOrDefault(-1)
            if (!streamChanged && baselineRingerMode != -1 && liveRinger != -1 && liveRinger != baselineRingerMode) {
                streamChanged = true
            }
            if (!streamChanged) {
                for (stream in monitoredStreams) {
                    val liveVol = runCatching { am.getStreamVolume(stream) }.getOrNull()
                    val baseVol = baselineVolumes[stream]
                    if (liveVol != null && baseVol != null && liveVol != baseVol) {
                        val internalTarget = internalStreamTargets[stream]
                        if (internalTarget != null && now <= internalTarget.expiresAtElapsedMs &&
                            liveVol == internalTarget.expectedVolume
                        ) {
                            baselineVolumes[stream] = liveVol
                        } else {
                            internalStreamTargets.remove(stream)
                            streamChanged = true
                            break
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        val liveMute = runCatching { am.isStreamMute(stream) }.getOrNull()
                        val baseMute = baselineMutes[stream]
                        if (liveMute != null && baseMute != null && liveMute != baseMute) {
                            val internalTarget = internalStreamTargets[stream]
                            if (internalTarget != null && now <= internalTarget.expiresAtElapsedMs &&
                                liveMute == internalTarget.expectedMuted
                            ) {
                                baselineMutes[stream] = liveMute
                            } else {
                                streamChanged = true
                                break
                            }
                        }
                    }
                }
            }
            streamChanged
        }

        if (changed) {
            triggerStop()
        }
    }

    private fun triggerStop() {
        val cb = synchronized(lock) {
            if (armedAtElapsedMs <= 0L || stopDispatchedForCurrentSession) {
                null
            } else {
                stopDispatchedForCurrentSession = true
                stopVolumePollLocked()
                stopCallback
            }
        } ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            cb()
        } else {
            mainHandler.post { cb() }
        }
    }

    private fun captureBaselinesLocked(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        baselineVolumes.clear()
        baselineMutes.clear()
        baselineRingerMode = runCatching { am.ringerMode }.getOrDefault(-1)
        for (stream in monitoredStreams) {
            runCatching {
                baselineVolumes[stream] = am.getStreamVolume(stream)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    baselineMutes[stream] = am.isStreamMute(stream)
                }
            }
        }
    }
}
