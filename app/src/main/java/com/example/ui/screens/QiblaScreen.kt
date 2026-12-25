package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLanguage
import com.example.domain.prayer.QiblaCalculator
import com.example.domain.prayer.SacredSite
import com.example.domain.prayer.SacredSitesCalculator
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LivingSkyAmbientBackdrop
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.NoorSkyHarmonyStore
import com.example.ui.components.rememberGyroParallaxState
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess
import com.example.viewmodel.NoorViewModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit,
    onOpenMosques: () -> Unit = {},
    onOpenBlindQiblaSonar: () -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val dashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()
    val noorColors = LocalNoorColors.current
    LaunchedEffect(context) {
        NoorSkyHarmonyStore.ensureLoaded(context)
    }
    val cardGradientEnabled by NoorSkyHarmonyStore.cardGradientEnabled.collectAsStateWithLifecycle()
    val qiblaCelestialEnabled by NoorSkyHarmonyStore.qiblaCelestialEnabled.collectAsStateWithLifecycle()
    val previewPrayer by NoorSkyHarmonyStore.previewPrayer.collectAsStateWithLifecycle()
    val effectivePrayer = previewPrayer ?: dashboard.nextPrayerInfo.nextPrayer
    val liveSunAzPos = remember(prefs.latitude, prefs.longitude, System.currentTimeMillis() / 60_000L) {
        com.example.domain.astronomy.CelestialAzimuthEngine.computeSolarPosition(prefs.latitude, prefs.longitude)
    }
    val liveMoonAzPos = remember(prefs.latitude, prefs.longitude, System.currentTimeMillis() / 60_000L) {
        com.example.domain.astronomy.CelestialAzimuthEngine.computeLunarPosition(prefs.latitude, prefs.longitude)
    }

    val sacredVectors = remember(prefs.latitude, prefs.longitude) {
        SacredSitesCalculator.vectorsFrom(prefs.latitude, prefs.longitude)
    }
    var selectedSite by remember { mutableStateOf(SacredSite.KAABA) }
    val activeVector = remember(sacredVectors, selectedSite) {
        sacredVectors.firstOrNull { it.site == selectedSite } ?: sacredVectors.first()
    }
    val qiblaBearing = activeVector.bearingDeg
    val distanceKm = activeVector.distanceKm.roundToInt()

    var sensorAvailable by remember { mutableStateOf(true) }
    var headingDeg by remember { mutableFloatStateOf(0f) }
    var accuracyLevel by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var levelRollX by remember { mutableFloatStateOf(0f) }
    var levelPitchY by remember { mutableFloatStateOf(0f) }
    var showCalibrationDialog by remember { mutableStateOf(false) }
    val gyroTilt = rememberGyroParallaxState(enabled = prefs.effects3dHeroParallaxEnabled)

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magnetSensor == null)) {
            sensorAvailable = false
            onDispose { }
        } else {
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            var hasGravity = false
            var hasMagnet = false
            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val azimuthDeg = when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            Math.toDegrees(orientation[0].toDouble()).toFloat()
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                            val normX = (event.values[0] / 9.81f).coerceIn(-1f, 1f)
                            val normY = (event.values[1] / 9.81f).coerceIn(-1f, 1f)
                            levelRollX += (normX - levelRollX) * 0.2f
                            levelPitchY += (normY - levelPitchY) * 0.2f
                            if (hasMagnet && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                                SensorManager.getOrientation(rotationMatrix, orientation)
                                Math.toDegrees(orientation[0].toDouble()).toFloat()
                            } else return
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasMagnet = true
                            if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                                SensorManager.getOrientation(rotationMatrix, orientation)
                                Math.toDegrees(orientation[0].toDouble()).toFloat()
                            } else return
                        }
                        else -> return
                    }
                    val normalized = (azimuthDeg + 360f) % 360f
                    // Smooth low-pass filter on circular degrees
                    val delta = ((normalized - headingDeg + 540f) % 360f) - 180f
                    headingDeg = (headingDeg + delta * 0.2f + 360f) % 360f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    accuracyLevel = accuracy
                }
            }

            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
                if (accelSensor != null) {
                    sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                }
            } else {
                sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_UI)
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val deltaToQibla = QiblaCalculator.shortestAngleDelta(headingDeg.toDouble(), qiblaBearing)
    val isAligned = sensorAvailable && abs(deltaToQibla) <= 6.0
    val haptics = LocalHapticFeedback.current
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }
    val glowTransition = rememberInfiniteTransition(label = "qibla_luminous_halo")
    val alignmentPulse by glowTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "qibla_halo_pulse"
    )
    val animatedDialRotation by animateFloatAsState(
        targetValue = if (sensorAvailable) -headingDeg else 0f,
        label = "compass_dial"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LivingSkyAmbientBackdrop(
            prayer = effectivePrayer,
            enabled = cardGradientEnabled
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("qibla_screen"),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            NoorScreenHeader(
                title = L10n.pick(lang, "اتجاه القبلة", "Qibla Compass"),
                subtitle = L10n.pick(
                    lang,
                    "${prefs.cityNameAr} · المسافة إلى الكعبة $distanceKm كم",
                    "${prefs.cityNameEn} · $distanceKm km to Kaaba",
                    "${L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn)} · Ka'bagacha $distanceKm km",
                    "${L10n.pick(lang, prefs.cityNameAr, prefs.cityNameEn)} · До Каабы $distanceKm км"
                ),
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = { showCalibrationDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(noorColors.glassSurface)
                            .border(1.dp, noorColors.glassBorderBottom, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CompassCalibration,
                            contentDescription = L10n.pick(lang, "معايرة البوصلة", "Calibrate Compass"),
                            tint = noorColors.goldAccent
                        )
                    }
                }
            )
        }

        // Sensor unavailable warning (graceful real fallback, no fake sensor motion)
        if (!sensorAvailable) {
            item {
                LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, null, tint = GoldPrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "مستشعر البوصلة غير متوفر على هذا الجهاز. تم عرض زاوية القبلة الدقيقة بالنسبة للشمال الحقيقي (${qiblaBearing.roundToInt()}°).",
                                "Compass sensor is unavailable on this device. Showing exact Qibla bearing relative to True North (${qiblaBearing.roundToInt()}°)."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // 3 Sacred Sites Selector (Kaaba / Prophet's Mosque / Al-Aqsa)
        item(key = "qibla_sacred_sites_selector") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("qibla_sacred_sites_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sacredVectors.forEach { vec ->
                    val isSel = vec.site == selectedSite
                    LiquidGlassChip(
                        label = L10n.pick(
                            lang,
                            "${vec.site.shortAr} · ${vec.distanceKm.roundToInt()} كم",
                            "${vec.site.shortEn} · ${vec.distanceKm.roundToInt()} km"
                        ),
                        selected = isSel,
                        onClick = { selectedSite = vec.site },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qibla_site_chip_${vec.site.key}")
                    )
                }
            }
        }

        // Luxury Compass Dial Card
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .graphicsLayer {
                        if (prefs.effects3dHeroParallaxEnabled) {
                            cameraDistance = 18f * density
                            rotationX = gyroTilt.y * 4.5f
                            rotationY = gyroTilt.x * 5.5f
                        }
                    },
                strong = true,
                contentPadding = PaddingValues(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = L10n.pick(lang, activeVector.site.nameAr, activeVector.site.nameEn),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${qiblaBearing.roundToInt()}°",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                    }

                    if (isAligned) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SemanticSuccess.copy(alpha = 0.2f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = SemanticSuccess, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = L10n.pick(lang, "أنت باتجاه القبلة", "Aligned to Qibla"),
                                style = MaterialTheme.typography.labelLarge,
                                color = SemanticSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (sensorAvailable) {
                        Column(horizontalAlignment = Alignment.End) {
                            val turnDeg = abs(deltaToQibla).roundToInt()
                            val turnRight = deltaToQibla > 0.0
                            Text(
                                text = L10n.pick(
                                    lang,
                                    if (turnRight) "در $turnDeg° يميناً" else "در $turnDeg° يساراً",
                                    if (turnRight) "Turn $turnDeg° right" else "Turn $turnDeg° left"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = "${headingDeg.roundToInt()}°",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(278.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = size.minDimension / 2f - 14.dp.toPx()

                        // Luminous Golden-Emerald Aura Halo pulsing brilliantly when locked onto Qibla
                        val auraAlpha = if (isAligned) 0.42f * alignmentPulse else 0.14f
                        val auraColor = if (isAligned) Color(0xFF4ADE80) else GoldBright
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    auraColor.copy(alpha = auraAlpha),
                                    GoldBright.copy(alpha = auraAlpha * 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = r + 14.dp.toPx()
                            ),
                            radius = r + 14.dp.toPx(),
                            center = Offset(cx, cy)
                        )

                        // Deep celestial compass dial face
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(
                                    if (isAligned) Color(0xFF0E4F37).copy(alpha = 0.85f) else EmeraldPrimary.copy(alpha = 0.34f),
                                    EmeraldDeep.copy(alpha = 0.94f)
                                )
                            ),
                            radius = r
                        )
                        // Subtle twinkling compass stars
                        listOf(0.28f to 0.30f, 0.72f to 0.28f, 0.25f to 0.68f, 0.74f to 0.66f, 0.50f to 0.22f).forEachIndexed { idx, (sx, sy) ->
                            val starAlpha = if (isAligned) 0.75f * alignmentPulse else 0.26f
                            drawCircle(
                                color = Color(0xFFFFF9E0).copy(alpha = if (idx % 2 == 0) starAlpha else starAlpha * 0.6f),
                                radius = (if (idx % 2 == 0) 2.2.dp else 1.4.dp).toPx(),
                                center = Offset(size.width * sx, size.height * sy)
                            )
                        }
                        drawCircle(
                            color = if (isAligned) Color(0xFF4ADE80) else GoldPrimary.copy(alpha = 0.72f),
                            radius = r,
                            style = Stroke(width = if (isAligned) 4.2.dp.toPx() else 2.2.dp.toPx())
                        )

                        // Rotating compass rose
                        rotate(degrees = animatedDialRotation, pivot = Offset(cx, cy)) {
                            for (deg in 0 until 360 step 15) {
                                val rad = (deg - 90) * PI / 180.0
                                val isCardinal = deg % 90 == 0
                                val tickLen = if (isCardinal) 16.dp.toPx() else 8.dp.toPx()
                                val start = Offset(
                                    cx + ((r - tickLen) * cos(rad)).toFloat(),
                                    cy + ((r - tickLen) * sin(rad)).toFloat()
                                )
                                val end = Offset(
                                    cx + ((r - 2.dp.toPx()) * cos(rad)).toFloat(),
                                    cy + ((r - 2.dp.toPx()) * sin(rad)).toFloat()
                                )
                                drawLine(
                                    color = if (deg == 0) Color(0xFFE05A5A) else Color(0x88FFFFFF),
                                    start = start,
                                    end = end,
                                    strokeWidth = if (isCardinal) 3.dp.toPx() else 1.2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Luminous Qibla Pointer Needle & Kaaba Beacon
                            rotate(degrees = qiblaBearing.toFloat(), pivot = Offset(cx, cy)) {
                                if (isAligned) {
                                    // Radiant alignment light beam from center straight to Kaaba beacon
                                    drawLine(
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF4ADE80).copy(alpha = 0.85f * alignmentPulse),
                                                GoldBright.copy(alpha = 0.30f)
                                            ),
                                            startY = cy - r + 14.dp.toPx(),
                                            endY = cy
                                        ),
                                        start = Offset(cx, cy - r + 14.dp.toPx()),
                                        end = Offset(cx, cy),
                                        strokeWidth = 10.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                                val pointer = Path().apply {
                                    moveTo(cx, cy - r + 20.dp.toPx())
                                    lineTo(cx - 14.dp.toPx(), cy + 12.dp.toPx())
                                    lineTo(cx, cy - 4.dp.toPx())
                                    lineTo(cx + 14.dp.toPx(), cy + 12.dp.toPx())
                                    close()
                                }
                                drawPath(
                                    path = pointer,
                                    brush = Brush.verticalGradient(
                                        listOf(if (isAligned) Color(0xFF4ADE80) else GoldBright, GoldPrimary)
                                    )
                                )
                                // Glowing Kaaba Beacon halo at tip
                                val tip = Offset(cx, cy - r + 20.dp.toPx())
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(
                                            (if (isAligned) Color(0xFF4ADE80) else GoldBright).copy(alpha = if (isAligned) 0.78f * alignmentPulse else 0.42f),
                                            Color.Transparent
                                        ),
                                        center = tip,
                                        radius = 20.dp.toPx()
                                    ),
                                    radius = 20.dp.toPx(),
                                    center = tip
                                )
                                drawCircle(
                                    color = if (isAligned) Color(0xFF4ADE80) else GoldBright,
                                    radius = 8.5.dp.toPx(),
                                    center = tip
                                )
                            }
                            // Orbital beacon pips for the other 2 Sacred Mosques
                            sacredVectors.filter { it.site != selectedSite }.forEach { other ->
                                val otherRad = (other.bearingDeg - 90.0) * PI / 180.0
                                val pipPos = Offset(
                                    cx + ((r - 22.dp.toPx()) * cos(otherRad)).toFloat(),
                                    cy + ((r - 22.dp.toPx()) * sin(otherRad)).toFloat()
                                )
                                val pipColor = when (other.site) {
                                    SacredSite.KAABA -> GoldBright
                                    SacredSite.NABAWI -> Color(0xFF4ADE80)
                                    SacredSite.AQSA -> Color(0xFF38BDF8)
                                }
                                drawCircle(
                                    color = pipColor.copy(alpha = 0.28f),
                                    radius = 10.dp.toPx(),
                                    center = pipPos
                                )
                                drawCircle(
                                    color = pipColor,
                                    radius = 4.5.dp.toPx(),
                                    center = pipPos
                                )
                            }

                            // Real astronomical Sun & Moon directional markers to visually verify Qibla against the sky
                            if (qiblaCelestialEnabled && (prefs.latitude != 0.0 || prefs.longitude != 0.0)) {
                                if (liveSunAzPos.isAboveHorizon) {
                                    val sRad = (liveSunAzPos.azimuthDeg - 90.0) * PI / 180.0
                                    val sunMarker = Offset(
                                        cx + ((r - 36.dp.toPx()) * cos(sRad)).toFloat(),
                                        cy + ((r - 36.dp.toPx()) * sin(sRad)).toFloat()
                                    )
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            listOf(Color(0xFFFFD84D).copy(alpha = 0.65f), Color.Transparent),
                                            center = sunMarker,
                                            radius = 15.dp.toPx()
                                        ),
                                        radius = 15.dp.toPx(),
                                        center = sunMarker
                                    )
                                    drawCircle(
                                        color = Color(0xFFFFE57F),
                                        radius = 6.2.dp.toPx(),
                                        center = sunMarker
                                    )
                                }
                                if (liveMoonAzPos.isAboveHorizon) {
                                    val mRad = (liveMoonAzPos.azimuthDeg - 90.0) * PI / 180.0
                                    val moonMarker = Offset(
                                        cx + ((r - 36.dp.toPx()) * cos(mRad)).toFloat(),
                                        cy + ((r - 36.dp.toPx()) * sin(mRad)).toFloat()
                                    )
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            listOf(Color(0xFFDCEBFF).copy(alpha = 0.55f), Color.Transparent),
                                            center = moonMarker,
                                            radius = 14.dp.toPx()
                                        ),
                                        radius = 14.dp.toPx(),
                                        center = moonMarker
                                    )
                                    drawCircle(
                                        color = Color(0xFFEAF3FF),
                                        radius = 5.4.dp.toPx(),
                                        center = moonMarker
                                    )
                                    drawCircle(
                                        color = Color(0xFF0A2438),
                                        radius = 4.2.dp.toPx(),
                                        center = Offset(moonMarker.x + 2.2.dp.toPx(), moonMarker.y - 1.dp.toPx())
                                    )
                                }
                            }
                        }

                        // Fixed top phone alignment notch
                        drawLine(
                            color = if (isAligned) Color(0xFF4ADE80) else GoldBright,
                            start = Offset(cx, 2.dp.toPx()),
                            end = Offset(cx, 16.dp.toPx()),
                            strokeWidth = 3.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = if (isAligned) Color(0xFF4ADE80) else GoldBright,
                            radius = 6.5.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                }

                if (qiblaCelestialEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("qibla_celestial_legend"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sunStatus = if (liveSunAzPos.isAboveHorizon) "${liveSunAzPos.azimuthDeg.roundToInt()}°" else L10n.pick(lang, "تحت الأفق", "Below")
                        val moonStatus = if (liveMoonAzPos.isAboveHorizon) "${liveMoonAzPos.azimuthDeg.roundToInt()}°" else L10n.pick(lang, "تحت الأفق", "Below")
                        Text(
                            text = L10n.pick(lang, "☀ الشمس: $sunStatus   •   ☾ القمر: $moonStatus", "☀ Sun: $sunStatus   •   ☾ Moon: $moonStatus"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Real Accelerometer Bubble Spirit Level for compass precision
                val isDeviceFlat = abs(levelRollX) < 0.14f && abs(levelPitchY) < 0.14f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f))
                        .border(
                            1.dp,
                            if (isDeviceFlat) SemanticSuccess.copy(alpha = 0.65f) else GoldPrimary.copy(alpha = 0.28f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("qibla_spirit_level"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isDeviceFlat) {
                            L10n.pick(lang, "ميزان الاستواء: مستوٍ ✓ (أعلى دقة)", "Spirit Level: Flat ✓ (Best accuracy)")
                        } else {
                            L10n.pick(lang, "ميزان الاستواء: ضع الهاتف مستوياً", "Spirit Level: Hold phone flat")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDeviceFlat) SemanticSuccess else noorColors.goldAccent
                    )
                    Canvas(modifier = Modifier.size(34.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f - 2.dp.toPx()
                        drawCircle(
                            color = if (isDeviceFlat) SemanticSuccess.copy(alpha = 0.22f) else GoldPrimary.copy(alpha = 0.14f),
                            radius = maxR,
                            center = c
                        )
                        drawCircle(
                            color = if (isDeviceFlat) SemanticSuccess else GoldPrimary.copy(alpha = 0.6f),
                            radius = maxR,
                            center = c,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        val bx = c.x + (levelRollX * (maxR - 5.dp.toPx())).coerceIn(-(maxR - 5.dp.toPx()), maxR - 5.dp.toPx())
                        val by = c.y + (-levelPitchY * (maxR - 5.dp.toPx())).coerceIn(-(maxR - 5.dp.toPx()), maxR - 5.dp.toPx())
                        drawCircle(
                            color = if (isDeviceFlat) SemanticSuccess else GoldBright,
                            radius = 4.8.dp.toPx(),
                            center = Offset(bx, by)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = L10n.pick(
                        lang,
                        "الأخضر: النبوي · الأزرق: الأقصى · الذهبي: الكعبة. أبقِ الهاتف بعيداً عن المعادن.",
                        "Green: Nabawi · Blue: Al-Aqsa · Gold: Kaaba. Keep phone away from magnets."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Calibration Guidance Card
        item {
            LiquidGlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = { showCalibrationDialog = true }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, null, tint = noorColors.goldAccent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = L10n.pick(lang, "إرشادات معايرة البوصلة", "Compass Calibration Guide"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val accuracyText = when (accuracyLevel) {
                            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> L10n.pick(lang, "دقة المستشعر: عالية", "Sensor Accuracy: High")
                            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> L10n.pick(lang, "دقة المستشعر: متوسطة", "Sensor Accuracy: Medium")
                            else -> L10n.pick(lang, "دقة المستشعر: تحتاج معايرة", "Sensor Accuracy: Calibration Recommended")
                        }
                        Text(
                            text = accuracyText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Blind Qibla Sonar & Magnetic Radar Shortcut Card
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("qibla_open_blind_sonar_card"),
                strong = true,
                goldBorder = true,
                onClick = onOpenBlindQiblaSonar
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Radar, null, tint = noorColors.emeraldAccent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, "مُوجِّه القبلة الأعمى (سونار)", "Blind Qibla Sonar"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L10n.pick(lang, "نبضات صوتية واهتزازية وكشف التشويش المغناطيسي", "Acoustic pulses, haptics & magnetic interference"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = L10n.pick(lang, "تشغيل", "Open"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.emeraldAccent
                    )
                }
            }
        }

        // Nearby Mosque Finder Shortcut Card
        item {
            LiquidGlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                goldBorder = true,
                onClick = onOpenMosques
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Mosque, null, tint = noorColors.goldAccent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, "المساجد القريبة والخريطة", "Nearby Mosques & Map"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L10n.pick(lang, "اكتشف أقرب المساجد والاتجاهات الفورية حولك", "Find closest mosques with live bearing & directions"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = L10n.pick(lang, "فتح الخريطة", "Open Map"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                }
            }
        }
    }
    }

    if (showCalibrationDialog) {
        AlertDialog(
            onDismissRequest = { showCalibrationDialog = false },
            title = { Text(L10n.pick(lang, "معايرة البوصلة", "Calibrate Compass")) },
            text = {
                Text(
                    L10n.pick(
                        lang,
                        "لتحسين دقة البوصلة، حرّك هاتفك في الهواء على شكل الرقم (8) باللغة الإنجليزية ثلاث مرات مع تدوير المعصم ببطء، وتأكد من الابتعاد عن الأجهزة الكهربائية والمغناطيس.",
                        "To calibrate the magnetometer, gently wave your phone in a figure-8 motion three times while tilting the device, away from magnets or electronics."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { showCalibrationDialog = false }) {
                    Text(L10n.pick(lang, "حسناً", "Got it"))
                }
            }
        )
    }
}
