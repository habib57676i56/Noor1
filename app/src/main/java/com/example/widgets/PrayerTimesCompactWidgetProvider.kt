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
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.notifications.NoorAlarmScheduler
import com.example.shortcuts.NoorShortcutManager
import com.example.ui.i18n.L10n
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

/**
 * Ultra-compact 4x1 Liquid Glass Home Screen Prayer Strip & Quick Shortcut:
 * - Displays Next Prayer name + exact time
 * - Displays City & Hijri date
 * - Runs a crisp LTR monospace tabular Chronometer countdown without negative drift
 * - Tapping anywhere launches directly into NOOR Prayer Times
 */
class PrayerTimesCompactWidgetProvider : AppWidgetProvider() {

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
        if (intent.action == ACTION_REFRESH_COMPACT_WIDGET) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerTimesCompactWidgetProvider::class.java))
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
        const val ACTION_REFRESH_COMPACT_WIDGET = "com.example.widgets.ACTION_REFRESH_PRAYER_COMPACT_WIDGET"
        private const val REQ_OPEN_COMPACT = 6201
        private const val REQ_REFRESH_COMPACT = 6202
        private const val REQ_REFRESH_COMPACT_ALARM = 6203

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val mgr = AppWidgetManager.getInstance(context)
            if (!mgr.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, PrayerTimesCompactWidgetProvider::class.java)
            return runCatching { mgr.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        }

        fun requestUpdate(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerTimesCompactWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, PrayerTimesCompactWidgetProvider::class.java).apply {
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
            val nextName = L10n.prayerName(nextInfo.nextPrayer, lang)
            val nextTime = L10n.formatSystemTime(
                context,
                nextInfo.nextPrayerMillis,
                prefs.timezoneId,
                lang,
                compact = false
            )
            val titleText = "$nextName · $nextTime"
            val subtitleText = "$cityLabel · ${HijriCalendarEngine.formatHijri(hijri, lang)}"

            val remainingMs = (nextInfo.nextPrayerMillis - now).coerceAtLeast(2_000L)
            val chronometerBase = SystemClock.elapsedRealtime() + remainingMs

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(NoorShortcutManager.EXTRA_SHORTCUT_ROUTE, NoorShortcutManager.TARGET_PRAYER_TIMES)
            }
            val openPending = PendingIntent.getActivity(
                context,
                REQ_OPEN_COMPACT,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val refreshIntent = Intent(context, PrayerTimesCompactWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_COMPACT_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                REQ_REFRESH_COMPACT,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (appWidgetId in appWidgetIds) {
                val rv = RemoteViews(context.packageName, R.layout.widget_prayer_times_compact)
                rv.setTextViewText(R.id.widget_prayer_compact_title, titleText)
                rv.setTextViewText(R.id.widget_prayer_compact_subtitle, subtitleText)
                rv.setChronometer(R.id.widget_prayer_compact_countdown, chronometerBase, null, true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    rv.setChronometerCountDown(R.id.widget_prayer_compact_countdown, true)
                }
                rv.setOnClickPendingIntent(R.id.widget_prayer_compact_root, openPending)
                rv.setOnClickPendingIntent(R.id.widget_prayer_compact_refresh, refreshPending)
                appWidgetManager.updateAppWidget(appWidgetId, rv)
            }

            scheduleNextRefresh(context, nextInfo.nextPrayerMillis + 350L)
        }

        private fun scheduleNextRefresh(context: Context, triggerAtMillis: Long) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, PrayerTimesCompactWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_COMPACT_WIDGET
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQ_REFRESH_COMPACT_ALARM,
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
                val intent = Intent(context, PrayerTimesCompactWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_COMPACT_WIDGET
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    REQ_REFRESH_COMPACT_ALARM,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    am.cancel(pi)
                    pi.cancel()
                }
            }
        }
    }
}
