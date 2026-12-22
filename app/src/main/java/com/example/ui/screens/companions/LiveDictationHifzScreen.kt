package com.example.ui.screens.companions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.MistakeAlertKind
import com.example.audio.RecitationMistakeSoundPlayer
import com.example.audio.RestartBeepSuppressor
import com.example.data.local.catalog.SurahCatalog
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.EcosystemViewModel
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min

// ─────────────────────────────────────────────────────────────────────────────
// Ultra-Rare Live Voice-to-Text Dictation Hifz Studio ("يكتب من وراك")
// Blank parchment canvas that writes every word LIVE behind your voice or typing
// ─────────────────────────────────────────────────────────────────────────────

private data class StumbledWord(
    val surah: Int,
    val ayah: Int,
    val expected: String,
    val spoken: String
)

private object DictationVaultStore {
    private const val PREF = "noor_live_dictation_hifz"
    fun loadWeakWords(ctx: Context): List<StumbledWord> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("weak", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                StumbledWord(o.optInt("s"), o.optInt("a"), o.optString("e"), o.optString("sp"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveWeakWords(ctx: Context, list: List<StumbledWord>) {
        val arr = JSONArray()
        list.take(40).forEach {
            arr.put(JSONObject().apply {
                put("s", it.surah); put("a", it.ayah); put("e", it.expected); put("sp", it.spoken)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("weak", arr.toString()).apply()
    }

    fun loadBestStreak(ctx: Context): Int =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("best_streak", 0)

    fun saveBestStreak(ctx: Context, streak: Int) {
        val cur = loadBestStreak(ctx)
        if (streak > cur) {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("best_streak", streak).apply()
        }
    }
}

private enum class DictWordStatus { CORRECT, CLOSE, WRONG }

private data class DictationToken(
    val expectedWord: String,
    val spokenWord: String,
    val status: DictWordStatus
)

/** Strips Arabic diacritics/Quranic marks and unifies Alef/Ya/Ta-Marbuta for fair live grading. */
private fun normalizeArabicForHifz(raw: String): String {
    val sb = StringBuilder()
    for (ch in raw) {
        val code = ch.code
        // Strip Tashkeel, Superscript Alef, Quranic annotation signs & Tatweel
        val isDiacritic = code in 0x064B..0x065F || code == 0x0670 || code in 0x06D6..0x06ED || ch == 'ـ'
        if (isDiacritic) continue
        when (ch) {
            'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
            'ى' -> sb.append('ي')
            'ة' -> sb.append('ه')
            'ؤ' -> sb.append('و')
            'ئ' -> sb.append('ي')
            '،', '؛', '؟', '.', ',', '!', '«', '»', '﴿', '﴾' -> {}
            else -> if (ch.isLetter() || ch.isWhitespace()) sb.append(ch)
        }
    }
    return sb.toString().trim()
}

private fun levenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    val dp = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = dp[0]
        dp[0] = i
        for (j in 1..b.length) {
            val tmp = dp[j]
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
            prev = tmp
        }
    }
    return dp[b.length]
}

private fun splitWords(text: String): List<String> =
    text.trim().split(Regex("\\s+")).filter { it.isNotBlank() && normalizeArabicForHifz(it).isNotEmpty() }

private fun evaluateWord(expected: String, spoken: String): DictWordStatus {
    val ne = normalizeArabicForHifz(expected)
    val ns = normalizeArabicForHifz(spoken)
    if (ne == ns) return DictWordStatus.CORRECT
    val dist = levenshtein(ne, ns)
    return if (dist <= 1 && ne.length >= 3) DictWordStatus.CLOSE
    else if (dist <= 2 && ne.length >= 6) DictWordStatus.CLOSE
    else DictWordStatus.WRONG
}

/**
 * Picks the best matching hypothesis from Android's n-best SpeechRecognizer candidates
 * against the upcoming expected Quranic words window.
 */
private fun pickBestDictationHypothesis(
    candidates: List<String>,
    expectedWords: List<String>,
    startIndex: Int
): String {
    val nonBlank = candidates.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (nonBlank.isEmpty()) return ""
    if (nonBlank.size == 1 || expectedWords.isEmpty() || startIndex >= expectedWords.size) {
        return nonBlank.first()
    }
    var bestText = nonBlank.first()
    var bestScore = Int.MIN_VALUE
    nonBlank.forEachIndexed { rank, candidate ->
        val words = splitWords(candidate)
        var score = (nonBlank.size - rank) // subtle tie-breaker favoring ASR top rank
        words.forEachIndexed { offset, spoken ->
            val targetIdx = startIndex + offset
            if (targetIdx < expectedWords.size) {
                when (evaluateWord(expectedWords[targetIdx], spoken)) {
                    DictWordStatus.CORRECT -> score += 12
                    DictWordStatus.CLOSE -> score += 6
                    DictWordStatus.WRONG -> score -= 2
                }
            }
        }
        if (score > bestScore) {
            bestScore = score
            bestText = candidate
        }
    }
    return bestText
}

private fun extractDictationPartials(bundle: Bundle?): List<String> {
    if (bundle == null) return emptyList()
    val stable = bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        .orEmpty()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val unstable = bundle.getStringArrayList("android.speech.extra.UNSTABLE_TEXT")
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

private val quickDictSurahs = listOf(1, 112, 113, 114, 108, 103, 97, 67, 36, 18)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveDictationHifzScreen(
    viewModel: EcosystemViewModel,
    initialSurah: Int = 1,
    onOpenMushaf: (Int) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    val verses by viewModel.hifzVerses.collectAsStateWithLifecycle()
    val isLoading by viewModel.hifzVersesLoading.collectAsStateWithLifecycle()

    var selectedSurah by remember(initialSurah) { mutableIntStateOf(initialSurah.coerceIn(1, 114)) }
    var currentAyahIdx by remember { mutableIntStateOf(0) }
    var inputMode by remember { mutableIntStateOf(0) } // 0=Voice Live, 1=Blind Typing
    var difficulty by remember { mutableIntStateOf(1) } // 0=Assisted(1st word), 1=Blank, 2=Master(hide count)
    var showSurahPicker by remember { mutableStateOf(false) }
    var revealFullAyah by remember { mutableStateOf(false) }
    var hintedCount by remember { mutableIntStateOf(0) }
    var typedInput by remember { mutableStateOf("") }
    var committedVoiceWords by remember { mutableStateOf(emptyList<String>()) }
    var partialVoiceWords by remember { mutableStateOf(emptyList<String>()) }
    var isListening by remember { mutableStateOf(false) }
    var userWantsListening by remember { mutableStateOf(false) }
    var micStatusNote by remember { mutableStateOf("") }
    var weakWords by remember { mutableStateOf(DictationVaultStore.loadWeakWords(context)) }
    var bestStreak by remember { mutableIntStateOf(DictationVaultStore.loadBestStreak(context)) }
    var currentStreak by remember { mutableIntStateOf(0) }
    var tappedWrongToken by remember { mutableStateOf<DictationToken?>(null) }
    val coachPlayer = remember { RecitationMistakeSoundPlayer() }
    var lastAlertedWrongCount by remember { mutableIntStateOf(0) }
    var echoFilterUntilMs by remember { mutableLongStateOf(0L) }
    DisposableEffect(context) {
        coachPlayer.attachContext(context)
        onDispose { coachPlayer.release() }
    }
    DisposableEffect(isListening, userWantsListening) {
        view.keepScreenOn = isListening || userWantsListening
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(selectedSurah) {
        viewModel.loadHifzSurah(selectedSurah)
        currentAyahIdx = 0
        committedVoiceWords = emptyList()
        partialVoiceWords = emptyList()
        typedInput = ""
        hintedCount = 0
        revealFullAyah = false
    }

    val currentVerse = verses.getOrNull(currentAyahIdx)
    val expectedWords = remember(currentVerse) {
        currentVerse?.let { splitWords(it.textUthmani) } ?: emptyList()
    }
    val surahMeta = remember(selectedSurah) { SurahCatalog.findSurah(selectedSurah) }

    // All words written so far behind the user's voice (or keyboard)
    val activeSpokenWords = if (inputMode == 0) committedVoiceWords + partialVoiceWords else splitWords(typedInput)

    val evaluatedTokens = remember(expectedWords, activeSpokenWords) {
        activeSpokenWords.mapIndexed { idx, spoken ->
            val expected = expectedWords.getOrNull(idx) ?: ""
            val status = if (expected.isEmpty()) DictWordStatus.WRONG else evaluateWord(expected, spoken)
            DictationToken(expectedWord = expected, spokenWord = spoken, status = status)
        }
    }

    val correctCount = evaluatedTokens.count { it.status == DictWordStatus.CORRECT }
    val closeCount = evaluatedTokens.count { it.status == DictWordStatus.CLOSE }
    val accuracy = if (evaluatedTokens.isEmpty()) 100 else ((correctCount * 100 + closeCount * 70) / evaluatedTokens.size).coerceIn(0, 100)
    val ayahCompleted = expectedWords.isNotEmpty() && activeSpokenWords.size >= expectedWords.size && accuracy >= 80
    val progressAnim by animateFloatAsState(
        targetValue = if (expectedWords.isEmpty()) 0f else (activeSpokenWords.size.toFloat() / expectedWords.size).coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "dict_prog"
    )

    val wrongNowCount = evaluatedTokens.count { it.status == DictWordStatus.WRONG }
    LaunchedEffect(wrongNowCount, currentAyahIdx, selectedSurah) {
        if (wrongNowCount > lastAlertedWrongCount) {
            val wrongTok = evaluatedTokens.lastOrNull { it.status == DictWordStatus.WRONG }
            // Smart cue-word filter only (NEVER deafens the mic while the reciter corrects themselves!)
            echoFilterUntilMs = maxOf(echoFilterUntilMs, System.currentTimeMillis() + 1350L)
            coachPlayer.playMistakeAlert(
                kind = MistakeAlertKind.SUBSTITUTED,
                expectedWord = wrongTok?.expectedWord,
                isArabicUi = lang.code == "ar"
            )
        }
        lastAlertedWrongCount = wrongNowCount
    }

    // Record streak / stumbled words when ayah finishes
    LaunchedEffect(ayahCompleted, currentAyahIdx, selectedSurah) {
        if (ayahCompleted && currentVerse != null) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            // Musical chime creates zero Arabic words — no need to mute mic
            coachPlayer.playAyahCompleteChime()
            currentStreak += 1
            if (currentStreak > bestStreak) {
                bestStreak = currentStreak
                DictationVaultStore.saveBestStreak(context, bestStreak)
            }
            val wrongs = evaluatedTokens.filter { it.status == DictWordStatus.WRONG && it.expectedWord.isNotBlank() }
                .map { StumbledWord(selectedSurah, currentVerse.numberInSurah, it.expectedWord, it.spokenWord) }
            if (wrongs.isNotEmpty()) {
                weakWords = (wrongs + weakWords).distinctBy { "${it.surah}:${it.ayah}:${it.expected}" }.take(40)
                DictationVaultStore.saveWeakWords(context, weakWords)
            }
        }
    }

    // Self-healing, beep-suppressed, zero-cutoff continuous SpeechRecognizer engine
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val beepSuppressor = remember(context) { RestartBeepSuppressor(context, mainHandler) }
    val latestExpectedWords by rememberUpdatedState(expectedWords)
    val latestAyahCompleted by rememberUpdatedState(ayahCompleted)
    val latestUserWantsListening by rememberUpdatedState(userWantsListening)
    val latestCommittedWords by rememberUpdatedState(committedVoiceWords)
    val latestPartialWords by rememberUpdatedState(partialVoiceWords)
    val latestEchoFilterUntil by rememberUpdatedState(echoFilterUntilMs)
    val cueWordsNormalized = remember { setOf("انتبه", "انتبهي", "تجاوزت", "تجاوز", "كلمه") }

    fun stripCoachCueWords(text: String): String {
        if (System.currentTimeMillis() >= latestEchoFilterUntil) return text
        return text.split(Regex("\\s+"))
            .filter { tok -> !cueWordsNormalized.contains(normalizeArabicForHifz(tok)) }
            .joinToString(" ")
            .trim()
    }

    val engineHolder = remember {
        object {
            var recognizer: SpeechRecognizer? = null
            var isSessionRunning = false
            var hasReady = false
            var activeUsesSegmented = false
            var sessionStartMs = 0L
            var lastHeartbeatMs = 0L
            var endOfSpeechMs = 0L
            var consecutiveErrors = 0
            var consecutiveSilence = 0
            var segmentedUnsupported = false
            var pendingRestart = false
            var restartRunnable: Runnable? = null
            var watchdogRunnable: Runnable? = null
            var startListeningCycle: ((Boolean) -> Unit)? = null
        }
    }

    fun destroyDictationRecognizer(restoreBeep: Boolean = true) {
        engineHolder.isSessionRunning = false
        engineHolder.hasReady = false
        engineHolder.activeUsesSegmented = false
        engineHolder.endOfSpeechMs = 0L
        runCatching {
            engineHolder.recognizer?.cancel()
            engineHolder.recognizer?.destroy()
        }
        engineHolder.recognizer = null
        if (restoreBeep) beepSuppressor.restoreNow()
    }

    fun cancelDictationRestart() {
        engineHolder.pendingRestart = false
        engineHolder.restartRunnable?.let { mainHandler.removeCallbacks(it) }
        engineHolder.restartRunnable = null
    }

    fun stopDictationWatchdog() {
        engineHolder.watchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        engineHolder.watchdogRunnable = null
    }

    fun flushDictationPartials() {
        val partials = latestPartialWords
        if (partials.isNotEmpty()) {
            committedVoiceWords = latestCommittedWords + partials
            partialVoiceWords = emptyList()
        }
    }

    fun scheduleDictationRestart(delayMs: Long, recreate: Boolean = false) {
        if (!latestUserWantsListening || latestAyahCompleted) return
        cancelDictationRestart()
        if (recreate) {
            beepSuppressor.muteTemporarily(1150L)
            destroyDictationRecognizer(restoreBeep = false)
        }
        engineHolder.pendingRestart = true
        val r = Runnable {
            engineHolder.pendingRestart = false
            if (latestUserWantsListening && !latestAyahCompleted && !engineHolder.isSessionRunning) {
                engineHolder.startListeningCycle?.invoke(true)
            }
        }
        engineHolder.restartRunnable = r
        mainHandler.postDelayed(r, delayMs.coerceAtLeast(15L))
    }

    fun ensureDictationWatchdog() {
        stopDictationWatchdog()
        val w = object : Runnable {
            override fun run() {
                if (!latestUserWantsListening || latestAyahCompleted) return
                val now = System.currentTimeMillis()
                if (engineHolder.isSessionRunning) {
                    val readyTimedOut = !engineHolder.hasReady && (now - engineHolder.sessionStartMs) >= 4500L
                    // Never kill a healthy Android 13+ segmented session just because the reciter paused
                    val finalizeTimedOut = !engineHolder.activeUsesSegmented &&
                        engineHolder.endOfSpeechMs > 0L &&
                        (now - engineHolder.endOfSpeechMs) >= 6500L
                    val deadBinder = engineHolder.hasReady && (now - engineHolder.lastHeartbeatMs) >= 11_000L
                    if (readyTimedOut || finalizeTimedOut || deadBinder) {
                        flushDictationPartials()
                        scheduleDictationRestart(delayMs = 15L, recreate = true)
                    }
                } else if (!engineHolder.pendingRestart && (now - engineHolder.sessionStartMs) >= 1800L) {
                    scheduleDictationRestart(delayMs = 15L, recreate = false)
                }
                mainHandler.postDelayed(this, 1500L)
            }
        }
        engineHolder.watchdogRunnable = w
        mainHandler.postDelayed(w, 1500L)
    }

    val recognitionListener = remember {
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                val now = System.currentTimeMillis()
                engineHolder.hasReady = true
                engineHolder.endOfSpeechMs = 0L
                engineHolder.lastHeartbeatMs = now
                isListening = true
                beepSuppressor.restoreAfter(220L)
            }

            override fun onBeginningOfSpeech() {
                val now = System.currentTimeMillis()
                engineHolder.hasReady = true
                engineHolder.endOfSpeechMs = 0L
                engineHolder.lastHeartbeatMs = now
                engineHolder.consecutiveSilence = 0
                beepSuppressor.restoreNow()
            }

            override fun onRmsChanged(rmsdB: Float) {
                engineHolder.lastHeartbeatMs = System.currentTimeMillis()
            }

            override fun onBufferReceived(buffer: ByteArray?) {
                engineHolder.lastHeartbeatMs = System.currentTimeMillis()
            }

            override fun onEndOfSpeech() {
                val now = System.currentTimeMillis()
                engineHolder.lastHeartbeatMs = now
                engineHolder.endOfSpeechMs = now
            }

            override fun onError(error: Int) {
                val duration = if (engineHolder.sessionStartMs > 0L) System.currentTimeMillis() - engineHolder.sessionStartMs else Long.MAX_VALUE
                engineHolder.isSessionRunning = false
                engineHolder.hasReady = false
                engineHolder.endOfSpeechMs = 0L
                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    isListening = false
                    userWantsListening = false
                    stopDictationWatchdog()
                    beepSuppressor.restoreNow()
                    micStatusNote = L10n.pick(lang, "يرجى السماح بصلاحية الميكروفون من الإعدادات.", "Please allow microphone permission in settings.")
                    return
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !engineHolder.segmentedUnsupported &&
                    (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_SERVER) &&
                    duration < 600L
                ) {
                    engineHolder.segmentedUnsupported = true
                }
                // Preserve any spoken partial words before silently restarting
                if (latestPartialWords.isNotEmpty()) {
                    flushDictationPartials()
                }
                if (!latestUserWantsListening || latestAyahCompleted) {
                    isListening = false
                    beepSuppressor.restoreNow()
                    return
                }
                val isSilence = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                if (isSilence) engineHolder.consecutiveSilence += 1 else engineHolder.consecutiveErrors += 1
                val mustRecreate = when (error) {
                    SpeechRecognizer.ERROR_CLIENT,
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                    SpeechRecognizer.ERROR_AUDIO,
                    SpeechRecognizer.ERROR_SERVER,
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> true
                    else -> engineHolder.consecutiveSilence >= 6
                }
                val delayMs = when {
                    error == 10 /* ERROR_TOO_MANY_REQUESTS */ -> 1500L
                    isSilence -> 15L
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 350L
                    error == SpeechRecognizer.ERROR_AUDIO -> 350L
                    else -> 320L
                }
                // Keep mic visually continuous during seamless zero-gap restarts
                if (latestUserWantsListening) {
                    isListening = true
                    beepSuppressor.muteTemporarily(1150L)
                }
                scheduleDictationRestart(delayMs = delayMs, recreate = mustRecreate)
            }

            override fun onSegmentResults(segmentResults: Bundle) {
                val now = System.currentTimeMillis()
                engineHolder.lastHeartbeatMs = now
                engineHolder.endOfSpeechMs = 0L
                val matches = segmentResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    .map { stripCoachCueWords(it) }
                    .filter { it.isNotBlank() }
                val best = pickBestDictationHypothesis(matches, latestExpectedWords, latestCommittedWords.size)
                val newWords = splitWords(best)
                if (newWords.isNotEmpty()) {
                    engineHolder.consecutiveErrors = 0
                    engineHolder.consecutiveSilence = 0
                    committedVoiceWords = latestCommittedWords + newWords
                }
                partialVoiceWords = emptyList()
            }

            override fun onEndOfSegmentedSession() {
                engineHolder.isSessionRunning = false
                engineHolder.hasReady = false
                engineHolder.activeUsesSegmented = false
                engineHolder.endOfSpeechMs = 0L
                if (latestPartialWords.isNotEmpty()) flushDictationPartials()
                if (latestUserWantsListening && !latestAyahCompleted) {
                    beepSuppressor.muteTemporarily(1150L)
                    scheduleDictationRestart(delayMs = 15L, recreate = false)
                } else {
                    isListening = false
                    stopDictationWatchdog()
                    beepSuppressor.restoreNow()
                }
            }

            override fun onResults(results: Bundle?) {
                val now = System.currentTimeMillis()
                engineHolder.isSessionRunning = false
                engineHolder.hasReady = false
                engineHolder.activeUsesSegmented = false
                engineHolder.endOfSpeechMs = 0L
                engineHolder.lastHeartbeatMs = now
                val fallback = latestPartialWords
                partialVoiceWords = emptyList()
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    .map { stripCoachCueWords(it) }
                    .filter { it.isNotBlank() }
                val best = pickBestDictationHypothesis(matches, latestExpectedWords, latestCommittedWords.size)
                val newWords = splitWords(best).ifEmpty { fallback }
                if (newWords.isNotEmpty()) {
                    engineHolder.consecutiveErrors = 0
                    engineHolder.consecutiveSilence = 0
                    committedVoiceWords = latestCommittedWords + newWords
                }
                if (latestUserWantsListening && !latestAyahCompleted) {
                    beepSuppressor.muteTemporarily(1150L)
                    scheduleDictationRestart(delayMs = 15L, recreate = false)
                } else {
                    isListening = false
                    userWantsListening = false
                    stopDictationWatchdog()
                    beepSuppressor.restoreNow()
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val now = System.currentTimeMillis()
                engineHolder.lastHeartbeatMs = now
                val candidates = extractDictationPartials(partialResults)
                    .map { stripCoachCueWords(it) }
                    .filter { it.isNotBlank() }
                if (candidates.isNotEmpty()) {
                    val best = pickBestDictationHypothesis(candidates, latestExpectedWords, latestCommittedWords.size)
                    val words = splitWords(best)
                    if (words.isNotEmpty()) {
                        partialVoiceWords = words
                    }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }

    val startListeningCycle: (Boolean) -> Unit = { isAutoRestart ->
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            micStatusNote = L10n.pick(lang, "التعرّف الصوتي غير متاح على هذا الجهاز — استخدم الكتابة الغيبية.", "Speech recognition unavailable — switch to Blind Typing.")
            userWantsListening = false
            isListening = false
        } else {
            // Keep healthy recognizer alive continuously without forced 10-session dead gaps
            if (engineHolder.recognizer == null) {
                engineHolder.recognizer = runCatching {
                    SpeechRecognizer.createSpeechRecognizer(context).apply {
                        setRecognitionListener(recognitionListener)
                    }
                }.getOrNull()
            }
            val rec = engineHolder.recognizer
            if (rec == null) {
                isListening = false
                userWantsListening = false
                beepSuppressor.restoreNow()
                micStatusNote = L10n.pick(lang, "تعذر تهيئة الميكروفون — استخدم الكتابة الغيبية.", "Could not initialize microphone — use Blind Typing.")
            } else {
                val usesSegmented = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !engineHolder.segmentedUnsupported
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    // 10-minute continuous silence windows so pauses/breaths NEVER cut off the mic
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 600_000L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 600_000L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 600_000L)
                    if (usesSegmented) {
                        putExtra(
                            RecognizerIntent.EXTRA_SEGMENTED_SESSION,
                            RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS
                        )
                    }
                }
                if (isAutoRestart) {
                    beepSuppressor.muteTemporarily(1150L)
                }
                engineHolder.isSessionRunning = true
                engineHolder.hasReady = false
                engineHolder.activeUsesSegmented = usesSegmented
                engineHolder.endOfSpeechMs = 0L
                engineHolder.sessionStartMs = System.currentTimeMillis()
                engineHolder.lastHeartbeatMs = engineHolder.sessionStartMs
                runCatching {
                    rec.startListening(intent)
                    isListening = true
                    ensureDictationWatchdog()
                    micStatusNote = L10n.pick(lang, "أستمع الآن باستمرار… اتلُ من حفظك وسأكتب خلف صوتك مباشرة", "Listening continuously… recite from memory")
                }.onFailure {
                    engineHolder.isSessionRunning = false
                    beepSuppressor.restoreNow()
                    if (latestUserWantsListening && engineHolder.consecutiveErrors < 2) {
                        engineHolder.consecutiveErrors += 1
                        scheduleDictationRestart(delayMs = 450L, recreate = true)
                    } else {
                        isListening = false
                        userWantsListening = false
                        stopDictationWatchdog()
                        micStatusNote = L10n.pick(lang, "تعذر تشغيل الميكروفون حالياً — حاول مجدداً", "Could not start microphone — try again")
                    }
                }
            }
        }
    }
    engineHolder.startListeningCycle = startListeningCycle

    DisposableEffect(Unit) {
        onDispose {
            userWantsListening = false
            cancelDictationRestart()
            stopDictationWatchdog()
            destroyDictationRecognizer(restoreBeep = true)
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            userWantsListening = true
            startListeningCycle(false)
        } else {
            micStatusNote = L10n.pick(lang, "يرجى السماح بالميكروفون للتسميع الصوتي المباشر، أو استخدم وضع الكتابة الغيبية.", "Allow microphone for live voice dictation, or use Blind Typing.")
        }
    }

    val pulse = rememberInfiniteTransition(label = "mic_pulse")
    val micScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mic_s"
    )

    fun resetCurrentAyah() {
        committedVoiceWords = emptyList()
        partialVoiceWords = emptyList()
        typedInput = ""
        hintedCount = 0
        revealFullAyah = false
        tappedWrongToken = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("live_dictation_hifz_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "التسميع الإملائي (يكتب من وراك)", "Live Voice-Dictation Hifz"),
            subtitle = L10n.pick(lang, "شاشة فارغة تكتب كل كلمة خلف صوتك فوراً وتصحّح حفظك بدقة", "Blank canvas writes every word behind your voice & checks live"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Surah Picker & Quick Juzz Amma Strip
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "سورة ${surahMeta.nameAr}", "Surah ${surahMeta.nameEn}"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.goldAccent
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "آية ${currentVerse?.numberInSurah ?: 1} من ${surahMeta.verseCount} · سلسلة الإتقان: $currentStreak (الأفضل $bestStreak)",
                                    "Ayah ${currentVerse?.numberInSurah ?: 1} / ${surahMeta.verseCount} · Streak: $currentStreak (Best $bestStreak)"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showSurahPicker = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.MenuBook, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "تغيير السورة", "Surah"))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickDictSurahs) { sNum ->
                            val meta = SurahCatalog.findSurah(sNum)
                            val active = selectedSurah == sNum
                            Surface(
                                onClick = { selectedSurah = sNum },
                                shape = CircleShape,
                                color = if (active) GoldPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (active) GoldPrimary else Color.Transparent),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(meta.nameAr, style = MaterialTheme.typography.labelMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            // Input Mode & Difficulty Controls
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to Pair(Icons.Rounded.Mic, L10n.pick(lang, "بالصوت (يكتب خلفك)", "Live Voice")),
                        1 to Pair(Icons.Rounded.Keyboard, L10n.pick(lang, "كتابة غيبية", "Blind Type"))
                    ).forEach { (idx, pair) ->
                        val active = inputMode == idx
                        Surface(
                            onClick = {
                                if (idx == 1 && (isListening || userWantsListening)) {
                                    userWantsListening = false
                                    cancelDictationRestart()
                                    stopDictationWatchdog()
                                    beepSuppressor.restoreNow()
                                    runCatching { engineHolder.recognizer?.cancel() }
                                    engineHolder.isSessionRunning = false
                                    isListening = false
                                }
                                inputMode = idx
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) EmeraldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, if (active) EmeraldPrimary else Color.Transparent),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(pair.first, null, tint = if (active) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(pair.second, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to L10n.pick(lang, "مساعد (أول كلمة)", "Hint 1st"),
                        1 to L10n.pick(lang, "أعمى بالكامل", "Full Blank"),
                        2 to L10n.pick(lang, "مستوى إمام", "Imam Mode")
                    ).forEach { (idx, label) ->
                        val active = difficulty == idx
                        Surface(
                            onClick = { difficulty = idx },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) GoldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            border = BorderStroke(1.dp, if (active) GoldPrimary else Color.Transparent),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }

            // MAIN BLANK LIVE-WRITING CANVAS ("يكتب من وراك")
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    if (isLoading) {
                        Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = GoldPrimary)
                        }
                    } else if (currentVerse == null) {
                        Text(
                            text = L10n.pick(lang, "جاري تحميل الآيات أو تأكد من الاتصال للسور غير المحملة محلياً.", "Loading ayahs… ensure internet for non-bundled surahs."),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(20.dp)
                        )
                    } else {
                        // Top Accuracy Dial + Ayah Stepper
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    if (currentAyahIdx > 0) {
                                        currentAyahIdx -= 1
                                        resetCurrentAyah()
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous Ayah")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                                    val ringColor = when {
                                        accuracy >= 90 -> EmeraldPrimary
                                        accuracy >= 70 -> GoldPrimary
                                        else -> Color(0xFFE57373)
                                    }
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val st = 5.dp.toPx()
                                        drawArc(ringColor.copy(alpha = 0.16f), -90f, 360f, false, Offset(st / 2, st / 2), Size(size.width - st, size.height - st), style = Stroke(st, cap = StrokeCap.Round))
                                        drawArc(ringColor, -90f, progressAnim * 360f, false, Offset(st / 2, st / 2), Size(size.width - st, size.height - st), style = Stroke(st, cap = StrokeCap.Round))
                                    }
                                    Text("$accuracy%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = ringColor)
                                }
                                Column {
                                    Text(
                                        text = L10n.pick(lang, "لوحة التسميع الفارغة", "Blank Dictation Sheet"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (difficulty == 2 && !ayahCompleted) {
                                            L10n.pick(lang, "عدد الكلمات مخفي", "Word count hidden")
                                        } else {
                                            L10n.pick(lang, "كُتب ${activeSpokenWords.size} من ${expectedWords.size} كلمة", "${activeSpokenWords.size} / ${expectedWords.size} words")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (currentAyahIdx < verses.lastIndex) {
                                        currentAyahIdx += 1
                                        resetCurrentAyah()
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next Ayah")
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // LIVE WRITTEN WORDS FLOW (empty before you speak!)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 148.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (colors.isDark) Color(0xFF061611) else Color(0xFFFAF4E6)
                                )
                                .border(
                                    1.2.dp,
                                    if (ayahCompleted) EmeraldPrimary else GoldPrimary.copy(alpha = 0.45f),
                                    RoundedCornerShape(18.dp)
                                )
                                .padding(16.dp)
                        ) {
                            if (evaluatedTokens.isEmpty() && hintedCount == 0 && difficulty != 0 && !revealFullAyah) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        if (inputMode == 0) Icons.Rounded.Mic else Icons.Rounded.Keyboard,
                                        null,
                                        tint = colors.goldAccent.copy(alpha = 0.55f),
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            if (inputMode == 0) "ابدأ التلاوة من حفظك — سيظهر كل حرف تنطقه مكتوباً هنا فوراً"
                                            else "اكتب الآية من حفظك بالأسفل — وستُصحَّح كل كلمة لحظة بلحظة",
                                            if (inputMode == 0) "Begin reciting from memory — every word will write live right here"
                                            else "Type the ayah from memory below — graded live word by word"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val anchorCount = if (difficulty == 0) maxOf(1, hintedCount) else hintedCount
                                    if (revealFullAyah) {
                                        expectedWords.forEachIndexed { idx, w ->
                                            Text(
                                                text = w,
                                                fontFamily = AmiriQuranFontFamily,
                                                fontSize = 24.sp,
                                                color = EmeraldPrimary
                                            )
                                        }
                                    } else {
                                        evaluatedTokens.forEach { tok ->
                                            val tint = when (tok.status) {
                                                DictWordStatus.CORRECT -> EmeraldPrimary
                                                DictWordStatus.CLOSE -> GoldBright
                                                DictWordStatus.WRONG -> Color(0xFFE57373)
                                            }
                                            Surface(
                                                onClick = { if (tok.status != DictWordStatus.CORRECT) tappedWrongToken = tok },
                                                shape = RoundedCornerShape(10.dp),
                                                color = tint.copy(alpha = 0.14f),
                                                border = BorderStroke(0.9.dp, tint.copy(alpha = 0.45f))
                                            ) {
                                                Text(
                                                    text = tok.spokenWord,
                                                    fontFamily = AmiriQuranFontFamily,
                                                    fontSize = 23.sp,
                                                    color = tint,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        // Show optional first-word or requested hint slots
                                        for (idx in evaluatedTokens.size until min(anchorCount, expectedWords.size)) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = GoldPrimary.copy(alpha = 0.16f),
                                                border = BorderStroke(0.9.dp, GoldPrimary.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = expectedWords[idx],
                                                    fontFamily = AmiriQuranFontFamily,
                                                    fontSize = 22.sp,
                                                    color = colors.goldAccent,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        // Live waiting cursor
                                        if (isListening || (inputMode == 1 && !ayahCompleted)) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 12.dp)
                                                    .size(width = 16.dp, height = 4.dp)
                                                    .clip(CircleShape)
                                                    .background(GoldBright.copy(alpha = 0.85f))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (tappedWrongToken != null) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GoldPrimary.copy(alpha = 0.16f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "الصواب: «${tappedWrongToken!!.expectedWord}» (قُلتَ: ${tappedWrongToken!!.spokenWord})",
                                            "Expected: \"${tappedWrongToken!!.expectedWord}\""
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.goldAccent
                                    )
                                    TextButton(onClick = { tappedWrongToken = null }) { Text(L10n.pick(lang, "إخفاء", "Hide")) }
                                }
                            }
                        }

                        if (ayahCompleted) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmeraldPrimary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, EmeraldPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldPrimary)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            L10n.pick(lang, "أحسنت! دقة $accuracy% ✨", "Excellent! $accuracy% Accuracy ✨"),
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldPrimary
                                        )
                                    }
                                    if (currentAyahIdx < verses.lastIndex) {
                                        Button(
                                            onClick = {
                                                currentAyahIdx += 1
                                                resetCurrentAyah()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(L10n.pick(lang, "الآية التالية", "Next"))
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // LIVE VOICE MIC BUTTON OR BLIND KEYBOARD INPUT
                        if (inputMode == 0) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .scale(if (isListening) micScale else 1f)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                if (isListening) listOf(Color(0xFFE53935), Color(0xFFB71C1C))
                                                else listOf(GoldBright, GoldPrimary)
                                            )
                                        )
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (isListening || userWantsListening) {
                                                userWantsListening = false
                                                cancelDictationRestart()
                                                stopDictationWatchdog()
                                                beepSuppressor.restoreNow()
                                                runCatching { engineHolder.recognizer?.cancel() }
                                                engineHolder.isSessionRunning = false
                                                isListening = false
                                                micStatusNote = L10n.pick(lang, "توقّف التسجيل المؤقت", "Paused")
                                            } else {
                                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                                if (hasPerm) {
                                                    userWantsListening = true
                                                    engineHolder.consecutiveErrors = 0
                                                    engineHolder.consecutiveSilence = 0
                                                    startListeningCycle(false)
                                                } else {
                                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            }
                                        }
                                        .testTag("dictation_mic_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = "Live dictation mic",
                                        tint = if (isListening) Color.White else Color(0xFF1A1405),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = micStatusNote.ifBlank {
                                        L10n.pick(lang, "اضغط الميكروفون واتلُ من حفظك — الكتابة فورية", "Tap mic and recite from memory")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = typedInput,
                                onValueChange = { typedInput = it },
                                label = { Text(L10n.pick(lang, "اكتب الآية من حفظك هنا…", "Type the ayah from memory…")) },
                                modifier = Modifier.fillMaxWidth().testTag("dictation_typing_field")
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Helper Controls (Hint / Reveal / Reset)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    hintedCount = (maxOf(hintedCount, activeSpokenWords.size) + 1).coerceAtMost(expectedWords.size)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Lightbulb, null, modifier = Modifier.size(16.dp), tint = colors.goldAccent)
                                Spacer(Modifier.width(4.dp))
                                Text(L10n.pick(lang, "تلميح كلمة", "Hint"))
                            }
                            OutlinedButton(
                                onClick = { revealFullAyah = !revealFullAyah },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(if (revealFullAyah) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (revealFullAyah) L10n.pick(lang, "إخفاء", "Hide") else L10n.pick(lang, "كشف", "Reveal"))
                            }
                            OutlinedButton(
                                onClick = { resetCurrentAyah() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Weak Words Vault
            if (weakWords.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L10n.pick(lang, "بنك الكلمات التي تعثّرت فيها (${weakWords.size})", "Stumbled Words Vault (${weakWords.size})"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = {
                            weakWords = emptyList()
                            DictationVaultStore.saveWeakWords(context, emptyList())
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(L10n.pick(lang, "مسح", "Clear"))
                        }
                    }
                }
                items(weakWords.take(12)) { w ->
                    val sm = SurahCatalog.findSurah(w.surah)
                    LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(w.expected, fontFamily = AmiriQuranFontFamily, fontSize = 22.sp, color = EmeraldPrimary)
                                Text(
                                    L10n.pick(lang, "سورة ${sm.nameAr} : آية ${w.ayah} (قلت: ${w.spoken})", "${sm.nameEn} : ${w.ayah} (said: ${w.spoken})"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onOpenMushaf(w.surah) }) {
                                Text(L10n.pick(lang, "المصحف", "Open"))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSurahPicker) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search) {
            val q = search.trim()
            if (q.isEmpty()) SurahCatalog.allSurahs
            else SurahCatalog.allSurahs.filter {
                it.nameAr.contains(q) || it.nameEn.contains(q, true) || it.number.toString() == q
            }
        }
        AlertDialog(
            onDismissRequest = { showSurahPicker = false },
            title = { Text(L10n.pick(lang, "اختر سورة للتسميع الإملائي", "Choose Surah")) },
            text = {
                Column(modifier = Modifier.height(380.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(L10n.pick(lang, "ابحث باسم السورة أو رقمها", "Search name or number")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.number }) { s ->
                            Surface(
                                onClick = {
                                    selectedSurah = s.number
                                    showSurahPicker = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (s.number == selectedSurah) GoldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${s.number}. سورة ${s.nameAr}", fontWeight = FontWeight.Bold)
                                    Text("${s.verseCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSurahPicker = false }) { Text(L10n.pick(lang, "إغلاق", "Close")) }
            }
        )
    }
}
