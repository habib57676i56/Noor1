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
    const val INTERNAL_ADJUSTMENT_IGNORE_MS = 220L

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
        // Trigger on any stream volume delta, OR any real volume key broadcast even when clamped at min/max
        return previousVolume != newVolume || previousVolume >= 0 || newVolume >= 0
    }
}

/**
 * Hardware Volume Button Stop Monitor that works across ALL Android device states:
 * - Screen completely OFF (Doze / pocket / bedside)
 * - Lock Screen active (PIN / Pattern / Biometric locked — no unlock required)
 * - Background / other apps / Launcher
 * - Foreground inside NOOR
 *
 * Uses two simultaneous OS-level monitors:
 * 1) Protected/system volume & ringer broadcast receiver (VOLUME_CHANGED_ACTION, STREAM_MUTE_CHANGED_ACTION, RINGER_MODE_CHANGED)
 * 2) ContentObserver on Settings.System.CONTENT_URI tracking live AudioManager stream levels
 *    across ALARM, MUSIC, RING, NOTIFICATION, and VOICE_CALL (reliable even on OEM ROMs that suppress broadcasts while locked).
 */
object NoorAdhanVolumeMonitor {

    private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
    private const val ACTION_STREAM_MUTE_CHANGED = "android.media.STREAM_MUTE_CHANGED_ACTION"
    private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
    private const val EXTRA_PREV_VOLUME_STREAM_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"

    private val monitoredStreams = intArrayOf(
        AudioManager.STREAM_ALARM,
        AudioManager.STREAM_MUSIC,
        AudioManager.STREAM_RING,
        AudioManager.STREAM_NOTIFICATION,
        AudioManager.STREAM_VOICE_CALL
    )

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var armedAtElapsedMs: Long = 0L

    @Volatile
    private var lastInternalAdjustmentElapsedMs: Long = 0L

    @Volatile
    private var stopCallback: (() -> Unit)? = null

    private var registeredContext: Context? = null
    private var volumeReceiver: BroadcastReceiver? = null
    private var settingsObserver: ContentObserver? = null
    private val baselineVolumes = mutableMapOf<Int, Int>()
    private val baselineMutes = mutableMapOf<Int, Boolean>()

    fun markInternalVolumeAdjustment() {
        lastInternalAdjustmentElapsedMs = SystemClock.elapsedRealtime()
    }

    fun refreshBaseline(context: Context) {
        synchronized(lock) {
            captureBaselinesLocked(context.applicationContext)
        }
    }

    fun arm(context: Context, onStopRequested: () -> Unit) {
        val appCtx = context.applicationContext
        synchronized(lock) {
            stopCallback = onStopRequested
            armedAtElapsedMs = SystemClock.elapsedRealtime()
            captureBaselinesLocked(appCtx)

            if (volumeReceiver == null) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        val action = intent?.action ?: return
                        when (action) {
                            ACTION_VOLUME_CHANGED -> {
                                val prevVol = intent.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)
                                val newVol = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
                                if (AdhanVolumeStopPolicy.shouldStopOnVolumeChange(
                                        playbackStartedAtElapsedMs = armedAtElapsedMs,
                                        nowElapsedMs = SystemClock.elapsedRealtime(),
                                        previousVolume = prevVol,
                                        newVolume = newVol,
                                        lastInternalAdjustmentElapsedMs = lastInternalAdjustmentElapsedMs
                                    )
                                ) {
                                    triggerStop()
                                }
                            }
                            ACTION_STREAM_MUTE_CHANGED,
                            AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                                if (AdhanVolumeStopPolicy.shouldStopOnVolumeChange(
                                        playbackStartedAtElapsedMs = armedAtElapsedMs,
                                        nowElapsedMs = SystemClock.elapsedRealtime(),
                                        previousVolume = -1,
                                        newVolume = 0,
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
                        handleSettingsSystemChange(appCtx, uri)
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
        }
    }

    fun disarm() {
        synchronized(lock) {
            armedAtElapsedMs = 0L
            stopCallback = null
            baselineVolumes.clear()
            baselineMutes.clear()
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

    private fun handleSettingsSystemChange(context: Context, uri: Uri?) {
        val now = SystemClock.elapsedRealtime()
        if (armedAtElapsedMs <= 0L) return
        if (now - armedAtElapsedMs < AdhanVolumeStopPolicy.STARTUP_IGNORE_WINDOW_MS) return
        if (lastInternalAdjustmentElapsedMs > 0L &&
            now - lastInternalAdjustmentElapsedMs < AdhanVolumeStopPolicy.INTERNAL_ADJUSTMENT_IGNORE_MS
        ) {
            synchronized(lock) { captureBaselinesLocked(context) }
            return
        }

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val changed = synchronized(lock) {
            if (armedAtElapsedMs <= 0L) return
            var streamChanged = false
            if (am != null) {
                for (stream in monitoredStreams) {
                    val liveVol = runCatching { am.getStreamVolume(stream) }.getOrNull()
                    val baseVol = baselineVolumes[stream]
                    if (liveVol != null && baseVol != null && liveVol != baseVol) {
                        streamChanged = true
                        break
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        val liveMute = runCatching { am.isStreamMute(stream) }.getOrNull()
                        val baseMute = baselineMutes[stream]
                        if (liveMute != null && baseMute != null && liveMute != baseMute) {
                            streamChanged = true
                            break
                        }
                    }
                }
            }
            val uriStr = uri?.toString()?.lowercase().orEmpty()
            val volumeUriChanged = uriStr.contains("volume_") || uriStr.contains("mute_streams")
            streamChanged || volumeUriChanged
        }

        if (changed) {
            triggerStop()
        }
    }

    private fun triggerStop() {
        val cb = synchronized(lock) {
            val callback = stopCallback
            callback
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
