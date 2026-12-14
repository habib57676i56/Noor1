package com.example.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerName
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.notifications.NoorAlarmScheduler
import com.example.shortcuts.NoorShortcutManager
import com.example.ui.i18n.L10n
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Interactive Liquid Glass Home Screen Widget displaying:
 * - Current Hijri & Gregorian Date + City
 * - Next upcoming prayer + Live Chronometer countdown + Current prayer period
 * - All 5 daily prayer times (Fajr, Dhuhr, Asr, Maghrib, Isha) with next prayer highlighted
 * - Full Arabic RTL & English LTR support
 */
class PrayerTimesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerTimesWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                onUpdate(context, mgr, ids)
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelRefreshAlarm(context)
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widgets.ACTION_REFRESH_PRAYER_WIDGET"
        private const val REQ_REFRESH_WIDGET = 6103

        fun requestUpdate(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerTimesWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, PrayerTimesWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val prefs = UserPreferencesRepository(context).getPreferencesOnce()
            val lang = prefs.language
            val tz = TimeZone.getTimeZone(prefs.timezoneId)
            val now = System.currentTimeMillis()

            var todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
            var tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }

            var todaySchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, todayCal)
            var tomorrowSchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, tomorrowCal)
            var nextInfo = PrayerTimeCalculator.computeNextPrayer(now, todaySchedule, tomorrowSchedule)

            if (nextInfo.nextPrayerMillis - now < 2_000L) {
                val advanceMs = now + 2_500L
                todayCal = Calendar.getInstance(tz).apply { timeInMillis = advanceMs }
                tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
                todaySchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, todayCal)
                tomorrowSchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, tomorrowCal)
                nextInfo = PrayerTimeCalculator.computeNextPrayer(advanceMs, todaySchedule, tomorrowSchedule)
            }

            val hijri = HijriCalendarEngine.gregorianToHijri(
                todayCal.get(Calendar.YEAR),
                todayCal.get(Calendar.MONTH) + 1,
                todayCal.get(Calendar.DAY_OF_MONTH),
                prefs.hijriAdjustmentDays
            )

            val cityLabel = if (lang == AppLanguage.ARABIC) prefs.cityNameAr else prefs.cityNameEn
            val dateLine = "${HijriCalendarEngine.formatHijri(hijri, lang)} · $cityLabel"

            val nextName = L10n.prayerName(nextInfo.nextPrayer, lang)
            val currentPeriod = resolveCurrentPrayerPeriod(now, todaySchedule, lang)
            val nextPrefix = L10n.pick(lang, "القادمة:", "Next:", "Keyingi:", "Далее:")
            val nextBanner = "$nextPrefix $nextName · $currentPeriod"

            val remainingMs = (nextInfo.nextPrayerMillis - now).coerceAtLeast(2_000L)
            val chronometerBase = SystemClock.elapsedRealtime() + remainingMs

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(NoorShortcutManager.EXTRA_SHORTCUT_ROUTE, NoorShortcutManager.TARGET_PRAYER_TIMES)
            }
            val openPending = PendingIntent.getActivity(
                context,
                6101,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val refreshIntent = Intent(context, PrayerTimesWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                6102,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val highlight = 0xFFE8C973.toInt()
            val normal = 0xFFE6F3EC.toInt()

            for (appWidgetId in appWidgetIds) {
                val rv = RemoteViews(context.packageName, R.layout.widget_prayer_times)
                rv.setTextViewText(R.id.widget_prayer_date, dateLine)
                rv.setTextViewText(R.id.widget_prayer_next_title, nextBanner)
                rv.setChronometer(R.id.widget_prayer_countdown, chronometerBase, null, true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    rv.setChronometerCountDown(R.id.widget_prayer_countdown, true)
                }

                rv.setTextViewText(R.id.widget_lbl_fajr, L10n.prayerName(PrayerName.FAJR, lang))
                rv.setTextViewText(R.id.widget_lbl_dhuhr, L10n.prayerName(PrayerName.DHUHR, lang))
                rv.setTextViewText(R.id.widget_lbl_asr, L10n.prayerName(PrayerName.ASR, lang))
                rv.setTextViewText(R.id.widget_lbl_maghrib, L10n.prayerName(PrayerName.MAGHRIB, lang))
                rv.setTextViewText(R.id.widget_lbl_isha, L10n.prayerName(PrayerName.ISHA, lang))

                rv.setTextViewText(R.id.widget_time_fajr, L10n.formatSystemTime(context, todaySchedule.fajrMillis, prefs.timezoneId, prefs.language, compact = true))
                rv.setTextViewText(R.id.widget_time_dhuhr, L10n.formatSystemTime(context, todaySchedule.dhuhrMillis, prefs.timezoneId, prefs.language, compact = true))
                rv.setTextViewText(R.id.widget_time_asr, L10n.formatSystemTime(context, todaySchedule.asrMillis, prefs.timezoneId, prefs.language, compact = true))
                rv.setTextViewText(R.id.widget_time_maghrib, L10n.formatSystemTime(context, todaySchedule.maghribMillis, prefs.timezoneId, prefs.language, compact = true))
                rv.setTextViewText(R.id.widget_time_isha, L10n.formatSystemTime(context, todaySchedule.ishaMillis, prefs.timezoneId, prefs.language, compact = true))

                rv.setTextColor(R.id.widget_lbl_fajr, if (nextInfo.nextPrayer == PrayerName.FAJR) highlight else normal)
                rv.setTextColor(R.id.widget_time_fajr, if (nextInfo.nextPrayer == PrayerName.FAJR) highlight else normal)
                rv.setTextColor(R.id.widget_lbl_dhuhr, if (nextInfo.nextPrayer == PrayerName.DHUHR) highlight else normal)
                rv.setTextColor(R.id.widget_time_dhuhr, if (nextInfo.nextPrayer == PrayerName.DHUHR) highlight else normal)
                rv.setTextColor(R.id.widget_lbl_asr, if (nextInfo.nextPrayer == PrayerName.ASR) highlight else normal)
                rv.setTextColor(R.id.widget_time_asr, if (nextInfo.nextPrayer == PrayerName.ASR) highlight else normal)
                rv.setTextColor(R.id.widget_lbl_maghrib, if (nextInfo.nextPrayer == PrayerName.MAGHRIB) highlight else normal)
                rv.setTextColor(R.id.widget_time_maghrib, if (nextInfo.nextPrayer == PrayerName.MAGHRIB) highlight else normal)
                rv.setTextColor(R.id.widget_lbl_isha, if (nextInfo.nextPrayer == PrayerName.ISHA) highlight else normal)
                rv.setTextColor(R.id.widget_time_isha, if (nextInfo.nextPrayer == PrayerName.ISHA) highlight else normal)

                rv.setOnClickPendingIntent(R.id.widget_prayer_root, openPending)
                rv.setOnClickPendingIntent(R.id.widget_prayer_refresh, refreshPending)
                appWidgetManager.updateAppWidget(appWidgetId, rv)
            }

            scheduleNextRefresh(context, nextInfo.nextPrayerMillis + 350L)
        }

        private fun scheduleNextRefresh(context: Context, triggerAtMillis: Long) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, PrayerTimesWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQ_REFRESH_WIDGET,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                if (NoorAlarmScheduler.hasExactAlarmPermission(context)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            }.onFailure {
                runCatching {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            }
        }

        private fun cancelRefreshAlarm(context: Context) {
            runCatching {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@runCatching
                val intent = Intent(context, PrayerTimesWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_WIDGET
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    REQ_REFRESH_WIDGET,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    am.cancel(pi)
                    pi.cancel()
                }
            }
        }

        private fun resolveCurrentPrayerPeriod(
            now: Long,
            schedule: com.example.domain.model.DailyPrayerSchedule,
            lang: AppLanguage
        ): String {
            return when {
                now < schedule.fajrMillis -> L10n.pick(lang, "وقت قيام الليل", "Qiyam Period", "Tahajjud vaqti", "Время Кияма")
                now < schedule.sunriseMillis -> L10n.pick(lang, "وقت الفجر", "Fajr Period", "Bomdod vaqti", "Время Фаджра")
                now < schedule.dhuhrMillis -> L10n.pick(lang, "وقت الضحى", "Duha Period", "Zuho vaqti", "Время Духа")
                now < schedule.asrMillis -> L10n.pick(lang, "وقت الظهر", "Dhuhr Period", "Peshin vaqti", "Время Зухра")
                now < schedule.maghribMillis -> L10n.pick(lang, "وقت العصر", "Asr Period", "Asr vaqti", "Время Асра")
                now < schedule.ishaMillis -> L10n.pick(lang, "وقت المغرب", "Maghrib Period", "Shom vaqti", "Время Магриба")
                else -> L10n.pick(lang, "وقت العشاء", "Isha Period", "Xufton vaqti", "Время Иша")
            }
        }
    }
}
