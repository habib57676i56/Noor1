package com.example.ui.screens.companions

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.NoorViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// 7. Weekly Spiritual Balance Radar ("رادار التوازن الإيماني الأسبوعي")
// Custom Compose Canvas pentagon radar comparing 5 pillars:
// Prayer · Quran · Adhkar · Sadaqah · Fasting/Sunnah
// ─────────────────────────────────────────────────────────────────────────────

private data class RadarPillar(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val boostTipAr: String,
    val boostTipEn: String
)

private val radarPillars = listOf(
    RadarPillar("prayer", "الصلاة", "Prayer", "حافظ اليوم على تكبيرة الإحرام والسنن الرواتب.", "Guard today's opening takbir & rawatib."),
    RadarPillar("quran", "القرآن", "Quran", "اقرأ وجهاً واحداً فقط بتركيز وتدبّر الليلة.", "Read even 1 focused page tonight."),
    RadarPillar("adhkar", "الأذكار", "Adhkar", "افتح أذكار الصباح أو المساء الآن (3 دقائق).", "Complete Morning/Evening Adhkar (3 min)."),
    RadarPillar("sadaqah", "الصدقة", "Charity", "تصدّق بأي يسير أو ادعُ لأحد بظهر الغيب.", "Give a small hidden charity or kind word."),
    RadarPillar("sunnah", "الصيام والسنن", "Sunnah", "انوِ صيام الإثنين/الخميس أو صلِّ ركعتي ضحى.", "Pray 2 rak'ah Duha or plan Mon/Thu fast.")
)

