package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors

object NoorTourPreferences {
    private const val PREFS_NAME = "noor_welcome_tour_prefs"
    private const val KEY_COMPLETED = "welcome_tour_completed_v1"

    fun hasCompletedTour(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_COMPLETED, false)

    fun markCompleted(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPLETED, true)
            .apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPLETED, false)
            .apply()
    }
}

private data class WelcomeTourSlide(
    val badgeAr: String,
    val badgeEn: String,
    val titleAr: String,
    val titleEn: String,
    val bodyAr: String,
    val bodyEn: String,
    val highlightsAr: List<String>,
    val highlightsEn: List<String>,
    val icon: ImageVector,
    val accentColor: Color
)

private val welcomeTourSlides = listOf(
    WelcomeTourSlide(
        badgeAr = "١ / ٦ · مرحباً بك في نُور",
        badgeEn = "1 / 6 · Welcome to NOOR",
        titleAr = "رفيقك الإسلامي المتكامل في كل يوم",
        titleEn = "Your Complete Daily Islamic Companion",
        bodyAr = "يجمع تطبيق نور أكثر من ٦٥ قسماً أصيلاً للقرآن الكريم، الصحيحين، الأذان والقبلة، التجويد الذكي، والمسابقات الكبرى في تجربة واحدة فخمة.",
        bodyEn = "NOOR unifies 65+ authentic tools for the Holy Quran, Sahihain Hadith, Precision Adhan & Qibla, Tajweed Voice Coach, and Grand Competitions.",
        highlightsAr = listOf("يعمل بسلاسة بالعربية والإنجليزية", "خصوصية كاملة وحفظ سحابي آمن", "تصميم هادئ ومريح للعين"),
        highlightsEn = listOf("Full Arabic & English support", "Complete privacy & secure cloud sync", "Calm, eye-friendly luxury interface"),
        icon = Icons.Rounded.AutoAwesome,
        accentColor = GoldPrimary
    ),
    WelcomeTourSlide(
        badgeAr = "٢ / ٦ · الصلاة والأذان والقبلة",
        badgeEn = "2 / 6 · Prayer, Adhan & Qibla",
        titleAr = "مواقيت دقيقة وأذان كامل في الخلفية",
        titleEn = "Precision Prayer Times & Full Background Adhan",
        bodyAr = "اختر مؤذنك المفضل لكل صلاة، فعّل التنبيه قبل الأذان، وتابع القبلة الدقيقة والبوصلة الكونية والمساجد القريبة أينما كنت.",
        bodyEn = "Pick your preferred Muadhin per prayer, enable pre-prayer alerts, and find Qibla and nearby mosques wherever you travel.",
        highlightsAr = listOf("أذان كامل يعمل حتى مع إغلاق الشاشة", "شريط صلاة مستمر وودجت للشاشة الرئيسية", "تحديد الموقع التلقائي الدقيق"),
        highlightsEn = listOf("Full Adhan plays even when screen is locked", "Persistent prayer bar & Home Screen widget", "Automatic high-accuracy city sync"),
        icon = Icons.Rounded.Mosque,
        accentColor = EmeraldPrimary
    ),
    WelcomeTourSlide(
        badgeAr = "٣ / ٦ · المصحف وأحكام التجويد",
        badgeEn = "3 / 6 · Mushaf & Tajweed Coach",
        titleAr = "تلاوة بمصحف المدينة وتحليل تجويدي فوري",
        titleEn = "Madinah Mushaf & Live Tajweed Analysis",
        bodyAr = "اقرأ بمصحف المدينة النبوية، استمع لكبار القراء، وتدرّب على التسميع الذكي الذي يقيس وضوح الصوت ويكشف أخطاء التجويد بدقة.",
        bodyEn = "Read the authentic Madinah Mushaf, listen to renowned reciters, and practice smart recitation with voice clarity and Tajweed feedback.",
        highlightsAr = listOf("مصحف المدينة + تفسير + إعراب ومتشابهات", "تحليل فوري لأخطاء التجويد والمخارج", "تتبع الختمة اليومية والبطاقات الذكية"),
        highlightsEn = listOf("Madinah Mushaf, Tafsir & Mutashabihat", "Real-time Tajweed & Makharij diagnostics", "Daily Khatm & SM-2 Hifz flashcards"),
        icon = Icons.Rounded.MenuBook,
        accentColor = GoldBright
    ),
    WelcomeTourSlide(
        badgeAr = "٤ / ٦ · صحيح البخاري ومسلم",
        badgeEn = "4 / 6 · Sahih al-Bukhari & Muslim",
        titleAr = "تحفيظ الصحيحين بالصوت البشري والجدول اليومي",
        titleEn = "Sahihain Memorization with Human Audio & Daily Plan",
        bodyAr = "احفظ أحاديث الصحيحين مع استماع بشري واضح، وحدّد جدولك اليومي للحفظ والمراجعة، ثم اختبر إتقانك باختبارات الحفاظ المتقنين.",
        bodyEn = "Memorize Sahih al-Bukhari & Muslim with clear human narration, custom daily schedules, and strict mastery exams for memorizers.",
        highlightsAr = listOf("استماع بشري واضح بدون أخطاء نطق آلي", "جدول حفظ ومراجعة وتنبيه يومي تلقائي", "اختبارات متقدمة للراوي والمُخرِّج والمتن"),
        highlightsEn = listOf("Clear human audio without robotic misreading", "Automated daily study & review schedule", "Mastery exams on texts, narrators & sources"),
        icon = Icons.Rounded.School,
        accentColor = Color(0xFF38BDF8)
    ),
    WelcomeTourSlide(
        badgeAr = "٥ / ٦ · المسابقات الكبرى والشهادات",
        badgeEn = "5 / 6 · Grand Competitions & Certificates",
        titleAr = "نافس في البطولات واستخرج شهادتك الفخمة",
        titleEn = "Compete in Championships & Share Royal Certificates",
        bodyAr = "شارك في بطولات الصحيحين والقرآن والتجويد والفقه بنظام النجاح والرسوب ولوحة الشرف، ثم احفظ شهادتك الرسمية كصورة عالية الدقة وشاركها!",
        bodyEn = "Enter rigorous pass/fail championships in Sahihain, Quran, Tajweed & Fiqh, climb the Honor Roll, and export print-grade certificates.",
        highlightsAr = listOf("أكثر من ١٥٨ سؤالاً علمياً بترتيب خيارات عشوائي", "جوائز ومراتب فائزين وإدارة رسمية مباشرة", "شهادات فخمة باسمك جاهزة للنشر على واتساب"),
        highlightsEn = listOf("158+ scholarly questions with auto-shuffled choices", "Ranked prizes & official Honor Roll", "Luxury personalized PNG certificates ready to share"),
        icon = Icons.Rounded.EmojiEvents,
        accentColor = GoldPrimary
    ),
    WelcomeTourSlide(
        badgeAr = "٦ / ٦ · منبّهات السنن ومشاركة الخير",
        badgeEn = "6 / 6 · Sunnah Reminders & Sadaqah Jariyah",
        titleAr = "لا تفوّت سُنّةً وشارك الأجر مع أحبّتك",
        titleEn = "Never Miss a Sunnah & Share the Reward",
        bodyAr = "فعّل منبّهات سورة الكهف الجمعة، صيام الاثنين والخميس والأيام البيض، الضحى والوتر، وشارك بطاقة نور مع أهلك بنية «الدال على الخير كفاعله».",
        bodyEn = "Enable smart alerts for Friday Al-Kahf, Mon/Thu & White Days fasting, Duha & Witr, and invite loved ones with ready-made share cards.",
        highlightsAr = listOf("تفعيل جميع منبّهات السنن بضغطة واحدة", "حساب تلقائي لموعد الأيام البيض (١٣–١٥ هجري)", "بطاقة دعوة جاهزة ورابط تحميل مباشر"),
        highlightsEn = listOf("One-tap activation for all 6 Sunnah reminders", "Auto-calculated Hijri White Days (13–15)", "Ready-made invite posters & direct download link"),
        icon = Icons.Rounded.NotificationsActive,
        accentColor = EmeraldPrimary
    )
)

