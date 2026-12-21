package com.example.ui.screens.companions

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.catalog.AdhkarCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.domain.model.AdhkarCategory
import com.example.domain.model.SurahMeta
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import kotlinx.coroutines.delay
import org.json.JSONObject

// ─────────────────────────────────────────────────────────────────────────────
// #5 — 114-Surah Hifz Heatmap (Mastery Grid + Radial 6,236 Ayahs Ring)
// ─────────────────────────────────────────────────────────────────────────────

private val HeatUnstarted = Color(0xFF6B7280)
private val HeatLearning = Color(0xFFE05A47)
private val HeatReview = Color(0xFFD9A441)
private val HeatMastered = Color(0xFF1FA876)

private fun heatColor(status: Int): Color = when (status) {
    3 -> HeatMastered
    2 -> HeatReview
    1 -> HeatLearning
    else -> HeatUnstarted
}

@Composable
fun HifzHeatmapScreen(
    onOpenDictation: (Int) -> Unit,
    onOpenMushaf: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current
    val prefs = remember { context.getSharedPreferences("noor_hifz_heatmap_prefs", Context.MODE_PRIVATE) }

    var statusMap by remember {
        mutableStateOf(
            runCatching {
                val raw = prefs.getString("map_json", null)
                if (raw.isNullOrBlank()) {
                    // Seed sensible starter only on first open: Al-Fatihah & Al-Ikhlas
                    emptyMap<Int, Int>()
                } else {
                    val obj = JSONObject(raw)
                    val out = mutableMapOf<Int, Int>()
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        k.toIntOrNull()?.let { out[it] = obj.optInt(k, 0).coerceIn(0, 3) }
                    }
                    out.toMap()
                }
            }.getOrDefault(emptyMap())
        )
    }

    fun updateStatus(surahNum: Int, status: Int) {
        val next = statusMap.toMutableMap()
        if (status == 0) next.remove(surahNum) else next[surahNum] = status
        statusMap = next
        val obj = JSONObject()
        next.forEach { (k, v) -> obj.put(k.toString(), v) }
        prefs.edit().putString("map_json", obj.toString()).apply()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    var filterStatus by remember { mutableIntStateOf(-1) } // -1 = all
    var selectedSurah by remember { mutableStateOf<SurahMeta?>(null) }

    val allSurahs = SurahCatalog.allSurahs
    val totalAyahs = 6236
    val weightedAyahs = remember(statusMap) {
        var sum = 0f
        allSurahs.forEach { s ->
            when (statusMap[s.number] ?: 0) {
                3 -> sum += s.verseCount
                2 -> sum += s.verseCount * 0.65f
                1 -> sum += s.verseCount * 0.25f
            }
        }
        sum.toInt()
    }
    val masteredCount = remember(statusMap) { statusMap.count { it.value == 3 } }
    val reviewCount = remember(statusMap) { statusMap.count { it.value == 2 } }
    val learningCount = remember(statusMap) { statusMap.count { it.value == 1 } }
    val progressPct = (weightedAyahs.toFloat() / totalAyahs).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = progressPct * 360f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "heatmap_ring"
    )

    val filtered = remember(filterStatus, statusMap) {
        if (filterStatus == -1) allSurahs
        else allSurahs.filter { (statusMap[it.number] ?: 0) == filterStatus }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NoorScreenHeader(
                title = L10n.pick(lang, "خريطة الحفظ (١١٤ سورة)", "114-Surah Hifz Heatmap"),
                subtitle = L10n.pick(lang, "خريطة حرارية لمستوى الإتقان في القرآن كاملاً", "Color-coded mastery across the full Quran"),
                onBack = onBack
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 68.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Radial Progress Hero
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LiquidGlassCard(strong = true, goldBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(
                                        color = HeatMastered.copy(alpha = 0.16f),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(listOf(EmeraldPrimary, GoldBright, EmeraldPrimary)),
                                        startAngle = -90f,
                                        sweepAngle = animatedSweep,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${(progressPct * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldPrimary
                                    )
                                    Text(
                                        text = "$weightedAyahs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = L10n.pick(lang, "إجمالي التقدم في ٦٢٣٦ آية", "Progress across 6,236 ayahs"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                HeatmapStatPill(HeatMastered, L10n.pick(lang, "متقن: $masteredCount سورة", "Mastered: $masteredCount"))
                                HeatmapStatPill(HeatReview, L10n.pick(lang, "مراجعة: $reviewCount سورة", "Review: $reviewCount"))
                                HeatmapStatPill(HeatLearning, L10n.pick(lang, "قيد الحفظ: $learningCount سورة", "Learning: $learningCount"))
                            }
                        }
                    }
                }

                // Filter Row
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filters = listOf(
                            -1 to L10n.pick(lang, "الكل (١١٤)", "All (114)"),
                            3 to L10n.pick(lang, "متقن", "Mastered"),
                            2 to L10n.pick(lang, "مراجعة", "Review"),
                            1 to L10n.pick(lang, "قيد الحفظ", "Learning"),
                            0 to L10n.pick(lang, "لم يبدأ", "Unstarted")
                        )
                        items(filters) { (code, label) ->
                            FilterChip(
                                selected = filterStatus == code,
                                onClick = { filterStatus = code },
                                label = { Text(label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = L10n.pick(lang, "اضغط على أي سورة لتحديث مستواها أو فتح الإملاء أو المصحف", "Tap any surah to update mastery or launch dictation/Mushaf"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                // 114 Surah Tiles
                items(filtered, key = { it.number }) { surah ->
                    val st = statusMap[surah.number] ?: 0
                    val col = heatColor(st)
                    Surface(
                        color = col.copy(alpha = if (st == 0) 0.10f else 0.24f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, col.copy(alpha = if (st == 0) 0.25f else 0.7f)),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clickable { selectedSurah = surah }
                            .testTag("heatmap_surah_${surah.number}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${surah.number}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (st == 0) MaterialTheme.colorScheme.onSurfaceVariant else col
                            )
                            Text(
                                text = surah.nameAr,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${surah.verseCount} آ",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Surah Status & Quick-Jump Dialog
        selectedSurah?.let { surah ->
            val current = statusMap[surah.number] ?: 0
            AlertDialog(
                onDismissRequest = { selectedSurah = null },
                title = {
                    Text(
                        text = L10n.pick(lang, "سورة ${surah.nameAr} (${surah.number})", "${surah.nameEn} (${surah.number})"),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = L10n.pick(lang, "عدد الآيات: ${surah.verseCount} · الجزء ${surah.startJuz}", "${surah.verseCount} ayahs · Juz ${surah.startJuz}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val levels = listOf(
                            3 to L10n.pick(lang, "متقن ✓", "Mastered ✓"),
                            2 to L10n.pick(lang, "يحتاج مراجعة", "Needs Review"),
                            1 to L10n.pick(lang, "قيد الحفظ", "Learning"),
                            0 to L10n.pick(lang, "لم يبدأ بعد", "Unstarted")
                        )
                        levels.forEach { (code, label) ->
                            val c = heatColor(code)
                            Surface(
                                color = if (current == code) c.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, if (current == code) c else Color.Transparent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        updateStatus(surah.number, code)
                                        selectedSurah = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, fontWeight = FontWeight.Bold, color = if (current == code) c else MaterialTheme.colorScheme.onSurface)
                                    if (current == code) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val n = surah.number; selectedSurah = null; onOpenDictation(n)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(L10n.pick(lang, "إملاء", "Dictate"), maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    val n = surah.number; selectedSurah = null; onOpenMushaf(n)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(L10n.pick(lang, "المصحف", "Mushaf"), maxLines = 1)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedSurah = null }) {
                        Text(L10n.pick(lang, "إغلاق", "Close"))
                    }
                }
            )
        }
    }
}

@Composable
private fun HeatmapStatPill(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// #6 — Fullscreen Adhkar Flow Mode (Auto-Advance + Night/Ivory Sanctuary)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AdhkarFlowModeScreen(
    initialCategoryId: String = "morning",
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current

    val featuredCats = remember {
        listOf(
            AdhkarCategory.MORNING,
            AdhkarCategory.EVENING,
            AdhkarCategory.AFTER_PRAYER,
            AdhkarCategory.SLEEP,
            AdhkarCategory.WAKING,
            AdhkarCategory.ANXIETY,
            AdhkarCategory.ISTIGHFAR,
            AdhkarCategory.TASBEEH_DHIKR,
            AdhkarCategory.PROPHETIC_DUA,
            AdhkarCategory.FRIDAY
        )
    }

    var activeCat by remember {
        val initial = AdhkarCategory.fromId(initialCategoryId)
        mutableStateOf(if (AdhkarCatalog.byCategory(initial).isNotEmpty()) initial else AdhkarCategory.MORNING)
    }
    var idx by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(0) }
    var nightSanctuary by remember { mutableStateOf(true) }
    var autoAdvancing by remember { mutableStateOf(false) }

    val items = remember(activeCat) { AdhkarCatalog.byCategory(activeCat) }
    val completed = idx >= items.size && items.isNotEmpty()
    val currentItem = items.getOrNull(idx)

    val bgColor = if (nightSanctuary) Color(0xFF0A1412) else Color(0xFFFBF7EE)
    val fgColor = if (nightSanctuary) Color(0xFFF5EFE0) else Color(0xFF1D2724)
    val subColor = if (nightSanctuary) Color(0xFFAEC2B8) else Color(0xFF56665F)
    val accent = if (nightSanctuary) GoldBright else EmeraldPrimary

    LaunchedEffect(autoAdvancing) {
        if (autoAdvancing) {
            delay(360)
            idx++
            count = 0
            autoAdvancing = false
        }
    }

    fun registerTap() {
        val item = currentItem ?: return
        if (autoAdvancing) return
        val next = count + 1
        count = next
        if (next >= item.targetCount) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            autoAdvancing = true
        } else {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (nightSanctuary) {
                    Brush.verticalGradient(listOf(Color(0xFF07100E), bgColor, Color(0xFF0E1D19)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFF7F0E0), bgColor, Color(0xFFF2E9D5)))
                }
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal Sanctuary Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = fgColor)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = L10n.pick(lang, activeCat.nameAr, activeCat.nameEn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = fgColor
                    )
                    if (items.isNotEmpty() && !completed) {
                        Text(
                            text = "${idx + 1} / ${items.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
                IconButton(
                    onClick = { nightSanctuary = !nightSanctuary },
                    modifier = Modifier.size(48.dp).testTag("adhkar_flow_theme_toggle")
                ) {
                    Icon(
                        if (nightSanctuary) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle Theme",
                        tint = accent
                    )
                }
            }

            // Progress Line
            val totalProgress = if (items.isEmpty()) 0f else (idx.coerceAtMost(items.size).toFloat() / items.size)
            LinearProgressIndicator(
                progress = { totalProgress },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(4.dp).clip(CircleShape),
                color = accent,
                trackColor = accent.copy(alpha = 0.16f)
            )

            // Category Switcher Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(featuredCats) { cat ->
                    val sel = cat == activeCat
                    Surface(
                        color = if (sel) accent.copy(alpha = 0.22f) else fgColor.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, if (sel) accent else fgColor.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clickable {
                                activeCat = cat; idx = 0; count = 0; autoAdvancing = false
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = L10n.pick(lang, cat.nameAr, cat.nameEn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                color = if (sel) accent else subColor
                            )
                        }
                    }
                }
            }

            // Fullscreen Tap-Anywhere Reading Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(enabled = !completed && currentItem != null) { registerTap() }
                    .testTag("adhkar_flow_tap_stage"),
                contentAlignment = Alignment.Center
            ) {
                if (completed) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = accent, modifier = Modifier.size(64.dp))
                        Text(
                            text = L10n.pick(lang, "تقبّل الله منك!", "May Allah accept your remembrance!"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = fgColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "أتممت ${activeCat.nameAr} كاملاً بتركيز وسكينة.",
                                "You completed ${activeCat.nameEn} peacefully."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = subColor,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { idx = 0; count = 0 },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(L10n.pick(lang, "إعادة", "Restart"))
                            }
                            OutlinedButton(
                                onClick = {
                                    val nextIdx = (featuredCats.indexOf(activeCat) + 1) % featuredCats.size
                                    activeCat = featuredCats[nextIdx]; idx = 0; count = 0
                                },
                                border = BorderStroke(1.dp, accent),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(L10n.pick(lang, "القسم التالي", "Next Section"), color = accent)
                            }
                        }
                    }
                } else if (currentItem != null) {
                    AnimatedContent(
                        targetState = idx,
                        transitionSpec = {
                            (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(260)) { -it / 3 } + fadeOut(tween(180)))
                        },
                        label = "adhkar_flow_slide"
                    ) { animIdx ->
                        val item = items.getOrNull(animIdx) ?: currentItem
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Surface(
                                color = accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = L10n.pick(lang, item.gradingAr, item.gradingEn),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = item.textAr,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = if (item.textAr.length > 180) 24.sp else 30.sp,
                                lineHeight = if (item.textAr.length > 180) 44.sp else 54.sp,
                                textAlign = TextAlign.Center,
                                color = fgColor
                            )

                            val subMeaning = L10n.pick(lang, item.meaningAr, item.meaningEn)
                            if (subMeaning.isNotBlank()) {
                                Text(
                                    text = subMeaning,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 24.sp,
                                    textAlign = TextAlign.Center,
                                    color = subColor
                                )
                            }

                            Text(
                                text = L10n.pick(lang, item.sourceAr, item.sourceEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Bottom Haptic Tap Counter & Navigation Bar
            if (!completed && currentItem != null) {
                val target = currentItem.targetCount.coerceAtLeast(1)
                val arcPct = (count.toFloat() / target).coerceIn(0f, 1f)
                val animatedArc by animateFloatAsState(
                    targetValue = arcPct * 360f,
                    animationSpec = tween(220),
                    label = "dhikr_arc"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (idx > 0) { idx--; count = 0 } },
                        enabled = idx > 0,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous",
                            tint = if (idx > 0) fgColor else subColor.copy(alpha = 0.3f)
                        )
                    }

                    // Giant Glowing Radial Tap Counter
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f))
                            .clickable { registerTap() },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = accent.copy(alpha = 0.2f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            drawArc(
                                color = accent,
                                startAngle = -90f,
                                sweepAngle = animatedArc,
                                useCenter = false,
                                style = stroke
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = fgColor
                            )
                            Text(
                                text = "/ $target",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }

                    IconButton(
                        onClick = { idx++; count = 0 },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next", tint = fgColor)
                    }
                }
                Text(
                    text = L10n.pick(lang, "اضغط في أي مكان للعدّ والانتقال التلقائي", "Tap anywhere to count & auto-advance"),
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                )
            }
        }
    }
}
