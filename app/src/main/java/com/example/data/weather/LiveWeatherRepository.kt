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
import org.json.JSONArray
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

        /**
         * Fuses live WMO code with actual measured cloud cover, rain, showers, precipitation, and snowfall
         * so the prayer card sky accurately matches what the user sees outside right now.
         */
        fun resolveLiveCondition(
            wmoCode: Int,
            cloudCoverPercent: Int,
            precipitationMm: Double,
            rainMm: Double,
            showersMm: Double,
            snowfallCm: Double,
            visualCloudCoverPercent: Int = cloudCoverPercent
        ): WeatherSkyCondition = when {
            wmoCode in listOf(95, 96, 99) -> STORM
            snowfallCm > 0.0 || wmoCode in listOf(71, 73, 75, 77, 85, 86) -> SNOW
            rainMm >= 0.4 || showersMm >= 0.4 || precipitationMm >= 0.6 ||
                wmoCode in listOf(61, 63, 65, 66, 67, 80, 81, 82) -> RAIN
            rainMm > 0.05 || showersMm > 0.05 || precipitationMm > 0.1 ||
                wmoCode in listOf(51, 53, 55, 56, 57) -> DRIZZLE
            wmoCode == 45 || wmoCode == 48 -> FOG
            wmoCode == 3 -> CLOUDY
            wmoCode == 2 -> if (visualCloudCoverPercent >= 88) CLOUDY else PARTLY_CLOUDY
            // Trust WMO 0/1 (Clear / Mainly Clear) unless dense low/mid cloud cover is genuinely present.
            // Raw total cloud_cover includes invisible thin high-altitude cirrus that makes clear skies look falsely cloudy.
            wmoCode == 0 || wmoCode == 1 -> when {
                visualCloudCoverPercent >= 86 -> CLOUDY
                visualCloudCoverPercent >= 56 -> PARTLY_CLOUDY
                else -> CLEAR
            }
            visualCloudCoverPercent >= 85 -> CLOUDY
            visualCloudCoverPercent >= 42 -> PARTLY_CLOUDY
            else -> fromWmoCode(wmoCode)
        }

        /** Computes visually opaque cloud cover from Open-Meteo layer breakdown (low/mid heavy, high cirrus light). */
        fun computeVisualCloudCover(
            totalCloudCover: Int,
            lowCloudCover: Int?,
            midCloudCover: Int?,
            highCloudCover: Int?
        ): Int {
            if (lowCloudCover == null && midCloudCover == null && highCloudCover == null) {
                return totalCloudCover.coerceIn(0, 100)
            }
            val low = (lowCloudCover ?: 0).coerceIn(0, 100)
            val mid = (midCloudCover ?: 0).coerceIn(0, 100)
            val high = (highCloudCover ?: 0).coerceIn(0, 100)
            val weighted = (low * 0.95 + mid * 0.78 + high * 0.14).roundToInt()
            return maxOf(low, (mid * 0.90).roundToInt(), weighted).coerceIn(0, 100)
        }
    }
}

@Immutable
data class HourlyWeatherSlot(
    val hourLabel: String,
    val temperatureC: Double,
    val condition: WeatherSkyCondition
)

