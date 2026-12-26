package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.notifications.SunnahRemindersManager
import com.example.ui.components.FastingRemindersToggleCard
import com.example.ui.components.HijriOccasionCountdownCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.NoorSectionHeader
import com.example.ui.components.SelectedHijriDayCard
import com.example.ui.components.findNextSunnahFastDay
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.NoorViewModel
import java.util.Calendar

@Composable
fun HijriCalendarScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit,
    onOpenLaylatAlQadr: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val dashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()
    val noorColors = LocalNoorColors.current

    val context = LocalContext.current
    val initialCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH) + 1) } // 1..12
    var selectedGregDay by remember { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }
    var sunnahConfig by remember { mutableStateOf(SunnahRemindersManager.load(context)) }

    val monthCells = remember(displayYear, displayMonth, prefs.hijriAdjustmentDays) {
        HijriCalendarEngine.buildMonthCells(displayYear, displayMonth, prefs.hijriAdjustmentDays)
    }
    val upcomingOccasions = remember(prefs.hijriAdjustmentDays) {
        HijriCalendarEngine.getUpcomingOccasions(prefs.hijriAdjustmentDays)
    }
    val nextSunnahFast = remember(prefs.hijriAdjustmentDays) {
        findNextSunnahFastDay(prefs.hijriAdjustmentDays)
    }
    val selectedCell = remember(monthCells, selectedGregDay) {
        monthCells.firstOrNull { it.gregorianDay == selectedGregDay }
            ?: monthCells.firstOrNull { it.isToday }
            ?: monthCells.firstOrNull()
    }

    val firstCellDow = (monthCells.firstOrNull()?.dayOfWeek ?: Calendar.SUNDAY) - 1 // 0..6
    val gregMonths = when (lang) {
        AppLanguage.ARABIC -> HijriCalendarEngine.gregorianMonthsAr
        AppLanguage.UZBEK -> HijriCalendarEngine.gregorianMonthsUz
        AppLanguage.RUSSIAN -> HijriCalendarEngine.gregorianMonthsRu
        AppLanguage.ENGLISH -> HijriCalendarEngine.gregorianMonthsEn
    }
    val hijriMonths = when (lang) {
        AppLanguage.ARABIC -> HijriCalendarEngine.hijriMonthsAr
        AppLanguage.UZBEK -> HijriCalendarEngine.hijriMonthsUz
        AppLanguage.RUSSIAN -> HijriCalendarEngine.hijriMonthsRu
        AppLanguage.ENGLISH -> HijriCalendarEngine.hijriMonthsEn
    }
    val hijriSuffix = when (lang) {
        AppLanguage.ARABIC -> "هـ"
        AppLanguage.UZBEK -> "hijriy"
        AppLanguage.RUSSIAN -> "х."
        AppLanguage.ENGLISH -> "AH"
    }
    val monthHeaderTitle = "${gregMonths[(displayMonth - 1).coerceIn(0, 11)]} $displayYear"
    val hijriSpanTitle = remember(monthCells, lang) {
        val first = monthCells.firstOrNull()?.hijri
        val last = monthCells.lastOrNull()?.hijri
        if (first == null || last == null) ""
        else {
            val firstName = hijriMonths[(first.month - 1).coerceIn(0, 11)]
            val lastName = hijriMonths[(last.month - 1).coerceIn(0, 11)]
            if (first.month == last.month) {
                "$firstName ${first.year} $hijriSuffix"
            } else {
                "$firstName – $lastName ${last.year} $hijriSuffix"
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("hijri_calendar_screen"),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NoorScreenHeader(
                title = L10n.pick(lang, "التقويم الهجري الذكي", "Smart Hijri Calendar"),
                subtitle = HijriCalendarEngine.formatHijri(dashboard.hijriToday, lang),
                onBack = onBack
            )
        }

        // Next Major Occasion Countdown & Nearest Sunnah Fast Hero Card
        item(key = "hijri_occasion_hero") {
            HijriOccasionCountdownCard(
                nextOccasion = upcomingOccasions.firstOrNull(),
                nextFast = nextSunnahFast,
                lang = lang,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Laylat al-Qadr Authentic Signs Observatory Shortcut
        item(key = "hijri_laylat_al_qadr_entry") {
            val isRamadan = dashboard.hijriToday.month == 9
            val daysToRamadan = remember(dashboard.hijriToday) {
                com.example.domain.qadr.LaylatAlQadrSignsEngine.daysUntilRamadan(dashboard.hijriToday)
            }
            LiquidGlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("calendar_laylat_al_qadr_card"),
                goldBorder = isRamadan,
                onClick = onOpenLaylatAlQadr,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = L10n.pick(lang, "رصد علامات ليلة القدر", "Laylat al-Qadr Signs Observatory"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        Text(
                            text = if (isRamadan) {
                                L10n.pick(
                                    lang,
                                    "تحليل حي للعلامات المأثورة والطقس والفلك في العشر الأواخر",
                                    "Live Hadith signs, weather & lunar analysis for the Last 10 Nights"
                                )
                            } else {
                                L10n.pick(
                                    lang,
                                    "متبقٍ نحو $daysToRamadan يوماً لرمضان • اضغط لمعاينة الليلة الحالية",
                                    "~$daysToRamadan days to Ramadan • Tap for tonight's live preview"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = L10n.pick(lang, "فتح مرصد ليلة القدر", "Open Laylat al-Qadr Observatory"),
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Exact This-Month White Days (13, 14, 15) Banner — prominently surfaces Rajab & Sacred Months
        item(key = "hijri_white_days_banner") {
            val whiteDays = remember(prefs.hijriAdjustmentDays) {
                HijriCalendarEngine.getCurrentOrNextWhiteDays(prefs.hijriAdjustmentDays)
            }
            if (whiteDays.isNotEmpty()) {
                val first = whiteDays.first()
                val sacred = HijriCalendarEngine.isSacredMonth(first.hijri.month)
                val shortFmt = remember { java.text.SimpleDateFormat("EEE d MMM", java.util.Locale.getDefault()) }
                LiquidGlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    goldBorder = true,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "الأيام البيض القادمة: ١٣، ١٤، ١٥ ${first.hijri.monthNameAr}",
                                    "Upcoming White Days: 13, 14, 15 ${first.hijri.monthNameEn}"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    if (sacred) "صيام سُنّة مؤكدة في شهر حرام (الأشهر الحرم)"
                                    else "صيام ثلاثة أيام من كل شهر هجري (كصيام الدهر)",
                                    if (sacred) "Verified Sunnah fast during a Sacred Month"
                                    else "Verified monthly Sunnah fast (3 White Days)"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = when (first.daysFromToday) {
                                0 -> L10n.pick(lang, "اليوم", "Today")
                                1 -> L10n.pick(lang, "غداً", "Tomorrow")
                                else -> L10n.pick(lang, "بعد ${first.daysFromToday} ي", "In ${first.daysFromToday}d")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldBright
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        whiteDays.forEach { wd ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(noorColors.goldAccent.copy(alpha = 0.14f))
                                    .border(0.8.dp, noorColors.goldAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .clickable {
                                        displayYear = wd.gregorian.get(Calendar.YEAR)
                                        displayMonth = wd.gregorian.get(Calendar.MONTH) + 1
                                        selectedGregDay = wd.gregorian.get(Calendar.DAY_OF_MONTH)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${wd.hijri.day} ${wd.hijri.monthNameAr}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.goldAccent
                                )
                                Text(
                                    text = shortFmt.format(wd.gregorian.time),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Manual Hijri Date Adjustment (-2 .. +2 days) & Astronomical vs Announced Crescent Note
        item {
            LiquidGlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.pick(lang, "تعديل التاريخ الهجري يدوياً", "Hijri Date Adjustment"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                if (prefs.hijriAdjustmentDays == 0) "حساب فلكي (أم القرى) — قد يختلف بيوم عن الرؤية الشرعية الرسمية"
                                else "معدّل (${if (prefs.hijriAdjustmentDays > 0) "+" else ""}${prefs.hijriAdjustmentDays} يوم) لمطابقة إعلان رؤية الهلال",
                                if (prefs.hijriAdjustmentDays == 0) "Calculated (Umm al-Qura) — official crescent sighting may vary ±1 day"
                                else "Adjusted (${if (prefs.hijriAdjustmentDays > 0) "+" else ""}${prefs.hijriAdjustmentDays}d) to match official crescent announcement"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.setHijriAdjustment(prefs.hijriAdjustmentDays - 1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease day")
                        }
                        Text(
                            text = "${if (prefs.hijriAdjustmentDays > 0) "+" else ""}${prefs.hijriAdjustmentDays}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        IconButton(onClick = { viewModel.setHijriAdjustment(prefs.hijriAdjustmentDays + 1) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase day")
                        }
                    }
                }
            }
        }

        // Monthly Dual Calendar Grid
        item {
            LiquidGlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                strong = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (displayMonth == 1) {
                            displayMonth = 12
                            displayYear -= 1
                        } else displayMonth -= 1
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = hijriSpanTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        Text(
                            text = monthHeaderTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        if (displayMonth == 12) {
                            displayMonth = 1
                            displayYear += 1
                        } else displayMonth += 1
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Weekday headers
                val shortDays = when (lang) {
                    AppLanguage.ARABIC -> listOf("أح", "إث", "ثل", "أر", "خم", "جم", "سب")
                    AppLanguage.UZBEK -> listOf("Ya", "Du", "Se", "Ch", "Pa", "Ju", "Sh")
                    AppLanguage.RUSSIAN -> listOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
                    AppLanguage.ENGLISH -> listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    shortDays.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val totalSlots = firstCellDow + monthCells.size
                val rows = (totalSlots + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val idx = r * 7 + c - firstCellDow
                                if (idx !in monthCells.indices) {
                                    Spacer(modifier = Modifier.weight(1f))
                                } else {
                                    val cell = monthCells[idx]
                                    val isSelected = selectedCell?.gregorianDay == cell.gregorianDay
                                    val isMonOrThu = cell.dayOfWeek == Calendar.MONDAY || cell.dayOfWeek == Calendar.THURSDAY
                                    val hasOccasion = !cell.occasionNameAr.isNullOrBlank()
                                    val bg = when {
                                        cell.isToday -> MaterialTheme.colorScheme.primary
                                        hasOccasion -> GoldBright.copy(alpha = 0.24f)
                                        cell.isRamadan -> noorColors.goldAccent.copy(alpha = 0.16f)
                                        cell.isWhiteDay -> Color(0xFF94A3B8).copy(alpha = 0.22f)
                                        cell.isMonthStart -> noorColors.goldAccent.copy(alpha = 0.18f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                                    }
                                    val fg = if (cell.isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    val borderCol = when {
                                        isSelected -> GoldBright
                                        hasOccasion && !cell.isToday -> GoldBright.copy(alpha = 0.72f)
                                        cell.isSunnahFastDay && !cell.isToday -> EmeraldBright.copy(alpha = 0.45f)
                                        else -> Color.Transparent
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bg)
                                            .border(if (isSelected) 1.6.dp else 1.dp, borderCol, RoundedCornerShape(12.dp))
                                            .clickable { selectedGregDay = cell.gregorianDay }
                                            .padding(vertical = 5.dp)
                                            .testTag("hijri_day_cell_${cell.gregorianDay}"),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = cell.hijri.day.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = fg
                                        )
                                        Text(
                                            text = cell.gregorianDay.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg.copy(alpha = 0.7f)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (hasOccasion || cell.isLaylatAlQadrNight) {
                                                Box(Modifier.size(4.dp).clip(CircleShape).background(GoldBright))
                                            }
                                            if (cell.isWhiteDay) {
                                                Box(Modifier.size(4.dp).clip(CircleShape).background(Color(0xFFE2E8F0)))
                                            }
                                            if (isMonOrThu && !cell.isRamadan) {
                                                Box(Modifier.size(4.dp).clip(CircleShape).background(EmeraldBright))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LegendDot(MaterialTheme.colorScheme.primary, L10n.pick(lang, "اليوم", "Today"))
                    LegendDot(Color(0xFFE2E8F0), L10n.pick(lang, "الأيام البيض", "White Days"))
                    LegendDot(EmeraldBright, L10n.pick(lang, "إثنين/خميس", "Mon/Thu"))
                    LegendDot(GoldBright, L10n.pick(lang, "مناسبة/رمضان", "Occasion"))
                }
            }
        }

        // Selected Day Interactive Details
        if (selectedCell != null) {
            item(key = "hijri_selected_day_detail") {
                SelectedHijriDayCard(
                    cell = selectedCell,
                    lang = lang,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Optional Fasting Eve Reminder Toggles
        item(key = "hijri_fasting_reminders") {
            FastingRemindersToggleCard(
                whiteDaysEnabled = sunnahConfig.whiteDaysFastingEnabled,
                monThuEnabled = sunnahConfig.monThuFastingEnabled,
                onToggleWhiteDays = { enabled ->
                    val updated = sunnahConfig.copy(whiteDaysFastingEnabled = enabled)
                    sunnahConfig = updated
                    SunnahRemindersManager.saveAndSchedule(context, updated, lang, prefs.hijriAdjustmentDays)
                    viewModel.showBannerMessage(
                        if (enabled) L10n.pick(lang, "تم تفعيل تذكير صيام الأيام البيض", "White Days fasting reminder enabled")
                        else L10n.pick(lang, "تم إيقاف تذكير الأيام البيض", "White Days fasting reminder disabled")
                    )
                },
                onToggleMonThu = { enabled ->
                    val updated = sunnahConfig.copy(monThuFastingEnabled = enabled)
                    sunnahConfig = updated
                    SunnahRemindersManager.saveAndSchedule(context, updated, lang, prefs.hijriAdjustmentDays)
                    viewModel.showBannerMessage(
                        if (enabled) L10n.pick(lang, "تم تفعيل تذكير صيام الإثنين والخميس", "Mon/Thu fasting reminder enabled")
                        else L10n.pick(lang, "تم إيقاف تذكير الإثنين والخميس", "Mon/Thu fasting reminder disabled")
                    )
                },
                lang = lang,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Interactive Hijri <-> Gregorian Date Converter
        item {
            HijriDateConverterCard(
                isAr = isAr,
                initialHijri = dashboard.hijriToday,
                dayAdjustment = prefs.hijriAdjustmentDays
            )
        }

        // Recommended Fasting Days Info Card
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = L10n.pick(lang, "الأيام المستحب صيامها", "Recommended Fasting Days"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "• الأيام البيض (١٣، ١٤، ١٥) من كل شهر هجري.\n• يوما الإثنين والخميس من كل أسبوع.\n• يوم عاشوراء (١٠ محرم) ويوم عرفة (٩ ذو الحجة).",
                        "• The White Days (13th, 14th, 15th) of every Hijri month.\n• Mondays and Thursdays each week.\n• Day of Ashura (10 Muharram) and Day of Arafah (9 Dhu al-Hijjah)."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Upcoming Islamic Occasions
        item {
            NoorSectionHeader(
                title = L10n.pick(lang, "المناسبات الإسلامية القادمة", "Upcoming Islamic Occasions"),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        items(upcomingOccasions) { occ ->
            val hMonthName = hijriMonths[(occ.hijriMonth - 1).coerceIn(0, 11)]
            LiquidGlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Event, null, tint = noorColors.goldAccent)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, occ.nameAr, occ.nameEn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${occ.hijriDay} $hMonthName",
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(lang, occ.descriptionAr, occ.descriptionEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (occ.daysUntil == 0) L10n.pick(lang, "اليوم", "Today")
                        else L10n.pick(lang, "بعد ${occ.daysUntil} ي", "${occ.daysUntil}d", "${occ.daysUntil} kun", "${occ.daysUntil} дн."),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HijriDateConverterCard(
    isAr: Boolean,
    initialHijri: com.example.domain.model.HijriDateModel,
    dayAdjustment: Int
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    var hijriToGregMode by remember { mutableStateOf(true) }

    var hYear by remember { mutableIntStateOf(initialHijri.year) }
    var hMonth by remember { mutableIntStateOf(initialHijri.month) }
    var hDay by remember { mutableIntStateOf(initialHijri.day) }

    val nowCal = remember { Calendar.getInstance() }
    var gYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var gMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH) + 1) }
    var gDay by remember { mutableIntStateOf(nowCal.get(Calendar.DAY_OF_MONTH)) }

    LiquidGlassCard(
        modifier = Modifier.padding(horizontal = 16.dp),
        goldBorder = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = L10n.pick(lang, "محوّل التاريخ الهجري والميلادي", "Hijri ↔ Gregorian Converter"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = noorColors.goldAccent
            )
            LiquidGlassChip(
                label = if (hijriToGregMode) L10n.pick(lang, "هجري ← ميلادي", "Hijri → Greg")
                else L10n.pick(lang, "ميلادي ← هجري", "Greg → Hijri"),
                selected = true,
                icon = Icons.Rounded.SwapHoriz,
                onClick = { hijriToGregMode = !hijriToGregMode }
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (hijriToGregMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DateStepper(L10n.pick(lang, "اليوم", "Day"), hDay, { hDay = (hDay - 1).coerceAtLeast(1) }, { hDay = (hDay + 1).coerceAtMost(30) })
                DateStepper(L10n.pick(lang, "الشهر", "Month"), hMonth, { hMonth = if (hMonth <= 1) 12 else hMonth - 1 }, { hMonth = if (hMonth >= 12) 1 else hMonth + 1 })
                DateStepper(L10n.pick(lang, "السنة", "Year"), hYear, { hYear = (hYear - 1).coerceAtLeast(1350) }, { hYear = (hYear + 1).coerceAtMost(1550) })
            }
            Spacer(modifier = Modifier.height(10.dp))
            val converted = remember(hYear, hMonth, hDay, dayAdjustment) {
                HijriCalendarEngine.hijriToGregorian(hYear, hMonth, hDay, dayAdjustment)
            }
            Text(
                text = HijriCalendarEngine.formatGregorian(converted, lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.goldAccent,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DateStepper(L10n.pick(lang, "اليوم", "Day"), gDay, { gDay = (gDay - 1).coerceAtLeast(1) }, { gDay = (gDay + 1).coerceAtMost(28) })
                DateStepper(L10n.pick(lang, "الشهر", "Month"), gMonth, { gMonth = if (gMonth <= 1) 12 else gMonth - 1 }, { gMonth = if (gMonth >= 12) 1 else gMonth + 1 })
                DateStepper(L10n.pick(lang, "السنة", "Year"), gYear, { gYear = (gYear - 1).coerceAtLeast(1950) }, { gYear = (gYear + 1).coerceAtMost(2100) })
            }
            Spacer(modifier = Modifier.height(10.dp))
            val converted = remember(gYear, gMonth, gDay, dayAdjustment) {
                HijriCalendarEngine.gregorianToHijri(gYear, gMonth, gDay, dayAdjustment)
            }
            Text(
                text = HijriCalendarEngine.formatHijri(converted, lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.goldAccent,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DateStepper(
    label: String,
    value: Int,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDec, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(16.dp))
            }
            Text(value.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            IconButton(onClick = onInc, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", modifier = Modifier.size(16.dp))
            }
        }
    }
}
