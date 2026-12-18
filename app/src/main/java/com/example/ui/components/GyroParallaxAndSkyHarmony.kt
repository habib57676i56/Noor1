package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.domain.model.DailyPrayerSchedule
import com.example.security.NoorEncryptedPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class GyroTilt(
    val x: Float = 0f, // -1f (left) .. +1f (right)
    val y: Float = 0f  // -1f (up) .. +1f (down)
)

/**
 * Lifecycle-safe device tilt reader for live 3D parallax depth on Hero & Qibla glass surfaces.
 * Automatically unregisters sensors when [enabled] is false or the composable leaves screen.
 */
@Composable
fun rememberGyroParallaxState(enabled: Boolean): GyroTilt {
    val context = LocalContext.current
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context, enabled) {
        if (!enabled) {
            tiltX = 0f
            tiltY = 0f
            return@DisposableEffect onDispose { }
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose { }
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose { }

        var refSet = false
        var refX = 0f
        var refY = 0f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = (event.values.getOrNull(0) ?: 0f) / 9.81f
                val rawY = (event.values.getOrNull(1) ?: 0f) / 9.81f
                if (!refSet) {
                    refX = rawX
                    refY = rawY
                    refSet = true
                }
                val dx = (-(rawX - refX) * 2.1f).coerceIn(-1f, 1f)
                val dy = ((rawY - refY) * 2.1f).coerceIn(-1f, 1f)
                // Gentle low-pass smoothing for silky non-jittery glass depth
                tiltX += (dx - tiltX) * 0.14f
                tiltY += (dy - tiltY) * 0.14f
                // Very slow drift recentering so holding at a new angle stays balanced
                refX += (rawX - refX) * 0.008f
                refY += (rawY - refY) * 0.008f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        runCatching {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            runCatching { sm.unregisterListener(listener) }
        }
    }

    return GyroTilt(x = tiltX, y = tiltY)
}

enum class NoorSkyPhase {
    DAWN,
    MORNING,
    GOLDEN_HOUR,
    NIGHT
}

/**
 * Persisted toggle + live sun-cycle state for full-app ambient Sky Harmony tinting.
 * Defaults to enabled (ON) and can be toggled off instantly in Settings.
 */
object NoorSkyHarmonyStore {
    private const val PREFS_NAME = "noor_sky_harmony_prefs"
    private const val KEY_ENABLED = "sky_harmony_enabled"

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _phase = MutableStateFlow(NoorSkyPhase.NIGHT)
    val phase: StateFlow<NoorSkyPhase> = _phase.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            _enabled.value = sp.getBoolean(KEY_ENABLED, true)
        }
    }

    fun setEnabled(context: Context, isEnabled: Boolean) {
        loaded = true
        _enabled.value = isEnabled
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            sp.putBoolean(KEY_ENABLED, isEnabled)
        }
    }

    fun updatePhaseFromSchedule(schedule: DailyPrayerSchedule, nowMillis: Long = System.currentTimeMillis()) {
        val nextPhase = computeSkyPhase(schedule, nowMillis)
        if (_phase.value != nextPhase) {
            _phase.value = nextPhase
        }
    }

    fun computeSkyPhase(schedule: DailyPrayerSchedule, nowMillis: Long): NoorSkyPhase {
        val sunriseBuffer = schedule.sunriseMillis + 30L * 60_000L
        val goldenStart = schedule.asrMillis
        val nightStart = schedule.maghribMillis + 40L * 60_000L
        return when {
            nowMillis in schedule.fajrMillis until sunriseBuffer -> NoorSkyPhase.DAWN
            nowMillis in sunriseBuffer until goldenStart -> NoorSkyPhase.MORNING
            nowMillis in goldenStart until nightStart -> NoorSkyPhase.GOLDEN_HOUR
            else -> NoorSkyPhase.NIGHT
        }
    }
}

/**
 * Subtle ambient solar-cycle atmospheric veil rendered softly over the app backdrop.
 * Zero touch interception, zero legibility loss, smooth 1.4s transitions between phases.
 */
@Composable
fun SkyHarmonyAtmosphereOverlay(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    NoorSkyHarmonyStore.ensureLoaded(context)
    val enabled by NoorSkyHarmonyStore.enabled.collectAsState()
    val phase by NoorSkyHarmonyStore.phase.collectAsState()

    if (!enabled) return

    val targetTop = when (phase) {
        NoorSkyPhase.DAWN -> Color(0xFF1E3A5F).copy(alpha = 0.24f)
        NoorSkyPhase.MORNING -> Color(0xFF0E6B50).copy(alpha = 0.14f)
        NoorSkyPhase.GOLDEN_HOUR -> Color(0xFF9A5B13).copy(alpha = 0.22f)
        NoorSkyPhase.NIGHT -> Color(0xFF0A192F).copy(alpha = 0.20f)
    }
    val targetGlow = when (phase) {
        NoorSkyPhase.DAWN -> Color(0xFFE0A4B4).copy(alpha = 0.10f)
        NoorSkyPhase.MORNING -> Color(0xFF4ADE80).copy(alpha = 0.08f)
        NoorSkyPhase.GOLDEN_HOUR -> Color(0xFFF59E0B).copy(alpha = 0.14f)
        NoorSkyPhase.NIGHT -> Color(0xFF38BDF8).copy(alpha = 0.06f)
    }

    val topColor by animateColorAsState(targetTop, tween(1400), label = "sky_harmony_top")
    val glowColor by animateColorAsState(targetGlow, tween(1400), label = "sky_harmony_glow")

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topColor, glowColor, Color.Transparent)
                )
            )
    )
}
