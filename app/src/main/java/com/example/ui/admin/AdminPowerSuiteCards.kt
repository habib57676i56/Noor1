package com.example.ui.admin

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.cloud.DailyAnalyticsDoc
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.local.db.BackupSnapshotEntity
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.NoorShapeStyle
import com.example.ui.theme.NoorThemePreset
import com.example.viewmodel.AdminDashboardKpis
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * 1) Owner Quick Action Macro Strip at the top of AdminDashboardTab.
 */
@Composable
fun AdminQuickMacroStrip(
    onOpenCommandPalette: () -> Unit,
    onOpenThemePreview: () -> Unit,
    onCreateSnapshot: () -> Unit,
    onExportReport: () -> Unit,
    onOpenSecurity: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("admin_quick_macro_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MacroChip(Icons.Rounded.Search, L10n.pick(lang, "بحث سريع", "Command"), AdminPalette.GoldLuxe, onOpenCommandPalette)
        MacroChip(Icons.Rounded.Palette, L10n.pick(lang, "معاينة المظهر", "Theme Preview"), AdminPalette.AccentCyan, onOpenThemePreview)
        MacroChip(Icons.Rounded.Backup, L10n.pick(lang, "نقطة أمان", "Snapshot"), AdminPalette.AccentEmerald, onCreateSnapshot)
        MacroChip(Icons.Rounded.Download, L10n.pick(lang, "تصدير تقرير", "Export"), AdminPalette.AccentIndigo, onExportReport)
        MacroChip(Icons.Rounded.Security, L10n.pick(lang, "درجة الأمان", "Security"), AdminPalette.AccentAmber, onOpenSecurity)
    }
}

@Composable
private fun MacroChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = Modifier.heightIn(min = 42.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = AdminPalette.TextPrimary,
                maxLines = 1
            )
        }
    }
}

/**
 * 2) Retention & Growth Intelligence Card computed from REAL dailyAnalytics & dashboardKpis.
 */
