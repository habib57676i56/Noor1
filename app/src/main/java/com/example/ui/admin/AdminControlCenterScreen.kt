package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.AdminRole
import com.example.data.cloud.UserAccountDoc
import com.example.security.NoorBiometricLockManager
import com.example.security.NoorSecurityGuard
import com.example.ui.components.NoorBiometricGateOverlay
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseAuth

private data class AdminNavDest(
    val index: Int,
    val labelAr: String,
    val labelEn: String,
    val icon: ImageVector,
    val tag: String
)

private val adminDestinations = listOf(
    AdminNavDest(0, "القيادة", "Overview", Icons.Rounded.Dashboard, "admin_nav_overview"),
    AdminNavDest(7, "المسابقات", "Contests", Icons.Rounded.EmojiEvents, "admin_nav_competitions"),
    AdminNavDest(1, "المستخدمون", "Users", Icons.Rounded.Group, "admin_nav_users"),
    AdminNavDest(6, "القراء", "Reciters", Icons.Rounded.GraphicEq, "admin_nav_reciters"),
    AdminNavDest(2, "المحتوى", "CMS", Icons.Rounded.LibraryBooks, "admin_nav_cms"),
    AdminNavDest(3, "التحكم", "Control", Icons.Rounded.Tune, "admin_nav_settings"),
    AdminNavDest(4, "الأمان", "Security", Icons.Rounded.Security, "admin_nav_security")
)

/**
 * Dedicated Super Admin Liquid Glass Control Center Shell.
 * Strictly gated behind authenticated RBAC roles with floating translucent glass bars,
 * live visual/effects/module studio, Reciters Studio, Users Location & Verification, and Audit Security.
 */
