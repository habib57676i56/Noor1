package com.example.ui.admin

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.AdCardDoc
import com.example.data.cloud.AdminRole
import com.example.data.cloud.CmsContentDoc
import com.example.data.cloud.CmsWorkflowStatus
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.quran.CustomReciterItem
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage

private data class KillSwitchSpec(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val enabled: Boolean,
    val onToggle: (Boolean) -> GlobalAppConfigDoc
)

/**
 * #4 — Surgical Per-Section Kill-Switch Board.
 * Lets Super Admin pause or restore individual NOOR sections live without enabling full Maintenance Mode.
 */
@Composable
fun AdminSurgicalKillSwitchCard(
    draftConfig: GlobalAppConfigDoc,
    isSuperAdmin: Boolean,
    onDraftChange: (GlobalAppConfigDoc) -> Unit,
    onPublishNow: (GlobalAppConfigDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val switches = listOf(
        KillSwitchSpec("quran", "القرآن الكريم", "Quran", draftConfig.featureQuranEnabled) {
            draftConfig.copy(featureQuranEnabled = it)
        },
        KillSwitchSpec("audio", "الصوتيات والتلاوات", "Audio", draftConfig.featureAudioEnabled) {
            draftConfig.copy(featureAudioEnabled = it)
        },
        KillSwitchSpec("hifz", "الحفظ والتسميع", "Hifz", draftConfig.featureMemorizationEnabled) {
            draftConfig.copy(featureMemorizationEnabled = it)
        },
        KillSwitchSpec("ads", "الإعلانات الإدارية", "Ad Cards", draftConfig.featureAdsEnabled) {
            draftConfig.copy(featureAdsEnabled = it)
        },
        KillSwitchSpec("khatmah", "الختمة اليومية", "Khatmah", draftConfig.featureKhatmahEnabled) {
            draftConfig.copy(featureKhatmahEnabled = it)
        },
        KillSwitchSpec("qibla", "القبلة والمساجد", "Qibla & Mosques", draftConfig.featureQiblaEnabled && draftConfig.featureMosquesEnabled) {
            draftConfig.copy(featureQiblaEnabled = it, featureMosquesEnabled = it)
        },
        KillSwitchSpec("notif", "الإشعارات الذكية", "Notifications", draftConfig.featureNotificationsEnabled) {
            draftConfig.copy(featureNotificationsEnabled = it)
        },
        KillSwitchSpec("haramain", "بث الحرمين المباشر", "Haramain Live", draftConfig.featureHaramainLiveEnabled) {
            draftConfig.copy(featureHaramainLiveEnabled = it)
        }
    )

    val pausedCount = switches.count { !it.enabled }

    AdminPanelCard(
        modifier = modifier.testTag("admin_surgical_kill_switch_card"),
        accentBorder = if (pausedCount > 0) AdminPalette.AccentRose.copy(alpha = 0.65f) else AdminPalette.AccentEmerald.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = if (pausedCount > 0) AdminPalette.AccentRose else AdminPalette.AccentEmerald
                )
                Column {
                    Text(
                        text = L10n.pick(lang, "مفاتيح الإيقاف الجراحي للأقسام", "Surgical Kill-Switch Board"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "إيقاف قسم محدد لحظياً دون قفل التطبيق بالكامل",
                            "Pause single modules instantly without global maintenance"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = if (pausedCount == 0) {
                    L10n.pick(lang, "الكل نشط", "ALL LIVE")
                } else {
                    L10n.pick(lang, "$pausedCount متوقف", "$pausedCount PAUSED")
                },
                color = if (pausedCount == 0) AdminPalette.AccentEmerald else AdminPalette.AccentRose
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            switches.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { sw ->
                        val accent = if (sw.enabled) AdminPalette.AccentEmerald else AdminPalette.AccentRose
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.09f))
                                .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                                .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                .testTag("kill_switch_${sw.key}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, sw.labelAr, sw.labelEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (sw.enabled) L10n.pick(lang, "نشط", "ON") else L10n.pick(lang, "موقوف", "PAUSED"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent
                                )
                            }
                            Switch(
                                checked = sw.enabled,
                                enabled = isSuperAdmin,
                                onCheckedChange = { checked -> onDraftChange(sw.onToggle(checked)) },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = AdminPalette.AccentEmerald,
                                    uncheckedTrackColor = AdminPalette.AccentRose.copy(alpha = 0.55f)
                                )
                            )
                        }
                    }
                }
            }
        }

        if (isSuperAdmin) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDraftChange(
                            draftConfig.copy(
                                featureQuranEnabled = true,
                                featureAudioEnabled = true,
                                featureMemorizationEnabled = true,
                                featureAdsEnabled = true,
                                featureKhatmahEnabled = true,
                                featureQiblaEnabled = true,
                                featureMosquesEnabled = true,
                                featureNotificationsEnabled = true,
                                featureHaramainLiveEnabled = true
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(L10n.pick(lang, "تشغيل الكل", "Restore All"), maxLines = 1)
                }
                Button(
                    onClick = { onPublishNow(draftConfig) },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pausedCount > 0) AdminPalette.AccentRose else AdminPalette.AccentEmerald,
                        contentColor = if (pausedCount > 0) Color.White else Color.Black
                    )
                ) {
                    Text(
                        text = L10n.pick(lang, "تطبيق الحالة فوراً", "Apply Live"),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * #5 — Visual Role & Permission Matrix + Instant Panic Freeze Button.
 */
@Composable
fun AdminRolePermissionMatrixCard(
    activeRole: AdminRole,
    mfaUnlocked: Boolean,
    onPanicFreeze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val roles = remember {
        listOf(
            AdminRole.SUPER_ADMIN,
            AdminRole.ADMIN,
            AdminRole.CONTENT_MODERATOR,
            AdminRole.SUPPORT_AGENT,
            AdminRole.USER
        )
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_role_matrix_card"),
        accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = AdminPalette.GoldLuxe)
                Column {
                    Text(
                        text = L10n.pick(lang, "مصفوفة الصلاحيات المرئية (RBAC)", "Role & Permission Matrix"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "توضيح فوري لكل دور وما يُسمح له بتنفيذه", "Visual capability map across all 5 access tiers"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = if (mfaUnlocked) L10n.pick(lang, "مفتوحة", "UNLOCKED") else L10n.pick(lang, "مؤمّنة", "LOCKED"),
                color = if (mfaUnlocked) AdminPalette.AccentAmber else AdminPalette.AccentEmerald
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val columns = listOf(
            L10n.pick(lang, "المحتوى", "CMS"),
            L10n.pick(lang, "الدعم", "Supp"),
            L10n.pick(lang, "الأعضاء", "Users"),
            L10n.pick(lang, "رسائل", "Msg"),
            L10n.pick(lang, "إعلانات", "Ads"),
            L10n.pick(lang, "النظام", "Root")
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.035f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Header row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = L10n.pick(lang, "الدور", "Role"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = AdminPalette.GoldLuxe,
                    modifier = Modifier.width(116.dp)
                )
                columns.forEach { col ->
                    Text(
                        text = col,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(50.dp)
                    )
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
            roles.forEach { role ->
                val isCurrent = role == activeRole
                val flags = listOf(
                    role.canManageContent,
                    role.canManageSupport,
                    role.canManageUsers,
                    role.canSendAdminMessages,
                    role.canManageAds,
                    role.canControlGlobalFeatures
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isCurrent) AdminPalette.GoldLuxe.copy(alpha = 0.14f) else Color.Transparent)
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(lang, role.labelAr, role.labelEn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isCurrent) AdminPalette.GoldLuxe else AdminPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(116.dp).padding(horizontal = 4.dp)
                    )
                    flags.forEach { allowed ->
                        Box(
                            modifier = Modifier.width(50.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (allowed) AdminPalette.AccentEmerald.copy(alpha = 0.20f)
                                        else Color.White.copy(alpha = 0.05f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (allowed) Icons.Rounded.Check else Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = if (allowed) AdminPalette.AccentEmerald else AdminPalette.TextSecondary.copy(alpha = 0.45f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onPanicFreeze,
            enabled = mfaUnlocked,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .testTag("admin_panic_freeze_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AdminPalette.AccentRose,
                contentColor = Color.White,
                disabledContainerColor = AdminPalette.SurfaceElevated,
                disabledContentColor = AdminPalette.TextSecondary
            )
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (mfaUnlocked) {
                    L10n.pick(lang, "تجميد طارئ وإقفال الجلسة الحساسة فوراً", "Panic Freeze Privileged Session Now")
                } else {
                    L10n.pick(lang, "الجلسة الحساسة مقفلة ومؤمّنة بالفعل", "Privileged Session Already Locked")
                },
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

private data class AssetAuditIssue(
    val id: String,
    val sourceLabel: String,
    val itemTitle: String,
    val reason: String,
    val severityColor: Color
)

/**
 * #6 — Broken Asset & Link Health Audit.
 * Performs a real inspection across custom reciters, ad cards, and CMS content entries
 * to flag missing playable links, insecure http:// URLs, blank copy, or invalid schedules.
 */
@Composable
fun AdminAssetHealthAuditCard(
    reciters: List<CustomReciterItem>,
    adCards: List<AdCardDoc>,
    cmsItems: List<CmsContentDoc>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var hasRunAudit by remember { mutableStateOf(false) }
    var issues by remember { mutableStateOf<List<AssetAuditIssue>>(emptyList()) }
    var scannedCount by remember { mutableStateOf(0) }

    fun runAudit() {
        val found = mutableListOf<AssetAuditIssue>()
        var total = 0

        reciters.forEach { rec ->
            total++
            val playable = rec.resolvePlayableSource()
            if (playable.isBlank()) {
                found += AssetAuditIssue(
                    id = "rec_url_${rec.id}",
                    sourceLabel = L10n.pick(lang, "قارئ", "Reciter"),
                    itemTitle = rec.nameAr.ifBlank { rec.nameEn.ifBlank { rec.id } },
                    reason = L10n.pick(lang, "لا يوجد رابط صوتي أو ملف محلي صالح", "Missing audio URL or local file"),
                    severityColor = AdminPalette.AccentRose
                )
            } else if (playable.startsWith("http://", ignoreCase = true)) {
                found += AssetAuditIssue(
                    id = "rec_http_${rec.id}",
                    sourceLabel = L10n.pick(lang, "قارئ", "Reciter"),
                    itemTitle = rec.nameAr.ifBlank { rec.nameEn },
                    reason = L10n.pick(lang, "الرابط غير مشفّر (HTTP) — يفضّل HTTPS", "Insecure HTTP URL — switch to HTTPS"),
                    severityColor = AdminPalette.AccentAmber
                )
            }
            if (rec.nameAr.isBlank() && rec.nameEn.isBlank()) {
                found += AssetAuditIssue(
                    id = "rec_name_${rec.id}",
                    sourceLabel = L10n.pick(lang, "قارئ", "Reciter"),
                    itemTitle = rec.id,
                    reason = L10n.pick(lang, "اسم القارئ فارغ بالعربية والإنجليزية", "Missing Arabic & English name"),
                    severityColor = AdminPalette.AccentAmber
                )
            }
        }

        adCards.forEach { ad ->
            total++
            val adTitle = ad.titleAr.ifBlank { ad.titleEn.ifBlank { ad.id } }
            if (ad.titleAr.isBlank() && ad.titleEn.isBlank()) {
                found += AssetAuditIssue(
                    id = "ad_title_${ad.id}",
                    sourceLabel = L10n.pick(lang, "إعلان", "Ad Card"),
                    itemTitle = adTitle,
                    reason = L10n.pick(lang, "عنوان الإعلان فارغ", "Ad headline is empty"),
                    severityColor = AdminPalette.AccentRose
                )
            }
            if (ad.imageUrl.startsWith("http://", ignoreCase = true)) {
                found += AssetAuditIssue(
                    id = "ad_img_${ad.id}",
                    sourceLabel = L10n.pick(lang, "إعلان", "Ad Card"),
                    itemTitle = adTitle,
                    reason = L10n.pick(lang, "رابط صورة الإعلان HTTP غير آمن", "Insecure HTTP image URL"),
                    severityColor = AdminPalette.AccentAmber
                )
            }
            if (ad.destinationUrl.startsWith("http://", ignoreCase = true)) {
                found += AssetAuditIssue(
                    id = "ad_dest_${ad.id}",
                    sourceLabel = L10n.pick(lang, "إعلان", "Ad Card"),
                    itemTitle = adTitle,
                    reason = L10n.pick(lang, "رابط الوجهة HTTP غير آمن", "Insecure HTTP destination URL"),
                    severityColor = AdminPalette.AccentAmber
                )
            }
            if (ad.startAtMillis > 0L && ad.endAtMillis > 0L && ad.endAtMillis < ad.startAtMillis) {
                found += AssetAuditIssue(
                    id = "ad_dates_${ad.id}",
                    sourceLabel = L10n.pick(lang, "إعلان", "Ad Card"),
                    itemTitle = adTitle,
                    reason = L10n.pick(lang, "تاريخ الانتهاء يسبق تاريخ البدء", "End date precedes start date"),
                    severityColor = AdminPalette.AccentRose
                )
            }
        }

        cmsItems.forEach { item ->
            total++
            val label = item.titleAr.ifBlank { item.titleEn.ifBlank { item.category } }
            if (item.bodyAr.isBlank() && item.bodyEn.isBlank()) {
                found += AssetAuditIssue(
                    id = "cms_body_${item.id}",
                    sourceLabel = "CMS",
                    itemTitle = label,
                    reason = L10n.pick(lang, "نص المحتوى فارغ تماماً", "Content body is blank"),
                    severityColor = AdminPalette.AccentRose
                )
            }
            if (item.status == CmsWorkflowStatus.PUBLISHED.key &&
                (item.category.contains("hadith") || item.category.contains("adhkar")) &&
                item.sourceAr.isBlank() && item.sourceEn.isBlank()
            ) {
                found += AssetAuditIssue(
                    id = "cms_src_${item.id}",
                    sourceLabel = "CMS",
                    itemTitle = label,
                    reason = L10n.pick(lang, "محتوى منشور بدون توثيق مصدر", "Published entry missing source citation"),
                    severityColor = AdminPalette.AccentAmber
                )
            }
            if (item.audioUrl.startsWith("http://", ignoreCase = true)) {
                found += AssetAuditIssue(
                    id = "cms_audio_${item.id}",
                    sourceLabel = "CMS",
                    itemTitle = label,
                    reason = L10n.pick(lang, "رابط الصوت غير آمن (HTTP)", "Insecure HTTP audio URL"),
                    severityColor = AdminPalette.AccentAmber
                )
            }
        }

        scannedCount = total
        issues = found
        hasRunAudit = true
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_asset_health_audit_card"),
        accentBorder = when {
            !hasRunAudit -> AdminPalette.AccentCyan.copy(alpha = 0.4f)
            issues.isEmpty() -> AdminPalette.AccentEmerald.copy(alpha = 0.5f)
            else -> AdminPalette.AccentAmber.copy(alpha = 0.6f)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = AdminPalette.AccentCyan)
                Column {
                    Text(
                        text = L10n.pick(lang, "مدقق الروابط والبيانات التالفة", "Broken Asset & Link Audit"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "يفحص ${reciters.size} قارئ · ${adCards.size} إعلان · ${cmsItems.size} عنصر محتوى",
                            "Scans ${reciters.size} reciters · ${adCards.size} ads · ${cmsItems.size} CMS items"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            if (hasRunAudit) {
                AdminStatusBadge(
                    label = if (issues.isEmpty()) "100%" else "${issues.size}!",
                    color = if (issues.isEmpty()) AdminPalette.AccentEmerald else AdminPalette.AccentAmber
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = { runAudit() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .testTag("admin_run_asset_audit_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = L10n.pick(lang, "فحص جميع الروابط والمرفقات الآن", "Run Deep Asset & Link Scan"),
                fontWeight = FontWeight.Bold
            )
        }

        if (hasRunAudit) {
            Spacer(modifier = Modifier.height(10.dp))
            if (issues.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AdminPalette.AccentEmerald.copy(alpha = 0.12f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = AdminPalette.AccentEmerald)
                    Text(
                        text = L10n.pick(
                            lang,
                            "ممتاز! تم فحص $scannedCount سجل بدون أي روابط معطلة أو بيانات ناقصة.",
                            "Clean! Scanned $scannedCount records with zero broken links or missing fields."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.AccentEmerald
                    )
                }
            } else {
                Column(
                    modifier = Modifier.animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    issues.take(8).forEach { issue ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(issue.severityColor.copy(alpha = 0.10f))
                                .border(1.dp, issue.severityColor.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, null, tint = issue.severityColor, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${issue.sourceLabel} · ${issue.itemTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = issue.reason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminPalette.TextSecondary
                                )
                            }
                        }
                    }
                    if (issues.size > 8) {
                        Text(
                            text = L10n.pick(lang, "+ ${issues.size - 8} ملاحظة إضافية", "+ ${issues.size - 8} more item(s)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

private const val AB_PREFS = "noor_admin_ab_studio"

private fun scoreBroadcastVariant(titleAr: String, titleEn: String, bodyAr: String): Int {
    var score = 0
    if (titleAr.trim().length in 10..48) score += 35 else if (titleAr.isNotBlank()) score += 18
    if (titleEn.trim().length in 8..52) score += 20 else if (titleEn.isNotBlank()) score += 10
    if (bodyAr.trim().length in 20..120) score += 30 else if (bodyAr.isNotBlank()) score += 15
    if (titleAr.isNotBlank() && titleEn.isNotBlank()) score += 15
    return score.coerceIn(0, 100)
}

/**
 * #7 — A/B Broadcast Tester Studio.
 * Lets the Owner craft Variant A vs Variant B side-by-side, inspect clarity & bilingual parity scores,
 * persist drafts locally, pick the winner, and publish it live as a Global Announcement or Urgent Ticker.
 */
@Composable
fun AdminAbBroadcastLabCard(
    onPublishWinnerAnnouncement: (titleAr: String, titleEn: String, bodyAr: String, bodyEn: String) -> Unit,
    onPushWinnerToTicker: (textAr: String, textEn: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val prefs = remember(context) { context.getSharedPreferences(AB_PREFS, Context.MODE_PRIVATE) }

    var titleA by remember { mutableStateOf(prefs.getString("a_title_ar", "جمعة مباركة — لا تنسَ سورة الكهف") ?: "") }
    var bodyA by remember { mutableStateOf(prefs.getString("a_body_ar", "اغتنم ساعة الاستجابة وأكثر من الصلاة على النبي ﷺ اليوم.") ?: "") }
    var titleB by remember { mutableStateOf(prefs.getString("b_title_ar", "نور يوم الجمعة بين يديك") ?: "") }
    var bodyB by remember { mutableStateOf(prefs.getString("b_body_ar", "افتح وردك من سورة الكهف والأذكار الآن في لحظات.") ?: "") }
    var titleEnA by remember { mutableStateOf(prefs.getString("a_title_en", "Blessed Friday — Surah Al-Kahf") ?: "") }
    var titleEnB by remember { mutableStateOf(prefs.getString("b_title_en", "Your Friday Light Is Ready") ?: "") }
    var selectedWinner by remember { mutableStateOf(prefs.getString("winner", "A") ?: "A") }

    fun persist() {
        prefs.edit()
            .putString("a_title_ar", titleA)
            .putString("a_body_ar", bodyA)
            .putString("a_title_en", titleEnA)
            .putString("b_title_ar", titleB)
            .putString("b_body_ar", bodyB)
            .putString("b_title_en", titleEnB)
            .putString("winner", selectedWinner)
            .apply()
    }

    val scoreA = remember(titleA, titleEnA, bodyA) { scoreBroadcastVariant(titleA, titleEnA, bodyA) }
    val scoreB = remember(titleB, titleEnB, bodyB) { scoreBroadcastVariant(titleB, titleEnB, bodyB) }
    val recommended = if (scoreA >= scoreB) "A" else "B"

    AdminPanelCard(
        modifier = modifier.testTag("admin_ab_broadcast_lab_card"),
        accentBorder = AdminPalette.AccentIndigo.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Science, contentDescription = null, tint = AdminPalette.AccentIndigo)
                Column {
                    Text(
                        text = L10n.pick(lang, "ساحة تجارب العناوين والرسائل (A/B)", "A/B Broadcast Tester Studio"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "قارن صياغتين وانشر النسخة الفائزة للجميع فوراً", "Compare two drafts & broadcast the winner live"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = L10n.pick(lang, "الأقوى: $recommended", "BEST: $recommended"),
                color = AdminPalette.GoldLuxe
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AbVariantEditorBox(
                tag = "A",
                score = scoreA,
                isWinner = selectedWinner == "A",
                titleAr = titleA,
                titleEn = titleEnA,
                bodyAr = bodyA,
                onSelect = { selectedWinner = "A"; persist() },
                onTitleArChange = { titleA = it; persist() },
                onTitleEnChange = { titleEnA = it; persist() },
                onBodyArChange = { bodyA = it; persist() },
                modifier = Modifier.weight(1f)
            )
            AbVariantEditorBox(
                tag = "B",
                score = scoreB,
                isWinner = selectedWinner == "B",
                titleAr = titleB,
                titleEn = titleEnB,
                bodyAr = bodyB,
                onSelect = { selectedWinner = "B"; persist() },
                onTitleArChange = { titleB = it; persist() },
                onTitleEnChange = { titleEnB = it; persist() },
                onBodyArChange = { bodyB = it; persist() },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val winTitleAr = if (selectedWinner == "A") titleA else titleB
        val winTitleEn = if (selectedWinner == "A") titleEnA else titleEnB
        val winBodyAr = if (selectedWinner == "A") bodyA else bodyB

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onPushWinnerToTicker(winTitleAr, winTitleEn) },
                enabled = winTitleAr.isNotBlank(),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, null, modifier = Modifier.size(16.dp), tint = AdminPalette.GoldLuxe)
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = L10n.pick(lang, "بث ($selectedWinner) كشريط", "Ticker ($selectedWinner)"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Button(
                onClick = { onPublishWinnerAnnouncement(winTitleAr, winTitleEn, winBodyAr, winTitleEn) },
                enabled = winTitleAr.isNotBlank(),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Send, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = L10n.pick(lang, "نشر ($selectedWinner) كإعلان", "Publish ($selectedWinner)"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AbVariantEditorBox(
    tag: String,
    score: Int,
    isWinner: Boolean,
    titleAr: String,
    titleEn: String,
    bodyAr: String,
    onSelect: () -> Unit,
    onTitleArChange: (String) -> Unit,
    onTitleEnChange: (String) -> Unit,
    onBodyArChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isWinner) AdminPalette.GoldLuxe else AdminPalette.AccentCyan
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = if (isWinner) 0.11f else 0.04f))
            .border(
                width = if (isWinner) 1.4.dp else 1.dp,
                color = accent.copy(alpha = if (isWinner) 0.72f else 0.25f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onSelect)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Variant $tag",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.22f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$score%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }
        }
        OutlinedTextField(
            value = titleAr,
            onValueChange = onTitleArChange,
            label = { Text("عنوان AR", fontSize = 10.sp) },
            singleLine = true,
            textStyle = MaterialTheme.typography.labelSmall,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = titleEn,
            onValueChange = onTitleEnChange,
            label = { Text("Title EN", fontSize = 10.sp) },
            singleLine = true,
            textStyle = MaterialTheme.typography.labelSmall,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = bodyAr,
            onValueChange = onBodyArChange,
            label = { Text("النص", fontSize = 10.sp) },
            minLines = 2,
            maxLines = 2,
            textStyle = MaterialTheme.typography.labelSmall,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "${titleAr.length} حرف · ${if (isWinner) "★ مختارة" else "اضغط للاختيار"}",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isWinner) AdminPalette.GoldLuxe else AdminPalette.TextSecondary,
            maxLines = 1
        )
    }
}
