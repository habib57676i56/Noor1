package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import java.util.Calendar
import java.util.TimeZone

data class SunnahReminderConfig(
    val kahfFridayEnabled: Boolean = false,
    val kahfHour: Int = 9,
    val kahfMinute: Int = 0,
    val monThuFastingEnabled: Boolean = false,
    val monThuHour: Int = 20,
    val monThuMinute: Int = 30,
    val whiteDaysFastingEnabled: Boolean = false,
    val whiteDaysHour: Int = 20,
    val whiteDaysMinute: Int = 0,
    val duhaPrayerEnabled: Boolean = false,
    val duhaHour: Int = 9,
    val duhaMinute: Int = 30,
    val witrPrayerEnabled: Boolean = false,
    val witrHour: Int = 22,
    val witrMinute: Int = 15,
    val salawatDailyEnabled: Boolean = false,
    val salawatHour: Int = 15,
    val salawatMinute: Int = 30
) {
    val activeCount: Int
        get() = listOf(
            kahfFridayEnabled,
            monThuFastingEnabled,
            whiteDaysFastingEnabled,
            duhaPrayerEnabled,
            witrPrayerEnabled,
            salawatDailyEnabled
        ).count { it }

    val allEnabled: Boolean get() = activeCount == 6
}

/**
 * Smart Sunnah & Islamic Seasons Reminders Manager:
 * - Surah Al-Kahf on Friday
 * - Monday & Thursday Sunnah Fasting (Sunday & Wednesday night eve reminders)
 * - White Days (13th, 14th, 15th Hijri) Fasting (12th, 13th, 14th Hijri eve reminders)
 * - Duha Prayer (Salat al-Awwabin)
 * - Witr Prayer before sleep
 * - Daily Salawat upon Prophet Muhammad ﷺ (with Friday boost)
 */
object SunnahRemindersManager {

    private const val PREFS_NAME = "noor_sunnah_reminders_prefs"

    const val REQ_SUNNAH_KAHF = 2231
    const val REQ_SUNNAH_MON_THU = 2232
    const val REQ_SUNNAH_WHITE_DAYS = 2233
    const val REQ_SUNNAH_DUHA = 2234
    const val REQ_SUNNAH_WITR = 2235
    const val REQ_SUNNAH_SALAWAT = 2236

    fun load(context: Context): SunnahReminderConfig {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return SunnahReminderConfig(
            kahfFridayEnabled = sp.getBoolean("kahf_enabled", false),
            kahfHour = sp.getInt("kahf_hour", 9).coerceIn(0, 23),
            kahfMinute = sp.getInt("kahf_min", 0).coerceIn(0, 59),
            monThuFastingEnabled = sp.getBoolean("monthu_enabled", false),
            monThuHour = sp.getInt("monthu_hour", 20).coerceIn(0, 23),
            monThuMinute = sp.getInt("monthu_min", 30).coerceIn(0, 59),
            whiteDaysFastingEnabled = sp.getBoolean("whitedays_enabled", false),
            whiteDaysHour = sp.getInt("whitedays_hour", 20).coerceIn(0, 23),
            whiteDaysMinute = sp.getInt("whitedays_min", 0).coerceIn(0, 59),
            duhaPrayerEnabled = sp.getBoolean("duha_enabled", false),
            duhaHour = sp.getInt("duha_hour", 9).coerceIn(0, 23),
            duhaMinute = sp.getInt("duha_min", 30).coerceIn(0, 59),
            witrPrayerEnabled = sp.getBoolean("witr_enabled", false),
            witrHour = sp.getInt("witr_hour", 22).coerceIn(0, 23),
            witrMinute = sp.getInt("witr_min", 15).coerceIn(0, 59),
            salawatDailyEnabled = sp.getBoolean("salawat_enabled", false),
            salawatHour = sp.getInt("salawat_hour", 15).coerceIn(0, 23),
            salawatMinute = sp.getInt("salawat_min", 30).coerceIn(0, 59)
        )
    }

    fun saveAndSchedule(
        context: Context,
        config: SunnahReminderConfig,
        lang: AppLanguage,
        hijriAdjustmentDays: Int = 0
    ) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putBoolean("kahf_enabled", config.kahfFridayEnabled)
            .putInt("kahf_hour", config.kahfHour)
            .putInt("kahf_min", config.kahfMinute)
            .putBoolean("monthu_enabled", config.monThuFastingEnabled)
            .putInt("monthu_hour", config.monThuHour)
            .putInt("monthu_min", config.monThuMinute)
            .putBoolean("whitedays_enabled", config.whiteDaysFastingEnabled)
            .putInt("whitedays_hour", config.whiteDaysHour)
            .putInt("whitedays_min", config.whiteDaysMinute)
            .putBoolean("duha_enabled", config.duhaPrayerEnabled)
            .putInt("duha_hour", config.duhaHour)
            .putInt("duha_min", config.duhaMinute)
            .putBoolean("witr_enabled", config.witrPrayerEnabled)
            .putInt("witr_hour", config.witrHour)
            .putInt("witr_min", config.witrMinute)
            .putBoolean("salawat_enabled", config.salawatDailyEnabled)
            .putInt("salawat_hour", config.salawatHour)
            .putInt("salawat_min", config.salawatMinute)
            .apply()

