package com.example.ui.screens.companions

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.catalog.AudioLibraryCatalog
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
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// 5. Recitation Sanctuary Mixer ("خلاط التلاوة والسكينة + نوم تدريجي")
// Real synthesized ambient PCM soundscapes (Zero bundled MP3s!) played gently
// under ANY of the 22 reciters + smooth fade-out sleep timer.
// ─────────────────────────────────────────────────────────────────────────────

private enum class AmbientScene(val labelAr: String, val labelEn: String, val icon: ImageVector) {
    NONE("بدون خلفية", "Off", Icons.Rounded.GraphicEq),
    RAIN("مطر خفيف", "Soft Rain", Icons.Rounded.WaterDrop),
    OCEAN("أمواج هادئة", "Ocean Waves", Icons.Rounded.Waves),
    BREEZE("نسيم ليل", "Night Breeze", Icons.Rounded.Air),
    WARM_NOISE("دفء وسكون", "Warm Quiet", Icons.Rounded.LocalFireDepartment)
}

private class AmbientAudioSynthesizer {
    private var track: AudioTrack? = null
    private var currentScene: AmbientScene = AmbientScene.NONE
    @Volatile
    private var volume: Float = 0.35f

    fun setVolume(vol: Float) {
        volume = vol.coerceIn(0f, 1f)
        runCatching { track?.setVolume(volume) }
    }

    fun start(scene: AmbientScene, vol: Float) {
        if (scene == currentScene && track != null) {
            setVolume(vol)
            return
        }
        stop()
        if (scene == AmbientScene.NONE) return
        currentScene = scene
        volume = vol.coerceIn(0f, 1f)

        val sampleRate = 22050
        val seconds = 3
        val numSamples = sampleRate * seconds
        val pcm = ShortArray(numSamples)
        val rng = Random(42)
        var last = 0f
        var last2 = 0f

        for (i in 0 until numSamples) {
            val white = rng.nextFloat() * 2f - 1f
            val t = i.toFloat() / sampleRate
            val sample = when (scene) {
                AmbientScene.RAIN -> {
                    // Filtered pink-ish rain shimmer
                    last = 0.86f * last + 0.14f * white
                    last2 = 0.55f * last2 + 0.45f * white
                    (last * 0.55f + last2 * 0.25f) * 0.55f
                }
                AmbientScene.OCEAN -> {
                    // Slow sinusoidal swell over soft brown noise
                    last = 0.96f * last + 0.04f * white
                    val waveEnv = 0.45f + 0.55f * (0.5f + 0.5f * sin(2.0 * PI * t / seconds.toDouble()).toFloat())
                    last * waveEnv * 1.9f
                }
                AmbientScene.BREEZE -> {
                    // Gentle airy sweep
                    last = 0.93f * last + 0.07f * white
                    val swell = 0.6f + 0.4f * sin(2.0 * PI * t / 3.0).toFloat()
                    last * swell * 1.25f
                }
                AmbientScene.WARM_NOISE -> {
                    // Deep cozy brown noise
                    last = 0.975f * last + 0.025f * white
                    last * 2.2f
                }
                AmbientScene.NONE -> 0f
            }
            pcm[i] = (sample.coerceIn(-0.9f, 0.9f) * Short.MAX_VALUE).toInt().toShort()
        }

        val byteSize = pcm.size * 2
        runCatching {
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            audioTrack.write(pcm, 0, pcm.size)
            audioTrack.setLoopPoints(0, pcm.size, -1)
            audioTrack.setVolume(volume)
            audioTrack.play()
            track = audioTrack
        }
    }

    fun stop() {
        currentScene = AmbientScene.NONE
        runCatching {
            track?.pause()
            track?.flush()
            track?.release()
        }
        track = null
    }
}

