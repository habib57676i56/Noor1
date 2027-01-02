package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.weather.LiveWeatherRepository
import com.example.data.weather.LiveWeatherSnapshot
import com.example.domain.astronomy.LunarPhaseSnapshot
import com.example.domain.model.AppLanguage
import com.example.ui.i18n.L10n
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalNoorColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Interactive Liquid Glass bottom sheet displaying real live Open-Meteo weather metrics
 * (feels-like, humidity, wind, cloud cover, and next 6 hours) alongside the live Hijri lunar phase.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveWeatherAndMoonSheet(
    snapshot: LiveWeatherSnapshot,
    lunarPhase: LunarPhaseSnapshot,
    hijriDay: Int,
    hijriMonthLabel: String,
    latitude: Double,
    longitude: Double,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val noorColors = LocalNoorColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isRefreshing by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (noorColors.isDark) Color(0xFF0A1B1E) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("live_weather_details_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(GoldBright.copy(alpha = 0.28f), noorColors.emeraldAccent.copy(alpha = 0.14f))
                                )
                            )
                            .border(1.dp, GoldBright.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = snapshot.condition.icon(),
                            contentDescription = snapshot.condition.label(lang),
                            tint = GoldBright,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            snapshot.temperatureC?.roundToInt()?.let { temp ->
                                Text(
                                    text = "$temp°",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = snapshot.condition.label(lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                        }
                        Text(
                            text = L10n.pick(lang, "بيانات الطقس المباشرة للسماء الحية", "Live Weather Synced with Sky"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (!isRefreshing) {
                            isRefreshing = true
                            scope.launch {
                                try {
                                    LiveWeatherRepository.refreshIfNeeded(context, latitude, longitude, force = true)
                                } finally {
                                    isRefreshing = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = noorColors.goldAccent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = L10n.pick(lang, "تحديث الطقس", "Refresh Weather"),
                            tint = noorColors.goldAccent
                        )
                    }
                }
            }

            // Real metrics grid (only showing metrics actually received from Open-Meteo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                snapshot.apparentTemperatureC?.roundToInt()?.let { feels ->
                    WeatherMetricTile(
                        icon = Icons.Rounded.DeviceThermostat,
                        label = L10n.pick(lang, "المحسوسة", "Feels Like"),
                        value = "$feels°",
                        modifier = Modifier.weight(1f)
                    )
                }
                snapshot.humidityPercent?.let { hum ->
                    WeatherMetricTile(
                        icon = Icons.Rounded.WaterDrop,
                        label = L10n.pick(lang, "الرطوبة", "Humidity"),
                        value = "$hum%",
                        modifier = Modifier.weight(1f)
                    )
                }
                snapshot.windSpeedKmh?.roundToInt()?.let { wind ->
                    WeatherMetricTile(
                        icon = Icons.Rounded.Air,
                        label = L10n.pick(lang, "الرياح", "Wind"),
                        value = L10n.pick(lang, "$wind كم/س", "$wind km/h"),
                        modifier = Modifier.weight(1f)
                    )
                }
                WeatherMetricTile(
                    icon = Icons.Rounded.Cloud,
                    label = L10n.pick(lang, "الغيوم", "Clouds"),
                    value = "${snapshot.visualCloudCoverPercent}%",
                    modifier = Modifier.weight(1f)
                )
            }

            // Real next 6-hour forecast strip
            if (snapshot.hourlyForecast.isNotEmpty()) {
                Text(
                    text = L10n.pick(lang, "توقعات الساعات القادمة", "Next Hours Forecast"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.hourlyForecast.forEach { slot ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(noorColors.glassSurface)
                                .border(0.9.dp, noorColors.glassBorderBottom, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = slot.hourLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = slot.condition.icon(),
                                contentDescription = slot.condition.label(lang),
                                tint = GoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${slot.temperatureC.roundToInt()}°",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = noorColors.glassBorderBottom.copy(alpha = 0.4f))

            // Hijri Lunar Phase Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF102247).copy(alpha = 0.85f), Color(0xFF0A2E38).copy(alpha = 0.72f))
                        )
                    )
                    .border(1.dp, Color(0xFF9EC2FF).copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NightsStay,
                    contentDescription = null,
                    tint = Color(0xFFFFF0C2),
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "طور القمر اليوم: ${lunarPhase.phaseNameAr}",
                            "Moon Phase: ${lunarPhase.phaseNameEn}"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    val whiteDaySuffix = if (hijriDay in 13..15) {
                        L10n.pick(lang, " · من الأيام البيض 🌕", " · White Day 🌕")
                    } else ""
                    Text(
                        text = L10n.pick(
                            lang,
                            "$hijriDay $hijriMonthLabel · إضاءة ${lunarPhase.illuminationPercent.roundToInt()}% · منزلة ${lunarPhase.lunarMansionAr}$whiteDaySuffix",
                            "$hijriDay $hijriMonthLabel · ${lunarPhase.illuminationPercent.roundToInt()}% lit · ${lunarPhase.lunarMansionEn}$whiteDaySuffix"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD6E6FF),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(noorColors.glassSurface)
            .border(0.9.dp, noorColors.glassBorderBottom, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = noorColors.goldAccent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
