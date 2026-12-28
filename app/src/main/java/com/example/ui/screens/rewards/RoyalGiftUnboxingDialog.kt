package com.example.ui.screens.rewards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.rewards.ClaimedRewardRecord
import com.example.domain.rewards.RoyalMissionDefinition
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RoyalGiftUnboxingDialog(
    mission: RoyalMissionDefinition,
    onClaimConfirmed: () -> ClaimedRewardRecord,
    onEquipAndClose: (ClaimedRewardRecord) -> Unit,
    onShareCertificate: (ClaimedRewardRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val haptic = LocalHapticFeedback.current
    var isOpened by remember { mutableStateOf(false) }
    var claimedRecord by remember { mutableStateOf<ClaimedRewardRecord?>(null) }
    val rarityAccent = Color(mission.rarity.accentHex)

    val infinite = rememberInfiniteTransition(label = "royal_unbox_aura")
    val rayAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
        label = "ray_rotation"
    )
    val idleBreath by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1_800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "box_breath"
    )

    val lidAngle by animateFloatAsState(
        targetValue = if (isOpened) -112f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
        label = "lid_flip"
    )
    val burstProgress by animateFloatAsState(
        targetValue = if (isOpened) 1f else 0f,
        animationSpec = tween(950, easing = FastOutSlowInEasing),
        label = "light_burst"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            rarityAccent.copy(alpha = if (isOpened) 0.24f else 0.14f),
                            Color(0xF504100D),
                            Color(0xFA020706)
                        )
                    )
                )
                .testTag("royal_gift_unboxing_dialog"),
            contentAlignment = Alignment.Center
        ) {
            // Rotating celestial sunburst & golden motes behind the gift box
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.44f)
                val maxR = size.minDimension * (0.48f + burstProgress * 0.35f)
                val rayCount = 12
                for (i in 0 until rayCount) {
                    val baseDeg = rayAngle + (i * (360f / rayCount))
                    val rad1 = (baseDeg - 7f) * PI / 180.0
                    val rad2 = (baseDeg + 7f) * PI / 180.0
                    val path = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(center.x + (maxR * cos(rad1)).toFloat(), center.y + (maxR * sin(rad1)).toFloat())
                        lineTo(center.x + (maxR * cos(rad2)).toFloat(), center.y + (maxR * sin(rad2)).toFloat())
                        close()
                    }
                    drawPath(
                        path = path,
                        color = rarityAccent.copy(alpha = if (isOpened) 0.085f else 0.045f)
                    )
                }

                // Shimmering floating particles bursting out upon opening
                if (burstProgress > 0.01f) {
                    for (p in 0 until 20) {
                        val theta = (p * 18f + rayAngle * 0.2f) * PI / 180.0
                        val dist = (45.dp.toPx() + (p % 5) * 28.dp.toPx()) * burstProgress + 40.dp.toPx() * burstProgress
                        val px = center.x + (dist * cos(theta)).toFloat()
                        val py = center.y + (dist * sin(theta)).toFloat() - 28.dp.toPx() * burstProgress
                        val alpha = ((1f - burstProgress * 0.65f) * 0.9f).coerceIn(0.1f, 0.9f)
                        drawCircle(
                            color = rarityAccent.copy(alpha = alpha),
                            radius = (2.5.dp.toPx() + (p % 3) * 1.4.dp.toPx()),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            // Close button (top corner, full 48dp touch target)
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 44.dp, end = 16.dp)
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = L10n.pick(lang, "إغلاق", "Close"),
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Rarity Crest Pill
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(rarityAccent.copy(alpha = 0.16f))
                        .border(1.dp, rarityAccent.copy(alpha = 0.65f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = rarityAccent, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${L10n.pick(lang, mission.rarity.labelAr, mission.rarity.labelEn)} · ${L10n.pick(lang, mission.giftType.labelAr, mission.giftType.labelEn)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = rarityAccent
                    )
                }

                // 3D Sealed / Opening Royal Gift Box
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .graphicsLayer {
                            val s = if (isOpened) 0.92f else idleBreath
                            scaleX = s
                            scaleY = s
                        }
                        .clickable(enabled = !isOpened) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val rec = onClaimConfirmed()
                            claimedRecord = rec
                            isOpened = true
                        }
                        .testTag("royal_gift_box_tap"),
                    contentAlignment = Alignment.Center
                ) {
                    // Inner light bloom once opened
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .alpha(burstProgress)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(rarityAccent.copy(alpha = 0.72f), Color.Transparent)
                                )
                            )
                    )

                    // Box Base
                    Box(
                        modifier = Modifier
                            .offset(y = 20.dp)
                            .width(126.dp)
                            .height(86.dp)
                            .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp, topStart = 6.dp, topEnd = 6.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF14352A), Color(0xFF071A14))
                                )
                            )
                            .border(1.4.dp, rarityAccent.copy(alpha = 0.85f), RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp, topStart = 6.dp, topEnd = 6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        // Gold vertical ribbon
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(86.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(rarityAccent.copy(alpha = 0.65f), rarityAccent, rarityAccent.copy(alpha = 0.70f))
                                    )
                                )
                        )
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = Color(0xFF071A14),
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // 3D Flipping Box Lid
                    Box(
                        modifier = Modifier
                            .offset(y = (-24).dp)
                            .width(138.dp)
                            .height(34.dp)
                            .graphicsLayer {
                                rotationX = lidAngle
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                cameraDistance = 12f * density
                            }
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF1B4537), Color(0xFF0D281F), Color(0xFF1B4537))
                                )
                            )
                            .border(1.5.dp, rarityAccent, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(34.dp)
                                .background(rarityAccent)
                        )
                    }
                }

                // Pre-open instruction OR cinematic reveal card
                if (!isOpened) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = L10n.pick(lang, mission.titleAr, mission.titleEn),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = L10n.pick(lang, "اضغط على الصندوق الملكي لفتح هديتك", "Tap the Royal Box to reveal your gift"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = rarityAccent,
                            textAlign = TextAlign.Center
                        )
                    }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            claimedRecord = onClaimConfirmed()
                            isOpened = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = rarityAccent,
                            contentColor = Color(0xFF071A14)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("royal_gift_open_button")
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "افتح الهدية الآن", "Open Royal Gift"),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    AnimatedVisibility(
                        visible = isOpened,
                        enter = fadeIn(tween(420)) + scaleIn(tween(480), initialScale = 0.86f)
                    ) {
                        val rec = claimedRecord
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xE80A1F19))
                                .border(1.4.dp, rarityAccent.copy(alpha = 0.78f), RoundedCornerShape(24.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = rarityAccent, modifier = Modifier.size(30.dp))
                            Text(
                                text = L10n.pick(lang, "مبارك! تم فتح هديتك الملكية", "Unlocked! Your Royal Reward"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = rarityAccent
                            )
                            Text(
                                text = L10n.pick(lang, mission.rewardTitleAr, mission.rewardTitleEn),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = L10n.pick(lang, mission.founderNoteAr, mission.founderNoteEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5E3DC),
                                textAlign = TextAlign.Center
                            )
                            if (rec != null) {
                                Text(
                                    text = "${rec.serialCode} · ${L10n.pick(lang, "مِن فريق نور", "From Team NOOR")}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = rarityAccent.copy(alpha = 0.90f)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { rec?.let(onEquipAndClose) ?: onDismiss() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = rarityAccent,
                                    contentColor = Color(0xFF071A14)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("royal_gift_equip_button")
                            ) {
                                Text(
                                    text = L10n.pick(lang, "تجهيز وحفظ في خزانتي", "Equip & Save to Vault"),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (rec != null) {
                                OutlinedButton(
                                    onClick = { onShareCertificate(rec) },
                                    border = BorderStroke(1.dp, rarityAccent.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("royal_gift_share_cert_button")
                                ) {
                                    Icon(Icons.Rounded.IosShare, contentDescription = null, tint = rarityAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = L10n.pick(lang, "إصدار ومشاركة الشهادة الملكية", "Generate & Share Certificate"),
                                        color = rarityAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
