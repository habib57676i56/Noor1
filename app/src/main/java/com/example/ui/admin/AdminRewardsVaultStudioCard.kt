package com.example.ui.admin

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.rewards.AdminGiftDropConfig
import com.example.domain.rewards.MissionMetricKey
import com.example.domain.rewards.RoyalRewardsVaultEngine
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.viewmodel.AdminViewModel

@Composable
fun AdminRewardsVaultStudioCard(
    adminViewModel: AdminViewModel,
    canManageRewards: Boolean
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val vault by RoyalRewardsVaultEngine.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        RoyalRewardsVaultEngine.ensureLoaded(context)
    }

    var titleDraft by remember { mutableStateOf(vault.adminDrop.titleAr.ifBlank { "هدية الفجر الخاصة" }) }
    var rewardDraft by remember { mutableStateOf(vault.adminDrop.rewardTitleAr.ifBlank { "وسام ضيف الشرف الملكي" }) }
    var noteDraft by remember { mutableStateOf(vault.adminDrop.founderNoteAr.ifBlank { "تقديراً لمداومتك على الخير والذكر في نور." }) }
    var badgeDraft by remember { mutableStateOf(vault.adminDrop.badgeTitleAr.ifBlank { "ضيف الشرف" }) }
    var selectedMetric by remember { mutableStateOf(vault.adminDrop.metricKey) }
    var targetDraft by remember { mutableStateOf(vault.adminDrop.targetValue.toString()) }

    AdminPanelCard(
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.55f),
        modifier = Modifier.testTag("admin_rewards_vault_studio_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "استوديو الهدايا والمهمات الملكية", "Royal Gifts & Mission Studio"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "أنشئ هدية مفاجئة أو مهمة خاصة داخل خزانة نور", "Drop surprise gifts or custom missions into NOOR Vault"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
                AdminStatusBadge(
                    label = if (vault.adminDrop.enabled) L10n.pick(lang, "هدية نشطة", "LIVE DROP") else L10n.pick(lang, "خامل", "IDLE"),
                    color = if (vault.adminDrop.enabled) AdminPalette.AccentEmerald else AdminPalette.TextMuted
                )
            }

            // Live Claim Telemetry Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AdminPalette.SurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(lang, "الهدايا المفتوحة على هذا الجهاز: ${vault.claims.size}", "Gifts claimed on device: ${vault.claims.size}"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.GoldLuxe
                    )
                    Text(
                        text = if (vault.latestClaimedAtMs > 0L) {
                            L10n.pick(
                                lang,
                                "آخر استلام: ${formatExactDayHour(vault.latestClaimedAtMs, lang, true)}",
                                "Last claim: ${formatExactDayHour(vault.latestClaimedAtMs, lang, true)}"
                            )
                        } else {
                            L10n.pick(lang, "لم يُستلم أي صندوق هدايا بعد", "No gift box claimed yet")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFamily = FontFamily.Monospace),
                        color = AdminPalette.TextSecondary
                    )
                }
                Text(
                    text = L10n.pick(lang, vault.activeTheme.titleAr, vault.activeTheme.titleEn),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.AccentCyan
                )
            }

            // Explicit anti-freeze / single-document cloud architecture status
            Text(
                text = L10n.pick(
                    lang,
                    "مزامنة سحابية آمنة: مستند واحد فقط (< 1KB) · سقف الخزانة ${RoyalRewardsVaultEngine.MAX_STORED_CLAIMS} سجلاً لمنع أي تجمد أو امتلاء",
                    "Safe cloud sync: 1 single doc (< 1KB) · Capped at ${RoyalRewardsVaultEngine.MAX_STORED_CLAIMS} claims (zero bloat/freeze)"
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = AdminPalette.AccentEmerald
            )

            if (canManageRewards) {
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it.take(50) },
                    label = { Text(L10n.pick(lang, "عنوان المهمة / الهدية", "Mission / Gift Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rewardDraft,
                    onValueChange = { rewardDraft = it.take(60) },
                    label = { Text(L10n.pick(lang, "وصف الجائزة الملكية", "Reward Description")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = badgeDraft,
                        onValueChange = { badgeDraft = it.take(24) },
                        label = { Text(L10n.pick(lang, "لقب الشارة", "Badge Title")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedMetric != MissionMetricKey.INSTANT) {
                        OutlinedTextField(
                            value = targetDraft,
                            onValueChange = { targetDraft = it.filter(Char::isDigit).take(4) },
                            label = { Text(L10n.pick(lang, "الهدف", "Goal")) },
                            singleLine = true,
                            modifier = Modifier.width(96.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(120) },
                    label = { Text(L10n.pick(lang, "رسالة تهنئة من الإدارة", "Founder Dedication Note")) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = L10n.pick(lang, "شرط فتح الهدية:", "Unlock Condition:"),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.TextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MissionMetricKey.entries) { mk ->
                        AdminFilterPill(
                            label = L10n.pick(lang, mk.labelAr, mk.labelEn),
                            selected = selectedMetric == mk,
                            onClick = { selectedMetric = mk }
                        )
                    }
                }

                Button(
                    onClick = {
                        val goal = if (selectedMetric == MissionMetricKey.INSTANT) 1 else (targetDraft.toIntOrNull()?.coerceAtLeast(1) ?: 1)
                        val config = AdminGiftDropConfig(
                            enabled = true,
                            id = "cloud_${System.currentTimeMillis() / 1000L}",
                            titleAr = titleDraft.ifBlank { "هدية خاصة من نور" },
                            titleEn = titleDraft.ifBlank { "Special NOOR Gift" },
                            rewardTitleAr = rewardDraft.ifBlank { "وسام الشرف الملكي" },
                            rewardTitleEn = rewardDraft.ifBlank { "Royal Honor Badge" },
                            founderNoteAr = noteDraft.ifBlank { "تقديراً لمداومتك على الخير." },
                            founderNoteEn = noteDraft.ifBlank { "In appreciation of your dedication." },
                            metricKey = selectedMetric,
                            targetValue = goal,
                            badgeTitleAr = badgeDraft.ifBlank { "ضيف الشرف" },
                            badgeTitleEn = badgeDraft.ifBlank { "Guest of Honor" },
                            publishedAtMs = System.currentTimeMillis()
                        )
                        RoyalRewardsVaultEngine.publishAdminGiftDrop(context = context, config = config)
                        // Single fixed doc (< 1KB) — never creates duplicate collections or bloats Firestore
                        adminViewModel.publishAnnouncement(
                            id = RoyalRewardsVaultEngine.CLOUD_DROP_DOC_ID,
                            titleAr = config.titleAr,
                            titleEn = config.titleEn,
                            bodyAr = "${config.rewardTitleAr} — ${config.founderNoteAr}",
                            bodyEn = RoyalRewardsVaultEngine.encodeCloudDropPayload(config),
                            kind = "ISLAMIC_EVENT",
                            active = true,
                            scheduledAtMillis = config.publishedAtMs
                        )
                        android.widget.Toast.makeText(
                            context,
                            L10n.pick(lang, "تم نشر الهدية سحابياً لكل المستخدمين ✨", "Royal gift drop published globally ✨"),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminPalette.GoldLuxe, contentColor = Color(0xFF0B0E12)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_publish_gift_drop_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (selectedMetric == MissionMetricKey.INSTANT) {
                            L10n.pick(lang, "إرسال هدية فورية للخزانة الآن", "Drop Instant Gift Into Vault")
                        } else {
                            L10n.pick(lang, "نشر المهمة والهدية الملكية", "Publish Royal Mission & Gift")
                        },
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine("🎁 هدية خاصة داخل تطبيق نور!")
                                appendLine(titleDraft)
                                appendLine("الجائزة: $rewardDraft")
                                appendLine(noteDraft)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    },
                                    "NOOR Gift Drop"
                                )
                            )
                        },
                        border = BorderStroke(0.9.dp, AdminPalette.AccentCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.IosShare, contentDescription = null, tint = AdminPalette.AccentCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "مشاركة إعلان", "Share Alert"), color = AdminPalette.AccentCyan)
                    }
                    if (vault.adminDrop.enabled) {
                        OutlinedButton(
                            onClick = {
                                RoyalRewardsVaultEngine.clearAdminGiftDrop(context)
                                adminViewModel.deleteAnnouncement(RoyalRewardsVaultEngine.CLOUD_DROP_DOC_ID)
                            },
                            border = BorderStroke(0.9.dp, AdminPalette.AccentRose.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AdminPalette.AccentRose, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "إيقاف الهدية", "Stop Drop"), color = AdminPalette.AccentRose)
                        }
                    }
                }
            }
        }
    }
}
