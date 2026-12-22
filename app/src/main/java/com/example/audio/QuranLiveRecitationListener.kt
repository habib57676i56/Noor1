package com.example.audio

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.example.domain.model.QuranVerse
import com.example.domain.quran.QuranVerseTrackerEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Safely suppresses Android's system mic start/stop earcon beep during silent
 * continuous SpeechRecognizer restart cycles.
 *
 * Safety guarantees:
 * - Only mutes STREAM_NOTIFICATION and STREAM_SYSTEM (never STREAM_MUSIC, so chimes/TTS keep working).
 * - Checks `isStreamMute()` first so streams already muted by the user are never unmuted.
 * - Wraps every call in `runCatching` (OEMs/DND can throw SecurityException without policy access).
 * - Schedules an automatic fallback restore runnable so the user's phone is never left muted.
 */
class RestartBeepSuppressor(
    context: Context,
    private val mainHandler: Handler = Handler(Looper.getMainLooper())
) {
    private val audioManager: AudioManager? =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mutedStreams = mutableSetOf<Int>()
    private val autoRestoreRunnable = Runnable { restoreNow() }
    private var delayedRestoreRunnable: Runnable? = null

    fun muteTemporarily(safetyRestoreMs: Long = 1100L) {
        val am = audioManager ?: return
        mainHandler.removeCallbacks(autoRestoreRunnable)
        delayedRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        delayedRestoreRunnable = null

        val targetStreams = intArrayOf(
            AudioManager.STREAM_NOTIFICATION,
            AudioManager.STREAM_SYSTEM
        )
        for (stream in targetStreams) {
            if (mutedStreams.contains(stream)) continue
            val alreadyMuted = runCatching { am.isStreamMute(stream) }.getOrDefault(false)
            if (alreadyMuted) continue
            val ok = runCatching {
                am.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, 0)
                true
            }.getOrDefault(false)
            if (ok) {
                mutedStreams.add(stream)
            }
        }
        if (mutedStreams.isNotEmpty()) {
            mainHandler.postDelayed(autoRestoreRunnable, safetyRestoreMs.coerceIn(400L, 1800L))
        }
    }

    fun restoreAfter(delayMs: Long) {
        if (mutedStreams.isEmpty()) return
        delayedRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable { restoreNow() }
        delayedRestoreRunnable = r
        mainHandler.postDelayed(r, delayMs.coerceIn(0L, 600L))
    }

    fun restoreNow() {
        mainHandler.removeCallbacks(autoRestoreRunnable)
        delayedRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        delayedRestoreRunnable = null
        val am = audioManager ?: run {
            mutedStreams.clear()
            return
        }
        val toRestore = mutedStreams.toList()
        mutedStreams.clear()
        for (stream in toRestore) {
            runCatching {
                am.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, 0)
            }
        }
    }
}

enum class LiveRecitationStatus {
    IDLE,
    LISTENING,
    PAUSED,
    MATCHED,
    UNCERTAIN,
    ERROR
}

/**
 * Explicitly distinguishes every speech-recognition failure cause so Error 12 is NEVER
 * conflated with offline network status or missing permissions.
 */
enum class SpeechErrorReason {
    NONE,
    SERVICE_UNAVAILABLE,
    ARABIC_UNSUPPORTED,
    OFFLINE_PACK_MISSING,
    NO_INTERNET,
    PERMISSION_DENIED,
    RECOGNITION_TIMEOUT,
    RATE_LIMITED,
    NETWORK_OR_PROVIDER_FAILURE
}

data class RecognitionProviderInfo(
    val packageName: String,
    val serviceName: String,
    val label: String,
    val isPreferredOnlineProvider: Boolean
) {
    fun componentName(): ComponentName = ComponentName(packageName, serviceName)
}

data class ArabicSttCapabilities(
    val serviceAvailable: Boolean = false,
    val isInternetAvailable: Boolean = false,
    val selectedProvider: RecognitionProviderInfo? = null,
    val installedProviders: List<RecognitionProviderInfo> = emptyList(),
    val supportedOnlineArabicLocales: List<String> = emptyList(),
    val installedOfflineArabicLocales: List<String> = emptyList(),
    val pendingOfflineArabicLocales: List<String> = emptyList(),
    val isArabicSupportedOnline: Boolean? = null,
    val isArabicOfflineInstalled: Boolean? = null
)

data class LiveRecitationState(
    val status: LiveRecitationStatus = LiveRecitationStatus.IDLE,
    val errorReason: SpeechErrorReason = SpeechErrorReason.NONE,
    val rmsLevel: Float = 0f,
    val heardText: String = "",
    val committedTranscript: String = "",
    val accumulatedTranscript: String = "",
    val latestHypotheses: List<String> = emptyList(),
    val isLatestResultFinal: Boolean = false,
    val transcriptRevision: Long = 0L,
    val isContinuousSessionActive: Boolean = false,
    val trackedSurah: Int? = null,
    val trackedAyah: Int? = null,
    val trackedPage: Int? = null,
    val confidence: Float = 0f,
    val isRepeatedVerse: Boolean = false,
    val crossSurahJumpTarget: Pair<Int, Int>? = null,
    val pauseCount: Int = 0,
    val longestPauseMs: Long = 0L,
    val isOfflinePreferred: Boolean = false,
    val isOfflineFallbackUsed: Boolean = false,
    val usingOnlineMode: Boolean = true,
    val isInternetAvailable: Boolean = true,
    val activeProviderName: String = "",
    val activeLocale: String = "ar-SA",
    val isArabicOfflineModelInstalled: Boolean? = null,
    val supportedArabicLocales: List<String> = emptyList(),
    val hasReceivedEmptyResult: Boolean = false,
    val lastErrorCode: Int? = null,
    val isRateLimited: Boolean = false,
    val statusNoteAr: String = "",
    val statusNoteEn: String = "",
    val errorMessageAr: String = "",
    val errorMessageEn: String = ""
) {
    val isActive: Boolean
        get() = status == LiveRecitationStatus.LISTENING ||
            status == LiveRecitationStatus.MATCHED ||
            status == LiveRecitationStatus.UNCERTAIN

    val effectiveTranscript: String
        get() = accumulatedTranscript.ifBlank { heardText }
}

enum class SpeechErrorAction {
    RESTART_AFTER_DELAY,
    TRY_NEXT_LOCALE_OR_PROVIDER,
    SWITCH_TO_HYBRID_AND_RESTART,
    PAUSE_CLEANLY,
    STOP_WITH_ERROR
}

data class SpeechErrorDecision(
    val action: SpeechErrorAction,
    val reason: SpeechErrorReason = SpeechErrorReason.NONE,
    val delayMs: Long = 0L,
    val destroyRecognizerFirst: Boolean = false,
    val isRateLimited: Boolean = false,
    val statusNoteAr: String = "",
    val statusNoteEn: String = "",
    val errorMessageAr: String = "",
    val errorMessageEn: String = ""
)

/**
 * Pure, deterministic recovery & diagnostic policy for Android SpeechRecognizer errors.
 *
 * Key repairs:
 * - Properly handles Error 12 (`ERROR_LANGUAGE_NOT_SUPPORTED`) without falsely claiming internet is down:
 *   1. If offline-only mode failed and internet is available, seamlessly switches to online Arabic recognition.
 *   2. If offline-only mode failed and internet is unavailable, clearly reports `OFFLINE_PACK_MISSING`.
 *   3. If online mode hit Error 12, steps through fallback Arabic locales (`ar-SA` -> `ar` -> `ar-EG` -> ...)
 *      and alternate installed `RecognitionService` providers before reporting `ARABIC_UNSUPPORTED`.
 * - Clearly distinguishes all 7+ causes: `SERVICE_UNAVAILABLE`, `ARABIC_UNSUPPORTED`, `OFFLINE_PACK_MISSING`,
 *   `NO_INTERNET`, `PERMISSION_DENIED`, `RECOGNITION_TIMEOUT`, `RATE_LIMITED`, and `NETWORK_OR_PROVIDER_FAILURE`.
 * - Preserves Android 12+ Error 10 (`ERROR_TOO_MANY_REQUESTS`) exponential cooldown & silence auto-pause.
 */
object SpeechErrorRecoveryPolicy {
    const val ERROR_TOO_MANY_REQUESTS = 10
    const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
    const val ERROR_LANGUAGE_UNAVAILABLE = 13
    const val MIN_SESSION_SPACING_MS = 1200L
    const val CONTINUOUS_FAST_RESTART_MS = 15L
    const val MAX_CONSECUTIVE_SILENCE_TIMEOUTS = 3
    const val MAX_RATE_LIMIT_RETRIES = 2

    val ARABIC_LOCALE_CANDIDATES: List<String> = listOf(
        "ar-SA",
        "ar",
        "ar-EG",
        "ar-AE",
        "ar-JO",
        "ar-001"
    )

