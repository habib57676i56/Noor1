package com.example.ui.admin

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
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
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class EcosystemEndpoint(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val url: String
)

private data class EndpointProbeResult(
    val endpoint: EcosystemEndpoint,
    val statusCode: Int,
    val latencyMs: Long,
    val healthy: Boolean
)

/**
 * #5 — Full Ecosystem Live Health Matrix.
 * Runs real concurrent HttpURLConnection probes on Dispatchers.IO against NOOR's core services:
 * Prayer API, Quran Cloud API, Overpass Mosques, Google Satellite Tiles, Esri Imagery & OSM Streets.
 */
@Composable
fun AdminEcosystemHealthMatrixCard(
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val endpoints = remember {
        listOf(
            EcosystemEndpoint("aladhan", "خادم مواقيت الصلاة", "AlAdhan Prayer API", "https://api.aladhan.com/v1/timings?latitude=21.4225&longitude=39.8262&method=4"),
            EcosystemEndpoint("quran", "خادم القرآن والتفسير", "AlQuran Cloud API", "https://api.alquran.cloud/v1/surah/1"),
            EcosystemEndpoint("overpass", "خادم المساجد القريبة", "Overpass Mosques", "https://overpass-api.de/api/status"),
            EcosystemEndpoint("gsat", "صور القمر الصناعي (Google)", "Google Satellite Tiles", "https://mt0.google.com/vt/lyrs=y&x=2&y=1&z=2"),
            EcosystemEndpoint("esri", "صور القمر الصناعي (Esri)", "Esri World Imagery", "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/2/1/2"),
            EcosystemEndpoint("osm", "خرائط الشوارع (OSM)", "OpenStreetMap Tiles", "https://tile.openstreetmap.org/2/2/1.png")
        )
    }

    var results by remember { mutableStateOf<List<EndpointProbeResult>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }

    fun runSweep() {
        if (isScanning) return
        isScanning = true
        scope.launch {
            val probed = withContext(Dispatchers.IO) {
                coroutineScope {
                    endpoints.map { ep ->
                        async { probeEndpoint(ep) }
                    }.awaitAll()
                }
            }
            results = probed
            isScanning = false
        }
    }

    val healthyCount = results.count { it.healthy }
    val avgLatency = remember(results) {
        val ok = results.filter { it.healthy }
        if (ok.isEmpty()) 0L else ok.sumOf { it.latencyMs } / ok.size
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_ecosystem_health_card"),
        accentBorder = AdminPalette.AccentEmerald.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.NetworkCheck, null, tint = AdminPalette.AccentEmerald)
                Column {
                    Text(
                        text = L10n.pick(lang, "مصفوفة صحة خوادم النظام الحي", "Full Ecosystem Health Matrix"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = if (results.isEmpty()) {
                            L10n.pick(lang, "اختبار مباشر لـ 6 خدمات خارجية بزمن الاستجابة", "Live probe across 6 external services (ms & HTTP)")
                        } else {
                            L10n.pick(lang, "$healthyCount/${results.size} تعمل · متوسط ${avgLatency}ms", "$healthyCount/${results.size} UP · avg ${avgLatency}ms")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            if (results.isNotEmpty()) {
                AdminStatusBadge(
                    label = "${healthyCount}/${results.size}",
                    color = if (healthyCount == results.size) AdminPalette.AccentEmerald else AdminPalette.AccentAmber
                )
            }
        }

        if (results.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                results.forEach { res ->
                    val statusColor = when {
                        !res.healthy -> AdminPalette.AccentRose
                        res.latencyMs < 700L -> AdminPalette.AccentEmerald
                        else -> AdminPalette.AccentAmber
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusColor.copy(alpha = 0.08f))
                            .border(0.8.dp, statusColor.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L10n.pick(lang, res.endpoint.nameAr, res.endpoint.nameEn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (res.statusCode > 0) "HTTP ${res.statusCode}" else "ERR",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextSecondary
                            )
                            Text(
                                text = "${res.latencyMs} ms",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = ::runSweep,
            enabled = !isScanning,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AdminPalette.AccentEmerald,
                contentColor = Color(0xFF031B14)
            )
        ) {
            if (isScanning) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF031B14))
                Spacer(modifier = Modifier.width(8.dp))
                Text(L10n.pick(lang, "جاري فحص جميع الخوادم...", "Probing all services..."), fontWeight = FontWeight.ExtraBold)
            } else {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L10n.pick(lang, "تشغيل فحص صحة الخوادم الآن", "Run Full Ecosystem Health Sweep"), fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

private fun probeEndpoint(ep: EcosystemEndpoint): EndpointProbeResult {
    val start = System.currentTimeMillis()
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(ep.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 5000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "NoorIslamicApp/4.2 HealthProbe")
        }
        val code = conn.responseCode
        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
        EndpointProbeResult(ep, code, elapsed, code in 200..399)
    } catch (_: Exception) {
        EndpointProbeResult(ep, 0, (System.currentTimeMillis() - start).coerceAtLeast(1L), false)
    } finally {
        conn?.disconnect()
    }
}

private data class PosterPalettePreset(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val bgTop: Int,
    val bgMid: Int,
    val bgBot: Int,
    val accentHex: Int
)

/**
 * #6 — Royal Poster & Announcement Card Studio.
 * Generates a high-resolution 1080×1350 PNG greeting or announcement poster in 1 tap,
 * complete with live preview, editable headline/body/footer, 4 royal palettes & FileProvider share.
 */
@Composable
fun AdminRoyalPosterStudioCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val palettes = remember {
        listOf(
            PosterPalettePreset("emerald", "زمردي ذهبي", "Emerald Gold", 0xFF061E19.toInt(), 0xFF0B352D.toInt(), 0xFF041411.toInt(), 0xFFE6C56E.toInt()),
            PosterPalettePreset("sapphire", "ياقوتي ليلي", "Midnight Sapphire", 0xFF061329.toInt(), 0xFF0D2850.toInt(), 0xFF040C1B.toInt(), 0xFF7DD3FC.toInt()),
            PosterPalettePreset("cordoba", "قرطبي وردي", "Cordoba Rose", 0xFF220B17.toInt(), 0xFF3E162B.toInt(), 0xFF14070D.toInt(), 0xFFF9A8D4.toInt()),
            PosterPalettePreset("amber", "رمال الصحراء", "Desert Pearl", 0xFF221708.toInt(), 0xFF3D2A10.toInt(), 0xFF150E05.toInt(), 0xFFFDE68A.toInt())
        )
    }

    var selectedPalette by remember { mutableStateOf(palettes.first()) }
    var headline by remember { mutableStateOf("تقبّل الله طاعتكم") }
    var bodyText by remember { mutableStateOf("لا تنسوا أذكار الصباح والمساء ووردكم اليومي من القرآن الكريم") }
    var footerTag by remember { mutableStateOf("تطبيق نور · NOOR") }

    val accentColor = Color(selectedPalette.accentHex)

    AdminPanelCard(
        modifier = modifier.testTag("admin_royal_poster_studio_card"),
        accentBorder = accentColor.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = accentColor)
                Column {
                    Text(
                        text = L10n.pick(lang, "استوديو البطاقات المصوّرة الملكية", "Royal Poster Studio"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "صمّم إعلاناً أو تهنئة بدقة 1080×1350 وشاركها فوراً", "Generate & share a 1080×1350 royal PNG card"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(label = "PNG", color = accentColor)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live preview card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(selectedPalette.bgTop), Color(selectedPalette.bgMid), Color(selectedPalette.bgBot))
                    )
                )
                .border(1.6.dp, accentColor, RoundedCornerShape(18.dp))
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = footerTag.ifBlank { "NOOR" },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = headline.ifBlank { "NOOR" },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(palettes, key = { it.id }) { p ->
                AdminFilterPill(
                    label = L10n.pick(lang, p.labelAr, p.labelEn),
                    selected = selectedPalette.id == p.id,
                    onClick = { selectedPalette = p }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = headline,
            onValueChange = { headline = it },
            singleLine = true,
            label = { Text(L10n.pick(lang, "العنوان الرئيسي", "Poster Headline")) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = bodyText,
            onValueChange = { bodyText = it },
            minLines = 2,
            maxLines = 3,
            label = { Text(L10n.pick(lang, "النص أو الرسالة", "Message Body")) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = footerTag,
            onValueChange = { footerTag = it },
            singleLine = true,
            label = { Text(L10n.pick(lang, "التوقيع أسفل البطاقة", "Footer Signature")) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                exportRoyalPosterPng(context, selectedPalette, headline, bodyText, footerTag)
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = Color.Black
            )
        ) {
            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(L10n.pick(lang, "توليد ومشاركة البطاقة الملكية (PNG)", "Generate & Share Royal Poster"), fontWeight = FontWeight.ExtraBold)
        }
    }
}

private fun exportRoyalPosterPng(
    context: Context,
    palette: PosterPalettePreset,
    headline: String,
    bodyText: String,
    footerTag: String
) {
    runCatching {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(palette.bgTop, palette.bgMid, palette.bgBot),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f
            color = palette.accentHex
        }
        c.drawRoundRect(RectF(54f, 54f, w - 54f, h - 54f), 46f, 46f, outerBorder)

        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = palette.accentHex
            alpha = 140
        }
        c.drawRoundRect(RectF(78f, 78f, w - 78f, h - 78f), 34f, 34f, innerBorder)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentHex
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(footerTag.ifBlank { "NOOR" }, w / 2f, 220f, tagPaint)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(headline.ifBlank { "NOOR" }, w / 2f, 520f, headPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6FFFFFF.toInt()
            textSize = 44f
            textAlign = Paint.Align.CENTER
        }
        // Simple word-wrap centered lines
        val words = bodyText.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = ""
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (bodyPaint.measureText(candidate) <= w - 210f) current = candidate
            else {
                if (current.isNotEmpty()) lines += current
                current = word
            }
        }
        if (current.isNotEmpty()) lines += current

        var y = 660f
        lines.take(6).forEach { line ->
            c.drawText(line, w / 2f, y, bodyPaint)
            y += 66f
        }

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentHex
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()), w / 2f, h - 135f, datePaint)

        val dir = File(context.cacheDir, "shared_posters").apply { mkdirs() }
        val file = File(dir, "noor_poster_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share NOOR Poster"))
    }
}