        scheduleAll(context, config, lang, hijriAdjustmentDays)
    }

    fun scheduleAll(
        context: Context,
        config: SunnahReminderConfig = load(context),
        lang: AppLanguage = AppLanguage.ARABIC,
        hijriAdjustmentDays: Int = 0
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val tz = TimeZone.getDefault()

        // 1. Friday Surah Al-Kahf
        if (config.kahfFridayEnabled) {
            val trigger = computeNextWeekdayTriggerMillis(
                targetDaysOfWeek = setOf(Calendar.FRIDAY),
                hour = config.kahfHour,
                minute = config.kahfMinute,
                nowMillis = now,
                timeZone = tz
            )
            val (t, b) = copyFor("kahf", lang)
            scheduleAlarm(context, alarmManager, REQ_SUNNAH_KAHF, trigger, t, b, "sunnah_kahf")
        } else {
            cancelAlarm(context, alarmManager, REQ_SUNNAH_KAHF)
        }

        // 2. Monday & Thursday Fasting (reminds Sunday & Wednesday evenings)
        if (config.monThuFastingEnabled) {
            val trigger = computeNextWeekdayTriggerMillis(
                targetDaysOfWeek = setOf(Calendar.SUNDAY, Calendar.WEDNESDAY),
                hour = config.monThuHour,
                minute = config.monThuMinute,
                nowMillis = now,
                timeZone = tz
            )
            val (t, b) = copyFor("mon_thu", lang)
            scheduleAlarm(context, alarmManager, REQ_SUNNAH_MON_THU, trigger, t, b, "sunnah_mon_thu")
        } else {
            cancelAlarm(context, alarmManager, REQ_SUNNAH_MON_THU)
        }

        // 3. White Days Fasting (13th, 14th, 15th Hijri -> reminds eve: 12th, 13th, 14th Hijri)
        if (config.whiteDaysFastingEnabled) {
            val trigger = computeNextWhiteDaysEveTriggerMillis(
                hour = config.whiteDaysHour,
                minute = config.whiteDaysMinute,
                hijriAdjustmentDays = hijriAdjustmentDays,
                nowMillis = now,
                timeZone = tz
            )
            val (t, b) = copyFor("white_days", lang)
            scheduleAlarm(context, alarmManager, REQ_SUNNAH_WHITE_DAYS, trigger, t, b, "sunnah_white_days")
        } else {
            cancelAlarm(context, alarmManager, REQ_SUNNAH_WHITE_DAYS)
        }

        // 4. Duha Prayer (Daily)
        if (config.duhaPrayerEnabled) {
            val trigger = NoorAlarmScheduler.computeNextTriggerMillis(config.duhaHour, config.duhaMinute, now, tz)
            val (t, b) = copyFor("duha", lang)
            scheduleAlarm(context, alarmManager, REQ_SUNNAH_DUHA, trigger, t, b, "sunnah_duha")
        } else {
            cancelAlarm(context, alarmManager, REQ_SUNNAH_DUHA)
        }

        // 5. Witr Prayer (Daily Night)
        if (config.witrPrayerEnabled) {
            val trigger = NoorAlarmScheduler.computeNextTriggerMillis(config.witrHour, config.witrMinute, now, tz)
            val (t, b) = copyFor("witr", lang)
            scheduleAlarm(context, alarmManager, REQ_SUNNAH_WITR, trigger, t, b, "sunnah_witr")
        } else {
            cancelAlarm(context, alarmManager, REQ_SUNNAH_WITR)
        }

        // 6. Salawat upon Prophet Muhammad ﷺ (Daily)
        if (config.salawatDailyEnabled) {
            val trigger = NoorAlarmScheduler.computeNextTriggerMillis(config.salawatHour, config.salawatMinute, now, tz)
            val (t, b) = copyFor("salawat", lang)
            scheduleAlarm(context, alarmManager, REQ_SUNNAH_SALAWAT, trigger, t, b, "sunnah_salawat")
        } else {
            cancelAlarm(context, alarmManager, REQ_SUNNAH_SALAWAT)
        }
    }

    /**
     * Deterministic next trigger for one or more days of week (e.g. Friday, or Sunday+Wednesday).
     */
    fun computeNextWeekdayTriggerMillis(
        targetDaysOfWeek: Set<Int>,
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (offset in 0..7) {
            val probe = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
            if (probe.get(Calendar.DAY_OF_WEEK) in targetDaysOfWeek && probe.timeInMillis > nowMillis + 5_000L) {
                return probe.timeInMillis
            }
        }
        cal.add(Calendar.DAY_OF_MONTH, 7)
        return cal.timeInMillis
    }

    /**
     * Deterministic next trigger for the eve of the White Days (Hijri days 12, 13, 14 -> fasting 13, 14, 15).
     */
    fun computeNextWhiteDaysEveTriggerMillis(
        hour: Int,
        minute: Int,
        hijriAdjustmentDays: Int = 0,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val base = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (offset in 0..35) {
            val probe = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
            if (probe.timeInMillis <= nowMillis + 5_000L) continue
            val hijri = HijriCalendarEngine.gregorianToHijri(
                year = probe.get(Calendar.YEAR),
                month = probe.get(Calendar.MONTH) + 1,
                day = probe.get(Calendar.DAY_OF_MONTH),
                dayAdjustment = hijriAdjustmentDays
            )
            // Skip Ramadan (month 9, already obligatory fast) and remind eve of 13/14/15 (Hijri days 12, 13, 14)
            if (hijri.month != 9 && hijri.day in 12..14) {
                return probe.timeInMillis
            }
        }
        base.add(Calendar.DAY_OF_MONTH, 15)
        return base.timeInMillis
    }

    fun copyFor(key: String, lang: AppLanguage): Pair<String, String> = when (key) {
        "kahf" -> if (lang == AppLanguage.ARABIC) {
            "نور الجمعة · سورة الكهف ✨" to "من قرأ سورة الكهف في يوم الجمعة أضاء له من النور ما بين الجمعتين"
        } else {
            "Friday Light · Surah Al-Kahf ✨" to "Recite Surah Al-Kahf today for illumination between the two Fridays"
        }
        "mon_thu" -> if (lang == AppLanguage.ARABIC) {
            "تذكير صيام غدٍ · الاثنين أو الخميس 🌙" to "تُعرض الأعمال يوم الاثنين والخميس — انوِ الصيام وتهيأ للسحور"
        } else {
            "Tomorrow's Sunnah Fast · Mon/Thu 🌙" to "Deeds are presented on Mondays & Thursdays — intend your Sunnah fast tonight"
        }
        "white_days" -> if (lang == AppLanguage.ARABIC) {
            "تذكير صيام الأيام البيض (١٣–١٥ هجري) 🌕" to "غداً من الأيام البيض المباركة — صيام ثلاثة أيام من كل شهر كصيام الدهر"
        } else {
            "White Days Fasting Eve (13–15 Hijri) 🌕" to "Tomorrow is a blessed White Day — fasting 3 days each month equals fasting all year"
        }
        "duha" -> if (lang == AppLanguage.ARABIC) {
            "وقت صلاة الضحى · صلاة الأوابين ☀️" to "يُجزئ عن صدقة ٣٦٠ مفصلاً ركعتان يركعهما العبد من الضحى (صحيح مسلم)"
        } else {
            "Duha Prayer Time ☀️" to "Two Rak'ahs of Duha suffice as charity for every joint (Sahih Muslim)"
        }
        "witr" -> if (lang == AppLanguage.ARABIC) {
            "تذكير صلاة الوتر قبل النوم 🌌" to "اجعلوا آخر صلاتكم بالليل وتراً — ولو بركعة واحدة ومناجاة خاشعة"
        } else {
            "Witr Prayer Reminder 🌌" to "Make Witr the last of your night prayers before sleeping"
        }
        else -> if (lang == AppLanguage.ARABIC) {
            "أكثروا من الصلاة على النبي ﷺ 🕌" to "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ — من صلى عليّ واحدة صلى الله عليه بها عشراً"
        } else {
            "Send Salawat Upon Prophet Muhammad ﷺ 🕌" to "Allahumma salli wa sallim ala Nabiyyina Muhammad — 10 blessings for each one"
        }
    }

    fun sendTestSunnahNotification(context: Context, key: String, lang: AppLanguage) {
        val (title, body) = copyFor(key, lang)
        NoorNotificationHelper.showNotification(
            context = context,
            notificationId = 4100 + key.hashCode().and(0xFF),
            channelId = NoorNotificationHelper.CHANNEL_REMINDER,
            title = title,
            body = body,
            silentBecauseAdhanPlays = false
        )
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String,
        reminderType: String
    ) {
        val intent = Intent(context, NoorAlarmReceiver::class.java).apply {
            putExtra(NoorAlarmScheduler.EXTRA_TITLE, title)
            putExtra(NoorAlarmScheduler.EXTRA_BODY, body)
            putExtra(NoorAlarmScheduler.EXTRA_CHANNEL, NoorNotificationHelper.CHANNEL_REMINDER)
            putExtra(NoorAlarmScheduler.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(NoorAlarmScheduler.EXTRA_IS_EXACT_PRAYER, false)
            putExtra(NoorAlarmScheduler.EXTRA_REMINDER_TYPE, reminderType)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, NoorAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }
}
