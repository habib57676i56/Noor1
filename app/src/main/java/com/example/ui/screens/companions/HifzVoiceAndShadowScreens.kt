package com.example.ui.screens.companions

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import kotlin.math.min

// Shared lightweight Arabic comparison helpers for companion Hifz studios
internal fun hifzClean(raw: String): String {
    val sb = StringBuilder()
    for (ch in raw) {
        val code = ch.code
        if (code in 0x064B..0x065F || code == 0x0670 || code in 0x06D6..0x06ED || ch == 'ـ') continue
        when (ch) {
            'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
            'ى' -> sb.append('ي')
            'ة' -> sb.append('ه')
            'ؤ' -> sb.append('و')
            'ئ' -> sb.append('ي')
            else -> if (ch.isLetter()) sb.append(ch)
        }
    }
    return sb.toString()
}

internal fun hifzWords(text: String): List<String> =
    text.trim().split(Regex("\\s+")).filter { hifzClean(it).isNotEmpty() }

internal fun hifzEditDist(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    val dp = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = dp[0]
        dp[0] = i
        for (j in 1..b.length) {
            val tmp = dp[j]
            dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + if (a[i - 1] == b[j - 1]) 0 else 1)
            prev = tmp
        }
    }
    return dp[b.length]
}

internal fun hifzScoreWords(expected: List<String>, actual: List<String>): Int {
    if (expected.isEmpty() || actual.isEmpty()) return 0
    var hits = 0
    expected.forEachIndexed { idx, w ->
        val got = actual.getOrNull(idx) ?: return@forEachIndexed
        val ne = hifzClean(w)
        val ng = hifzClean(got)
        if (ne == ng) hits += 100
        else if (hifzEditDist(ne, ng) <= 1 && ne.length >= 3) hits += 70
    }
    return (hits / expected.size).coerceIn(0, 100)
}

private val studioSurahPicks = listOf(1, 112, 113, 114, 108, 103, 97, 67, 36, 18)

