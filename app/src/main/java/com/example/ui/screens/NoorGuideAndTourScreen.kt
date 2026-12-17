package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.rotate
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
import com.example.domain.model.AppLanguage
import com.example.security.NoorEncryptedPrefs
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors

object NoorTourPreferences {
    private const val PREFS_NAME = "noor_welcome_tour_prefs"
    private const val KEY_COMPLETED = "welcome_tour_completed_v2"

    fun hasCompletedTour(context: Context): Boolean =
        NoorEncryptedPrefs.open(context, PREFS_NAME).getBoolean(KEY_COMPLETED, false)

    fun markCompleted(context: Context) {
        NoorEncryptedPrefs.open(context, PREFS_NAME).putBoolean(KEY_COMPLETED, true)
    }

    fun reset(context: Context) {
        NoorEncryptedPrefs.open(context, PREFS_NAME).putBoolean(KEY_COMPLETED, false)
    }
}

private data class WelcomeTourSlide(
    val badgeAr: String,
    val badgeEn: String,
    val titleAr: String,
    val titleEn: String,
    val bodyAr: String,
    val bodyEn: String,
    val stepByStepAr: List<String>,
    val stepByStepEn: List<String>,
    val proTipAr: String,
    val proTipEn: String,
    val tryActionKey: String,
    val tryLabelAr: String,
    val tryLabelEn: String,
    val icon: ImageVector,
    val accentColor: Color
)