    fun decide(
        errorCode: Int,
        consecutiveSilence: Int,
        consecutiveRateLimits: Int,
        consecutiveOtherErrors: Int,
        sessionOfflineFlag: Boolean,
        isInternetAvailable: Boolean = true,
        hasMoreLocaleOrProviderFallbacks: Boolean = false,
        isOfflineArabicModelInstalled: Boolean? = null,
        activeProviderName: String = "",
        activeLocale: String = "ar-SA",
        continuousKeepAlive: Boolean = false
    ): SpeechErrorDecision {
        val providerTag = activeProviderName.takeIf { it.isNotBlank() } ?: "Android RecognitionService"
        return when (errorCode) {
            // Normal silence/pause or recognition timeout during recitation
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                if (continuousKeepAlive) {
                    // User wants continuous mic that NEVER cuts off until they explicitly stop it.
                    // Keep restart delay near-zero so no syllables are missed; only recycle after 6+ consecutive silent errors.
                    val restartDelay = CONTINUOUS_FAST_RESTART_MS
                    val recreate = consecutiveSilence >= 6
                    SpeechErrorDecision(
                        action = SpeechErrorAction.RESTART_AFTER_DELAY,
                        reason = SpeechErrorReason.NONE,
                        delayMs = restartDelay,
                        destroyRecognizerFirst = recreate,
                        statusNoteAr = "الميكروفون يعمل باستمرار دون انقطاع — واصل التلاوة متى شئت...",
                        statusNoteEn = "Microphone continuously active — keep reciting whenever ready..."
                    )
                } else if (consecutiveSilence >= MAX_CONSECUTIVE_SILENCE_TIMEOUTS) {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.PAUSE_CLEANLY,
                        reason = SpeechErrorReason.RECOGNITION_TIMEOUT,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "انتهت مهلة الاستماع لعدم سماع صوت واضح — اضغط «استئناف» أو «إعادة المحاولة» عند متابعة التلاوة.",
                        statusNoteEn = "Recognition timed out due to silence — tap Resume or Retry when continuing recitation."
                    )
                } else {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.RESTART_AFTER_DELAY,
                        reason = SpeechErrorReason.RECOGNITION_TIMEOUT,
                        delayMs = MIN_SESSION_SPACING_MS + (consecutiveSilence * 500L),
                        destroyRecognizerFirst = false,
                        statusNoteAr = "في انتظار متابعة التلاوة بوضوح...",
                        statusNoteEn = "Waiting for clear Arabic recitation..."
                    )
                }
            }

            // CRITICAL FIX FOR ERROR 10 (SpeechRecognizer.ERROR_TOO_MANY_REQUESTS)
            ERROR_TOO_MANY_REQUESTS -> {
                if (!continuousKeepAlive && consecutiveRateLimits >= MAX_RATE_LIMIT_RETRIES) {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.PAUSE_CLEANLY,
                        reason = SpeechErrorReason.RATE_LIMITED,
                        destroyRecognizerFirst = true,
                        isRateLimited = true,
                        statusNoteAr = "تم إيقاف التعرف التلقائي مؤقتاً لتفادي حد النظام (خطأ 10). تم حفظ النص — انتظر لحظة ثم اضغط «استئناف» أو استخدم التسجيل الصوتي.",
                        statusNoteEn = "Auto speech recognition paused to respect Android rate limit (Error 10). Transcript preserved — wait a moment and tap Resume, or use Audio Recorder."
                    )
                } else {
                    val backoffMs = when (consecutiveRateLimits) {
                        0 -> 2500L
                        1 -> 5000L
                        else -> 8000L
                    }
                    SpeechErrorDecision(
                        action = SpeechErrorAction.RESTART_AFTER_DELAY,
                        reason = SpeechErrorReason.RATE_LIMITED,
                        delayMs = backoffMs,
                        destroyRecognizerFirst = true,
                        isRateLimited = true,
                        statusNoteAr = "تهدئة سريعة لمحرك الصوت (${backoffMs / 1000} ث) ثم متابعة تلقائية...",
                        statusNoteEn = "Brief speech engine cooldown (${backoffMs / 1000}s) before resuming automatically..."
                    )
                }
            }

            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                if (!continuousKeepAlive && consecutiveOtherErrors >= 3) {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.PAUSE_CLEANLY,
                        reason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "محرك الصوت مشغول حالياً — تم الإيقاف المؤقت مع حفظ النص. اضغط استئناف بعد لحظة.",
                        statusNoteEn = "Speech recognizer busy — paused cleanly with transcript saved. Tap Resume shortly."
                    )
                } else {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.RESTART_AFTER_DELAY,
                        reason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                        delayMs = if (continuousKeepAlive) 600L else (1800L + (consecutiveOtherErrors * 800L)),
                        destroyRecognizerFirst = true,
                        statusNoteAr = "الميكروفون جاهز — جارٍ مواصلة الاستماع...",
                        statusNoteEn = "Reconnecting microphone seamlessly..."
                    )
                }
            }

            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                SpeechErrorDecision(
                    action = SpeechErrorAction.STOP_WITH_ERROR,
                    reason = SpeechErrorReason.PERMISSION_DENIED,
                    destroyRecognizerFirst = true,
                    statusNoteAr = "تم رفض إذن الميكروفون. يرجى تفعيله من إعدادات التطبيق.",
                    statusNoteEn = "Microphone permission was denied. Please grant it in app settings.",
                    errorMessageAr = "إذن الميكروفون مرفوض.",
                    errorMessageEn = "Microphone permission denied."
                )
            }

            SpeechRecognizer.ERROR_AUDIO -> {
                if (continuousKeepAlive) {
                    val backoff = if (consecutiveOtherErrors < 3) 350L else 900L
                    SpeechErrorDecision(
                        action = SpeechErrorAction.RESTART_AFTER_DELAY,
                        reason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                        delayMs = backoff,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "إعادة ربط فورية للميكروفون...",
                        statusNoteEn = "Reconnecting microphone seamlessly..."
                    )
                } else {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.PAUSE_CLEANLY,
                        reason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "الميكروفون مشغول أو تعذّر التقاط الصوت. أغلق أي تسجيل آخر ثم اضغط استئناف.",
                        statusNoteEn = "Microphone busy or audio capture error. Stop any other recording then tap Resume.",
                        errorMessageAr = "تعذّر فتح الميكروفون (خطأ صوتي).",
                        errorMessageEn = "Audio capture error."
                    )
                }
            }

            // CRITICAL FIX FOR ERROR 12 (ERROR_LANGUAGE_NOT_SUPPORTED) & ERROR 13 (ERROR_LANGUAGE_UNAVAILABLE):
            // NEVER treat Error 12 as proof that the internet is disconnected!
            ERROR_LANGUAGE_NOT_SUPPORTED,
            ERROR_LANGUAGE_UNAVAILABLE -> {
                when {
                    // Offline-only mode requested, but offline Arabic model isn't installed -> switch to online if internet exists!
                    sessionOfflineFlag && isInternetAvailable -> {
                        SpeechErrorDecision(
                            action = SpeechErrorAction.SWITCH_TO_HYBRID_AND_RESTART,
                            reason = SpeechErrorReason.OFFLINE_PACK_MISSING,
                            delayMs = MIN_SESSION_SPACING_MS,
                            destroyRecognizerFirst = true,
                            statusNoteAr = "حزمة اللغة العربية دون إنترنت غير مثبّتة — تم التحويل تلقائياً إلى التعرف الصوتي العربي عبر الإنترنت.",
                            statusNoteEn = "Offline Arabic language pack is not installed — switched automatically to online Arabic recognition."
                        )
                    }

                    // Offline mode requested (or forced) AND internet is unavailable -> report missing offline pack honestly
                    sessionOfflineFlag && !isInternetAvailable -> {
                        SpeechErrorDecision(
                            action = SpeechErrorAction.STOP_WITH_ERROR,
                            reason = SpeechErrorReason.OFFLINE_PACK_MISSING,
                            destroyRecognizerFirst = true,
                            statusNoteAr = "حزمة اللغة العربية دون إنترنت غير مثبّتة ولا يوجد اتصال بالإنترنت حالياً. يمكنك استخدام التسجيل الصوتي لتلاوتك دون إنترنت.",
                            statusNoteEn = "Offline Arabic language pack is missing and there is no internet connection. You can use the Audio Recorder fallback to record and review your recitation.",
                            errorMessageAr = "حزمة العربية دون إنترنت غير مثبّتة (رمز $errorCode).",
                            errorMessageEn = "Offline Arabic pack missing (code $errorCode)."
                        )
                    }

                    // Online mode hit Error 12/13 -> try fallback Arabic locales (ar-SA -> ar -> ar-EG...) or alternate provider!
                    hasMoreLocaleOrProviderFallbacks -> {
                        SpeechErrorDecision(
                            action = SpeechErrorAction.TRY_NEXT_LOCALE_OR_PROVIDER,
                            reason = SpeechErrorReason.ARABIC_UNSUPPORTED,
                            delayMs = MIN_SESSION_SPACING_MS,
                            destroyRecognizerFirst = true,
                            statusNoteAr = "جارٍ تجربة صيغة لغة عربية أخرى أو مزوّد تعرّف صوتي متاح عبر الإنترنت...",
                            statusNoteEn = "Trying alternate Arabic locale or online speech provider..."
                        )
                    }

                    // Online mode exhausted fallbacks AND internet is actually disconnected
                    !isInternetAvailable -> {
                        val offlineNoteAr = if (isOfflineArabicModelInstalled == false) {
                            "لا يوجد اتصال بالإنترنت ولا تتوفر حزمة عربية دون إنترنت."
                        } else {
                            "الاتصال بالإنترنت غير متوفر حالياً للتعرّف الصوتي عبر الإنترنت."
                        }
                        val offlineNoteEn = if (isOfflineArabicModelInstalled == false) {
                            "No internet connection and no offline Arabic speech model is installed."
                        } else {
                            "Internet connection is unavailable for online Arabic speech recognition."
                        }
                        SpeechErrorDecision(
                            action = SpeechErrorAction.STOP_WITH_ERROR,
                            reason = SpeechErrorReason.NO_INTERNET,
                            destroyRecognizerFirst = true,
                            statusNoteAr = "$offlineNoteAr يمكنك استخدام التسجيل الصوتي كبديل.",
                            statusNoteEn = "$offlineNoteEn Use the Audio Recorder fallback instead.",
                            errorMessageAr = "لا يوجد اتصال بالإنترنت (رمز $errorCode).",
                            errorMessageEn = "Internet unavailable (code $errorCode)."
                        )
                    }

                    // Internet IS available, yet the installed recognition provider rejected all Arabic locales (Error 12/13)
                    else -> {
                        SpeechErrorDecision(
                            action = SpeechErrorAction.STOP_WITH_ERROR,
                            reason = SpeechErrorReason.ARABIC_UNSUPPORTED,
                            destroyRecognizerFirst = true,
                            statusNoteAr = "الاتصال بالإنترنت متوفر، لكن مزوّد التعرف الصوتي المثبّت ($providerTag) لا يدعم اللغة العربية ($activeLocale). جرّب «إملاء النظام» أو «التسجيل الصوتي» أو ثبّت خدمات Google للتعرف الصوتي.",
                            statusNoteEn = "Internet is connected, but the installed speech provider ($providerTag) does not support Arabic ($activeLocale). Try System Voice Input, install Google Speech Services, or use the Audio Recorder fallback.",
                            errorMessageAr = "اللغة العربية غير مدعومة لدى مزوّد التعرف الصوتي (رمز $errorCode).",
                            errorMessageEn = "Arabic language unsupported by $providerTag (SpeechRecognizer code $errorCode)."
                        )
                    }
                }
            }

            // True Network / Server failures — distinct from Error 12 language support!
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
            SpeechRecognizer.ERROR_SERVER -> {
                if (!isInternetAvailable) {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.STOP_WITH_ERROR,
                        reason = SpeechErrorReason.NO_INTERNET,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "انقطع الاتصال بالإنترنت أثناء التعرّف الصوتي العربي. تحقق من الشبكة ثم أعد المحاولة أو استخدم التسجيل الصوتي.",
                        statusNoteEn = "Internet connection is unavailable for online Arabic recognition. Check your network and retry, or use Audio Recorder.",
                        errorMessageAr = "لا يوجد اتصال بالإنترنت (رمز $errorCode).",
                        errorMessageEn = "Internet connection unavailable (code $errorCode)."
                    )
                } else if (!continuousKeepAlive && consecutiveOtherErrors >= 1) {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.STOP_WITH_ERROR,
                        reason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "فشل مؤقت من مزوّد التعرف الصوتي عبر الشبكة ($providerTag). يمكنك إعادة المحاولة أو استخدام التسجيل الصوتي.",
                        statusNoteEn = "Temporary network or provider error from $providerTag. Tap Retry or use Audio Recorder.",
                        errorMessageAr = "خطأ شبكة أو خادم في مزوّد الصوت (رمز $errorCode).",
                        errorMessageEn = "Network or provider failure (SpeechRecognizer code $errorCode)."
                    )
                } else if (continuousKeepAlive) {
                    val backoff = (450L + (consecutiveOtherErrors.coerceAtMost(5) * 200L)).coerceAtMost(1500L)
                    SpeechErrorDecision(
                        action = SpeechErrorAction.RESTART_AFTER_DELAY,
                        reason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                        delayMs = backoff,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "الميكروفون مستمر — جارٍ تثبيت الاتصال بمزوّد الصوت...",
                        statusNoteEn = "Reconnecting continuously to speech provider..."
                    )
                } else {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.RESTART_AFTER_DELAY,
                        reason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                        delayMs = 2000L,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "إعادة الاتصال السريع بمزوّد التعرّف الصوتي العربي...",
                        statusNoteEn = "Reconnecting to online Arabic speech provider..."
                    )
                }
            }

            else -> {
                if (!continuousKeepAlive && consecutiveOtherErrors >= 2) {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.PAUSE_CLEANLY,
                        reason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "توقف التعرف الصوتي مؤقتاً بسبب خطأ في المزوّد (رمز $errorCode) مع حفظ النص. يمكنك إعادة المحاولة أو استخدام التسجيل الصوتي.",
                        statusNoteEn = "Speech recognition paused due to provider error (code $errorCode) with transcript preserved. Tap Retry or use Audio Recorder.",
                        errorMessageAr = "خطأ في مزوّد التعرف الصوتي (رمز $errorCode).",
                        errorMessageEn = "Speech provider error (code $errorCode)."
                    )
                } else {
                    SpeechErrorDecision(
                        action = SpeechErrorAction.RESTART_AFTER_DELAY,
                        reason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                        delayMs = if (continuousKeepAlive) 600L else 2000L,
                        destroyRecognizerFirst = true,
                        statusNoteAr = "إعادة تهيئة سريعة للميكروفون...",
                        statusNoteEn = "Reinitializing microphone..."
                    )
                }
            }
        }
    }
}

