package com.example.ui.screens.companions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.catalog.SurahCatalog
import com.example.domain.model.QuranReciter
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
import com.example.viewmodel.EcosystemViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// #3 — Mutashabihat Radar (Audio/Verbal Similar Ayahs + Blind Choice Quiz)
// ─────────────────────────────────────────────────────────────────────────────

private data class MutashabihatPair(
    val id: String,
    val themeAr: String,
    val themeEn: String,
    val firstSurah: Int,
    val firstAyah: Int,
    val firstSurahAr: String,
    val firstPrefix: String,
    val firstDiff: String,
    val firstSuffix: String,
    val secondSurah: Int,
    val secondAyah: Int,
    val secondSurahAr: String,
    val secondPrefix: String,
    val secondDiff: String,
    val secondSuffix: String,
    val anchorRuleAr: String,
    val anchorRuleEn: String
)

private val curatedMutashabihatPairs = listOf(
    MutashabihatPair(
        id = "m1",
        themeAr = "ختم آيات الإيمان والعلم",
        themeEn = "Al-Baqarah vs Aal-Imran",
        firstSurah = 2, firstAyah = 62, firstSurahAr = "البقرة",
        firstPrefix = "فَلَهُمْ أَجْرُهُمْ عِندَ رَبِّهِمْ وَلَا خَوْفٌ عَلَيْهِمْ وَلَا هُمْ",
        firstDiff = "يَحْزَنُونَ",
        firstSuffix = "",
        secondSurah = 3, secondAyah = 170, secondSurahAr = "آل عمران",
        secondPrefix = "يَسْتَبْشِرُونَ بِالَّذِينَ لَمْ يَلْحَقُوا بِهِم مِّنْ خَلْفِهِمْ أَلَّا خَوْفٌ عَلَيْهِمْ وَلَا هُمْ",
        secondDiff = "يَحْزَنُونَ",
        secondSuffix = "",
        anchorRuleAr = "الفرق في مطلع الآية: في البقرة «وَلَا خَوْفٌ»، وفي آل عمران «أَلَّا خَوْفٌ».",
        anchorRuleEn = "Notice the opener: Al-Baqarah uses 'Wa la khawf', Aal-Imran uses 'Alla khawf'."
    ),
    MutashabihatPair(
        id = "m2",
        themeAr = "دخول القرية",
        themeEn = "Entering the town",
        firstSurah = 2, firstAyah = 58, firstSurahAr = "البقرة",
        firstPrefix = "وَادْخُلُوا الْبَابَ سُجَّدًا وَقُولُوا حِطَّةٌ",
        firstDiff = "نَّغْفِرْ لَكُمْ",
        firstSuffix = "خَطَايَاكُمْ",
        secondSurah = 7, secondAyah = 161, secondSurahAr = "الأعراف",
        secondPrefix = "وَقُولُوا حِطَّةٌ وَادْخُلُوا الْبَابَ سُجَّدًا",
        secondDiff = "نَّغْفِرْ لَكُمْ",
        secondSuffix = "خَطِيئَاتِكُمْ",
        anchorRuleAr = "قاعدة الضبط: في البقرة «ادخلوا الباب» أولاً ثم «خطاياكم»، وفي الأعراف «قولوا حطة» أولاً ثم «خطيئاتكم».",
        anchorRuleEn = "In Al-Baqarah: enter first, then 'khatayakum'. In Al-A'raf: say 'hittah' first, then 'khati'atikum'."
    ),
    MutashabihatPair(
        id = "m3",
        themeAr = "النهي عن الإفساد والشرك",
        themeEn = "Rizqi / Ta'budu endings",
        firstSurah = 2, firstAyah = 21, firstSurahAr = "البقرة",
        firstPrefix = "يَا أَيُّهَا النَّاسُ اعْبُدُوا رَبَّكُمُ الَّذِي خَلَقَكُمْ وَالَّذِينَ مِن قَبْلِكُمْ لَعَلَّكُمْ",
        firstDiff = "تَتَّقُونَ",
        firstSuffix = "",
        secondSurah = 2, secondAyah = 22, secondSurahAr = "البقرة",
        secondPrefix = "فَلَا تَجْعَلُوا لِلَّهِ أَندَادًا وَأَنتُمْ",
        secondDiff = "تَعْلَمُونَ",
        secondSuffix = "",
        anchorRuleAr = "التدرج بالمعنى: خُلِقتم لتَتَّقوا، وبعد بيان النعم فلا تجعلوا أنداداً وأنتم تَعلمون.",
        anchorRuleEn = "Order by meaning: created to gain Taqwa, then warned against rivals while knowing."
    ),
    MutashabihatPair(
        id = "m4",
        themeAr = "السبق في الخلق والعبادة",
        themeEn = "Ikhlas vs Kafirun",
        firstSurah = 109, firstAyah = 3, firstSurahAr = "الكافرون",
        firstPrefix = "وَلَا أَنتُمْ عَابِدُونَ مَا",
        firstDiff = "أَعْبُدُ",
        firstSuffix = "",
        secondSurah = 109, secondAyah = 4, secondSurahAr = "الكافرون",
        secondPrefix = "وَلَا أَنَا عَابِدٌ مَّا",
        secondDiff = "عَبَدتُّمْ",
        secondSuffix = "",
        anchorRuleAr = "قاعدة الكافرون: الآية ٣ و٥ نفس اللفظ تماماً «وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ»، وبينهما «وَلَا أَنَا عَابِدٌ مَّا عَبَدتُّمْ».",
        anchorRuleEn = "In Al-Kafirun, verses 3 & 5 are identical, framing verse 4."
    ),
    MutashabihatPair(
        id = "m5",
        themeAr = "الوصية بالعدل والقسط",
        themeEn = "An-Nisa vs Al-Ma'idah",
        firstSurah = 4, firstAyah = 135, firstSurahAr = "النساء",
        firstPrefix = "كُونُوا قَوَّامِينَ",
        firstDiff = "بِالْقِسْطِ شُهَدَاءَ لِلَّهِ",
        firstSuffix = "",
        secondSurah = 5, secondAyah = 8, secondSurahAr = "المائدة",
        secondPrefix = "كُونُوا قَوَّامِينَ",
        secondDiff = "لِلَّهِ شُهَدَاءَ بِالْقِسْطِ",
        secondSuffix = "",
        anchorRuleAr = "قاعدة حرف (ل): سورة النساء فيها «بالقسط» أولاً (قاف القسط)، وسورة المائدة فيها «لله» أولاً.",
        anchorRuleEn = "An-Nisa puts 'bil-qist' first; Al-Ma'idah puts 'lillahi' first."
    ),
    MutashabihatPair(
        id = "m6",
        themeAr = "تقديم النهي عن القتل والرزق",
        themeEn = "Al-An'am vs Al-Isra",
        firstSurah = 6, firstAyah = 151, firstSurahAr = "الأنعام",
        firstPrefix = "وَلَا تَقْتُلُوا أَوْلَادَكُم مِّنْ إِمْلَاقٍ",
        firstDiff = "نَّحْنُ نَرْزُقُكُمْ وَإِيَّاهُمْ",
        firstSuffix = "",
        secondSurah = 17, secondAyah = 31, secondSurahAr = "الإسراء",
        secondPrefix = "وَلَا تَقْتُلُوا أَوْلَادَكُمْ خَشْيَةَ إِمْلَاقٍ",
        secondDiff = "نَّحْنُ نَرْزُقُهُمْ وَإِيَّاكُمْ",
        secondSuffix = "",
        anchorRuleAr = "في الأنعام الفقر واقع الآن (مِن إملاق) فبدأ بكم «نرزقكم»، وفي الإسراء الفقر خوف مستقبلي (خشية) فبدأ بهم «نرزقهم».",
        anchorRuleEn = "Al-An'am addresses present poverty (starts with you); Al-Isra addresses fear of future poverty (starts with them)."
    ),
    MutashabihatPair(
        id = "m7",
        themeAr = "تبارك الذي بيده الملك",
        themeEn = "Al-Mulk vs Al-Baqarah",
        firstSurah = 67, firstAyah = 2, firstSurahAr = "الملك",
        firstPrefix = "الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ",
        firstDiff = "لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا",
        firstSuffix = "",
        secondSurah = 11, secondAyah = 7, secondSurahAr = "هود",
        secondPrefix = "وَكَانَ عَرْشُهُ عَلَى الْمَاءِ",
        secondDiff = "لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا",
        secondSuffix = "",
        anchorRuleAr = "الختم في الملك «وَهُوَ الْعَزِيزُ الْغَفُورُ»، أما في هود فالموضع متبوع بقوله «وَلَئِن قُلْتَ إِنَّكُم مَّبْعُوثُونَ».",
        anchorRuleEn = "Al-Mulk closes with 'Al-Aziz Al-Ghafur'; Hud follows with 'And if you say you will be resurrected'."
    ),
    MutashabihatPair(
        id = "m8",
        themeAr = "ختم سورة الحشر والصف",
        themeEn = "Sabbih vs Sabbaha",
        firstSurah = 59, firstAyah = 1, firstSurahAr = "الحشر",
        firstPrefix = "سَبَّحَ لِلَّهِ مَا فِي السَّمَاوَاتِ",
        firstDiff = "وَمَا فِي الْأَرْضِ",
        firstSuffix = "وَهُوَ الْعَزِيزُ الْحَكِيمُ",
        secondSurah = 62, secondAyah = 1, secondSurahAr = "الجمعة",
        secondPrefix = "يُسَبِّحُ لِلَّهِ مَا فِي السَّمَاوَاتِ",
        secondDiff = "وَمَا فِي الْأَرْضِ",
        secondSuffix = "الْمَلِكِ الْقُدُّوسِ",
        anchorRuleAr = "الحديد والحشر والصف بالماضي «سَبَّحَ»، والجمعة والتغابن بالمضارع «يُسَبِّحُ».",
        anchorRuleEn = "Al-Hadid, Al-Hashr & As-Saff use past tense 'Sabbaha'; Al-Jumu'ah & At-Taghabun use present 'Yusabbihu'."
    )
)

