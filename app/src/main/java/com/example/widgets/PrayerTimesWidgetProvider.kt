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
 * Interactive, Freely Resizable Liquid Glass Home Screen Widget displaying:
 * - Current Hijri Date + City
 * - Next upcoming prayer + exact time + Live Chronometer countdown + Current prayer period
 * - All 5 daily prayer times (Fajr, Dhuhr, Asr, Maghrib, Isha) with active frosted glow
 * - Updates synchronously via updateAppWidget() on drop/resize so OEM launchers never show widget errors
 */
class PrayerTimesWidgetProvider : AppWidgetProvider() {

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
        private const val REQ_OPEN_WIDGET = 6101
        private const val REQ_REFRESH_BTN = 6102
        private const val REQ_REFRESH_WIDGET = 6103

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
            val provider = ComponentName(context, PrayerTimesWidgetProvider::class.java)
            return runCatching { mgr.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        }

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

        private fun createOpenPendingIntent(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context,
                REQ_OPEN_WIDGET,
                buildOpenAppIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        private fun createRefreshPendingIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                REQ_REFRESH_BTN,
                Intent(context, PrayerTimesWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_WIDGET
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        private fun createShortcutPendingIntent(
            context: Context,
            requestCode: Int,
            targetRoute: String
        ): PendingIntent =
            PendingIntent.getActivity(
                context,
                requestCode,
                Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(context, MainActivity::class.java)
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(NoorShortcutManager.EXTRA_SHORTCUT_ROUTE, targetRoute)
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
                val weatherLabel = PrayerWidgetSupport.resolveWeatherShortLabel(context, lang)
                val sunriseLabel = L10n.prayerName(PrayerName.SUNRISE, lang)
                val sunriseText = L10n.formatSystemTime(context, todaySchedule.sunriseMillis, prefs.timezoneId, lang, compact = true)
                val dateLine = buildList {
                    add(HijriCalendarEngine.formatHijri(hijri, lang))
                    add("$sunriseLabel $sunriseText")
                    add(cityLabel)
                    if (!weatherLabel.isNullOrBlank()) add(weatherLabel)
                }.joinToString(" · ")
                val skyBgRes = PrayerWidgetSupport.resolveSkyBackgroundRes(context, nextInfo.previousPrayer)
                val progressPercent = (nextInfo.progress * 100f).toInt().coerceIn(0, 100)

                val nextName = L10n.prayerName(nextInfo.nextPrayer, lang)
                val nextTimeText = L10n.formatSystemTime(
                    context,
                    nextInfo.nextPrayerMillis,
                    prefs.timezoneId,
                    prefs.language,
                    compact = false
                )
                val currentPeriod = resolveCurrentPrayerPeriod(now, todaySchedule, lang)
                val nextPrefix = L10n.pick(lang, "القادمة:", "Next:", "Keyingi:", "Далее:")
                val fullNextBanner = "$nextPrefix $nextName ($nextTimeText) · $currentPeriod"
                val compactNextBanner = "$nextName · $nextTimeText"

                val remainingMs = (nextInfo.nextPrayerMillis - now).coerceAtLeast(2_000L)
                val chronometerBase = SystemClock.elapsedRealtime() + remainingMs

                val openPending = createOpenPendingIntent(context)
                val refreshPending = createRefreshPendingIntent(context)
                val qiblaPending = createShortcutPendingIntent(context, 6111, NoorShortcutManager.TARGET_QIBLA)
                val adhkarPending = createShortcutPendingIntent(context, 6112, NoorShortcutManager.TARGET_ADHKAR)
                val tasbihPending = createShortcutPendingIntent(context, 6113, NoorShortcutManager.TARGET_TASBIH)

                val afterIsha = now >= todaySchedule.ishaMillis
                val nextFardPrayer = if (nextInfo.nextPrayer == PrayerName.SUNRISE) PrayerName.DHUHR else nextInfo.nextPrayer

                val highlight = 0xFFFFE38E.toInt()
                val passedDim = 0xFFB0C9BE.toInt()
                val normal = 0xFFF2F7F4.toInt()
                val prayerSlots = listOf(
                    Triple(PrayerName.FAJR, R.id.widget_active_bg_fajr, R.id.widget_lbl_fajr to R.id.widget_time_fajr),
                    Triple(PrayerName.DHUHR, R.id.widget_active_bg_dhuhr, R.id.widget_lbl_dhuhr to R.id.widget_time_dhuhr),
                    Triple(PrayerName.ASR, R.id.widget_active_bg_asr, R.id.widget_lbl_asr to R.id.widget_time_asr),
                    Triple(PrayerName.MAGHRIB, R.id.widget_active_bg_maghrib, R.id.widget_lbl_maghrib to R.id.widget_time_maghrib),
                    Triple(PrayerName.ISHA, R.id.widget_active_bg_isha, R.id.widget_lbl_isha to R.id.widget_time_isha)
                )
                val prayerMillisMap = mapOf(
                    PrayerName.FAJR to (if (afterIsha) tomorrowSchedule.fajrMillis else todaySchedule.fajrMillis),
                    PrayerName.DHUHR to todaySchedule.dhuhrMillis,
                    PrayerName.ASR to todaySchedule.asrMillis,
                    PrayerName.MAGHRIB to todaySchedule.maghribMillis,
                    PrayerName.ISHA to todaySchedule.ishaMillis
                )

                val qiblaText = L10n.pick(lang, "القبلة", "Qibla", "Qibla", "Кибла")
                val adhkarText = L10n.pick(lang, "الأذكار", "Adhkar", "Zikrlar", "Азкары")
                val tasbihText = L10n.pick(lang, "التسبيح", "Tasbih", "Tasbeh", "Тасбих")

                for (appWidgetId in appWidgetIds) {
                    val options = overrideOptions ?: runCatching { appWidgetManager.getAppWidgetOptions(appWidgetId) }.getOrNull()
                    val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)?.takeIf { it > 0 } ?: 250
                    val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)?.takeIf { it > 0 } ?: 110
                    val isSingleRowHeight = minHeight < 86
                    val isVeryNarrow = minWidth < 180
                    val showQuickActions = minHeight >= 145 && minWidth >= 190

                    val rv = RemoteViews(context.packageName, R.layout.widget_prayer_times)
                    rv.setInt(R.id.widget_prayer_root, "setBackgroundResource", skyBgRes)
                    rv.setViewVisibility(
                        R.id.widget_prayer_header_row,
                        if (isSingleRowHeight && isVeryNarrow) View.GONE else View.VISIBLE
                    )
                    rv.setViewVisibility(R.id.widget_prayer_emblem, if (isVeryNarrow) View.GONE else View.VISIBLE)
                    rv.setViewVisibility(R.id.widget_prayer_refresh, if (isVeryNarrow && isSingleRowHeight) View.GONE else View.VISIBLE)
                    rv.setViewVisibility(R.id.widget_prayer_progress, if (isSingleRowHeight) View.GONE else View.VISIBLE)
                    rv.setViewVisibility(R.id.widget_prayer_divider, if (isSingleRowHeight) View.GONE else View.VISIBLE)
                    rv.setViewVisibility(R.id.widget_prayer_slots_row, if (isSingleRowHeight) View.GONE else View.VISIBLE)
                    rv.setViewVisibility(R.id.widget_prayer_actions_row, if (showQuickActions) View.VISIBLE else View.GONE)

                    rv.setTextViewText(R.id.widget_prayer_date, dateLine)
                    rv.setTextViewText(
                        R.id.widget_prayer_next_title,
                        if (isSingleRowHeight || isVeryNarrow) compactNextBanner else fullNextBanner
                    )
                    rv.setChronometer(R.id.widget_prayer_countdown, chronometerBase, null, true)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        rv.setChronometerCountDown(R.id.widget_prayer_countdown, true)
                    }
                    rv.setProgressBar(R.id.widget_prayer_progress, 100, progressPercent, false)

                    prayerSlots.forEach { (prayer, activeBgId, labelTimeIds) ->
                        val (lblId, timeId) = labelTimeIds
                        val isNext = nextFardPrayer == prayer
                        val millis = prayerMillisMap[prayer] ?: todaySchedule.fajrMillis
                        val isPassed = if (afterIsha && prayer == PrayerName.FAJR) {
                            false
                        } else {
                            millis <= now && !isNext
                        }
                        val rawName = L10n.prayerName(prayer, lang)
                        rv.setTextViewText(lblId, if (isPassed) "$rawName ✓" else rawName)
                        rv.setTextViewText(
                            timeId,
                            L10n.formatSystemTime(context, millis, prefs.timezoneId, prefs.language, compact = true)
                        )
                        val color = when {
                            isNext -> highlight
                            isPassed -> passedDim
                            else -> normal
                        }
                        rv.setTextColor(lblId, color)
                        rv.setTextColor(timeId, color)
                        rv.setViewVisibility(activeBgId, if (isNext) View.VISIBLE else View.GONE)
                    }

                    if (showQuickActions) {
                        rv.setTextViewText(R.id.widget_prayer_btn_qibla, qiblaText)
                        rv.setTextViewText(R.id.widget_prayer_btn_adhkar, adhkarText)
                        rv.setTextViewText(R.id.widget_prayer_btn_tasbih, tasbihText)
                        rv.setOnClickPendingIntent(R.id.widget_prayer_btn_qibla, qiblaPending)
                        rv.setOnClickPendingIntent(R.id.widget_prayer_btn_adhkar, adhkarPending)
                        rv.setOnClickPendingIntent(R.id.widget_prayer_btn_tasbih, tasbihPending)
                    }

                    rv.setOnClickPendingIntent(R.id.widget_prayer_root, openPending)
                    rv.setOnClickPendingIntent(R.id.widget_prayer_refresh, refreshPending)
                    appWidgetManager.updateAppWidget(appWidgetId, rv)
                }

                val nextRefreshAt = minOf(nextInfo.nextPrayerMillis + 350L, now + 15 * 60_000L)
                scheduleNextRefresh(context, nextRefreshAt)
            }.onFailure {
                runCatching {
                    val openPending = createOpenPendingIntent(context)
                    for (appWidgetId in appWidgetIds) {
                        val rv = RemoteViews(context.packageName, R.layout.widget_prayer_times)
                        rv.setOnClickPendingIntent(R.id.widget_prayer_root, openPending)
                        appWidgetManager.updateAppWidget(appWidgetId, rv)
                    }
                }
            }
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