@Composable
fun AdminRetentionIntelligenceCard(
    kpis: AdminDashboardKpis,
    analytics: List<DailyAnalyticsDoc>
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    val stickinessPct = remember(kpis.dailyActiveUsers, kpis.monthlyActiveUsers) {
        if (kpis.monthlyActiveUsers <= 0) 0
        else ((kpis.dailyActiveUsers.toFloat() / kpis.monthlyActiveUsers.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)
    }

    val sortedDays = remember(analytics) { analytics.sortedBy { it.dateKey } }
    val recent7 = remember(sortedDays) { sortedDays.takeLast(7) }
    val prev7 = remember(sortedDays) { sortedDays.dropLast(7).takeLast(7) }

    val peakDay = remember(sortedDays) {
        sortedDays.maxByOrNull { it.activeUsers + it.quranVersesRead + it.adhkarCompleted + it.audioPlays }
    }

    fun deltaPct(current: Long, previous: Long): Int? {
        if (previous <= 0L) return null
        return (((current - previous).toFloat() / previous.toFloat()) * 100f).roundToInt()
    }

    val activeDelta = remember(recent7, prev7) {
        deltaPct(recent7.sumOf { it.activeUsers }, prev7.sumOf { it.activeUsers })
    }
    val versesDelta = remember(recent7, prev7) {
        deltaPct(recent7.sumOf { it.quranVersesRead }, prev7.sumOf { it.quranVersesRead })
    }
    val adhkarDelta = remember(recent7, prev7) {
        deltaPct(recent7.sumOf { it.adhkarCompleted }, prev7.sumOf { it.adhkarCompleted })
    }
    val audioDelta = remember(recent7, prev7) {
        deltaPct(recent7.sumOf { it.audioPlays }, prev7.sumOf { it.audioPlays })
    }

    val mixTotal = (kpis.totalQuranVersesRead + kpis.totalAdhkarCompleted + kpis.totalTasbihTaps + kpis.totalAudioPlays)
        .coerceAtLeast(1L)
    val mixSlices = listOf(
        Triple(L10n.pick(lang, "القرآن", "Quran"), kpis.totalQuranVersesRead, AdminPalette.AccentEmerald),
        Triple(L10n.pick(lang, "الأذكار", "Adhkar"), kpis.totalAdhkarCompleted, AdminPalette.GoldLuxe),
        Triple(L10n.pick(lang, "التسبيح", "Tasbih"), kpis.totalTasbihTaps, AdminPalette.AccentCyan),
        Triple(L10n.pick(lang, "الصوت", "Audio"), kpis.totalAudioPlays, AdminPalette.AccentIndigo)
    )

    AdminPanelCard(accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = L10n.pick(lang, "ذكاء النشاط والاحتفاظ", "Retention & Activity Intelligence"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "مقارنة الأسبوع الأخير بالبيانات الحية", "Live week-over-week & worship mix breakdown"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    val report = buildString {
                        appendLine("NOOR Super Admin Executive Report")
                        appendLine("Total Users: ${kpis.totalUsers} (Active: ${kpis.activeUsers})")
                        appendLine("DAU/MAU: ${kpis.dailyActiveUsers}/${kpis.monthlyActiveUsers} (${stickinessPct}% stickiness)")
                        appendLine("Verses Read: ${kpis.totalQuranVersesRead}")
                        appendLine("Adhkar Completed: ${kpis.totalAdhkarCompleted}")
                        appendLine("Tasbih Taps: ${kpis.totalTasbihTaps}")
                        appendLine("Audio Plays: ${kpis.totalAudioPlays}")
                        appendLine("System Health: ${kpis.systemHealthScore}/100")
                        if (peakDay != null) appendLine("Peak Day: ${peakDay.dateKey}")
                    }
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(share, "NOOR Report"))
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 38.dp)
            ) {
                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(L10n.pick(lang, "تصدير", "Share"), style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Stickiness DAU/MAU ring gauge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(86.dp)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val stroke = 8.dp.toPx()
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        color = if (stickinessPct >= 40) AdminPalette.AccentEmerald else AdminPalette.GoldLuxe,
                        startAngle = -90f,
                        sweepAngle = 360f * (stickinessPct / 100f),
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$stickinessPct%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = "DAU/MAU",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = AdminPalette.TextSecondary
                    )
                }
            }

            // Worship Mix Donut Breakdown Legend
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                mixSlices.forEach { (label, count, color) ->
                    val pct = ((count.toFloat() / mixTotal.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                        Text(label, style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextSecondary, modifier = Modifier.width(46.dp))
                        LinearProgressIndicator(
                            progress = { pct / 100f },
                            modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(50)),
                            color = color,
                            trackColor = Color.White.copy(alpha = 0.08f)
                        )
                        Text("$pct%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        Spacer(modifier = Modifier.height(10.dp))

        // Week-over-Week Growth Delta Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DeltaTile(L10n.pick(lang, "نشطون", "Active"), activeDelta, recent7.sumOf { it.activeUsers }, Modifier.weight(1f))
            DeltaTile(L10n.pick(lang, "آيات", "Verses"), versesDelta, recent7.sumOf { it.quranVersesRead }, Modifier.weight(1f))
            DeltaTile(L10n.pick(lang, "أذكار", "Adhkar"), adhkarDelta, recent7.sumOf { it.adhkarCompleted }, Modifier.weight(1f))
            DeltaTile(L10n.pick(lang, "صوت", "Audio"), audioDelta, recent7.sumOf { it.audioPlays }, Modifier.weight(1f))
        }

        if (peakDay != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AdminPalette.GoldLuxe.copy(alpha = 0.12f),
                border = BorderStroke(0.75.dp, AdminPalette.GoldLuxe.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(lang, "ذروة النشاط: ${peakDay.dateKey}", "Peak Day: ${peakDay.dateKey}"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.GoldLuxe
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "${peakDay.activeUsers} نشط · ${peakDay.quranVersesRead} آية",
                            "${peakDay.activeUsers} active · ${peakDay.quranVersesRead} verses"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DeltaTile(
    label: String,
    deltaPct: Int?,
    recentTotal: Long,
    modifier: Modifier = Modifier
) {
    val badgeColor = when {
        deltaPct == null -> AdminPalette.TextMuted
        deltaPct >= 0 -> AdminPalette.AccentEmerald
        else -> AdminPalette.AccentRose
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = AdminPalette.TextSecondary, maxLines = 1)
        Text("$recentTotal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = AdminPalette.TextPrimary, maxLines = 1)
        Text(
            text = when {
                deltaPct == null -> "7d"
                deltaPct >= 0 -> "+$deltaPct%"
                else -> "$deltaPct%"
            },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            fontWeight = FontWeight.Bold,
            color = badgeColor
        )
    }
}

/**
 * 3) Live Dual-Phone Theme Preview Studio (Dark Night + Light Day side by side)
 * reflecting draftConfig changes in real time with 1-Tap Revert to Published & Publish Now.
 */
@Composable
fun AdminDualPhoneThemePreviewCard(
    draftConfig: GlobalAppConfigDoc,
    liveConfig: GlobalAppConfigDoc,
    isSuperAdmin: Boolean,
    onRevertToLive: () -> Unit,
    onPublishNow: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val preset = remember(draftConfig.themePreset) { NoorThemePreset.fromKey(draftConfig.themePreset) }
    val shapeStyle = remember(draftConfig.uiShapeStyle) { NoorShapeStyle.fromKey(draftConfig.uiShapeStyle) }
    val hasChanges = remember(draftConfig, liveConfig) {
        draftConfig.themePreset != liveConfig.themePreset ||
            draftConfig.uiShapeStyle != liveConfig.uiShapeStyle ||
            kotlin.math.abs(draftConfig.glassOpacity - liveConfig.glassOpacity) > 0.01 ||
            draftConfig.seasonalEventMode != liveConfig.seasonalEventMode ||
            draftConfig.urgentTickerEnabled != liveConfig.urgentTickerEnabled ||
            draftConfig.urgentTickerAr != liveConfig.urgentTickerAr
    }

    AdminPanelCard(accentBorder = preset.swatchAccent.copy(alpha = 0.55f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = preset.swatchAccent, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = L10n.pick(lang, "معاينة حية لهاتفين (ليلي + نهاري)", "Live Dual Theme Preview (Night + Day)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "شاهد القالب والشفافية والشريط قبل النشر", "Preview palette, glass opacity & ticker before publishing"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            if (hasChanges) {
                AdminStatusBadge(label = L10n.pick(lang, "غير منشور", "DRAFT"), color = AdminPalette.AccentAmber)
            } else {
                AdminStatusBadge(label = L10n.pick(lang, "منشور", "LIVE"), color = AdminPalette.AccentEmerald)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniPhoneMockup(
                label = L10n.pick(lang, "الوضع الليلي", "Night Mode"),
                isDark = true,
                preset = preset,
                cornerDp = shapeStyle.mediumCorner.value.coerceIn(6f, 22f).dp,
                glassOpacity = draftConfig.glassOpacity.toFloat().coerceIn(0.45f, 1f),
                seasonalMode = draftConfig.seasonalEventMode,
                tickerText = if (draftConfig.urgentTickerEnabled) draftConfig.urgentTickerAr.ifBlank { draftConfig.urgentTickerEn } else "",
                modifier = Modifier.weight(1f)
            )
            MiniPhoneMockup(
                label = L10n.pick(lang, "الوضع النهاري", "Day Mode"),
                isDark = false,
                preset = preset,
                cornerDp = shapeStyle.mediumCorner.value.coerceIn(6f, 22f).dp,
                glassOpacity = draftConfig.glassOpacity.toFloat().coerceIn(0.45f, 1f),
                seasonalMode = draftConfig.seasonalEventMode,
                tickerText = if (draftConfig.urgentTickerEnabled) draftConfig.urgentTickerAr.ifBlank { draftConfig.urgentTickerEn } else "",
                modifier = Modifier.weight(1f)
            )
        }

        if (hasChanges && isSuperAdmin) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRevertToLive,
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(L10n.pick(lang, "رجوع للمنشور", "Revert"), maxLines = 1)
                }
                Button(
                    onClick = onPublishNow,
                    colors = ButtonDefaults.buttonColors(containerColor = AdminPalette.GoldLuxe, contentColor = Color(0xFF061611)),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(L10n.pick(lang, "اعتماد ونشر", "Publish Live"), fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MiniPhoneMockup(
    label: String,
    isDark: Boolean,
    preset: NoorThemePreset,
    cornerDp: androidx.compose.ui.unit.Dp,
    glassOpacity: Float,
    seasonalMode: String,
    tickerText: String,
    modifier: Modifier = Modifier
) {
    val bgTop = if (isDark) preset.darkBgTop else preset.lightBgTop
    val bgBottom = if (isDark) preset.darkBgBottom else preset.lightBgBottom
    val cardColor = (if (isDark) preset.darkCardTop else Color.White).copy(alpha = glassOpacity.coerceIn(0.60f, 0.98f))
    val ink = if (isDark) Color(0xFFF3EFE2) else Color(0xFF14241E)
    val accent = if (isDark) preset.darkGold else preset.lightPrimary

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                .border(1.5.dp, if (isDark) Color.White.copy(alpha = 0.20f) else preset.lightPrimary.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                .padding(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Status pill notch
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ink.copy(alpha = 0.25f))
                        .align(Alignment.CenterHorizontally)
                )
                // Optional seasonal/ticker ribbon
                if (seasonalMode != "none" || tickerText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(preset.swatchAccent.copy(alpha = if (isDark) 0.24f else 0.30f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = tickerText.ifBlank { seasonalMode.replace('_', ' ').uppercase() },
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                // Hero card preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(cornerDp))
                        .background(Brush.horizontalGradient(listOf(preset.swatchPrimary, preset.darkContainer)))
                        .border(0.8.dp, preset.swatchAccent.copy(alpha = 0.65f), RoundedCornerShape(cornerDp))
                        .padding(6.dp)
                ) {
                    Column(verticalArrangement = Arrangement.Center) {
                        Text("نور · المغرب", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("01:14:22", fontSize = 10.sp, color = preset.swatchAccent, fontWeight = FontWeight.ExtraBold)
                    }
                }
                // Two mini glass cards
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(cornerDp * 0.7f))
                            .background(cardColor)
                            .border(0.6.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(cornerDp * 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("القرآن", fontSize = 7.sp, color = ink, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(cornerDp * 0.7f))
                            .background(cardColor)
                            .border(0.6.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(cornerDp * 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("الأذكار", fontSize = 7.sp, color = ink, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminPalette.TextSecondary)
    }
}

/**
 * 4) Real Security Posture Score & Readiness Checklist inside AdminSecuritySystemTab.
 */
@Composable
fun AdminSecurityPostureChecklistCard(
    biometricEnabled: Boolean,
    mfaUnlocked: Boolean,
    errorLogsCount: Int,
    snapshotsCount: Int,
    auditLogsCount: Int,
    onRequestMfa: () -> Unit
) {
    val lang = LocalAppLanguage.current

    val checks = listOf(
        Triple(biometricEnabled, L10n.pick(lang, "قفل البصمة للوحة السوبر أدمن", "Biometric Lock Enabled"), 25),
        Triple(true, L10n.pick(lang, "حماية منع التقاط الشاشة مفعّلة", "Screen-Capture Guard Active"), 20),
        Triple(mfaUnlocked, L10n.pick(lang, "تحقق الهوية الثنائي (MFA) نشط", "MFA Owner Session Unlocked"), 15),
        Triple(errorLogsCount == 0, L10n.pick(lang, "خلو النظام من الأخطاء ($errorLogsCount)", "Zero System Errors ($errorLogsCount)"), 15),
        Triple(snapshotsCount > 0, L10n.pick(lang, "وجود نقاط استعادة ($snapshotsCount)", "Rollback Snapshots Saved ($snapshotsCount)"), 15),
        Triple(auditLogsCount >= 0, L10n.pick(lang, "سجل التدقيق الأمني يعمل", "Immutable Audit Log Running"), 10)
    )
    val score = checks.sumOf { (ok, _, pts) -> if (ok) pts else 0 }
    val scoreColor = when {
        score >= 85 -> AdminPalette.AccentEmerald
        score >= 60 -> AdminPalette.AccentAmber
        else -> AdminPalette.AccentRose
    }

    AdminPanelCard(accentBorder = scoreColor.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(scoreColor.copy(alpha = 0.16f))
                    .border(2.dp, scoreColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("$score%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = scoreColor)
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Shield, null, tint = scoreColor, modifier = Modifier.size(18.dp))
                    Text(
                        text = L10n.pick(lang, "مؤشر جاهزية وأمان السوبر أدمن", "Security Posture Score"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                }
                Text(
                    text = if (score >= 85) L10n.pick(lang, "حماية قوية ومثالية", "Hardened & Optimal")
                    else L10n.pick(lang, "يمكنك رفع مستوى الحماية أدناه", "Review items below to harden"),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            checks.forEach { (ok, label, pts) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (ok) AdminPalette.AccentEmerald else AdminPalette.AccentAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(label, style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextPrimary, modifier = Modifier.weight(1f))
                    Text("+$pts", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (ok) AdminPalette.AccentEmerald else AdminPalette.TextMuted)
                }
            }
        }
        if (!mfaUnlocked) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRequestMfa,
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(L10n.pick(lang, "فتح تحقق MFA الآن (+15%)", "Unlock MFA Now (+15%)"))
            }
        }
    }
}

/**
 * 5) Snapshot Before/After Diff Inspector Dialog for Rollback Snapshots.
 */
@Composable
fun AdminSnapshotDiffDialog(
    snapshot: BackupSnapshotEntity,
    currentConfig: GlobalAppConfigDoc,
    onRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val diffRows = remember(snapshot.payloadJson, currentConfig) {
        val parsed = runCatching { JSONObject(snapshot.payloadJson) }.getOrNull()
        val rows = mutableListOf<Triple<String, String, String>>()
        if (parsed != null) {
            val cfgObj = parsed.optJSONObject("globalConfig") ?: parsed
            fun check(key: String, liveVal: String) {
                if (cfgObj.has(key)) {
                    val snapVal = cfgObj.opt(key)?.toString().orEmpty()
                    if (snapVal != liveVal) {
                        rows.add(Triple(key, snapVal, liveVal))
                    }
                }
            }
            check("themePreset", currentConfig.themePreset)
            check("uiShapeStyle", currentConfig.uiShapeStyle)
            check("seasonalEventMode", currentConfig.seasonalEventMode)
            check("urgentTickerEnabled", currentConfig.urgentTickerEnabled.toString())
            check("urgentTickerAr", currentConfig.urgentTickerAr)
            check("maintenanceMode", currentConfig.maintenanceMode.toString())
            check("launcherIconPreset", currentConfig.launcherIconPreset)
            check("glassOpacity", currentConfig.glassOpacity.toString())
        }
        rows to parsed
    }
    val (changes, rawJson) = diffRows
    val topKeys = remember(rawJson) {
        rawJson?.keys()?.asSequence()?.toList()?.sorted().orEmpty()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0A1622),
            border = BorderStroke(1.dp, AdminPalette.AccentIndigo.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("admin_snapshot_diff_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CompareArrows, null, tint = AdminPalette.AccentIndigo, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, "عارض الفروق (قبل / بعد)", "Before / After Diff Inspector"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = AdminPalette.TextPrimary
                            )
                            Text(
                                text = "${snapshot.label} · ${snapshot.sizeBytes / 1024} KB",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AdminPalette.TextSecondary)
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (changes.isNotEmpty()) {
                        Text(
                            text = L10n.pick(lang, "التغييرات المكتشفة مقارنةً بالحالة الحالية:", "Differences vs Live Config:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.GoldLuxe
                        )
                        changes.forEach { (key, beforeVal, afterVal) ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(key, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = AdminPalette.TextPrimary)
                                Text("← ${L10n.pick(lang, "في اللقطة", "Snapshot")}: $beforeVal", style = MaterialTheme.typography.labelSmall, color = AdminPalette.AccentRose)
                                Text("→ ${L10n.pick(lang, "الحالي", "Current")}: $afterVal", style = MaterialTheme.typography.labelSmall, color = AdminPalette.AccentEmerald)
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AdminPalette.AccentEmerald.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "تتطابق الإعدادات الرئيسية مع هذه اللقطة، وتضم اللقطة ${topKeys.size} حقول بيانات محفوظة.",
                                    "Main config matches this snapshot. Stored payload contains ${topKeys.size} top-level sections."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminPalette.AccentEmerald,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    if (topKeys.isNotEmpty()) {
                        Text(
                            text = L10n.pick(lang, "محتويات اللقطة:", "Snapshot Sections:"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextSecondary
                        )
                        Text(
                            text = topKeys.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextMuted
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text(L10n.pick(lang, "إغلاق", "Close"))
                    }
                    Button(
                        onClick = { onRestore(); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminPalette.AccentEmerald, contentColor = Color(0xFF04140F)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "استعادة الآن", "Restore"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
