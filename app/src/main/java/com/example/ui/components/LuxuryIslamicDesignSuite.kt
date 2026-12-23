package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.NoorEncryptedPrefs
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * 5 rare luxury Islamic designs & effects (ALL OFF by default).
 * Note: The Solar/Sun arc bar on the Prayer Times card has been intentionally removed per user request.
 */
@Immutable
data class NoorLuxuryDesignState(
    val mihrabQuranCardEnabled: Boolean = false,
    val serenityAudioAuraEnabled: Boolean = false,
    val liquidGoldEngravingEnabled: Boolean = false,
    val silkMushafTransitionEnabled: Boolean = false,
    val propheticDomeDailyEnabled: Boolean = false
) {
    val allEnabled: Boolean
        get() = mihrabQuranCardEnabled &&
            serenityAudioAuraEnabled &&
            liquidGoldEngravingEnabled &&
            silkMushafTransitionEnabled &&
            propheticDomeDailyEnabled
}

object NoorLuxuryDesignStore {
    private const val PREFS_NAME = "noor_luxury_suite_v2"
    private const val KEY_MIHRAB = "lux_mihrab_quran"
    private const val KEY_AURA = "lux_serenity_aura"
    private const val KEY_ENGRAVING = "lux_gold_engraving"
    private const val KEY_SILK_TRANSITION = "lux_silk_transition"
    private const val KEY_DOME_DAILY = "lux_prophetic_dome_daily"

    private val _state = MutableStateFlow(NoorLuxuryDesignState())
    val state: StateFlow<NoorLuxuryDesignState> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            _state.value = NoorLuxuryDesignState(
                mihrabQuranCardEnabled = sp.getBoolean(KEY_MIHRAB, false),
                serenityAudioAuraEnabled = sp.getBoolean(KEY_AURA, false),
                liquidGoldEngravingEnabled = sp.getBoolean(KEY_ENGRAVING, false),
                silkMushafTransitionEnabled = sp.getBoolean(KEY_SILK_TRANSITION, false),
                propheticDomeDailyEnabled = sp.getBoolean(KEY_DOME_DAILY, false)
            )
        }
    }

    private fun save(context: Context, transform: (NoorLuxuryDesignState) -> NoorLuxuryDesignState) {
        loaded = true
        val next = transform(_state.value)
        _state.value = next
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            sp.putBoolean(KEY_MIHRAB, next.mihrabQuranCardEnabled)
            sp.putBoolean(KEY_AURA, next.serenityAudioAuraEnabled)
            sp.putBoolean(KEY_ENGRAVING, next.liquidGoldEngravingEnabled)
            sp.putBoolean(KEY_SILK_TRANSITION, next.silkMushafTransitionEnabled)
            sp.putBoolean(KEY_DOME_DAILY, next.propheticDomeDailyEnabled)
        }
    }

    fun setAll(context: Context, enabled: Boolean) = save(context) {
        NoorLuxuryDesignState(
            mihrabQuranCardEnabled = enabled,
            serenityAudioAuraEnabled = enabled,
            liquidGoldEngravingEnabled = enabled,
            silkMushafTransitionEnabled = enabled,
            propheticDomeDailyEnabled = enabled
        )
    }

    fun setMihrabQuran(context: Context, v: Boolean) = save(context) { it.copy(mihrabQuranCardEnabled = v) }
    fun setSerenityAura(context: Context, v: Boolean) = save(context) { it.copy(serenityAudioAuraEnabled = v) }
    fun setLiquidGoldEngraving(context: Context, v: Boolean) = save(context) { it.copy(liquidGoldEngravingEnabled = v) }
    fun setSilkMushafTransition(context: Context, v: Boolean) = save(context) { it.copy(silkMushafTransitionEnabled = v) }
    fun setPropheticDomeDaily(context: Context, v: Boolean) = save(context) { it.copy(propheticDomeDailyEnabled = v) }
}

fun Modifier.liquidGoldEngraving(
    enabled: Boolean,
    cornerSize: Dp = 18.dp
): Modifier = composed {
    if (!enabled) return@composed this
    val tilt = rememberGyroParallaxState(enabled = true)
    val sheenAlpha = (0.48f + (1f - abs(tilt.x)) * 0.34f).coerceIn(0.32f, 0.90f)
    val highlight = Brush.linearGradient(
        colors = listOf(
            GoldBright.copy(alpha = sheenAlpha),
            Color.White.copy(alpha = sheenAlpha * 0.65f),
            GoldPrimary.copy(alpha = (0.35f + (tilt.x + 1f) * 0.25f).coerceIn(0.28f, 0.85f))
        ),
        start = Offset(x = (0.2f - tilt.x * 0.4f) * 800f, y = 0f),
        end = Offset(x = (0.8f + tilt.x * 0.4f) * 800f, y = 400f)
    )
    this.drawWithContent {
        drawContent()
        val c = cornerSize.toPx()
        val inset = 8.dp.toPx()
        val stroke = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
        drawEngravedCorner(Offset(inset, inset), c, 1f, 1f, highlight, stroke)
        drawEngravedCorner(Offset(size.width - inset, inset), c, -1f, 1f, highlight, stroke)
        drawEngravedCorner(Offset(inset, size.height - inset), c, 1f, -1f, highlight, stroke)
        drawEngravedCorner(Offset(size.width - inset, size.height - inset), c, -1f, -1f, highlight, stroke)
    }
}