@Composable
fun RecitationSanctuaryMixerScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val synthesizer = remember { AmbientAudioSynthesizer() }
    var selectedScene by remember { mutableStateOf(AmbientScene.NONE) }
    var ambientVol by remember { mutableFloatStateOf(0.35f) }
    var selectedReciter by remember(prefs.quranReciter) { mutableStateOf(prefs.quranReciter) }
    var selectedSurah by remember { mutableIntStateOf(67) } // Al-Mulk ideal for night listening
    var sleepMinutes by remember { mutableIntStateOf(0) } // 0 = off
    var sleepRemainingSec by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose { synthesizer.stop() }
    }

    // Smooth fade-out sleep timer
    LaunchedEffect(sleepRemainingSec > 0) {
        if (sleepRemainingSec <= 0) return@LaunchedEffect
        while (sleepRemainingSec > 0) {
            delay(1000L)
            sleepRemainingSec -= 1
            if (sleepRemainingSec in 1..120) {
                val fade = sleepRemainingSec / 120f
                synthesizer.setVolume(ambientVol * fade)
            }
            if (sleepRemainingSec == 0) {
                selectedScene = AmbientScene.NONE
                synthesizer.stop()
                if (audioState.isPlaying) viewModel.pauseAudioPlayback()
            }
        }
    }

    val calmSurahs = listOf(1, 18, 36, 55, 56, 67, 78, 87, 93, 94, 112, 113, 114)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("sanctuary_mixer_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "خلاط التلاوة والسكينة", "Recitation Sanctuary Mixer"),
            subtitle = L10n.pick(lang, "أصوات طبيعة هادئة تحت صوت القارئ + نوم تدريجي", "Layered calm soundscapes + smooth fade sleep timer"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ambient Soundscapes Picker
            item {
                LiquidGlassCard(strong = true, goldBorder = selectedScene != AmbientScene.NONE) {
                    Text(
                        L10n.pick(lang, "خلفية السكينة الصوتية (تعمل دون إنترنت)", "Offline Ambient Soundscape"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AmbientScene.entries) { scene ->
                            val active = scene == selectedScene
                            Surface(
                                onClick = {
                                    selectedScene = scene
                                    synthesizer.start(scene, ambientVol)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) EmeraldPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (active) EmeraldPrimary else Color.Transparent),
                                modifier = Modifier.heightIn(min = 60.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(scene.icon, null, tint = if (active) EmeraldPrimary else colors.goldAccent, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.height(4.dp))
                                    Text(L10n.pick(lang, scene.labelAr, scene.labelEn), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(L10n.pick(lang, "مستوى صوت الطبيعة", "Ambient Volume"), style = MaterialTheme.typography.labelMedium)
                        Text("${(ambientVol * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    }
                    Slider(
                        value = ambientVol,
                        onValueChange = {
                            ambientVol = it
                            synthesizer.setVolume(it)
                        },
                        colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                    )
                }
            }

            // Reciter + Surah Quick Player (All 22 Reciters!)
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        L10n.pick(lang, "اختر القارئ (${QuranReciter.entries.size} قارئاً)", "Choose Reciter (${QuranReciter.entries.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(QuranReciter.entries, key = { it.id }) { rec ->
                            val active = rec == selectedReciter
                            Surface(
                                onClick = { selectedReciter = rec },
                                shape = CircleShape,
                                color = if (active) GoldPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, if (active) GoldPrimary else Color.Transparent),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(L10n.pick(lang, rec.nameAr, rec.nameEn), style = MaterialTheme.typography.labelMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(L10n.pick(lang, "سورة هادئة للاستماع:", "Calming Surah:"), style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(calmSurahs) { sNum ->
                            val sm = SurahCatalog.findSurah(sNum)
                            val active = sNum == selectedSurah
                            Surface(
                                onClick = { selectedSurah = sNum },
                                shape = CircleShape,
                                color = if (active) EmeraldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, if (active) EmeraldPrimary else Color.Transparent),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(sm.nameAr, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val tracks = AudioLibraryCatalog.surahTracksForReciter(selectedReciter)
                                val target = tracks.firstOrNull { it.surahNumber == selectedSurah } ?: tracks.first()
                                viewModel.playAudioTrack(target, tracks)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF1A1405))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                L10n.pick(lang, "تشغيل التلاوة", "Play Recitation"),
                                color = Color(0xFF1A1405),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (audioState.isPlaying) {
                            OutlinedButton(
                                onClick = { viewModel.pauseAudioPlayback() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Pause, "Pause")
                            }
                        }
                    }
                }
            }

            // Smooth Fade-Out Sleep Timer
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Bedtime, null, tint = colors.goldAccent)
                        Text(
                            L10n.pick(lang, "مؤقّت النوم التدريجي (خفوت آخر دقيقتين)", "Smooth Fade-Out Sleep Timer"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (sleepRemainingSec > 0) {
                        val m = sleepRemainingSec / 60
                        val s = sleepRemainingSec % 60
                        Text(
                            L10n.pick(lang, "متبقي: %02d:%02d — سيخفت الصوت تلقائياً حتى السكون".format(m, s), "Remaining: %02d:%02d — smooth fade-out".format(m, s)),
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0, 5, 15, 30, 45, 60)) { mins ->
                            val active = sleepMinutes == mins && (mins == 0 || sleepRemainingSec > 0)
                            Surface(
                                onClick = {
                                    sleepMinutes = mins
                                    sleepRemainingSec = mins * 60
                                    if (mins == 0) synthesizer.setVolume(ambientVol)
                                },
                                shape = CircleShape,
                                color = if (active) GoldPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, if (active) GoldPrimary else Color.Transparent),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(if (mins == 0) L10n.pick(lang, "إيقاف", "Off") else "${mins} د", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 6. Gharib al-Quran Decoder & Action Card ("مُفكِّك غريب القرآن وبطاقة العمل بالآية")
// Authentic offline rare-word meanings, context, related cross-links, and one
// concrete daily action per entry persisted locally.
// ─────────────────────────────────────────────────────────────────────────────

private data class GharibEntry(
    val id: String,
    val word: String,
    val surahNum: Int,
    val surahName: String,
    val ayahNum: Int,
    val meaningAr: String,
    val rootAndNoteAr: String,
    val actionAr: String
)

private val gharibEntries = listOf(
    GharibEntry("samad", "الصَّمَدُ", 112, "الإخلاص", 2, "السيد الذي كمل في سؤدده وتصمد إليه الخلائق في كل حوائجها دون أن يحتاج إلى أحد.", "الجذر (ص م د) — تقرّب بالدعاء إليه وحده عند كل شدة.", "اطلب حاجتك اليوم من الله أولاً قبل أن تشكو لأحد."),
    GharibEntry("ghasiq", "غَاسِقٍ إِذَا وَقَبَ", 113, "الفلق", 3, "الليل إذا أقبل ودخل بظلامه الشديد حين تكثر الوساوس والمخاوف.", "الجذر (غ س ق / و ق ب) — سبب النور في أذكار المساء.", "اقرأ المعوذتين مع أذكار المساء بنية التحصين الواعي."),
    GharibEntry("naffathat", "النَّفَّاثَاتِ فِي الْعُقَدِ", 113, "الفلق", 4, "السواحر اللواتي ينفخن في العُقد بالرقى المحرّمة والأذى.", "الجذر (ن ف ث) — التحصّن بالقرآن يبطل كيد السحر والحسد.", "لا تترك المعوذات ثلاثاً صباحاً ومساءً وعند النوم."),
    GharibEntry("abtar", "الأَبْتَرُ", 108, "الكوثر", 3, "المقطوع ذكرُه وأثره الذي لا يبقى له خير ولا عقب يُذكَر به.", "الجذر (ب ت ر) — أُنزلت تسلية للنبي ﷺ حين عيّره خصمه.", "اترك أثراً صالحاً باقياً اليوم (علم، صدقة، أو كلمة طيبة)."),
    GharibEntry("shaniak", "شَانِئَكَ", 108, "الكوثر", 3, "مُبغضك وعدوّك الذي يحمل عليك العداوة والحسد.", "الجذر (ش ن أ) — العزة بتوفيق الله لا برضا الناس.", "لا تنشغل بأذى منتقديك، واجعل ردّك مزيداً من الإتقان."),
    GharibEntry("khannas", "الْخَنَّاسِ", 114, "الناس", 4, "الشيطان الذي يختفي ويتراجع كلما ذكر العبد ربّه ويوسوس عند الغفلة.", "الجذر (خ ن س) — علاجه الوحيد هو اليقظة بالذكر.", "إذا خطرت لك وسوسة اليوم اقطعها فوراً بالاستعاذة والذكر."),
    GharibEntry("ilaf", "إِيلَافِ", 106, "قريش", 1, "تآلف قريش وأُنسهم برحلتي الشتاء والصيف وما منّ الله به عليهم من أمن ورزق.", "الجذر (أ ل ف) — تذكير بنعمة الأمان اليومي المعتاد.", "اشكر الله اليوم على نعمة «عادية» لم تعد تنتبه إليها."),
    GharibEntry("sijjil", "سِجِّيلٍ", 105, "الفيل", 4, "طين متحجّر مطبوخ شديد الصلابة أُلقي على أصحاب الفيل.", "الجذر (س ج ل) — يُظهر قدرة الله المطلقة أمام الغرور البشري.", "تواضع وتذكّر أن القوة الحقيقية لله وحده."),
    GharibEntry("masad", "مَسَدٍ", 111, "المسد", 5, "حبل مفتول خشن من ليف النخل أو الشوك.", "الجذر (م س د) — تحذير من استخدام المال أو اللسان في الأذى.", "أمسك لسانك اليوم عن أي إيذاء أو سخرية."),
    GharibEntry("hutamah", "الْحُطَمَةُ", 104, "الهمزة", 4, "اسم من أسماء النار لأنها تحطم كل ما يُلقى فيها.", "الجذر (ح ط م) — تحذير خاص للهمّاز اللمّاز ومجمّع المال بحرص.", "أخرج اليوم صدقة تُطهّر بها قلبك من التعلّق بالمال."),
    GharibEntry("dabha", "ضَبْحًا", 100, "العاديات", 1, "صوت أنفاس الخيل المسرعة حين تعدو بقوة في سبيل الله.", "الجذر (ض ب ح) — قسمٌ يوقظ القلب على شدة كنود الإنسان للنعم.", "تأمل نعم الله حولك ولا تجعل الشكوى عادتك اليوم."),
    GharibEntry("muriat", "فَالْمُورِيَاتِ قَدْحًا", 100, "العاديات", 2, "الخيل التي تُخرج الشرر بصكّ حوافرها للصخور من شدة سرعتها.", "الجذر (و ر ي) — صورة قرآنية بليغة توقظ الهمّة.", "أنجز اليوم مهمة خيرٍ مؤجَّلة بهمة وعزيمة."),
    GharibEntry("qariah", "الْقَارِعَةُ", 101, "القارعة", 1, "الساعة العظيمة التي تقرع القلوب والأسماع بشدة هولها.", "الجذر (ق ر ع) — تُرشدنا لاستثمار الميزان بالعمل الصالح.", "زن اليوم قراراتك بسؤال: هل يثقل هذا ميزاني؟"),
    GharibEntry("awjasa", "كَفُوًا أَحَدٌ", 112, "الإخلاص", 4, "مثيلٌ ونظيرٌ ومساوٍ — ليس لله شبيه ولا مثيل سبحانه.", "الجذر (ك ف أ) — تمام التوحيد وتفريغ القلب للرب وحده.", "ردّد سورة الإخلاص بتدبّر اليوم واستحضر كمال الله.")
)

@Composable
fun GharibQuranDecoderScreen(
    onOpenSurah: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    val sp = remember { context.getSharedPreferences("noor_gharib_actions", Context.MODE_PRIVATE) }

    var search by remember { mutableStateOf("") }
    var completedIds by remember {
        mutableStateOf(sp.getStringSet("done", emptySet()).orEmpty())
    }

    val filtered = remember(search) {
        val q = search.trim()
        if (q.isEmpty()) gharibEntries
        else gharibEntries.filter {
            it.word.contains(q) || it.meaningAr.contains(q) || it.surahName.contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("gharib_quran_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مُفكِّك غريب القرآن والتدبّر", "Gharib al-Quran Decoder"),
            subtitle = L10n.pick(lang, "معاني الكلمات النادرة + الجذر + خطوة عملية لكل آية", "Rare meanings · roots · practical daily action"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    placeholder = { Text(L10n.pick(lang, "ابحث عن كلمة أو سورة…", "Search word or surah…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                LiquidGlassCard(contentPadding = PaddingValues(12.dp), goldBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = colors.goldAccent)
                            Text(L10n.pick(lang, "خطوات التدبّر المطبَّقة", "Actions Applied"), fontWeight = FontWeight.Bold)
                        }
                        Text("${completedIds.size} / ${gharibEntries.size}", color = EmeraldPrimary, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            items(filtered, key = { it.id }) { entry ->
                val done = completedIds.contains(entry.id)
                LiquidGlassCard(contentPadding = PaddingValues(14.dp), goldBorder = done) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.word,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 26.sp,
                                color = colors.goldAccent
                            )
                            Text(
                                text = "سورة ${entry.surahName} · آية ${entry.ayahNum}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedButton(
                            onClick = { onOpenSurah(entry.surahNum) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.MenuBook, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(L10n.pick(lang, "المصحف", "Open"))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(entry.meaningAr, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(entry.rootAndNoteAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (done) EmeraldPrimary.copy(alpha = 0.16f) else GoldPrimary.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = done,
                                onCheckedChange = { checked ->
                                    val next = if (checked) completedIds + entry.id else completedIds - entry.id
                                    completedIds = next
                                    sp.edit().putStringSet("done", next).apply()
                                },
                                colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
                            )
                            Text(
                                text = "${L10n.pick(lang, "العمل بالآية: ", "Action: ")}${entry.actionAr}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (done) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
