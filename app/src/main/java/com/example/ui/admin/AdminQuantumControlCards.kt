package com.example.ui.admin

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.view.Choreographer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure cryptographic helpers for deterministic canary rollout bucketing and live SHA-256 config drift sealing.
 */
object AdminQuantumCrypto {
    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format(Locale.US, "%02x", b))
        }
        return sb.toString()
    }

    /**
     * Deterministic rollout cohort bucket in 0..99 computed via SHA-256(featureKey:userId).
     */
    fun rolloutBucket(featureKey: String, userId: String): Int {
        val cleanUid = userId.trim().ifEmpty { "anonymous" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$featureKey:$cleanUid".toByteArray(Charsets.UTF_8))
        val unsigned = ((digest[0].toInt() and 0xFF) shl 8) or (digest[1].toInt() and 0xFF)
        return unsigned % 100
    }

    fun isEnabledForUser(featureKey: String, userId: String, rolloutPercent: Int): Boolean {
        val pct = rolloutPercent.coerceIn(0, 100)
        if (pct >= 100) return true
        if (pct <= 0) return false
        return rolloutBucket(featureKey, userId) < pct
    }

    /**
     * Builds a canonical key->value map of live security-critical & product-critical configuration fields.
     */
    fun canonicalConfigMap(
        config: GlobalAppConfigDoc,
        canaryPercents: Map<String, Int>,
        errorCount: Int
    ): LinkedHashMap<String, String> = linkedMapOf(
        "maintenanceMode" to config.maintenanceMode.toString(),
        "forceUpdateEnabled" to config.forceUpdateEnabled.toString(),
        "minSupportedVersion" to config.minSupportedVersion,
        "defaultLanguage" to config.defaultLanguage,
        "themePreset" to config.themePreset,
        "featureQuran" to config.featureQuranEnabled.toString(),
        "featureMushafImages" to config.featureMushafImagesEnabled.toString(),
        "featureAudio" to config.featureAudioEnabled.toString(),
        "featureMemorization" to config.featureMemorizationEnabled.toString(),
        "featureKhatmah" to config.featureKhatmahEnabled.toString(),
        "featureFasting" to config.featureFastingEnabled.toString(),
        "featureNotifications" to config.featureNotificationsEnabled.toString(),
        "featureAds" to config.featureAdsEnabled.toString(),
        "featureMosques" to config.featureMosquesEnabled.toString(),
        "canary_live_sky" to (canaryPercents["live_sky"] ?: 100).toString(),
        "canary_liquid_dock" to (canaryPercents["liquid_dock"] ?: 100).toString(),
        "canary_laylat_qadr" to (canaryPercents["laylat_qadr"] ?: 100).toString(),
        "canary_mushaf_sweep" to (canaryPercents["mushaf_sweep"] ?: 100).toString(),
        "errorCountBucket" to if (errorCount == 0) "0" else if (errorCount <= 3) "1-3" else "4+"
    )

    fun fingerprintConfig(map: Map<String, String>): String {
        val canonical = map.entries.joinToString("|") { "${it.key}=${it.value}" }
        return sha256Hex(canonical)
    }

    fun computeDriftDiff(
        sealedMap: Map<String, String>,
        currentMap: Map<String, String>
    ): List<Triple<String, String, String>> {
        val allKeys = (sealedMap.keys + currentMap.keys).distinct()
        return allKeys.mapNotNull { key ->
            val before = sealedMap[key] ?: "—"
            val after = currentMap[key] ?: "—"
            if (before != after) Triple(key, before, after) else null
        }
    }
}

private data class CanaryFeatureSpec(
    val key: String,
    val labelAr: String,
    val labelEn: String
)

private val canaryFeatures = listOf(
    CanaryFeatureSpec("live_sky", "محرّك السماء والطقس الحي", "Live Sky & Weather Shader"),
    CanaryFeatureSpec("liquid_dock", "شريط الزجاج السائل", "Liquid Glass Bottom Dock"),
    CanaryFeatureSpec("laylat_qadr", "مرصد علامات ليلة القدر", "Laylat al-Qadr Observatory"),
    CanaryFeatureSpec("mushaf_sweep", "أنيميشن تظليل المصحف", "Mushaf Highlight Sweep")
)

internal object AdminQuantumPrefs {
    private const val PREF_NAME = "noor_admin_quantum_suite"
    private const val KEY_SEAL_HASH = "seal_hash"
    private const val KEY_SEAL_MAP = "seal_map"
    private const val KEY_SEAL_AT = "seal_at"

