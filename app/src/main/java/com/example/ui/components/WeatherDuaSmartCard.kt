package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.weather.LiveWeatherSnapshot
import com.example.data.weather.WeatherSkyCondition
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerName
import com.example.ui.i18n.L10n
import com.example.ui.theme.LocalNoorColors
import java.util.Locale

private enum class WeatherDuaMoment(
    val titleAr: String,
    val titleEn: String,
    val duaAr: String,
    val translationEn: String,
    val sourceAr: String,
    val sourceEn: String,
    val accent: Color,
    val icon: ImageVector
) {
    RAIN(
        titleAr = "دعاء نزول المطر",
        titleEn = "Dua for Rain",
        duaAr = "اللَّهُمَّ صَيِّباً نَافِعاً",
        translationEn = "O Allah, make it a beneficial downpour.",
        sourceAr = "صحيح البخاري",
        sourceEn = "Sahih al-Bukhari",
        accent = Color(0xFF38BDF8),
        icon = Icons.Rounded.WaterDrop
    ),
    STORM(
        titleAr = "دعاء الرعد",
        titleEn = "Dua for Thunder",
        duaAr = "سُبْحَانَ الَّذِي يُسَبِّحُ الرَّعْدُ بِحَمْدِهِ وَالْمَلَائِكَةُ مِنْ خِيفَتِهِ",
        translationEn = "Glory be to Him Whom thunder glorifies with His praise, and the angels in awe of Him.",
        sourceAr = "موطأ مالك",
        sourceEn = "Muwatta Malik",
        accent = Color(0xFFA78BFA),
        icon = Icons.Rounded.Thunderstorm
    ),
    WIND(
        titleAr = "دعاء هبوب الريح",
        titleEn = "Dua for Strong Wind",
        duaAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَهَا، وَخَيْرَ مَا فِيهَا، وَخَيْرَ مَا أُرْسِلَتْ بِهِ، وَأَعُوذُ بِكَ مِنْ شَرِّهَا",
        translationEn = "O Allah, I ask You for its good and the good it brings, and seek refuge from its evil.",
        sourceAr = "صحيح مسلم",
        sourceEn = "Sahih Muslim",
        accent = Color(0xFFF59E0B),
        icon = Icons.Rounded.Air
    ),
    MAGHRIB(
        titleAr = "دعاء الغروب وإقبال الليل",
        titleEn = "Dua at Sunset",
        duaAr = "اللَّهُمَّ إِنَّ هَذَا إِقْبَالُ لَيْلِكَ وَإِدْبَارُ نَهَارِكَ وَأَصْوَاتُ دُعَاتِكَ، فَاغْفِرْ لِي",
        translationEn = "O Allah, this is the coming of Your night and departing of Your day; forgive me.",
        sourceAr = "سنن أبي داود",
        sourceEn = "Sunan Abi Dawud",
        accent = Color(0xFFFB7185),
        icon = Icons.Rounded.WbTwilight
    ),
    SUNRISE(
        titleAr = "دعاء الصباح والشروق",
        titleEn = "Dua at Sunrise",
        duaAr = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",
        translationEn = "O Allah, by You we enter the morning and evening, by You we live and die, and to You is the return.",
        sourceAr = "سنن الترمذي",
        sourceEn = "Jami' at-Tirmidhi",
        accent = Color(0xFFFBBF24),
        icon = Icons.Rounded.WbSunny
    )
}

/**
 * Smart Weather-to-Dua glass card that automatically surfaces the authentic prophetic supplication
 * matching live Open-Meteo weather conditions or sunrise/sunset sky moments.
 */
