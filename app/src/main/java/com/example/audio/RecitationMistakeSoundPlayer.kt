package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * 5 selectable Quranic recitation error-alert & coaching styles.
 */
enum class MistakeAlertMode(val key: String, val labelAr: String, val labelEn: String, val descAr: String, val descEn: String) {
    CHIME_AND_VOICE(
        "chime_and_voice",
        "نغمة + تلقين صوتي ذكي",
        "Chime + Voice Coach",
        "نغمة هادئة متبوعة بتنبيه عربي قصير عند الخطأ",
        "Warm chime followed by a calm Arabic spoken cue"
    ),
    SOFT_OUD_CHIME(
        "soft_oud_chime",
        "نغمة خشبية هادئة",
        "Warm Harmonic Chime",
        "رنين دافئ مريح للأذن دون إزعاج أو تشتيت",
        "Gentle two-harmonic descending bell for serene focus"
    ),
    STRICT_TEACHER_TAP(
        "strict_teacher_tap",
        "تنبيه حلقة التحفيظ",
        "Teacher Tap Alert",
        "طرقتان واضحتان كما في حلقات التحفيظ التقليدية",
        "Crisp double-knock alert for strict memorization"
    ),
    VOICE_ONLY(
        "voice_only",
        "صوت عربي فقط",
        "Arabic Voice Only",
        "همسة صوتية عربية تنبّهك للخطأ أو الكلمة بدون نغمة",
        "Spoken Arabic whisper without any chime tone"
    ),
    HAPTIC_SILENT(
        "haptic_silent",
        "اهتزاز صامت (للمسجد)",
        "Silent Haptic (Mosque)",
        "اهتزاز لطيف فقط دون أي صوت نهائياً",
        "Quiet double-pulse vibration only — zero sound"
    );

    companion object {
        fun fromKey(key: String?): MistakeAlertMode =
            entries.firstOrNull { it.key == key } ?: CHIME_AND_VOICE
    }
}

enum class MistakeAlertKind {
    SUBSTITUTED,
    SKIPPED,
    REPEAT_STUMBLE
}

data class MistakeAlertConfig(
    val mode: MistakeAlertMode = MistakeAlertMode.CHIME_AND_VOICE,
    val autoSpeakWordOnRepeat: Boolean = true,
    val ayahCompleteChime: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val speechRate: Float = 0.92f
)

/**
 * Advanced on-device Quranic Recitation Audio & Voice Error Coach.
 *
 * Features:
 * - Harmonic synthesized chimes via AudioTrack (USAGE_ASSISTANCE_SONIFICATION) — warm oud/bell timbre, zero bundled mp3s.
 * - Distinct acoustic signatures per error type (substituted word vs skipped word vs repeat stumble vs ayah complete).
 * - Calm on-device Arabic TextToSpeech coach ("انتبه", "تجاوزت كلمة", or gentle whisper of the exact forgotten word).
 * - Synced tactile haptic pulses for quiet mosque/night recitation.
 * - Persists user preferences offline in SharedPreferences.
 */
class RecitationMistakeSoundPlayer {

    private val isMuted = AtomicBoolean(false)
    private val _playedCountForTest = AtomicInteger(0)
    val playedCountForTest: Int
        get() = _playedCountForTest.get()

    @Volatile
    private var config = MistakeAlertConfig()

    @Volatile
    private var lastTriggerMs: Long = 0L

    @Volatile
    private var lastSpeakMs: Long = 0L

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var ttsReady = false

    fun attachContext(context: Context) {
        val ctx = context.applicationContext
        if (appContext != null) return
        appContext = ctx
        config = loadConfig(ctx)
        initTts(ctx)
    }

