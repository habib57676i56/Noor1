package com.example.ui.admin

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.AdCardDoc
import com.example.data.cloud.AuditLogDoc
import com.example.data.cloud.CmsContentDoc
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.cloud.UserAccountDoc
import com.example.data.local.db.SystemErrorLogEntity
import com.example.data.quran.CustomReciterItem
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.NoorThemePreset
import com.example.viewmodel.AdminDashboardKpis
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * 1 — Realistic Android Lock-Screen Notification Preview.
 * Shows how an admin broadcast or notification will look on a user's lock screen (AR / EN)
 * with live truncation warnings so nothing gets awkwardly cut off.
 */
@Composable
fun AdminLockScreenPreviewWidget(
    titleAr: String,
    titleEn: String,
    bodyAr: String,
    bodyEn: String,
    priorityLabel: String = "NORMAL",
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var previewArabic by remember { mutableStateOf(lang.isRtl) }
    val clockFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val nowText = remember { clockFmt.format(Date()) }

    val displayTitle = if (previewArabic) {
        titleAr.ifBlank { titleEn.ifBlank { "عنوان الإشعار يظهر هنا" } }
    } else {
        titleEn.ifBlank { titleAr.ifBlank { "Notification title preview" } }
    }
    val displayBody = if (previewArabic) {
        bodyAr.ifBlank { bodyEn.ifBlank { "نص الرسالة كما سيشاهده المستخدم على شاشة قفل هاتفه." } }
    } else {
        bodyEn.ifBlank { bodyAr.ifBlank { "Message body as users will see it on their lock screen." } }
    }
    val isTitleLong = displayTitle.length > 44
    val isBodyLong = displayBody.length > 110

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF06131A), Color(0xFF0E232E), Color(0xFF091918))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            .padding(12.dp)
            .testTag("admin_lock_screen_preview"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.PhoneAndroid, null, tint = AdminPalette.AccentCyan, modifier = Modifier.size(15.dp))
                Text(
                    text = L10n.pick(lang, "معاينة شاشة القفل", "Lock-Screen Preview"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AdminPalette.AccentCyan
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AdminFilterPill(label = "AR", selected = previewArabic, onClick = { previewArabic = true })
                AdminFilterPill(label = "EN", selected = !previewArabic, onClick = { previewArabic = false })
            }
        }

        // Miniature phone lock clock
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = nowText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.92f)
            )
            Text(
                text = if (previewArabic) "الآن · شاشة القفل" else "Now · Lock Screen",
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.55f)
            )
        }

        // Frosted Android notification banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xD91A2B33))
                .border(
                    width = 0.9.dp,
                    color = if (priorityLabel.equals("URGENT", true) || priorityLabel.equals("HIGH", true)) {
                        AdminPalette.AccentAmber.copy(alpha = 0.65f)
                    } else {
                        Color.White.copy(alpha = 0.22f)
                    },
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(11.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(AdminPalette.AccentEmerald.copy(alpha = 0.24f))
                    .border(1.dp, AdminPalette.GoldLuxe.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.NotificationsActive, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (previewArabic) "نور · الآن" else "NOOR · now",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AdminPalette.AccentEmerald
                    )
                    if (priorityLabel.equals("URGENT", true) || priorityLabel.equals("HIGH", true)) {
                        Text(
                            text = priorityLabel.uppercase(Locale.US),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminPalette.AccentAmber
                        )
                    }
                }
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displayBody,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isTitleLong || isBodyLong) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.Warning, null, tint = AdminPalette.AccentAmber, modifier = Modifier.size(14.dp))
                Text(
                    text = when {
                        isTitleLong && isBodyLong -> L10n.pick(lang, "العنوان والنص طويلان وقد يُقتطعان على شاشة القفل.", "Title & body may truncate on lock screen.")
                        isTitleLong -> L10n.pick(lang, "العنوان أطول من 44 حرفاً — اختصره لتجنب الاقتطاع.", "Title exceeds 44 chars — may truncate.")
                        else -> L10n.pick(lang, "النص أطول من 110 أحرف — سيظهر جزئياً حتى يفتحه المستخدم.", "Body exceeds 110 chars — partially collapsed.")
                    },
                    fontSize = 10.sp,
                    color = AdminPalette.AccentAmber
                )
            }
        }
    }
}