@Composable
fun MutashabihatRadarScreen(
    onOpenSurah: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current
    val prefs = remember { context.getSharedPreferences("noor_mutashabihat_prefs", Context.MODE_PRIVATE) }

    var masteredIds by remember {
        mutableStateOf(prefs.getStringSet("mastered", emptySet())?.toSet() ?: emptySet())
    }
    var search by remember { mutableStateOf("") }
    var quizMode by remember { mutableStateOf(false) }
    var quizIdx by remember { mutableIntStateOf(0) }
    var quizScore by remember { mutableIntStateOf(0) }
    var quizAnswered by remember { mutableStateOf<Int?>(null) }
    var quizPickSecond by remember { mutableStateOf(false) }
    var quizDone by remember { mutableStateOf(false) }

    fun toggleMastered(id: String) {
        val next = masteredIds.toMutableSet()
        if (!next.add(id)) next.remove(id)
        masteredIds = next
        prefs.edit().putStringSet("mastered", next).apply()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val filtered = remember(search) {
        val q = search.trim()
        if (q.isEmpty()) curatedMutashabihatPairs
        else curatedMutashabihatPairs.filter {
            it.themeAr.contains(q) || it.firstSurahAr.contains(q) ||
                it.secondSurahAr.contains(q) || it.firstDiff.contains(q) || it.secondDiff.contains(q)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        colors.goldAccent.copy(alpha = 0.05f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NoorScreenHeader(
                title = L10n.pick(lang, "رادار المتشابهات", "Mutashabihat Radar"),
                subtitle = L10n.pick(
                    lang,
                    "كشف الفروق الدقيقة وضوابط الحفظ الذهبية",
                    "Spot subtle ayah differences & memory anchors"
                ),
                onBack = onBack,
                trailing = {
                    Surface(
                        color = colors.goldAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                quizMode = !quizMode
                                quizIdx = 0; quizScore = 0; quizAnswered = null; quizDone = false
                                quizPickSecond = Random.nextBoolean()
                            }
                            .testTag("mutashabihat_toggle_quiz")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                if (quizMode) Icons.Rounded.Radar else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (quizMode) L10n.pick(lang, "الدليل", "Radar") else L10n.pick(lang, "اختبرني", "Quiz"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.goldAccent
                            )
                        }
                    }
                }
            )

            // Mastery Progress Summary Bar
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                goldBorder = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Radar, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "أتقنت ${masteredIds.size} من ${curatedMutashabihatPairs.size} متشابهات رئيسية",
                                "Mastered ${masteredIds.size} / ${curatedMutashabihatPairs.size} key pairs"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = {
                                if (curatedMutashabihatPairs.isEmpty()) 0f
                                else masteredIds.size.toFloat() / curatedMutashabihatPairs.size
                            },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = EmeraldPrimary,
                            trackColor = EmeraldPrimary.copy(alpha = 0.15f)
                        )
                    }
                }
            }

            if (quizMode) {
                // Interactive Blind-Choice Mutashabihat Quiz
                val pair = curatedMutashabihatPairs.getOrNull(quizIdx)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (quizDone || pair == null) {
                        item {
                            LiquidGlassCard(strong = true, goldBorder = true) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = L10n.pick(lang, "انتهى اختبار المتشابهات!", "Radar Quiz Complete!"),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$quizScore / ${curatedMutashabihatPairs.size}",
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldPrimary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = {
                                                quizIdx = 0; quizScore = 0; quizAnswered = null; quizDone = false
                                                quizPickSecond = Random.nextBoolean()
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(L10n.pick(lang, "إعادة", "Retry"))
                                        }
                                        OutlinedButton(
                                            onClick = { quizMode = false },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(L10n.pick(lang, "عرض الدليل", "View Pairs"))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val correctSurah = if (quizPickSecond) pair.secondSurah else pair.firstSurah
                        val quote = if (quizPickSecond) {
                            "${pair.secondPrefix} ${pair.secondDiff} ${pair.secondSuffix}".trim()
                        } else {
                            "${pair.firstPrefix} ${pair.firstDiff} ${pair.firstSuffix}".trim()
                        }
                        item {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "السؤال ${quizIdx + 1} من ${curatedMutashabihatPairs.size}",
                                    "Question ${quizIdx + 1} of ${curatedMutashabihatPairs.size}"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.goldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        item {
                            LiquidGlassCard(strong = true, goldBorder = true) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = L10n.pick(lang, "في أي سورة يرد هذا اللفظ؟", "Which Surah contains this exact wording?"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = quote,
                                        fontFamily = AmiriQuranFontFamily,
                                        fontSize = 24.sp,
                                        lineHeight = 40.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        val optList = listOf(
                            pair.firstSurah to "${pair.firstSurahAr} (${pair.firstAyah})",
                            pair.secondSurah to "${pair.secondSurahAr} (${pair.secondAyah})"
                        ).distinctBy { it.second }
                        items(optList) { (num, label) ->
                            val isSelected = quizAnswered == num
                            val isCorrect = num == correctSurah
                            val borderColor = when {
                                quizAnswered == null -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                isCorrect -> EmeraldPrimary
                                isSelected -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    quizAnswered != null && isCorrect -> EmeraldPrimary.copy(alpha = 0.16f)
                                    quizAnswered != null && isSelected -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(1.5.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .clickable(enabled = quizAnswered == null) {
                                        quizAnswered = num
                                        if (num == correctSurah) {
                                            quizScore++
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } else {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = L10n.pick(lang, "سورة $label", "Surah $label"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (quizAnswered != null && isCorrect) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                                    } else if (quizAnswered != null && isSelected) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        if (quizAnswered != null) {
                            item {
                                LiquidGlassCard(goldBorder = true) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.TipsAndUpdates, contentDescription = null, tint = colors.goldAccent)
                                        Text(
                                            text = L10n.pick(lang, pair.anchorRuleAr, pair.anchorRuleEn),
                                            style = MaterialTheme.typography.bodyMedium,
                                            lineHeight = 22.sp
                                        )
                                    }
                                }
                            }
                            item {
                                Button(
                                    onClick = {
                                        if (quizIdx + 1 >= curatedMutashabihatPairs.size) {
                                            quizDone = true
                                        } else {
                                            quizIdx++
                                            quizAnswered = null
                                            quizPickSecond = Random.nextBoolean()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                ) {
                                    Text(
                                        text = if (quizIdx + 1 >= curatedMutashabihatPairs.size)
                                            L10n.pick(lang, "عرض النتيجة", "See Result")
                                        else L10n.pick(lang, "السؤال التالي", "Next Question"),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            } else {
                // Search & Pair List
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(L10n.pick(lang, "ابحث بالسورة أو الكلمة...", "Search surah or word...")) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { pair ->
                        val isMastered = pair.id in masteredIds
                        LiquidGlassCard(
                            goldBorder = isMastered,
                            strong = false
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = L10n.pick(lang, pair.themeAr, pair.themeEn),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.goldAccent
                                    )
                                    Surface(
                                        color = if (isMastered) EmeraldPrimary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .clickable { toggleMastered(pair.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = if (isMastered) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (isMastered) L10n.pick(lang, "مُتقَن", "Mastered") else L10n.pick(lang, "حفظته", "Mark"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isMastered) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                MutashabihatVerseRow(
                                    surahLabel = "${pair.firstSurahAr} : ${pair.firstAyah}",
                                    prefix = pair.firstPrefix,
                                    diff = pair.firstDiff,
                                    suffix = pair.firstSuffix,
                                    accentColor = EmeraldPrimary,
                                    onOpen = { onOpenSurah(pair.firstSurah) }
                                )

                                MutashabihatVerseRow(
                                    surahLabel = "${pair.secondSurahAr} : ${pair.secondAyah}",
                                    prefix = pair.secondPrefix,
                                    diff = pair.secondDiff,
                                    suffix = pair.secondSuffix,
                                    accentColor = GoldPrimary,
                                    onOpen = { onOpenSurah(pair.secondSurah) }
                                )

                                Surface(
                                    color = colors.goldAccent.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            Icons.Rounded.TipsAndUpdates,
                                            contentDescription = null,
                                            tint = colors.goldAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = L10n.pick(lang, pair.anchorRuleAr, pair.anchorRuleEn),
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MutashabihatVerseRow(
    surahLabel: String,
    prefix: String,
    diff: String,
    suffix: String,
    accentColor: Color,
    onOpen: () -> Unit
) {
    Surface(
        color = accentColor.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سورة $surahLabel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
            }
            Text(
                text = buildAnnotatedString {
                    if (prefix.isNotEmpty()) append("$prefix ")
                    withStyle(
                        SpanStyle(
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            background = accentColor.copy(alpha = 0.16f)
                        )
                    ) {
                        append(diff)
                    }
                    if (suffix.isNotEmpty()) append(" $suffix")
                },
                fontFamily = AmiriQuranFontFamily,
                fontSize = 20.sp,
                lineHeight = 34.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #4 — Huffaz Random Start Challenge (5-Question Exam + Persisted History)
// ─────────────────────────────────────────────────────────────────────────────

private data class ExamQuestion(
    val surahNumber: Int,
    val surahNameAr: String,
    val ayahNumber: Int,
    val openingHint: String,
    val expectedRemainder: String,
    val fullText: String
)

private data class ExamHistoryEntry(
    val date: String,
    val score: Int,
    val count: Int,
    val surahLabel: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HuffazRandomChallengeScreen(
    viewModel: EcosystemViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current
    val prefs = remember { context.getSharedPreferences("noor_huffaz_challenge_prefs", Context.MODE_PRIVATE) }

    val availablePool = remember {
        listOf(1, 18, 36, 55, 67, 78, 87, 91, 93, 94, 97, 102, 103, 108, 109, 110, 112, 113, 114)
    }

    var selectedSurahs by remember {
        mutableStateOf(
            runCatching {
                val arr = JSONArray(prefs.getString("selected_surahs", "[1,67,112,113,114]") ?: "[1,67,112,113,114]")
                (0 until arr.length()).map { arr.getInt(it) }.toSet().ifEmpty { setOf(1, 112, 113, 114) }
            }.getOrDefault(setOf(1, 112, 113, 114))
        )
    }

    var history by remember {
        mutableStateOf(
            runCatching {
                val arr = JSONArray(prefs.getString("history", "[]") ?: "[]")
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ExamHistoryEntry(o.optString("date"), o.optInt("score"), o.optInt("count"), o.optString("surahs"))
                }
            }.getOrDefault(emptyList())
        )
    }

    val liveVerses by viewModel.hifzVerses.collectAsStateWithLifecycle()
    val liveLoading by viewModel.hifzVersesLoading.collectAsStateWithLifecycle()

    var questions by remember { mutableStateOf(emptyList<ExamQuestion>()) }
    var currentQ by remember { mutableIntStateOf(0) }
    var answerText by remember { mutableStateOf("") }
    var qScores by remember { mutableStateOf(emptyList<Int>()) }
    var showAnswer by remember { mutableStateOf(false) }
    var isExamActive by remember { mutableStateOf(false) }
    var isExamFinished by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf("") }

    fun saveSurahs(next: Set<Int>) {
        selectedSurahs = next
        val arr = JSONArray()
        next.forEach { arr.put(it) }
        prefs.edit().putString("selected_surahs", arr.toString()).apply()
    }

    fun recordHistory(avg: Int, count: Int) {
        val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date())
        val surahSummary = selectedSurahs.take(3).joinToString("، ") { SurahCatalog.findSurah(it).nameAr } +
            if (selectedSurahs.size > 3) "..." else ""
        val nextList = (listOf(ExamHistoryEntry(dateStr, avg, count, surahSummary)) + history).take(12)
        history = nextList
        val arr = JSONArray()
        nextList.forEach {
            arr.put(
                JSONObject()
                    .put("date", it.date)
                    .put("score", it.score)
                    .put("count", it.count)
                    .put("surahs", it.surahLabel)
            )
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    fun buildExamFromPool() {
        val pool = mutableListOf<ExamQuestion>()
        selectedSurahs.forEach { sNum ->
            val meta = SurahCatalog.findSurah(sNum)
            val bundled = SurahCatalog.getBundledSurahVerses(sNum, QuranReciter.ALAFASY).orEmpty()
            val usable = if (bundled.isNotEmpty()) bundled else if (liveVerses.firstOrNull()?.surahNumber == sNum) liveVerses else emptyList()
            usable.forEach { v ->
                val ws = hifzWords(v.textUthmani)
                if (ws.size >= 3) {
                    val hintCount = if (ws.size <= 4) 1 else 2
                    pool.add(
                        ExamQuestion(
                            surahNumber = sNum,
                            surahNameAr = meta.nameAr,
                            ayahNumber = v.numberInSurah,
                            openingHint = ws.take(hintCount).joinToString(" "),
                            expectedRemainder = ws.drop(hintCount).joinToString(" "),
                            fullText = v.textUthmani
                        )
                    )
                }
            }
        }
        val picked = pool.shuffled().take(5)
        if (picked.isNotEmpty()) {
            questions = picked
            currentQ = 0; answerText = ""; qScores = emptyList(); showAnswer = false
            isExamActive = true; isExamFinished = false
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            // Trigger fetch for first selected surah so next tap has verses
            selectedSurahs.firstOrNull()?.let { viewModel.loadHifzSurah(it) }
            voiceStatus = L10n.pick(lang, "جارٍ تحميل آيات السورة المختارة...", "Loading selected surah verses...")
        }
    }

    // SpeechRecognizer setup
    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(recognizer) {
        onDispose { recognizer?.destroy() }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            voiceStatus = L10n.pick(lang, "يلزم إذن الميكروفون للتسميع الصوتي.", "Mic permission needed for voice exam.")
        }
    }

    fun startVoice() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        val rec = recognizer ?: run {
            voiceStatus = L10n.pick(lang, "التعرف الصوتي غير متوفر على هذا الجهاز، يمكنك الكتابة.", "Speech not available, use typing.")
            return
        }
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true; voiceStatus = L10n.pick(lang, "استمع الآن...", "Listening...") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false; voiceStatus = L10n.pick(lang, "حاول مرة أخرى أو اكتب الإكمال.", "Try again or type.") }
            override fun onResults(results: Bundle?) {
                isListening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) answerText = text
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) answerText = text
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        rec.startListening(intent)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NoorScreenHeader(
                title = L10n.pick(lang, "تحدي الحفّاظ العشوائي", "Huffaz Random Challenge"),
                subtitle = L10n.pick(lang, "اختبار ٥ بدايات عشوائية بالصوت أو الكتابة", "5-question random start voice/text exam"),
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!isExamActive) {
                    // Surah Picker & Launch Card
                    item {
                        LiquidGlassCard(strong = true, goldBorder = true) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = L10n.pick(lang, "اختر السور المحفوظة للاختبار (${selectedSurahs.size}):", "Select memorized surahs (${selectedSurahs.size}):"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.goldAccent
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    availablePool.forEach { num ->
                                        val meta = SurahCatalog.findSurah(num)
                                        val sel = num in selectedSurahs
                                        FilterChip(
                                            selected = sel,
                                            onClick = {
                                                val next = selectedSurahs.toMutableSet()
                                                if (sel && next.size > 1) next.remove(num) else next.add(num)
                                                saveSurahs(next)
                                            },
                                            label = { Text(L10n.pick(lang, meta.nameAr, meta.nameEn)) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                if (voiceStatus.isNotBlank()) {
                                    Text(
                                        text = voiceStatus,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.goldAccent
                                    )
                                }
                                if (liveLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                                Button(
                                    onClick = { buildExamFromPool() },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("huffaz_start_exam_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        L10n.pick(lang, "ابدأ امتحان ٥ أسئلة الآن", "Start 5-Question Exam"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (history.isNotEmpty()) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = L10n.pick(lang, "سجل الاختبارات السابقة", "Past Exam Scores"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        items(history) { entry ->
                            LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.surahLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text(entry.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        color = (if (entry.score >= 80) EmeraldPrimary else GoldPrimary).copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "${entry.score}/100",
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (entry.score >= 80) EmeraldPrimary else GoldPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (isExamFinished) {
                    val avg = if (qScores.isEmpty()) 0 else qScores.sum() / qScores.size
                    item {
                        LiquidGlassCard(strong = true, goldBorder = true) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(56.dp))
                                Text(
                                    text = L10n.pick(lang, "نتيجة تحدي الحفّاظ", "Huffaz Challenge Score"),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$avg / 100",
                                    style = MaterialTheme.typography.displayMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (avg >= 80) EmeraldPrimary else GoldPrimary
                                )
                                Text(
                                    text = when {
                                        avg >= 90 -> L10n.pick(lang, "ما شاء الله! حفظ راسخ وإتقان مميز.", "MashaAllah! Rock-solid mastery.")
                                        avg >= 70 -> L10n.pick(lang, "جيد جداً! راجع المواضع التي نقصت فيها.", "Very good! Review missed words.")
                                        else -> L10n.pick(lang, "بداية مباركة، كرر الاستماع والإملاء وستتقن.", "Blessed effort — repeat & you will master it.")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { buildExamFromPool() },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(L10n.pick(lang, "تحدٍّ جديد", "New Challenge"))
                                    }
                                    OutlinedButton(
                                        onClick = { isExamActive = false; isExamFinished = false },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(L10n.pick(lang, "تغيير السور", "Change Surahs"))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val q = questions.getOrNull(currentQ)
                    if (q != null) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = L10n.pick(lang, "السؤال ${currentQ + 1} / ${questions.size}", "Q ${currentQ + 1} / ${questions.size}"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.goldAccent
                                )
                                Text(
                                    text = L10n.pick(lang, "سورة ${q.surahNameAr} · آية ${q.ayahNumber}", "${q.surahNameAr} : ${q.ayahNumber}"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        item {
                            LinearProgressIndicator(
                                progress = { (currentQ + 1).toFloat() / questions.size },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = colors.goldAccent,
                                trackColor = colors.goldAccent.copy(alpha = 0.16f)
                            )
                        }
                        item {
                            LiquidGlassCard(strong = true, goldBorder = true) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = L10n.pick(lang, "أكمل الآية من قول الله تعالى:", "Continue the verse from:"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${q.openingHint} ...",
                                        fontFamily = AmiriQuranFontFamily,
                                        fontSize = 28.sp,
                                        lineHeight = 46.sp,
                                        textAlign = TextAlign.Center,
                                        color = colors.goldAccent
                                    )
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = answerText,
                                onValueChange = { answerText = it },
                                label = { Text(L10n.pick(lang, "إكمالك غيباً (صوتاً أو كتابة)", "Your continuation (voice or text)")) },
                                minLines = 3,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { if (isListening) recognizer?.stopListening() else startVoice() },
                                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isListening) MaterialTheme.colorScheme.error else GoldPrimary
                                    )
                                ) {
                                    Icon(
                                        if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isListening) L10n.pick(lang, "إيقاف", "Stop") else L10n.pick(lang, "تسميع بالصوت", "Speak"))
                                }
                                Button(
                                    onClick = {
                                        val s = hifzScoreWords(hifzWords(q.expectedRemainder), hifzWords(answerText))
                                        qScores = qScores + s
                                        showAnswer = true
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    enabled = !showAnswer,
                                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(L10n.pick(lang, "تصحيح", "Grade"))
                                }
                            }
                        }
                        if (voiceStatus.isNotBlank()) {
                            item {
                                Text(voiceStatus, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (showAnswer) {
                            val lastScore = qScores.lastOrNull() ?: 0
                            item {
                                LiquidGlassCard(goldBorder = true) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = L10n.pick(lang, "درجة هذا السؤال", "Question Score"),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "$lastScore / 100",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (lastScore >= 80) EmeraldPrimary else GoldPrimary
                                            )
                                        }
                                        Text(
                                            text = q.fullText,
                                            fontFamily = AmiriQuranFontFamily,
                                            fontSize = 22.sp,
                                            lineHeight = 38.sp
                                        )
                                    }
                                }
                            }
                            item {
                                Button(
                                    onClick = {
                                        if (currentQ + 1 >= questions.size) {
                                            val avg = if (qScores.isEmpty()) 0 else qScores.sum() / qScores.size
                                            recordHistory(avg, questions.size)
                                            isExamFinished = true
                                        } else {
                                            currentQ++; answerText = ""; showAnswer = false; voiceStatus = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                ) {
                                    Text(
                                        text = if (currentQ + 1 >= questions.size)
                                            L10n.pick(lang, "إنهاء وعرض النتيجة", "Finish & See Score")
                                        else L10n.pick(lang, "السؤال التالي", "Next Question"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
