package com.example.ui.screens.companions

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import org.json.JSONObject

// ─────────────────────────────────────────────────────────────────────────────
// #5 — Elderly & Sick Care Sanctuary (Accessible Giant-Type & Prayer Guide)
// ─────────────────────────────────────────────────────────────────────────────

private object CarePrefs {
    private const val PREF = "noor_elderly_care"
    fun loadScale(ctx: Context): Float = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getFloat("font_scale", 1.15f)
    fun saveScale(ctx: Context, scale: Float) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putFloat("font_scale", scale).apply()
    }
}

private data class HealingDua(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val arabic: String,
    val target: Int
)

private val healingDuas = listOf(
    HealingDua("shifa_1", "دعاء الشفاء التام", "Complete Healing Dua", "اللَّهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَاسَ، اشْفِهِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا.", 3),
    HealingDua("shifa_2", "الرقية عند موضع الألم", "Hand on Pain Area", "بِسْمِ اللَّهِ (٣) · أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ.", 7),
    HealingDua("shifa_3", "دعاء العيادة سبع مرات", "Visiting the Sick (7x)", "أَسْأَلُ اللَّهَ الْعَظِيمَ رَبَّ الْعَرْشِ الْعَظِيمِ أَنْ يَشْفِيَكَ.", 7),
    HealingDua("shifa_4", "تثبيت المريض والتفاؤل", "Comforting Word", "لَا بَأْسَ، طَهُورٌ إِنْ شَاءَ اللَّهُ.", 3)
)

