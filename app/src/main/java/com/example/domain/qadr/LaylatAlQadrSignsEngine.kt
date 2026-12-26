package com.example.domain.qadr

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.data.weather.LiveWeatherSnapshot
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.HijriDateModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Per-night weather & morning-sunrise optical telemetry fetched from Open-Meteo (zero API key).
 */
@Immutable
data class NightlyWeatherProfile(
    val dateKey: String,                // YYYY-MM-DD of the night evening (e.g., 2027-02-28)
    val nightAvgTempC: Double,
    val nightAvgHumidityPct: Double,
    val nightAvgWindKmh: Double,
    val nightCloudCoverPct: Double,
    val nightTotalPrecipMm: Double,
    val nightMaxWmoCode: Int,
    val morningCloudCoverPct: Double,
    val morningWindKmh: Double,
    val morningPrecipMm: Double,
    val morningShortwaveWm2: Double,    // 06:00-08:00 average
    val morningDirectWm2: Double,       // 06:00-08:00 average (lower direct / total = softer, rayless sunrise!)
    val morningDiffuseRatio: Double,    // 0..1 (higher = softer white diffused light)
    val hasMorningRadiation: Boolean,
    val isLiveForecast: Boolean
)

/**
 * User-observed real signs recorded personally for a given Ramadan night/morning.
 */
@Immutable
data class QadrUserObservation(
    val sereneHeart: Boolean = false,
    val calmUnusualQuiet: Boolean = false,
    val mildWeatherFelt: Boolean = false,
    val whiteRaylessSunrise: Boolean = false
) {
    val count: Int
        get() = listOf(sereneHeart, calmUnusualQuiet, mildWeatherFelt, whiteRaylessSunrise).count { it }

    val hasAny: Boolean get() = count > 0
}

enum class QadrSignCategory {
    ODD_NIGHT,
    MILD_TEMPERATURE,
    CALM_WIND_NO_RAIN,
    CLEAR_LUMINOUS_SKY,
    CRESCENT_MOON,
    WHITE_RAYLESS_SUNRISE,
    PERSONAL_OBSERVATION
}

@Immutable
data class QadrSignEvaluation(
    val category: QadrSignCategory,
    val titleAr: String,
    val titleEn: String,
    val sourceAr: String,
    val sourceEn: String,
    val measuredValueAr: String,
    val measuredValueEn: String,
    val matchScore: Float,          // 0f..1f
    val weight: Float,              // contribution weight
    val isMeasuredLive: Boolean
)

@Immutable
data class LaylatAlQadrNightForecast(
    val nightNumber: Int,           // 21..30 (or 0 for live tonight preview outside Ramadan)
    val isOddNight: Boolean,
    val isPreviewNight: Boolean,
    val dateKey: String,            // YYYY-MM-DD of evening start
    val gregorianLabelAr: String,
    val gregorianLabelEn: String,
    val moonIlluminationPct: Int,
    val alignmentScore: Int,        // 0..100 overall estimated alignment index
    val weatherScore: Int,          // 0..100 pure atmospheric score
    val hasLiveWeather: Boolean,
    val hasMorningObservation: Boolean,
    val weather: NightlyWeatherProfile?,
    val observation: QadrUserObservation,
    val signs: List<QadrSignEvaluation>
)

@Immutable
data class LaylatAlQadrSnapshot(
    val isInRamadan: Boolean,
    val isInLastTenNights: Boolean,
    val daysUntilRamadan: Int,
    val hijriYear: Int,
    val baselineNightTempC: Double,
    val nights: List<LaylatAlQadrNightForecast>,
    val topCandidateNight: LaylatAlQadrNightForecast?,
    val dataSourceNoteAr: String,
    val dataSourceNoteEn: String,
    val fetchedAtMillis: Long
)

/**
 * Pure authentic Hadith + meteorological + lunar-astronomy sign evaluator for Laylat al-Qadr.
 *
 * Scholarly integrity note:
 * Laylat al-Qadr belongs to Allah's unseen decree. This engine NEVER claims certainty; it computes
 * a transparent Sign-Alignment Index strictly from authentic reported signs:
 * - Odd nights of the last 10 (Sahih al-Bukhari 2017)
 * - Moderate balmy night, neither hot nor cold (Sahih Ibn Khuzaymah 2192)
 * - Calm, luminous night without storms/heavy rain (Sahih Muslim 762, Musnad Ahmad)
 * - Waning crescent moon shape like half a basin (Sahih Muslim 1170)
 * - Morning sunrise appearing soft/white with subdued rays (Sahih Muslim 762)
 */
