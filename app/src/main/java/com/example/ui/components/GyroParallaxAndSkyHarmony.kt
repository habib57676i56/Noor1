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
    private const val KEY_CARD_ENABLED = "sky_harmony_card_enabled"
    private const val KEY_MOON_ENABLED = "sky_harmony_moon_enabled"

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _cardGradientEnabled = MutableStateFlow(true)
    val cardGradientEnabled: StateFlow<Boolean> = _cardGradientEnabled.asStateFlow()

    private val _moonEnabled = MutableStateFlow(true)
    val moonEnabled: StateFlow<Boolean> = _moonEnabled.asStateFlow()

    private val _phase = MutableStateFlow(NoorSkyPhase.NIGHT)
    val phase: StateFlow<NoorSkyPhase> = _phase.asStateFlow()

    // Transient 1-tap preview override for testing all 6 living prayer skies instantly (null = real live time)
    private val _previewPrayer = MutableStateFlow<com.example.domain.model.PrayerName?>(null)
    val previewPrayer: StateFlow<com.example.domain.model.PrayerName?> = _previewPrayer.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            _enabled.value = sp.getBoolean(KEY_ENABLED, true)
            _cardGradientEnabled.value = sp.getBoolean(KEY_CARD_ENABLED, true)
            _moonEnabled.value = sp.getBoolean(KEY_MOON_ENABLED, true)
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

    fun setCardGradientEnabled(context: Context, isEnabled: Boolean) {
        loaded = true
        _cardGradientEnabled.value = isEnabled
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            sp.putBoolean(KEY_CARD_ENABLED, isEnabled)
            com.example.widgets.PrayerTimesWidgetProvider.requestUpdate(context)
            com.example.widgets.PrayerTimesCompactWidgetProvider.requestUpdate(context)
            com.example.widgets.AdhkarWirdWidgetProvider.requestUpdate(context)
            com.example.widgets.DailyNoorWidgetProvider.requestUpdate(context)
        }
    }

    fun setMoonEnabled(context: Context, isEnabled: Boolean) {
        loaded = true
        _moonEnabled.value = isEnabled
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            sp.putBoolean(KEY_MOON_ENABLED, isEnabled)
        }
    }

    fun setPreviewPrayer(prayer: com.example.domain.model.PrayerName?) {
        _previewPrayer.value = prayer
        if (prayer != null) {
            updateFromNextPrayer(prayer)
        }
    }

    fun updateFromNextPrayer(nextPrayer: com.example.domain.model.PrayerName) {
        val nextPhase = when (nextPrayer) {
            com.example.domain.model.PrayerName.FAJR,
            com.example.domain.model.PrayerName.ISHA -> NoorSkyPhase.NIGHT
            com.example.domain.model.PrayerName.SUNRISE,
            com.example.domain.model.PrayerName.MAGHRIB -> NoorSkyPhase.DAWN
            com.example.domain.model.PrayerName.DHUHR -> NoorSkyPhase.MORNING
            com.example.domain.model.PrayerName.ASR -> NoorSkyPhase.GOLDEN_HOUR
        }
        if (_phase.value != nextPhase) {
            _phase.value = nextPhase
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
        val nightStart = schedule.maghribMillis
        return when {
            nowMillis in schedule.fajrMillis until sunriseBuffer -> NoorSkyPhase.NIGHT
            nowMillis in sunriseBuffer until goldenStart -> NoorSkyPhase.MORNING
            nowMillis in goldenStart until nightStart -> NoorSkyPhase.GOLDEN_HOUR
            else -> NoorSkyPhase.NIGHT
        }
    }
}

/**
 * Keeps deep Royal Emerald green as the pure base across the entire app,
 * while gently tinting ONLY the top edge according to the active prayer phase
 * and fading cleanly down to [Color.Transparent]:
 * - Dhuhr (MORNING): pure untouched Emerald green.
 * - Asr (GOLDEN_HOUR): Emerald base rising into a warm golden top glow.
 * - Sunrise / Maghrib (DAWN): Emerald base rising into a soft twilight gold-amber top glow.
 * - Fajr / Isha (NIGHT): Emerald base rising into a clean deep midnight-blue top glow.
 */
@Composable
fun SkyHarmonyAtmosphereOverlay(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    NoorSkyHarmonyStore.ensureLoaded(context)
    val enabled by NoorSkyHarmonyStore.enabled.collectAsState()
    val phase by NoorSkyHarmonyStore.phase.collectAsState()

    val isDark = com.example.ui.theme.LocalNoorColors.current.isDark
    if (!enabled || !isDark) return

    val targetTop = when (phase) {
        NoorSkyPhase.MORNING -> Color.Transparent                     // الظهر: زمردي أخضر صافي 100%
        NoorSkyPhase.GOLDEN_HOUR -> Color(0xFFD4A23A).copy(alpha = 0.28f) // العصر: يطلع لفوق ويصير ذهبي على أساس الزمرد
        NoorSkyPhase.DAWN -> Color(0xFFC98A42).copy(alpha = 0.24f)    // الشروق/المغرب: ذهبي غروب هادئ من الأعلى فقط
        NoorSkyPhase.NIGHT -> Color(0xFF0E2954).copy(alpha = 0.42f)   // الفجر/العشاء: أزرق غامق هادئ من الأعلى فقط
    }
    val targetMid = when (phase) {
        NoorSkyPhase.MORNING -> Color.Transparent
        NoorSkyPhase.GOLDEN_HOUR -> Color(0xFF9C7824).copy(alpha = 0.08f)
        NoorSkyPhase.DAWN -> Color(0xFF6B4C26).copy(alpha = 0.06f)
        NoorSkyPhase.NIGHT -> Color(0xFF0B2242).copy(alpha = 0.14f)
    }

    val topColor by animateColorAsState(targetTop, tween(1200), label = "sky_harmony_top")
    val midColor by animateColorAsState(targetMid, tween(1200), label = "sky_harmony_mid")

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to topColor,
                    0.34f to midColor,
                    0.62f to Color.Transparent,
                    1.0f to Color.Transparent
                )
            )
    )
}
