package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.ui.i18n.L10n
import com.example.ui.theme.LocalNoorColors

/**
 * Master toggle panel allowing the user to enable/disable every single Living Sky,
 * Weather FX, Islamic Occasion, Qibla celestial marker, Ambient Sound, and Bedside mode feature.
 */
@Composable
fun LivingSkyControlsCard(
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val nc = LocalNoorColors.current

    LaunchedEffect(context) {
        NoorSkyHarmonyStore.ensureLoaded(context)
    }

    val skyTintOn by NoorSkyHarmonyStore.enabled.collectAsState()
    val cardSkyOn by NoorSkyHarmonyStore.cardGradientEnabled.collectAsState()
    val moonOn by NoorSkyHarmonyStore.moonEnabled.collectAsState()
    val scrubberOn by NoorSkyHarmonyStore.timeScrubberEnabled.collectAsState()
    val weatherFxOn by NoorSkyHarmonyStore.weatherGlassFxEnabled.collectAsState()
    val occasionFxOn by NoorSkyHarmonyStore.islamicOccasionFxEnabled.collectAsState()
    val horizonQiblaOn by NoorSkyHarmonyStore.horizonQiblaEnabled.collectAsState()
    val adhanPulseOn by NoorSkyHarmonyStore.adhanPulseEnabled.collectAsState()
    val weatherDuaOn by NoorSkyHarmonyStore.weatherDuaCardEnabled.collectAsState()
    val ambientOn by NoorSkyHarmonyStore.ambientSoundEnabled.collectAsState()
    val ambientVol by NoorSkyHarmonyStore.ambientSoundVolume.collectAsState()
    val qiblaCelestialOn by NoorSkyHarmonyStore.qiblaCelestialEnabled.collectAsState()
    val bedsideOn by NoorSkyHarmonyStore.bedsideModeEnabled.collectAsState()

    val cardShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("living_sky_controls_card")
            .clip(cardShape)
            .background(nc.glassSurface)
            .border(1.dp, nc.goldAccent.copy(alpha = 0.25f), cardShape)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(nc.goldAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = nc.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "ميزات السماء والأجواء الحية", "Living Sky & Atmosphere Controls"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = L10n.pick(lang, "شغّل أو أطفئ كل ميزة بشكل مستقل", "Toggle every effect individually"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = { NoorSkyHarmonyStore.setAllEnhancements(context, true) },
                    modifier = Modifier.testTag("living_sky_enable_all")
                ) {
                    Text(L10n.pick(lang, "تفعيل الكل", "Enable All"), color = nc.emeraldAccent, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { NoorSkyHarmonyStore.setAllEnhancements(context, false) },
                    modifier = Modifier.testTag("living_sky_disable_all")
                ) {
                    Text(L10n.pick(lang, "إطفاء الكل", "Disable All"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SkyControlRow(
                icon = Icons.Rounded.Palette,
                title = L10n.pick(lang, "تناغم ألوان التطبيق مع السماء", "Sky-Synced App Atmosphere"),
                subtitle = L10n.pick(lang, "تلوين زجاج التطبيق بهدوء مع وقت الصلاة", "Subtle tint synced with active prayer sky"),
                checked = skyTintOn,
                tag = "toggle_sky_harmony_app",
                onToggle = { NoorSkyHarmonyStore.setEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.Public,
                title = L10n.pick(lang, "سماء البطاقة الحية والمدار", "Living Orbital Sky Shader"),
                subtitle = L10n.pick(lang, "شمس وقمر وسحب حقيقية على بطاقة المواقيت", "Continuous solar arc, clouds & water mirror"),
                checked = cardSkyOn,
                tag = "toggle_sky_card_shader",
                onToggle = { NoorSkyHarmonyStore.setCardGradientEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.Bedtime,
                title = L10n.pick(lang, "القمر الحي وأطواره", "Live Moon Phase"),
                subtitle = L10n.pick(lang, "عرض شكل القمر الحقيقي في سماء البطاقة", "Accurate astronomical lunar illumination"),
                checked = moonOn,
                tag = "toggle_sky_live_moon",
                onToggle = { NoorSkyHarmonyStore.setMoonEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.SwapHoriz,
                title = L10n.pick(lang, "شريط الزمن التفاعلي بالسحب", "Interactive Sky Time Scrubber"),
                subtitle = L10n.pick(lang, "اسحب أفقياً فوق البطاقة لتجربة اليوم كاملاً", "Drag across the hero card to scrub 24 hours"),
                checked = scrubberOn,
                tag = "toggle_sky_time_scrubber",
                onToggle = { NoorSkyHarmonyStore.setTimeScrubberEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.Thunderstorm,
                title = L10n.pick(lang, "طقس واقعي على زجاج البطاقة", "Real-Weather Glass FX"),
                subtitle = L10n.pick(lang, "مطر، دوائر ماء، ضباب، برق، ثلج وغبار رياح", "Live rain streaks, ripples, fog, storm & snow"),
                checked = weatherFxOn,
                tag = "toggle_sky_weather_fx",
                onToggle = { NoorSkyHarmonyStore.setWeatherGlassFxEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.Mosque,
                title = L10n.pick(lang, "أجواء المناسبات الإسلامية", "Islamic Occasion Ambiance"),
                subtitle = L10n.pick(lang, "فوانيس رمضان والعيد، هالة الجمعة والأيام البيض", "Ramadan lanterns, Friday halo & White Days"),
                checked = occasionFxOn,
                tag = "toggle_sky_occasion_fx",
                onToggle = { NoorSkyHarmonyStore.setIslamicOccasionFxEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.Explore,
                title = L10n.pick(lang, "مؤشر القبلة على أفق البطاقة", "Horizon Qibla Beacon"),
                subtitle = L10n.pick(lang, "علامة الكعبة الذهبية على خط أفق البطاقة", "Glowing Kaaba marker mapped along the horizon"),
                checked = horizonQiblaOn,
                tag = "toggle_sky_horizon_qibla",
                onToggle = { NoorSkyHarmonyStore.setHorizonQiblaEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.NotificationsActive,
                title = L10n.pick(lang, "نبضة اقتراب الأذان", "Adhan Countdown Golden Aura"),
                subtitle = L10n.pick(lang, "توهج ذهبي هادئ للمئذنة آخر 5 دقائق قبل الأذان", "Gentle minaret glow 5 minutes before prayer"),
                checked = adhanPulseOn,
                tag = "toggle_sky_adhan_pulse",
                onToggle = { NoorSkyHarmonyStore.setAdhanPulseEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.VolunteerActivism,
                title = L10n.pick(lang, "بطاقة دعاء الطقس الذكية", "Weather-to-Dua Smart Card"),
                subtitle = L10n.pick(lang, "عرض دعاء المطر/الرعد/الريح/الغروب تلقائياً", "Auto-surfaces prophetic supplications for live weather"),
                checked = weatherDuaOn,
                tag = "toggle_sky_weather_dua",
                onToggle = { NoorSkyHarmonyStore.setWeatherDuaCardEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.Explore,
                title = L10n.pick(lang, "الشمس والقمر في بوصلة القبلة", "Sun & Moon on Qibla Compass"),
                subtitle = L10n.pick(lang, "مواقع الأجرام الحقيقية للتأكد من اتجاه الكعبة", "Real sky bearings next to the Kaaba pointer"),
                checked = qiblaCelestialOn,
                tag = "toggle_sky_qibla_celestial",
                onToggle = { NoorSkyHarmonyStore.setQiblaCelestialEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.Bedtime,
                title = L10n.pick(lang, "زر وضع السكون الليلي", "Bedside Night Clock Mode"),
                subtitle = L10n.pick(lang, "شاشة سوداء مريحة مع عداد الفجر بجانب السرير", "OLED-black dim clock showing time until Fajr"),
                checked = bedsideOn,
                tag = "toggle_sky_bedside_mode",
                onToggle = { NoorSkyHarmonyStore.setBedsideModeEnabled(context, it) }
            )
            SkyControlRow(
                icon = Icons.Rounded.GraphicEq,
                title = L10n.pick(lang, "أصوات الطبيعة الهادئة (بدون إنترنت)", "Ambient Nature Soundscape"),
                subtitle = L10n.pick(lang, "مطر، طيور الفجر، نسيم، ليل — تتوقف وقت الأذان", "Offline rain, dawn birds, breeze & calm night"),
                checked = ambientOn,
                tag = "toggle_sky_ambient_sound",
                onToggle = { NoorSkyHarmonyStore.setAmbientSoundEnabled(context, it) }
            )

            AnimatedVisibility(visible = ambientOn) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 42.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(lang, "المستوى", "Volume"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Slider(
                        value = ambientVol,
                        onValueChange = { NoorSkyHarmonyStore.setAmbientSoundVolume(context, it) },
                        valueRange = 0.05f..0.85f,
                        colors = SliderDefaults.colors(
                            thumbColor = nc.goldAccent,
                            activeTrackColor = nc.goldAccent,
                            inactiveTrackColor = nc.goldAccent.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SkyControlRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    val nc = LocalNoorColors.current
    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) nc.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = nc.emeraldGlow
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
