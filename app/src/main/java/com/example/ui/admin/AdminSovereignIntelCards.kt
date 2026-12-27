package com.example.ui.admin

import android.Manifest
import android.app.AlarmManager
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// 1) REAL STORAGE & CACHE FORENSICS X-RAY (Actual on-device filesystem scan)
// ─────────────────────────────────────────────────────────────────────────────

private data class StorageSlice(
    val labelAr: String,
    val labelEn: String,
    val bytes: Long,
    val fileCount: Int,
    val color: Color
)

private data class StorageForensicsSnapshot(
    val slices: List<StorageSlice>,
    val totalBytes: Long,
    val totalFiles: Int,
    val cacheBytes: Long
)

private fun dirStats(dir: File?): Pair<Long, Int> {
    if (dir == null || !dir.exists()) return 0L to 0
    var bytes = 0L
    var count = 0
    val stack = ArrayDeque<File>()
    stack.add(dir)
    while (stack.isNotEmpty()) {
        val current = stack.removeLast()
        val children = current.listFiles() ?: continue
        for (child in children) {
            if (child.isDirectory) {
                stack.add(child)
            } else {
                bytes += child.length().coerceAtLeast(0L)
                count++
            }
        }
    }
    return bytes to count
}

private fun formatBytesCompact(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

private fun scanStorageForensics(context: Context): StorageForensicsSnapshot {
    val filesDir = context.filesDir
    val cacheDir = context.cacheDir
    val dbDir = context.getDatabasePath("placeholder").parentFile
    val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")

    // Classify real subdirectories cleanly without double-counting
    var mushafBytes = 0L; var mushafCount = 0
    var audioBytes = 0L; var audioCount = 0
    var otherFilesBytes = 0L; var otherFilesCount = 0

    filesDir?.listFiles()?.forEach { entry ->
        val (b, c) = if (entry.isDirectory) dirStats(entry) else entry.length() to 1
        val nameLower = entry.name.lowercase(Locale.US)
        when {
            "mushaf" in nameLower || "quran" in nameLower || "page" in nameLower -> {
                mushafBytes += b; mushafCount += c
            }
            "audio" in nameLower || "recit" in nameLower || "mp3" in nameLower || "adhan" in nameLower -> {
                audioBytes += b; audioCount += c
            }
            else -> {
                otherFilesBytes += b; otherFilesCount += c
            }
        }
    }

    val (dbBytes, dbCount) = dirStats(dbDir)
    val (prefBytes, prefCount) = dirStats(prefsDir)
    val (cacheBytes, cacheCount) = dirStats(cacheDir)

    val slices = listOf(
        StorageSlice("صفحات المصحف", "Mushaf Pages", mushafBytes, mushafCount, AdminPalette.AccentEmerald),
        StorageSlice("الصوتيات والأذان", "Audio & Adhan", audioBytes, audioCount, AdminPalette.AccentCyan),
        StorageSlice("قواعد البيانات", "Databases", dbBytes, dbCount, AdminPalette.AccentIndigo),
        StorageSlice("إعدادات التطبيق المحلية", "Local Preferences", prefBytes, prefCount, AdminPalette.GoldLuxe),
        StorageSlice("ملفات التطبيق", "App Files", otherFilesBytes, otherFilesCount, Color(0xFF94A3B8)),
        StorageSlice("الكاش المؤقت", "Temp Cache", cacheBytes, cacheCount, AdminPalette.AccentAmber)
    )
    return StorageForensicsSnapshot(
        slices = slices,
        totalBytes = slices.sumOf { it.bytes },
        totalFiles = slices.sumOf { it.fileCount },
        cacheBytes = cacheBytes
    )
}

@Composable
fun AdminStorageForensicsXRayCard(
    canPurgeCache: Boolean
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf<StorageForensicsSnapshot?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    suspend fun runScan() {
        isWorking = true
        try {
            snapshot = withContext(Dispatchers.IO) { scanStorageForensics(context) }
        } finally {
            isWorking = false
        }
    }

    LaunchedEffect(Unit) { runScan() }

    AdminPanelCard(
        accentBorder = AdminPalette.AccentAmber.copy(alpha = 0.42f),
        modifier = Modifier.testTag("admin_storage_forensics_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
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
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = AdminPalette.AccentAmber, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "تشريح التخزين والكاش (X-Ray)", "Storage & Cache Forensics"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "مسح فعلي لمجلدات الجهاز بدون أي تقدير وهمي", "Real on-device directory & cache breakdown"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = { if (!isWorking) scope.launch { runScan() } }
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AdminPalette.AccentAmber)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Rescan", tint = AdminPalette.AccentAmber, modifier = Modifier.size(18.dp))
                    }
                }
            }

            val data = snapshot
            if (data != null) {
                val safeTotal = data.totalBytes.coerceAtLeast(1L).toFloat()

                // Real proportional stacked storage bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(AdminPalette.SurfaceElevated)
                ) {
                    var cursorX = 0f
                    data.slices.forEach { slice ->
                        if (slice.bytes > 0L) {
                            val w = ((slice.bytes / safeTotal) * size.width).coerceAtLeast(3f)
                            drawRect(
                                color = slice.color,
                                topLeft = Offset(cursorX, 0f),
                                size = Size(w.coerceAtMost((size.width - cursorX).coerceAtLeast(0f)), size.height)
                            )
                            cursorX += w
                        }
                    }
                }

                // Summary header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = L10n.pick(lang, "الإجمالي الفعلي: ${formatBytesCompact(data.totalBytes)}", "Total: ${formatBytesCompact(data.totalBytes)}"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "${data.totalFiles} ملف", "${data.totalFiles} files"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextMuted
                    )
                }

                // Category breakdown rows
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    data.slices.forEach { slice ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(slice.color))
                                Text(
                                    text = L10n.pick(lang, slice.labelAr, slice.labelEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminPalette.TextSecondary
                                )
                            }
                            Text(
                                text = "${formatBytesCompact(slice.bytes)} · ${slice.fileCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.SemiBold,
                                color = AdminPalette.TextPrimary
                            )
                        }
                    }
                }

                // Safe 1-tap temp cache purge (never touches databases, user data, or encrypted prefs)
                OutlinedButton(
                    onClick = {
                        if (!isWorking && canPurgeCache) {
                            scope.launch {
                                isWorking = true
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                        context.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                                    }
                                }
                                runScan()
                            }
                        }
                    },
                    enabled = canPurgeCache && !isWorking && data.cacheBytes > 0L,
                    border = BorderStroke(0.8.dp, AdminPalette.AccentAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = AdminPalette.AccentAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "تنظيف الكاش المؤقت فقط (${formatBytesCompact(data.cacheBytes)})",
                            "Purge Temp Cache Only (${formatBytesCompact(data.cacheBytes)})"
                        ),
                        color = AdminPalette.AccentAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2) LIVE MULTI-ENDPOINT NETWORK PING MATRIX (Real HTTPS latency to NOOR CDNs)
