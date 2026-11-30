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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.domain.hadith.MasterExamConfig
import com.example.domain.hadith.MasterExamScope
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

@OptIn(ExperimentalLayoutApi::class)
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
    var config by remember { mutableStateOf(MasterExamConfig()) }
    var showHadithPickerDialog by remember { mutableStateOf(false) }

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
                if (partial.isNotBlank()) recallInput = partial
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
            tier = config.tier,
            correctCount = correctCount,
            totalAnswered = totalAnsweredCount,
            mistakes = mistakes,
            passThresholdOverride = config.effectivePassThreshold
        )
        summaryResult = summary
        stage = HardExamStage.RESULTS
        onExamFinished(summary)
    }

    fun startExam() {
        if (config.scope == MasterExamScope.CUSTOM_PICKED && config.selectedHadithIds.isEmpty()) {
            showHadithPickerDialog = true
            Toast.makeText(
                context,
                L10n.pick(lang, "اختر حديثاً واحداً على الأقل من القائمة", "Pick at least one Hadith first"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val generated = HadithHardExamEngine.generateCustomExam(
            allPool = combinedPool,
            memorizedIds = progress.memorizedIds,
            config = config
        )
        questions = generated
        currentIdx = 0
        heartsLeft = config.effectiveHearts
        secondsLeft = config.tier.secondsPerQuestion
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
        val passThreshold = if (config.strictZeroMistakeMode) 85 else 75
        val isCorrect = eval.accuracyPercent >= passThreshold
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
            secondsLeft = config.tier.secondsPerQuestion
        }
    }

    // Live countdown timer per question (honors config.timerEnabled)
    LaunchedEffect(stage, currentIdx, answeredCurrent, config.timerEnabled) {
        if (stage == HardExamStage.ACTIVE && config.timerEnabled && !answeredCurrent && questions.isNotEmpty()) {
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
                                    text = L10n.pick(lang, "اختبارات الحُفّاظ المتقنين الصعبة 🔥", "Hard Exams for Master Memorizers 🔥"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = noorColors.goldAccent
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "اختر أحاديثك ونوع الأسئلة الصعبة وعددها ومستوى الصرامة بنفسك",
                                        "Customize your exact Hadith syllabus, question types, count, and strictness"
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

                // MASTER MEMORIZER FULL CHOICE CUSTOMIZER PANEL ("خيارات الحُفّاظ المتقنين")
                item {
                    LiquidGlassCard(goldBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(lang, "خيارات الحُفّاظ المتقنين (تخصيص كامل) 👑", "Master Memorizers' Custom Choices 👑"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 1. Hadith Syllabus Scope Selector
                        Text(
                            text = L10n.pick(lang, "1) اختر نطاق الأحاديث:", "1) Choose Hadith Syllabus:"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MasterExamScope.entries, key = { it.key }) { scope ->
                                val label = when (scope) {
                                    MasterExamScope.MY_MEMORIZED -> L10n.pick(lang, "محفوظاتي (${memorizedPool.size})", "Memorized (${memorizedPool.size})")
                                    MasterExamScope.CUSTOM_PICKED -> L10n.pick(
                                        lang,
                                        "اختيار يدوي (${config.selectedHadithIds.size})",
                                        "Manual Pick (${config.selectedHadithIds.size})"
                                    )
                                    else -> L10n.pick(lang, scope.labelAr, scope.labelEn)
                                }
                                LiquidGlassChip(
                                    label = label,
                                    selected = config.scope == scope,
                                    onClick = {
                                        when (scope) {
                                            MasterExamScope.MY_MEMORIZED -> {
                                                if (memorizedPool.isEmpty()) {
                                                    Toast.makeText(
                                                        context,
                                                        L10n.pick(lang, "احفظ حديثاً واحداً على الأقل أولاً لاختبار محفوظاتك", "Memorize at least 1 Hadith first"),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    config = config.copy(scope = scope)
                                                }
                                            }
                                            MasterExamScope.CUSTOM_PICKED -> {
                                                config = config.copy(scope = scope)
                                                showHadithPickerDialog = true
                                            }
                                            else -> config = config.copy(scope = scope)
                                        }
                                    },
                                    modifier = Modifier.testTag("exam_scope_${scope.key}")
                                )
                            }
                        }

                        if (config.scope == MasterExamScope.CUSTOM_PICKED) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { showHadithPickerDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_manual_hadith_picker_btn")
                            ) {
                                Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "تعديل الأحاديث المختارة (${config.selectedHadithIds.size} حديث)",
                                        "Edit Selected Hadiths (${config.selectedHadithIds.size})"
                                    ),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 2. Question Types Multi-Select
                        Text(
                            text = L10n.pick(lang, "2) اختر أنواع الأسئلة الصعبة:", "2) Select Hard Question Types:"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HardQuestionType.entries.forEach { qType ->
                                val active = qType in config.allowedQuestionTypes
                                LiquidGlassChip(
                                    label = L10n.pick(lang, qType.badgeAr, qType.badgeEn),
                                    selected = active,
                                    onClick = {
                                        val next = if (active) {
                                            if (config.allowedQuestionTypes.size > 1) config.allowedQuestionTypes - qType
                                            else config.allowedQuestionTypes
                                        } else {
                                            config.allowedQuestionTypes + qType
                                        }
                                        config = config.copy(allowedQuestionTypes = next)
                                    },
                                    modifier = Modifier.testTag("exam_qtype_${qType.name}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 3. Question Count Chips
                        Text(
                            text = L10n.pick(lang, "3) عدد الأسئلة في الاختبار:", "3) Number of Questions:"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 20).forEach { countVal ->
                                LiquidGlassChip(
                                    label = L10n.pick(lang, "$countVal أسئلة", "$countVal Qs"),
                                    selected = config.customQuestionCount == countVal,
                                    onClick = { config = config.copy(customQuestionCount = countVal) },
                                    modifier = Modifier.testTag("exam_count_$countVal")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 4. Master Switches (Strict Timer + Zero-Mistake Master Hafiz Mode)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, "تفعيل المؤقّت الصارم ⏱️", "Strict Countdown Timer ⏱️"),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = L10n.pick(lang, "أوقفه إذا أردت التأمّل والاستحضار دون ضغط وقت", "Turn off for untimed deep recall"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.timerEnabled,
                                onCheckedChange = { config = config.copy(timerEnabled = it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = EmeraldDeep, checkedTrackColor = GoldPrimary),
                                modifier = Modifier.testTag("toggle_exam_timer")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SemanticError.copy(alpha = 0.12f))
                                .border(1.dp, SemanticError.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, "وضع الحافظ المتقن (قلب واحد · دقة 95%+) 👑", "Master Hafiz Mode (1 Heart · 95%+) 👑"),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SemanticError
                                )
                                Text(
                                    text = L10n.pick(lang, "اختبار صارم بلا مجال للخطأ — للحُفّاظ المتقنين فقط!", "Zero-margin mastery challenge for advanced memorizers"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.strictZeroMistakeMode,
                                onCheckedChange = { config = config.copy(strictZeroMistakeMode = it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = EmeraldDeep, checkedTrackColor = SemanticError),
                                modifier = Modifier.testTag("toggle_zero_mistake_mode")
                            )
                        }
                    }
                }

                // 3 Difficulty Tier Preset Cards
                items(ExamDifficultyTier.entries, key = { it.key }) { tier ->
                    val isSelected = config.tier == tier
                    LiquidGlassCard(
                        strong = isSelected,
                        goldBorder = isSelected,
                        onClick = {
                            config = config.copy(
                                tier = tier,
                                customQuestionCount = tier.questionCount
                            )
                        },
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
                    }
                }

                // Start CTA
                item {
                    Button(
                        onClick = { startExam() },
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
                            text = L10n.pick(
                                lang,
                                "ابدأ الاختبار (${config.customQuestionCount} أسئلة) 🔥",
                                "Start Exam (${config.customQuestionCount} Qs) 🔥"
                            ),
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
                    !config.timerEnabled -> EmeraldPrimary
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
                    // Top Exam HUD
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
                                    repeat(config.effectiveHearts) { idx ->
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
                                        text = if (config.timerEnabled) "${secondsLeft}s" else L10n.pick(lang, "∞ تأمّل", "∞ Untimed"),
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
                                            "دقة استحضارك: $recallScorePercent% ${if (lastAnswerCorrect) "— إجابة متقنة ✅" else "— تحتاج تثبيتاً ❌"}",
                                            "Recall accuracy: $recallScorePercent% ${if (lastAnswerCorrect) "— Passed ✅" else "— Needs review ❌"}"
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

    if (showHadithPickerDialog) {
        MasterHadithSyllabusPickerDialog(
            lang = lang,
            pool = combinedPool,
            initialSelected = config.selectedHadithIds,
            onDismiss = { showHadithPickerDialog = false },
            onConfirm = { pickedIds ->
                config = config.copy(
                    scope = MasterExamScope.CUSTOM_PICKED,
                    selectedHadithIds = pickedIds
                )
                showHadithPickerDialog = false
            }
        )
    }
}

@Composable
private fun MasterHadithSyllabusPickerDialog(
    lang: AppLanguage,
    pool: List<SahihHadithItem>,
    initialSelected: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(initialSelected) }
    val filtered = remember(pool, query) {
        val q = query.trim()
        if (q.isEmpty()) pool else pool.filter {
            it.titleAr.contains(q, ignoreCase = true) ||
                it.titleEn.contains(q, ignoreCase = true) ||
                it.arabicText.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = L10n.pick(lang, "اختيار أحاديث الاختبار (${selected.size})", "Select Exam Hadiths (${selected.size})"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(L10n.pick(lang, "ابحث في الأحاديث...", "Search Hadiths...")) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { selected = pool.map { it.id }.toSet() }) {
                        Text(L10n.pick(lang, "تحديد الكل", "Select All"))
                    }
                    TextButton(onClick = { selected = emptySet() }) {
                        Text(L10n.pick(lang, "مسح التحديد", "Clear"))
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { "pick_${it.id}" }) { item ->
                        val checked = item.id in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (checked) GoldPrimary.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                )
                                .clickable {
                                    selected = if (checked) selected - item.id else selected + item.id
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selected = if (checked) selected - item.id else selected + item.id
                                },
                                colors = CheckboxDefaults.colors(checkedColor = GoldPrimary, checkmarkColor = EmeraldDeep)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, item.titleAr, item.titleEn),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.sourceCitation(lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected) },
                enabled = selected.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep)
            ) {
                Text(L10n.pick(lang, "اعتماد (${selected.size}) ✓", "Apply (${selected.size}) ✓"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إلغاء", "Cancel"))
            }
        }
    )
}