@Composable
fun AdminControlCenterScreen(
    adminViewModel: AdminViewModel,
    resolvedRole: AdminRole,
    onExitToApp: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val feedback by adminViewModel.adminFeedback.collectAsStateWithLifecycle()
    val isUnlocked by adminViewModel.isPrivilegedUnlocked.collectAsStateWithLifecycle()
    val globalConfig by adminViewModel.globalConfig.collectAsStateWithLifecycle()
    val localDesign by AdminConsoleDesignPrefs.state.collectAsStateWithLifecycle()
    val biometricSettings by NoorBiometricLockManager.state.collectAsStateWithLifecycle()
    val paletteUsers by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val paletteCms by adminViewModel.allCmsContent.collectAsStateWithLifecycle()
    val paletteReciters by adminViewModel.customReciters.collectAsStateWithLifecycle()
    val shellKpis by adminViewModel.dashboardKpis.collectAsStateWithLifecycle()
    val shellErrors by adminViewModel.systemErrorLogs.collectAsStateWithLifecycle()
    val shellTickets by adminViewModel.allSupportTickets.collectAsStateWithLifecycle()
    val shellAnalytics by adminViewModel.dailyAnalytics.collectAsStateWithLifecycle()
    val shellAnnouncements by adminViewModel.allAnnouncements.collectAsStateWithLifecycle()
    var biometricUnlocked by rememberSaveable { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var showWarRoom by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        AdminConsoleDesignPrefs.ensureLoaded(context)
        NoorBiometricLockManager.ensureLoaded(context)
    }

    val activeAdminTheme = remember(localDesign.adminThemeKey, globalConfig.adminThemePreset) {
        val key = if (localDesign.adminThemeKey != AdminThemePreset.SOVEREIGN_OBSIDIAN.key) {
            localDesign.adminThemeKey
        } else {
            val remote = globalConfig.adminThemePreset
            if (remote.isBlank() || remote == AdminThemePreset.CELESTIAL_GLASS.key) {
                AdminThemePreset.SOVEREIGN_OBSIDIAN.key
            } else {
                remote
            }
        }
        AdminThemePreset.fromKey(key)
    }
    val activeAdminCardStyle = remember(localDesign.adminCardStyleKey, globalConfig.adminCardStyle) {
        val key = if (localDesign.adminCardStyleKey != AdminCardStyle.GLASS_PILL.key) {
            localDesign.adminCardStyleKey
        } else {
            globalConfig.adminCardStyle.ifBlank { localDesign.adminCardStyleKey }
        }
        AdminCardStyle.fromKey(key)
    }

    DisposableEffect(context) {
        NoorSecurityGuard.setScreenCaptureProtected(context, true)
        onDispose {
            NoorSecurityGuard.clearSensitiveScreenFlagIfAllowed(context)
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var adsMessagingSubTab by rememberSaveable { mutableIntStateOf(0) }
    var settingsSubTab by rememberSaveable { mutableIntStateOf(0) }
    var messageRecipient by remember { mutableStateOf<UserAccountDoc?>(null) }
    var showMfaDialog by remember { mutableStateOf(false) }
    var pendingMfaAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val openTicketsCount = remember(shellTickets) { shellTickets.count { it.status != "RESOLVED" } }
    val activeErrorsCount = shellErrors.size

    LaunchedEffect(resolvedRole) {
        adminViewModel.syncAuthorizedRole(resolvedRole)
    }

    LaunchedEffect(feedback) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            adminViewModel.clearFeedback()
        }
    }

    BackHandler(onBack = onExitToApp)

    fun requireMfa(action: () -> Unit) {
        if (isUnlocked) {
            action()
        } else {
            pendingMfaAction = action
            showMfaDialog = true
        }
    }

    NoorAdminTheme(
        themePreset = activeAdminTheme,
        cardStyle = activeAdminCardStyle
    ) {
        val adminPalette = LocalAdminThemeColors.current
        val adminBarShape = LocalAdminCardStyle.current.barShape
        AdminLiquidGlassBackground {
            if (!resolvedRole.isPrivileged) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AdminPanelCard(accentBorder = AdminPalette.AccentRose) {
                        Text(
                            text = L10n.pick(lang, "وصول غير مصرح به", "Access Denied"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.AccentRose
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "لوحة التحكم مخصصة لمالك التطبيق والمشرفين المعتمدين فقط.",
                                "The Super Admin Control Center is strictly restricted to the verified Owner and authorized administrators."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdminPalette.TextSecondary
                        )
                        Spacer(modifier = Modifier.size(14.dp))
                        Button(onClick = onExitToApp, modifier = Modifier.fillMaxWidth()) {
                            Text(L10n.pick(lang, "العودة لتطبيق نور", "Return to NOOR"))
                        }
                    }
                }
                return@AdminLiquidGlassBackground
            }

            if (biometricSettings.requireBiometricAdmin && !biometricUnlocked) {
                NoorBiometricGateOverlay(
                    sectionTitleAr = "مركز تحكم السوبر أدمن",
                    sectionTitleEn = "Super Admin Control Center",
                    onUnlocked = { biometricUnlocked = true },
                    onCancel = onExitToApp
                )
                return@AdminLiquidGlassBackground
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("super_admin_control_center")
            ) {
                val useRail = maxWidth >= 700.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                            containerColor = adminPalette.dockMid.copy(alpha = 0.78f)
                        ) {
                            adminDestinations.forEach { dest ->
                                NavigationRailItem(
                                    selected = selectedTab == dest.index,
                                    onClick = { selectedTab = dest.index },
                                    icon = { Icon(dest.icon, contentDescription = dest.labelEn) },
                                    label = { Text(L10n.pick(lang, dest.labelAr, dest.labelEn)) },
                                    modifier = Modifier.testTag(dest.tag)
                                )
                            }
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        topBar = {
                            // Sovereign Obsidian Floating Header Deck
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(adminBarShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    adminPalette.headerStart,
                                                    adminPalette.headerMid,
                                                    adminPalette.headerEnd
                                                )
                                            )
                                        )
                                        .border(
                                            width = 1.dp,
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    adminPalette.accentGold.copy(alpha = 0.62f),
                                                    adminPalette.accentSecondary.copy(alpha = 0.25f),
                                                    Color.White.copy(alpha = 0.14f),
                                                    adminPalette.accentGold.copy(alpha = 0.38f)
                                                )
                                            ),
                                            shape = adminBarShape
                                        )
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = onExitToApp,
                                        modifier = Modifier.testTag("admin_exit_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.06f))
                                                .border(0.8.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "Exit Admin",
                                                tint = adminPalette.textPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        adminPalette.accentGold.copy(alpha = 0.28f),
                                                        adminPalette.accentSecondary.copy(alpha = 0.16f)
                                                    )
                                                )
                                            )
                                            .border(1.dp, adminPalette.accentGold.copy(alpha = 0.65f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = adminPalette.accentGold,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = L10n.pick(lang, "سوبر أدمن · نور", "NOOR Sovereign"),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = adminPalette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(AdminPalette.AccentEmerald)
                                            )
                                        }
                                        Text(
                                            text = FirebaseAuth.getInstance().currentUser?.email ?: "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = adminPalette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { showWarRoom = true },
                                        modifier = Modifier.testTag("admin_header_warroom_btn")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(AdminPalette.AccentEmerald.copy(alpha = 0.14f))
                                                .border(0.8.dp, AdminPalette.AccentEmerald.copy(alpha = 0.42f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Fullscreen,
                                                contentDescription = L10n.pick(lang, "غرفة العمليات", "War Room"),
                                                tint = AdminPalette.AccentEmerald,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showCommandPalette = true },
                                        modifier = Modifier.testTag("admin_command_palette_btn")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(adminPalette.accentGold.copy(alpha = 0.14f))
                                                .border(0.8.dp, adminPalette.accentGold.copy(alpha = 0.42f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Search,
                                                contentDescription = L10n.pick(lang, "بحث وأوامر سريعة", "Quick Command Palette"),
                                                tint = adminPalette.accentGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            adsMessagingSubTab = 0
                                            selectedTab = 5
                                        },
                                        modifier = Modifier.testTag("admin_open_ads_messaging_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selectedTab == 5) AdminPalette.AccentAmber.copy(alpha = 0.22f)
                                                    else Color.White.copy(alpha = 0.06f)
                                                )
                                                .border(
                                                    0.8.dp,
                                                    if (selectedTab == 5) AdminPalette.AccentAmber.copy(alpha = 0.55f)
                                                    else Color.White.copy(alpha = 0.12f),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Campaign,
                                                contentDescription = "Ads & Messaging",
                                                tint = if (selectedTab == 5) AdminPalette.AccentAmber else adminPalette.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                // Floating Sovereign Obsidian Capsule Bottom Dock with Live Alert Badges
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(adminBarShape)
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        adminPalette.dockStart,
                                                        adminPalette.dockMid,
                                                        adminPalette.dockEnd
                                                    )
                                                )
                                            )
                                            .border(
                                                width = 1.dp,
                                                brush = Brush.linearGradient(
                                                    colors = listOf(
                                                        adminPalette.accentGold.copy(alpha = 0.52f),
                                                        Color.White.copy(alpha = 0.12f),
                                                        adminPalette.accentSecondary.copy(alpha = 0.28f),
                                                        adminPalette.accentGold.copy(alpha = 0.36f)
                                                    )
                                                ),
                                                shape = adminBarShape
                                            )
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 6.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        adminDestinations.forEach { dest ->
                                            val isSelected = selectedTab == dest.index
                                            val isContests = dest.index == 7
                                            val badgeDotColor = when {
                                                dest.index == 4 && activeErrorsCount > 0 -> AdminPalette.AccentRose
                                                dest.index == 3 && openTicketsCount > 0 -> AdminPalette.AccentAmber
                                                else -> null
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .width(66.dp)
                                                    .heightIn(min = 48.dp)
                                                    .clip(LocalAdminCardStyle.current.pillShape)
                                                    .background(
                                                        if (isSelected) {
                                                            Brush.verticalGradient(
                                                                listOf(
                                                                    (if (isContests) adminPalette.accentGold else adminPalette.accentPrimary).copy(alpha = 0.24f),
                                                                    adminPalette.accentSecondary.copy(alpha = 0.10f)
                                                                )
                                                            )
                                                        } else {
                                                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                                        }
                                                    )
                                                    .border(
                                                        width = if (isSelected) 0.9.dp else 0.dp,
                                                        color = if (isSelected) adminPalette.accentGold.copy(alpha = 0.48f) else Color.Transparent,
                                                        shape = LocalAdminCardStyle.current.pillShape
                                                    )
                                                    .clickable { selectedTab = dest.index }
                                                    .padding(vertical = 6.dp, horizontal = 3.dp)
                                                    .testTag(dest.tag),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Box(contentAlignment = Alignment.TopEnd) {
                                                    Icon(
                                                        imageVector = dest.icon,
                                                        contentDescription = dest.labelEn,
                                                        tint = when {
                                                            isSelected && isContests -> adminPalette.accentGold
                                                            isSelected -> adminPalette.accentGold
                                                            isContests -> adminPalette.accentGold.copy(alpha = 0.72f)
                                                            else -> adminPalette.textMuted
                                                        },
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    if (badgeDotColor != null) {
                                                        Box(
                                                            modifier = Modifier
                                                                .offset(x = 4.dp, y = (-2).dp)
                                                                .size(7.dp)
                                                                .clip(CircleShape)
                                                                .background(badgeDotColor)
                                                                .border(1.dp, adminPalette.dockMid, CircleShape)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = L10n.pick(lang, dest.labelAr, dest.labelEn),
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) adminPalette.textPrimary else adminPalette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .width(if (isSelected) 16.dp else 0.dp)
                                                        .height(2.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(adminPalette.accentGold)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(130))
                            },
                            label = "admin_tab_transition",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) { tab ->
                            when (tab) {
                                0 -> AdminDashboardTab(
                                    adminViewModel = adminViewModel,
                                    onOpenAdsManager = {
                                        adsMessagingSubTab = 0
                                        selectedTab = 5
                                    },
                                    onOpenMessaging = {
                                        adsMessagingSubTab = 1
                                        selectedTab = 5
                                    },
                                    onOpenCommandPalette = { showCommandPalette = true },
                                    onOpenThemePreview = {
                                        settingsSubTab = 0
                                        selectedTab = 3
                                    },
                                    onOpenSecurity = { selectedTab = 4 },
                                    onOpenSupport = {
                                        settingsSubTab = 2
                                        selectedTab = 3
                                    },
                                    onOpenUsersTab = { selectedTab = 1 },
                                    onOpenWarRoom = { showWarRoom = true },
                                    onMessageUser = { targetUser ->
                                        messageRecipient = targetUser
                                        adsMessagingSubTab = 1
                                        selectedTab = 5
                                    },
                                    onRequestMfaVerification = { showMfaDialog = true }
                                )
                                1 -> AdminUsersTab(
                                    adminViewModel = adminViewModel,
                                    onRequireMfa = ::requireMfa,
                                    onMessageUser = { targetUser ->
                                        messageRecipient = targetUser
                                        adsMessagingSubTab = 1
                                        selectedTab = 5
                                    }
                                )
                                2 -> AdminCmsTab(
                                    adminViewModel = adminViewModel,
                                    onRequireMfa = ::requireMfa
                                )
                                3 -> AdminSettingsAndSupportTab(
                                    adminViewModel = adminViewModel,
                                    onRequireMfa = ::requireMfa,
                                    onOpenAdsAndMessaging = { sub ->
                                        adsMessagingSubTab = sub
                                        selectedTab = 5
                                    },
                                    onOpenRecitersStudio = {
                                        selectedTab = 6
                                    },
                                    initialSubTab = settingsSubTab
                                )
                                5 -> AdminAdsAndMessagingTab(
                                    adminViewModel = adminViewModel,
                                    onRequireMfa = ::requireMfa,
                                    initialSubTab = adsMessagingSubTab,
                                    preselectedRecipient = messageRecipient,
                                    onConsumedPreselectedRecipient = { messageRecipient = null }
                                )
                                6 -> AdminRecitersTab(
                                    adminViewModel = adminViewModel
                                )
                                7 -> AdminCompetitionsTab(
                                    adminViewModel = adminViewModel,
                                    onRequireMfa = ::requireMfa
                                )
                                else -> AdminSecuritySystemTab(
                                    adminViewModel = adminViewModel,
                                    onRequestMfaVerification = { showMfaDialog = true },
                                    onRequireMfa = ::requireMfa,
                                    onOpenSettings = {
                                        settingsSubTab = 0
                                        selectedTab = 3
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Full-Screen Sovereign War Room Wallboard
            if (showWarRoom) {
                AdminWarRoomFullscreenDialog(
                    kpis = shellKpis,
                    users = paletteUsers,
                    analytics = shellAnalytics,
                    errorLogs = shellErrors,
                    tickets = shellTickets,
                    announcements = shellAnnouncements,
                    mfaUnlocked = isUnlocked,
                    ownerEmail = FirebaseAuth.getInstance().currentUser?.email.orEmpty(),
                    onDismiss = { showWarRoom = false }
                )
            }

            // Quick Command Palette Dialog (Jump to any tab, user, CMS, reciter, or action)
            if (showCommandPalette) {
                AdminCommandPaletteDialog(
                    users = paletteUsers,
                    cmsItems = paletteCms,
                    reciters = paletteReciters,
                    onNavigateTab = { selectedTab = it },
                    onOpenAdsMessaging = { sub ->
                        adsMessagingSubTab = sub
                        selectedTab = 5
                    },
                    onCreateQuickSnapshot = {
                        adminViewModel.createRollbackSnapshot("Quick Command Snapshot")
                    },
                    onRefreshMetrics = {
                        adminViewModel.refreshStorageMetrics()
                    },
                    onDismiss = { showCommandPalette = false }
                )
            }

            // Secondary MFA / Owner Identity Confirmation Dialog
            if (showMfaDialog) {
                var emailInput by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = {
                        showMfaDialog = false
                        pendingMfaAction = null
                    },
                    title = { Text(L10n.pick(lang, "تأكيد الهوية الثنائي للمالك (MFA)", "Owner Second-Factor Confirmation")) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "لإتمام العمليات الإدارية الحساسة، أعد كتابة بريدك الإلكتروني الموثّق المسجّل به حالياً.",
                                    "To authorize sensitive administrative operations, re-enter your verified signed-in Google email address."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminPalette.TextSecondary
                            )
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                singleLine = true,
                                label = { Text(L10n.pick(lang, "البريد الإلكتروني الموثّق", "Verified Email")) },
                                modifier = Modifier.fillMaxWidth().testTag("admin_mfa_email_input")
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            val passed = adminViewModel.verifySecondFactorEmailMatch(emailInput)
                            if (passed) {
                                showMfaDialog = false
                                val action = pendingMfaAction
                                pendingMfaAction = null
                                action?.invoke()
                            }
                        }) {
                            Text(L10n.pick(lang, "تحقق ومتابعة", "Verify & Continue"))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showMfaDialog = false
                            pendingMfaAction = null
                        }) {
                            Text(L10n.pick(lang, "إلغاء", "Cancel"))
                        }
                    }
                )
            }
        }
    }
}
