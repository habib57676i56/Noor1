package com.example.ui.screens.companions

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diversity1
import androidx.compose.material.icons.rounded.PsychologyAlt
import androidx.compose.material.icons.rounded.Share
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
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// #5 — Silat al-Rahim & Parents Kindness Radar
// ─────────────────────────────────────────────────────────────────────────────

data class RahimContact(
    val id: String,
    val name: String,
    val relation: String,
    val cadenceDays: Int,
    val lastContactMs: Long
)

private object RahimStore {
    private const val PREF = "noor_silat_al_rahim"
    fun load(ctx: Context): List<RahimContact> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("contacts", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                RahimContact(
                    o.optString("id"), o.optString("name"), o.optString("relation"),
                    o.optInt("cadenceDays", 7).coerceAtLeast(1), o.optLong("lastContactMs")
                )
            }
        }.getOrDefault(emptyList())
    }
    fun save(ctx: Context, list: List<RahimContact>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id); put("name", c.name); put("relation", c.relation)
                put("cadenceDays", c.cadenceDays); put("lastContactMs", c.lastContactMs)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("contacts", arr.toString()).apply()
    }
}

@Composable
fun SilatAlRahimScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var contacts by remember { mutableStateOf(RahimStore.load(context)) }
    var showAdd by remember { mutableStateOf(false) }

    val sorted = remember(contacts) {
        val now = System.currentTimeMillis()
        contacts.sortedByDescending { c ->
            val days = ((now - c.lastContactMs) / 86_400_000L).toInt()
            days - c.cadenceDays
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("silat_al_rahim_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "رادار صلة الرحم وبرّ الوالدين", "Silat al-Rahim Radar"),
            subtitle = L10n.pick(lang, "لا تدع الأيام تباعد بينك وبين أحبّائك", "Gentle reminders to stay connected with family"),
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showAdd = true }, modifier = Modifier.testTag("rahim_add_btn")) {
                    Icon(Icons.Rounded.Add, "Add Family", tint = GoldPrimary)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Diversity1, null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "«مَن أحبَّ أن يُبسَط له في رزقه ويُنسَأ له في أثره فليَصِل رَحِمَه» — رواه البخاري ومسلم",
                                "“Whoever wishes to have his provision expanded and his life extended should maintain ties of kinship.” — Bukhari & Muslim"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (sorted.isEmpty()) {
                item {
                    LiquidGlassCard {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(L10n.pick(lang, "أضف أول شخص من عائلتك أو والديك", "Add your first parent or family member"), fontWeight = FontWeight.Bold)
                            Button(
                                onClick = { showAdd = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null)
                                Spacer(Modifier.width(6.dp))
                                Text(L10n.pick(lang, "إضافة قريب", "Add Loved One"))
                            }
                        }
                    }
                }
            } else {
                val now = System.currentTimeMillis()
                items(sorted, key = { it.id }) { contact ->
                    val daysAgo = ((now - contact.lastContactMs) / 86_400_000L).coerceAtLeast(0L).toInt()
                    val overdue = daysAgo >= contact.cadenceDays
                    val accent = if (overdue) GoldPrimary else EmeraldPrimary
                    LiquidGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${contact.relation} · " + L10n.pick(lang, "كل ${contact.cadenceDays} أيام", "Every ${contact.cadenceDays}d"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(accent.copy(alpha = 0.18f))
                                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (daysAgo == 0) L10n.pick(lang, "اليوم", "Today")
                                    else L10n.pick(lang, "منذ $daysAgo يوم", "${daysAgo}d ago"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val next = contacts.map { if (it.id == contact.id) it.copy(lastContactMs = System.currentTimeMillis()) else it }
                                    contacts = next; RahimStore.save(context, next)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(L10n.pick(lang, "تواصلت اليوم", "Connected"))
                            }
                            OutlinedButton(
                                onClick = {
                                    val msg = L10n.pick(
                                        lang,
                                        "السلام عليكم ${contact.name}، أسأل الله أن تكونوا بخير وعافية وأن يبارك لكم في صحتكم ورزقكم. اشتقت لسماع أخباركم 🤍",
                                        "As-salamu alaykum ${contact.name}, I pray you are in good health and blessings. Thinking of you and making Dua for you 🤍"
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, msg)
                                    }
                                    context.startActivity(Intent.createChooser(intent, contact.name))
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                val next = contacts.filterNot { it.id == contact.id }
                                contacts = next; RahimStore.save(context, next)
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFFFB7185))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var relation by remember { mutableStateOf(L10n.pick(lang, "الوالد / الوالدة", "Parent")) }
        var cadence by remember { mutableIntStateOf(3) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(L10n.pick(lang, "إضافة قريب لرادار الصلة", "Add Family Member")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(L10n.pick(lang, "الاسم", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = relation, onValueChange = { relation = it }, label = { Text(L10n.pick(lang, "صلة القرابة", "Relation")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1 to "يومياً", 3 to "كل 3 أيام", 7 to "أسبوعياً", 30 to "شهرياً").forEach { (d, lbl) ->
                            Surface(
                                onClick = { cadence = d },
                                shape = RoundedCornerShape(50),
                                color = if (cadence == d) GoldPrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(lbl, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val next = contacts + RahimContact(UUID.randomUUID().toString(), name.trim(), relation.trim(), cadence, System.currentTimeMillis() - cadence * 86_400_000L)
                        contacts = next; RahimStore.save(context, next)
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text(L10n.pick(lang, "حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(L10n.pick(lang, "إلغاء", "Cancel")) } }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #6 — Istikhara Companion & Private Decision Journal
// ─────────────────────────────────────────────────────────────────────────────

data class IstikharaEntry(
    val id: String,
    val decisionTitle: String,
    val note: String,
    val status: String, // PRAYED, INCLINED, DECIDED
    val createdAtMs: Long
)

private object IstikharaStore {
    private const val PREF = "noor_istikhara_journal"
    fun load(ctx: Context): List<IstikharaEntry> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("entries", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                IstikharaEntry(o.optString("id"), o.optString("title"), o.optString("note"), o.optString("status", "PRAYED"), o.optLong("ts"))
            }.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }
    fun save(ctx: Context, list: List<IstikharaEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id); put("title", e.decisionTitle); put("note", e.note)
                put("status", e.status); put("ts", e.createdAtMs)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("entries", arr.toString()).apply()
    }
}

@Composable
fun IstikharaJournalScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var entries by remember { mutableStateOf(IstikharaStore.load(context)) }
    var showAdd by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("istikhara_journal_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "رفيق الاستخارة ودفتر القرار", "Istikhara Decision Journal"),
            subtitle = L10n.pick(lang, "الخطوات الصحيحة والدعاء بالتشكيل وسجل خاص", "Authentic guide, Dua & private decision log"),
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showAdd = true }, modifier = Modifier.testTag("istikhara_add_btn")) {
                    Icon(Icons.Rounded.Add, "Add Decision", tint = GoldPrimary)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PsychologyAlt, null, tint = GoldPrimary, modifier = Modifier.size(22.dp))
                        Text(L10n.pick(lang, "دعاء صلاة الاستخارة الصحيح", "Authentic Dua of Istikhara"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = GoldPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "اللَّهُمَّ إِنِّي أَسْتَخِيرُكَ بِعِلْمِكَ، وَأَسْتَقْدِرُكَ بِقُدْرَتِكَ، وَأَسْأَلُكَ مِنْ فَضْلِكَ الْعَظِيمِ، فَإِنَّكَ تَقْدِرُ وَلَا أَقْدِرُ، وَتَعْلَمُ وَلَا أَعْلَمُ، وَأَنْتَ عَلَّامُ الْغُيُوبِ. اللَّهُمَّ إِنْ كُنْتَ تَعْلَمُ أَنَّ هَذَا الْأَمْرَ خَيْرٌ لِي فِي دِينِي وَمَعَاشِي وَعَاقِبَةِ أَمْرِي فَاقْدُرْهُ لِي وَيَسِّرْهُ لِي ثُمَّ بَارِكْ لِي فِيهِ، وَإِنْ كُنْتَ تَعْلَمُ أَنَّ هَذَا الْأَمْرَ شَرٌّ لِي فِي دِينِي وَمَعَاشِي وَعَاقِبَةِ أَمْرِي فَاصْرِفْهُ عَنِّي وَاصْرِفْنِي عَنْهُ، وَاقْدُرْ لِي الْخَيْرَ حَيْثُ كَانَ ثُمَّ أَرْضِنِي بِهِ.",
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 19.sp,
                        lineHeight = 35.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = L10n.pick(lang, "خطوة سريعة: تُصلّي ركعتين من غير الفريضة، ثم تحمد الله وتصلي على النبي ﷺ، ثم تقرأ الدعاء وتُسمّي حاجتك. لا يُشترط رؤية منام، بل ييسّر الله الخير ويبارك لك فيه.", "How: Pray 2 non-obligatory rak'ahs, praise Allah, send Salawat, recite the Dua & name your matter. A dream is not required — trust Allah to ease what is best."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = { showAdd = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.pick(lang, "تدوين قرار استخرتَ فيه", "Log an Istikhara Decision"))
                }
            }

            items(entries, key = { it.id }) { e ->
                LiquidGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.decisionTitle, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                            Text(dateFmt.format(Date(e.createdAtMs)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            val next = entries.filterNot { it.id == e.id }
                            entries = next; IstikharaStore.save(context, next)
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFFFB7185))
                        }
                    }
                    if (e.note.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(e.note, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    val statusOptions = listOf(
                        "PRAYED" to L10n.pick(lang, "استخرتُ", "Prayed"),
                        "INCLINED" to L10n.pick(lang, "انشرح الصدر", "Peace / Inclined"),
                        "DECIDED" to L10n.pick(lang, "تم القرار وتوكّلت", "Decided")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(statusOptions) { (st, lbl) ->
                            val sel = e.status == st
                            Surface(
                                onClick = {
                                    val next = entries.map { if (it.id == e.id) it.copy(status = st) else it }
                                    entries = next; IstikharaStore.save(context, next)
                                },
                                shape = RoundedCornerShape(50),
                                color = if (sel) GoldPrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, if (sel) GoldBright else Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                    Text(lbl, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(L10n.pick(lang, "تدوين قرار استخارة", "New Istikhara Entry")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(L10n.pick(lang, "الموضوع / القرار", "Matter / Decision")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(L10n.pick(lang, "ما يدور في خاطرك أو ملاحظتك", "Thoughts & reflection")) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        val next = listOf(IstikharaEntry(UUID.randomUUID().toString(), title.trim(), note.trim(), "PRAYED", System.currentTimeMillis())) + entries
                        entries = next; IstikharaStore.save(context, next)
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) { Text(L10n.pick(lang, "حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(L10n.pick(lang, "إلغاء", "Cancel")) } }
        )
    }
}
