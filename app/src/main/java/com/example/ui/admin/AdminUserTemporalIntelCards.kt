package com.example.ui.admin

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.analytics.AppOpenChronicleTracker
import com.example.data.cloud.UserAccountDoc
import com.example.ui.components.Icon
import com.example.domain.model.AppLanguage
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// Shared Real Temporal Helpers (100% deterministic from actual timestamps)
// ─────────────────────────────────────────────────────────────────────────────

internal data class HourArchetype(
    val labelAr: String,
    val labelEn: String,
    val color: Color
)

internal fun resolveHourArchetype(epochMs: Long): HourArchetype {
    val hour = Calendar.getInstance().apply { timeInMillis = epochMs }.get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 3..5 -> HourArchetype("سحر وفجر", "Dawn/Suhoor", Color(0xFF38BDF8))
        in 6..11 -> HourArchetype("صباحي", "Morning", AdminPalette.AccentEmerald)
        in 12..14 -> HourArchetype("ظهيري", "Midday", AdminPalette.GoldLuxe)
        in 15..17 -> HourArchetype("عصري", "Afternoon", AdminPalette.AccentAmber)
        in 18..21 -> HourArchetype("مسائي", "Evening", AdminPalette.AccentIndigo)
        else -> HourArchetype("قيامي ليلي", "Night/Qiyam", Color(0xFFC084FC))
    }
}

internal fun weekdayShortNames(lang: AppLanguage): List<String> =
    if (lang.isRtl) listOf("أح", "إث", "ثل", "أر", "خم", "جم", "سب")
    else listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

