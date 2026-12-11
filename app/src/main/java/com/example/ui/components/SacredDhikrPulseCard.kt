package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.NoorCryptoVault
import com.example.security.NoorEncryptedPrefs
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorVisualSettings
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class SacredDhikrFormula(
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String
)

data class SacredPulseSnapshot(
    val dayKey: String,
    val todayCount: Int,
    val lifetimeCount: Int,
    val formulaIndex: Int,
    val dailyTarget: Int = 100,
    val sealVerified: Boolean = true
)

/**
 * Hardware AES-256-GCM + RFC-5869 HKDF HMAC-SHA256 backed daily Sunnah Dhikr streak store.
 */
object SacredDhikrPulseStore {
    private const val PREF_FILE = "noor_sacred_pulse"
    private const val KEY_DAY = "pulse_day_key"
    private const val KEY_TODAY = "pulse_today_count"
    private const val KEY_LIFETIME = "pulse_lifetime_count"
    private const val KEY_FORMULA = "pulse_formula_idx"
    private const val KEY_SEAL = "pulse_hkdf_seal"
    private const val HMAC_DOMAIN = "sacred_dhikr_pulse_v1"

    val formulas: List<SacredDhikrFormula> = listOf(
        SacredDhikrFormula(
            titleAr = "أستغفر الله العظيم",
            titleEn = "Astaghfirullah al-'Azim",
            subtitleAr = "تفريج الهموم والرزق · سنة ١٠٠ يومياً",
            subtitleEn = "Forgiveness & ease · Sunnah 100/day"
        ),
        SacredDhikrFormula(
            titleAr = "اللهم صلّ على محمد ﷺ",
            titleEn = "Salawat upon Prophet ﷺ",
            subtitleAr = "من صلّى عليّ واحدة صلّى الله عليه عشراً",
            subtitleEn = "Tenfold divine blessings · 100/day"
        ),
        SacredDhikrFormula(
            titleAr = "سبحان الله وبحمده",
            titleEn = "SubhanAllahi wa bihamdihi",
            subtitleAr = "حُطّت خطاياه وإن كانت مثل زبد البحر",
            subtitleEn = "Sins forgiven · 100 times daily"
        )
    )

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun sealPayload(day: String, today: Int, lifetime: Int, formulaIdx: Int): String =
        "$day|$today|$lifetime|$formulaIdx"

    fun load(context: Context): SacredPulseSnapshot {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val currentDay = todayKey()
        val storedDay = prefs.getString(KEY_DAY, currentDay).orEmpty().ifBlank { currentDay }
        val rawToday = prefs.getInt(KEY_TODAY, 0).coerceAtLeast(0)
        val rawLifetime = prefs.getInt(KEY_LIFETIME, 0).coerceAtLeast(0)
        val formulaIdx = prefs.getInt(KEY_FORMULA, 0).coerceIn(0, formulas.lastIndex)
        val storedSeal = prefs.getString(KEY_SEAL, "").orEmpty()

        val sealOk = if (storedSeal.isBlank() && rawToday == 0 && rawLifetime == 0) {
            true
        } else {
            NoorCryptoVault.verifyDomainHmac(
                domain = HMAC_DOMAIN,
                data = sealPayload(storedDay, rawToday, rawLifetime, formulaIdx),
                expectedHex = storedSeal
            )
        }

        return if (storedDay != currentDay) {
            persist(context, currentDay, 0, rawLifetime, formulaIdx)
            SacredPulseSnapshot(
                dayKey = currentDay,
                todayCount = 0,
                lifetimeCount = rawLifetime,
                formulaIndex = formulaIdx,
                sealVerified = sealOk
            )
        } else {
            SacredPulseSnapshot(
                dayKey = currentDay,
                todayCount = rawToday,
                lifetimeCount = rawLifetime,
                formulaIndex = formulaIdx,
                sealVerified = sealOk
            )
        }
    }

