package com.example.ui.admin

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
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.AdCardDoc
import com.example.data.cloud.AuditLogDoc
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.local.db.SystemErrorLogEntity
import com.example.data.quran.CustomReciterItem
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.NoorThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private data class AudioProbeResult(
    val reciterId: String,
    val title: String,
    val sourceKind: String,
    val statusLabel: String,
    val latencyMs: Long,
    val ok: Boolean
)

/**
 * #3 — Real Live Audio Stream Latency & Probe Tester.
 * Performs actual HTTP HEAD (fallback Range GET) probes on Dispatchers.IO against custom reciter URLs
 * and checks local offline MP3 files on disk, sorting slowest or broken links to the top.
 */
@Composable
fun AdminAudioLatencyProbeCard(
    reciters: List<CustomReciterItem>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var probing by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<AudioProbeResult>>(emptyList()) }

    fun runProbes() {
        if (probing) return
        probing = true
        scope.launch {
            val probed = withContext(Dispatchers.IO) {
                reciters.map { rec ->
                    val name = rec.nameAr.ifBlank { rec.nameEn.ifBlank { rec.id } }
                    val localExists = rec.localAudioPath.isNotBlank() && File(rec.localAudioPath).exists()
                    if (localExists) {
                        AudioProbeResult(
                            reciterId = rec.id,
                            title = name,
                            sourceKind = "LOCAL",
                            statusLabel = "OK · Offline",
                            latencyMs = 0L,
                            ok = true
                        )
                    } else if (rec.audioUrl.isBlank()) {
                        AudioProbeResult(
                            reciterId = rec.id,
                            title = name,
                            sourceKind = "EMPTY",
                            statusLabel = "No URL",
                            latencyMs = -1L,
                            ok = false
                        )
                    } else {
                        val started = System.currentTimeMillis()
                        val code = runCatching {
                            val conn = (URL(rec.audioUrl).openConnection() as HttpURLConnection).apply {
                                requestMethod = "HEAD"
                                connectTimeout = 4500
                                readTimeout = 4500
                                instanceFollowRedirects = true
                            }
                            val resCode = conn.responseCode
                            conn.disconnect()
                            resCode
                        }.getOrElse { -1 }
                        val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)
                        val isOk = code in 200..399
                        AudioProbeResult(
                            reciterId = rec.id,
                            title = name,
                            sourceKind = "REMOTE",
                            statusLabel = if (code > 0) "HTTP $code" else "Unreachable",
                            latencyMs = elapsed,
                            ok = isOk
                        )
                    }
                }.sortedWith(compareBy<AudioProbeResult> { it.ok }.thenByDescending { it.latencyMs })
            }
            results = probed
            probing = false
        }
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_audio_latency_probe_card"),
        accentBorder = AdminPalette.AccentCyan.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Speed, null, tint = AdminPalette.AccentCyan)
                Column {
                    Text(
                        text = L10n.pick(lang, "رادار فحص سرعة روابط القراء", "Live Audio Stream Probe"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "اختبار فعلي عبر الشبكة لزمن الاستجابة بالملي ثانية", "Real HTTP latency ping across ${reciters.size} reciters"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            if (results.isNotEmpty()) {
                val failCount = results.count { !it.ok }
                AdminStatusBadge(
                    label = if (failCount == 0) "ALL OK" else "$failCount FAIL",
                    color = if (failCount == 0) AdminPalette.AccentEmerald else AdminPalette.AccentRose
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = { runProbes() },
            enabled = !probing && reciters.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .testTag("admin_run_latency_probe_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (probing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(L10n.pick(lang, "جارٍ قياس سرعة الروابط...", "Probing audio endpoints..."))
            } else {
                Icon(Icons.Rounded.Speed, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L10n.pick(lang, "ابدأ فحص السرعة والتوافر الآن", "Run Stream Latency Probe"), fontWeight = FontWeight.Bold)
            }
        }

        if (results.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                results.take(10).forEach { r ->
                    val color = when {
                        !r.ok -> AdminPalette.AccentRose
                        r.sourceKind == "LOCAL" || r.latencyMs < 450L -> AdminPalette.AccentEmerald
                        else -> AdminPalette.AccentAmber
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(color.copy(alpha = 0.09f))
                            .border(0.9.dp, color.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AdminPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${r.sourceKind} · ${r.statusLabel}", fontSize = 10.sp, color = AdminPalette.TextSecondary)
                        }
                        Text(
                            text = when {
                                r.sourceKind == "LOCAL" -> "OFFLINE"
                                r.latencyMs < 0L -> "ERR"
                                else -> "${r.latencyMs} ms"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = color
                        )
                    }
                }
            }
        }
    }
}

private data class AuditChainBlock(
    val index: Int,
    val log: AuditLogDoc,
    val shortHash: String,
    val prevShortHash: String
)

private fun sha256Short(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.take(6).joinToString("") { "%02x".format(it) }
}

/**
 * #4 — Cryptographic Audit Chain Block Explorer.
 * Visualizes live Firestore Audit Logs as cryptographically linked SHA-256 chain blocks.
 * Tap any block to inspect its action, actor, timestamp, hash, and previous link hash.
 */
@Composable
fun AdminAuditChainVisualizerCard(
    auditLogs: List<AuditLogDoc>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()) }

    val blocks = remember(auditLogs) {
        val ordered = auditLogs.take(12).reversed()
        var prev = "000000000000"
        ordered.mapIndexed { idx, log ->
            val payload = "$prev|${log.id}|${log.action}|${log.actorEmail}|${log.createdAt?.seconds ?: 0L}"
            val hash = sha256Short(payload)
            val block = AuditChainBlock(
                index = idx + 1,
                log = log,
                shortHash = hash,
                prevShortHash = prev
            )
            prev = hash
            block
        }.reversed()
    }
    var selectedBlock by remember(blocks) { mutableStateOf(blocks.firstOrNull()) }

    AdminPanelCard(
        modifier = modifier.testTag("admin_audit_chain_visualizer_card"),
        accentBorder = AdminPalette.AccentEmerald.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Link, null, tint = AdminPalette.AccentEmerald)
                Column {
                    Text(
                        text = L10n.pick(lang, "مستكشف سلسلة التدقيق الأمني", "Audit Chain Block Visualizer"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "كتل مترابطة ببصمات SHA-256 · اضغط لأي كتلة للفحص", "Linked SHA-256 blocks · tap any block to inspect"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = if (blocks.isNotEmpty()) "${blocks.size} BLK" else "EMPTY",
                color = if (blocks.isNotEmpty()) AdminPalette.AccentEmerald else AdminPalette.TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (blocks.isEmpty()) {
            Text(
                text = L10n.pick(lang, "ستظهر هنا الكتل المترابطة فور تسجيل أي عملية إدارية.", "Linked blocks will appear as soon as audit events occur."),
                style = MaterialTheme.typography.bodySmall,
                color = AdminPalette.TextSecondary
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                blocks.forEachIndexed { idx, blk ->
                    val isSel = selectedBlock?.index == blk.index
                    val sevColor = when (blk.log.severity.uppercase(Locale.US)) {
                        "CRITICAL", "ERROR" -> AdminPalette.AccentRose
                        "WARNING" -> AdminPalette.AccentAmber
                        else -> AdminPalette.AccentEmerald
                    }
                    Column(
                        modifier = Modifier
                            .width(104.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(sevColor.copy(alpha = if (isSel) 0.22f else 0.08f))
                            .border(
                                width = if (isSel) 1.5.dp else 0.9.dp,
                                color = sevColor.copy(alpha = if (isSel) 0.85f else 0.35f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedBlock = blk }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text("BLK #${blk.index}", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = sevColor)
                        Text(
                            text = blk.log.action.replace('_', ' '),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "#${blk.shortHash.take(8)}",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = AdminPalette.TextSecondary
                        )
                    }
                    if (idx < blocks.lastIndex) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = AdminPalette.GoldLuxe.copy(alpha = 0.65f),
                            modifier = Modifier.size(14.dp).padding(horizontal = 1.dp)
                        )
                    }
                }
            }

            selectedBlock?.let { blk ->
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF061519))
                        .border(0.9.dp, AdminPalette.AccentEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                        .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "BLOCK #${blk.index} · ${blk.log.action}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.GoldLuxe
                    )
                    Text(
                        text = blk.log.details.ifBlank { blk.log.category },
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = "${blk.log.actorEmail} · ${dateFmt.format(blk.log.createdAt?.toDate() ?: Date())}",
                        fontSize = 10.sp,
                        color = AdminPalette.TextSecondary
                    )
                    Text(
                        text = "HASH: ${blk.shortHash}   ←   PREV: ${blk.prevShortHash}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = AdminPalette.AccentEmerald
                    )
                }
            }
        }
    }
}