    fun loadCanaryPercents(context: Context): Map<String, Int> {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return canaryFeatures.associate { it.key to sp.getInt("canary_${it.key}", 100).coerceIn(0, 100) }
    }

    fun saveCanaryPercent(context: Context, key: String, percent: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("canary_$key", percent.coerceIn(0, 100))
            .apply()
    }

    fun loadSeal(context: Context): Triple<String, Map<String, String>, Long>? {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val hash = sp.getString(KEY_SEAL_HASH, null) ?: return null
        val rawMap = sp.getString(KEY_SEAL_MAP, "") ?: ""
        val at = sp.getLong(KEY_SEAL_AT, 0L)
        val map = linkedMapOf<String, String>()
        if (rawMap.isNotBlank()) {
            rawMap.split("\n").forEach { line ->
                val idx = line.indexOf('=')
                if (idx > 0) {
                    map[line.substring(0, idx)] = line.substring(idx + 1)
                }
            }
        }
        return Triple(hash, map, at)
    }

    fun saveSeal(context: Context, hash: String, map: Map<String, String>, atMillis: Long) {
        val serialized = map.entries.joinToString("\n") { "${it.key}=${it.value}" }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SEAL_HASH, hash)
            .putString(KEY_SEAL_MAP, serialized)
            .putLong(KEY_SEAL_AT, atMillis)
            .apply()
    }
}

/**
 * 1) Canary Feature Rollout Dial (Deterministic SHA-256 100-Cohort Matrix)
 * Lets Super Admin stage gradual rollouts (0% -> 100%) and verify any user UID's exact bucket.
 */
