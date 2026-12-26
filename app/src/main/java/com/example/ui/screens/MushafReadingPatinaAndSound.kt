package com.example.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Tracks real cumulative reading dwell time on every physical Mushaf page (1..604)
 * so pages you genuinely live with gradually collect a whisper-soft golden thumb patina
 * along their outer edge — strictly from real reading (never pre-seeded with fake data).
 */
internal object MushafReadingPatinaStore {
    private const val PREFS_NAME = "noor_mushaf_patina"
    private const val KEY_SOUND_ENABLED = "paper_sound_enabled"
    private const val PAGE_PREFIX = "p_"

    @Volatile
    private var loaded = false
    private val pageSeconds = IntArray(605) // 1-indexed [1..604]
    private var soundEnabled: Boolean = true

    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    private val _paperSoundEnabled = MutableStateFlow(true)
    val paperSoundEnabled: StateFlow<Boolean> = _paperSoundEnabled.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true)
            _paperSoundEnabled.value = soundEnabled
            for (p in 1..604) {
                pageSeconds[p] = prefs.getInt("$PAGE_PREFIX$p", 0).coerceAtLeast(0)
            }
            loaded = true
            _revision.value++
        }
    }

    /** Records real dwell seconds spent reading [pageNumber] (1..604). */
    fun recordDwellSeconds(context: Context, pageNumber: Int, seconds: Int) {
        if (pageNumber !in 1..604 || seconds <= 0) return
        ensureLoaded(context)
        val updated = (pageSeconds[pageNumber] + seconds).coerceAtMost(36_000)
        pageSeconds[pageNumber] = updated
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("$PAGE_PREFIX$pageNumber", updated)
            .apply()
        _revision.value++
    }

    fun setPaperSoundEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        soundEnabled = enabled
        _paperSoundEnabled.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SOUND_ENABLED, enabled)
            .apply()
    }

    /**
     * Smooth 0f..1f physical aging/touch patina for a single Mushaf page:
     * - 0s..10s -> 0.0 (untouched crisp paper)
     * - ~90s    -> ~0.45 (subtle warm thumb kiss)
     * - ~300s+  -> ~1.0 (deeply cherished golden-amber patina)
     */
    fun pageWarmth(pageNumber: Int): Float {
        if (pageNumber !in 1..604) return 0f
        val sec = pageSeconds[pageNumber]
        if (sec < 10) return 0f
        val raw = (sec - 10) / 290f
        return (1f - exp(-raw * 2.2f)).coerceIn(0f, 1f)
    }

    fun pageDwellSeconds(pageNumber: Int): Int {
        if (pageNumber !in 1..604) return 0
        return pageSeconds[pageNumber]
    }

    /** Peak warmth across a Surah's page span so cherished Surahs glow softly in the index. */
    fun surahWarmth(startPage: Int, endPage: Int): Float {
        val from = startPage.coerceIn(1, 604)
        val to = endPage.coerceIn(from, 604)
        var totalSec = 0L
        var peakSec = 0
        for (p in from..to) {
            val s = pageSeconds[p]
            totalSec += s
            if (s > peakSec) peakSec = s
        }
        if (peakSec < 10 && totalSec < 20) return 0f
        val combined = (peakSec * 0.65f + (totalSec.toFloat() / (to - from + 1).coerceAtLeast(1)) * 0.8f)
        return (1f - exp(-(combined / 180f))).coerceIn(0f, 1f)
    }
}

/**
 * Synthesizes an ultra-subtle, organic real-paper page-turn whisper directly on-device
 * using shaped band-limited pink-white noise in PCM 16-bit mono (zero bundled MP3 needed).
 * Fails silently in headless / Robolectric environments.
 */
internal object MushafPaperSoundEngine {
    private const val SAMPLE_RATE = 22050
    private const val TURN_DURATION_MS = 175
    private const val TICK_DURATION_MS = 48

    @Volatile
    private var turnPcm: ShortArray? = null

    @Volatile
    private var tickPcm: ShortArray? = null

    @Volatile
    private var lastPlayMillis: Long = 0L

    private fun buildTurnPcm(): ShortArray {
        val n = (SAMPLE_RATE * TURN_DURATION_MS) / 1000
        val out = ShortArray(n)
        val rng = Random(1337)
        var lp = 0f
        var hpPrev = 0f
        var hpOut = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n.toFloat()
            // Organic double-swell envelope matching cotton paper lifting then settling gently
            val env = sin(t * PI.toDouble()).toFloat().let { it * it } *
                (0.75f + 0.35f * sin((t * 2.4 * PI)).toFloat())
            val white = (rng.nextFloat() * 2f - 1f)
            // Soft band-pass (~900Hz–2800Hz) removes harsh hiss & deep rumble
            lp += 0.24f * (white - lp)
            hpOut = 0.72f * (hpOut + lp - hpPrev)
            hpPrev = lp
            // Whisper-quiet amplitude so it feels calm and authentic in a silent room
            val sample = (hpOut * env * 0.24f).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildTickPcm(): ShortArray {
        val n = (SAMPLE_RATE * TICK_DURATION_MS) / 1000
        val out = ShortArray(n)
        val rng = Random(2042)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n.toFloat()
            val env = exp((-t * 6.0f).toDouble()).toFloat() * sin((t * PI).coerceAtMost(PI)).toFloat()
            val white = (rng.nextFloat() * 2f - 1f)
            lp += 0.32f * (white - lp)
            val sample = (lp * env * 0.18f).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun playPageTurnWhisper(enabled: Boolean) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastPlayMillis < 120L) return
        lastPlayMillis = now
        val pcm = turnPcm ?: buildTurnPcm().also { turnPcm = it }
        playAsync(pcm)
    }

    fun playRiffleTick(enabled: Boolean) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastPlayMillis < 65L) return
        lastPlayMillis = now
        val pcm = tickPcm ?: buildTickPcm().also { tickPcm = it }
        playAsync(pcm)
    }

    private fun playAsync(pcm: ShortArray) {
        runCatching {
            val thread = Thread {
                runCatching {
                    val byteLen = pcm.size * 2
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(byteLen.coerceAtLeast(1024))
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(pcm, 0, pcm.size)
                    track.setVolume(0.42f)
                    track.play()
                    Thread.sleep(((pcm.size * 1000L) / SAMPLE_RATE) + 40L)
                    track.stop()
                    track.release()
                }
            }
            thread.isDaemon = true
            thread.start()
        }
    }
}
