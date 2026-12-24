package com.example.data.weather

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.AppLanguage
import com.example.security.NoorEncryptedPrefs
import com.example.ui.i18n.L10n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

enum class WeatherSkyCondition(val key: String) {
    CLEAR("clear"),
    PARTLY_CLOUDY("partly_cloudy"),
    CLOUDY("cloudy"),
    FOG("fog"),
    DRIZZLE("drizzle"),
    RAIN("rain"),
    STORM("storm"),
    SNOW("snow");

    fun label(lang: AppLanguage): String = when (this) {
        CLEAR -> L10n.pick(lang, "صافٍ", "Clear", "Musaffo", "Ясно")
        PARTLY_CLOUDY -> L10n.pick(lang, "غائم جزئياً", "Partly Cloudy", "Qisman bulutli", "Малооблачно")
        CLOUDY -> L10n.pick(lang, "غائم", "Cloudy", "Bulutli", "Облачно")
        FOG -> L10n.pick(lang, "ضبابي", "Foggy", "Tumanli", "Туман")
        DRIZZLE -> L10n.pick(lang, "رذاذ خفيف", "Light Drizzle", "Yengil yomg'ir", "Морось")
        RAIN -> L10n.pick(lang, "ممطر", "Rainy", "Yomg'irli", "Дождь")
        STORM -> L10n.pick(lang, "عاصفة رعدية", "Thunderstorm", "Momaqaldiroq", "Гроза")
        SNOW -> L10n.pick(lang, "مثلج", "Snowy", "Qorli", "Снег")
    }

    fun icon(): ImageVector = when (this) {
        CLEAR -> Icons.Rounded.WbSunny
        PARTLY_CLOUDY -> Icons.Rounded.CloudQueue
        CLOUDY -> Icons.Rounded.Cloud
        FOG -> Icons.Rounded.Dehaze
        DRIZZLE -> Icons.Rounded.Grain
        RAIN -> Icons.Rounded.WaterDrop
        STORM -> Icons.Rounded.Thunderstorm
        SNOW -> Icons.Rounded.AcUnit
    }

    companion object {
        fun fromKey(key: String?): WeatherSkyCondition =
            entries.firstOrNull { it.key == key } ?: CLEAR

        /** Maps standard WMO weather interpretation codes returned by Open-Meteo. */
        fun fromWmoCode(code: Int): WeatherSkyCondition = when (code) {
            0, 1 -> CLEAR
            2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55, 56, 57 -> DRIZZLE
            61, 63, 65, 66, 67, 80, 81, 82 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> STORM
            else -> CLEAR
        }
    }
}

@Immutable
data class LiveWeatherSnapshot(
    val condition: WeatherSkyCondition = WeatherSkyCondition.CLEAR,
    val temperatureC: Double? = null,
    val cloudCoverPercent: Int = 0,
    val locationKey: String = "",
    val fetchedAtMillis: Long = 0L,
    val isLiveLoaded: Boolean = false
) {
    fun shortLabel(lang: AppLanguage): String {
        val tempText = temperatureC?.roundToInt()?.let { "$it°" }.orEmpty()
        return if (tempText.isNotEmpty()) "$tempText · ${condition.label(lang)}" else condition.label(lang)
    }
}

/**
 * Real-time live weather fetcher backed by Open-Meteo (free HTTPS, zero API key required).
 * Caches responses per rounded coordinate bucket for 25 minutes and degrades gracefully
 * to clear sky if offline so the app never crashes, hangs, or displays fake temperatures.
 */
object LiveWeatherRepository {
    private const val PREFS_NAME = "noor_live_weather_prefs"
    private const val KEY_CONDITION = "weather_condition"
    private const val KEY_TEMP_C = "weather_temp_c"
    private const val KEY_HAS_TEMP = "weather_has_temp"
    private const val KEY_CLOUD = "weather_cloud_pct"
    private const val KEY_LOC_KEY = "weather_loc_key"
    private const val KEY_FETCHED_AT = "weather_fetched_at"
    private const val CACHE_TTL_MS = 25L * 60_000L

    private val _state = MutableStateFlow(LiveWeatherSnapshot())
    val state: StateFlow<LiveWeatherSnapshot> = _state.asStateFlow()

