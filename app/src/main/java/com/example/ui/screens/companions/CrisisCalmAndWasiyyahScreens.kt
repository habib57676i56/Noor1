package com.example.ui.screens.companions

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// #3 — Crisis Calm & Spiritual First-Aid Kit (Breathing Ring + Instant Relief)
// ─────────────────────────────────────────────────────────────────────────────

private val calmSituations = listOf(
    Triple("قلق", "Anxiety", "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾ — «لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ»"),
    Triple("غضب", "Anger", "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ · غيّر وضعك (اجلس أو اضطجع) وتوضأ بالماء البارد واسكت لدقيقتين."),
    Triple("حزن", "Grief", "﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا﴾ — «إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ، اللَّهُمَّ أْجُرْنِي فِي مُصِيبَتِي وَأَخْلِفْ لِي خَيْرًا مِنْهَا»"),
    Triple("أرق", "Insomnia", "«اللَّهُمَّ غَارَتِ النُّجُومُ وَهَدَأَتِ الْعُيُونُ وَأَنْتَ حَيٌّ قَيُّومٌ، أَهْدِئْ لَيْلِي وَأَنِمْ عَيْنِي»"),
    Triple("كرب", "Distress", "«لَا إِلَٰهَ إِلَّا اللَّهُ الْعَظِيمُ الْحَلِيمُ، لَا إِلَٰهَ إِلَّا اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ، لَا إِلَٰهَ إِلَّا اللَّهُ رَبُّ السَّمَاوَاتِ وَرَبُّ الْأَرْضِ»")
)

