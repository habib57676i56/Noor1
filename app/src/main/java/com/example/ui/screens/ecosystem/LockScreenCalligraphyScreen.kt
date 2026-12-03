package com.example.ui.screens.ecosystem

import android.Manifest
import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.catalog.DailyNoorCalligraphyCatalog
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.certificates.CertificateTheme
import com.example.domain.certificates.NoorCertificateRenderer
import com.example.domain.model.AppLanguage
import com.example.notifications.LockScreenAyahController
import com.example.notifications.NoorNotificationHelper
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
import com.example.viewmodel.NoorViewModel
import com.example.widgets.DailyNoorWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LockScreenCalligraphyScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val noorColors = LocalNoorColors.current
    val scope = rememberCoroutineScope()

    val dashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()
    val hijriLine = remember(dashboard.hijriToday, lang) {
        HijriCalendarEngine.formatHijri(dashboard.hijriToday, lang)
    }

    var selectedIndex by remember {
        mutableIntStateOf(
            LockScreenAyahController.getSelectedIndex(context).takeIf { it >= 0 }
                ?: (DailyNoorCalligraphyCatalog.items.indexOf(DailyNoorCalligraphyCatalog.wisdomForDay()).coerceAtLeast(0))
        )
    }
    var customText by remember { mutableStateOf("") }
    var selectedTheme by remember { mutableStateOf(CertificateTheme.KAABA_OBSIDIAN) }
    var lockBannerEnabled by remember { mutableStateOf(LockScreenAyahController.isEnabled(context)) }
    var alwaysOnModeActive by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            LockScreenAyahController.selectWisdomAndRefresh(context, selectedIndex, lang)
            val shown = LockScreenAyahController.setEnabled(context, true, lang)
            lockBannerEnabled = shown
            statusBanner = if (shown) {
                L10n.pick(lang, "تم تفعيل شريط آية اليوم الصامت على شاشة القفل ✓", "Silent Lock-Screen Ayah Banner enabled ✓")
            } else {
                L10n.pick(lang, "تأكد من تفعيل الإشعارات للتطبيق", "Please enable notifications for NOOR")
            }
        } else {
            lockBannerEnabled = false
            statusBanner = L10n.pick(lang, "يلزم إذن الإشعارات لعرض آية اليوم على شاشة القفل", "Notification permission is required for Lock-Screen banner")
        }
    }

    val currentWisdom = DailyNoorCalligraphyCatalog.byIndex(selectedIndex)
    val effectiveText = customText.trim().ifBlank { currentWisdom.arabicText }
    val effectiveSource = if (customText.isBlank()) {
        currentWisdom.sourceFor(lang)
    } else {
        L10n.pick(lang, "ذكر مختار · نور", "Custom Dhikr · NOOR", "Maxsus zikr · NOOR", "Свой зикр · NOOR")
    }
    val effectiveBadge = if (customText.isBlank()) {
        currentWisdom.typeFor(lang)
    } else {
        L10n.pick(lang, "خط نور العربي", "NOOR Calligraphy", "NOOR xattotligi", "Каллиграфия NOOR")
    }

    // Full-screen Pitch-Black OLED Always-On Calligraphy Sanctuary Mode
    if (alwaysOnModeActive) {
        val nextInfo = dashboard.nextPrayerInfo
        val nextPrayerFormattedTime = remember(nextInfo.nextPrayerMillis) {
            SimpleDateFormat("hh:mm a", Locale.US).format(Date(nextInfo.nextPrayerMillis))
        }
        val remainingSeconds = (nextInfo.remainingMillis / 1000L).coerceAtLeast(0L)
        val remHours = remainingSeconds / 3600L
        val remMinutes = (remainingSeconds % 3600L) / 60L
        val remSecs = remainingSeconds % 60L
        val formattedCountdown = String.format(Locale.US, "%02d:%02d:%02d", remHours, remMinutes, remSecs)

        AlwaysOnCalligraphySanctuaryOverlay(
            initialIndex = selectedIndex,
            customOverrideText = customText.trim(),
            hijriLine = hijriLine,
            nextPrayerLabel = "${L10n.prayerName(nextInfo.nextPrayer, lang)} · $nextPrayerFormattedTime",
            countdownText = formattedCountdown,
            lang = lang,
            onExit = { alwaysOnModeActive = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lockscreen_calligraphy_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "شاشة القفل والشاشة الدائمة والودجت", "Lock-Screen, Always-On & Widget"),
            subtitle = L10n.pick(
                lang,
                "آيات وأحاديث بالخط العربي الجميل على شاشة القفل والشاشة الدائمة والرئيسية",
                "Amiri Arabic Calligraphy on Lock Screen, Always-On OLED & Home Widget"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (statusBanner != null) {
                item {
                    LiquidGlassCard(goldBorder = true, contentPadding = PaddingValues(12.dp), onClick = { statusBanner = null }) {
                        Text(
                            text = statusBanner.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 1. Always-On OLED Calligraphy Sanctuary Launcher Card
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(GoldPrimary, Color.Black))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = GoldBright, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "الشاشة الدائمة بالخط العربي (OLED)", "Always-On Calligraphy Sanctuary"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "خلفية سوداء خالصة موفّرة للبطارية تعرض الساعة والهجري والصلاة القادمة والآية بخط أميري مع تحريك خفيف لحماية الشاشة",
                                    "Pure pitch-black OLED mode with live clock, Hijri date, next prayer & burn-in-safe Amiri calligraphy"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { alwaysOnModeActive = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("launch_always_on_mode_btn")
                    ) {
                        Icon(Icons.Rounded.NightsStay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "تشغيل الشاشة الدائمة الآن 🌙", "Launch Always-On Mode 🌙"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 2. Lock-Screen Wallpaper Live Phone Preview + Controls
            item {
                LiquidGlassCard {
                    Text(
                        text = L10n.pick(lang, "معاينة خلفية شاشة القفل بالخط العربي", "Lock-Screen Calligraphy Wallpaper Preview"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                    Spacer(Modifier.height(10.dp))

                    // Realistic Phone Lock-Screen Frame Preview
                    val themeGradient = Brush.verticalGradient(
                        listOf(
                            Color(selectedTheme.bgBottom),
                            Color(selectedTheme.bgTop),
                            Color(selectedTheme.bgMid),
                            Color(selectedTheme.bgBottom)
                        )
                    )
                    val goldColor = Color(selectedTheme.gold)
                    val textColor = Color(selectedTheme.primaryText)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(themeGradient)
                            .border(2.dp, goldColor.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                            .padding(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top simulated Lock-Screen Clock Zone
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = goldColor.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                Text(
                                    text = SimpleDateFormat("HH:mm", Locale.US).format(Date()),
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Light,
                                    color = textColor.copy(alpha = 0.92f)
                                )
                                Text(
                                    text = hijriLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = goldColor.copy(alpha = 0.85f)
                                )
                            }

                            // Center Calligraphy Showcase
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = "✦ $effectiveBadge ✦",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = goldColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = effectiveText,
                                    fontFamily = AmiriFontFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = effectiveSource,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = goldColor
                                )
                            }

                            Text(
                                text = "✦ نُور · NOOR ✦",
                                style = MaterialTheme.typography.labelSmall,
                                color = goldColor.copy(alpha = 0.65f)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    // Theme selector chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CertificateTheme.entries) { theme ->
                            LiquidGlassChip(
                                label = L10n.pick(lang, theme.titleAr, theme.titleEn),
                                selected = selectedTheme == theme,
                                onClick = { selectedTheme = theme }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    // Curated 18 Ayat / Hadiths selector
                    Text(
                        text = L10n.pick(lang, "اختر آية أو حديثاً أو ذكراً جاهزاً (١٨ نصاً موثّقاً):", "Choose from 18 Verified Ayat & Hadiths:"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(DailyNoorCalligraphyCatalog.items) { idx, item ->
                            LiquidGlassChip(
                                label = if (isAr) "${idx + 1}. ${item.sourceAr.substringBefore("·").trim()}" else "${idx + 1}. ${item.typeFor(lang)}",
                                selected = customText.isBlank() && selectedIndex == idx,
                                onClick = {
                                    customText = ""
                                    selectedIndex = idx
                                    LockScreenAyahController.selectWisdomAndRefresh(context, idx, lang)
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it.take(180) },
                        label = { Text(L10n.pick(lang, "أو اكتب ذكرك / آيتك المفضلة بخطك", "Or write your own Ayah / Dhikr")) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isWorking) return@Button
                                isWorking = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val bmp = NoorCertificateRenderer.renderLockScreenCalligraphyWallpaper(
                                                context = context,
                                                wisdomText = effectiveText,
                                                sourceText = effectiveSource,
                                                badgeText = effectiveBadge,
                                                hijriDateLine = hijriLine,
                                                theme = selectedTheme,
                                                isArabic = isAr
                                            )
                                            val wm = WallpaperManager.getInstance(context)
                                            wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
                                        }
                                    }
                                    isWorking = false
                                    statusBanner = result.fold(
                                        onSuccess = {
                                            L10n.pick(lang, "تم تعيين الخلفية بالخط العربي على شاشة القفل بنجاح! اقفل الشاشة لرؤيتها ✨", "Lock-Screen calligraphy wallpaper applied! Lock your phone to view it ✨")
                                        },
                                        onFailure = { err ->
                                            err.message ?: L10n.pick(lang, "تعذّر تعيين خلفية شاشة القفل — يمكنك حفظها في المعرض وتعيينها يدوياً", "Could not apply directly — save HD to Gallery instead")
                                        }
                                    )
                                }
                            },
                            enabled = !isWorking,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .testTag("apply_lockscreen_wallpaper_btn")
                        ) {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "تعيين لشاشة القفل", "Set Lock Screen"), fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                if (isWorking) return@OutlinedButton
                                isWorking = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        val bmp = NoorCertificateRenderer.renderLockScreenCalligraphyWallpaper(
                                            context = context,
                                            wisdomText = effectiveText,
                                            sourceText = effectiveSource,
                                            badgeText = effectiveBadge,
                                            hijriDateLine = hijriLine,
                                            theme = selectedTheme,
                                            isArabic = isAr
                                        )
                                        NoorCertificateRenderer.saveImageToGallery(context, bmp, "NOOR_LockScreen")
                                    }
                                    isWorking = false
                                    statusBanner = result.fold(
                                        onSuccess = { L10n.pick(lang, "تم حفظ خلفية 1080×2400 HD في المعرض ✓", "Saved 1080×2400 HD wallpaper ✓") },
                                        onFailure = { it.message ?: L10n.pick(lang, "تعذّر الحفظ", "Save failed") }
                                    )
                                }
                            },
                            enabled = !isWorking,
                            modifier = Modifier
                                .weight(0.95f)
                                .height(48.dp)
                                .testTag("save_lockscreen_wallpaper_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(L10n.pick(lang, "حفظ HD", "Save HD"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3. Silent Persistent Lock-Screen Ayah Banner Notification Switch
            item {
                LiquidGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "شريط آية اليوم على شاشة القفل (صامت)", "Silent Lock-Screen Ayah Banner"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "يثبّت آية وحديث اليوم بشكل دائم وصامت على شاشة القفل دون صوت أو استهلاك للبطارية",
                                    "Keeps today's Ayah/Hadith silently visible on your lock screen with zero battery drain"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = lockBannerEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NoorNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    LockScreenAyahController.selectWisdomAndRefresh(context, selectedIndex, lang)
                                    val ok = LockScreenAyahController.setEnabled(context, enable, lang)
                                    lockBannerEnabled = enable && ok
                                    statusBanner = if (enable && ok) {
                                        L10n.pick(lang, "تم تفعيل شريط آية اليوم على شاشة القفل ✓", "Lock-Screen Ayah banner enabled ✓")
                                    } else if (!enable) {
                                        L10n.pick(lang, "تم إيقاف شريط آية اليوم على شاشة القفل", "Lock-Screen Ayah banner disabled")
                                    } else {
                                        L10n.pick(lang, "تأكد من تفعيل إذن الإشعارات للتطبيق", "Please allow notifications for NOOR")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("lockscreen_banner_switch")
                        )
                    }
                }
            }

            // 4. 1-Tap Pin Daily Ayah + Quick Tasbih Home Screen Widget
            item {
                LiquidGlassCard(goldBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "ودجت «آية اليوم + التسبيح السريع»", "Home Widget: Daily Ayah + Quick Tasbih"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "أضف الودجت مباشرة لشاشة هاتفك الرئيسية لتقرأ آية وحديث اليوم وتسبّح بضغطة واحدة دون فتح التطبيق",
                                    "Pin directly to your Home Screen for daily Ayat/Hadiths and 1-tap Tasbih counter"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val pinned = DailyNoorWidgetProvider.requestPinWidget(context)
                            statusBanner = if (pinned) {
                                L10n.pick(lang, "تم إرسال طلب تثبيت الودجت إلى الشاشة الرئيسية ✨", "Pin request sent to your Home Screen ✨")
                            } else {
                                L10n.pick(lang, "اضغط مطوّلاً على الشاشة الرئيسية ← التطبيقات المصغّرة (Widgets) ← نور", "Long-press Home Screen → Widgets → NOOR")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_daily_noor_widget_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "تثبيت ودجت نور على الشاشة الرئيسية", "Pin NOOR Widget to Home Screen"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlwaysOnCalligraphySanctuaryOverlay(
    initialIndex: Int,
    customOverrideText: String,
    hijriLine: String,
    nextPrayerLabel: String,
    countdownText: String,
    lang: AppLanguage,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    val view = LocalView.current
    var wisdomIndex by remember { mutableIntStateOf(initialIndex) }
    var brightnessAlpha by remember { mutableFloatStateOf(0.88f) }
    var showControls by remember { mutableStateOf(true) }
    var clockText by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.US).format(Date())) }
    var driftStep by remember { mutableIntStateOf(0) }

    // Burn-in prevention gentle pixel drift offsets (cycles every 45s)
    val driftOffsets = remember {
        listOf(0 to 0, 10 to -12, -12 to 8, 8 to 14, -8 to -10)
    }
    val targetDrift = driftOffsets[driftStep % driftOffsets.size]
    val animX by animateFloatAsState(targetValue = targetDrift.first.toFloat(), label = "aod_x")
    val animY by animateFloatAsState(targetValue = targetDrift.second.toFloat(), label = "aod_y")

    // Live 1-second clock + 45s burn-in drift + 5-min auto-cycle wisdom
    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            clockText = SimpleDateFormat("HH:mm", Locale.US).format(Date())
            delay(1000L)
            tick++
            if (tick % 45 == 0) {
                driftStep++
            }
            if (tick % 300 == 0 && customOverrideText.isBlank()) {
                wisdomIndex = (wisdomIndex + 1) % DailyNoorCalligraphyCatalog.items.size
            }
        }
    }

    // Keep screen on + allow showing over lock screen + hide system bars for true OLED Always-On experience
    DisposableEffect(view) {
        val activity = view.context.findLockActivity()
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            activity?.setShowWhenLocked(true)
        }
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                activity?.setShowWhenLocked(false)
            }
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val item = DailyNoorCalligraphyCatalog.byIndex(wisdomIndex)
    val textToShow = customOverrideText.ifBlank { item.arabicText }
    val sourceToShow = if (customOverrideText.isBlank()) {
        item.sourceFor(lang)
    } else {
        L10n.pick(lang, "ذكر مختار · نور", "Custom Dhikr · NOOR", "Maxsus zikr · NOOR", "Свой зикр · NOOR")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { showControls = !showControls }
            .padding(24.dp)
            .testTag("always_on_sanctuary_overlay")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(animX.roundToInt(), animY.roundToInt()) }
                .alpha(brightnessAlpha)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimalist Luxury Clock
            Text(
                text = clockText,
                fontSize = 68.sp,
                fontWeight = FontWeight.Thin,
                color = Color(0xFFF6E7C1),
                letterSpacing = 2.sp
            )
            Text(
                text = hijriLine,
                style = MaterialTheme.typography.titleSmall,
                color = GoldPrimary.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$nextPrayerLabel  ·  $countdownText",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF9AC5B4)
            )

            Spacer(Modifier.height(42.dp))

            // Ornamental Gold Divider
            Box(
                modifier = Modifier
                    .width(90.dp)
                    .height(1.5.dp)
                    .background(GoldPrimary.copy(alpha = 0.55f))
            )

            Spacer(Modifier.height(28.dp))

            // Hero Amiri Calligraphy Ayah / Hadith
            Text(
                text = textToShow,
                fontFamily = AmiriFontFamily,
                fontSize = 28.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFFBF0),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = sourceToShow,
                style = MaterialTheme.typography.labelLarge,
                color = GoldPrimary
            )
        }

        if (showControls) {
            // Top Exit Button
            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 16.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .testTag("exit_always_on_btn")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Exit Always-On", tint = Color.White)
            }

            // Bottom Subtle Controls: Next Ayah + Dimmer Slider
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                    Slider(
                        value = brightnessAlpha,
                        onValueChange = { brightnessAlpha = it },
                        valueRange = 0.25f..1f,
                        colors = SliderDefaults.colors(thumbColor = GoldPrimary, activeTrackColor = GoldPrimary),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { wisdomIndex = (wisdomIndex + 1) % DailyNoorCalligraphyCatalog.items.size }
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Next Ayah", tint = GoldPrimary)
                    }
                }
                Text(
                    text = L10n.pick(
                        lang,
                        "اضغط في أي مكان لإخفاء الأزرار · حماية OLED مفعّلة",
                        "Tap anywhere to hide controls · OLED burn-in protection active",
                        "Boshqaruvni yashirish uchun bosing · OLED himoyasi faol",
                        "Нажмите в любом месте, чтобы скрыть кнопки · Защита OLED активна"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.45f)
                )
            }
        }
    }
}

private tailrec fun Context.findLockActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findLockActivity()
    else -> null
}