    @Volatile
    private var loadedFromPrefs = false

    @Volatile
    private var inFlight = false

    fun ensureLoaded(context: Context) {
        if (loadedFromPrefs) return
        loadedFromPrefs = true
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            val fetchedAt = sp.getLong(KEY_FETCHED_AT, 0L)
            if (fetchedAt > 0L) {
                val hasTemp = sp.getBoolean(KEY_HAS_TEMP, false)
                _state.value = LiveWeatherSnapshot(
                    condition = WeatherSkyCondition.fromKey(sp.getString(KEY_CONDITION, "clear")),
                    temperatureC = if (hasTemp) sp.getFloat(KEY_TEMP_C, 0f).toDouble() else null,
                    cloudCoverPercent = sp.getInt(KEY_CLOUD, 0),
                    locationKey = sp.getString(KEY_LOC_KEY, "") ?: "",
                    fetchedAtMillis = fetchedAt,
                    isLiveLoaded = true
                )
            }
        }
    }

    fun getCachedSnapshot(context: Context): LiveWeatherSnapshot {
        ensureLoaded(context)
        return _state.value
    }

    suspend fun refreshIfNeeded(
        context: Context,
        latitude: Double,
        longitude: Double,
        force: Boolean = false
    ) {
        if (latitude.isNaN() || longitude.isNaN()) return
        if (latitude == 0.0 && longitude == 0.0) return

        ensureLoaded(context)
        val locKey = String.format(Locale.US, "%.1f,%.1f", latitude, longitude)
        val current = _state.value
        val now = System.currentTimeMillis()
        val isFresh = current.isLiveLoaded &&
            current.locationKey == locKey &&
            (now - current.fetchedAtMillis) in 0L..CACHE_TTL_MS

        if (!force && (isFresh || inFlight)) return
        inFlight = true

        try {
            val fetched = withContext(Dispatchers.IO) {
                fetchFromOpenMeteo(latitude, longitude, locKey)
            }
            if (fetched != null) {
                _state.value = fetched
                persist(context, fetched)
                runCatching {
                    com.example.widgets.PrayerTimesWidgetProvider.requestUpdate(context)
                    com.example.widgets.PrayerTimesCompactWidgetProvider.requestUpdate(context)
                }
            }
        } finally {
            inFlight = false
        }
    }

    private fun fetchFromOpenMeteo(
        latitude: Double,
        longitude: Double,
        locKey: String
    ): LiveWeatherSnapshot? {
        return runCatching {
            val latStr = String.format(Locale.US, "%.4f", latitude)
            val lonStr = String.format(Locale.US, "%.4f", longitude)
            val endpoint =
                "https://api.open-meteo.com/v1/forecast?latitude=$latStr&longitude=$lonStr" +
                    "&current=weather_code,cloud_cover,temperature_2m&timezone=auto"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 6_000
                useCaches = false
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(body)
                val current = root.optJSONObject("current") ?: return null
                val wmo = current.optInt("weather_code", 0)
                val clouds = current.optInt("cloud_cover", 0).coerceIn(0, 100)
                val temp = if (current.has("temperature_2m") && !current.isNull("temperature_2m")) {
                    current.optDouble("temperature_2m")
                } else {
                    null
                }
                LiveWeatherSnapshot(
                    condition = WeatherSkyCondition.fromWmoCode(wmo),
                    temperatureC = temp,
                    cloudCoverPercent = clouds,
                    locationKey = locKey,
                    fetchedAtMillis = System.currentTimeMillis(),
                    isLiveLoaded = true
                )
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun persist(context: Context, snapshot: LiveWeatherSnapshot) {
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            sp.putString(KEY_CONDITION, snapshot.condition.key)
            sp.putBoolean(KEY_HAS_TEMP, snapshot.temperatureC != null)
            if (snapshot.temperatureC != null) {
                sp.putFloat(KEY_TEMP_C, snapshot.temperatureC.toFloat())
            }
            sp.putInt(KEY_CLOUD, snapshot.cloudCoverPercent)
            sp.putString(KEY_LOC_KEY, snapshot.locationKey)
            sp.putLong(KEY_FETCHED_AT, snapshot.fetchedAtMillis)
        }
    }
}
