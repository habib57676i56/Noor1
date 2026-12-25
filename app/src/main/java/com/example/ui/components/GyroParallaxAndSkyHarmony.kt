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
 * Persisted toggle + live sun-cycle state for full-app ambient Sky Harmony tinting
 * and all toggleable living-sky enhancements.
 * Every visual enhancement defaults to enabled (ON) and can be toggled off instantly in Settings.
 */
object NoorSkyHarmonyStore {
    private const val PREFS_NAME = "noor_sky_harmony_prefs"
    private const val KEY_ENABLED = "sky_harmony_enabled"
    private const val KEY_CARD_ENABLED = "sky_harmony_card_enabled"
    private const val KEY_MOON_ENABLED = "sky_harmony_moon_enabled"
    private const val KEY_TIME_SCRUBBER = "sky_time_scrubber_enabled"
    private const val KEY_WEATHER_GLASS_FX = "sky_weather_glass_fx_enabled"
    private const val KEY_ISLAMIC_OCCASION_FX = "sky_islamic_occasion_fx_enabled"
    private const val KEY_HORIZON_QIBLA = "sky_horizon_qibla_enabled"
    private const val KEY_ADHAN_PULSE = "sky_adhan_pulse_enabled"
    private const val KEY_WEATHER_DUA_CARD = "sky_weather_dua_card_enabled"
    private const val KEY_AMBIENT_SOUND = "sky_ambient_sound_enabled"
    private const val KEY_AMBIENT_VOLUME = "sky_ambient_sound_volume"
    private const val KEY_QIBLA_CELESTIAL = "sky_qibla_celestial_enabled"
    private const val KEY_BEDSIDE_MODE = "sky_bedside_mode_enabled"

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _cardGradientEnabled = MutableStateFlow(true)
    val cardGradientEnabled: StateFlow<Boolean> = _cardGradientEnabled.asStateFlow()

    private val _moonEnabled = MutableStateFlow(true)
    val moonEnabled: StateFlow<Boolean> = _moonEnabled.asStateFlow()

    private val _timeScrubberEnabled = MutableStateFlow(true)
    val timeScrubberEnabled: StateFlow<Boolean> = _timeScrubberEnabled.asStateFlow()

    private val _weatherGlassFxEnabled = MutableStateFlow(true)
    val weatherGlassFxEnabled: StateFlow<Boolean> = _weatherGlassFxEnabled.asStateFlow()

    private val _islamicOccasionFxEnabled = MutableStateFlow(true)
    val islamicOccasionFxEnabled: StateFlow<Boolean> = _islamicOccasionFxEnabled.asStateFlow()

    private val _horizonQiblaEnabled = MutableStateFlow(true)
    val horizonQiblaEnabled: StateFlow<Boolean> = _horizonQiblaEnabled.asStateFlow()

    private val _adhanPulseEnabled = MutableStateFlow(true)
    val adhanPulseEnabled: StateFlow<Boolean> = _adhanPulseEnabled.asStateFlow()

    private val _weatherDuaCardEnabled = MutableStateFlow(true)
    val weatherDuaCardEnabled: StateFlow<Boolean> = _weatherDuaCardEnabled.asStateFlow()

    // Starts off silently so it never plays unexpectedly in a mosque or quiet room; 1-tap ON anytime.
    private val _ambientSoundEnabled = MutableStateFlow(false)
    val ambientSoundEnabled: StateFlow<Boolean> = _ambientSoundEnabled.asStateFlow()

    private val _ambientSoundVolume = MutableStateFlow(0.28f)
    val ambientSoundVolume: StateFlow<Float> = _ambientSoundVolume.asStateFlow()

    private val _qiblaCelestialEnabled = MutableStateFlow(true)
    val qiblaCelestialEnabled: StateFlow<Boolean> = _qiblaCelestialEnabled.asStateFlow()

