package com.example.ui.screens.ecosystem

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.astronomy.SkyAirportHub
import com.example.domain.astronomy.SkyFlightQiblaEngine
import com.example.domain.model.AppLanguage
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess
import kotlinx.coroutines.delay
import kotlin.math.abs

private enum class SkyQiblaMode { FLIGHT, STARS }

@Composable
fun SkyFlightQiblaScreen(
    latitude: Double,
    longitude: Double,
    cityLabel: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val noorColors = LocalNoorColors.current

    var mode by remember { mutableStateOf(SkyQiblaMode.FLIGHT) }
    var departure by remember { mutableStateOf(SkyFlightQiblaEngine.airportHubs.first { it.code == "IST" }) }
    var destination by remember { mutableStateOf(SkyFlightQiblaEngine.airportHubs.first { it.code == "JFK" }) }
    var flightProgress by remember { mutableFloatStateOf(0.32f) }
    var autoFly by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    LaunchedEffect(autoFly) {
        while (autoFly) {
            delay(75L)
            flightProgress += 0.008f
            if (flightProgress >= 1f) {
                flightProgress = 1f
                autoFly = false
            }
        }
    }

    val flightSnapshot = remember(departure, destination, flightProgress, nowMillis) {
        SkyFlightQiblaEngine.computeFlightQibla(
            departure = departure,
            destination = destination,
            progress = flightProgress,
            departureEpochMillis = nowMillis
        )
    }

    val (qiblaBearingHere, starGuides) = remember(nowMillis, latitude, longitude) {
        SkyFlightQiblaEngine.computeBestCelestialQiblaGuides(nowMillis, latitude, longitude)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sky_flight_qibla_screen"),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NoorScreenHeader(
                title = L10n.pick(lang, "قبلة الطائرة والنجوم", "Sky & Flight Qibla"),
                subtitle = L10n.pick(
                    lang,
                    "مسار الطائرة الجيوديسي الحقيقي على 35,000 قدم + الاستدلال بالنجوم بلا بوصلة",
                    "In-flight Great-Circle Seat Qibla + Compass-free Star Navigation"
                ),
                onBack = onBack
            )
        }

        // Mode switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SkyModeTab(
                    label = L10n.pick(lang, "في الطائرة ✈", "In-Flight ✈"),
                    selected = mode == SkyQiblaMode.FLIGHT,
                    testTag = "sky_mode_flight_tab",
                    modifier = Modifier.weight(1f),
                    onClick = { mode = SkyQiblaMode.FLIGHT }
                )
                SkyModeTab(
                    label = L10n.pick(lang, "النجوم والسماء ★", "Stars & Sky ★"),
                    selected = mode == SkyQiblaMode.STARS,
                    testTag = "sky_mode_stars_tab",
                    modifier = Modifier.weight(1f),
                    onClick = { mode = SkyQiblaMode.STARS }
                )
            }
        }

        if (mode == SkyQiblaMode.FLIGHT) {
            item {
                LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp), goldBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AirportPickerChip(
                            label = L10n.pick(lang, "الإقلاع", "From"),
                            selected = departure,
                            lang = lang,
                            icon = Icons.Rounded.FlightTakeoff,
                            modifier = Modifier.weight(1f),
                            onSelect = { departure = it; flightProgress = 0.1f }
                        )
                        IconButton(
                            onClick = {
                                val tmp = departure
                                departure = destination
                                destination = tmp
                                flightProgress = 0.15f
                            },
                            modifier = Modifier.testTag("sky_swap_airports_btn")
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap airports", tint = noorColors.goldAccent)
                        }
                        AirportPickerChip(
                            label = L10n.pick(lang, "الهبوط", "To"),
                            selected = destination,
                            lang = lang,
                            icon = Icons.Rounded.FlightLand,
                            modifier = Modifier.weight(1f),
                            onSelect = { destination = it; flightProgress = 0.1f }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        AirplaneCabinQiblaCanvas(relativeAngleToNoseDeg = flightSnapshot.relativeAngleToNoseDeg)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Plain Arabic/English seat recommendation
                    Surface(
                        color = EmeraldPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = L10n.pick(lang, flightSnapshot.seatHintAr, flightSnapshot.seatHintEn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SemanticSuccess
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = L10n.pick(lang, flightSnapshot.guidanceAr, flightSnapshot.guidanceEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Flight progress scrubber + auto-fly button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (flightProgress >= 0.99f) flightProgress = 0f
                                autoFly = !autoFly
                            },
                            modifier = Modifier.testTag("sky_autofly_btn")
                        ) {
                            Icon(
                                imageVector = if (autoFly) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L10n.pick(lang, if (autoFly) "إيقاف" else "تحليق", if (autoFly) "Pause" else "Fly"))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Slider(
                            value = flightProgress,
                            onValueChange = {
                                autoFly = false
                                flightProgress = it
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sky_flight_progress_slider")
                        )
                        Text(
                            text = "${(flightProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Telemetry grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlightMetricTile(
                            label = L10n.pick(lang, "البُعد عن الكعبة", "To Kaaba"),
                            value = "${flightSnapshot.distanceToKaabaKm.toInt()} كم",
                            modifier = Modifier.weight(1f)
                        )
                        FlightMetricTile(
                            label = L10n.pick(lang, "المسافة المتبقية", "Remaining"),
                            value = "${flightSnapshot.remainingFlightKm.toInt()} كم",
                            modifier = Modifier.weight(1f)
                        )
                        FlightMetricTile(
                            label = L10n.pick(lang, "مدة الرحلة", "Est. Time"),
                            value = SkyFlightQiblaEngine.formatDurationHours(flightSnapshot.estimatedFlightHours, isAr),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🧭 ${L10n.pick(lang, "اتجاه الطائرة", "Heading")}: ${flightSnapshot.flightHeadingDeg.toInt()}° · " +
                            "${L10n.pick(lang, "سمت الكعبة", "Kaaba")}: ${flightSnapshot.kaabaBearingFromPlaneDeg.toInt()}° · " +
                            "${L10n.pick(lang, "ارتفاع الشمس", "Sun Alt")}: ${flightSnapshot.sunAltitudeDeg.toInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = L10n.pick(lang, flightSnapshot.solarTrendAr, flightSnapshot.solarTrendEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.goldAccent
                    )
                }
            }
        } else {
            item {
                LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp), goldBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = noorColors.goldAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, "القبة النجمية للقبلة فوق $cityLabel الآن", "Live Star-Qibla Dome above $cityLabel"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${L10n.pick(lang, "سمت الكعبة", "Kaaba Bearing")}: ${qiblaBearingHere.toInt()}° · ${SkyFlightQiblaEngine.formatUtcClock(nowMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        StarQiblaDomeCanvas(qiblaBearingDeg = qiblaBearingHere, guides = starGuides)
                    }

                    val best = starGuides.firstOrNull()
                    if (best != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = GoldPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (best.isSun) Icons.Rounded.WbSunny else Icons.Rounded.Explore,
                                        contentDescription = null,
                                        tint = noorColors.goldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = L10n.pick(lang, "أقرب دلالة سماوية للقبلة الآن", "Closest Celestial Qibla Guide Now"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.goldAccent
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = L10n.pick(lang, best.instructionAr, best.instructionEn),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (starGuides.isEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "لا توجد نجوم ملاحية مرتفعة فوق الأفق حالياً في هذا التوقيت.",
                                "No primary navigation stars are currently above your horizon."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(starGuides.take(8), key = { it.labelEn }) { guide ->
                    LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, guide.labelAr, guide.labelEn),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = L10n.pick(lang, guide.instructionAr, guide.instructionEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${abs(guide.offsetFromQiblaDeg).toInt()}°",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (abs(guide.offsetFromQiblaDeg) <= 15) SemanticSuccess else noorColors.goldAccent
                                )
                                Text(
                                    text = "${L10n.pick(lang, "ارتفاع", "Alt")} ${guide.altitudeDeg.toInt()}°",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkyModeTab(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) EmeraldPrimary else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AirportPickerChip(
    label: String,
    selected: SkyAirportHub,
    lang: AppLanguage,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onSelect: (SkyAirportHub) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "${selected.code} · ${L10n.pick(lang, selected.nameAr, selected.nameEn)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SkyFlightQiblaEngine.airportHubs.forEach { hub ->
                DropdownMenuItem(
                    text = { Text("${hub.code} — ${L10n.pick(lang, hub.nameAr, hub.nameEn)}") },
                    onClick = {
                        expanded = false
                        onSelect(hub)
                    }
                )
            }
        }
    }
}

@Composable
private fun FlightMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