private val welcomeTourSlides = listOf(
    WelcomeTourSlide(
        badgeAr = "١ / ٨ · مرحباً بك في نُور",
        badgeEn = "1 / 8 · Welcome to NOOR",
        titleAr = "دليلك الشامل للرئيسية والزجاج التفاعلي",
        titleEn = "Your Complete Guide to Home & Liquid Glass",
        bodyAr = "تطبيق نُور يجمع أكثر من ٦٥ أداة إسلامية أصيلة بواجهة زجاجية ثلاثية الأبعاد تستجيب لحركة إصبعك وتواكب وقتك الإيماني لحظة بلحظة.",
        bodyEn = "NOOR unites 65+ authentic Islamic tools in a tactile 3D Liquid Glass interface that adapts to your sacred time of day.",
        stepByStepAr = listOf(
            "١) في أعلى الشاشة، اضغط على «بطاقة الصلاة القادمة» للدخول فوراً لشاشة المواقيت والقوس الفلكي.",
            "٢) اسحب إصبعك أفقياً على شريط التبويب السفلي العائم (iOS 27 Dock) للتنقل السلس بين الأقسام.",
            "٣) في بطاقة «اللحظة الإيمانية المباشرة»، اضغط زر (+1 ذكر) لتسجيل الذكر المناسب لوقتك مباشرة في المسبحة."
        ),
        stepByStepEn = listOf(
            "1) Tap the top Hero Next Prayer Card anytime to jump straight to Prayer Times & the celestial sky arc.",
            "2) Glide your finger horizontally across the bottom floating iOS 27 Glass Dock to switch tabs fluidly.",
            "3) On the Live Sacred Moment card, tap (+1 Dhikr) to log the contextual dhikr straight into your daily count."
        ),
        proTipAr = "جرّب الضغط على أطراف أي بطاقة زجاجية لتلاحظ ميلانها ثلاثي الأبعاد مع موجة ضوء ذهبية تنطلق من مكان إصبعك!",
        proTipEn = "Press near the edges of any Liquid Glass card to feel the 3D directional tilt and gold crystal ripple from your fingertip!",
        tryActionKey = "home",
        tryLabelAr = "معاينة الرئيسية الآن",
        tryLabelEn = "Explore Home Now",
        icon = Icons.Rounded.AutoAwesome,
        accentColor = GoldPrimary
    ),
    WelcomeTourSlide(
        badgeAr = "٢ / ٨ · الصلاة، القوس الفلكي والأذان",
        badgeEn = "2 / 8 · Prayers, Sky Arc & Smart Adhan",
        titleAr = "قوس الشمس والقمر التفاعلي وإيقاف الأذان بالزر",
        titleEn = "Interactive Sky Scrubber & Instant Volume-Stop Adhan",
        bodyAr = "مواقيت دقيقة مع قوس سماوي حي، وأذان كامل يعمل حتى مع إغلاق الشاشة ويمكنك إسكاته فوراً بأزرار الهاتف الجانبية.",
        bodyEn = "Accurate prayer times with an interactive celestial horizon arc and full background Adhan silenced anytime via hardware keys.",
        stepByStepAr = listOf(
            "١) افتح «المواقيت» واسحب إصبعك أفقياً فوق قوس الشمس/القمر لمعاينة وقت الضحى ومنتصف الليل والثلث الأخير بدقة.",
            "٢) ادخل «تخصيص صوت الأذان» لاختيار مؤذن مستقل لكل صلاة وضبط التنبيه المسبق واستثناء البطارية.",
            "٣) عند صدور الأذان، اضغط أي زر للصوت (+ أو -) أو زر التشغيل لإطفاء صوت الأذان فوراً."
        ),
        stepByStepEn = listOf(
            "1) Open Prayers and scrub horizontally across the Sun/Moon horizon arc to inspect Duha, Midnight & Last Third.",
            "2) Visit Adhan Settings to assign a separate Muadhin per prayer, pre-alerts, and reliable background alarms.",
            "3) While Adhan is ringing, press Volume Up/Down or Power anytime to silence it immediately."
        ),
        proTipAr = "يمكنك الضغط على بطاقة «إعادة للوقت الحالي ↺» على القوس السماوي للعودة إلى التوقيت الحي بلمسة واحدة.",
        proTipEn = "Tap the reset chip on the Celestial Arc anytime to snap smoothly back to live current time.",
        tryActionKey = "prayers",
        tryLabelAr = "فتح المواقيت والقوس الفلكي",
        tryLabelEn = "Open Prayers & Sky Arc",
        icon = Icons.Rounded.Mosque,
        accentColor = EmeraldPrimary
    ),
    WelcomeTourSlide(
        badgeAr = "٣ / ٨ · ويدجت الشاشة الرئيسية",
        badgeEn = "3 / 8 · Home Screen Glass Widget",
        titleAr = "أضف ويدجت مواقيت الصلاة الزجاجي لشاشة هاتفك",
        titleEn = "Add the Resizable Liquid Glass Widget to Your Phone",
        bodyAr = "تابع الصلاة القادمة، العدّ التنازلي الحي، وجدول الصلوات الخمس مباشرة من شاشة الهاتف الرئيسية بتصميم زجاجي يتكيّف مع أي مقاس.",
        bodyEn = "See your next prayer, live countdown, and full daily times directly on your home screen in an adaptive glass widget.",
        stepByStepAr = listOf(
            "١) اضغط مطولاً على أي مساحة فارغة في الشاشة الرئيسية لهاتفك ثم اختر «التطبيقات المصغرة / Widgets».",
            "٢) ابحث عن «نُور — مواقيت الصلاة» واسحبه إلى المكان الذي تفضّله على الشاشة.",
            "٣) اسحب حواف الويدجت لتكبيره (٤×٢ لعرض كل الصلوات) أو تصغيره (٤×١ لشريط مدمج وأنيق)."
        ),
        stepByStepEn = listOf(
            "1) Long-press any empty space on your Android launcher and open Widgets.",
            "2) Select 'NOOR — Prayer Times' and place it onto your home screen.",
            "3) Drag its resize handles freely between compact 4x1 strip and expanded 4x2 full-day view."
        ),
        proTipAr = "يعمل الويدجت بتحديث ذكي مع أوقات الأذان وشريط الإشعار المستمر دون استهلاك يذكر للبطارية.",
        proTipEn = "The widget syncs cleanly with prayer transitions and the persistent notification bar with minimal battery draw.",
        tryActionKey = "adhan",
        tryLabelAr = "ضبط الأذان والتنبيهات",
        tryLabelEn = "Configure Adhan & Alerts",
        icon = Icons.Rounded.Widgets,
        accentColor = Color(0xFF38BDF8)
    ),
    WelcomeTourSlide(
        badgeAr = "٤ / ٨ · السنن الموقوتة ومؤشر النور",
        badgeEn = "4 / 8 · Time-Gated Sunnahs & Noor Ring",
        titleAr = "تتبع السنن بدقة الوقت ومؤشر إنجاز اليوم",
        titleEn = "Authentic Time-Gated Sunnahs & Daily Light Ring",
        bodyAr = "السنن اليومية لا تُحدد إلا بعد دخول وقتها الشرعي الفعلي، مع حلقة نورانية تجمع صلاتك، سننك، أذكارك وتسبيحك في نظرة واحدة.",
        bodyEn = "Daily Sunnahs unlock strictly when their Islamic window enters, summarized alongside prayers, adhkar, and tasbeeh in one crystal ring.",
        stepByStepAr = listOf(
            "١) سنة الفجر تفتح عند الفجر، الضحى بعد الشروق بـ ١٥ دقيقة، والرواتب والملك والوتر بعد دخول العشاء.",
            "٢) أي سنة لم يدخل وقتها تظهر برمز القفل ووقت بدايتها؛ عند فتحها اضغط لتوثيقها في سلسلتك المشفّرة.",
            "٣) بطاقة «الأمنيات والدعوات الخاصة» تحفظ أدعيتك على جهازك فقط بتشفير AES-256 القوي."
        ),
        stepByStepEn = listOf(
            "1) Fajr Sunnah unlocks at Fajr, Duha 15 mins after Sunrise, and Rawatib/Al-Mulk/Witr unlock after Isha.",
            "2) Unentered acts show a lock badge with their exact entry time; once unlocked, tap to record your daily streak.",
            "3) Your Private Wishes & Duas card stores personal prayers offline using hardware AES-256 encryption."
        ),
        proTipAr = "اضغط على أي قطعة في «مؤشر النور اليومي» لتنتقل مباشرة إلى القسم المرتبط بها وتكمل وردك.",
        proTipEn = "Tap any pillar chip inside the Daily Noor Light Ring card to jump straight to that worship section.",
        tryActionKey = "sunnah",
        tryLabelAr = "ضبط منبهات السنن",
        tryLabelEn = "Configure Sunnah Alerts",
        icon = Icons.Rounded.LockClock,
        accentColor = EmeraldBright
    ),
    WelcomeTourSlide(
        badgeAr = "٥ / ٨ · المصحف الشريف والتجويد الذكي",
        badgeEn = "5 / 8 · Madinah Mushaf & Voice Coach",
        titleAr = "٣ أوضاع للقراءة مع مدرب التجويد الصوتي",
        titleEn = "3 Reading Modes + Live Microphone Tajweed Coach",
        bodyAr = "اقرأ بمصحف المدينة النبوية، او انتقل لوضع الدراسة بالتفسير والإعراب وأسباب النزول، أو تدرب على الحفظ والتجويد بصوتك مباشرة.",
        bodyEn = "Switch seamlessly between Madinah Mushaf pages, deep Study Tafsir/Irab, and real-time voice Tajweed diagnostics.",
        stepByStepAr = listOf(
            "١) من شريط القرآن بالأعلى بدّل بين: «المصحف» (صفحات المدينة) و«الدراسة» (التفسير والكلمات) و«الحفظ».",
            "٢) استخدم «مدرب التجويد الصوتي» لقراءة الآية بالميكروفون ومعرفة وضوح المخارج ومواضع المد والغنة.",
            "٣) فعّل علامة التوقّف المرجعية والختمة اليومية ليحسب لك التطبيق وردك ومعدل الإنجاز تلقائياً."
        ),
        stepByStepEn = listOf(
            "1) Switch top modes in Quran between: 'Mushaf' (Madinah pages), 'Study' (Tafsir & words), and 'Memorize'.",
            "2) Open Tajweed Voice Coach, recite into your microphone, and get instant voice clarity & rule diagnostics.",
            "3) Save your bookmark and daily Khatm target to auto-track your progress every day."
        ),
        proTipAr = "يمكنك استخدام «البحث القرآني الشامل» للعثور على أي كلمة أو جذر قرآني في ثانية واحدة والانتقال مباشرة للآية.",
        proTipEn = "Use Global Quran Search to jump directly to any verse, root, or Asbab al-Nuzul within seconds.",
        tryActionKey = "tajweed",
        tryLabelAr = "تجربة مدرب التجويد",
        tryLabelEn = "Try Tajweed Coach",
        icon = Icons.Rounded.GraphicEq,
        accentColor = GoldBright
    ),
    WelcomeTourSlide(
        badgeAr = "٦ / ٨ · الصحيحان، المسبحة والخشوع",
        badgeEn = "6 / 8 · Sahihain, 3D Tasbeeh & Khushu",
        titleAr = "تحفيظ البخاري ومسلم ومسبحة بخامات واقعية",
        titleEn = "Human-Narrated Sahihain, Crystal Tasbeeh & Khushu Mode",
        bodyAr = "احفظ أحاديث الصحيحين بالاستماع البشري الواضح وجدول المراجعة، وسبّح بمسبحة ثلاثية الأبعاد، أو فعّل وضع الخشوع أثناء الصلاة.",
        bodyEn = "Memorize Sahih al-Bukhari & Muslim with human voice, count on 3D haptic beads, or activate Mosque Khushu Mode.",
        stepByStepAr = listOf(
            "١) افتح «موسوعة الحديث» للاستماع بالصوت البشري، وتحديد عدد الأحاديث اليومي مع تنبيه المراجعة.",
            "٢) في «المسبحة» اختر نوع السبحة (كهرمان، زمرد، أوبسيديان، لؤلؤ) واضبط الهدف (٣٣ أو ١٠٠) مع الاهتزاز.",
            "٣) فعّل «وضع الخشوع في المسجد» قبل الدخول للصلاة لتهدئة الإشعارات وعرض آيات السكينة."
        ),
        stepByStepEn = listOf(
            "1) Open Hadith Encyclopedia for clear human narration, custom daily memorization targets, and mastery tests.",
            "2) In Tasbeeh, choose bead materials (Amber, Emerald, Obsidian, Pearl) and haptic vibration goals.",
            "3) Turn on Khushu Mosque Mode before prayer for calm distraction-free serenity."
        ),
        proTipAr = "المساحات الصوتية للحديث تستخدم نطقاً بشرياً موثقاً لتفادي أخطاء النطق الآلي تماماً.",
        proTipEn = "Hadith audio tracks prioritize clear human narration to ensure authentic pronunciation.",
        tryActionKey = "hadith",
        tryLabelAr = "دخول الصحيحين والتحفيظ",
        tryLabelEn = "Open Sahihain & Hifz",
        icon = Icons.Rounded.School,
        accentColor = Color(0xFF38BDF8)
    ),
    WelcomeTourSlide(
        badgeAr = "٧ / ٨ · المؤثرات ثلاثية الأبعاد والمظهر",
        badgeEn = "7 / 8 · 3D Touch Physics & Visual Studio",
        titleAr = "تحكّم كامل بالتأثيرات الزجاجية والمظهر",
        titleEn = "Full Control Over 3D Touch Physics & Themes",
        bodyAr = "تتفاعل بطاقات التطبيق مع لمسك بميلان 3D وموجات ضوء بلورية ذهبية دون أي تشويش أثناء القراءة، ويمكنك تخصيصها بالكامل.",
        bodyEn = "Cards respond smoothly to finger touch with 3D perspective tilt and gold crystal ripples without visual clutter while reading.",
        stepByStepAr = listOf(
            "١) اضغط أيقونة اللوحة/التأثيرات في أعلى الرئيسية أو ادخل «الإعدادات» لفتح استوديو المؤثرات.",
            "٢) اختر المظهر المفضّل لديك (داكن فاخر، فاتح، أو الزمرد الملكي) وشدّة الميلان ثلاثي الأبعاد.",
            "٣) يمكنك إيقاف أو تشغيل كل تأثير بشكل مستقل حسب راحتك وتفضيل بطارية هاتفك."
        ),
        stepByStepEn = listOf(
            "1) Tap the Effects Studio icon in the Home header or visit Settings to customize visual physics.",
            "2) Switch themes (Luxury Dark, Light, Royal Emerald) and fine-tune 3D intensity scale.",
            "3) Toggle individual effects anytime to match your personal comfort."
        ),
        proTipAr = "من زر «تخصيص الرئيسية» يمكنك ترتيب البطاقات أو تفعيل الوضع المدمج البسيط بضغطة واحدة.",
        proTipEn = "Use 'Customize Home' to toggle cards or enable Compact Mode in one tap.",
        tryActionKey = "settings",
        tryLabelAr = "فتح الإعدادات والمظهر",
        tryLabelEn = "Open Appearance Settings",
        icon = Icons.Rounded.TouchApp,
        accentColor = GoldPrimary
    ),
    WelcomeTourSlide(
        badgeAr = "٨ / ٨ · المسابقات، الشهادات ونشر الخير",
        badgeEn = "8 / 8 · Grand Contests & Share NOOR",
        titleAr = "نافس في البطولات الكبرى وانشر نور كصدقة جارية",
        titleEn = "Compete for Official Certificates & Share the Reward",
        bodyAr = "شارك في بطولات القرآن والحديث والفقه، استلم شهادتك الفخمة من الإدارة، واضغط زر الدعوة لمشاركة التطبيق مع أهلك وأحبابك.",
        bodyEn = "Join scholarly championships, earn official admin-issued certificates, and share ready-made NOOR posters with loved ones.",
        stepByStepAr = listOf(
            "١) افتح «المسابقات الكبرى» وسجل بياناتك للمشاركة في اختبارات التحدي والارتقاء في لوحة الشرف.",
            "٢) تصلك الشهادات الرسمية المعتمدة مباشرةً في تبويب «شهاداتي» لحفظها كصورة ومشاركتها.",
            "٣) من «شارك نور وادعُ للخير» انسخ رسالة الدعوة أو شارك رابط القناة الرسمية بنية الصدقة الجارية."
        ),
        stepByStepEn = listOf(
            "1) Register in Grand Competitions to enter pass/fail championships across Quran, Hadith & Fiqh.",
            "2) Official winner certificates appear directly in your 'My Certificates' vault ready to export.",
            "3) Open 'Share NOOR' to copy invite posters or share the official Telegram channel link."
        ),
        proTipAr = "يمكنك إعادة مشاهدة هذا الدليل التفصيلي في أي وقت من بطاقة «كيف تستخدم نور» بالرئيسية أو من الإعدادات.",
        proTipEn = "Replay this step-by-step Master Guide anytime from 'How to Use NOOR' on Home or in Settings.",
        tryActionKey = "quiz",
        tryLabelAr = "استكشاف المسابقات الكبرى",
        tryLabelEn = "Explore Grand Contests",
        icon = Icons.Rounded.EmojiEvents,
        accentColor = GoldBright
    )
)

