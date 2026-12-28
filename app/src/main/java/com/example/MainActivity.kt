package com.example

import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import com.example.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.AppVersionGate
import com.example.data.cloud.FirebaseAuthHelper
import com.example.data.cloud.NoorPlatformConstants
import com.example.security.NoorBiometricLockManager
import com.example.security.NoorSecurityGuard
import com.example.security.configureAppCheck
import com.example.shortcuts.NoorShortcutManager
import com.example.ui.admin.AdminConsoleDesignPrefs
import com.example.ui.admin.AdminControlCenterScreen
import com.example.ui.components.Noor3DLaunchSplashOverlay
import com.example.ui.components.NoorBiometricGateOverlay
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalIs24HourFormat
import com.example.ui.navigation.NoorAppShell
import com.example.ui.screens.ForceUpdateGateScreen
import com.example.ui.screens.MaintenanceModeScreen
import com.example.ui.screens.NoorAuthGateScreen
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NoorTheme
import com.example.ui.theme.NoorVisualSettings
import com.example.util.AppLauncherIconManager
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.EcosystemViewModel
import com.example.viewmodel.NoorViewModel

class MainActivity : ComponentActivity() {

    private var incomingShortcutRoute by mutableStateOf<String?>(null)
    private var isSystem24HourFormat by mutableStateOf(false)
    private var installedAppVersion by mutableStateOf(NoorPlatformConstants.APP_VERSION_NAME)
    private var resumeRefreshTick by mutableIntStateOf(0)
    private var consumeNextVolumeKeyUp = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        AppLauncherIconManager.ensureLaunchableEntryPoint(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        window.setBackgroundDrawable(ColorDrawable(0xFF031712.toInt()))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        isSystem24HourFormat = DateFormat.is24HourFormat(this)
        installedAppVersion = AppVersionGate.resolveInstalledVersion(this)
        AdminConsoleDesignPrefs.ensureLoaded(this)
        NoorBiometricLockManager.ensureLoaded(this)
        com.example.data.analytics.AppOpenChronicleTracker.ensureLoaded(this)
        com.example.data.weather.LiveWeatherRepository.ensureLoaded(this)
        incomingShortcutRoute = intent?.getStringExtra(NoorShortcutManager.EXTRA_SHORTCUT_ROUTE)
        setContent {
            val viewModel: NoorViewModel = viewModel()
            val adminViewModel: AdminViewModel = viewModel()
            val ecosystemViewModel: EcosystemViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
            val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
            val resolvedRole by viewModel.resolvedAdminRole.collectAsStateWithLifecycle()
            val localDesign by AdminConsoleDesignPrefs.state.collectAsStateWithLifecycle()
            val biometricLockSettings by NoorBiometricLockManager.state.collectAsStateWithLifecycle()
            val manualLockRequested by NoorBiometricLockManager.isManualLockRequested.collectAsStateWithLifecycle()
            val layoutDirection = if (prefs.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            var allowOfflineLocalMode by remember { mutableStateOf(false) }
            var adminBypassMaintenance by remember { mutableStateOf(false) }
            var appLockUnlocked by rememberSaveable {
                mutableStateOf(!NoorBiometricLockManager.state.value.requireAppLock)
            }
            val replaySplashCount by viewModel.replay3dSplashTrigger.collectAsStateWithLifecycle()
            var show3DLaunchSplash by rememberSaveable { mutableStateOf(true) }
            var forceReplaySplash by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(replaySplashCount) {
                if (replaySplashCount > 0) {
                    forceReplaySplash = true
                    show3DLaunchSplash = true
                }
            }

            LaunchedEffect(manualLockRequested) {
                if (manualLockRequested) {
                    appLockUnlocked = false
                    NoorBiometricLockManager.clearManualLockRequest()
                }
            }

            LaunchedEffect(
                biometricLockSettings.hideScreenInRecents,
                biometricLockSettings.requireAppLock,
                appLockUnlocked
            ) {
                val shouldProtectWindow = biometricLockSettings.hideScreenInRecents ||
                    (biometricLockSettings.requireAppLock && !appLockUnlocked)
                NoorSecurityGuard.setScreenCaptureProtected(this@MainActivity, shouldProtectWindow)
            }

            val pendingRoute = incomingShortcutRoute
            LaunchedEffect(pendingRoute) {
                if (!pendingRoute.isNullOrBlank()) {
                    viewModel.dispatchShortcutRoute(pendingRoute)
                    incomingShortcutRoute = null
                }
            }

            val effectiveThemePreset = localDesign.localAppThemeKey.ifBlank { globalConfig.themePreset }
            val effectiveShapeStyle = localDesign.localAppShapeKey.ifBlank { globalConfig.uiShapeStyle }
            val effectiveIcon3dShape = localDesign.localIcon3dShapeKey.ifBlank { globalConfig.icon3dShapeStyle }

            val liveVisualSettings = remember(
                effectiveThemePreset,
                effectiveShapeStyle,
                effectiveIcon3dShape,
                globalConfig.glassOpacity,
                globalConfig.effects3DSplashEnabled,
                globalConfig.effectsIntensity,
                prefs.effects3dLaunchEnabled,
                prefs.effects3dTransitionsEnabled,
                prefs.effects3dCardsEnabled,
                prefs.effectsGoldShimmerEnabled,
                prefs.effects3dHeroParallaxEnabled,
                prefs.effectsCelebrationsEnabled,
                prefs.effectsGlassRefractionEnabled,
                prefs.effects3dFloatingTilesEnabled,
                prefs.effectsHolographicBordersEnabled,
                prefs.effects3dScrollRevealEnabled,
                prefs.effectsIntensityScale
            ) {
                NoorVisualSettings(
                    themePreset = effectiveThemePreset,
                    uiShapeStyle = effectiveShapeStyle,
                    icon3dShapeStyle = effectiveIcon3dShape,
                    glassOpacity = globalConfig.glassOpacity.toFloat().coerceIn(0.45f, 1.0f),
                    effectsStarlightEnabled = false,
                    effectsAuroraEnabled = false,
                    effects3DSplashEnabled = globalConfig.effects3DSplashEnabled && prefs.effects3dLaunchEnabled,
                    effectsIntensity = (globalConfig.effectsIntensity.toFloat() * prefs.effectsIntensityScale).coerceIn(0.25f, 1.5f),
                    effects3dTransitionsEnabled = prefs.effects3dTransitionsEnabled,
                    effects3dCardsEnabled = prefs.effects3dCardsEnabled,
                    effectsGoldShimmerEnabled = prefs.effectsGoldShimmerEnabled,
                    effects3dHeroParallaxEnabled = prefs.effects3dHeroParallaxEnabled,
                    effectsCelebrationsEnabled = prefs.effectsCelebrationsEnabled,
                    effectsGlassRefractionEnabled = prefs.effectsGlassRefractionEnabled,
                    effects3dFloatingTilesEnabled = prefs.effects3dFloatingTilesEnabled,
                    effectsHolographicBordersEnabled = prefs.effectsHolographicBordersEnabled,
                    effects3dScrollRevealEnabled = prefs.effects3dScrollRevealEnabled
                )
            }

            val isForceUpdateBlocked = remember(
                installedAppVersion,
                globalConfig.forceUpdateEnabled,
                globalConfig.minSupportedVersion
            ) {
                AppVersionGate.isForceUpdateRequired(
                    currentVersion = installedAppVersion,
                    config = globalConfig
                )
            }

            // Unconditionally verify against the live Firestore server on launch, resume, or auth change
            // (bypassing any stale disk cache) so Maintenance Mode & Full App Lock apply immediately to all versions.
            LaunchedEffect(isForceUpdateBlocked, globalConfig.maintenanceMode, currentUser?.uid, resumeRefreshTick) {
                installedAppVersion = AppVersionGate.resolveInstalledVersion(this@MainActivity)
                viewModel.refreshGlobalAppConfigFromServer()
                viewModel.refreshPersistentBarAndWidgets()
            }

            // Immediately sync live weather & real sky for the user's actual coordinates on cold start and resume
            // (runs in parallel with the splash screen so the Home prayer card matches outside immediately on open).
            LaunchedEffect(prefs.latitude, prefs.longitude, prefs.isAutoLocation, resumeRefreshTick) {
                val quickCoords = com.example.location.LocationHelper.readQuickCachedCoordinates(this@MainActivity)
                if (prefs.isAutoLocation && quickCoords != null) {
                    val movedSignificantly =
                        kotlin.math.abs(quickCoords.first - prefs.latitude) > 0.03 ||
                            kotlin.math.abs(quickCoords.second - prefs.longitude) > 0.03
                    if (movedSignificantly || (prefs.latitude == 0.0 && prefs.longitude == 0.0)) {
                        viewModel.detectLocationAutomatically()
                    }
                }
                val targetCoords = when {
                    prefs.latitude != 0.0 || prefs.longitude != 0.0 -> prefs.latitude to prefs.longitude
                    else -> quickCoords
                }
                if (targetCoords != null) {
                    com.example.data.weather.LiveWeatherRepository.refreshIfNeeded(
                        context = this@MainActivity,
                        latitude = targetCoords.first,
                        longitude = targetCoords.second
                    )
                }
            }

            // Live Super Admin External Android Launcher Icon & Launch Animation Sync:
            // When the Super Admin switches the home-screen app icon or splash animation in Firestore,
            // apply the matching <activity-alias> and persist the animation locally for instant cold-start matching.
            LaunchedEffect(globalConfig.launcherIconPreset) {
                if (globalConfig.launcherIconPreset.isNotBlank()) {
                    AppLauncherIconManager.applyPresetIfChanged(
                        context = this@MainActivity,
                        presetKey = globalConfig.launcherIconPreset
                    )
                }
            }
            LaunchedEffect(globalConfig.launchSplashAnimationStyle) {
                if (globalConfig.launchSplashAnimationStyle.isNotBlank()) {
                    AppLauncherIconManager.saveAnimationStyle(
                        context = this@MainActivity,
                        styleKey = globalConfig.launchSplashAnimationStyle
                    )
                }
            }

            val effectiveSplashIconKey = remember(globalConfig.launcherIconPreset, globalConfig.updatedBy) {
                if (globalConfig.updatedBy.isNotBlank() && globalConfig.launcherIconPreset.isNotBlank()) {
                    globalConfig.launcherIconPreset
                } else {
                    AppLauncherIconManager.getStoredPreset(this@MainActivity).key
                }
            }
            val effectiveSplashAnimKey = remember(globalConfig.launchSplashAnimationStyle, globalConfig.updatedBy) {
                if (globalConfig.updatedBy.isNotBlank() && globalConfig.launchSplashAnimationStyle.isNotBlank()) {
                    globalConfig.launchSplashAnimationStyle
                } else {
                    AppLauncherIconManager.getStoredAnimationStyle(this@MainActivity).key
                }
            }

            CompositionLocalProvider(
                LocalAppLanguage provides prefs.language,
                LocalIs24HourFormat provides isSystem24HourFormat,
                LocalLayoutDirection provides layoutDirection
            ) {
                NoorTheme(
                    themeMode = prefs.themeMode,
                    visualSettings = liveVisualSettings
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val user = currentUser
                        val isRootBlockedByMaintenance = globalConfig.maintenanceMode
                        val isRootBlocked = isRootBlockedByMaintenance || isForceUpdateBlocked
                        val privilegedBypassActive = isRootBlocked && adminBypassMaintenance && resolvedRole.isPrivileged
                        if (privilegedBypassActive) {
                            AdminControlCenterScreen(
                                adminViewModel = adminViewModel,
                                resolvedRole = resolvedRole,
                                onExitToApp = { adminBypassMaintenance = false }
                            )
                        } else if (isRootBlockedByMaintenance) {
                            MaintenanceModeScreen(
                                config = globalConfig,
                                canBypassAsAdmin = resolvedRole.isPrivileged,
                                onOpenAdminCenter = { adminBypassMaintenance = true }
                            )
                        } else if (isForceUpdateBlocked) {
                            ForceUpdateGateScreen(
                                config = globalConfig,
                                currentVersion = installedAppVersion,
                                canBypassAsAdmin = resolvedRole.isPrivileged,
                                onOpenAdminCenter = { adminBypassMaintenance = true },
                                onCheckVersionNow = { onFinished ->
                                    installedAppVersion = AppVersionGate.resolveInstalledVersion(this@MainActivity)
                                    viewModel.refreshGlobalAppConfigFromServer { latest ->
                                        val effectiveConfig = latest ?: globalConfig
                                        val stillBlocked = effectiveConfig.maintenanceMode ||
                                            AppVersionGate.isForceUpdateRequired(
                                                currentVersion = installedAppVersion,
                                                config = effectiveConfig
                                            )
                                        onFinished(!stillBlocked)
                                    }
                                }
                            )
                        } else if (biometricLockSettings.requireAppLock && !appLockUnlocked) {
                            NoorBiometricGateOverlay(
                                sectionTitleAr = "تطبيق نور الإسلامي (NOOR)",
                                sectionTitleEn = "NOOR Islamic Companion",
                                autoPromptOnMount = !show3DLaunchSplash || !(globalConfig.effects3DSplashEnabled && prefs.effects3dLaunchEnabled),
                                onUnlocked = { appLockUnlocked = true },
                                onCancel = null
                            )
                        } else if (user == null && !allowOfflineLocalMode) {
                            NoorAuthGateScreen(
                                onContinueOfflineWhenUnconfigured = { allowOfflineLocalMode = true }
                            )
                        } else {
                            key(user?.uid ?: "offline_local") {
                                run {
                                        var bannerDismissedKey by rememberSaveable { mutableStateOf("") }
                                        val tickerText = if (globalConfig.urgentTickerEnabled) {
                                            L10n.pick(
                                                prefs.language,
                                                globalConfig.urgentTickerAr.ifBlank { globalConfig.urgentTickerEn },
                                                globalConfig.urgentTickerEn.ifBlank { globalConfig.urgentTickerAr }
                                            ).trim()
                                        } else {
                                            ""
                                        }
                                        val seasonalText = when (globalConfig.seasonalEventMode) {
                                            "ramadan" -> L10n.pick(prefs.language, "رمضان مبارك — تقبّل الله صيامكم وقيامكم وتلاوتكم", "Ramadan Mubarak — May Allah accept your fasting & Quran")
                                            "laylatul_qadr" -> L10n.pick(prefs.language, "العشر الأواخر وليلة القدر — اللهم إنك عفو تحب العفو فاعفُ عنا", "Last 10 Nights & Laylatul Qadr — Seek the blessed night")
                                            "eid_fitr" -> L10n.pick(prefs.language, "عيد فطر مبارك — تقبّل الله منا ومنكم صالح الأعمال", "Eid al-Fitr Mubarak — TaqabbalAllahu Minna Wa Minkum")
                                            "dhul_hijjah" -> L10n.pick(prefs.language, "عشر ذي الحجة المباركة — أكثروا من التكبير والتهليل والذكر", "Blessed 10 Days of Dhul Hijjah — Increase Takbeer & Dhikr")
                                            "eid_adha" -> L10n.pick(prefs.language, "عيد أضحى مبارك — كل عام وأنتم إلى الله أقرب", "Eid al-Adha Mubarak — Wishing you peace & blessings")
                                            else -> ""
                                        }
                                        val activeBannerMessage = tickerText.ifBlank { seasonalText }
                                        val isUrgentTicker = tickerText.isNotBlank()
                                        val activeBannerKey = "${globalConfig.seasonalEventMode}|$tickerText"

                                        Column(modifier = Modifier.fillMaxSize()) {
                                            if (activeBannerMessage.isNotBlank() && bannerDismissedKey != activeBannerKey) {
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .statusBarsPadding()
                                                        .testTag("noor_live_top_banner"),
                                                    color = Color.Transparent
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(
                                                                Brush.horizontalGradient(
                                                                    colors = if (isUrgentTicker) {
                                                                        listOf(Color(0xFF7F1D1D), Color(0xFFB45309))
                                                                    } else {
                                                                        listOf(EmeraldDeep, Color(0xFF1B4332), Color(0xFF8C6B1F))
                                                                    }
                                                                )
                                                            )
                                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isUrgentTicker) Icons.Rounded.Campaign else Icons.Rounded.AutoAwesome,
                                                                contentDescription = null,
                                                                tint = GoldBright,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(
                                                                text = activeBannerMessage,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color.White,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clickable { bannerDismissedKey = activeBannerKey },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Close,
                                                                contentDescription = L10n.pick(prefs.language, "إغلاق", "Dismiss"),
                                                                tint = Color.White.copy(alpha = 0.85f),
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                NoorAppShell(
                                                    viewModel = viewModel,
                                                    adminViewModel = adminViewModel,
                                                    ecosystemViewModel = ecosystemViewModel
                                                )
                                            }
                                        }
                                }
                            }
                        }

                        Noor3DLaunchSplashOverlay(
                            visible = show3DLaunchSplash && (forceReplaySplash || (globalConfig.effects3DSplashEnabled && prefs.effects3dLaunchEnabled)),
                            appNameAr = globalConfig.appNameAr.ifBlank { "نور" },
                            appNameEn = globalConfig.appNameEn.ifBlank { "NOOR" },
                            iconPresetKey = effectiveSplashIconKey,
                            animationStyleKey = effectiveSplashAnimKey,
                            onFinished = {
                                show3DLaunchSplash = false
                                forceReplaySplash = false
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            NoorBiometricLockManager.recordAppBackgrounded(this)
            com.example.data.analytics.AppOpenChronicleTracker.recordAppBackground(this)
        }
    }

    override fun onResume() {
        super.onResume()
        com.example.data.analytics.AppOpenChronicleTracker.recordAppForeground(this)
        isSystem24HourFormat = DateFormat.is24HourFormat(this)
        installedAppVersion = AppVersionGate.resolveInstalledVersion(this)
        if (NoorBiometricLockManager.shouldRelockOnResume(this)) {
            NoorBiometricLockManager.requestImmediateAppLock()
        }
        resumeRefreshTick++
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (com.example.audio.AdhanLockScreenActivity.isStopKeyCode(event.keyCode)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                if (com.example.audio.AdhanPlaybackService.isAnyAdhanActive(this)) {
                    com.example.audio.AdhanPlaybackService.stopAdhan(this)
                    consumeNextVolumeKeyUp = true
                    return true
                }
            } else if (event.action == KeyEvent.ACTION_UP && consumeNextVolumeKeyUp) {
                consumeNextVolumeKeyUp = false
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = intent.getStringExtra(NoorShortcutManager.EXTRA_SHORTCUT_ROUTE)
        if (!route.isNullOrBlank()) {
            incomingShortcutRoute = route
        }
    }
}
