package com.example.ui.screens.companions

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.prayer.QiblaCalculator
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
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ─────────────────────────────────────────────────────────────────────────────
// 3. Blind Qibla Sonar & Magnetic Radar ("مُوجِّه القبلة الأعمى")
// Guides you to Makkah using real device sensors, escalating sonar pings,
// and haptic pulses — zero need to stare at the screen! Plus live metal/magnet
// interference detection (µT radar).
// ─────────────────────────────────────────────────────────────────────────────

private fun triggerShortPulse(context: Context, durationMs: Long, amplitude: Int = 180) {
    runCatching {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(durationMs)
        }
    }
}

@Composable
fun BlindQiblaSonarScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lang = LocalAppLanguage.current
    val colors = LocalNoorColors.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val qiblaBearing = remember(prefs.latitude, prefs.longitude) {
        QiblaCalculator.calculateQiblaBearing(prefs.latitude, prefs.longitude)
    }

    var headingDeg by remember { mutableFloatStateOf(0f) }
    var magneticFieldUt by remember { mutableFloatStateOf(42f) }
    var hasSensor by remember { mutableStateOf(true) }
    var soundEnabled by remember { mutableStateOf(true) }
    var hapticEnabled by remember { mutableStateOf(true) }

    val toneGen = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull()
    }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            runCatching { toneGen?.release() }
        }
    }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sm == null) {
            hasSensor = false
            return@DisposableEffect onDispose {}
        }
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (rotSensor == null && (magSensor == null || accelSensor == null)) {
            hasSensor = false
            return@DisposableEffect onDispose {}
        }

        val rotMatrix = FloatArray(9)
        val orient = FloatArray(3)
        val lastAccel = FloatArray(3)
        val lastMag = FloatArray(3)
        var hasA = false
        var hasM = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orient)
                        val az = (Math.toDegrees(orient[0].toDouble()) + 360.0) % 360.0
                        headingDeg = az.toFloat()
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, lastMag, 0, 3)
                        hasM = true
                        val x = event.values[0]
                        val y = event.values[1]
                        val z = event.values[2]
                        magneticFieldUt = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
                        if (rotSensor == null && hasA && SensorManager.getRotationMatrix(rotMatrix, null, lastAccel, lastMag)) {
                            SensorManager.getOrientation(rotMatrix, orient)
                            headingDeg = ((Math.toDegrees(orient[0].toDouble()) + 360.0) % 360.0).toFloat()
                        }
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, lastAccel, 0, 3)
                        hasA = true
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        rotSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        magSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        if (rotSensor == null) {
            accelSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }
        onDispose { sm.unregisterListener(listener) }
    }

    val deltaDeg = remember(headingDeg, qiblaBearing) {
        QiblaCalculator.shortestAngleDelta(headingDeg.toDouble(), qiblaBearing)
    }
    val absDelta = abs(deltaDeg)
    val isAligned = absDelta <= 6.0
    val isInterfered = magneticFieldUt > 70f || magneticFieldUt < 15f
    val lockStrength = (1f - (absDelta.toFloat() / 180f)).coerceIn(0f, 1f)

    // Real sonar pulse cadence accelerating as you approach Makkah
    LaunchedEffect(isAligned, absDelta, soundEnabled, hapticEnabled, hasSensor) {
        if (!hasSensor) return@LaunchedEffect
        while (true) {
            if (isAligned) {
                if (hapticEnabled) triggerShortPulse(context, 120L, 255)
                if (soundEnabled) toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 130)
                delay(420L)
            } else {
                val interval = (160L + (absDelta / 180.0 * 900.0)).toLong().coerceIn(180L, 1080L)
                if (hapticEnabled) triggerShortPulse(context, 38L, (80 + lockStrength * 140).toInt())
                if (soundEnabled) toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 45)
                delay(interval)
            }
        }
    }

    val accentColor by animateColorAsState(
        when {
            isAligned -> EmeraldPrimary
            absDelta <= 25.0 -> GoldBright
            else -> colors.goldAccent
        },
        tween(240),
        label = "sonar_col"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("blind_qibla_sonar_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مُوجِّه القبلة الأعمى (سونار)", "Blind Qibla Sonar"),
            subtitle = L10n.pick(lang, "نبضات صوتية واهتزازية تقودك للكعبة دون النظر للشاشة", "Audio & haptic lock guides you to Makkah eyes-free"),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Magnetic Interference Radar Warning
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isInterfered) Color(0xFFE57373).copy(alpha = 0.16f) else EmeraldPrimary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, if (isInterfered) Color(0xFFE57373) else EmeraldPrimary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        if (isInterfered) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                        null,
                        tint = if (isInterfered) Color(0xFFE57373) else EmeraldPrimary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isInterfered) {
                                L10n.pick(lang, "تشويش مغناطيسي مكتشَف (${magneticFieldUt.roundToInt()} µT)", "Magnetic Interference (${magneticFieldUt.roundToInt()} µT)")
                            } else {
                                L10n.pick(lang, "المجال المغناطيسي سليم (${magneticFieldUt.roundToInt()} µT)", "Magnetic Field Healthy (${magneticFieldUt.roundToInt()} µT)")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isInterfered) {
                                L10n.pick(lang, "ابتعد عن المعادن وحرّك الهاتف على شكل ∞ للمعايرة", "Move away from metal & wave phone in a figure-∞")
                            } else {
                                L10n.pick(lang, "الدقة عالية ومستقرة · زاوية الكعبة ${qiblaBearing.roundToInt()}°", "Stable reading · Kaaba bearing ${qiblaBearing.roundToInt()}°")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Center Sonar Pulse Ring
            LiquidGlassCard(
                strong = true,
                goldBorder = isAligned,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val rMax = size.minDimension / 2f - 8.dp.toPx()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawCircle(accentColor.copy(alpha = 0.08f), rMax, Offset(cx, cy))
                            drawCircle(accentColor.copy(alpha = 0.16f), rMax * 0.72f, Offset(cx, cy), style = Stroke(2.dp.toPx()))
                            drawCircle(accentColor.copy(alpha = 0.25f), rMax * 0.45f, Offset(cx, cy), style = Stroke(2.dp.toPx()))
                            drawArc(
                                color = accentColor,
                                startAngle = -90f,
                                sweepAngle = lockStrength * 360f,
                                useCenter = false,
                                topLeft = Offset(cx - rMax, cy - rMax),
                                size = Size(rMax * 2, rMax * 2),
                                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                            )
                            // Direction indicator dot showing which side to rotate
                            val angleRad = ((deltaDeg - 90.0) * PI / 180.0)
                            val dotX = cx + (rMax * cos(angleRad)).toFloat()
                            val dotY = cy + (rMax * sin(angleRad)).toFloat()
                            drawCircle(accentColor, 12.dp.toPx(), Offset(dotX, dotY))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                if (isAligned) Icons.Rounded.CheckCircle else Icons.Rounded.Explore,
                                null,
                                tint = accentColor,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (!hasSensor) L10n.pick(lang, "لا يوجد مستشعر بوصلة", "No compass sensor")
                                else if (isAligned) L10n.pick(lang, "أنت مقابل القبلة! ✨", "Aligned to Makkah! ✨")
                                else if (deltaDeg > 0) L10n.pick(lang, "أدر يميناً ${absDelta.roundToInt()}°", "Turn right ${absDelta.roundToInt()}°")
                                else L10n.pick(lang, "أدر يساراً ${absDelta.roundToInt()}°", "Turn left ${absDelta.roundToInt()}°"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        L10n.pick(
                            lang,
                            "كلما اقتربت من الكعبة تسارعت النبضات حتى تثبت بنغمة متواصلة.",
                            "Pulses accelerate as you turn closer until locking onto Makkah."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Sound & Haptic Controls
            LiquidGlassCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff, null, tint = colors.goldAccent)
                        Text(L10n.pick(lang, "نبضات السونار الصوتية", "Sonar Audio"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it }, colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Vibration, null, tint = EmeraldPrimary)
                        Text(L10n.pick(lang, "الاهتزاز الإرشادي", "Haptic Lock"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Switch(checked = hapticEnabled, onCheckedChange = { hapticEnabled = it }, colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 4. Eyes-Closed Breathing Tasbih ("سبحة العينين المغلقتين وإيقاع التنفّس")
// Zero-glare full-screen touch canvas: tap anywhere, breath-synced luminous
// halo, distinct haptics at 33 & 100 milestones, pearl ring filling per 100.
// ─────────────────────────────────────────────────────────────────────────────

private data class BreathDhikrItem(val ar: String, val en: String, val target: Int)

private val breathDhikrList = listOf(
    BreathDhikrItem("سبحان الله", "SubhanAllah", 33),
    BreathDhikrItem("الحمد لله", "Alhamdulillah", 33),
    BreathDhikrItem("الله أكبر", "Allahu Akbar", 34),
    BreathDhikrItem("أستغفر الله", "Astaghfirullah", 100),
    BreathDhikrItem("لا إله إلا الله", "La ilaha illAllah", 100)
)

@Composable
fun EyesClosedTasbihScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lang = LocalAppLanguage.current
    val sp = remember { context.getSharedPreferences("noor_eyes_closed_tasbih", Context.MODE_PRIVATE) }

    var selectedIdx by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(sp.getInt("count", 0)) }
    var totalAllTime by remember { mutableIntStateOf(sp.getInt("total", 0)) }
    var breathPacerOn by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val currentDhikr = breathDhikrList[selectedIdx]
    val pulse = rememberInfiniteTransition(label = "breath")
    val breathScale by pulse.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b_scale"
    )
    val isInhale = breathScale >= 0.98f
    val ringBeads = (count % 100)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF010705), Color(0xFF03100C), Color(0xFF010504)))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                count += 1
                totalAllTime += 1
                sp.edit().putInt("count", count).putInt("total", totalAllTime).apply()
                when {
                    count % 100 == 0 -> triggerShortPulse(context, 180L, 255)
                    count % 33 == 0 -> triggerShortPulse(context, 95L, 220)
                    else -> triggerShortPulse(context, 24L, 120)
                }
            }
            .testTag("eyes_closed_tasbih_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal ultra-dim header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NoorScreenHeader(
                    title = L10n.pick(lang, "سبحة العينين المغلقتين", "Eyes-Closed Tasbih"),
                    subtitle = L10n.pick(lang, "المس أي مكان · خفوت ليلي كامل", "Tap anywhere · zero-glare night mode"),
                    onBack = onBack,
                    trailing = {
                        Row {
                            IconButton(onClick = { breathPacerOn = !breathPacerOn }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Air, "Toggle breath pacer", tint = if (breathPacerOn) EmeraldPrimary else Color.Gray)
                            }
                            IconButton(onClick = {
                                count = 0
                                sp.edit().putInt("count", 0).apply()
                            }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Refresh, "Reset counter", tint = GoldPrimary.copy(alpha = 0.7f))
                            }
                        }
                    }
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(breathDhikrList) { idx, item ->
                    val active = idx == selectedIdx
                    Surface(
                        onClick = { selectedIdx = idx },
                        shape = CircleShape,
                        color = if (active) EmeraldPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (active) EmeraldPrimary.copy(alpha = 0.7f) else Color.Transparent),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = L10n.pick(lang, item.ar, item.en),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color(0xFFE7FFF4) else Color.White.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            // Center Luminous Pearl-Bead Ring
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(270.dp)
                        .scale(if (breathPacerOn) breathScale else 1f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val radius = size.minDimension / 2f - 18.dp.toPx()
                        // Soft aura
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(EmeraldPrimary.copy(alpha = 0.18f), Color.Transparent)
                            ),
                            radius = radius,
                            center = Offset(cx, cy)
                        )
                        // 33 luminous pearls representing the current ring
                        val pearls = 33
                        val litCount = count % 33
                        for (i in 0 until pearls) {
                            val angle = -PI / 2 + (2 * PI * i / pearls)
                            val px = cx + (radius * cos(angle)).toFloat()
                            val py = cy + (radius * sin(angle)).toFloat()
                            val lit = i < litCount || (count > 0 && litCount == 0)
                            drawCircle(
                                color = if (lit) GoldBright.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.12f),
                                radius = if (lit) 5.5.dp.toPx() else 3.2.dp.toPx(),
                                center = Offset(px, py)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentDhikr.ar,
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 30.sp,
                            color = GoldBright.copy(alpha = 0.86f)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "$count",
                            fontSize = 58.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFE7FFF4)
                        )
                        if (breathPacerOn) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isInhale) L10n.pick(lang, "شهيق هادئ…", "Breathe in…")
                                else L10n.pick(lang, "زفير مطمئن…", "Breathe out…"),
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPrimary.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Quiet bottom telemetry
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = L10n.pick(lang, "عِقد المئة: $ringBeads / 100", "Century Ring: $ringBeads / 100"),
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldPrimary.copy(alpha = 0.7f)
                )
                Text(
                    text = L10n.pick(lang, "الإجمالي: $totalAllTime", "All-time: $totalAllTime"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.45f)
                )
            }
        }
    }
}
