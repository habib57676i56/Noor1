package com.example.widgets

import android.content.Context
import com.example.R
import com.example.data.local.prefs.UserPreferences
import com.example.data.weather.LiveWeatherRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.AsrMadhhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.PrayerMinuteOffsets
import com.example.domain.model.PrayerName
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.security.NoorEncryptedPrefs
import java.util.Calendar
import java.util.TimeZone

/**
 * Ultra-fast synchronous snapshot of prayer-widget preferences backed by SharedPreferences.
 * Allows AppWidgetProvider.onUpdate & onAppWidgetOptionsChanged to render complete RemoteViews
 * immediately (< 1ms) via updateAppWidget() with zero partiallyUpdateAppWidget() or DataStore lag.
 */
internal object PrayerWidgetSupport {
    private const val PREFS_NAME = "noor_prayer_widget_prefs_snapshot"
    private const val KEY_INITIALIZED = "initialized"
    private const val KEY_LANG = "lang"
    private const val KEY_CITY_AR = "city_ar"
    private const val KEY_CITY_EN = "city_en"
    private const val KEY_LAT = "lat"
    private const val KEY_LON = "lon"
    private const val KEY_TZ = "tz"
    private const val KEY_METHOD = "method"
    private const val KEY_MADHHAB = "madhhab"
    private const val KEY_HIJRI_ADJ = "hijri_adj"
    private const val KEY_OFF_FAJR = "off_fajr"
    private const val KEY_OFF_SUNRISE = "off_sunrise"
    private const val KEY_OFF_DHUHR = "off_dhuhr"
    private const val KEY_OFF_ASR = "off_asr"
    private const val KEY_OFF_MAGHRIB = "off_maghrib"
    private const val KEY_OFF_ISHA = "off_isha"

    fun saveSnapshot(context: Context, prefs: UserPreferences) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putString(KEY_LANG, prefs.language.code)
                .putString(KEY_CITY_AR, prefs.cityNameAr)
                .putString(KEY_CITY_EN, prefs.cityNameEn)
                .putString(KEY_LAT, prefs.latitude.toString())
                .putString(KEY_LON, prefs.longitude.toString())
                .putString(KEY_TZ, prefs.timezoneId)
                .putString(KEY_METHOD, prefs.calculationMethod.name)
                .putString(KEY_MADHHAB, prefs.asrMadhhab.name)
                .putInt(KEY_HIJRI_ADJ, prefs.hijriAdjustmentDays)
                .putInt(KEY_OFF_FAJR, prefs.offsets.fajr)
                .putInt(KEY_OFF_SUNRISE, prefs.offsets.sunrise)
                .putInt(KEY_OFF_DHUHR, prefs.offsets.dhuhr)
                .putInt(KEY_OFF_ASR, prefs.offsets.asr)
                .putInt(KEY_OFF_MAGHRIB, prefs.offsets.maghrib)
                .putInt(KEY_OFF_ISHA, prefs.offsets.isha)
                .apply()
        }
    }

    fun loadSnapshotOrNull(context: Context): UserPreferences? {
        return runCatching {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!sp.getBoolean(KEY_INITIALIZED, false)) return@runCatching null
            val defaults = UserPreferences()
            val lang = AppLanguage.fromCode(sp.getString(KEY_LANG, defaults.language.code))
            val lat = sp.getString(KEY_LAT, null)?.toDoubleOrNull() ?: defaults.latitude
            val lon = sp.getString(KEY_LON, null)?.toDoubleOrNull() ?: defaults.longitude
            val method = sp.getString(KEY_METHOD, null)
                ?.let { key -> CalculationMethod.entries.firstOrNull { it.name == key } }
                ?: defaults.calculationMethod
            val madhhab = sp.getString(KEY_MADHHAB, null)
                ?.let { key -> AsrMadhhab.entries.firstOrNull { it.name == key } }
                ?: defaults.asrMadhhab
            defaults.copy(
                language = lang,
                cityNameAr = sp.getString(KEY_CITY_AR, defaults.cityNameAr) ?: defaults.cityNameAr,
                cityNameEn = sp.getString(KEY_CITY_EN, defaults.cityNameEn) ?: defaults.cityNameEn,
                latitude = lat,
                longitude = lon,
                timezoneId = sp.getString(KEY_TZ, defaults.timezoneId) ?: defaults.timezoneId,
                calculationMethod = method,
                asrMadhhab = madhhab,
                hijriAdjustmentDays = sp.getInt(KEY_HIJRI_ADJ, defaults.hijriAdjustmentDays),
                offsets = PrayerMinuteOffsets(
                    fajr = sp.getInt(KEY_OFF_FAJR, 0),
                    sunrise = sp.getInt(KEY_OFF_SUNRISE, 0),
                    dhuhr = sp.getInt(KEY_OFF_DHUHR, 0),
                    asr = sp.getInt(KEY_OFF_ASR, 0),
                    maghrib = sp.getInt(KEY_OFF_MAGHRIB, 0),
                    isha = sp.getInt(KEY_OFF_ISHA, 0)
                )
            )
        }.getOrNull()
    }

    fun isSkyHarmonyEnabled(context: Context): Boolean = runCatching {
        val sp = NoorEncryptedPrefs.open(context, "noor_sky_harmony_prefs")
        sp.getBoolean("sky_harmony_card_enabled", true)
    }.getOrDefault(true)

    fun resolveSkyBackgroundRes(context: Context, prayer: PrayerName): Int {
        if (!isSkyHarmonyEnabled(context)) return R.drawable.bg_widget_liquid_glass
        return when (prayer) {
            PrayerName.FAJR -> R.drawable.bg_widget_sky_fajr
            PrayerName.SUNRISE -> R.drawable.bg_widget_sky_sunrise
            PrayerName.DHUHR -> R.drawable.bg_widget_sky_dhuhr
            PrayerName.ASR -> R.drawable.bg_widget_sky_asr
            PrayerName.MAGHRIB -> R.drawable.bg_widget_sky_maghrib
            PrayerName.ISHA -> R.drawable.bg_widget_sky_isha
        }
    }

    fun resolveWeatherShortLabel(context: Context, lang: AppLanguage): String? {
        return runCatching {
            val snap = LiveWeatherRepository.getCachedSnapshot(context)
            if (snap.isLiveLoaded) snap.shortLabel(lang) else null
        }.getOrNull()
    }

    fun resolveCurrentPrayerName(context: Context): PrayerName {
        return runCatching {
            val prefs = loadSnapshotOrNull(context) ?: UserPreferences()
            val tz = runCatching { TimeZone.getTimeZone(prefs.timezoneId) }.getOrDefault(TimeZone.getDefault())
            val now = System.currentTimeMillis()
            val todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
            val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val todaySchedule = PrayerTimeCalculator.calculateForCalendar(
                todayCal, prefs.latitude, prefs.longitude, prefs.calculationMethod, prefs.asrMadhhab, prefs.offsets
            )
            val tomorrowSchedule = PrayerTimeCalculator.calculateForCalendar(
                tomorrowCal, prefs.latitude, prefs.longitude, prefs.calculationMethod, prefs.asrMadhhab, prefs.offsets
            )
            PrayerTimeCalculator.computeNextPrayer(now, todaySchedule, tomorrowSchedule).previousPrayer
        }.getOrDefault(PrayerName.ISHA)
    }

    fun resolveCurrentPrayerSkyRes(context: Context): Int =
        resolveSkyBackgroundRes(context, resolveCurrentPrayerName(context))
}
