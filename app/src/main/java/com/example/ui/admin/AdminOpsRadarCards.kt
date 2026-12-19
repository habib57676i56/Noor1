package com.example.ui.admin

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.AuditLogDoc
import com.example.data.cloud.DailyAnalyticsDoc
import com.example.data.local.db.SystemErrorLogEntity
import com.example.ui.components.Icon
import com.example.ui.components.rememberGyroParallaxState
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.viewmodel.AdminDashboardKpis
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * #3 — Royal Super Admin Holographic Hero Card with live gyro-tilt metallic sheen,
 * animated gold/emerald shimmer sweep, and orbital MFA verification ring.
 */
@Composable
fun AdminRoyalHoloHeroCard(
    ownerEmail: String,
    roleLabel: String,
    healthScore: Int,
    mfaUnlocked: Boolean,
    errorCount: Int,
    onToggleMfaAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val gyro = rememberGyroParallaxState(enabled = true)
    val adminColors = LocalAdminThemeColors.current
    val cardShape = LocalAdminCardStyle.current.cardShape

    val infiniteTransition = rememberInfiniteTransition(label = "admin_royal_holo")
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_ring"
    )
    val orbitDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mfa_orbit"
    )

    val tiltX = (gyro.x * 5f).coerceIn(-6f, 6f)
    val tiltY = (gyro.y * 4f).coerceIn(-5f, 5f)
    val statusColor = when {
        errorCount > 0 -> AdminPalette.AccentAmber
        mfaUnlocked -> AdminPalette.AccentEmerald
        else -> adminColors.accentGold
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = tiltX
                rotationX = -tiltY
                cameraDistance = 14f * density
            }
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A1F1D),
                        Color(0xFF102A34),
                        Color(0xFF1B2318)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(900f + gyro.x * 260f, 400f + gyro.y * 180f)
                )
            )
            .drawWithContent {
                drawContent()
                val beamCenter = size.width * shimmerX
                val beamWidth = size.width * 0.28f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            AdminPalette.GoldLuxe.copy(alpha = 0.13f),
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        start = Offset(beamCenter - beamWidth, 0f),
                        end = Offset(beamCenter + beamWidth, size.height)
                    )
                )
            }
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        AdminPalette.GoldLuxe.copy(alpha = 0.65f),
                        adminColors.accentPrimary.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.28f),
                        AdminPalette.GoldLuxe.copy(alpha = 0.50f)
                    )
                ),
                shape = cardShape
            )
            .padding(16.dp)
            .testTag("admin_royal_holo_hero")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Luminous Orbital MFA Shield Ring
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(64.dp)) {
                    val strokeW = 2.6.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        style = Stroke(width = strokeW)
                    )
                    rotate(degrees = orbitDeg) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.Transparent,
                                    AdminPalette.GoldLuxe.copy(alpha = 0.9f),
                                    statusColor,
                                    Color.Transparent
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 220f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.18f))
                        .border(1.dp, statusColor.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mfaUnlocked) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = pulseAlpha))
                    )
                    Text(
                        text = L10n.pick(lang, "غرفة القيادة الملكية", "ROYAL COMMAND DECK"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = AdminPalette.GoldLuxe
                    )
                }
                Text(
                    text = ownerEmail.ifBlank { roleLabel },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(lang, "الصحة $healthScore%", "Health $healthScore%"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.AccentEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    Text("·", color = Color.White.copy(alpha = 0.4f))
                    Text(
                        text = if (mfaUnlocked) {
                            L10n.pick(lang, "جلسة MFA مفتوحة", "MFA Unlocked")
                        } else {
                            L10n.pick(lang, "محمي بـ MFA", "MFA Guarded")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mfaUnlocked) AdminPalette.AccentEmerald else AdminPalette.AccentAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(statusColor.copy(alpha = 0.20f))
                    .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleMfaAction)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("admin_holo_mfa_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (mfaUnlocked) Icons.Rounded.Lock else Icons.Rounded.Security,
                    contentDescription = if (mfaUnlocked) {
                        L10n.pick(lang, "قفل الجلسة", "Lock MFA")
                    } else {
                        L10n.pick(lang, "تأكيد الهوية", "Verify MFA")
                    },
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private enum class OpsRadarFilter(val key: String, val labelAr: String, val labelEn: String) {
    ALL("ALL", "الكل", "All"),
    ERRORS("ERRORS", "أخطاء", "Errors"),
    SECURITY("SECURITY", "أمان", "Security"),
    CONTENT("CONTENT", "محتوى", "Content"),
    SYSTEM("SYSTEM", "نظام", "System")
}

private data class RadarEventItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val timestampMillis: Long,
    val bucket: OpsRadarFilter,
    val accent: Color
)

/**
 * #1 — Live Operations Radar: Animated glowing Canvas sweep radar with real event blips
 * mapped from live Firestore Audit Logs & local Room System Error Logs, plus instant filters.
 */
@Composable
fun AdminLiveOpsRadarCard(
    auditLogs: List<AuditLogDoc>,
    errorLogs: List<SystemErrorLogEntity>,
    onOpenSecurity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var selectedFilter by remember { mutableStateOf(OpsRadarFilter.ALL) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val allEvents = remember(auditLogs, errorLogs) {
        val errItems = errorLogs.take(10).map { err ->
            RadarEventItem(
                id = "err_${err.id}",
                title = err.tag.ifBlank { "SYSTEM_ERROR" },
                subtitle = err.message,
                timestampMillis = err.createdAtMillis,
                bucket = OpsRadarFilter.ERRORS,
                accent = if (err.severity.equals("ERROR", true)) AdminPalette.AccentRose else AdminPalette.AccentAmber
            )
        }
        val auditItems = auditLogs.take(16).map { log ->
            val catUpper = log.category.uppercase(Locale.US)
            val actUpper = log.action.uppercase(Locale.US)
            val bucket = when {
                catUpper.contains("SECURITY") || actUpper.contains("MFA") || actUpper.contains("ROLE") || actUpper.contains("RECOVER") -> OpsRadarFilter.SECURITY
                catUpper.contains("CMS") || catUpper.contains("CONTENT") || catUpper.contains("AD") || actUpper.contains("ANNOUNCEMENT") -> OpsRadarFilter.CONTENT
                else -> OpsRadarFilter.SYSTEM
            }
            val accent = when {
                log.severity.equals("CRITICAL", true) || log.severity.equals("ERROR", true) -> AdminPalette.AccentRose
                log.severity.equals("WARNING", true) -> AdminPalette.AccentAmber
                bucket == OpsRadarFilter.SECURITY -> AdminPalette.GoldLuxe
                bucket == OpsRadarFilter.CONTENT -> AdminPalette.AccentEmerald
                else -> AdminPalette.AccentCyan
            }
            RadarEventItem(
                id = "aud_${log.id.ifBlank { log.action + log.actorUid }}",
                title = log.action.replace('_', ' '),
                subtitle = log.details.ifBlank { log.actorEmail },
                timestampMillis = log.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                bucket = bucket,
                accent = accent
            )
        }
        (errItems + auditItems).sortedByDescending { it.timestampMillis }.take(18)
    }

    val filteredEvents = remember(allEvents, selectedFilter) {
        if (selectedFilter == OpsRadarFilter.ALL) allEvents
        else allEvents.filter { it.bucket == selectedFilter }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ops_radar_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_deg"
    )

    AdminPanelCard(
        modifier = modifier.testTag("admin_live_ops_radar_card"),
        accentBorder = AdminPalette.AccentCyan.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Radar, contentDescription = null, tint = AdminPalette.AccentCyan)
                Column {
                    Text(
                        text = L10n.pick(lang, "رادار غرفة العمليات المباشرة", "Live Operations Radar"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "${allEvents.size} إشارة حية · ${errorLogs.size} أخطاء",
                            "${allEvents.size} live blips · ${errorLogs.size} errors"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = L10n.pick(lang, "رصد حي", "SWEEPING"),
                color = if (errorLogs.isNotEmpty()) AdminPalette.AccentAmber else AdminPalette.AccentEmerald
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Circular Glowing Sweep Radar Scope
            Canvas(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF06161B))
                    .border(1.dp, AdminPalette.AccentCyan.copy(alpha = 0.35f), CircleShape)
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f - 4.dp.toPx()

                // Concentric rings
                listOf(0.33f, 0.66f, 1.0f).forEach { frac ->
                    drawCircle(
                        color = AdminPalette.AccentCyan.copy(alpha = 0.22f),
                        radius = maxR * frac,
                        center = center,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = if (frac < 1f) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null
                        )
                    )
                }
                // Crosshairs
                drawLine(
                    color = AdminPalette.AccentCyan.copy(alpha = 0.16f),
                    start = Offset(center.x, 4.dp.toPx()),
                    end = Offset(center.x, size.height - 4.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = AdminPalette.AccentCyan.copy(alpha = 0.16f),
                    start = Offset(4.dp.toPx(), center.y),
                    end = Offset(size.width - 4.dp.toPx(), center.y),
                    strokeWidth = 1.dp.toPx()
                )
                // Rotating sweep beam wedge
                rotate(degrees = sweepAngle, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.72f to Color.Transparent,
                            0.94f to AdminPalette.AccentCyan.copy(alpha = 0.26f),
                            1.0f to AdminPalette.AccentEmerald.copy(alpha = 0.62f),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = true
                    )
                }
                // Real blips positioned deterministically by id hash
                filteredEvents.take(10).forEachIndexed { idx, ev ->
                    val hash = abs(ev.id.hashCode())
                    val angleRad = ((hash % 360).toFloat() * PI / 180.0)
                    val ringFrac = 0.24f + ((idx % 4) * 0.19f)
                    val bx = center.x + (cos(angleRad) * maxR * ringFrac).toFloat()
                    val by = center.y + (sin(angleRad) * maxR * ringFrac).toFloat()
                    drawCircle(
                        color = ev.accent.copy(alpha = 0.28f),
                        radius = 7.dp.toPx(),
                        center = Offset(bx, by)
                    )
                    drawCircle(
                        color = ev.accent,
                        radius = 3.2.dp.toPx(),
                        center = Offset(bx, by)
                    )
                }
                // Center beacon
                drawCircle(color = AdminPalette.AccentEmerald, radius = 3.dp.toPx(), center = center)
            }

            // Quick Pulse Summary Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RadarMiniStat(
                    label = L10n.pick(lang, "أخطاء مسجّلة", "Logged Errors"),
                    count = errorLogs.size,
                    color = if (errorLogs.isNotEmpty()) AdminPalette.AccentRose else AdminPalette.AccentEmerald
                )
                RadarMiniStat(
                    label = L10n.pick(lang, "أحداث الأمان", "Security Events"),
                    count = allEvents.count { it.bucket == OpsRadarFilter.SECURITY },
                    color = AdminPalette.GoldLuxe
                )
                RadarMiniStat(
                    label = L10n.pick(lang, "تحديثات المحتوى", "Content Updates"),
                    count = allEvents.count { it.bucket == OpsRadarFilter.CONTENT },
                    color = AdminPalette.AccentCyan
                )
                OutlinedButton(
                    onClick = onOpenSecurity,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = L10n.pick(lang, "فتح سجل التدقيق الكامل", "Full Audit Trail"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(OpsRadarFilter.entries, key = { it.key }) { filter ->
                AdminFilterPill(
                    label = L10n.pick(lang, filter.labelAr, filter.labelEn),
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = L10n.pick(lang, "الأجواء هادئة — لا توجد إشارات ضمن هذا التصنيف.", "All clear — no signals in this category."),
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminPalette.TextSecondary
                )
            }
        } else {
            Column(
                modifier = Modifier.animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filteredEvents.take(4).forEach { ev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.045f))
                            .border(1.dp, ev.accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(ev.accent)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ev.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AdminPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ev.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = timeFmt.format(Date(ev.timestampMillis)),
                            style = MaterialTheme.typography.labelSmall,
                            color = ev.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarMiniStat(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextPrimary, maxLines = 1)
        Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

private enum class AnomalySeverity(val labelAr: String, val labelEn: String, val color: Color) {
    CRITICAL("حرج", "CRITICAL", AdminPalette.AccentRose),
    WARNING("تنبيه", "WARNING", AdminPalette.AccentAmber),
    HEALTHY("سليم", "OPTIMAL", AdminPalette.AccentEmerald)
}

private data class SmartAnomalyItem(
    val id: String,
    val title: String,
    val detail: String,
    val severity: AnomalySeverity,
    val actionLabel: String?,
    val onAction: (() -> Unit)?
)

/**
 * #2 — Smart Anomaly Radar: Real algorithmic anomaly detector scanning live KPIs,
 * rolling 7-day analytics averages, error spikes, support backlog, and missing backups.
 */
@Composable
fun AdminSmartAnomalyRadarCard(
    kpis: AdminDashboardKpis,
    analytics: List<DailyAnalyticsDoc>,
    errorLogs: List<SystemErrorLogEntity>,
    snapshotsCount: Int,
    onCreateSnapshot: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current

    val anomalies = remember(kpis, analytics, errorLogs.size, snapshotsCount, lang) {
        val list = mutableListOf<SmartAnomalyItem>()

        // 1. Error spike detection
        if (errorLogs.size >= 3) {
            list += SmartAnomalyItem(
                id = "err_spike",
                title = L10n.pick(lang, "ارتفاع في سجل أخطاء النظام", "Elevated System Error Count"),
                detail = L10n.pick(
                    lang,
                    "تم رصد ${errorLogs.size} أخطاء مسجّلة محلياً — يُنصح بفحصها في تبويب الأمان.",
                    "${errorLogs.size} logged runtime errors detected — inspect in Security Ops."
                ),
                severity = AnomalySeverity.CRITICAL,
                actionLabel = L10n.pick(lang, "فحص الأخطاء", "Inspect"),
                onAction = onOpenSecurity
            )
        } else if (errorLogs.isNotEmpty()) {
            list += SmartAnomalyItem(
                id = "err_minor",
                title = L10n.pick(lang, "تنبيه بسيط في سجل الأخطاء", "Minor Runtime Alerts"),
                detail = L10n.pick(
                    lang,
                    "يوجد ${errorLogs.size} خطأ طفيف للمراجعة السريعة.",
                    "${errorLogs.size} minor error log(s) awaiting quick review."
                ),
                severity = AnomalySeverity.WARNING,
                actionLabel = L10n.pick(lang, "مراجعة", "Review"),
                onAction = onOpenSecurity
            )
        }

        // 2. Rolling activity drop detection (latest day vs prior average)
        val ordered = analytics.sortedBy { it.dateKey }
        if (ordered.size >= 4) {
            val latest = ordered.last()
            val baseline = ordered.dropLast(1).takeLast(6)
            val avgDau = baseline.map { it.activeUsers }.average()
            val avgVerses = baseline.map { it.quranVersesRead }.average()

            if (avgDau >= 2.0 && latest.activeUsers < avgDau * 0.65) {
                val dropPct = (((latest.activeUsers - avgDau) / avgDau) * 100.0).roundToInt()
                list += SmartAnomalyItem(
                    id = "dau_drop",
                    title = L10n.pick(lang, "هبوط مفاجئ في النشاط اليومي", "Sudden DAU Drop Detected"),
                    detail = L10n.pick(
                        lang,
                        "انخفض النشاط اليومي بنسبة $dropPct% مقارنة بمتوسط الأيام السابقة (${latest.activeUsers} مقابل ${avgDau.roundToInt()}).",
                        "Active users dropped $dropPct% vs recent average (${latest.activeUsers} vs ${avgDau.roundToInt()})."
                    ),
                    severity = AnomalySeverity.WARNING,
                    actionLabel = null,
                    onAction = null
                )
            }
            if (avgVerses >= 10.0 && latest.quranVersesRead < avgVerses * 0.55) {
                val dropPct = (((latest.quranVersesRead - avgVerses) / avgVerses) * 100.0).roundToInt()
                list += SmartAnomalyItem(
                    id = "quran_drop",
                    title = L10n.pick(lang, "تراجع قراءة الآيات اليوم", "Lower Quran Reading Volume"),
                    detail = L10n.pick(
                        lang,
                        "قراءة اليوم أقل بـ $dropPct% عن المتوسط المعتاد — فكّر ببث تذكير لطيف.",
                        "Today's verses are $dropPct% below rolling average — consider a gentle reminder."
                    ),
                    severity = AnomalySeverity.WARNING,
                    actionLabel = null,
                    onAction = null
                )
            }
        }

        // 3. Support backlog & user reports
        if (kpis.openSupportTickets + kpis.pendingUserReports > 0) {
            val totalPending = kpis.openSupportTickets + kpis.pendingUserReports
            list += SmartAnomalyItem(
                id = "support_backlog",
                title = L10n.pick(lang, "طلبات دعم وبلاغات بانتظار الرد", "Pending Support & Reports"),
                detail = L10n.pick(
                    lang,
                    "$totalPending عنصر مفتوح (${kpis.openSupportTickets} تذاكر · ${kpis.pendingUserReports} بلاغات).",
                    "$totalPending open item(s) (${kpis.openSupportTickets} tickets · ${kpis.pendingUserReports} reports)."
                ),
                severity = if (totalPending >= 5) AnomalySeverity.CRITICAL else AnomalySeverity.WARNING,
                actionLabel = L10n.pick(lang, "فتح الدعم", "Open Inbox"),
                onAction = onOpenSupport
            )
        }

        // 4. Missing rollback snapshot safety net
        if (snapshotsCount == 0) {
            list += SmartAnomalyItem(
                id = "no_snapshot",
                title = L10n.pick(lang, "لا توجد نقطة استعادة محفوظة", "No Rollback Snapshot Found"),
                detail = L10n.pick(
                    lang,
                    "أنشئ نقطة أمان الآن لتأمين الإعدادات الحالية قبل أي تعديل كبير.",
                    "Create a safety snapshot before publishing major live changes."
                ),
                severity = AnomalySeverity.WARNING,
                actionLabel = L10n.pick(lang, "إنشاء الآن", "Snapshot"),
                onAction = onCreateSnapshot
            )
        }

        // All clear state
        if (list.isEmpty()) {
            list += SmartAnomalyItem(
                id = "all_clear",
                title = L10n.pick(lang, "جميع المؤشرات مستقرة وممتازة", "All Systems Nominal"),
                detail = L10n.pick(
                    lang,
                    "لا توجد شذوذات أو أخطاء حرجة، ونقاط الاستعادة جاهزة.",
                    "Zero anomalies, clean runtime logs, and active recovery snapshots."
                ),
                severity = AnomalySeverity.HEALTHY,
                actionLabel = null,
                onAction = null
            )
        }
        list
    }

    val topSeverity = anomalies.firstOrNull()?.severity ?: AnomalySeverity.HEALTHY

    AdminPanelCard(
        modifier = modifier.testTag("admin_smart_anomaly_card"),
        accentBorder = topSeverity.color.copy(alpha = 0.50f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = when (topSeverity) {
                        AnomalySeverity.CRITICAL -> Icons.Rounded.BugReport
                        AnomalySeverity.WARNING -> Icons.Rounded.Warning
                        AnomalySeverity.HEALTHY -> Icons.Rounded.CheckCircle
                    },
                    contentDescription = null,
                    tint = topSeverity.color
                )
                Column {
                    Text(
                        text = L10n.pick(lang, "كاشف التغييرات الشاذة والتنبيهات المبكرة", "Smart Anomaly Radar"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "تحليل تلقائي للنشاط والأخطاء والنسخ الاحتياطي", "Automated scan across DAU, errors & recovery safety"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = L10n.pick(lang, topSeverity.labelAr, topSeverity.labelEn),
                color = topSeverity.color
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            anomalies.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.severity.color.copy(alpha = 0.10f))
                        .border(1.dp, item.severity.color.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when (item.id) {
                            "dau_drop", "quran_drop" -> Icons.Rounded.TrendingDown
                            "support_backlog" -> Icons.Rounded.SupportAgent
                            "no_snapshot" -> Icons.Rounded.Bolt
                            "all_clear" -> Icons.Rounded.AutoAwesome
                            else -> Icons.Rounded.Warning
                        },
                        contentDescription = null,
                        tint = item.severity.color,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = item.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                    if (item.actionLabel != null && item.onAction != null) {
                        Button(
                            onClick = item.onAction,
                            modifier = Modifier.heightIn(min = 40.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = item.severity.color,
                                contentColor = Color.Black
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = item.actionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
