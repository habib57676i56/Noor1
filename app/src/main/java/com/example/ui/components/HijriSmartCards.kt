package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.calendar.CalendarDayCell
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.IslamicOccasion
import com.example.ui.i18n.L10n
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import java.util.Calendar

data class NextSunnahFastInfo(
    val daysUntil: Int,
    val labelAr: String,
    val labelEn: String
)

/**
 * Finds the nearest upcoming Sunnah fast day (White Days 13-15, Monday, or Thursday,
 * skipping Eid & Ramadan) within the next 35 days.
 */
fun findNextSunnahFastDay(dayAdjustment: Int): NextSunnahFastInfo? {
    val base = Calendar.getInstance()
    for (offset in 0..35) {
        val probe = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
        val dow = probe.get(Calendar.DAY_OF_WEEK)
        val hijri = HijriCalendarEngine.gregorianToHijri(
            probe.get(Calendar.YEAR),
            probe.get(Calendar.MONTH) + 1,
            probe.get(Calendar.DAY_OF_MONTH),
            dayAdjustment
        )
        val isEid = (hijri.month == 10 && hijri.day == 1) || (hijri.month == 12 && hijri.day in 10..13)
        if (isEid || hijri.month == 9) continue

        val isArafah = hijri.month == 12 && hijri.day == 9
        val isAshura = hijri.month == 1 && hijri.day in 9..10
        val isWhite = hijri.day in 13..15
        val isMonThu = dow == Calendar.MONDAY || dow == Calendar.THURSDAY

        if (isArafah || isAshura || isWhite || isMonThu) {
            val (ar, en) = when {
                isArafah -> "يوم عرفة (٩ ذو الحجة)" to "Day of Arafah"
                isAshura -> if (hijri.day == 10) "يوم عاشوراء" to "Day of Ashura" else "يوم تاسوعاء" to "Day of Tasu'a"
                isWhite -> "الأيام البيض (${hijri.day} ${hijri.monthNameAr})" to "White Day (${hijri.day} ${hijri.monthNameEn})"
                dow == Calendar.MONDAY -> "صيام الإثنين" to "Monday Fast"
                else -> "صيام الخميس" to "Thursday Fast"
            }
            return NextSunnahFastInfo(daysUntil = offset, labelAr = ar, labelEn = en)
        }
    }
    return null
}

/**
 * Hero countdown card showing the next major Islamic occasion + next Sunnah fast chip.
 */
@Composable
fun HijriOccasionCountdownCard(
    nextOccasion: IslamicOccasion?,
    nextFast: NextSunnahFastInfo?,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    if (nextOccasion == null && nextFast == null) return

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hijri_occasion_countdown_card"),
        strong = true,
        goldBorder = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        if (nextOccasion != null) {
            val hMonthName = HijriCalendarEngine.hijriMonthName(nextOccasion.hijriMonth, lang)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.radialGradient(
                                    listOf(GoldBright.copy(alpha = 0.34f), GoldPrimary.copy(alpha = 0.14f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GoldBright, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "المناسبة الإسلامية القادمة", "Next Islamic Occasion"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = L10n.pick(lang, nextOccasion.nameAr, nextOccasion.nameEn),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = noorColors.goldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${nextOccasion.hijriDay} $hMonthName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(GoldPrimary.copy(alpha = 0.20f))
                        .border(1.dp, GoldBright.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (nextOccasion.daysUntil == 0) L10n.pick(lang, "اليوم", "Today") else "${nextOccasion.daysUntil}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldBright
                    )
                    if (nextOccasion.daysUntil > 0) {
                        Text(
                            text = L10n.pick(lang, "يوم", "days"),
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.goldAccent
                        )
                    }
                }
            }
        }

        if (nextFast != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldPrimary.copy(alpha = 0.16f))
                    .border(0.9.dp, EmeraldBright.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(lang, "أقرب صيام سنة: ${nextFast.labelAr}", "Next Sunnah Fast: ${nextFast.labelEn}"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = when (nextFast.daysUntil) {
                        0 -> L10n.pick(lang, "اليوم", "Today")
                        1 -> L10n.pick(lang, "غداً", "Tomorrow")
                        else -> L10n.pick(lang, "بعد ${nextFast.daysUntil} ي", "In ${nextFast.daysUntil}d")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldBright
                )
            }
        }
    }
}

