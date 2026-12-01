package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.AppVersionGate
import com.example.data.cloud.NoorPlatformConstants
import com.example.domain.certificates.NoorCertificateRenderer
import com.example.domain.model.AppLanguage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.SemanticSuccess
import com.example.util.AppApkShareHelper
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.launch

private object NoorShareRewardPrefs {
    private const val PREFS = "noor_share_reward_prefs"
    private const val KEY_COUNT = "sadaqah_share_count"

    fun loadCount(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_COUNT, 0)

    fun increment(context: Context): Int {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = sp.getInt(KEY_COUNT, 0) + 1
        sp.edit().putInt(KEY_COUNT, next).apply()
        return next
    }
}

private data class InviteMessageTemplate(
    val titleAr: String,
    val titleEn: String,
    val buildAr: (String) -> String,
    val buildEn: (String) -> String
)

private val inviteTemplates = listOf(
    InviteMessageTemplate(
        titleAr = "دعوة شاملة فخمة ✨",
        titleEn = "Complete Luxury Invite ✨",
        buildAr = { url ->
            "السلام عليكم ورحمة الله وبركاته 🌙✨\n\n" +
                "أهديك تطبيق «نور» الإسلامي المتكامل (صدقة جارية بإذن الله):\n" +
                "• المصحف الشريف بمصحف المدينة + تحليل التجويد الصوتي\n" +
                "• صحيح البخاري ومسلم مع الاستماع البشري وجدول التحفيظ\n" +
                "• مواقيت الصلاة والأذان في الخلفية والقبلة والأذكار\n" +
                "• مسابقات إسلامية كبرى وشهادات نجاح رسمية فخمة\n" +
                "• منبّهات السنن (الكهف، الأيام البيض، الاثنين والخميس، الوتر)\n\n" +
                "حمّله مجاناً عبر القناة الرسمية:\n$url\n\n" +
                "«مَن دَلَّ على خَيرٍ فله مثلُ أجرِ فاعلِهِ» 💚"
        },
        buildEn = { url ->
            "As-Salamu Alaykum 🌙✨\n\n" +
                "I'd love to share NOOR — the complete Islamic companion app:\n" +
                "• Madinah Mushaf + Smart Tajweed Voice Coach\n" +
                "• Sahih al-Bukhari & Muslim with Human Audio & Memorization Schedule\n" +
                "• High-precision Prayer Times, Background Adhan, Qibla & Adhkar\n" +
                "• Grand Islamic Competitions & Shareable Official Certificates\n" +
                "• Smart Sunnah Reminders (Friday Al-Kahf, White Days, Duha & Witr)\n\n" +
                "Download free via the official channel:\n$url"
        }
    ),
    InviteMessageTemplate(
        titleAr = "دعوة للمسابقات الكبرى 🏆",
        titleEn = "Grand Competitions Invite 🏆",
        buildAr = { url ->
            "تحدّي العِلم في تطبيق نور! 🏆📚\n\n" +
                "شارك الآن في بطولات صحيح البخاري ومسلم والقرآن والتجويد والأحكام الشرعية — بنظام النجاح والرسوب ولوحة الشرف وشهادة نجاح فخمة باسمك!\n\n" +
                "حمّل التطبيق وابدأ المنافسة الآن:\n$url"
        },
        buildEn = { url ->
            "Join the Grand Islamic Competitions in NOOR! 🏆📚\n\n" +
                "Test your mastery in Sahih al-Bukhari, Sahih Muslim, Quran, Tajweed & Fiqh — earn official pass certificates and climb the Honor Roll!\n\n" +
                "Download NOOR here:\n$url"
        }
    ),
    InviteMessageTemplate(
        titleAr = "دعوة للقرآن والحديث 📖",
        titleEn = "Quran & Sahihain Invite 📖",
        buildAr = { url ->
            "رفيقك اليومي لحفظ القرآن وصحيح البخاري ومسلم 📖✨\n\n" +
                "مصحف المدينة المنورة + جدول تحفيظ ومراجعة يومي + استماع بشري واضح للأحاديث + مدرب التجويد الصوتي.\n\n" +
                "رابط التحميل الرسمي:\n$url"
        },
        buildEn = { url ->
            "Your daily companion for Quran & Sahihain Memorization 📖✨\n\n" +
                "Madinah Mushaf + daily Hifz & review planner + human Hadith narration + live Tajweed Coach.\n\n" +
                "Official download link:\n$url"
        }
    ),
    InviteMessageTemplate(
        titleAr = "رسالة قصيرة للواتساب 💬",
        titleEn = "Short WhatsApp Message 💬",
        buildAr = { url ->
            "أنصحك بتحميل تطبيق «نور» للقرآن ومواقيت الصلاة وصحيح البخاري ومسلم ومنبّهات السنن 🌙✨\nالتحميل الرسمي:\n$url"
        },
        buildEn = { url ->
            "Highly recommend NOOR app for Quran, Prayer Times, Sahihain Hadith & Sunnah Reminders 🌙✨\nDownload:\n$url"
        }
    )
)

