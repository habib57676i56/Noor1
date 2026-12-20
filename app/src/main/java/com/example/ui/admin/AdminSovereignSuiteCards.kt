package com.example.ui.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.cloud.AppAnnouncementDoc
import com.example.data.cloud.DailyAnalyticsDoc
import com.example.data.cloud.SupportTicketDoc
import com.example.data.cloud.UserAccountDoc
import com.example.data.local.db.SystemErrorLogEntity
import com.example.domain.astronomy.CosmicEarthGlobeEngine
import com.example.domain.model.AsrMadhhab
import com.example.domain.model.CalculationMethod
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.viewmodel.AdminDashboardKpis
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

private data class MakkahPrayerSnapshot(
    val nextPrayerNameAr: String,
    val nextPrayerNameEn: String,
    val countdownLabel: String,
    val progress: Float
)

private fun computeMakkahPrayerSnapshot(nowMillis: Long): MakkahPrayerSnapshot {
    val tz = TimeZone.getTimeZone("Asia/Riyadh")
    val todayCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
    val todaySchedule = PrayerTimeCalculator.calculateForCalendar(
        calendar = todayCal,
        latitude = CosmicEarthGlobeEngine.KAABA_LAT,
        longitude = CosmicEarthGlobeEngine.KAABA_LON,
        method = CalculationMethod.UMM_AL_QURA,
        madhhab = AsrMadhhab.SHAFI
    )
    val tomorrowSchedule = PrayerTimeCalculator.calculateForCalendar(
        calendar = tomorrowCal,
        latitude = CosmicEarthGlobeEngine.KAABA_LAT,
        longitude = CosmicEarthGlobeEngine.KAABA_LON,
        method = CalculationMethod.UMM_AL_QURA,
        madhhab = AsrMadhhab.SHAFI
    )
    val next = PrayerTimeCalculator.computeNextPrayer(nowMillis, todaySchedule, tomorrowSchedule)
    val remSec = (next.remainingMillis / 1000L).coerceAtLeast(0L)
    val hh = remSec / 3600L
    val mm = (remSec % 3600L) / 60L
    val ss = remSec % 60L
    return MakkahPrayerSnapshot(
        nextPrayerNameAr = L10n.prayerName(next.nextPrayer, com.example.domain.model.AppLanguage.ARABIC),
        nextPrayerNameEn = L10n.prayerName(next.nextPrayer, com.example.domain.model.AppLanguage.ENGLISH),
        countdownLabel = String.format(Locale.US, "%02d:%02d:%02d", hh, mm, ss),
        progress = next.progress.coerceIn(0f, 1f)
    )
}

@Composable
private fun rememberNowMillis(): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    return now
}

/**
 * #1 — Sovereign War-Room Executive Hero Card.
 * Features the bespoke dark obsidian & inlaid champagne-gold Islamic geometric artwork,
 * live ticking Makkah (AST) & UTC dual clocks, real next Makkah prayer countdown,
 * orbital system health gauge, and instant War-Room / MFA / Snapshot action rail.
 */