@Composable
fun ElderlyAndSickCareScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    var tab by remember { mutableIntStateOf(0) } // 0=Duas, 1=Prayer, 2=Visit
    var textScale by remember { mutableFloatStateOf(CarePrefs.loadScale(context)) }
    var counts by remember { mutableStateOf(mapOf<String, Int>()) }

    val tabs = listOf(
        0 to L10n.pick(lang, "أدعية الشفاء", "Healing Duas"),
        1 to L10n.pick(lang, "صلاة المريض", "Sick Prayer"),
        2 to L10n.pick(lang, "آداب العيادة", "Visiting")
    )

    val stances = listOf(
        Triple(
            L10n.pick(lang, "١. الصلاة قائماً", "1. Standing"),
            L10n.pick(lang, "إن استطاع القيام دون مشقة شديدة أو ضرر صلّى قائماً، ولو مستنداً إلى جدار أو عصا.", "Stand if able without severe hardship or harm, even leaning on a wall or cane."),
            EmeraldPrimary
        ),
        Triple(
            L10n.pick(lang, "٢. الصلاة قاعداً", "2. Sitting"),
            L10n.pick(lang, "إن عجز عن القيام أو شقّ عليه، صلّى جالساً كيفما يرتاح، ويجعل سجوده أخفض من ركوعه.", "If standing is too hard, pray seated comfortably; bow lower for Sujud than Ruku'."),
            GoldPrimary
        ),
        Triple(
            L10n.pick(lang, "٣. الصلاة على جنب", "3. Lying on Side"),
            L10n.pick(lang, "إن لم يطق الجلوس، صلّى على جنبه متجهاً للقبلة (الأيمن أفضل) ويومئ برأسه.", "If unable to sit, lie on your side facing Qiblah (right side preferred) and gesture with the head."),
            Color(0xFF38BDF8)
        ),
        Triple(
            L10n.pick(lang, "٤. الصلاة مستلقياً أو بالإيماء", "4. Supine / Eye Gesture"),
            L10n.pick(lang, "وإن شقّ الجنب فعلى ظهره، وينوي الأركان بقلبه ولسانه — لا تسقط الصلاة ما دام العقل حاضراً.", "Otherwise lie on your back and follow in heart and tongue. Prayer remains an ease, never removed while conscious."),
            Color(0xFF26B37E)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "رفيق المرضى وكبار السن", "Elderly & Sick Care"),
            subtitle = L10n.pick(lang, "خطوط كبيرة واضحة وأزرار مريحة وصلاة المريض وأدعية الشفاء", "High-clarity large text, prayer concessions & healing duas"),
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
                        Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = L10n.pick(lang, "حجم الخط المريح: ${(textScale * 100).toInt()}%", "Comfort Text Size: ${(textScale * 100).toInt()}%"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = textScale,
                        onValueChange = {
                            textScale = it
                            CarePrefs.saveScale(context, it)
                        },
                        valueRange = 1.0f..1.45f,
                        colors = SliderDefaults.colors(thumbColor = GoldPrimary, activeTrackColor = GoldPrimary),
                        modifier = Modifier.testTag("care_font_slider")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tabs.forEach { (idx, label) ->
                            val selected = tab == idx
                            Surface(
                                onClick = { tab = idx },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) EmeraldPrimary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (selected) EmeraldPrimary else Color.Transparent),
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            when (tab) {
                0 -> {
                    items(healingDuas, key = { it.id }) { dua ->
                        val count = counts[dua.id] ?: 0
                        val done = count >= dua.target
                        LiquidGlassCard(goldBorder = done) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = L10n.pick(lang, dua.titleAr, dua.titleEn),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (done) EmeraldPrimary else colors.goldAccent
                                )
                                IconButton(
                                    onClick = {
                                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, dua.arabic)
                                        }, L10n.pick(lang, "إرسال دعاء الشفاء", "Share Healing Dua")))
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.goldAccent)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = dua.arabic,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = (22f * textScale).sp,
                                lineHeight = (38f * textScale).sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val next = if (done) 0 else count + 1
                                    counts = counts + (dua.id to next)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (done) EmeraldPrimary else GoldPrimary, contentColor = if (done) Color.White else Color(0xFF1A1405)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            ) {
                                Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Healing, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (done) L10n.pick(lang, "اكتمل (${dua.target}/${dua.target}) — اضغط للإعادة", "Done — Tap to reset")
                                    else L10n.pick(lang, "اضغط للتكرار: $count / ${dua.target}", "Tap to count: $count / ${dua.target}"),
                                    fontSize = (15f * textScale.coerceAtMost(1.25f)).sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                1 -> {
                    items(stances) { (title, desc, tint) ->
                        LiquidGlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = tint, modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(title, fontSize = (18f * textScale).sp, fontWeight = FontWeight.Bold, color = tint)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(desc, fontSize = (16f * textScale).sp, lineHeight = (26f * textScale).sp)
                        }
                    }
                    item {
                        LiquidGlassCard(strong = true) {
                            Text(
                                text = L10n.pick(lang, "الجمع والتيمم عند المشقة", "Combining & Tayammum"),
                                fontSize = (18f * textScale).sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.emeraldAccent
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "• يجوز للمريض الذي يشقّ عليه كل وقت الجمع بين الظهر والعصر، وبين المغرب والعشاء، تقديماً أو تأخيراً.\n• إن تعذر استعمال الماء أو خاف زيادة المرض، يتيمم بضربة واحدة على صعيد طاهر.",
                                    "• When each prayer time causes real hardship, combining Dhuhr+Asr and Maghrib+Isha is permitted.\n• If water harms or is unreachable, Tayammum with clean earth suffices."
                                ),
                                fontSize = (15f * textScale).sp,
                                lineHeight = (26f * textScale).sp
                            )
                        }
                    }
                }
                else -> {
                    val etiquette = listOf(
                        L10n.pick(lang, "إدخال السرور والأمل على قلب المريض وتقوية رجائه بالله.", "Bring warmth, hope, and reassurance rather than frightening talk."),
                        L10n.pick(lang, "تخفيف مدة الزيارة وعدم إرهاق المريض أو أهله بالضجيج.", "Keep visits gentle, calm, and considerate of rest."),
                        L10n.pick(lang, "طلب الدعاء من المريض فإن دعاءه أرجى وأقرب للإخلاص.", "Ask the patient kindly to make dua for you too."),
                        L10n.pick(lang, "ترك الهدية النافعة أو عرض المساعدة العملية على أسرته.", "Offer practical help or a thoughtful gift for the family.")
                    )
                    items(etiquette) { line ->
                        LiquidGlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(line, fontSize = (16f * textScale).sp, lineHeight = (26f * textScale).sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #6 — Forgotten Prophetic Sunnahs & Rare Daily Adhkar Vault
// ─────────────────────────────────────────────────────────────────────────────

private data class ForgottenSunnah(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val momentAr: String,
    val momentEn: String,
    val dhikrArabic: String
)

private val forgottenSunnahs = listOf(
    ForgottenSunnah("s_market", "ذكر دخول السوق", "Entering the Market", "عند دخول أي سوق أو مركز تجاري", "When entering a market or mall", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، يُحْيِي وَيُمِيتُ وَهُوَ حَيٌّ لَا يَمُوتُ، بِيَدِهِ الْخَيْرُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ."),
    ForgottenSunnah("s_rain", "ذكر نزول المطر", "When Rain Falls", "فور رؤية قطرات المطر", "Upon seeing raindrops", "اللَّهُمَّ صَيِّبًا نَافِعًا."),
    ForgottenSunnah("s_thunder", "ذكر صوت الرعد", "Hearing Thunder", "عند سماع الرعد", "When hearing thunder", "سُبْحَانَ الَّذِي يُسَبِّحُ الرَّعْدُ بِحَمْدِهِ وَالْمَلَائِكَةُ مِنْ خِيفَتِهِ."),
    ForgottenSunnah("s_wind", "ذكر هبوب الريح", "Strong Wind", "عند اشتداد الرياح دون سبّها", "During strong wind", "اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَهَا وَأَعُوذُ بِكَ مِنْ شَرِّهَا."),
    ForgottenSunnah("s_climb", "التكبير عند الصعود والتسبيح عند النزول", "Going Up & Down", "في الدرج والمصاعد والمرتفعات", "On stairs, elevators & hills", "عِنْدَ الصُّعُودِ: اللَّهُ أَكْبَرُ · وَعِنْدَ النُّزُولِ: سُبْحَانَ اللَّهِ."),
    ForgottenSunnah("s_dress", "دعاء لبس الثوب الجديد", "New Clothes", "عند ارتداء ملابس جديدة", "Putting on new attire", "اللَّهُمَّ لَكَ الْحَمْدُ أَنْتَ كَسَوْتَنِيهِ، أَسْأَلُكَ خَيْرَهُ وَخَيْرَ مَا صُنِعَ لَهُ."),
    ForgottenSunnah("s_mirror", "ذكر النظر في المرآة", "Looking in Mirror", "قبل الخروج من البيت", "When checking the mirror", "اللَّهُمَّ كَمَا حَسَّنْتَ خَلْقِي فَحَسِّنْ خُلُقِي."),
    ForgottenSunnah("s_turn", "ذكر التقلب ليلاً", "Turning at Night", "إذا استيقظت متقلّباً في الفراش", "If tossing awake at night", "لَا إِلَهَ إِلَّا اللَّهُ الْوَاحِدُ الْقَهَّارُ، رَبُّ السَّمَاوَاتِ وَالْأَرْضِ وَمَا بَيْنَهُمَا الْعَزِيزُ الْغَفَّارُ."),
    ForgottenSunnah("s_milk", "الدعاء عند شرب اللبن", "Drinking Milk", "بعد شرب الحليب أو اللبن", "After drinking milk", "اللَّهُمَّ بَارِكْ لَنَا فِيهِ وَزِدْنَا مِنْهُ."),
    ForgottenSunnah("s_rooster", "عند سماع صياح الديك", "Hearing a Rooster", "سؤال الله من فضله", "Asking Allah for bounty", "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ."),
    ForgottenSunnah("s_angry", "تغيير الوضعية عند الغضب", "Calming Anger", "سنة عملية نبوية فورية", "Immediate prophetic stance shift", "إِنْ كَانَ قَائِمًا فَلْيَجْلِسْ، وَإِنْ كَانَ جَالِسًا فَلْيَضْطَجِعْ، وَيَتَعَوَّذُ بِاللَّهِ."),
    ForgottenSunnah("s_sneeze", "أدب العطاس والتشميت", "Sneezing Etiquette", "إحياء المحبة والألفة", "Reviving warmth & brotherhood", "الْحَمْدُ لِلَّهِ ← يَرْحَمُكَ اللَّهُ ← يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ.")
)

private object SunnahVaultStore {
    private const val PREF = "noor_forgotten_sunnahs"
    fun loadCounts(ctx: Context): Map<String, Int> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("counts", "{}") ?: "{}"
        return runCatching {
            val o = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            o.keys().forEach { k -> map[k] = o.optInt(k, 0) }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveCounts(ctx: Context, map: Map<String, Int>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, v) }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("counts", o.toString()).apply()
    }
}

@Composable
fun ForgottenSunnahVaultScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    var counts by remember { mutableStateOf(SunnahVaultStore.loadCounts(context)) }
    var filter by remember { mutableIntStateOf(0) } // 0=All, 1=ToMaster, 2=Mastered

    val masteredCount = forgottenSunnahs.count { (counts[it.id] ?: 0) >= 7 }
    val masteryRatio = masteredCount.toFloat() / forgottenSunnahs.size
    val sweep by animateFloatAsState(masteryRatio * 360f, tween(450), label = "sunnah_ring")

    val displayed = remember(counts, filter) {
        when (filter) {
            1 -> forgottenSunnahs.filter { (counts[it.id] ?: 0) < 7 }
            2 -> forgottenSunnahs.filter { (counts[it.id] ?: 0) >= 7 }
            else -> forgottenSunnahs
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "خزنة السنن المهجورة", "Forgotten Sunnah Vault"),
            subtitle = L10n.pick(lang, "إحياء أذكار وسنن نبوية دقيقة حتى تصبح عادةً راسخة", "Revive rare prophetic daily Sunnahs with mastery tracking"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(88.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 9.dp.toPx()
                                val inset = stroke / 2f
                                drawArc(
                                    color = GoldPrimary.copy(alpha = 0.16f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(EmeraldPrimary, GoldPrimary, GoldBright)),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$masteredCount/${forgottenSunnahs.size}", fontWeight = FontWeight.Bold, color = colors.goldAccent)
                                Text(L10n.pick(lang, "مُتقن", "Mastered"), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(L10n.pick(lang, "أحيِ سنّة واحدة كل يوم", "Revive One Sunnah Daily"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = L10n.pick(lang, "سجّل تطبيقك للسنّة ٧ مرات لتنتقل تلقائياً إلى قائمة السنن الراسخة في قلبك.", "Practice a Sunnah 7 times to mark it as a rooted daily habit."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                0 to L10n.pick(lang, "الكل (${forgottenSunnahs.size})", "All"),
                                1 to L10n.pick(lang, "قيد الإحياء", "In Progress"),
                                2 to L10n.pick(lang, "مُتقن ($masteredCount)", "Mastered")
                            )
                        ) { (code, label) ->
                            val selected = filter == code
                            Surface(
                                onClick = { filter = code },
                                shape = CircleShape,
                                color = if (selected) GoldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (selected) GoldPrimary else Color.Transparent),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            items(displayed, key = { it.id }) { s ->
                val count = counts[s.id] ?: 0
                val mastered = count >= 7
                LiquidGlassCard(goldBorder = mastered) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (mastered) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(L10n.pick(lang, s.titleAr, s.titleEn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(L10n.pick(lang, s.momentAr, s.momentEn), style = MaterialTheme.typography.labelSmall, color = colors.emeraldAccent)
                        }
                        IconButton(
                            onClick = {
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "إحياء سنة: ${s.titleAr}\n${s.momentAr}\n\n${s.dhikrArabic}")
                                }, L10n.pick(lang, "مشاركة السنة", "Share Sunnah")))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.goldAccent)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = s.dhikrArabic,
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 35.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EmeraldPrimary.copy(alpha = 0.08f))
                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (mastered) L10n.pick(lang, "مُتقن — طُبّقت $count مرة", "Mastered ($count times)")
                            else L10n.pick(lang, "التقدم نحو الإتقان: $count / 7", "Progress: $count / 7"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (mastered) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                val updated = counts + (s.id to (count + 1))
                                counts = updated
                                SunnahVaultStore.saveCounts(context, updated)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (mastered) EmeraldPrimary else GoldPrimary, contentColor = if (mastered) Color.White else Color(0xFF1A1405)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(if (mastered) Icons.Rounded.AutoAwesome else Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(L10n.pick(lang, "طبّقتها اليوم", "Done Today"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