/**
 * Share NOOR & Invite for Reward («شارك نور وادعُ للخير»):
 * Uses the live Super Admin download link (`updateChannelUrl`), 4 templates, 1080x1350 PNG Poster export,
 * direct APK sharing, and a persisted Sadaqah Jariyah share counter.
 */
@Composable
fun NoorShareInviteScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()

    val downloadUrl = remember(globalConfig.updateChannelUrl) {
        AppVersionGate.resolveSafeUpdateUrl(globalConfig.updateChannelUrl)
    }
    val inviterName = remember(prefs.userName, currentUser?.displayName) {
        prefs.userName.ifBlank { currentUser?.displayName.orEmpty() }
    }

    var selectedTemplateIndex by remember { mutableIntStateOf(0) }
    var shareCount by remember { mutableIntStateOf(NoorShareRewardPrefs.loadCount(context)) }
    var isSharingApk by remember { mutableStateOf(false) }

    val activeMessage = remember(selectedTemplateIndex, lang, downloadUrl) {
        val tmpl = inviteTemplates[selectedTemplateIndex]
        when (lang) {
            AppLanguage.ARABIC -> tmpl.buildAr(downloadUrl)
            AppLanguage.ENGLISH -> tmpl.buildEn(downloadUrl)
            AppLanguage.UZBEK -> "✨ NOOR — mukammal islomiy ilova:\n📖 Qur'oni Karim + tafsir va qorilar\n🕌 Aniq namoz vaqtlari va azon\n📿 Kunlik azkor va tasbeh\n📚 Sahih al-Buxoriy va Muslim\n\n📲 Yuklab olish: $downloadUrl"
            AppLanguage.RUSSIAN -> "✨ NOOR — ваш надёжный исламский спутник:\n📖 Священный Коран, тафсир и чтецы\n🕌 Точное время намаза и азан\n📿 Ежедневные азкары и тасбих\n📚 Сахих аль-Бухари и Муслим\n\n📲 Скачать приложение: $downloadUrl"
        }
    }

    fun copyToClipboard(label: String, text: String, toastMsg: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
    }

    fun recordShare() {
        shareCount = NoorShareRewardPrefs.increment(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("noor_share_invite_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "شارك نور وادعُ للخير 💚", "Share NOOR for Reward 💚"),
            subtitle = L10n.pick(
                lang,
                "الدالّ على الخير كفاعله — شارك التطبيق مع أهلك وأحبابك كصدقة جارية",
                "Share NOOR with family & friends as ongoing charity (Sadaqah Jariyah)"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Prophetic Reward Banner & Sadaqah Counter
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF0E382B), Color(0xFF061E17)))
                        )
                        .border(1.4.dp, GoldPrimary.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.20f))
                                .border(1.2.dp, GoldPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "«مَن دَلَّ على خَيرٍ فله مِثلُ أجرِ فاعلِهِ»",
                                "\"Whoever guides to goodness has a reward like its doer\""
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = L10n.pick(lang, "رواه الإمام مسلم (١٨٩٣)", "Narrated by Imam Muslim (#1893)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(SemanticSuccess.copy(alpha = 0.16f))
                                .border(1.dp, SemanticSuccess.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "عدد مشاركاتك للخير حتى الآن: $shareCount ✨",
                                    "Your Sadaqah Jariyah Shares: $shareCount ✨"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = SemanticSuccess
                            )
                        }
                    }
                }
            }

            // Live Super Admin Official Download Link Card
            item {
                LiquidGlassCard(goldBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = GoldPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "رابط التحميل الرسمي المباشر", "Official Download Channel Link"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = downloadUrl,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                copyToClipboard(
                                    "NOOR Link",
                                    downloadUrl,
                                    L10n.pick(lang, "تم نسخ رابط التحميل الرسمي ✓", "Official download link copied ✓")
                                )
                            },
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("share_copy_link_btn"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(L10n.pick(lang, "نسخ", "Copy"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Luxury 1080x1350 PNG Invitation Poster Share & Save
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = GoldPrimary)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "بطاقة دعوة مصوّرة فخمة (PNG عالية الدقة)", "Luxury Invitation Poster (HD PNG)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "جاهزة للنشر على حالات واتساب وستوري إنستغرام وتليجرام باسمك كصدقة جارية",
                                    "Ready for WhatsApp Status, Instagram Stories & Telegram with your name"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val poster = NoorCertificateRenderer.renderInvitePosterBitmap(
                                    context = context,
                                    downloadUrl = downloadUrl,
                                    inviterName = inviterName,
                                    isArabic = isAr
                                )
                                NoorCertificateRenderer.shareImageBitmap(
                                    context = context,
                                    bitmap = poster,
                                    filePrefix = "noor_invite_poster",
                                    caption = activeMessage
                                ).onSuccess {
                                    recordShare()
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        L10n.pick(lang, "تعذر فتح قائمة المشاركة", "Unable to open share sheet"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_poster_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "مشاركة البطاقة 🖼️", "Share Poster 🖼️"), fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = {
                                val poster = NoorCertificateRenderer.renderInvitePosterBitmap(
                                    context = context,
                                    downloadUrl = downloadUrl,
                                    inviterName = inviterName,
                                    isArabic = isAr
                                )
                                NoorCertificateRenderer.saveImageToGallery(
                                    context = context,
                                    bitmap = poster,
                                    filePrefix = "NOOR_Invite_Poster"
                                ).onSuccess {
                                    recordShare()
                                    Toast.makeText(
                                        context,
                                        L10n.pick(lang, "تم حفظ بطاقة الدعوة في معرض الصور ✓", "Poster saved to Gallery (Pictures/NOOR) ✓"),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        L10n.pick(lang, "تعذر حفظ الصورة بالمعرض", "Could not save poster to Gallery"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .weight(0.85f)
                                .height(48.dp)
                                .testTag("save_poster_gallery_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "حفظ بالمعرض", "Save"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Ready-Made Invite Message Templates + WhatsApp/Telegram Text Share
            item {
                LiquidGlassCard {
                    Text(
                        text = L10n.pick(lang, "رسائل دعوة جاهزة (اختر القالب)", "Ready-Made Invitation Templates"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(inviteTemplates) { idx, tmpl ->
                            LiquidGlassChip(
                                label = L10n.pick(lang, tmpl.titleAr, tmpl.titleEn),
                                selected = idx == selectedTemplateIndex,
                                onClick = { selectedTemplateIndex = idx }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = activeMessage,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, L10n.pick(lang, "تطبيق نور الإسلامي", "NOOR Islamic App"))
                                    putExtra(Intent.EXTRA_TEXT, activeMessage)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, L10n.pick(lang, "مشاركة دعوة نور", "Share NOOR")))
                                    recordShare()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_text_invite_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = SemanticSuccess, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "إرسال واتساب/تليجرام", "Share Message"), fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = {
                                copyToClipboard(
                                    "NOOR Invite",
                                    activeMessage,
                                    L10n.pick(lang, "تم نسخ رسالة الدعوة والرابط ✓", "Invite message & link copied ✓")
                                )
                            },
                            modifier = Modifier
                                .weight(0.72f)
                                .height(48.dp)
                                .testTag("copy_text_invite_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(L10n.pick(lang, "نسخ", "Copy"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Direct APK Share Card
            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Android, contentDescription = null, tint = SemanticSuccess)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "إرسال ملف التطبيق مباشرة (APK)", "Send App File Directly (APK)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "أرسل ملف نور المثبت على هاتفك مباشرة عبر واتساب أو تليجرام أو البلوتوث دون الحاجة لإنترنت قوي",
                                    "Share the installed NOOR APK directly over WhatsApp, Telegram, or Bluetooth"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (AppApkShareHelper.isDebugBuild(context)) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "تنبيه: هذه نسخة تجريبية (Debug)؛ مشاركتها مباشرة قد تُظهر تحذير «تطبيق غير معروف / خطير» من Play Protect. لتوزيع التطبيق للناس، صدّر نسخة Release موقّعة بمفتاح خاص أو انشره على Google Play.",
                                "Note: This is a Debug build — direct APK sharing may trigger a Play Protect warning. Export a signed Release APK/AAB or publish on Google Play for public distribution.",
                                "Eslatma: Bu Debug nusxasi — to'g'ridan-to'g'ri ulashilganda Play Protect ogohlantirishi chiqishi mumkin. Ommaviy tarqatish uchun imzolangan Release APK yarating.",
                                "Примечание: это отладочная сборка (Debug) — при прямой установке Play Protect может показать предупреждение. Для распространения соберите подписанный Release APK."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldPrimary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        enabled = !isSharingApk,
                        onClick = {
                            isSharingApk = true
                            scope.launch {
                                val res = AppApkShareHelper.prepareAndShareApk(
                                    context = context,
                                    lang = lang,
                                    versionTag = NoorPlatformConstants.APP_VERSION_TAG,
                                    rawTelegramUrl = downloadUrl
                                )
                                isSharingApk = false
                                res.onSuccess { recordShare() }
                                    .onFailure {
                                        Toast.makeText(
                                            context,
                                            L10n.pick(lang, "تعذر تحضير ملف APK للمشاركة", "Unable to prepare APK for sharing"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_direct_apk_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isSharingApk) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(L10n.pick(lang, "جارٍ تجهيز ملف APK...", "Preparing APK..."), fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(L10n.pick(lang, "مشاركة ملف التطبيق APK الآن", "Share NOOR APK Now"), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
