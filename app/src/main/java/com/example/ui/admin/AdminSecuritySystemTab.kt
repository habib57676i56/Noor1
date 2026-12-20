package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.db.BackupSnapshotEntity
import com.example.data.repository.RoomSecurityAuditReport
import com.example.security.BiometricCapability
import com.example.security.NoorBiometricLockManager
import com.example.security.NoorSecurityGuard
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.viewmodel.AdminViewModel
import kotlinx.coroutines.launch

/**
 * Part 1E & Part 10 — Enterprise Security, Audit Trail, Emergency Owner Recovery,
 * Rollback Snapshots, CMS JSON Export/Import, Storage/Cache Cleanup & System Error Logs.
 */
@Composable
fun AdminSecuritySystemTab(
    adminViewModel: AdminViewModel,
    onRequestMfaVerification: () -> Unit,
    onRequireMfa: (() -> Unit) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val currentRole by adminViewModel.currentRole.collectAsStateWithLifecycle()
    val isUnlocked by adminViewModel.isPrivilegedUnlocked.collectAsStateWithLifecycle()
    val auditLogs by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val snapshots by adminViewModel.backupSnapshots.collectAsStateWithLifecycle()
    val storage by adminViewModel.storageMetrics.collectAsStateWithLifecycle()
    val errorLogs by adminViewModel.systemErrorLogs.collectAsStateWithLifecycle()
    val liveGlobalConfig by adminViewModel.globalConfig.collectAsStateWithLifecycle()
    val reciters by adminViewModel.customReciters.collectAsStateWithLifecycle()
    val adCards by adminViewModel.allAdCards.collectAsStateWithLifecycle()
    val cmsItems by adminViewModel.allCmsContent.collectAsStateWithLifecycle()
    val kpis by adminViewModel.dashboardKpis.collectAsStateWithLifecycle()
    val allUsers by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val tickets by adminViewModel.allSupportTickets.collectAsStateWithLifecycle()
    val announcements by adminViewModel.allAnnouncements.collectAsStateWithLifecycle()

    var snapshotLabel by remember { mutableStateOf("") }
    var diffTargetSnapshot by remember { mutableStateOf<BackupSnapshotEntity?>(null) }
    val adminColors = LocalAdminThemeColors.current
    val securityPosture = remember(context) { NoorSecurityGuard.inspectSecurityPosture(context) }
    val biometricSettings by NoorBiometricLockManager.state.collectAsStateWithLifecycle()
    val biometricCapability = remember(context) { NoorBiometricLockManager.checkCapability(context) }
    var auditChainStatus by remember { mutableStateOf(0 to true) }
    var roomAuditReport by remember { mutableStateOf<RoomSecurityAuditReport?>(null) }
    var isRunningRoomAudit by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        NoorBiometricLockManager.ensureLoaded(context)
    }
    LaunchedEffect(auditLogs.size) {
        auditChainStatus = adminViewModel.verifyLocalAuditChainIntegrity()
    }

    val exportCmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = adminViewModel.exportAllCmsJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importCmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!json.isNullOrBlank()) {
                    adminViewModel.importCmsJson(json)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_security_system_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = L10n.pick(lang, "الأمان وإدارة النظام والنسخ الاحتياطي", "Security, Audit Trail & System Ops"),
                subtitle = L10n.pick(lang, "التحقق الثنائي، سجل التدقيق غير القابل للتعديل، واستعادة النظام", "MFA confirmation, immutable audit trails, snapshots & diagnostics")
            )
        }

        // Real-Time Security Posture Score & Readiness Checklist
        item(key = "admin_security_posture_checklist") {
            AdminSecurityPostureChecklistCard(
                biometricEnabled = biometricSettings.requireBiometricAdmin,
                mfaUnlocked = isUnlocked,
                errorLogsCount = errorLogs.size,
                snapshotsCount = snapshots.size,
                auditLogsCount = auditLogs.size,
                onRequestMfa = onRequestMfaVerification
            )
        }

        // Cockpit Pre-Flight GO / NO-GO Release Readiness Console
        item(key = "admin_preflight_console") {
            AdminPreFlightConsoleCard(
                liveConfig = liveGlobalConfig,
                errorLogs = errorLogs,
                snapshotsCount = snapshots.size,
                biometricEnabled = biometricSettings.requireBiometricAdmin,
                mfaUnlocked = isUnlocked,
                reciters = reciters,
                adCards = adCards,
                auditLogsCount = auditLogs.size,
                onCreateSnapshot = { adminViewModel.createRollbackSnapshot("Pre-Flight Snapshot") },
                onRequestMfa = onRequestMfaVerification,
                onOpenSettings = onOpenSettings
            )
        }

        // Visual Role & Permission Matrix + Instant Panic Freeze
        item(key = "admin_role_matrix") {
            AdminRolePermissionMatrixCard(
                activeRole = currentRole,
                mfaUnlocked = isUnlocked,
                onPanicFreeze = { adminViewModel.lockPrivilegedSession() }
            )
        }

        // Broken Asset, Reciter, Ad & CMS Link Health Audit
        item(key = "admin_asset_health_audit") {
            AdminAssetHealthAuditCard(
                reciters = reciters,
                adCards = adCards,
                cmsItems = cmsItems
            )
        }

        // Full Ecosystem Live Health Matrix (AlAdhan, Quran API, Overpass, Satellite & OSM Tiles)
        item(key = "admin_ecosystem_health_matrix") {
            AdminEcosystemHealthMatrixCard()
        }

        // Database Hygiene & Duplicate Profiler
        item(key = "admin_db_hygiene_profiler") {
            AdminDbHygieneProfilerCard(
                users = allUsers,
                cmsItems = cmsItems,
                reciters = reciters,
                adCards = adCards,
                tickets = tickets,
                announcements = announcements
            )
        }

        // Emergency Broadcast Playbook with Pre-Snapshot & Instant Rollback
        item(key = "admin_emergency_playbook") {
            AdminEmergencyPlaybookCard(
                liveConfig = liveGlobalConfig,
                isSuperAdmin = currentRole.canControlGlobalFeatures,
                onRequireMfa = onRequireMfa,
                onCreateSafetySnapshot = { label -> adminViewModel.createRollbackSnapshot(label) },
                onApplyLiveConfig = { updated -> adminViewModel.saveGlobalConfig(updated) },
                onPublishEmergencyAnnouncement = { titleAr, titleEn, bodyAr, bodyEn ->
                    adminViewModel.publishAnnouncement(
                        titleAr = titleAr,
                        titleEn = titleEn,
                        bodyAr = bodyAr,
                        bodyEn = bodyEn,
                        kind = "EMERGENCY",
                        active = true
                    )
                }
            )
        }

        // Owner Executive Vault One-Tap Export
        item(key = "admin_owner_vault") {
            AdminOwnerExecutiveVaultCard(
                kpis = kpis,
                liveConfig = liveGlobalConfig,
                users = allUsers,
                cmsItems = cmsItems,
                reciters = reciters,
                adCards = adCards,
                errorLogs = errorLogs,
                auditLogs = auditLogs
            )
        }

        // Multi-Layer Cryptography & Runtime Integrity Shield
        item {
            val (chainCount, chainIntact) = auditChainStatus
            AdminPanelCard(
                modifier = Modifier.testTag("admin_security_posture_card"),
                accentBorder = if (chainIntact) adminColors.accentSecondary else AdminPalette.AccentRose
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (chainIntact) adminColors.accentSecondary else AdminPalette.AccentRose
                        )
                        Column {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "درع التشفير متعدد الطبقات",
                                    "Multi-Layer Cryptography & Integrity Shield"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = adminColors.textPrimary
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "AES-256-GCM العتادي · HKDF-SHA256 · PBKDF2 (${securityPosture.pbkdf2Iterations / 1000}K) · TLS 1.3",
                                    "Hardware AES-256-GCM · HKDF-SHA256 · PBKDF2 (${securityPosture.pbkdf2Iterations / 1000}K) · TLS 1.3"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = adminColors.textSecondary
                            )
                        }
                    }
                    AdminStatusBadge(
                        label = securityPosture.runtimeIntegrityStatus,
                        color = if (securityPosture.runtimeIntegrityStatus == "CAUTION") AdminPalette.AccentAmber else adminColors.accentSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "• عزل المفاتيح بالـ HKDF-SHA256 وتشفير الكاش والملفات والتفضيلات بـ ENCv1\n" +
                            "• سلسلة هاش التدقيق (HMAC-SHA256 Chain): ${if (chainIntact) "سليمة وموثّقة" else "تحذير: اختلال"} ($chainCount سجل)\n" +
                            "• حجب التصوير (FLAG_SECURE) ومستودع Keystore العتادي: ${if (securityPosture.hardwareKeystoreActive) "نشط" else "حماية البرمجيات المشددة"}\n" +
                            "• حماية واجهة التطبيق السحابية (Firebase App Check): ${if (securityPosture.appCheckConfigured) "مفعّل (${securityPosture.appCheckProvider})" else "وضع الاستعداد (${securityPosture.appCheckProvider})"}",
                        "• HKDF-SHA256 key isolation + ENCv1 encrypted caches, media & preferences\n" +
                            "• Tamper-evident HMAC Audit Hash Chain: ${if (chainIntact) "VERIFIED INTACT" else "ALERT: MISMATCH"} ($chainCount links)\n" +
                            "• FLAG_SECURE capture guard & Hardware Keystore: ${if (securityPosture.hardwareKeystoreActive) "HARDWARE BACKED" else "HARDENED"}\n" +
                            "• Firebase App Check Guard: ${if (securityPosture.appCheckConfigured) "ACTIVE (${securityPosture.appCheckProvider})" else "STANDBY (${securityPosture.appCheckProvider})"}"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = adminColors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        if (!isRunningRoomAudit) {
                            isRunningRoomAudit = true
                            scope.launch {
                                roomAuditReport = adminViewModel.runFullDatabaseEncryptionAudit()
                                auditChainStatus = adminViewModel.verifyLocalAuditChainIntegrity()
                                isRunningRoomAudit = false
                            }
                        }
                    },
                    enabled = !isRunningRoomAudit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_room_security_audit_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            if (isRunningRoomAudit) "جارٍ فحص التشفير وسجلات قاعدة البيانات..." else "فحص نزاهة التشفير وقاعدة البيانات",
                            if (isRunningRoomAudit) "Auditing Room Encryption..." else "Run Integrity & Room Encryption Audit"
                        ),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                roomAuditReport?.let { report ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "✓ تم فحص ${report.auditedFields} حقل حساس: ${report.encryptedFields} مشفّر بـ AES-256-GCM · غير مشفّر: ${report.legacyPlaintextFields} · روابط HMAC: ${report.auditChainLinks} (${if (report.auditChainIntact) "سليمة" else "مختلّة"})",
                            "✓ Audited ${report.auditedFields} sensitive fields: ${report.encryptedFields} AES-256-GCM encrypted · Plaintext: ${report.legacyPlaintextFields} · HMAC Links: ${report.auditChainLinks} (${if (report.auditChainIntact) "INTACT" else "ALERT"})"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (report.auditChainIntact && report.legacyPlaintextFields == 0) AdminPalette.AccentEmerald else AdminPalette.AccentAmber,
                        modifier = Modifier.testTag("room_security_audit_result")
                    )
                }
            }
        }

        // Security Session & MFA Card + Emergency Owner Recovery
        item {
            AdminPanelCard(accentBorder = if (isUnlocked) AdminPalette.AccentEmerald else AdminPalette.AccentAmber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (isUnlocked) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (isUnlocked) AdminPalette.AccentEmerald else AdminPalette.AccentAmber
                        )
                        Column {
                            Text(
                                text = L10n.pick(lang, "جلسة المشرف الأعلى (MFA)", "Privileged MFA Session"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isUnlocked) L10n.pick(lang, "تم التحقق الثنائي للعمليات الحساسة", "Verified for destructive & role actions")
                                else L10n.pick(lang, "يتطلب تأكيد هوية المالك للعمليات الحساسة", "Owner confirmation required for sensitive actions"),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextSecondary
                            )
                        }
                    }
                    AdminStatusBadge(
                        label = L10n.pick(lang, currentRole.labelAr, currentRole.labelEn),
                        color = AdminPalette.AccentCyan
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRequestMfaVerification,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Security, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "تأكيد الهوية", "Verify MFA"), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { adminViewModel.executeEmergencyOwnerRecovery() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(L10n.pick(lang, "استرداد المالك الطارئ", "Owner Recovery"), style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = adminColors.accentPrimary)
                        Column {
                            Text(
                                text = L10n.pick(lang, "قفل البصمة للوحة السوبر أدمن", "Require Biometric Unlock for Super Admin"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = adminColors.textPrimary
                            )
                            Text(
                                text = if (biometricCapability == BiometricCapability.UNAVAILABLE) {
                                    L10n.pick(lang, "فعّل قفل الشاشة في نظام الجهاز أولاً", "Enable device lockscreen in system settings first")
                                } else {
                                    L10n.pick(lang, "تأمين لوحة التحكم عبر البصمة أو رمز القفل", "Protect Admin consoles with fingerprint or device PIN")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = adminColors.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = biometricSettings.requireBiometricAdmin,
                        onCheckedChange = { enabled ->
                            NoorBiometricLockManager.setRequireBiometricAdmin(context, enabled)
                        },
                        modifier = Modifier.testTag("admin_biometric_lock_switch")
                    )
                }
            }
        }

        // Storage, Cache & Database Migration Status
        item {
            AdminPanelCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Storage, null, tint = AdminPalette.AccentCyan)
                    Text(L10n.pick(lang, "التخزين وقاعدة البيانات (Room v3)", "Storage, Cache & DB Migration"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "قاعدة البيانات المحلية: ${storage.databaseBytes / 1024} ك.ب · الصوتيات المؤقتة: ${storage.audioCacheBytes / 1024} ك.ب (${storage.downloadedAudioCount} ملف) · Room Schema v3 (MIGRATION_2_3 غير مدمر)",
                        "Local DB: ${storage.databaseBytes / 1024} KB · Audio Cache: ${storage.audioCacheBytes / 1024} KB (${storage.downloadedAudioCount} files) · Room Schema v3 (non-destructive MIGRATION_2_3)"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminPalette.TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { adminViewModel.clearTemporaryCaches() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "تنظيف الكاش", "Clear Cache"), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { exportCmsLauncher.launch("noor_cms_export.json") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "تصدير CMS", "Export CMS"), style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { importCmsLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L10n.pick(lang, "استيراد محتوى CMS من JSON (كمسودات للمراجعة)", "Import CMS JSON (Imported as DRAFT for Review)"))
                }
            }
        }

        // Time-Machine Config Timeline (unified snapshots + live audit history)
        item(key = "admin_time_machine_timeline") {
            AdminTimeMachineTimelineCard(
                snapshots = snapshots,
                auditLogs = auditLogs,
                onCompareSnapshot = { diffTargetSnapshot = it },
                onRestoreSnapshot = { snap -> onRequireMfa { adminViewModel.restoreRollbackSnapshot(snap) } },
                onCreateCheckpoint = {
                    adminViewModel.createRollbackSnapshot("Time-Machine Checkpoint")
                }
            )
        }

        // Rollback Snapshots Section
        item {
            AdminPanelCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Backup, null, tint = AdminPalette.AccentIndigo)
                    Text(L10n.pick(lang, "نقاط الاستعادة السريعة (Rollback Snapshots)", "Rollback Snapshots"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = snapshotLabel,
                        onValueChange = { snapshotLabel = it },
                        placeholder = { Text(L10n.pick(lang, "اسم النقطة الاحتياطية...", "Snapshot label...")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            adminViewModel.createRollbackSnapshot(snapshotLabel.ifBlank { "Manual Snapshot" })
                            snapshotLabel = ""
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(L10n.pick(lang, "إنشاء", "Create"))
                    }
                }
                if (snapshots.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    snapshots.take(5).forEach { snap ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("${snap.sizeBytes / 1024} KB · #${snap.id}", style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextMuted)
                            }
                            IconButton(onClick = { diffTargetSnapshot = snap }) {
                                Icon(Icons.Rounded.CompareArrows, contentDescription = "Compare Diff", tint = AdminPalette.AccentCyan)
                            }
                            IconButton(onClick = { onRequireMfa { adminViewModel.restoreRollbackSnapshot(snap) } }) {
                                Icon(Icons.Rounded.Restore, contentDescription = "Restore Snapshot", tint = AdminPalette.AccentEmerald)
                            }
                            IconButton(onClick = { adminViewModel.deleteRollbackSnapshot(snap.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Snapshot", tint = AdminPalette.AccentRose)
                            }
                        }
                    }
                }
            }
        }

        // Smart Grouped System Error Digest
        item(key = "admin_grouped_error_digest") {
            AdminGroupedErrorDigestCard(
                errorLogs = errorLogs,
                onClearAll = { adminViewModel.clearSystemErrorLogs() }
            )
        }

        // Cryptographic Audit Chain Block Explorer
        item(key = "admin_audit_chain_visualizer") {
            AdminAuditChainVisualizerCard(auditLogs = auditLogs)
        }

        // Immutable Administrative Audit Trail
        item {
            AdminSectionHeader(
                title = L10n.pick(lang, "سجل التدقيق الأمني غير القابل للتعديل", "Immutable Security Audit Trail"),
                subtitle = L10n.pick(lang, "يتم تسجيل جميع الإجراءات الإدارية تلقائياً في Firestore", "All privileged actions are permanently logged to Firestore")
            )
        }
        if (auditLogs.isEmpty()) {
            item {
                AdminPanelCard {
                    Text(L10n.pick(lang, "لا توجد سجلات تدقيق بعد.", "No audit events logged yet."), color = AdminPalette.TextSecondary)
                }
            }
        } else {
            items(auditLogs.take(40), key = { it.id }) { log ->
                val sevColor = when (log.severity) {
                    "CRITICAL" -> AdminPalette.AccentRose
                    "WARNING" -> AdminPalette.AccentAmber
                    else -> AdminPalette.AccentCyan
                }
                AdminPanelCard(contentPadding = PaddingValues(12.dp), accentBorder = sevColor.copy(alpha = 0.3f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(log.action, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = AdminPalette.TextPrimary)
                        AdminStatusBadge(label = log.severity, color = sevColor)
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = AdminPalette.TextSecondary)
                    Text("${log.actorEmail} · ${log.category}", style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextMuted)
                }
            }
        }
    }

    diffTargetSnapshot?.let { targetSnap ->
        AdminSnapshotDiffDialog(
            snapshot = targetSnap,
            currentConfig = liveGlobalConfig,
            onRestore = { onRequireMfa { adminViewModel.restoreRollbackSnapshot(targetSnap) } },
            onDismiss = { diffTargetSnapshot = null }
        )
    }
}