@Composable
fun AdminSovereignWarRoomHeroCard(
    ownerEmail: String,
    roleLabel: String,
    healthScore: Int,
    mfaUnlocked: Boolean,
    errorCount: Int,
    totalUsers: Int,
    onToggleMfaAction: () -> Unit,
    onLaunchWarRoom: () -> Unit,
    onQuickSnapshot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val palette = LocalAdminThemeColors.current
    val cardShape = LocalAdminCardStyle.current.cardShape
    val nowMillis = rememberNowMillis()

    val makkahFmt = remember {
        SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("Asia/Riyadh") }
    }
    val utcFmt = remember {
        SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    }
    val makkahPrayer = remember(nowMillis / 1000L) { computeMakkahPrayerSnapshot(nowMillis) }

    val orbitTransition = rememberInfiniteTransition(label = "sovereign_hero_orbit")
    val orbitDeg by orbitTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "sovereign_orbit_deg"
    )

    val statusColor = when {
        errorCount > 0 -> AdminPalette.AccentAmber
        mfaUnlocked -> AdminPalette.AccentEmerald
        else -> palette.accentGold
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        palette.accentGold.copy(alpha = 0.78f),
                        palette.accentSecondary.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.16f),
                        palette.accentGold.copy(alpha = 0.56f)
                    )
                ),
                shape = cardShape
            )
            .testTag("admin_sovereign_hero_card")
    ) {
        // Custom generated matte obsidian & inlaid gold geometric stone backdrop
        Image(
            painter = painterResource(id = R.drawable.img_admin_sovereign_bg_1797745286620),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        // Architectural gradient scrim for razor-sharp text legibility
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xD9050608),
                            Color(0xB805070A),
                            Color(0xEB050608)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Sovereign Identity & Role Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatusBadge(
                        label = roleLabel,
                        color = palette.accentGold
                    )
                    AdminStatusBadge(
                        label = if (mfaUnlocked) L10n.pick(lang, "الجلسة مفعّلة", "MFA ACTIVE")
                        else L10n.pick(lang, "محمي", "LOCKED"),
                        color = statusColor
                    )
                }
                Text(
                    text = "UTC ${utcFmt.format(Date(nowMillis))}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontFamily = FontFamily.Monospace
                    ),
                    color = palette.textSecondary
                )
            }

            // Centerpiece: Precision Orbital Health Gauge + Live Makkah Clock
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(86.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val outerStroke = 2.dp.toPx()
                        val mainStroke = 5.5.dp.toPx()
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = size.minDimension / 2f - 2.dp.toPx(),
                            style = Stroke(outerStroke)
                        )
                        rotate(orbitDeg) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color.Transparent,
                                        palette.accentGold.copy(alpha = 0.85f),
                                        Color.Transparent
                                    )
                                ),
                                startAngle = 0f,
                                sweepAngle = 150f,
                                useCenter = false,
                                style = Stroke(outerStroke, cap = StrokeCap.Round)
                            )
                        }
                        val innerPad = 10.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.12f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(innerPad, innerPad),
                            size = androidx.compose.ui.geometry.Size(
                                size.width - innerPad * 2f,
                                size.height - innerPad * 2f
                            ),
                            style = Stroke(mainStroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(statusColor, palette.accentGold, statusColor)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * (healthScore / 100f).coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(innerPad, innerPad),
                            size = androidx.compose.ui.geometry.Size(
                                size.width - innerPad * 2f,
                                size.height - innerPad * 2f
                            ),
                            style = Stroke(mainStroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$healthScore%",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "الصحة", "HEALTH"),
                            fontSize = 9.sp,
                            color = palette.accentGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = L10n.pick(lang, "مركز القيادة السيادية — مكة المكرمة", "SOVEREIGN COMMAND — MAKKAH"),
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentGold
                    )
                    Text(
                        text = makkahFmt.format(Date(nowMillis)),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "${makkahPrayer.nextPrayerNameAr} بعد ${makkahPrayer.countdownLabel}",
                                "${makkahPrayer.nextPrayerNameEn} in ${makkahPrayer.countdownLabel}"
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = AdminPalette.AccentEmerald,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (ownerEmail.isNotBlank()) ownerEmail else L10n.pick(lang, "$totalUsers مستخدم مسجّل", "$totalUsers registered users"),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom Prayer Progress Hairline
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            ) {
                drawLine(
                    color = Color.White.copy(alpha = 0.14f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.horizontalGradient(listOf(palette.accentGold, AdminPalette.AccentEmerald)),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width * makkahPrayer.progress, size.height / 2f),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round
                )
            }

            // Executive Action Rail (48.dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onLaunchWarRoom,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_launch_warroom_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentGold,
                        contentColor = Color(0xFF130F04)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = L10n.pick(lang, "غرفة العمليات", "War Room"),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onToggleMfaAction,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_hero_mfa_btn"),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        if (mfaUnlocked) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (mfaUnlocked) L10n.pick(lang, "قفل الجلسة", "Lock MFA")
                        else L10n.pick(lang, "تفعيل الصلاحية", "Unlock"),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onQuickSnapshot,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.9.dp, palette.accentGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .testTag("admin_hero_snapshot_btn")
                ) {
                    Icon(
                        Icons.Rounded.Backup,
                        contentDescription = L10n.pick(lang, "نقطة أمان فورية", "Create Snapshot"),
                        tint = palette.accentGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * #2 — Full-Screen Sovereign War Room Wallboard Dialog.
 * Distraction-free desk/tablet executive mission control powered 100% by real data.
 */
@Composable
fun AdminWarRoomFullscreenDialog(
    kpis: AdminDashboardKpis,
    users: List<UserAccountDoc>,
    analytics: List<DailyAnalyticsDoc>,
    errorLogs: List<SystemErrorLogEntity>,
    tickets: List<SupportTicketDoc>,
    announcements: List<AppAnnouncementDoc>,
    mfaUnlocked: Boolean,
    ownerEmail: String,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val palette = LocalAdminThemeColors.current
    val nf = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val nowMillis = rememberNowMillis()
    val makkahFmt = remember {
        SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("Asia/Riyadh") }
    }
    val dateFmt = remember {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).apply { timeZone = TimeZone.getTimeZone("Asia/Riyadh") }
    }
    val makkahPrayer = remember(nowMillis / 1000L) { computeMakkahPrayerSnapshot(nowMillis) }
    val subsolar = remember(nowMillis / 60_000L) { CosmicEarthGlobeEngine.computeSubsolarPoint(nowMillis) }
    val openTickets = remember(tickets) { tickets.count { it.status != "RESOLVED" } }
    val activeBroadcasts = remember(announcements) { announcements.count { it.active } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030406))
                .testTag("admin_warroom_fullscreen")
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_admin_sovereign_bg_1797745286620),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.pick(lang, "غرفة العمليات السيادية — بث مباشر", "SOVEREIGN WAR ROOM — LIVE"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentGold
                        )
                        Text(
                            text = ownerEmail.ifBlank { dateFmt.format(Date(nowMillis)) },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, palette.accentGold.copy(alpha = 0.4f), CircleShape)
                            .testTag("admin_warroom_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }

                // Giant Clock & Next Prayer Monolith
                AdminPanelCard(accentBorder = palette.accentGold.copy(alpha = 0.65f)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, "التوقيت الحي لمكة المكرمة (AST)", "MAKKAH LIVE TIME (AST)"),
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentGold
                        )
                        Text(
                            text = makkahFmt.format(Date(nowMillis)),
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = dateFmt.format(Date(nowMillis)),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        AdminStatusBadge(
                            label = L10n.pick(
                                lang,
                                "الصلاة القادمة: ${makkahPrayer.nextPrayerNameAr} · ${makkahPrayer.countdownLabel}",
                                "Next Prayer: ${makkahPrayer.nextPrayerNameEn} · ${makkahPrayer.countdownLabel}"
                            ),
                            color = AdminPalette.AccentEmerald
                        )
                    }
                }

                // Primary Telemetry Trio
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile(
                        label = L10n.pick(lang, "صحة النظام", "Health"),
                        value = "${kpis.systemHealthScore}%",
                        icon = Icons.Rounded.Shield,
                        accent = if (kpis.systemHealthScore >= 90) AdminPalette.AccentEmerald else AdminPalette.AccentAmber,
                        sublabel = if (mfaUnlocked) "MFA ON" else "SHIELDED",
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiTile(
                        label = L10n.pick(lang, "المستخدمون", "Users"),
                        value = nf.format(kpis.totalUsers),
                        icon = Icons.Rounded.Group,
                        accent = palette.accentGold,
                        sublabel = "DAU ${kpis.dailyActiveUsers} / MAU ${kpis.monthlyActiveUsers}",
                        modifier = Modifier.weight(1f)
                    )
                }

                // 4-Pillar Worship Wallboard Grid
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile(
                        label = L10n.pick(lang, "آيات مقروءة", "Verses"),
                        value = nf.format(kpis.totalQuranVersesRead),
                        icon = Icons.Rounded.MenuBook,
                        accent = AdminPalette.AccentEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiTile(
                        label = L10n.pick(lang, "الأذكار", "Adhkar"),
                        value = nf.format(kpis.totalAdhkarCompleted),
                        icon = Icons.Rounded.AutoAwesome,
                        accent = palette.accentGold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiTile(
                        label = L10n.pick(lang, "التسبيحات", "Tasbih"),
                        value = nf.format(kpis.totalTasbihTaps),
                        icon = Icons.Rounded.TouchApp,
                        accent = AdminPalette.AccentIndigo,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiTile(
                        label = L10n.pick(lang, "التلاوات", "Audio"),
                        value = nf.format(kpis.totalAudioPlays),
                        icon = Icons.Rounded.Headphones,
                        accent = AdminPalette.AccentCyan,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Live Alert & Solar Watch
                AdminPanelCard(accentBorder = if (errorLogs.isNotEmpty()) AdminPalette.AccentRose.copy(alpha = 0.6f) else palette.borderSubtle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.WbSunny, null, tint = palette.accentGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "ذروة الشمس الآن: ${String.format(Locale.US, "%.1f°, %.1f°", subsolar.latitudeDeg, subsolar.longitudeDeg)}",
                                    "Subsolar Noon: ${String.format(Locale.US, "%.1f°, %.1f°", subsolar.latitudeDeg, subsolar.longitudeDeg)}"
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = palette.textPrimary
                            )
                        }
                        AdminStatusBadge(
                            label = "${users.count { it.verified }} " + L10n.pick(lang, "موثق", "VERIFIED"),
                            color = AdminPalette.AccentEmerald
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        WarRoomMiniAlert(
                            label = L10n.pick(lang, "أخطاء", "Errors"),
                            value = "${errorLogs.size}",
                            color = if (errorLogs.isNotEmpty()) AdminPalette.AccentRose else AdminPalette.AccentEmerald,
                            icon = Icons.Rounded.ErrorOutline,
                            modifier = Modifier.weight(1f)
                        )
                        WarRoomMiniAlert(
                            label = L10n.pick(lang, "تذاكر مفتوحة", "Tickets"),
                            value = "$openTickets",
                            color = if (openTickets > 0) AdminPalette.AccentAmber else AdminPalette.AccentEmerald,
                            icon = Icons.Rounded.SupportAgent,
                            modifier = Modifier.weight(1f)
                        )
                        WarRoomMiniAlert(
                            label = L10n.pick(lang, "نشرات حية", "Broadcasts"),
                            value = "$activeBroadcasts",
                            color = AdminPalette.AccentCyan,
                            icon = Icons.Rounded.Public,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Compact live seismograph waveform preview inside war room
                if (analytics.isNotEmpty()) {
                    AdminWorshipSeismographCard(analytics = analytics)
                }
            }
        }
    }
}

@Composable
private fun WarRoomMiniAlert(
    label: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.12f))
            .border(0.9.dp, color.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = LocalAdminThemeColors.current.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * #3 — Natural-Language Executive Query Terminal.
 * 100% real-time in-memory query engine over live Firestore & Room data (zero mocks).
 */
@Composable
fun AdminExecutiveQueryTerminalCard(
    kpis: AdminDashboardKpis,
    users: List<UserAccountDoc>,
    tickets: List<SupportTicketDoc>,
    errorLogs: List<SystemErrorLogEntity>,
    onCopyResult: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val palette = LocalAdminThemeColors.current
    var query by remember { mutableStateOf("") }
    var lastOutput by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeCmd by remember { mutableStateOf("") }

    fun runQuery(rawInput: String) {
        val q = rawInput.trim().lowercase(Locale.ROOT)
        activeCmd = rawInput.trim()
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val lines = when {
            q.isBlank() || q.contains("summary") || q.contains("ملخص") || q.contains("تقرير") -> listOf(
                ">> NOOR EXECUTIVE SUMMARY",
                "• Users: ${nf.format(kpis.totalUsers)} (Active: ${kpis.activeUsers}, Verified: ${kpis.verifiedUsers}, Suspended: ${kpis.suspendedUsers})",
                "• DAU / MAU: ${kpis.dailyActiveUsers} / ${kpis.monthlyActiveUsers}",
                "• Worship: ${nf.format(kpis.totalQuranVersesRead)} verses · ${nf.format(kpis.totalAdhkarCompleted)} adhkar · ${nf.format(kpis.totalTasbihTaps)} tasbih · ${nf.format(kpis.totalAudioPlays)} audio",
                "• System Health: ${kpis.systemHealthScore}% | Open Tickets: ${tickets.count { it.status != "RESOLVED" }} | Errors: ${errorLogs.size}"
            )
            q.contains("top") || q.contains("أكثر") || q.contains("افضل") || q.contains("أفضل") || q.contains("leaderboard") -> {
                val top = users.sortedByDescending { it.quranVersesRead + it.adhkarCompleted * 2L + it.audioPlays * 5L }.take(5)
                if (top.isEmpty()) listOf(">> No user records available.")
                else buildList {
                    add(">> TOP ${top.size} ENGAGED USERS")
                    top.forEachIndexed { idx, u ->
                        val name = u.displayName.ifBlank { u.email.substringBefore('@').ifBlank { u.uid.take(6) } }
                        add("${idx + 1}. $name — ${nf.format(u.quranVersesRead)} verses · ${nf.format(u.adhkarCompleted)} adhkar")
                    }
                }
            }
            q.contains("unverified") || q.contains("غير موثق") || q.contains("توثيق") -> {
                val list = users.filter { !it.verified }
                buildList {
                    add(">> UNVERIFIED ACCOUNTS: ${list.size} / ${users.size}")
                    list.take(6).forEach { u ->
                        add("• ${u.displayName.ifBlank { u.email.ifBlank { u.uid.take(8) } }} (${u.cityNameAr.ifBlank { u.cityName }})")
                    }
                }
            }
            q.contains("inactive") || q.contains("منقطع") || q.contains("غائب") || q.contains("churn") -> {
                val cutoff = System.currentTimeMillis() - 14L * 86_400_000L
                val dormant = users.filter { (it.lastActiveAt?.toDate()?.time ?: 0L) in 1 until cutoff }
                buildList {
                    add(">> INACTIVE > 14 DAYS: ${dormant.size}")
                    if (dormant.isEmpty()) add("• All tracked accounts have been active recently.")
                    dormant.take(6).forEach { u ->
                        add("• ${u.displayName.ifBlank { u.email.ifBlank { u.uid.take(8) } }}")
                    }
                }
            }
            q.contains("city") || q.contains("cities") || q.contains("مدن") || q.contains("دول") || q.contains("geo") || q.contains("countr") -> {
                val grouped = users.groupingBy { it.cityNameAr.ifBlank { it.cityName.ifBlank { "Unknown" } } }.eachCount()
                    .entries.sortedByDescending { it.value }.take(6)
                buildList {
                    add(">> TOP CITIES (${grouped.size} shown)")
                    grouped.forEach { (city, count) -> add("• $city: $count users") }
                }
            }
            q.contains("error") || q.contains("خطأ") || q.contains("أخطاء") || q.contains("bug") -> {
                if (errorLogs.isEmpty()) listOf(">> ERROR LOG: CLEAN (0 errors recorded)")
                else buildList {
                    add(">> RECENT SYSTEM ERRORS (${errorLogs.size} total)")
                    errorLogs.take(5).forEach { err ->
                        add("• [${err.severity}] ${err.tag}: ${err.message.take(70)}")
                    }
                }
            }
            q.contains("ticket") || q.contains("تذكر") || q.contains("دعم") || q.contains("support") -> {
                val open = tickets.filter { it.status != "RESOLVED" }
                if (open.isEmpty()) listOf(">> SUPPORT INBOX: 0 open tickets.")
                else buildList {
                    add(">> OPEN SUPPORT TICKETS: ${open.size}")
                    open.take(5).forEach { t ->
                        add("• ${t.subject.ifBlank { t.ticketType }} — ${t.userName.ifBlank { t.userEmail }}")
                    }
                }
            }
            q.contains("health") || q.contains("صح") || q.contains("حالة") -> listOf(
                ">> SYSTEM DIAGNOSTICS",
                "• Health Score: ${kpis.systemHealthScore}/100",
                "• CMS Live / Draft: ${kpis.publishedCmsItems} / ${kpis.draftCmsItems}",
                "• Ads Active: ${kpis.activeAdsCount} (Views: ${kpis.totalAdImpressions}, Clicks: ${kpis.totalAdClicks})",
                "• Errors: ${errorLogs.size} | Open Tickets: ${tickets.count { it.status != "RESOLVED" }}"
            )
            else -> {
                val matches = users.filter {
                    it.displayName.contains(q, ignoreCase = true) ||
                        it.email.contains(q, ignoreCase = true) ||
                        it.cityName.contains(q, ignoreCase = true) ||
                        it.cityNameAr.contains(q, ignoreCase = true)
                }
                if (matches.isEmpty()) {
                    listOf(
                        ">> No direct match for \"$rawInput\".",
                        "Try: summary, top, unverified, inactive, cities, errors, tickets, health"
                    )
                } else {
                    buildList {
                        add(">> SEARCH RESULTS: ${matches.size} user(s)")
                        matches.take(6).forEach { u ->
                            add("• ${u.displayName.ifBlank { u.email }} · ${u.cityNameAr.ifBlank { u.cityName }} · ${u.quranVersesRead} verses")
                        }
                    }
                }
            }
        }
        lastOutput = lines
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_query_terminal_card"),
        accentBorder = AdminPalette.AccentEmerald.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AdminPalette.AccentEmerald.copy(alpha = 0.16f))
                        .border(0.9.dp, AdminPalette.AccentEmerald.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, tint = AdminPalette.AccentEmerald, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        text = L10n.pick(lang, "طرفية الاستعلام التنفيذية الحية", "Executive Query Terminal"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "اسأل قاعدة البيانات مباشرة بالعربية أو الإنجليزية", "Run live queries over your real data instantly"),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
            AdminStatusBadge(label = "SQL-LIVE", color = AdminPalette.AccentEmerald)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 1-Tap Preset Query Chips
        val presets = listOf(
            L10n.pick(lang, "ملخص", "summary") to "summary",
            L10n.pick(lang, "الأكثر قراءة", "top") to "top",
            L10n.pick(lang, "المدن", "cities") to "cities",
            L10n.pick(lang, "غير موثقين", "unverified") to "unverified",
            L10n.pick(lang, "الأخطاء", "errors") to "errors",
            L10n.pick(lang, "التذاكر", "tickets") to "tickets",
            L10n.pick(lang, "الصحة", "health") to "health"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { (label, cmd) ->
                Surface(
                    onClick = {
                        query = cmd
                        runQuery(cmd)
                    },
                    shape = RoundedCornerShape(50),
                    color = if (activeCmd == cmd) AdminPalette.AccentEmerald.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(
                        0.9.dp,
                        if (activeCmd == cmd) AdminPalette.AccentEmerald.copy(alpha = 0.7f) else palette.borderSubtle
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (activeCmd == cmd) AdminPalette.AccentEmerald else palette.textPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(L10n.pick(lang, "اكتب أمراً أو اسم مستخدم أو مدينة...", "Query users, cities, errors, tickets..."), fontSize = 12.sp) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    color = palette.textPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runQuery(query) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AdminPalette.AccentEmerald,
                    unfocusedBorderColor = palette.borderSubtle
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_query_terminal_input")
            )
            IconButton(
                onClick = { runQuery(query) },
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AdminPalette.AccentEmerald.copy(alpha = 0.22f))
                    .border(1.dp, AdminPalette.AccentEmerald.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .testTag("admin_query_terminal_run_btn")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Run", tint = AdminPalette.AccentEmerald)
            }
        }

        if (lastOutput.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF040709))
                    .border(0.9.dp, AdminPalette.AccentEmerald.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    lastOutput.forEachIndexed { idx, line ->
                        Text(
                            text = line,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (idx == 0) AdminPalette.AccentEmerald else palette.textPrimary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            onClick = {
                                val text = lastOutput.joinToString("\n")
                                onCopyResult?.invoke(text)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("NOOR Query", text))
                                Toast.makeText(context, L10n.pick(lang, "تم النسخ", "Copied"), Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(50),
                            color = palette.accentGold.copy(alpha = 0.14f),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, tint = palette.accentGold, modifier = Modifier.size(14.dp))
                                Text(L10n.pick(lang, "نسخ النتيجة", "Copy"), fontSize = 11.sp, color = palette.accentGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * #4 — Interactive Multi-Channel Worship Seismograph Waveform.
 * Smooth cubic Bézier area chart over real DailyAnalyticsDoc records with
 * interactive finger scrubbing, peak pin, and dashed average baseline.
 */
@Composable
fun AdminWorshipSeismographCard(
    analytics: List<DailyAnalyticsDoc>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val palette = LocalAdminThemeColors.current
    var channel by remember { mutableIntStateOf(0) } // 0=All, 1=Quran, 2=Adhkar, 3=Tasbih, 4=Audio
    var selectedIdx by remember { mutableIntStateOf(-1) }

    val sorted = remember(analytics) { analytics.sortedBy { it.dateKey }.takeLast(30) }
    val channelColor = when (channel) {
        1 -> AdminPalette.AccentEmerald
        2 -> palette.accentGold
        3 -> AdminPalette.AccentIndigo
        4 -> AdminPalette.AccentCyan
        else -> palette.accentGold
    }
    val values = remember(sorted, channel) {
        sorted.map { d ->
            when (channel) {
                1 -> d.quranVersesRead
                2 -> d.adhkarCompleted
                3 -> d.tasbihTaps
                4 -> d.audioPlays
                else -> d.quranVersesRead + d.adhkarCompleted + d.audioPlays + (d.tasbihTaps / 10L)
            }
        }
    }
    val peakIdx = remember(values) { values.indices.maxByOrNull { values[it] } ?: -1 }
    val avgVal = remember(values) { if (values.isEmpty()) 0f else values.average().toFloat() }
    val maxVal = remember(values) { (values.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat() }

    AdminPanelCard(
        modifier = modifier.testTag("admin_worship_seismograph_card"),
        accentBorder = channelColor.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Timeline, null, tint = channelColor, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = L10n.pick(lang, "راصد نبض العبادة التفاعلي", "Worship Pulse Seismograph"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (selectedIdx in sorted.indices) {
                            "${sorted[selectedIdx].dateKey} · ${values[selectedIdx]}"
                        } else {
                            L10n.pick(lang, "اسحب بإصبعك لفحص أي يوم · ${sorted.size} سجل حي", "Drag to inspect any day · ${sorted.size} live points")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (selectedIdx in sorted.indices) channelColor else palette.textSecondary
                    )
                }
            }
            if (peakIdx in values.indices && values[peakIdx] > 0L) {
                AdminStatusBadge(
                    label = "PEAK ${values[peakIdx]}",
                    color = channelColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val channels = listOf(
            L10n.pick(lang, "الكل", "All"),
            L10n.pick(lang, "القرآن", "Quran"),
            L10n.pick(lang, "الأذكار", "Adhkar"),
            L10n.pick(lang, "المسبحة", "Tasbih"),
            L10n.pick(lang, "الصوت", "Audio")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            channels.forEachIndexed { idx, label ->
                AdminFilterPill(
                    label = label,
                    selected = channel == idx,
                    onClick = {
                        channel = idx
                        selectedIdx = -1
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (values.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.03f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = L10n.pick(lang, "ستظهر الموجة الحية فور تراكم يومين من السجلات", "Waveform activates as daily analytics accumulate"),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .pointerInput(values.size) {
                        detectTapGestures { pos ->
                            val step = size.width.toFloat() / (values.size - 1).coerceAtLeast(1)
                            selectedIdx = (pos.x / step).roundToInt().coerceIn(0, values.lastIndex)
                        }
                    }
                    .pointerInput(values.size) {
                        detectHorizontalDragGestures(
                            onDragEnd = {},
                            onHorizontalDrag = { change, _ ->
                                val step = size.width.toFloat() / (values.size - 1).coerceAtLeast(1)
                                selectedIdx = (change.position.x / step).roundToInt().coerceIn(0, values.lastIndex)
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = 14.dp.toPx()
                val botPad = 14.dp.toPx()
                val usableH = (h - topPad - botPad).coerceAtLeast(1f)
                val stepX = w / (values.size - 1).coerceAtLeast(1)

                // Subtle grid
                for (i in 0..3) {
                    val gy = topPad + usableH * (i / 3f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(0f, gy),
                        end = Offset(w, gy),
                        strokeWidth = 1f
                    )
                }

                // Dashed moving average line
                val avgY = topPad + usableH * (1f - (avgVal / maxVal).coerceIn(0f, 1f))
                drawLine(
                    color = channelColor.copy(alpha = 0.40f),
                    start = Offset(0f, avgY),
                    end = Offset(w, avgY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                val pts = values.mapIndexed { idx, v ->
                    Offset(idx * stepX, topPad + usableH * (1f - (v / maxVal).coerceIn(0f, 1f)))
                }
                val linePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val curr = pts[i]
                        val cx = (prev.x + curr.x) / 2f
                        cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(pts.last().x, h - botPad)
                    lineTo(pts.first().x, h - botPad)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(channelColor.copy(alpha = 0.34f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = channelColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Peak marker
                if (peakIdx in pts.indices) {
                    val pp = pts[peakIdx]
                    drawCircle(color = palette.bgCanvas, radius = 5.5.dp.toPx(), center = pp)
                    drawCircle(color = channelColor, radius = 3.5.dp.toPx(), center = pp)
                }

                // Active scrub crosshair
                if (selectedIdx in pts.indices) {
                    val sp = pts[selectedIdx]
                    drawLine(
                        color = Color.White.copy(alpha = 0.45f),
                        start = Offset(sp.x, topPad),
                        end = Offset(sp.x, h - botPad),
                        strokeWidth = 1.2.dp.toPx()
                    )
                    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = sp)
                    drawCircle(color = channelColor, radius = 4.dp.toPx(), center = sp)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = sorted.firstOrNull()?.dateKey ?: "—",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
                Text(
                    text = L10n.pick(lang, "المتوسط: ${avgVal.roundToInt()}", "Avg: ${avgVal.roundToInt()}"),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = channelColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = sorted.lastOrNull()?.dateKey ?: "—",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
        }
    }
}