    fun recordTap(context: Context): SacredPulseSnapshot {
        val current = load(context)
        val nextToday = current.todayCount + 1
        val nextLifetime = current.lifetimeCount + 1
        persist(context, current.dayKey, nextToday, nextLifetime, current.formulaIndex)
        return current.copy(
            todayCount = nextToday,
            lifetimeCount = nextLifetime,
            sealVerified = true
        )
    }

    fun selectFormula(context: Context, index: Int): SacredPulseSnapshot {
        val current = load(context)
        val clamped = index.coerceIn(0, formulas.lastIndex)
        persist(context, current.dayKey, current.todayCount, current.lifetimeCount, clamped)
        return current.copy(formulaIndex = clamped, sealVerified = true)
    }

    fun resetToday(context: Context): SacredPulseSnapshot {
        val current = load(context)
        persist(context, current.dayKey, 0, current.lifetimeCount, current.formulaIndex)
        return current.copy(todayCount = 0, sealVerified = true)
    }

    private fun persist(
        context: Context,
        day: String,
        today: Int,
        lifetime: Int,
        formulaIdx: Int
    ) {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val seal = NoorCryptoVault.computeDomainHmac(
            domain = HMAC_DOMAIN,
            data = sealPayload(day, today, lifetime, formulaIdx)
        )
        prefs.putString(KEY_DAY, day)
        prefs.putInt(KEY_TODAY, today)
        prefs.putInt(KEY_LIFETIME, lifetime)
        prefs.putInt(KEY_FORMULA, formulaIdx)
        prefs.putString(KEY_SEAL, seal)
    }
}

/**
 * Interactive Kinetic Dhikr Pulse Card for the Home Dashboard.
 * Provides instant one-tap Sunnah remembrance, radial shockwave ripple animation,
 * haptic feedback, daily 100-count ring, and encrypted persistence.
 */