    private val _bedsideModeEnabled = MutableStateFlow(true)
    val bedsideModeEnabled: StateFlow<Boolean> = _bedsideModeEnabled.asStateFlow()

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
            _timeScrubberEnabled.value = sp.getBoolean(KEY_TIME_SCRUBBER, true)
            _weatherGlassFxEnabled.value = sp.getBoolean(KEY_WEATHER_GLASS_FX, true)
            _islamicOccasionFxEnabled.value = sp.getBoolean(KEY_ISLAMIC_OCCASION_FX, true)
            _horizonQiblaEnabled.value = sp.getBoolean(KEY_HORIZON_QIBLA, true)
            _adhanPulseEnabled.value = sp.getBoolean(KEY_ADHAN_PULSE, true)
            _weatherDuaCardEnabled.value = sp.getBoolean(KEY_WEATHER_DUA_CARD, true)
            _ambientSoundEnabled.value = sp.getBoolean(KEY_AMBIENT_SOUND, false)
            _ambientSoundVolume.value = sp.getFloat(KEY_AMBIENT_VOLUME, 0.28f).coerceIn(0.05f, 1.0f)
            _qiblaCelestialEnabled.value = sp.getBoolean(KEY_QIBLA_CELESTIAL, true)
            _bedsideModeEnabled.value = sp.getBoolean(KEY_BEDSIDE_MODE, true)
        }
    }

    private fun saveBool(context: Context, key: String, flow: MutableStateFlow<Boolean>, value: Boolean) {
        loaded = true
        flow.value = value
        runCatching {
            NoorEncryptedPrefs.open(context, PREFS_NAME).putBoolean(key, value)
        }
    }

    fun setEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_ENABLED, _enabled, isEnabled)

    fun setCardGradientEnabled(context: Context, isEnabled: Boolean) {
        saveBool(context, KEY_CARD_ENABLED, _cardGradientEnabled, isEnabled)
        runCatching {
            com.example.widgets.PrayerTimesWidgetProvider.requestUpdate(context)
            com.example.widgets.PrayerTimesCompactWidgetProvider.requestUpdate(context)
            com.example.widgets.AdhkarWirdWidgetProvider.requestUpdate(context)
            com.example.widgets.DailyNoorWidgetProvider.requestUpdate(context)
        }
    }

    fun setMoonEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_MOON_ENABLED, _moonEnabled, isEnabled)

    fun setTimeScrubberEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_TIME_SCRUBBER, _timeScrubberEnabled, isEnabled)

    fun setWeatherGlassFxEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_WEATHER_GLASS_FX, _weatherGlassFxEnabled, isEnabled)

    fun setIslamicOccasionFxEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_ISLAMIC_OCCASION_FX, _islamicOccasionFxEnabled, isEnabled)

    fun setHorizonQiblaEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_HORIZON_QIBLA, _horizonQiblaEnabled, isEnabled)

    fun setAdhanPulseEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_ADHAN_PULSE, _adhanPulseEnabled, isEnabled)

    fun setWeatherDuaCardEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_WEATHER_DUA_CARD, _weatherDuaCardEnabled, isEnabled)

    fun setAmbientSoundEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_AMBIENT_SOUND, _ambientSoundEnabled, isEnabled)

    fun setAmbientSoundVolume(context: Context, volume: Float) {
        loaded = true
        val clamped = volume.coerceIn(0.05f, 1.0f)
        _ambientSoundVolume.value = clamped
        runCatching {
            NoorEncryptedPrefs.open(context, PREFS_NAME).putFloat(KEY_AMBIENT_VOLUME, clamped)
        }
    }

    fun setQiblaCelestialEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_QIBLA_CELESTIAL, _qiblaCelestialEnabled, isEnabled)

    fun setBedsideModeEnabled(context: Context, isEnabled: Boolean) =
        saveBool(context, KEY_BEDSIDE_MODE, _bedsideModeEnabled, isEnabled)

    fun setAllEnhancements(context: Context, isEnabled: Boolean) {
        setEnabled(context, isEnabled)
        setCardGradientEnabled(context, isEnabled)
        setMoonEnabled(context, isEnabled)
        setTimeScrubberEnabled(context, isEnabled)
        setWeatherGlassFxEnabled(context, isEnabled)
        setIslamicOccasionFxEnabled(context, isEnabled)
        setHorizonQiblaEnabled(context, isEnabled)
        setAdhanPulseEnabled(context, isEnabled)
        setWeatherDuaCardEnabled(context, isEnabled)
        setQiblaCelestialEnabled(context, isEnabled)
        setBedsideModeEnabled(context, isEnabled)
        if (!isEnabled) {
            setAmbientSoundEnabled(context, false)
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
 * while gently tinting the top atmosphere edge according to the active sky phase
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
    if (!enabled) return

    val targetTop = if (isDark) {
        when (phase) {
            NoorSkyPhase.MORNING -> Color(0xFF0E7C5D).copy(alpha = 0.10f)
            NoorSkyPhase.GOLDEN_HOUR -> Color(0xFFD4A23A).copy(alpha = 0.28f)
            NoorSkyPhase.DAWN -> Color(0xFFC98A42).copy(alpha = 0.25f)
            NoorSkyPhase.NIGHT -> Color(0xFF0E2954).copy(alpha = 0.42f)
        }
    } else {
        when (phase) {
            NoorSkyPhase.MORNING -> Color(0xFF0284C7).copy(alpha = 0.05f)
            NoorSkyPhase.GOLDEN_HOUR -> Color(0xFFD97706).copy(alpha = 0.09f)
            NoorSkyPhase.DAWN -> Color(0xFFDB2777).copy(alpha = 0.06f)
            NoorSkyPhase.NIGHT -> Color(0xFF1E3A8A).copy(alpha = 0.08f)
        }
    }
    val targetMid = if (isDark) {
        when (phase) {
            NoorSkyPhase.MORNING -> Color.Transparent
            NoorSkyPhase.GOLDEN_HOUR -> Color(0xFF9C7824).copy(alpha = 0.08f)
            NoorSkyPhase.DAWN -> Color(0xFF6B4C26).copy(alpha = 0.06f)
            NoorSkyPhase.NIGHT -> Color(0xFF0B2242).copy(alpha = 0.14f)
        }
    } else {
        when (phase) {
            NoorSkyPhase.MORNING -> Color.Transparent
            NoorSkyPhase.GOLDEN_HOUR -> Color(0xFFF59E0B).copy(alpha = 0.03f)
            NoorSkyPhase.DAWN -> Color(0xFFFB7185).copy(alpha = 0.02f)
            NoorSkyPhase.NIGHT -> Color(0xFF3B82F6).copy(alpha = 0.03f)
        }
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