/**
 * Online-first, resilient Arabic Speech-to-Text & Live Quran Recitation Listener.
 *
 * Key repairs:
 * - Queries installed Android `RecognitionService` providers via `PackageManager` and prefers
 *   online-capable providers (e.g., Google Speech Services) over stub/on-device-only recognizers.
 * - Probes real Arabic online & offline support via API 33+ `SpeechRecognizer.checkRecognitionSupport`
 *   and real internet connectivity via `ConnectivityManager`.
 * - Removes `EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE = true` and omits `EXTRA_PREFER_OFFLINE` in online
 *   mode (the primary configuration bugs that triggered `ERROR_LANGUAGE_NOT_SUPPORTED` code 12).
 * - Automatically steps through Arabic locales (`ar-SA`, `ar`, `ar-EG`, `ar-AE`, `ar-JO`, `ar-001`)
 *   and alternate installed recognition providers if Error 12 occurs before reporting unsupported.
 * - Never fabricates text or treats empty recognition results as success.
 */
class QuranLiveRecitationListener(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val beepSuppressor = RestartBeepSuppressor(appContext, mainHandler)
    private val trackerEngine = QuranVerseTrackerEngine()
    private var speechRecognizer: SpeechRecognizer? = null
    private var shouldKeepListening = false
    private var continuousKeepAliveMode = true
    private var segmentedSessionUnsupported = false
    private var isPaused = false
    private var isSessionRunning = false
    private var hasReceivedReadyForSpeech = false
    private var activeSessionUsesSegmented = false
    private var preferOfflineMode = false
    private var sessionOfflineFlag = false
    private var consecutiveErrors = 0
    private var consecutiveSilenceTimeouts = 0
    private var consecutiveRateLimits = 0
    private var sessionCountOnInstance = 0
    private var lastSessionStartMs = 0L
    private var lastCallbackHeartbeatMs = 0L
    private var lastSpeechEndMs = 0L
    private var sessionEndOfSpeechMs = 0L
    private var transcriptRevisionCounter = 0L
    private var pendingRestart = false
    private var pendingRestartBypassSpacing = false
    private var lastPartialHypotheses: List<String> = emptyList()
    @Volatile
    private var suppressRecognitionUntilMs = 0L
    @Volatile
    private var echoCueFilterUntilMs = 0L
    @Volatile
    private var activeEchoCueWords: Set<String> = emptySet()

    private var candidateProviders: List<RecognitionProviderInfo> = emptyList()
    private var activeProviderIndex: Int = 0
    private var candidateLocales: List<String> = SpeechErrorRecoveryPolicy.ARABIC_LOCALE_CANDIDATES
    private var activeLocaleIndex: Int = 0

    // Dedicated Runnables so restarting never cancels the watchdog or beep restore
    private val restartRunnable = Runnable {
        pendingRestart = false
        if (shouldKeepListening && !isPaused && !isSessionRunning) {
            startRecognizerSession(bypassMinSpacing = pendingRestartBypassSpacing)
        }
    }

    private val watchdogRunnable: Runnable = object : Runnable {
        override fun run() {
            if (!shouldKeepListening || isPaused) return
            val now = System.currentTimeMillis()
            if (isSessionRunning) {
                val sinceStart = now - lastSessionStartMs
                val sinceHeartbeat = now - lastCallbackHeartbeatMs
                val stalledStartup = !hasReceivedReadyForSpeech && sinceStart >= WATCHDOG_READY_TIMEOUT_MS
                // Never kill a healthy Android 13+ segmented mic just because the reciter paused after onEndOfSpeech
                val stalledFinalize = !activeSessionUsesSegmented &&
                    sessionEndOfSpeechMs > 0L &&
                    (now - sessionEndOfSpeechMs) >= WATCHDOG_FINALIZE_TIMEOUT_MS
                val deadBinder = hasReceivedReadyForSpeech && sinceHeartbeat >= WATCHDOG_HEARTBEAT_TIMEOUT_MS
                if (stalledStartup || stalledFinalize || deadBinder) {
                    // Preserve any spoken partial words before silently recycling the zombie recognizer
                    flushPendingPartials()
                    beepSuppressor.muteTemporarily()
                    destroyRecognizer(restoreBeep = false)
                    _state.value = _state.value.copy(
                        status = if (_state.value.status == LiveRecitationStatus.MATCHED) LiveRecitationStatus.MATCHED
                        else LiveRecitationStatus.LISTENING,
                        isContinuousSessionActive = true,
                        statusNoteAr = "الميكروفون يعمل باستمرار — تم إنعاش الجلسة بسلاسة...",
                        statusNoteEn = "Continuous mic active — seamlessly refreshed session..."
                    )
                    scheduleRestart(delayMs = SpeechErrorRecoveryPolicy.CONTINUOUS_FAST_RESTART_MS, bypassMinSpacing = true)
                }
            } else if (!pendingRestart && consecutiveRateLimits == 0 && (now - lastSessionStartMs) >= 1800L) {
                // Recovery safety net if neither onResults nor onError scheduled a restart
                scheduleRestart(delayMs = SpeechErrorRecoveryPolicy.CONTINUOUS_FAST_RESTART_MS, bypassMinSpacing = true)
            }
            mainHandler.postDelayed(this, WATCHDOG_INTERVAL_MS)
        }
    }

    // Optional deterministic hooks used strictly by JVM/Robolectric unit tests
    private var testNetworkOverride: (() -> Boolean)? = null
    private var testProvidersOverride: (() -> List<RecognitionProviderInfo>)? = null
    private var testServiceAvailableOverride: (() -> Boolean)? = null
    private var testPermissionOverride: (() -> Boolean)? = null
    private var testOfflineArabicInstalledOverride: Boolean? = null

    private var cachedCapabilities: ArabicSttCapabilities = ArabicSttCapabilities()

    private val accumulatedSegments = mutableListOf<String>()

    private val _state = MutableStateFlow(LiveRecitationState())
    val state: StateFlow<LiveRecitationState> = _state.asStateFlow()

    fun setContinuousKeepAlive(enabled: Boolean) {
        continuousKeepAliveMode = enabled
    }

    /**
     * Temporarily ignores recognized speech callbacks while the app's own mistake chime
     * or Arabic TTS coach is speaking out loud, preventing self-echo loops.
     */
    fun suppressInputTemporarily(durationMs: Long) {
        if (durationMs <= 0L) return
        val until = System.currentTimeMillis() + durationMs.coerceAtMost(2000L)
        if (until > suppressRecognitionUntilMs) {
            suppressRecognitionUntilMs = until
        }
        lastPartialHypotheses = emptyList()
    }

    /**
     * Smart echo filter: strips ONLY the spoken Arabic coaching cue words (e.g. "انتبه", "تجاوزت")
     * during the brief TTS window so the reciter's own Quranic words are NEVER dropped.
     */
    fun suppressEchoCues(cueWords: List<String>, durationMs: Long = 1400L) {
        if (durationMs <= 0L || cueWords.isEmpty()) return
        val normalized = cueWords.map { normalizeCueWord(it) }.filter { it.isNotEmpty() }.toSet()
        if (normalized.isEmpty()) return
        activeEchoCueWords = activeEchoCueWords + normalized
        val until = System.currentTimeMillis() + durationMs.coerceAtMost(2200L)
        if (until > echoCueFilterUntilMs) {
            echoCueFilterUntilMs = until
        }
    }

    private fun normalizeCueWord(word: String): String = buildString {
        for (ch in word.trim()) {
            val code = ch.code
            if (code in 0x064B..0x065F || code == 0x0670 || code in 0x06D6..0x06ED || ch == 'ـ') continue
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                'ة' -> append('ه')
                'ى' -> append('ي')
                else -> if (ch.isLetter()) append(ch)
            }
        }
    }

    private fun filterEchoCueWords(matches: List<String>): List<String> {
        val now = System.currentTimeMillis()
        if (now >= echoCueFilterUntilMs || activeEchoCueWords.isEmpty()) {
            if (now >= echoCueFilterUntilMs && activeEchoCueWords.isNotEmpty()) {
                activeEchoCueWords = emptySet()
            }
            return matches
        }
        val cues = activeEchoCueWords
        return matches.mapNotNull { line ->
            val filtered = line.split(Regex("\\s+"))
                .filter { tok ->
                    val norm = normalizeCueWord(tok)
                    norm.isNotEmpty() && !cues.contains(norm)
                }
                .joinToString(" ")
                .trim()
            filtered.takeIf { it.isNotEmpty() }
        }
    }

    private fun startWatchdog() {
        mainHandler.removeCallbacks(watchdogRunnable)
        mainHandler.postDelayed(watchdogRunnable, WATCHDOG_INTERVAL_MS)
    }

    private fun stopWatchdog() {
        mainHandler.removeCallbacks(watchdogRunnable)
    }

    private fun cancelScheduledRestart() {
        pendingRestart = false
        mainHandler.removeCallbacks(restartRunnable)
    }

    private fun flushPendingPartials() {
        if (lastPartialHypotheses.isEmpty()) return
        if (System.currentTimeMillis() < suppressRecognitionUntilMs) {
            lastPartialHypotheses = emptyList()
            return
        }
        val toCommit = filterEchoCueWords(lastPartialHypotheses)
        lastPartialHypotheses = emptyList()
        if (toCommit.isNotEmpty()) {
            handleHypotheses(toCommit, isFinal = true)
        }
    }

    fun hasMicrophonePermission(): Boolean {
        testPermissionOverride?.let { return it() }
        return ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun isSpeechServiceAvailable(): Boolean {
        testServiceAvailableOverride?.let { return it() }
        val apiAvail = runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }.getOrDefault(false)
        if (apiAvail) return true
        return queryInstalledRecognitionProviders().isNotEmpty()
    }

    fun isInternetConnected(): Boolean {
        testNetworkOverride?.let { return it() }
        return runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching false
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            if (!hasInternet) return@runCatching false
            val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
            if (isRobolectric) true else caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    /**
     * Queries Android `PackageManager` for all installed `RecognitionService` providers and ranks
     * known online-capable Arabic providers (Google Speech Recognition & Synthesis, Google App) first.
     */
    fun queryInstalledRecognitionProviders(): List<RecognitionProviderInfo> {
        testProvidersOverride?.let { return it() }
        return runCatching {
            val pm = appContext.packageManager ?: return@runCatching emptyList()
            val queryIntent = Intent(RecognitionService.SERVICE_INTERFACE)
            @Suppress("DEPRECATION")
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentServices(queryIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                pm.queryIntentServices(queryIntent, 0)
            }
            resolved.mapNotNull { info ->
                val svc = info.serviceInfo ?: return@mapNotNull null
                val pkg = svc.packageName ?: return@mapNotNull null
                val cls = svc.name ?: return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg).ifBlank { pkg }
                val isPreferredOnline = PREFERRED_ONLINE_PACKAGES.any { pkg.equals(it, ignoreCase = true) }
                RecognitionProviderInfo(
                    packageName = pkg,
                    serviceName = cls,
                    label = label,
                    isPreferredOnlineProvider = isPreferredOnline
                )
            }.sortedWith(
                compareByDescending<RecognitionProviderInfo> { it.isPreferredOnlineProvider }
                    .thenBy { providerPriorityRank(it.packageName) }
            )
        }.getOrDefault(emptyList())
    }

    /**
     * Inspects current recognition service availability, installed providers, and internet connectivity.
     */
    fun inspectCapabilities(): ArabicSttCapabilities {
        val providers = queryInstalledRecognitionProviders()
        val serviceAvail = isSpeechServiceAvailable()
        val internet = isInternetConnected()
        val selected = providers.firstOrNull()
        val offlineInstalled = testOfflineArabicInstalledOverride ?: cachedCapabilities.isArabicOfflineInstalled
        val caps = cachedCapabilities.copy(
            serviceAvailable = serviceAvail,
            isInternetAvailable = internet,
            selectedProvider = selected,
            installedProviders = providers,
            isArabicOfflineInstalled = offlineInstalled
        )
        cachedCapabilities = caps
        return caps
    }

    fun setPreferOffline(preferOffline: Boolean) {
        preferOfflineMode = preferOffline
        sessionOfflineFlag = preferOffline
        _state.value = _state.value.copy(
            isOfflinePreferred = preferOffline,
            usingOnlineMode = !preferOffline
        )
    }

    /**
     * Builds an Android `RecognizerIntent` properly configured for Arabic speech recognition.
     *
     * CRITICAL FIX:
     * - Omits `EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE` (which caused Error 12 on Google/AOSP services).
     * - Omits `EXTRA_PREFER_OFFLINE` in online mode so online providers route to cloud Arabic STT.
     * - Sets `EXTRA_CALLING_PACKAGE`, `EXTRA_LANGUAGE`, `EXTRA_LANGUAGE_PREFERENCE`, and `EXTRA_PARTIAL_RESULTS`.
     */
    fun buildRecognizerIntent(
        locale: String = activeLocale(),
        preferOffline: Boolean = sessionOfflineFlag
    ): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // Maximum continuous silence & minimum window lengths so pauses/breaths/tajweed NEVER cut off the mic
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 600_000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 600_000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 600_000L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                putExtra(RecognizerIntent.EXTRA_MASK_OFFENSIVE_WORDS, false)
                if (continuousKeepAliveMode && !segmentedSessionUnsupported) {
                    // Android 13+ continuous segmented session keeps ONE open mic session without closing/beeping
                    putExtra(
                        RecognizerIntent.EXTRA_SEGMENTED_SESSION,
                        RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS
                    )
                }
            }
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
    }

    /**
     * Builds a system RecognizerIntent for voice dictation via ActivityResultLauncher.
     * Uses online Arabic recognition by default and never passes Error-12-triggering strict flags.
     */
    fun buildSystemSpeechIntent(promptAr: String = "اتلُ الآيات الآن بوضوح"): Intent {
        val locale = activeLocale()
        val knownOfflineInstalled = testOfflineArabicInstalledOverride ?: cachedCapabilities.isArabicOfflineInstalled
        val offlineOnly = preferOfflineMode && (knownOfflineInstalled != false)
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_PROMPT, promptAr)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            if (offlineOnly) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
    }

    fun loadSurahContext(surahNumber: Int, verses: List<QuranVerse>, initialAyah: Int? = null) {
        trackerEngine.loadSurahVerses(surahNumber, verses, initialAyah)
        val anchorAyah = initialAyah ?: verses.firstOrNull()?.numberInSurah
        val anchorPage = verses.firstOrNull { it.numberInSurah == anchorAyah }?.pageNumber
            ?: verses.firstOrNull()?.pageNumber
        _state.value = _state.value.copy(
            trackedSurah = surahNumber,
            trackedAyah = anchorAyah,
            trackedPage = anchorPage,
            crossSurahJumpTarget = null
        )
    }

    fun clearCrossSurahJumpTarget() {
        _state.value = _state.value.copy(crossSurahJumpTarget = null)
    }

    fun clearTranscript() {
        accumulatedSegments.clear()
        lastPartialHypotheses = emptyList()
        lastSpeechEndMs = 0L
        sessionEndOfSpeechMs = 0L
        _state.value = _state.value.copy(
            heardText = "",
            committedTranscript = "",
            accumulatedTranscript = "",
            latestHypotheses = emptyList(),
            isLatestResultFinal = false,
            pauseCount = 0,
            longestPauseMs = 0L,
            lastErrorCode = null,
            errorReason = SpeechErrorReason.NONE,
            hasReceivedEmptyResult = false,
            isRateLimited = false,
            errorMessageAr = "",
            errorMessageEn = ""
        )
    }

    /**
     * Injects recognized Arabic text (e.g. from RecognizerIntent Activity fallback or unit tests)
     * directly into the live tracking & accumulated transcript pipeline.
     * Rejects empty/whitespace strings so empty transcripts are never reported as successful.
     */
    fun injectRecognizedText(text: String, isFinal: Boolean = true) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            handleEmptyRecognitionResult()
            return
        }
        handleHypotheses(listOf(cleaned), isFinal = isFinal)
    }

    fun retryListening(resetTranscript: Boolean = false) {
        startListening(resetTranscript = resetTranscript, initialDelayMs = 0L)
    }

    fun startListening(resetTranscript: Boolean = false, initialDelayMs: Long = 0L) {
        val internetAvailable = isInternetConnected()
        val providers = queryInstalledRecognitionProviders()
        val activeProviderLabel = providers.firstOrNull()?.label ?: "Android SpeechRecognizer"

        if (!hasMicrophonePermission()) {
            _state.value = _state.value.copy(
                status = LiveRecitationStatus.ERROR,
                errorReason = SpeechErrorReason.PERMISSION_DENIED,
                isInternetAvailable = internetAvailable,
                activeProviderName = activeProviderLabel,
                lastErrorCode = SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
                statusNoteAr = "يرجى منح إذن الميكروفون لتشغيل التعرف الصوتي.",
                statusNoteEn = "Microphone permission is required for speech recognition.",
                errorMessageAr = "إذن الميكروفون غير ممنوح.",
                errorMessageEn = "Microphone permission denied."
            )
            return
        }

        if (!isSpeechServiceAvailable()) {
            _state.value = _state.value.copy(
                status = LiveRecitationStatus.ERROR,
                errorReason = SpeechErrorReason.SERVICE_UNAVAILABLE,
                isInternetAvailable = internetAvailable,
                activeProviderName = "",
                lastErrorCode = null,
                statusNoteAr = "لا توجد خدمة تعرّف صوتي (RecognitionService) مثبّتة على هذا الجهاز. يمكنك استخدام التسجيل الصوتي لتلاوتك كبديل.",
                statusNoteEn = "No Android speech recognition service is installed on this device. Use the Audio Recorder fallback to record and review your recitation.",
                errorMessageAr = "خدمة التعرف الصوتي غير متوفرة على الجهاز.",
                errorMessageEn = "Speech recognition service unavailable on this device."
            )
            return
        }

        // Offline-only requested or internet disconnected: verify offline Arabic model before claiming offline STT works!
        val knownOfflineInstalled = testOfflineArabicInstalledOverride ?: cachedCapabilities.isArabicOfflineInstalled
        if (!internetAvailable && knownOfflineInstalled == false) {
            _state.value = _state.value.copy(
                status = LiveRecitationStatus.ERROR,
                errorReason = SpeechErrorReason.NO_INTERNET,
                isInternetAvailable = false,
                usingOnlineMode = false,
                isArabicOfflineModelInstalled = false,
                activeProviderName = activeProviderLabel,
                statusNoteAr = "لا يوجد اتصال بالإنترنت وحزمة اللغة العربية دون إنترنت غير مثبّتة. يمكنك استخدام التسجيل الصوتي لتلاوتك دون إنترنت.",
                statusNoteEn = "Internet is unavailable and no offline Arabic speech model is installed. Use the Audio Recorder fallback to record your recitation.",
                errorMessageAr = "الاتصال بالإنترنت غير متوفر وحزمة العربية دون إنترنت غير مثبّتة.",
                errorMessageEn = "No internet connection and offline Arabic pack missing."
            )
            return
        }

        if (resetTranscript) {
            accumulatedSegments.clear()
            lastPartialHypotheses = emptyList()
            lastSpeechEndMs = 0L
            sessionEndOfSpeechMs = 0L
        }

        cancelScheduledRestart()
        stopWatchdog()
        candidateProviders = providers
        activeProviderIndex = 0
        candidateLocales = buildOrderedLocaleCandidates()
        activeLocaleIndex = 0
        shouldKeepListening = true
        segmentedSessionUnsupported = false
        isPaused = false
        consecutiveErrors = 0
        consecutiveSilenceTimeouts = 0
        consecutiveRateLimits = 0
        sessionCountOnInstance = 0
        startWatchdog()
        // Prefer online when internet is available unless user explicitly requested offline AND offline pack isn't known missing
        sessionOfflineFlag = when {
            !internetAvailable -> true
            preferOfflineMode && knownOfflineInstalled != false -> true
            else -> false
        }
        trackerEngine.resetTrackingState()

        val currentLocale = activeLocale()
        val providerName = activeProvider()?.label ?: "Android SpeechRecognizer"
        _state.value = _state.value.copy(
            status = LiveRecitationStatus.LISTENING,
            errorReason = SpeechErrorReason.NONE,
            isContinuousSessionActive = true,
            isOfflinePreferred = preferOfflineMode,
            isOfflineFallbackUsed = false,
            usingOnlineMode = !sessionOfflineFlag,
            isInternetAvailable = internetAvailable,
            activeProviderName = providerName,
            activeLocale = currentLocale,
            isArabicOfflineModelInstalled = knownOfflineInstalled,
            supportedArabicLocales = cachedCapabilities.supportedOnlineArabicLocales,
            hasReceivedEmptyResult = false,
            lastErrorCode = null,
            isRateLimited = false,
            heardText = if (resetTranscript) "" else _state.value.heardText,
            committedTranscript = if (resetTranscript) "" else _state.value.committedTranscript,
            accumulatedTranscript = if (resetTranscript) "" else _state.value.accumulatedTranscript,
            latestHypotheses = if (resetTranscript) emptyList() else _state.value.latestHypotheses,
            isLatestResultFinal = false,
            pauseCount = if (resetTranscript) 0 else _state.value.pauseCount,
            longestPauseMs = if (resetTranscript) 0L else _state.value.longestPauseMs,
            errorMessageAr = "",
            errorMessageEn = "",
            statusNoteAr = if (sessionOfflineFlag) {
                "الميكروفون يعمل باستمرار (وضع دون إنترنت · $currentLocale) — اتلُ الآن..."
            } else {
                "الميكروفون يعمل باستمرار ($providerName · $currentLocale) — اتلُ الآن..."
            },
            statusNoteEn = if (sessionOfflineFlag) {
                "Continuous microphone active (offline · $currentLocale) — start reciting..."
            } else {
                "Continuous microphone active ($providerName · $currentLocale) — start reciting..."
            }
        )

        val elapsedSinceLastStart = System.currentTimeMillis() - lastSessionStartMs
        val minSpacing = if (continuousKeepAliveMode && consecutiveRateLimits == 0) {
            SpeechErrorRecoveryPolicy.CONTINUOUS_FAST_RESTART_MS
        } else {
            SpeechErrorRecoveryPolicy.MIN_SESSION_SPACING_MS
        }
        val cooldownNeeded = (minSpacing - elapsedSinceLastStart).coerceAtLeast(initialDelayMs)
        if (cooldownNeeded > 0L) {
            pendingRestart = true
            pendingRestartBypassSpacing = continuousKeepAliveMode
            mainHandler.postDelayed(restartRunnable, cooldownNeeded)
        } else {
            pendingRestart = true
            pendingRestartBypassSpacing = continuousKeepAliveMode
            mainHandler.post(restartRunnable)
        }
    }

    fun pauseListening() {
        isPaused = true
        isSessionRunning = false
        hasReceivedReadyForSpeech = false
        sessionEndOfSpeechMs = 0L
        cancelScheduledRestart()
        stopWatchdog()
        beepSuppressor.restoreNow()
        mainHandler.post {
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            beepSuppressor.restoreNow()
        }
        _state.value = _state.value.copy(
            status = LiveRecitationStatus.PAUSED,
            isContinuousSessionActive = false,
            rmsLevel = 0f,
            statusNoteAr = "تم إيقاف الاستماع مؤقتاً مع حفظ النص وموضع الآية.",
            statusNoteEn = "Listening paused — transcript and Ayah preserved."
        )
    }

    fun resumeListening() {
        if (!shouldKeepListening) {
            startListening(resetTranscript = false)
            return
        }
        isPaused = false
        consecutiveSilenceTimeouts = 0
        consecutiveRateLimits = 0
        consecutiveErrors = 0
        _state.value = _state.value.copy(
            status = LiveRecitationStatus.LISTENING,
            isContinuousSessionActive = true,
            errorReason = SpeechErrorReason.NONE,
            isRateLimited = false,
            errorMessageAr = "",
            errorMessageEn = "",
            statusNoteAr = "الميكروفون يعمل باستمرار — واصل التلاوة...",
            statusNoteEn = "Continuous microphone active — keep reciting..."
        )
        val elapsed = System.currentTimeMillis() - lastSessionStartMs
        val waitMs = (SpeechErrorRecoveryPolicy.CONTINUOUS_FAST_RESTART_MS - elapsed).coerceAtLeast(0L)
        cancelScheduledRestart()
        startWatchdog()
        pendingRestart = true
        pendingRestartBypassSpacing = true
        if (waitMs > 0L) {
            mainHandler.postDelayed(restartRunnable, waitMs)
        } else {
            mainHandler.post(restartRunnable)
        }
    }

    /**
     * Stops listening cleanly while PRESERVING heardText and accumulatedTranscript so the
     * memorization assessment engine can evaluate the recited passage immediately after stopping.
     */
    fun stopListening(clearTranscript: Boolean = false) {
        shouldKeepListening = false
        isPaused = false
        isSessionRunning = false
        hasReceivedReadyForSpeech = false
        sessionEndOfSpeechMs = 0L
        cancelScheduledRestart()
        stopWatchdog()
        beepSuppressor.restoreNow()
        mainHandler.post { destroyRecognizer(restoreBeep = true) }
        if (clearTranscript) {
            accumulatedSegments.clear()
            lastPartialHypotheses = emptyList()
            lastSpeechEndMs = 0L
        }
        _state.value = _state.value.copy(
            status = LiveRecitationStatus.IDLE,
            isContinuousSessionActive = false,
            errorReason = SpeechErrorReason.NONE,
            rmsLevel = 0f,
            heardText = if (clearTranscript) "" else _state.value.heardText,
            committedTranscript = if (clearTranscript) "" else _state.value.committedTranscript,
            accumulatedTranscript = if (clearTranscript) "" else _state.value.accumulatedTranscript,
            latestHypotheses = if (clearTranscript) emptyList() else _state.value.latestHypotheses,
            crossSurahJumpTarget = null,
            isRateLimited = false,
            statusNoteAr = if (clearTranscript) "" else _state.value.statusNoteAr,
            statusNoteEn = if (clearTranscript) "" else _state.value.statusNoteEn
        )
    }

    private fun activeProvider(): RecognitionProviderInfo? =
        candidateProviders.getOrNull(activeProviderIndex)

    private fun activeLocale(): String =
        candidateLocales.getOrElse(activeLocaleIndex) { "ar-SA" }

    private fun hasMoreLocaleOrProviderFallbacks(): Boolean {
        val moreLocales = activeLocaleIndex + 1 < candidateLocales.size
        val moreProviders = activeProviderIndex + 1 < candidateProviders.size
        return moreLocales || moreProviders
    }

    private fun advanceLocaleOrProviderFallback(): Boolean {
        if (activeLocaleIndex + 1 < candidateLocales.size) {
            activeLocaleIndex += 1
            return true
        }
        if (activeProviderIndex + 1 < candidateProviders.size) {
            activeProviderIndex += 1
            activeLocaleIndex = 0
            return true
        }
        return false
    }

    private fun buildOrderedLocaleCandidates(): List<String> {
        val discovered = (cachedCapabilities.supportedOnlineArabicLocales + cachedCapabilities.installedOfflineArabicLocales)
            .filter { isArabicLocaleTag(it) }
        return (discovered + SpeechErrorRecoveryPolicy.ARABIC_LOCALE_CANDIDATES)
            .distinctBy { it.lowercase() }
    }

    private fun startRecognizerSession(bypassMinSpacing: Boolean = false) {
        if (!shouldKeepListening || isPaused || isSessionRunning) return
        try {
            val now = System.currentTimeMillis()
            val sinceLast = now - lastSessionStartMs
            val effectiveMinSpacing = if (bypassMinSpacing && consecutiveRateLimits == 0) {
                SpeechErrorRecoveryPolicy.CONTINUOUS_FAST_RESTART_MS
            } else {
                SpeechErrorRecoveryPolicy.MIN_SESSION_SPACING_MS
            }
            if (lastSessionStartMs > 0L && sinceLast < effectiveMinSpacing) {
                scheduleRestart(effectiveMinSpacing - sinceLast, bypassMinSpacing = bypassMinSpacing)
                return
            }

            // Never forcibly destroy a healthy continuous SpeechRecognizer instance — doing so creates a dead gap!

            if (speechRecognizer == null) {
                val chosenProvider = activeProvider()
                val created = if (chosenProvider != null) {
                    runCatching {
                        SpeechRecognizer.createSpeechRecognizer(appContext, chosenProvider.componentName())
                    }.getOrNull()
                } else {
                    null
                } ?: SpeechRecognizer.createSpeechRecognizer(appContext)
                speechRecognizer = created.apply {
                    setRecognitionListener(listener)
                }
                sessionCountOnInstance = 0
                probeRecognitionSupportOnApi33(created)
            }

            val locale = activeLocale()
            val providerName = activeProvider()?.label ?: "Android SpeechRecognizer"
            val intent = buildRecognizerIntent(locale = locale, preferOffline = sessionOfflineFlag)
            _state.value = _state.value.copy(
                activeLocale = locale,
                activeProviderName = providerName,
                usingOnlineMode = !sessionOfflineFlag,
                isContinuousSessionActive = true
            )
            // Suppress Android's start/stop chime on seamless restart cycles
            if (continuousKeepAliveMode) {
                beepSuppressor.muteTemporarily(safetyRestoreMs = 1150L)
            }
            isSessionRunning = true
            hasReceivedReadyForSpeech = false
            activeSessionUsesSegmented = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                continuousKeepAliveMode && !segmentedSessionUnsupported
            sessionEndOfSpeechMs = 0L
            lastSessionStartMs = System.currentTimeMillis()
            lastCallbackHeartbeatMs = lastSessionStartMs
            sessionCountOnInstance += 1
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            isSessionRunning = false
            hasReceivedReadyForSpeech = false
            beepSuppressor.restoreNow()
            shouldKeepListening = false
            stopWatchdog()
            _state.value = _state.value.copy(
                status = LiveRecitationStatus.ERROR,
                isContinuousSessionActive = false,
                errorReason = SpeechErrorReason.NETWORK_OR_PROVIDER_FAILURE,
                statusNoteAr = "تعذّر تشغيل خدمة التعرف الصوتي على الجهاز.",
                statusNoteEn = "Unable to start speech recognition service.",
                errorMessageAr = "خطأ في تشغيل SpeechRecognizer (${e.localizedMessage ?: "غير متاح"}).",
                errorMessageEn = "SpeechRecognizer failed to start (${e.localizedMessage ?: "unavailable"})."
            )
        }
    }

    /**
     * Uses Android 13+ (API 33) `SpeechRecognizer.checkRecognitionSupport` asynchronously to discover
     * genuine online & offline Arabic language support without blocking or fabricating capability flags.
     */
    private fun probeRecognitionSupportOnApi33(recognizer: SpeechRecognizer) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        runCatching {
            val probeIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            }
            recognizer.checkRecognitionSupport(
                probeIntent,
                { runnable -> mainHandler.post(runnable) },
                object : RecognitionSupportCallback {
                    override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                        val onlineAr = recognitionSupport.onlineLanguages.filter { isArabicLocaleTag(it) }
                        val installedOfflineAr = recognitionSupport.installedOnDeviceLanguages.filter { isArabicLocaleTag(it) }
                        val pendingOfflineAr = recognitionSupport.pendingOnDeviceLanguages.filter { isArabicLocaleTag(it) }
                        val allSupportedAr = (onlineAr + installedOfflineAr).distinctBy { it.lowercase() }

                        cachedCapabilities = cachedCapabilities.copy(
                            supportedOnlineArabicLocales = onlineAr,
                            installedOfflineArabicLocales = installedOfflineAr,
                            pendingOfflineArabicLocales = pendingOfflineAr,
                            isArabicSupportedOnline = onlineAr.isNotEmpty(),
                            isArabicOfflineInstalled = installedOfflineAr.isNotEmpty()
                        )
                        if (allSupportedAr.isNotEmpty()) {
                            candidateLocales = (allSupportedAr + SpeechErrorRecoveryPolicy.ARABIC_LOCALE_CANDIDATES)
                                .distinctBy { it.lowercase() }
                        }
                        _state.value = _state.value.copy(
                            supportedArabicLocales = allSupportedAr,
                            isArabicOfflineModelInstalled = installedOfflineAr.isNotEmpty()
                        )
                    }

                    override fun onError(error: Int) {
                        // Some providers do not implement checkRecognitionSupport; rely on live recognition callbacks.
                    }
                }
            )
        }
    }

    private fun scheduleRestart(
        delayMs: Long = SpeechErrorRecoveryPolicy.CONTINUOUS_FAST_RESTART_MS,
        bypassMinSpacing: Boolean = false
    ) {
        if (!shouldKeepListening || isPaused) return
        val floor = if (bypassMinSpacing && consecutiveRateLimits == 0) {
            SpeechErrorRecoveryPolicy.CONTINUOUS_FAST_RESTART_MS
        } else {
            SpeechErrorRecoveryPolicy.MIN_SESSION_SPACING_MS
        }
        val safeDelay = delayMs.coerceAtLeast(floor)
        cancelScheduledRestart()
        pendingRestart = true
        pendingRestartBypassSpacing = bypassMinSpacing
        mainHandler.postDelayed(restartRunnable, safeDelay)
    }

    private fun handleEmptyRecognitionResult() {
        _state.value = _state.value.copy(
            status = if (shouldKeepListening) LiveRecitationStatus.UNCERTAIN else _state.value.status,
            hasReceivedEmptyResult = true,
            statusNoteAr = if (continuousKeepAliveMode && shouldKeepListening) {
                "الميكروفون يعمل باستمرار — واصل التلاوة بوضوح..."
            } else {
                "لم يتم التقاط نص عربي واضح — يرجى التلاوة بصوت واضح أو إعادة المحاولة."
            },
            statusNoteEn = if (continuousKeepAliveMode && shouldKeepListening) {
                "Continuous microphone active — keep reciting clearly..."
            } else {
                "No clear Arabic words were recognized — please recite clearly and retry."
            }
        )
    }

    private fun appendCommittedSegment(trimmed: String) {
        if (trimmed.isEmpty()) return
        val last = accumulatedSegments.lastOrNull()
        if (last == trimmed) return
        // Avoid duplicating when Android emits a superset final segment covering the previous partial/segment
        if (last != null && trimmed.startsWith(last) && trimmed.length > last.length) {
            accumulatedSegments[accumulatedSegments.lastIndex] = trimmed
            return
        }
        // Trim 1..3-word exact overlap across quick restart boundaries
        if (last != null) {
            val prevWords = last.split(Regex("\\s+")).filter { it.isNotBlank() }
            val newWords = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
            val maxOverlap = minOf(3, prevWords.size, newWords.size)
            var overlapLen = 0
            for (k in maxOverlap downTo 1) {
                val tail = prevWords.subList(prevWords.size - k, prevWords.size)
                val head = newWords.subList(0, k)
                if (tail == head) {
                    overlapLen = k
                    break
                }
            }
            if (overlapLen > 0) {
                val deduped = newWords.drop(overlapLen).joinToString(" ")
                if (deduped.isNotBlank()) {
                    accumulatedSegments.add(deduped)
                }
                return
            }
        }
        accumulatedSegments.add(trimmed)
    }

    private fun handleHypotheses(hypotheses: List<String>, isFinal: Boolean) {
        val cleanedList = hypotheses.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val bestRaw = cleanedList.firstOrNull()
        if (bestRaw == null) {
            if (isFinal) handleEmptyRecognitionResult()
            return
        }
        consecutiveErrors = 0
        consecutiveSilenceTimeouts = 0
        consecutiveRateLimits = 0
        transcriptRevisionCounter += 1L

        val committedBefore = accumulatedSegments.joinToString(" ")
        if (isFinal) {
            appendCommittedSegment(bestRaw)
        }

        val committedNow = accumulatedSegments.joinToString(" ")
        val combinedTranscript = if (isFinal) {
            committedNow
        } else {
            (accumulatedSegments + bestRaw).filter { it.isNotBlank() }.joinToString(" ")
        }

        var bestDecision = trackerEngine.processTranscript(bestRaw, isFinal)
        if (!bestDecision.isCertain && cleanedList.size > 1) {
            for (alt in cleanedList.drop(1)) {
                val altDec = trackerEngine.processTranscript(alt, isFinal)
                if (altDec.isCertain && altDec.confidence > bestDecision.confidence) {
                    bestDecision = altDec
                    break
                }
            }
        }

        val stateHypotheses = cleanedList.take(5)
        val baseCommittedForTracker = if (isFinal) committedBefore else committedNow

        if (bestDecision.isCrossSurahJump && bestDecision.matchedSurah != null && bestDecision.matchedAyah != null) {
            _state.value = _state.value.copy(
                status = LiveRecitationStatus.MATCHED,
                isContinuousSessionActive = shouldKeepListening && !isPaused,
                errorReason = SpeechErrorReason.NONE,
                hasReceivedEmptyResult = false,
                heardText = bestRaw.take(180),
                committedTranscript = baseCommittedForTracker,
                accumulatedTranscript = combinedTranscript,
                latestHypotheses = stateHypotheses,
                isLatestResultFinal = isFinal,
                transcriptRevision = transcriptRevisionCounter,
                confidence = bestDecision.confidence,
                crossSurahJumpTarget = bestDecision.matchedSurah to bestDecision.matchedAyah,
                isRateLimited = false,
                errorMessageAr = "",
                errorMessageEn = "",
                statusNoteAr = "تم التعرّف على تلاوة سورة ${bestDecision.matchedSurah} · آية ${bestDecision.matchedAyah}",
                statusNoteEn = "Detected Surah ${bestDecision.matchedSurah} · Ayah ${bestDecision.matchedAyah}"
            )
            return
        }

        if (bestDecision.isCertain) {
            _state.value = _state.value.copy(
                status = LiveRecitationStatus.MATCHED,
                isContinuousSessionActive = shouldKeepListening && !isPaused,
                errorReason = SpeechErrorReason.NONE,
                hasReceivedEmptyResult = false,
                heardText = bestRaw.take(180),
                committedTranscript = baseCommittedForTracker,
                accumulatedTranscript = combinedTranscript,
                latestHypotheses = stateHypotheses,
                isLatestResultFinal = isFinal,
                transcriptRevision = transcriptRevisionCounter,
                trackedSurah = bestDecision.matchedSurah,
                trackedAyah = bestDecision.matchedAyah,
                trackedPage = bestDecision.matchedPage,
                confidence = bestDecision.confidence,
                isRepeatedVerse = bestDecision.isRepeatedVerse,
                isRateLimited = false,
                errorMessageAr = "",
                errorMessageEn = "",
                statusNoteAr = if (bestDecision.isRepeatedVerse) {
                    "متابعة الآية ${bestDecision.matchedAyah} (إعادة)"
                } else {
                    "تتبع مباشر · الآية ${bestDecision.matchedAyah}"
                },
                statusNoteEn = if (bestDecision.isRepeatedVerse) {
                    "Following Ayah ${bestDecision.matchedAyah} (Repeated)"
                } else {
                    "Live Sync · Ayah ${bestDecision.matchedAyah}"
                }
            )
        } else {
            _state.value = _state.value.copy(
                status = if (shouldKeepListening) LiveRecitationStatus.LISTENING else _state.value.status,
                isContinuousSessionActive = shouldKeepListening && !isPaused,
                errorReason = SpeechErrorReason.NONE,
                hasReceivedEmptyResult = false,
                heardText = bestRaw.take(180),
                committedTranscript = baseCommittedForTracker,
                accumulatedTranscript = combinedTranscript,
                latestHypotheses = stateHypotheses,
                isLatestResultFinal = isFinal,
                transcriptRevision = transcriptRevisionCounter,
                confidence = bestDecision.confidence,
                isRateLimited = false,
                errorMessageAr = "",
                errorMessageEn = "",
                statusNoteAr = "الميكروفون يعمل باستمرار — جارٍ المتابعة الفورية...",
                statusNoteEn = "Continuous microphone active — tracking live..."
            )
        }
    }

    private fun handleRecognitionError(error: Int) {
        isSessionRunning = false
        hasReceivedReadyForSpeech = false
        sessionEndOfSpeechMs = 0L
        // Keep lastPartialHypotheses from being lost when a session aborts mid-ayah
        if (error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS && lastPartialHypotheses.isNotEmpty()) {
            flushPendingPartials()
        }
        val sessionDurationMs = if (lastSessionStartMs > 0L) System.currentTimeMillis() - lastSessionStartMs else Long.MAX_VALUE
        // If a provider immediately rejects EXTRA_SEGMENTED_SESSION on API 33+, disable it cleanly and keep going
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !segmentedSessionUnsupported &&
            (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_SERVER) &&
            sessionDurationMs < 600L
        ) {
            segmentedSessionUnsupported = true
        }

        val internetAvailable = isInternetConnected()
        val providerName = activeProvider()?.label ?: _state.value.activeProviderName.ifBlank { "Android RecognitionService" }
        val offlineInstalled = testOfflineArabicInstalledOverride ?: cachedCapabilities.isArabicOfflineInstalled
        _state.value = _state.value.copy(
            rmsLevel = if (continuousKeepAliveMode && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                _state.value.rmsLevel * 0.35f
            } else {
                0f
            },
            lastErrorCode = error,
            isInternetAvailable = internetAvailable,
            activeProviderName = providerName
        )

        val decision = SpeechErrorRecoveryPolicy.decide(
            errorCode = error,
            consecutiveSilence = consecutiveSilenceTimeouts,
            consecutiveRateLimits = consecutiveRateLimits,
            consecutiveOtherErrors = consecutiveErrors,
            sessionOfflineFlag = sessionOfflineFlag,
            isInternetAvailable = internetAvailable,
            hasMoreLocaleOrProviderFallbacks = hasMoreLocaleOrProviderFallbacks(),
            isOfflineArabicModelInstalled = offlineInstalled,
            activeProviderName = providerName,
            activeLocale = activeLocale(),
            continuousKeepAlive = continuousKeepAliveMode
        )

        // Update counters strictly after computing decision
        when (error) {
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> consecutiveSilenceTimeouts += 1
            SpeechErrorRecoveryPolicy.ERROR_TOO_MANY_REQUESTS -> consecutiveRateLimits += 1
            else -> consecutiveErrors += 1
        }

        if (decision.destroyRecognizerFirst) {
            val keepMuted = continuousKeepAliveMode && decision.action == SpeechErrorAction.RESTART_AFTER_DELAY
            if (keepMuted) beepSuppressor.muteTemporarily()
            destroyRecognizer(restoreBeep = !keepMuted)
        }

        when (decision.action) {
            SpeechErrorAction.TRY_NEXT_LOCALE_OR_PROVIDER -> {
                if (advanceLocaleOrProviderFallback()) {
                    val nextLocale = activeLocale()
                    val nextProvider = activeProvider()?.label ?: providerName
                    _state.value = _state.value.copy(
                        errorReason = SpeechErrorReason.NONE,
                        activeLocale = nextLocale,
                        activeProviderName = nextProvider,
                        statusNoteAr = "تجربة اللغة العربية ($nextLocale) عبر $nextProvider...",
                        statusNoteEn = "Trying Arabic ($nextLocale) via $nextProvider..."
                    )
                    scheduleRestart(decision.delayMs)
                } else {
                    shouldKeepListening = false
                    isPaused = false
                    cancelScheduledRestart()
                    stopWatchdog()
                    beepSuppressor.restoreNow()
                    _state.value = _state.value.copy(
                        status = LiveRecitationStatus.ERROR,
                        isContinuousSessionActive = false,
                        errorReason = SpeechErrorReason.ARABIC_UNSUPPORTED,
                        statusNoteAr = "مزوّد التعرف الصوتي المثبّت ($providerName) لا يدعم اللغة العربية. يمكنك استخدام التسجيل الصوتي كبديل.",
                        statusNoteEn = "Installed recognition provider ($providerName) does not support Arabic. Use the Audio Recorder fallback.",
                        errorMessageAr = "اللغة العربية غير مدعومة لدى المزوّد (رمز $error).",
                        errorMessageEn = "Arabic language unsupported by $providerName (code $error)."
                    )
                }
            }

            SpeechErrorAction.RESTART_AFTER_DELAY -> {
                val isSeamlessKeepAlive = continuousKeepAliveMode &&
                    (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                if (isSeamlessKeepAlive && shouldKeepListening && !isPaused) {
                    beepSuppressor.muteTemporarily(1150L)
                }
                _state.value = _state.value.copy(
                    status = if (shouldKeepListening && !isPaused) {
                        if (_state.value.status == LiveRecitationStatus.MATCHED) LiveRecitationStatus.MATCHED
                        else LiveRecitationStatus.LISTENING
                    } else {
                        _state.value.status
                    },
                    isContinuousSessionActive = shouldKeepListening && !isPaused,
                    errorReason = decision.reason,
                    isRateLimited = decision.isRateLimited,
                    statusNoteAr = decision.statusNoteAr.ifBlank { _state.value.statusNoteAr },
                    statusNoteEn = decision.statusNoteEn.ifBlank { _state.value.statusNoteEn }
                )
                scheduleRestart(decision.delayMs, bypassMinSpacing = isSeamlessKeepAlive)
            }

            SpeechErrorAction.SWITCH_TO_HYBRID_AND_RESTART -> {
                sessionOfflineFlag = false
                consecutiveErrors = 0
                activeLocaleIndex = 0
                _state.value = _state.value.copy(
                    errorReason = decision.reason,
                    isOfflineFallbackUsed = true,
                    usingOnlineMode = true,
                    isArabicOfflineModelInstalled = false,
                    isRateLimited = false,
                    statusNoteAr = decision.statusNoteAr,
                    statusNoteEn = decision.statusNoteEn
                )
                scheduleRestart(decision.delayMs)
            }

            SpeechErrorAction.PAUSE_CLEANLY -> {
                isPaused = true
                cancelScheduledRestart()
                stopWatchdog()
                beepSuppressor.restoreNow()
                _state.value = _state.value.copy(
                    status = LiveRecitationStatus.PAUSED,
                    isContinuousSessionActive = false,
                    errorReason = decision.reason,
                    isRateLimited = decision.isRateLimited,
                    statusNoteAr = decision.statusNoteAr,
                    statusNoteEn = decision.statusNoteEn,
                    errorMessageAr = decision.errorMessageAr,
                    errorMessageEn = decision.errorMessageEn
                )
            }

            SpeechErrorAction.STOP_WITH_ERROR -> {
                shouldKeepListening = false
                isPaused = false
                cancelScheduledRestart()
                stopWatchdog()
                beepSuppressor.restoreNow()
                _state.value = _state.value.copy(
                    status = LiveRecitationStatus.ERROR,
                    isContinuousSessionActive = false,
                    errorReason = decision.reason,
                    isRateLimited = decision.isRateLimited,
                    statusNoteAr = decision.statusNoteAr,
                    statusNoteEn = decision.statusNoteEn,
                    errorMessageAr = decision.errorMessageAr,
                    errorMessageEn = decision.errorMessageEn
                )
            }
        }
    }

    private fun extractLivePartials(partialResults: Bundle?): List<String> {
        if (partialResults == null) return emptyList()
        val stable = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            .orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val unstable = partialResults.getStringArrayList("android.speech.extra.UNSTABLE_TEXT")
            .orEmpty()
            .joinToString(" ")
            .trim()
        if (unstable.isEmpty()) return stable
        if (stable.isEmpty()) return listOf(unstable)
        val first = stable.first()
        val merged = if (first.endsWith(unstable) || unstable.startsWith(first)) {
            if (unstable.length >= first.length) unstable else first
        } else {
            "$first $unstable"
        }
        return (listOf(merged) + stable).distinct()
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            val now = System.currentTimeMillis()
            hasReceivedReadyForSpeech = true
            sessionEndOfSpeechMs = 0L
            lastCallbackHeartbeatMs = now
            // Unmute shortly after Android's start earcon has finished silently
            beepSuppressor.restoreAfter(220L)
            if (!isPaused && shouldKeepListening) {
                _state.value = _state.value.copy(
                    status = if (_state.value.status == LiveRecitationStatus.MATCHED) {
                        LiveRecitationStatus.MATCHED
                    } else {
                        LiveRecitationStatus.LISTENING
                    },
                    isContinuousSessionActive = true
                )
            }
        }

        override fun onBeginningOfSpeech() {
            val now = System.currentTimeMillis()
            hasReceivedReadyForSpeech = true
            lastCallbackHeartbeatMs = now
            sessionEndOfSpeechMs = 0L
            consecutiveSilenceTimeouts = 0
            beepSuppressor.restoreNow()
            if (lastSpeechEndMs > 0L) {
                val pauseMs = now - lastSpeechEndMs
                if (pauseMs >= 2500L) {
                    _state.value = _state.value.copy(
                        pauseCount = _state.value.pauseCount + 1,
                        longestPauseMs = maxOf(_state.value.longestPauseMs, pauseMs)
                    )
                }
            }
        }

        override fun onRmsChanged(rmsdB: Float) {
            lastCallbackHeartbeatMs = System.currentTimeMillis()
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _state.value = _state.value.copy(rmsLevel = normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) {
            lastCallbackHeartbeatMs = System.currentTimeMillis()
        }

        override fun onEndOfSpeech() {
            val now = System.currentTimeMillis()
            lastCallbackHeartbeatMs = now
            lastSpeechEndMs = now
            sessionEndOfSpeechMs = now
            if (!continuousKeepAliveMode) {
                _state.value = _state.value.copy(rmsLevel = 0f)
            }
        }

        override fun onError(error: Int) {
            handleRecognitionError(error)
        }

        override fun onSegmentResults(segmentResults: Bundle) {
            // Android 13+ continuous segmented session: mic STAYS OPEN continuously!
            val now = System.currentTimeMillis()
            lastCallbackHeartbeatMs = now
            sessionEndOfSpeechMs = 0L
            lastPartialHypotheses = emptyList()
            if (now < suppressRecognitionUntilMs) return
            val matches = segmentResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val nonBlank = filterEchoCueWords(matches.filter { it.isNotBlank() })
            if (nonBlank.isNotEmpty()) {
                handleHypotheses(nonBlank, isFinal = true)
            }
        }

        override fun onEndOfSegmentedSession() {
            isSessionRunning = false
            hasReceivedReadyForSpeech = false
            activeSessionUsesSegmented = false
            sessionEndOfSpeechMs = 0L
            if (lastPartialHypotheses.isNotEmpty()) {
                flushPendingPartials()
            }
            if (shouldKeepListening && !isPaused) {
                beepSuppressor.muteTemporarily(1150L)
                scheduleRestart(
                    delayMs = SpeechErrorRecoveryPolicy.CONTINUOUS_FAST_RESTART_MS,
                    bypassMinSpacing = true
                )
            }
        }

        override fun onResults(results: Bundle?) {
            val now = System.currentTimeMillis()
            isSessionRunning = false
            hasReceivedReadyForSpeech = false
            activeSessionUsesSegmented = false
            sessionEndOfSpeechMs = 0L
            lastCallbackHeartbeatMs = now
            val fallbackPartials = lastPartialHypotheses
            lastPartialHypotheses = emptyList()
            if (now >= suppressRecognitionUntilMs) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val rawNonBlank = matches.filter { it.isNotBlank() }.ifEmpty { fallbackPartials }
                val nonBlank = filterEchoCueWords(rawNonBlank)
                if (nonBlank.isNotEmpty()) {
                    handleHypotheses(nonBlank, isFinal = true)
                } else if (rawNonBlank.isEmpty()) {
                    handleEmptyRecognitionResult()
                }
            }
            // Instant zero-gap continuation keeps the mic continuously hot without losing syllables
            if (continuousKeepAliveMode && shouldKeepListening && !isPaused) {
                beepSuppressor.muteTemporarily(1150L)
            }
            scheduleRestart(
                delayMs = if (continuousKeepAliveMode) {
                    SpeechErrorRecoveryPolicy.CONTINUOUS_FAST_RESTART_MS
                } else {
                    SpeechErrorRecoveryPolicy.MIN_SESSION_SPACING_MS
                },
                bypassMinSpacing = continuousKeepAliveMode
            )
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val now = System.currentTimeMillis()
            lastCallbackHeartbeatMs = now
            if (now < suppressRecognitionUntilMs) return
            val nonBlank = filterEchoCueWords(extractLivePartials(partialResults))
            if (nonBlank.isNotEmpty()) {
                lastPartialHypotheses = nonBlank
                handleHypotheses(nonBlank, isFinal = false)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun destroyRecognizer(restoreBeep: Boolean = true) {
        isSessionRunning = false
        hasReceivedReadyForSpeech = false
        sessionEndOfSpeechMs = 0L
        sessionCountOnInstance = 0
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            if (restoreBeep) {
                beepSuppressor.restoreNow()
            }
        }
    }

    // ---- Internal Test Hooks (used strictly by Robolectric JVM tests) ----

    internal fun setTestOverrides(
        networkAvailable: (() -> Boolean)? = null,
        providers: (() -> List<RecognitionProviderInfo>)? = null,
        serviceAvailable: (() -> Boolean)? = null,
        micPermissionGranted: (() -> Boolean)? = null,
        offlineArabicInstalled: Boolean? = null
    ) {
        testNetworkOverride = networkAvailable
        testProvidersOverride = providers
        testServiceAvailableOverride = serviceAvailable
        testPermissionOverride = micPermissionGranted
        testOfflineArabicInstalledOverride = offlineArabicInstalled
    }

    internal fun simulateRecognizerErrorForTest(errorCode: Int) {
        handleRecognitionError(errorCode)
    }

    internal fun simulateRecognizerResultsForTest(matches: List<String>, isFinal: Boolean = true) {
        val bundle = Bundle().apply {
            putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, ArrayList(matches))
        }
        if (isFinal) listener.onResults(bundle) else listener.onPartialResults(bundle)
    }

    internal fun simulateSegmentedResultForTest(matches: List<String>) {
        val bundle = Bundle().apply {
            putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, ArrayList(matches))
        }
        listener.onSegmentResults(bundle)
    }

    companion object {
        private const val WATCHDOG_INTERVAL_MS = 1500L
        private const val WATCHDOG_READY_TIMEOUT_MS = 4500L
        private const val WATCHDOG_HEARTBEAT_TIMEOUT_MS = 11_000L
        private const val WATCHDOG_FINALIZE_TIMEOUT_MS = 6500L

        private val PREFERRED_ONLINE_PACKAGES = listOf(
            "com.google.android.tts",
            "com.google.android.googlequicksearchbox",
            "com.google.android.as"
        )

        private fun providerPriorityRank(packageName: String): Int {
            val idx = PREFERRED_ONLINE_PACKAGES.indexOfFirst { it.equals(packageName, ignoreCase = true) }
            return if (idx >= 0) idx else 100
        }

        fun isArabicLocaleTag(tag: String): Boolean {
            val lower = tag.trim().lowercase()
            return lower == "ar" || lower.startsWith("ar-") || lower.startsWith("ar_")
        }
    }
}