private fun DrawScope.drawEngravedCorner(
    origin: Offset,
    len: Float,
    sx: Float,
    sy: Float,
    brush: Brush,
    stroke: Stroke
) {
    val path = Path().apply {
        moveTo(origin.x, origin.y + len * sy)
        lineTo(origin.x, origin.y + len * 0.35f * sy)
        quadraticTo(origin.x, origin.y, origin.x + len * 0.35f * sx, origin.y)
        lineTo(origin.x + len * sx, origin.y)
    }
    drawPath(path = path, brush = brush, style = stroke)
    val d = 3.2.dp.toPx()
    val cx = origin.x + len * 0.22f * sx
    val cy = origin.y + len * 0.22f * sy
    val diamond = Path().apply {
        moveTo(cx, cy - d)
        lineTo(cx + d, cy)
        lineTo(cx, cy + d)
        lineTo(cx - d, cy)
        close()
    }
    drawPath(diamond, brush = brush, style = Stroke(width = 0.85.dp.toPx()))
}

@Composable
fun AcousticSerenityAuraBox(
    active: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    content: @Composable () -> Unit
) {
    if (!active) {
        Box(modifier = modifier) { content() }
        return
    }
    val inf = rememberInfiniteTransition(label = "serenity_aura")
    val p1 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "aura_p1"
    )
    val p2 by inf.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "aura_p2"
    )
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val basePad = 2.dp.toPx()
            val cr = cornerRadius.toPx()
            listOf(p1, p2 % 1f).forEach { phase ->
                val expand = phase * 10.dp.toPx()
                val alpha = (1f - phase) * 0.55f
                drawRoundRect(
                    color = GoldBright.copy(alpha = alpha),
                    topLeft = Offset(-expand - basePad, -expand - basePad),
                    size = Size(size.width + (expand + basePad) * 2f, size.height + (expand + basePad) * 2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cr + expand, cr + expand),
                    style = Stroke(width = (1.6f * (1f - phase) + 0.5f).dp.toPx())
                )
            }
        }
        content()
    }
}

