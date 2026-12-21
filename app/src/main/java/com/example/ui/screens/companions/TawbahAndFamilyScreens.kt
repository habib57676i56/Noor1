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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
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
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// #7 — Tawbah & Habit Shield (Tracks CLEAN days only — Sitr & Mercy First)
// ─────────────────────────────────────────────────────────────────────────────

data class HabitPledge(
    val id: String,
    val title: String,
    val replacementDeed: String,
    val startMs: Long
)

private object TawbahStore {
    private const val PREF = "noor_tawbah_shield"
    fun load(ctx: Context): List<HabitPledge> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("pledges", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                HabitPledge(o.optString("id"), o.optString("title"), o.optString("replacement"), o.optLong("startMs"))
            }
        }.getOrDefault(emptyList())
    }
    fun save(ctx: Context, list: List<HabitPledge>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id); put("title", p.title); put("replacement", p.replacementDeed); put("startMs", p.startMs)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("pledges", arr.toString()).apply()
    }
}

@Composable
fun TawbahHabitShieldScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var pledges by remember { mutableStateOf(TawbahStore.load(context)) }
    var showAdd by remember { mutableStateOf(false) }
    var showRescue by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("tawbah_habit_shield_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "دفتر الثبات والتوبة والبديل", "Tawbah & Habit Shield"),
            subtitle = L10n.pick(lang, "نعدّ أيام الثبات فقط — ستراً لك وأملاً برحمة الله", "Tracks steadfast days only — mercy & privacy first"),
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, "Add Pledge", tint = GoldPrimary)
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
                    Text(
                        text = "﴿قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلَىٰ أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا﴾",
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 19.sp,
                        lineHeight = 35.sp,
                        color = GoldBright
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showRescue = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF141004))
                    ) {
                        Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "زر النجدة الفورية (استبدل اللحظة)", "Instant Rescue Button"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (pledges.isEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { showAdd = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "أضف أول عهد ثبات مع الله (باسم خاص/رمزي)", "Add your first private habit pledge"))
                    }
                }
            } else {
                val now = System.currentTimeMillis()
                items(pledges, key = { it.id }) { p ->
                    val days = ((now - p.startMs) / 86_400_000L).coerceAtLeast(0L)
                    LiquidGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(L10n.pick(lang, "البديل: ${p.replacementDeed}", "Replacement: ${p.replacementDeed}"), style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GoldPrimary.copy(alpha = 0.20f))
                                    .border(1.dp, GoldBright.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(L10n.pick(lang, "$days يوم", "${days}d"), fontWeight = FontWeight.Bold, color = GoldBright)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val next = pledges.map { if (it.id == p.id) it.copy(startMs = System.currentTimeMillis()) else it }
                                    pledges = next; TawbahStore.save(context, next)
                                    showRescue = true
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(L10n.pick(lang, "بداية جديدة برحمة الله", "Fresh Start"))
                            }
                            IconButton(onClick = {
                                val next = pledges.filterNot { it.id == p.id }
                                pledges = next; TawbahStore.save(context, next)
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFFFB7185))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRescue) {
        AlertDialog(
            onDismissRequest = { showRescue = false },
            title = { Text(L10n.pick(lang, "النجدة الفورية — توقّف وتنفّس", "Instant Rescue — Pause & Reset")) },
            text = {
                Text(
                    text = L10n.pick(
                        lang,
                        "١. غيّر مكانك الآن وضع الهاتف جانباً لدقيقتين.\n٢. توضأ وصلِّ ركعتين أو استغفر ٣٣ مرة.\n٣. تذكّر أن الله يراك وأنت تتركها ابتغاء وجهه، ومن ترك شيئاً لله عوّضه الله خيراً منه.",
                        "1. Change your room & put the phone aside for 2 minutes.\n2. Make Wudu and pray 2 rak'ahs or say Istighfar 33x.\n3. Whoever leaves something for Allah, Allah replaces it with better."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 24.sp
                )
            },
            confirmButton = {
                Button(onClick = { showRescue = false }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)) {
                    Text(L10n.pick(lang, "ثبتني الله", "I'm Steady"))
                }
            }
        )
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var replacement by remember { mutableStateOf(L10n.pick(lang, "ركعتا توبة واستغفار ٣٣", "2 rak'ahs + 33 Istighfar")) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(L10n.pick(lang, "عهد ثبات جديد (خاص/رمزي)", "New Private Pledge")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(L10n.pick(lang, "الهدف أو رمز خاص بك", "Goal or private code name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = replacement, onValueChange = { replacement = it }, label = { Text(L10n.pick(lang, "العبادة البديلة الفورية", "Replacement good deed")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        val next = listOf(HabitPledge(UUID.randomUUID().toString(), title.trim(), replacement.trim(), System.currentTimeMillis())) + pledges
                        pledges = next; TawbahStore.save(context, next)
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
// #8 — Blessed Home & Family Harmony Guide (Rights + Weekly Mawaddah + Duas)
// ─────────────────────────────────────────────────────────────────────────────

private val familyNotes = listOf(
    Triple("للزوجة / الزوج", "Spouse", "أسأل الله أن يحفظك لي ويجعلك قرّة عين، وبارك الله في تعبك ووجودك في حياتي 🤍"),
    Triple("للوالدين", "Parents", "ربِّ ارحمهما كما ربياني صغيراً، اللهم أطل أعمارهما في طاعتك وعافيتك 🤍"),
    Triple("للأبناء", "Children", "بارك الله فيكم وجعلكم من الصالحين المصلحين، وأقرّ بكم أعيننا في الدنيا والآخرة 🤍")
)

private val weeklyMawaddah = listOf(
    "meal" to ("وجبة هادئة دون هواتف مع الأسرة" to "Phone-free calm family meal"),
    "dua" to ("دعاء جماعي أو ختمة سورة قصيرة معاً" to "Shared Dua or short Surah together"),
    "thanks" to ("كلمة شكر وتقدير صادقة لكل فرد" to "Sincere word of appreciation"),
    "listen" to ("الاستماع باهتمام دون مقاطعة" to "Attentive listening without interruption")
)

@Composable
fun BlessedHomeFamilyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var checked by remember { mutableStateOf(setOf<String>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("blessed_home_family_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مِشكاة البيت السعيد والأسرة", "Blessed Home & Family"),
            subtitle = L10n.pick(lang, "هدي النبي ﷺ في الأسرة + رسائل مودة جاهزة", "Prophetic harmony guide & shareable Duas"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Home, null, tint = GoldPrimary, modifier = Modifier.size(22.dp))
                        Text(L10n.pick(lang, "قاعدة البيت النبوي", "Prophetic Golden Rule"), fontWeight = FontWeight.Bold, color = GoldPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "«خَيْرُكُمْ خَيْرُكُمْ لِأَهْلِهِ، وَأَنَا خَيْرُكُمْ لِأَهْلِي» — الرفق واللين والكلمة الطيبة أساس السكينة والمودة والرحمة.",
                            "“The best of you is the one who is best to his family.” Gentleness, mercy, and kind speech are the pillars of a serene Muslim home."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 22.sp
                    )
                }
            }

            item {
                Text(L10n.pick(lang, "بطاقات تقدير ودعاء جاهزة للمشاركة", "Shareable Appreciation & Dua Cards"), fontWeight = FontWeight.Bold, color = EmeraldPrimary)
            }
            items(familyNotes) { (ar, en, msg) ->
                LiquidGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Favorite, null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                Text(L10n.pick(lang, ar, en), fontWeight = FontWeight.Bold, color = GoldPrimary)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(msg, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, msg)
                            }
                            context.startActivity(Intent.createChooser(share, ar))
                        }) {
                            Icon(Icons.Rounded.Share, "Share", tint = EmeraldPrimary)
                        }
                    }
                }
            }

            item {
                Text(L10n.pick(lang, "جلسة المودة الأسبوعية", "Weekly Mawaddah Checklist"), fontWeight = FontWeight.Bold)
            }
            items(weeklyMawaddah, key = { it.first }) { (id, labels) ->
                val done = id in checked
                Surface(
                    onClick = { checked = if (done) checked - id else checked + id },
                    shape = RoundedCornerShape(14.dp),
                    color = if (done) EmeraldPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, if (done) GoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = if (done) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(L10n.pick(lang, labels.first, labels.second))
                    }
                }
            }
        }
    }
}
