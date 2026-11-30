package com.example.ui.screens.ecosystem

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.HadithHifzProgress
import com.example.domain.hadith.ExamDifficultyTier
import com.example.domain.hadith.HadithHardExamEngine
import com.example.domain.hadith.HadithMotivationEngine
import com.example.domain.hadith.HardExamMistake
import com.example.domain.hadith.HardExamQuestion
import com.example.domain.hadith.HardExamSummary
import com.example.domain.hadith.HardQuestionType
import com.example.domain.hadith.SahihHadithItem
import com.example.domain.model.AppLanguage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.i18n.L10n
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import kotlinx.coroutines.delay

private enum class HardExamStage {
    LOBBY,
    ACTIVE,
    RESULTS
}

@Composable
fun HadithHardExamTab(
    lang: AppLanguage,
    progress: HadithHifzProgress,
    combinedPool: List<SahihHadithItem>,
    onExamFinished: (HardExamSummary) -> Unit,
    onGoToReviewCenter: () -> Unit
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current

    var stage by remember { mutableStateOf(HardExamStage.LOBBY) }
    var selectedTier by remember { mutableStateOf(ExamDifficultyTier.HARD_HAFIZ) }
    var useMemorizedOnly by remember { mutableStateOf(false) }

    val memorizedPool = remember(combinedPool, progress.memorizedIds) {
        combinedPool.filter { it.id in progress.memorizedIds }
    }

    // Active exam session state
    var questions by remember { mutableStateOf<List<HardExamQuestion>>(emptyList()) }
    var currentIdx by remember { mutableIntStateOf(0) }
    var heartsLeft by remember { mutableIntStateOf(3) }
    var secondsLeft by remember { mutableIntStateOf(25) }
    var correctCount by remember { mutableIntStateOf(0) }
    var mistakes by remember { mutableStateOf<List<HardExamMistake>>(emptyList()) }
    var answeredCurrent by remember { mutableStateOf(false) }
    var selectedOptionIdx by remember { mutableIntStateOf(-1) }
    var lastAnswerCorrect by remember { mutableStateOf(false) }
    var recallInput by remember { mutableStateOf("") }
    var recallScorePercent by remember { mutableIntStateOf(-1) }
    var isListeningMic by remember { mutableStateOf(false) }
    var summaryResult by remember { mutableStateOf<HardExamSummary?>(null) }

    // SpeechRecognizer for STRICT_MEMORY_RECALL
    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(recognizer) {
        onDispose {
            runCatching { recognizer?.destroy() }
        }
    }

    fun startArabicSpeechRecall() {
        val sr = recognizer ?: run {
            Toast.makeText(
                context,
                L10n.pick(lang, "التعرّف الصوتي غير متاح على هذا الجهاز — يمكنك الكتابة مباشرة", "Speech recognition unavailable — please type directly"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListeningMic = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListeningMic = false }
            override fun onError(error: Int) { isListeningMic = false }
            override fun onResults(results: Bundle?) {
                isListeningMic = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    recallInput = if (recallInput.isBlank()) spoken else "$recallInput $spoken"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    recallInput = partial
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching { sr.startListening(intent) }.onFailure { isListeningMic = false }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startArabicSpeechRecall()
        } else {
            Toast.makeText(
                context,
                L10n.pick(lang, "يلزم إذن الميكروفون للتسميع الصوتي — يمكنك الكتابة بدلاً منه", "Microphone permission required — you can type instead"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun finishExam(totalAnsweredCount: Int) {
        runCatching { recognizer?.stopListening() }
        isListeningMic = false
        val summary = HadithHardExamEngine.evaluateSummary(
            tier = selectedTier,
            correctCount = correctCount,
            totalAnswered = totalAnsweredCount,
            mistakes = mistakes
        )
        summaryResult = summary
        stage = HardExamStage.RESULTS
        onExamFinished(summary)
    }

    fun startExam(tier: ExamDifficultyTier) {
        val pool = if (useMemorizedOnly && memorizedPool.size >= 3) memorizedPool else combinedPool
        val generated = HadithHardExamEngine.generateExam(pool = pool, tier = tier)
        selectedTier = tier
        questions = generated
        currentIdx = 0
        heartsLeft = tier.maxHearts
        secondsLeft = tier.secondsPerQuestion
        correctCount = 0
        mistakes = emptyList()
        answeredCurrent = false
        selectedOptionIdx = -1
        lastAnswerCorrect = false
        recallInput = ""
        recallScorePercent = -1
        summaryResult = null
        stage = HardExamStage.ACTIVE
    }

    fun recordMcqAnswer(q: HardExamQuestion, chosenIdx: Int) {
        if (answeredCurrent) return
        selectedOptionIdx = chosenIdx
        answeredCurrent = true
        val isCorrect = chosenIdx == q.correctOptionIndex
        lastAnswerCorrect = isCorrect
        if (isCorrect) {
            correctCount += 1
        } else {
            heartsLeft = (heartsLeft - 1).coerceAtLeast(0)
            mistakes = mistakes + HardExamMistake(
                question = q,
                userAnswerLabel = q.options.getOrElse(chosenIdx) {
                    L10n.pick(lang, "انتهى الوقت ⏱️", "Time expired ⏱️")
                },
                correctAnswerLabel = q.options.getOrElse(q.correctOptionIndex) { q.explanationAr }
            )
        }
    }

    fun evaluateStrictRecall(q: HardExamQuestion) {
        if (answeredCurrent) return
        runCatching { recognizer?.stopListening() }
        isListeningMic = false
        val eval = HadithMotivationEngine.evaluateRecitation(q.expectedRecallText, recallInput)
        recallScorePercent = eval.accuracyPercent
        answeredCurrent = true
        val isCorrect = eval.accuracyPercent >= 75
        lastAnswerCorrect = isCorrect
        if (isCorrect) {
            correctCount += 1
        } else {
            heartsLeft = (heartsLeft - 1).coerceAtLeast(0)
            mistakes = mistakes + HardExamMistake(
                question = q,
                userAnswerLabel = recallInput.ifBlank { L10n.pick(lang, "(إجابة فارغة)", "(Empty)") } + " (${eval.accuracyPercent}%)",
                correctAnswerLabel = q.expectedRecallText
            )
        }
    }

    fun advanceOrFinish() {
        val answeredSoFar = currentIdx + 1
        if (heartsLeft <= 0 || currentIdx >= questions.lastIndex) {
            finishExam(answeredSoFar)
        } else {
            currentIdx += 1
            answeredCurrent = false
            selectedOptionIdx = -1
            lastAnswerCorrect = false
            recallInput = ""
            recallScorePercent = -1
            secondsLeft = selectedTier.secondsPerQuestion
        }
    }

    // Live countdown timer per question
    LaunchedEffect(stage, currentIdx, answeredCurrent) {
        if (stage == HardExamStage.ACTIVE && !answeredCurrent && questions.isNotEmpty()) {
            val q = questions.getOrNull(currentIdx) ?: return@LaunchedEffect
            while (secondsLeft > 0 && !answeredCurrent && stage == HardExamStage.ACTIVE) {
                delay(1000L)
                secondsLeft -= 1
            }
            if (secondsLeft <= 0 && !answeredCurrent && stage == HardExamStage.ACTIVE) {
                if (q.type == HardQuestionType.STRICT_MEMORY_RECALL) {
                    evaluateStrictRecall(q)
                } else {
                    recordMcqAnswer(q, -1)
                }
            }
        }
    }

    when (stage) {
        HardExamStage.LOBBY -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("hadith_hard_exam_lobby"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header & Best Record Card
                item {
                    LiquidGlassCard(strong = true, goldBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, "اختبارات الحُفّاظ الصعبة والمتقدمة 🔥", "Hard Exams for Hadith Memorizers 🔥"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = noorColors.goldAccent
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "كشف التحريف الخفي · تحقيق الرواة · تخريج الصحيحين · استحضار من الذاكرة الصافية",
                                        "Tamper detection · Companion narrators · Sahihain grading · Pure memory recall"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmeraldPrimary.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = L10n.pick(lang, "🏆 أفضل نتيجة: ${progress.bestHardExamScore}%", "🏆 Best Score: ${progress.bestHardExamScore}%"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            Text(
                                text = L10n.pick(lang, "اختبارات مجتازة: ${progress.hardExamsPassed}", "Passed: ${progress.hardExamsPassed}"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SemanticSuccess
                            )
                        }
                    }
                }

                // Scope Selector (Memorized Hadiths vs Full Sahihain Pool)
                item {
                    LiquidGlassCard {
                        Text(
                            text = L10n.pick(lang, "نطاق الاختبار:", "Exam Scope:"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassChip(
                                label = L10n.pick(lang, "الصحيحان (${combinedPool.size})", "Full Pool (${combinedPool.size})"),
                                selected = !useMemorizedOnly,
                                onClick = { useMemorizedOnly = false },
                                modifier = Modifier.testTag("exam_scope_full")
                            )
                            LiquidGlassChip(
                                label = L10n.pick(lang, "محفوظاتي (${memorizedPool.size})", "My Memorized (${memorizedPool.size})"),
                                selected = useMemorizedOnly,
                                onClick = {
                                    if (memorizedPool.size >= 3) {
                                        useMemorizedOnly = true
                                    } else {
                                        Toast.makeText(
                                            context,
                                            L10n.pick(lang, "احفظ 3 أحاديث على الأقل لاختبار محفوظاتك فقط", "Memorize at least 3 Hadiths to test only memorized items"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.testTag("exam_scope_memorized")
                            )
                        }
                    }
                }

                // 3 Difficulty Tier Cards
                items(ExamDifficultyTier.entries, key = { it.key }) { tier ->
                    val isSelected = selectedTier == tier
                    LiquidGlassCard(
                        strong = isSelected,
                        goldBorder = isSelected,
                        onClick = { selectedTier = tier },
                        modifier = Modifier.testTag("exam_tier_${tier.key}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.pick(lang, tier.titleAr, tier.titleEn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) GoldPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldPrimary.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "+${tier.xpBonus} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.goldAccent
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = L10n.pick(lang, tier.subtitleAr, tier.subtitleEn),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "درجة النجاح المطلوبة: ${tier.passThresholdPercent}% فأكثر",
                                "Pass threshold: ${tier.passThresholdPercent}%+"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldPrimary
                        )
                    }
                }

                // Start CTA
                item {
                    Button(
                        onClick = { startExam(selectedTier) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_hard_exam_btn")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "ابدأ ${selectedTier.titleAr}", "Start ${selectedTier.titleEn}"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        HardExamStage.ACTIVE -> {
            val q = questions.getOrNull(currentIdx)
            if (q != null) {
                val timerColor = when {
                    secondsLeft <= 5 -> SemanticError
                    secondsLeft <= 10 -> SemanticWarning
                    else -> GoldPrimary
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("hadith_hard_exam_active"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top Exam HUD (Question progress, Hearts, Countdown Timer)
                    item {
                        LiquidGlassCard(strong = true, goldBorder = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "سؤال ${currentIdx + 1} / ${questions.size}",
                                        "Q ${currentIdx + 1} / ${questions.size}"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(selectedTier.maxHearts) { idx ->
                                        Icon(
                                            imageVector = if (idx < heartsLeft) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = L10n.pick(lang, "محاولة متبقية", "Heart"),
                                            tint = if (idx < heartsLeft) SemanticError else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(timerColor.copy(alpha = 0.16f))
                                        .border(1.dp, timerColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${secondsLeft}s",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = timerColor
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (currentIdx + 1).toFloat() / questions.size.coerceAtLeast(1).toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = GoldPrimary
                            )
                        }
                    }

                    // Question Card
                    item {
                        LiquidGlassCard {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EmeraldPrimary.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = L10n.pick(lang, q.type.badgeAr, q.type.badgeEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = L10n.pick(lang, q.promptAr, q.promptEn),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = q.displayExcerptAr,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 21.sp,
                                    lineHeight = 36.sp
                                )
                            }
                        }
                    }

                    // Interactive Answer Area
                    if (q.type == HardQuestionType.STRICT_MEMORY_RECALL) {
                        item {
                            LiquidGlassCard {
                                OutlinedTextField(
                                    value = recallInput,
                                    onValueChange = { if (!answeredCurrent) recallInput = it },
                                    enabled = !answeredCurrent,
                                    placeholder = {
                                        Text(L10n.pick(lang, "اكتب بقية الحديث من ذاكرتك أو اضغط الميكروفون...", "Type the rest from memory or tap mic..."))
                                    },
                                    minLines = 3,
                                    maxLines = 6,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("strict_recall_input")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                if (!answeredCurrent) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                if (isListeningMic) {
                                                    runCatching { recognizer?.stopListening() }
                                                    isListeningMic = false
                                                } else {
                                                    val hasPerm = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.RECORD_AUDIO
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (hasPerm) startArabicSpeechRecall()
                                                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isListeningMic) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                                contentDescription = L10n.pick(lang, "تسميع صوتي", "Voice recall"),
                                                tint = if (isListeningMic) SemanticError else GoldPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isListeningMic) L10n.pick(lang, "إيقاف", "Stop") else L10n.pick(lang, "تسميع صوتي", "Speak"),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Button(
                                            onClick = { evaluateStrictRecall(q) },
                                            enabled = recallInput.trim().isNotEmpty(),
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("verify_strict_recall_btn")
                                        ) {
                                            Text(L10n.pick(lang, "تحقق من الدقة ✓", "Verify ✓"), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else if (recallScorePercent >= 0) {
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "دقة استحضارك: $recallScorePercent% ${if (lastAnswerCorrect) "— إجابة متقنة ✅" else "— دون 75% ❌"}",
                                            "Recall accuracy: $recallScorePercent% ${if (lastAnswerCorrect) "— Passed ✅" else "— Below 75% ❌"}"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (lastAnswerCorrect) SemanticSuccess else SemanticError
                                    )
                                }
                            }
                        }
                    } else {
                        items(q.options.indices.toList(), key = { "opt_${q.id}_$it" }) { optIdx ->
                            val optText = q.options[optIdx]
                            val borderColor = when {
                                !answeredCurrent -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                optIdx == q.correctOptionIndex -> SemanticSuccess
                                optIdx == selectedOptionIdx -> SemanticError
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            }
                            val bgColor = when {
                                !answeredCurrent -> MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                                optIdx == q.correctOptionIndex -> SemanticSuccess.copy(alpha = 0.16f)
                                optIdx == selectedOptionIdx -> SemanticError.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgColor)
                                    .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
                                    .clickable(enabled = !answeredCurrent) { recordMcqAnswer(q, optIdx) }
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                                    .testTag("exam_option_$optIdx"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = optText,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (answeredCurrent && optIdx == q.correctOptionIndex) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SemanticSuccess, modifier = Modifier.size(20.dp))
                                } else if (answeredCurrent && optIdx == selectedOptionIdx) {
                                    Icon(Icons.Rounded.Error, contentDescription = null, tint = SemanticError, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    // Immediate Scholarly Explanation & Next Question Button
                    if (answeredCurrent) {
                        item {
                            LiquidGlassCard(goldBorder = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (lastAnswerCorrect) Icons.Rounded.Verified else Icons.Rounded.Error,
                                        contentDescription = null,
                                        tint = if (lastAnswerCorrect) SemanticSuccess else SemanticError,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (lastAnswerCorrect) {
                                            L10n.pick(lang, "أحسنت! إجابة دقيقة متقنة 🌟", "Excellent! Accurate answer 🌟")
                                        } else {
                                            L10n.pick(lang, "تحتاج تثبيتاً — أُضيف الحديث للمراجعة العاجلة", "Needs strengthening — added to Urgent Review")
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (lastAnswerCorrect) SemanticSuccess else SemanticError
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = L10n.pick(lang, q.explanationAr, q.explanationEn),
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 17.sp,
                                    lineHeight = 28.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { advanceOrFinish() },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("next_exam_question_btn")
                                ) {
                                    val isEnding = heartsLeft <= 0 || currentIdx >= questions.lastIndex
                                    Text(
                                        text = if (isEnding) {
                                            L10n.pick(lang, "عرض النتيجة وتدقيق الأخطاء 🏆", "View Results & Audit 🏆")
                                        } else {
                                            L10n.pick(lang, "السؤال التالي ⬅", "Next Question ->")
                                        },
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HardExamStage.RESULTS -> {
            val summary = summaryResult
            if (summary != null) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("hadith_hard_exam_results"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LiquidGlassCard(strong = true, goldBorder = summary.passed) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = if (summary.passed) GoldPrimary else SemanticWarning,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${summary.scorePercent}%",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (summary.passed) SemanticSuccess else SemanticWarning
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "أجبت بدقة على ${summary.correctCount} من ${summary.totalAnswered} · +${summary.xpEarned} نقطة نور",
                                        "${summary.correctCount} / ${summary.totalAnswered} correct · +${summary.xpEarned} XP"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = L10n.pick(lang, summary.rankVerdictAr, summary.rankVerdictEn),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (summary.mistakes.isNotEmpty()) {
                        item {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "📋 تدقيق الأخطاء (${summary.mistakes.size}) — أُضيفت تلقائياً لمركز المراجعة العاجلة:",
                                    "📋 Mistake Audit (${summary.mistakes.size}) — added to Urgent Review:"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = SemanticError
                            )
                        }
                        items(summary.mistakes, key = { "err_${it.question.id}" }) { m ->
                            LiquidGlassCard {
                                Text(
                                    text = L10n.pick(lang, m.question.hadith.titleAr, m.question.hadith.titleEn),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.goldAccent
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = L10n.pick(lang, "إجابتك: ${m.userAnswerLabel}", "Your answer: ${m.userAnswerLabel}"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticError
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = L10n.pick(lang, "الصواب: ${m.correctAnswerLabel}", "Correct: ${m.correctAnswerLabel}"),
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 17.sp,
                                    lineHeight = 28.sp,
                                    color = SemanticSuccess,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { stage = HardExamStage.LOBBY },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("retry_hard_exam_btn")
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(L10n.pick(lang, "اختبار جديد", "New Exam"), fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onGoToReviewCenter,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("go_to_review_center_btn")
                            ) {
                                Text(L10n.pick(lang, "مركز المراجعة 🔥", "Review Center 🔥"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