private data class GroupedErrorEntry(
    val key: String,
    val tag: String,
    val message: String,
    val severity: String,
    val count: Int,
    val firstSeenMs: Long,
    val lastSeenMs: Long
)

/**
 * 2 — Smart Grouped Error Digest.
 * Collapses duplicate runtime errors into unique groups with repeat counts, first/last seen timestamps,
 * severity filter pills, 1-tap shareable developer digest export, and full clear button.
 */
@Composable
fun AdminGroupedErrorDigestCard(
    errorLogs: List<SystemErrorLogEntity>,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var sevFilter by remember { mutableStateOf("ALL") }
    val timeFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    val grouped = remember(errorLogs) {
        errorLogs
            .groupBy { err -> "${err.tag.trim().uppercase(Locale.US)}|${err.message.trim().take(80)}" }
            .map { (k, items) ->
                val sample = items.maxByOrNull { it.createdAtMillis } ?: items.first()
                GroupedErrorEntry(
                    key = k,
                    tag = sample.tag.ifBlank { "RUNTIME" },
                    message = sample.message,
                    severity = if (items.any { it.severity.equals("ERROR", true) || it.severity.equals("CRITICAL", true) }) "ERROR" else sample.severity.uppercase(Locale.US),
                    count = items.size,
                    firstSeenMs = items.minOf { it.createdAtMillis },
                    lastSeenMs = items.maxOf { it.createdAtMillis }
                )
            }
            .sortedWith(compareByDescending<GroupedErrorEntry> { it.count }.thenByDescending { it.lastSeenMs })
    }

    val filtered = remember(grouped, sevFilter) {
        when (sevFilter) {
            "ERROR" -> grouped.filter { it.severity == "ERROR" || it.severity == "CRITICAL" }
            "WARNING" -> grouped.filter { it.severity == "WARNING" }
            else -> grouped
        }
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_grouped_error_digest_card"),
        accentBorder = when {
            errorLogs.isEmpty() -> AdminPalette.AccentEmerald.copy(alpha = 0.45f)
            grouped.any { it.severity == "ERROR" } -> AdminPalette.AccentRose.copy(alpha = 0.55f)
            else -> AdminPalette.AccentAmber.copy(alpha = 0.50f)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.BugReport, null, tint = if (errorLogs.isEmpty()) AdminPalette.AccentEmerald else AdminPalette.AccentAmber)
                Column {
                    Text(
                        text = L10n.pick(lang, "مجمّع الأخطاء الذكي (${grouped.size} نوع)", "Grouped Error Digest (${grouped.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "إجمالي السجلات: ${errorLogs.size} · مدموجة لمنع التكرار",
                            "Total events: ${errorLogs.size} · deduplicated by cause"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            if (errorLogs.isNotEmpty()) {
                AdminStatusBadge(label = "${errorLogs.size}", color = AdminPalette.AccentRose)
            }
        }

        if (errorLogs.isEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, null, tint = AdminPalette.AccentEmerald, modifier = Modifier.size(18.dp))
                Text(
                    text = L10n.pick(lang, "لا توجد أخطاء مسجلة — التطبيق يعمل باستقرار تام.", "Zero runtime errors — clean healthy execution."),
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminPalette.AccentEmerald
                )
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AdminFilterPill(label = L10n.pick(lang, "الكل", "All"), selected = sevFilter == "ALL", onClick = { sevFilter = "ALL" })
                AdminFilterPill(label = L10n.pick(lang, "حرج", "Errors"), selected = sevFilter == "ERROR", onClick = { sevFilter = "ERROR" })
                AdminFilterPill(label = L10n.pick(lang, "تحذير", "Warn"), selected = sevFilter == "WARNING", onClick = { sevFilter = "WARNING" })
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filtered.take(8).forEach { entry ->
                    val accent = if (entry.severity == "ERROR" || entry.severity == "CRITICAL") AdminPalette.AccentRose else AdminPalette.AccentAmber
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.09f))
                            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.24f))
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "×${entry.count}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "[${entry.tag}] ${entry.message}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AdminPalette.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "آخر ظهور: ${timeFmt.format(Date(entry.lastSeenMs))}",
                                    "Last seen: ${timeFmt.format(Date(entry.lastSeenMs))}"
                                ),
                                fontSize = 10.sp,
                                color = AdminPalette.TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val digest = buildString {
                            appendLine("NOOR Developer Error Digest")
                            appendLine("Groups: ${grouped.size} | Total events: ${errorLogs.size}")
                            appendLine("---")
                            grouped.take(25).forEach { e ->
                                appendLine("x${e.count} [${e.severity}] [${e.tag}] ${e.message}")
                                appendLine("   last=${timeFmt.format(Date(e.lastSeenMs))} first=${timeFmt.format(Date(e.firstSeenMs))}")
                            }
                        }
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, digest)
                        }
                        context.startActivity(Intent.createChooser(send, "Export Error Digest"))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(L10n.pick(lang, "تصدير التقرير", "Export Digest"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onClearAll,
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminPalette.AccentRose)
                ) {
                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(L10n.pick(lang, "مسح الكل", "Clear All"), maxLines = 1)
                }
            }
        }
    }
}