/**
 * Full-screen interactive 8-step Master Tutorial shown on first install (and replayable anytime from the Guide).
 * Includes expandable numbered step-by-step usage walkthroughs, Pro Tips, and instant try-it deep links.
 */
@Composable
fun NoorWelcomeTourOverlay(
    visible: Boolean,
    onFinish: () -> Unit,
    onTryFeatureRoute: ((String) -> Unit)? = null
) {
    if (!visible || welcomeTourSlides.isEmpty()) return
    val lang = LocalAppLanguage.current
    var pageIndex by remember { mutableIntStateOf(0) }
    var showStepDetails by remember { mutableStateOf(true) }
    val safeIndex = pageIndex.coerceIn(0, welcomeTourSlides.lastIndex)
    val slide = welcomeTourSlides[safeIndex]
    val isLast = safeIndex >= welcomeTourSlides.lastIndex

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
                    center = Offset(size.width * 0.5f, size.height * 0.26f),
                    radius = size.width * 0.65f
                )
            )
            drawCircle(
                color = GoldPrimary.copy(alpha = 0.11f),
                radius = size.width * 0.34f,
                center = Offset(size.width * 0.5f, size.height * 0.26f),
                style = Stroke(width = 1.5f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: brand + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = L10n.pick(lang, "التعليم التفصيلي لأول تثبيت ✨", "NOOR First-Install Master Guide ✨"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldPrimary
                )
                TextButton(
                    onClick = {
                        pageIndex = 0
                        onFinish()
                    },
                    modifier = Modifier.testTag("welcome_tour_skip_btn")
                ) {
                    Text(
                        text = L10n.pick(lang, "تخطي", "Skip"),
                        color = Color.White.copy(alpha = 0.80f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(6.dp))

                AnimatedContent(
                    targetState = safeIndex,
                    transitionSpec = { fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith fadeOut() },
                    label = "tour_slide_anim"
                ) { idx ->
                    val s = welcomeTourSlides[idx.coerceIn(0, welcomeTourSlides.lastIndex)]
                    val stepsList = if (lang == AppLanguage.ARABIC) s.stepByStepAr else s.stepByStepEn
                    val stepsArrow by animateFloatAsState(
                        targetValue = if (showStepDetails) 180f else 0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "tour_details_arrow"
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(s.accentColor.copy(alpha = 0.34f), s.accentColor.copy(alpha = 0.08f))
                                    )
                                )
                                .border(2.dp, s.accentColor.copy(alpha = 0.78f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = s.icon,
                                contentDescription = null,
                                tint = s.accentColor,
                                modifier = Modifier.size(44.dp)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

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

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = L10n.pick(lang, s.titleAr, s.titleEn),
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            lineHeight = 32.sp
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = L10n.pick(lang, s.bodyAr, s.bodyEn),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )

                        Spacer(Modifier.height(14.dp))

                        // Collapsible Step-by-Step Detailed Explanation Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showStepDetails = !showStepDetails }
                                    .padding(vertical = 2.dp)
                                    .testTag("welcome_tour_details_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "طريقة الاستخدام خطوة بخطوة (الشرح التفصيلي)",
                                        "Step-by-Step Detailed Walkthrough"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GoldBright
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(stepsArrow)
                                )
                            }

                            AnimatedVisibility(
                                visible = showStepDetails,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("welcome_tour_steps_panel"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    stepsList.forEach { step ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.Black.copy(alpha = 0.22f))
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                "✦",
                                                color = s.accentColor,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 13.sp,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = step,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White,
                                                lineHeight = 19.sp
                                            )
                                        }
                                    }

                                    // Golden Pro Tip Box
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(GoldPrimary.copy(alpha = 0.16f))
                                            .border(1.dp, GoldPrimary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lightbulb,
                                            contentDescription = null,
                                            tint = GoldBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = L10n.pick(lang, s.proTipAr, s.proTipEn),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GoldBright,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (onTryFeatureRoute != null) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    pageIndex = 0
                                    onFinish()
                                    onTryFeatureRoute(s.tryActionKey)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("welcome_tour_try_btn_${s.tryActionKey}"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = L10n.pick(lang, s.tryLabelAr, s.tryLabelEn) + " ↗",
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(10.dp))

            // Animated step dots (8 steps)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                welcomeTourSlides.indices.forEach { idx ->
                    val dotWidth by animateDpAsState(
                        targetValue = if (idx == safeIndex) 26.dp else 8.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(if (idx == safeIndex) GoldPrimary else Color.White.copy(alpha = 0.28f))
                            .clickable { pageIndex = idx.coerceIn(0, welcomeTourSlides.lastIndex) }
                            .testTag("welcome_tour_dot_$idx")
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Bottom Navigation Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (safeIndex > 0) {
                    OutlinedButton(
                        onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) },
                        modifier = Modifier
                            .weight(0.42f)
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
                        if (pageIndex >= welcomeTourSlides.lastIndex) {
                            pageIndex = 0
                            onFinish()
                        } else {
                            pageIndex = (pageIndex + 1).coerceAtMost(welcomeTourSlides.lastIndex)
                        }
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
                        else L10n.pick(lang, "التالي (${safeIndex + 1}/${welcomeTourSlides.size})", "Next (${safeIndex + 1}/${welcomeTourSlides.size})"),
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
    val detailedStepsAr: List<String>,
    val detailedStepsEn: List<String>,
    val icon: ImageVector,
    val routeActionKey: String
)

private val appGuideItems = listOf(
    GuideItem(
        "worship",
        "مواقيت الصلاة، القوس الفلكي وإطفاء الأذان",
        "Prayer Times, Sky Scrubber & Adhan Stop",
        "مواقيت دقيقة وأذان في الخلفية وقوس الشمس/القمر التفاعلي لمعاينة الضحى والثلث الأخير وإسكات الأذان بزر الصوت.",
        "Accurate prayer times, Celestial Horizon scrubber, and instant hardware volume-key Adhan silencing.",
        detailedStepsAr = listOf(
            "١. افتح شاشة المواقيت واسحب إصبعك أفقياً على قوس الشمس والقمر لمعاينة أي ساعة من اليوم.",
            "٢. ادخل إعدادات الأذان واختر صوت مؤذن خاصاً لكل صلاة واضبط التنبيه المسبق.",
            "٣. أثناء رنين الأذان اضغط زر رفع/خفض الصوت لإطفائه فوراً."
        ),
        detailedStepsEn = listOf(
            "1. Open Prayers and drag across the Sun/Moon horizon arc to preview Duha, Midnight, and Last Third.",
            "2. Open Adhan Settings to set a custom Muadhin per prayer and pre-prayer alert.",
            "3. Press Volume Up/Down anytime while Adhan plays to silence it instantly."
        ),
        Icons.Rounded.Mosque,
        "adhan"
    ),
    GuideItem(
        "widgets",
        "ويدجت مواقيت الصلاة الزجاجي للشاشة الرئيسية",
        "Resizable Home Screen Prayer Widget",
        "أضف ويدجت مواقيت الصلاة الزجاجي (٤×١ أو ٤×٢) على شاشة الهاتف لمتابعة العدّ التنازلي والصلوات بدون فتح التطبيق.",
        "Pin the adaptive 4x1 / 4x2 Liquid Glass Prayer Widget directly to your device home screen.",
        detailedStepsAr = listOf(
            "١. اضغط مطولاً على شاشة هاتفك الرئيسية واختر «التطبيقات المصغرة / Widgets».",
            "٢. اختر ويدجت «نُور — مواقيت الصلاة» وضعه في الصفحة التي تريدها.",
            "٣. اسحب الحواف للتبديل بين العرض المدمج (٤×١) أو الجدول الكامل (٤×٢)."
        ),
        detailedStepsEn = listOf(
            "1. Long-press your home screen launcher and tap Widgets.",
            "2. Drag 'NOOR — Prayer Times' onto any screen page.",
            "3. Resize the frame freely between 4x1 compact and 4x2 full daily breakdown."
        ),
        Icons.Rounded.Widgets,
        "prayers"
    ),
    GuideItem(
        "worship",
        "اللحظة الإيمانية المباشرة والسنن الموقوتة",
        "Live Sacred Moment & Time-Gated Sunnahs",
        "السنن اليومية تُفتح فقط بعد دخول وقتها الفعلي، بينما تعرض بطاقة اللحظة الإيمانية الذكر المناسب وزر (+1) للتسبيح السريع.",
        "Daily Sunnahs unlock strictly when their Islamic time arrives, paired with the Live Sacred Moment card.",
        detailedStepsAr = listOf(
            "١. سنة الفجر تفتح مع أذان الفجر، وصلاة الضحى بعد الشروق بـ ١٥ دقيقة، والرواتب والملك والوتر بعد العشاء.",
            "٢. السنن غير الداخلة وقتها تظهر مقفلة برمز الساعة وتاريخ دخول وقتها.",
            "٣. اضغط (+1 ذكر) في بطاقة اللحظة الإيمانية لتسجيل الذكر مباشرة في المسبحة."
        ),
        detailedStepsEn = listOf(
            "1. Fajr Sunnah unlocks at Fajr, Duha 15m after Sunrise, and Rawatib/Mulk/Witr after Isha.",
            "2. Locked acts show a clock badge and exact entry time until their window starts.",
            "3. Tap (+1 Dhikr) inside the Live Sacred Moment card to add to your Tasbeeh count."
        ),
        Icons.Rounded.LockClock,
        "sunnah"
    ),
    GuideItem(
        "worship",
        "مؤشر النور والإنجاز اليومي ومنبهات السنن",
        "Daily Noor Light Ring & Smart Sunnah Alerts",
        "حلقة بلورية رباعية تجمع صلاتك، سننك، أذكارك وتسبيحك مع تنبيهات سورة الكهف والخميس والأيام البيض.",
        "Four-pillar concentric light ring + 1-tap reminders for Friday Al-Kahf, Mon/Thu, and White Days.",
        detailedStepsAr = listOf(
            "١. راقب حلقات النور الأربع بالرئيسية واضغط على أي ركن للانتقال الفوري لإكماله.",
            "٢. فعّل منبّهات السنن الست من صفحة «منبّهات السنن» بضغطة واحدة.",
            "٣. يحسب التطبيق الأيام البيض (١٣–١٥ هجري) ويُذكّرك تلقائياً."
        ),
        detailedStepsEn = listOf(
            "1. Track all 4 worship rings on Home and tap any pillar pill to jump right to it.",
            "2. Activate all 6 Sunnah alerts in 1 tap from Sunnah Reminders.",
            "3. Hijri White Days (13-15) are computed automatically with timely reminders."
        ),
        Icons.Rounded.AutoGraph,
        "sunnah"
    ),
    GuideItem(
        "quran",
        "المصحف الشريف وأحكام التجويد الصوتي",
        "Madinah Mushaf & Tajweed Voice Coach",
        "اقرأ بمصحف المدينة النبوية، استكشف التفسير وأسباب النزول، وتدرّب مع مدرب التجويد الصوتي المباشر.",
        "Read the authentic Madinah Mushaf, explore Study Tafsir mode, and practice live Voice Tajweed.",
        detailedStepsAr = listOf(
            "١. في شاشة القرآن اختر وضع «المصحف» أو «الدراسة» أو «الحفظ» من الأعلى.",
            "٢. افتح «مدرب التجويد الصوتي» واضغط زر الميكروفون لقراءة الآية وفحص الوضوح.",
            "٣. احفظ موضع قراءتك أو حدد وردك اليومي من الختمة."
        ),
        detailedStepsEn = listOf(
            "1. Switch between Mushaf, Study, and Memorize modes at the top of the Quran tab.",
            "2. Open Tajweed Voice Coach and tap the mic to analyze recitation clarity.",
            "3. Save bookmarks or follow your daily Khatm reading plan."
        ),
        Icons.Rounded.GraphicEq,
        "tajweed"
    ),
    GuideItem(
        "hadith",
        "صحيح البخاري ومسلم وتحفيظ الحديث",
        "Sahih al-Bukhari & Muslim Memorization",
        "استمع لأحاديث الصحيحين بصوت بشري واضح وحدّد جدولك اليومي للحفظ والمراجعة واختبر حفظك.",
        "Listen to clear human Hadith narration, schedule daily Hifz targets, and pass mastery exams.",
        detailedStepsAr = listOf(
            "١. اختر الكتاب والباب في موسوعة الحديث واضغط تشغيل للاستماع البشري.",
            "٢. حدد عدد الأحاديث اليومي وتوقيت التنبيه في جدول المراجعة.",
            "٣. خض اختبارات الراوي والمتن لتثبيت الحفظ."
        ),
        detailedStepsEn = listOf(
            "1. Pick a book & chapter in Hadith Encyclopedia and press Play for human audio.",
            "2. Set your daily Hifz count and automated review reminder time.",
            "3. Pass narrator & text mastery quizzes to verify retention."
        ),
        Icons.Rounded.School,
        "hadith"
    ),
    GuideItem(
        "worship",
        "المسبحة الكريستالية ووضع الخشوع في المسجد",
        "3D Crystal Tasbeeh & Khushu Mosque Mode",
        "مسبحة تفاعلية بعدة خامات فاخرة مع اهتزاز، ووضع الخشوع الذي يهيّئ الهاتف أثناء وجودك في المسجد.",
        "Multi-material haptic Tasbeeh beads plus distraction-free Khushu Mosque Mode.",
        detailedStepsAr = listOf(
            "١. في المسبحة اختر خامة الخرز (الكهرمان، الزمرد، اللؤلؤ، الأوبسيديان) والذكر المطلوب.",
            "٢. اضغط أو اسحب الخرز للعدّ مع اهتزاز لطيف وتنبيه عند إتمام الدورة.",
            "٣. فعّل «وضع الخشوع» قبل الصلاة لإسكات الضوضاء وعرض آيات الطمأنينة."
        ),
        detailedStepsEn = listOf(
            "1. Choose bead materials (Amber, Emerald, Pearl, Obsidian) and preset Dhikr.",
            "2. Tap or glide the bead with tactile haptic confirmation and cycle celebration.",
            "3. Enable Khushu Mode inside the mosque for peaceful focus."
        ),
        Icons.Rounded.Bedtime,
        "tasbih"
    ),
    GuideItem(
        "effects",
        "تأثيرات اللمس ثلاثية الأبعاد واستوديو المظهر",
        "3D Touch Physics, Ripples & Theme Studio",
        "تحكّم بميلان البطاقات عند اللمس وموجات الكريستال الذهبية والثيمات (الداكن، الفاتح، الزمردي) بسهولة تامة.",
        "Customize 3D card tilt on touch, crystal gold ripples, and Dark/Light/Emerald themes.",
        detailedStepsAr = listOf(
            "١. المس أطراف أي بطاقة لرؤية الميلان ثلاثي الأبعاد والهالة الذهبية أسفل إصبعك.",
            "٢. افتح «الإعدادات» أو أيقونة الاستوديو في الرئيسية لضبط شدة التأثيرات أو إيقافها.",
            "٣. جرّب «تخصيص الرئيسية» لإظهار أو إخفاء أي بطاقة حسب تفضيلك."
        ),
        detailedStepsEn = listOf(
            "1. Press near any card corner to see 3D touch tilt and finger-origin gold ripples.",
            "2. Open Settings or the Effects button on Home to tune intensity or toggle effects.",
            "3. Customize Home cards anytime or switch to Compact Mode."
        ),
        Icons.Rounded.TouchApp,
        "settings"
    ),
    GuideItem(
        "compete",
        "المسابقات الكبرى ونظام النجاح والرسوب",
        "Grand Competitions & Honor Roll",
        "سجّل في بطولات الصحيحين والقرآن والتجويد والفقه بنظام الترتيب العشوائي ولوحة الشرف.",
        "Enter pass/fail championships across Sahihain, Quran, Tajweed & Fiqh and climb the Honor Roll.",
        detailedStepsAr = listOf(
            "١. افتح «المسابقات الكبرى» وأدخل اسمك وبريدك/هاتفك للتسجيل الرسمي.",
            "٢. أجب على الأسئلة الموثّقة خلال المهلة الزمنية بدقة.",
            "٣. تابع ترتيبك في لوحة الشرف وتأهّل للجوائز الرسمية."
        ),
        detailedStepsEn = listOf(
            "1. Open Grand Competitions and register your profile.",
            "2. Answer verified scholarly questions with shuffled choices accurately.",
            "3. Track your Honor Roll rank for official admin awards."
        ),
        Icons.Rounded.EmojiEvents,
        "quiz"
    ),
    GuideItem(
        "compete",
        "شهاداتي المعتمدة من إدارة نور",
        "Official Admin-Issued Certificates",
        "شهادات فائزي المسابقات الصادرة من الإدارة لتصديرها كصور عالية الدقة ومشاركتها.",
        "Official winner certificates delivered straight to your vault ready to export as PNG.",
        detailedStepsAr = listOf(
            "١. عند فوزك في المسابقات تصدر لك شهادة رسمية من المشرف العام مباشرة.",
            "٢. افتح «شهاداتي المعتمدة» لعرضها بوضوح عالٍ.",
            "٣. اضغط حفظ أو مشاركة لنشرها على واتساب أو تيليجرام."
        ),
        detailedStepsEn = listOf(
            "1. Official competition winner certificates are issued directly by Super Admin.",
            "2. Open 'My Certificates' anytime to inspect them in print clarity.",
            "3. Export or share your PNG certificate to WhatsApp or Telegram."
        ),
        Icons.Rounded.WorkspacePremium,
        "certificates"
    ),
    GuideItem(
        "compete",
        "شارك نور وادعُ للخير (صدقة جارية)",
        "Share NOOR & Invite for Reward",
        "شارك بطاقات الدعوة الجاهزة أو رابط تحميل التطبيق مع أهلك وأصدقائك بنية الصدقة الجارية.",
        "Share ready-made invite messages, posters, and the direct app channel with family & friends.",
        detailedStepsAr = listOf(
            "١. افتح «شارك نور» واختر بطاقة أو نص دعوة جاهزاً.",
            "٢. شارك رابط القناة الرسمية لتصل التحديثات للجميع أولاً بأول.",
            "٣. انوِ نشر العلم والعبادة بنية «الدال على الخير كفاعله»."
        ),
        detailedStepsEn = listOf(
            "1. Open 'Share NOOR' and choose a ready invite card or message.",
            "2. Share the official channel link so everyone stays updated.",
            "3. Share with the sincere intention of ongoing charity (Sadaqah Jariyah)."
        ),
        Icons.Rounded.Share,
        "share_invite"
    )
)

/**
 * Dedicated in-app Interactive Detailed Guide ("كيف تستخدم نور") accessible from Home & Settings.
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
    var expandedItemKey by remember { mutableStateOf<String?>(appGuideItems.firstOrNull()?.titleEn) }

    val categories = listOf(
        "all" to L10n.pick(lang, "الكل", "All"),
        "worship" to L10n.pick(lang, "الصلاة والسنن", "Worship & Sunnah"),
        "widgets" to L10n.pick(lang, "الودجت", "Widgets"),
        "quran" to L10n.pick(lang, "القرآن والتجويد", "Quran & Tajweed"),
        "hadith" to L10n.pick(lang, "الصحيحان", "Sahihain"),
        "effects" to L10n.pick(lang, "التأثيرات والمظهر", "3D Effects"),
        "compete" to L10n.pick(lang, "المسابقات والنشر", "Contests & Share")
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
                "الشرح التفصيلي وخطوات التشغيل الكاملة لجميع أقسام وميزات تطبيق نور",
                "Step-by-step interactive master guide to every feature inside NOOR"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Replay 8-Step Animated Master Tour Banner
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
                                text = L10n.pick(lang, "التعليم التفصيلي التفاعلي (٨ خطوات)", "Interactive Master Tutorial (8 Steps)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldPrimary
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "إعادة تشغيل جولة أول تثبيت مع الشرح المرقّم والتجربة الفورية",
                                    "Replay the full first-install tour with numbered steps & quick try links"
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
                        Text(L10n.pick(lang, "تشغيل الشرح التفاعلي الكامل الآن", "Launch Full Interactive Tutorial Now"), fontWeight = FontWeight.ExtraBold)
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

            // Feature Cards with Expandable Detailed 1-2-3 Steps & Direct Launch CTA
            items(filtered, key = { "${it.categoryKey}_${it.titleEn}" }) { item ->
                val itemId = item.titleEn
                val isExpanded = expandedItemKey == itemId
                val arrowRot by animateFloatAsState(
                    targetValue = if (isExpanded) 180f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "guide_item_arrow"
                )
                val detailedSteps = if (lang == AppLanguage.ARABIC) item.detailedStepsAr else item.detailedStepsEn

                LiquidGlassCard(goldBorder = isExpanded) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedItemKey = if (isExpanded) null else itemId }
                    ) {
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
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = noorColors.goldAccent,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(arrowRot)
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = L10n.pick(lang, "خطوات الاستخدام التفصيلية:", "Detailed Usage Steps:"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent
                            )
                            detailedSteps.forEach { step ->
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 19.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(noorColors.glassSurface.copy(alpha = 0.45f))
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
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