/**
 * Interactive selected day details card shown cleanly right beneath the dual Hijri grid.
 */
@Composable
fun SelectedHijriDayCard(
    cell: CalendarDayCell,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val cal = Calendar.getInstance().apply {
        set(cell.gregorianYear, cell.gregorianMonth - 1, cell.gregorianDay)
    }
    val isMonOrThu = cell.dayOfWeek == Calendar.MONDAY || cell.dayOfWeek == Calendar.THURSDAY
    val isEid = (cell.hijri.month == 10 && cell.hijri.day == 1) ||
        (cell.hijri.month == 12 && cell.hijri.day in 10..13)

    val tags = buildList {
        if (cell.isRamadan) add(L10n.pick(lang, "رمضان المبارك", "Ramadan") to GoldBright)
        if (cell.isLaylatAlQadrNight) add(L10n.pick(lang, "ليلة وترية مرجوة", "Odd Night") to GoldBright)
        if (cell.isWhiteDay) add(L10n.pick(lang, "الأيام البيض 🌕", "White Day 🌕") to Color(0xFFE2E8F0))
        if (isMonOrThu && !cell.isRamadan && !isEid) add(L10n.pick(lang, "صيام الإثنين/الخميس", "Mon/Thu Fast") to EmeraldBright)
        if (isEid) add(L10n.pick(lang, "يوم عيد (يحرم صيامه)", "Eid (No Fasting)") to Color(0xFFF59E0B))
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hijri_selected_day_card"),
        goldBorder = !cell.occasionNameAr.isNullOrBlank() || cell.isRamadan,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(EmeraldPrimary.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = HijriCalendarEngine.formatHijri(cell.hijri, lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = noorColors.goldAccent
                )
                Text(
                    text = HijriCalendarEngine.formatGregorian(cal, lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!cell.occasionNameAr.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "★ " + L10n.pick(lang, cell.occasionNameAr, cell.occasionNameEn.orEmpty()),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = GoldBright
            )
        }
        if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                tags.take(3).forEach { (label, color) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(color.copy(alpha = 0.14f))
                            .border(0.8.dp, color.copy(alpha = 0.42f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact toggles directly in HijriCalendarScreen to enable/disable optional fasting eve reminders.
 */
@Composable
fun FastingRemindersToggleCard(
    whiteDaysEnabled: Boolean,
    monThuEnabled: Boolean,
    onToggleWhiteDays: (Boolean) -> Unit,
    onToggleMonThu: (Boolean) -> Unit,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hijri_fasting_reminders_card"),
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = L10n.pick(lang, "تذكير الصيام الاختياري (مساء اليوم السابق)", "Optional Fasting Reminders (Eve)"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = noorColors.goldAccent
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (whiteDaysEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = null,
                    tint = if (whiteDaysEnabled) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = L10n.pick(lang, "تذكير الأيام البيض (١٣، ١٤، ١٥)", "White Days Eve (13–15 Hijri)"),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Switch(
                checked = whiteDaysEnabled,
                onCheckedChange = onToggleWhiteDays,
                modifier = Modifier.testTag("hijri_toggle_white_days")
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (monThuEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = null,
                    tint = if (monThuEnabled) EmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = L10n.pick(lang, "تذكير صيام الإثنين والخميس", "Monday & Thursday Eve"),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Switch(
                checked = monThuEnabled,
                onCheckedChange = onToggleMonThu,
                modifier = Modifier.testTag("hijri_toggle_mon_thu")
            )
        }
    }
}