@Composable
fun MihrabQuranHeroCard(
    surahNameAr: String,
    surahNameEn: String,
    surahNumber: Int,
    lastReadPage: Int,
    goldEngravingEnabled: Boolean,
    onContinueReading: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val safePage = lastReadPage.coerceIn(1, 604)
    val progress = (safePage / 604f).coerceIn(0f, 1f)
    val pct = (progress * 100f).toInt()
    val tilt = rememberGyroParallaxState(enabled = true)
    val cardShape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(166.dp)
            .graphicsLayer {
                cameraDistance = 18f * density
                rotationX = tilt.y * 2.2f
                rotationY = tilt.x * 2.6f
            }
            .shadow(14.dp, cardShape, ambientColor = EmeraldDeep.copy(alpha = 0.55f))
            .clip(cardShape)
            .background(Brush.linearGradient(listOf(Color(0xFF062920), Color(0xFF0C3E30), Color(0xFF071F1A))))
            .border(
                1.2.dp,
                Brush.linearGradient(listOf(GoldBright.copy(alpha = 0.85f), EmeraldPrimary.copy(alpha = 0.4f), GoldPrimary.copy(alpha = 0.55f))),
                cardShape
            )
            .liquidGoldEngraving(enabled = goldEngravingEnabled)
            .clickable(onClick = onContinueReading)
            .testTag("home_mihrab_quran_card")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val archW = 132.dp.toPx()
            val archH = size.height * 0.88f
            val archLeft = if (lang.name == "ARABIC") 16.dp.toPx() else size.width - archW - 16.dp.toPx()
            val archCenterX = archLeft + archW * 0.5f
            val archBottom = size.height
            val archPath = Path().apply {
                moveTo(archLeft, archBottom)
                lineTo(archLeft, archBottom - archH * 0.56f)
                quadraticTo(archLeft, archBottom - archH * 0.86f, archCenterX, archBottom - archH)
                quadraticTo(archLeft + archW, archBottom - archH * 0.86f, archLeft + archW, archBottom - archH * 0.56f)
                lineTo(archLeft + archW, archBottom)
                close()
            }
            val lightX = archCenterX + tilt.x * 16.dp.toPx()
            drawPath(
                path = archPath,
                brush = Brush.radialGradient(
                    colors = listOf(GoldBright.copy(alpha = 0.34f), EmeraldPrimary.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(lightX, archBottom - archH * 0.45f),
                    radius = archW * 0.92f
                )
            )
            drawPath(path = archPath, color = GoldBright.copy(alpha = 0.52f), style = Stroke(width = 1.4.dp.toPx()))
            val arcR = 46.dp.toPx()
            val arcTopLeft = Offset(archCenterX - arcR, archBottom - archH * 0.52f - arcR)
            drawArc(Color.White.copy(alpha = 0.14f), 140f, 260f, false, arcTopLeft, Size(arcR * 2f, arcR * 2f), style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round))
            drawArc(Brush.linearGradient(listOf(GoldPrimary, GoldBright)), 140f, 260f * progress, false, arcTopLeft, Size(arcR * 2f, arcR * 2f), style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round))
        }

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                Text(L10n.pick(lang, "نافذة المحراب المضيئة · ورد القرآن", "Illuminated Mihrab · Quran Reading"), style = MaterialTheme.typography.labelLarge, color = GoldBright, fontWeight = FontWeight.Bold)
            }
            Column {
                Text(L10n.pick(lang, "سورة $surahNameAr", "Surah $surahNameEn"), fontFamily = AmiriFontFamily, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(L10n.pick(lang, "صفحة $safePage من ٦٠٤ · التقدّم $pct% · سورة $surahNumber", "Page $safePage of 604 · $pct% Khatm · Surah $surahNumber"), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.80f))
            }
            Row(
                modifier = Modifier.clip(RoundedCornerShape(50)).background(GoldPrimary.copy(alpha = 0.24f)).border(1.dp, GoldBright.copy(alpha = 0.65f), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(L10n.pick(lang, "أكمل التلاوة الآن", "Continue Reading"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = GoldBright)
            }
        }
    }
}

