package com.example.ui.screens.companions

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// #3 — Halal Sustenance Compass & Purification Ledger
// ─────────────────────────────────────────────────────────────────────────────

private data class PurificationEntry(
    val id: String,
    val label: String,
    val amount: Double,
    val method: String,
    val done: Boolean
)

private object HalalStore {
    private const val PREF = "noor_halal_compass"
    fun load(ctx: Context): List<PurificationEntry> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("items", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PurificationEntry(
                    id = o.optString("id"),
                    label = o.optString("label"),
                    amount = o.optDouble("amount", 0.0),
                    method = o.optString("method"),
                    done = o.optBoolean("done", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(ctx: Context, list: List<PurificationEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("label", it.label)
                put("amount", it.amount)
                put("method", it.method)
                put("done", it.done)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("items", arr.toString()).apply()
    }
}

@Composable
fun HalalSustenanceCompassScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    val questions = listOf(
        L10n.pick(lang, "هل مصدر المال أو السلعة خالٍ من الربا أو الغرر أو المحرّمات الصريحة؟", "Is the income source clearly free of interest, deceit, or prohibited goods?"),
        L10n.pick(lang, "هل توجد موافقة واضحة وشفافة من جميع أطراف العقد أو العمل؟", "Do all parties have transparent, informed consent to the terms?"),
        L10n.pick(lang, "هل يخلو الأمر من استغلال المنصب أو هدية مشروطة بمحاباة؟", "Is it free from abusing authority or gifts tied to favors?"),
        L10n.pick(lang, "هل حقق العقد عدلاً وعدم غش أو إخفاء عيوب؟", "Is the deal honest with no hidden flaws or unfair deception?"),
        L10n.pick(lang, "هل يطمئن قلبك إليه لو أُعلن أمام الناس والعلماء؟", "Would your conscience be at peace if this were openly disclosed?")
    )

    // -1 = unanswered, 0 = No, 1 = Unsure, 2 = Yes
    var answers by remember { mutableStateOf(List(questions.size) { -1 }) }
    var entries by remember { mutableStateOf(HalalStore.load(context)) }
    var showAddDialog by remember { mutableStateOf(false) }

    val answeredCount = answers.count { it != -1 }
    val hasNo = answers.any { it == 0 }
    val hasUnsure = answers.any { it == 1 }
    val clarityProgress by animateFloatAsState(
        targetValue = if (answeredCount == 0) 0f else answers.filter { it >= 0 }.sum() / (questions.size * 2f),
        animationSpec = tween(380),
        label = "halal_clarity"
    )

    val (verdictTitle, verdictDesc, verdictColor) = when {
        answeredCount < questions.size -> Triple(
            L10n.pick(lang, "أجب عن الأسئلة الخمسة لقياس الوضوح", "Answer all 5 questions for clarity"),
            L10n.pick(lang, "هذا المختبر أداة توجيهية للورع ولا يغني عن سؤال عالم مختص في المسائل المعقدة.", "A practical wara' checklist — consult a qualified scholar for complex cases."),
            colors.goldAccent
        )
        hasNo -> Triple(
            L10n.pick(lang, "تنبّه: يحتوي هذا الكسب على شائبة واضحة", "Caution: Clear issue detected"),
            L10n.pick(lang, "الأولى تركه والابتعاد عنه، وإن وُجد مال قديم فيُرد لصاحبه أو يُتخلص منه في وجوه النفع العام تخلصاً لا صدقةً.", "Avoid it. If already earned, return it to its owner or dispose of it purely to clear your duty."),
            Color(0xFFE57373)
        )
        hasUnsure -> Triple(
            L10n.pick(lang, "منطقة شبهة — استفتِ عالماً موثوقاً", "Grey Area — Consult a Scholar"),
            L10n.pick(lang, "من اتقى الشبهات فقد استبرأ لدينه وعرضه. يمكنك تسجيل المسألة هنا حتى تتثبت منها.", "Avoiding doubtful matters protects faith and honor. Keep a note until verified."),
            GoldPrimary
        )
        else -> Triple(
            L10n.pick(lang, "مؤشرات الطيب والوضوح عالية بإذن الله", "Signs point to wholesome clarity"),
            L10n.pick(lang, "احرص على البركة بالصدق والزكاة والشكر، واسأل الله دوماً رزقاً حلالاً طيباً.", "Protect the blessing through honesty, Zakat, and gratitude."),
            EmeraldPrimary
        )
    }

    val totalPurified = entries.filter { it.done }.sumOf { it.amount }
    val totalPending = entries.filterNot { it.done }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "بوصلة الرزق الحلال وإبراء الذمة", "Halal Sustenance Compass"),
            subtitle = L10n.pick(lang, "مختبر الورع للشبهات المالية وسجل تطهير الكسب", "Clarity check for financial doubts & purification log"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (answeredCount == questions.size && !hasNo && !hasUnsure) Icons.Rounded.Verified else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = verdictColor,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(verdictTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = verdictColor)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(verdictDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { clarityProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = verdictColor,
                        trackColor = verdictColor.copy(alpha = 0.16f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = L10n.pick(lang, "أُجيب $answeredCount من ${questions.size}", "$answeredCount / ${questions.size} answered"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { answers = List(questions.size) { -1 } }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L10n.pick(lang, "إعادة الفحص", "Reset"))
                        }
                    }
                }
            }

            questions.forEachIndexed { idx, q ->
                item(key = "halal_q_$idx") {
                    LiquidGlassCard {
                        Text(
                            text = "${idx + 1}. $q",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple(2, L10n.pick(lang, "نعم", "Yes"), EmeraldPrimary),
                                Triple(1, L10n.pick(lang, "غير متأكد", "Unsure"), GoldPrimary),
                                Triple(0, L10n.pick(lang, "لا", "No"), Color(0xFFE57373))
                            ).forEach { (valCode, label, tint) ->
                                val selected = answers[idx] == valCode
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        answers = answers.toMutableList().also { it[idx] = valCode }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) tint.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, if (selected) tint else Color.Transparent),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = L10n.pick(lang, "سجل تطهير الكسب وإبراء الذمة", "Purification Log"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "متبقٍ: ${nf.format(totalPending)} · مُطهّر: ${nf.format(totalPurified)}",
                                "Pending: ${nf.format(totalPending)} · Cleared: ${nf.format(totalPurified)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.goldAccent
                        )
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF1A1405)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("halal_add_entry")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "إضافة", "Add"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(entries, key = { it.id }) { item ->
                LiquidGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                entries = entries.map { if (it.id == item.id) it.copy(done = !it.done) else it }
                                HalalStore.save(context, entries)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Toggle cleared",
                                tint = if (item.done) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${nf.format(item.amount)} · ${item.method}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.done) EmeraldPrimary else colors.goldAccent
                            )
                        }
                        IconButton(
                            onClick = {
                                entries = entries.filterNot { it.id == item.id }
                                HalalStore.save(context, entries)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var label by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(L10n.pick(lang, "نفع عام / تخلص", "General Benefit")) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(L10n.pick(lang, "تسجيل مبلغ للتطهير أو المراجعة", "Log Amount to Purify")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text(L10n.pick(lang, "السبب أو المصدر", "Source / Note")) }, singleLine = true)
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text(L10n.pick(lang, "المبلغ", "Amount")) }, singleLine = true)
                    OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text(L10n.pick(lang, "جهة إبراء الذمة", "Purification Method")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        if (label.isNotBlank() && amt > 0.0) {
                            entries = listOf(PurificationEntry(UUID.randomUUID().toString(), label.trim(), amt, method.trim(), false)) + entries
                            HalalStore.save(context, entries)
                            showAddDialog = false
                        }
                    }
                ) { Text(L10n.pick(lang, "حفظ", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(L10n.pick(lang, "إلغاء", "Cancel")) }
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #4 — 4-Step Prophetic Tadabbur Lab (Daily Ayah Deep Reflection & Archive)
// ─────────────────────────────────────────────────────────────────────────────

private data class TadabburAyah(
    val surah: Int,
    val ayahRef: String,
    val arabic: String,
    val contextAr: String,
    val contextEn: String,
    val keywordAr: String,
    val keywordMeaningAr: String,
    val keywordMeaningEn: String,
    val questionAr: String,
    val questionEn: String,
    val actionAr: String,
    val actionEn: String
)

private val tadabburLibrary = listOf(
    TadabburAyah(94, "الشرح: 5–6", "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
        "تأكيد مزدوج بأن الفرج لا يأتي فقط بعد الشدة، بل يقترن بها في قلب اللحظة.", "A double promise that ease accompanies hardship itself, not merely follows it.",
        "«مَعَ»", "المعيّة الفورية: اليسر يولد داخل العسر نفسه.", "Immediate companionship: relief grows inside the trial.",
        "ما الضيق الذي تعيشه الآن ويمكن أن يحمل في طياته فتحاً أو درساً لا تراه بعد؟", "What current struggle might carry an unseen opening within it?",
        "اكتب خطوة صغيرة واحدة متاحة لك اليوم وتوكّل على الله فيها.", "Take one small available step today with full trust in Allah."),
    TadabburAyah(65, "الطلاق: 3", "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ",
        "وعد إلهي بالكفاية الكاملة لكل قلب صدق في اعتماده على ربه.", "A divine guarantee of sufficiency for every heart that genuinely relies on Allah.",
        "«حَسْبُهُ»", "يكفيه وحده فيدفع عنه ما يرهبه ويجلب له ما يصلحه.", "He alone is completely enough for every fear and need.",
        "ما الملف الذي تحمله فوق طاقتك اليوم ولم تفوّضه بصدق إلى الله؟", "Which burden are you carrying alone instead of entrusting to Allah?",
        "كرّر بهدوء في سجودك: حسبي الله ونعم الوكيل مع استحضار هذا الملف.", "Say sincerely in sujud: Allah is sufficient for me, releasing that worry."),
    TadabburAyah(13, "الرعد: 28", "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
        "كشف لحقيقة الاضطراب البشري وأن السكون العميق لا يُشترى بل يُستمد من الصلة بالله.", "Revealing that lasting inner calm comes through remembrance of Allah, not distractions.",
        "«تَطْمَئِنُّ»", "تسكن بعد قلق وتثبت بعد اضطراب.", "Deep settling after restlessness and anxiety.",
        "كم دقيقة اليوم تمنح قلبك للذكر الصافي مقارنة بوقت الشاشات والضجيج؟", "How many calm minutes do you give to Dhikr compared to screen noise?",
        "خصص 5 دقائق صامتة بلا هاتف للاستغفار والذكر الهادئ.", "Spend 5 phone-free minutes in quiet remembrance and gratitude."),
    TadabburAyah(2, "البقرة: 286", "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
        "قاعدة الرحمة والعدل الإلهي: لا يطلب الله منك ما يسحق روحك بل ما يرتقي بها.", "A principle of mercy: Allah never demands beyond what your soul can bear.",
        "«وُسْعَهَا»", "طاقتك الحقيقية التي تراعي ضعفك البشري وظروفك.", "Your true capacity, honoring human limits.",
        "أين تقسو على نفسك أو تقارنها بغيرك دون مراعاة وسعك الحالي؟", "Where are you being overly harsh on yourself or comparing paths?",
        "سامح نفسك على تقصير عابر وعد بهمة لطيفة مستمرة اليوم.", "Release guilt over a stumble and return gently with one steady habit."),
    TadabburAyah(39, "الزمر: 53", "لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ",
        "نداء رقيق للمذنبين والمنكسرين يفتح باب الرجاء مهما تراكمت الأخطاء.", "A tender call reopening hope for anyone weighed down by mistakes.",
        "«لَا تَقْنَطُوا»", "النهي عن اليأس القاطع لأن رحمة الله أوسع.", "Do not surrender to despair; His mercy is far wider.",
        "هل هناك ذنب قديم ما زال يمنعك من القرب والإقبال على الله بقلب منشرح؟", "Is a past mistake still keeping you hesitant to draw close again?",
        "صلّ ركعتين بنية بداية جديدة صافية واغلق باب اليأس.", "Pray two quiet rak'ahs as a fresh sincere beginning today."),
    TadabburAyah(14, "إبراهيم: 7", "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ",
        "معادلة البركة والزيادة: الامتنان الواعي يحفظ النعمة ويستجلب أضعافها.", "The law of abundance: conscious gratitude preserves and multiplies blessings.",
        "«شَكَرْتُمْ»", "اعتراف بالقلب وثناء باللسان واستعمال النعمة في الخير.", "Gratitude in heart, tongue, and purposeful action.",
        "ما النعمة المعتادة اليوم التي لم تشعر بقيمتها إلا لو تخيّلت فقدها؟", "Which ordinary blessing today would feel huge if it were gone?",
        "عدّد 3 نعم صغيرة الآن واشكر الله عليها بصوت خافت.", "Name 3 small blessings right now and thank Allah aloud.")
)

private data class TadabburNote(
    val id: String,
    val ayahRef: String,
    val reflection: String,
    val action: String
)

private object TadabburStore {
    private const val PREF = "noor_tadabbur_lab"
    fun loadNotes(ctx: Context): List<TadabburNote> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("notes", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                TadabburNote(o.optString("id"), o.optString("ref"), o.optString("reflection"), o.optString("action"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveNotes(ctx: Context, list: List<TadabburNote>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("ref", it.ayahRef)
                put("reflection", it.reflection)
                put("action", it.action)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("notes", arr.toString()).apply()
    }
}

@Composable
fun TadabburLabScreen(onOpenSurah: (Int) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    var ayahIdx by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(0) } // 0..3
    var reflectionText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf(TadabburStore.loadNotes(context)) }
    val current = tadabburLibrary[ayahIdx]

    val stageLabels = listOf(
        L10n.pick(lang, "١. السياق", "1. Context"),
        L10n.pick(lang, "٢. الكلمة", "2. Key Word"),
        L10n.pick(lang, "٣. السؤال", "3. Question"),
        L10n.pick(lang, "٤. التطبيق", "4. Action")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مختبر تدبر آية اليوم", "Daily Tadabbur Lab"),
            subtitle = L10n.pick(lang, "٤ مراحل عملية لتحويل الآية إلى حياة وأثر", "4 interactive stages from reflection to daily action"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                ayahIdx = (ayahIdx - 1 + tadabburLibrary.size) % tadabburLibrary.size
                                stage = 0
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous")
                        }
                        Surface(shape = CircleShape, color = GoldPrimary.copy(alpha = 0.18f)) {
                            Text(
                                text = current.ayahRef,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.goldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                ayahIdx = (ayahIdx + 1) % tadabburLibrary.size
                                stage = 0
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = current.arabic,
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 27.sp,
                        lineHeight = 46.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        stageLabels.forEachIndexed { idx, label ->
                            val active = stage == idx
                            val done = idx < stage
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    stage = idx
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    active -> GoldPrimary.copy(alpha = 0.25f)
                                    done -> EmeraldPrimary.copy(alpha = 0.18f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(1.dp, if (active) GoldPrimary else if (done) EmeraldPrimary else Color.Transparent),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    AnimatedContent(targetState = Pair(ayahIdx, stage), label = "tadabbur_stage") { (_, s) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(EmeraldPrimary.copy(alpha = 0.08f))
                                .border(1.dp, EmeraldPrimary.copy(alpha = 0.24f), RoundedCornerShape(18.dp))
                                .padding(16.dp)
                        ) {
                            when (s) {
                                0 -> {
                                    Text(L10n.pick(lang, "تذوّق السياق", "Context & Meaning"), style = MaterialTheme.typography.titleSmall, color = colors.emeraldAccent, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(L10n.pick(lang, current.contextAr, current.contextEn), style = MaterialTheme.typography.bodyLarge)
                                }
                                1 -> {
                                    Text(current.keywordAr, fontFamily = AmiriQuranFontFamily, fontSize = 28.sp, color = colors.goldAccent)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(L10n.pick(lang, current.keywordMeaningAr, current.keywordMeaningEn), style = MaterialTheme.typography.bodyLarge)
                                }
                                2 -> {
                                    Text(L10n.pick(lang, "سؤال صريح لحياتك اليوم", "Personal Heart Question"), style = MaterialTheme.typography.titleSmall, color = colors.goldAccent, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(L10n.pick(lang, current.questionAr, current.questionEn), style = MaterialTheme.typography.bodyLarge)
                                }
                                else -> {
                                    Text(L10n.pick(lang, "التطبيق العملي الواحد اليوم", "One Concrete Action Today"), style = MaterialTheme.typography.titleSmall, color = colors.emeraldAccent, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(L10n.pick(lang, current.actionAr, current.actionEn), style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onOpenSurah(current.surah) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(L10n.pick(lang, "فتح السورة", "Open Surah"))
                        }
                        OutlinedButton(
                            onClick = {
                                val text = "${current.arabic}\n(${current.ayahRef})\n\n${L10n.pick(lang, current.contextAr, current.contextEn)}\n\n${L10n.pick(lang, current.actionAr, current.actionEn)}"
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }, L10n.pick(lang, "مشاركة التدبر", "Share Reflection")))
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(L10n.pick(lang, "مشاركة", "Share"))
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Text(L10n.pick(lang, "دوّن خاطرتك أو عهدك مع الآية", "Save Your Reflection"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reflectionText,
                        onValueChange = { reflectionText = it },
                        placeholder = { Text(L10n.pick(lang, "ماذا لامست هذه الآية في قلبك اليوم؟", "What resonated in your heart today?")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (reflectionText.isNotBlank()) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                notes = listOf(TadabburNote(UUID.randomUUID().toString(), current.ayahRef, reflectionText.trim(), L10n.pick(lang, current.actionAr, current.actionEn))) + notes
                                TadabburStore.saveNotes(context, notes)
                                reflectionText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("tadabbur_save_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L10n.pick(lang, "حفظ في أرشيف التدبر", "Save to Archive"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (notes.isNotEmpty()) {
                item {
                    Text(L10n.pick(lang, "أرشيف تدبراتك (${notes.size})", "Your Reflection Archive (${notes.size})"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(notes, key = { it.id }) { note ->
                    LiquidGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.ayahRef, style = MaterialTheme.typography.labelLarge, color = colors.goldAccent, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(note.reflection, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(
                                onClick = {
                                    notes = notes.filterNot { it.id == note.id }
                                    TadabburStore.saveNotes(context, notes)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}
