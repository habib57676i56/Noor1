package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppLanguage
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import kotlinx.coroutines.delay

enum class SerenityBreathPhase(
    val durationMs: Int,
    val labelAr: String,
    val labelEn: String
) {
    INHALE(4000, "شهيق هادئ · سبحان الله", "Breathe In · SubhanAllah"),
    HOLD(2000, "سكون وتدبّر · والحمد لله", "Hold Gently · Alhamdulillah"),
    EXHALE(4000, "زفير مطمئن · الله أكبر", "Breathe Out · Allahu Akbar")
}

/**
 * Interactive Guided Serenity Breathing + Dhikr Meditation Dialog for [TasbihScreen].
 * Increments the active Tasbih counter after each completed exhale cycle.
 */
@Composable
fun SerenityBreathingDhikrDialog(
    dhikrTextAr: String,
    onCycleCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    var isRunning by remember { mutableStateOf(true) }
    var phase by remember { mutableStateOf(SerenityBreathPhase.INHALE) }
    var completedCycles by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        while (true) {
            phase = SerenityBreathPhase.INHALE
            delay(SerenityBreathPhase.INHALE.durationMs.toLong())
            phase = SerenityBreathPhase.HOLD
            delay(SerenityBreathPhase.HOLD.durationMs.toLong())
            phase = SerenityBreathPhase.EXHALE
            delay(SerenityBreathPhase.EXHALE.durationMs.toLong())
            completedCycles += 1
            onCycleCompleted()
        }
    }

    val targetScale = when (phase) {
        SerenityBreathPhase.INHALE -> 1.0f
        SerenityBreathPhase.HOLD -> 1.0f
        SerenityBreathPhase.EXHALE -> 0.56f
    }
    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(
            durationMillis = phase.durationMs.coerceAtLeast(400),
            easing = FastOutSlowInEasing
        ),
        label = "serenity_breath_scale"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("serenity_breath_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = null,
                    tint = noorColors.goldAccent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = L10n.pick(lang, "تنفّس الطمأنينة والذكر", "Serenity Breath & Dhikr"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = dhikrTextAr,
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    color = noorColors.goldAccent,
                    textAlign = TextAlign.Center
                )

                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .testTag("serenity_breath_orb"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = (minOf(size.width, size.height) / 2f) * 0.92f
                        val activeRadius = maxRadius * animScale

                        // Outer calm boundary ring
                        drawCircle(
                            color = noorColors.goldAccent.copy(alpha = 0.25f),
                            radius = maxRadius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )

                        // Luminous breathing aura
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    noorColors.emeraldAccent.copy(alpha = 0.55f),
                                    noorColors.goldAccent.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = activeRadius
                            ),
                            radius = activeRadius,
                            center = center
                        )

                        // Crisp inner focus ring
                        drawCircle(
                            color = noorColors.goldAccent.copy(alpha = 0.8f),
                            radius = activeRadius * 0.72f,
                            center = center,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(noorColors.glassSurfaceStrong)
                            .border(1.dp, noorColors.goldAccent.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${completedCycles}×",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = noorColors.goldAccent
                        )
                    }
                }

                Text(
                    text = if (lang == AppLanguage.ARABIC) phase.labelAr else phase.labelEn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.emeraldAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(noorColors.emeraldAccent.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("serenity_breath_phase_label")
                )

                Text(
                    text = L10n.pick(
                        lang,
                        "تُضاف كل دورة كاملة تلقائياً إلى عدّاد مسبحتك",
                        "Each completed breath cycle adds +1 to your active Tasbih count"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { isRunning = !isRunning },
                modifier = Modifier.testTag("serenity_breath_toggle_btn")
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    L10n.pick(
                        lang,
                        if (isRunning) "إيقاف مؤقت" else "متابعة",
                        if (isRunning) "Pause" else "Resume"
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("serenity_breath_close_btn")
            ) {
                Text(L10n.pick(lang, "إنهاء", "Finish"))
            }
        }
    )
}