internal fun weekdayFullName(epochMs: Long, lang: AppLanguage): String {
    val idx = (Calendar.getInstance().apply { timeInMillis = epochMs }.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
    val ar = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    val en = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    return if (lang.isRtl) ar[idx] else en[idx]
}

internal fun formatExactDayHour(epochMs: Long, lang: AppLanguage, includeSeconds: Boolean = false): String {
    if (epochMs <= 0L) return L10n.pick(lang, "غير مسجل بعد", "Not recorded yet")
    val locale = if (lang.isRtl) Locale("ar") else Locale.US
    val pattern = if (includeSeconds) "EEE d MMM · hh:mm:ss a" else "EEE d MMM · hh:mm a"
    return SimpleDateFormat(pattern, locale).format(Date(epochMs))
}

internal fun formatClockHourLabel(hour: Int, lang: AppLanguage): String {
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val suffix = if (lang.isRtl) {
        if (hour < 12) "ص" else "م"
    } else {
        if (hour < 12) "AM" else "PM"
    }
    return "$h12 $suffix"
}

internal fun formatRelativeTimeAgo(epochMs: Long, nowMs: Long, lang: AppLanguage): String {
    if (epochMs <= 0L) return L10n.pick(lang, "غير معروف", "Unknown")
    val diffSec = ((nowMs - epochMs).coerceAtLeast(0L)) / 1000L
    return when {
        diffSec < 60L -> L10n.pick(lang, "الآن", "Just now")
        diffSec < 3600L -> {
            val m = diffSec / 60L
            L10n.pick(lang, "منذ $m د", "${m}m ago")
        }
        diffSec < 86_400L -> {
            val h = diffSec / 3600L
            val m = (diffSec % 3600L) / 60L
            L10n.pick(lang, "منذ ${h}س ${m}د", "${h}h ${m}m ago")
        }
        else -> {
            val d = diffSec / 86_400L
            L10n.pick(lang, "منذ $d يوم", "${d}d ago")
        }
    }
}

internal fun formatCompactDuration(seconds: Long, lang: AppLanguage): String {
    val s = seconds.coerceAtLeast(0L)
    return when {
        s < 60L -> L10n.pick(lang, "${s}ث", "${s}s")
        s < 3600L -> {
            val m = s / 60L
            val rem = s % 60L
            if (rem > 0L) L10n.pick(lang, "${m}د ${rem}ث", "${m}m ${rem}s")
            else L10n.pick(lang, "${m}د", "${m}m")
        }
        else -> {
            val h = s / 3600L
            val m = (s % 3600L) / 60L
            L10n.pick(lang, "${h}س ${m}د", "${h}h ${m}m")
        }
    }
}

internal fun computeWorshipVelocityPerDay(user: UserAccountDoc, nowMs: Long): Double {
    val createdMs = user.createdAt?.toDate()?.time ?: user.lastActiveAt?.toDate()?.time ?: nowMs
    val ageDays = ((nowMs - createdMs).coerceAtLeast(86_400_000L)).toDouble() / 86_400_000.0
    val totalActions = user.quranVersesRead + user.adhkarCompleted + user.audioPlays + user.tasbihCount
    return totalActions / ageDays
}

internal fun resolveUserBestLastSeenMs(user: UserAccountDoc): Long =
    user.lastActiveAt?.toDate()?.time ?: user.updatedAt?.toDate()?.time ?: user.createdAt?.toDate()?.time ?: 0L

// ─────────────────────────────────────────────────────────────────────────────
// 1) 24-HOUR RADIAL OPEN CLOCK DIAL + 7-DAY WEEKDAY HISTOGRAM
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AdminUserOpenClockDialCard(
    users: List<UserAccountDoc>,
    canExport: Boolean
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val chronicle by AppOpenChronicleTracker.snapshot.collectAsStateWithLifecycle()
    var mode by remember { mutableIntStateOf(0) } // 0 = Cloud lastActiveAt, 1 = Cloud createdAt, 2 = This Device Opens

    LaunchedEffect(Unit) {
        AppOpenChronicleTracker.ensureLoaded(context)
    }

    val (hourCounts, weekdayCounts, sampleCount) = remember(mode, users, chronicle) {
        when (mode) {
            0 -> {
                val h = IntArray(24)
                val w = IntArray(7)
                val cal = Calendar.getInstance()
                var count = 0
                users.forEach { u ->
                    val ts = resolveUserBestLastSeenMs(u)
                    if (ts > 0L) {
                        cal.timeInMillis = ts
                        h[cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)]++
                        w[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]++
                        count++
                    }
                }
                Triple(h, w, count)
            }
            1 -> {
                val h = IntArray(24)
                val w = IntArray(7)
                val cal = Calendar.getInstance()
                var count = 0
                users.forEach { u ->
                    val ts = u.createdAt?.toDate()?.time ?: 0L
                    if (ts > 0L) {
                        cal.timeInMillis = ts
                        h[cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)]++
                        w[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]++
                        count++
                    }
                }
                Triple(h, w, count)
            }
            else -> {
                Triple(chronicle.hourCounts, chronicle.weekdayCounts, chronicle.totalLifetimeOpens.toInt())
            }
        }
    }

    val maxHourVal = remember(hourCounts) { (hourCounts.maxOrNull() ?: 0).coerceAtLeast(1) }
    val peakHour = remember(hourCounts) {
        hourCounts.indices.maxByOrNull { hourCounts[it] } ?: 0
    }
    val peakWeekday = remember(weekdayCounts) {
        weekdayCounts.indices.maxByOrNull { weekdayCounts[it] } ?: 0
    }
    val dawnCount = remember(hourCounts) { (3..5).sumOf { hourCounts[it] } }
    val dawnPct = if (sampleCount > 0) ((dawnCount * 100f) / sampleCount).toInt() else 0
    val dayNames = remember(lang) { weekdayShortNames(lang) }
    val newestUser = remember(users) { users.maxByOrNull { resolveUserBestLastSeenMs(it) } }
    val oldestUser = remember(users) {
        users.filter { (it.createdAt?.toDate()?.time ?: 0L) > 0L }.minByOrNull { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
    }

    AdminPanelCard(
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.50f),
        modifier = Modifier.testTag("admin_user_open_clock_dial")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "ساعة الفتح الذهبية وبصمة الأيام", "24h Open-Clock & Weekday DNA"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "أي ساعة وأي يوم يُفتح فيها نور فعلياً", "Exact hour & weekday users actually open NOOR"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
                if (canExport) {
                    IconButton(
                        onClick = {
                            val report = buildString {
                                appendLine("NOOR Temporal Intelligence Report")
                                appendLine("Total cloud users tracked: ${users.size}")
                                appendLine("Device lifetime opens: ${chronicle.totalLifetimeOpens}")
                                appendLine("Peak hour: ${formatClockHourLabel(peakHour, AppLanguage.ENGLISH)} (${hourCounts[peakHour]} hits)")
                                appendLine("Peak weekday: ${dayNames[peakWeekday]} (${weekdayCounts[peakWeekday]} hits)")
                                appendLine("Dawn/Suhoor share (03-06h): $dawnPct%")
                                appendLine("Average device session: ${chronicle.avgDurationSec}s | Longest: ${chronicle.longestSessionSec}s")
                                appendLine()
                                appendLine("Cloud Users Exact Last-Open:")
                                users.sortedByDescending { resolveUserBestLastSeenMs(it) }.take(30).forEach { u ->
                                    val ts = resolveUserBestLastSeenMs(u)
                                    appendLine("- ${u.displayName.ifBlank { u.email }} | ${formatExactDayHour(ts, AppLanguage.ENGLISH, true)} | ${u.cityName}")
                                }
                            }
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            context.startActivity(Intent.createChooser(share, "NOOR Open-Time Report"))
                        }
                    ) {
                        Icon(
                            Icons.Rounded.IosShare,
                            contentDescription = L10n.pick(lang, "تصدير التقرير الزمني", "Export temporal report"),
                            tint = AdminPalette.GoldLuxe,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Source switcher pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val modes = listOf(
                    0 to L10n.pick(lang, "آخر فتح", "Last Open"),
                    1 to L10n.pick(lang, "التسجيل", "Joined"),
                    2 to L10n.pick(lang, "هذا الجهاز", "This Device")
                )
                modes.forEach { (idx, label) ->
                    AdminFilterPill(
                        label = label,
                        selected = mode == idx,
                        onClick = { mode = idx },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 24-Hour Radial Clock Dial Canvas + Center Readout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(206.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(198.dp)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension / 2f - 10.dp.toPx()
                    val innerR = outerR - 36.dp.toPx()

                    // Subtle base ring
                    drawCircle(
                        color = Color.White.copy(alpha = 0.06f),
                        radius = innerR,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.05f),
                        radius = outerR,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Draw 24 hourly radial bars (00h at top, clockwise)
                    for (h in 0..23) {
                        val angleDeg = (h * 15f) - 90f
                        val rad = (angleDeg * PI / 180.0)
                        val count = hourCounts[h]
                        val norm = if (sampleCount > 0) (count.toFloat() / maxHourVal.toFloat()) else 0f
                        val barLen = 6.dp.toPx() + norm * 30.dp.toPx()
                        val start = Offset(
                            center.x + (innerR * cos(rad)).toFloat(),
                            center.y + (innerR * sin(rad)).toFloat()
                        )
                        val end = Offset(
                            center.x + ((innerR + barLen) * cos(rad)).toFloat(),
                            center.y + ((innerR + barLen) * sin(rad)).toFloat()
                        )
                        val color = when {
                            count == 0 -> Color.White.copy(alpha = 0.14f)
                            h == peakHour -> AdminPalette.GoldLuxe
                            h in 3..5 -> Color(0xFF38BDF8)
                            h in 22..23 || h in 0..2 -> Color(0xFFC084FC)
                            else -> AdminPalette.AccentEmerald
                        }
                        drawLine(
                            color = color,
                            start = start,
                            end = end,
                            strokeWidth = if (h == peakHour && count > 0) 6.5.dp.toPx() else 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Glowing needle to peak hour
                    if (sampleCount > 0) {
                        val peakRad = ((peakHour * 15f - 90f) * PI / 180.0)
                        val needleEnd = Offset(
                            center.x + ((innerR - 4.dp.toPx()) * cos(peakRad)).toFloat(),
                            center.y + ((innerR - 4.dp.toPx()) * sin(peakRad)).toFloat()
                        )
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(AdminPalette.GoldLuxe.copy(alpha = 0.15f), AdminPalette.GoldLuxe),
                                start = center,
                                end = needleEnd
                            ),
                            start = center,
                            end = needleEnd,
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Cardinal hour labels around the dial
                Text(L10n.pick(lang, "12 ص", "12 AM"), fontSize = 9.sp, color = AdminPalette.TextMuted, modifier = Modifier.align(Alignment.TopCenter))
                Text(L10n.pick(lang, "12 ظ", "12 PM"), fontSize = 9.sp, color = AdminPalette.TextMuted, modifier = Modifier.align(Alignment.BottomCenter))
                Text(L10n.pick(lang, "6 ص", "6 AM"), fontSize = 9.sp, color = Color(0xFF38BDF8), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 26.dp))
                Text(L10n.pick(lang, "6 م", "6 PM"), fontSize = 9.sp, color = AdminPalette.AccentIndigo, modifier = Modifier.align(Alignment.CenterStart).padding(start = 26.dp))

                // Center summary medallion
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (sampleCount > 0) formatClockHourLabel(peakHour, lang) else "—",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.GoldLuxe
                    )
                    Text(
                        text = L10n.pick(lang, "ساعة الذروة", "Peak Hour"),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = AdminPalette.TextSecondary
                    )
                    Text(
                        text = L10n.pick(lang, "$sampleCount سجل", "$sampleCount events"),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = FontFamily.Monospace),
                        color = AdminPalette.TextMuted
                    )
                }
            }

            // 7-Day Weekday Histogram
            val maxDayVal = (weekdayCounts.maxOrNull() ?: 0).coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = L10n.pick(
                        lang,
                        "أكثر يوم فتحاً: ${dayNames[peakWeekday]} (${weekdayCounts[peakWeekday]})",
                        "Top Weekday: ${dayNames[peakWeekday]} (${weekdayCounts[peakWeekday]})"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AdminPalette.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    weekdayCounts.forEachIndexed { idx, count ->
                        val frac = if (sampleCount > 0) (count.toFloat() / maxDayVal.toFloat()).coerceIn(0.08f, 1f) else 0.08f
                        val isPeak = sampleCount > 0 && idx == peakWeekday
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((34f * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(
                                        when {
                                            count == 0 -> Color.White.copy(alpha = 0.08f)
                                            isPeak -> AdminPalette.GoldLuxe
                                            else -> AdminPalette.AccentCyan.copy(alpha = 0.65f)
                                        }
                                    )
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = dayNames[idx],
                                fontSize = 9.sp,
                                fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                                color = if (isPeak) AdminPalette.GoldLuxe else AdminPalette.TextMuted
                            )
                        }
                    }
                }
            }

            // Rare Hidden Micro-Metrics Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RareMetricPill(
                    label = L10n.pick(lang, "نسبة السحر والفجر", "Dawn/Suhoor %"),
                    value = "$dawnPct%",
                    accent = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f)
                )
                RareMetricPill(
                    label = L10n.pick(lang, "متوسط الجلسة", "Avg Session"),
                    value = if (chronicle.avgDurationSec > 0L) formatCompactDuration(chronicle.avgDurationSec, lang) else "—",
                    accent = AdminPalette.AccentEmerald,
                    modifier = Modifier.weight(1f)
                )
                RareMetricPill(
                    label = L10n.pick(lang, "متوسط فجوة العودة", "Return Gap"),
                    value = if (chronicle.avgReturnGapMs > 0L) formatCompactDuration(chronicle.avgReturnGapMs / 1000L, lang) else "—",
                    accent = AdminPalette.AccentIndigo,
                    modifier = Modifier.weight(1f)
                )
            }

            if (newestUser != null || oldestUser != null || chronicle.firstEverOpenMs > 0L) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AdminPalette.SurfaceElevated)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    newestUser?.let { nu ->
                        val ts = resolveUserBestLastSeenMs(nu)
                        Text(
                            text = L10n.pick(
                                lang,
                                "⚡ أحدث عائد للتطبيق: ${nu.displayName.ifBlank { nu.email }} · ${formatExactDayHour(ts, lang, true)}",
                                "⚡ Latest Return: ${nu.displayName.ifBlank { nu.email }} · ${formatExactDayHour(ts, lang, true)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.AccentEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    oldestUser?.let { ou ->
                        val ts = ou.createdAt?.toDate()?.time ?: 0L
                        Text(
                            text = L10n.pick(
                                lang,
                                "👑 أقدم عضو مسجّل: ${ou.displayName.ifBlank { ou.email }} · ${formatExactDayHour(ts, lang)}",
                                "👑 Oldest Member: ${ou.displayName.ifBlank { ou.email }} · ${formatExactDayHour(ts, lang)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.GoldLuxe,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (chronicle.firstEverOpenMs > 0L) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "🕰 أول فتح مُسجّل على هذا الجهاز: ${formatExactDayHour(chronicle.firstEverOpenMs, lang, true)} · أطول جلسة: ${formatCompactDuration(chronicle.longestSessionSec, lang)}",
                                "🕰 First open on device: ${formatExactDayHour(chronicle.firstEverOpenMs, lang, true)} · Longest: ${formatCompactDuration(chronicle.longestSessionSec, lang)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RareMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.11f))
            .border(0.7.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = AdminPalette.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2) CLOUD USER EXACT OPEN-TIME LEDGER (Day, Date, Exact Clock, Archetype & Cohort)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AdminCloudUserOpenLedgerCard(
    users: List<UserAccountDoc>,
    onInspectUser: (UserAccountDoc) -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    var sortMode by remember { mutableIntStateOf(0) } // 0 = Latest open, 1 = Oldest join, 2 = Highest velocity
    val nowMs = remember(users) { System.currentTimeMillis() }

    val sortedUsers = remember(users, sortMode, nowMs) {
        when (sortMode) {
            1 -> users.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            2 -> users.sortedByDescending { computeWorshipVelocityPerDay(it, nowMs) }
            else -> users.sortedByDescending { resolveUserBestLastSeenMs(it) }
        }
    }

    // Real same-hour cohort overlap map (how many real users last opened during each hour 0..23)
    val hourCohortMap = remember(users) {
        val counts = IntArray(24)
        val cal = Calendar.getInstance()
        users.forEach { u ->
            val ts = resolveUserBestLastSeenMs(u)
            if (ts > 0L) {
                cal.timeInMillis = ts
                counts[cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)]++
            }
        }
        counts
    }

    AdminPanelCard(
        accentBorder = AdminPalette.AccentCyan.copy(alpha = 0.45f),
        modifier = Modifier.testTag("admin_cloud_user_open_ledger")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = AdminPalette.AccentCyan, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "سجل توقيت فتح كل مستخدم", "Per-User Exact Open Ledger"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "اليوم والساعة والدقيقة + بصمة الوقت وسرعة العبادة", "Exact day, hour, archetype & daily worship velocity"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
                AdminStatusBadge(label = "${users.size}", color = AdminPalette.AccentCyan)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AdminFilterPill(L10n.pick(lang, "الأحدث فتحاً", "Latest"), sortMode == 0, { sortMode = 0 }, Modifier.weight(1f))
                AdminFilterPill(L10n.pick(lang, "الأقدم تسجيلاً", "Oldest"), sortMode == 1, { sortMode = 1 }, Modifier.weight(1f))
                AdminFilterPill(L10n.pick(lang, "الأسرع عبادة", "Velocity"), sortMode == 2, { sortMode = 2 }, Modifier.weight(1f))
            }

            if (sortedUsers.isEmpty()) {
                Text(
                    text = L10n.pick(lang, "لا توجد حسابات سحابية متاحة حالياً.", "No synced user accounts available yet."),
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminPalette.TextSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sortedUsers.take(12).forEach { u ->
                        val lastMs = resolveUserBestLastSeenMs(u)
                        val joinMs = u.createdAt?.toDate()?.time ?: 0L
                        val archetype = resolveHourArchetype(lastMs.takeIf { it > 0L } ?: nowMs)
                        val velocity = computeWorshipVelocityPerDay(u, nowMs)
                        val hourBucket = if (lastMs > 0L) Calendar.getInstance().apply { timeInMillis = lastMs }.get(Calendar.HOUR_OF_DAY) else -1
                        val sameHourPeers = if (hourBucket in 0..23) (hourCohortMap[hourBucket] - 1).coerceAtLeast(0) else 0

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AdminPalette.SurfaceElevated)
                                .border(0.6.dp, archetype.color.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                .clickable { onInspectUser(u) }
                                .padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = u.displayName.ifBlank { u.email.ifBlank { "NOOR Member" } },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                AdminStatusBadge(
                                    label = L10n.pick(lang, archetype.labelAr, archetype.labelEn),
                                    color = archetype.color
                                )
                            }
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "فتح: ${formatExactDayHour(lastMs, lang, true)} · (${formatRelativeTimeAgo(lastMs, nowMs, lang)})",
                                    "Opened: ${formatExactDayHour(lastMs, lang, true)} · (${formatRelativeTimeAgo(lastMs, nowMs, lang)})"
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                                color = AdminPalette.AccentEmerald
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "انضم: ${formatExactDayHour(joinMs, lang)}",
                                        "Joined: ${formatExactDayHour(joinMs, lang)}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = AdminPalette.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = buildString {
                                        append(String.format(Locale.US, "%.1f/d", velocity))
                                        if (sameHourPeers > 0) {
                                            append(" · +$sameHourPeers")
                                            append(L10n.pick(lang, " بنفس الساعة", " same hr"))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = AdminPalette.GoldLuxe
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3) LIVE EXACT SESSION TIMELINE (This Device — Every Open Down To The Second)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AdminExactSessionTimelineCard(
    canClearHistory: Boolean
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val chronicle by AppOpenChronicleTracker.snapshot.collectAsStateWithLifecycle()
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        AppOpenChronicleTracker.ensureLoaded(context)
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val activeLiveSec = if (chronicle.activeSessionStartedMs > 0L) {
        TimeUnit.MILLISECONDS.toSeconds((nowMs - chronicle.activeSessionStartedMs).coerceAtLeast(0L))
    } else 0L

    AdminPanelCard(
        accentBorder = AdminPalette.AccentIndigo.copy(alpha = 0.45f),
        modifier = Modifier.testTag("admin_exact_session_timeline")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = AdminPalette.AccentIndigo, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "الشريط الزمني للفتح بالثانية (حي)", "Live Exact Session Timeline"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "إجمالي الفتح: ${chronicle.totalLifetimeOpens} · جلسة نشطة الآن: ${formatCompactDuration(activeLiveSec, lang)}",
                                "Lifetime opens: ${chronicle.totalLifetimeOpens} · Live now: ${formatCompactDuration(activeLiveSec, lang)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.AccentEmerald
                        )
                    }
                }
                if (canClearHistory) {
                    IconButton(onClick = { AppOpenChronicleTracker.clearHistory(context) }) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = L10n.pick(lang, "مسح سجل الجهاز", "Clear device open log"),
                            tint = AdminPalette.TextMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Summary strip: cold vs warm starts
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RareMetricPill(
                    label = L10n.pick(lang, "تشغيل بارد", "Cold Starts"),
                    value = "${chronicle.coldStartCount}",
                    accent = AdminPalette.AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                RareMetricPill(
                    label = L10n.pick(lang, "أطول جلسة", "Longest Stay"),
                    value = formatCompactDuration(maxOf(chronicle.longestSessionSec, activeLiveSec), lang),
                    accent = AdminPalette.GoldLuxe,
                    modifier = Modifier.weight(1f)
                )
                RareMetricPill(
                    label = L10n.pick(lang, "عودة دافئة", "Warm Resumes"),
                    value = "${(chronicle.sessions.size - chronicle.coldStartCount).coerceAtLeast(0)}",
                    accent = AdminPalette.AccentEmerald,
                    modifier = Modifier.weight(1f)
                )
            }

            if (chronicle.sessions.isEmpty()) {
                Text(
                    text = L10n.pick(lang, "سيُعرض هنا كل فتح حقيقي للتطبيق بالثانية واليوم تلقائياً.", "Every real app open timestamp will appear here automatically."),
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminPalette.TextSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    chronicle.sessions.take(10).forEachIndexed { idx, session ->
                        val arch = resolveHourArchetype(session.openedAtMs)
                        val isLive = idx == 0 && chronicle.activeSessionStartedMs == session.openedAtMs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isLive) AdminPalette.AccentEmerald.copy(alpha = 0.12f) else AdminPalette.SurfaceElevated)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (isLive) AdminPalette.AccentEmerald else arch.color))
                                    Text(
                                        text = formatExactDayHour(session.openedAtMs, lang, includeSeconds = true),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        fontWeight = FontWeight.Bold,
                                        color = AdminPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = buildString {
                                        append(if (session.isColdStart) L10n.pick(lang, "تشغيل بارد", "Cold") else L10n.pick(lang, "عودة سريعة", "Warm"))
                                        append(" · ")
                                        append(L10n.pick(lang, arch.labelAr, arch.labelEn))
                                        if (session.gapSincePreviousMs > 0L) {
                                            append(" · ")
                                            append(L10n.pick(lang, "فجوة ${formatCompactDuration(session.gapSincePreviousMs / 1000L, lang)}", "gap ${formatCompactDuration(session.gapSincePreviousMs / 1000L, lang)}"))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = AdminPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (isLive) L10n.pick(lang, "حي · ${formatCompactDuration(activeLiveSec, lang)}", "LIVE ${formatCompactDuration(activeLiveSec, lang)}")
                                else formatCompactDuration(session.durationSec, lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = if (isLive) AdminPalette.AccentEmerald else AdminPalette.GoldLuxe
                            )
                        }
                    }
                }
            }
        }
    }
}