// ─────────────────────────────────────────────────────────────────────────────

private data class ProbeTarget(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val url: String,
    val method: String = "HEAD"
)

private data class ProbeResult(
    val target: ProbeTarget,
    val rttMs: Long,
    val statusCode: Int,
    val reachable: Boolean
)

private val noorProbeTargets = listOf(
    ProbeTarget("weather", "خادم الطقس وليلة القدر", "Open-Meteo Weather API", "https://api.open-meteo.com/v1/forecast?latitude=21.4225&longitude=39.8262&current=weather_code", "GET"),
    ProbeTarget("alquran", "خادم التفسير والبحث", "AlQuran Cloud API", "https://api.alquran.cloud/v1/ayah/1:1/quran-uthmani", "GET"),
    ProbeTarget("mushaf", "صور صفحات المصحف", "Madinah Mushaf CDN", "https://android.quran.com/data/width_1024/page001.png", "HEAD"),
    ProbeTarget("radio", "البث الإذاعي القرآني", "Quran Radio CDN", "https://backup.qurango.net/radio/tarateel", "HEAD"),
    ProbeTarget("cloud", "مزامنة السحابة", "Firestore Endpoint", "https://firestore.googleapis.com/", "HEAD")
)

private suspend fun probeEndpoint(target: ProbeTarget): ProbeResult = withContext(Dispatchers.IO) {
    val startNs = SystemClock.elapsedRealtimeNanos()
    runCatching {
        val conn = (URL(target.url).openConnection() as HttpURLConnection).apply {
            requestMethod = target.method
            connectTimeout = 4_500
            readTimeout = 4_500
            useCaches = false
            instanceFollowRedirects = true
        }
        try {
            val code = conn.responseCode
            val rtt = ((SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000L).coerceAtLeast(1L)
            ProbeResult(target, rtt, code, reachable = code in 100..499)
        } finally {
            conn.disconnect()
        }
    }.getOrElse {
        val rtt = ((SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000L).coerceAtLeast(0L)
        ProbeResult(target, rtt, 0, reachable = false)
    }
}

@Composable
fun AdminLiveNetworkPingMatrixCard() {
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var results by remember { mutableStateOf<List<ProbeResult>>(emptyList()) }
    var isProbing by remember { mutableStateOf(false) }

    suspend fun runAllProbes() {
        isProbing = true
        try {
            results = coroutineScope {
                noorProbeTargets.map { t -> async { probeEndpoint(t) } }.awaitAll()
            }
        } finally {
            isProbing = false
        }
    }

    LaunchedEffect(Unit) { runAllProbes() }

    val onlineCount = results.count { it.reachable }
    val avgRtt = results.filter { it.reachable }.map { it.rttMs }.takeIf { it.isNotEmpty() }?.average()?.toLong() ?: 0L

    AdminPanelCard(
        accentBorder = AdminPalette.AccentEmerald.copy(alpha = 0.42f),
        modifier = Modifier.testTag("admin_network_ping_matrix_card")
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
                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = AdminPalette.AccentEmerald, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "مصفوفة نبض الخوادم الحية", "Live Endpoint Ping Matrix"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "قياس زمن استجابة حقيقي لكل خدمة يعتمد عليها نور", "Real HTTPS round-trip RTT to NOOR's live services"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
                AdminStatusBadge(
                    label = if (results.isEmpty()) "…" else "$onlineCount/${noorProbeTargets.size} · ${avgRtt}ms",
                    color = when {
                        results.isEmpty() -> AdminPalette.TextMuted
                        onlineCount == noorProbeTargets.size -> AdminPalette.AccentEmerald
                        onlineCount > 0 -> AdminPalette.AccentAmber
                        else -> AdminPalette.AccentRose
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val displayItems = if (results.isNotEmpty()) {
                    results
                } else {
                    noorProbeTargets.map { ProbeResult(it, 0L, 0, false) }
                }
                displayItems.forEach { res ->
                    val statusColor = when {
                        results.isEmpty() -> AdminPalette.TextMuted
                        !res.reachable -> AdminPalette.AccentRose
                        res.rttMs < 350L -> AdminPalette.AccentEmerald
                        res.rttMs < 900L -> AdminPalette.AccentAmber
                        else -> AdminPalette.AccentRose
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AdminPalette.SurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                            Text(
                                text = L10n.pick(lang, res.target.labelAr, res.target.labelEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = when {
                                results.isEmpty() -> L10n.pick(lang, "جارٍ الفحص…", "Probing…")
                                !res.reachable -> L10n.pick(lang, "منقطع", "Offline")
                                else -> "${res.rttMs} ms · ${res.statusCode}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            Button(
                onClick = { if (!isProbing) scope.launch { runAllProbes() } },
                enabled = !isProbing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminPalette.AccentEmerald.copy(alpha = 0.22f),
                    contentColor = AdminPalette.AccentEmerald
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                if (isProbing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AdminPalette.AccentEmerald)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isProbing) L10n.pick(lang, "جارٍ قياس الخوادم…", "Probing Endpoints…")
                    else L10n.pick(lang, "فحص حي الآن", "Probe All Live"),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3) LIVE ANDROID SECURITY & PERMISSION AUDITOR (Real OS posture check)
// ─────────────────────────────────────────────────────────────────────────────

private data class SecurityCheckRow(
    val titleAr: String,
    val titleEn: String,
    val detailAr: String,
    val detailEn: String,
    val passed: Boolean
)

@Composable
fun AdminSecurityEnvironmentAuditorCard() {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current

    val checks = remember(context) {
        val isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val keyguardSecure = runCatching {
            (context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isDeviceSecure == true
        }.getOrDefault(false)
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        val fineLocGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val exactAlarmAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
            }.getOrDefault(false)
        } else true
        val patchDate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.ifBlank { "Unknown" }
        } else "Legacy"

        listOf(
            SecurityCheckRow(
                "حزمة التطبيق للإنتاج", "Release / Debug Build Flag",
                if (!isDebugBuild) "إصدار إنتاجي مقفل" else "بيئة تطوير (Debuggable)",
                if (!isDebugBuild) "Production hardened build" else "Debuggable environment",
                passed = !isDebugBuild
            ),
            SecurityCheckRow(
                "قفل الشاشة الآمن", "Device Lock Security",
                if (keyguardSecure) "محمي برمز أو بصمة" else "غير محمي بقفل شاشة",
                if (keyguardSecure) "Screen lock / biometric active" else "No secure lock screen",
                passed = keyguardSecure
            ),
            SecurityCheckRow(
                "تصريح المنبّه الدقيق للأذان", "Exact Alarm (Adhan)",
                if (exactAlarmAllowed) "مسموح بدقة الثانية" else "يحتاج تفعيل من الإعدادات",
                if (exactAlarmAllowed) "Allowed for precise Adhan" else "Restricted by OS",
                passed = exactAlarmAllowed
            ),
            SecurityCheckRow(
                "تصريح الإشعارات والموقع", "Notifications & Location",
                "${if (notifGranted) "إشعارات ✓" else "إشعارات ✗"} · ${if (fineLocGranted) "موقع دقيق ✓" else "موقع ✗"}",
                "${if (notifGranted) "Notif ✓" else "Notif ✗"} · ${if (fineLocGranted) "GPS ✓" else "GPS ✗"}",
                passed = notifGranted && fineLocGranted
            ),
            SecurityCheckRow(
                "تحديث أمان أندرويد", "OS Security Patch",
                "التاريخ: $patchDate (API ${Build.VERSION.SDK_INT})",
                "Patch: $patchDate (API ${Build.VERSION.SDK_INT})",
                passed = true
            )
        )
    }

    val trustScore = remember(checks) {
        ((checks.count { it.passed }.toFloat() / checks.size.coerceAtLeast(1).toFloat()) * 100f).toInt()
    }
    val scoreColor = when {
        trustScore >= 80 -> AdminPalette.AccentEmerald
        trustScore >= 60 -> AdminPalette.AccentAmber
        else -> AdminPalette.AccentRose
    }

    AdminPanelCard(
        accentBorder = scoreColor.copy(alpha = 0.45f),
        modifier = Modifier.testTag("admin_security_auditor_card")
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
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = scoreColor, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "فاحص أمان الجهاز والأذونات", "Live Security & Permission Audit"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "فحص حي لحالة أندرويد وقفل الجهاز ودقة الأذان", "Real OS security patch, lock & Adhan alarm posture"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(46.dp)) {
                    Canvas(modifier = Modifier.size(46.dp)) {
                        drawArc(
                            color = AdminPalette.SurfaceElevated,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = scoreColor,
                            startAngle = -90f,
                            sweepAngle = 360f * (trustScore / 100f),
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$trustScore",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = scoreColor
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                checks.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AdminPalette.SurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, row.titleAr, row.titleEn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AdminPalette.TextPrimary
                            )
                            Text(
                                text = L10n.pick(lang, row.detailAr, row.detailEn),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = AdminPalette.TextSecondary
                            )
                        }
                        Icon(
                            imageVector = if (row.passed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (row.passed) AdminPalette.AccentEmerald else AdminPalette.AccentAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