@Composable
fun PropheticDomeDailyCard(
    textAr: String,
    referenceLabel: String,
    subline: String,
    badgeLabel: String,
    isRefreshing: Boolean,
    goldEngravingEnabled: Boolean,
    onOpenSurah: () -> Unit,
    onNextAyah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, shape, ambientColor = EmeraldDeep.copy(alpha = 0.45f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF0A3227), Color(0xFF051C16), Color(0xFF07231C))))
            .border(1.3.dp, Brush.verticalGradient(listOf(GoldBright.copy(alpha = 0.88f), GoldPrimary.copy(alpha = 0.35f), GoldBright.copy(alpha = 0.60f))), shape)
            .liquidGoldEngraving(enabled = goldEngravingEnabled)
            .clickable(onClick = onOpenSurah)
            .testTag("home_prophetic_dome_daily_card")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val domeW = size.width * 0.72f
            val left = (size.width - domeW) * 0.5f
            val domePath = Path().apply {
                moveTo(left, 64.dp.toPx())
                quadraticTo(size.width * 0.5f, -12.dp.toPx(), left + domeW, 64.dp.toPx())
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(GoldBright.copy(alpha = 0.22f), Color.Transparent), Offset(size.width * 0.5f, 18.dp.toPx()), size.width * 0.48f),
                radius = size.width * 0.48f,
                center = Offset(size.width * 0.5f, 18.dp.toPx())
            )
            drawPath(domePath, color = GoldBright.copy(alpha = 0.42f), style = Stroke(width = 1.2.dp.toPx()))
            drawCircle(color = GoldBright.copy(alpha = 0.75f), radius = 3.dp.toPx(), center = Offset(size.width * 0.5f, 18.dp.toPx()))
        }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                    Text(L10n.pick(lang, "القبة النبوية · $badgeLabel", "Prophetic Dome · $badgeLabel"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = GoldBright)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(GoldPrimary.copy(alpha = 0.20f))
                        .border(1.dp, GoldBright.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .clickable(enabled = !isRefreshing) { onNextAyah() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = GoldBright)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = L10n.pick(lang, "آية أخرى", "Next"), tint = GoldBright, modifier = Modifier.size(14.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(L10n.pick(lang, "آية أخرى", "Next"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GoldBright)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(textAr, fontFamily = AmiriFontFamily, fontSize = 23.sp, lineHeight = 40.sp, color = Color(0xFFFFF8E7), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Text(referenceLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = GoldBright, textAlign = TextAlign.Center)
            if (subline.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(subline, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun LuxuryDesignSuiteStudioSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    LaunchedEffect(context) {
        NoorLuxuryDesignStore.ensureLoaded(context)
        NoorSkyHarmonyStore.ensureLoaded(context)
    }
    val state by NoorLuxuryDesignStore.state.collectAsState()
    val bgGradientEnabled by NoorSkyHarmonyStore.enabled.collectAsState()
    val cardGradientEnabled by NoorSkyHarmonyStore.cardGradientEnabled.collectAsState()
    val moonEnabled by NoorSkyHarmonyStore.moonEnabled.collectAsState()
    val studioLunar = remember {
        com.example.domain.astronomy.LunarAstronomyEngine.computeLunarPhase(System.currentTimeMillis())
    }

    Column(
        modifier = modifier.fillMaxWidth().testTag("luxury_design_suite_studio"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 3 Independent Sky Harmony Controls: Background, Prayer Card, Live Astronomical Moon
        LuxuryToggleItem(
            title = L10n.pick(lang, "تدرج خلفية التطبيق حسب مواقيت الصلاة (عند الإطفاء تبقى الخلفية زمردية)", "App Background Gradient (Off = Pure Emerald)"),
            checked = bgGradientEnabled,
            testTag = "sky_harmony_prayer_gradient_toggle"
        ) {
            NoorSkyHarmonyStore.setEnabled(context, it)
        }
        LuxuryToggleItem(
            title = L10n.pick(lang, "تدرج بطاقة مواقيت الصلاة حسب الصلاة", "Prayer Card Live Gradient"),
            checked = cardGradientEnabled,
            testTag = "sky_harmony_card_gradient_toggle"
        ) {
            NoorSkyHarmonyStore.setCardGradientEnabled(context, it)
        }
        LuxuryToggleItem(
            title = L10n.pick(
                lang,
                "القمر الحي الليلي (${studioLunar.phaseNameAr} · ${studioLunar.illuminationPercent.toInt()}%)",
                "Live Night Moon (${studioLunar.phaseNameEn} · ${studioLunar.illuminationPercent.toInt()}%)"
            ),
            checked = moonEnabled,
            testTag = "sky_harmony_moon_toggle"
        ) {
            NoorSkyHarmonyStore.setMoonEnabled(context, it)
        }

        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = L10n.pick(lang, "التصاميم الـ 5 النادرة (منطفئة افتراضياً)", "5 Rare Luxury Designs (Off by Default)"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.goldAccent,
                modifier = Modifier.weight(1f)
            )
            LiquidGlassChip(
                label = if (state.allEnabled) L10n.pick(lang, "إطفاء الكل", "Off All") else L10n.pick(lang, "تفعيل الكل", "Enable All"),
                selected = state.allEnabled,
                onClick = { NoorLuxuryDesignStore.setAll(context, !state.allEnabled) },
                modifier = Modifier.testTag("luxury_suite_toggle_all_btn")
            )
        }
        LuxuryToggleItem(L10n.pick(lang, "١. نافذة المحراب المضيئة (بطاقة القرآن 3D)", "1. Illuminated Mihrab Quran Card"), state.mihrabQuranCardEnabled) {
            NoorLuxuryDesignStore.setMihrabQuran(context, it)
        }
        LuxuryToggleItem(L10n.pick(lang, "٢. هالة الأذان والسكينة الصوتية", "2. Acoustic Serenity Ripples"), state.serenityAudioAuraEnabled) {
            NoorLuxuryDesignStore.setSerenityAura(context, it)
        }
        LuxuryToggleItem(L10n.pick(lang, "٣. نقوش الذهب السائل على زوايا البطاقات", "3. Liquid Gold Corner Engraving"), state.liquidGoldEngravingEnabled) {
            NoorLuxuryDesignStore.setLiquidGoldEngraving(context, it)
        }
        LuxuryToggleItem(L10n.pick(lang, "٤. انتقال طيّ صفحة المصحف الحريرية 3D", "4. Silk Mushaf 3D Page Transition"), state.silkMushafTransitionEnabled) {
            NoorLuxuryDesignStore.setSilkMushafTransition(context, it)
        }
        LuxuryToggleItem(L10n.pick(lang, "٥. بطاقة القبة النبوية اليومية للآية", "5. Prophetic Dome Daily Ayah Card"), state.propheticDomeDailyEnabled) {
            NoorLuxuryDesignStore.setPropheticDomeDaily(context, it)
        }
    }
}

@Composable
private fun LuxuryToggleItem(
    title: String,
    checked: Boolean,
    testTag: String? = null,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
