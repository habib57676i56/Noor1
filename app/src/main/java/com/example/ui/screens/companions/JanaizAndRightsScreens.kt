package com.example.ui.screens.companions

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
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
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// #1 — Jana'iz Companion & Grave Visiting Guide (Interactive 4-Takbeer Ring)
// ─────────────────────────────────────────────────────────────────────────────

private data class DeceasedLovedOne(
    val id: String,
    val name: String,
    val relation: String,
    val isMale: Boolean
)

private object JanaizStore {
    private const val PREF = "noor_janaiz_loved_ones"
    fun load(ctx: Context): List<DeceasedLovedOne> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("items", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                DeceasedLovedOne(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    relation = o.optString("relation"),
                    isMale = o.optBoolean("isMale", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(ctx: Context, list: List<DeceasedLovedOne>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("relation", item.relation)
                put("isMale", item.isMale)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("items", arr.toString()).apply()
    }
}

private data class JanaizTakbeerStep(
    val index: Int,
    val titleAr: String,
    val titleEn: String,
    val summaryAr: String,
    val summaryEn: String,
    val arabicMale: String,
    val arabicFemale: String,
    val arabicChild: String
)

private val takbeerSteps = listOf(
    JanaizTakbeerStep(
        index = 1,
        titleAr = "التكبيرة الأولى: الاستفتاح والفاتحة",
        titleEn = "1st Takbeer: Opening & Al-Fatihah",
        summaryAr = "ترفع يديك وتكبّر ثم تتعوّذ وتقرأ سورة الفاتحة سراً.",
        summaryEn = "Raise your hands, say Allahu Akbar, then recite Surah Al-Fatihah silently.",
        arabicMale = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ... ثُمَّ قِرَاءَةُ سُورَةِ الفَاتِحَةِ كَامِلَةً سِرًّا.",
        arabicFemale = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ... ثُمَّ قِرَاءَةُ سُورَةِ الفَاتِحَةِ كَامِلَةً سِرًّا.",
        arabicChild = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ... ثُمَّ قِرَاءَةُ سُورَةِ الفَاتِحَةِ كَامِلَةً سِرًّا."
    ),
    JanaizTakbeerStep(
        index = 2,
        titleAr = "التكبيرة الثانية: الصلاة الإبراهيمية",
        titleEn = "2nd Takbeer: Salawat upon the Prophet",
        summaryAr = "تكبّر الثانية وتصلّي على النبي ﷺ بالصيغة الإبراهيمية كما في التشهد.",
        summaryEn = "Say Allahu Akbar and recite Salat Ibrahimiyyah as in Tashahhud.",
        arabicMale = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ، وَبَارِكْ عَلَى مُحَمَّدٍ...",
        arabicFemale = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ، وَبَارِكْ عَلَى مُحَمَّدٍ...",
        arabicChild = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ، وَبَارِكْ عَلَى مُحَمَّدٍ..."
    ),
    JanaizTakbeerStep(
        index = 3,
        titleAr = "التكبيرة الثالثة: إخلاص الدعاء للميت",
        titleEn = "3rd Takbeer: Sincere Dua for Deceased",
        summaryAr = "تخلص الدعاء للميت بالمغفرة والرحمة والثبات وتوسيع المدخل.",
        summaryEn = "Offer sincere supplication for forgiveness, mercy, and light in the grave.",
        arabicMale = "اللَّهُمَّ اغْفِرْ لَهُ وَارْحَمْهُ، وَعَافِهِ وَاعْفُ عَنْهُ، وَأَكْرِمْ نُزُلَهُ، وَوَسِّعْ مُدْخَلَهُ، وَاغْسِلْهُ بِالْمَاءِ وَالثَّلْجِ وَالْبَرَدِ.",
        arabicFemale = "اللَّهُمَّ اغْفِرْ لَهَا وَارْحَمْهَا، وَعَافِهَا وَاعْفُ عَنْهَا، وَأَكْرِمْ نُزُلَهَا، وَوَسِّعْ مُدْخَلَهَا، وَاغْسِلْهَا بِالْمَاءِ وَالثَّلْجِ وَالْبَرَدِ.",
        arabicChild = "اللَّهُمَّ اجْعَلْهُ فَرَطًا وَذُخْرًا لِوَالِدَيْهِ، وَشَفِيعًا مُجَابًا، وَثَقِّلْ بِهِ مَوَازِينَهُمَا، وَأَعْظِمْ بِهِ أُجُورَهُمَا."
    ),
    JanaizTakbeerStep(
        index = 4,
        titleAr = "التكبيرة الرابعة: الدعاء العام والتسليم",
        titleEn = "4th Takbeer: Final Dua & Salam",
        summaryAr = "تكبّر الرابعة وتدعو لنفسك وللمسلمين ثم تسلّم تسليمةً واحدةً عن يمينك.",
        summaryEn = "Say the 4th Takbeer, make a brief dua for all believers, and conclude with Salam.",
        arabicMale = "اللَّهُمَّ لَا تَحْرِمْنَا أَجْرَهُ، وَلَا تَفْتِنَّا بَعْدَهُ، وَاغْفِرْ لَنَا وَلَهُ — ثُمَّ السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ.",
        arabicFemale = "اللَّهُمَّ لَا تَحْرِمْنَا أَجْرَهَا، وَلَا تَفْتِنَّا بَعْدَهَا، وَاغْفِرْ لَنَا وَلَهَا — ثُمَّ السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ.",
        arabicChild = "اللَّهُمَّ اغْفِرْ لِحَيِّنَا وَمَيِّتِنَا، وَشَاهِدِنَا وَغَائِبِنَا، وَصَغِيرِنَا وَكَبِيرِنَا — ثُمَّ السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ."
    )
)

@Composable
fun JanaizCompanionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    var activeStep by remember { mutableIntStateOf(0) } // 0..3
    var personType by remember { mutableIntStateOf(0) } // 0=Male, 1=Female, 2=Child
    var expandedGuideIdx by remember { mutableIntStateOf(-1) }
    var lovedOnes by remember { mutableStateOf(JanaizStore.load(context)) }
    var showAddDialog by remember { mutableStateOf(false) }

    val targetSweep by animateFloatAsState(
        targetValue = ((activeStep + 1) / 4f) * 360f,
        animationSpec = tween(420),
        label = "takbeer_arc"
    )
    val step = takbeerSteps[activeStep]
    val duaText = when (personType) {
        1 -> step.arabicFemale
        2 -> step.arabicChild
        else -> step.arabicMale
    }

    val guides = listOf(
        Triple(
            L10n.pick(lang, "آداب زيارة القبور والدعاء", "Grave Visiting Etiquette"),
            L10n.pick(lang, "الزيارة للاتعاظ وتذكر الآخرة والدعاء لأهلها.", "Visit to reflect on the Hereafter and pray for them."),
            L10n.pick(
                lang,
                "١. إلقاء السلام الوارد: السلام عليكم أهل الديار من المؤمنين.\n٢. استقبال القبلة عند الدعاء دون التمسح بالقبر.\n٣. تجنّب الجلوس فوق القبور أو المشي بينها بالنعال.\n٤. الإكثار من الاستغفار وطلب الرحمة والثبات للمتوفين.",
                "1. Greet the inhabitants peacefully.\n2. Face the Qiblah while praying for mercy.\n3. Avoid sitting or stepping directly on graves.\n4. Reflect softly and pray for forgiveness and ease."
            )
        ),
        Triple(
            L10n.pick(lang, "ملخص التغسيل والتكفين", "Washing & Shrouding Overview"),
            L10n.pick(lang, "إكرام الميت وحفظ ستره وإتمام حقه برفق.", "Honoring the deceased with modesty and gentleness."),
            L10n.pick(
                lang,
                "١. ستر العورة والرفق الشديد أثناء التغسيل.\n٢. البداءة بمواضع الوضوء ثم الغسل وتراً (٣ أو ٥ أو ٧ مرات).\n٣. التطيب بالمسك أو الكافور في الغسلة الأخيرة.\n٤. التكفين في أثواب بيضاء طاهرة (٣ للرجل و٥ للمرأة) وإغلاقها بلطف.",
                "1. Preserve complete modesty and handle gently.\n2. Perform Wudu sites first, then wash an odd number of times.\n3. Apply gentle scent in the final rinse.\n4. Shroud neatly in clean white cloth and prepare for prayer."
            )
        ),
        Triple(
            L10n.pick(lang, "آداب التعزية والمواساة", "Condolence Etiquette"),
            L10n.pick(lang, "تصبير أهل الميت وكلمة حقّ حانية.", "Comforting the grieving family with warmth."),
            L10n.pick(
                lang,
                "١. قول: «إنا لله وإنا إليه راجعون، أعظم الله أجركم وأحسن عزاءكم وغفر لميتكم».\n٢. المبادرة بإعداد طعام لأهل الميت.\n٣. تخفيف طول الجلوس وترك الإلحاح بالأسئلة.\n٤. الاستمرار في الدعاء والصدقة الجارية عن المتوفى.",
                "1. Offer brief prophetic words of comfort.\n2. Support the family with meals and practical help.\n3. Keep visits considerate and calm.\n4. Remember the deceased in ongoing charity and dua."
            )
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "رفيق الجنائز وزيارة القبور", "Jana'iz & Grave Guide"),
            subtitle = L10n.pick(lang, "عدّاد التكبيرات الأربع التفاعلي وآداب الإكرام والدعاء", "Interactive 4-Takbeer guide, etiquette & Dua list"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    activeStep = (activeStep + 1) % 4
                                }
                                .testTag("janaiz_takbeer_ring"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 11.dp.toPx()
                                val inset = stroke / 2f
                                drawArc(
                                    color = colors.goldAccent.copy(alpha = 0.16f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(EmeraldPrimary, GoldPrimary, GoldBright, EmeraldPrimary)),
                                    startAngle = -90f,
                                    sweepAngle = targetSweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${activeStep + 1} / 4",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.goldAccent
                                )
                                Text(
                                    text = L10n.pick(lang, "اضغط للتكبيرة التالية", "Tap next Takbeer"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple(0, "رجل", "Male"),
                                Triple(1, "امرأة", "Female"),
                                Triple(2, "طفل", "Child")
                            ).forEach { (idx, ar, en) ->
                                val selected = personType == idx
                                Surface(
                                    onClick = { personType = idx },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) GoldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, if (selected) GoldPrimary else Color.Transparent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("janaiz_type_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                        Text(
                                            text = L10n.pick(lang, ar, en),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.goldAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        AnimatedContent(targetState = Triple(activeStep, step, duaText), label = "takbeer_step") { (_, current, text) ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(EmeraldPrimary.copy(alpha = 0.08f))
                                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = L10n.pick(lang, current.titleAr, current.titleEn),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.emeraldAccent,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = L10n.pick(lang, current.summaryAr, current.summaryEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = text,
                                    fontFamily = AmiriQuranFontFamily,
                                    fontSize = 20.sp,
                                    lineHeight = 36.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { activeStep = 0 },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(L10n.pick(lang, "إعادة", "Reset"))
                            }
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    activeStep = (activeStep + 1) % 4
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier.weight(1.4f).heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = if (activeStep < 3) L10n.pick(lang, "التكبيرة التالية", "Next Takbeer")
                                    else L10n.pick(lang, "إتمام والبدء مجدداً", "Done & Restart"),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = L10n.pick(lang, "قائمة الدعاء لمن فقدناهم", "Dua List for Loved Ones"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF1A1405)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("janaiz_add_loved_one")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "إضافة", "Add"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (lovedOnes.isEmpty()) {
                item {
                    LiquidGlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "سجّل أسماء من رحلوا لتتذكرهم دائماً بالدعاء ومشاركة دعاء خاص باسمهم.",
                                    "Save departed loved ones here to keep remembering them and sharing personalized duas."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(lovedOnes, key = { it.id }) { person ->
                    LiquidGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(person.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (person.relation.isNotBlank()) {
                                    Text(
                                        person.relation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val shareBody = if (person.isMale) {
                                        "اللهم اغفر لـ (${person.name}) وارحمه وعافه واعف عنه وأكرم نزله ووسع مدخله واجعل قبره روضةً من رياض الجنة."
                                    } else {
                                        "اللهم اغفر لـ (${person.name}) وارحمها وعافها واعف عنها وأكرم نزلها ووسع مدخلها واجعل قبرها روضةً من رياض الجنة."
                                    }
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareBody)
                                            },
                                            L10n.pick(lang, "مشاركة الدعاء", "Share Dua")
                                        )
                                    )
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share Dua", tint = colors.goldAccent)
                            }
                            IconButton(
                                onClick = {
                                    lovedOnes = lovedOnes.filterNot { it.id == person.id }
                                    JanaizStore.save(context, lovedOnes)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = L10n.pick(lang, "الأدلة والآداب الشرعية", "Essential Fiqh Guides"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            guides.forEachIndexed { idx, (title, sub, body) ->
                item(key = "guide_$idx") {
                    val expanded = expandedGuideIdx == idx
                    LiquidGlassCard(onClick = { expandedGuideIdx = if (expanded) -1 else idx }) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = colors.emeraldAccent, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(
                                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null
                            )
                        }
                        if (expanded) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 25.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var relation by remember { mutableStateOf("") }
        var isMale by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(L10n.pick(lang, "إضافة اسم للدعاء", "Add Loved One")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(L10n.pick(lang, "الاسم", "Name")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = relation,
                        onValueChange = { relation = it },
                        label = { Text(L10n.pick(lang, "صلة القرابة (اختياري)", "Relation (optional)")) },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(true to L10n.pick(lang, "ذكر", "Male"), false to L10n.pick(lang, "أنثى", "Female")).forEach { (m, label) ->
                            val selected = isMale == m
                            Surface(
                                onClick = { isMale = m },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) EmeraldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, if (selected) EmeraldPrimary else Color.Transparent),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(label, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            lovedOnes = lovedOnes + DeceasedLovedOne(UUID.randomUUID().toString(), name.trim(), relation.trim(), isMale)
                            JanaizStore.save(context, lovedOnes)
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
// #2 — Rights & Grievances Ledger (Haqq al-'Ibad) with Privacy Veil
// ─────────────────────────────────────────────────────────────────────────────

private data class RightEntry(
    val id: String,
    val person: String,
    val category: String,
    val note: String,
    val status: Int // 0=Pending, 1=ReachedOut, 2=Cleared
)

private object RightsStore {
    private const val PREF = "noor_rights_ledger"
    fun load(ctx: Context): List<RightEntry> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("entries", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                RightEntry(
                    id = o.optString("id"),
                    person = o.optString("person"),
                    category = o.optString("category"),
                    note = o.optString("note"),
                    status = o.optInt("status", 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(ctx: Context, list: List<RightEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("person", it.person)
                put("category", it.category)
                put("note", it.note)
                put("status", it.status)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("entries", arr.toString()).apply()
    }
}

@Composable
fun RightsAndGrievancesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    var entries by remember { mutableStateOf(RightsStore.load(context)) }
    var privacyVeil by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableIntStateOf(-1) } // -1=All, 0/1/2
    var showAdd by remember { mutableStateOf(false) }

    val clearedCount = entries.count { it.status == 2 }
    val progressRatio = if (entries.isEmpty()) 0f else clearedCount.toFloat() / entries.size
    val animatedSweep by animateFloatAsState(progressRatio * 360f, tween(450), label = "rights_arc")

    val filtered = remember(entries, selectedFilter) {
        if (selectedFilter == -1) entries else entries.filter { it.status == selectedFilter }
    }

    val statusFilters = listOf(
        -1 to L10n.pick(lang, "الكل", "All"),
        0 to L10n.pick(lang, "معلّق", "Pending"),
        1 to L10n.pick(lang, "جارٍ الإصلاح", "In Progress"),
        2 to L10n.pick(lang, "أُبرئت الذمة", "Cleared")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "حقوق العباد وردّ المظالم", "Rights & Grievances Ledger"),
            subtitle = L10n.pick(lang, "دفتر خاص بالستر لإبراء الذمة والتصالح قبل فوات الأوان", "Private local ledger for clearing human rights & debts"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 8.dp.toPx()
                                val inset = stroke / 2f
                                drawArc(
                                    color = EmeraldPrimary.copy(alpha = 0.16f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = if (progressRatio >= 1f) EmeraldPrimary else GoldPrimary,
                                    startAngle = -90f,
                                    sweepAngle = animatedSweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "$clearedCount/${entries.size}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.goldAccent
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.emeraldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = L10n.pick(lang, "محفوظ على جهازك فقط", "Local Private Vault"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.emeraldAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = L10n.pick(lang, "لا يغادر هذا الدفتر هاتفك أبداً، ومزود بوضع الستر لإخفاء الأسماء.", "Never leaves your device. Toggle Privacy Veil to mask names anytime."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { privacyVeil = !privacyVeil },
                            modifier = Modifier.size(48.dp).testTag("rights_privacy_toggle")
                        ) {
                            Icon(
                                if (privacyVeil) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle Privacy Veil",
                                tint = colors.goldAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showAdd = true },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("rights_add_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(L10n.pick(lang, "إضافة حق أو مظلمة", "Add Record"), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "السلام عليكم ورحمة الله، أتمنى أن تكون بخير وعافية. إن كان بيني وبينك أي حق أو كلمة ضايقتك يوماً فأستسمحك وأسألك العفو والصفح، جزاك الله خيراً."
                                            )
                                        },
                                        L10n.pick(lang, "إرسال رسالة استسماح", "Send Reconciliation")
                                    )
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L10n.pick(lang, "استسماح", "Reach Out"))
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(statusFilters) { (code, label) ->
                        val selected = selectedFilter == code
                        Surface(
                            onClick = { selectedFilter = code },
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

            if (filtered.isEmpty()) {
                item {
                    LiquidGlassCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = L10n.pick(lang, "ذمتك صافية في هذه القائمة — نسأل الله لك السلامة.", "Nothing listed here. May Allah keep your heart clear and peaceful."),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    val statusColor = when (entry.status) {
                        2 -> EmeraldPrimary
                        1 -> GoldPrimary
                        else -> Color(0xFFE57373)
                    }
                    val statusLabel = when (entry.status) {
                        2 -> L10n.pick(lang, "أُبرئت الذمة", "Cleared")
                        1 -> L10n.pick(lang, "جارٍ الإصلاح", "In Progress")
                        else -> L10n.pick(lang, "معلّق", "Pending")
                    }
                    LiquidGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (privacyVeil) "••••••••" else entry.person,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.goldAccent
                                )
                                if (entry.note.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (privacyVeil) L10n.pick(lang, "تفاصيل مخفية بوضع الستر", "Hidden by privacy veil") else entry.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    entries = entries.filterNot { it.id == entry.id }
                                    RightsStore.save(context, entries)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = statusColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = statusLabel,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val nextStatus = (entry.status + 1) % 3
                                    entries = entries.map { if (it.id == entry.id) it.copy(status = nextStatus) else it }
                                    RightsStore.save(context, entries)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = statusColor.copy(alpha = 0.22f), contentColor = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = statusColor)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(L10n.pick(lang, "تحديث الحالة", "Advance Status"), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var person by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        val cats = listOf(
            L10n.pick(lang, "حق مالي / دين", "Financial"),
            L10n.pick(lang, "غيبة أو كلمة مؤذية", "Backbiting"),
            L10n.pick(lang, "خصومة أو قطيعة", "Conflict"),
            L10n.pick(lang, "أمانة أو وعد", "Promise / Trust")
        )
        var selectedCat by remember { mutableStateOf(cats.first()) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(L10n.pick(lang, "إضافة سجل خاص لإبراء الذمة", "New Private Record")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = person,
                        onValueChange = { person = it },
                        label = { Text(L10n.pick(lang, "الشخص أو الرمز", "Person / Initials")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(L10n.pick(lang, "خطتك للتحلل أو الدعاء له", "Plan to clear or make Dua")) }
                    )
                    cats.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { c ->
                                val active = selectedCat == c
                                Surface(
                                    onClick = { selectedCat = c },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) GoldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                        Text(c, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (person.isNotBlank()) {
                            entries = listOf(RightEntry(UUID.randomUUID().toString(), person.trim(), selectedCat, note.trim(), 0)) + entries
                            RightsStore.save(context, entries)
                            showAdd = false
                        }
                    }
                ) { Text(L10n.pick(lang, "حفظ", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text(L10n.pick(lang, "إلغاء", "Cancel")) }
            }
        )
    }
}
