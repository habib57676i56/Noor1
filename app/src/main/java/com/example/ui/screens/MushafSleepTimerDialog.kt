package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import kotlin.math.PI
import kotlin.math.sin

internal fun formatSleepRemaining(sec: Int): String {
    val safe = sec.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "%02d:%02d".format(m, s)
}

/**
 * Serene Sleep Timer Dialog with animated golden nighttime soundwaves.
 * Supports 10 / 15 / 30 / 45 / 60 min with smooth 15-second cosine audio fade-out before pausing.
 */
@Composable
internal fun MushafSleepTimerDialog(
    remainingSeconds: Int?,
    isPlayingAudio: Boolean,
    onSelectMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val waveTransition = rememberInfiniteTransition(label = "sleep_soundwave")
    val phase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sleep_wave_phase"
    )

    val presets = listOf(
        10 to L10n.pick(lang, "10 د", "10m"),
        15 to L10n.pick(lang, "15 د", "15m"),
        30 to L10n.pick(lang, "30 د", "30m"),
        45 to L10n.pick(lang, "45 د", "45m"),
        60 to L10n.pick(lang, "60 د", "60m")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF101C22),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        modifier = Modifier.testTag("mushaf_sleep_timer_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = GoldBright, modifier = Modifier.size(22.dp))
                Text(
                    text = L10n.pick(lang, "مؤقت النوم والتلاوة الهادئة", "Night Sleep Timer"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated Serene Golden Soundwaves Header Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0A141A),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.32f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            val midY = size.height * 0.5f
                            val barCount = 24
                            val step = size.width / (barCount + 1)
                            for (i in 1..barCount) {
                                val norm = i.toFloat() / (barCount + 1)
                                val envelope = sin(norm * PI).toFloat()
                                val anim = if (isPlayingAudio || remainingSeconds != null) {
                                    (0.32f + 0.68f * ((sin((phase + i * 0.55f).toDouble()).toFloat() + 1f) * 0.5f))
                                } else {
                                    0.25f
                                }
                                val halfH = (size.height * 0.44f * envelope * anim).coerceAtLeast(3f)
                                val x = i * step
                                drawLine(
                                    brush = Brush.verticalGradient(
                                        listOf(GoldBright.copy(alpha = 0.9f), EmeraldPrimary.copy(alpha = 0.7f))
                                    ),
                                    start = Offset(x, midY - halfH),
                                    end = Offset(x, midY + halfH),
                                    strokeWidth = 3.2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (remainingSeconds != null) {
                                L10n.pick(
                                    lang,
                                    "سيتلاشى الصوت بهدوء خلال ${formatSleepRemaining(remainingSeconds)}",
                                    "Fading gently off in ${formatSleepRemaining(remainingSeconds)}"
                                )
                            } else {
                                L10n.pick(
                                    lang,
                                    "ينخفض الصوت تدريجيًا خلال آخر 15 ثانية قبل الإيقاف",
                                    "Volume fades gently over the last 15 seconds"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (remainingSeconds != null) GoldBright else Color(0xFFBAC8CE)
                        )
                    }
                }

                // Duration Preset Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (mins, label) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectMinutes(mins)
                                    onDismiss()
                                }
                                .testTag("sleep_timer_preset_$mins")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                if (remainingSeconds != null) {
                    TextButton(
                        onClick = {
                            onSelectMinutes(null)
                            onDismiss()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sleep_timer_cancel_btn")
                    ) {
                        Text(
                            text = L10n.pick(lang, "إلغاء مؤقت النوم", "Cancel Sleep Timer"),
                            color = Color(0xFFFF9B9B),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(L10n.pick(lang, "إغلاق", "Close"), color = GoldBright)
            }
        }
    )
}

@Composable
internal fun MushafSleepTimerActiveChip(
    remainingSeconds: Int,
    onOpenDialog: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xE00C1A22),
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.65f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .clickable(onClick = onOpenDialog)
            .testTag("mushaf_sleep_timer_active_chip")
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
            Text(
                text = formatSleepRemaining(remainingSeconds),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = GoldBright
            )
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("mushaf_sleep_timer_chip_cancel")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFFD5E0E4), modifier = Modifier.size(16.dp))
            }
        }
    }
}