@Composable
fun WeatherDuaSmartCard(
    weather: LiveWeatherSnapshot,
    nextPrayer: PrayerName,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val nc = LocalNoorColors.current

    val autoMoment = remember(weather.condition, weather.windSpeedKmh, nextPrayer) {
        when {
            weather.condition == WeatherSkyCondition.STORM -> WeatherDuaMoment.STORM
            weather.condition == WeatherSkyCondition.RAIN ||
                weather.condition == WeatherSkyCondition.DRIZZLE ||
                weather.condition == WeatherSkyCondition.SNOW -> WeatherDuaMoment.RAIN
            (weather.windSpeedKmh ?: 0.0) >= 20.0 -> WeatherDuaMoment.WIND
            nextPrayer == PrayerName.MAGHRIB -> WeatherDuaMoment.MAGHRIB
            nextPrayer == PrayerName.SUNRISE || nextPrayer == PrayerName.DHUHR -> WeatherDuaMoment.SUNRISE
            else -> WeatherDuaMoment.SUNRISE
        }
    }

    val isSpecialLive = weather.condition == WeatherSkyCondition.STORM ||
        weather.condition == WeatherSkyCondition.RAIN ||
        weather.condition == WeatherSkyCondition.DRIZZLE ||
        (weather.windSpeedKmh ?: 0.0) >= 20.0 ||
        nextPrayer == PrayerName.MAGHRIB ||
        nextPrayer == PrayerName.SUNRISE

    var selectedOverride by remember { mutableStateOf<WeatherDuaMoment?>(null) }
    var expanded by remember(isSpecialLive) { mutableStateOf(isSpecialLive) }
    var isSpeaking by remember { mutableStateOf(false) }

    val active = selectedOverride ?: autoMoment

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching { tts?.language = Locale("ar") }
            }
        }
        tts = instance
        onDispose {
            runCatching {
                instance.stop()
                instance.shutdown()
            }
        }
    }

    val cardShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("weather_dua_smart_card")
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        active.accent.copy(alpha = if (nc.isDark) 0.16f else 0.12f),
                        nc.glassSurface.copy(alpha = if (nc.isDark) 0.86f else 0.94f)
                    )
                )
            )
            .border(1.dp, active.accent.copy(alpha = 0.34f), cardShape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(active.accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = active.icon,
                        contentDescription = null,
                        tint = active.accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(lang, active.titleAr, active.titleEn),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isSpecialLive && selectedOverride == null) {
                            L10n.pick(lang, "مناسب للجو الآن • ${weather.condition.label(lang)}", "Matched to live sky • ${weather.condition.label(lang)}")
                        } else {
                            L10n.pick(lang, "أدعية الأجواء والأوقات", "Weather & Sky Supplications")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = L10n.pick(lang, "توسيع الدعاء", "Expand supplication"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = active.duaAr,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (lang != AppLanguage.ARABIC) {
                        Text(
                            text = active.translationEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = L10n.pick(lang, active.sourceAr, active.sourceEn),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = active.accent
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(onClick = {
                                if (isSpeaking) {
                                    runCatching { tts?.stop() }
                                    isSpeaking = false
                                } else {
                                    runCatching {
                                        tts?.language = Locale("ar")
                                        tts?.speak(active.duaAr, TextToSpeech.QUEUE_FLUSH, null, "weather_dua")
                                        isSpeaking = true
                                    }
                                }
                            }) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                    contentDescription = L10n.pick(lang, "استماع", "Listen"),
                                    tint = active.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = {
                                copyWeatherDua(context, active, lang)
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = L10n.pick(lang, "نسخ", "Copy"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = {
                                shareWeatherDua(context, active)
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = L10n.pick(lang, "مشاركة", "Share"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeatherDuaMoment.entries.forEach { moment ->
                            val isSel = moment == active
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSel) moment.accent.copy(alpha = 0.24f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSel) moment.accent.copy(alpha = 0.65f) else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedOverride = moment }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = L10n.pick(lang, moment.titleAr.removePrefix("دعاء "), moment.titleEn.removePrefix("Dua for ").removePrefix("Dua at ")),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSel) moment.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyWeatherDua(context: Context, moment: WeatherDuaMoment, lang: AppLanguage) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(moment.titleAr, "${moment.duaAr}\n(${moment.sourceAr})"))
        Toast.makeText(
            context,
            L10n.pick(lang, "تم نسخ الدعاء", "Supplication copied"),
            Toast.LENGTH_SHORT
        ).show()
    }
}

private fun shareWeatherDua(context: Context, moment: WeatherDuaMoment) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${moment.titleAr}\n\n${moment.duaAr}\n\n(${moment.sourceAr})")
        }
        context.startActivity(Intent.createChooser(intent, moment.titleAr))
    }
}
