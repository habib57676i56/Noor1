package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.prefs.UserPreferences
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerName
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.shortcuts.NoorShortcutManager
import com.example.ui.i18n.L10n
import com.example.widgets.PrayerWidgetSupport
import java.util.Calendar
import java.util.TimeZone

/**
 * Manages the persistent, low-priority, battery-friendly Prayer Times Notification Panel.
 * Uses Android's native RemoteViews Chronometer countdown so the remaining time ticks live
 * every second in the status bar / notification shade even when NOOR is completely closed,
 * with zero background CPU wakeups.
 */
object PrayerNotificationController {

    const val CHANNEL_PERSISTENT_PRAYER = "noor_persistent_prayer_bar"
    const val NOTIFICATION_ID_PERSISTENT_PRAYER = 4301
    const val REQ_REFRESH_PERSISTENT = 4302
    private const val REQ_ACTION_QIBLA = 4311
    private const val REQ_ACTION_ADHKAR = 4312
    private const val REQ_ACTION_TASBIH = 4313
    private const val REQ_ACTION_REFRESH = 4314
    const val ACTION_REFRESH_PERSISTENT_PRAYER = "com.example.notifications.ACTION_REFRESH_PERSISTENT_PRAYER"

    private const val COLOR_ACTIVE_GOLD = 0xFFFFE38E.toInt()
    private const val COLOR_PASSED_DIM = 0xFFB0C9BE.toInt()
    private const val COLOR_FUTURE_LIGHT = 0xFFF2F7F4.toInt()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_PERSISTENT_PRAYER,
                "NOOR Prayer Times Bar",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent notification showing living prayer sky, countdown, Hijri date, weather, and quick actions"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    @Volatile
    private var lastPostedSignature: String? = null

    @Volatile
    private var lastPostedUptimeMs: Long = 0L

    fun updateOrCancel(context: Context, prefs: UserPreferences, force: Boolean = false) {
        if (!prefs.persistentPrayerNotificationEnabled) {
            cancel(context)
            return
        }
        if (!NoorNotificationHelper.hasNotificationPermission(context)) return
        ensureChannel(context)

        val now = System.currentTimeMillis()
        val tz = TimeZone.getTimeZone(prefs.timezoneId)
        val lang = prefs.language

        var todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
        var tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }

