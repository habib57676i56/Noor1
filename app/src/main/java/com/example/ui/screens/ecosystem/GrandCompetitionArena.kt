package com.example.ui.screens.ecosystem

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.NoorPlatformConstants
import com.example.domain.certificates.CertificateCategory
import com.example.domain.certificates.CertificateTheme
import com.example.domain.certificates.NoorCertificateRenderer
import com.example.domain.certificates.NoorCertificateSpec
import com.example.domain.competition.CompetitionGradeResult
import com.example.domain.competition.CompetitionMistake
import com.example.domain.competition.CompetitionTemplate
import com.example.domain.competition.GrandCompetitionEngine
import com.example.domain.competition.GrandCompetitionQuestion
import com.example.domain.model.AppLanguage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import kotlinx.coroutines.delay

/**
 * Interactive high-stakes Competition Arena with countdown timer, hearts system,
 * combo streaks, instant scholarly explanation, and strict Pass/Fail verdict.
 */
@Composable
fun GrandCompetitionPlayArena(
    template: CompetitionTemplate,
    questions: List<GrandCompetitionQuestion>,
    contestantName: String,
    city: String,
    submitStatus: String?,
    onFinished: (CompetitionGradeResult) -> Unit,
    onRetry: () -> Unit,
    onExitArena: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    var currentIndex by remember(questions) { mutableIntStateOf(0) }
    var selectedOption by remember(questions) { mutableStateOf<Int?>(null) }
    var timedOut by remember(questions) { mutableStateOf(false) }
    var remainingSeconds by remember(questions) { mutableIntStateOf(template.secondsPerQuestion) }
    var remainingHearts by remember(questions) { mutableIntStateOf(template.maxHearts) }
    var correctCount by remember(questions) { mutableIntStateOf(0) }
    var currentCombo by remember(questions) { mutableIntStateOf(0) }
    var maxCombo by remember(questions) { mutableIntStateOf(0) }
    val mistakes = remember(questions) { mutableStateListOf<CompetitionMistake>() }
    val startedAtMillis = remember(questions) { System.currentTimeMillis() }
    var finalResult by remember(questions) { mutableStateOf<CompetitionGradeResult?>(null) }

    BackHandler(onBack = onExitArena)

    fun finalizeNow(heartsDepleted: Boolean) {
        if (finalResult != null) return
        val elapsedSec = ((System.currentTimeMillis() - startedAtMillis) / 1000L).toInt().coerceAtLeast(1)
        val res = GrandCompetitionEngine.evaluateAttempt(
            correctCount = correctCount,
            totalQuestions = questions.size,
            passThresholdPercent = template.passThresholdPercent,
            difficulty = template.difficulty,
            heartsDepleted = heartsDepleted,
            durationSeconds = elapsedSec,
            maxCombo = maxCombo,
            mistakes = mistakes.toList()
        )
        finalResult = res
        onFinished(res)
    }

    val currentQ = questions.getOrNull(currentIndex)
    val isAnswered = selectedOption != null || timedOut

    // Live countdown per question
    LaunchedEffect(currentIndex, isAnswered, finalResult) {
        if (finalResult != null || currentQ == null || isAnswered) return@LaunchedEffect
        remainingSeconds = template.secondsPerQuestion
        while (remainingSeconds > 0 && !isAnswered && finalResult == null) {
            delay(1000L)
            remainingSeconds -= 1
        }
        if (remainingSeconds <= 0 && !isAnswered && finalResult == null) {
            timedOut = true
            currentCombo = 0
            mistakes.add(CompetitionMistake(currentQ, -1))
            remainingHearts = (remainingHearts - 1).coerceAtLeast(0)
        }
    }

    if (finalResult != null) {
        GrandCompetitionVerdictScreen(
            template = template,
            result = finalResult!!,
            contestantName = contestantName,
            city = city,
            submitStatus = submitStatus,
            onRetry = onRetry,
            onExitArena = onExitArena
        )
        return
    }

    if (currentQ == null) {
        onExitArena()
        return
    }

    val timerUrgent = remainingSeconds <= 5
    val timerColor by animateColorAsState(
        targetValue = if (timerUrgent) SemanticError else GoldPrimary,
        label = "comp_timer_color"
    )
    val options = if (lang == AppLanguage.ARABIC) currentQ.optionsAr else currentQ.optionsEn

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("grand_competition_arena"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // HUD Bar: Progress, Hearts, Timer, Combo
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
                            "السؤال ${currentIndex + 1} من ${questions.size}",
                            "Question ${currentIndex + 1} / ${questions.size}"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldPrimary
                    )
                    // Hearts Row
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (h in 1..template.maxHearts) {
                            val alive = h <= remainingHearts
                            Icon(
                                imageVector = if (alive) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (alive) SemanticError else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    // Countdown Pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(timerColor.copy(alpha = 0.16f))
                            .border(1.dp, timerColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${remainingSeconds}s",
                            fontWeight = FontWeight.ExtraBold,
                            color = timerColor,
                            fontSize = 13.sp
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (currentIndex + 1).toFloat() / questions.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = GoldPrimary,
                    trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "شرط النجاح: ${template.passThresholdPercent}٪ · ${currentQ.category.badgeAr}",
                            "Pass: ${template.passThresholdPercent}% · ${currentQ.category.titleEn}"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (currentCombo >= 2) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(15.dp))
                            Text(
                                text = L10n.pick(lang, "سلسلة ×$currentCombo", "Streak ×$currentCombo"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                        }
                    }
                }
            }
        }

        // Question Statement
        item {
            LiquidGlassCard(strong = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(lang, currentQ.difficulty.titleAr, currentQ.difficulty.titleEn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                    if (currentQ.subtopicAr.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(GoldPrimary.copy(alpha = 0.16f))
                                .border(1.dp, GoldPrimary.copy(alpha = 0.50f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = L10n.pick(lang, currentQ.subtopicAr, currentQ.subtopicEn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldPrimary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = L10n.pick(lang, currentQ.questionAr, currentQ.questionEn),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 28.sp
                )
            }
        }

        // Answer Options
        itemsIndexed(options) { idx, optText ->
            val isCorrectOpt = idx == currentQ.correctIndex
            val isPicked = selectedOption == idx
            val borderColor = when {
                !isAnswered -> noorColors.glassBorderTop
                isCorrectOpt -> SemanticSuccess
                isPicked -> SemanticError
                else -> noorColors.glassBorderTop.copy(alpha = 0.4f)
            }
            val bgColor = when {
                !isAnswered -> Color.White.copy(alpha = 0.05f)
                isCorrectOpt -> SemanticSuccess.copy(alpha = 0.22f)
                isPicked -> SemanticError.copy(alpha = 0.22f)
                else -> Color.White.copy(alpha = 0.02f)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .border(1.3.dp, borderColor, RoundedCornerShape(16.dp))
                    .clickable(enabled = !isAnswered) {
                        selectedOption = idx
                        if (idx == currentQ.correctIndex) {
                            correctCount += 1
                            currentCombo += 1
                            if (currentCombo > maxCombo) maxCombo = currentCombo
                        } else {
                            currentCombo = 0
                            mistakes.add(CompetitionMistake(currentQ, idx))
                            remainingHearts = (remainingHearts - 1).coerceAtLeast(0)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("comp_option_$idx"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(borderColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = listOf("أ", "ب", "ج", "د").getOrElse(idx) { "${idx + 1}" },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = optText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isPicked || (isAnswered && isCorrectOpt)) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                if (isAnswered && isCorrectOpt) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SemanticSuccess, modifier = Modifier.size(20.dp))
                } else if (isAnswered && isPicked) {
                    Icon(Icons.Rounded.Cancel, contentDescription = null, tint = SemanticError, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Scholarly Explanation + Next / Finish CTA
        if (isAnswered) {
            item {
                val answeredCorrect = selectedOption == currentQ.correctIndex
                val heartsDead = remainingHearts <= 0
                LiquidGlassCard(
                    strong = true,
                    goldBorder = answeredCorrect
                ) {
                    Text(
                        text = when {
                            timedOut -> L10n.pick(lang, "⏱️ انتهى الوقت! فُقد قلب واحد.", "⏱️ Time's up! 1 heart lost.")
                            answeredCorrect -> L10n.pick(lang, "إجابة صحيحة وموفّقة! ✓", "Correct Answer! ✓")
                            else -> L10n.pick(lang, "إجابة خاطئة! فُقد قلب واحد ❌", "Incorrect! 1 heart lost ❌")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (answeredCorrect) SemanticSuccess else SemanticError
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = L10n.pick(lang, currentQ.explanationAr, currentQ.explanationEn),
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "📚 ${currentQ.referenceAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldPrimary
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (heartsDead) {
                                finalizeNow(heartsDepleted = true)
                            } else if (currentIndex + 1 < questions.size) {
                                currentIndex += 1
                                selectedOption = null
                                timedOut = false
                            } else {
                                finalizeNow(heartsDepleted = false)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("comp_next_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (heartsDead) SemanticError else GoldPrimary,
                            contentColor = if (heartsDead) Color.White else EmeraldDeep
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = when {
                                heartsDead -> L10n.pick(lang, "نفدت القلوب — عرض النتيجة الرسمية", "Hearts Depleted — View Verdict")
                                currentIndex + 1 < questions.size -> L10n.pick(lang, "السؤال التالي ←", "Next Question →")
                                else -> L10n.pick(lang, "إعلان نتيجة النجاح والرسوب 🏆", "Reveal Pass / Fail Verdict 🏆")
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrandCompetitionVerdictScreen(
    template: CompetitionTemplate,
    result: CompetitionGradeResult,
    contestantName: String,
    city: String,
    submitStatus: String?,
    onRetry: () -> Unit,
    onExitArena: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val noorColors = LocalNoorColors.current
    val accent = if (result.passed) SemanticSuccess else SemanticError

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("grand_competition_verdict"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Official Pass / Fail Digital Certificate Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            if (result.passed) {
                                listOf(Color(0xFF0E3529), Color(0xFF0A241C))
                            } else {
                                listOf(Color(0xFF3A1219), Color(0xFF210A10))
                            }
                        )
                    )
                    .border(
                        width = 1.6.dp,
                        color = if (result.passed) GoldPrimary else SemanticError,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (result.passed) Icons.Rounded.EmojiEvents else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = if (result.passed) GoldPrimary else SemanticError,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (result.passed) L10n.pick(lang, "شهادة نجاح رسمية · ناجح 🏆", "OFFICIAL PASS CERTIFICATE 🏆")
                        else L10n.pick(lang, "نتيجة المسابقة · راسب ❌", "COMPETITION VERDICT · FAILED ❌"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (result.passed) GoldPrimary else SemanticError,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$contestantName" + if (city.isNotBlank()) " · $city" else "",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = template.titleAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "${result.scorePercent}%",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Black,
                        color = accent
                    )
                    Text(
                        text = L10n.pick(lang, result.gradeLabelAr, result.gradeLabelEn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (result.passed) GoldPrimary else SemanticError
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = L10n.pick(lang, result.verdictAr, result.verdictEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        VerdictStatPill(
                            L10n.pick(lang, "الإجابات", "Correct"),
                            "${result.correctCount}/${result.totalQuestions}",
                            accent
                        )
                        VerdictStatPill(
                            L10n.pick(lang, "شرط النجاح", "Pass Mark"),
                            "${result.passThresholdPercent}%",
                            GoldPrimary
                        )
                        VerdictStatPill(
                            L10n.pick(lang, "النقاط", "Points"),
                            "+${result.pointsEarned}",
                            GoldPrimary
                        )
                        VerdictStatPill(
                            L10n.pick(lang, "الوقت", "Time"),
                            "${result.durationSeconds}s",
                            Color.White
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    // Live Cloud Sync Status
                    val syncText = when {
                        submitStatus == "SUBMITTED" -> L10n.pick(
                            lang,
                            "✓ تم إرسال نتيجتك بنجاح إلى لوحة الشرف وسوبر أدمن نور",
                            "✓ Result submitted live to Honor Roll & Super Admin"
                        )
                        submitStatus == "LOCAL_ONLY" -> L10n.pick(
                            lang,
                            "تم الحفظ محلياً · سجّل دخولك بحساب Google ليظهر اسمك في السوبر أدمن ولوحة الشرف",
                            "Saved locally · Sign in with Google to appear in Leaderboard & Admin"
                        )
                        submitStatus?.startsWith("ERROR:") == true -> L10n.pick(
                            lang,
                            "حُفظ محلياً (تعذّر المزامنة السحابية مؤقتاً)",
                            "Saved locally (cloud sync temporarily unavailable)"
                        )
                        else -> L10n.pick(lang, "جارٍ إرسال النتيجة إلى إدارة مسابقات نور...", "Submitting result to NOOR Competitions...")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = if (submitStatus == "SUBMITTED") SemanticSuccess else GoldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = syncText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Shareable Royal PNG Certificate Export (available immediately on Verdict!)
        item {
            val certSpec = remember(contestantName, city, template.id, result.scorePercent, result.pointsEarned, isAr) {
                NoorCertificateSpec(
                    recipientName = contestantName.ifBlank { if (isAr) "طالب العلم" else "NOOR Scholar" },
                    category = CertificateCategory.COMPETITION_PASS,
                    achievementTitle = if (isAr) template.titleAr else template.titleEn,
                    detailLine = if (isAr) {
                        "${result.gradeLabelAr} · ${result.correctCount}/${result.totalQuestions} إجابة صحيحة"
                    } else {
                        "${result.gradeLabelEn} · ${result.correctCount}/${result.totalQuestions} Correct"
                    },
                    scoreBadge = "${result.scorePercent}% (+${result.pointsEarned})",
                    rankLabel = if (result.passed) {
                        if (isAr) "ناجح ومُعتمد رسمياً 🏆" else "OFFICIALLY PASSED 🏆"
                    } else {
                        if (isAr) "شهادة مشاركة وتدريب" else "PARTICIPATION CERTIFICATE"
                    },
                    city = city,
                    dateText = NoorCertificateRenderer.formatTodayDate(isAr),
                    serialCode = NoorCertificateRenderer.generateSerialCode(),
                    channelUrl = NoorPlatformConstants.DEFAULT_UPDATE_CHANNEL_URL,
                    theme = if (result.passed) CertificateTheme.EMERALD_ROYAL else CertificateTheme.IMPERIAL_SAPPHIRE,
                    isArabic = isAr
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val bmp = NoorCertificateRenderer.renderCertificateBitmap(context, certSpec)
                        NoorCertificateRenderer.shareImageBitmap(
                            context = context,
                            bitmap = bmp,
                            filePrefix = "noor_competition_cert",
                            caption = L10n.pick(
                                lang,
                                "شهادتي الرسمية من تطبيق نور في ${template.titleAr} — النتيجة: ${result.scorePercent}% 🏆\n${NoorPlatformConstants.DEFAULT_UPDATE_CHANNEL_URL}",
                                "My Official NOOR Certificate in ${template.titleEn} — Score: ${result.scorePercent}% 🏆\n${NoorPlatformConstants.DEFAULT_UPDATE_CHANNEL_URL}"
                            )
                        ).onFailure {
                            Toast.makeText(
                                context,
                                L10n.pick(lang, "تعذر فتح قائمة المشاركة", "Unable to open share sheet"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("comp_share_certificate_png_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (result.passed) SemanticSuccess else GoldPrimary,
                        contentColor = EmeraldDeep
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        L10n.pick(lang, "مشاركة الشهادة كصورة 🏆", "Share Certificate PNG 🏆"),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = {
                        val bmp = NoorCertificateRenderer.renderCertificateBitmap(context, certSpec)
                        NoorCertificateRenderer.saveImageToGallery(
                            context = context,
                            bitmap = bmp,
                            filePrefix = "NOOR_Competition_Cert"
                        ).onSuccess {
                            Toast.makeText(
                                context,
                                L10n.pick(lang, "تم حفظ الشهادة في معرض الصور ✓", "Certificate saved to Gallery ✓"),
                                Toast.LENGTH_LONG
                            ).show()
                        }.onFailure {
                            Toast.makeText(
                                context,
                                L10n.pick(lang, "تعذر حفظ الشهادة بالمعرض", "Could not save certificate"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("comp_save_certificate_png_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(L10n.pick(lang, "حفظ", "Save"), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Actions
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("comp_retry_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.pick(lang, "إعادة التحدي", "Retry"), fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = onExitArena,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("comp_finish_exit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(L10n.pick(lang, "العودة للمسابقات", "All Contests"), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Mistake Audit Review
        if (result.mistakes.isNotEmpty()) {
            item {
                Text(
                    text = L10n.pick(lang, "مراجعة الأخطاء والفوائد العلمية (${result.mistakes.size})", "Mistake Audit & Explanations (${result.mistakes.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldPrimary
                )
            }
            itemsIndexed(result.mistakes) { idx, m ->
                LiquidGlassCard {
                    Text(
                        text = "${idx + 1}. " + L10n.pick(lang, m.question.questionAr, m.question.questionEn),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    val opts = if (lang == AppLanguage.ARABIC) m.question.optionsAr else m.question.optionsEn
                    val pickedLabel = if (m.selectedIndex < 0) {
                        L10n.pick(lang, "انتهى الوقت ⏱️", "Timed out ⏱️")
                    } else {
                        opts.getOrElse(m.selectedIndex) { "" }
                    }
                    Text(
                        text = L10n.pick(lang, "إجابتك: $pickedLabel", "Your answer: $pickedLabel"),
                        style = MaterialTheme.typography.labelMedium,
                        color = SemanticError
                    )
                    Text(
                        text = L10n.pick(lang, "الصحيح: ${opts.getOrElse(m.question.correctIndex) { "" }}", "Correct: ${opts.getOrElse(m.question.correctIndex) { "" }}"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticSuccess
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = L10n.pick(lang, m.question.explanationAr, m.question.explanationEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "📚 ${m.question.referenceAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldPrimary
                    )
                }
            }
        } else {
            item {
                LiquidGlassCard(goldBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = GoldPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "علامة كاملة ١٠٠٪ بدون أي خطأ! أداء علمي استثنائي ما شاء الله.", "Perfect 100% — zero mistakes! Exceptional scholarly mastery."),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerdictStatPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
    }
}
