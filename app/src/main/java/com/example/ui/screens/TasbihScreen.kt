package com.example.ui.screens

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.catalog.AdhkarCatalog
import com.example.domain.model.AppLanguage
import com.example.domain.model.TasbihPreset
import com.example.domain.tasbih.BeadSurfaceTexture
import com.example.domain.tasbih.RealisticBeadSoundPlayer
import com.example.domain.tasbih.RealisticTasbihCatalog
import com.example.domain.tasbih.TasbihBeadTheme
import com.example.ui.components.AdhkarCompletionCelebrationOverlay
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LivingSkyAmbientBackdrop
import com.example.ui.components.NoorSkyHarmonyStore
import com.example.ui.components.SerenityBreathingDhikrDialog
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorVisualSettings
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val TasbihEmeraldAccent = Color(0xFF28C76F)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihScreen(
    viewModel: NoorViewModel,
    onOpenEyesClosedTasbih: () -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val liveCountState = viewModel.liveTasbihCount.collectAsStateWithLifecycle()
    val todayTotal by viewModel.todayTasbihTotal.collectAsStateWithLifecycle()
    val stats by viewModel.statsSummary.collectAsStateWithLifecycle()
    val sessions by viewModel.tasbihSessions.collectAsStateWithLifecycle()
    val customPresets by viewModel.customDhikrPresets.collectAsStateWithLifecycle()

    var selectedThemeId by remember { mutableStateOf(RealisticTasbihCatalog.loadSelectedThemeId(context)) }
    val beadTheme = remember(selectedThemeId) { RealisticTasbihCatalog.byId(selectedThemeId) }

    var showDhikrDrawer by remember { mutableStateOf(false) }
    var showAllColorsAndStatsSheet by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var showCustomTargetDialog by remember { mutableStateOf(false) }
    var showTasbihGoalCelebration by remember { mutableStateOf(false) }
    var showSerenityBreathDialog by remember { mutableStateOf(false) }

    // Pre-warm SoundPool bead audio engine once on entering Tasbih
    LaunchedEffect(Unit) {
        RealisticBeadSoundPlayer.init(context)
    }

    val allPresets = remember(customPresets) {
        AdhkarCatalog.tasbihPresets + customPresets.map {
            TasbihPreset(
                id = it.id,
                textAr = it.textAr,
                textEn = it.textEn,
                defaultTarget = it.defaultTarget,
                isCustom = true
            )
        }
    }

    val activePreset = remember(allPresets, prefs.activeTasbihPresetId, prefs.customTasbihText, prefs.activeTasbihTarget) {
        allPresets.firstOrNull { it.id == prefs.activeTasbihPresetId }
            ?: TasbihPreset("custom", prefs.customTasbihText, prefs.customTasbihText, prefs.activeTasbihTarget, true)
    }

    val target = prefs.activeTasbihTarget.coerceAtLeast(1)
    var lastCelebratedTargetValue by remember(activePreset.id, target) { mutableIntStateOf(0) }
    LaunchedEffect(liveCountState.value, target) {
        val current = liveCountState.value
        if (current == 0) {
            lastCelebratedTargetValue = 0
        } else if (current >= target && lastCelebratedTargetValue < target && (current - target) <= 2) {
            lastCelebratedTargetValue = current
            showTasbihGoalCelebration = true
        }
    }

    val noorColors = LocalNoorColors.current
    val onBg = MaterialTheme.colorScheme.onBackground
    val onSurf = MaterialTheme.colorScheme.onSurface
    val onSurfVar = MaterialTheme.colorScheme.onSurfaceVariant
    val accentEmerald = if (noorColors.isDark) TasbihEmeraldAccent else noorColors.emeraldAccent
    val liveAccent = if (beadTheme.id == "imperial_emerald") accentEmerald else beadTheme.tasselColor
    val accessibleLiveAccent = if (!noorColors.isDark && liveAccent.luminance() > 0.44f) {
        noorColors.emeraldAccent
    } else {
        liveAccent
    }

    val skyDashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()
    LaunchedEffect(context) { NoorSkyHarmonyStore.ensureLoaded(context) }
    val skyCardEnabled by NoorSkyHarmonyStore.cardGradientEnabled.collectAsStateWithLifecycle()
    val skyPreviewPrayer by NoorSkyHarmonyStore.previewPrayer.collectAsStateWithLifecycle()
    val effectiveSkyPrayer = skyPreviewPrayer ?: skyDashboard.nextPrayerInfo.nextPrayer

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .testTag("tasbih_screen")
    ) {
        LivingSkyAmbientBackdrop(
            prayer = effectiveSkyPrayer,
            enabled = skyCardEnabled
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = 86.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Minimalist Sleek Top Header Bar synced seamlessly with main app theme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = L10n.pick(lang, "المسبحة", "Tasbih", "Tasbeh", "Тасбих"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = onBg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Subtle active Dhikr pill (tap to switch Dhikr)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(noorColors.glassSurface)
                            .border(0.9.dp, accessibleLiveAccent.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .clickable { showDhikrDrawer = true }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = activePreset.textAr,
                            fontFamily = AmiriFontFamily,
                            fontSize = 14.sp,
                            color = accessibleLiveAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenEyesClosedTasbih,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tasbih_eyes_closed_button")
                    ) {
                        Icon(
                            Icons.Rounded.VisibilityOff,
                            contentDescription = L10n.pick(lang, "سبحة العينين المغلقتين", "Eyes-Closed Tasbih"),
                            tint = noorColors.emeraldAccent
                        )
                    }
                    IconButton(
                        onClick = { showSerenityBreathDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tasbih_serenity_breath_button")
                    ) {
                        Icon(
                            Icons.Rounded.Spa,
                            contentDescription = L10n.pick(lang, "تنفّس الطمأنينة والذكر", "Serenity Breath & Dhikr"),
                            tint = noorColors.goldAccent
                        )
                    }
                    IconButton(
                        onClick = { viewModel.setTasbihVibration(!prefs.tasbihVibrationEnabled) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Vibration,
                            contentDescription = L10n.pick(lang, "الاهتزاز", "Vibration"),
                            tint = if (prefs.tasbihVibrationEnabled) onBg else onBg.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.resetTasbihCounter() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tasbih_reset_button")
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = L10n.pick(lang, "تصفير", "Reset"),
                            tint = onBg
                        )
                    }
                    IconButton(
                        onClick = { viewModel.setTasbihSound(!prefs.tasbihSoundEnabled) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            if (prefs.tasbihSoundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = L10n.pick(lang, "الصوت", "Sound"),
                            tint = if (prefs.tasbihSoundEnabled) onBg else onBg.copy(alpha = 0.45f)
                        )
                    }
                }
            }

            // 2. Full Interactive Tap + Live Hold-and-Drag Center Arena (isolated recomposition scope)
            TasbihCounterAndBeadArena(
                liveCountState = liveCountState,
                target = target,
                beadTheme = beadTheme,
                accessibleLiveAccent = accessibleLiveAccent,
                onBg = onBg,
                lang = lang,
                onEditTarget = { showCustomTargetDialog = true },
                onIncrement = { viewModel.incrementTasbih(beadTheme.timbre) },
                onDecrement = { viewModel.decrementTasbih(beadTheme.timbre) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // 4. Liquid Glass Rounded Bottom Material & Dhikr Picker Panel synced with main app theme
            TasbihBottomMaterialDock(
                beadTheme = beadTheme,
                accentEmerald = accentEmerald,
                onSurf = onSurf,
                lang = lang,
                tasbihSoundEnabled = prefs.tasbihSoundEnabled,
                onOpenDhikrDrawer = { showDhikrDrawer = true },
                onOpenAllColorsSheet = { showAllColorsAndStatsSheet = true },
                onSelectTheme = { itemTheme ->
                    selectedThemeId = itemTheme.id
                    RealisticTasbihCatalog.saveSelectedThemeId(context, itemTheme.id)
                    if (prefs.tasbihSoundEnabled) {
                        RealisticBeadSoundPlayer.playBeadClick(itemTheme.timbre)
                    }
                }
            )
        }

        AdhkarCompletionCelebrationOverlay(
            visible = showTasbihGoalCelebration && LocalNoorVisualSettings.current.effectsCelebrationsEnabled,
            collectionTitleAr = "${activePreset.textAr} ($target×)",
            collectionTitleEn = "${activePreset.textEn} ($target×)",
            completedCount = target,
            totalCount = target,
            onDismiss = { showTasbihGoalCelebration = false },
            onRestart = {
                showTasbihGoalCelebration = false
                viewModel.resetTasbihCounter()
            }
        )

        if (showSerenityBreathDialog) {
            SerenityBreathingDhikrDialog(
                dhikrTextAr = activePreset.textAr,
                onCycleCompleted = { viewModel.incrementTasbih(beadTheme.timbre) },
                onDismiss = { showSerenityBreathDialog = false }
            )
        }
    }

    // Dhikr Preset & Custom Dhikr Bottom Sheet
    if (showDhikrDrawer) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDhikrDrawer = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(lang, "اختر الذكر أو أضف ذكراً مخصصاً", "Choose or Add Dhikr", "Zikrni tanlang", "Выберите или добавьте зикр"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onSurf
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "إضافة ذكر", "Add Dhikr"),
                        selected = true,
                        icon = Icons.Rounded.Add,
                        onClick = {
                            showDhikrDrawer = false
                            showAddCustomDialog = true
                        }
                    )
                }

                // Quick Target Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(33, 99, 100, 1000).forEach { t ->
                        LiquidGlassChip(
                            label = "$t",
                            selected = target == t,
                            onClick = { viewModel.updateTasbihTarget(t) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allPresets, key = { it.id }) { preset ->
                        val isSelected = preset.id == prefs.activeTasbihPresetId
                        LiquidGlassCard(
                            goldBorder = isSelected,
                            onClick = {
                                viewModel.selectTasbihPreset(preset.id, preset.defaultTarget, preset.textAr)
                                showDhikrDrawer = false
                            },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.textAr,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) accentEmerald else onSurf
                                    )
                                    Text(
                                        text = "${preset.textEn} · ${preset.defaultTarget}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = onSurfVar
                                    )
                                }
                                if (preset.isCustom) {
                                    IconButton(
                                        onClick = { viewModel.deleteCustomDhikrPreset(preset.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Expanded All-Materials + Statistics + Session History Sheet ("عرض الكل")
    if (showAllColorsAndStatsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val todayDisplay = maxOf(todayTotal, liveCountState.value)
        ModalBottomSheet(
            onDismissRequest = { showAllColorsAndStatsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = L10n.pick(
                            lang,
                            "جميع خامات المسبحة الحقيقية (٢٠ نوعاً) والإحصائيات",
                            "All 20 Realistic Bead Materials & Stats",
                            "Barcha 20 ta tasbeh materiallari va statistika",
                            "Все 20 материалов бусин и статистика"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onSurf
                    )
                }

                // Today / Week / All-Time Stats
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TasbihStatMiniCard(
                            label = L10n.pick(lang, "اليوم", "Today"),
                            value = todayDisplay.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        TasbihStatMiniCard(
                            label = L10n.pick(lang, "هذا الأسبوع", "This Week"),
                            value = maxOf(stats.weekTasbih, todayDisplay).toString(),
                            modifier = Modifier.weight(1f)
                        )
                        TasbihStatMiniCard(
                            label = L10n.pick(lang, "الإجمالي", "Total"),
                            value = maxOf(stats.allTimeTasbih, todayDisplay).toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 4-Column Grid of all 20 3D Bead Spheres
                items(RealisticTasbihCatalog.themes.chunked(4)) { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowThemes.forEach { itemTheme ->
                            val isSelected = itemTheme.id == beadTheme.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) accentEmerald.copy(alpha = 0.16f) else noorColors.glassSurface)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.7.dp,
                                        color = if (isSelected) accentEmerald else noorColors.glassBorderBottom,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedThemeId = itemTheme.id
                                        RealisticTasbihCatalog.saveSelectedThemeId(context, itemTheme.id)
                                        if (prefs.tasbihSoundEnabled) {
                                            RealisticBeadSoundPlayer.playBeadClick(itemTheme.timbre)
                                        }
                                        showAllColorsAndStatsSheet = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                val sheetDensity = LocalDensity.current
                                val sheetLayoutDir = LocalLayoutDirection.current
                                Canvas(modifier = Modifier.size(46.dp)) {
                                    drawCachedOrDirect3DBead(
                                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                                        radius = size.minDimension * 0.47f,
                                        theme = itemTheme,
                                        seed = itemTheme.id.hashCode(),
                                        showCordHoles = false,
                                        density = sheetDensity,
                                        layoutDirection = sheetLayoutDir
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = L10n.pick(lang, itemTheme.nameAr, itemTheme.nameEn, itemTheme.nameUz, itemTheme.nameRu),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (isSelected) accentEmerald else onSurf.copy(alpha = 0.85f),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        repeat(4 - rowThemes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (sessions.isNotEmpty()) {
                    item {
                        HorizontalDivider(color = onSurf.copy(alpha = 0.12f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = L10n.pick(lang, "سجل الجلسات الأخيرة", "Recent Sessions"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = onSurf
                        )
                    }
                    items(sessions.take(6), key = { it.id }) { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(noorColors.glassSurface)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, s.labelAr, s.labelEn),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurf
                                )
                                Text(
                                    text = s.dateKey,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onSurfVar
                                )
                            }
                            Text(
                                text = "${s.count} / ${s.target}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentEmerald
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomDialog) {
        var arText by remember { mutableStateOf("") }
        var enText by remember { mutableStateOf("") }
        var targetText by remember { mutableStateOf("33") }
        AlertDialog(
            onDismissRequest = { showAddCustomDialog = false },
            title = { Text(L10n.pick(lang, "إضافة ذكر مخصص", "Add Custom Dhikr")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = arText,
                        onValueChange = { arText = it },
                        label = { Text(L10n.pick(lang, "نص الذكر", "Dhikr Text")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = enText,
                        onValueChange = { enText = it },
                        label = { Text(L10n.pick(lang, "الترجمة أو الاسم (اختياري)", "Label (Optional)")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(L10n.pick(lang, "الهدف اليومي", "Default Target")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (arText.isNotBlank()) {
                            viewModel.addCustomDhikrPreset(arText, enText, targetText.toIntOrNull() ?: 33)
                            showAddCustomDialog = false
                        }
                    }
                ) {
                    Text(L10n.pick(lang, "حفظ", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomDialog = false }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }

    if (showCustomTargetDialog) {
        var targetStr by remember { mutableStateOf(target.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomTargetDialog = false },
            title = { Text(L10n.pick(lang, "تحديد هدف التسبيح", "Set Custom Target")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(33, 99, 100, 1000).forEach { presetVal ->
                            LiquidGlassChip(
                                label = "$presetVal",
                                selected = targetStr == presetVal.toString(),
                                onClick = { targetStr = presetVal.toString() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = targetStr,
                        onValueChange = { targetStr = it.filter { c -> c.isDigit() }.take(4) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        targetStr.toIntOrNull()?.let { viewModel.updateTasbihTarget(it) }
                        showCustomTargetDialog = false
                    }
                ) {
                    Text(L10n.pick(lang, "تطبيق", "Apply"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTargetDialog = false }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun TasbihCounterAndBeadArena(
    liveCountState: State<Int>,
    target: Int,
    beadTheme: TasbihBeadTheme,
    accessibleLiveAccent: Color,
    onBg: Color,
    lang: AppLanguage,
    onEditTarget: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val beadGlideAnim = remember { Animatable(0f) }
    var activeGlideJob by remember { mutableStateOf<Job?>(null) }
    var isDraggingBead by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    var arenaWidthPx by remember { mutableFloatStateOf(1080f) }

    val visualSettings = LocalNoorVisualSettings.current
    val celebrationsEnabled = visualSettings.effectsCelebrationsEnabled
    val card3dEnabled = visualSettings.effects3dCardsEnabled
    val shockwaveAnim = remember { Animatable(0f) }

    val latestOnIncrement by rememberUpdatedState(onIncrement)
    val latestOnDecrement by rememberUpdatedState(onDecrement)

    // Pre-warm all 4 cached bead sprite variants on a background thread whenever theme or width changes
    LaunchedEffect(beadTheme.id, arenaWidthPx) {
        val minR = with(density) { 21.dp.toPx() }
        val maxR = with(density) { 30.dp.toPx() }
        val beadRadius = (arenaWidthPx * 0.068f).coerceIn(minR, maxR)
        withContext(Dispatchers.Default) {
            TasbihBeadSpriteCache.prewarmTheme(
                theme = beadTheme,
                radius = beadRadius,
                showCordHoles = true,
                density = density,
                layoutDirection = layoutDirection
            )
        }
    }

    LaunchedEffect(liveCountState.value) {
        if (celebrationsEnabled && liveCountState.value > 0) {
            shockwaveAnim.snapTo(0.05f)
            shockwaveAnim.animateTo(1f, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
            shockwaveAnim.snapTo(0f)
        }
    }

    fun triggerForwardBead() {
        if (isDraggingBead) return
        latestOnIncrement()
        activeGlideJob?.cancel()
        activeGlideJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            beadGlideAnim.snapTo(0f)
            beadGlideAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing)
            )
            beadGlideAnim.snapTo(0f)
        }
    }

    Column(
        modifier = modifier
            .onSizeChanged { if (it.width > 0) arenaWidthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val touchSlop = viewConfiguration.touchSlop
                    var totalDragX = 0f
                    var totalDragY = 0f
                    var isHorizontalDrag = false
                    var exceededTapSlop = false
                    var canceledByChildOrCancel = false
                    var upConsumed = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            upConsumed = change.isConsumed
                            break
                        }
                        if (change.isConsumed) {
                            canceledByChildOrCancel = true
                            break
                        }
                        val delta = change.positionChange()
                        totalDragX += delta.x
                        totalDragY += delta.y

                        if (!isHorizontalDrag) {
                            if (abs(totalDragX) > touchSlop && abs(totalDragX) >= abs(totalDragY)) {
                                isHorizontalDrag = true
                                exceededTapSlop = true
                                dragProgress = beadGlideAnim.value
                                isDraggingBead = true
                                activeGlideJob?.cancel()
                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    beadGlideAnim.stop()
                                }
                            } else if (hypot(totalDragX, totalDragY) > touchSlop) {
                                exceededTapSlop = true
                            }
                        }

                        if (isHorizontalDrag) {
                            change.consume()
                            val gapSpanPx = (arenaWidthPx * 0.34f).coerceAtLeast(160f)
                            val rawNext = dragProgress + delta.x / gapSpanPx
                            val curCount = liveCountState.value
                            dragProgress = when {
                                rawNext >= 0.92f -> {
                                    latestOnIncrement()
                                    (rawNext - 1f).coerceIn(0f, 0.25f)
                                }
                                rawNext <= -0.92f && curCount > 0 -> {
                                    latestOnDecrement()
                                    (rawNext + 1f).coerceIn(-0.25f, 0f)
                                }
                                rawNext < 0f && curCount <= 0 -> {
                                    rawNext.coerceAtLeast(-0.14f)
                                }
                                else -> {
                                    rawNext.coerceIn(-1f, 1f)
                                }
                            }
                        }
                    }

                    if (isHorizontalDrag) {
                        val current = dragProgress
                        val curCount = liveCountState.value
                        activeGlideJob?.cancel()
                        activeGlideJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                            beadGlideAnim.snapTo(current)
                            isDraggingBead = false
                            when {
                                current >= 0.36f -> {
                                    latestOnIncrement()
                                    beadGlideAnim.animateTo(1f, tween(95, easing = FastOutSlowInEasing))
                                    beadGlideAnim.snapTo(0f)
                                }
                                current <= -0.36f && curCount > 0 -> {
                                    latestOnDecrement()
                                    beadGlideAnim.animateTo(-1f, tween(95, easing = FastOutSlowInEasing))
                                    beadGlideAnim.snapTo(0f)
                                }
                                else -> {
                                    beadGlideAnim.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
                                }
                            }
                        }
                    } else if (!exceededTapSlop && !canceledByChildOrCancel && !upConsumed) {
                        triggerForwardBead()
                    }
                }
            }
            .testTag("tasbih_tap_button"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val haloOrbitAngleState = if (card3dEnabled || celebrationsEnabled) {
            val haloTrans = rememberInfiniteTransition(label = "tasbih_3d_halo_orbit")
            haloTrans.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
                label = "tasbih_halo_angle"
            )
        } else {
            null
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            if (card3dEnabled || celebrationsEnabled) {
                Canvas(modifier = Modifier.size(188.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val baseR = size.minDimension * 0.42f
                    val orbitAng = haloOrbitAngleState?.value ?: 0f
                    if (card3dEnabled) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    GoldBright.copy(alpha = 0.55f),
                                    accessibleLiveAccent.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy)
                            ),
                            radius = baseR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val satX = cx + (baseR * cos(orbitAng.toDouble())).toFloat()
                        val satY = cy + (baseR * sin(orbitAng.toDouble())).toFloat()
                        drawCircle(
                            color = GoldBright.copy(alpha = 0.90f),
                            radius = 3.2.dp.toPx(),
                            center = Offset(satX, satY)
                        )
                    }
                    val shock = shockwaveAnim.value
                    if (celebrationsEnabled && shock > 0.01f) {
                        val waveR = baseR * (0.72f + shock * 0.42f)
                        val waveAlpha = (1f - shock).coerceIn(0f, 1f)
                        drawCircle(
                            color = GoldBright.copy(alpha = waveAlpha * 0.65f),
                            radius = waveR,
                            center = Offset(cx, cy),
                            style = Stroke(width = (3.4f * waveAlpha + 0.8f).dp.toPx())
                        )
                        for (i in 0 until 8) {
                            val rayRad = (i * 45.0) * (PI / 180.0)
                            val px = cx + (waveR * cos(rayRad)).toFloat()
                            val py = cy + (waveR * sin(rayRad)).toFloat()
                            drawCircle(
                                color = GoldBright.copy(alpha = waveAlpha * 0.88f),
                                radius = (2.8f * waveAlpha + 0.8f).dp.toPx(),
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }
            TasbihCounterReadout(
                liveCountState = liveCountState,
                target = target,
                accessibleLiveAccent = accessibleLiveAccent,
                onBg = onBg,
                lang = lang,
                onEditTarget = onEditTarget
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 3. HYPER-REALISTIC 3D HORIZONTAL SLIGHTLY-ANGLED PHYSICAL MISBAHA STRING
        HorizontalPhysical3DMisbahaString(
            beadCountProvider = { liveCountState.value },
            glideProgressProvider = { if (isDraggingBead) dragProgress else beadGlideAnim.value },
            theme = beadTheme,
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Clear Gesture Instruction Caption (Tap + Hold-Drag Right +1 / Drag Left -1)
        Text(
            text = L10n.pick(
                lang,
                "اضغط للعد أو امسك واسحب لليمين (+١)\nاسحب لليسار للرجوع وإنقاص العدد (-١)",
                "Tap to count or hold & drag right (+1)\nDrag left to pull back (-1)",
                "Sanash uchun bosing yoki o'ngga suring (+1)\nKamaytirish uchun chapga suring (-1)",
                "Нажмите или тяните вправо (+1)\nПотяните влево для возврата (-1)"
            ),
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 22.sp,
            color = onBg.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

@Composable
private fun TasbihCounterReadout(
    liveCountState: State<Int>,
    target: Int,
    accessibleLiveAccent: Color,
    onBg: Color,
    lang: AppLanguage,
    onEditTarget: () -> Unit
) {
    val liveCount = liveCountState.value
    val roundsCompleted = liveCount / target
    val countInCycle = liveCount % target
    val displayedCount = if (liveCount > 0 && countInCycle == 0) target else countInCycle
    val countDigits = formatTasbihDigits(displayedCount.toString().padStart(2, '0'), lang)
    val targetDigits = formatTasbihDigits(target.toString(), lang)
    val roundsDigits = formatTasbihDigits(roundsCompleted.toString(), lang)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = L10n.pick(
                lang,
                "مرة $roundsDigits",
                "Round $roundsCompleted",
                "$roundsCompleted-davr",
                "Круг $roundsCompleted"
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = onBg.copy(alpha = 0.85f)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = countDigits,
            fontSize = 72.sp,
            lineHeight = 76.sp,
            fontWeight = FontWeight.Bold,
            color = accessibleLiveAccent,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onEditTarget)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "/ $targetDigits",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = onBg.copy(alpha = 0.62f)
            )
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = L10n.pick(lang, "تعديل الهدف", "Edit Target"),
                tint = onBg.copy(alpha = 0.62f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun TasbihBottomMaterialDock(
    beadTheme: TasbihBeadTheme,
    accentEmerald: Color,
    onSurf: Color,
    lang: AppLanguage,
    @Suppress("UNUSED_PARAMETER") tasbihSoundEnabled: Boolean,
    onOpenDhikrDrawer: () -> Unit,
    onOpenAllColorsSheet: () -> Unit,
    onSelectTheme: (TasbihBeadTheme) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val panelShape = remember { RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp) }
    val dockFillBrush = remember(noorColors.glassDockTop, noorColors.glassDockBottom) {
        Brush.verticalGradient(colors = listOf(noorColors.glassDockTop, noorColors.glassDockBottom))
    }
    val dockBorderBrush = remember(noorColors.glassBorderTop, noorColors.glassBorderBottom) {
        Brush.verticalGradient(colors = listOf(noorColors.glassBorderTop, noorColors.glassBorderBottom))
    }
    val density = LocalDensity.current
    val layoutDir = LocalLayoutDirection.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(panelShape)
            .background(dockFillBrush)
            .border(width = 1.dp, brush = dockBorderBrush, shape = panelShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenAllColorsSheet)
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(onSurf.copy(alpha = 0.45f))
                )
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(onSurf.copy(alpha = 0.45f))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = L10n.pick(lang, "تشغيل الذكر", "Start Dhikr", "Zikrni tanlash", "Выбрать зикр"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = onSurf,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenDhikrDrawer)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
                Text(
                    text = L10n.pick(lang, "عرض الكل", "Show All", "Barchasi", "Показать все"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentEmerald,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenAllColorsSheet)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .testTag("tasbih_20_colors_row")
            ) {
                items(RealisticTasbihCatalog.themes, key = { it.id }) { itemTheme ->
                    val isSelected = itemTheme.id == beadTheme.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(62.dp)
                            .clickable { onSelectTheme(itemTheme) }
                            .testTag("bead_color_${itemTheme.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = if (isSelected) accentEmerald else Color.Transparent,
                                    shape = CircleShape
                                )
                                .padding(if (isSelected) 3.dp else 1.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCachedOrDirect3DBead(
                                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                                    radius = size.minDimension * 0.48f,
                                    theme = itemTheme,
                                    seed = itemTheme.id.hashCode(),
                                    showCordHoles = false,
                                    density = density,
                                    layoutDirection = layoutDir
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = L10n.pick(lang, itemTheme.nameAr, itemTheme.nameEn, itemTheme.nameUz, itemTheme.nameRu),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isSelected) accentEmerald else onSurf.copy(alpha = 0.78f),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure, zero-collision physical bead slot representation along the normalized silk cord (`t` in `0f..1f`).
 */
internal data class TasbihBeadSlot(
    val t: Float,
    val seedOffset: Int,
    val isActive: Boolean
)

/**
 * Computes strictly monotonic, non-overlapping bead positions along the cord for ANY interactive
 * drag/animation progress in `[-1f..+1f]`:
 * - `progress == 0f`       -> resting left waiting stack + open central gap + right counted stack
 * - `progress in (0f..1f]` -> lead bead glides smoothly LEFT -> RIGHT (`gapStartT` -> `gapEndT`),
 *                             left & right stacks advance synchronously by `+progress * beadStepT`
 *                             so `progress = 1f` matches `progress = 0f` pixel-for-pixel (ZERO jump!)
 * - `progress in [-1f..0f)` -> front right bead glides smoothly RIGHT -> LEFT (`gapEndT` -> `gapStartT`),
 *                             both stacks shift synchronously by `-|progress| * beadStepT`
 *                             so `progress = -1f` matches `progress = 0f` pixel-for-pixel (ZERO jump!)
 */
internal fun computeTasbihBeadSlots(
    progress: Float,
    beadStepT: Float,
    gapStartT: Float = 0.34f,
    gapEndT: Float = 0.66f
): List<TasbihBeadSlot> {
    val p = progress.coerceIn(-1f, 1f)
    val safeStep = beadStepT.coerceAtLeast(0.05f)
    val slots = mutableListOf<TasbihBeadSlot>()

    when {
        p > 0f -> {
            // Left back stack (beads 1..5 shifting smoothly rightward to fill gapStartT)
            for (i in 5 downTo 1) {
                slots += TasbihBeadSlot(
                    t = gapStartT - i * safeStep + p * safeStep,
                    seedOffset = -i,
                    isActive = false
                )
            }
            // Active gliding bead sliding smoothly across the center gap from LEFT -> RIGHT
            slots += TasbihBeadSlot(
                t = gapStartT + (gapEndT - gapStartT) * p,
                seedOffset = 0,
                isActive = true
            )
            // Right counted stack (beads 0..4 shifting smoothly rightward to receive arriving bead)
            for (i in 0..4) {
                slots += TasbihBeadSlot(
                    t = gapEndT + i * safeStep + p * safeStep,
                    seedOffset = i + 1,
                    isActive = false
                )
            }
        }
        p < 0f -> {
            val q = -p // 0f..1f (RIGHT -> LEFT undo)
            // Left waiting stack (beads 0..4 shifting leftward to receive returning bead at gapStartT)
            for (i in 4 downTo 0) {
                slots += TasbihBeadSlot(
                    t = gapStartT - i * safeStep - q * safeStep,
                    seedOffset = -i,
                    isActive = false
                )
            }
            // Active returning bead sliding smoothly across the center gap from RIGHT -> LEFT
            slots += TasbihBeadSlot(
                t = gapEndT - (gapEndT - gapStartT) * q,
                seedOffset = 1,
                isActive = true
            )
            // Right remaining stack (beads 1..5 shifting leftward to fill gapEndT)
            for (i in 1..5) {
                slots += TasbihBeadSlot(
                    t = gapEndT + i * safeStep - q * safeStep,
                    seedOffset = i + 1,
                    isActive = false
                )
            }
        }
        else -> {
            // Resting state: 5 beads on left (gapStartT leftward), 5 beads on right (gapEndT rightward)
            for (i in 4 downTo 0) {
                slots += TasbihBeadSlot(
                    t = gapStartT - i * safeStep,
                    seedOffset = -i,
                    isActive = false
                )
            }
            for (i in 0..4) {
                slots += TasbihBeadSlot(
                    t = gapEndT + i * safeStep,
                    seedOffset = i + 1,
                    isActive = false
                )
            }
        }
    }

    return slots.sortedBy { it.t }
}

private data class CachedTasbihBeadSprite(
    val imageBitmap: ImageBitmap,
    val halfSizePx: Float
)

private object TasbihBeadSpriteCache {
    private val cache = LruCache<String, CachedTasbihBeadSprite>(128)

    fun prewarmTheme(
        theme: TasbihBeadTheme,
        radius: Float,
        showCordHoles: Boolean,
        density: Density,
        layoutDirection: LayoutDirection
    ) {
        for (variant in 0..3) {
            getOrRender(
                theme = theme,
                radius = radius,
                seedVariant = variant,
                showCordHoles = showCordHoles,
                density = density,
                layoutDirection = layoutDirection
            )
        }
    }

    fun getOrRender(
        theme: TasbihBeadTheme,
        radius: Float,
        seedVariant: Int,
        showCordHoles: Boolean,
        density: Density,
        layoutDirection: LayoutDirection
    ): CachedTasbihBeadSprite? {
        val radiusKey = kotlin.math.round(radius).toInt().coerceAtLeast(8)
        val key = "${theme.id}|$seedVariant|$radiusKey|$showCordHoles"
        cache.get(key)?.let { return it }

        return runCatching {
            val pad = kotlin.math.ceil(radius * 0.34f).toInt().coerceAtLeast(6)
            val drawSide = kotlin.math.ceil(radius * 2f).toInt().coerceAtLeast(16) + pad * 2
            val androidBitmap = Bitmap.createBitmap(drawSide, drawSide, Bitmap.Config.ARGB_8888)
            val composeBitmap = androidBitmap.asImageBitmap()
            val canvas = androidx.compose.ui.graphics.Canvas(composeBitmap)
            val drawContext = CanvasDrawScope()
            drawContext.draw(
                density = density,
                layoutDirection = layoutDirection,
                canvas = canvas,
                size = Size(drawSide.toFloat(), drawSide.toFloat())
            ) {
                drawRealistic3DBead(
                    center = Offset(drawSide * 0.5f, drawSide * 0.5f),
                    radius = radius,
                    theme = theme,
                    seed = seedVariant,
                    showCordHoles = showCordHoles
                )
            }
            composeBitmap.prepareToDraw()
            CachedTasbihBeadSprite(
                imageBitmap = composeBitmap,
                halfSizePx = drawSide * 0.5f
            ).also { cache.put(key, it) }
        }.getOrNull()
    }
}

private fun DrawScope.drawCachedOrDirect3DBead(
    center: Offset,
    radius: Float,
    theme: TasbihBeadTheme,
    seed: Int,
    showCordHoles: Boolean,
    density: Density,
    layoutDirection: LayoutDirection,
    spherePath: Path = Path(),
    texturePath: Path = Path()
) {
    val variant = ((seed % 4) + 4) % 4
    val sprite = TasbihBeadSpriteCache.getOrRender(
        theme = theme,
        radius = radius,
        seedVariant = variant,
        showCordHoles = showCordHoles,
        density = density,
        layoutDirection = layoutDirection
    )
    if (sprite != null) {
        drawImage(
            image = sprite.imageBitmap,
            topLeft = Offset(center.x - sprite.halfSizePx, center.y - sprite.halfSizePx)
        )
    } else {
        drawRealistic3DBead(
            center = center,
            radius = radius,
            theme = theme,
            seed = seed,
            showCordHoles = showCordHoles,
            spherePath = spherePath,
            texturePath = texturePath
        )
    }
}

/**
 * Full-width hyper-realistic 3D Physical Horizontal Slightly-Angled Tasbih String:
 * - Taut luminous white/ivory silk thread gently ascending left-to-right across the entire viewport
 * - Zero-collision continuous bead conveyor: smooth finger hold-and-drag forward (+1) or backward (-1)
 * - Reads `glideProgressProvider()` strictly inside Canvas draw phase -> zero recompositions during drag/slide!
 */
@Composable
private fun HorizontalPhysical3DMisbahaString(
    beadCountProvider: () -> Int,
    glideProgressProvider: () -> Float,
    theme: TasbihBeadTheme,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val stringPath = remember { Path() }
    val scratchBeadPath = remember { Path() }
    val scratchTexturePath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val glideFraction = glideProgressProvider().coerceIn(-1f, 1f)
        val beadCount = beadCountProvider()

        // Gentle upward-arching taut white silk string across the full screen width
        val stringSpanX = w * 1.12f
        val stringStartX = -w * 0.06f
        fun pointOnString(t: Float): Offset {
            val x = stringStartX + t * stringSpanX
            val baseSlopeY = h * (0.64f - t * 0.24f)
            val subtleArch = -sin(t.coerceIn(0f, 1f) * PI).toFloat() * h * 0.052f
            return Offset(x, baseSlopeY + subtleArch)
        }

        // 1. Taut White Silk String with subtle upper highlight & drop shadow (Path reused per frame)
        stringPath.reset()
        val steps = 32
        for (i in 0..steps) {
            val p = pointOnString(i.toFloat() / steps.toFloat())
            if (i == 0) stringPath.moveTo(p.x, p.y) else stringPath.lineTo(p.x, p.y)
        }
        drawPath(
            path = stringPath,
            color = Color.Black.copy(alpha = 0.45f),
            style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = stringPath,
            color = theme.cordColor.copy(alpha = 0.94f),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = stringPath,
            color = Color.White.copy(alpha = 0.72f),
            style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
        )

        // Bead radius scaled gracefully to viewport width; strictly > 2.04x diameter step -> ZERO collisions!
        val beadRadius = (w * 0.068f).coerceIn(21.dp.toPx(), 30.dp.toPx())
        val beadStepT = (beadRadius * 2.06f) / stringSpanX

        val slots = computeTasbihBeadSlots(
            progress = glideFraction,
            beadStepT = beadStepT,
            gapStartT = 0.34f,
            gapEndT = 0.66f
        )

        // Draw non-active beads first via cached GPU sprites, then active dragged/gliding bead cleanly on top
        for (slot in slots) {
            if (slot.isActive) continue
            if (slot.t < -0.14f || slot.t > 1.14f) continue
            drawCachedOrDirect3DBead(
                center = pointOnString(slot.t),
                radius = beadRadius,
                theme = theme,
                seed = (beadCount + slot.seedOffset) * 31 + 17,
                showCordHoles = true,
                density = density,
                layoutDirection = layoutDirection,
                spherePath = scratchBeadPath,
                texturePath = scratchTexturePath
            )
        }
        slots.firstOrNull { it.isActive }?.let { active ->
            val liftScale = 1f + 0.045f * sin(abs(glideFraction) * PI).toFloat()
            val activeCenter = pointOnString(active.t)
            scale(scaleX = liftScale, scaleY = liftScale, pivot = activeCenter) {
                drawCachedOrDirect3DBead(
                    center = activeCenter,
                    radius = beadRadius,
                    theme = theme,
                    seed = (beadCount + active.seedOffset) * 31 + 17,
                    showCordHoles = true,
                    density = density,
                    layoutDirection = layoutDirection,
                    spherePath = scratchBeadPath,
                    texturePath = scratchTexturePath
                )
            }
        }
    }
}

/**
 * Photorealistic 3D Spherical Bead Shader rendered natively on Compose Canvas:
 * Supports organic marbled Emerald Jade, concentric natural Wood Grain, Olive Wood,
 * translucent Golden Amber, reflective Silver Pearl, Obsidian Glass, Turquoise Veins, and Gem Crystal.
 */
private fun DrawScope.drawRealistic3DBead(
    center: Offset,
    radius: Float,
    theme: TasbihBeadTheme,
    seed: Int,
    showCordHoles: Boolean,
    spherePath: Path = Path(),
    texturePath: Path = Path()
) {
    // 1. Soft ambient drop shadow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent),
            center = Offset(center.x + radius * 0.12f, center.y + radius * 0.28f),
            radius = radius * 1.15f
        ),
        radius = radius * 1.12f,
        center = Offset(center.x + radius * 0.10f, center.y + radius * 0.24f)
    )

    spherePath.reset()
    spherePath.addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))

    clipPath(spherePath) {
        // 2. Base 3D Spherical Diffuse Gradient (light from upper-left)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to theme.highlightColor,
                    0.42f to theme.bodyColor,
                    0.82f to theme.shadowColor,
                    1.0f to Color(0xFF040706)
                ),
                center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f),
                radius = radius * 1.48f
            ),
            radius = radius,
            center = center
        )

        // 3. Procedural Realistic Surface Material Texture
        val phase = ((seed % 11) * 0.52f)
        when (theme.texture) {
            BeadSurfaceTexture.JADE_MARBLE -> {
                // Organic mottled mineral jade clouds + bright inner translucency
                for (m in 0..5) {
                    val ang = phase + m * 1.08f
                    val dist = radius * (0.22f + (m % 3) * 0.20f)
                    val blobCenter = Offset(center.x + cos(ang) * dist, center.y + sin(ang) * dist)
                    val blobCol = if (m % 2 == 0) theme.veinColor.copy(alpha = 0.42f) else theme.highlightColor.copy(alpha = 0.28f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(blobCol, Color.Transparent),
                            center = blobCenter,
                            radius = radius * (0.45f + (m % 2) * 0.22f)
                        ),
                        radius = radius * 0.65f,
                        center = blobCenter
                    )
                }
            }

            BeadSurfaceTexture.WOOD_GRAIN, BeadSurfaceTexture.OLIVE_WOOD -> {
                // Realistic curved concentric hardwood growth rings & satin wood fibers
                val ringCount = if (theme.texture == BeadSurfaceTexture.WOOD_GRAIN) 7 else 5
                for (rIdx in 0 until ringCount) {
                    val yOffset = (rIdx - ringCount / 2f) * (radius * 0.30f) + sin(phase) * radius * 0.08f
                    texturePath.reset()
                    texturePath.moveTo(center.x - radius * 1.1f, center.y + yOffset + radius * 0.14f)
                    texturePath.quadraticTo(
                        center.x,
                        center.y + yOffset - radius * 0.24f,
                        center.x + radius * 1.1f,
                        center.y + yOffset + radius * 0.10f
                    )
                    drawPath(
                        path = texturePath,
                        color = theme.veinColor.copy(alpha = if (theme.texture == BeadSurfaceTexture.WOOD_GRAIN) 0.42f else 0.26f),
                        style = Stroke(width = (radius * 0.09f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
                    )
                }
            }

            BeadSurfaceTexture.METALLIC_PEARL -> {
                // Smooth metallic chrome/silver-pearl dual horizon reflection
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f),
                            Color(0xFF9EA6AE).copy(alpha = 0.35f),
                            Color(0xFF23282E).copy(alpha = 0.65f),
                            Color.White.copy(alpha = 0.55f)
                        ),
                        start = Offset(center.x - radius, center.y - radius),
                        end = Offset(center.x + radius, center.y + radius)
                    ),
                    radius = radius,
                    center = center
                )
            }

            BeadSurfaceTexture.OBSIDIAN_GLASS -> {
                // Deep obsidian mirror sheen with sharp curved glass reflection
                drawArc(
                    color = Color.White.copy(alpha = 0.22f),
                    startAngle = 195f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.78f, center.y - radius * 0.78f),
                    size = androidx.compose.ui.geometry.Size(radius * 1.56f, radius * 1.56f),
                    style = Stroke(width = radius * 0.12f, cap = StrokeCap.Round)
                )
            }

            BeadSurfaceTexture.GLOSSY_AMBER, BeadSurfaceTexture.CRYSTAL_GEM -> {
                // Translucent internal caustic bounce glow at the lower-right opposite the light source
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(theme.highlightColor.copy(alpha = 0.52f), Color.Transparent),
                        center = Offset(center.x + radius * 0.22f, center.y + radius * 0.36f),
                        radius = radius * 0.68f
                    ),
                    radius = radius * 0.68f,
                    center = Offset(center.x + radius * 0.22f, center.y + radius * 0.36f)
                )
            }

            BeadSurfaceTexture.TURQUOISE_VEIN -> {
                // Fine mineral matrix veins across turquoise / lapis sphere
                texturePath.reset()
                texturePath.moveTo(center.x - radius * 0.75f, center.y - radius * 0.15f)
                texturePath.quadraticTo(center.x - radius * 0.1f, center.y + radius * 0.35f, center.x + radius * 0.75f, center.y - radius * 0.25f)
                drawPath(
                    path = texturePath,
                    color = theme.veinColor.copy(alpha = 0.45f),
                    style = Stroke(width = (radius * 0.06f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
                )
            }
        }

        // 4. Lower-Right Subtle Rim Bounce Light for realistic 3D volume
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(theme.rimGlowColor.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(center.x + radius * 0.34f, center.y + radius * 0.42f),
                radius = radius * 0.62f
            ),
            radius = radius * 0.62f,
            center = Offset(center.x + radius * 0.34f, center.y + radius * 0.42f)
        )

        // 5. Spherical Limb Darkening (authentic 3D depth near edges)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.74f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.44f)
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // 6. Crisp Dual Specular Reflection (upper-left studio softbox highlight)
        val isMatteWood = theme.texture == BeadSurfaceTexture.WOOD_GRAIN || theme.texture == BeadSurfaceTexture.OLIVE_WOOD
        val specAlpha = if (isMatteWood) 0.32f else 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = specAlpha), Color.Transparent),
                center = Offset(center.x - radius * 0.30f, center.y - radius * 0.34f),
                radius = radius * 0.40f
            ),
            radius = radius * 0.40f,
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.34f)
        )
        if (!isMatteWood) {
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = radius * 0.11f,
                center = Offset(center.x - radius * 0.34f, center.y - radius * 0.36f)
            )
        }

        // 7. Tiny drill-hole shadow where the white silk thread enters & exits the sphere
        if (showCordHoles) {
            drawCircle(
                color = Color.Black.copy(alpha = 0.55f),
                radius = radius * 0.11f,
                center = Offset(center.x - radius * 0.94f, center.y + radius * 0.08f)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.55f),
                radius = radius * 0.11f,
                center = Offset(center.x + radius * 0.94f, center.y - radius * 0.08f)
            )
        }
    }
}

private fun formatTasbihDigits(raw: String, lang: AppLanguage): String {
    if (lang != AppLanguage.ARABIC) return raw
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString(raw.length) {
        for (ch in raw) {
            if (ch in '0'..'9') append(arabicDigits[ch - '0']) else append(ch)
        }
    }
}

@Composable
private fun TasbihStatMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    LiquidGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = noorColors.goldAccent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