        var todaySchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, todayCal)
        var tomorrowSchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, tomorrowCal)
        var nextInfo = PrayerTimeCalculator.computeNextPrayer(now, todaySchedule, tomorrowSchedule)

        // Never post a Chronometer whose base is already reached or within < 2s (which immediately ticks into '-00:01')
        if (nextInfo.nextPrayerMillis - now < 2_000L) {
            val advanceMs = now + 2_500L
            todayCal = Calendar.getInstance(tz).apply { timeInMillis = advanceMs }
            tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            todaySchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, todayCal)
            tomorrowSchedule = NoorAlarmScheduler.resolveAccurateSchedule(context, prefs, tomorrowCal)
            nextInfo = PrayerTimeCalculator.computeNextPrayer(advanceMs, todaySchedule, tomorrowSchedule)
        }

        val currentSkyPrayer = nextInfo.previousPrayer
        val skyBgRes = PrayerWidgetSupport.resolveSkyBackgroundRes(context, currentSkyPrayer)
        val weatherShort = PrayerWidgetSupport.resolveWeatherShortLabel(context, lang)
        val progressPercent = (nextInfo.progress * 100f).toInt().coerceIn(0, 100)
        val hijriShort = formatHijriShort(todayCal, prefs.hijriAdjustmentDays, lang)

        val signature = buildString {
            append(todaySchedule.dateKey).append('|')
            append(nextInfo.nextPrayer.name).append('|')
            append(nextInfo.nextPrayerMillis).append('|')
            append(skyBgRes).append('|')
            append(progressPercent / 5).append('|')
            append(weatherShort.orEmpty()).append('|')
            append(hijriShort).append('|')
            append(lang.name).append('|')
            append(prefs.cityNameAr).append('|')
            append(prefs.cityNameEn).append('|')
            append(android.text.format.DateFormat.is24HourFormat(context))
        }
        val elapsedNow = SystemClock.elapsedRealtime()
        if (!force && signature == lastPostedSignature && (elapsedNow - lastPostedUptimeMs) in 0L..12_000L) {
            scheduleNextRefresh(context, nextInfo.nextPrayerMillis + 250L)
            return
        }

        val afterIsha = now >= todaySchedule.ishaMillis
        val fajrDisplayMillis = if (afterIsha) tomorrowSchedule.fajrMillis else todaySchedule.fajrMillis
        val fajrStr = L10n.formatSystemTime(context, fajrDisplayMillis, prefs.timezoneId, lang, compact = true)
        val sunriseStr = L10n.formatSystemTime(context, todaySchedule.sunriseMillis, prefs.timezoneId, lang, compact = true)
        val dhuhrStr = L10n.formatSystemTime(context, todaySchedule.dhuhrMillis, prefs.timezoneId, lang, compact = true)
        val asrStr = L10n.formatSystemTime(context, todaySchedule.asrMillis, prefs.timezoneId, lang, compact = true)
        val maghribStr = L10n.formatSystemTime(context, todaySchedule.maghribMillis, prefs.timezoneId, lang, compact = true)
        val ishaStr = L10n.formatSystemTime(context, todaySchedule.ishaMillis, prefs.timezoneId, lang, compact = true)

        val nextName = L10n.prayerName(nextInfo.nextPrayer, lang)
        val nextTimeStr = L10n.formatSystemTime(context, nextInfo.nextPrayerMillis, prefs.timezoneId, lang, compact = true)
        val cityLabel = if (lang == AppLanguage.ARABIC) prefs.cityNameAr else prefs.cityNameEn
        val nextHeader = when (lang) {
            AppLanguage.ARABIC -> "$nextName · $nextTimeStr · $cityLabel"
            AppLanguage.UZBEK -> "$nextName · $nextTimeStr · $cityLabel"
            AppLanguage.RUSSIAN -> "$nextName · $nextTimeStr · $cityLabel"
            AppLanguage.ENGLISH -> "$nextName · $nextTimeStr · $cityLabel"
        }

        val compactSubtitle = buildCompactSubtitle(
            lang = lang,
            nextName = nextName,
            nextTimeStr = nextTimeStr,
            cityLabel = cityLabel,
            weatherShort = weatherShort,
            progressPercent = progressPercent
        )

        val sunriseLabel = L10n.prayerName(PrayerName.SUNRISE, lang)
        val metaLine = buildList {
            if (hijriShort.isNotBlank()) add(hijriShort)
            add("$sunriseLabel $sunriseStr")
            if (!weatherShort.isNullOrBlank()) add(weatherShort)
        }.joinToString("  ·  ")

        val nextFardPrayer = if (nextInfo.nextPrayer == PrayerName.SUNRISE) PrayerName.DHUHR else nextInfo.nextPrayer
        val remainingMs = (nextInfo.nextPrayerMillis - now).coerceAtLeast(2_000L)
        val chronometerBase = elapsedNow + remainingMs

        val slots = listOf(
            PrayerSlotData(
                prayer = PrayerName.FAJR,
                colId = R.id.notif_col_fajr,
                lblId = R.id.notif_lbl_fajr,
                timeId = R.id.notif_time_fajr,
                timeStr = fajrStr,
                isPassed = if (afterIsha) false else todaySchedule.fajrMillis <= now && nextFardPrayer != PrayerName.FAJR,
                isActive = nextFardPrayer == PrayerName.FAJR
            ),
            PrayerSlotData(
                prayer = PrayerName.DHUHR,
                colId = R.id.notif_col_dhuhr,
                lblId = R.id.notif_lbl_dhuhr,
                timeId = R.id.notif_time_dhuhr,
                timeStr = dhuhrStr,
                isPassed = todaySchedule.dhuhrMillis <= now && nextFardPrayer != PrayerName.DHUHR,
                isActive = nextFardPrayer == PrayerName.DHUHR
            ),
            PrayerSlotData(
                prayer = PrayerName.ASR,
                colId = R.id.notif_col_asr,
                lblId = R.id.notif_lbl_asr,
                timeId = R.id.notif_time_asr,
                timeStr = asrStr,
                isPassed = todaySchedule.asrMillis <= now && nextFardPrayer != PrayerName.ASR,
                isActive = nextFardPrayer == PrayerName.ASR
            ),
            PrayerSlotData(
                prayer = PrayerName.MAGHRIB,
                colId = R.id.notif_col_maghrib,
                lblId = R.id.notif_lbl_maghrib,
                timeId = R.id.notif_time_maghrib,
                timeStr = maghribStr,
                isPassed = todaySchedule.maghribMillis <= now && nextFardPrayer != PrayerName.MAGHRIB,
                isActive = nextFardPrayer == PrayerName.MAGHRIB
            ),
            PrayerSlotData(
                prayer = PrayerName.ISHA,
                colId = R.id.notif_col_isha,
                lblId = R.id.notif_lbl_isha,
                timeId = R.id.notif_time_isha,
                timeStr = ishaStr,
                isPassed = todaySchedule.ishaMillis <= now && nextFardPrayer != PrayerName.ISHA,
                isActive = nextFardPrayer == PrayerName.ISHA
            )
        )

        val compactView = buildRemoteView(
            context = context,
            layoutId = R.layout.notification_prayer_bar_compact,
            lang = lang,
            skyBgRes = skyBgRes,
            nextHeader = nextHeader,
            chronometerBase = chronometerBase,
            progressPercent = progressPercent,
            compactSubtitle = compactSubtitle,
            metaLine = metaLine,
            slots = slots
        )

        val expandedView = buildRemoteView(
            context = context,
            layoutId = R.layout.notification_prayer_bar_expanded,
            lang = lang,
            skyBgRes = skyBgRes,
            nextHeader = nextHeader,
            chronometerBase = chronometerBase,
            progressPercent = progressPercent,
            compactSubtitle = compactSubtitle,
            metaLine = metaLine,
            slots = slots
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NoorShortcutManager.EXTRA_SHORTCUT_ROUTE, NoorShortcutManager.TARGET_PRAYER_TIMES)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_PERSISTENT_PRAYER,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summaryFallback = "${L10n.prayerName(PrayerName.FAJR, lang)} $fajrStr · " +
            "${L10n.prayerName(PrayerName.DHUHR, lang)} $dhuhrStr · " +
            "${L10n.prayerName(PrayerName.ASR, lang)} $asrStr · " +
            "${L10n.prayerName(PrayerName.MAGHRIB, lang)} $maghribStr · " +
            "${L10n.prayerName(PrayerName.ISHA, lang)} $ishaStr"

        val notification = NotificationCompat.Builder(context, CHANNEL_PERSISTENT_PRAYER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(nextHeader)
            .setContentText(summaryFallback)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactView)
            .setCustomBigContentView(expandedView)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_PERSISTENT_PRAYER, notification)
            lastPostedSignature = signature
            lastPostedUptimeMs = elapsedNow
        }

        // Refresh at exact next prayer transition, and also at least every 15 minutes so progress bar stays accurate
        val quarterHourRefresh = now + 15 * 60_000L
        val nextRefreshAt = minOf(nextInfo.nextPrayerMillis + 250L, quarterHourRefresh)
        scheduleNextRefresh(context, nextRefreshAt)
    }

    private data class PrayerSlotData(
        val prayer: PrayerName,
        val colId: Int,
        val lblId: Int,
        val timeId: Int,
        val timeStr: String,
        val isPassed: Boolean,
        val isActive: Boolean
    )

    private fun buildRemoteView(
        context: Context,
        layoutId: Int,
        lang: AppLanguage,
        skyBgRes: Int,
        nextHeader: String,
        chronometerBase: Long,
        progressPercent: Int,
        compactSubtitle: String,
        metaLine: String,
        slots: List<PrayerSlotData>
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, layoutId)
        rv.setInt(R.id.notif_root_bg, "setBackgroundResource", skyBgRes)
        rv.setTextViewText(R.id.notif_next_header, nextHeader)
        rv.setChronometer(R.id.notif_countdown, chronometerBase, null, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            rv.setChronometerCountDown(R.id.notif_countdown, true)
        }
        rv.setProgressBar(R.id.notif_progress_bar, 100, progressPercent, false)

        if (layoutId == R.layout.notification_prayer_bar_expanded) {
            rv.setTextViewText(R.id.notif_meta_line, metaLine)

            slots.forEach { slot ->
                val rawName = L10n.prayerName(slot.prayer, lang)
                val labelText = if (slot.isPassed) "$rawName ✓" else rawName
                rv.setTextViewText(slot.lblId, labelText)
                rv.setTextViewText(slot.timeId, slot.timeStr)

                val textColor = when {
                    slot.isActive -> COLOR_ACTIVE_GOLD
                    slot.isPassed -> COLOR_PASSED_DIM
                    else -> COLOR_FUTURE_LIGHT
                }
                rv.setTextColor(slot.lblId, textColor)
                rv.setTextColor(slot.timeId, textColor)
                rv.setInt(
                    slot.colId,
                    "setBackgroundResource",
                    if (slot.isActive) R.drawable.bg_notif_active_prayer_pill else 0
                )
            }

            // Quick action labels
            val qiblaLabel = when (lang) {
                AppLanguage.ARABIC -> "القبلة"
                AppLanguage.UZBEK -> "Qibla"
                AppLanguage.RUSSIAN -> "Кибла"
                AppLanguage.ENGLISH -> "Qibla"
            }
            val adhkarLabel = when (lang) {
                AppLanguage.ARABIC -> "الأذكار"
                AppLanguage.UZBEK -> "Zikrlar"
                AppLanguage.RUSSIAN -> "Азкары"
                AppLanguage.ENGLISH -> "Adhkar"
            }
            val tasbihLabel = when (lang) {
                AppLanguage.ARABIC -> "التسبيح"
                AppLanguage.UZBEK -> "Tasbeh"
                AppLanguage.RUSSIAN -> "Тасбих"
                AppLanguage.ENGLISH -> "Tasbih"
            }
            val refreshLabel = when (lang) {
                AppLanguage.ARABIC -> "تحديث ↻"
                AppLanguage.UZBEK -> "Yangilash ↻"
                AppLanguage.RUSSIAN -> "Обновить ↻"
                AppLanguage.ENGLISH -> "Refresh ↻"
            }

            rv.setTextViewText(R.id.notif_btn_qibla, qiblaLabel)
            rv.setTextViewText(R.id.notif_btn_adhkar, adhkarLabel)
            rv.setTextViewText(R.id.notif_btn_tasbih, tasbihLabel)
            rv.setTextViewText(R.id.notif_btn_refresh, refreshLabel)

            rv.setOnClickPendingIntent(
                R.id.notif_btn_qibla,
                buildActivityActionIntent(context, REQ_ACTION_QIBLA, NoorShortcutManager.TARGET_QIBLA)
            )
            rv.setOnClickPendingIntent(
                R.id.notif_btn_adhkar,
                buildActivityActionIntent(context, REQ_ACTION_ADHKAR, NoorShortcutManager.TARGET_ADHKAR)
            )
            rv.setOnClickPendingIntent(
                R.id.notif_btn_tasbih,
                buildActivityActionIntent(context, REQ_ACTION_TASBIH, NoorShortcutManager.TARGET_TASBIH)
            )
            val refreshIntent = Intent(context, NoorAlarmReceiver::class.java).apply {
                action = ACTION_REFRESH_PERSISTENT_PRAYER
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                REQ_ACTION_REFRESH,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.notif_btn_refresh, refreshPending)
        } else {
            rv.setTextViewText(R.id.notif_compact_times, compactSubtitle)
        }
        return rv
    }

    private fun buildActivityActionIntent(
        context: Context,
        requestCode: Int,
        shortcutRoute: String
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NoorShortcutManager.EXTRA_SHORTCUT_ROUTE, shortcutRoute)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildCompactSubtitle(
        lang: AppLanguage,
        nextName: String,
        nextTimeStr: String,
        cityLabel: String,
        weatherShort: String?,
        progressPercent: Int
    ): String = buildList {
        when (lang) {
            AppLanguage.ARABIC -> add("القادمة: $nextName الساعة $nextTimeStr")
            AppLanguage.UZBEK -> add("Keyingi: $nextName $nextTimeStr")
            AppLanguage.RUSSIAN -> add("Далее: $nextName в $nextTimeStr")
            AppLanguage.ENGLISH -> add("Next: $nextName at $nextTimeStr")
        }
        if (!weatherShort.isNullOrBlank()) {
            add(weatherShort)
        } else if (cityLabel.isNotBlank()) {
            add(cityLabel)
        }
        add("$progressPercent%")
    }.joinToString("  ·  ")

    private fun formatHijriShort(cal: Calendar, adjustmentDays: Int, lang: AppLanguage): String = runCatching {
        val hijri = HijriCalendarEngine.gregorianToHijri(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            dayAdjustment = adjustmentDays
        )
        val monthIdx = (hijri.month - 1).coerceIn(0, 11)
        val monthName = when (lang) {
            AppLanguage.ARABIC -> hijri.monthNameAr
            AppLanguage.UZBEK -> HijriCalendarEngine.hijriMonthsUz[monthIdx]
            AppLanguage.RUSSIAN -> HijriCalendarEngine.hijriMonthsRu[monthIdx]
            AppLanguage.ENGLISH -> hijri.monthNameEn
        }
        "${hijri.day} $monthName ${hijri.year}"
    }.getOrDefault("")

    private fun scheduleNextRefresh(context: Context, triggerAtMillis: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, NoorAlarmReceiver::class.java).apply {
            action = ACTION_REFRESH_PERSISTENT_PRAYER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_REFRESH_PERSISTENT,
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

    fun cancel(context: Context) {
        lastPostedSignature = null
        lastPostedUptimeMs = 0L
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_PERSISTENT_PRAYER)
        }
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@runCatching
            val intent = Intent(context, NoorAlarmReceiver::class.java).apply {
                action = ACTION_REFRESH_PERSISTENT_PRAYER
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQ_REFRESH_PERSISTENT,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun prayerLabel(prayer: PrayerName, isArabic: Boolean): String = when (prayer) {
        PrayerName.FAJR -> if (isArabic) "الفجر" else "Fajr"
        PrayerName.SUNRISE -> if (isArabic) "الشروق" else "Sunrise"
        PrayerName.DHUHR -> if (isArabic) "الظهر" else "Dhuhr"
        PrayerName.ASR -> if (isArabic) "العصر" else "Asr"
        PrayerName.MAGHRIB -> if (isArabic) "المغرب" else "Maghrib"
        PrayerName.ISHA -> if (isArabic) "العشاء" else "Isha"
    }
}
