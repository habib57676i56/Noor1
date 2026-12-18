package com.example.ui.components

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbTwilight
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.db.DailyActivityEntity
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import com.example.ui.i18n.L10n
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import java.util.Calendar
import java.util.Locale

private data class StarBadge(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val icon: ImageVector,
    val unlocked: Boolean
)

/**
 * Luminous monthly consistency star-map heatmap + calm milestone badges derived strictly
 * from real logged [DailyActivityEntity] rows.
 */
@Composable
fun MonthlyStarMapCard(
    activities: List<DailyActivityEntity>,
    currentStreakDays: Int,
    todayKey: String,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val initialCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH) + 1) } // 1..12
    var selectedDateKey by remember { mutableStateOf<String?>(todayKey) }

    val activityMap = remember(activities) {
        activities.associateBy { it.dateKey }
    }

    val monthMeta = remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0..6 (Sun..Sat)
        daysInMonth to firstDow
    }
    val (daysInMonth, firstDow) = monthMeta

    val monthKeys = remember(displayYear, displayMonth, daysInMonth) {
        (1..daysInMonth).map { day ->
            String.format(Locale.US, "%04d-%02d-%02d", displayYear, displayMonth, day)
        }
    }

    val monthStats = remember(monthKeys, activityMap) {
        var activeDays = 0
        var goldenDays = 0
        var longestRun = 0
        var currentRun = 0
        monthKeys.forEach { key ->
            val act = activityMap[key]
            val tier = starTierFor(act)
            if (tier >= 1) {
                activeDays += 1
                currentRun += 1
                if (currentRun > longestRun) longestRun = currentRun
            } else {
                currentRun = 0
            }
            if (tier >= 3) goldenDays += 1
        }
        Triple(activeDays, goldenDays, longestRun)
    }

    val fajrCountTotal = remember(activities) { activities.count { it.fajrPrayed } }
    val adhkarDaysTotal = remember(activities) { activities.count { it.adhkarCompleted > 0 } }
    val quranDaysTotal = remember(activities) { activities.count { it.quranVersesRead > 0 } }

    val badges = remember(currentStreakDays, fajrCountTotal, adhkarDaysTotal, quranDaysTotal, monthStats) {
        listOf(
            StarBadge("first_light", "بداية نور", "First Light", Icons.Rounded.Star, monthStats.first >= 1 || currentStreakDays >= 1),
            StarBadge("streak_7", "٧ أيام ثبات", "7-Day Streak", Icons.Rounded.AutoAwesome, currentStreakDays >= 7 || monthStats.third >= 7),
            StarBadge("fajr_guard", "أهل الفجر", "Fajr Dawn", Icons.Rounded.WbTwilight, fajrCountTotal >= 5),
            StarBadge("adhkar_keeper", "ذاكر بالقلب", "Adhkar Keeper", Icons.Rounded.Mosque, adhkarDaysTotal >= 5),
            StarBadge("quran_friend", "رفيق القرآن", "Quran Companion", Icons.Rounded.MenuBook, quranDaysTotal >= 5),
            StarBadge("golden_10", "١٠ نجوم ذهبية", "10 Golden Stars", Icons.Rounded.Star, monthStats.second >= 10)
        )
    }

    val monthLabel = "${HijriCalendarEngine.gregorianMonthName(displayMonth - 1, lang)} $displayYear"

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_star_map_card"),
        strong = true,
        goldBorder = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (displayMonth == 1) {
                        displayMonth = 12
                        displayYear -= 1
                    } else displayMonth -= 1
                    selectedDateKey = null
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(
                    text = L10n.pick(lang, "خريطة الالتزام الشهرية ✨", "Monthly Star Map ✨"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = noorColors.goldAccent
                )
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = {
                    if (displayMonth == 12) {
                        displayMonth = 1
                        displayYear += 1
                    } else displayMonth += 1
                    selectedDateKey = null
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Summary pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniStarStat(
                label = L10n.pick(lang, "أيام نشطة", "Active Days"),
                value = "${monthStats.first}",
                color = EmeraldBright,
                modifier = Modifier.weight(1f)
            )
            MiniStarStat(
                label = L10n.pick(lang, "نجوم ذهبية", "Golden Stars"),
                value = "${monthStats.second}",
                color = GoldBright,
                modifier = Modifier.weight(1f)
            )
            MiniStarStat(
                label = L10n.pick(lang, "أطول سلسلة", "Best Run"),
                value = "${monthStats.third}",
                color = noorColors.goldAccent,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Weekday labels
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Deep night sky box holding the glowing star tiles
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF071612),
                            Color(0xFF0D231C)
                        )
                    )
                )
                .border(1.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                .padding(8.dp)
        ) {
            val totalSlots = firstDow + daysInMonth
            val rows = (totalSlots + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (c in 0 until 7) {
                            val idx = r * 7 + c - firstDow
                            if (idx !in monthKeys.indices) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val dayNum = idx + 1
                                val dateKey = monthKeys[idx]
                                val act = activityMap[dateKey]
                                val tier = starTierFor(act)
                                val isToday = dateKey == todayKey
                                val isSelected = dateKey == selectedDateKey

                                StarDayCell(
                                    dayNum = dayNum,
                                    tier = tier,
                                    isToday = isToday,
                                    isSelected = isSelected,
                                    onClick = { selectedDateKey = dateKey },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("star_map_day_$dayNum")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected day details strip
        val selKey = selectedDateKey
        if (selKey != null) {
            val selAct = activityMap[selKey]
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldPrimary.copy(alpha = 0.14f))
                    .border(0.8.dp, GoldPrimary.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("star_map_selected_detail"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selKey,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                val prayers = selAct?.prayersCompletedCount ?: 0
                val adhkar = selAct?.adhkarCompleted ?: 0
                val quran = selAct?.quranVersesRead ?: 0
                val tasbih = selAct?.tasbihCount ?: 0
                Text(
                    text = if (selAct == null || starTierFor(selAct) == 0) {
                        L10n.pick(lang, "لا توجد عبادات مسجلة بعد", "No logged activity yet")
                    } else {
                        L10n.pick(
                            lang,
                            "صلاة $prayers/5 · أذكار $adhkar · آيات $quran · تسبيح $tasbih",
                            "$prayers/5 prayers · $adhkar adhkar · $quran ayahs · $tasbih tasbih"
                        )
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Calm star badges row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(badges, key = { it.id }) { badge ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (badge.unlocked) GoldPrimary.copy(alpha = 0.20f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                        )
                        .border(
                            0.9.dp,
                            if (badge.unlocked) GoldBright.copy(alpha = 0.65f)
                            else Color.Transparent,
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = badge.icon,
                        contentDescription = null,
                        tint = if (badge.unlocked) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = L10n.pick(lang, badge.titleAr, badge.titleEn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Normal,
                        color = if (badge.unlocked) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStarStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
            .padding(vertical = 7.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StarDayCell(
    dayNum: Int,
    tier: Int,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isSelected -> GoldBright
        isToday -> EmeraldBright.copy(alpha = 0.85f)
        tier >= 3 -> GoldPrimary.copy(alpha = 0.45f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when (tier) {
                    3 -> GoldPrimary.copy(alpha = 0.26f)
                    2 -> EmeraldPrimary.copy(alpha = 0.34f)
                    1 -> EmeraldPrimary.copy(alpha = 0.16f)
                    else -> Color.White.copy(alpha = 0.04f)
                }
            )
            .border(if (isSelected || isToday) 1.4.dp else 0.7.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (tier >= 1) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val glowColor = when (tier) {
                    3 -> GoldBright
                    2 -> EmeraldBright
                    else -> EmeraldBright.copy(alpha = 0.55f)
                }
                val glowAlpha = when (tier) {
                    3 -> 0.52f
                    2 -> 0.32f
                    else -> 0.18f
                }
                val center = Offset(size.width * 0.5f, size.height * 0.30f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
                        center = center,
                        radius = size.minDimension * 0.55f
                    ),
                    radius = size.minDimension * 0.55f,
                    center = center
                )
                drawCircle(
                    color = if (tier == 3) Color(0xFFFFFBE8) else glowColor,
                    radius = (if (tier == 3) 2.5.dp else 1.8.dp).toPx(),
                    center = center
                )
            }
        }
        Text(
            text = dayNum.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (tier >= 2 || isToday) FontWeight.Bold else FontWeight.Normal,
            color = when {
                tier >= 3 -> Color(0xFFFFF6D6)
                tier >= 1 -> Color.White
                else -> Color.White.copy(alpha = 0.42f)
            },
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

private fun starTierFor(act: DailyActivityEntity?): Int {
    if (act == null) return 0
    val score = act.prayersCompletedCount * 2 +
        (if (act.adhkarCompleted > 0) 2 else 0) +
        (if (act.quranVersesRead > 0) 2 else 0) +
        (if (act.tasbihCount >= 10) 1 else 0)
    return when {
        act.prayersCompletedCount >= 5 || score >= 10 -> 3 // Glowing Golden Star
        score >= 5 -> 2 // Radiant Emerald Star
        score >= 1 -> 1 // Soft Emerald Twinkle
        else -> 0
    }
}
