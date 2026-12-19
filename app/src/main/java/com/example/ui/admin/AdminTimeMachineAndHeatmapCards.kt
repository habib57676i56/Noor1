package com.example.ui.admin

import android.content.Context
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.AdminMessageDoc
import com.example.data.cloud.AppAnnouncementDoc
import com.example.data.cloud.AuditLogDoc
import com.example.data.cloud.DailyAnalyticsDoc
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.cloud.SupportTicketDoc
import com.example.data.local.db.BackupSnapshotEntity
import com.example.data.local.db.SystemErrorLogEntity
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private sealed interface TimeMachineEvent {
    val id: String
    val timestampMillis: Long
    val title: String
    val subtitle: String
    val badge: String
    val accent: Color

    data class SnapshotNode(
        val snapshot: BackupSnapshotEntity,
        override val id: String,
        override val timestampMillis: Long,
        override val title: String,
        override val subtitle: String,
        override val badge: String,
        override val accent: Color
    ) : TimeMachineEvent

    data class AuditNode(
        override val id: String,
        override val timestampMillis: Long,
        override val title: String,
        override val subtitle: String,
        override val badge: String,
        override val accent: Color
    ) : TimeMachineEvent
}

/**
 * #1 — Time-Machine Config Timeline.
 * Unifies real Rollback Snapshots and live Firestore Audit Logs into a visual chronological spine.
 * Any Snapshot node lets the Owner inspect the Before/After diff or jump straight back to that moment.
 */