@Composable
fun AdminCanaryRolloutMatrixCard(
    canControlFeatures: Boolean,
    ownerUid: String,
    onRolloutChanged: (Map<String, Int>) -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var percents by remember { mutableStateOf(AdminQuantumPrefs.loadCanaryPercents(context)) }
    var selectedFeatureKey by remember { mutableStateOf(canaryFeatures.first().key) }
    var testUid by remember { mutableStateOf(ownerUid.ifBlank { "user_sample_01" }) }

    val selectedFeature = remember(selectedFeatureKey) {
        canaryFeatures.firstOrNull { it.key == selectedFeatureKey } ?: canaryFeatures.first()
    }
    val activePct = percents[selectedFeature.key] ?: 100
    val testBucket = remember(selectedFeature.key, testUid) {
        AdminQuantumCrypto.rolloutBucket(selectedFeature.key, testUid)
    }
    val testEnabled = testBucket < activePct

    AdminPanelCard(
        accentBorder = AdminPalette.AccentIndigo.copy(alpha = 0.45f),
        modifier = Modifier.testTag("admin_canary_rollout_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = AdminPalette.AccentIndigo, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "مصفوفة الإطلاق المتدرّج (Canary)", "Canary Rollout Matrix"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "توزيع حتمي بـ SHA-256 على ١٠٠ شريحة مستخدمين", "Deterministic SHA-256 bucketing across 100 user cohorts"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
                AdminStatusBadge(
                    label = "$activePct%",
                    color = if (activePct == 100) AdminPalette.AccentEmerald else AdminPalette.AccentAmber
                )
            }

            // Feature selector chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                canaryFeatures.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { feat ->
                            val isSelected = feat.key == selectedFeature.key
                            val pct = percents[feat.key] ?: 100
                            Surface(
                                onClick = { selectedFeatureKey = feat.key },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) AdminPalette.AccentIndigo.copy(alpha = 0.22f) else AdminPalette.SurfaceElevated,
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.5.dp,
                                    color = if (isSelected) AdminPalette.AccentIndigo else AdminPalette.BorderSubtle
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = L10n.pick(lang, feat.labelAr, feat.labelEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AdminPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pct == 100) AdminPalette.AccentEmerald else AdminPalette.AccentAmber
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Real 10x10 (100-cohort) SHA-256 activation matrix
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AdminPalette.BgCanvas.copy(alpha = 0.72f))
                    .border(0.7.dp, AdminPalette.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                val cols = 20
                val rows = 5
                val gap = 3.dp.toPx()
                val cellW = (size.width - gap * (cols - 1)) / cols
                val cellH = (size.height - gap * (rows - 1)) / rows
                for (bucket in 0 until 100) {
                    val col = bucket % cols
                    val row = bucket / cols
                    val x = col * (cellW + gap)
                    val y = row * (cellH + gap)
                    val isOn = bucket < activePct
                    val isTargetBucket = bucket == testBucket
                    drawRoundRect(
                        color = when {
                            isTargetBucket && isOn -> AdminPalette.GoldLuxe
                            isTargetBucket && !isOn -> AdminPalette.AccentRose
                            isOn -> AdminPalette.AccentEmerald.copy(alpha = 0.78f)
                            else -> AdminPalette.SurfaceElevated.copy(alpha = 0.9f)
                        },
                        topLeft = Offset(x, y),
                        size = Size(cellW, cellH),
                        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                    )
                }
            }

            // Rollout slider + quick preset buttons
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Slider(
                    value = activePct.toFloat(),
                    onValueChange = { next ->
                        if (canControlFeatures) {
                            val snapped = (next / 5f).roundToInt() * 5
                            val updated = percents.toMutableMap().apply { put(selectedFeature.key, snapped) }
                            percents = updated
                            AdminQuantumPrefs.saveCanaryPercent(context, selectedFeature.key, snapped)
                            onRolloutChanged(updated)
                        }
                    },
                    valueRange = 0f..100f,
                    enabled = canControlFeatures,
                    colors = SliderDefaults.colors(
                        thumbColor = AdminPalette.GoldLuxe,
                        activeTrackColor = AdminPalette.AccentEmerald,
                        inactiveTrackColor = AdminPalette.SurfaceElevated
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(0, 5, 25, 50, 100).forEach { preset ->
                        Surface(
                            onClick = {
                                if (canControlFeatures) {
                                    val updated = percents.toMutableMap().apply { put(selectedFeature.key, preset) }
                                    percents = updated
                                    AdminQuantumPrefs.saveCanaryPercent(context, selectedFeature.key, preset)
                                    onRolloutChanged(updated)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (activePct == preset) AdminPalette.GoldLuxe.copy(alpha = 0.22f) else AdminPalette.SurfaceElevated,
                            modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$preset%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (activePct == preset) FontWeight.Bold else FontWeight.Medium,
                                    color = if (activePct == preset) AdminPalette.GoldLuxe else AdminPalette.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Live UID cohort bucket verifier
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = testUid,
                    onValueChange = { testUid = it },
                    label = { Text(L10n.pick(lang, "اختبار معرّف مستخدم", "Verify User UID"), fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = (if (testEnabled) AdminPalette.AccentEmerald else AdminPalette.AccentRose).copy(alpha = 0.16f),
                    border = BorderStroke(
                        width = 0.8.dp,
                        color = (if (testEnabled) AdminPalette.AccentEmerald else AdminPalette.AccentRose).copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "#$testBucket",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (testEnabled) AdminPalette.AccentEmerald else AdminPalette.AccentRose
                        )
                        Text(
                            text = if (testEnabled) L10n.pick(lang, "مفعّل", "ON") else L10n.pick(lang, "موقوف", "OFF"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextPrimary
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2) Live Device Frame-Budget & Memory Microscope
 * Uses real Choreographer frame callbacks, ActivityManager memory info, Runtime JVM heap,
 * and PowerManager thermal status (API 29+) with ZERO fake/simulated telemetry.
 */
@Composable
fun AdminFrameBudgetMicroscopeCard() {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val fpsSamples = remember { mutableStateListOf<Float>() }
    var currentFps by remember { mutableFloatStateOf(0f) }
    var droppedFrames by remember { mutableIntStateOf(0) }
    var heapUsedMb by remember { mutableIntStateOf(0) }
    var heapMaxMb by remember { mutableIntStateOf(0) }
    var sysAvailMb by remember { mutableIntStateOf(0) }
    var thermalLabel by remember { mutableStateOf("—") }
    var isSampling by remember { mutableStateOf(true) }

    DisposableEffect(isSampling) {
        if (!isSampling) return@DisposableEffect onDispose {}

        val choreographer = Choreographer.getInstance()
        var lastFrameNs = 0L
        var accumFrames = 0
        var accumNs = 0L
        var active = true

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!active) return
                if (lastFrameNs > 0L) {
                    val deltaNs = (frameTimeNanos - lastFrameNs).coerceAtLeast(1L)
                    if (deltaNs > 24_000_000L) droppedFrames++
                    accumNs += deltaNs
                    accumFrames++
                    if (accumNs >= 400_000_000L) {
                        val fps = (accumFrames * 1_000_000_000f / accumNs.toFloat()).coerceIn(1f, 120f)
                        currentFps = fps
                        fpsSamples.add(fps)
                        while (fpsSamples.size > 36) {
                            fpsSamples.removeAt(0)
                        }
                        val rt = Runtime.getRuntime()
                        heapUsedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt()
                        heapMaxMb = (rt.maxMemory() / (1024L * 1024L)).toInt()

                        runCatching {
                            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                            if (am != null) {
                                val mi = ActivityManager.MemoryInfo()
                                am.getMemoryInfo(mi)
                                sysAvailMb = (mi.availMem / (1024L * 1024L)).toInt()
                            }
                        }

                        thermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                            when (pm?.currentThermalStatus) {
                                PowerManager.THERMAL_STATUS_NONE -> L10n.pick(lang, "بارد/طبيعي", "Nominal")
                                PowerManager.THERMAL_STATUS_LIGHT -> L10n.pick(lang, "دافئ خفيف", "Light")
                                PowerManager.THERMAL_STATUS_MODERATE -> L10n.pick(lang, "متوسط", "Moderate")
                                PowerManager.THERMAL_STATUS_SEVERE,
                                PowerManager.THERMAL_STATUS_CRITICAL,
                                PowerManager.THERMAL_STATUS_EMERGENCY -> L10n.pick(lang, "مرتفع", "Severe")
                                else -> L10n.pick(lang, "طبيعي", "Normal")
                            }
                        } else {
                            L10n.pick(lang, "غير مدعوم < 10", "API < 29")
                        }
                        accumFrames = 0
                        accumNs = 0L
                    }
                }
                lastFrameNs = frameTimeNanos
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)

        onDispose {
            active = false
            choreographer.removeFrameCallback(callback)
        }
    }

    val fpsColor by animateColorAsState(
        targetValue = when {
            currentFps >= 54f -> AdminPalette.AccentEmerald
            currentFps >= 35f -> AdminPalette.AccentAmber
            else -> AdminPalette.AccentRose
        },
        animationSpec = tween(300),
        label = "admin_fps_color"
    )

    AdminPanelCard(
        accentBorder = AdminPalette.AccentCyan.copy(alpha = 0.45f),
        modifier = Modifier.testTag("admin_frame_budget_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = AdminPalette.AccentCyan, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "مجهر الأداء الحقيقي (FPS & RAM)", "Live Performance Microscope"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "قراءة مباشرة من Choreographer وذاكرة الجهاز الفعلية", "Live readings from device Choreographer & heap"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
                AdminStatusBadge(
                    label = if (currentFps > 0f) "${currentFps.roundToInt()} FPS" else "…",
                    color = fpsColor
                )
            }

            // Real-time scrolling FPS oscilloscope
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AdminPalette.BgCanvas.copy(alpha = 0.78f))
                    .border(0.7.dp, AdminPalette.BorderSubtle, RoundedCornerShape(12.dp))
            ) {
                val padY = 10.dp.toPx()
                val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                val target60Y = padY + usableH * (1f - 60f / 120f)
                drawLine(
                    color = AdminPalette.AccentEmerald.copy(alpha = 0.25f),
                    start = Offset(0f, target60Y),
                    end = Offset(size.width, target60Y),
                    strokeWidth = 1.dp.toPx()
                )
                if (fpsSamples.size >= 2) {
                    val stepX = size.width / (fpsSamples.size - 1).coerceAtLeast(1)
                    val path = Path()
                    fpsSamples.forEachIndexed { idx, fps ->
                        val x = idx * stepX
                        val y = padY + usableH * (1f - (fps / 120f).coerceIn(0f, 1f))
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(listOf(AdminPalette.AccentCyan, fpsColor)),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MicroStatChip(
                    label = L10n.pick(lang, "الذاكرة المستخدمة", "Heap"),
                    value = "$heapUsedMb / $heapMaxMb MB",
                    color = AdminPalette.AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                MicroStatChip(
                    label = L10n.pick(lang, "المتاحة بالنظام", "Free RAM"),
                    value = "$sysAvailMb MB",
                    color = AdminPalette.AccentEmerald,
                    modifier = Modifier.weight(1f)
                )
                MicroStatChip(
                    label = L10n.pick(lang, "حرارة الجهاز", "Thermal"),
                    value = thermalLabel,
                    color = AdminPalette.GoldLuxe,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { isSampling = !isSampling },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    border = BorderStroke(0.8.dp, AdminPalette.BorderSubtle)
                ) {
                    Text(
                        text = if (isSampling) L10n.pick(lang, "إيقاف مؤقت", "Pause") else L10n.pick(lang, "استئناف القياس", "Resume"),
                        color = AdminPalette.TextPrimary
                    )
                }
                Button(
                    onClick = {
                        val report = buildString {
                            appendLine("NOOR Super Admin Runtime Diagnostic")
                            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (API ${Build.VERSION.SDK_INT})")
                            appendLine("Live FPS: ${currentFps.roundToInt()} | Drops (>24ms): $droppedFrames")
                            appendLine("JVM Heap: $heapUsedMb / $heapMaxMb MB | Free RAM: $sysAvailMb MB")
                            appendLine("Thermal: $thermalLabel")
                        }
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(share, "NOOR Diagnostics"))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminPalette.AccentCyan.copy(alpha = 0.22f),
                        contentColor = AdminPalette.AccentCyan
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.pick(lang, "تصدير التقرير", "Share Report"))
                }
            }
        }
    }
}

/**
 * 3) Cryptographic Config Drift Seal (Real SHA-256 Fingerprinting + Live Field-by-Field Diff)
 */
@Composable
fun AdminConfigDriftSealCard(
    globalConfig: GlobalAppConfigDoc,
    canaryPercents: Map<String, Int>,
    errorCount: Int,
    canSealBaseline: Boolean
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var sealedState by remember { mutableStateOf(AdminQuantumPrefs.loadSeal(context)) }

    val currentMap = remember(globalConfig, canaryPercents, errorCount) {
        AdminQuantumCrypto.canonicalConfigMap(globalConfig, canaryPercents, errorCount)
    }
    val currentHash = remember(currentMap) {
        AdminQuantumCrypto.fingerprintConfig(currentMap)
    }

    val driftDiff = remember(sealedState, currentMap) {
        val sealed = sealedState ?: return@remember emptyList()
        AdminQuantumCrypto.computeDriftDiff(sealed.second, currentMap)
    }
    val isVerified = sealedState != null && sealedState!!.first == currentHash

    val badgeColor = when {
        sealedState == null -> AdminPalette.AccentAmber
        isVerified -> AdminPalette.AccentEmerald
        else -> AdminPalette.AccentRose
    }

    AdminPanelCard(
        accentBorder = badgeColor.copy(alpha = 0.50f),
        modifier = Modifier.testTag("admin_config_drift_seal_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (isVerified) Icons.Rounded.VerifiedUser else Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = L10n.pick(lang, "ختم النزاهة المشفّر (Drift Seal)", "Config Integrity Drift Seal"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary
                        )
                        Text(
                            text = L10n.pick(lang, "بصمة SHA-256 تكشف أي تغيير غير مرخّص بالإعدادات", "Real SHA-256 fingerprint detecting any config drift"),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
                AdminStatusBadge(
                    label = when {
                        sealedState == null -> L10n.pick(lang, "غير مختوم", "Unsealed")
                        isVerified -> L10n.pick(lang, "مطابق ✓", "Verified")
                        else -> L10n.pick(lang, "تغيّر (${driftDiff.size})", "Drift (${driftDiff.size})")
                    },
                    color = badgeColor
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AdminPalette.BgCanvas.copy(alpha = 0.72f),
                border = BorderStroke(0.6.dp, AdminPalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = L10n.pick(lang, "البصمة الحالية:", "Active SHA-256:"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextMuted
                    )
                    Text(
                        text = currentHash.take(32) + "…",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = badgeColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (driftDiff.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    driftDiff.take(5).forEach { (key, before, after) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(AdminPalette.AccentRose.copy(alpha = 0.10f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = AdminPalette.AccentRose, modifier = Modifier.size(14.dp))
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = AdminPalette.TextPrimary
                                )
                            }
                            Text(
                                text = "$before → $after",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = AdminPalette.AccentRose,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    AdminQuantumPrefs.saveSeal(context, currentHash, currentMap, now)
                    sealedState = Triple(currentHash, currentMap, now)
                },
                enabled = canSealBaseline,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminPalette.GoldLuxe.copy(alpha = 0.22f),
                    contentColor = AdminPalette.GoldLuxe
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (sealedState == null) {
                        L10n.pick(lang, "ختم الحالة الحالية كمرجع موثوق", "Seal Current State as Baseline")
                    } else {
                        L10n.pick(lang, "تحديث الختم المرجعي", "Re-Seal Trusted Baseline")
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MicroStatChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AdminPalette.SurfaceElevated,
        border = BorderStroke(0.5.dp, AdminPalette.BorderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = AdminPalette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
        }
    }
}