object LaylatAlQadrSignsEngine {

    private const val PREFS_NAME = "noor_laylat_al_qadr_obs"
    private const val CACHE_TTL_MS = 30L * 60_000L

    @Volatile
    private var cachedWeatherKey: String = ""
    @Volatile
    private var cachedWeatherAt: Long = 0L
    @Volatile
    private var cachedWeatherMap: Map<String, NightlyWeatherProfile> = emptyMap()

    /**
     * Exact synodic moon illumination percentage (0..100) for a given Hijri day (1..30).
     * Waning nights 21..29 naturally drop from ~65% down to ~4% illumination.
     */
    fun lunarIlluminationForHijriDay(hijriDay: Int): Int {
        val synodicPhase = ((hijriDay.coerceIn(1, 30) - 0.5) / 29.530588) * 2.0 * PI
        val illuminated = (1.0 - cos(synodicPhase)) * 0.5
        return (illuminated * 100.0).roundToInt().coerceIn(0, 100)
    }

    /**
     * Estimates days remaining until the 1st of Ramadan from the user's current Hijri date.
     */
    fun daysUntilRamadan(todayHijri: HijriDateModel): Int {
        if (todayHijri.month == 9) return 0
        val cal = Calendar.getInstance()
        val approxDaysPerMonth = 29.53
        val monthsAhead = if (todayHijri.month < 9) {
            9 - todayHijri.month
        } else {
            (12 - todayHijri.month) + 9
        }
        val rough = (monthsAhead * approxDaysPerMonth - todayHijri.day).roundToInt().coerceAtLeast(1)
        // Refine deterministically by scanning around the estimate using HijriCalendarEngine
        for (offset in (rough - 5).coerceAtLeast(1)..(rough + 8)) {
            val probe = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val h = HijriCalendarEngine.gregorianToHijri(
                probe.get(Calendar.YEAR),
                probe.get(Calendar.MONTH) + 1,
                probe.get(Calendar.DAY_OF_MONTH),
                0
            )
            if (h.month == 9 && h.day == 1) return offset
        }
        return rough
    }

    fun loadObservation(context: Context, hijriYear: Int, nightNumber: Int): QadrUserObservation {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefix = "y${hijriYear}_n${nightNumber}_"
        return QadrUserObservation(
            sereneHeart = sp.getBoolean("${prefix}serene", false),
            calmUnusualQuiet = sp.getBoolean("${prefix}quiet", false),
            mildWeatherFelt = sp.getBoolean("${prefix}mild", false),
            whiteRaylessSunrise = sp.getBoolean("${prefix}sunrise", false)
        )
    }

