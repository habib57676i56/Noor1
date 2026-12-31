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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.AppVersionGate
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.cloud.UserAccountDoc
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import java.util.Locale

private enum class VersionBucket {
    UP_TO_DATE,
    OUTDATED,
    UNREPORTED
}

private data class VersionDistributionRow(
    val versionKey: String,
    val versionName: String,
    val versionCode: Long,
    val count: Int,
    val bucket: VersionBucket
)

private data class ClassifiedUserVersion(
    val user: UserAccountDoc,
    val bucket: VersionBucket,
    val versionKey: String,
    val normalizedVersion: String,
    val versionCode: Long,
    val lastSeenMs: Long
)

private fun buildVersionKey(version: String, versionCode: Long): String {
    val norm = AppVersionGate.normalizeVersionString(version)
    return when {
        norm.isBlank() && versionCode <= 0L -> "__UNREPORTED__"
        versionCode > 0L -> "${norm.ifBlank { "?" }}#$versionCode"
        else -> "$norm#0"
    }
}

private fun formatVersionTag(normalizedVersion: String, versionCode: Long): String {
    val name = normalizedVersion.ifBlank { "—" }
    return if (versionCode > 0L) "v$name · #$versionCode" else "v$name"
}

internal fun formatAndroidApiLabel(apiLevel: Long): String = when (apiLevel.toInt()) {
    37 -> "Android 17 (API 37)"
    36 -> "Android 16 (API 36)"
    35 -> "Android 15 (API 35)"
    34 -> "Android 14 (API 34)"
    33 -> "Android 13 (API 33)"
    32 -> "Android 12L (API 32)"
    31 -> "Android 12 (API 31)"
    30 -> "Android 11 (API 30)"
    29 -> "Android 10 (API 29)"
    28 -> "Android 9 (API 28)"
    27 -> "Android 8.1 (API 27)"
    26 -> "Android 8.0 (API 26)"
    25 -> "Android 7.1 (API 25)"
    24 -> "Android 7.0 (API 24)"
    else -> "API $apiLevel"
}

/**
 * Super Admin Ultra-Accurate App Version Adoption & Outdated Users Radar.
 * Zero extra Firestore listeners and zero fabricated versions:
 *  - Up-to-Date: reported appVersion/appVersionCode >= selected target
 *  - Outdated: reported appVersion/appVersionCode < selected target
 *  - Pre-tracking (Unreported): account has not opened a build with version telemetry yet
 */
