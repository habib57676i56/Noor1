package com.example.ui.admin

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.cloud.AdminMessageDoc
import com.example.data.cloud.AdminMessagePriority
import com.example.data.cloud.AdminMessageType
import com.example.data.cloud.AdminRole
import com.example.data.cloud.UserAccountDoc
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.viewmodel.AdminDashboardKpis
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class AmbassadorRow(
    val user: UserAccountDoc,
    val score: Long,
    val rank: Int
)

/**
 * #1 — NOOR Ambassadors Leaderboard & Appreciation Certificate Generator.
 * Ranks real users by live worship engagement (Quran + Adhkar + Tasbih + Audio).
 * Lets the Owner grant the "سفير نور" verified badge, send a thank-you message,
 * or generate & share a royal 1080×1350 PNG appreciation certificate for that exact user.
 */
@Composable
fun AdminAmbassadorsLeaderboardCard(
    users: List<UserAccountDoc>,
    canManageUsers: Boolean,
    canSendMessages: Boolean,
    onGrantAmbassadorBadge: (UserAccountDoc) -> Unit,
    onSendThankYou: (AdminMessageDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val nf = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val topAmbassadors = remember(users) {
        users.map { u ->
            val score = u.quranVersesRead + (u.adhkarCompleted * 2L) + (u.tasbihCount / 10L) + (u.audioPlays * 5L)
            u to score
        }
            .sortedByDescending { it.second }
            .take(6)
            .mapIndexed { idx, (u, score) -> AmbassadorRow(u, score, idx + 1) }
    }

    var thankedIds by remember { mutableStateOf(setOf<String>()) }

    AdminPanelCard(
        modifier = modifier.testTag("admin_ambassadors_leaderboard_card"),
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.55f)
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
                Icon(Icons.Rounded.EmojiEvents, null, tint = AdminPalette.GoldLuxe)
                Column {
                    Text(
                        text = L10n.pick(lang, "منصة «سفراء نور» والشهادات", "NOOR Ambassadors & Certificates"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.GoldLuxe
                    )
                    Text(
                        text = L10n.pick(lang, "أكثر المستخدمين نشاطاً · منح شارة التوثيق أو شهادة شكر PNG", "Top community members · badge grant & shareable PNG certificate"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(label = "TOP ${topAmbassadors.size}", color = AdminPalette.GoldLuxe)
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (topAmbassadors.isEmpty()) {
            Text(
                text = L10n.pick(lang, "لا توجد بيانات مستخدمين كافية حالياً.", "No user engagement records yet."),
                style = MaterialTheme.typography.bodySmall,
                color = AdminPalette.TextSecondary
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                topAmbassadors.forEach { row ->
                    val u = row.user
                    val key = u.uid.ifBlank { u.email }
                    val rankColor = when (row.rank) {
                        1 -> AdminPalette.GoldLuxe
                        2 -> Color(0xFFD1D5DB)
                        3 -> Color(0xFFCD7F32)
                        else -> AdminPalette.AccentCyan
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(rankColor.copy(alpha = 0.08f))
                            .border(0.9.dp, rankColor.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(rankColor.copy(alpha = 0.22f))
                                    .border(1.dp, rankColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("#${row.rank}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = rankColor)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = u.displayName.ifBlank { u.email.ifBlank { "NOOR Member" } },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = AdminPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (u.verified) {
                                        Icon(Icons.Rounded.Verified, null, tint = AdminPalette.AccentCyan, modifier = Modifier.size(15.dp))
                                    }
                                }
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "قرآن: ${u.quranVersesRead} · أذكار: ${u.adhkarCompleted} · تسبيح: ${u.tasbihCount}",
                                        "Quran: ${u.quranVersesRead} · Adhkar: ${u.adhkarCompleted} · Tasbih: ${u.tasbihCount}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${nf.format(row.score)} pt",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = rankColor
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onGrantAmbassadorBadge(u) },
                                enabled = canManageUsers && !(u.verified && u.verifiedBadgeLabel == "سفير نور"),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Verified, null, modifier = Modifier.size(15.dp), tint = AdminPalette.AccentCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (u.verified && u.verifiedBadgeLabel == "سفير نور") {
                                        L10n.pick(lang, "سفير ✓", "Granted")
                                    } else {
                                        L10n.pick(lang, "منح شارة", "Badge")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = {
                                    shareAmbassadorCertificatePng(context, u, row.rank, row.score)
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AdminPalette.GoldLuxe.copy(alpha = 0.16f))
                            ) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = "Share Certificate", tint = AdminPalette.GoldLuxe, modifier = Modifier.size(19.dp))
                            }
                            IconButton(
                                onClick = {
                                    onSendThankYou(
                                        AdminMessageDoc(
                                            targetType = "USER",
                                            targetGroup = "AMBASSADOR",
                                            targetUserUid = u.uid,
                                            targetUserEmail = u.email,
                                            titleAr = "شكر وتقدير — سفير نور",
                                            titleEn = "Thank You — NOOR Ambassador",
                                            bodyAr = "جزاك الله خيراً على مواظبتك المميزة وتصدرك المرتبة #${row.rank} في تطبيق نور.",
                                            bodyEn = "Thank you for your inspiring devotion and reaching rank #${row.rank} in NOOR.",
                                            messageType = AdminMessageType.SYSTEM.key,
                                            priority = AdminMessagePriority.NORMAL.key,
                                            active = true
                                        )
                                    )
                                    thankedIds = thankedIds + key
                                },
                                enabled = canSendMessages && key !in thankedIds,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AdminPalette.AccentEmerald.copy(alpha = 0.16f))
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send Thanks", tint = AdminPalette.AccentEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shareAmbassadorCertificatePng(
    context: Context,
    user: UserAccountDoc,
    rank: Int,
    score: Long
) {
    runCatching {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFF061E19.toInt(), 0xFF0B352D.toInt(), 0xFF1A2416.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f
            color = 0xFFE6C56E.toInt()
        }
        c.drawRoundRect(RectF(50f, 50f, w - 50f, h - 50f), 44f, 44f, border)
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = 0x88E6C56E.toInt()
        }
        c.drawRoundRect(RectF(78f, 78f, w - 78f, h - 78f), 32f, 32f, innerBorder)

        val goldBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6C56E.toInt()
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6FFFFFF.toInt()
            textSize = 36f
            textAlign = Paint.Align.CENTER
        }

        c.drawText("NOOR · نور", w / 2f, 220f, goldBold)
        c.drawText("شهادة شكر وتقدير — سفير نور", w / 2f, 330f, goldBold)
        c.drawText("Certificate of Appreciation", w / 2f, 390f, body)

        val displayName = user.displayName.ifBlank { user.email.ifBlank { "NOOR Member" } }
        c.drawText(displayName, w / 2f, 560f, whiteBold)
        c.drawText("Rank #$rank  ·  ${NumberFormat.getIntegerInstance(Locale.US).format(score)} pts", w / 2f, 650f, goldBold)

        val stats = listOf(
            "Quran Verses: ${user.quranVersesRead}",
            "Adhkar Completed: ${user.adhkarCompleted}",
            "Tasbih Taps: ${user.tasbihCount}",
            "Audio Plays: ${user.audioPlays}"
        )
        var y = 780f
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF }
        stats.forEach { s ->
            c.drawRoundRect(RectF(170f, y - 50f, w - 170f, y + 36f), 22f, 22f, boxBg)
            c.drawText(s, w / 2f, y + 6f, body)
            y += 108f
        }

        c.drawText(SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()), w / 2f, h - 130f, goldBold)

        val dir = File(context.cacheDir, "shared_certificates").apply { mkdirs() }
        val file = File(dir, "noor_ambassador_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, "Share Ambassador Certificate"))
    }
}

/**
 * #5 — Feature Adoption Funnel.
 * Measures exact % of real UserAccountDoc records engaging with Quran, Adhkar, Tasbih & Audio.
 */
@Composable
fun AdminFeatureAdoptionFunnelCard(
    users: List<UserAccountDoc>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val total = users.size.coerceAtLeast(1)

    val rows = remember(users) {
        listOf(
            Triple(L10n.pick(lang, "إجمالي الحسابات", "Registered Accounts"), users.size, AdminPalette.AccentCyan),
            Triple(L10n.pick(lang, "قرأوا القرآن الكريم", "Used Quran Reader"), users.count { it.quranVersesRead > 0 }, AdminPalette.AccentEmerald),
            Triple(L10n.pick(lang, "أتمّوا الأذكار", "Completed Adhkar"), users.count { it.adhkarCompleted > 0 }, AdminPalette.GoldLuxe),
            Triple(L10n.pick(lang, "استخدموا المسبحة", "Used Tasbih"), users.count { it.tasbihCount > 0 }, AdminPalette.AccentIndigo),
            Triple(L10n.pick(lang, "استمعوا للتلاوات", "Played Audio"), users.count { it.audioPlays > 0 }, AdminPalette.AccentAmber)
        )
    }
    val lowest = remember(rows) { rows.drop(1).minByOrNull { it.second } }

    AdminPanelCard(
        modifier = modifier.testTag("admin_feature_funnel_card"),
        accentBorder = AdminPalette.AccentCyan.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.FilterAlt, null, tint = AdminPalette.AccentCyan)
                Column {
                    Text(
                        text = L10n.pick(lang, "قمع استخدام ميزات التطبيق", "Feature Adoption Funnel"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "نسبة التفاعل الحقيقية لكل قسم بين المستخدمين", "Real adoption share across active NOOR modules"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(label = "FUNNEL", color = AdminPalette.AccentCyan)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { (label, count, color) ->
                val pct = if (users.isEmpty()) 0 else ((count * 100f) / total).toInt().coerceIn(0, 100)
                val ratio = if (users.isEmpty()) 0f else (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = AdminPalette.TextPrimary)
                        Text("$count · $pct%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                        drawRoundRect(
                            color = AdminPalette.SurfaceElevated,
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                            size = size
                        )
                        if (ratio > 0f) {
                            drawRoundRect(
                                color = color,
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                                size = Size(size.width * ratio, size.height)
                            )
                        }
                    }
                }
            }
        }

        if (users.isNotEmpty() && lowest != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = L10n.pick(
                    lang,
                    "فرصة نمو: قسم «${lowest.first}» لديه أقل نسبة استخدام حالياً (${lowest.second} مستخدم).",
                    "Growth opportunity: '${lowest.first}' currently has the lowest reach (${lowest.second} users)."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.GoldLuxe
            )
        }
    }
}

/**
 * #6 — UTF-8 BOM CSV / Excel Report Exporter.
 * Exports safe public operational fields (zero passwords/tokens!) directly to a CSV file
 * compatible with Microsoft Excel (Arabic preserved cleanly via UTF-8 BOM) & Google Sheets.
 */
@Composable
fun AdminCsvExporterCard(
    users: List<UserAccountDoc>,
    kpis: AdminDashboardKpis,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current

    AdminPanelCard(
        modifier = modifier.testTag("admin_csv_exporter_card"),
        accentBorder = AdminPalette.AccentEmerald.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Download, null, tint = AdminPalette.AccentEmerald)
                Column {
                    Text(
                        text = L10n.pick(lang, "تصدير التقارير بصيغة CSV (Excel)", "CSV / Excel Report Exporter"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "متوافق مع Excel و Google Sheets بالعربية (UTF-8 BOM)", "Arabic-safe UTF-8 CSV exports · zero private secrets"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(label = "CSV", color = AdminPalette.AccentEmerald)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { exportUsersCsv(context, users, lang.isRtl) },
                enabled = users.isNotEmpty(),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminPalette.AccentEmerald,
                    contentColor = Color(0xFF031B14)
                )
            ) {
                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(L10n.pick(lang, "تصدير المستخدمين", "Export Users"), fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            OutlinedButton(
                onClick = { exportKpisCsv(context, kpis, lang.isRtl) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(L10n.pick(lang, "تصدير الإحصائيات", "Export KPIs"), fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

private fun csvEscape(value: String): String {
    val clean = value.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
    return "\"$clean\""
}

private fun exportUsersCsv(context: Context, users: List<UserAccountDoc>, isRtl: Boolean) {
    runCatching {
        val sb = StringBuilder("\uFEFF") // UTF-8 BOM for Arabic Excel rendering
        sb.appendLine("DisplayName,Email,Role,Status,Verified,BadgeLabel,Language,CityEn,CityAr,Latitude,Longitude,QuranVerses,AdhkarCompleted,TasbihCount,AudioPlays")
        users.forEach { u ->
            sb.appendLine(
                listOf(
                    csvEscape(u.displayName),
                    csvEscape(u.email),
                    csvEscape(u.role),
                    csvEscape(u.status),
                    u.verified.toString(),
                    csvEscape(u.verifiedBadgeLabel),
                    csvEscape(u.preferredLanguage),
                    csvEscape(u.cityName),
                    csvEscape(u.cityNameAr),
                    String.format(Locale.US, "%.5f", u.latitude),
                    String.format(Locale.US, "%.5f", u.longitude),
                    u.quranVersesRead.toString(),
                    u.adhkarCompleted.toString(),
                    u.tasbihCount.toString(),
                    u.audioPlays.toString()
                ).joinToString(",")
            )
        }
        shareCsvFile(context, "noor_users_${System.currentTimeMillis()}.csv", sb.toString())
    }.onFailure {
        Toast.makeText(context, if (isRtl) "تعذّر إنشاء ملف CSV" else "CSV export failed", Toast.LENGTH_SHORT).show()
    }
}

private fun exportKpisCsv(context: Context, kpis: AdminDashboardKpis, isRtl: Boolean) {
    runCatching {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine("Metric,Value")
        listOf(
            "TotalUsers" to kpis.totalUsers,
            "ActiveUsers" to kpis.activeUsers,
            "SuspendedUsers" to kpis.suspendedUsers,
            "VerifiedUsers" to kpis.verifiedUsers,
            "DAU" to kpis.dailyActiveUsers,
            "MAU" to kpis.monthlyActiveUsers,
            "QuranVersesRead" to kpis.totalQuranVersesRead,
            "AdhkarCompleted" to kpis.totalAdhkarCompleted,
            "TasbihTaps" to kpis.totalTasbihTaps,
            "AudioPlays" to kpis.totalAudioPlays,
            "SystemHealthScore" to kpis.systemHealthScore,
            "OpenSupportTickets" to kpis.openSupportTickets,
            "PendingUserReports" to kpis.pendingUserReports,
            "ActiveAdsCount" to kpis.activeAdsCount,
            "TotalAdImpressions" to kpis.totalAdImpressions,
            "TotalAdClicks" to kpis.totalAdClicks
        ).forEach { (k, v) -> sb.appendLine("$k,$v") }
        shareCsvFile(context, "noor_kpis_${System.currentTimeMillis()}.csv", sb.toString())
    }.onFailure {
        Toast.makeText(context, if (isRtl) "تعذّر إنشاء ملف CSV" else "CSV export failed", Toast.LENGTH_SHORT).show()
    }
}

private fun shareCsvFile(context: Context, fileName: String, content: String) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, fileName)
    file.writeText(content, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, "Export NOOR CSV"))
}
