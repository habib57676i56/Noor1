package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlin.math.abs

/**
 * Extra hardware & gesture controls for silencing an active Adhan without touching the screen:
 * - Flip phone face-down (Sensor.TYPE_ACCELEROMETER, zero permissions)
 * - Press power button / turn screen off while interactive (dynamic ACTION_SCREEN_OFF receiver, zero permissions)
 * - Auto-silence on incoming phone call (AudioManager.mode checked inside NoorAdhanVolumeMonitor, zero READ_PHONE_STATE)
 */
object AdhanSilenceControls {

    private const val PREFS_NAME = "noor_adhan_silence_controls"
    private const val KEY_FLIP_TO_SILENCE = "flip_to_silence_enabled"
    private const val KEY_SCREEN_OFF_SILENCE = "screen_off_silence_enabled"
    private const val KEY_CALL_AUTO_SILENCE = "call_auto_silence_enabled"

    private const val FLIP_STARTUP_IGNORE_MS = 800L
    private const val FLIP_HOLD_CONFIRM_MS = 320L
    private const val FLIP_FACE_DOWN_Z_THRESHOLD = -7.5f
    private const val FLIP_FACE_UP_Z_THRESHOLD = 2.0f
    private const val FLIP_UPRIGHT_AXIS_THRESHOLD = 4.5f
    private const val SCREEN_OFF_STARTUP_IGNORE_MS = 1_200L

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var registeredContext: Context? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var sensorManager: SensorManager? = null
    private var accelerometerListener: SensorEventListener? = null
    private var onSilenceCallback: (() -> Unit)? = null

    @Volatile
    private var armedAtElapsedMs: Long = 0L

    @Volatile
    private var silenceDispatched: Boolean = false

    @Volatile
    private var screenWasInteractive: Boolean = false

    @Volatile
    private var sawFaceUpOrUpright: Boolean = false

    @Volatile
    private var faceDownSinceElapsedMs: Long = 0L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isFlipToSilenceEnabled(context: Context): Boolean =
        runCatching { prefs(context).getBoolean(KEY_FLIP_TO_SILENCE, true) }.getOrDefault(true)

    fun setFlipToSilenceEnabled(context: Context, enabled: Boolean) {
        runCatching { prefs(context).edit().putBoolean(KEY_FLIP_TO_SILENCE, enabled).apply() }
    }

    fun isScreenOffSilenceEnabled(context: Context): Boolean =
        runCatching { prefs(context).getBoolean(KEY_SCREEN_OFF_SILENCE, true) }.getOrDefault(true)

    fun setScreenOffSilenceEnabled(context: Context, enabled: Boolean) {
        runCatching { prefs(context).edit().putBoolean(KEY_SCREEN_OFF_SILENCE, enabled).apply() }
    }

    fun isCallAutoSilenceEnabled(context: Context): Boolean =
        runCatching { prefs(context).getBoolean(KEY_CALL_AUTO_SILENCE, true) }.getOrDefault(true)

    fun setCallAutoSilenceEnabled(context: Context, enabled: Boolean) {
        runCatching { prefs(context).edit().putBoolean(KEY_CALL_AUTO_SILENCE, enabled).apply() }
    }

    fun start(context: Context, onSilenceRequested: () -> Unit) {
        val appCtx = context.applicationContext
        synchronized(lock) {
            val alreadyActive = armedAtElapsedMs > 0L && !silenceDispatched
            onSilenceCallback = onSilenceRequested
            if (!alreadyActive) {
                armedAtElapsedMs = SystemClock.elapsedRealtime()
                silenceDispatched = false
                sawFaceUpOrUpright = false
                faceDownSinceElapsedMs = 0L
                val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
                screenWasInteractive = runCatching { pm?.isInteractive == true }.getOrDefault(false)
            }
            registeredContext = appCtx

            if (isScreenOffSilenceEnabled(appCtx) && screenReceiver == null) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        when (intent?.action) {
                            Intent.ACTION_SCREEN_ON -> screenWasInteractive = true
                            Intent.ACTION_SCREEN_OFF -> {
                                val now = SystemClock.elapsedRealtime()
                                val elapsed = now - armedAtElapsedMs
                                if (screenWasInteractive &&
                                    armedAtElapsedMs > 0L &&
                                    elapsed >= SCREEN_OFF_STARTUP_IGNORE_MS
                                ) {
                                    dispatchSilence()
                                }
                            }
                        }
                    }
                }
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_SCREEN_OFF)
                }
                val registered = runCatching {
                    ContextCompat.registerReceiver(
                        appCtx,
                        receiver,
                        filter,
                        ContextCompat.RECEIVER_NOT_EXPORTED
                    )
                }.isSuccess
                if (registered) {
                    screenReceiver = receiver
                }
            }

            if (isFlipToSilenceEnabled(appCtx) && accelerometerListener == null) {
                val sm = appCtx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
                val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                if (sm != null && accel != null) {
                    val listener = object : SensorEventListener {
                        override fun onSensorChanged(event: SensorEvent?) {
                            if (event == null || event.values.size < 3) return
                            val now = SystemClock.elapsedRealtime()
                            if (armedAtElapsedMs <= 0L || silenceDispatched) return
                            if (now - armedAtElapsedMs < FLIP_STARTUP_IGNORE_MS) return

                            val x = event.values[0]
                            val y = event.values[1]
                            val z = event.values[2]

                            if (z > FLIP_FACE_UP_Z_THRESHOLD ||
                                abs(x) > FLIP_UPRIGHT_AXIS_THRESHOLD ||
                                abs(y) > FLIP_UPRIGHT_AXIS_THRESHOLD
                            ) {
                                sawFaceUpOrUpright = true
                                faceDownSinceElapsedMs = 0L
                            } else if (sawFaceUpOrUpright && z < FLIP_FACE_DOWN_Z_THRESHOLD) {
                                if (faceDownSinceElapsedMs == 0L) {
                                    faceDownSinceElapsedMs = now
                                } else if (now - faceDownSinceElapsedMs >= FLIP_HOLD_CONFIRM_MS) {
                                    dispatchSilence()
                                }
                            } else {
                                faceDownSinceElapsedMs = 0L
                            }
                        }

                        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                    }
                    val ok = runCatching {
                        sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_NORMAL)
                    }.getOrDefault(false)
                    if (ok) {
                        sensorManager = sm
                        accelerometerListener = listener
                    }
                }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            armedAtElapsedMs = 0L
            silenceDispatched = false
            sawFaceUpOrUpright = false
            faceDownSinceElapsedMs = 0L
            screenWasInteractive = false
            onSilenceCallback = null

            val ctx = registeredContext
            screenReceiver?.let { receiver ->
                if (ctx != null) {
                    runCatching { ctx.unregisterReceiver(receiver) }
                }
                screenReceiver = null
            }
            accelerometerListener?.let { listener ->
                runCatching { sensorManager?.unregisterListener(listener) }
                accelerometerListener = null
            }
            sensorManager = null
            registeredContext = null
        }
    }

    private fun dispatchSilence() {
        val cb = synchronized(lock) {
            if (armedAtElapsedMs <= 0L || silenceDispatched) {
                null
            } else {
                silenceDispatched = true
                onSilenceCallback
            }
        } ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            cb()
        } else {
            mainHandler.post { cb() }
        }
    }
}
