package com.example.ui.admin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.AdminMessageDoc
import com.example.data.cloud.AdminMessagePriority
import com.example.data.cloud.AdminMessageType
import com.example.data.cloud.UserAccountDoc
import com.example.domain.astronomy.CosmicEarthGlobeEngine
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 6371.0 * 2.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

/**
 * #1 — Live Global Adhan Wave Map.
 * Uses CosmicEarthGlobeEngine.evaluateGlobalBeacons() + real continent outlines + solar terminator
 * to visualize where Adhan is sounding right now across the Muslim world.
 */
@Composable
fun AdminLiveAdhanWaveCard(
    users: List<UserAccountDoc>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (isActive) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val beacons = remember(nowMillis) { CosmicEarthGlobeEngine.evaluateGlobalBeacons(nowMillis) }
    val subsolar = remember(nowMillis) { CosmicEarthGlobeEngine.computeSubsolarPoint(nowMillis) }
    val activeAdhanCities = remember(beacons) { beacons.filter { it.isAdhanActiveNow } }

    AdminPanelCard(
        modifier = modifier.testTag("admin_live_adhan_wave_card"),
        accentBorder = AdminPalette.AccentEmerald.copy(alpha = 0.50f)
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
                Icon(Icons.Rounded.NotificationsActive, null, tint = AdminPalette.AccentEmerald)
                Column {
                    Text(
                        text = L10n.pick(lang, "موجة الأذان الحيّة حول العالم", "Live Global Adhan Wave"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "${activeAdhanCities.size} مدن يرفع فيها الأذان الآن · ${beacons.size} مراكز مراقَبة",
                            "${activeAdhanCities.size} cities in Adhan window now · ${beacons.size} monitored hubs"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = if (activeAdhanCities.isNotEmpty()) L10n.pick(lang, "أذان حي", "LIVE") else "24H",
                color = if (activeAdhanCities.isNotEmpty()) AdminPalette.AccentEmerald else AdminPalette.GoldLuxe
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Equirectangular real-world Adhan Wave & Day/Night map
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF061B31), Color(0xFF03101F)))
                )
                .border(0.9.dp, AdminPalette.AccentEmerald.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                fun xOf(lon: Double) = (((lon + 180.0) / 360.0) * w).toFloat()
                fun yOf(lat: Double) = (((90.0 - lat) / 180.0) * h).toFloat()

                // Night cells from real solar subpoint
                for (lat in -70..75 step 15) {
                    for (lon in -175..175 step 15) {
                        if (!CosmicEarthGlobeEngine.isPointInDaylight(lat.toDouble(), lon.toDouble(), subsolar)) {
                            drawRect(
                                color = Color(0x4501050C),
                                topLeft = Offset(xOf(lon - 7.5), yOf(lat + 7.5)),
                                size = androidx.compose.ui.geometry.Size(w / 24f + 1f, h / 12f + 1f)
                            )
                        }
                    }
                }

                // Real continents
                AdminWorldContinents.polygons.forEach { poly ->
                    val path = Path()
                    poly.forEachIndexed { idx, (lat, lon) ->
                        val px = xOf(lon)
                        val py = yOf(lat)
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    drawPath(path, Color(0xFF185D46).copy(alpha = 0.65f))
                    drawPath(path, Color(0xFF6EE7B7).copy(alpha = 0.55f), style = Stroke(width = 1.dp.toPx()))
                }

                // Global Adhan beacons
                beacons.forEach { city ->
                    val ox = xOf(city.lon)
                    val oy = yOf(city.lat)
                    val c = when {
                        city.isAdhanActiveNow -> AdminPalette.AccentEmerald
                        city.id == "makkah" -> AdminPalette.GoldLuxe
                        city.isDaylight -> Color(0xFFFDE68A)
                        else -> Color(0xFF60A5FA)
                    }
                    drawCircle(c.copy(alpha = if (city.isAdhanActiveNow) 0.45f else 0.24f), radius = if (city.isAdhanActiveNow) 11.dp.toPx() else 5.dp.toPx(), center = Offset(ox, oy))
                    drawCircle(c, radius = if (city.isAdhanActiveNow) 4.dp.toPx() else 2.6.dp.toPx(), center = Offset(ox, oy))
                }

                // Real user dots
                users.take(60).forEach { u ->
                    val ox = xOf(u.longitude.coerceIn(-180.0, 180.0))
                    val oy = yOf(u.latitude.coerceIn(-85.0, 85.0))
                    drawCircle(AdminPalette.AccentCyan, radius = 2.dp.toPx(), center = Offset(ox, oy))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(beacons.take(10), key = { it.id }) { city ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (city.isAdhanActiveNow) AdminPalette.AccentEmerald.copy(alpha = 0.20f)
                            else Color.White.copy(alpha = 0.05f)
                        )
                        .border(
                            0.8.dp,
                            if (city.isAdhanActiveNow) AdminPalette.AccentEmerald else AdminPalette.BorderSubtle,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = L10n.pick(lang, city.nameAr, city.nameEn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (city.isAdhanActiveNow) AdminPalette.AccentEmerald else AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, city.currentPhaseLabelAr, city.currentPhaseLabelEn),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
        }
    }
}

/**
 * #2 — Geo-Fence Broadcast Studio.
 * Pick a center hub or user city + radius (10..2000 km), count exact real users inside via Haversine,
 * and dispatch a targeted AdminMessageDoc to every user inside that geographic fence.
 */
@Composable
fun AdminGeoFenceBroadcastCard(
    users: List<UserAccountDoc>,
    canSendMessages: Boolean,
    onSendTargetedMessage: (AdminMessageDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val anchors = remember(users) {
        val base = mutableListOf(
            Triple("makkah", L10n.pick(lang, "مكة المكرمة", "Makkah"), CosmicEarthGlobeEngine.KAABA_LAT to CosmicEarthGlobeEngine.KAABA_LON),
            Triple("riyadh", L10n.pick(lang, "الرياض", "Riyadh"), 24.7136 to 46.6753),
            Triple("cairo", L10n.pick(lang, "القاهرة", "Cairo"), 30.0444 to 31.2357),
            Triple("istanbul", L10n.pick(lang, "إسطنبول", "Istanbul"), 41.0082 to 28.9784)
        )
        users.distinctBy { it.cityName.ifBlank { it.cityNameAr } }.take(6).forEach { u ->
            val key = u.uid.ifBlank { u.cityName }
            if (base.none { it.first.equals(u.cityName, true) }) {
                base += Triple(key, L10n.pick(lang, u.cityNameAr.ifBlank { u.cityName }, u.cityName.ifBlank { u.cityNameAr }), u.latitude to u.longitude)
            }
        }
        base
    }

    var selectedAnchor by remember(anchors) { mutableStateOf(anchors.first()) }
    var radiusKm by remember { mutableFloatStateOf(250f) }
    var titleDraft by remember { mutableStateOf("") }
    var bodyDraft by remember { mutableStateOf("") }
    var sentSummary by remember { mutableStateOf<String?>(null) }

    val centerLat = selectedAnchor.third.first
    val centerLon = selectedAnchor.third.second

    val matchedUsers = remember(users, centerLat, centerLon, radiusKm) {
        users.filter { u ->
            haversineKm(centerLat, centerLon, u.latitude, u.longitude) <= radiusKm.toDouble()
        }
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_geofence_broadcast_card"),
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.50f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Radar, null, tint = AdminPalette.GoldLuxe)
                Column {
                    Text(
                        text = L10n.pick(lang, "السياج الجغرافي للمراسلة", "Geo-Fence Broadcast Studio"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "اختر منطقة ونصف قطر لحصر المستخدمين ومراسلتهم", "Target users strictly inside a geographic radius"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = "${matchedUsers.size} ${L10n.pick(lang, "مستخدم", "USERS")}",
                color = if (matchedUsers.isNotEmpty()) AdminPalette.AccentEmerald else AdminPalette.AccentAmber
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(anchors, key = { it.first }) { anchor ->
                AdminFilterPill(
                    label = anchor.second,
                    selected = selectedAnchor.first == anchor.first,
                    onClick = { selectedAnchor = anchor; sentSummary = null }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Mini radius radar readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = L10n.pick(lang, "نصف القطر الجغرافي", "Fence Radius"),
                style = MaterialTheme.typography.labelMedium,
                color = AdminPalette.TextSecondary
            )
            Text(
                text = "${radiusKm.toInt()} km",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = AdminPalette.GoldLuxe
            )
        }
        Slider(
            value = radiusKm,
            onValueChange = { radiusKm = it; sentSummary = null },
            valueRange = 10f..2000f,
            colors = SliderDefaults.colors(
                thumbColor = AdminPalette.GoldLuxe,
                activeTrackColor = AdminPalette.GoldLuxe
            )
        )

        OutlinedTextField(
            value = titleDraft,
            onValueChange = { titleDraft = it },
            singleLine = true,
            label = { Text(L10n.pick(lang, "عنوان الرسالة للمنطقة", "Regional Message Title")) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = bodyDraft,
            onValueChange = { bodyDraft = it },
            minLines = 2,
            maxLines = 3,
            label = { Text(L10n.pick(lang, "نص الرسالة الجغرافية...", "Regional message body...")) },
            modifier = Modifier.fillMaxWidth()
        )

        sentSummary?.let { msg ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(msg, style = MaterialTheme.typography.labelSmall, color = AdminPalette.AccentEmerald, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                val t = titleDraft.trim().ifBlank {
                    L10n.pick(lang, "رسالة خاصة لمنطقة ${selectedAnchor.second}", "Notice for ${selectedAnchor.second}")
                }
                val b = bodyDraft.trim()
                if (b.isNotBlank() && matchedUsers.isNotEmpty()) {
                    matchedUsers.forEach { target ->
                        onSendTargetedMessage(
                            AdminMessageDoc(
                                targetType = "USER",
                                targetGroup = "GEO_FENCE",
                                targetUserUid = target.uid,
                                targetUserEmail = target.email,
                                titleAr = t,
                                titleEn = t,
                                bodyAr = b,
                                bodyEn = b,
                                messageType = AdminMessageType.SYSTEM.key,
                                priority = AdminMessagePriority.NORMAL.key,
                                active = true
                            )
                        )
                    }
                    sentSummary = L10n.pick(
                        lang,
                        "تم إرسال الرسالة إلى ${matchedUsers.size} مستخدم داخل ${radiusKm.toInt()} كم من ${selectedAnchor.second}.",
                        "Dispatched to ${matchedUsers.size} users within ${radiusKm.toInt()} km of ${selectedAnchor.second}."
                    )
                    titleDraft = ""
                    bodyDraft = ""
                }
            },
            enabled = canSendMessages && matchedUsers.isNotEmpty() && bodyDraft.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AdminPalette.GoldLuxe,
                contentColor = Color.Black
            )
        ) {
            Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = L10n.pick(
                    lang,
                    "إرسال إلى ${matchedUsers.size} مستخدم داخل الدائرة",
                    "Send to ${matchedUsers.size} Users in Fence"
                ),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