@Composable
fun AdminAppVersionRadarCard(
    users: List<UserAccountDoc>,
    globalConfig: GlobalAppConfigDoc,
    canMessageUsers: Boolean,
    onMessageUser: (UserAccountDoc) -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val nowMs = remember(users.size) { System.currentTimeMillis() }

    val installedVer = remember(context) {
        AppVersionGate.normalizeVersionString(AppVersionGate.resolveInstalledVersion(context))
    }
    val installedCode = remember(context) {
        AppVersionGate.resolveInstalledVersionCode(context)
    }
    val minVer = remember(globalConfig.minSupportedVersion) {
        AppVersionGate.normalizeVersionString(globalConfig.minSupportedVersion)
            .ifBlank { installedVer }
    }

    var targetMode by remember { mutableIntStateOf(0) } // 0 = Latest detected, 1 = Mandatory minSupportedVersion
    var statusFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = UpToDate, 2 = Outdated, 3 = Unreported
    var selectedVersionKey by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showAllRows by remember { mutableStateOf(false) }

    val latestDetected = remember(users, installedVer, installedCode, minVer) {
        val candidates = buildList {
            if (installedVer.isNotBlank()) add(installedVer to installedCode)
            if (minVer.isNotBlank()) add(minVer to 0L)
            users.forEach { u ->
                val v = AppVersionGate.normalizeVersionString(u.appVersion)
                if (v.isNotBlank()) add(v to u.appVersionCode)
            }
        }
        candidates.maxWithOrNull { a, b ->
            val cmp = AppVersionGate.compareVersions(a.first, b.first)
            if (cmp != 0) cmp else a.second.compareTo(b.second)
        } ?: (installedVer to installedCode)
    }

    val targetVersion = if (targetMode == 0) latestDetected.first else minVer
    val targetVersionCode = if (targetMode == 0) latestDetected.second else 0L

    val classified = remember(users, targetVersion, targetVersionCode) {
        users.map { u ->
            val norm = AppVersionGate.normalizeVersionString(u.appVersion)
            val code = u.appVersionCode
            val bucket = when {
                norm.isBlank() && code <= 0L -> VersionBucket.UNREPORTED
                norm.isBlank() -> {
                    if (targetVersionCode > 0L && code >= targetVersionCode) VersionBucket.UP_TO_DATE
                    else VersionBucket.OUTDATED
                }
                else -> {
                    val semCmp = AppVersionGate.compareVersions(norm, targetVersion)
                    when {
                        semCmp > 0 -> VersionBucket.UP_TO_DATE
                        semCmp < 0 -> VersionBucket.OUTDATED
                        targetVersionCode > 0L && code > 0L ->
                            if (code >= targetVersionCode) VersionBucket.UP_TO_DATE else VersionBucket.OUTDATED
                        else -> VersionBucket.UP_TO_DATE
                    }
                }
            }
            ClassifiedUserVersion(
                user = u,
                bucket = bucket,
                versionKey = buildVersionKey(norm, code),
                normalizedVersion = norm,
                versionCode = code,
                lastSeenMs = resolveUserBestLastSeenMs(u)
            )
        }.sortedWith(
            compareBy<ClassifiedUserVersion> {
                when (it.bucket) {
                    VersionBucket.OUTDATED -> 0
                    VersionBucket.UNREPORTED -> 1
                    VersionBucket.UP_TO_DATE -> 2
                }
            }.thenByDescending { it.lastSeenMs }
        )
    }

    val totalCount = classified.size
    val upToDateCount = remember(classified) { classified.count { it.bucket == VersionBucket.UP_TO_DATE } }
    val outdatedCount = remember(classified) { classified.count { it.bucket == VersionBucket.OUTDATED } }
    val unreportedCount = remember(classified) { classified.count { it.bucket == VersionBucket.UNREPORTED } }
    val reportedCount = upToDateCount + outdatedCount

    val adoptionOfReportedPct = if (reportedCount > 0) (upToDateCount * 100.0) / reportedCount else 0.0
    val adoptionOfTotalPct = if (totalCount > 0) (upToDateCount * 100.0) / totalCount else 0.0

    val distribution = remember(classified) {
        classified
            .groupBy { it.versionKey }
            .map { (key, list) ->
                val sample = list.first()
                VersionDistributionRow(
                    versionKey = key,
                    versionName = sample.normalizedVersion,
                    versionCode = sample.versionCode,
                    count = list.size,
                    bucket = sample.bucket
                )
            }
            .sortedWith { a, b ->
                when {
                    a.bucket == VersionBucket.UNREPORTED && b.bucket != VersionBucket.UNREPORTED -> 1
                    a.bucket != VersionBucket.UNREPORTED && b.bucket == VersionBucket.UNREPORTED -> -1
                    else -> {
                        val semCmp = AppVersionGate.compareVersions(b.versionName, a.versionName)
                        if (semCmp != 0) semCmp else b.versionCode.compareTo(a.versionCode)
                    }
                }
            }
    }

    val filteredRows = remember(classified, statusFilter, selectedVersionKey, searchQuery) {
        val q = searchQuery.trim()
        classified.filter { item ->
            val matchStatus = when (statusFilter) {
                1 -> item.bucket == VersionBucket.UP_TO_DATE
                2 -> item.bucket == VersionBucket.OUTDATED
                3 -> item.bucket == VersionBucket.UNREPORTED
                else -> true
            }
            val matchVersion = selectedVersionKey == null || item.versionKey == selectedVersionKey
            val matchQuery = q.isEmpty() ||
                item.user.displayName.contains(q, ignoreCase = true) ||
                item.user.email.contains(q, ignoreCase = true) ||
                item.user.cityName.contains(q, ignoreCase = true) ||
                item.user.cityNameAr.contains(q, ignoreCase = true) ||
                item.user.deviceModel.contains(q, ignoreCase = true) ||
                item.normalizedVersion.contains(q, ignoreCase = true) ||
                (item.versionCode > 0L && item.versionCode.toString().contains(q))
            matchStatus && matchVersion && matchQuery
        }
    }

    val visibleRows = remember(filteredRows, showAllRows) {
        if (showAllRows) filteredRows else filteredRows.take(20)
    }

    val shareReport: () -> Unit = {
        val sb = StringBuilder()
        sb.appendLine("NOOR — App Version Adoption Report")
        sb.appendLine("Target Version: ${formatVersionTag(targetVersion, targetVersionCode)} (${if (targetMode == 0) "Latest" else "Min Supported"})")
        sb.appendLine("Total Users: $totalCount")
        sb.appendLine("Up-to-Date: $upToDateCount (${String.format(Locale.US, "%.1f%%", adoptionOfTotalPct)} total | ${String.format(Locale.US, "%.1f%%", adoptionOfReportedPct)} reported)")
        sb.appendLine("Outdated: $outdatedCount")
        sb.appendLine("Pre-tracking (Unreported): $unreportedCount")
        sb.appendLine()
        sb.appendLine("Distribution:")
        distribution.forEach { d ->
            val label = if (d.bucket == VersionBucket.UNREPORTED) "Pre-tracking" else formatVersionTag(d.versionName, d.versionCode)
            val pct = if (totalCount > 0) (d.count * 100.0) / totalCount else 0.0
            sb.appendLine("• $label: ${d.count} (${String.format(Locale.US, "%.1f%%", pct)})")
        }
        val outdatedUsers = classified.filter { it.bucket == VersionBucket.OUTDATED }
        if (outdatedUsers.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Outdated Users (${outdatedUsers.size}):")
            outdatedUsers.take(100).forEach { o ->
                val name = o.user.displayName.ifBlank { "Member" }
                val dev = o.user.deviceModel.ifBlank { "Unknown device" }
                sb.appendLine("- $name | ${o.user.email} | ${formatVersionTag(o.normalizedVersion, o.versionCode)} | $dev")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "NOOR Version Adoption Report ($targetVersion)")
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, L10n.pick(lang, "مشاركة تقرير الإصدارات", "Share Version Report")))
        }
    }

    val emerald = AdminPalette.AccentEmerald
    val rose = AdminPalette.AccentRose
    val amber = AdminPalette.AccentAmber
    val slate = AdminPalette.TextMuted

    AdminPanelCard(
        modifier = Modifier.testTag("admin_app_version_radar_card"),
        accentBorder = emerald.copy(alpha = 0.45f)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(emerald.copy(alpha = 0.16f))
                        .border(1.dp, emerald.copy(alpha = 0.48f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = emerald,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(lang, "رادار تحديثات التطبيق (دقة عالية)", "App Version Adoption Radar"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "الهدف: ${formatVersionTag(targetVersion, targetVersionCode)} · $reportedCount/$totalCount مُبلّغ",
                            "Target: ${formatVersionTag(targetVersion, targetVersionCode)} · $reportedCount/$totalCount reported"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = shareReport,
                modifier = Modifier.testTag("version_radar_share_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.IosShare,
                    contentDescription = L10n.pick(lang, "تصدير تقرير الإصدارات", "Export version report"),
                    tint = AdminPalette.AccentCyan
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Target Version Comparison Mode Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminFilterPill(
                label = L10n.pick(
                    lang,
                    "أحدث إصدار (${latestDetected.first})",
                    "Latest (${latestDetected.first})"
                ),
                selected = targetMode == 0,
                onClick = { targetMode = 0 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("version_radar_mode_latest")
            )
            AdminFilterPill(
                label = L10n.pick(
                    lang,
                    "الحد الأدنى ($minVer)",
                    "Min Required ($minVer)"
                ),
                selected = targetMode == 1,
                onClick = { targetMode = 1 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("version_radar_mode_min")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Exact Adoption Headline + Stacked Proportional Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = L10n.pick(lang, "نسبة التحديث من المُبلّغين", "Adoption (of reported)"),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.TextSecondary
                )
                Text(
                    text = String.format(Locale.US, "%.1f%%", adoptionOfReportedPct),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontFamily = FontFamily.Monospace
                    ),
                    fontWeight = FontWeight.Bold,
                    color = emerald
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = L10n.pick(lang, "من إجمالي الحسابات", "Of all accounts"),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.TextMuted
                )
                Text(
                    text = String.format(Locale.US, "%.1f%%", adoptionOfTotalPct),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontFamily = FontFamily.Monospace
                    ),
                    fontWeight = FontWeight.Bold,
                    color = AdminPalette.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(50))
        ) {
            val totalF = totalCount.coerceAtLeast(1).toFloat()
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                size = Size(w, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f)
            )
            var cursor = 0f
            val upW = (upToDateCount / totalF) * w
            val outW = (outdatedCount / totalF) * w
            val unW = (unreportedCount / totalF) * w
            if (upW > 0f) {
                drawRect(color = emerald, topLeft = Offset(cursor, 0f), size = Size(upW, h))
                cursor += upW
            }
            if (outW > 0f) {
                drawRect(color = rose, topLeft = Offset(cursor, 0f), size = Size(outW, h))
                cursor += outW
            }
            if (unW > 0f) {
                drawRect(color = slate.copy(alpha = 0.55f), topLeft = Offset(cursor, 0f), size = Size(unW, h))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3 Exact Summary Counters (tappable to filter)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VersionBucketMiniStat(
                modifier = Modifier.weight(1f),
                label = L10n.pick(lang, "محدَّث", "Updated"),
                count = upToDateCount,
                total = totalCount,
                color = emerald,
                selected = statusFilter == 1,
                onClick = { statusFilter = if (statusFilter == 1) 0 else 1 }
            )
            VersionBucketMiniStat(
                modifier = Modifier.weight(1f),
                label = L10n.pick(lang, "لم يحدّث", "Outdated"),
                count = outdatedCount,
                total = totalCount,
                color = rose,
                selected = statusFilter == 2,
                onClick = { statusFilter = if (statusFilter == 2) 0 else 2 }
            )
            VersionBucketMiniStat(
                modifier = Modifier.weight(1f),
                label = L10n.pick(lang, "قبل التتبع", "Unreported"),
                count = unreportedCount,
                total = totalCount,
                color = slate,
                selected = statusFilter == 3,
                onClick = { statusFilter = if (statusFilter == 3) 0 else 3 }
            )
        }

        // Honest explanation note for legacy accounts
        if (unreportedCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = L10n.pick(
                    lang,
                    "ملاحظة دقيقة: الحسابات المصنفة «قبل التتبع» ($unreportedCount) لم تفتح بعد هذا التحديث الجديد ليُرسل إصدارها الحقيقي.",
                    "Accuracy note: $unreportedCount account(s) marked Pre-tracking have not opened this telemetry build yet, so their exact version is honestly unreported."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = amber.copy(alpha = 0.9f),
                lineHeight = 16.sp
            )
        }

        // Exact Version Distribution Breakdown Matrix
        if (distribution.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = L10n.pick(lang, "توزيع الإصدارات الفعلي", "Exact Version Distribution"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AdminPalette.TextPrimary
                )
                if (selectedVersionKey != null) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedVersionKey = null }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = L10n.pick(lang, "مسح التحديد", "Clear"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.AccentCyan
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                distribution.forEach { row ->
                    val rowColor = when (row.bucket) {
                        VersionBucket.UP_TO_DATE -> emerald
                        VersionBucket.OUTDATED -> rose
                        VersionBucket.UNREPORTED -> slate
                    }
                    val sharePct = if (totalCount > 0) (row.count * 100.0) / totalCount else 0.0
                    val isSelected = selectedVersionKey == row.versionKey
                    val label = if (row.bucket == VersionBucket.UNREPORTED) {
                        L10n.pick(lang, "قبل التتبع (غير مُبلّغ بعد)", "Pre-tracking (unreported)")
                    } else {
                        formatVersionTag(row.versionName, row.versionCode)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) rowColor.copy(alpha = 0.16f)
                                else Color.White.copy(alpha = 0.04f)
                            )
                            .border(
                                1.dp,
                                if (isSelected) rowColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                selectedVersionKey = if (isSelected) null else row.versionKey
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(rowColor)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = AdminPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${row.count} · ${String.format(Locale.US, "%.1f%%", sharePct)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontFamily = FontFamily.Monospace
                                ),
                                fontWeight = FontWeight.Bold,
                                color = rowColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((sharePct / 100.0).toFloat().coerceIn(0f, 1f))
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(rowColor)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        Spacer(modifier = Modifier.height(12.dp))

        // Search + Filter Chips
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("version_radar_search_input"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = L10n.pick(lang, "مسح البحث", "Clear search")
                        )
                    }
                }
            },
            placeholder = {
                Text(
                    L10n.pick(
                        lang,
                        "ابحث بالاسم، البريد، المدينة، الجهاز، أو الإصدار...",
                        "Search name, email, city, device, or version..."
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val pills = listOf(
                0 to L10n.pick(lang, "الكل ($totalCount)", "All ($totalCount)"),
                2 to L10n.pick(lang, "لم يحدّثوا ($outdatedCount)", "Outdated ($outdatedCount)"),
                1 to L10n.pick(lang, "محدَّثون ($upToDateCount)", "Updated ($upToDateCount)"),
                3 to L10n.pick(lang, "غير مُبلّغ ($unreportedCount)", "Unreported ($unreportedCount)")
            )
            items(pills) { (idx, label) ->
                AdminFilterPill(
                    label = label,
                    selected = statusFilter == idx,
                    onClick = { statusFilter = idx }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Exact Per-User Version Roster
        if (filteredRows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = L10n.pick(lang, "لا توجد حسابات مطابقة للتصفية الحالية.", "No accounts match the active filter."),
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminPalette.TextMuted
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                visibleRows.forEach { item ->
                    val u = item.user
                    val color = when (item.bucket) {
                        VersionBucket.UP_TO_DATE -> emerald
                        VersionBucket.OUTDATED -> rose
                        VersionBucket.UNREPORTED -> slate
                    }
                    val statusIcon = when (item.bucket) {
                        VersionBucket.UP_TO_DATE -> Icons.Rounded.CheckCircle
                        VersionBucket.OUTDATED -> Icons.Rounded.WarningAmber
                        VersionBucket.UNREPORTED -> Icons.Rounded.HelpOutline
                    }
                    val versionLabel = if (item.bucket == VersionBucket.UNREPORTED) {
                        L10n.pick(lang, "قبل التتبع", "Pre-tracking")
                    } else {
                        formatVersionTag(item.normalizedVersion, item.versionCode)
                    }
                    val cityLabel = L10n.pick(
                        lang,
                        u.cityNameAr.ifBlank { u.cityName.ifBlank { "—" } },
                        u.cityName.ifBlank { "—" }
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.035f))
                            .border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = u.displayName.ifBlank { "NOOR Member" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            AdminStatusBadge(label = versionLabel, color = color)
                        }

                        Text(
                            text = "${u.email} · $cityLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (u.deviceModel.isNotBlank() || u.osApiLevel > 0L) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneAndroid,
                                    contentDescription = null,
                                    tint = AdminPalette.AccentCyan.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp)
                                )
                                val deviceInfo = buildString {
                                    if (u.deviceModel.isNotBlank()) append(u.deviceModel)
                                    if (u.osApiLevel > 0L) {
                                        if (isNotEmpty()) append(" · ")
                                        append(formatAndroidApiLabel(u.osApiLevel))
                                    }
                                }
                                Text(
                                    text = deviceInfo,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = AdminPalette.AccentCyan.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "آخر فتح: ${formatExactDayHour(item.lastSeenMs, lang, false)} (${formatRelativeTimeAgo(item.lastSeenMs, nowMs, lang)})",
                                    "Last open: ${formatExactDayHour(item.lastSeenMs, lang, false)} (${formatRelativeTimeAgo(item.lastSeenMs, nowMs, lang)})"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (canMessageUsers && item.bucket != VersionBucket.UP_TO_DATE) {
                                IconButton(
                                    onClick = { onMessageUser(u) },
                                    modifier = Modifier.testTag("version_radar_remind_${u.uid.ifBlank { u.id }}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = L10n.pick(lang, "إرسال تذكير بالتحديث", "Send update reminder"),
                                        tint = emerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredRows.size > 20) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showAllRows = !showAllRows },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("version_radar_toggle_all"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AdminPalette.AccentCyan.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminPalette.AccentCyan)
                ) {
                    Text(
                        text = if (showAllRows) {
                            L10n.pick(lang, "إظهار أول 20 فقط", "Show first 20")
                        } else {
                            L10n.pick(
                                lang,
                                "عرض جميع النتائج (${filteredRows.size})",
                                "Show all results (${filteredRows.size})"
                            )
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionBucketMiniStat(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    total: Int,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val pct = if (total > 0) (count * 100.0) / total else 0.0
    Column(
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) color.copy(alpha = 0.18f) else color.copy(alpha = 0.08f))
            .border(
                width = if (selected) 1.4.dp else 0.9.dp,
                color = if (selected) color else color.copy(alpha = 0.35f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum",
                fontFamily = FontFamily.Monospace
            ),
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AdminPalette.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = String.format(Locale.US, "%.1f%%", pct),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
                fontSize = 10.sp
            ),
            color = AdminPalette.TextSecondary,
            maxLines = 1
        )
    }
}
