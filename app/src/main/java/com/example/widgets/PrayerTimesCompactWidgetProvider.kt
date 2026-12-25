package com.example.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.prefs.UserPreferences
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
import java.util.Calendar
import java.util.TimeZone

/**
 * Ultra-compact, freely resizable 4x1 Liquid Glass Home Screen Prayer Strip & Quick Shortcut:
 * - Updates synchronously via updateAppWidget() so launchers inflate immediately with zero errors
 * - Adapts seamlessly from 2x1 / 4x1 up to 4x2 (revealing all 5 prayer times when stretched taller!)
 */
class PrayerTimesCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val cachedPrefs = PrayerWidgetSupport.loadSnapshotOrNull(context)
        renderWidgetsSync(context, appWidgetManager, appWidgetIds, cachedPrefs ?: UserPreferences())

        if (cachedPrefs == null) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val livePrefs = UserPreferencesRepository(context).getPreferencesOnce()
                    PrayerWidgetSupport.saveSnapshot(context, livePrefs)
                    renderWidgetsSync(context, appWidgetManager, appWidgetIds, livePrefs)
                } catch (_: Throwable) {
                } finally {
                    runCatching { pendingResult.finish() }
                }
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val cachedPrefs = PrayerWidgetSupport.loadSnapshotOrNull(context) ?: UserPreferences()
        renderWidgetsSync(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetIds = intArrayOf(appWidgetId),
            prefs = cachedPrefs,
            overrideOptions = newOptions
        )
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
        private const val REQ_OPEN_COMPACT = 6401
        private const val REQ_REFRESH_COMPACT = 6402
        private const val REQ_REFRESH_COMPACT_ALARM = 6403

        fun buildOpenAppIntent(context: Context): Intent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(context, MainActivity::class.java)
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NoorShortcutManager.EXTRA_SHORTCUT_ROUTE, NoorShortcutManager.TARGET_PRAYER_TIMES)
        }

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

        private fun createOpenPendingIntent(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context,
                REQ_OPEN_COMPACT,
                buildOpenAppIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        private fun createRefreshPendingIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                REQ_REFRESH_COMPACT,
                Intent(context, PrayerTimesCompactWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_COMPACT_WIDGET
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        private fun renderWidgetsSync(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            prefs: UserPreferences,
            overrideOptions: Bundle? = null
        ) {
            runCatching {
                val lang = prefs.language
                val tz = runCatching { TimeZone.getTimeZone(prefs.timezoneId) }.getOrDefault(TimeZone.getDefault())
                val now = System.currentTimeMillis()

                var todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
                var tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }

                var todaySchedule = runCatching {
                    NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, todayCal)
                }.getOrElse {
                    PrayerTimeCalculator.calculateForCalendar(
                        todayCal, prefs.latitude, prefs.longitude, prefs.calculationMethod, prefs.asrMadhhab, prefs.offsets
                    )
                }
                var tomorrowSchedule = runCatching {
                    NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, tomorrowCal)
                }.getOrElse {
                    PrayerTimeCalculator.calculateForCalendar(
                        tomorrowCal, prefs.latitude, prefs.longitude, prefs.calculationMethod, prefs.asrMadhhab, prefs.offsets
                    )
                }
                var nextInfo = PrayerTimeCalculator.computeNextPrayer(now, todaySchedule, tomorrowSchedule)

                if (nextInfo.nextPrayerMillis - now < 2_000L) {
                    val advanceMs = now + 2_500L
                    todayCal = Calendar.getInstance(tz).apply { timeInMillis = advanceMs }
                    tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
                    todaySchedule = runCatching {
                        NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, todayCal)
                    }.getOrElse {
                        PrayerTimeCalculator.calculateForCalendar(
                            todayCal, prefs.latitude, prefs.longitude, prefs.calculationMethod, prefs.asrMadhhab, prefs.offsets
                        )
                    }
                    tomorrowSchedule = runCatching {
                        NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, tomorrowCal)
                    }.getOrElse {
                        PrayerTimeCalculator.calculateForCalendar(
                            tomorrowCal, prefs.latitude, prefs.longitude, prefs.calculationMethod, prefs.asrMadhhab, prefs.offsets
                        )
                    }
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
                val weatherLabel = PrayerWidgetSupport.resolveWeatherShortLabel(context, lang)
                val baseSubtitle = "$cityLabel · ${HijriCalendarEngine.formatHijri(hijri, lang)}"
                val subtitleText = if (weatherLabel != null) "$baseSubtitle · $weatherLabel" else baseSubtitle
                val skyBgRes = PrayerWidgetSupport.resolveSkyBackgroundRes(context, nextInfo.previousPrayer)
                val progressPercent = (nextInfo.progress * 100f).toInt().coerceIn(0, 100)
                val afterIsha = now >= todaySchedule.ishaMillis
                val nextFardPrayer = if (nextInfo.nextPrayer == PrayerName.SUNRISE) PrayerName.DHUHR else nextInfo.nextPrayer

                val remainingMs = (nextInfo.nextPrayerMillis - now).coerceAtLeast(2_000L)
                val chronometerBase = SystemClock.elapsedRealtime() + remainingMs

                val openPending = createOpenPendingIntent(context)
                val refreshPending = createRefreshPendingIntent(context)

                val highlight = 0xFFFFE38E.toInt()
                val passedDim = 0xFFB0C9BE.toInt()
                val normal = 0xFFF2F7F4.toInt()
                val extraSlots = listOf(
                    Triple(PrayerName.FAJR, R.id.widget_compact_slot_fajr, if (afterIsha) tomorrowSchedule.fajrMillis else todaySchedule.fajrMillis),
                    Triple(PrayerName.DHUHR, R.id.widget_compact_slot_dhuhr, todaySchedule.dhuhrMillis),
                    Triple(PrayerName.ASR, R.id.widget_compact_slot_asr, todaySchedule.asrMillis),
                    Triple(PrayerName.MAGHRIB, R.id.widget_compact_slot_maghrib, todaySchedule.maghribMillis),
                    Triple(PrayerName.ISHA, R.id.widget_compact_slot_isha, todaySchedule.ishaMillis)
                )

                for (appWidgetId in appWidgetIds) {
                    val options = overrideOptions ?: runCatching { appWidgetManager.getAppWidgetOptions(appWidgetId) }.getOrNull()
                    val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)?.takeIf { it > 0 } ?: 250
                    val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 52)?.takeIf { it > 0 } ?: 52
                    val showEmblem = minWidth >= 185
                    val showRefresh = minWidth >= 145
                    val showExtraRow = minHeight >= 90

                    val rv = RemoteViews(context.packageName, R.layout.widget_prayer_times_compact)
                    rv.setInt(R.id.widget_prayer_compact_root, "setBackgroundResource", skyBgRes)
                    rv.setViewVisibility(R.id.widget_prayer_compact_emblem, if (showEmblem) View.VISIBLE else View.GONE)
                    rv.setViewVisibility(R.id.widget_prayer_compact_refresh, if (showRefresh) View.VISIBLE else View.GONE)
                    rv.setViewVisibility(R.id.widget_compact_extra_row, if (showExtraRow) View.VISIBLE else View.GONE)

                    rv.setTextViewText(R.id.widget_prayer_compact_title, titleText)
                    rv.setTextViewText(R.id.widget_prayer_compact_subtitle, subtitleText)
                    rv.setChronometer(R.id.widget_prayer_compact_countdown, chronometerBase, null, true)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        rv.setChronometerCountDown(R.id.widget_prayer_compact_countdown, true)
                    }
                    rv.setProgressBar(R.id.widget_prayer_compact_progress, 100, progressPercent, false)

                    if (showExtraRow) {
                        extraSlots.forEach { (prayer, viewId, millis) ->
                            val isNext = nextFardPrayer == prayer
                            val isPassed = if (afterIsha && prayer == PrayerName.FAJR) {
                                false
                            } else {
                                millis <= now && !isNext
                            }
                            val pLabel = L10n.prayerName(prayer, lang)
                            val displayLabel = if (isPassed) "$pLabel ✓" else pLabel
                            val pTime = L10n.formatSystemTime(context, millis, prefs.timezoneId, lang, compact = true)
                            rv.setTextViewText(viewId, "$displayLabel\n$pTime")
                            rv.setTextColor(
                                viewId,
                                when {
                                    isNext -> highlight
                                    isPassed -> passedDim
                                    else -> normal
                                }
                            )
                        }
                    }

                    rv.setOnClickPendingIntent(R.id.widget_prayer_compact_root, openPending)
                    rv.setOnClickPendingIntent(R.id.widget_prayer_compact_refresh, refreshPending)
                    appWidgetManager.updateAppWidget(appWidgetId, rv)
                }

                val nextRefreshAt = minOf(nextInfo.nextPrayerMillis + 350L, now + 15 * 60_000L)
                scheduleNextRefresh(context, nextRefreshAt)
            }.onFailure {
                runCatching {
                    val openPending = createOpenPendingIntent(context)
                    for (appWidgetId in appWidgetIds) {
                        val rv = RemoteViews(context.packageName, R.layout.widget_prayer_times_compact)
                        rv.setOnClickPendingIntent(R.id.widget_prayer_compact_root, openPending)
                        appWidgetManager.updateAppWidget(appWidgetId, rv)
                    }
                }
            }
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