    fun saveObservation(
        context: Context,
        hijriYear: Int,
        nightNumber: Int,
        observation: QadrUserObservation
    ) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefix = "y${hijriYear}_n${nightNumber}_"
        sp.edit()
            .putBoolean("${prefix}serene", observation.sereneHeart)
            .putBoolean("${prefix}quiet", observation.calmUnusualQuiet)
            .putBoolean("${prefix}mild", observation.mildWeatherFelt)
            .putBoolean("${prefix}sunrise", observation.whiteRaylessSunrise)
            .apply()
    }

    /**
     * Fetches up to 10 days of real hourly nighttime + sunrise radiation profiles from Open-Meteo.
     */
    suspend fun fetchNightlyWeatherProfiles(
        latitude: Double,
        longitude: Double,
        force: Boolean = false
    ): Map<String, NightlyWeatherProfile> {
        if (!latitude.isFinite() || !longitude.isFinite()) return emptyMap()
        if (latitude == 0.0 && longitude == 0.0) return emptyMap()

        val locKey = String.format(Locale.US, "%.2f,%.2f", latitude, longitude)
        val now = System.currentTimeMillis()
        if (!force && cachedWeatherKey == locKey && (now - cachedWeatherAt) in 0L..CACHE_TTL_MS && cachedWeatherMap.isNotEmpty()) {
            return cachedWeatherMap
        }

        val fetched = withContext(Dispatchers.IO) {
            runCatching {
                val latStr = String.format(Locale.US, "%.4f", latitude)
                val lonStr = String.format(Locale.US, "%.4f", longitude)
                val endpoint =
                    "https://api.open-meteo.com/v1/forecast?latitude=$latStr&longitude=$lonStr" +
                        "&hourly=temperature_2m,relative_humidity_2m,wind_speed_10m,cloud_cover,precipitation,weather_code,shortwave_radiation,direct_radiation" +
                        "&forecast_days=10&timezone=auto"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7_500
                    readTimeout = 7_500
                    useCaches = false
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching emptyMap()
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseOpenMeteoHourlyProfiles(body)
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(emptyMap())
        }

        if (fetched.isNotEmpty()) {
            cachedWeatherKey = locKey
            cachedWeatherAt = now
            cachedWeatherMap = fetched
        }
        return fetched.ifEmpty { if (cachedWeatherKey == locKey) cachedWeatherMap else emptyMap() }
    }

    internal fun parseOpenMeteoHourlyProfiles(rawJson: String): Map<String, NightlyWeatherProfile> {
        val root = JSONObject(rawJson)
        val hourly = root.optJSONObject("hourly") ?: return emptyMap()
        val times = hourly.optJSONArray("time") ?: return emptyMap()
        val temps = hourly.optJSONArray("temperature_2m") ?: return emptyMap()
        val humidities = hourly.optJSONArray("relative_humidity_2m")
        val winds = hourly.optJSONArray("wind_speed_10m")
        val clouds = hourly.optJSONArray("cloud_cover")
        val precips = hourly.optJSONArray("precipitation")
        val codes = hourly.optJSONArray("weather_code")
        val shortwaves = hourly.optJSONArray("shortwave_radiation")
        val directs = hourly.optJSONArray("direct_radiation")

        data class HourBucket(
            val temp: MutableList<Double> = mutableListOf(),
            val hum: MutableList<Double> = mutableListOf(),
            val wind: MutableList<Double> = mutableListOf(),
            val cloud: MutableList<Double> = mutableListOf(),
            var precip: Double = 0.0,
            var maxCode: Int = 0
        )

        data class MorningBucket(
            val cloud: MutableList<Double> = mutableListOf(),
            val wind: MutableList<Double> = mutableListOf(),
            var precip: Double = 0.0,
            val shortwave: MutableList<Double> = mutableListOf(),
            val direct: MutableList<Double> = mutableListOf()
        )

        val nightBuckets = linkedMapOf<String, HourBucket>()
        val morningBuckets = linkedMapOf<String, MorningBucket>()
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun previousDateKey(dateStr: String): String {
            return runCatching {
                val parsed = dateFmt.parse(dateStr) ?: return dateStr
                val cal = Calendar.getInstance().apply {
                    time = parsed
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                dateFmt.format(cal.time)
            }.getOrDefault(dateStr)
        }

        val count = minOf(times.length(), temps.length())
        for (i in 0 until count) {
            val rawTime = times.optString(i, "")
            if (rawTime.length < 13) continue
            val datePart = rawTime.substring(0, 10)
            val hour = rawTime.substring(11, 13).toIntOrNull() ?: continue

            val t = temps.optDouble(i)
            val h = humidities?.optDouble(i) ?: Double.NaN
            val w = winds?.optDouble(i) ?: Double.NaN
            val c = clouds?.optDouble(i) ?: Double.NaN
            val p = (precips?.optDouble(i) ?: 0.0).let { if (it.isNaN()) 0.0 else it.coerceAtLeast(0.0) }
            val code = codes?.optInt(i, 0) ?: 0
            val sw = shortwaves?.optDouble(i) ?: Double.NaN
            val dr = directs?.optDouble(i) ?: Double.NaN

            // Islamic night belongs to the evening date: 20:00-23:59 of datePart, 00:00-04:59 of next day
            if (hour >= 20 || hour <= 4) {
                val nightOwnerDate = if (hour >= 20) datePart else previousDateKey(datePart)
                val b = nightBuckets.getOrPut(nightOwnerDate) { HourBucket() }
                if (!t.isNaN()) b.temp += t
                if (!h.isNaN()) b.hum += h
                if (!w.isNaN()) b.wind += w
                if (!c.isNaN()) b.cloud += c
                b.precip += p
                if (code > b.maxCode) b.maxCode = code
            }

            // Morning sunrise window following that night: 06:00-08:59 belongs to previousDateKey
            if (hour in 6..8) {
                val nightOwnerDate = previousDateKey(datePart)
                val m = morningBuckets.getOrPut(nightOwnerDate) { MorningBucket() }
                if (!c.isNaN()) m.cloud += c
                if (!w.isNaN()) m.wind += w
                m.precip += p
                if (!sw.isNaN() && sw >= 0.0) m.shortwave += sw
                if (!dr.isNaN() && dr >= 0.0) m.direct += dr
            }
        }

        val result = linkedMapOf<String, NightlyWeatherProfile>()
        nightBuckets.forEach { (dateKey, nb) ->
            if (nb.temp.isEmpty()) return@forEach
            val mb = morningBuckets[dateKey]
            val swAvg = mb?.shortwave?.takeIf { it.isNotEmpty() }?.average() ?: 0.0
            val drAvg = mb?.direct?.takeIf { it.isNotEmpty() }?.average() ?: 0.0
            val hasRad = mb != null && mb.shortwave.isNotEmpty() && swAvg > 12.0
            val diffuseRatio = if (hasRad) {
                ((swAvg - drAvg.coerceAtMost(swAvg)) / swAvg).coerceIn(0.0, 1.0)
            } else {
                0.0
            }

            result[dateKey] = NightlyWeatherProfile(
                dateKey = dateKey,
                nightAvgTempC = nb.temp.average(),
                nightAvgHumidityPct = nb.hum.takeIf { it.isNotEmpty() }?.average() ?: 50.0,
                nightAvgWindKmh = nb.wind.takeIf { it.isNotEmpty() }?.average() ?: 8.0,
                nightCloudCoverPct = nb.cloud.takeIf { it.isNotEmpty() }?.average() ?: 20.0,
                nightTotalPrecipMm = nb.precip,
                nightMaxWmoCode = nb.maxCode,
                morningCloudCoverPct = mb?.cloud?.takeIf { it.isNotEmpty() }?.average() ?: nb.cloud.takeIf { it.isNotEmpty() }?.average() ?: 25.0,
                morningWindKmh = mb?.wind?.takeIf { it.isNotEmpty() }?.average() ?: nb.wind.takeIf { it.isNotEmpty() }?.average() ?: 8.0,
                morningPrecipMm = mb?.precip ?: 0.0,
                morningShortwaveWm2 = swAvg,
                morningDirectWm2 = drAvg,
                morningDiffuseRatio = diffuseRatio,
                hasMorningRadiation = hasRad,
                isLiveForecast = true
            )
        }
        return result
    }

    /**
     * Evaluates a complete Laylat al-Qadr forecast snapshot using live weather profiles,
     * current fallback snapshot, Hijri calendar, and persisted user observations.
     */
    fun buildSnapshot(
        context: Context,
        todayHijri: HijriDateModel,
        hijriAdjustmentDays: Int,
        weatherByDate: Map<String, NightlyWeatherProfile>,
        currentFallbackWeather: LiveWeatherSnapshot
    ): LaylatAlQadrSnapshot {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val gregArFmt = SimpleDateFormat("EEEE d MMM", Locale("ar"))
        val gregEnFmt = SimpleDateFormat("EEE, d MMM", Locale.ENGLISH)

        val todayCal = Calendar.getInstance()
        val isInRamadan = todayHijri.month == 9
        val isInLastTen = isInRamadan && todayHijri.day in 20..29
        val daysLeft = if (isInRamadan) 0 else daysUntilRamadan(todayHijri)

        val liveBaselineTemp = weatherByDate.values
            .map { it.nightAvgTempC }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?: currentFallbackWeather.temperatureC
            ?: 20.0

        val forecastList = mutableListOf<LaylatAlQadrNightForecast>()

        if (isInRamadan) {
            // Find exact Gregorian evening for Ramadan nights 21..30 (night N starts after Maghrib of day N-1)
            for (night in 21..30) {
                val hijriEveDay = night - 1
                val dayDelta = hijriEveDay - todayHijri.day
                val cal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayDelta) }
                val dateKey = dateFmt.format(cal.time)
                val obs = loadObservation(context, todayHijri.year, night)
                val profile = weatherByDate[dateKey]
                    ?: if (dayDelta == 0 && currentFallbackWeather.isLiveLoaded) {
                        fallbackProfileFromCurrent(dateKey, currentFallbackWeather)
                    } else null

                forecastList += evaluateNight(
                    nightNumber = night,
                    isPreview = false,
                    dateKey = dateKey,
                    gregAr = gregArFmt.format(cal.time),
                    gregEn = gregEnFmt.format(cal.time),
                    moonPct = lunarIlluminationForHijriDay(night),
                    baselineNightTempC = liveBaselineTemp,
                    weather = profile,
                    observation = obs
                )
            }
        } else {
            // Outside Ramadan: build live 7-night real-weather preview starting tonight + authentic Ramadan night template
            val todayKey = dateFmt.format(todayCal.time)
            val liveProfile = weatherByDate[todayKey]
                ?: if (currentFallbackWeather.isLiveLoaded) fallbackProfileFromCurrent(todayKey, currentFallbackWeather) else null
            val todayObs = loadObservation(context, todayHijri.year, 0)
            forecastList += evaluateNight(
                nightNumber = 0,
                isPreview = true,
                dateKey = todayKey,
                gregAr = gregArFmt.format(todayCal.time),
                gregEn = gregEnFmt.format(todayCal.time),
                moonPct = lunarIlluminationForHijriDay(todayHijri.day),
                baselineNightTempC = liveBaselineTemp,
                weather = liveProfile,
                observation = todayObs
            )

            // Upcoming odd nights of the next Ramadan for spiritual preparation
            val ramadanStartDelta = daysLeft.coerceAtLeast(1)
            for (night in listOf(21, 23, 25, 27, 29)) {
                val cal = (todayCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, ramadanStartDelta + (night - 2))
                }
                val dateKey = dateFmt.format(cal.time)
                val obs = loadObservation(context, todayHijri.year + if (todayHijri.month > 9) 1 else 0, night)
                forecastList += evaluateNight(
                    nightNumber = night,
                    isPreview = false,
                    dateKey = dateKey,
                    gregAr = gregArFmt.format(cal.time),
                    gregEn = gregEnFmt.format(cal.time),
                    moonPct = lunarIlluminationForHijriDay(night),
                    baselineNightTempC = liveBaselineTemp,
                    weather = weatherByDate[dateKey],
                    observation = obs
                )
            }
        }

        val oddCandidates = forecastList.filter { !it.isPreviewNight && it.isOddNight }
        val topCandidate = if (isInRamadan) {
            oddCandidates.maxByOrNull { it.alignmentScore }
                ?: forecastList.maxByOrNull { it.alignmentScore }
        } else {
            forecastList.firstOrNull { it.isPreviewNight }
        }

        val hasAnyLiveForecast = weatherByDate.isNotEmpty() || currentFallbackWeather.isLiveLoaded
        return LaylatAlQadrSnapshot(
            isInRamadan = isInRamadan,
            isInLastTenNights = isInLastTen,
            daysUntilRamadan = daysLeft,
            hijriYear = todayHijri.year,
            baselineNightTempC = liveBaselineTemp,
            nights = forecastList,
            topCandidateNight = topCandidate,
            dataSourceNoteAr = if (hasAnyLiveForecast) {
                "متصل مباشرة ببيانات الطقس والإشعاع الشمسي لموقعك • والعلم عند الله وحده"
            } else {
                "تقدير فلكي وتقويمي (لا يوجد اتصال حالياً ببيانات الطقس) • والعلم عند الله وحده"
            },
            dataSourceNoteEn = if (hasAnyLiveForecast) {
                "Connected to live local weather & solar radiation data • Allah knows best"
            } else {
                "Astronomical & calendar estimate (weather offline) • Allah knows best"
            },
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    private fun fallbackProfileFromCurrent(dateKey: String, snap: LiveWeatherSnapshot): NightlyWeatherProfile {
        val temp = snap.temperatureC ?: 20.0
        val wind = snap.windSpeedKmh ?: 8.0
        val cloud = snap.cloudCoverPercent.toDouble()
        val precip = snap.precipitationMm
        return NightlyWeatherProfile(
            dateKey = dateKey,
            nightAvgTempC = temp,
            nightAvgHumidityPct = snap.humidityPercent?.toDouble() ?: 50.0,
            nightAvgWindKmh = wind,
            nightCloudCoverPct = cloud,
            nightTotalPrecipMm = precip,
            nightMaxWmoCode = 0,
            morningCloudCoverPct = cloud,
            morningWindKmh = wind,
            morningPrecipMm = 0.0,
            morningShortwaveWm2 = 0.0,
            morningDirectWm2 = 0.0,
            morningDiffuseRatio = 0.0,
            hasMorningRadiation = false,
            isLiveForecast = true
        )
    }

    internal fun evaluateNight(
        nightNumber: Int,
        isPreview: Boolean,
        dateKey: String,
        gregAr: String,
        gregEn: String,
        moonPct: Int,
        baselineNightTempC: Double,
        weather: NightlyWeatherProfile?,
        observation: QadrUserObservation
    ): LaylatAlQadrNightForecast {
        val isOdd = isPreview || (nightNumber % 2 == 1)
        val signs = mutableListOf<QadrSignEvaluation>()

        // 1. Odd Night Index (Sahih al-Bukhari 2017 & majority scholarly emphasis on night 27)
        val oddMatch = when {
            isPreview -> 0.55f
            nightNumber == 27 -> 1.0f
            nightNumber in listOf(23, 25) -> 0.88f
            nightNumber in listOf(21, 29) -> 0.82f
            else -> 0.28f // Even nights stay possible due to moonsighting differences!
        }
        signs += QadrSignEvaluation(
            category = QadrSignCategory.ODD_NIGHT,
            titleAr = "ليلة وتر في العشر الأواخر",
            titleEn = "Odd Night of the Last 10",
            sourceAr = "صحيح البخاري ٢٠١٧",
            sourceEn = "Sahih al-Bukhari 2017",
            measuredValueAr = when {
                isPreview -> "معاينة حية للّيلة الحالية"
                nightNumber == 27 -> "ليلة ٢٧ (أرجح الأوتار عند الجمهور)"
                isOdd -> "ليلة $nightNumber (وترية)"
                else -> "ليلة $nightNumber (شفعية — محتملة باختلاف الرؤية)"
            },
            measuredValueEn = when {
                isPreview -> "Live preview of tonight"
                nightNumber == 27 -> "Night 27 (most emphasized odd night)"
                isOdd -> "Night $nightNumber (odd)"
                else -> "Night $nightNumber (even — still possible)"
            },
            matchScore = oddMatch,
            weight = 0.26f,
            isMeasuredLive = true
        )

        // 2. Mild Balmy Temperature (Sahih Ibn Khuzaymah 2192)
        val tempScore: Float
        val tempTextAr: String
        val tempTextEn: String
        if (weather != null) {
            val diffFromSeason = abs(weather.nightAvgTempC - baselineNightTempC)
            val humidityComfort = 1f - (abs(weather.nightAvgHumidityPct - 48.0).toFloat() / 55f).coerceIn(0f, 1f)
            val mildness = (1f - (diffFromSeason.toFloat() / 7.5f)).coerceIn(0f, 1f)
            val absoluteComfort = when {
                weather.nightAvgTempC in 13.0..26.0 -> 1f
                weather.nightAvgTempC in 8.0..30.0 -> 0.72f
                else -> 0.36f
            }
            tempScore = (mildness * 0.45f + absoluteComfort * 0.35f + humidityComfort * 0.20f).coerceIn(0f, 1f)
            val tInt = weather.nightAvgTempC.roundToInt()
            val hInt = weather.nightAvgHumidityPct.roundToInt()
            tempTextAr = "$tInt° م • رطوبة $hInt% • ${if (tempScore >= 0.72f) "معتدلة لطيفة" else "تميل للبرودة أو الحرارة"}"
            tempTextEn = "$tInt°C • $hInt% humidity • ${if (tempScore >= 0.72f) "Mild & balanced" else "Notable thermal swing"}"
        } else {
            tempScore = 0.50f
            tempTextAr = "بانتظار نشرة الطقس الليلية"
            tempTextEn = "Awaiting nightly weather forecast"
        }
        signs += QadrSignEvaluation(
            category = QadrSignCategory.MILD_TEMPERATURE,
            titleAr = "ليلة سمحة لا حارة ولا باردة",
            titleEn = "Mild Night — Neither Hot Nor Cold",
            sourceAr = "صحيح ابن خزيمة ٢١٩٢",
            sourceEn = "Sahih Ibn Khuzaymah 2192",
            measuredValueAr = tempTextAr,
            measuredValueEn = tempTextEn,
            matchScore = tempScore,
            weight = 0.20f,
            isMeasuredLive = weather != null
        )

        // 3. Calm Wind & No Storm/Heavy Rain (Sahih Muslim 762 / Musnad Ahmad)
        val calmScore: Float
        val calmTextAr: String
        val calmTextEn: String
        if (weather != null) {
            val windFactor = when {
                weather.nightAvgWindKmh <= 9.0 -> 1.0f
                weather.nightAvgWindKmh <= 16.0 -> 0.80f
                weather.nightAvgWindKmh <= 25.0 -> 0.46f
                else -> 0.16f
            }
            val rainPenalty = when {
                weather.nightTotalPrecipMm <= 0.1 -> 1.0f
                weather.nightTotalPrecipMm <= 1.0 -> 0.65f
                weather.nightTotalPrecipMm <= 4.0 -> 0.35f
                else -> 0.10f
            }
            val stormPenalty = if (weather.nightMaxWmoCode in listOf(95, 96, 99)) 0.08f else 1.0f
            calmScore = (windFactor * 0.55f + rainPenalty * 0.45f) * stormPenalty
            val wInt = weather.nightAvgWindKmh.roundToInt()
            calmTextAr = if (weather.nightTotalPrecipMm > 0.2) {
                "رياح $wInt كم/س • أمطار ${String.format(Locale.US, "%.1f", weather.nightTotalPrecipMm)} مم"
            } else {
                "رياح $wInt كم/س • ${if (windFactor >= 0.8f) "سكون وهدوء" else "نشطة"}"
            }
            calmTextEn = if (weather.nightTotalPrecipMm > 0.2) {
                "Wind $wInt km/h • Rain ${String.format(Locale.US, "%.1f", weather.nightTotalPrecipMm)} mm"
            } else {
                "Wind $wInt km/h • ${if (windFactor >= 0.8f) "Calm stillness" else "Breezy"}"
            }
        } else {
            calmScore = 0.50f
            calmTextAr = "غير متوفر حالياً"
            calmTextEn = "Unavailable right now"
        }
        signs += QadrSignEvaluation(
            category = QadrSignCategory.CALM_WIND_NO_RAIN,
            titleAr = "هدوء الرياح وسكون الليل",
            titleEn = "Stillness & Calm Winds",
            sourceAr = "مسند أحمد • صحيح مسلم ٧٦٢",
            sourceEn = "Musnad Ahmad • Sahih Muslim 762",
            measuredValueAr = calmTextAr,
            measuredValueEn = calmTextEn,
            matchScore = calmScore.coerceIn(0f, 1f),
            weight = 0.18f,
            isMeasuredLive = weather != null
        )

        // 4. Clear Luminous Sky ("بلجة منيرة")
        val skyScore: Float
        val skyTextAr: String
        val skyTextEn: String
        if (weather != null) {
            skyScore = when {
                weather.nightCloudCoverPct <= 25.0 -> 1.0f
                weather.nightCloudCoverPct <= 48.0 -> 0.82f
                weather.nightCloudCoverPct <= 72.0 -> 0.50f
                else -> 0.22f
            }
            val cInt = weather.nightCloudCoverPct.roundToInt()
            skyTextAr = "سحب $cInt% • ${if (cInt <= 30) "سماء صافية مضيئة" else if (cInt <= 60) "غائمة جزئياً" else "ملبدة بالغيوم"}"
            skyTextEn = "Clouds $cInt% • ${if (cInt <= 30) "Clear luminous sky" else if (cInt <= 60) "Partly cloudy" else "Overcast"}"
        } else {
            skyScore = 0.50f
            skyTextAr = "غير متوفر حالياً"
            skyTextEn = "Unavailable right now"
        }
        signs += QadrSignEvaluation(
            category = QadrSignCategory.CLEAR_LUMINOUS_SKY,
            titleAr = "صفاء السماء وإضاءتها (بَلْجَة)",
            titleEn = "Clear, Luminous Night Sky",
            sourceAr = "صحيح ابن خزيمة • مسند أحمد",
            sourceEn = "Sahih Ibn Khuzaymah • Musnad Ahmad",
            measuredValueAr = skyTextAr,
            measuredValueEn = skyTextEn,
            matchScore = skyScore,
            weight = 0.12f,
            isMeasuredLive = weather != null
        )

        // 5. Waning Crescent Moon ("كشق جفنة" — Sahih Muslim 1170)
        val moonMatch = when {
            isPreview -> 0.65f
            nightNumber in 25..29 -> 0.96f
            nightNumber in 23..24 -> 0.82f
            nightNumber in 21..22 -> 0.68f
            else -> 0.50f
        }
        signs += QadrSignEvaluation(
            category = QadrSignCategory.CRESCENT_MOON,
            titleAr = "القمر كشِقّ جَفنة (مُحاقُه القريب)",
            titleEn = "Waning Moon Like Half a Basin",
            sourceAr = "صحيح مسلم ١١٧٠",
            sourceEn = "Sahih Muslim 1170",
            measuredValueAr = "إضاءة القمر ~$moonPct%",
            measuredValueEn = "Moon illumination ~$moonPct%",
            matchScore = moonMatch,
            weight = 0.08f,
            isMeasuredLive = true
        )

        // 6. Soft White Rayless Sunrise Morning ("بيضاء لا شعاع لها" — Sahih Muslim 762)
        val sunriseScore: Float
        val sunriseTextAr: String
        val sunriseTextEn: String
        if (observation.whiteRaylessSunrise) {
            sunriseScore = 1.0f
            sunriseTextAr = "رصدتَها بنفسك: بيضاء لا شعاع لها ✓"
            sunriseTextEn = "Observed by you: soft white & rayless ✓"
        } else if (weather != null && weather.hasMorningRadiation) {
            // High diffuse fraction (0.45..0.85) with gentle cloud veil = classic soft rayless morning disk!
            val diffuseFit = (weather.morningDiffuseRatio / 0.68).toFloat().coerceIn(0f, 1f)
            val veilFit = when {
                weather.morningCloudCoverPct in 22.0..74.0 -> 1.0f
                weather.morningCloudCoverPct < 22.0 -> 0.52f
                else -> 0.68f
            }
            sunriseScore = (diffuseFit * 0.65f + veilFit * 0.35f).coerceIn(0f, 1f)
            val diffPct = (weather.morningDiffuseRatio * 100.0).roundToInt()
            sunriseTextAr = "تشتت الضوء الصباحي $diffPct% • ${if (sunriseScore >= 0.72f) "شمس لطيفة مائلة للبياض" else "سطوع حاد متوقع"}"
            sunriseTextEn = "Diffuse sunrise light $diffPct% • ${if (sunriseScore >= 0.72f) "Soft diffused glow" else "Crisp direct rays"}"
        } else if (weather != null) {
            val mc = weather.morningCloudCoverPct.roundToInt()
            sunriseScore = when {
                mc in 25..70 && weather.morningPrecipMm < 0.3 -> 0.78f
                mc < 25 -> 0.54f
                else -> 0.58f
            }
            sunriseTextAr = "غيوم الصباح $mc% • تحقّق بعينك بعد الفجر"
            sunriseTextEn = "Morning veil $mc% • Verify visually after Fajr"
        } else {
            sunriseScore = 0.50f
            sunriseTextAr = "يمكنك تأكيدها بعد شروق الشمس"
            sunriseTextEn = "Confirm visually after sunrise"
        }
        signs += QadrSignEvaluation(
            category = QadrSignCategory.WHITE_RAYLESS_SUNRISE,
            titleAr = "شمس صبيحتها بيضاء لا شعاع لها",
            titleEn = "Soft White Sunrise Without Rays",
            sourceAr = "صحيح مسلم ٧٦٢",
            sourceEn = "Sahih Muslim 762",
            measuredValueAr = sunriseTextAr,
            measuredValueEn = sunriseTextEn,
            matchScore = sunriseScore,
            weight = 0.16f,
            isMeasuredLive = weather != null || observation.whiteRaylessSunrise
        )

        // Weighted total base score
        val weightedSum = signs.sumOf { (it.matchScore * it.weight).toDouble() }
        val totalWeight = signs.sumOf { it.weight.toDouble() }.coerceAtLeast(0.01)
        val baseScore = (weightedSum / totalWeight) * 100.0

        // Gentle boost for genuine personal observations logged by the user (max +14 pts)
        val obsBoost = listOf(
            observation.sereneHeart to 4.0,
            observation.calmUnusualQuiet to 3.5,
            observation.mildWeatherFelt to 2.5,
            observation.whiteRaylessSunrise to 4.0
        ).sumOf { if (it.first) it.second else 0.0 }

        val finalScore = (baseScore + obsBoost).roundToInt().coerceIn(8, 97)
        val weatherOnlySigns = signs.filter {
            it.category in listOf(
                QadrSignCategory.MILD_TEMPERATURE,
                QadrSignCategory.CALM_WIND_NO_RAIN,
                QadrSignCategory.CLEAR_LUMINOUS_SKY,
                QadrSignCategory.WHITE_RAYLESS_SUNRISE
            )
        }
        val weatherScore = if (weatherOnlySigns.isNotEmpty()) {
            (weatherOnlySigns.map { it.matchScore }.average() * 100.0).roundToInt().coerceIn(0, 100)
        } else 50

        return LaylatAlQadrNightForecast(
            nightNumber = nightNumber,
            isOddNight = isOdd,
            isPreviewNight = isPreview,
            dateKey = dateKey,
            gregorianLabelAr = gregAr,
            gregorianLabelEn = gregEn,
            moonIlluminationPct = moonPct,
            alignmentScore = finalScore,
            weatherScore = weatherScore,
            hasLiveWeather = weather != null,
            hasMorningObservation = observation.whiteRaylessSunrise,
            weather = weather,
            observation = observation,
            signs = signs
        )
    }
}