private const val LITE_PREFS = "noor_admin_lite_mode"

/**
 * 3 — Global Emergency Low-Data Lite Mode Toggle.
 * Dial down heavy visual effects globally in one tap during peak traffic or slow connectivity,
 * remembering the prior full-quality flags so toggling off restores them faithfully.
 */
@Composable
fun AdminLowDataLiteModeCard(
    draftConfig: GlobalAppConfigDoc,
    isSuperAdmin: Boolean,
    onDraftChange: (GlobalAppConfigDoc) -> Unit,
    onPublishNow: (GlobalAppConfigDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val prefs = remember(context) { context.getSharedPreferences(LITE_PREFS, Context.MODE_PRIVATE) }

    val isLiteActive = !draftConfig.effectsStarlightEnabled &&
        !draftConfig.effectsAuroraEnabled &&
        !draftConfig.effects3DSplashEnabled &&
        draftConfig.effectsIntensity <= 0.65

    AdminPanelCard(
        modifier = modifier.testTag("admin_low_data_lite_mode_card"),
        accentBorder = if (isLiteActive) AdminPalette.AccentAmber.copy(alpha = 0.6f) else AdminPalette.AccentCyan.copy(alpha = 0.35f)
    ) {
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
                Icon(
                    imageVector = Icons.Rounded.DataSaverOn,
                    contentDescription = null,
                    tint = if (isLiteActive) AdminPalette.AccentAmber else AdminPalette.AccentCyan
                )
                Column {
                    Text(
                        text = L10n.pick(lang, "الوضع الخفيف للطوارئ (Low-Data Lite)", "Emergency Low-Data Lite Mode"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "يخفف المؤثرات والرسوم الثقيلة للجميع عند بطء الشبكة",
                            "Cuts heavy visual load globally during peak traffic"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            Switch(
                checked = isLiteActive,
                enabled = isSuperAdmin,
                onCheckedChange = { enableLite ->
                    val next = if (enableLite) {
                        prefs.edit()
                            .putBoolean("prev_starlight", draftConfig.effectsStarlightEnabled)
                            .putBoolean("prev_aurora", draftConfig.effectsAuroraEnabled)
                            .putBoolean("prev_3d_splash", draftConfig.effects3DSplashEnabled)
                            .putFloat("prev_intensity", draftConfig.effectsIntensity.toFloat())
                            .apply()
                        draftConfig.copy(
                            effectsStarlightEnabled = false,
                            effectsAuroraEnabled = false,
                            effects3DSplashEnabled = false,
                            effectsIntensity = 0.55
                        )
                    } else {
                        draftConfig.copy(
                            effectsStarlightEnabled = prefs.getBoolean("prev_starlight", true),
                            effectsAuroraEnabled = prefs.getBoolean("prev_aurora", true),
                            effects3DSplashEnabled = prefs.getBoolean("prev_3d_splash", true),
                            effectsIntensity = prefs.getFloat("prev_intensity", 1.0f).toDouble().coerceIn(0.6, 1.5)
                        )
                    }
                    onDraftChange(next)
                },
                colors = SwitchDefaults.colors(checkedTrackColor = AdminPalette.AccentAmber)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isLiteActive) {
                    L10n.pick(lang, "نشط الآن: الكثافة 55% · بدون شفق أو نجوم أو 3D ثقيل", "Active: 55% intensity · heavy effects paused")
                } else {
                    L10n.pick(lang, "الوضع الكامل: الكثافة ${(draftConfig.effectsIntensity * 100).toInt()}%", "Full mode: ${(draftConfig.effectsIntensity * 100).toInt()}% intensity")
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isLiteActive) AdminPalette.AccentAmber else AdminPalette.AccentEmerald,
                modifier = Modifier.weight(1f).align(Alignment.CenterVertically)
            )
            if (isSuperAdmin) {
                Button(
                    onClick = { onPublishNow(draftConfig) },
                    modifier = Modifier.heightIn(min = 40.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = L10n.pick(lang, "نشر الآن", "Apply Live"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * 4 — Live Geo Cities & Language Intelligence Card (100% real UserAccountDoc data).
 */
@Composable
fun AdminGeoAndLanguageIntelCard(
    users: List<UserAccountDoc>,
    onOpenUsersTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current

    val topCities = remember(users, lang) {
        users
            .groupBy { u ->
                val ar = u.cityNameAr.trim()
                val en = u.cityName.trim()
                if (lang.isRtl) ar.ifBlank { en.ifBlank { "غير محدد" } }
                else en.ifBlank { ar.ifBlank { "Unspecified" } }
            }
            .map { (city, list) -> city to list.size }
            .sortedByDescending { it.second }
            .take(5)
    }
    val maxCity = (topCities.firstOrNull()?.second ?: 1).coerceAtLeast(1)

    val langBreakdown = remember(users) {
        users
            .groupBy { it.preferredLanguage.lowercase(Locale.US).ifBlank { "ar" } }
            .map { (code, list) -> code.uppercase(Locale.US) to list.size }
            .sortedByDescending { it.second }
    }
    val verifiedCount = remember(users) { users.count { it.verified } }
    val activeCount = remember(users) { users.count { it.status.equals("ACTIVE", true) } }

    AdminPanelCard(
        modifier = modifier.testTag("admin_geo_language_intel_card"),
        accentBorder = AdminPalette.AccentIndigo.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.LocationCity, null, tint = AdminPalette.AccentIndigo)
                Column {
                    Text(
                        text = L10n.pick(lang, "توزيع المدن واللغات (الجمهور الحي)", "Geo & Language Intelligence"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "${users.size} مستخدم · $activeCount نشط · $verifiedCount موثّق",
                            "${users.size} users · $activeCount active · $verifiedCount verified"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenUsersTab,
                modifier = Modifier.heightIn(min = 38.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Group, null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(L10n.pick(lang, "الأعضاء", "Users"), fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (users.isEmpty()) {
            Text(
                text = L10n.pick(lang, "لا توجد حسابات مسجّلة لعرض التوزيع بعد.", "No registered accounts available yet."),
                style = MaterialTheme.typography.bodySmall,
                color = AdminPalette.TextSecondary
            )
        } else {
            // Top Cities horizontal bars
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                topCities.forEachIndexed { idx, (city, count) ->
                    val frac = (count.toFloat() / maxCity.toFloat()).coerceIn(0.06f, 1f)
                    val barColor = when (idx) {
                        0 -> AdminPalette.GoldLuxe
                        1 -> AdminPalette.AccentEmerald
                        else -> AdminPalette.AccentCyan
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = city,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(96.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(barColor)
                            )
                        }
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = barColor,
                            modifier = Modifier.width(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Language distribution pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(langBreakdown, key = { it.first }) { (code, count) ->
                    val pct = if (users.isNotEmpty()) (count * 100) / users.size else 0
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(0.8.dp, AdminPalette.AccentCyan.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Language, null, tint = AdminPalette.AccentCyan, modifier = Modifier.size(13.dp))
                        Text(
                            text = "$code · $pct% ($count)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary
                        )
                    }
                }
                if (verifiedCount > 0) {
                    item {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AdminPalette.GoldLuxe.copy(alpha = 0.14f))
                                .border(0.8.dp, AdminPalette.GoldLuxe.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(13.dp))
                            Text(
                                text = L10n.pick(lang, "موثّق: $verifiedCount", "Verified: $verifiedCount"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AdminPalette.GoldLuxe
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun wcagContrastRatio(c1: Color, c2: Color): Float {
    val l1 = c1.luminance()
    val l2 = c2.luminance()
    return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
}

/**
 * 5 — Live WCAG Theme Contrast & Readability Inspector.
 * Evaluates actual foreground/background contrast ratios for the active app theme preset
 * and Super Admin console palette so owners never ship unreadable combinations.
 */
@Composable
fun AdminThemeContrastInspectorCard(
    draftConfig: GlobalAppConfigDoc,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val preset = remember(draftConfig.themePreset) { NoorThemePreset.fromKey(draftConfig.themePreset) }
    val consoleColors = LocalAdminThemeColors.current

    val darkRatio = remember(preset) { wcagContrastRatio(Color(0xFFF6FBF8), preset.darkBgMid) }
    val lightRatio = remember(preset) { wcagContrastRatio(Color(0xFF0E2019), preset.lightBgTop) }
    val consoleRatio = remember(consoleColors) { wcagContrastRatio(consoleColors.textPrimary, consoleColors.bgCanvas) }

    AdminPanelCard(
        modifier = modifier.testTag("admin_contrast_inspector_card"),
        accentBorder = AdminPalette.AccentEmerald.copy(alpha = 0.40f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Contrast, null, tint = AdminPalette.AccentEmerald)
                Column {
                    Text(
                        text = L10n.pick(lang, "فاحص تباين القراءة (WCAG)", "Theme Contrast & Readability"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "يتأكد أن النص واضح وسهل القراءة في كل وضع", "Verifies crisp text legibility across modes"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = if (min(darkRatio, lightRatio) >= 7f) "AAA" else if (min(darkRatio, lightRatio) >= 4.5f) "AA" else "LOW",
                color = if (min(darkRatio, lightRatio) >= 4.5f) AdminPalette.AccentEmerald else AdminPalette.AccentAmber
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ContrastMetricTile(
                label = L10n.pick(lang, "الليلي", "Night"),
                ratio = darkRatio,
                modifier = Modifier.weight(1f)
            )
            ContrastMetricTile(
                label = L10n.pick(lang, "النهاري", "Day"),
                ratio = lightRatio,
                modifier = Modifier.weight(1f)
            )
            ContrastMetricTile(
                label = L10n.pick(lang, "الأدمن", "Console"),
                ratio = consoleRatio,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ContrastMetricTile(label: String, ratio: Float, modifier: Modifier = Modifier) {
    val grade = when {
        ratio >= 7.0f -> "AAA"
        ratio >= 4.5f -> "AA"
        else -> "WARN"
    }
    val color = when {
        ratio >= 7.0f -> AdminPalette.AccentEmerald
        ratio >= 4.5f -> AdminPalette.AccentCyan
        else -> AdminPalette.AccentAmber
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 10.sp, color = AdminPalette.TextSecondary, fontWeight = FontWeight.SemiBold)
        Text(
            text = String.format(Locale.US, "%.1f:1", ratio),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = AdminPalette.TextPrimary
        )
        Text(grade, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

/**
 * 6 — Owner Executive Vault Export Card.
 * Packages a clean, shareable executive audit & KPI bundle covering users, content, reciters,
 * ads, errors, security audit summary, and active global config settings in one tap.
 */
@Composable
fun AdminOwnerExecutiveVaultCard(
    kpis: AdminDashboardKpis,
    liveConfig: GlobalAppConfigDoc,
    users: List<UserAccountDoc>,
    cmsItems: List<CmsContentDoc>,
    reciters: List<CustomReciterItem>,
    adCards: List<AdCardDoc>,
    errorLogs: List<SystemErrorLogEntity>,
    auditLogs: List<AuditLogDoc>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val stampFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    AdminPanelCard(
        modifier = modifier.testTag("admin_owner_vault_card"),
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, null, tint = AdminPalette.GoldLuxe)
                Column {
                    Text(
                        text = L10n.pick(lang, "خزينة التقرير التنفيذي الشامل للمالك", "Owner Executive Vault Export"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "تصدير ملخص كامل للنظام والإعدادات والأمان بضغطة زر", "One-tap full system, config & security brief"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(label = "VAULT", color = AdminPalette.GoldLuxe)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                val bundle = buildString {
                    appendLine("=== NOOR SUPER ADMIN EXECUTIVE VAULT ===")
                    appendLine("Generated: ${stampFmt.format(Date())}")
                    appendLine()
                    appendLine("[KPIs]")
                    appendLine("Total Users: ${users.size} (DAU: ${kpis.dailyActiveUsers} / MAU: ${kpis.monthlyActiveUsers})")
                    appendLine("Verified Users: ${users.count { it.verified }}")
                    appendLine("Quran Verses Read: ${kpis.totalQuranVersesRead}")
                    appendLine("Adhkar Completed: ${kpis.totalAdhkarCompleted}")
                    appendLine("Tasbih Taps: ${kpis.totalTasbihTaps}")
                    appendLine("Audio Plays: ${kpis.totalAudioPlays}")
                    appendLine("Health Score: ${kpis.systemHealthScore}/100")
                    appendLine()
                    appendLine("[ECOSYSTEM INVENTORY]")
                    appendLine("CMS Entries: ${cmsItems.size} (Published: ${cmsItems.count { it.status == "PUBLISHED" }})")
                    appendLine("Custom Reciters: ${reciters.size}")
                    appendLine("Ad Cards: ${adCards.size} (Enabled: ${adCards.count { it.enabled }})")
                    appendLine("Open Tickets: ${kpis.openSupportTickets} | Reports: ${kpis.pendingUserReports}")
                    appendLine()
                    appendLine("[ACTIVE CONFIG]")
                    appendLine("Theme: ${liveConfig.themePreset} | Shape: ${liveConfig.uiShapeStyle}")
                    appendLine("Seasonal Mode: ${liveConfig.seasonalEventMode}")
                    appendLine("Maintenance Mode: ${liveConfig.maintenanceMode}")
                    appendLine("Urgent Ticker: ${liveConfig.urgentTickerEnabled} (${liveConfig.urgentTickerAr})")
                    appendLine("Effects Intensity: ${(liveConfig.effectsIntensity * 100).toInt()}%")
                    appendLine()
                    appendLine("[SECURITY & ERRORS]")
                    appendLine("Audit Events Loaded: ${auditLogs.size}")
                    appendLine("Runtime Error Logs: ${errorLogs.size}")
                    appendLine("========================================")
                }
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "NOOR Executive Vault")
                    putExtra(Intent.EXTRA_TEXT, bundle)
                }
                context.startActivity(Intent.createChooser(share, "Export Executive Vault"))
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .testTag("admin_export_executive_vault_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AdminPalette.GoldLuxe,
                contentColor = Color.Black
            )
        ) {
            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = L10n.pick(lang, "تصدير ومشاركة حزمة المالك الكاملة", "Export Complete Executive Brief"),
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
