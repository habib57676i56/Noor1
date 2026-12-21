package com.example.ui.screens.companions

import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// #1 — Khuff / Socks Wiping Timer (24h Resident / 72h Traveler) & Wudu Guide
// ─────────────────────────────────────────────────────────────────────────────

private object KhuffStore {
    private const val PREF = "noor_khuff_timer"
    fun loadStart(ctx: Context): Long = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getLong("start_ms", 0L)
    fun loadTraveler(ctx: Context): Boolean = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("traveler", false)
    fun save(ctx: Context, startMs: Long, isTraveler: Boolean) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putLong("start_ms", startMs)
            .putBoolean("traveler", isTraveler)
            .apply()
    }
}

@Composable
fun KhuffWuduTimerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var startMs by remember { mutableLongStateOf(KhuffStore.loadStart(context)) }
    var isTraveler by remember { mutableStateOf(KhuffStore.loadTraveler(context)) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val durationMs = (if (isTraveler) 72L else 24L) * 3_600_000L
    val remainingMs = if (startMs > 0L) (startMs + durationMs - nowMs).coerceAtLeast(0L) else 0L
    val progress = if (startMs > 0L) (remainingMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val isExpired = startMs > 0L && remainingMs == 0L

    val hrs = remainingMs / 3_600_000L
    val mins = (remainingMs % 3_600_000L) / 60_000L
    val secs = (remainingMs % 60_000L) / 1000L
    val clockLabel = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("khuff_wudu_timer_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مؤقّت المسح على الخفّين والوضوء", "Khuff Timer & Wudu Guide"),
            subtitle = L10n.pick(lang, "٢٤ ساعة للمقيم · ٧٢ ساعة للمسافر · دليل التيمّم", "24h Resident · 72h Traveler · Tayammum guide"),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        false to L10n.pick(lang, "مقيم (٢٤ ساعة)", "Resident (24h)"),
                        true to L10n.pick(lang, "مسافر (٧٢ ساعة)", "Traveler (72h)")
                    ).forEach { (trav, label) ->
                        val sel = isTraveler == trav
                        Surface(
                            onClick = {
                                isTraveler = trav
                                KhuffStore.save(context, startMs, trav)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (sel) EmeraldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (sel) GoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, fontWeight = FontWeight.Bold, color = if (sel) GoldBright else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Timer,
                            null,
                            tint = if (isExpired) Color(0xFFFB7185) else GoldPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = if (startMs == 0L) (if (isTraveler) "72:00:00" else "24:00:00") else clockLabel,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isExpired) Color(0xFFFB7185) else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                startMs == 0L -> L10n.pick(lang, "اضغط «بدء الحساب» عند أول حدث بعد لبس الخفّين على طهارة", "Tap Start at the first Hadath after wearing socks in Wudu")
                                isExpired -> L10n.pick(lang, "انتهت مدة المسح — يجب خلع الخفّين وغسل القدمين عند الوضوء القادم", "Period ended — remove socks and wash feet at next Wudu")
                                else -> L10n.pick(lang, "المدة المتبقية للمسح الشرعي", "Remaining valid wiping time")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isExpired) Color(0xFFFB7185) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                            color = if (isExpired) Color(0xFFFB7185) else EmeraldPrimary,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val ts = System.currentTimeMillis()
                                    startMs = ts
                                    KhuffStore.save(context, ts, isTraveler)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(L10n.pick(lang, "بدء / إعادة من الآن", "Start Now"))
                            }
                            OutlinedButton(
                                onClick = {
                                    startMs = 0L
                                    KhuffStore.save(context, 0L, isTraveler)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WaterDrop, null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                        Text(L10n.pick(lang, "شروط المسح على الخفّين أو الجوربين", "Conditions for Wiping"), fontWeight = FontWeight.Bold, color = GoldPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    val rules = listOf(
                        L10n.pick(lang, "١. لبسهما على طهارة كاملة بعد غسل القدمين.", "1. Put them on while in full state of Wudu."),
                        L10n.pick(lang, "٢. أن يكونا ساترين لمحل الفرض (فوق الكعبين) طاهرين.", "2. Must cover ankles and be ritually pure."),
                        L10n.pick(lang, "٣. يُمسح ظاهر القدم (الأعلى) مرة واحدة فقط بأصابع مبللة.", "3. Wipe the top surface once with wet fingers."),
                        L10n.pick(lang, "٤. تبدأ المدة من أول حدث بعد اللبس أو أول مسح على قول جمع من العلماء.", "4. Timer begins from first Hadath after wearing (consult your school).")
                    )
                    rules.forEach { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp)) }
                }
            }

            item {
                LiquidGlassCard {
                    Text(L10n.pick(lang, "ملخص التيمّم عند فقد الماء أو المرض", "Quick Tayammum Guide"), fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "النية ← بسم الله ← ضرب التراب الطاهر بكفّيك ضربة واحدة ← النفخ فيهما إن علق غبار كثيف ← مسح الوجه مرة واحدة ← مسح ظاهر الكفّين إلى الرسغين مرة واحدة.",
                            "Intention → Bismillah → Strike pure earth once with palms → Lightly blow off excess dust → Wipe face once → Wipe backs of hands to wrists once."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #2 — Authentic Ruqyah & Protection Companion (Haptic 3x/7x + Night Mode)
// ─────────────────────────────────────────────────────────────────────────────

private data class RuqyahItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val textAr: String,
    val target: Int
)

private val ruqyahItems = listOf(
    RuqyahItem("fatiha", "سورة الفاتحة", "Al-Fatiha", "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ * الرَّحْمَٰنِ الرَّحِيمِ * مَالِكِ يَوْمِ الدِّينِ * إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ * اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ * صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", 7),
    RuqyahItem("kursi", "آية الكرسي", "Ayat al-Kursi", "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفِي عِندَهُ إِلَّا بِإِذْنِهِ... وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ", 3),
    RuqyahItem("muawwidhat", "الإخلاص والفلق والناس", "Al-Ikhlas, Falaq & Nas", "قُلْ هُوَ اللَّهُ أَحَدٌ · قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ · قُلْ أَعُوذُ بِرَبِّ النَّاسِ", 3),
    RuqyahItem("shifa", "دعاء الشفاء النبوي", "Prophetic Healing Dua", "اللَّهُمَّ رَبَّ النَّاسِ، أَذْهِبِ الْبَاسَ، اشْفِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا", 3),
    RuqyahItem("bismillah", "دعاء التداوي عند موضع الألم", "Dua at Point of Pain", "بِسْمِ اللَّهِ (ثلاثاً) · أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ (سبعاً)", 7),
    RuqyahItem("kalimat", "التحصين بكلمات الله التامات", "Complete Protection Dua", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", 3)
)

@Composable
fun RuqyahCompanionScreen(onBack: () -> Unit) {
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    var nightMode by remember { mutableStateOf(true) }
    var counts by remember { mutableStateOf(mapOf<String, Int>()) }
    val bgColor = if (nightMode) Color(0xFF040706) else Color.Transparent

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("ruqyah_companion_screen")
        ) {
            NoorScreenHeader(
                title = L10n.pick(lang, "الرقية الشرعية والتحصين", "Authentic Ruqyah Companion"),
                subtitle = L10n.pick(lang, "اضغط على كل بطاقة للعدّ بالاهتزاز (٣ أو ٧ مرات)", "Tap any card for haptic 3x/7x counting"),
                onBack = onBack,
                trailing = {
                    IconButton(onClick = { nightMode = !nightMode }) {
                        Icon(if (nightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, "Calm Mode", tint = GoldPrimary)
                    }
                }
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(ruqyahItems, key = { it.id }) { item ->
                    val current = counts[item.id] ?: 0
                    val done = current >= item.target
                    Surface(
                        onClick = {
                            val next = if (current >= item.target) 0 else current + 1
                            counts = counts + (item.id to next)
                            haptics.performHapticFeedback(if (next == item.target) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (done) EmeraldPrimary.copy(alpha = 0.16f) else Color(0xFF0C1210).copy(alpha = if (nightMode) 0.94f else 0.72f),
                        border = BorderStroke(1.dp, if (done) GoldBright else GoldPrimary.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Shield, null, tint = if (done) EmeraldPrimary else GoldPrimary, modifier = Modifier.size(18.dp))
                                    Text(L10n.pick(lang, item.titleAr, item.titleEn), fontWeight = FontWeight.Bold, color = GoldBright)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background((if (done) EmeraldPrimary else GoldPrimary).copy(alpha = 0.22f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("$current / ${item.target}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (done) EmeraldPrimary else GoldBright)
                                }
                            }
                            Text(
                                text = item.textAr,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 22.sp,
                                lineHeight = 38.sp,
                                color = Color(0xFFFAF6EE)
                            )
                        }
                    }
                }
            }
        }
    }
}