@Composable
fun AdminTimeMachineTimelineCard(
    snapshots: List<BackupSnapshotEntity>,
    auditLogs: List<AuditLogDoc>,
    onCompareSnapshot: (BackupSnapshotEntity) -> Unit,
    onRestoreSnapshot: (BackupSnapshotEntity) -> Unit,
    onCreateCheckpoint: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val dateFmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    val timeline = remember(snapshots, auditLogs) {
        val snapEvents = snapshots.map { snap ->
            TimeMachineEvent.SnapshotNode(
                snapshot = snap,
                id = "tm_snap_${snap.id}",
                timestampMillis = snap.createdAtMillis,
                title = snap.label,
                subtitle = "${snap.sizeBytes / 1024} KB · #${snap.id}",
                badge = L10n.pick(lang, "نقطة عودة", "SNAPSHOT"),
                accent = AdminPalette.GoldLuxe
            )
        }
        val auditEvents = auditLogs.take(10).map { log ->
            val accent = when {
                log.severity.equals("CRITICAL", true) || log.severity.equals("ERROR", true) -> AdminPalette.AccentRose
                log.severity.equals("WARNING", true) -> AdminPalette.AccentAmber
                log.category.equals("SECURITY", true) -> AdminPalette.AccentIndigo
                else -> AdminPalette.AccentCyan
            }
            TimeMachineEvent.AuditNode(
                id = "tm_aud_${log.id.ifBlank { log.action + log.createdAt }}",
                timestampMillis = log.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                title = log.action.replace('_', ' '),
                subtitle = log.details.ifBlank { log.actorEmail },
                badge = log.category.uppercase(Locale.US).take(8),
                accent = accent
            )
        }
        (snapEvents + auditEvents).sortedByDescending { it.timestampMillis }.take(12)
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_time_machine_card"),
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.50f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = AdminPalette.GoldLuxe)
                Column {
                    Text(
                        text = L10n.pick(lang, "آلة الزمن لتغييرات النظام", "Time-Machine Config Timeline"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "خط زمني يجمع نقاط الاستعادة وسجل التعديلات الحية", "Unified timeline of snapshots & live audit changes"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = "${snapshots.size} ${L10n.pick(lang, "نقطة", "PTS")}",
                color = AdminPalette.GoldLuxe
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onCreateCheckpoint,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .testTag("admin_time_machine_checkpoint_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(L10n.pick(lang, "احفظ لحظة أمان جديدة الآن", "Save Time-Machine Checkpoint"), fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (timeline.isEmpty()) {
            Text(
                text = L10n.pick(lang, "لا توجد لحظات محفوظة بعد — أنشئ أول نقطة عودة بالأعلى.", "No timeline moments yet — create your first checkpoint above."),
                style = MaterialTheme.typography.bodySmall,
                color = AdminPalette.TextSecondary
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                timeline.forEachIndexed { idx, ev ->
                    val isLast = idx == timeline.lastIndex
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Spine column
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(ev.accent)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                            if (!isLast) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(52.dp)
                                        .background(ev.accent.copy(alpha = 0.25f))
                                )
                            }
                        }

                        // Event card body
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = if (isLast) 0.dp else 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ev.accent.copy(alpha = if (ev is TimeMachineEvent.SnapshotNode) 0.11f else 0.05f))
                                .border(1.dp, ev.accent.copy(alpha = if (ev is TimeMachineEvent.SnapshotNode) 0.40f else 0.18f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ev.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = dateFmt.format(Date(ev.timestampMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ev.accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = ev.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ev is TimeMachineEvent.SnapshotNode) {
                                Row(
                                    modifier = Modifier.padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(AdminPalette.AccentCyan.copy(alpha = 0.18f))
                                            .clickable { onCompareSnapshot(ev.snapshot) }
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.CompareArrows, null, tint = AdminPalette.AccentCyan, modifier = Modifier.size(14.dp))
                                        Text(L10n.pick(lang, "الفروق", "Diff"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AdminPalette.AccentCyan)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(AdminPalette.GoldLuxe.copy(alpha = 0.22f))
                                            .clickable { onRestoreSnapshot(ev.snapshot) }
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Restore, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(14.dp))
                                        Text(L10n.pick(lang, "ارجع لهذه اللحظة", "Restore Moment"), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = AdminPalette.GoldLuxe)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * #2 — 24×7 Live Activity Heatmap + Peak Hour Finder.
 * Built strictly from real event timestamps (auditLogs, errorLogs, supportTickets, announcements)
 * plus a 14-day DailyAnalytics worship intensity strip. Zero mock or random numbers.
 */
@Composable
fun AdminActivityHeatmapCard(
    analytics: List<DailyAnalyticsDoc>,
    auditLogs: List<AuditLogDoc>,
    errorLogs: List<SystemErrorLogEntity>,
    tickets: List<SupportTicketDoc>,
    announcements: List<AppAnnouncementDoc>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var selectedCell by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) } // dayIdx, blockIdx, count

    val dayLabels = remember(lang) {
        if (lang.isRtl) listOf("أح", "إث", "ثل", "أر", "خم", "جم", "سب")
        else listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    }
    val slotLabels = remember(lang) {
        if (lang.isRtl) listOf("12ص", "4ص", "8ص", "12ظ", "4م", "8م")
        else listOf("12a", "4a", "8a", "12p", "4p", "8p")
    }

    val (matrix, maxVal, peakInfo) = remember(auditLogs, errorLogs, tickets, announcements) {
        val grid = Array(7) { IntArray(6) }
        val cal = Calendar.getInstance()
        val timestamps = buildList {
            auditLogs.forEach { it.createdAt?.toDate()?.time?.let(::add) }
            errorLogs.forEach { add(it.createdAtMillis) }
            tickets.forEach { it.createdAt?.toDate()?.time?.let(::add) }
            announcements.forEach { it.createdAt?.toDate()?.time?.let(::add) }
        }
        timestamps.forEach { ts ->
            cal.timeInMillis = ts
            val day = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
            val block = (cal.get(Calendar.HOUR_OF_DAY) / 4).coerceIn(0, 5)
            grid[day][block]++
        }
        var max = 0
        var pDay = 0
        var pSlot = 0
        for (d in 0..6) {
            for (b in 0..5) {
                if (grid[d][b] > max) {
                    max = grid[d][b]
                    pDay = d
                    pSlot = b
                }
            }
        }
        Triple(grid, max, if (max > 0) Triple(pDay, pSlot, max) else null)
    }

    val recentDays = remember(analytics) { analytics.sortedBy { it.dateKey }.takeLast(14) }
    val maxDayScore = remember(recentDays) {
        recentDays.maxOfOrNull { it.quranVersesRead + it.adhkarCompleted + it.tasbihTaps + it.audioPlays + it.activeUsers * 5L } ?: 1L
    }.coerceAtLeast(1L)

    AdminPanelCard(
        modifier = modifier.testTag("admin_activity_heatmap_card"),
        accentBorder = AdminPalette.AccentCyan.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.GridOn, contentDescription = null, tint = AdminPalette.AccentCyan)
                Column {
                    Text(
                        text = L10n.pick(lang, "خريطة الحرارة الزمنية (24×7)", "Activity Heatmap (24×7)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "مستخرجة من التوقيت الفعلي للسجلات والأحداث", "Derived from real live event timestamps"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            if (peakInfo != null) {
                AdminStatusBadge(
                    label = "${dayLabels[peakInfo.first]} · ${slotLabels[peakInfo.second]}",
                    color = AdminPalette.GoldLuxe
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Header row of 4-hour blocks
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(34.dp))
            slotLabels.forEach { slot ->
                Text(
                    text = slot,
                    fontSize = 10.sp,
                    color = AdminPalette.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (d in 0..6) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = dayLabels[d],
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.TextSecondary,
                        modifier = Modifier.width(30.dp)
                    )
                    for (b in 0..5) {
                        val count = matrix[d][b]
                        val heat = if (maxVal > 0) count.toFloat() / maxVal.toFloat() else 0f
                        val isSel = selectedCell?.first == d && selectedCell?.second == b
                        val cellColor = when {
                            heat <= 0f -> Color.White.copy(alpha = 0.06f)
                            heat < 0.34f -> AdminPalette.AccentEmerald.copy(alpha = 0.32f)
                            heat < 0.67f -> AdminPalette.AccentCyan.copy(alpha = 0.58f)
                            else -> AdminPalette.GoldLuxe.copy(alpha = 0.88f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(cellColor)
                                .border(
                                    width = if (isSel) 1.5.dp else 0.5.dp,
                                    color = if (isSel) Color.White else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { selectedCell = Triple(d, b, count) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (count > 0) {
                                Text(
                                    text = "$count",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (heat >= 0.67f) Color.Black else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        selectedCell?.let { (d, b, c) ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = L10n.pick(
                    lang,
                    "الخلية المحددة: ${dayLabels[d]} (${slotLabels[b]}) — $c نشاط حقيقي مسجّل",
                    "Selected: ${dayLabels[d]} (${slotLabels[b]}) — $c recorded event(s)"
                ),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AdminPalette.GoldLuxe
            )
        }

        // 14-Day Worship Intensity Ribbon directly from DailyAnalyticsDoc
        if (recentDays.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = L10n.pick(lang, "كثافة العبادات لآخر ${recentDays.size} يوم:", "Last ${recentDays.size}-Day Worship Intensity:"),
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                recentDays.forEach { day ->
                    val score = day.quranVersesRead + day.adhkarCompleted + day.tasbihTaps + day.audioPlays + day.activeUsers * 5L
                    val intensity = (score.toFloat() / maxDayScore.toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when {
                                    intensity <= 0.02f -> Color.White.copy(alpha = 0.07f)
                                    intensity < 0.4f -> AdminPalette.AccentEmerald.copy(alpha = 0.35f)
                                    intensity < 0.75f -> AdminPalette.AccentEmerald.copy(alpha = 0.68f)
                                    else -> AdminPalette.GoldLuxe
                                }
                            )
                    )
                }
            }
        }
    }
}

private const val GUARD_PREFS = "noor_admin_broadcast_guard"

/**
 * #3 — Smart Broadcast Guard & Quiet Hours Shield.
 * Persists daily broadcast cap & quiet-hours window locally, checks today's real sent count
 * (announcements + admin messages), and warns before annoying users or publishing off-hours.
 */
@Composable
fun AdminSmartBroadcastGuardCard(
    announcements: List<AppAnnouncementDoc>,
    adminMessages: List<AdminMessageDoc>,
    liveConfig: GlobalAppConfigDoc,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val prefs = remember(context) { context.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE) }

    var quietHoursEnabled by remember { mutableStateOf(prefs.getBoolean("quiet_enabled", true)) }
    var quietStartHour by remember { mutableIntStateOf(prefs.getInt("quiet_start", 22)) }
    var quietEndHour by remember { mutableIntStateOf(prefs.getInt("quiet_end", 6)) }
    var dailyCap by remember { mutableIntStateOf(prefs.getInt("daily_cap", 3).coerceIn(1, 10)) }

    fun savePrefs() {
        prefs.edit()
            .putBoolean("quiet_enabled", quietHoursEnabled)
            .putInt("quiet_start", quietStartHour)
            .putInt("quiet_end", quietEndHour)
            .putInt("daily_cap", dailyCap)
            .apply()
    }

    val nowCal = remember { Calendar.getInstance() }
    val currentHour = nowCal.get(Calendar.HOUR_OF_DAY)
    val isInQuietWindow = quietHoursEnabled && if (quietStartHour > quietEndHour) {
        currentHour >= quietStartHour || currentHour < quietEndHour
    } else {
        currentHour in quietStartHour until quietEndHour
    }

    val todaySentCount = remember(announcements, adminMessages) {
        val dayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val annToday = announcements.count { (it.createdAt?.toDate()?.time ?: 0L) >= dayStart }
        val msgToday = adminMessages.count { (it.createdAt?.toDate()?.time ?: 0L) >= dayStart }
        annToday + msgToday
    }

    val capReached = todaySentCount >= dailyCap
    val tickerTooLong = liveConfig.urgentTickerEnabled && liveConfig.urgentTickerAr.length > 90
    val safeToBroadcast = !isInQuietWindow && !capReached && !tickerTooLong
    val statusColor = when {
        capReached || isInQuietWindow -> AdminPalette.AccentAmber
        tickerTooLong -> AdminPalette.AccentCyan
        else -> AdminPalette.AccentEmerald
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_smart_broadcast_guard_card"),
        accentBorder = statusColor.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = statusColor)
                Column {
                    Text(
                        text = L10n.pick(lang, "حارس الأمان الذكي للبث وساعات السكون", "Smart Broadcast Guard"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "حماية المستخدمين من الإزعاج وكثرة التنبيهات", "Prevents alert fatigue & off-hours broadcasts"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = when {
                    capReached -> L10n.pick(lang, "بلغت السقف", "CAP HIT")
                    isInQuietWindow -> L10n.pick(lang, "وقت سكون", "QUIET")
                    else -> L10n.pick(lang, "آمن للبث", "SAFE")
                },
                color = statusColor
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Today's cap stepper
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.045f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = L10n.pick(lang, "السقف اليومي للبث", "Daily Broadcast Cap"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AdminPalette.TextPrimary
                )
                Text(
                    text = L10n.pick(lang, "أُرسل اليوم: $todaySentCount من $dailyCap", "Sent today: $todaySentCount / $dailyCap"),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (capReached) AdminPalette.AccentAmber else AdminPalette.AccentEmerald
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (dailyCap > 1) { dailyCap--; savePrefs() } }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease cap", tint = AdminPalette.TextPrimary)
                }
                Text("$dailyCap", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = AdminPalette.GoldLuxe)
                IconButton(onClick = { if (dailyCap < 10) { dailyCap++; savePrefs() } }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase cap", tint = AdminPalette.TextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quiet hours toggle & presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.045f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Bedtime, null, tint = AdminPalette.AccentIndigo, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = L10n.pick(lang, "ساعات السكون الليلي", "Quiet Hours Shield"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = String.format(Locale.US, "%02d:00 → %02d:00", quietStartHour, quietEndHour),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            Switch(
                checked = quietHoursEnabled,
                onCheckedChange = { quietHoursEnabled = it; savePrefs() },
                colors = SwitchDefaults.colors(checkedTrackColor = AdminPalette.AccentIndigo)
            )
        }

        if (quietHoursEnabled) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AdminFilterPill(
                    label = "22:00 → 06:00",
                    selected = quietStartHour == 22 && quietEndHour == 6,
                    onClick = { quietStartHour = 22; quietEndHour = 6; savePrefs() }
                )
                AdminFilterPill(
                    label = "23:00 → 05:00",
                    selected = quietStartHour == 23 && quietEndHour == 5,
                    onClick = { quietStartHour = 23; quietEndHour = 5; savePrefs() }
                )
                AdminFilterPill(
                    label = "00:00 → 07:00",
                    selected = quietStartHour == 0 && quietEndHour == 7,
                    onClick = { quietStartHour = 0; quietEndHour = 7; savePrefs() }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live advisory line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(statusColor.copy(alpha = 0.11f))
                .border(0.9.dp, statusColor.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .animateContentSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (safeToBroadcast) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = when {
                    capReached -> L10n.pick(lang, "وصلت للسقف اليومي ($dailyCap) — يُنصح بتأجيل الإعلان غير العاجل للغد.", "Daily cap ($dailyCap) reached — defer non-urgent broadcasts.")
                    isInQuietWindow -> L10n.pick(lang, "نحن الآن ضمن ساعات السكون — تأجيل الرسائل يحافظ على راحة المستخدمين.", "Currently inside quiet hours — deferring non-urgent alerts.")
                    tickerTooLong -> L10n.pick(lang, "الشريط العاجل طويل (${liveConfig.urgentTickerAr.length} حرف) — اختصره لأفضل قراءة.", "Urgent ticker is long (${liveConfig.urgentTickerAr.length} chars) — shorten for clarity.")
                    else -> L10n.pick(lang, "الوضع مثالي الآن لبث إعلان أو شريط عاجل بدون إزعاج.", "All clear — optimal window to publish a live broadcast.")
                },
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.TextPrimary
            )
        }
    }
}
