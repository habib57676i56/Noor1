package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.prefs.UserPreferences
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.prayer.GoldenTimeType
import com.example.domain.prayer.GoldenTimesEngine
import com.example.security.NoorEncryptedPrefs

data class GoldenTimesReminderConfig(
    val duhaEnabled: Boolean = false,
    val lastThirdEnabled: Boolean = false,
    val fridayHourEnabled: Boolean = false
) {
    fun isEnabled(type: GoldenTimeType): Boolean = when (type) {
        GoldenTimeType.DUHA -> duhaEnabled
        GoldenTimeType.LAST_THIRD -> lastThirdEnabled
        GoldenTimeType.FRIDAY_HOUR -> fridayHourEnabled
    }

    fun toggled(type: GoldenTimeType): GoldenTimesReminderConfig = when (type) {
        GoldenTimeType.DUHA -> copy(duhaEnabled = !duhaEnabled)
        GoldenTimeType.LAST_THIRD -> copy(lastThirdEnabled = !lastThirdEnabled)
        GoldenTimeType.FRIDAY_HOUR -> copy(fridayHourEnabled = !fridayHourEnabled)
    }
}

/**
 * Schedules dynamic, prayer-synced background notifications for the 3 Golden Blessed Times:
 * - Salat al-Duha (exact sunrise + 15m)
 * - Last Third of the Night (exact Maghrib-to-Fajr final third)
 * - Friday Hour of Response (exact 60m before Friday Maghrib)
 */
object GoldenTimesReminderManager {

    private const val PREFS_NAME = "noor_golden_times_prefs"
    const val REQ_GOLDEN_DUHA = 2241
    const val REQ_GOLDEN_LAST_THIRD = 2242
    const val REQ_GOLDEN_FRIDAY_HOUR = 2243

    fun load(context: Context): GoldenTimesReminderConfig {
        val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
        return GoldenTimesReminderConfig(
            duhaEnabled = sp.getBoolean("duha_dynamic_enabled", false),
            lastThirdEnabled = sp.getBoolean("last_third_dynamic_enabled", false),
            fridayHourEnabled = sp.getBoolean("friday_hour_dynamic_enabled", false)
        )
    }

    fun saveAndSchedule(
        context: Context,
        config: GoldenTimesReminderConfig,
        prefs: UserPreferences,
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule?
    ) {
        val sp = NoorEncryptedPrefs.open(context, PREFS_NAME)
        sp.putBoolean("duha_dynamic_enabled", config.duhaEnabled)
        sp.putBoolean("last_third_dynamic_enabled", config.lastThirdEnabled)
        sp.putBoolean("friday_hour_dynamic_enabled", config.fridayHourEnabled)
        scheduleAll(context, prefs, todaySchedule, tomorrowSchedule, config)
    }

    fun scheduleAll(
        context: Context,
        prefs: UserPreferences,
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule?,
        config: GoldenTimesReminderConfig = load(context)
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val lang = prefs.language

        GoldenTimeType.entries.forEach { type ->
            val reqCode = requestCodeFor(type)
            if (config.isEnabled(type)) {
                val triggerMillis = GoldenTimesEngine.nextTriggerMillis(
                    type = type,
                    todaySchedule = todaySchedule,
                    tomorrowSchedule = tomorrowSchedule,
                    nowMillis = now,
                    timezoneId = prefs.timezoneId
                )
                val (title, body) = copyFor(type, lang)
                scheduleAlarm(context, alarmManager, reqCode, triggerMillis, title, body, "golden_${type.key}")
            } else {
                cancelAlarm(context, alarmManager, reqCode)
            }
        }
    }

    private fun requestCodeFor(type: GoldenTimeType): Int = when (type) {
        GoldenTimeType.DUHA -> REQ_GOLDEN_DUHA
        GoldenTimeType.LAST_THIRD -> REQ_GOLDEN_LAST_THIRD
        GoldenTimeType.FRIDAY_HOUR -> REQ_GOLDEN_FRIDAY_HOUR
    }

    fun copyFor(type: GoldenTimeType, lang: AppLanguage): Pair<String, String> = when (type) {
        GoldenTimeType.DUHA -> when (lang) {
            AppLanguage.ARABIC -> "دخل وقت صلاة الضحى المبارك ☀️" to "ركعتان تجزئان عن صدقة كل مفصل — اغتنم نور الضحى"
            AppLanguage.UZBEK -> "Zuho namozi vaqti kirdi ☀️" to "Ikki rakat Zuho namozi har bir bo'g'im sadaqasi o'rniga o'tadi"
            AppLanguage.RUSSIAN -> "Наступило время молитвы Духа ☀️" to "Два ракаата Духа заменяют милостыню за каждый сустав"
            AppLanguage.ENGLISH -> "Blessed Duha Window Opened ☀️" to "Two rak'ahs of Duha suffice as charity for every joint"
        }
        GoldenTimeType.LAST_THIRD -> when (lang) {
            AppLanguage.ARABIC -> "بدأ الثلث الأخير من الليل 🌙" to "وقت النزول الإلهي وإجابة الدعاء — ولو بركعة وتر واستغفار"
            AppLanguage.UZBEK -> "Kechaning so'nggi uchdan bir qismi boshlandi 🌙" to "Duo qabul bo'ladigan muborak vaqt — tahajjud va istig'for ayting"
            AppLanguage.RUSSIAN -> "Началась последняя треть ночи 🌙" to "Благословенное время принятия дуа и ночной молитвы"
            AppLanguage.ENGLISH -> "Last Third of the Night Began 🌙" to "Sacred hour of answered du'a — rise for prayer or istighfar"
        }
        GoldenTimeType.FRIDAY_HOUR -> when (lang) {
            AppLanguage.ARABIC -> "ساعة الاستجابة يوم الجمعة الآن ✨" to "الساعة الأخيرة قبل المغرب — ألحّ في الدعاء والصلاة على النبي ﷺ"
            AppLanguage.UZBEK -> "Juma kuni duo ijobat soati ✨" to "Shomdan oldingi so'nggi soat — ko'p duo va salavot ayting"
            AppLanguage.RUSSIAN -> "Час принятия дуа в пятницу ✨" to "Последний час перед Магрибом — просите Аллаха и шлите салават ﷺ"
            AppLanguage.ENGLISH -> "Friday Hour of Response is Now ✨" to "Final hour before Maghrib — make abundant du'a and salawat ﷺ"
        }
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
        } catch (_: Exception) {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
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