@Immutable
data class LiveWeatherSnapshot(
    val condition: WeatherSkyCondition = WeatherSkyCondition.CLEAR,
    val temperatureC: Double? = null,
    val apparentTemperatureC: Double? = null,
    val humidityPercent: Int? = null,
    val windSpeedKmh: Double? = null,
    val cloudCoverPercent: Int = 0,
    val visualCloudCoverPercent: Int = 0,
    val precipitationMm: Double = 0.0,
    val snowfallCm: Double = 0.0,
    val hourlyForecast: List<HourlyWeatherSlot> = emptyList(),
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
    private const val KEY_APPARENT_C = "weather_apparent_c"
    private const val KEY_HAS_APPARENT = "weather_has_apparent"
    private const val KEY_HUMIDITY = "weather_humidity"
    private const val KEY_HAS_HUMIDITY = "weather_has_humidity"
    private const val KEY_WIND_KMH = "weather_wind_kmh"
    private const val KEY_HAS_WIND = "weather_has_wind"
    private const val KEY_CLOUD = "weather_cloud_pct"
    private const val KEY_VISUAL_CLOUD = "weather_visual_cloud_pct"
    private const val KEY_PRECIP_MM = "weather_precip_mm"
    private const val KEY_SNOW_CM = "weather_snow_cm"
    private const val KEY_HOURLY_JSON = "weather_hourly_json"
    private const val KEY_LOC_KEY = "weather_loc_key"
    private const val KEY_FETCHED_AT = "weather_fetched_at"
    private const val KEY_SCHEMA_VERSION = "weather_condition_schema"
    private const val CURRENT_SCHEMA_VERSION = 2
    private const val CACHE_TTL_MS = 5L * 60_000L

    private val _state = MutableStateFlow(LiveWeatherSnapshot())
    val state: StateFlow<LiveWeatherSnapshot> = _state.asStateFlow()

    @Volatile
    private var loadedFromPrefs = false

    @Volatile
    private var loadedSchemaVersion = 0

    @Volatile
    private var inFlightKey: String? = null

    fun formatLocationKey(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.2f,%.2f", latitude, longitude)

    fun ensureLoaded(context: Context) {
        if (loadedFromPrefs) return
        loadedFromPrefs = true
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            val fetchedAt = sp.getLong(KEY_FETCHED_AT, 0L)
            if (fetchedAt > 0L) {
                val hasTemp = sp.getBoolean(KEY_HAS_TEMP, false)
                val hasApparent = sp.getBoolean(KEY_HAS_APPARENT, false)
                val hasHumidity = sp.getBoolean(KEY_HAS_HUMIDITY, false)
                val hasWind = sp.getBoolean(KEY_HAS_WIND, false)
                val hourly = decodeHourly(sp.getString(KEY_HOURLY_JSON, null))
                val totalCloud = sp.getInt(KEY_CLOUD, 0)
                val visualCloud = sp.getInt(KEY_VISUAL_CLOUD, totalCloud)
                loadedSchemaVersion = sp.getInt(KEY_SCHEMA_VERSION, 0)
                _state.value = LiveWeatherSnapshot(
                    condition = WeatherSkyCondition.fromKey(sp.getString(KEY_CONDITION, "clear")),
                    temperatureC = if (hasTemp) sp.getFloat(KEY_TEMP_C, 0f).toDouble() else null,
                    apparentTemperatureC = if (hasApparent) sp.getFloat(KEY_APPARENT_C, 0f).toDouble() else null,
                    humidityPercent = if (hasHumidity) sp.getInt(KEY_HUMIDITY, 0) else null,
                    windSpeedKmh = if (hasWind) sp.getFloat(KEY_WIND_KMH, 0f).toDouble() else null,
                    cloudCoverPercent = totalCloud,
                    visualCloudCoverPercent = visualCloud,
                    precipitationMm = sp.getFloat(KEY_PRECIP_MM, 0f).toDouble().coerceAtLeast(0.0),
                    snowfallCm = sp.getFloat(KEY_SNOW_CM, 0f).toDouble().coerceAtLeast(0.0),
                    hourlyForecast = hourly,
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
        if (!latitude.isFinite() || !longitude.isFinite()) return
        if (latitude == 0.0 && longitude == 0.0) return

        ensureLoaded(context)
        val locKey = formatLocationKey(latitude, longitude)
        val current = _state.value
        val now = System.currentTimeMillis()
        val isFresh = current.isLiveLoaded &&
            loadedSchemaVersion >= CURRENT_SCHEMA_VERSION &&
            current.locationKey == locKey &&
            current.apparentTemperatureC != null &&
            (now - current.fetchedAtMillis) in 0L..CACHE_TTL_MS

        if (!force && (isFresh || inFlightKey == locKey)) return
        inFlightKey = locKey

        try {
            val fetched = withContext(Dispatchers.IO) {
                fetchFromOpenMeteo(latitude, longitude, locKey)
            }
            if (fetched != null) {
                loadedSchemaVersion = CURRENT_SCHEMA_VERSION
                _state.value = fetched
                persist(context, fetched)
                runCatching {
                    com.example.widgets.PrayerTimesWidgetProvider.requestUpdate(context)
                    com.example.widgets.PrayerTimesCompactWidgetProvider.requestUpdate(context)
                }
            }
        } finally {
            if (inFlightKey == locKey) {
                inFlightKey = null
            }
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
                    "&current=weather_code,is_day,cloud_cover,cloud_cover_low,cloud_cover_mid,cloud_cover_high,precipitation,rain,showers,snowfall,temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m" +
                    "&hourly=temperature_2m,weather_code&forecast_hours=8&timezone=auto"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_500
                readTimeout = 6_500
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
                val lowClouds = current.optIntOrNull("cloud_cover_low")?.coerceIn(0, 100)
                val midClouds = current.optIntOrNull("cloud_cover_mid")?.coerceIn(0, 100)
                val highClouds = current.optIntOrNull("cloud_cover_high")?.coerceIn(0, 100)
                val visualClouds = WeatherSkyCondition.computeVisualCloudCover(
                    totalCloudCover = clouds,
                    lowCloudCover = lowClouds,
                    midCloudCover = midClouds,
                    highCloudCover = highClouds
                )
                val precip = (current.optDoubleOrNull("precipitation") ?: 0.0).coerceAtLeast(0.0)
                val rain = (current.optDoubleOrNull("rain") ?: 0.0).coerceAtLeast(0.0)
                val showers = (current.optDoubleOrNull("showers") ?: 0.0).coerceAtLeast(0.0)
                val snowfall = (current.optDoubleOrNull("snowfall") ?: 0.0).coerceAtLeast(0.0)
                val temp = current.optDoubleOrNull("temperature_2m")
                val apparent = current.optDoubleOrNull("apparent_temperature")
                val humidity = if (current.has("relative_humidity_2m") && !current.isNull("relative_humidity_2m")) {
                    current.optInt("relative_humidity_2m").coerceIn(0, 100)
                } else null
                val wind = current.optDoubleOrNull("wind_speed_10m")

                val resolvedCondition = WeatherSkyCondition.resolveLiveCondition(
                    wmoCode = wmo,
                    cloudCoverPercent = clouds,
                    precipitationMm = precip,
                    rainMm = rain,
                    showersMm = showers,
                    snowfallCm = snowfall,
                    visualCloudCoverPercent = visualClouds
                )

                val hourlyList = mutableListOf<HourlyWeatherSlot>()
                val hourlyObj = root.optJSONObject("hourly")
                if (hourlyObj != null) {
                    val times = hourlyObj.optJSONArray("time")
                    val temps = hourlyObj.optJSONArray("temperature_2m")
                    val codes = hourlyObj.optJSONArray("weather_code")
                    if (times != null && temps != null && codes != null) {
                        val count = minOf(times.length(), temps.length(), codes.length(), 6)
                        for (i in 0 until count) {
                            val rawTime = times.optString(i, "")
                            val hhmm = rawTime.substringAfter('T', rawTime).take(5)
                            val hTemp = temps.optDouble(i)
                            if (!hTemp.isNaN() && hhmm.isNotBlank()) {
                                hourlyList += HourlyWeatherSlot(
                                    hourLabel = hhmm,
                                    temperatureC = hTemp,
                                    condition = WeatherSkyCondition.fromWmoCode(codes.optInt(i, 0))
                                )
                            }
                        }
                    }
                }

                LiveWeatherSnapshot(
                    condition = resolvedCondition,
                    temperatureC = temp,
                    apparentTemperatureC = apparent,
                    humidityPercent = humidity,
                    windSpeedKmh = wind,
                    cloudCoverPercent = clouds,
                    visualCloudCoverPercent = visualClouds,
                    precipitationMm = maxOf(precip, rain + showers),
                    snowfallCm = snowfall,
                    hourlyForecast = hourlyList,
                    locationKey = locKey,
                    fetchedAtMillis = System.currentTimeMillis(),
                    isLiveLoaded = true
                )
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key)
        return if (v.isNaN()) null else v
    }

    private fun JSONObject.optIntOrNull(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return optInt(key)
    }

    private fun encodeHourly(list: List<HourlyWeatherSlot>): String {
        val arr = JSONArray()
        list.forEach { slot ->
            arr.put(
                JSONObject().apply {
                    put("h", slot.hourLabel)
                    put("t", slot.temperatureC)
                    put("c", slot.condition.key)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeHourly(raw: String?): List<HourlyWeatherSlot> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val h = obj.optString("h", "")
                    val t = obj.optDouble("t")
                    val c = WeatherSkyCondition.fromKey(obj.optString("c", "clear"))
                    if (h.isNotBlank() && !t.isNaN()) {
                        add(HourlyWeatherSlot(hourLabel = h, temperatureC = t, condition = c))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persist(context: Context, snapshot: LiveWeatherSnapshot) {
        runCatching {
            val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
            sp.putString(KEY_CONDITION, snapshot.condition.key)
            sp.putBoolean(KEY_HAS_TEMP, snapshot.temperatureC != null)
            if (snapshot.temperatureC != null) {
                sp.putFloat(KEY_TEMP_C, snapshot.temperatureC.toFloat())
            }
            sp.putBoolean(KEY_HAS_APPARENT, snapshot.apparentTemperatureC != null)
            if (snapshot.apparentTemperatureC != null) {
                sp.putFloat(KEY_APPARENT_C, snapshot.apparentTemperatureC.toFloat())
            }
            sp.putBoolean(KEY_HAS_HUMIDITY, snapshot.humidityPercent != null)
            if (snapshot.humidityPercent != null) {
                sp.putInt(KEY_HUMIDITY, snapshot.humidityPercent)
            }
            sp.putBoolean(KEY_HAS_WIND, snapshot.windSpeedKmh != null)
            if (snapshot.windSpeedKmh != null) {
                sp.putFloat(KEY_WIND_KMH, snapshot.windSpeedKmh.toFloat())
            }
            sp.putInt(KEY_CLOUD, snapshot.cloudCoverPercent)
            sp.putInt(KEY_VISUAL_CLOUD, snapshot.visualCloudCoverPercent)
            sp.putFloat(KEY_PRECIP_MM, snapshot.precipitationMm.toFloat())
            sp.putFloat(KEY_SNOW_CM, snapshot.snowfallCm.toFloat())
            sp.putString(KEY_HOURLY_JSON, encodeHourly(snapshot.hourlyForecast))
            sp.putString(KEY_LOC_KEY, snapshot.locationKey)
            sp.putLong(KEY_FETCHED_AT, snapshot.fetchedAtMillis)
            sp.putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
        }
    }
}