@Composable
fun CrisisCalmKitScreen(onBack: () -> Unit) {
    val lang = LocalAppLanguage.current
    var breathingActive by remember { mutableStateOf(true) }
    var phase by remember { mutableIntStateOf(0) } // 0=Inhale(4s), 1=Hold(4s), 2=Exhale(6s)
    var situationIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(breathingActive) {
        while (breathingActive) {
            phase = 0; delay(4000L)
            phase = 1; delay(4000L)
            phase = 2; delay(6000L)
        }
    }

    val targetScale by animateFloatAsState(
        targetValue = when (phase) {
            0 -> 1.0f
            1 -> 1.0f
            else -> 0.56f
        },
        animationSpec = tween(durationMillis = if (phase == 2) 5500 else 3600, easing = FastOutSlowInEasing),
        label = "breath_scale"
    )
    val phaseLabel = when (phase) {
        0 -> L10n.pick(lang, "شهيق هادئ · أستغفر الله", "Inhale · Astaghfirullah")
        1 -> L10n.pick(lang, "ثبات · سبحان الله", "Hold · SubhanAllah")
        else -> L10n.pick(lang, "زفير طويل · لا حول ولا قوة إلا بالله", "Exhale · La hawla wala quwwata illa billah")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("crisis_calm_kit_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "حقيبة الإسعاف الروحي والسكينة", "Calm & Spiritual First-Aid"),
            subtitle = L10n.pick(lang, "تهدئة فورية للقلب بالتنفّس المتزامن مع الذكر", "Instant heart calm with Dhikr breathing"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LiquidGlassCard(onClick = { breathingActive = !breathingActive }) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(190.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val maxR = size.minDimension / 2f - 8.dp.toPx()
                                val r = maxR * targetScale
                                drawCircle(
                                    brush = Brush.radialGradient(listOf(EmeraldPrimary.copy(alpha = 0.42f), Color.Transparent)),
                                    radius = r * 1.15f
                                )
                                drawCircle(
                                    color = EmeraldPrimary.copy(alpha = 0.25f),
                                    radius = r
                                )
                                drawCircle(
                                    color = GoldBright.copy(alpha = 0.72f),
                                    radius = r,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                                Icon(Icons.Rounded.SelfImprovement, null, tint = GoldBright, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (breathingActive) phaseLabel else L10n.pick(lang, "اضغط للبدء", "Tap to resume"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFAF6EE),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        Text(
                            text = L10n.pick(lang, "اضغط على الدائرة لإيقاف أو استئناف التنفّس", "Tap the circle to pause or resume breathing"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(calmSituations.size) { idx ->
                        val (ar, en, _) = calmSituations[idx]
                        val sel = situationIdx == idx
                        Surface(
                            onClick = { situationIdx = idx },
                            shape = RoundedCornerShape(50),
                            color = if (sel) GoldPrimary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (sel) GoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                Text(L10n.pick(lang, ar, en), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                val (ar, en, text) = calmSituations[situationIdx]
                LiquidGlassCard {
                    Text(L10n.pick(lang, "تثبيت فوري لحالة: $ar", "Immediate relief: $en"), fontWeight = FontWeight.Bold, color = GoldPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(text, fontFamily = AmiriQuranFontFamily, fontSize = 21.sp, lineHeight = 38.sp)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #4 — Debts, Trusts & Wasiyyah Vault (100% Local + Privacy Veil + Export)
// ─────────────────────────────────────────────────────────────────────────────

data class DebtTrustEntry(
    val id: String,
    val type: String, // OWE, OWED, TRUST
    val person: String,
    val amount: Double,
    val note: String,
    val settled: Boolean = false
)

private object WasiyyahStore {
    private const val PREF = "noor_wasiyyah_vault"
    fun loadEntries(ctx: Context): List<DebtTrustEntry> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("entries", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                DebtTrustEntry(
                    o.optString("id"), o.optString("type", "OWE"), o.optString("person"),
                    o.optDouble("amount", 0.0), o.optString("note"), o.optBoolean("settled")
                )
            }
        }.getOrDefault(emptyList())
    }
    fun saveEntries(ctx: Context, list: List<DebtTrustEntry>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id); put("type", d.type); put("person", d.person)
                put("amount", d.amount); put("note", d.note); put("settled", d.settled)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("entries", arr.toString()).apply()
    }
    fun loadWill(ctx: Context): String = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("will_text", "") ?: ""
    fun saveWill(ctx: Context, txt: String) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("will_text", txt).apply()
    }
}

@Composable
fun WasiyyahDebtsVaultScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    var entries by remember { mutableStateOf(WasiyyahStore.loadEntries(context)) }
    var willText by remember { mutableStateOf(WasiyyahStore.loadWill(context)) }
    var privacyVeil by remember { mutableStateOf(true) }
    var showAdd by remember { mutableStateOf(false) }

    val iOweTotal = remember(entries) { entries.filter { it.type == "OWE" && !it.settled }.sumOf { it.amount } }
    val owedTotal = remember(entries) { entries.filter { it.type == "OWED" && !it.settled }.sumOf { it.amount } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("wasiyyah_debts_vault_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "سجل الديون والأمانات والوصية", "Debts, Trusts & Wasiyyah"),
            subtitle = L10n.pick(lang, "محلي ١٠٠٪ مع وضع الستر والتصدير الفوري", "100% local private ledger & export"),
            onBack = onBack,
            trailing = {
                Row {
                    IconButton(onClick = { privacyVeil = !privacyVeil }) {
                        Icon(if (privacyVeil) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Veil", tint = GoldPrimary)
                    }
                    IconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Rounded.Add, "Add", tint = EmeraldPrimary)
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LiquidGlassCard(modifier = Modifier.weight(1f)) {
                        Text(L10n.pick(lang, "ديون عليّ", "I Owe"), style = MaterialTheme.typography.labelSmall, color = Color(0xFFFB7185))
                        Text(if (privacyVeil) "••••" else nf.format(iOweTotal), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    LiquidGlassCard(modifier = Modifier.weight(1f)) {
                        Text(L10n.pick(lang, "ديون لي", "Owed to Me"), style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        Text(if (privacyVeil) "••••" else nf.format(owedTotal), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showAdd = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(L10n.pick(lang, "إضافة دين / أمانة", "Add Entry"))
                    }
                    OutlinedButton(
                        onClick = {
                            val report = buildString {
                                appendLine("وثيقة الوصية والديون والأمانات")
                                appendLine("==========================")
                                entries.filter { !it.settled }.forEach { e ->
                                    val lbl = when (e.type) { "OWE" -> "دين عليّ"; "OWED" -> "دين لي"; else -> "أمانة" }
                                    appendLine("• [$lbl] ${e.person} — ${e.amount} ${if (e.note.isNotBlank()) "(${e.note})" else ""}")
                                }
                                if (willText.isNotBlank()) {
                                    appendLine("\nنص الوصية:")
                                    appendLine(willText)
                                }
                            }
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            context.startActivity(Intent.createChooser(share, "Wasiyyah"))
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                    }
                }
            }

            items(entries, key = { it.id }) { e ->
                val accent = when (e.type) {
                    "OWE" -> Color(0xFFFB7185)
                    "OWED" -> EmeraldPrimary
                    else -> GoldPrimary
                }
                LiquidGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = e.person + if (e.settled) L10n.pick(lang, " (تم السداد)", " (Settled)") else "",
                                fontWeight = FontWeight.Bold,
                                color = if (e.settled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            val typeLbl = when (e.type) { "OWE" -> L10n.pick(lang, "عليّ", "I Owe"); "OWED" -> L10n.pick(lang, "لي", "Owed"); else -> L10n.pick(lang, "أمانة", "Trust") }
                            Text("$typeLbl · ${if (privacyVeil) "•••" else nf.format(e.amount)} ${e.note}", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                        Row {
                            IconButton(onClick = {
                                val next = entries.map { if (it.id == e.id) it.copy(settled = !it.settled) else it }
                                entries = next; WasiyyahStore.saveEntries(context, next)
                            }) {
                                Icon(Icons.Rounded.CheckCircle, "Settled", tint = if (e.settled) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                val next = entries.filterNot { it.id == e.id }
                                entries = next; WasiyyahStore.saveEntries(context, next)
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFFFB7185))
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Description, null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                        Text(L10n.pick(lang, "مسودة الوصية الشرعية", "Wasiyyah Draft"), fontWeight = FontWeight.Bold, color = GoldPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = willText,
                        onValueChange = { willText = it; WasiyyahStore.saveWill(context, it) },
                        placeholder = { Text(L10n.pick(lang, "اكتب وصيتك وتوجيهاتك لأهلك هنا...", "Write your Wasiyyah draft here...")) },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showAdd) {
        var type by remember { mutableStateOf("OWE") }
        var person by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(L10n.pick(lang, "إضافة دين أو أمانة", "Add Debt / Trust")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OWE" to "عليّ", "OWED" to "لي", "TRUST" to "أمانة").forEach { (t, lbl) ->
                            Surface(
                                onClick = { type = t },
                                shape = RoundedCornerShape(50),
                                color = if (type == t) GoldPrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
                            ) { Text(lbl, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
                        }
                    }
                    OutlinedTextField(value = person, onValueChange = { person = it }, label = { Text(L10n.pick(lang, "اسم الشخص / الجهة", "Person / Entity")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text(L10n.pick(lang, "المبلغ", "Amount")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(L10n.pick(lang, "ملاحظة / موعد", "Note / Due date")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = person.isNotBlank(),
                    onClick = {
                        val next = listOf(DebtTrustEntry(UUID.randomUUID().toString(), type, person.trim(), amount.toDoubleOrNull() ?: 0.0, note.trim())) + entries
                        entries = next; WasiyyahStore.saveEntries(context, next)
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text(L10n.pick(lang, "حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(L10n.pick(lang, "إلغاء", "Cancel")) } }
        )
    }
}