/**
 * Full-screen interactive animated Welcome Tour shown on first launch (and replayable anytime from the Guide).
 */
@Composable
fun NoorWelcomeTourOverlay(
    visible: Boolean,
    onFinish: () -> Unit
) {
    if (!visible) return
    val lang = LocalAppLanguage.current
    var pageIndex by remember { mutableIntStateOf(0) }
    val slide = welcomeTourSlides[pageIndex]
    val isLast = pageIndex == welcomeTourSlides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF061E17), Color(0xFF03120E), Color(0xFF020B09))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("noor_welcome_tour_overlay")
    ) {
        // Subtle geometric glowing backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(slide.accentColor.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.30f),
                    radius = size.width * 0.65f
                )
            )
            drawCircle(
                color = GoldPrimary.copy(alpha = 0.10f),
                radius = size.width * 0.36f,
                center = Offset(size.width * 0.5f, size.height * 0.30f),
                style = Stroke(width = 1.5f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: brand + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = L10n.pick(lang, "دليل نور الترحيبي ✨", "NOOR Welcome Tour ✨"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldPrimary
                )
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("welcome_tour_skip_btn")
                ) {
                    Text(
                        text = L10n.pick(lang, "تخطي", "Skip"),
                        color = Color.White.copy(alpha = 0.78f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.weight(0.6f))

            AnimatedContent(
                targetState = pageIndex,
                transitionSpec = { fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith fadeOut() },
                label = "tour_slide_anim"
            ) { idx ->
                val s = welcomeTourSlides[idx]
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(s.accentColor.copy(alpha = 0.32f), s.accentColor.copy(alpha = 0.08f))
                                )
                            )
                            .border(2.dp, s.accentColor.copy(alpha = 0.75f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = s.icon,
                            contentDescription = null,
                            tint = s.accentColor,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(s.accentColor.copy(alpha = 0.16f))
                            .border(1.dp, s.accentColor.copy(alpha = 0.48f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, s.badgeAr, s.badgeEn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = s.accentColor
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = L10n.pick(lang, s.titleAr, s.titleEn),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        lineHeight = 34.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = L10n.pick(lang, s.bodyAr, s.bodyEn),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.84f),
                        textAlign = TextAlign.Center,
                        lineHeight = 23.sp
                    )
                    Spacer(Modifier.height(18.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val bullets = if (lang == com.example.domain.model.AppLanguage.ARABIC) s.highlightsAr else s.highlightsEn
                        bullets.forEach { bullet ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("✦", color = s.accentColor, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Animated step dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                welcomeTourSlides.indices.forEach { idx ->
                    val dotWidth by animateDpAsState(
                        targetValue = if (idx == pageIndex) 28.dp else 8.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(if (idx == pageIndex) GoldPrimary else Color.White.copy(alpha = 0.28f))
                            .clickable { pageIndex = idx }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Bottom Navigation Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pageIndex > 0) {
                    OutlinedButton(
                        onClick = { pageIndex -= 1 },
                        modifier = Modifier
                            .weight(0.4f)
                            .height(52.dp)
                            .testTag("welcome_tour_prev_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(L10n.pick(lang, "السابق", "Back"), fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = {
                        if (isLast) onFinish() else pageIndex += 1
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("welcome_tour_next_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = if (isLast) L10n.pick(lang, "ابدأ رحلتك في نور ✨", "Start Your Journey ✨")
                        else L10n.pick(lang, "التالي", "Next"),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    if (!isLast) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private data class GuideItem(
    val categoryKey: String,
    val titleAr: String,
    val titleEn: String,
    val howToAr: String,
    val howToEn: String,
    val icon: ImageVector,
    val routeActionKey: String
)

private val appGuideItems = listOf(
    GuideItem(
        "worship",
        "مواقيت الصلاة والأذان في الخلفية",
        "Prayer Times & Background Adhan",
        "افتح (إعدادات الأذان) لاختيار صوت المؤذن لكل صلاة وتفعيل التنبيه قبل الأذان واستثناء البطارية ليعمل الأذان حتى مع إغلاق الهاتف.",
        "Open Adhan Settings to choose a Muadhin per prayer, set pre-prayer alerts, and allow background exact alarms.",
        Icons.Rounded.Mosque,
        "adhan"
    ),
    GuideItem(
        "worship",
        "منبّهات السنن والمواسم الذكية",
        "Smart Sunnah & Seasons Reminders",
        "فعّل تذكير سورة الكهف الجمعة، صيام الاثنين والخميس والأيام البيض (١٣–١٥ هجري)، صلاة الضحى والوتر، والصلاة على النبي ﷺ بضغطة واحدة.",
        "Enable Friday Al-Kahf, Mon/Thu & White Days fasting, Duha, Witr, and daily Salawat reminders in one tap.",
        Icons.Rounded.NotificationsActive,
        "sunnah"
    ),
    GuideItem(
        "quran",
        "المصحف الشريف والتلاوة والتجويد الذكي",
        "Madinah Mushaf & Tajweed Voice Coach",
        "افتح تبويب القرآن للتصفح بمصحف المدينة، واستخدم (مدرب التجويد الصوتي) لقياس وضوح تلاوتك واكتشاف أخطاء التجويد فور التسميع.",
        "Open Quran for the Madinah Mushaf, and use the Tajweed Voice Coach for live clarity and Tajweed feedback.",
        Icons.Rounded.GraphicEq,
        "tajweed"
    ),
    GuideItem(
        "hadith",
        "صحيح البخاري ومسلم وتحفيظ الحديث",
        "Sahih al-Bukhari & Muslim Memorization",
        "ادخل (موسوعة الحديث) للاستماع للحديث بصوت بشري واضح، وحدّد جدولك اليومي للحفظ والمراجعة ثم اختبر حفظك باختبارات الحفاظ.",
        "Open Hadith Encyclopedia to listen with human narration, set a daily Hifz schedule, and take mastery exams.",
        Icons.Rounded.School,
        "hadith"
    ),
    GuideItem(
        "compete",
        "المسابقات الكبرى ونظام النجاح والرسوب",
        "Grand Competitions & Honor Roll",
        "سجّل باسمك ورقم هاتفك وبريدك في بطولات الصحيحين والقرآن والتجويد والأحكام الشرعية، وتصدّر لوحة الشرف لتفوز بالمكافآت الرسمية.",
        "Register for ultra-hard Sahihain, Quran, Tajweed & Fiqh championships to climb the Honor Roll and win official ranks.",
        Icons.Rounded.EmojiEvents,
        "quiz"
    ),
    GuideItem(
        "compete",
        "استوديو الشهادات الرسمية القابلة للمشاركة",
        "Official Shareable Certificates Studio",
        "بعد نجاحك في مسابقة أو إتمام ختمة قرآن أو حفظ أحاديث، أصدر شهادتك الفخمة باسمك واحفظها بالمعرض أو شاركها على واتساب وإنستغرام.",
        "Export print-grade royal certificates with your name, rank, and NOOR verified seal for WhatsApp & Instagram.",
        Icons.Rounded.WorkspacePremium,
        "certificates"
    ),
    GuideItem(
        "share",
        "شارك نور وادعُ للخير (صدقة جارية)",
        "Share NOOR & Invite for Reward",
        "انسخ رسالة دعوة جاهزة أو شارك بطاقة مصوّرة فخمة أو ملف التطبيق APK مباشرة مع أهلك وأصدقائك عبر رابط القناة الرسمية.",
        "Share ready-made invite messages, luxury posters, or the direct APK with family & friends via the official channel link.",
        Icons.Rounded.Share,
        "share_invite"
    )
)

/**
 * Dedicated in-app Interactive Guide ("كيف تستخدم نور") accessible from Home & Settings.
 */
@Composable
fun NoorAppGuideScreen(
    onBack: () -> Unit,
    onReplayWelcomeTour: () -> Unit,
    onOpenAction: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    var selectedCategory by remember { mutableStateOf("all") }

    val categories = listOf(
        "all" to L10n.pick(lang, "الكل", "All"),
        "worship" to L10n.pick(lang, "الصلاة والسنن", "Worship & Sunnah"),
        "quran" to L10n.pick(lang, "القرآن والتجويد", "Quran & Tajweed"),
        "hadith" to L10n.pick(lang, "الصحيحان", "Sahihain"),
        "compete" to L10n.pick(lang, "المسابقات والشهادات", "Contests & Certs"),
        "share" to L10n.pick(lang, "مشاركة الخير", "Share")
    )

    val filtered = remember(selectedCategory) {
        if (selectedCategory == "all") appGuideItems else appGuideItems.filter { it.categoryKey == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("noor_app_guide_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "كيف تستخدم نور ✨", "How to Use NOOR ✨"),
            subtitle = L10n.pick(
                lang,
                "دليلك التفاعلي السريع لاستكشاف جميع أقسام وميزات تطبيق نور",
                "Your quick interactive guide to every feature inside NOOR"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Replay Animated Welcome Tour Banner
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.20f))
                                .border(1.dp, GoldPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "الجولة الترحيبية المتحركة (٦ خطوات)", "Animated Welcome Tour (6 Steps)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldPrimary
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "شاهد الشرح السريع لكل أقسام التطبيق في ٣٠ ثانية",
                                    "Watch the interactive 30-second tour of NOOR's highlights"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onReplayWelcomeTour,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("guide_replay_tour_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "تشغيل الجولة الترحيبية الآن", "Launch Welcome Tour Now"), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Category Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories, key = { it.first }) { (key, label) ->
                        LiquidGlassChip(
                            label = label,
                            selected = selectedCategory == key,
                            onClick = { selectedCategory = key }
                        )
                    }
                }
            }

            // Feature Cards with Direct Launch CTA
            items(filtered, key = { it.routeActionKey }) { item ->
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(noorColors.goldAccent.copy(alpha = 0.16f))
                                .border(1.dp, noorColors.goldAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, item.titleAr, item.titleEn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = L10n.pick(lang, item.howToAr, item.howToEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onOpenAction(item.routeActionKey) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("guide_try_${item.routeActionKey}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, "افتح وجرّب القسم الآن ←", "Open & Try Now →"),
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                    }
                }
            }
        }
    }
}