// ─────────────────────────────────────────────────────────────────────────────
// #1 — Continue-the-Ayah Live Voice Exam (Shows only opening 2–3 words)
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContinueAyahVoiceExamScreen(viewModel: EcosystemViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    val verses by viewModel.hifzVerses.collectAsStateWithLifecycle()
    val isLoading by viewModel.hifzVersesLoading.collectAsStateWithLifecycle()

    var surah by remember { mutableIntStateOf(1) }
    var ayahIdx by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }
    var spokenList by remember { mutableStateOf(emptyList<String>()) }
    var isListening by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(false) }
    var useVoice by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf("") }

    LaunchedEffect(surah) {
        viewModel.loadHifzSurah(surah)
        ayahIdx = 0; typed = ""; spokenList = emptyList(); revealed = false
    }

    val verse = verses.getOrNull(ayahIdx)
    val allWords = remember(verse) { verse?.let { hifzWords(it.textUthmani) } ?: emptyList() }
    val promptCount = if (allWords.size <= 3) 1 else if (allWords.size <= 7) 2 else 3
    val promptWords = allWords.take(promptCount)
    val targetRest = allWords.drop(promptCount)
    val answerWords = if (useVoice) spokenList else hifzWords(typed)
    val score = hifzScoreWords(targetRest, answerWords)
    val progAnim by animateFloatAsState(
        if (targetRest.isEmpty()) 0f else (answerWords.size.toFloat() / targetRest.size).coerceIn(0f, 1f),
        tween(260),
        label = "cont_prog"
    )

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    fun startMic() {
        if (recognizer == null) {
            statusText = L10n.pick(lang, "التعرف الصوتي غير متوفر — استخدم الكتابة.", "Speech unavailable — use typing.")
            useVoice = false; return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching { recognizer.startListening(intent); isListening = true }
    }
    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(e: Int) { isListening = false }
            override fun onResults(r: Bundle?) {
                val txt = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (txt.isNotBlank()) spokenList = spokenList + hifzWords(txt)
                isListening = false
            }
            override fun onPartialResults(r: Bundle?) {}
            override fun onEvent(t: Int, b: Bundle?) {}
        })
        onDispose { runCatching { recognizer?.cancel(); recognizer?.destroy() } }
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startMic() else statusText = L10n.pick(lang, "يرجى السماح بالميكروفون أو التحول للكتابة.", "Allow mic or switch to typing.")
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().testTag("continue_ayah_exam_screen")) {
        NoorScreenHeader(
            title = L10n.pick(lang, "اختبار الإكمال الغيبي بالصوت", "Voice Continuation Exam"),
            subtitle = L10n.pick(lang, "يعرض بداية الآية فقط وأنت تُكملها غيباً بصوتك أو كتابةً", "Only the opening words shown — recite the rest live"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(studioSurahPicks) { n ->
                        val sm = SurahCatalog.findSurah(n)
                        val active = surah == n
                        Surface(
                            onClick = { surah = n },
                            shape = CircleShape,
                            color = if (active) GoldPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, if (active) GoldPrimary else Color.Transparent),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(sm.nameAr, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    if (isLoading) {
                        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = GoldPrimary) }
                    } else if (verse != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (ayahIdx > 0) { ayahIdx -= 1; typed = ""; spokenList = emptyList(); revealed = false } }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Prev")
                            }
                            Text(
                                "${SurahCatalog.findSurah(surah).nameAr} : ${verse.numberInSurah}",
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.goldAccent
                            )
                            IconButton(onClick = { if (ayahIdx < verses.lastIndex) { ayahIdx += 1; typed = ""; spokenList = emptyList(); revealed = false } }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Next")
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        // Prompt Opening Words
                        Box(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(GoldPrimary.copy(alpha = 0.14f))
                                .border(1.dp, GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = promptWords.joinToString(" ") + "  ………",
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 26.sp,
                                color = colors.goldAccent,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { progAnim },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = if (score >= 80) EmeraldPrimary else GoldPrimary,
                            trackColor = GoldPrimary.copy(alpha = 0.15f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            L10n.pick(lang, "الدقة الحالية: $score% (${answerWords.size}/${targetRest.size} كلمة)", "Accuracy: $score% (${answerWords.size}/${targetRest.size})"),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (score >= 80) EmeraldPrimary else colors.goldAccent,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(10.dp))
                        if (answerWords.isNotEmpty() || revealed) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val displayList = if (revealed) targetRest else answerWords
                                displayList.forEachIndexed { idx, w ->
                                    val ok = revealed || (idx < targetRest.size && hifzClean(targetRest[idx]) == hifzClean(w))
                                    val tint = if (ok) EmeraldPrimary else Color(0xFFE57373)
                                    Surface(shape = RoundedCornerShape(10.dp), color = tint.copy(alpha = 0.15f)) {
                                        Text(w, fontFamily = AmiriQuranFontFamily, fontSize = 22.sp, color = tint, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        if (!useVoice) {
                            OutlinedTextField(
                                value = typed,
                                onValueChange = { typed = it },
                                label = { Text(L10n.pick(lang, "أكمل الآية من حفظك…", "Complete the ayah…")) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    useVoice = true
                                    if (isListening) {
                                        runCatching { recognizer?.stopListening() }; isListening = false
                                    } else {
                                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (ok) startMic() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isListening) Color(0xFFE53935) else EmeraldPrimary),
                                modifier = Modifier.weight(1.3f).heightIn(min = 50.dp)
                            ) {
                                Icon(if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isListening) L10n.pick(lang, "إيقاف", "Stop") else L10n.pick(lang, "أكمل بالصوت", "Speak Rest"), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = { useVoice = !useVoice }, modifier = Modifier.heightIn(min = 50.dp)) {
                                Text(if (useVoice) L10n.pick(lang, "كتابة", "Type") else L10n.pick(lang, "صوت", "Mic"))
                            }
                            OutlinedButton(onClick = { revealed = !revealed }, modifier = Modifier.heightIn(min = 50.dp)) {
                                Text(if (revealed) L10n.pick(lang, "إخفاء", "Hide") else L10n.pick(lang, "الحل", "Show"))
                            }
                        }
                        if (statusText.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(statusText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #2 — Quran Shadowing Studio (Listen to Reciter → Echo Live Behind Voice)
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuranShadowingStudioScreen(viewModel: EcosystemViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    val verses by viewModel.hifzVerses.collectAsStateWithLifecycle()
    val isLoading by viewModel.hifzVersesLoading.collectAsStateWithLifecycle()

    var surah by remember { mutableIntStateOf(1) }
    var ayahIdx by remember { mutableIntStateOf(0) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var isPlaying by remember { mutableStateOf(false) }
    var loopAudio by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var echoedWords by remember { mutableStateOf(emptyList<String>()) }
    var phase by remember { mutableIntStateOf(0) } // 0=Listen, 1=Your Turn

    val player = remember { MediaPlayer() }
    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    LaunchedEffect(surah) {
        viewModel.loadHifzSurah(surah)
        ayahIdx = 0; echoedWords = emptyList(); phase = 0
        runCatching { if (player.isPlaying) player.stop() }
        isPlaying = false
    }

    val verse = verses.getOrNull(ayahIdx)
    val expected = remember(verse) { verse?.let { hifzWords(it.textUthmani) } ?: emptyList() }
    val score = hifzScoreWords(expected, echoedWords)

    fun playCurrentAyah() {
        val url = verse?.audioUrl.orEmpty()
        if (url.isBlank()) return
        runCatching {
            player.reset()
            player.setDataSource(url)
            player.isLooping = loopAudio
            player.setOnPreparedListener { mp ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed) }
                }
                mp.start()
                isPlaying = true
                phase = 0
            }
            player.setOnCompletionListener {
                isPlaying = false
                if (!loopAudio) phase = 1
            }
            player.prepareAsync()
        }.onFailure { isPlaying = false }
    }

    fun startShadowMic() {
        if (recognizer == null) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching { echoedWords = emptyList(); recognizer.startListening(intent); isListening = true }
    }

    DisposableEffect(Unit) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(e: Int) { isListening = false }
            override fun onResults(r: Bundle?) {
                val txt = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                echoedWords = hifzWords(txt)
                isListening = false
            }
            override fun onPartialResults(r: Bundle?) {}
            override fun onEvent(t: Int, b: Bundle?) {}
        })
        onDispose {
            runCatching { player.release() }
            runCatching { recognizer?.cancel(); recognizer?.destroy() }
        }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startShadowMic()
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().testTag("quran_shadowing_studio")) {
        NoorScreenHeader(
            title = L10n.pick(lang, "المعلّم الصوتي بالمقاطع (Shadowing)", "Quran Shadowing Studio"),
            subtitle = L10n.pick(lang, "استمع للآية بسرعة تناسبك ثم ردّدها بصوتك وقِس دقة كل كلمة", "Listen to reciter, then echo live behind your voice"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(studioSurahPicks) { n ->
                        val active = surah == n
                        Surface(
                            onClick = { surah = n },
                            shape = CircleShape,
                            color = if (active) EmeraldPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, if (active) EmeraldPrimary else Color.Transparent),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(SurahCatalog.findSurah(n).nameAr, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    if (isLoading || verse == null) {
                        Box(Modifier.fillMaxWidth().height(130.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = GoldPrimary) }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (ayahIdx > 0) { ayahIdx -= 1; echoedWords = emptyList(); phase = 0 } }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Prev")
                            }
                            Surface(shape = CircleShape, color = (if (phase == 0) GoldPrimary else EmeraldPrimary).copy(alpha = 0.2f)) {
                                Text(
                                    if (phase == 0) L10n.pick(lang, "١. استمع للآية", "1. Listen") else L10n.pick(lang, "٢. دورك الآن", "2. Your Turn"),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    fontWeight = FontWeight.Bold,
                                    color = if (phase == 0) colors.goldAccent else EmeraldPrimary
                                )
                            }
                            IconButton(onClick = { if (ayahIdx < verses.lastIndex) { ayahIdx += 1; echoedWords = emptyList(); phase = 0 } }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Next")
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = verse.textUthmani,
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 25.sp,
                            lineHeight = 44.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))

                        // Speed Controls
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.25f to "1.25x").forEach { (spVal, lbl) ->
                                val active = speed == spVal
                                Surface(
                                    onClick = { speed = spVal },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) GoldPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, if (active) GoldPrimary else Color.Transparent),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) { Text(lbl, fontWeight = FontWeight.Bold) }
                                }
                            }
                            Surface(
                                onClick = { loopAudio = !loopAudio },
                                shape = RoundedCornerShape(12.dp),
                                color = if (loopAudio) EmeraldPrimary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (loopAudio) EmeraldPrimary else Color.Transparent),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Icon(Icons.Rounded.Repeat, "Loop", tint = if (loopAudio) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (isPlaying) { runCatching { player.pause() }; isPlaying = false }
                                    else playCurrentAyah()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF1A1405)),
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                            ) {
                                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isPlaying) L10n.pick(lang, "إيقاف", "Pause") else L10n.pick(lang, "استمع", "Play"), fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    phase = 1
                                    if (isListening) { runCatching { recognizer?.stopListening() }; isListening = false }
                                    else {
                                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (ok) startShadowMic() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isListening) Color(0xFFE53935) else EmeraldPrimary),
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                            ) {
                                Icon(if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isListening) L10n.pick(lang, "جاري...", "Stop") else L10n.pick(lang, "ردّد خلفه", "Echo Now"), fontWeight = FontWeight.Bold)
                            }
                        }

                        if (echoedWords.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                L10n.pick(lang, "نتيجة الترديد: $score%", "Shadow Score: $score%"),
                                fontWeight = FontWeight.Bold,
                                color = if (score >= 80) EmeraldPrimary else colors.goldAccent
                            )
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                echoedWords.forEachIndexed { idx, w ->
                                    val ok = idx < expected.size && hifzClean(expected[idx]) == hifzClean(w)
                                    val tint = if (ok) EmeraldPrimary else Color(0xFFE57373)
                                    Surface(shape = RoundedCornerShape(8.dp), color = tint.copy(alpha = 0.14f)) {
                                        Text(w, fontFamily = AmiriQuranFontFamily, fontSize = 20.sp, color = tint, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
