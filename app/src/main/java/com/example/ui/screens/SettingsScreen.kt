package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.BiometricCapability
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerName
import com.example.domain.model.QuranReciter
import com.example.domain.model.ThemeMode
import com.example.audio.AdhanCatalog
import com.example.notifications.NoorNotificationHelper
import com.example.security.NoorBiometricLockManager
import com.example.shortcuts.NoorShortcutManager
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.NoorSectionHeader
import com.example.ui.components.NoorUserAvatar
import com.example.ui.components.OfflinePackManagerCard
import com.example.ui.components.SecurityAuditDialog
import com.example.ui.components.SpiritualRemindersStudioSection
import com.example.ui.components.UserThemeStudioSection
import com.example.data.cloud.AppVersionGate
import com.example.data.cloud.NoorPlatformConstants
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.LocalNoorColors
import com.example.util.AppApkShareHelper
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit,
    onOpenPrayers: () -> Unit,
    onOpenFounderProfile: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminCenter: () -> Unit,
    onOpenAdhanSettings: () -> Unit = {},
    onOpenOfflineAdmin: () -> Unit = {},
    onOpenEcosystemHub: () -> Unit = {},
    onOpenAppGuide: () -> Unit = {},
    onOpenCertificatesStudio: () -> Unit = {},
    onOpenSunnahReminders: () -> Unit = {},
    onOpenShareInvite: () -> Unit = {},
    onOpenSharedKhatm: () -> Unit = {},
    onOpenSpiritualWrapped: () -> Unit = {},
    onOpenLockScreenCalligraphy: () -> Unit = {},
    onOpenKhushuMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val currentUserProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val resolvedRole by viewModel.resolvedAdminRole.collectAsStateWithLifecycle()
    val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
    val noorColors = LocalNoorColors.current

    var showResetConfirm by remember { mutableStateOf(false) }
    var showEditProfileNameDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showSecurityAuditDialog by remember { mutableStateOf(false) }
    var isPreparingApkShare by remember { mutableStateOf(false) }
    var showExportPassphraseDialog by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf("") }
    var pendingEncryptedRestorePayload by remember { mutableStateOf<String?>(null) }
    var restorePassphraseInput by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker for custom profile avatar
    val pickAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.setCustomAvatarUri(uri.toString())
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.sendTestNotification()
    }

    // Zero-permission Storage Access Framework Encrypted Backup Export
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val pass = pendingExportPassphrase
        pendingExportPassphrase = ""
        if (uri != null) {
            scope.launch {
                val encryptedJson = viewModel.buildEncryptedBackup(pass)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(encryptedJson.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    // Zero-permission Storage Access Framework Encrypted Backup Restore
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!raw.isNullOrBlank()) {
                    if (viewModel.requiresBackupPassphrase(raw)) {
                        restorePassphraseInput = ""
                        pendingEncryptedRestorePayload = raw
                    } else {
                        viewModel.restoreBackupJson(raw)
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NoorScreenHeader(
                title = L10n.pick(
                    lang,
                    "الإعدادات (${com.example.data.cloud.NoorPlatformConstants.APP_VERSION_TAG})",
                    "Settings (${com.example.data.cloud.NoorPlatformConstants.APP_VERSION_TAG})"
                ),
                subtitle = L10n.pick(lang, "الحساب، اللغة، القارئ، التنبيهات، الدعم والخصوصية", "Account, language, reciter, alerts, support & privacy"),
                onBack = onBack
            )
        }

        // NOOR 3.0 Signed-In Google Account + Photo + Editable Display Name + Role + Sign Out
        item {
            val effectiveAvatarUrl = prefs.customAvatarUri.ifBlank {
                currentUser?.photoUrl?.toString().orEmpty()
            }
            val effectiveDisplayName = prefs.userName.ifBlank {
                currentUserProfile?.displayName.orEmpty().ifBlank {
                    currentUser?.displayName.orEmpty()
                }
            }.ifBlank {
                L10n.pick(lang, "حساب نور الموثّق", "Verified NOOR Account", "Tasdiqlangan NOOR hisobi")
            }

            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp), goldBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        NoorUserAvatar(
                            photoUrl = effectiveAvatarUrl,
                            displayName = effectiveDisplayName,
                            size = 56.dp,
                            showEditBadge = true,
                            contentDescription = L10n.pick(lang, "تغيير صورة الحساب", "Change Profile Photo", "Profil rasmini o'zgartirish"),
                            onClick = {
                                pickAvatarLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("settings_user_avatar")
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val isVerified = currentUserProfile?.verified == true
                            val verifiedLabel = currentUserProfile?.verifiedBadgeLabel.orEmpty()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = effectiveDisplayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isVerified) {
                                    val verifiedTint = if (noorColors.isDark) {
                                        androidx.compose.ui.graphics.Color(0xFF38BDF8)
                                    } else {
                                        androidx.compose.ui.graphics.Color(0xFF0284C7)
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = L10n.pick(lang, "حساب موثّق", "Verified Account"),
                                        tint = verifiedTint,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .testTag("settings_user_verified_badge")
                                    )
                                }
                                IconButton(
                                    onClick = { showEditProfileNameDialog = true },
                                    modifier = Modifier.testTag("settings_edit_name_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = L10n.pick(lang, "تغيير الاسم", "Change Name", "Ismni o'zgartirish"),
                                        tint = noorColors.goldAccent
                                    )
                                }
                            }
                            if (isVerified) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "✓ ${verifiedLabel.ifBlank { "حساب موثّق رسمياً من إدارة نور" }}",
                                        "✓ ${verifiedLabel.ifBlank { "Officially Verified NOOR Account" }}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (noorColors.isDark) androidx.compose.ui.graphics.Color(0xFF38BDF8) else androidx.compose.ui.graphics.Color(0xFF0284C7)
                                )
                            }
                            Text(
                                text = "${currentUser?.email ?: ""} · ${L10n.pick(lang, resolvedRole.labelAr, resolvedRole.labelEn)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "اضغط على الصورة لتغييرها أو القلم لتعديل اسمك",
                                    "Tap photo to update avatar or pencil to edit name",
                                    "Rasmni o'zgartirish uchun ustiga, ism uchun qalamga bosing"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.goldAccent
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.signOut(context) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("settings_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "خروج", "Sign Out"), style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (resolvedRole.isPrivileged) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenAdminCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_open_admin_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "فتح مركز تحكم المالك (Super Admin)", "Open Super Admin Control Center"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // NOOR 3D Animation & Visual Effects Studio (Prominent right below Account card)
        item(key = "settings_3d_effects_studio_card") {
            val allEffectsActive = prefs.effects3dLaunchEnabled &&
                prefs.effects3dTransitionsEnabled &&
                prefs.effects3dCardsEnabled &&
                prefs.effectsGoldShimmerEnabled &&
                prefs.effects3dHeroParallaxEnabled &&
                prefs.effectsCelebrationsEnabled &&
                prefs.effectsGlassRefractionEnabled &&
                prefs.effects3dFloatingTilesEnabled &&
                prefs.effectsHolographicBordersEnabled &&
                prefs.effects3dScrollRevealEnabled

            LiquidGlassCard(
                strong = true,
                goldBorder = true,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("settings_3d_effects_studio_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = noorColors.goldAccent
                    )
                    Text(
                        text = L10n.pick(lang, "استوديو المؤثرات والأنيميشن 3D ✨", "3D Animation & Visual Effects Studio ✨"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = noorColors.goldAccent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                // Master Switch: Enable/Disable All 3D & Atmospheric Effects
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "تفعيل كل المؤثرات والأنيميشن 3D", "Enable All 3D & Visual Effects"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "تشغيل أو إطفاء جميع المؤثرات البصرية بضغطة واحدة للوضع الهادئ",
                                "One-tap master toggle for all 3D motion & glowing effects"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = allEffectsActive,
                        onCheckedChange = { viewModel.setAllVisualEffectsEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_all_effects")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = L10n.pick(lang, "درجة قوة المؤثرات 3D والإضاءة", "3D Visual Intensity Level"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "هادئ", "Soft"),
                        selected = prefs.effectsIntensityScale <= 0.75f,
                        onClick = { viewModel.setEffectsIntensityScale(0.6f) },
                        modifier = Modifier.weight(1f).testTag("settings_intensity_soft")
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "قوي", "Strong"),
                        selected = prefs.effectsIntensityScale in 0.76f..1.29f,
                        onClick = { viewModel.setEffectsIntensityScale(1.1f) },
                        modifier = Modifier.weight(1f).testTag("settings_intensity_balanced")
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "خرافي 3D", "Ultra 3D"),
                        selected = prefs.effectsIntensityScale >= 1.30f,
                        onClick = { viewModel.setEffectsIntensityScale(1.45f) },
                        modifier = Modifier.weight(1f).testTag("settings_intensity_ultra")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live Preview Trigger for 3D Launch Intro Animation
                OutlinedButton(
                    onClick = { viewModel.triggerReplay3dLaunchSplash() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_replay_3d_splash_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "معاينة وتشغيل أنيميشن الدخول 3D الآن ✨",
                            "Preview 3D Launch Intro Animation Now"
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3D App Launch Splash Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "أنيميشن الدخول السينمائي 3D", "3D Cinematic Launch Intro"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "ميدالية 3D مع حلقات الإسطرلاب ونجوم العمق عند فتح التطبيق",
                                "Rotating 3D medallion, astrolabe gimbal rings & warp stars on launch"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effects3dLaunchEnabled,
                        onCheckedChange = { viewModel.setEffects3dLaunchEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_3d_launch")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                // 3D Depth Screen Transitions Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "انتقالات الشاشات بالعمق 3D", "3D Depth Screen Transitions"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "انزلاق وتكبير ثلاثي الأبعاد عند التنقّل بين الصفحات",
                                "Smooth depth zoom & spatial slide when navigating screens"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effects3dTransitionsEnabled,
                        onCheckedChange = { viewModel.setEffects3dTransitionsEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_3d_transitions")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                // 3D Interactive Card Tilt Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "تفاعل وإمالة البطاقات 3D", "3D Interactive Card Tilt"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "انحناء مجسّم وارتداد مرن عند لمس البطاقات الزجاجية",
                                "Perspective tilt & spring depth press physics on Liquid Glass cards"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effects3dCardsEnabled,
                        onCheckedChange = { viewModel.setEffects3dCardsEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_3d_cards")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                // Liquid-Gold Specular Shimmer Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "بريق الذهب المتحرّك على البطاقات", "Liquid-Gold Card Shimmer"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "لمعان ذهبي عابر فوق البطاقات المميزة وإطاراتها",
                                "Sweep of liquid-gold specular glare across hero & gold cards"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effectsGoldShimmerEnabled,
                        onCheckedChange = { viewModel.setEffectsGoldShimmerEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_gold_shimmer")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                // 3D Hero Card Parallax & Touch Tilt Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "عمق وإمالة 3D بحركة الهاتف", "3D Gyro Parallax & Tilt"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "تفاعل ثلاثي الأبعاد مع ميلان هاتفك في بطاقة الصلاة والقبلة (يمكن إطفاؤه)",
                                "Live 3D tilt depth driven by phone motion on Hero & Qibla (toggleable)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effects3dHeroParallaxEnabled,
                        onCheckedChange = { viewModel.setEffects3dHeroParallaxEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_3d_hero_parallax")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                // Toggleable Sky Harmony (3 independent controls: App Background, Prayer Card Gradient, Live Night Moon)
                val skyCtx = androidx.compose.ui.platform.LocalContext.current
                com.example.ui.components.NoorSkyHarmonyStore.ensureLoaded(skyCtx)
                val skyHarmonyOn by com.example.ui.components.NoorSkyHarmonyStore.enabled.collectAsStateWithLifecycle()
                val cardHarmonyOn by com.example.ui.components.NoorSkyHarmonyStore.cardGradientEnabled.collectAsStateWithLifecycle()
                val liveMoonOn by com.example.ui.components.NoorSkyHarmonyStore.moonEnabled.collectAsStateWithLifecycle()
                val settingsLunar = remember {
                    com.example.domain.astronomy.LunarAstronomyEngine.computeLunarPhase(System.currentTimeMillis())
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "تناغم خلفية التطبيق مع الشمس", "Solar Sky Background"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "تغيّر تدريجي هادئ للجزء العلوي من الخلفية على أساس الزمرد الأخضر",
                                "Gentle top ambient shift over pure emerald across prayer phases"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = skyHarmonyOn,
                        onCheckedChange = { com.example.ui.components.NoorSkyHarmonyStore.setEnabled(skyCtx, it) },
                        modifier = Modifier.testTag("settings_toggle_sky_harmony")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "تدرج بطاقة مواقيت الصلاة", "Prayer Card Gradient"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "تغيّر ألوان بطاقة الصلاة القادمة تلقائياً مع كل صلاة (عند الإطفاء تبقى زمردية)",
                                "Dynamic prayer-time palette on the hero card (Off = pure emerald)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = cardHarmonyOn,
                        onCheckedChange = { com.example.ui.components.NoorSkyHarmonyStore.setCardGradientEnabled(skyCtx, it) },
                        modifier = Modifier.testTag("settings_toggle_sky_harmony_card")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "القمر الحي الليلي في بطاقة الصلاة", "Live Astronomical Moon"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "يظهر ليلاً فقط (الفجر والعشاء) — الطور الآن: ${settingsLunar.phaseNameAr} (${settingsLunar.illuminationPercent.toInt()}%)",
                                "Night only (Fajr & Isha) — Now: ${settingsLunar.phaseNameEn} (${settingsLunar.illuminationPercent.toInt()}%)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = liveMoonOn,
                        onCheckedChange = { com.example.ui.components.NoorSkyHarmonyStore.setMoonEnabled(skyCtx, it) },
                        modifier = Modifier.testTag("settings_toggle_sky_harmony_moon")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                // 3D Starbursts & Milestone Celebrations Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "شرارات الذكر والاحتفالات 3D", "3D Dhikr Starbursts & Celebrations"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "انفجار نجوم ذهبية عند كل تسبيحة واحتفالات إتمام الأهداف",
                                "Golden star bursts on Dhikr taps and goal milestone celebrations"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effectsCelebrationsEnabled,
                        onCheckedChange = { viewModel.setEffectsCelebrationsEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_celebrations")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "انكسار الضوء والزجاج السائل ✨", "Liquid Glass Refraction ✨"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "لمعان بلوري ناعم على حواف البطاقات الزجاجية",
                                "Subtle crystal edge shimmer & soft luminous glow on glass cards"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effectsGlassRefractionEnabled,
                        onCheckedChange = { viewModel.setEffectsGlassRefractionEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_glass_refraction")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "بروز وعمق الأيقونات 3D العائمة", "3D Floating Icon Depth & Glow"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "هالة عمق وبريق ثلاثي الأبعاد حول أيقونات المزايا والوصول السريع",
                                "Subtle 3D depth halo & luminous bevel behind quick tiles and feature icons"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effects3dFloatingTilesEnabled,
                        onCheckedChange = { viewModel.setEffects3dFloatingTilesEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_3d_floating_tiles")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "إطارات الماس الهولوغرافية 3D ✨", "Holographic Crystal Rim Borders ✨"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "هالة متلألئة ثلاثية الألوان تدور بنعومة على حواف البطاقات المميزة",
                                "Subtle iridescent emerald-gold-sky prism gleam orbiting gold-framed cards"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effectsHolographicBordersEnabled,
                        onCheckedChange = { viewModel.setEffectsHolographicBordersEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_holographic_borders")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "دخول البطاقات بالمنظور 3D", "3D Perspective Card Reveal"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "انسياب وبروز مجسّم للبطاقات عند ظهورها في الشاشة",
                                "Smooth 3D depth tilt & spring reveal as cards enter screen"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.effects3dScrollRevealEnabled,
                        onCheckedChange = { viewModel.setEffects3dScrollRevealEnabled(it) },
                        modifier = Modifier.testTag("settings_toggle_3d_scroll_reveal")
                    )
                }
            }
        }

        // Smart Launch & Growth Tools (Always available in Settings even when hidden from Home Screen)
        item {
            LiquidGlassCard(
                goldBorder = true,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("settings_growth_tools_card")
            ) {
                Text(
                    text = L10n.pick(lang, "دليل نور، الختمة، الشهادات والودجت ✨", "Guide, Khatm, Certificates & Widget ✨"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_toggle_home_discovery_hub"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "إظهار هذه البطاقة في الشاشة الرئيسية", "Show this card on Home Screen"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "إخفاؤها من الشاشة الرئيسية لا يخفيها من هنا في قائمة الإعدادات",
                                "Hiding from Home keeps all tools permanently available here"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.homeConfig.showDiscoveryHub,
                        onCheckedChange = { enabled ->
                            viewModel.setHomeDashboardConfig(prefs.homeConfig.copy(showDiscoveryHub = enabled))
                        }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_toggle_compact_home"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = L10n.pick(lang, "الوضع المختصر للشاشة الرئيسية", "Compact Home Screen Mode"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "يُبقي الصلاة والقبلة والوصول السريع وآية اليوم فقط ويخفي البطاقات الإضافية",
                                "Shows essentials only (Prayer, Quick Access & Daily Ayah)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.homeConfig.compactMode,
                        onCheckedChange = { enabled ->
                            viewModel.setHomeDashboardConfig(prefs.homeConfig.copy(compactMode = enabled))
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenKhushuMode,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_khushu_mode_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsOff, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "وضع الخشوع والمسجد (كتم المشتتات والتسبيح الصامت)", "Khushu & Mosque Focus Mode (Silent & DND)"))
                    }
                    OutlinedButton(
                        onClick = onOpenSharedKhatm,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_shared_khatm_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "غرفة الختمة الجماعية للعائلة (٣٠ جزءاً حياً)", "Live Family & Friends 30-Juz Khatm Room"))
                    }
                    OutlinedButton(
                        onClick = onOpenSpiritualWrapped,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_spiritual_wrapped_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Insights, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "التقرير الإيماني الأسبوعي والشهري (مشاركة HD)", "Weekly & Monthly Spiritual Wrapped (HD)"))
                    }
                    OutlinedButton(
                        onClick = onOpenLockScreenCalligraphy,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_lockscreen_calligraphy_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Wallpaper, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "شاشة القفل والشاشة الدائمة (OLED) وودجت التسبيح", "Lock-Screen Calligraphy, Always-On & Widget"))
                    }
                    OutlinedButton(
                        onClick = onOpenAppGuide,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_app_guide_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AutoStories, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "كيف تستخدم نور + إعادة الجولة الترحيبية", "How to Use NOOR + Replay Welcome Tour"))
                    }
                    OutlinedButton(
                        onClick = onOpenSunnahReminders,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_sunnah_reminders_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "منبّهات السنن والمواسم الذكية (٦ منبّهات)", "Smart Sunnah & Seasons Reminders (6 Alerts)"))
                    }
                    OutlinedButton(
                        onClick = onOpenCertificatesStudio,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_certificates_studio_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "شهاداتي المعتمدة (تصدر من إدارة نور 🏆)", "My Official Certificates (Admin Issued 🏆)"))
                    }
                    OutlinedButton(
                        onClick = onOpenShareInvite,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_share_invite_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "شارك نور وادعُ للخير (بطاقة + رابط + APK)", "Share NOOR for Reward (Poster + Link + APK)"))
                    }
                }
            }
        }

        // NOOR 3.0 Quick Links: Founder Profile (Osama), Contact & Support, Notification Center
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = L10n.pick(lang, "نور — المؤسس، الدعم والإعلانات", "NOOR — Founder, Support & Announcements"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenFounderProfile,
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("settings_founder_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Person, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "عن المؤسس — أسامة (Osama)", "About the Founder — Osama"))
                    }
                    OutlinedButton(
                        onClick = onOpenSupport,
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("settings_support_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.SupportAgent, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "مركز الدعم والتواصل الرسمي", "Official Contact & Support Center"))
                    }
                    OutlinedButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("settings_notifications_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(L10n.pick(lang, "مركز الإشعارات والإعلانات العامة", "Notification & Announcements Center"))
                    }
                }
            }
        }

        // 0. Account & Personal Greeting Name & Daily Goals + Preferred Reciter
        item {
            val initialName = prefs.userName.ifBlank {
                currentUserProfile?.displayName.orEmpty().ifBlank { currentUser?.displayName.orEmpty() }
            }
            var nameDraft by remember(initialName) { mutableStateOf(initialName) }
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp), goldBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Person, null, tint = noorColors.goldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(lang, "اسم الحساب والترحيب", "Account & Display Name", "Hisob va ko'rinadigan ism"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(L10n.pick(lang, "أدخل اسمك...", "Enter your name...")) }
                    )
                    Button(onClick = { viewModel.setUserName(nameDraft) }) {
                        Text(L10n.pick(lang, "حفظ", "Save"))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = L10n.pick(lang, "القارئ المفضل للقرآن الكريم", "Preferred Quran Reciter"),
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(QuranReciter.entries) { rec ->
                        LiquidGlassChip(
                            label = L10n.pick(lang, rec.nameAr, rec.nameEn),
                            selected = prefs.quranReciter == rec,
                            onClick = { viewModel.setQuranReciter(rec) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = L10n.pick(lang, "جودة البث الصوتي", "Audio Streaming Quality"),
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("64 kbps", "128 kbps", "192 kbps").forEach { q ->
                        LiquidGlassChip(
                            label = q,
                            selected = prefs.audioQualityLabel == q,
                            onClick = { viewModel.setAudioQualityLabel(q) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = L10n.pick(lang, "هدف وِرد القرآن اليومي (آيات)", "Daily Quran Goal (Ayahs)"),
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 15, 30, 50).forEach { goal ->
                        LiquidGlassChip(
                            label = "$goal",
                            selected = prefs.dailyQuranGoalVerses == goal,
                            onClick = { viewModel.setDailyGoals(goal, prefs.dailyTasbihGoal) }
                        )
                    }
                }
            }
        }

        // 1. Language & Theme
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = L10n.pick(
                        lang,
                        "اللغة (العربية / English / O'zbekcha / Русский)",
                        "Language (Arabic / English / Uzbek / Russian)",
                        "Til (O'zbekcha / العربية / English / Русский)",
                        "Язык (Русский / العربية / English / O'zbekcha)"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        LiquidGlassChip(
                            label = "العربية",
                            selected = prefs.language == AppLanguage.ARABIC,
                            onClick = { viewModel.setLanguage(AppLanguage.ARABIC) },
                            modifier = Modifier.weight(1f).testTag("lang_arabic_btn")
                        )
                        LiquidGlassChip(
                            label = "English",
                            selected = prefs.language == AppLanguage.ENGLISH,
                            onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                            modifier = Modifier.weight(1f).testTag("lang_english_btn")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        LiquidGlassChip(
                            label = "O'zbekcha",
                            selected = prefs.language == AppLanguage.UZBEK,
                            onClick = { viewModel.setLanguage(AppLanguage.UZBEK) },
                            modifier = Modifier.weight(1f).testTag("lang_uzbek_btn")
                        )
                        LiquidGlassChip(
                            label = "Русский",
                            selected = prefs.language == AppLanguage.RUSSIAN,
                            onClick = { viewModel.setLanguage(AppLanguage.RUSSIAN) },
                            modifier = Modifier.weight(1f).testTag("lang_russian_btn")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = L10n.pick(lang, "المظهر", "Appearance"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "داكن", "Dark"),
                        selected = prefs.themeMode == ThemeMode.DARK,
                        onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "فاتح", "Light"),
                        selected = prefs.themeMode == ThemeMode.LIGHT,
                        onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "النظام", "System"),
                        selected = prefs.themeMode == ThemeMode.SYSTEM,
                        onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                UserThemeStudioSection()
            }
        }

        // 2. Prayer Settings Quick Card
        item {
            LiquidGlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = onOpenPrayers
            ) {
                Text(
                    text = L10n.pick(lang, "إعدادات مواقيت الصلاة والموقع", "Prayer Times & Location"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn)} · ${L10n.pick(lang, prefs.calculationMethod.nameAr, prefs.calculationMethod.nameEn)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2b. Advanced Adhan Sound Customization Card
        item {
            val activeAdhanVoice = remember(prefs.adhanConfig.defaultVoiceId, prefs.customAdhanRecords) {
                AdhanCatalog.resolveVoice(prefs.adhanConfig.defaultVoiceId, prefs.customAdhanRecords)
            }
            LiquidGlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("settings_adhan_sound_card"),
                goldBorder = true,
                onClick = onOpenAdhanSettings
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = noorColors.goldAccent)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, "إعدادات أصوات الأذان والمؤذن", "Adhan Voice & Sound Settings"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(lang, activeAdhanVoice.nameAr, activeAdhanVoice.nameEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = onOpenAdhanSettings) {
                        Text(L10n.pick(lang, "تخصيص", "Customize"), color = noorColors.goldAccent)
                    }
                }
            }
        }

        // 2c. Offline Local Super Admin & Ecosystem Hub Card
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("settings_offline_admin_card"),
                goldBorder = true,
                onClick = onOpenOfflineAdmin
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = noorColors.goldAccent)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, "الإدارة العامة المحلية (بدون إنترنت)", "Offline Local Super Admin"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(lang, "إدارة المعرفة المحلية، الحلقات، الصلاحيات والنسخ الاحتياطي JSON", "Local RBAC, AI KB Import, Halaqat & JSON Backup"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = onOpenEcosystemHub) {
                        Text(L10n.pick(lang, "المنظومة", "Hub"), color = noorColors.goldAccent)
                    }
                }
            }
        }

        // 2d. Unified Full-Offline Pack Manager (604 Mushaf pages, Glyph DB, Core DB, Adhan voices)
        item {
            OfflinePackManagerCard(
                prefs = prefs,
                viewModel = viewModel,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // 3. Notifications & Reminders
        item {
            NoorSectionHeader(
                title = L10n.pick(lang, "الإشعارات والتنبيهات", "Notifications & Reminders"),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                SettingsToggleRow(
                    title = L10n.pick(lang, "مواقيت الصلاة في شريط الإشعارات (دائم)", "Persistent Prayer Times Bar"),
                    checked = prefs.persistentPrayerNotificationEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NoorNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.setPersistentPrayerNotificationEnabled(enabled)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = L10n.pick(lang, "التنبيه قبل الصلاة بـ", "Pre-Prayer Alert"),
                    style = MaterialTheme.typography.labelLarge,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 5, 10, 15).forEach { mins ->
                        LiquidGlassChip(
                            label = if (mins == 0) L10n.pick(lang, "إيقاف", "Off") else "$mins ${L10n.pick(lang, "د", "m")}",
                            selected = prefs.prePrayerAlertMinutes == mins,
                            onClick = { viewModel.setPrePrayerAlertMinutes(mins) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                PrayerName.fardPrayers.forEach { prayer ->
                    SettingsToggleRow(
                        title = L10n.pick(lang, "تنبيه صلاة ${L10n.prayerName(prayer, lang)}", "${L10n.prayerName(prayer, lang)} Prayer Alert"),
                        checked = prefs.isPrayerNotificationEnabled(prayer),
                        onCheckedChange = { viewModel.setPrayerNotification(prayer, it) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                SettingsToggleRow(
                    title = L10n.pick(lang, "تذكير ورد القرآن اليومي (٩:٠٠ م)", "Daily Quran Reminder (9:00 PM)"),
                    checked = prefs.quranReminderEnabled,
                    onCheckedChange = { viewModel.setReminder("quran", it) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NoorNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.sendTestNotification()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_notification_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(L10n.pick(lang, "إرسال تنبيه تجريبي", "Send Test Notification"))
                }
            }
        }

        // 3B. Dedicated Morning, Evening & Tahajjud / Qiyam Al-Layl Custom Sound Reminders Studio
        item {
            SpiritualRemindersStudioSection(
                prefs = prefs,
                viewModel = viewModel,
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }

        // 4. Sound & Vibration
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = L10n.pick(lang, "الصوت والاهتزاز", "Sound & Haptics"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingsToggleRow(
                    title = L10n.pick(lang, "اهتزاز المسبحة والأذكار", "Tasbih & Adhkar Vibration"),
                    checked = prefs.tasbihVibrationEnabled,
                    onCheckedChange = { viewModel.setTasbihVibration(it) }
                )
                SettingsToggleRow(
                    title = L10n.pick(lang, "صوت نقر المسبحة", "Tasbih Click Sound"),
                    checked = prefs.tasbihSoundEnabled,
                    onCheckedChange = { viewModel.setTasbihSound(it) }
                )
            }
        }

        // 4b. Android Home Screen Shortcuts & Widgets Quick Pin
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = noorColors.goldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(lang, "اختصارات الشاشة الرئيسية والويدجت", "Home Screen Shortcuts & Widgets"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "اضغط مطولاً على أيقونة نور أو ثبّت الاختصارات والويدجت (مواقيت الصلاة / مشغل القرآن) على شاشة هاتفك.",
                        "Long-press the NOOR app icon or pin quick shortcuts & widgets (Prayer Times / Quran Player) to your Home Screen."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                val quickPins = listOf(
                    NoorShortcutManager.TARGET_RESUME_READING to L10n.pick(lang, "متابعة القراءة", "Resume Reading"),
                    NoorShortcutManager.TARGET_QURAN to L10n.pick(lang, "القرآن الكريم", "Open Quran"),
                    NoorShortcutManager.TARGET_START_LISTENING to L10n.pick(lang, "الاستماع للقرآن", "Listen Quran"),
                    NoorShortcutManager.TARGET_PRAYER_TIMES to L10n.pick(lang, "مواقيت الصلاة", "Prayer Times"),
                    NoorShortcutManager.TARGET_QIBLA to L10n.pick(lang, "القبلة", "Qibla"),
                    NoorShortcutManager.TARGET_ADHAN_SETTINGS to L10n.pick(lang, "الأذان", "Adhan")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPins) { (route, label) ->
                        LiquidGlassChip(
                            label = "+ $label",
                            selected = false,
                            onClick = {
                                val pinned = NoorShortcutManager.requestPinShortcut(context, route, isAr)
                                if (!pinned) {
                                    viewModel.showBannerMessage(
                                        L10n.pick(
                                            lang,
                                            "الاختصارات جاهزة — اضغط مطولاً على أيقونة نور في الشاشة الرئيسية",
                                            "Shortcuts are active — long-press the NOOR icon on your Home Screen"
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "+ ويدجت الصلاة المختصر (زجاجي)", "+ Compact Prayer Widget"),
                        selected = true,
                        onClick = {
                            val pinned = com.example.widgets.PrayerTimesCompactWidgetProvider.requestPinWidget(context)
                            if (!pinned) {
                                viewModel.showBannerMessage(
                                    L10n.pick(
                                        lang,
                                        "أضف «ويدجت الصلاة المختصر» الزجاجي من قائمة الويدجت على شاشتك الرئيسية",
                                        "Add the Compact Liquid Glass Prayer widget from your Home Screen widgets drawer"
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_prayer_compact_widget_btn")
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "+ ويدجت مواقيت الصلاة (4×2)", "+ Full Prayer Widget"),
                        selected = false,
                        onClick = {
                            val pinned = com.example.widgets.PrayerTimesWidgetProvider.requestPinWidget(context)
                            if (!pinned) {
                                viewModel.showBannerMessage(
                                    L10n.pick(
                                        lang,
                                        "أضف ويدجت «مواقيت الصلاة الزجاجي» من قائمة الويدجت على شاشتك الرئيسية",
                                        "Add the Liquid Glass Prayer Times widget from your Home Screen widgets drawer"
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_prayer_times_widget_btn")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "+ ويدجت الأذكار والورد", "+ Adhkar & Wird Widget"),
                        selected = false,
                        onClick = {
                            val pinned = com.example.widgets.AdhkarWirdWidgetProvider.requestPinWidget(context)
                            if (!pinned) {
                                viewModel.showBannerMessage(
                                    L10n.pick(
                                        lang,
                                        "أضف ويدجت «أذكار وورد اليوم» من قائمة الويدجت على شاشتك الرئيسية",
                                        "Add the Adhkar & Wird widget from your Home Screen widgets drawer"
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_adhkar_wird_widget_btn")
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "+ ويدجت الآية والتسبيح", "+ Daily Ayah Widget"),
                        selected = false,
                        onClick = {
                            val pinned = com.example.widgets.DailyNoorWidgetProvider.requestPinWidget(context)
                            if (!pinned) {
                                viewModel.showBannerMessage(
                                    L10n.pick(
                                        lang,
                                        "أضف ويدجت «الحكمة والتسبيح» من قائمة الويدجت على شاشتك الرئيسية",
                                        "Add the Daily Ayah & Tasbih widget from your Home Screen widgets drawer"
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_daily_noor_widget_btn")
                    )
                }
            }
        }

        // 5. Privacy, Backup, Restore & Reset
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, null, tint = noorColors.goldAccent)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = L10n.pick(lang, "الخصوصية والنسخ الاحتياطي", "Privacy & Local Backup"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "جميع بياناتك وملاحظاتك وتسجيلاتك مشفّرة محلياً عبر عتاد الجهاز (AES-256-GCM + Keystore) والاتصالات محمية ببروتوكول TLS 1.3 ولا يتم نسخ بياناتك سحابياً تلقائياً.",
                        "All records, personal notes, and recordings are encrypted locally with hardware AES-256-GCM Keystore protection, TLS 1.3 network enforcement, and zero unencrypted auto-backup."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))
                val securityPosture = remember(context) {
                    com.example.security.NoorSecurityGuard.inspectSecurityPosture(context)
                }
                val biometricSettings by NoorBiometricLockManager.state.collectAsStateWithLifecycle()
                val bioCapability = remember(context) { NoorBiometricLockManager.checkCapability(context) }
                androidx.compose.runtime.LaunchedEffect(context) {
                    NoorBiometricLockManager.ensureLoaded(context)
                }
                Text(
                    text = L10n.pick(
                        lang,
                        "الحماية النشطة: تشفير عتادي AES-256-GCM • ختم نزاهة HMAC-SHA256 • حماية التخمين PIN • ${securityPosture.tlsCipherSuiteMode} • App Check (${securityPosture.appCheckProvider})",
                        "Active Vault: Hardware AES-256-GCM • HMAC-SHA256 Seal • PIN Brute-Force Guard • ${securityPosture.tlsCipherSuiteMode} • App Check (${securityPosture.appCheckProvider})"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = noorColors.goldAccent
                )
                Spacer(modifier = Modifier.height(10.dp))

                SettingsToggleRow(
                    title = L10n.pick(
                        lang,
                        "قفل التطبيق عند الفتح (PIN + البصمة)",
                        "App Lock on Launch (PIN + Biometrics)"
                    ),
                    checked = biometricSettings.requireAppLock,
                    onCheckedChange = { enabled ->
                        if (enabled && !biometricSettings.hasCustomPin && bioCapability == BiometricCapability.UNAVAILABLE) {
                            showPinSetupDialog = true
                        } else {
                            NoorBiometricLockManager.setRequireAppLock(context, enabled)
                            if (enabled && !biometricSettings.hasCustomPin) {
                                showPinSetupDialog = true
                            }
                        }
                    }
                )
                if (biometricSettings.requireAppLock) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "مهلة القفل التلقائي عند الخروج من التطبيق:",
                            "Auto-Lock Timeout on Background:"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val timeoutOptions = listOf(
                        0 to L10n.pick(lang, "فوري", "Immediate"),
                        60 to L10n.pick(lang, "١ دقيقة", "1 min"),
                        300 to L10n.pick(lang, "٥ دقائق", "5 min"),
                        -1 to L10n.pick(lang, "عند الفتح فقط", "Launch only")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(timeoutOptions) { (sec, label) ->
                            LiquidGlassChip(
                                label = label,
                                selected = biometricSettings.autoLockTimeoutSec == sec,
                                onClick = { NoorBiometricLockManager.setAutoLockTimeoutSec(context, sec) },
                                modifier = Modifier.testTag("settings_autolock_chip_$sec")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                SettingsToggleRow(
                    title = L10n.pick(
                        lang,
                        "إخفاء محتوى الشاشة ومنع التصوير في المعاينة",
                        "Hide Screen in App Switcher & Block Screenshots"
                    ),
                    checked = biometricSettings.hideScreenInRecents,
                    onCheckedChange = { NoorBiometricLockManager.setHideScreenInRecents(context, it) }
                )
                SettingsToggleRow(
                    title = L10n.pick(
                        lang,
                        "تفعيل البصمة / الوجه مع رمز PIN",
                        "Enable Biometrics / Fingerprint with PIN"
                    ),
                    checked = biometricSettings.biometricWithPinEnabled,
                    onCheckedChange = { NoorBiometricLockManager.setBiometricWithPinEnabled(context, it) }
                )
                if (biometricSettings.hasCustomPin && biometricSettings.biometricWithPinEnabled && bioCapability != BiometricCapability.UNAVAILABLE) {
                    SettingsToggleRow(
                        title = L10n.pick(
                            lang,
                            "التحقق المزدوج: طلب البصمة ورمز PIN معاً للفتح",
                            "Dual Factor: Require BOTH Biometric & PIN together"
                        ),
                        checked = biometricSettings.requireDualPinAndBiometric,
                        onCheckedChange = { NoorBiometricLockManager.setRequireDualPinAndBiometric(context, it) }
                    )
                }
                if (biometricSettings.hasCustomPin) {
                    SettingsToggleRow(
                        title = L10n.pick(
                            lang,
                            "تطهير الملاحظات والملفات المؤقتة عند ٨ محاولات PIN خاطئة",
                            "Wipe Private Notes & Temp Caches After 8 Wrong PINs"
                        ),
                        checked = biometricSettings.wipeOnExtremeBruteForce,
                        onCheckedChange = { NoorBiometricLockManager.setWipeOnExtremeBruteForce(context, it) }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showPinSetupDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_set_pin_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Pin, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (biometricSettings.hasCustomPin) {
                                L10n.pick(lang, "تغيير PIN (${biometricSettings.pinLength} أرقام)", "Change PIN (${biometricSettings.pinLength})")
                            } else {
                                L10n.pick(lang, "تعيين رمز PIN", "Set PIN Code")
                            },
                            maxLines = 1
                        )
                    }
                    if (biometricSettings.requireAppLock) {
                        OutlinedButton(
                            onClick = { NoorBiometricLockManager.requestImmediateAppLock() },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_lock_now_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, null, tint = noorColors.goldAccent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L10n.pick(lang, "قفل الآن", "Lock Now"), maxLines = 1)
                        }
                    } else if (biometricSettings.hasCustomPin) {
                        OutlinedButton(
                            onClick = { NoorBiometricLockManager.clearCustomPin(context) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_clear_pin_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(L10n.pick(lang, "إزالة PIN", "Remove PIN"), maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                SettingsToggleRow(
                    title = L10n.pick(lang, "قفل البصمة وPIN لملاحظات القرآن الشخصية", "PIN & Biometric Lock for Personal Notes"),
                    checked = biometricSettings.requireBiometricNotes,
                    onCheckedChange = { NoorBiometricLockManager.setRequireBiometricNotes(context, it) }
                )
                if (resolvedRole.isPrivileged) {
                    SettingsToggleRow(
                        title = L10n.pick(lang, "قفل البصمة وPIN للوحة السوبر أدمن", "PIN & Biometric Lock for Super Admin"),
                        checked = biometricSettings.requireBiometricAdmin,
                        onCheckedChange = { NoorBiometricLockManager.setRequireBiometricAdmin(context, it) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showExportPassphraseDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Backup, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L10n.pick(lang, "نسخ مشفّر", "Encrypted Backup"))
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L10n.pick(lang, "استعادة", "Restore"))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showSecurityAuditDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_run_security_audit_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = noorColors.emeraldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        L10n.pick(lang, "فحص التشفير والأمان الحي", "Run Live Cryptographic Audit"),
                        color = noorColors.emeraldAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.DeleteForever, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(L10n.pick(lang, "إعادة ضبط التطبيق", "Reset Application"))
                }
            }
        }

        // 6. Share App as APK + Official Telegram Channel (very last item in Settings)
        item {
            val officialTelegramUrl = remember(globalConfig.updateChannelUrl) {
                AppVersionGate.resolveSafeUpdateUrl(globalConfig.updateChannelUrl)
            }
            LiquidGlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("settings_share_app_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = noorColors.goldAccent
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "مشاركة التطبيق",
                            "Share App",
                            "Ilovani ulashish",
                            "Поделиться приложением"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "أرسل تطبيق نور مباشرةً بصيغة ملف APK قابل للتثبيت مع رابط قناة التليجرام الرسمية للتحديثات.",
                        "Send NOOR directly as an installable APK file along with our official Telegram updates channel.",
                        "NOOR ilovasini o'rnatiladigan APK fayl sifatida rasmiy Telegram kanal havolasi bilan ulashing.",
                        "Отправьте NOOR напрямую в виде APK-файла вместе со ссылкой на официальный Telegram-канал."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = officialTelegramUrl,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (!isPreparingApkShare) {
                            isPreparingApkShare = true
                            scope.launch {
                                val result = AppApkShareHelper.prepareAndShareApk(
                                    context = context,
                                    lang = lang,
                                    versionTag = NoorPlatformConstants.APP_VERSION_TAG,
                                    rawTelegramUrl = officialTelegramUrl
                                )
                                isPreparingApkShare = false
                                result.onFailure {
                                    viewModel.showBannerMessage(
                                        L10n.pick(
                                            lang,
                                            "تعذّر تجهيز ملف APK للمشاركة. حاول مرة أخرى.",
                                            "Unable to prepare the APK file for sharing. Please try again.",
                                            "APK faylini ulashish uchun tayyorlab bo'lmadi. Qayta urinib ko'ring.",
                                            "Не удалось подготовить APK для отправки. Попробуйте ещё раз."
                                        )
                                    )
                                }
                            }
                        }
                    },
                    enabled = !isPreparingApkShare,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_share_app_apk_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isPreparingApkShare) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "جاري تجهيز ملف APK...",
                                "Preparing APK...",
                                "APK tayyorlanmoqda...",
                                "Подготовка APK..."
                            )
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "مشاركة التطبيق (APK)",
                                "Share App (APK)",
                                "Ilovani ulashish (APK)",
                                "Поделиться (APK)"
                            ),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(L10n.pick(lang, "تأكيد إعادة الضبط", "Confirm Full Reset")) },
            text = {
                Text(
                    L10n.pick(
                        lang,
                        "سيتم مسح جميع الجلسات والعلامات المرجعية والإعدادات والعودة إلى الإعدادات الافتراضية.",
                        "This will clear all local sessions, bookmarks, and preferences and restore defaults."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetApplication()
                    showResetConfirm = false
                }) {
                    Text(L10n.pick(lang, "إعادة ضبط", "Reset"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }

    if (showEditProfileNameDialog) {
        val currentName = prefs.userName.ifBlank {
            currentUserProfile?.displayName.orEmpty().ifBlank { currentUser?.displayName.orEmpty() }
        }
        var editedName by remember(showEditProfileNameDialog) { mutableStateOf(currentName) }
        AlertDialog(
            onDismissRequest = { showEditProfileNameDialog = false },
            title = {
                Text(
                    L10n.pick(lang, "تغيير اسم الحساب", "Change Display Name", "Hisob ismini o'zgartirish"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        singleLine = true,
                        label = { Text(L10n.pick(lang, "الاسم الجديد", "New Name", "Yangi ism")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_edit_name_input")
                    )
                    if (prefs.customAvatarUri.isNotBlank()) {
                        TextButton(
                            onClick = {
                                viewModel.setCustomAvatarUri("")
                                showEditProfileNameDialog = false
                            }
                        ) {
                            Text(
                                L10n.pick(
                                    lang,
                                    "استعادة صورة حساب Google الأصلية",
                                    "Restore Original Google Photo",
                                    "Asl Google profil rasmini tiklash"
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setUserName(editedName)
                        showEditProfileNameDialog = false
                    },
                    enabled = editedName.trim().isNotEmpty(),
                    modifier = Modifier.testTag("settings_edit_name_save_btn")
                ) {
                    Text(L10n.pick(lang, "حفظ", "Save", "Saqlash"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileNameDialog = false }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel", "Bekor qilish"))
                }
            }
        )
    }

    if (showExportPassphraseDialog) {
        var exportPassInput by remember(showExportPassphraseDialog) { mutableStateOf("") }
        val cleanPass = exportPassInput.trim()
        val isValidPass = cleanPass.isEmpty() || cleanPass.length >= 6
        AlertDialog(
            onDismissRequest = { showExportPassphraseDialog = false },
            title = {
                Text(
                    L10n.pick(lang, "تصدير نسخة احتياطية مشفّرة (AES-256)", "Export Encrypted Backup (AES-256)"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        L10n.pick(
                            lang,
                            "أدخل كلمة مرور (6 أحرف فأكثر) لنقل النسخة المشفّرة إلى أي هاتف آخر، أو اتركها فارغة للتشفير السريع المرتبط بعتاد هذا الجهاز فقط.",
                            "Enter a passphrase (6+ chars) to restore on any device, or leave blank for quick hardware-bound encryption on this device only."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = exportPassInput,
                        onValueChange = { exportPassInput = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text(L10n.pick(lang, "كلمة مرور النسخة (اختياري)", "Backup Passphrase (Optional)")) },
                        isError = !isValidPass,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_backup_passphrase_input")
                    )
                    if (!isValidPass) {
                        Text(
                            L10n.pick(lang, "يجب أن تكون كلمة المرور 6 أحرف على الأقل", "Passphrase must be at least 6 characters"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingExportPassphrase = cleanPass
                        showExportPassphraseDialog = false
                        exportBackupLauncher.launch("noor_encrypted_backup.json")
                    },
                    enabled = isValidPass
                ) {
                    Text(L10n.pick(lang, "تصدير مشفّر", "Export Encrypted"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportPassphraseDialog = false }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }

    pendingEncryptedRestorePayload?.let { encryptedPayload ->
        AlertDialog(
            onDismissRequest = { pendingEncryptedRestorePayload = null },
            title = {
                Text(
                    L10n.pick(lang, "فك تشفير النسخة الاحتياطية", "Decrypt Protected Backup"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        L10n.pick(
                            lang,
                            "هذه النسخة محمية بتشفير AES-256-GCM. أدخل كلمة المرور لفك التشفير والاستعادة:",
                            "This backup is protected with AES-256-GCM. Enter its passphrase to decrypt and restore:"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = restorePassphraseInput,
                        onValueChange = { restorePassphraseInput = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text(L10n.pick(lang, "كلمة المرور", "Passphrase")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pass = restorePassphraseInput
                        pendingEncryptedRestorePayload = null
                        restorePassphraseInput = ""
                        viewModel.restoreBackupJson(encryptedPayload, pass)
                    },
                    enabled = restorePassphraseInput.isNotBlank()
                ) {
                    Text(L10n.pick(lang, "فك التشفير والاستعادة", "Decrypt & Restore"))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingEncryptedRestorePayload = null
                    restorePassphraseInput = ""
                }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }

    if (showPinSetupDialog) {
        var newPinInput by remember(showPinSetupDialog) { mutableStateOf("") }
        var confirmPinInput by remember(showPinSetupDialog) { mutableStateOf("") }
        var enableAppLockNow by remember(showPinSetupDialog) { mutableStateOf(true) }
        val cleanNewPin = newPinInput.filter { it.isDigit() }
        val cleanConfirm = confirmPinInput.filter { it.isDigit() }
        val isFormatOk = NoorBiometricLockManager.isValidPinFormat(cleanNewPin)
        val isMatchOk = cleanNewPin == cleanConfirm
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = noorColors.goldAccent)
                    Text(
                        L10n.pick(lang, "إعداد رمز PIN مع البصمة", "Set PIN & Biometric Lock"),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        L10n.pick(
                            lang,
                            "اختر رمز PIN من 4 إلى 6 أرقام. يمكنك الفتح بالرمز أو بالبصمة أو تفعيل التحقق المزدوج معاً.",
                            "Choose a 4 to 6 digit PIN. Unlock via PIN, Biometrics, or require both together."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = cleanNewPin,
                        onValueChange = { if (it.length <= 6) newPinInput = it.filter { ch -> ch.isDigit() } },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text(L10n.pick(lang, "رمز PIN (4-6 أرقام)", "PIN Code (4-6 digits)")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_pin_new_input")
                    )
                    OutlinedTextField(
                        value = cleanConfirm,
                        onValueChange = { if (it.length <= 6) confirmPinInput = it.filter { ch -> ch.isDigit() } },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text(L10n.pick(lang, "تأكيد رمز PIN", "Confirm PIN Code")) },
                        isError = cleanConfirm.isNotEmpty() && !isMatchOk,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_pin_confirm_input")
                    )
                    if (cleanNewPin.isNotEmpty() && !isFormatOk) {
                        Text(
                            L10n.pick(lang, "يجب أن يتكون رمز PIN من 4 إلى 6 أرقام", "PIN must be 4 to 6 digits"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (cleanConfirm.isNotEmpty() && !isMatchOk) {
                        Text(
                            L10n.pick(lang, "رمزا PIN غير متطابقين", "PIN codes do not match"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    SettingsToggleRow(
                        title = L10n.pick(lang, "تفعيل قفل التطبيق تلقائياً عند الفتح", "Enable App Lock on Launch"),
                        checked = enableAppLockNow,
                        onCheckedChange = { enableAppLockNow = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (NoorBiometricLockManager.setCustomPin(context, cleanNewPin)) {
                            if (enableAppLockNow) {
                                NoorBiometricLockManager.setRequireAppLock(context, true)
                            }
                            showPinSetupDialog = false
                            viewModel.showBannerMessage(
                                L10n.pick(
                                    lang,
                                    "تم حفظ رمز PIN وقفل البصمة بنجاح ✓",
                                    "PIN & Biometric lock saved cleanly ✓"
                                )
                            )
                        }
                    },
                    enabled = isFormatOk && isMatchOk,
                    modifier = Modifier.testTag("settings_pin_save_button")
                ) {
                    Text(L10n.pick(lang, "حفظ", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }

    if (showSecurityAuditDialog) {
        SecurityAuditDialog(
            onDismiss = { showSecurityAuditDialog = false }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