@Composable
fun SacredDhikrPulseCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val visualSettings = LocalNoorVisualSettings.current
    val celebrationsEnabled = visualSettings.effectsCelebrationsEnabled
    val haptic = LocalHapticFeedback.current

    var snapshot by remember { mutableStateOf(SacredDhikrPulseStore.load(context)) }
    var tapPulseToken by remember { mutableIntStateOf(0) }

    val rippleProgress = remember { Animatable(0f) }
    val orbScale = remember { Animatable(1f) }

    LaunchedEffect(tapPulseToken) {
        if (tapPulseToken > 0) {
            launch {
                orbScale.snapTo(0.89f)
                orbScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                rippleProgress.snapTo(0.05f)
                rippleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
                rippleProgress.snapTo(0f)
            }
        }
    }

    val formula = SacredDhikrPulseStore.formulas[snapshot.formulaIndex]
    val progressFraction = (snapshot.todayCount.toFloat() / snapshot.dailyTarget.toFloat()).coerceIn(0f, 1f)
    val animatedArc by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 320),
        label = "sacredPulseArc"
    )
    val goalReached = snapshot.todayCount >= snapshot.dailyTarget

    LiquidGlassCard(
        goldBorder = goalReached,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sacred_dhikr_pulse_card")
    ) {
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
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = noorColors.goldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = L10n.pick(lang, "نبض الذكر اليومي الفوري", "Daily Sacred Dhikr Pulse"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (goalReached) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(noorColors.emeraldAccent.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = noorColors.emeraldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = L10n.pick(lang, "١٠٠ ✓", "100 ✓"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = noorColors.emeraldAccent
                        )
                    }
                }
                IconButton(
                    onClick = {
                        snapshot = SacredDhikrPulseStore.resetToday(context)
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("sacred_dhikr_pulse_reset")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = L10n.pick(lang, "تصفير نبض اليوم", "Reset today's pulse"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Selectable Sunnah Formula Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SacredDhikrPulseStore.formulas.forEachIndexed { idx, item ->
                val isSelected = idx == snapshot.formulaIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) noorColors.goldAccent.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                        .border(
                            1.dp,
                            if (isSelected) noorColors.goldAccent else noorColors.glassBorderBottom,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            snapshot = SacredDhikrPulseStore.selectFormula(context, idx)
                        }
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .testTag("sacred_pulse_formula_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = L10n.pick(lang, item.titleAr, item.titleEn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Interactive Kinetic Tap Orb with Expanding Wave & Daily Target Ring
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .graphicsLayer {
                        val s = orbScale.value
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .clickable {
                        val updated = SacredDhikrPulseStore.recordTap(context)
                        snapshot = updated
                        tapPulseToken += 1
                        haptic.performHapticFeedback(
                            if (updated.todayCount == updated.dailyTarget) {
                                HapticFeedbackType.LongPress
                            } else {
                                HapticFeedbackType.TextHandleMove
                            }
                        )
                    }
                    .testTag("sacred_dhikr_pulse_orb"),
                contentAlignment = Alignment.Center
            ) {
                val gold = noorColors.goldAccent
                val emerald = noorColors.emeraldAccent
                val trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val ripple = rippleProgress.value
                    val strokeW = 5.dp.toPx()
                    val radius = size.minDimension / 2f

                    // Expanding shockwave ring + 3D Golden Starburst Particles on tap
                    if (ripple > 0f && ripple < 1f) {
                        val waveRadius = radius * (0.65f + 0.34f * ripple)
                        drawCircle(
                            color = gold.copy(alpha = (1f - ripple) * 0.55f),
                            radius = waveRadius,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        if (celebrationsEnabled) {
                            val burstCenter = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                            for (i in 0 until 8) {
                                val rad = (i * 45.0 + ripple * 28.0) * (PI / 180.0)
                                val dist = radius * (0.42f + 0.62f * ripple)
                                val px = burstCenter.x + (cos(rad) * dist).toFloat()
                                val py = burstCenter.y + (sin(rad) * dist).toFloat()
                                val moteAlpha = ((1f - ripple) * 0.92f).coerceIn(0f, 1f)
                                drawCircle(
                                    color = (if (i % 2 == 0) gold else emerald).copy(alpha = moteAlpha),
                                    radius = (2.8f * (1f - ripple * 0.45f)).dp.toPx(),
                                    center = androidx.compose.ui.geometry.Offset(px, py)
                                )
                            }
                        }
                    }

                    // Inner luminous fill
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (goalReached) emerald else gold).copy(alpha = 0.28f),
                                ColorTransparentPlaceholder
                            )
                        ),
                        radius = radius * 0.84f
                    )

                    // Base ring
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Progress arc
                    drawArc(
                        brush = Brush.sweepGradient(listOf(gold, emerald, gold)),
                        startAngle = -90f,
                        sweepAngle = (360f * animatedArc).coerceAtLeast(if (snapshot.todayCount > 0) 8f else 0f),
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${snapshot.todayCount}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (goalReached) noorColors.emeraldAccent else noorColors.goldAccent,
                        modifier = Modifier.testTag("sacred_dhikr_pulse_count")
                    )
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = L10n.pick(lang, "اضغط للتسبيح", "Tap to glorify"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formula.titleAr,
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = L10n.pick(lang, formula.subtitleAr, formula.subtitleEn),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { animatedArc },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (goalReached) noorColors.emeraldAccent else noorColors.goldAccent,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "الهدف: ${snapshot.todayCount}/${snapshot.dailyTarget}",
                            "Goal: ${snapshot.todayCount}/${snapshot.dailyTarget}"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = noorColors.goldAccent
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = if (snapshot.sealVerified) noorColors.emeraldAccent else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "الإجمالي: ${snapshot.lifetimeCount}",
                                "Total: ${snapshot.lifetimeCount}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private val ColorTransparentPlaceholder = androidx.compose.ui.graphics.Color.Transparent
