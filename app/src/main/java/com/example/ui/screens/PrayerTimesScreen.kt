package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLanguage
import com.example.domain.model.CalculationMethod
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.IqamahDelays
import com.example.domain.model.PrayerName
import com.example.domain.prayer.CityCatalog
import com.example.domain.prayer.PrayerTimeGate
import com.example.location.LocationHelper
import com.example.ui.components.CelestialPrayerHorizonCard
import com.example.ui.components.GoldenBlessedTimesCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LivingSkyAmbientBackdrop
import com.example.ui.components.LivingSkyPreviewStrip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.NoorSkyHarmonyStore
import com.example.ui.components.SunnahFastingCompanionCard
import com.example.ui.components.prayerIcon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalIs24HourFormat
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.NoorViewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PrayerTimesScreen(
    viewModel: NoorViewModel,
    onOpenQibla: () -> Unit,
    onOpenMosques: () -> Unit = {},
    onOpenAstronomicalObservatory: () -> Unit = {},
    onOpenFajrWakeLadder: () -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val is24Hour = LocalIs24HourFormat.current
    val isAr = lang == AppLanguage.ARABIC
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val dashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()
    val todayActivity by viewModel.todayActivity.collectAsStateWithLifecycle()
    val isDetecting by viewModel.isDetectingLocation.collectAsStateWithLifecycle()
    val noorColors = LocalNoorColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Daily, 1=Weekly, 2=Monthly
    var showCityPicker by remember { mutableStateOf(false) }
    var showCalcDialog by remember { mutableStateOf(false) }
    var showOffsetsDialog by remember { mutableStateOf(false) }
    var showIqamahDialog by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.detectLocationAutomatically()
        }
    }

    LaunchedEffect(context) {
        NoorSkyHarmonyStore.ensureLoaded(context)
    }
    val cardGradientEnabled by NoorSkyHarmonyStore.cardGradientEnabled.collectAsStateWithLifecycle()
    val previewPrayer by NoorSkyHarmonyStore.previewPrayer.collectAsStateWithLifecycle()
    val livePrayer = dashboard.nextPrayerInfo.nextPrayer
    val effectivePrayer = previewPrayer ?: livePrayer

    Box(modifier = Modifier.fillMaxSize()) {
        LivingSkyAmbientBackdrop(
            prayer = effectivePrayer,
            enabled = cardGradientEnabled,
            todaySchedule = dashboard.todaySchedule,
            tomorrowSchedule = dashboard.weeklySchedules.getOrNull(1),
            isPreviewOverride = previewPrayer != null
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("prayer_times_screen"),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            val syncSuffix = if (dashboard.isOfficialPrayerSyncActive) {
                L10n.pick(lang, " · متزامن رسمياً", " · Official Sync", " · Rasmiy", " · Офиц.")
            } else {
                ""
            }
            NoorScreenHeader(
                title = L10n.pick(lang, "مواقيت الصلاة", "Prayer Times"),
                subtitle = if (isAr) "${prefs.cityNameAr} · ${prefs.calculationMethod.nameAr}$syncSuffix"
                else "${L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn)} · ${L10n.pick(lang, prefs.calculationMethod.nameAr, prefs.calculationMethod.nameEn)}$syncSuffix",
                trailing = {
                    IconButton(
                        onClick = onOpenQibla,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(noorColors.glassSurface)
                            .border(1.dp, noorColors.glassBorderBottom, CircleShape)
                            .testTag("prayer_qibla_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = L10n.pick(lang, "القبلة", "Qibla"),
                            tint = noorColors.goldAccent
                        )
                    }
                }
            )
        }

        // Location & Calculation Controls Bar
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detect_gps_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        onClick = {
                            if (LocationHelper.hasLocationPermission(context)) {
                                viewModel.detectLocationAutomatically()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                            if (isDetecting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.MyLocation, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDetecting) {
                                    L10n.pick(lang, "جاري التحديد بدقة...", "Locking GPS...", "GPS aniqlanmoqda...", "Поиск GPS...")
                                } else {
                                    L10n.pick(lang, "موقعي تلقائياً", "Auto GPS", "Avto GPS", "Авто GPS")
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("choose_city_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        onClick = { showCityPicker = true }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.LocationCity, null, tint = noorColors.goldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = L10n.pick(lang, "اختيار المدينة", "Pick City", "Shaharni tanlash", "Выбрать город"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Rare Companion Shortcuts: Astronomical Sky Observatory & Smart Fajr Wake Ladder
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("prayer_open_observatory_button"),
                        goldBorder = true,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        onClick = onOpenAstronomicalObservatory
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.WbTwilight, null, tint = noorColors.goldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = L10n.pick(lang, "المرصد الفلكي", "Sky Observatory"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("prayer_open_fajr_ladder_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        onClick = onOpenFajrWakeLadder
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Alarm, null, tint = noorColors.emeraldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = L10n.pick(lang, "سُلّم الفجر", "Fajr Ladder"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // High-Precision GPS & Official Authority Verification Strip
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gps_precision_status_card"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    val coordsLabel = String.format(Locale.US, "%.4f°, %.4f°", prefs.latitude, prefs.longitude)
                    val gpsAccBadge = if (prefs.isAutoLocation && prefs.gpsAccuracyMeters in 1f..500f) {
                        val meters = prefs.gpsAccuracyMeters.roundToInt()
                        L10n.pick(lang, "GPS ±$meters م", "GPS ±${meters}m", "GPS ±${meters}m", "GPS ±${meters}м")
                    } else if (prefs.isAutoLocation) {
                        L10n.pick(lang, "GPS عالي الدقة", "High-Accuracy GPS", "Yuqori aniqlikdagi GPS", "Точный GPS")
                    } else {
                        L10n.pick(lang, "إحداثيات المدينة", "City Coordinates", "Shahar koordinatalari", "Координаты города")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = if (dashboard.isOfficialPrayerSyncActive) noorColors.emeraldAccent else noorColors.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (dashboard.isOfficialPrayerSyncActive) {
                                        L10n.pick(
                                            lang,
                                            "دقة متزامنة رسمياً 100% · $gpsAccBadge",
                                            "100% Official Sync Verified · $gpsAccBadge",
                                            "100% Rasmiy sinxron · $gpsAccBadge",
                                            "100% Офиц. синхронизация · $gpsAccBadge"
                                        )
                                    } else {
                                        L10n.pick(
                                            lang,
                                            "حساب فلكي فائق الدقة (VSOP87) · $gpsAccBadge",
                                            "Ultra-Precision VSOP87 Engine · $gpsAccBadge",
                                            "Yuqori aniqlikdagi VSOP87 · $gpsAccBadge",
                                            "Сверхточный расчёт VSOP87 · $gpsAccBadge"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dashboard.isOfficialPrayerSyncActive) noorColors.emeraldAccent else noorColors.goldAccent
                                )
                                Text(
                                    text = "$coordsLabel · ${prefs.timezoneId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "طريقة الحساب", "Method", "Hisob usuli", "Метод"),
                        selected = false,
                        icon = Icons.Rounded.Tune,
                        onClick = { showCalcDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "الدقائق", "Offsets"),
                        selected = false,
                        onClick = { showOffsetsDialog = true }
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "الإقامة", "Iqamah"),
                        selected = prefs.iqamahDelays.enabled,
                        icon = Icons.Rounded.Schedule,
                        onClick = { showIqamahDialog = true }
                    )
                }

                LiquidGlassCard(
                    onClick = onOpenMosques,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Mosque, null, tint = noorColors.goldAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (prefs.iqamahDelays.enabled && prefs.iqamahDelays.mosqueName.isNotBlank()) {
                                    L10n.pick(lang, "المساجد القريبة · ${prefs.iqamahDelays.mosqueName}", "Nearby Mosques · ${prefs.iqamahDelays.mosqueName}")
                                } else {
                                    L10n.pick(lang, "استكشف المساجد القريبة من موقعك", "Find Nearby Mosques & Directions")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = L10n.pick(lang, "فتح", "Open"),
                            style = MaterialTheme.typography.labelMedium,
                            color = noorColors.goldAccent
                        )
                    }
                }

                // 1-Tap Liquid Glass Home Screen Prayer Widget & Shortcut Bar
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prayer_widget_pin_card"),
                    goldBorder = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "ويدجت واختصار مواقيت الصلاة الزجاجي",
                                    "Liquid Glass Prayer Widget & Shortcut",
                                    "Shisha namoz vidjeti va yorlig'i",
                                    "Стеклянный виджет и ярлык намаза"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "زجاجي قابل للتكبير والتصغير بحرية (4×1 أو 4×2) — ثبّته بنقرة واحدة",
                                    "Freely resizable Liquid Glass (4×1 or 4×2) — pin in 1 tap",
                                    "Erkin kattalashtirib-kichraytiriladigan (4×1 / 4×2) shisha vidjet",
                                    "Стеклянный виджет со свободным изменением размера (4×1 / 4×2)"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "+ مختصر 4×1", "+ Compact 4×1"),
                            selected = true,
                            onClick = {
                                val pinned = com.example.widgets.PrayerTimesCompactWidgetProvider.requestPinWidget(context)
                                if (!pinned) {
                                    viewModel.showBannerMessage(
                                        L10n.pick(
                                            lang,
                                            "أضف «ويدجت الصلاة المختصر» الزجاجي من قائمة الويدجت على شاشتك الرئيسية",
                                            "Add the Compact Liquid Glass Prayer widget from your Home Screen widgets drawer"
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("prayer_pin_compact_widget_btn")
                        )
                        LiquidGlassChip(
                            label = L10n.pick(lang, "+ كامل 4×2", "+ Full 4×2"),
                            selected = false,
                            onClick = {
                                val pinned = com.example.widgets.PrayerTimesWidgetProvider.requestPinWidget(context)
                                if (!pinned) {
                                    viewModel.showBannerMessage(
                                        L10n.pick(
                                            lang,
                                            "أضف ويدجت «مواقيت الصلاة الزجاجي» من قائمة الويدجت على شاشتك الرئيسية",
                                            "Add the Liquid Glass Prayer Times widget from your Home Screen widgets drawer"
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("prayer_pin_full_widget_btn")
                        )
                        LiquidGlassChip(
                            label = L10n.pick(lang, "+ اختصار", "+ Shortcut"),
                            selected = false,
                            onClick = {
                                val pinned = com.example.shortcuts.NoorShortcutManager.requestPinShortcut(
                                    context,
                                    com.example.shortcuts.NoorShortcutManager.TARGET_PRAYER_TIMES,
                                    lang
                                )
                                if (!pinned) {
                                    viewModel.showBannerMessage(
                                        L10n.pick(
                                            lang,
                                            "اضغط مطولاً على أيقونة نور لإضافة اختصار مواقيت الصلاة",
                                            "Long-press the NOOR app icon to place the Prayer Times shortcut"
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("prayer_pin_shortcut_btn")
                        )
                    }
                }

                // Period selector: Daily / Weekly / Monthly
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "يومي", "Daily"),
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f).testTag("prayer_tab_daily")
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "أسبوعي", "Weekly"),
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f).testTag("prayer_tab_weekly")
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "شهري", "Monthly"),
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.weight(1f).testTag("prayer_tab_monthly")
                    )
                }
            }
        }

        // Content by tab
        if (selectedTab == 0) {
            val nowMillis = dashboard.gregorianCal.timeInMillis
            item(key = "living_sky_preview_strip") {
                LivingSkyPreviewStrip(
                    lang = lang,
                    activePreview = previewPrayer,
                    livePrayer = livePrayer,
                    onSelectPreview = { NoorSkyHarmonyStore.setPreviewPrayer(it) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            item(key = "celestial_horizon_header") {
                CelestialPrayerHorizonCard(
                    schedule = dashboard.todaySchedule,
                    nowMillis = nowMillis,
                    timezoneId = prefs.timezoneId,
                    lang = lang,
                    is24Hour = is24Hour,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            item(key = "golden_blessed_times") {
                GoldenBlessedTimesCard(
                    todaySchedule = dashboard.todaySchedule,
                    weeklySchedules = dashboard.weeklySchedules,
                    nowMillis = nowMillis,
                    prefs = prefs,
                    lang = lang,
                    is24Hour = is24Hour,
                    onMessage = { msg -> viewModel.showBannerMessage(msg) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            item(key = "sunnah_fasting_companion") {
                SunnahFastingCompanionCard(
                    schedule = dashboard.todaySchedule,
                    gregorianCal = dashboard.gregorianCal,
                    hijriToday = dashboard.hijriToday,
                    prefs = prefs,
                    lang = lang,
                    is24Hour = is24Hour,
                    onToggleSahur = { enabled ->
                        viewModel.setSahurReminder(enabled, prefs.sahurMinutesBeforeFajr)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(dashboard.todaySchedule.allOrdered()) { (prayer, millis) ->
                val isNext = prayer == dashboard.nextPrayerInfo.nextPrayer
                val notifyEnabled = prefs.isPrayerNotificationEnabled(prayer)
                val hasEntered = PrayerTimeGate.hasPrayerEntered(dashboard.todaySchedule, prayer, nowMillis)
                val isPrayed = hasEntered && when (prayer) {
                    PrayerName.FAJR -> todayActivity?.fajrPrayed == true
                    PrayerName.DHUHR -> todayActivity?.dhuhrPrayed == true
                    PrayerName.ASR -> todayActivity?.asrPrayed == true
                    PrayerName.MAGHRIB -> todayActivity?.maghribPrayed == true
                    PrayerName.ISHA -> todayActivity?.ishaPrayed == true
                    PrayerName.SUNRISE -> false
                }
                LiquidGlassCard(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .testTag("prayer_row_${prayer.key}"),
                    strong = isNext || isPrayed,
                    goldBorder = isNext || isPrayed,
                    onClick = if (hasEntered) {
                        { viewModel.togglePrayerLogged(prayer, nowMillis) }
                    } else {
                        null
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isPrayed -> noorColors.emeraldAccent.copy(alpha = 0.22f)
                                            isNext -> MaterialTheme.colorScheme.primary
                                            hasEntered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPrayed) Icons.Rounded.CheckCircle else prayerIcon(prayer),
                                    contentDescription = null,
                                    tint = when {
                                        isPrayed -> noorColors.emeraldAccent
                                        isNext -> MaterialTheme.colorScheme.onPrimary
                                        hasEntered -> noorColors.goldAccent
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = L10n.prayerName(prayer, lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isPrayed -> noorColors.emeraldAccent
                                            isNext -> noorColors.goldAccent
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (isNext) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(noorColors.goldAccent.copy(alpha = 0.18f))
                                                .border(
                                                    width = 0.8.dp,
                                                    color = noorColors.goldAccent.copy(alpha = 0.55f),
                                                    shape = RoundedCornerShape(99.dp)
                                                )
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = L10n.pick(lang, "القادمة", "Next", "Keyingi", "Далее"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = noorColors.goldAccent
                                            )
                                        }
                                    }
                                }
                                when {
                                    isPrayed -> {
                                        Text(
                                            text = L10n.pick(lang, "تمت الصلاة ✓", "Prayed ✓", "O'qildi ✓"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = noorColors.emeraldAccent
                                        )
                                    }
                                    hasEntered -> {
                                        Text(
                                            text = L10n.pick(lang, "دخل وقتها — اضغط لتسجيل الصلاة", "Entered — tap to mark prayed", "Vaqti kirdi — belgilash uchun bosing"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = noorColors.goldAccent
                                        )
                                    }
                                    isNext -> {
                                        Text(
                                            text = L10n.pick(
                                                lang,
                                                "القادمة بعد ${L10n.formatCountdown(dashboard.nextPrayerInfo.remainingMillis, lang)}",
                                                "Next in ${L10n.formatCountdown(dashboard.nextPrayerInfo.remainingMillis, lang)}",
                                                "Keyingi namoz: ${L10n.formatCountdown(dashboard.nextPrayerInfo.remainingMillis, lang)}"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    prayer.isFard -> {
                                        Text(
                                            text = L10n.pick(lang, "لم يدخل وقتها بعد", "Not entered yet", "Vaqti hali kirmadi"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = L10n.formatPrayerTime(
                                        millis = millis,
                                        timeZoneId = prefs.timezoneId,
                                        lang = lang,
                                        is24Hour = is24Hour,
                                        includeSeconds = true
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val iqDelay = if (prefs.iqamahDelays.enabled && prayer.isFard) prefs.iqamahDelays.delayFor(prayer) else 0
                                if (iqDelay > 0) {
                                    val iqTime = L10n.formatPrayerTime(
                                        millis = millis + iqDelay * 60_000L,
                                        timeZoneId = prefs.timezoneId,
                                        lang = lang,
                                        is24Hour = is24Hour,
                                        includeSeconds = false
                                    )
                                    Text(
                                        text = L10n.pick(lang, "إقامة $iqTime", "Iqamah $iqTime", "Iqomat $iqTime"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = noorColors.goldAccent
                                    )
                                }
                            }
                            if (prayer.isFard) {
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = {
                                        if (hasEntered) viewModel.togglePrayerLogged(prayer, nowMillis)
                                    },
                                    enabled = hasEntered,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("prayer_check_${prayer.key}")
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isPrayed -> Icons.Rounded.CheckCircle
                                            hasEntered -> Icons.Rounded.RadioButtonUnchecked
                                            else -> Icons.Rounded.LockClock
                                        },
                                        contentDescription = L10n.pick(lang, "تحديد الصلاة كـ مُصلّاة", "Mark prayer as prayed", "Namozni o'qilgan deb belgilash"),
                                        tint = when {
                                            isPrayed -> noorColors.emeraldAccent
                                            hasEntered -> noorColors.goldAccent
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.setPrayerNotification(prayer, !notifyEnabled) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (notifyEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                        contentDescription = L10n.pick(lang, "تبديل تنبيه الصلاة", "Toggle prayer alert", "Namoz bildirishnomasini almashtirish"),
                                        tint = if (notifyEnabled) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                    if (isNext) {
                        val progressFrac = dashboard.nextPrayerInfo.progress.coerceIn(0f, 1f)
                        val progressPct = (progressFrac * 100f).toInt().coerceIn(0, 100)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressFrac)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    noorColors.goldAccent.copy(alpha = 0.72f),
                                                    noorColors.goldAccent,
                                                    Color(0xFFFFF0B8)
                                                )
                                            )
                                        )
                                )
                            }
                            Text(
                                text = "$progressPct%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                        }
                    }
                }
            }
        } else {
            val list = if (selectedTab == 1) dashboard.weeklySchedules else dashboard.monthlySchedules
            items(list) { daySchedule ->
                ScheduleCompactCard(
                    schedule = daySchedule,
                    timeZoneId = prefs.timezoneId,
                    lang = lang
                )
            }
        }
    }
    }

    if (showCityPicker) {
        CityPickerDialog(
            lang = lang,
            currentCityId = prefs.cityId,
            onSelect = {
                viewModel.selectCity(it)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }

    if (showCalcDialog) {
        CalculationMethodDialog(
            lang = lang,
            currentMethod = prefs.calculationMethod,
            onSelectMethod = { viewModel.setCalculationMethod(it) },
            onDismiss = { showCalcDialog = false }
        )
    }

    if (showOffsetsDialog) {
        PrayerOffsetsDialog(
            lang = lang,
            offsets = prefs.offsets,
            schedule = dashboard.todaySchedule,
            appTimezoneId = prefs.timezoneId,
            is24Hour = is24Hour,
            onChangeOffset = { prayer, value -> viewModel.setPrayerOffset(prayer, value) },
            onResetAll = { viewModel.resetAllPrayerOffsets() },
            onFixTimezone = { viewModel.syncTimezoneToDevice() },
            onOpenCalcMethod = {
                showOffsetsDialog = false
                showCalcDialog = true
            },
            onDismiss = { showOffsetsDialog = false }
        )
    }

    if (showIqamahDialog) {
        IqamahScheduleDialog(
            lang = lang,
            current = prefs.iqamahDelays,
            onSave = { updated ->
                viewModel.setIqamahDelays(updated)
                showIqamahDialog = false
            },
            onDismiss = { showIqamahDialog = false }
        )
    }
}

@Composable
private fun ScheduleCompactCard(
    schedule: DailyPrayerSchedule,
    timeZoneId: String,
    lang: AppLanguage
) {
    LiquidGlassCard(
        modifier = Modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = schedule.dateKey,
            style = MaterialTheme.typography.labelLarge,
            color = LocalNoorColors.current.goldAccent,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        val is24Hour = LocalIs24HourFormat.current
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA).forEach { p ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = L10n.prayerName(p, lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = L10n.formatPrayerTime(
                            millis = schedule.timeFor(p),
                            timeZoneId = timeZoneId,
                            lang = lang,
                            is24Hour = is24Hour,
                            includeSeconds = false,
                            compact = true
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun CityPickerDialog(
    lang: AppLanguage,
    currentCityId: String,
    onSelect: (com.example.domain.model.CityLocation) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) CityCatalog.cities
        else CityCatalog.cities.filter {
            it.nameAr.contains(query, ignoreCase = true) ||
                it.nameEn.contains(query, ignoreCase = true) ||
                it.countryAr.contains(query, ignoreCase = true) ||
                it.countryEn.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(L10n.pick(lang, "اختر مدينتك", "Select City")) },
        text = {
            Column(modifier = Modifier.height(380.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(L10n.pick(lang, "ابحث عن مدينة...", "Search city...")) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered) { city ->
                        val selected = city.id == currentCityId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .clickable { onSelect(city) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = L10n.pick(lang, city.nameAr, city.nameEn),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = L10n.pick(lang, city.countryAr, city.countryEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إغلاق", "Close"))
            }
        }
    )
}

@Composable
private fun CalculationMethodDialog(
    lang: AppLanguage,
    currentMethod: CalculationMethod,
    onSelectMethod: (CalculationMethod) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(L10n.pick(lang, "طريقة حساب المواقيت", "Calculation Method")) },
        text = {
            LazyColumn(
                modifier = Modifier.height(400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CalculationMethod.entries) { method ->
                    val selected = method == currentMethod
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .clickable { onSelectMethod(method) }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, method.nameAr, method.nameEn),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "تم", "Done"))
            }
        }
    )
}

@Composable
private fun PrayerOffsetsDialog(
    lang: AppLanguage,
    offsets: com.example.domain.model.PrayerMinuteOffsets,
    schedule: DailyPrayerSchedule,
    appTimezoneId: String,
    is24Hour: Boolean,
    onChangeOffset: (PrayerName, Int) -> Unit,
    onResetAll: () -> Unit,
    onFixTimezone: () -> Unit,
    onOpenCalcMethod: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current
    val deviceTz = remember { java.util.TimeZone.getDefault().id }
    val appTz = remember(appTimezoneId) { java.util.TimeZone.getTimeZone(appTimezoneId.ifBlank { deviceTz }) }
    val devTzObj = remember(deviceTz) { java.util.TimeZone.getTimeZone(deviceTz) }
    val tzDiffMinutes = remember(appTimezoneId, deviceTz) {
        val now = System.currentTimeMillis()
        (devTzObj.getOffset(now) - appTz.getOffset(now)) / 60_000
    }
    val hasAnyOffset = remember(offsets) {
        offsets.fajr != 0 || offsets.sunrise != 0 || offsets.dhuhr != 0 ||
            offsets.asr != 0 || offsets.maghrib != 0 || offsets.isha != 0
    }

    val rows = listOf(
        Triple(PrayerName.FAJR, offsets.fajr, schedule.fajrMillis),
        Triple(PrayerName.SUNRISE, offsets.sunrise, schedule.sunriseMillis),
        Triple(PrayerName.DHUHR, offsets.dhuhr, schedule.dhuhrMillis),
        Triple(PrayerName.ASR, offsets.asr, schedule.asrMillis),
        Triple(PrayerName.MAGHRIB, offsets.maghrib, schedule.maghribMillis),
        Triple(PrayerName.ISHA, offsets.isha, schedule.ishaMillis)
    )

    fun openMatchTimePicker(prayer: PrayerName, currentOffset: Int, currentMillis: Long) {
        val cal = java.util.Calendar.getInstance(appTz).apply { timeInMillis = currentMillis }
        val baseHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val baseMin = cal.get(java.util.Calendar.MINUTE)
        android.app.TimePickerDialog(
            context,
            { _, pickedHour, pickedMin ->
                val curTotal = baseHour * 60 + baseMin
                val pickedTotal = pickedHour * 60 + pickedMin
                var delta = pickedTotal - curTotal
                if (delta > 720) delta -= 1440
                if (delta < -720) delta += 1440
                onChangeOffset(prayer, (currentOffset + delta).coerceIn(-120, 120))
            },
            baseHour,
            baseMin,
            is24Hour
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = L10n.pick(lang, "تخصيص وتصليح أوقات الصلوات", "Customize & Fix Prayer Times"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = L10n.pick(
                        lang,
                        "عدّل أي صلاة بـ ±1 / ±15 دقيقة، أو اضغط على الساعة لمطابقة وقت مسجدك بدقة (حتى ±120 دقيقة).",
                        "Nudge any prayer by ±1 / ±15 min, or tap the time to match your mosque clock exactly (up to ±120 min)."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Timezone mismatch diagnostic + 1-tap fix
                if (tzDiffMinutes != 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x28F59E0B))
                            .border(1.dp, Color(0x88F59E0B), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Warning, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "فرق توقيت ${tzDiffMinutes} دقيقة بين التطبيق والهاتف!",
                                    "Timezone mismatch: ${tzDiffMinutes} min vs device!"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24)
                            )
                        }
                        Text(
                            text = L10n.pick(lang, "التطبيق: $appTimezoneId · الجهاز: $deviceTz", "App: $appTimezoneId · Device: $deviceTz"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onFixTimezone,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(L10n.pick(lang, "إصلاح المنطقة الزمنية تلقائياً", "Auto-Fix to Device Timezone"))
                        }
                    }
                }

                // Per-prayer customizer rows
                rows.forEach { (prayer, value, millis) ->
                    val formattedTime = L10n.formatPrayerTime(millis, appTimezoneId, lang, is24Hour)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = L10n.prayerName(prayer, lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${if (value > 0) "+" else ""}$value ${L10n.pick(lang, "دقيقة", "min")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (value != 0) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // Tappable live clock time to match mosque clock exactly
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(noorColors.goldAccent.copy(alpha = 0.14f))
                                    .border(0.9.dp, noorColors.goldAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .clickable { openMatchTimePicker(prayer, value, millis) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("prayer_match_time_${prayer.key}")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Schedule, null, tint = noorColors.goldAccent, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = noorColors.goldAccent
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { onChangeOffset(prayer, value - 15) }) {
                                Text("-15", fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { onChangeOffset(prayer, value - 1) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease 1 min")
                            }
                            if (value != 0) {
                                TextButton(onClick = { onChangeOffset(prayer, 0) }) {
                                    Text("0", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            IconButton(onClick = { onChangeOffset(prayer, value + 1) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase 1 min")
                            }
                            TextButton(onClick = { onChangeOffset(prayer, value + 15) }) {
                                Text("+15", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Quick actions: Calculation method + Reset All
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCalcMethod,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "طريقة الحساب", "Method"), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onResetAll,
                        enabled = hasAnyOffset,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "تصفير الكل", "Reset All"), maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "حفظ", "Done"))
            }
        }
    )
}

@Composable
private fun IqamahScheduleDialog(
    lang: AppLanguage,
    current: IqamahDelays,
    onSave: (IqamahDelays) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(current) { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(L10n.pick(lang, "جدول الإقامة في مسجدك", "Mosque Iqamah Schedule")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(L10n.pick(lang, "عرض أوقات الإقامة", "Show Iqamah Times"), style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = draft.enabled,
                        onCheckedChange = { draft = draft.copy(enabled = it) }
                    )
                }
                OutlinedTextField(
                    value = draft.mosqueName,
                    onValueChange = { draft = draft.copy(mosqueName = it) },
                    label = { Text(L10n.pick(lang, "اسم المسجد (اختياري)", "Mosque Name (Optional)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val rows = listOf(
                    PrayerName.FAJR to draft.fajr,
                    PrayerName.DHUHR to draft.dhuhr,
                    PrayerName.ASR to draft.asr,
                    PrayerName.MAGHRIB to draft.maghrib,
                    PrayerName.ISHA to draft.isha
                )
                rows.forEach { (prayer, mins) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(L10n.prayerName(prayer, lang), style = MaterialTheme.typography.titleSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                val next = (mins - 1).coerceAtLeast(0)
                                draft = when (prayer) {
                                    PrayerName.FAJR -> draft.copy(fajr = next)
                                    PrayerName.DHUHR -> draft.copy(dhuhr = next)
                                    PrayerName.ASR -> draft.copy(asr = next)
                                    PrayerName.MAGHRIB -> draft.copy(maghrib = next)
                                    PrayerName.ISHA -> draft.copy(isha = next)
                                    PrayerName.SUNRISE -> draft
                                }
                            }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                            }
                            Text("+${mins}m", fontWeight = FontWeight.Bold)
                            IconButton(onClick = {
                                val next = (mins + 1).coerceAtMost(60)
                                draft = when (prayer) {
                                    PrayerName.FAJR -> draft.copy(fajr = next)
                                    PrayerName.DHUHR -> draft.copy(dhuhr = next)
                                    PrayerName.ASR -> draft.copy(asr = next)
                                    PrayerName.MAGHRIB -> draft.copy(maghrib = next)
                                    PrayerName.ISHA -> draft.copy(isha = next)
                                    PrayerName.SUNRISE -> draft
                                }
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) {
                Text(L10n.pick(lang, "حفظ", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إلغاء", "Cancel"))
            }
        }
    )
}
