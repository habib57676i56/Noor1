package com.example.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.heightIn
import com.example.data.cloud.AdminRole
import com.example.data.cloud.AppVersionGate
import com.example.data.cloud.NoorPlatformConstants
import com.example.data.cloud.SupportTicketDoc
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.NoorShapeStyle
import com.example.ui.theme.NoorThemePreset
import com.example.viewmodel.AdminViewModel
import kotlin.math.roundToInt

/**
 * Part 1D, Part 5 & Part 8 Admin Management:
 * - Sub-tab 0: Live Global Application Settings (app name, theme, language, feature flags,
 *   maintenance mode, Founder Profile live editor, Contact Details editor).
 * - Sub-tab 1: Global Announcements Broadcast Manager.
 * - Sub-tab 2: Support & Feedback Tickets Inbox with live admin replies.
 */
@Composable
fun AdminSettingsAndSupportTab(
    adminViewModel: AdminViewModel,
    onRequireMfa: (() -> Unit) -> Unit,
    onOpenAdsAndMessaging: (Int) -> Unit = {},
    onOpenRecitersStudio: () -> Unit = {},
    initialSubTab: Int = 0
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val currentRole by adminViewModel.currentRole.collectAsStateWithLifecycle()
    val liveConfig by adminViewModel.globalConfig.collectAsStateWithLifecycle()
    val announcements by adminViewModel.allAnnouncements.collectAsStateWithLifecycle()
    val adminMessages by adminViewModel.allAdminMessages.collectAsStateWithLifecycle()
    val tickets by adminViewModel.allSupportTickets.collectAsStateWithLifecycle()
    val localDesign by AdminConsoleDesignPrefs.state.collectAsStateWithLifecycle()

    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) } // 0 = Global Config, 1 = Announcements, 2 = Support Inbox
    var showNewAnnouncementDialog by remember { mutableStateOf(false) }
    var replyingTicket by remember { mutableStateOf<SupportTicketDoc?>(null) }

    var draftConfig by remember { mutableStateOf(liveConfig) }
    LaunchedEffect(liveConfig) { draftConfig = liveConfig }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_settings_support_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = L10n.pick(lang, "إعدادات التطبيق والإعلانات والدعم", "Global Config, Broadcasts & Support"),
                subtitle = L10n.pick(lang, "تنعكس التغييرات فورياً في تطبيق نور دون إعادة بناء", "Changes propagate live to all NOOR users without rebuilding")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    AdminFilterPill(
                        label = L10n.pick(lang, "الإعدادات العامة", "Global Settings"),
                        selected = subTab == 0,
                        onClick = { subTab = 0 }
                    )
                }
                item {
                    AdminFilterPill(
                        label = L10n.pick(lang, "الإعلانات (${announcements.size})", "Broadcasts (${announcements.size})"),
                        selected = subTab == 1,
                        onClick = { subTab = 1 }
                    )
                }
                item {
                    val openCount = tickets.count { it.status != "RESOLVED" }
                    AdminFilterPill(
                        label = L10n.pick(lang, "الدعم الفني ($openCount)", "Support Inbox ($openCount)"),
                        selected = subTab == 2,
                        onClick = { subTab = 2 }
                    )
                }
                item {
                    AdminFilterPill(
                        label = L10n.pick(lang, "استوديو القراء", "Reciters Studio"),
                        selected = false,
                        onClick = onOpenRecitersStudio
                    )
                }
                item {
                    AdminFilterPill(
                        label = L10n.pick(lang, "بطاقات الإعلانات", "Ad Cards"),
                        selected = false,
                        onClick = { onOpenAdsAndMessaging(0) }
                    )
                }
                item {
                    AdminFilterPill(
                        label = L10n.pick(lang, "رسائل المستخدمين", "Messaging"),
                        selected = false,
                        onClick = { onOpenAdsAndMessaging(1) }
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                // Branding, Theme, Language & Maintenance Mode
                item {
                    AdminPanelCard(accentBorder = if (draftConfig.maintenanceMode) AdminPalette.AccentRose else AdminPalette.BorderSubtle) {
                        Text(L10n.pick(lang, "الهوية واللغة ووضع الصيانة", "Branding, Defaults & Maintenance Mode"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draftConfig.appNameAr,
                                onValueChange = { draftConfig = draftConfig.copy(appNameAr = it) },
                                label = { Text("اسم التطبيق (عربي)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draftConfig.appNameEn,
                                onValueChange = { draftConfig = draftConfig.copy(appNameEn = it) },
                                label = { Text("App Name (EN)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AdminFilterPill(label = "Default: العربية", selected = draftConfig.defaultLanguage == "ar", onClick = { draftConfig = draftConfig.copy(defaultLanguage = "ar") })
                            AdminFilterPill(label = "Default: English", selected = draftConfig.defaultLanguage == "en", onClick = { draftConfig = draftConfig.copy(defaultLanguage = "en") })
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val isSuperAdmin = currentRole.canControlGlobalFeatures
                        AdminSwitchRow(
                            label = L10n.pick(lang, "تفعيل وضع الصيانة الشامل (Maintenance Mode)", "Enable Global Maintenance Mode"),
                            checked = draftConfig.maintenanceMode,
                            enabled = isSuperAdmin,
                            onCheckedChange = { draftConfig = draftConfig.copy(maintenanceMode = it) }
                        )
                        if (draftConfig.maintenanceMode) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = draftConfig.maintenanceMessageAr,
                                onValueChange = { draftConfig = draftConfig.copy(maintenanceMessageAr = it) },
                                label = { Text("رسالة الصيانة (عربي)") },
                                enabled = isSuperAdmin,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = draftConfig.maintenanceMessageEn,
                                onValueChange = { draftConfig = draftConfig.copy(maintenanceMessageEn = it) },
                                label = { Text("Maintenance Message (EN)") },
                                enabled = isSuperAdmin,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (isSuperAdmin) {
                            Spacer(modifier = Modifier.height(10.dp))
                            if (!liveConfig.maintenanceMode) {
                                Button(
                                    onClick = {
                                        val locked = draftConfig.copy(maintenanceMode = true)
                                        draftConfig = locked
                                        adminViewModel.saveGlobalConfig(locked)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_enable_maintenance_lock_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AdminPalette.AccentRose,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "تفعيل الصيانة وقفل التطبيق الآن على جميع النسخ",
                                            "Activate Maintenance & Lock ALL Versions Now"
                                        ),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val unlocked = draftConfig.copy(
                                            maintenanceMode = false,
                                            forceUpdateEnabled = false,
                                            minSupportedVersion = "1.0.0"
                                        )
                                        draftConfig = unlocked
                                        adminViewModel.saveGlobalConfig(unlocked)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_disable_maintenance_lock_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AdminPalette.AccentEmerald,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "إيقاف الصيانة وفتح التطبيق للجميع الآن",
                                            "End Maintenance & Unlock App for Everyone"
                                        ),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Surgical Per-Section Kill-Switch Board
                item(key = "admin_surgical_kill_switch_board") {
                    AdminSurgicalKillSwitchCard(
                        draftConfig = draftConfig,
                        isSuperAdmin = currentRole.canControlGlobalFeatures,
                        onDraftChange = { draftConfig = it },
                        onPublishNow = { updated ->
                            onRequireMfa {
                                adminViewModel.saveGlobalConfig(updated)
                            }
                        }
                    )
                }

                // Emergency Global Low-Data Lite Mode
                item(key = "admin_low_data_lite_mode") {
                    AdminLowDataLiteModeCard(
                        draftConfig = draftConfig,
                        isSuperAdmin = currentRole.canControlGlobalFeatures,
                        onDraftChange = { draftConfig = it },
                        onPublishNow = { updated ->
                            onRequireMfa {
                                adminViewModel.saveGlobalConfig(updated)
                            }
                        }
                    )
                }

                // Mandatory Telegram Force Update Gate (https://t.me/Noor_ui)
                item {
                    val isSuperAdmin = currentRole.canControlGlobalFeatures
                    AdminPanelCard(
                        accentBorder = if (draftConfig.forceUpdateEnabled) AdminPalette.AccentAmber else AdminPalette.AccentCyan.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "التحديث الإجباري وقناة تيليجرام (t.me/Noor_ui)",
                                    "Mandatory Telegram Force Update Gate"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = AdminPalette.GoldLuxe,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(AdminPalette.AccentCyan.copy(alpha = 0.22f))
                                    .border(1.dp, AdminPalette.AccentCyan, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = NoorPlatformConstants.APP_VERSION_TAG,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AdminPalette.AccentCyan
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "الإصدار المثبّت حالياً: ${NoorPlatformConstants.APP_VERSION_TAG} — أي هاتف يحمل نسخة أقدم من «أقل إصدار مسموح» تظهر له شاشة التحديث، وبمجرد تثبيت النسخة الجديدة تختفي شاشة التحديث تلقائياً بالكامل بدون أي تدخّل منك ✓",
                                "Current build: ${NoorPlatformConstants.APP_VERSION_TAG} — older APKs below Min Version are blocked, and once a user installs the updated version the gate disappears automatically with zero admin action ✓"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (isSuperAdmin) {
                            val currentSegs = remember { AppVersionGate.parseVersionSegments(NoorPlatformConstants.APP_VERSION_NAME) }
                            val major = currentSegs.getOrElse(0) { 4 }
                            val minor = currentSegs.getOrElse(1) { 2 }
                            val patch = currentSegs.getOrElse(2) { 7 }
                            val dynamicVersionChips = remember(major, minor, patch) {
                                listOfNotNull(
                                    if (patch > 0) "$major.$minor.${patch - 1}" else null,
                                    "$major.$minor.$patch",
                                    "$major.$minor.${patch + 1}",
                                    "$major.${minor + 1}.0"
                                )
                            }
                            Button(
                                onClick = {
                                    val locked = draftConfig.copy(
                                        minSupportedVersion = NoorPlatformConstants.APP_VERSION_NAME,
                                        forceUpdateEnabled = true,
                                        updateChannelUrl = draftConfig.updateChannelUrl.ifBlank { NoorPlatformConstants.DEFAULT_UPDATE_CHANNEL_URL }
                                    )
                                    draftConfig = locked
                                    adminViewModel.saveGlobalConfig(locked)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_lock_older_versions_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AdminPalette.AccentCyan)
                            ) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "قفل النسخ الأقدم من ${NoorPlatformConstants.APP_VERSION_TAG} (يُفتح تلقائياً بعد التحديث)",
                                        "Require ${NoorPlatformConstants.APP_VERSION_TAG}+ (Auto-Unlocks After Update)"
                                    ),
                                    color = Color(0xFF031426),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val lockedAll = draftConfig.copy(
                                        maintenanceMode = true,
                                        forceUpdateEnabled = true,
                                        minSupportedVersion = "99.0.0",
                                        updateChannelUrl = draftConfig.updateChannelUrl.ifBlank { NoorPlatformConstants.DEFAULT_UPDATE_CHANNEL_URL }
                                    )
                                    draftConfig = lockedAll
                                    adminViewModel.saveGlobalConfig(lockedAll)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_lock_all_versions_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AdminPalette.AccentRose,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "قفل التطبيق بالكامل لجميع النسخ (لا يُفتح أبداً لأي نسخة)",
                                        "Total App Lock for ALL Versions (Blocks Old & New Builds)"
                                    ),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(dynamicVersionChips) { ver ->
                                    AdminFilterPill(
                                        label = "v$ver",
                                        selected = AppVersionGate.normalizeVersionString(draftConfig.minSupportedVersion) == ver,
                                        onClick = { draftConfig = draftConfig.copy(minSupportedVersion = ver) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        AdminSwitchRow(
                            label = L10n.pick(
                                lang,
                                "تفعيل التحديث الإجباري للنسخ الأقدم فقط (يختفي تلقائياً بعد التحديث)",
                                "Force Update Older Versions Only (Auto-Dismisses Once Updated)"
                            ),
                            checked = draftConfig.forceUpdateEnabled,
                            enabled = isSuperAdmin,
                            onCheckedChange = { enabled ->
                                val nextMin = if (enabled) {
                                    AppVersionGate.normalizeVersionString(draftConfig.minSupportedVersion)
                                        .ifBlank { NoorPlatformConstants.APP_VERSION_NAME }
                                } else {
                                    "1.0.0"
                                }
                                draftConfig = draftConfig.copy(
                                    forceUpdateEnabled = enabled,
                                    minSupportedVersion = nextMin
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draftConfig.minSupportedVersion,
                                onValueChange = { draftConfig = draftConfig.copy(minSupportedVersion = it) },
                                label = { Text(L10n.pick(lang, "أقل إصدار (v)", "Min Version (v)")) },
                                prefix = { Text("v", fontWeight = FontWeight.Bold, color = AdminPalette.GoldLuxe) },
                                placeholder = { Text(NoorPlatformConstants.APP_VERSION_NAME) },
                                singleLine = true,
                                enabled = isSuperAdmin,
                                modifier = Modifier.weight(0.42f).testTag("admin_min_version_input")
                            )
                            OutlinedTextField(
                                value = draftConfig.updateChannelUrl,
                                onValueChange = { draftConfig = draftConfig.copy(updateChannelUrl = it) },
                                label = { Text(L10n.pick(lang, "رابط قناة تيليجرام", "Telegram Channel URL")) },
                                placeholder = { Text("https://t.me/Noor_ui") },
                                singleLine = true,
                                enabled = isSuperAdmin,
                                modifier = Modifier.weight(0.58f).testTag("admin_telegram_url_input")
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = draftConfig.updateMessageAr,
                            onValueChange = { draftConfig = draftConfig.copy(updateMessageAr = it) },
                            label = { Text(L10n.pick(lang, "رسالة التحديث الإجباري (عربي)", "Force Update Message (AR)")) },
                            minLines = 2,
                            enabled = isSuperAdmin,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = draftConfig.updateMessageEn,
                            onValueChange = { draftConfig = draftConfig.copy(updateMessageEn = it) },
                            label = { Text(L10n.pick(lang, "رسالة التحديث الإجباري (إنجليزي)", "Force Update Message (EN)")) },
                            minLines = 2,
                            enabled = isSuperAdmin,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isSuperAdmin) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val normalizedMin = AppVersionGate.normalizeVersionString(draftConfig.minSupportedVersion)
                                            .ifBlank { NoorPlatformConstants.APP_VERSION_NAME }
                                        val saved = draftConfig.copy(
                                            minSupportedVersion = normalizedMin,
                                            updateChannelUrl = AppVersionGate.resolveSafeUpdateUrl(draftConfig.updateChannelUrl)
                                        )
                                        draftConfig = saved
                                        adminViewModel.saveGlobalConfig(saved)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("admin_save_force_update_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = L10n.pick(lang, "حفظ ونشر التحديث", "Save & Publish"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val unlockedAll = draftConfig.copy(
                                            forceUpdateEnabled = false,
                                            minSupportedVersion = "1.0.0",
                                            maintenanceMode = false
                                        )
                                        draftConfig = unlockedAll
                                        adminViewModel.saveGlobalConfig(unlockedAll)
                                    },
                                    modifier = Modifier
                                        .height(46.dp)
                                        .testTag("admin_disable_force_update_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = L10n.pick(lang, "إيقاف القفل", "Unlock All"),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Visual, Color Palette, Glass Opacity & Effects Studio
                item {
                    val isSuperAdmin = currentRole.canControlGlobalFeatures
                    AdminPanelCard(accentBorder = AdminPalette.AccentCyan.copy(alpha = 0.6f)) {
                        Text(
                            text = L10n.pick(lang, "استوديو الألوان والشفافية والمؤثرات الحية", "Live Colors, Glass Transparency & Effects Studio"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminPalette.AccentCyan
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "تحكّم مباشر بألوان التطبيق، درجة شفافية الزجاج السائل، والمؤثرات البصرية لجميع المستخدمين",
                                "Live control over app colors, Liquid Glass opacity, and visual effects across NOOR"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = L10n.pick(lang, "لوحة الألوان الملكية (١٠ ثيمات حية)", "Royal Theme Palette (10 Live Presets)"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(NoorThemePreset.entries) { preset ->
                                val selected = draftConfig.themePreset.equals(preset.key, ignoreCase = true)
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) preset.swatchPrimary.copy(alpha = 0.25f)
                                            else Color.White.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            width = if (selected) 1.6.dp else 1.dp,
                                            color = if (selected) preset.swatchAccent else Color.White.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable(enabled = isSuperAdmin) {
                                            draftConfig = draftConfig.copy(themePreset = preset.key)
                                            AdminConsoleDesignPrefs.setLocalAppVisualOverride(
                                                context = context,
                                                themeKey = preset.key,
                                                shapeKey = draftConfig.uiShapeStyle
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("admin_app_theme_${preset.key}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(preset.swatchPrimary, preset.swatchAccent))
                                            )
                                            .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = L10n.pick(lang, preset.labelAr, preset.labelEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else AdminPalette.TextSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = L10n.pick(lang, "هندسة وشكل بطاقات التطبيق (٤ أشكال)", "App UI Shape Geometry (4 Live Styles)"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(NoorShapeStyle.entries, key = { it.key }) { style ->
                                val selected = draftConfig.uiShapeStyle.equals(style.key, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(style.cardShape)
                                        .background(
                                            if (selected) AdminPalette.AccentCyan.copy(alpha = 0.22f)
                                            else Color.White.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) AdminPalette.AccentCyan else Color.White.copy(alpha = 0.16f),
                                            shape = style.cardShape
                                        )
                                        .clickable(enabled = isSuperAdmin) {
                                            draftConfig = draftConfig.copy(uiShapeStyle = style.key)
                                            AdminConsoleDesignPrefs.setLocalAppVisualOverride(
                                                context = context,
                                                themeKey = draftConfig.themePreset,
                                                shapeKey = style.key
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("admin_app_shape_${style.key}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(style.cardShape)
                                            .background(AdminPalette.GoldLuxe.copy(alpha = 0.28f))
                                            .border(1.2.dp, AdminPalette.GoldLuxe, style.cardShape)
                                    )
                                    Column {
                                        Text(
                                            text = L10n.pick(lang, style.labelAr, style.labelEn),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else AdminPalette.TextPrimary
                                        )
                                        Text(
                                            text = L10n.pick(lang, style.descAr, style.descEn),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AdminPalette.TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val opacityPct = (draftConfig.glassOpacity * 100).roundToInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.pick(lang, "شفافية بطاقات الزجاج السائل", "Liquid Glass Opacity"),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            AdminStatusBadge(label = "$opacityPct%", color = AdminPalette.AccentCyan)
                        }
                        Slider(
                            value = draftConfig.glassOpacity.toFloat().coerceIn(0.45f, 1.0f),
                            onValueChange = { draftConfig = draftConfig.copy(glassOpacity = it.toDouble()) },
                            valueRange = 0.45f..1.0f,
                            enabled = isSuperAdmin,
                            colors = SliderDefaults.colors(
                                thumbColor = AdminPalette.AccentCyan,
                                activeTrackColor = AdminPalette.AccentCyan
                            )
                        )

                        val intensityPct = (draftConfig.effectsIntensity * 100).roundToInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.pick(lang, "قوة وسطوع المؤثرات الضوئية", "Atmospheric Effects Intensity"),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            AdminStatusBadge(label = "$intensityPct%", color = AdminPalette.GoldLuxe)
                        }
                        Slider(
                            value = draftConfig.effectsIntensity.toFloat().coerceIn(0.2f, 1.5f),
                            onValueChange = { draftConfig = draftConfig.copy(effectsIntensity = it.toDouble()) },
                            valueRange = 0.2f..1.5f,
                            enabled = isSuperAdmin,
                            colors = SliderDefaults.colors(
                                thumbColor = AdminPalette.GoldLuxe,
                                activeTrackColor = AdminPalette.GoldLuxe
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        AdminSwitchRow(
                            label = L10n.pick(lang, "شاشة الفتح ثلاثية الأبعاد (3D Splash)", "3D Launch Splash Animation"),
                            checked = draftConfig.effects3DSplashEnabled,
                            enabled = isSuperAdmin,
                            onCheckedChange = { draftConfig = draftConfig.copy(effects3DSplashEnabled = it) }
                        )
                    }
                }

                // Live Dual-Phone Night & Day Theme Preview Studio with 1-Tap Revert & Publish
                item(key = "admin_dual_phone_theme_preview") {
                    val isSuperAdmin = currentRole.canControlGlobalFeatures
                    AdminDualPhoneThemePreviewCard(
                        draftConfig = draftConfig,
                        liveConfig = liveConfig,
                        isSuperAdmin = isSuperAdmin,
                        onRevertToLive = {
                            draftConfig = liveConfig
                            AdminConsoleDesignPrefs.setLocalAppVisualOverride(
                                context = context,
                                themeKey = liveConfig.themePreset,
                                shapeKey = liveConfig.uiShapeStyle
                            )
                        },
                        onPublishNow = {
                            onRequireMfa {
                                adminViewModel.saveGlobalConfig(draftConfig)
                            }
                        }
                    )
                }

                // Annual Islamic Season Astrolabe & 1-Tap Launch Packs
                item(key = "admin_season_astrolabe") {
                    AdminSeasonAstrolabeOrchestratorCard(
                        draftConfig = draftConfig,
                        isSuperAdmin = currentRole.canControlGlobalFeatures,
                        onApplyBundleDraft = { draftConfig = it },
                        onPublishBundleNow = { updated ->
                            onRequireMfa {
                                adminViewModel.saveGlobalConfig(updated)
                            }
                        }
                    )
                }

                // Super Admin Console Own Theme & Card Geometry Studio
                item(key = "admin_theme_contrast_inspector") {
                    AdminThemeContrastInspectorCard(draftConfig = draftConfig)
                }

                item {
                    val isSuperAdmin = currentRole.canControlGlobalFeatures
                    val activeAdminThemeKey = localDesign.adminThemeKey
                    val activeAdminCardKey = localDesign.adminCardStyleKey
                    val consoleColors = LocalAdminThemeColors.current

                    AdminPanelCard(accentBorder = consoleColors.accentGold.copy(alpha = 0.6f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.pick(lang, "تصميم وشكل لوحة السوبر أدمن", "Super Admin Console Design Studio"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = consoleColors.accentGold,
                                modifier = Modifier.weight(1f)
                            )
                            AdminStatusBadge(
                                label = L10n.pick(lang, "تخصيص فوري", "LIVE UI"),
                                color = consoleColors.accentPrimary
                            )
                        }
                        Text(
                            text = L10n.pick(
                                lang,
                                "اختر ثيم وشكل بطاقات لوحة التحكم نفسها (تُحفظ مشفّرة وتتزامن عبر السحابة).",
                                "Customize the Super Admin console's own color theme & card geometry (encrypted + synced)."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = consoleColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = L10n.pick(lang, "ثيم لوحة التحكم (٥ ثيمات):", "Console Palette (5 Themes):"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AdminThemePreset.entries, key = { it.key }) { preset ->
                                val selected = activeAdminThemeKey.equals(preset.key, ignoreCase = true) ||
                                    draftConfig.adminThemePreset.equals(preset.key, ignoreCase = true)
                                Column(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) preset.swatchPrimary.copy(alpha = 0.24f)
                                            else Color.White.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            width = if (selected) 1.6.dp else 1.dp,
                                            color = if (selected) preset.swatchAccent else Color.White.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable(enabled = isSuperAdmin) {
                                            draftConfig = draftConfig.copy(adminThemePreset = preset.key)
                                            AdminConsoleDesignPrefs.setAdminConsoleDesign(
                                                context = context,
                                                themeKey = preset.key,
                                                cardStyleKey = activeAdminCardKey
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("admin_console_theme_${preset.key}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(preset.swatchPrimary, preset.swatchAccent)))
                                            .border(1.2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = L10n.pick(lang, preset.labelAr, preset.labelEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else consoleColors.textSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = L10n.pick(lang, "شكل بطاقات وقوائم الإدارة:", "Console Card & Bar Geometry:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AdminCardStyle.entries, key = { it.key }) { style ->
                                val selected = activeAdminCardKey.equals(style.key, ignoreCase = true) ||
                                    draftConfig.adminCardStyle.equals(style.key, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(style.cardShape)
                                        .background(
                                            if (selected) consoleColors.accentPrimary.copy(alpha = 0.24f)
                                            else Color.White.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) consoleColors.accentGold else Color.White.copy(alpha = 0.16f),
                                            shape = style.cardShape
                                        )
                                        .clickable(enabled = isSuperAdmin) {
                                            draftConfig = draftConfig.copy(adminCardStyle = style.key)
                                            AdminConsoleDesignPrefs.setAdminConsoleDesign(
                                                context = context,
                                                themeKey = activeAdminThemeKey,
                                                cardStyleKey = style.key
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("admin_card_style_${style.key}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(style.cardShape)
                                            .background(consoleColors.accentGold.copy(alpha = 0.25f))
                                            .border(1.dp, consoleColors.accentGold, style.cardShape)
                                    )
                                    Text(
                                        text = L10n.pick(lang, style.labelAr, style.labelEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else consoleColors.textPrimary
                                    )
                                }
                            }
                        }

                        if (isSuperAdmin) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    AdminConsoleDesignPrefs.setLocalAppVisualOverride(
                                        context = context,
                                        themeKey = draftConfig.themePreset,
                                        shapeKey = draftConfig.uiShapeStyle,
                                        icon3dShapeKey = draftConfig.icon3dShapeStyle
                                    )
                                    AdminConsoleDesignPrefs.setAdminConsoleDesign(
                                        context = context,
                                        themeKey = draftConfig.adminThemePreset,
                                        cardStyleKey = draftConfig.adminCardStyle
                                    )
                                    adminViewModel.saveGlobalConfig(draftConfig)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_publish_design_btn"),
                                shape = LocalAdminCardStyle.current.pillShape
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = L10n.pick(lang, "حفظ ونشر الثيمات والأشكال فوراً", "Apply & Publish Themes & Shapes"),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Super Admin Pro Studio: External Launcher Icon Switcher, Seasonal Events, Urgent Ticker & Tajweed Controls
                item {
                    AdminProStudioCard(
                        draftConfig = draftConfig,
                        isSuperAdmin = currentRole == AdminRole.SUPER_ADMIN,
                        onUpdateDraft = { updated -> draftConfig = updated },
                        onPublishNow = { updated -> adminViewModel.saveGlobalConfig(updated) }
                    )
                }

                // Scheduled Maintenance & Release Countdown Timer
                item(key = "admin_scheduled_ops_countdown") {
                    AdminScheduledOpsCountdownCard(
                        liveConfig = liveConfig,
                        isSuperAdmin = currentRole.canControlGlobalFeatures,
                        onUpdateLiveConfig = { updated ->
                            draftConfig = updated
                            adminViewModel.saveGlobalConfig(updated)
                        }
                    )
                }

                // Dry-Run Sandbox Live Phone Preview (Ticker, Maintenance & Season Banner)
                item(key = "admin_dryrun_sandbox_preview") {
                    AdminDryRunSandboxPreviewCard(draftConfig = draftConfig)
                }

                // Live Feature Flags (Super Admin Exclusive — Complete App Control)
                item {
                    AdminPanelCard {
                        Text(
                            L10n.pick(lang, "التحكم الشامل بجميع إضافات وميزات التطبيق (Super Admin)", "Complete Application & Module Controls (Super Admin)"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val isSuperAdmin = currentRole.canControlGlobalFeatures
                        AdminSwitchRow(L10n.pick(lang, "قارئ القرآن الكريم", "Quran Reader"), draftConfig.featureQuranEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureQuranEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "صفحات مصحف المدينة المصوّرة (٦٠٤ ص)", "Madinah Mushaf Page Images"), draftConfig.featureMushafImagesEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureMushafImagesEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "المكتبة الصوتية وقائمة القراء", "Audio Library & Reciters"), draftConfig.featureAudioEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureAudioEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "قسم منظومة نور المتكاملة", "NOOR Ecosystem Hub"), draftConfig.featureEcosystemHubEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureEcosystemHubEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "الكرة الأرضية 3D للقبلة", "3D Cosmic Qibla Globe"), draftConfig.featureCosmicGlobeEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureCosmicGlobeEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "مرسم الخط الذهبي والتذهيب", "Golden Calligraphy Studio"), draftConfig.featureCalligraphyEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureCalligraphyEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "واحة السكينة الصوتية", "Acoustic Sanctuary Studio"), draftConfig.featureSanctuaryAudioEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureSanctuaryAudioEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "الأسطرلاب الإسلامي الفلكي", "Golden Islamic Astrolabe"), draftConfig.featureAstrolabeEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureAstrolabeEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "صيدلية ودواء القلوب القرآنية", "Quranic Soul Remedy"), draftConfig.featureSoulRemedyEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureSoulRemedyEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "أطلس الأنبياء والإعجاز العلمي", "25 Prophets & Cosmic Signs"), draftConfig.featureMiraclesProphetsEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureMiraclesProphetsEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "مجرة جذور القرآن 3D", "Quran Root Galaxy"), draftConfig.featureQuranUniverseEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureQuranUniverseEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "مختبر الإعراب والصرف القرآني", "I'rab & Sarf Morphology Lab"), draftConfig.featureIrabSarfEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureIrabSarfEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "بث الحرمين الشريفين المباشر", "Haramain Live Streams"), draftConfig.featureHaramainLiveEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureHaramainLiveEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "حاسبة الزكاة والمواريث الشرعية", "Zakat & Mirath Calculators"), draftConfig.featureZakatMirathEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureZakatMirathEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "متشابهات القرآن وأطلس السيرة", "Mutashabihat & Seerah Atlas"), draftConfig.featureMutashabihatSeerahEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureMutashabihatSeerahEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "نظام الحفظ والمراجعة (Hifz)", "Memorization (Hifz)"), draftConfig.featureMemorizationEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureMemorizationEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "الاستماع والتسميع والتقييم", "Listening & Recitation Assessment"), draftConfig.featureListeningAssessmentEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureListeningAssessmentEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "ختمة القرآن الكريم", "Khatmah Tracker"), draftConfig.featureKhatmahEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureKhatmahEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "تتبع الصيام", "Fasting Tracker"), draftConfig.featureFastingEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureFastingEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "الورد اليومي", "Daily Wird"), draftConfig.featureDailyWirdEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureDailyWirdEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "الإشعارات والإعلانات الرسمية", "Notifications & Announcements"), draftConfig.featureNotificationsEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureNotificationsEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "بطاقات الإعلانات الإدارية", "Administrative Ad Cards"), draftConfig.featureAdsEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureAdsEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "البحث عن المساجد", "Nearby Mosques Finder"), draftConfig.featureMosquesEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureMosquesEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "بوصلة القبلة", "Qibla Compass"), draftConfig.featureQiblaEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureQiblaEnabled = it) }
                        AdminSwitchRow(L10n.pick(lang, "التقويم الهجري", "Hijri Calendar"), draftConfig.featureCalendarEnabled, enabled = isSuperAdmin) { draftConfig = draftConfig.copy(featureCalendarEnabled = it) }
                    }
                }

                // Founder Profile Live Editor (Osama)
                item {
                    AdminPanelCard {
                        Text(L10n.pick(lang, "تحرير ملف المؤسس (أسامة)", "Founder Profile Editor (Osama)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = draftConfig.founderName,
                            onValueChange = { draftConfig = draftConfig.copy(founderName = it) },
                            label = { Text("Founder Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = draftConfig.founderTitleEn,
                            onValueChange = { draftConfig = draftConfig.copy(founderTitleEn = it) },
                            label = { Text("Title (EN)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = draftConfig.founderBioEn,
                            onValueChange = { draftConfig = draftConfig.copy(founderBioEn = it) },
                            label = { Text("Official Biography (EN)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = draftConfig.founderBioAr,
                            onValueChange = { draftConfig = draftConfig.copy(founderBioAr = it) },
                            label = { Text("السيرة الرسمية (عربي)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Official Contact Channels Editor
                item {
                    AdminPanelCard {
                        Text(L10n.pick(lang, "قنوات الدعم والتواصل الرسمية", "Official Support & Contact Channels"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = draftConfig.supportEmail,
                            onValueChange = { draftConfig = draftConfig.copy(supportEmail = it) },
                            label = { Text("Support Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = draftConfig.supportWhatsApp,
                            onValueChange = { draftConfig = draftConfig.copy(supportWhatsApp = it) },
                            label = { Text("WhatsApp Phone") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = draftConfig.supportTelegram,
                            onValueChange = { draftConfig = draftConfig.copy(supportTelegram = it) },
                            label = { Text("Telegram Phone Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                adminViewModel.saveGlobalConfig(draftConfig)
                            },
                            enabled = currentRole == AdminRole.SUPER_ADMIN,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Save, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(L10n.pick(lang, "نشر الإعدادات الحية عبر نور", "Publish Live Global Settings"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            1 -> {
                // Smart Broadcast Guard & Quiet Hours Shield
                item(key = "admin_smart_broadcast_guard") {
                    AdminSmartBroadcastGuardCard(
                        announcements = announcements,
                        adminMessages = adminMessages,
                        liveConfig = liveConfig
                    )
                }
                // Royal PNG Announcement & Greeting Poster Studio
                item(key = "admin_royal_poster_studio") {
                    AdminRoyalPosterStudioCard()
                }
                // Global Announcements Broadcast Manager
                item(key = "admin_ab_broadcast_studio") {
                    AdminAbBroadcastLabCard(
                        onPublishWinnerAnnouncement = { titleAr, titleEn, bodyAr, bodyEn ->
                            onRequireMfa {
                                adminViewModel.publishAnnouncement(
                                    titleAr = titleAr,
                                    titleEn = titleEn.ifBlank { titleAr },
                                    bodyAr = bodyAr,
                                    bodyEn = bodyEn.ifBlank { bodyAr },
                                    kind = "GENERAL",
                                    active = true
                                )
                            }
                        },
                        onPushWinnerToTicker = { textAr, textEn ->
                            onRequireMfa {
                                val next = liveConfig.copy(
                                    urgentTickerEnabled = true,
                                    urgentTickerAr = textAr,
                                    urgentTickerEn = textEn.ifBlank { textAr }
                                )
                                draftConfig = next
                                adminViewModel.saveGlobalConfig(next)
                            }
                        }
                    )
                }
                item {
                    Button(
                        onClick = { showNewAnnouncementDialog = true },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L10n.pick(lang, "بث إعلان عام جديد", "Publish Global Announcement"))
                    }
                }
                if (announcements.isEmpty()) {
                    item {
                        AdminPanelCard {
                            Text(L10n.pick(lang, "لا توجد إعلانات منشورة حالياً.", "No announcements published yet."), color = AdminPalette.TextSecondary)
                        }
                    }
                } else {
                    items(announcements, key = { it.id }) { ann ->
                        AdminPanelCard(accentBorder = if (ann.kind == "EMERGENCY") AdminPalette.AccentRose else AdminPalette.BorderSubtle) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Campaign, null, tint = AdminPalette.AccentCyan, modifier = Modifier.size(18.dp))
                                    AdminStatusBadge(label = ann.kind, color = if (ann.kind == "EMERGENCY") AdminPalette.AccentRose else AdminPalette.AccentCyan)
                                }
                                IconButton(onClick = { adminViewModel.deleteAnnouncement(ann.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = AdminPalette.AccentRose)
                                }
                            }
                            Text(L10n.pick(lang, ann.titleAr, ann.titleEn.ifBlank { ann.titleAr }), fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(L10n.pick(lang, ann.bodyAr, ann.bodyEn.ifBlank { ann.bodyAr }), style = MaterialTheme.typography.bodySmall, color = AdminPalette.TextSecondary)
                        }
                    }
                }
            }

            2 -> {
                // Support Tickets Inbox
                if (tickets.isEmpty()) {
                    item {
                        AdminPanelCard {
                            Text(L10n.pick(lang, "صندوق تذاكر الدعم فارغ حالياً.", "Support inbox is currently empty."), color = AdminPalette.TextSecondary)
                        }
                    }
                } else {
                    items(tickets, key = { it.id }) { ticket ->
                        AdminPanelCard(accentBorder = if (ticket.status == "OPEN") AdminPalette.AccentAmber.copy(alpha = 0.5f) else AdminPalette.BorderSubtle) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AdminStatusBadge(label = ticket.ticketType, color = AdminPalette.AccentIndigo)
                                AdminStatusBadge(
                                    label = ticket.status,
                                    color = if (ticket.status == "RESOLVED") AdminPalette.AccentEmerald else AdminPalette.AccentAmber
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(ticket.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${ticket.userName} · ${ticket.userEmail}", style = MaterialTheme.typography.labelSmall, color = AdminPalette.AccentCyan)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(ticket.message, style = MaterialTheme.typography.bodySmall, color = AdminPalette.TextSecondary)
                            if (ticket.adminReply.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Admin Reply: ${ticket.adminReply}", style = MaterialTheme.typography.labelSmall, color = AdminPalette.AccentEmerald)
                            }
                            if (currentRole.canManageSupport) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { replyingTicket = ticket },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Reply, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(L10n.pick(lang, "رد / تحديث الحالة", "Reply & Update"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // New Announcement Dialog
    if (showNewAnnouncementDialog) {
        var titleAr by remember { mutableStateOf("") }
        var titleEn by remember { mutableStateOf("") }
        var bodyAr by remember { mutableStateOf("") }
        var bodyEn by remember { mutableStateOf("") }
        var kind by remember { mutableStateOf("GENERAL") }

        AlertDialog(
            onDismissRequest = { showNewAnnouncementDialog = false },
            title = { Text(L10n.pick(lang, "بث إعلان عام", "Publish Global Announcement")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("GENERAL", "ISLAMIC_EVENT", "APP_UPDATE", "EMERGENCY")) { k ->
                            AdminFilterPill(label = k, selected = kind == k, onClick = { kind = k })
                        }
                    }
                    OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text("العنوان (عربي)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (EN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bodyAr, onValueChange = { bodyAr = it }, label = { Text("المحتوى (عربي)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bodyEn, onValueChange = { bodyEn = it }, label = { Text("Body (EN)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (titleAr.isNotBlank() || titleEn.isNotBlank()) {
                        adminViewModel.publishAnnouncement(
                            titleAr = titleAr.ifBlank { titleEn },
                            titleEn = titleEn.ifBlank { titleAr },
                            bodyAr = bodyAr.ifBlank { bodyEn },
                            bodyEn = bodyEn.ifBlank { bodyAr },
                            kind = kind
                        )
                        showNewAnnouncementDialog = false
                    }
                }) {
                    Text(L10n.pick(lang, "نشر", "Publish"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewAnnouncementDialog = false }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }

    // Support Ticket Reply Dialog
    replyingTicket?.let { ticket ->
        var replyDraft by remember(ticket) { mutableStateOf(ticket.adminReply) }
        var statusDraft by remember(ticket) { mutableStateOf(if (ticket.status == "OPEN") "IN_PROGRESS" else ticket.status) }
        AlertDialog(
            onDismissRequest = { replyingTicket = null },
            title = { Text(L10n.pick(lang, "الرد على تذكرة الدعم", "Reply to Support Ticket")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ticket.subject, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OPEN", "IN_PROGRESS", "RESOLVED").forEach { st ->
                            AdminFilterPill(label = st, selected = statusDraft == st, onClick = { statusDraft = st })
                        }
                    }
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it },
                        label = { Text(L10n.pick(lang, "رد فريق الدعم", "Admin Reply")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    adminViewModel.replySupportTicket(ticket.id, statusDraft, replyDraft)
                    replyingTicket = null
                }) {
                    Text(L10n.pick(lang, "إرسال الرد", "Save Reply"))
                }
            },
            dismissButton = {
                TextButton(onClick = { replyingTicket = null }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }
}

@Composable
internal fun AdminSwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) AdminPalette.TextPrimary else AdminPalette.TextMuted,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}
