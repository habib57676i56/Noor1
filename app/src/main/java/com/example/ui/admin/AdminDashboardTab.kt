package com.example.ui.admin

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.AdminRole
import com.example.data.cloud.DailyAnalyticsDoc
import com.example.data.cloud.UserAccountDoc
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseAuth

/**
 * Part 1A — Global Dashboard with real-time statistics from live Firestore & Room records
 * and interactive Compose Canvas visualizations.
 */
@Composable
fun AdminDashboardTab(
    adminViewModel: AdminViewModel,
    onOpenAdsManager: () -> Unit = {},
    onOpenMessaging: () -> Unit = {},
    onOpenCommandPalette: () -> Unit = {},
    onOpenThemePreview: () -> Unit = {},
    onOpenSecurity: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenUsersTab: () -> Unit = {},
    onOpenWarRoom: () -> Unit = {},
    onMessageUser: (UserAccountDoc) -> Unit = {},
    onRequestMfaVerification: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var bentoFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Command, 2=Geo, 3=Growth, 4=Ops
    val kpis by adminViewModel.dashboardKpis.collectAsStateWithLifecycle()
    val analytics by adminViewModel.dailyAnalytics.collectAsStateWithLifecycle()
    val storage by adminViewModel.storageMetrics.collectAsStateWithLifecycle()
    val verificationReport by adminViewModel.adhkarVerificationReport.collectAsStateWithLifecycle()
    val auditLogs by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val errorLogs by adminViewModel.systemErrorLogs.collectAsStateWithLifecycle()
    val snapshots by adminViewModel.backupSnapshots.collectAsStateWithLifecycle()
    val tickets by adminViewModel.allSupportTickets.collectAsStateWithLifecycle()
    val announcements by adminViewModel.allAnnouncements.collectAsStateWithLifecycle()
    val allUsers by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val isUnlocked by adminViewModel.isPrivilegedUnlocked.collectAsStateWithLifecycle()
    val currentRole by adminViewModel.currentRole.collectAsStateWithLifecycle()
    val globalConfig by adminViewModel.globalConfig.collectAsStateWithLifecycle()
    var liveCanaryPercents by remember { mutableStateOf(AdminQuantumPrefs.loadCanaryPercents(context)) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_dashboard_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AdminSectionHeader(
                title = L10n.pick(lang, "لوحة القيادة العامة — إحصائيات حية", "Global Executive Dashboard"),
                subtitle = L10n.pick(lang, "جميع الأرقام مستخرجة مباشرة من قاعدة البيانات الحقيقية", "All metrics derived from real Firestore & local database records"),
                trailing = {
                    IconButton(onClick = { adminViewModel.refreshStorageMetrics() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = AdminPalette.AccentCyan)
                    }
                }
            )
        }

        item(key = "admin_sovereign_warroom_hero") {
            AdminSovereignWarRoomHeroCard(
                ownerEmail = FirebaseAuth.getInstance().currentUser?.email.orEmpty(),
                roleLabel = L10n.pick(lang, currentRole.labelAr, currentRole.labelEn),
                healthScore = kpis.systemHealthScore,
                mfaUnlocked = isUnlocked,
                errorCount = errorLogs.size,
                totalUsers = kpis.totalUsers,
                onToggleMfaAction = {
                    if (isUnlocked) adminViewModel.lockPrivilegedSession()
                    else onRequestMfaVerification()
                },
                onLaunchWarRoom = onOpenWarRoom,
                onQuickSnapshot = { adminViewModel.createRollbackSnapshot("Sovereign Hero Snapshot") }
            )
        }

        item(key = "admin_bento_filter_strip") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(
                    0 to L10n.pick(lang, "الكل", "All"),
                    1 to L10n.pick(lang, "القيادة", "Command"),
                    2 to L10n.pick(lang, "الجغرافيا", "Geo & Globe"),
                    3 to L10n.pick(lang, "النمو والسفراء", "Growth"),
                    4 to L10n.pick(lang, "العمليات والتقارير", "Ops & Export")
                )
                tabs.forEach { (idx, label) ->
                    item(key = "bento_tab_$idx") {
                        AdminFilterPill(
                            label = label,
                            selected = bentoFilter == idx,
                            onClick = { bentoFilter = idx }
                        )
                    }
                }
            }
        }

        if (bentoFilter == 0 || bentoFilter == 1) {
        item {
            AdminQuickMacroStrip(
                onOpenCommandPalette = onOpenCommandPalette,
                onOpenThemePreview = onOpenThemePreview,
                onCreateSnapshot = { adminViewModel.createRollbackSnapshot("Dashboard Quick Snapshot") },
                onExportReport = {
                    val report = buildString {
                        appendLine("NOOR Super Admin Snapshot")
                        appendLine("Users: ${kpis.totalUsers} (DAU: ${kpis.dailyActiveUsers} / MAU: ${kpis.monthlyActiveUsers})")
                        appendLine("Verses Read: ${kpis.totalQuranVersesRead}")
                        appendLine("Adhkar Completed: ${kpis.totalAdhkarCompleted}")
                        appendLine("Tasbih Taps: ${kpis.totalTasbihTaps}")
                        appendLine("Audio Plays: ${kpis.totalAudioPlays}")
                        appendLine("Health Score: ${kpis.systemHealthScore}/100")
                    }
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(share, "NOOR Report"))
                },
                onOpenSecurity = onOpenSecurity
            )
        }

        // Real-Time Executive Query Terminal
        item(key = "admin_executive_query_terminal") {
            AdminExecutiveQueryTerminalCard(
                kpis = kpis,
                users = allUsers,
                tickets = tickets,
                errorLogs = errorLogs
            )
        }

        // Smart Anomaly Radar (early alerts with 1-tap remediation)
        item(key = "admin_smart_anomaly_radar") {
            AdminSmartAnomalyRadarCard(
                kpis = kpis,
                analytics = analytics,
                errorLogs = errorLogs,
                snapshotsCount = snapshots.size,
                onCreateSnapshot = { adminViewModel.createRollbackSnapshot("Anomaly Safety Snapshot") },
                onOpenSecurity = onOpenSecurity,
                onOpenSupport = onOpenSupport
            )
        }

        // Row 1: Users & Growth KPIs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiTile(
                    label = L10n.pick(lang, "إجمالي المستخدمين", "Total Users"),
                    value = "${kpis.totalUsers}",
                    sublabel = L10n.pick(lang, "نشط: ${kpis.activeUsers} · موقوف: ${kpis.suspendedUsers}", "Active: ${kpis.activeUsers} · Susp: ${kpis.suspendedUsers}"),
                    icon = Icons.Rounded.Group,
                    accent = AdminPalette.AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiTile(
                    label = L10n.pick(lang, "النشطون (يومي / شهري)", "DAU / MAU"),
                    value = "${kpis.dailyActiveUsers} / ${kpis.monthlyActiveUsers}",
                    sublabel = L10n.pick(lang, "تسجيلات اليوم: ${kpis.newRegistrationsToday}", "New today: ${kpis.newRegistrationsToday}"),
                    icon = Icons.Rounded.PersonAdd,
                    accent = AdminPalette.AccentIndigo,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 2: Worship Activity KPIs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiTile(
                    label = L10n.pick(lang, "آيات مقروءة", "Quran Verses Read"),
                    value = "${kpis.totalQuranVersesRead}",
                    sublabel = L10n.pick(lang, "تسبيحات: ${kpis.totalTasbihTaps}", "Tasbih taps: ${kpis.totalTasbihTaps}"),
                    icon = Icons.Rounded.MenuBook,
                    accent = AdminPalette.AccentEmerald,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiTile(
                    label = L10n.pick(lang, "الأذكار المكتملة", "Adhkar Completed"),
                    value = "${kpis.totalAdhkarCompleted}",
                    sublabel = L10n.pick(lang, "تشغيلات الصوت: ${kpis.totalAudioPlays}", "Audio plays: ${kpis.totalAudioPlays}"),
                    icon = Icons.Rounded.AutoAwesome,
                    accent = AdminPalette.AccentAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 3: Content, Support, Reports & Verified Users
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiTile(
                    label = L10n.pick(lang, "عناصر المحتوى (CMS)", "CMS Content Items"),
                    value = "${kpis.totalCmsItems}",
                    sublabel = L10n.pick(lang, "منشور: ${kpis.publishedCmsItems} · مسودة: ${kpis.draftCmsItems}", "Live: ${kpis.publishedCmsItems} · Draft: ${kpis.draftCmsItems}"),
                    icon = Icons.Rounded.LibraryBooks,
                    accent = AdminPalette.AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiTile(
                    label = L10n.pick(lang, "تذاكر الدعم والبلاغات", "Tickets & Reports"),
                    value = "${kpis.openSupportTickets} / ${kpis.pendingUserReports}",
                    sublabel = L10n.pick(lang, "حسابات موثقة: ${kpis.verifiedUsers}", "Verified accounts: ${kpis.verifiedUsers}"),
                    icon = Icons.Rounded.SupportAgent,
                    accent = if (kpis.openSupportTickets > 0 || kpis.pendingUserReports > 0) AdminPalette.AccentRose else AdminPalette.AccentEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 4: Khatmah, Fasting & Hifz Memorization Ecosystem KPIs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiTile(
                    label = L10n.pick(lang, "الختمات والصيام", "Khatmah & Fasting"),
                    value = "${kpis.khatmPlansCount} / ${kpis.fastingDaysCount}",
                    sublabel = L10n.pick(lang, "ختمات مكتملة: ${kpis.completedKhatmCount}", "Completed Khatm: ${kpis.completedKhatmCount}"),
                    icon = Icons.Rounded.NightsStay,
                    accent = AdminPalette.AccentEmerald,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiTile(
                    label = L10n.pick(lang, "التسميع والحفظ", "Hifz & Assessment"),
                    value = "${kpis.hifzSessionsCount}",
                    sublabel = L10n.pick(lang, "آيات بحاجة لمراجعة: ${kpis.weakVersesCount}", "Weak verses: ${kpis.weakVersesCount}"),
                    icon = Icons.Rounded.RecordVoiceOver,
                    accent = AdminPalette.AccentAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 5: Administrative Ads & Messaging KPIs + Quick Launchers
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiTile(
                    label = L10n.pick(lang, "بطاقات الإعلانات النشطة", "Active Ad Cards"),
                    value = "${kpis.activeAdsCount}",
                    sublabel = L10n.pick(lang, "ظهور: ${kpis.totalAdImpressions} · نقرات: ${kpis.totalAdClicks}", "Views: ${kpis.totalAdImpressions} · Clicks: ${kpis.totalAdClicks}"),
                    icon = Icons.Rounded.Campaign,
                    accent = AdminPalette.AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiTile(
                    label = L10n.pick(lang, "رسائل الإدارة والأخطاء", "Messages & Errors"),
                    value = "${kpis.totalAdminMessagesSent} / ${kpis.systemErrorCount}",
                    sublabel = L10n.pick(lang, "رسائل مرسلة · أخطاء مسجلة", "Sent messages · Logged errors"),
                    icon = Icons.Rounded.Forum,
                    accent = if (kpis.systemErrorCount > 0) AdminPalette.AccentRose else AdminPalette.AccentIndigo,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onOpenAdsManager,
                    modifier = Modifier.weight(1f).testTag("dashboard_open_ads_btn")
                ) {
                    Icon(Icons.Rounded.Campaign, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L10n.pick(lang, "بطاقات الإعلانات", "Ad Cards"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenMessaging,
                    modifier = Modifier.weight(1f).testTag("dashboard_open_messaging_btn")
                ) {
                    Icon(Icons.Rounded.Forum, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L10n.pick(lang, "إرسال رسالة", "Message Users"), maxLines = 1)
                }
            }
        }

        // Interactive Chart 1: Daily User & Activity Growth Line Chart
        item {
            AdminPanelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = L10n.pick(lang, "نمو النشاط اليومي (المستخدمون والعبادات)", "Daily Growth & Worship Activity"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "آخر ${analytics.size.coerceAtLeast(1)} أيام من سجلات analytics_daily", "Latest ${analytics.size} real daily records"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                    AdminStatusBadge(
                        label = L10n.pick(lang, "حي", "LIVE"),
                        color = AdminPalette.AccentEmerald
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                DailyGrowthLineChart(analytics = analytics)
            }
        }

        // Interactive Multi-Channel Worship Pulse Seismograph
        item(key = "admin_worship_seismograph") {
            AdminWorshipSeismographCard(analytics = analytics)
        }

        // Interactive Chart 2: Most Accessed Sections Bar Chart
        item {
            AdminPanelCard {
                Text(
                    text = L10n.pick(lang, "الأقسام الأكثر استخداماً", "Most Accessed Sections"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AdminPalette.TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                SectionHitsBarChart(sectionHits = kpis.sectionHits)
            }
        }
        } // end Command section

        if (bentoFilter == 0 || bentoFilter == 3) {
        // Live Retention, Stickiness & Week-over-Week Growth Intelligence
        item(key = "admin_retention_intelligence") {
            AdminRetentionIntelligenceCard(
                kpis = kpis,
                analytics = analytics
            )
        }

        // Spiritual Impact Monument + Shareable Royal PNG Card
        item(key = "admin_spiritual_monument") {
            AdminSpiritualImpactMonumentCard(kpis = kpis)
        }
        } // end Growth top

        if (bentoFilter == 0 || bentoFilter == 4) {
        // Live Operations Radar (Canvas sweep beam + real event blips)
        item(key = "admin_live_ops_radar") {
            AdminLiveOpsRadarCard(
                auditLogs = auditLogs,
                errorLogs = errorLogs,
                onOpenSecurity = onOpenSecurity
            )
        }

        // 24x7 Activity Heatmap & 14-Day Worship Intensity Ribbon
        item(key = "admin_activity_heatmap") {
            AdminActivityHeatmapCard(
                analytics = analytics,
                auditLogs = auditLogs,
                errorLogs = errorLogs,
                tickets = tickets,
                announcements = announcements
            )
        }
        } // end Ops top

        if (bentoFilter == 0 || bentoFilter == 2) {
        // Live Geo Cities & Language Intelligence
        item(key = "admin_geo_language_intel") {
            AdminGeoAndLanguageIntelCard(
                users = allUsers,
                onOpenUsersTab = onOpenUsersTab
            )
        }

        // Interactive Real Satellite Map & 3D Earth Globe linked to Makkah
        item(key = "admin_beacon_globe") {
            AdminInteractiveBeaconGlobeCard(
                users = allUsers,
                onMessageUser = if (currentRole.canSendAdminMessages) onMessageUser else null
            )
        }

        // Live Global Adhan Wave Map
        item(key = "admin_live_adhan_wave") {
            AdminLiveAdhanWaveCard(users = allUsers)
        }

        // Geo-Fence Targeted Regional Broadcast Studio
        item(key = "admin_geofence_broadcast") {
            AdminGeoFenceBroadcastCard(
                users = allUsers,
                canSendMessages = currentRole.canSendAdminMessages,
                onSendTargetedMessage = { msg -> adminViewModel.sendAdminMessage(msg) }
            )
        }
        } // end Geo section

        if (bentoFilter == 0 || bentoFilter == 3) {
        // User Retention & Churn Win-Back Radar
        item(key = "admin_churn_radar") {
            AdminChurnRecoveryRadarCard(
                users = allUsers,
                canSendMessages = currentRole.canSendAdminMessages,
                onSendWinBack = { msg -> adminViewModel.sendAdminMessage(msg) }
            )
        }

        // NOOR Ambassadors Leaderboard & Royal Appreciation Certificates
        item(key = "admin_ambassadors_leaderboard") {
            AdminAmbassadorsLeaderboardCard(
                users = allUsers,
                canManageUsers = currentRole.canManageUsers,
                canSendMessages = currentRole.canSendAdminMessages,
                onGrantAmbassadorBadge = { u ->
                    adminViewModel.updateUser(
                        user = u,
                        newDisplayName = u.displayName,
                        newStatus = u.status,
                        newVerified = true,
                        newRole = AdminRole.fromKey(u.role),
                        newVerifiedBadgeLabel = "سفير نور"
                    )
                },
                onSendThankYou = { msg -> adminViewModel.sendAdminMessage(msg) }
            )
        }

        // Feature Adoption Funnel
        item(key = "admin_feature_adoption_funnel") {
            AdminFeatureAdoptionFunnelCard(users = allUsers)
        }
        } // end Growth section

        if (bentoFilter == 0 || bentoFilter == 4) {
        // UTF-8 BOM CSV / Excel Executive Report Exporter
        item(key = "admin_csv_exporter") {
            AdminCsvExporterCard(
                users = allUsers,
                kpis = kpis
            )
        }

        // System Health, Verification Quality & Storage Usage Card
        item {
            AdminPanelCard(accentBorder = AdminPalette.AccentEmerald.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HealthDonutGauge(score = kpis.systemHealthScore, modifier = Modifier.size(90.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.HealthAndSafety, null, tint = AdminPalette.AccentEmerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = L10n.pick(lang, "صحة النظام والأداء", "System Health & Integrity"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AdminPalette.TextPrimary
                            )
                        }
                        Text(
                            text = L10n.pick(
                                lang,
                                "فحص الأذكار الموثقة: ${verificationReport.morningCount} صباح · ${verificationReport.eveningCount} مساء · ${verificationReport.errorCount} أخطاء",
                                "Adhkar Verification: ${verificationReport.morningCount} Morning · ${verificationReport.eveningCount} Evening · ${verificationReport.errorCount} errors"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (verificationReport.isClean) AdminPalette.AccentEmerald else AdminPalette.AccentAmber
                        )
                        val totalKb = storage.totalBytes / 1024L
                        Text(
                            text = L10n.pick(
                                lang,
                                "التخزين المحلي: $totalKb ك.ب (${storage.downloadedAudioCount} ملف صوتي محفوظ)",
                                "Local Storage: $totalKb KB (${storage.downloadedAudioCount} cached audio files)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                        LinearProgressIndicator(
                            progress = { (kpis.systemHealthScore / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = AdminPalette.AccentEmerald,
                            trackColor = AdminPalette.SurfaceElevated
                        )
                    }
                }
            }
        }
        // Rare Instrument 1: Deterministic SHA-256 Canary Rollout Matrix
        item(key = "admin_canary_rollout_matrix") {
            AdminCanaryRolloutMatrixCard(
                canControlFeatures = currentRole.canControlGlobalFeatures,
                ownerUid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty(),
                onRolloutChanged = { liveCanaryPercents = it }
            )
        }

        // Rare Instrument 2: Live Choreographer FPS, Heap RAM & Thermal Microscope
        item(key = "admin_frame_budget_microscope") {
            AdminFrameBudgetMicroscopeCard()
        }

        // Rare Instrument 3: Cryptographic Config Drift Seal (SHA-256 Baseline Verifier)
        item(key = "admin_config_drift_seal") {
            AdminConfigDriftSealCard(
                globalConfig = globalConfig,
                canaryPercents = liveCanaryPercents,
                errorCount = errorLogs.size,
                canSealBaseline = currentRole.canControlGlobalFeatures
            )
        }

        // Rare Instrument 4: Real On-Device Storage & Cache Forensics X-Ray
        item(key = "admin_storage_forensics_xray") {
            AdminStorageForensicsXRayCard(
                canPurgeCache = currentRole.canControlGlobalFeatures
            )
        }

        // Rare Instrument 5: Live Multi-Endpoint Network Ping Matrix
        item(key = "admin_network_ping_matrix") {
            AdminLiveNetworkPingMatrixCard()
        }

        // Rare Instrument 6: Live Android Security & Permission Auditor
        item(key = "admin_security_environment_auditor") {
            AdminSecurityEnvironmentAuditorCard()
        }

        // Rare Instrument 7: 24-Hour Radial Open Clock Dial & Weekday DNA
        item(key = "admin_user_open_clock_dial") {
            AdminUserOpenClockDialCard(
                users = allUsers,
                canExport = currentRole.canControlGlobalFeatures
            )
        }

        // Rare Instrument 8: Per-User Exact Open Ledger (Day, Hour, Archetype, Cohort & Velocity)
        item(key = "admin_cloud_user_open_ledger") {
            AdminCloudUserOpenLedgerCard(
                users = allUsers,
                onInspectUser = { onOpenUsersTab() }
            )
        }

        // Rare Instrument 9: Live Exact Session Timeline (Every Device Open To The Second)
        item(key = "admin_exact_session_timeline") {
            AdminExactSessionTimelineCard(
                canClearHistory = currentRole.canControlGlobalFeatures
            )
        }

        // Ultra-Accurate App Version Adoption & Outdated Users Radar
        item(key = "admin_app_version_radar") {
            AdminAppVersionRadarCard(
                users = allUsers,
                globalConfig = globalConfig,
                canMessageUsers = currentRole.canSendAdminMessages,
                onMessageUser = onMessageUser
            )
        }
        } // end Ops section
    }
}

@Composable
private fun DailyGrowthLineChart(analytics: List<DailyAnalyticsDoc>) {
    val points = if (analytics.isEmpty()) {
        listOf(0L, 0L)
    } else if (analytics.size == 1) {
        val v = analytics.first().let { it.activeUsers + it.adhkarCompleted + it.quranVersesRead + it.audioPlays }
        listOf(0L, v)
    } else {
        analytics.map { it.activeUsers + it.adhkarCompleted + it.quranVersesRead + it.audioPlays }
    }
    val maxVal = (points.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val w = size.width
            val h = size.height
            val padTop = 14.dp.toPx()
            val padBottom = 18.dp.toPx()
            val usableH = (h - padTop - padBottom).coerceAtLeast(1f)

            // Horizontal subtle grid lines
            for (i in 0..3) {
                val y = padTop + (usableH * i / 3f)
                drawLine(
                    color = AdminPalette.BorderSubtle.copy(alpha = 0.6f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val stepX = if (points.size > 1) w / (points.size - 1) else w
            val linePath = Path()
            val fillPath = Path()

            points.forEachIndexed { idx, value ->
                val x = idx * stepX
                val y = padTop + usableH * (1f - (value / maxVal).coerceIn(0f, 1f))
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h - padBottom)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h - padBottom)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    listOf(AdminPalette.AccentCyan.copy(alpha = 0.28f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = AdminPalette.AccentCyan,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            points.forEachIndexed { idx, value ->
                val x = idx * stepX
                val y = padTop + usableH * (1f - (value / maxVal).coerceIn(0f, 1f))
                drawCircle(color = AdminPalette.BgCanvas, radius = 5.dp.toPx(), center = Offset(x, y))
                drawCircle(color = AdminPalette.AccentCyan, radius = 3.5.dp.toPx(), center = Offset(x, y))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = analytics.firstOrNull()?.dateKey ?: "—",
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.TextMuted
            )
            Text(
                text = "Peak: ${points.maxOrNull() ?: 0}",
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.AccentCyan,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = analytics.lastOrNull()?.dateKey ?: "Today",
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.TextMuted
            )
        }
    }
}

@Composable
private fun SectionHitsBarChart(sectionHits: Map<String, Long>) {
    val entries = sectionHits.entries.toList()
    val maxHit = (entries.maxOfOrNull { it.value } ?: 1L).coerceAtLeast(1L)
    val colors = listOf(
        AdminPalette.AccentCyan,
        AdminPalette.AccentEmerald,
        AdminPalette.AccentAmber,
        AdminPalette.AccentIndigo
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        entries.forEachIndexed { idx, (label, hits) ->
            val accent = colors[idx % colors.size]
            val ratio = (hits.toFloat() / maxHit.toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = AdminPalette.TextPrimary)
                    Text("$hits", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                    drawRoundRect(
                        color = AdminPalette.SurfaceElevated,
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        size = size
                    )
                    if (ratio > 0f) {
                        drawRoundRect(
                            color = accent,
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            size = Size(size.width * ratio, size.height)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthDonutGauge(score: Int, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = AdminPalette.SurfaceElevated,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = when {
                    score >= 90 -> AdminPalette.AccentEmerald
                    score >= 75 -> AdminPalette.AccentAmber
                    else -> AdminPalette.AccentRose
                },
                startAngle = -90f,
                sweepAngle = 360f * (score / 100f).coerceIn(0f, 1f),
                useCenter = false,
                style = stroke
            )
        }
        Text(
            text = "$score%",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = AdminPalette.TextPrimary
        )
    }
}