@Composable
fun SpiritualBalanceRadarScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    val stats by viewModel.statsSummary.collectAsStateWithLifecycle()
    val sp = remember { context.getSharedPreferences("noor_balance_radar", Context.MODE_PRIVATE) }

    // Seed smart defaults from real stats while allowing manual weekly tuning
    val scores = remember {
        mutableStateListOf(
            sp.getInt("prayer", (stats.totalPrayersLogged * 10).coerceIn(30, 95)),
            sp.getInt("quran", (stats.totalQuranVersesRead / 2).coerceIn(25, 95)),
            sp.getInt("adhkar", (stats.totalCompletedAdhkar * 8).coerceIn(25, 95)),
            sp.getInt("sadaqah", 45),
            sp.getInt("sunnah", 40)
        )
    }

    val lowestIdx = remember(scores.toList()) {
        scores.indices.minByOrNull { scores[it] } ?: 0
    }
    val avgScore = (scores.sum() / scores.size.toFloat()).toInt()
    val lowestPillar = radarPillars[lowestIdx]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("spiritual_balance_radar_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "رادار التوازن الإيماني", "Spiritual Balance Radar"),
            subtitle = L10n.pick(lang, "قياس خماسي لتوازن عبادتك هذا الأسبوع دون لوم", "5-pillar weekly balance chart & gentle micro-plan"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.size(250.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val maxR = size.minDimension / 2f - 26.dp.toPx()
                                val n = radarPillars.size

                                // Concentric pentagon grid rings
                                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { factor ->
                                    val gridPath = Path()
                                    for (i in 0 until n) {
                                        val angle = -PI / 2 + 2 * PI * i / n
                                        val x = cx + (maxR * factor * cos(angle)).toFloat()
                                        val y = cy + (maxR * factor * sin(angle)).toFloat()
                                        if (i == 0) gridPath.moveTo(x, y) else gridPath.lineTo(x, y)
                                    }
                                    gridPath.close()
                                    drawPath(
                                        path = gridPath,
                                        color = GoldPrimary.copy(alpha = 0.22f),
                                        style = Stroke(width = 1.2.dp.toPx())
                                    )
                                }

                                // Spokes
                                for (i in 0 until n) {
                                    val angle = -PI / 2 + 2 * PI * i / n
                                    drawLine(
                                        color = GoldPrimary.copy(alpha = 0.18f),
                                        start = Offset(cx, cy),
                                        end = Offset(cx + (maxR * cos(angle)).toFloat(), cy + (maxR * sin(angle)).toFloat()),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }

                                // Actual filled balance polygon
                                val dataPath = Path()
                                for (i in 0 until n) {
                                    val angle = -PI / 2 + 2 * PI * i / n
                                    val r = maxR * (scores[i].coerceIn(5, 100) / 100f)
                                    val x = cx + (r * cos(angle)).toFloat()
                                    val y = cy + (r * sin(angle)).toFloat()
                                    if (i == 0) dataPath.moveTo(x, y) else dataPath.lineTo(x, y)
                                }
                                dataPath.close()
                                drawPath(dataPath, color = EmeraldPrimary.copy(alpha = 0.34f))
                                drawPath(dataPath, color = EmeraldPrimary, style = Stroke(width = 2.6.dp.toPx()))

                                // Vertex dots
                                for (i in 0 until n) {
                                    val angle = -PI / 2 + 2 * PI * i / n
                                    val r = maxR * (scores[i].coerceIn(5, 100) / 100f)
                                    val x = cx + (r * cos(angle)).toFloat()
                                    val y = cy + (r * sin(angle)).toFloat()
                                    val dotColor = if (i == lowestIdx) GoldBright else EmeraldPrimary
                                    drawCircle(dotColor, 6.dp.toPx(), Offset(x, y))
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$avgScore%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = colors.goldAccent)
                                Text(L10n.pick(lang, "التوازن الكلي", "Balance"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            radarPillars.forEachIndexed { idx, p ->
                                Text(
                                    "${L10n.pick(lang, p.labelAr, p.labelEn)} ${scores[idx]}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (idx == lowestIdx) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (idx == lowestIdx) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Gentle Single-Focus Recommendation
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(GoldPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Lightbulb, null, tint = colors.goldAccent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                L10n.pick(lang, "فرصة النمو الهادئة: ${lowestPillar.labelAr}", "Gentle Focus: ${lowestPillar.labelEn}"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.goldAccent
                            )
                            Text(
                                L10n.pick(lang, lowestPillar.boostTipAr, lowestPillar.boostTipEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Editable Weekly Check-in Sliders
            item {
                Text(
                    L10n.pick(lang, "حدّث تقييمك الصادق لكل جانب", "Adjust Your Honest Weekly Check-in"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            radarPillars.forEachIndexed { idx, pillar ->
                item(key = pillar.key) {
                    LiquidGlassCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(L10n.pick(lang, pillar.labelAr, pillar.labelEn), fontWeight = FontWeight.Bold)
                            Text("${scores[idx]}%", color = EmeraldPrimary, fontWeight = FontWeight.ExtraBold)
                        }
                        Slider(
                            value = scores[idx].toFloat(),
                            onValueChange = { v ->
                                val rounded = v.toInt()
                                scores[idx] = rounded
                                sp.edit().putInt(pillar.key, rounded).apply()
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = if (idx == lowestIdx) GoldPrimary else EmeraldPrimary,
                                activeTrackColor = if (idx == lowestIdx) GoldPrimary else EmeraldPrimary
                            )
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 8. Daily 1-Minute Micro-Quiz ("تحدّي دقيقة واحدة يومياً — سيرة وفقه وتجويد")
// Spaced-repetition question deck that re-queues missed answers offline.
// ─────────────────────────────────────────────────────────────────────────────

private data class MicroQuizQ(
    val id: String,
    val categoryAr: String,
    val questionAr: String,
    val optionsAr: List<String>,
    val correctIndex: Int,
    val explanationAr: String
)

private val microQuizDeck = listOf(
    MicroQuizQ("q1", "فقه الصلاة", "كم عدد ركعات السنن الرواتب المؤكدة في اليوم والليلة؟", listOf("8 ركعات", "12 ركعة", "6 ركعات", "10 ركعات فقط"), 1, "روى مسلم عن أم حبيبة رضي الله عنها أن من صلّى اثنتي عشرة ركعة بُني له بيت في الجنة: 4 قبل الظهر، 2 بعدها، 2 بعد المغرب، 2 بعد العشاء، 2 قبل الفجر."),
    MicroQuizQ("q2", "تجويد", "ما حروف القلقلة المجموعة في عبارة مشهورة؟", listOf("يرملون", "قطب جد", "خص ضغط قظ", "أخي هاك"), 1, "حروف القلقلة خمسة: القاف، الطاء، الباء، الجيم، الدال (قُطْبُ جَدّ)."),
    MicroQuizQ("q3", "سيرة", "ما أول سورة أُنزلت كاملة على النبي ﷺ؟", listOf("العلق", "الفاتحة", "الإخلاص", "الكوثر"), 1, "سورة الفاتحة هي أول سورة نزلت كاملة جملةً واحدة، بينما نزل صدر سورة العلق قبلها."),
    MicroQuizQ("q4", "صيام", "ما هي الأيام البيض المستحب صيامها كل شهر هجري؟", listOf("1 و 2 و 3", "10 و 11 و 12", "13 و 14 و 15", "27 و 28 و 29"), 2, "الأيام البيض هي الثالث عشر والرابع عشر والخامس عشر من كل شهر هجري لبياض ليلها بالبدر."),
    MicroQuizQ("q5", "أذكار", "ما السورة التي من قرأها ليلة الجمعة أو يومها أضاء له من النور؟", listOf("يس", "الكهف", "الملك", "الرحمن"), 1, "سورة الكهف: «من قرأ سورة الكهف في يوم الجمعة أضاء له من النور ما بين الجمعتين»."),
    MicroQuizQ("q6", "تجويد", "كم حركة يُمدّ المدّ الطبيعي (الأصلي)؟", listOf("حركتين", "4 حركات", "6 حركات", "حركة واحدة"), 0, "المد الطبيعي يُمدّ بمقدار حركتين فقط دون زيادة أو نقصان."),
    MicroQuizQ("q7", "فقه", "ما هي السورة المنجّية التي تشفع لصاحبها من عذاب القبر؟", listOf("الملك", "الفجر", "الضحى", "الأعلى"), 0, "سورة الملك (تبارك) ثلاثون آية شفعت لرجل حتى غُفر له — رواه الترمذي وحسّنه."),
    MicroQuizQ("q8", "سيرة", "في أي غزوة تحوّلت القبلة؟", listOf("بدر", "أحد", "بنو سلمة (المسجد ذو القبلتين)", "الخندق"), 2, "تحوّلت القبلة في السنة الثانية من الهجرة إلى المسجد الحرام في المدينة المنورة."),
    MicroQuizQ("q9", "فقه الصلاة", "متى يُستحب قراءة دعاء الاستفتاح في الصلاة؟", listOf("بعد الفاتحة", "بعد تكبيرة الإحرام وقبل الفاتحة", "في الركوع", "قبل السلام"), 1, "يُسَنّ دعاء الاستفتاح سراً بعد تكبيرة الإحرام مباشرة قبل الاستعاذة والفاتحة."),
    MicroQuizQ("q10", "أذكار", "ما هو سيّد الاستغفار الذي من قاله موقناً ومات دخل الجنة؟", listOf("أستغفر الله العظيم", "اللهم أنت ربي لا إله إلا أنت…", "رب اغفر لي", "سبحان الله وبحمده"), 1, "«اللهم أنت ربي لا إله إلا أنت خلقتني وأنا عبدك…» — رواه البخاري.")
)

@Composable
fun DailyMicroQuizScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current
    val sp = remember { context.getSharedPreferences("noor_micro_quiz", Context.MODE_PRIVATE) }

    var missedIds by remember { mutableStateOf(sp.getStringSet("missed", emptySet()).orEmpty()) }
    var streak by remember { mutableIntStateOf(sp.getInt("streak", 0)) }
    var masteredCount by remember { mutableIntStateOf(sp.getInt("mastered", 0)) }
    var qIndex by remember { mutableIntStateOf(0) }
    var chosenIndex by remember { mutableStateOf<Int?>(null) }

    // Prioritize missed questions first (spaced repetition!)
    val orderedDeck = remember(missedIds) {
        val missed = microQuizDeck.filter { missedIds.contains(it.id) }
        val rest = microQuizDeck.filterNot { missedIds.contains(it.id) }
        missed + rest
    }
    val currentQ = orderedDeck[qIndex % orderedDeck.size]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("daily_micro_quiz_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "تحدّي دقيقة واحدة يومياً", "Daily 1-Minute Micro-Quiz"),
            subtitle = L10n.pick(lang, "سيرة وفقه وتجويد بالتكرار المتباعد", "Spaced-repetition Seerah, Fiqh & Tajweed"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stats Header
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp), goldBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = GoldBright)
                            Text("$streak", fontWeight = FontWeight.ExtraBold, color = colors.goldAccent)
                            Text(L10n.pick(lang, "السلسلة", "Streak"), style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = EmeraldPrimary)
                            Text("$masteredCount", fontWeight = FontWeight.ExtraBold, color = EmeraldPrimary)
                            Text(L10n.pick(lang, "الإجابات الصحيحة", "Correct"), style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Refresh, null, tint = Color(0xFFE57373))
                            Text("${missedIds.size}", fontWeight = FontWeight.ExtraBold)
                            Text(L10n.pick(lang, "للمراجعة", "Review"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Question Card
            item {
                LiquidGlassCard(strong = true) {
                    Surface(shape = CircleShape, color = GoldPrimary.copy(alpha = 0.18f)) {
                        Text(
                            text = currentQ.categoryAr + if (missedIds.contains(currentQ.id)) " · إعادة تثبيت" else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.goldAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = currentQ.questionAr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(14.dp))

                    currentQ.optionsAr.forEachIndexed { idx, opt ->
                        val answered = chosenIndex != null
                        val isCorrect = idx == currentQ.correctIndex
                        val isPicked = idx == chosenIndex
                        val bg = when {
                            !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            isCorrect -> EmeraldPrimary.copy(alpha = 0.24f)
                            isPicked && !isCorrect -> Color(0xFFE57373).copy(alpha = 0.24f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
                        }
                        val border = when {
                            !answered -> Color.Transparent
                            isCorrect -> EmeraldPrimary
                            isPicked -> Color(0xFFE57373)
                            else -> Color.Transparent
                        }
                        Surface(
                            onClick = {
                                if (chosenIndex != null) return@Surface
                                chosenIndex = idx
                                if (idx == currentQ.correctIndex) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    streak += 1
                                    masteredCount += 1
                                    missedIds = missedIds - currentQ.id
                                } else {
                                    streak = 0
                                    missedIds = missedIds + currentQ.id
                                }
                                sp.edit()
                                    .putInt("streak", streak)
                                    .putInt("mastered", masteredCount)
                                    .putStringSet("missed", missedIds)
                                    .apply()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            border = BorderStroke(1.2.dp, border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .heightIn(min = 50.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(opt, fontWeight = if (isPicked || (answered && isCorrect)) FontWeight.Bold else FontWeight.Medium)
                                if (answered && isCorrect) Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldPrimary)
                                if (answered && isPicked && !isCorrect) Icon(Icons.Rounded.Close, null, tint = Color(0xFFE57373))
                            }
                        }
                    }

                    if (chosenIndex != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GoldPrimary.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = currentQ.explanationAr,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                chosenIndex = null
                                qIndex += 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "السؤال التالي", "Next Question"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
