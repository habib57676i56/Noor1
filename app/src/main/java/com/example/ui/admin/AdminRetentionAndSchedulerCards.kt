package com.example.ui.admin

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.AdminMessageDoc
import com.example.data.cloud.AdminMessagePriority
import com.example.data.cloud.AdminMessageType
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.cloud.UserAccountDoc
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PREF_SCHEDULER = "noor_admin_scheduler"
private const val KEY_SCHED_TARGET = "target_epoch_ms"
private const val KEY_SCHED_LABEL_AR = "label_ar"
private const val KEY_SCHED_LABEL_EN = "label_en"

/**
 * #3 — User Retention & Churn Recovery Radar.
 * Reads real UserAccountDoc.lastActiveAt timestamps, groups users into Active / Cooling / Dormant,
 * and lets the Owner send a warm 1-tap win-back message to any cooling/dormant account.
 */
@Composable
fun AdminChurnRecoveryRadarCard(
    users: List<UserAccountDoc>,
    canSendMessages: Boolean,
    onSendWinBack: (AdminMessageDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val nowMs = remember { System.currentTimeMillis() }
    val dayMs = 86_400_000L

    val buckets = remember(users, nowMs) {
        var active = 0
        val cooling = mutableListOf<Pair<UserAccountDoc, Long>>()
        val dormant = mutableListOf<Pair<UserAccountDoc, Long>>()
        users.forEach { u ->
            val lastMs = u.lastActiveAt?.toDate()?.time ?: u.createdAt?.toDate()?.time ?: nowMs
            val daysAgo = ((nowMs - lastMs).coerceAtLeast(0L)) / dayMs
            when {
                daysAgo <= 3L -> active++
                daysAgo <= 14L -> cooling += u to daysAgo
                else -> dormant += u to daysAgo
            }
        }
        Triple(active, cooling.sortedByDescending { it.second }, dormant.sortedByDescending { it.second })
    }

    val (activeCount, coolingList, dormantList) = buckets
    var dispatchedIds by remember { mutableStateOf(setOf<String>()) }
    val priorityTargets = remember(coolingList, dormantList) {
        (dormantList + coolingList).take(6)
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_churn_radar_card"),
        accentBorder = AdminPalette.AccentAmber.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.PersonSearch, null, tint = AdminPalette.AccentAmber)
                Column {
                    Text(
                        text = L10n.pick(lang, "رادار الانقطاع واستعادة المستخدمين", "Churn & Win-Back Radar"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "تحليل آخر ظهور حقيقي وتذكير لطيف للعودة", "Real last-active analysis with 1-tap win-back"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = "${coolingList.size + dormantList.size}",
                color = if (dormantList.isNotEmpty()) AdminPalette.AccentRose else AdminPalette.AccentEmerald
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChurnBucketTile(
                label = L10n.pick(lang, "نشط (≤3ي)", "Active (≤3d)"),
                count = activeCount,
                color = AdminPalette.AccentEmerald,
                modifier = Modifier.weight(1f)
            )
            ChurnBucketTile(
                label = L10n.pick(lang, "متراجع (4-14ي)", "Cooling"),
                count = coolingList.size,
                color = AdminPalette.AccentAmber,
                modifier = Modifier.weight(1f)
            )
            ChurnBucketTile(
                label = L10n.pick(lang, "منقطع (>14ي)", "Dormant"),
                count = dormantList.size,
                color = AdminPalette.AccentRose,
                modifier = Modifier.weight(1f)
            )
        }

        if (priorityTargets.isEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = L10n.pick(lang, "ممتاز! جميع المستخدمين نشطون خلال آخر 3 أيام.", "Great! All users have been active within the past 3 days."),
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.AccentEmerald
            )
        } else {
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                priorityTargets.forEach { (user, daysAgo) ->
                    val uKey = user.uid.ifBlank { user.email }
                    val sent = uKey in dispatchedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.displayName.ifBlank { user.email.ifBlank { "Member" } },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AdminPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = L10n.pick(lang, "غائب منذ $daysAgo يوم", "Last seen ${daysAgo}d ago"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (daysAgo > 14) AdminPalette.AccentRose else AdminPalette.AccentAmber
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onSendWinBack(
                                    AdminMessageDoc(
                                        targetType = "USER",
                                        targetGroup = "WIN_BACK",
                                        targetUserUid = user.uid,
                                        targetUserEmail = user.email,
                                        titleAr = "اشتقنا لك في نور 🌿",
                                        titleEn = "We miss you in NOOR 🌿",
                                        bodyAr = "عد لوردك اليومي من القرآن والأذكار — خطوة بسيطة تملأ يومك بالسكينة.",
                                        bodyEn = "Return to your daily Quran & Adhkar — a gentle step brings peace to your day.",
                                        messageType = AdminMessageType.SYSTEM.key,
                                        priority = AdminMessagePriority.NORMAL.key,
                                        active = true
                                    )
                                )
                                dispatchedIds = dispatchedIds + uKey
                            },
                            enabled = canSendMessages && !sent,
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (sent) L10n.pick(lang, "تم الإرسال", "Sent") else L10n.pick(lang, "تذكير", "Remind"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChurnBucketTile(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f))
            .border(0.9.dp, color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * #4 — Scheduled Maintenance & Release Countdown Timer.
 * Persists a scheduled window locally in SharedPreferences, runs a live 1-second countdown,
 * and offers 1-tap pre-warning ticker broadcast & instant Maintenance Mode toggle.
 */
@Composable
fun AdminScheduledOpsCountdownCard(
    liveConfig: GlobalAppConfigDoc,
    isSuperAdmin: Boolean,
    onUpdateLiveConfig: (GlobalAppConfigDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val prefs = remember { context.getSharedPreferences(PREF_SCHEDULER, Context.MODE_PRIVATE) }

    var targetEpochMs by remember { mutableLongStateOf(prefs.getLong(KEY_SCHED_TARGET, 0L)) }
    var eventLabelAr by remember { mutableStateOf(prefs.getString(KEY_SCHED_LABEL_AR, "صيانة سريعة لتحسين الأداء") ?: "صيانة سريعة لتحسين الأداء") }
    var eventLabelEn by remember { mutableStateOf(prefs.getString(KEY_SCHED_LABEL_EN, "Brief performance maintenance") ?: "Brief performance maintenance") }
    var offsetMinutes by remember { mutableIntStateOf(60) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(targetEpochMs) {
        while (isActive && targetEpochMs > 0L) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val remainingMs = (targetEpochMs - nowMs).coerceAtLeast(0L)
    val hrs = remainingMs / 3_600_000L
    val mins = (remainingMs % 3_600_000L) / 60_000L
    val secs = (remainingMs % 60_000L) / 1000L
    val formattedTarget = remember(targetEpochMs) {
        if (targetEpochMs <= 0L) ""
        else SimpleDateFormat("dd MMM · HH:mm", Locale.US).format(Date(targetEpochMs))
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_scheduled_ops_card"),
        accentBorder = AdminPalette.AccentCyan.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Schedule, null, tint = AdminPalette.AccentCyan)
                Column {
                    Text(
                        text = L10n.pick(lang, "جدولة الصيانة والمواسم بعدّاد تنازلي", "Scheduled Maintenance & Launch Timer"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "حدّد الموعد، انشر شريط تنبيه مسبق، أو فعّل الصيانة فوراً", "Set launch/maintenance time, warn users & toggle live"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = if (targetEpochMs > nowMs) "ARMED" else "IDLE",
                color = if (targetEpochMs > nowMs) AdminPalette.AccentAmber else AdminPalette.TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (targetEpochMs > nowMs) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AdminPalette.AccentAmber.copy(alpha = 0.12f))
                    .border(1.dp, AdminPalette.AccentAmber.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = L10n.pick(lang, eventLabelAr, eventLabelEn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AdminPalette.GoldLuxe
                )
                Text(
                    text = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = L10n.pick(lang, "الموعد المجدول: $formattedTarget", "Scheduled: $formattedTarget"),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        OutlinedTextField(
            value = eventLabelAr,
            onValueChange = { eventLabelAr = it },
            singleLine = true,
            label = { Text(L10n.pick(lang, "وصف الحدث أو الصيانة", "Event / Maintenance Label")) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(15, 60, 180, 1440).forEach { m ->
                val lbl = when (m) {
                    15 -> L10n.pick(lang, "15د", "15m")
                    60 -> L10n.pick(lang, "1س", "1h")
                    180 -> L10n.pick(lang, "3س", "3h")
                    else -> L10n.pick(lang, "24س", "24h")
                }
                AdminFilterPill(label = lbl, selected = offsetMinutes == m, onClick = { offsetMinutes = m })
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val t = System.currentTimeMillis() + offsetMinutes * 60_000L
                    targetEpochMs = t
                    prefs.edit()
                        .putLong(KEY_SCHED_TARGET, t)
                        .putString(KEY_SCHED_LABEL_AR, eventLabelAr)
                        .putString(KEY_SCHED_LABEL_EN, eventLabelEn.ifBlank { eventLabelAr })
                        .apply()
                    if (isSuperAdmin) {
                        val whenStr = SimpleDateFormat("HH:mm", Locale.US).format(Date(t))
                        onUpdateLiveConfig(
                            liveConfig.copy(
                                urgentTickerEnabled = true,
                                urgentTickerAr = "تنبيه مسبق: $eventLabelAr — الساعة $whenStr",
                                urgentTickerEn = "Notice: ${eventLabelEn.ifBlank { eventLabelAr }} at $whenStr"
                            )
                        )
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AdminPalette.AccentCyan, contentColor = Color(0xFF041425))
            ) {
                Text(L10n.pick(lang, "جدولة وتنبيه", "Schedule & Warn"), fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            if (targetEpochMs > 0L) {
                OutlinedButton(
                    onClick = {
                        targetEpochMs = 0L
                        prefs.edit().remove(KEY_SCHED_TARGET).apply()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Cancel, null, modifier = Modifier.size(16.dp), tint = AdminPalette.AccentRose)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(L10n.pick(lang, "إلغاء", "Clear"), color = AdminPalette.AccentRose)
                }
            }
        }
    }
}