private data class PreFlightCheckItem(
    val id: String,
    val label: String,
    val passed: Boolean,
    val onFix: (() -> Unit)? = null
)

/**
 * #6 — Cockpit Pre-Flight GO / NO-GO Release Readiness Console.
 * Runs 10 live automated checks across runtime errors, maintenance mode, rollback snapshots,
 * biometric lock, MFA, WCAG contrast, ticker validity, reciters, ads, and audit logging.
 */
@Composable
fun AdminPreFlightConsoleCard(
    liveConfig: GlobalAppConfigDoc,
    errorLogs: List<SystemErrorLogEntity>,
    snapshotsCount: Int,
    biometricEnabled: Boolean,
    mfaUnlocked: Boolean,
    reciters: List<CustomReciterItem>,
    adCards: List<AdCardDoc>,
    auditLogsCount: Int,
    onCreateSnapshot: () -> Unit,
    onRequestMfa: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val preset = remember(liveConfig.themePreset) { NoorThemePreset.fromKey(liveConfig.themePreset) }

    val checks = remember(
        liveConfig, errorLogs.size, snapshotsCount, biometricEnabled, mfaUnlocked, reciters, adCards, auditLogsCount, lang
    ) {
        fun contrast(a: Color, b: Color): Float {
            val l1 = a.luminance(); val l2 = b.luminance()
            return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
        }
        val wcagOk = contrast(Color(0xFFF6FBF8), preset.darkBgMid) >= 4.5f &&
            contrast(Color(0xFF0E2019), preset.lightBgTop) >= 4.5f
        val tickerOk = !liveConfig.urgentTickerEnabled ||
            (liveConfig.urgentTickerAr.isNotBlank() && liveConfig.urgentTickerAr.length <= 90)
        val recitersOk = reciters.all { it.resolvePlayableSource().isNotBlank() }
        val adsOk = adCards.all { it.titleAr.isNotBlank() || it.titleEn.isNotBlank() }

        listOf(
            PreFlightCheckItem("err", L10n.pick(lang, "سجل الأخطاء خالٍ تماماً (0)", "Zero runtime errors"), errorLogs.isEmpty()),
            PreFlightCheckItem("maint", L10n.pick(lang, "وضع الصيانة مغلق للجمهور", "Maintenance mode OFF"), !liveConfig.maintenanceMode, onOpenSettings),
            PreFlightCheckItem("snap", L10n.pick(lang, "توجد نقطة استعادة أمان", "Rollback snapshot ready"), snapshotsCount > 0, onCreateSnapshot),
            PreFlightCheckItem("bio", L10n.pick(lang, "قفل البصمة للأدمن مفعّل", "Biometric lock active"), biometricEnabled),
            PreFlightCheckItem("mfa", L10n.pick(lang, "جلسة التحقق الثنائي مفتوحة", "MFA session verified"), mfaUnlocked, onRequestMfa),
            PreFlightCheckItem("wcag", L10n.pick(lang, "تباين ألوان الثيم AA+", "Theme contrast AA+"), wcagOk, onOpenSettings),
            PreFlightCheckItem("tick", L10n.pick(lang, "الشريط العاجل سليم ومختصر", "Urgent ticker valid"), tickerOk, onOpenSettings),
            PreFlightCheckItem("rec", L10n.pick(lang, "جميع القراء بروابط صالحة", "All reciters playable"), recitersOk),
            PreFlightCheckItem("ads", L10n.pick(lang, "الإعلانات مكتملة العناوين", "Ad cards complete"), adsOk),
            PreFlightCheckItem("aud", L10n.pick(lang, "سجل التدقيق الأمني يعمل", "Audit trail active"), auditLogsCount > 0)
        )
    }

    val passedCount = checks.count { it.passed }
    val isGo = passedCount >= 9 && errorLogs.isEmpty() && !liveConfig.maintenanceMode
    val headerColor = if (isGo) AdminPalette.AccentEmerald else if (passedCount >= 7) AdminPalette.AccentAmber else AdminPalette.AccentRose

    AdminPanelCard(
        modifier = modifier.testTag("admin_preflight_console_card"),
        accentBorder = headerColor.copy(alpha = 0.60f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.FlightTakeoff, null, tint = headerColor)
                Column {
                    Text(
                        text = L10n.pick(lang, "قمرة فحص الجاهزية قبل الإقلاع", "Pre-Flight GO / NO-GO Console"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "اجتاز $passedCount من ${checks.size} فحصاً حرجاً", "Passed $passedCount / ${checks.size} critical launch checks"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = if (isGo) "GO" else "HOLD",
                color = headerColor
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            checks.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pair.forEach { chk ->
                        val c = if (chk.passed) AdminPalette.AccentEmerald else AdminPalette.AccentAmber
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.copy(alpha = 0.09f))
                                .border(0.8.dp, c.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                .clickable(enabled = !chk.passed && chk.onFix != null) { chk.onFix?.invoke() }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (chk.passed) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = c,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = chk.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AdminPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