    private fun initTts(ctx: Context) {
        runCatching {
            var instance: TextToSpeech? = null
            instance = TextToSpeech(ctx) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = instance ?: return@TextToSpeech
                    val saResult = engine.setLanguage(Locale("ar", "SA"))
                    if (saResult == TextToSpeech.LANG_MISSING_DATA || saResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale("ar"))
                    }
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    engine.setPitch(0.95f)
                    engine.setSpeechRate(config.speechRate.coerceIn(0.65f, 1.35f))
                    ttsReady = true
                }
            }
            tts = instance
        }
    }

    fun getConfig(): MistakeAlertConfig = config

    fun updateConfig(newConfig: MistakeAlertConfig) {
        config = newConfig
        runCatching {
            tts?.setSpeechRate(newConfig.speechRate.coerceIn(0.65f, 1.35f))
        }
        appContext?.let { saveConfig(it, newConfig) }
    }

    fun setMuted(muted: Boolean) {
        isMuted.set(muted)
    }

    fun isMuted(): Boolean = isMuted.get()

    /**
     * Legacy / smart mistake alert entry point.
     */
    fun playMistakeAlert(
        kind: MistakeAlertKind = MistakeAlertKind.SUBSTITUTED,
        expectedWord: String? = null,
        isArabicUi: Boolean = true
    ) {
        if (isMuted.get()) return
        val now = System.currentTimeMillis()
        // Prevent rapid back-to-back buzz if multiple wrong tokens hit within 260ms
        if (now - lastTriggerMs < 260L) return
        lastTriggerMs = now
        _playedCountForTest.incrementAndGet()

        val cfg = config
        if (cfg.hapticsEnabled) {
            triggerHaptic(kind)
        }

        // Play acoustic chime for non-voice-only, non-silent modes
        if (cfg.mode != MistakeAlertMode.HAPTIC_SILENT && cfg.mode != MistakeAlertMode.VOICE_ONLY) {
            Thread {
                val played = runCatching { playAcousticSignature(cfg.mode, kind) }.getOrDefault(false)
                if (!played) {
                    runCatching {
                        val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
                        tg.startTone(ToneGenerator.TONE_PROP_NACK, 180)
                        Thread.sleep(210L)
                        tg.release()
                    }
                }
            }.apply {
                name = "noor-mistake-chime"
                isDaemon = true
                start()
            }
        }

        // Calm spoken Arabic coach cue (when in voice mode OR chime+voice mode)
        val shouldSpeak = cfg.mode == MistakeAlertMode.CHIME_AND_VOICE ||
            cfg.mode == MistakeAlertMode.VOICE_ONLY
        if (shouldSpeak && now - lastSpeakMs >= 950L) {
            lastSpeakMs = now
            val phrase = buildCoachPhrase(kind, expectedWord, cfg.autoSpeakWordOnRepeat, isArabicUi)
            speakArabic(phrase, delayMs = if (cfg.mode == MistakeAlertMode.CHIME_AND_VOICE) 210L else 0L)
        }
    }

    /**
     * Serene ascending emerald triad chime when an ayah is finished accurately.
     */
    fun playAyahCompleteChime() {
        if (isMuted.get() || !config.ayahCompleteChime) return
        if (config.mode == MistakeAlertMode.HAPTIC_SILENT) {
            if (config.hapticsEnabled) triggerCompletionHaptic()
            return
        }
        if (config.hapticsEnabled) triggerCompletionHaptic()
        Thread {
            runCatching {
                val sampleRate = 22050
                val notes = doubleArrayOf(523.25, 659.25, 783.99) // C5 -> E5 -> G5 serene glass triad
                val perNote = (sampleRate * 0.11).toInt()
                val pcm = ShortArray(perNote * notes.size)
                notes.forEachIndexed { idx, freq ->
                    val offset = idx * perNote
                    for (i in 0 until perNote) {
                        val t = i.toDouble() / sampleRate
                        val env = exp(-t * 10.5) * (if (i < 120) i / 120.0 else 1.0)
                        val wave = sin(2.0 * PI * freq * t) * 0.72 + sin(2.0 * PI * freq * 2.0 * t) * 0.18
                        pcm[offset + i] = (wave * env * 0.36 * Short.MAX_VALUE).toInt().toShort()
                    }
                }
                playPcmStatic(sampleRate, pcm)
            }
        }.apply {
            name = "noor-ayah-complete"
            isDaemon = true
            start()
        }
    }

    /**
     * Immediate 1-tap voice whisper of the expected Uthmani word (from the Error Coach banner).
     */
    fun speakWordNow(word: String) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        lastSpeakMs = System.currentTimeMillis()
        speakArabic(clean, delayMs = 0L)
    }

    /**
     * Auditions a selected mode right inside the Alert Settings studio.
     */
    fun previewMode(mode: MistakeAlertMode, isArabicUi: Boolean = true) {
        if (config.hapticsEnabled) triggerHaptic(MistakeAlertKind.SUBSTITUTED)
        if (mode != MistakeAlertMode.HAPTIC_SILENT && mode != MistakeAlertMode.VOICE_ONLY) {
            Thread {
                runCatching { playAcousticSignature(mode, MistakeAlertKind.SUBSTITUTED) }
            }.apply { isDaemon = true; start() }
        }
        if (mode == MistakeAlertMode.CHIME_AND_VOICE || mode == MistakeAlertMode.VOICE_ONLY) {
            val samplePhrase = if (isArabicUi) "انتبه، أعد الكلمة بهدوء" else "Careful, repeat that word"
            speakArabic(samplePhrase, delayMs = if (mode == MistakeAlertMode.CHIME_AND_VOICE) 220L else 0L)
        }
    }

    private fun buildCoachPhrase(
        kind: MistakeAlertKind,
        expectedWord: String?,
        allowWordHint: Boolean,
        isArabicUi: Boolean
    ): String {
        val wordClean = expectedWord?.trim().orEmpty()
        return if (isArabicUi) {
            when (kind) {
                MistakeAlertKind.REPEAT_STUMBLE ->
                    if (allowWordHint && wordClean.isNotEmpty()) "الكلمة الصحيحة: $wordClean"
                    else "توقّف قليلاً وأعد الآية"
                MistakeAlertKind.SKIPPED ->
                    if (allowWordHint && wordClean.isNotEmpty()) "تجاوزتَ كلمة: $wordClean"
                    else "تجاوزتَ كلمة"
                MistakeAlertKind.SUBSTITUTED -> "انتبه"
            }
        } else {
            when (kind) {
                MistakeAlertKind.REPEAT_STUMBLE ->
                    if (allowWordHint && wordClean.isNotEmpty()) "Correct word: $wordClean"
                    else "Pause and repeat"
                MistakeAlertKind.SKIPPED -> "Skipped a word"
                MistakeAlertKind.SUBSTITUTED -> "Check word"
            }
        }
    }

    private fun speakArabic(phrase: String, delayMs: Long) {
        val engine = tts ?: return
        if (!ttsReady || phrase.isBlank()) return
        Thread {
            if (delayMs > 0L) runCatching { Thread.sleep(delayMs) }
            runCatching {
                engine.setSpeechRate(config.speechRate.coerceIn(0.65f, 1.35f))
                engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "noor_coach_${System.currentTimeMillis()}")
            }
        }.apply {
            name = "noor-voice-coach"
            isDaemon = true
            start()
        }
    }

    private fun playAcousticSignature(mode: MistakeAlertMode, kind: MistakeAlertKind): Boolean {
        val sampleRate = 22050
        val notes: DoubleArray = when (mode) {
            MistakeAlertMode.STRICT_TEACHER_TAP -> when (kind) {
                MistakeAlertKind.SKIPPED -> doubleArrayOf(587.33, 440.0, 349.23)
                MistakeAlertKind.REPEAT_STUMBLE -> doubleArrayOf(466.16, 392.0, 311.13)
                MistakeAlertKind.SUBSTITUTED -> doubleArrayOf(554.37, 392.0)
            }
            else -> when (kind) {
                // Warm harmonic descending bell / oud resonance
                MistakeAlertKind.SKIPPED -> doubleArrayOf(392.0, 523.25, 369.99)
                MistakeAlertKind.REPEAT_STUMBLE -> doubleArrayOf(392.0, 329.63, 261.63)
                MistakeAlertKind.SUBSTITUTED -> doubleArrayOf(493.88, 369.99)
            }
        }

        val perNoteMs = if (mode == MistakeAlertMode.STRICT_TEACHER_TAP) 0.085 else 0.115
        val perNote = (sampleRate * perNoteMs).toInt()
        val gap = (sampleRate * 0.02).toInt()
        val total = notes.size * perNote + (notes.size - 1) * gap
        val pcm = ShortArray(total)

        notes.forEachIndexed { idx, freq ->
            val offset = idx * (perNote + gap)
            for (i in 0 until perNote) {
                val t = i.toDouble() / sampleRate
                val attack = if (i < 130) i / 130.0 else 1.0
                val decayRate = if (mode == MistakeAlertMode.STRICT_TEACHER_TAP) 19.0 else 12.0
                val env = attack * exp(-t * decayRate)
                val fundamental = sin(2.0 * PI * freq * t)
                val overtone = sin(2.0 * PI * (freq * 1.5) * t) * 0.22 // soft fifth harmonic warmth
                val sample = (fundamental * 0.78 + overtone) * env * 0.48
                pcm[offset + i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
        }

        return playPcmStatic(sampleRate, pcm)
    }

    private fun playPcmStatic(sampleRate: Int, pcm: ShortArray): Boolean {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return false

        val bufferBytes = maxOf(minBuf, pcm.size * 2)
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
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        return try {
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                false
            } else {
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = ((pcm.size.toLong() * 1000L) / sampleRate) + 35L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
                true
            }
        } catch (_: Throwable) {
            runCatching { track.release() }
            false
        }
    }

    private fun triggerHaptic(kind: MistakeAlertKind) {
        val ctx = appContext ?: return
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) return
            val pattern = when (kind) {
                MistakeAlertKind.SKIPPED -> longArrayOf(0, 45, 55, 45, 55, 60)
                MistakeAlertKind.REPEAT_STUMBLE -> longArrayOf(0, 90, 60, 120)
                MistakeAlertKind.SUBSTITUTED -> longArrayOf(0, 55, 60, 75)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        }
    }

    private fun triggerCompletionHaptic() {
        val ctx = appContext ?: return
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(32L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(32L)
            }
        }
    }

    fun release() {
        lastTriggerMs = 0L
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
            ttsReady = false
        }
    }

    companion object {
        private const val PREF_NAME = "noor_mistake_coach_prefs"
        private const val KEY_MODE = "mode"
        private const val KEY_AUTO_WORD = "auto_speak_word"
        private const val KEY_COMPLETE = "ayah_complete_chime"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_RATE = "speech_rate"

        fun loadConfig(ctx: Context): MistakeAlertConfig {
            val sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            return MistakeAlertConfig(
                mode = MistakeAlertMode.fromKey(sp.getString(KEY_MODE, MistakeAlertMode.CHIME_AND_VOICE.key)),
                autoSpeakWordOnRepeat = sp.getBoolean(KEY_AUTO_WORD, true),
                ayahCompleteChime = sp.getBoolean(KEY_COMPLETE, true),
                hapticsEnabled = sp.getBoolean(KEY_HAPTICS, true),
                speechRate = sp.getFloat(KEY_RATE, 0.92f).coerceIn(0.65f, 1.35f)
            )
        }

        fun saveConfig(ctx: Context, cfg: MistakeAlertConfig) {
            ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_MODE, cfg.mode.key)
                .putBoolean(KEY_AUTO_WORD, cfg.autoSpeakWordOnRepeat)
                .putBoolean(KEY_COMPLETE, cfg.ayahCompleteChime)
                .putBoolean(KEY_HAPTICS, cfg.hapticsEnabled)
                .putFloat(KEY_RATE, cfg.speechRate.coerceIn(0.65f, 1.35f))
                .apply()
        }
    }
}
