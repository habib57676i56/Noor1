package com.example.ui.components

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.AppLanguage
import com.example.domain.model.NextPrayerInfo
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalIs24HourFormat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.sin

/**
 * OLED-pure-black calm bedside night clock showing the live time, Hijri date,
 * exact countdown until the next prayer/Fajr, gentle slowly drifting stars,
 * brightness dimmer control, and quick ambient sound toggle.
 */
@Composable
fun BedsideNightClockDialog(
    nextInfo: NextPrayerInfo,
    timezoneId: String,
    hijriLabel: String,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val is24Hour = LocalIs24HourFormat.current
    val ambientOn by NoorSkyHarmonyStore.ambientSoundEnabled.collectAsState()

    var dimmer by remember { mutableFloatStateOf(0.72f) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Keep screen gently awake while bedside clock is open, restoring cleanly on exit
    DisposableEffect(view) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val tz = remember(timezoneId) {
        runCatching { TimeZone.getTimeZone(timezoneId) }.getOrDefault(TimeZone.getDefault())
    }
    val clockFormat = remember(is24Hour, tz) {
        SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm", Locale.US).apply { timeZone = tz }
    }
    val amPmFormat = remember(is24Hour, tz, lang) {
        SimpleDateFormat("a", if (lang == AppLanguage.ARABIC) Locale("ar") else Locale.US).apply { timeZone = tz }
    }
    val timeText = clockFormat.format(Date(nowMillis))
    val amPmText = if (is24Hour) "" else amPmFormat.format(Date(nowMillis))

    val remaining = (nextInfo.nextPrayerMillis - nowMillis).coerceAtLeast(0L)
    val remH = (remaining / 3_600_000L).toInt()
    val remM = ((remaining / 60_000L) % 60L).toInt()
    val remS = ((remaining / 1000L) % 60L).toInt()
    val countdownText = String.format(Locale.US, "%02d:%02d:%02d", remH, remM, remS)

    val drift = rememberInfiniteTransition(label = "bedside_stars").animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f,
        animationSpec = infiniteRepeatable(tween(60000, easing = LinearEasing), RepeatMode.Restart),
        label = "bedside_drift"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("bedside_night_clock_dialog")
        ) {
            // Ultra-dim slow drifting starfield
            Canvas(modifier = Modifier.fillMaxSize().alpha(dimmer * 0.65f)) {
                val w = size.width
                val h = size.height
                for (i in 0 until 28) {
                    val sx = ((i * 63.1f + 11.7f) % 100f) / 100f * w
                    val sy = ((i * 41.9f + 7.3f) % 100f) / 100f * h
                    val twinkle = 0.25f + 0.55f * ((sin((drift.value * 0.4f + i * 1.9f).toDouble()).toFloat() + 1f) * 0.5f)
                    drawCircle(
                        color = Color(0xFFB9D4F2).copy(alpha = twinkle * 0.5f),
                        radius = (0.8f + (i % 3) * 0.55f).dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }

            // Top bar controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 28.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = Color(0xFFE7C87D).copy(alpha = dimmer * 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(lang, "وضع السكون الليلي", "Bedside Night Mode"),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFC8D0D8).copy(alpha = dimmer * 0.72f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { NoorSkyHarmonyStore.setAmbientSoundEnabled(context, !ambientOn) },
                        modifier = Modifier.testTag("bedside_ambient_toggle")
                    ) {
                        Icon(
                            imageVector = if (ambientOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = L10n.pick(lang, "صوت الطبيعة", "Ambient Sound"),
                            tint = if (ambientOn) Color(0xFFE7C87D).copy(alpha = dimmer) else Color(0xFF7B8794)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.08f), CircleShape)
                            .testTag("bedside_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = L10n.pick(lang, "إغلاق", "Close"),
                            tint = Color(0xFFE2E8F0)
                        )
                    }
                }
            }

            // Center OLED time & next prayer countdown
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .alpha(dimmer),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        fontSize = 84.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-2).sp,
                        color = Color(0xFFE7C87D)
                    )
                    if (amPmText.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = amPmText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFFE7C87D).copy(alpha = 0.65f),
                            modifier = Modifier.padding(bottom = 18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = hijriLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF9FB0C4)
                )
                Spacer(Modifier.height(28.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "المتبقي حتى ${L10n.prayerName(nextInfo.nextPrayer, lang)}",
                        "Time until ${L10n.prayerName(nextInfo.nextPrayer, lang)}"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF8FA3B8)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = countdownText,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp,
                    color = Color(0xFFD6E4F0)
                )
            }

            // Subtle bottom brightness dimmer slider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 34.dp)
                    .align(Alignment.BottomCenter),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.BrightnessLow,
                    contentDescription = null,
                    tint = Color(0xFF8FA3B8).copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Slider(
                    value = dimmer,
                    onValueChange = { dimmer = it },
                    valueRange = 0.22f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFE7C87D).copy(alpha = 0.85f),
                        activeTrackColor = Color(0xFFE7C87D).copy(alpha = 0.55f),
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
