package com.example.ui.screens.ecosystem

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.domain.hadith.HadithMotivationEngine
import com.example.domain.hadith.HadithRecitationEvaluation
import com.example.domain.hadith.SahihHadithItem
import com.example.domain.hadith.SahihainHadithCatalog
import com.example.domain.model.AppLanguage
import com.example.ui.components.LiquidGlassChip
import com.example.ui.i18n.L10n
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess
import java.util.Locale

private enum class TrainerMode {
    LISTEN_REPEAT,
    BLUR_HIDE,
    CLOZE_GAME,
    VOICE_CHECK
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HadithMemorizationTrainerDialog(
    hadith: SahihHadithItem,
    lang: AppLanguage,
    alreadyMemorized: Boolean,
    onDismiss: () -> Unit,
    onCompletedMemorization: (earnedStars: Int) -> Unit
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current

    var mode by remember(hadith.id) { mutableStateOf(TrainerMode.LISTEN_REPEAT) }
    var chunkedMode by remember(hadith.id) { mutableStateOf(false) }
    var repeatCount by remember(hadith.id) { mutableIntStateOf(0) }
    val repeatTarget = 7

    // Progressive Hide state
    var hideLevel by remember(hadith.id) { mutableIntStateOf(1) } // 1=30%, 2=65%, 3=100%
    val revealedWordIndices = remember(hadith.id, hideLevel) { mutableStateListOf<Int>() }
    val arabicTokens = remember(hadith.id) {
        hadith.arabicText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }

    // Cloze Quiz state
    val clozeQuiz = remember(hadith.id) { HadithMotivationEngine.buildClozeQuiz(hadith.arabicText) }
    val filledAnswers = remember(hadith.id) { mutableStateListOf<String>() }
    var clozeFeedback by remember(hadith.id) { mutableStateOf<String?>(null) }

    // Arabic TextToSpeech for gentle audio reading & repetition
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale("ar")
                engine?.setSpeechRate(0.88f)
                ttsReady = true
            }
        }
        engine
    }

    // Voice Recitation SpeechRecognizer state
    var isListening by remember { mutableStateOf(false) }
    var spokenTranscript by remember(hadith.id) { mutableStateOf("") }
    var voiceEvaluation by remember(hadith.id) { mutableStateOf<HadithRecitationEvaluation?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun stopVoiceListening() {
        runCatching { speechRecognizer?.stopListening() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        isListening = false
    }

    fun startVoiceListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Toast.makeText(
                context,
                L10n.pick(lang, "التعرف الصوتي غير متوفر على هذا الجهاز", "Speech recognition unavailable on this device"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        stopVoiceListening()
        runCatching { tts.stop() }
        isSpeaking = false
        spokenTranscript = ""
        voiceEvaluation = null

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                if (spokenTranscript.isNotBlank()) {
                    voiceEvaluation = HadithMotivationEngine.evaluateRecitation(hadith.arabicText, spokenTranscript)
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) {
                    spokenTranscript = text
                    voiceEvaluation = HadithMotivationEngine.evaluateRecitation(hadith.arabicText, text)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) spokenTranscript = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2600L)
        }
        speechRecognizer = sr
        sr.startListening(intent)
        isListening = true
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            Toast.makeText(
                context,
                L10n.pick(lang, "يرجى السماح بالمايكروفون للتسميع الصوتي", "Microphone permission is needed for voice check"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopVoiceListening()
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    fun speakHadith(repeatTimes: Int) {
        if (!ttsReady) return
        runCatching {
            tts.stop()
            isSpeaking = true
            repeat(repeatTimes) { idx ->
                val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                tts.speak(hadith.arabicText, queueMode, null, "hadith_${hadith.id}_$idx")
                if (idx < repeatTimes - 1) {
                    tts.playSilentUtterance(900L, TextToSpeech.QUEUE_ADD, "pause_$idx")
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 22.dp)
                .heightIn(max = 700.dp)
                .testTag("hadith_trainer_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.pick(lang, hadith.titleAr, hadith.titleEn),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = hadith.sourceCitation(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.goldAccent
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = L10n.pick(lang, "إغلاق", "Close"))
                    }
                }

                // 4 Gentle Mode Selector Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "قراءة وتكرار", "Read & Repeat"),
                        selected = mode == TrainerMode.LISTEN_REPEAT,
                        onClick = { mode = TrainerMode.LISTEN_REPEAT }
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "إخفاء تدريجي", "Blur Hide"),
                        selected = mode == TrainerMode.BLUR_HIDE,
                        onClick = { mode = TrainerMode.BLUR_HIDE }
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "لعبة التثبيت", "Fill Blanks"),
                        selected = mode == TrainerMode.CLOZE_GAME,
                        onClick = { mode = TrainerMode.CLOZE_GAME }
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "تسميع صوتي", "Voice Check"),
                        selected = mode == TrainerMode.VOICE_CHECK,
                        onClick = { mode = TrainerMode.VOICE_CHECK }
                    )
                }

                // Scrollable Interactive Trainer Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (mode) {
                        TrainerMode.LISTEN_REPEAT -> {
                            // Audio + Chunking Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { speakHadith(1) },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(L10n.pick(lang, "استماع", "Listen"), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { speakHadith(3) },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(L10n.pick(lang, "تكرار 3×", "Repeat 3x"), maxLines = 1)
                                }
                                if (isSpeaking) {
                                    IconButton(
                                        onClick = {
                                            runCatching { tts.stop() }
                                            isSpeaking = false
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = GoldPrimary)
                                    }
                                }
                            }

                            // Chunk toggle chip
                            LiquidGlassChip(
                                label = if (chunkedMode) {
                                    L10n.pick(lang, "عرض المتن كاملاً", "Show Full Text")
                                } else {
                                    L10n.pick(lang, "تقسيم الحديث لمقاطع قصيرة للحفظ السهل ✨", "Split into Gentle Bite-Sized Phrases ✨")
                                },
                                selected = chunkedMode,
                                onClick = { chunkedMode = !chunkedMode }
                            )

                            // Hadith Text Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(EmeraldPrimary.copy(alpha = 0.08f))
                                    .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (hadith.narratorAr.isNotBlank()) {
                                    Text(
                                        text = L10n.pick(lang, "عن ${hadith.narratorAr}:", "Narrated by ${hadith.narratorEn}:"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = noorColors.goldAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (chunkedMode) {
                                    val phrases = remember(hadith.id) {
                                        SahihainHadithCatalog.splitIntoGentlePhrases(hadith.arabicText)
                                    }
                                    phrases.forEachIndexed { idx, phrase ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(GoldPrimary.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = noorColors.goldAccent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = phrase,
                                                fontFamily = AmiriFontFamily,
                                                fontSize = 20.sp,
                                                lineHeight = 32.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = hadith.arabicText,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 36.sp
                                    )
                                }

                                val trans = hadith.localizedTranslation(lang)
                                if (trans.isNotBlank()) {
                                    Text(
                                        text = trans,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 20.sp
                                    )
                                }
                                if (hadith.benefitAr.isNotBlank()) {
                                    Text(
                                        text = L10n.pick(lang, "💡 الفائدة اللطيفة: ${hadith.benefitAr}", "💡 Gentle Reflection: ${hadith.benefitEn}"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Gentle 7-Bead Repetition Counter
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(GoldPrimary.copy(alpha = 0.09f))
                                    .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .clickable { if (repeatCount < repeatTarget) repeatCount++ }
                                    .padding(14.dp)
                                    .testTag("hadith_repeat_counter_card"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "سبحة التكرار اللطيف (اقرأ واضغط)",
                                            "Gentle Repeat Counter (Read & Tap)"
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.goldAccent
                                    )
                                    Text(
                                        text = "$repeatCount / $repeatTarget",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (repeatCount >= repeatTarget) SemanticSuccess else noorColors.goldAccent
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (repeatCount.toFloat() / repeatTarget.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                                    color = if (repeatCount >= repeatTarget) SemanticSuccess else GoldPrimary
                                )
                                Text(
                                    text = if (repeatCount >= repeatTarget) {
                                        L10n.pick(lang, "ما شاء الله! أتممت 7 تكرارات — جرّب الآن الإخفاء التدريجي أو التسميع 🌟", "MashaAllah! 7 repetitions done — try Blur Hide or Voice Check now 🌟")
                                    } else {
                                        L10n.pick(lang, "كرّر الحديث بهدوء 7 مرات لتثبيته في الذاكرة دون عناء 🌿", "Calmly repeat 7 times for effortless long-term memory 🌿")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        TrainerMode.BLUR_HIDE -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassChip(
                                    label = L10n.pick(lang, "سهل 30%", "Gentle 30%"),
                                    selected = hideLevel == 1,
                                    onClick = { hideLevel = 1 }
                                )
                                LiquidGlassChip(
                                    label = L10n.pick(lang, "متوسط 65%", "Medium 65%"),
                                    selected = hideLevel == 2,
                                    onClick = { hideLevel = 2 }
                                )
                                LiquidGlassChip(
                                    label = L10n.pick(lang, "تحدي 100%", "Master 100%"),
                                    selected = hideLevel == 3,
                                    onClick = { hideLevel = 3 }
                                )
                            }
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "اضغط على أي كلمة مخفية لتكشفها بلطف وتختبر ذاكرتك:",
                                    "Tap any hidden golden pill to gently peek and verify your memory:"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(EmeraldPrimary.copy(alpha = 0.08f))
                                    .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                arabicTokens.forEachIndexed { idx, word ->
                                    val shouldHide = when (hideLevel) {
                                        1 -> idx % 3 == 1
                                        2 -> idx % 3 != 0
                                        else -> true
                                    }
                                    val isRevealed = !shouldHide || idx in revealedWordIndices
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isRevealed) Color.Transparent
                                                else GoldPrimary.copy(alpha = 0.24f)
                                            )
                                            .border(
                                                width = if (isRevealed) 0.dp else 1.dp,
                                                color = if (isRevealed) Color.Transparent else GoldPrimary.copy(alpha = 0.6f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable(enabled = shouldHide) {
                                                if (idx in revealedWordIndices) {
                                                    revealedWordIndices.remove(idx)
                                                } else {
                                                    revealedWordIndices.add(idx)
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isRevealed) word else "${word.firstOrNull() ?: '؟'}•••",
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 20.sp,
                                            color = if (isRevealed) MaterialTheme.colorScheme.onSurface else noorColors.goldAccent
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { revealedWordIndices.clear() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(L10n.pick(lang, "إعادة إخفاء الكلمات", "Hide Words Again"))
                            }
                        }

                        TrainerMode.CLOZE_GAME -> {
                            val totalBlanks = clozeQuiz.blankIndices.size
                            val currentBlankPos = filledAnswers.size
                            val isSolved = currentBlankPos >= totalBlanks && totalBlanks > 0

                            Text(
                                text = L10n.pick(
                                    lang,
                                    "اختر الكلمة الصحيحة من الأسفل لإكمال الحديث النبوي بلطف:",
                                    "Tap the matching word below to gently complete the Hadith:"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(EmeraldPrimary.copy(alpha = 0.08f))
                                    .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                clozeQuiz.displayTokens.forEachIndexed { idx, tok ->
                                    val blankSlot = clozeQuiz.blankIndices.indexOf(idx)
                                    if (blankSlot < 0) {
                                        Text(
                                            text = tok,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 20.sp
                                        )
                                    } else if (blankSlot < filledAnswers.size) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(SemanticSuccess.copy(alpha = 0.22f))
                                                .border(1.dp, SemanticSuccess, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = filledAnswers[blankSlot],
                                                fontFamily = AmiriFontFamily,
                                                fontSize = 20.sp,
                                                color = SemanticSuccess,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        val isActiveSlot = blankSlot == currentBlankPos
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isActiveSlot) GoldPrimary.copy(alpha = 0.28f)
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isActiveSlot) GoldPrimary else Color.Transparent,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .padding(horizontal = 12.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = if (isActiveSlot) "؟" else "___",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = noorColors.goldAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = clozeFeedback != null) {
                                Text(
                                    text = clozeFeedback.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSolved) SemanticSuccess else noorColors.goldAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (!isSolved) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    clozeQuiz.optionBank.forEach { option ->
                                        OutlinedButton(
                                            onClick = {
                                                val expected = clozeQuiz.expectedWords.getOrNull(currentBlankPos).orEmpty()
                                                if (HadithMotivationEngine.normalizeArabicWord(option) ==
                                                    HadithMotivationEngine.normalizeArabicWord(expected)
                                                ) {
                                                    filledAnswers.add(expected)
                                                    clozeFeedback = if (filledAnswers.size >= totalBlanks) {
                                                        L10n.pick(lang, "ما شاء الله! أكملت الحديث بنجاح تام 🌟", "MashaAllah! Completed perfectly 🌟")
                                                    } else {
                                                        L10n.pick(lang, "أحسنت! إجابة صحيحة ✨", "Wonderful! Correct word ✨")
                                                    }
                                                } else {
                                                    clozeFeedback = L10n.pick(lang, "قريب جداً 🌿 جرّب كلمة أخرى بلطف", "Very close 🌿 Try another word gently")
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(text = option, fontFamily = AmiriFontFamily, fontSize = 18.sp)
                                        }
                                    }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        filledAnswers.clear()
                                        clozeFeedback = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(L10n.pick(lang, "إعادة اللعبة", "Play Again"))
                                }
                            }
                        }

                        TrainerMode.VOICE_CHECK -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "اضغط المايكروفون وسمّع الحديث بصوتك الهادئ، وسنقيّم حفظك بلطف:",
                                        "Tap the microphone and recite the Hadith aloud for gentle word-by-word feedback:"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Button(
                                    onClick = {
                                        if (isListening) {
                                            stopVoiceListening()
                                            if (spokenTranscript.isNotBlank()) {
                                                voiceEvaluation = HadithMotivationEngine.evaluateRecitation(hadith.arabicText, spokenTranscript)
                                            }
                                        } else {
                                            val hasMic = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasMic) {
                                                startVoiceListening()
                                            } else {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isListening) Color(0xFFD9534F) else EmeraldPrimary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("hadith_voice_mic_button")
                                ) {
                                    Icon(
                                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isListening) {
                                            L10n.pick(lang, "إيقاف وتقييم التسميع", "Stop & Evaluate")
                                        } else {
                                            L10n.pick(lang, "ابدأ التسميع الصوتي للحديث", "Start Voice Recitation")
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (spokenTranscript.isNotBlank()) {
                                    Text(
                                        text = spokenTranscript,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                voiceEvaluation?.let { eval ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if (eval.isPassed) SemanticSuccess.copy(alpha = 0.12f)
                                                else GoldPrimary.copy(alpha = 0.12f)
                                            )
                                            .border(
                                                1.dp,
                                                if (eval.isPassed) SemanticSuccess else GoldPrimary,
                                                RoundedCornerShape(16.dp)
                                            )
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = L10n.pick(lang, "دقة الحفظ: ${eval.accuracyPercent}%", "Recall Accuracy: ${eval.accuracyPercent}%"),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (eval.isPassed) SemanticSuccess else noorColors.goldAccent
                                            )
                                            Text(
                                                text = "${eval.matchedWords}/${eval.totalWords}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = L10n.pick(lang, eval.praiseAr, eval.praiseEn),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            arabicTokens.forEachIndexed { idx, w ->
                                                val ok = eval.wordMatchedFlags.getOrElse(idx) { false }
                                                Text(
                                                    text = w,
                                                    fontFamily = AmiriFontFamily,
                                                    fontSize = 18.sp,
                                                    color = if (ok) SemanticSuccess else noorColors.goldAccent,
                                                    fontWeight = if (ok) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Completion & Gentle Motivation Action
                val computedStars = when {
                    voiceEvaluation?.accuracyPercent ?: 0 >= 90 -> 3
                    filledAnswers.size >= clozeQuiz.blankIndices.size && clozeQuiz.blankIndices.isNotEmpty() -> 3
                    repeatCount >= repeatTarget -> 3
                    else -> 2
                }
                Button(
                    onClick = { onCompletedMemorization(computedStars) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = EmeraldDeep
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("complete_hadith_hifz_button")
                ) {
                    Icon(
                        imageVector = if (alreadyMemorized) Icons.Rounded.Verified else Icons.Rounded.AutoAwesome,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (alreadyMemorized) {
                            L10n.pick(lang, "تثبيت المراجعة (+15 نقطة) ✨", "Log Review (+15 XP) ✨")
                        } else {
                            L10n.pick(lang, "أتممت حفظ هذا الحديث (+${hadith.difficulty.xpReward} نقطة) 🌟", "Mark Hadith Memorized (+${hadith.difficulty.xpReward} XP) 🌟")
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
