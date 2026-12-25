package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import com.example.data.weather.WeatherSkyCondition
import com.example.ui.components.NoorSkyPhase
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientScene {
    RAIN,
    MORNING_BIRDS,
    GENTLE_BREEZE,
    NIGHT_CRICKETS
}

/**
 * 100% offline, zero-asset procedural stereo nature soundscape engine backed by AudioTrack.
 * Adapts automatically to live weather & prayer sky phase, respects audio focus,
 * and can be muted/stopped instantly when Adhan or Quran recitation starts.
 */
object AmbientNatureAudioEngine {
    private const val SAMPLE_RATE = 22050
    private val running = AtomicBoolean(false)

    @Volatile
    private var activeScene: AmbientScene = AmbientScene.NIGHT_CRICKETS

    @Volatile
    private var volume: Float = 0.25f

    @Volatile
    private var workerThread: Thread? = null

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var audioManager: AudioManager? = null

    @Volatile
    private var focusRequest: AudioFocusRequest? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> stop()
        }
    }

    fun resolveScene(weather: WeatherSkyCondition, phase: NoorSkyPhase): AmbientScene = when {
        weather == WeatherSkyCondition.RAIN ||
            weather == WeatherSkyCondition.DRIZZLE ||
            weather == WeatherSkyCondition.STORM -> AmbientScene.RAIN
        phase == NoorSkyPhase.DAWN -> AmbientScene.MORNING_BIRDS
        phase == NoorSkyPhase.MORNING || phase == NoorSkyPhase.GOLDEN_HOUR -> AmbientScene.GENTLE_BREEZE
        else -> AmbientScene.NIGHT_CRICKETS
    }

    fun updateVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0.0f, 1.0f)
    }

    fun startOrUpdate(context: Context, scene: AmbientScene, targetVolume: Float) {
        activeScene = scene
        volume = targetVolume.coerceIn(0.0f, 1.0f)
        if (running.get()) return
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager = am

        // Request gentle transient-friendly audio focus so Adhan/Quran/Calls always take priority
        val granted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(false)

        if (!granted) return
        if (!running.compareAndSet(false, true)) return

        workerThread = Thread({
            runSynthesisLoop()
        }, "noor_ambient_dsp").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
            start()
        }
    }

    fun stop() {
        if (!running.getAndSet(false)) return
        runCatching {
            activeTrack?.pause()
            activeTrack?.flush()
            activeTrack?.release()
        }
        activeTrack = null
        workerThread = null
        val am = audioManager
        if (am != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    focusRequest?.let { am.abandonAudioFocusRequest(it) }
                } else {
                    @Suppress("DEPRECATION")
                    am.abandonAudioFocus(focusListener)
                }
            }
        }
        focusRequest = null
    }

    private fun runSynthesisLoop() {
        val chunkFrames = 1024
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkFrames * 4)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: run {
            running.set(false)
            return
        }

        activeTrack = track
        runCatching { track.play() }

        val pcm = ShortArray(chunkFrames * 2)
        val rng = Random(System.nanoTime())

        // Filter & envelope states
        var b0L = 0f; var b1L = 0f; var b2L = 0f
        var b0R = 0f; var b1R = 0f; var b2R = 0f
        var lpL = 0f; var lpR = 0f
        var sampleIndex = 0L
        var envGain = 0f

        // Occasional distant birdsong chirp envelope
        var birdTimer = SAMPLE_RATE * 2
        var birdSamplesLeft = 0
        var birdPhase = 0.0
        var birdBaseFreq = 2600.0
        var birdPan = 0.5f

        try {
            while (running.get()) {
                val scene = activeScene
                val targetGain = (volume * 0.48f).coerceIn(0f, 0.48f)

                for (i in 0 until chunkFrames) {
                    // Smooth fade-in to avoid clicks
                    envGain += (targetGain - envGain) * 0.0008f
                    val t = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
                    sampleIndex++

                    val wL = rng.nextFloat() * 2f - 1f
                    val wR = rng.nextFloat() * 2f - 1f

                    // Gentle pink-ish noise filter for organic wind & rain texture
                    b0L = 0.997f * b0L + wL * 0.029f
                    b1L = 0.985f * b1L + wL * 0.032f
                    b2L = 0.950f * b2L + wL * 0.048f
                    val pinkL = (b0L + b1L + b2L + wL * 0.055f) * 1.4f

                    b0R = 0.997f * b0R + wR * 0.029f
                    b1R = 0.985f * b1R + wR * 0.032f
                    b2R = 0.950f * b2R + wR * 0.048f
                    val pinkR = (b0R + b1R + b2R + wR * 0.055f) * 1.4f

                    var outL = 0f
                    var outR = 0f

                    when (scene) {
                        AmbientScene.RAIN -> {
                            lpL += (pinkL - lpL) * 0.24f
                            lpR += (pinkR - lpR) * 0.24f
                            val swell = 0.85f + 0.15f * sin(t * 0.23).toFloat()
                            outL = lpL * swell * 0.82f
                            outR = lpR * swell * 0.82f
                        }

                        AmbientScene.GENTLE_BREEZE -> {
                            lpL += (pinkL - lpL) * 0.045f
                            lpR += (pinkR - lpR) * 0.045f
                            val gustL = 0.55f + 0.45f * sin(t * 0.19).toFloat()
                            val gustR = 0.55f + 0.45f * cos(t * 0.17).toFloat()
                            outL = lpL * gustL * 0.90f
                            outR = lpR * gustR * 0.90f
                        }

                        AmbientScene.MORNING_BIRDS -> {
                            lpL += (pinkL - lpL) * 0.035f
                            lpR += (pinkR - lpR) * 0.035f
                            outL = lpL * 0.42f
                            outR = lpR * 0.42f

                            if (birdSamplesLeft > 0) {
                                val prog = 1.0 - (birdSamplesLeft.toDouble() / (SAMPLE_RATE * 0.16))
                                val env = sin(prog * PI).toFloat() * exp(-prog * 1.4).toFloat()
                                val freq = birdBaseFreq + sin(prog * PI * 3.0) * 520.0
                                birdPhase += 2.0 * PI * freq / SAMPLE_RATE
                                val chirp = sin(birdPhase).toFloat() * env * 0.14f
                                outL += chirp * (1f - birdPan * 0.6f)
                                outR += chirp * (0.4f + birdPan * 0.6f)
                                birdSamplesLeft--
                            } else {
                                birdTimer--
                                if (birdTimer <= 0) {
                                    birdSamplesLeft = (SAMPLE_RATE * 0.16).toInt()
                                    birdBaseFreq = 2200.0 + rng.nextDouble() * 1400.0
                                    birdPan = rng.nextFloat()
                                    birdPhase = 0.0
                                    birdTimer = SAMPLE_RATE * (2 + rng.nextInt(5))
                                }
                            }
                        }

                        AmbientScene.NIGHT_CRICKETS -> {
                            lpL += (pinkL - lpL) * 0.025f
                            lpR += (pinkR - lpR) * 0.025f
                            // Ultra-gentle warm night hush + delicate rhythmic distant cricket shimmer
                            val pulseGate = sin(t * 3.6).toFloat().coerceAtLeast(0f)
                            val slowGate = (sin(t * 0.65).toFloat() * 0.5f + 0.5f)
                            val cricket = (sin(t * 2.0 * PI * 3920.0).toFloat() *
                                sin(t * 2.0 * PI * 28.0).toFloat().coerceAtLeast(0f)) *
                                pulseGate * slowGate * 0.032f
                            outL = lpL * 0.35f + cricket * 0.7f
                            outR = lpR * 0.35f + cricket * 1.0f
                        }
                    }

                    val sL = (outL * envGain * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                    val sR = (outR * envGain * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                    pcm[i * 2] = sL
                    pcm[i * 2 + 1] = sR
                }

                if (running.get()) {
                    track.write(pcm, 0, pcm.size)
                }
            }
        } finally {
            runCatching {
                track.pause()
                track.release()
            }
            if (activeTrack === track) activeTrack = null
        }
    }
}
