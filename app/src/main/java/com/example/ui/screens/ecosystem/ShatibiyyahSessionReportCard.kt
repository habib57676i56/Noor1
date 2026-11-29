package com.example.ui.screens.ecosystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.catalog.SurahCatalog
import com.example.domain.quran.ProgressiveSessionReport
import com.example.domain.quran.WordTasmiaStatus
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.WarmIvoryParchmentCard
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning

/**
 * Smart Shatibiyyah-style Post-Stop Evaluation Card displayed immediately when the reciter stops
 * Tasmia or finishes the loaded passage.
 *
 * Shows:
 * 1. Accuracy score badge + grade + Surah/Ayah range covered.
 * 2. Clean summary pills (Correct, Substituted/Wrong, Skipped).
 * 3. Full Color-Coded Uthmani Mushaf passage review with inline error/spoken annotations.
 * 4. Actionable Mistakes & Corrections list with direct "Listen to Sheikh" and "Retry from Ayah" buttons.
 * 5. Continue-from-cursor or Restart buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShatibiyyahSessionReportCard(
    report: ProgressiveSessionReport,
    onContinueReciting: () -> Unit,
    onRestartFromBeginning: () -> Unit,
    onListenAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onRetryFromAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onDismiss: () -> Unit,
    showTajweedAudit: Boolean = true,
    showVoiceClarity: Boolean = true
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val surahMeta = SurahCatalog.findSurah(report.surahNumber)

    val scoreColor = when {
        report.accuracyPercent >= 90 && report.mistakes.isEmpty() -> SemanticSuccess
        report.accuracyPercent >= 80 -> GoldPrimary
        report.accuracyPercent >= 65 -> SemanticWarning
        else -> SemanticError
    }

    LiquidGlassCard(
        strong = true,
        goldBorder = true,
        modifier = Modifier.testTag("shatibiyyah_session_report_card")
    ) {
        // Header row: Accuracy Ring + Grade + Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(scoreColor.copy(alpha = 0.16f))
                    .border(2.dp, scoreColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${report.accuracyPercent}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = scoreColor,
                    modifier = Modifier.testTag("shatibiyyah_report_accuracy_text")
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = L10n.pick(lang, "تقرير التسميع التفصيلي", "Detailed Tasmia Report", "Batafsil tasmiya hisoboti"),
                    style = MaterialTheme.typography.labelSmall,
                    color = noorColors.goldAccent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = L10n.pick(lang, report.gradeAr, report.gradeEn),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor
                )
                Text(
                    text = L10n.pick(
                        lang,
                        "سورة ${surahMeta.nameAr} · الآيات ${report.fromAyah} – ${report.toAyah}",
                        "${surahMeta.nameEn} · Ayahs ${report.fromAyah} – ${report.toAyah}"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("shatibiyyah_report_close_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = L10n.pick(lang, "إغلاق التقرير", "Close Report")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 3 Clean Metric Pills: Correct | Mistakes | Skipped
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportMetricPill(
                label = L10n.pick(lang, "صحيح", "Correct", "To'g'ri"),
                value = report.correctCount.toString(),
                accent = SemanticSuccess,
                modifier = Modifier.weight(1f)
            )
            ReportMetricPill(
                label = L10n.pick(lang, "أخطاء", "Mistakes", "Xato"),
                value = report.mistakeCount.toString(),
                accent = SemanticError,
                modifier = Modifier.weight(1f)
            )
            ReportMetricPill(
                label = L10n.pick(lang, "ساقطة", "Skipped", "Tushib qolgan"),
                value = report.skippedCount.toString(),
                accent = SemanticWarning,
                modifier = Modifier.weight(1f)
            )
        }

        // Tajweed Mastery % + Voice Clarity % Pro Metrics Row
        if (showTajweedAudit || showVoiceClarity) {
            val audit = report.tajweedAudit
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shatibiyyah_tajweed_clarity_metrics_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showTajweedAudit) {
                    val tjColor = when {
                        audit.tajweedScorePercent >= 90 -> SemanticSuccess
                        audit.tajweedScorePercent >= 75 -> GoldPrimary
                        else -> SemanticWarning
                    }
                    ReportMetricPill(
                        label = L10n.pick(lang, "دقة التجويد", "Tajweed Mastery"),
                        value = "${audit.tajweedScorePercent}%",
                        accent = tjColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showVoiceClarity) {
                    val vcPct = audit.voiceClarityPercent
                    val vcColor = when {
                        vcPct >= 85 -> SemanticSuccess
                        vcPct >= 65 -> GoldPrimary
                        vcPct > 0 -> SemanticWarning
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    ReportMetricPill(
                        label = L10n.pick(lang, "وضوح الصوت", "Voice Clarity"),
                        value = if (vcPct > 0) "$vcPct%" else "—",
                        accent = vcColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = L10n.pick(lang, report.summaryAr, report.summaryEn),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        // Full Color-Coded Uthmani Passage Review
        if (report.wordReviews.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = L10n.pick(lang, "عرض الكلمات المتلوة (مُلوّنة حسب الدقة):", "Color-Coded Passage Review:"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.goldAccent
            )
            Spacer(Modifier.height(6.dp))

            // Legend row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendDot(L10n.pick(lang, "صحيح", "Correct"), SemanticSuccess)
                LegendDot(L10n.pick(lang, "خطأ / تبديل", "Mistake"), SemanticError)
                LegendDot(L10n.pick(lang, "كلمة ساقطة", "Skipped"), SemanticWarning)
                if (report.hintCount > 0) {
                    LegendDot(L10n.pick(lang, "تلميح", "Hint"), GoldPrimary)
                }
            }

            Spacer(Modifier.height(8.dp))

            WarmIvoryParchmentCard {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shatibiyyah_report_words_flow"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        report.wordReviews.forEach { review ->
                            val word = review.word
                            val (bg, borderCol, textCol, subLabel) = when (review.status) {
                                WordTasmiaStatus.CORRECT -> WordPillStyle(
                                    SemanticSuccess.copy(alpha = 0.12f),
                                    SemanticSuccess.copy(alpha = 0.35f),
                                    EmeraldDeep,
                                    null
                                )
                                WordTasmiaStatus.MISTAKE_SUBSTITUTED -> WordPillStyle(
                                    SemanticError.copy(alpha = 0.16f),
                                    SemanticError,
                                    SemanticError,
                                    review.spokenWord?.takeIf { it.isNotBlank() }?.let { "قلت: $it" }
                                )
                                WordTasmiaStatus.SKIPPED_OMITTED -> WordPillStyle(
                                    SemanticWarning.copy(alpha = 0.18f),
                                    SemanticWarning,
                                    SemanticWarning,
                                    L10n.pick(lang, "ساقطة", "Missed")
                                )
                                WordTasmiaStatus.NUDGED_HINT -> WordPillStyle(
                                    GoldPrimary.copy(alpha = 0.18f),
                                    GoldPrimary.copy(alpha = 0.65f),
                                    IvoryInk,
                                    L10n.pick(lang, "تلميح", "Hint")
                                )
                                WordTasmiaStatus.HIDDEN -> WordPillStyle(
                                    Color.Transparent,
                                    IvoryInk.copy(alpha = 0.16f),
                                    IvoryInk.copy(alpha = 0.45f),
                                    null
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .border(0.9.dp, borderCol, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = word.displayUthmani,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 20.sp,
                                    lineHeight = 30.sp,
                                    color = textCol,
                                    fontWeight = if (review.status == WordTasmiaStatus.MISTAKE_SUBSTITUTED ||
                                        review.status == WordTasmiaStatus.SKIPPED_OMITTED
                                    ) FontWeight.Bold else FontWeight.Normal
                                )
                                if (!subLabel.isNullOrBlank()) {
                                    Text(
                                        text = subLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = textCol,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (word.isLastWordOfAyah) {
                                Text(
                                    text = "﴿${word.ayahNumber}﴾",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldPrimary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Detailed Mistakes & Corrections List
        Spacer(Modifier.height(12.dp))
        if (report.mistakes.isEmpty() && report.correctCount > 0) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SemanticSuccess.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SemanticSuccess.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SemanticSuccess)
                    Text(
                        text = L10n.pick(
                            lang,
                            "ما شاء الله! لا توجد أخطاء في هذا المقطع — حفظ متقن بحمد الله.",
                            "MashAllah! Zero mistakes in this passage — solid memorization."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticSuccess
                    )
                }
            }
        } else if (report.mistakes.isNotEmpty()) {
            Text(
                text = L10n.pick(
                    lang,
                    "قائمة الأخطاء والتصويبات (${report.mistakes.size}):",
                    "Mistakes & Corrections (${report.mistakes.size}):"
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = SemanticError
            )
            Spacer(Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                report.mistakes.take(25).forEach { m ->
                    val errSurah = SurahCatalog.findSurah(m.surahNumber)
                    val isSkipped = m.status == WordTasmiaStatus.SKIPPED_OMITTED
                    val accent = if (isSkipped) SemanticWarning else SemanticError

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shatibiyyah_mistake_item_${m.wordGlobalIndex}"),
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "سورة ${errSurah.nameAr} · آية ${m.ayahNumber}",
                                        "${errSurah.nameEn} · Ayah ${m.ayahNumber}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${L10n.pick(lang, "الصواب", "Expected")}: ${m.expectedUthmani}",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SemanticSuccess
                                    )
                                }
                                Text(
                                    text = if (isSkipped || m.spokenWord.isNullOrBlank()) {
                                        L10n.pick(lang, "كلمة ساقطة (لم تُتلَ)", "Skipped / Omitted word")
                                    } else {
                                        "${L10n.pick(lang, "ما قيل", "Spoken")}: ${m.spokenWord}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onListenAyah(m.surahNumber, m.ayahNumber) },
                                    modifier = Modifier.testTag("shatibiyyah_listen_ayah_${m.ayahNumber}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeUp,
                                        contentDescription = L10n.pick(lang, "استمع للآية", "Listen to Ayah"),
                                        tint = EmeraldPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { onRetryFromAyah(m.surahNumber, m.ayahNumber) },
                                    modifier = Modifier.testTag("shatibiyyah_retry_ayah_${m.ayahNumber}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Replay,
                                        contentDescription = L10n.pick(lang, "أعد من هذه الآية", "Retry from this Ayah"),
                                        tint = GoldPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tajweed & Makhraj Detailed Post-Stop Audit Section
        if (showTajweedAudit) {
            val audit = report.tajweedAudit
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = noorColors.goldAccent.copy(alpha = 0.16f))
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = noorColors.goldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = L10n.pick(
                        lang,
                        "التحليل التجويدي ومخارج الحروف (${audit.totalRulesInPassage} حكماً)",
                        "Tajweed & Makhraj Audit (${audit.totalRulesInPassage} rules)"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent,
                    modifier = Modifier.testTag("shatibiyyah_tajweed_section_title")
                )
            }

            if (audit.summaryAr.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = L10n.pick(lang, audit.summaryAr, audit.summaryEn),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (audit.ruleCounts.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    audit.ruleCounts.entries.forEach { (ruleType, count) ->
                        val chipColor = Color(ruleType.colorHex)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = chipColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, chipColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${L10n.pick(lang, ruleType.titleAr.substringBefore(" ("), ruleType.titleEn.substringBefore(" ("))}: $count",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = chipColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (audit.tajweedMistakesAndCautions.isEmpty() && report.correctCount > 0) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shatibiyyah_tajweed_clean_banner"),
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticSuccess.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SemanticSuccess.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = SemanticSuccess, modifier = Modifier.size(18.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "ما شاء الله! لا توجد أخطاء مخارج أو تجويد في هذا المقطع — استمر بهذا الأداء المتقن.",
                                "MashAllah! Zero Tajweed or Makhraj cautions detected in this passage."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticSuccess
                        )
                    }
                }
            } else if (audit.tajweedMistakesAndCautions.isNotEmpty()) {
                Text(
                    text = L10n.pick(
                        lang,
                        "أخطاء وتنبيهات التجويد والمخارج (${audit.tajweedMistakesAndCautions.size}):",
                        "Tajweed & Makhraj Cautions (${audit.tajweedMistakesAndCautions.size}):"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE91E63L)
                )
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    audit.tajweedMistakesAndCautions.take(15).forEachIndexed { idx, finding ->
                        val ruleColor = Color(finding.ruleType.colorHex)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shatibiyyah_tajweed_finding_$idx"),
                            shape = RoundedCornerShape(12.dp),
                            color = ruleColor.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, ruleColor.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ruleColor.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = L10n.pick(lang, finding.ruleType.titleAr.substringBefore(" ("), finding.ruleType.titleEn.substringBefore(" (")),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = ruleColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = L10n.pick(lang, "آية ${finding.ayahNumber}", "Ayah ${finding.ayahNumber}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = finding.wordUthmani,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = L10n.pick(lang, finding.ruleDetailAr, finding.ruleDetailEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ruleColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!finding.spokenWord.isNullOrBlank()) {
                                        Text(
                                            text = "${L10n.pick(lang, "النطق المسموع", "Heard")}: ${finding.spokenWord}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onListenAyah(finding.surahNumber, finding.ayahNumber) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.VolumeUp,
                                            contentDescription = L10n.pick(lang, "استمع للنطق الصحيح", "Listen"),
                                            tint = EmeraldPrimary
                                        )
                                    }
                                    IconButton(onClick = { onRetryFromAyah(finding.surahNumber, finding.ayahNumber) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Replay,
                                            contentDescription = L10n.pick(lang, "أعد التلاوة", "Retry"),
                                            tint = GoldPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = noorColors.goldAccent.copy(alpha = 0.18f))
        Spacer(Modifier.height(10.dp))

        // Bottom Action Bar: Continue from cursor | Restart
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!report.isCompleted) {
                Button(
                    onClick = onContinueReciting,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("shatibiyyah_continue_reciting_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = L10n.pick(lang, "متابعة التسميع", "Continue Reciting"),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            OutlinedButton(
                onClick = onRestartFromBeginning,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("shatibiyyah_restart_btn"),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = L10n.pick(lang, "تسميع جديد", "New Session"),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ReportMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class WordPillStyle(
    val background: Color,
    val border: Color,
    val textColor: Color,
    val subLabel: String?
)
