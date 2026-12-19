package com.example.ui.admin

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.cloud.UserAccountDoc
import com.example.domain.calendar.HijriCalendarEngine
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class GlobeCityCluster(
    val nameAr: String,
    val nameEn: String,
    val latDeg: Double,
    val lonDeg: Double,
    val usersCount: Int,
    val verifiedCount: Int,
    val isMakkahHub: Boolean
)

/**
 * #1 — Interactive 3D Rotating Earth Beacon Globe.
 * Plots real user city coordinates from Firestore UserAccountDoc with curved golden great-circle arcs
 * connected to Makkah Al-Mukarramah. Drag to rotate freely; tap any city chip to focus and inspect.
 */
@Composable
fun AdminInteractiveBeaconGlobeCard(
    users: List<UserAccountDoc>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var yawDeg by remember { mutableFloatStateOf(39.8f) } // Centered initially on Makkah
    var pitchDeg by remember { mutableFloatStateOf(18f) }

    val clusters = remember(users) {
        val grouped = users.groupBy { u ->
            val key = u.cityName.ifBlank { u.cityNameAr }.trim().lowercase(Locale.US)
            key.ifBlank { "makkah" }
        }
        val list = grouped.values.map { members ->
            val sample = members.first()
            val lat = sample.latitude.takeIf { it in -89.0..89.0 } ?: 21.4225
            val lon = sample.longitude.takeIf { it in -180.0..180.0 } ?: 39.8262
            GlobeCityCluster(
                nameAr = sample.cityNameAr.ifBlank { sample.cityName.ifBlank { "مكة المكرمة" } },
                nameEn = sample.cityName.ifBlank { sample.cityNameAr.ifBlank { "Makkah" } },
                latDeg = lat,
                lonDeg = lon,
                usersCount = members.size,
                verifiedCount = members.count { it.verified },
                isMakkahHub = sample.cityName.contains("makkah", true) || sample.cityNameAr.contains("مكة")
            )
        }.sortedByDescending { it.usersCount }.take(14)

        if (list.none { it.isMakkahHub }) {
            listOf(
                GlobeCityCluster("مكة المكرمة", "Makkah", 21.4225, 39.8262, 0, 0, true)
            ) + list
        } else {
            list
        }
    }

    var selectedCluster by remember(clusters) { mutableStateOf(clusters.firstOrNull()) }

    AdminPanelCard(
        modifier = modifier.testTag("admin_beacon_globe_card"),
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.50f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Public, null, tint = AdminPalette.GoldLuxe)
                Column {
                    Text(
                        text = L10n.pick(lang, "كرة الأرض المضيئة للمستخدمين", "Interactive 3D Beacon Globe"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "اسحب الكوكب بإصبعك لتدويره · مرتبط بمكة المكرمة", "Drag to rotate · real user coordinates linked to Makkah"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = "${clusters.size} ${L10n.pick(lang, "مدن", "CITIES")}",
                color = AdminPalette.AccentEmerald
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive 3D Orthographic Globe Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF0A2A2D), Color(0xFF05131A), Color(0xFF02080E))
                    )
                )
                .border(1.dp, AdminPalette.GoldLuxe.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yawDeg = (yawDeg - dragAmount.x * 0.45f) % 360f
                        pitchDeg = (pitchDeg + dragAmount.y * 0.35f).coerceIn(-65f, 65f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(190.dp)) {
                val r = size.minDimension * 0.46f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val yawRad = yawDeg * PI / 180.0
                val pitchRad = pitchDeg * PI / 180.0

                fun project(latDeg: Double, lonDeg: Double): Triple<Float, Float, Double> {
                    val lat = latDeg * PI / 180.0
                    val lon = lonDeg * PI / 180.0 - yawRad
                    val x = cos(lat) * sin(lon)
                    val y = cos(pitchRad) * sin(lat) - sin(pitchRad) * cos(lat) * cos(lon)
                    val z = sin(pitchRad) * sin(lat) + cos(pitchRad) * cos(lat) * cos(lon)
                    return Triple(cx + (x * r).toFloat(), cy - (y * r).toFloat(), z)
                }

                // Atmospheric rim glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF104045), Color(0xFF07212B), Color(0xFF041017)),
                        center = Offset(cx - r * 0.25f, cy - r * 0.28f),
                        radius = r * 1.35f
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = AdminPalette.AccentCyan.copy(alpha = 0.45f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx())
                )

                // Latitude parallels
                for (lat in listOf(-60.0, -30.0, 0.0, 30.0, 60.0)) {
                    val path = Path()
                    var drawing = false
                    for (lon in -180..180 step 10) {
                        val (px, py, z) = project(lat, lon.toDouble())
                        if (z >= 0) {
                            if (!drawing) { path.moveTo(px, py); drawing = true } else path.lineTo(px, py)
                        } else {
                            drawing = false
                        }
                    }
                    drawPath(path, color = AdminPalette.AccentCyan.copy(alpha = if (lat == 0.0) 0.26f else 0.13f), style = Stroke(width = 0.9.dp.toPx()))
                }

                // Longitude meridians
                for (lon in -180 until 180 step 30) {
                    val path = Path()
                    var drawing = false
                    for (lat in -80..80 step 8) {
                        val (px, py, z) = project(lat.toDouble(), lon.toDouble())
                        if (z >= 0) {
                            if (!drawing) { path.moveTo(px, py); drawing = true } else path.lineTo(px, py)
                        } else {
                            drawing = false
                        }
                    }
                    drawPath(path, color = AdminPalette.AccentEmerald.copy(alpha = 0.13f), style = Stroke(width = 0.9.dp.toPx()))
                }

                // Great-circle golden arcs to Makkah hub
                val makkahLat = 21.4225
                val makkahLon = 39.8262
                val (mx, my, mz) = project(makkahLat, makkahLon)
                clusters.forEach { city ->
                    if (!city.isMakkahHub) {
                        val (px, py, z) = project(city.latDeg, city.lonDeg)
                        if (z >= -0.05 && mz >= -0.05) {
                            val midX = (mx + px) / 2f
                            val midY = (my + py) / 2f - 22.dp.toPx()
                            val arc = Path().apply {
                                moveTo(mx, my)
                                quadraticTo(midX, midY, px, py)
                            }
                            drawPath(
                                arc,
                                color = AdminPalette.GoldLuxe.copy(alpha = if (city == selectedCluster) 0.85f else 0.36f),
                                style = Stroke(width = if (city == selectedCluster) 1.8.dp.toPx() else 1.1.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // City beacons
                clusters.forEach { city ->
                    val (px, py, z) = project(city.latDeg, city.lonDeg)
                    if (z >= 0) {
                        val isSel = city == selectedCluster
                        val dotColor = when {
                            city.isMakkahHub -> AdminPalette.GoldLuxe
                            isSel -> AdminPalette.AccentCyan
                            else -> AdminPalette.AccentEmerald
                        }
                        drawCircle(
                            color = dotColor.copy(alpha = if (isSel || city.isMakkahHub) 0.34f else 0.22f),
                            radius = if (isSel || city.isMakkahHub) 10.dp.toPx() else 6.5.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = dotColor,
                            radius = if (isSel || city.isMakkahHub) 4.4.dp.toPx() else 3.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Selectable city chips rotating the globe directly onto that city
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(clusters, key = { "${it.nameEn}_${it.latDeg}" }) { city ->
                val isSel = city == selectedCluster
                AdminFilterPill(
                    label = "${L10n.pick(lang, city.nameAr, city.nameEn)} (${city.usersCount})",
                    selected = isSel,
                    onClick = {
                        selectedCluster = city
                        yawDeg = city.lonDeg.toFloat()
                        pitchDeg = city.latDeg.toFloat().coerceIn(-55f, 55f)
                    }
                )
            }
        }

        selectedCluster?.let { city ->
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AdminPalette.GoldLuxe.copy(alpha = 0.10f))
                    .border(0.9.dp, AdminPalette.GoldLuxe.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(lang, city.nameAr, city.nameEn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.GoldLuxe
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f°, %.2f°", city.latDeg, city.lonDeg),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = L10n.pick(lang, "${city.usersCount} مستخدم", "${city.usersCount} users"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.AccentEmerald
                    )
                    if (city.verifiedCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Verified, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(14.dp))
                            Text("${city.verifiedCount}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminPalette.GoldLuxe)
                        }
                    }
                }
            }
        }
    }
}

private data class SeasonBundlePreset(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val seasonMode: String,
    val themePreset: String,
    val tickerAr: String,
    val tickerEn: String,
    val accent: Color
)

/**
 * #2 — Annual Islamic Season Astrolabe Orchestrator.
 * Circular astronomical wheel powered by real HijriCalendarEngine.getUpcomingOccasions(0)
 * letting the Owner preview remaining days and apply a full Season Bundle in one tap.
 */
@Composable
fun AdminSeasonAstrolabeOrchestratorCard(
    draftConfig: GlobalAppConfigDoc,
    isSuperAdmin: Boolean,
    onApplyBundleDraft: (GlobalAppConfigDoc) -> Unit,
    onPublishBundleNow: (GlobalAppConfigDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val upcoming = remember { HijriCalendarEngine.getUpcomingOccasions(0).take(8) }
    val nearest = upcoming.firstOrNull()

    val bundles = remember {
        listOf(
            SeasonBundlePreset(
                id = "ramadan",
                titleAr = "حزمة رمضان",
                titleEn = "Ramadan Pack",
                seasonMode = "ramadan",
                themePreset = "emerald_gold",
                tickerAr = "رمضان مبارك — اغتنم ختمة القرآن وأذكار الصباح والمساء",
                tickerEn = "Ramadan Mubarak — join your daily Khatmah & Adhkar",
                accent = AdminPalette.GoldLuxe
            ),
            SeasonBundlePreset(
                id = "eid_fitr",
                titleAr = "حزمة عيد الفطر",
                titleEn = "Eid al-Fitr Pack",
                seasonMode = "eid_fitr",
                themePreset = "emerald_gold",
                tickerAr = "عيد فطر مبارك — تقبّل الله منا ومنكم صالح الأعمال",
                tickerEn = "Eid al-Fitr Mubarak — may Allah accept your worship",
                accent = AdminPalette.AccentEmerald
            ),
            SeasonBundlePreset(
                id = "eid_adha",
                titleAr = "حزمة عيد الأضحى",
                titleEn = "Eid al-Adha Pack",
                seasonMode = "eid_adha",
                themePreset = "cordoba_rose_gold",
                tickerAr = "كل عام وأنتم بخير — أكثروا من التكبير والذكر في هذه الأيام المباركة",
                tickerEn = "Eid al-Adha Mubarak — fill these blessed days with Dhikr",
                accent = AdminPalette.AccentAmber
            ),
            SeasonBundlePreset(
                id = "none",
                titleAr = "الوضع العادي",
                titleEn = "Standard Mode",
                seasonMode = "none",
                themePreset = draftConfig.themePreset,
                tickerAr = "",
                tickerEn = "",
                accent = AdminPalette.AccentCyan
            )
        )
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_season_astrolabe_card"),
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = AdminPalette.GoldLuxe)
                Column {
                    Text(
                        text = L10n.pick(lang, "الإسطرلاب السنوي للمواسم الإسلامية", "Annual Season Astrolabe"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "حساب هجري حقيقي وتطبيق حزمة موسم كاملة بلمسة", "Real Hijri countdown & 1-tap seasonal launch packs"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            if (nearest != null) {
                AdminStatusBadge(
                    label = L10n.pick(lang, "${nearest.daysUntil}ي", "${nearest.daysUntil}d"),
                    color = AdminPalette.GoldLuxe
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Circular Hijri Year Astrolabe Wheel
            Canvas(modifier = Modifier.size(116.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val rOuter = size.minDimension / 2f - 4.dp.toPx()
                val rInner = rOuter * 0.72f
                drawCircle(color = AdminPalette.GoldLuxe.copy(alpha = 0.28f), radius = rOuter, center = center, style = Stroke(1.4.dp.toPx()))
                drawCircle(color = AdminPalette.AccentCyan.copy(alpha = 0.22f), radius = rInner, center = center, style = Stroke(1.dp.toPx()))
                // 12 lunar month ticks
                for (m in 0 until 12) {
                    val ang = (m * 30.0 - 90.0) * PI / 180.0
                    drawLine(
                        color = Color.White.copy(alpha = 0.24f),
                        start = Offset(center.x + (cos(ang) * rInner).toFloat(), center.y + (sin(ang) * rInner).toFloat()),
                        end = Offset(center.x + (cos(ang) * rOuter).toFloat(), center.y + (sin(ang) * rOuter).toFloat()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                // Occasion star dots around the lunar year
                upcoming.forEachIndexed { idx, occ ->
                    val frac = (occ.daysUntil / 354f).coerceIn(0f, 1f)
                    val ang = (frac * 360.0 - 90.0) * PI / 180.0
                    val bx = center.x + (cos(ang) * rOuter).toFloat()
                    val by = center.y + (sin(ang) * rOuter).toFloat()
                    drawCircle(
                        color = if (idx == 0) AdminPalette.GoldLuxe else AdminPalette.AccentEmerald,
                        radius = if (idx == 0) 5.5.dp.toPx() else 3.4.dp.toPx(),
                        center = Offset(bx, by)
                    )
                }
                // Center crescent beacon
                drawCircle(color = AdminPalette.GoldLuxe.copy(alpha = 0.18f), radius = rInner * 0.45f, center = center)
                drawCircle(color = AdminPalette.GoldLuxe, radius = 4.dp.toPx(), center = center)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                upcoming.take(4).forEachIndexed { idx, occ ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (idx == 0) AdminPalette.GoldLuxe.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L10n.pick(lang, occ.nameAr, occ.nameEn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (idx == 0) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (idx == 0) AdminPalette.GoldLuxe else AdminPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = L10n.pick(lang, "بعد ${occ.daysUntil}ي", "${occ.daysUntil}d"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.AccentEmerald
                        )
                    }
                }
            }
        }

        if (isSuperAdmin) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(bundles, key = { it.id }) { pack ->
                    val isActive = draftConfig.seasonalEventMode == pack.seasonMode
                    AdminFilterPill(
                        label = L10n.pick(lang, pack.titleAr, pack.titleEn),
                        selected = isActive,
                        onClick = {
                            onApplyBundleDraft(
                                draftConfig.copy(
                                    seasonalEventMode = pack.seasonMode,
                                    themePreset = pack.themePreset,
                                    urgentTickerEnabled = pack.seasonMode != "none",
                                    urgentTickerAr = pack.tickerAr,
                                    urgentTickerEn = pack.tickerEn
                                )
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onPublishBundleNow(draftConfig) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminPalette.GoldLuxe,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = L10n.pick(lang, "تطبيق ونشر باقة الموسم المختارة فوراً", "Publish Selected Season Pack Live"),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

/**
 * #5 — Spiritual Impact Monument with rolling odometer numbers & shareable Royal PNG card generator.
 */
@Composable
fun AdminSpiritualImpactMonumentCard(
    kpis: AdminDashboardKpis,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val animProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
        label = "odometer_progress"
    )
    val nf = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val estListeningHours = (kpis.totalAudioPlays * 6L) / 60L

    AdminPanelCard(
        modifier = modifier.testTag("admin_spiritual_monument_card"),
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = AdminPalette.GoldLuxe)
                Column {
                    Text(
                        text = L10n.pick(lang, "نصب الأثر الروحاني التراكمي", "Spiritual Impact Monument"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.GoldLuxe
                    )
                    Text(
                        text = L10n.pick(lang, "حصاد مجتمع نور الكلي مع بطاقة مشاركة ملكية", "Community totals with shareable royal image card"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(label = "IMPACT", color = AdminPalette.GoldLuxe)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MonumentCounterTile(
                label = L10n.pick(lang, "آيات مقروءة", "Verses Read"),
                value = nf.format((kpis.totalQuranVersesRead * animProgress).toLong()),
                accent = AdminPalette.AccentEmerald,
                modifier = Modifier.weight(1f)
            )
            MonumentCounterTile(
                label = L10n.pick(lang, "أذكار مكتملة", "Adhkar Done"),
                value = nf.format((kpis.totalAdhkarCompleted * animProgress).toLong()),
                accent = AdminPalette.GoldLuxe,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MonumentCounterTile(
                label = L10n.pick(lang, "إجمالي التسبيحات", "Tasbih Taps"),
                value = nf.format((kpis.totalTasbihTaps * animProgress).toLong()),
                accent = AdminPalette.AccentCyan,
                modifier = Modifier.weight(1f)
            )
            MonumentCounterTile(
                label = L10n.pick(lang, "ساعات استماع تقديرية", "Est. Listening Hrs"),
                value = nf.format((estListeningHours * animProgress).toLong()),
                accent = AdminPalette.AccentIndigo,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = { shareMonumentCardBitmap(context, kpis, estListeningHours) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .testTag("admin_share_monument_card_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp), tint = AdminPalette.GoldLuxe)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = L10n.pick(lang, "توليد ومشاركة صورة الإنجاز الملكية", "Generate & Share Royal Impact Card"),
                color = AdminPalette.GoldLuxe,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun MonumentCounterTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.11f))
            .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

private fun shareMonumentCardBitmap(
    context: Context,
    kpis: AdminDashboardKpis,
    estListeningHours: Long
) {
    runCatching {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFF061B18.toInt(), 0xFF0B2E29.toInt(), 0xFF1A2216.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Gold border frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = 0xFFE6C56E.toInt()
        }
        c.drawRoundRect(RectF(48f, 48f, w - 48f, h - 48f), 42f, 42f, framePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6C56E.toInt()
            textSize = 64f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText("NOOR · نور", w / 2f, 190f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFFFFF.toInt()
            textSize = 34f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Community Spiritual Impact Report", w / 2f, 255f, subPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6EE7B7.toInt()
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        c.drawText(dateStr, w / 2f, 310f, datePaint)

        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val rows = listOf(
            "Quran Verses Read" to nf.format(kpis.totalQuranVersesRead),
            "Adhkar Completed" to nf.format(kpis.totalAdhkarCompleted),
            "Tasbih Taps" to nf.format(kpis.totalTasbihTaps),
            "Est. Listening Hours" to nf.format(estListeningHours),
            "Active Users (MAU)" to nf.format(kpis.monthlyActiveUsers)
        )
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 56f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6C56E.toInt()
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }

        var y = 390f
        rows.forEach { (label, value) ->
            c.drawRoundRect(RectF(120f, y, w - 120f, y + 145f), 28f, 28f, boxBg)
            c.drawText(value, w / 2f, y + 76f, numPaint)
            c.drawText(label, w / 2f, y + 120f, lblPaint)
            y += 170f
        }

        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val out = File(dir, "noor_impact_${System.currentTimeMillis()}.png")
        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, "Share NOOR Impact Card"))
    }
}
