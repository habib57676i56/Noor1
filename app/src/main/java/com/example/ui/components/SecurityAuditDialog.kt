package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.security.CryptoSelfTestReport
import com.example.security.NoorSecurityGuard
import com.example.security.SecurityPostureSummary
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.LocalNoorColors

/**
 * Interactive Security & Cryptographic Self-Audit Dialog.
 * Runs live AES-256-GCM roundtrip, AAD tamper-rejection, HMAC-SHA256 seal, HKDF audit-chain,
 * and TLS 1.3 SSRF/HTTPS enforcement checks on-device.
 */
@Composable
fun SecurityAuditDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    var report by remember { mutableStateOf<CryptoSelfTestReport?>(null) }
    var posture by remember { mutableStateOf<SecurityPostureSummary?>(null) }
    var shredReport by remember { mutableStateOf<com.example.security.ShredReport?>(null) }

    LaunchedEffect(Unit) {
        report = NoorSecurityGuard.runLiveCryptoSelfTest(context)
        posture = NoorSecurityGuard.inspectSecurityPosture(context)
    }

    val activeReport = report
    val activePosture = posture
    val scoreTarget = when {
        activeReport == null -> 0.25f
        activeReport.allCryptographicChecksPassed && activeReport.hardwareKeystoreActive -> 1.0f
        activeReport.allCryptographicChecksPassed -> 0.92f
        else -> 0.65f
    }
    val animatedScore by animateFloatAsState(
        targetValue = scoreTarget,
        animationSpec = tween(durationMillis = 650),
        label = "security_audit_score"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("security_audit_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(noorColors.emeraldAccent.copy(alpha = 0.18f))
                        .border(1.dp, noorColors.emeraldAccent.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GppGood,
                        contentDescription = null,
                        tint = noorColors.emeraldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = L10n.pick(lang, "فحص التشفير والأمان الحي", "Live Cryptographic Audit"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = L10n.pick(lang, "AES-256-GCM · HKDF-SHA256 · TLS 1.3", "AES-256-GCM · HKDF-SHA256 · TLS 1.3"),
                        style = MaterialTheme.typography.labelSmall,
                        color = noorColors.goldAccent
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedScore },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = noorColors.emeraldAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                if (activeReport != null) {
                    AuditCheckRow(
                        label = L10n.pick(lang, "اختبار التشفير AES-256-GCM", "AES-256-GCM Roundtrip Probe"),
                        passed = activeReport.aesGcmRoundtripPassed
                    )
                    AuditCheckRow(
                        label = L10n.pick(lang, "رفض التلاعب بسياق البيانات (AAD)", "Context AAD Tamper-Rejection"),
                        passed = activeReport.aadTamperRejectionPassed
                    )
                    AuditCheckRow(
                        label = L10n.pick(lang, "ختم النزاهة HMAC-SHA256", "HMAC-SHA256 Integrity Seal"),
                        passed = activeReport.hmacSealVerificationPassed
                    )
                    AuditCheckRow(
                        label = L10n.pick(lang, "سلسلة التدقيق المترابطة HKDF", "HKDF Audit Chain Verification"),
                        passed = activeReport.auditChainIntegrityPassed
                    )
                    AuditCheckRow(
                        label = L10n.pick(lang, "جدار HTTPS ومنع الروابط المشبوهة", "Strict HTTPS & SSRF Guard"),
                        passed = activeReport.tlsHttpsGuardPassed
                    )
                    AuditCheckRow(
                        label = L10n.pick(lang, "عزل مفاتيح HKDF حسب السياق", "RFC-5869 HKDF Domain Subkey Isolation"),
                        passed = activeReport.hkdfDomainIsolationPassed
                    )
                    AuditCheckRow(
                        label = L10n.pick(lang, "تفرّد متجه التشفير العشوائي (96-bit Nonce)", "CSPRNG 96-bit Nonce Uniqueness"),
                        passed = activeReport.nonceUniquenessPassed
                    )
                    AuditCheckRow(
                        label = L10n.pick(lang, "حماية تخمين رمز PIN (Brute-Force)", "PIN Brute-Force Lockout Guard"),
                        passed = activeReport.pinBruteForceGuardActive
                    )

                    if (activePosture != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .border(1.dp, noorColors.glassBorderBottom, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "عتاد المفاتيح: ${if (activeReport.hardwareKeystoreActive) "AndroidKeyStore / TEE نشط" else "وضع الفحص البرمجي"}",
                                    "Key Storage: ${if (activeReport.hardwareKeystoreActive) "AndroidKeyStore / Hardware TEE" else "Software Test Mode"}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = noorColors.goldAccent
                            )
                            if (activeReport.vaultFingerprintPrefix.isNotBlank()) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "بصمة الخزنة المشفّرة: ${activeReport.vaultFingerprintPrefix}",
                                        "Encrypted Vault Seal: ${activeReport.vaultFingerprintPrefix}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = noorColors.emeraldAccent
                                )
                            }
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "تشفير النسخ المحمولة: PBKDF2 (${activePosture.pbkdf2Iterations} دورة) • App Check: ${activePosture.appCheckProvider}",
                                    "Portable Backup: PBKDF2 (${activePosture.pbkdf2Iterations} rounds) • App Check: ${activePosture.appCheckProvider}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (activeReport.apkSha256Prefix.isNotBlank()) {
                                Text(
                                    text = "APK SHA-256: ${activeReport.apkSha256Prefix}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    androidx.compose.material3.OutlinedButton(
                        onClick = { shredReport = NoorSecurityGuard.shredEphemeralCaches(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_audit_shred_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "تطهير وإتلاف الملفات المؤقتة (CSPRNG Shred)",
                                "Secure-Shred Ephemeral Temp Files"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    shredReport?.let { sr ->
                        Text(
                            text = L10n.pick(
                                lang,
                                "تم إتلاف ${sr.filesShredded} ملفات مؤقتة بأمان (${sr.bytesShredded} بايت) ✓",
                                "Safely overwritten & shredded ${sr.filesShredded} temp files (${sr.bytesShredded} B) ✓"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.emeraldAccent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("security_audit_shred_result")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("security_audit_close_btn")
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L10n.pick(lang, "إغلاق", "Done"))
            }
        }
    )
}

@Composable
private fun AuditCheckRow(
    label: String,
    passed: Boolean
) {
    val noorColors = LocalNoorColors.current
    val tint = if (passed) noorColors.emeraldAccent else Color(0xFFF59E0B)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = if (passed) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}
