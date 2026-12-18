package com.example.domain.prayer

import com.example.domain.model.DailyPrayerSchedule
import java.util.Calendar
import java.util.TimeZone

enum class GoldenTimeType(val key: String) {
    DUHA("duha"),
    LAST_THIRD("last_third"),
    FRIDAY_HOUR("friday_hour")
}

enum class GoldenTimeStatus {
    ACTIVE_NOW,
    UPCOMING_TODAY,
    UPCOMING_LATER
}

data class GoldenTimeWindow(
    val type: GoldenTimeType,
    val startMillis: Long,
    val endMillis: Long,
    val status: GoldenTimeStatus,
    val remainingMillis: Long,
    val progress: Float,
    val peakMillis: Long? = null
)

/**
 * Computes exact prayer-derived Golden Blessed Times windows:
 * 1. Duha Prayer (صلاة الضحى / الأوابين): sunrise + 15m -> dhuhr - 10m (peak ~2/3 across window).
 * 2. Last Third of the Night (الثلث الأخير من الليل): nextFajr - (nightDuration / 3) -> nextFajr.
 * 3. Friday Hour of Response (ساعة الاستجابة يوم الجمعة): last 60 minutes before Friday Maghrib.
 */
object GoldenTimesEngine {

    private const val ONE_DAY_MS = 24L * 3600_000L

    fun evaluate(
        todaySchedule: DailyPrayerSchedule,
        weeklySchedules: List<DailyPrayerSchedule>,
        nowMillis: Long,
        timezoneId: String
    ): List<GoldenTimeWindow> {
        val tz = TimeZone.getTimeZone(timezoneId)
        val tomorrowSchedule = weeklySchedules.getOrNull(1)

        val duhaWindow = computeDuhaWindow(todaySchedule, tomorrowSchedule, nowMillis)
        val lastThirdWindow = computeLastThirdWindow(todaySchedule, tomorrowSchedule, nowMillis)
        val fridayWindow = computeFridayHourWindow(todaySchedule, weeklySchedules, nowMillis, tz)

        return listOf(duhaWindow, lastThirdWindow, fridayWindow)
    }

    fun computeDuhaWindow(
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule?,
        nowMillis: Long
    ): GoldenTimeWindow {
        val todayStart = todaySchedule.sunriseMillis + 15L * 60_000L
        val todayEnd = (todaySchedule.dhuhrMillis - 10L * 60_000L).coerceAtLeast(todayStart + 10L * 60_000L)

        return when {
            nowMillis in todayStart until todayEnd -> {
                val span = (todayEnd - todayStart).coerceAtLeast(1L)
                GoldenTimeWindow(
                    type = GoldenTimeType.DUHA,
                    startMillis = todayStart,
                    endMillis = todayEnd,
                    status = GoldenTimeStatus.ACTIVE_NOW,
                    remainingMillis = (todayEnd - nowMillis).coerceAtLeast(0L),
                    progress = ((nowMillis - todayStart).toFloat() / span.toFloat()).coerceIn(0f, 1f),
                    peakMillis = todayStart + ((span * 2L) / 3L)
                )
            }
            nowMillis < todayStart -> {
                val span = (todayEnd - todayStart).coerceAtLeast(1L)
                GoldenTimeWindow(
                    type = GoldenTimeType.DUHA,
                    startMillis = todayStart,
                    endMillis = todayEnd,
                    status = GoldenTimeStatus.UPCOMING_TODAY,
                    remainingMillis = (todayStart - nowMillis).coerceAtLeast(0L),
                    progress = 0f,
                    peakMillis = todayStart + ((span * 2L) / 3L)
                )
            }
            else -> {
                val nextStart = (tomorrowSchedule?.sunriseMillis ?: (todaySchedule.sunriseMillis + ONE_DAY_MS)) + 15L * 60_000L
                val rawNextEnd = (tomorrowSchedule?.dhuhrMillis ?: (todaySchedule.dhuhrMillis + ONE_DAY_MS)) - 10L * 60_000L
                val nextEnd = rawNextEnd.coerceAtLeast(nextStart + 10L * 60_000L)
                val span = (nextEnd - nextStart).coerceAtLeast(1L)
                GoldenTimeWindow(
                    type = GoldenTimeType.DUHA,
                    startMillis = nextStart,
                    endMillis = nextEnd,
                    status = GoldenTimeStatus.UPCOMING_LATER,
                    remainingMillis = (nextStart - nowMillis).coerceAtLeast(0L),
                    progress = 0f,
                    peakMillis = nextStart + ((span * 2L) / 3L)
                )
            }
        }
    }

    fun computeLastThirdWindow(
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule?,
        nowMillis: Long
    ): GoldenTimeWindow {
        // Check if we are currently inside last night's final third before today's Fajr
        val lastNightStart = todaySchedule.maghribMillis - ONE_DAY_MS
        val lastNightDuration = (todaySchedule.fajrMillis - lastNightStart).coerceAtLeast(3_600_000L)
        val lastNightThirdStart = todaySchedule.fajrMillis - (lastNightDuration / 3L)
        if (nowMillis < todaySchedule.fajrMillis) {
            return if (nowMillis >= lastNightThirdStart) {
                val span = (todaySchedule.fajrMillis - lastNightThirdStart).coerceAtLeast(1L)
                GoldenTimeWindow(
                    type = GoldenTimeType.LAST_THIRD,
                    startMillis = lastNightThirdStart,
                    endMillis = todaySchedule.fajrMillis,
                    status = GoldenTimeStatus.ACTIVE_NOW,
                    remainingMillis = (todaySchedule.fajrMillis - nowMillis).coerceAtLeast(0L),
                    progress = ((nowMillis - lastNightThirdStart).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                )
            } else {
                GoldenTimeWindow(
                    type = GoldenTimeType.LAST_THIRD,
                    startMillis = lastNightThirdStart,
                    endMillis = todaySchedule.fajrMillis,
                    status = GoldenTimeStatus.UPCOMING_TODAY,
                    remainingMillis = (lastNightThirdStart - nowMillis).coerceAtLeast(0L),
                    progress = 0f
                )
            }
        }

        // Otherwise target tonight's last third ending at tomorrow's Fajr
        val tonightMaghrib = todaySchedule.maghribMillis
        val nextFajr = tomorrowSchedule?.fajrMillis ?: (todaySchedule.fajrMillis + ONE_DAY_MS)
        val nightDuration = (nextFajr - tonightMaghrib).coerceAtLeast(3_600_000L)
        val thirdStart = nextFajr - (nightDuration / 3L)

        return if (nowMillis in thirdStart until nextFajr) {
            val span = (nextFajr - thirdStart).coerceAtLeast(1L)
            GoldenTimeWindow(
                type = GoldenTimeType.LAST_THIRD,
                startMillis = thirdStart,
                endMillis = nextFajr,
                status = GoldenTimeStatus.ACTIVE_NOW,
                remainingMillis = (nextFajr - nowMillis).coerceAtLeast(0L),
                progress = ((nowMillis - thirdStart).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            )
        } else {
            GoldenTimeWindow(
                type = GoldenTimeType.LAST_THIRD,
                startMillis = thirdStart,
                endMillis = nextFajr,
                status = GoldenTimeStatus.UPCOMING_TODAY,
                remainingMillis = (thirdStart - nowMillis).coerceAtLeast(0L),
                progress = 0f
            )
        }
    }

    fun computeFridayHourWindow(
        todaySchedule: DailyPrayerSchedule,
        weeklySchedules: List<DailyPrayerSchedule>,
        nowMillis: Long,
        timeZone: TimeZone
    ): GoldenTimeWindow {
        val cal = Calendar.getInstance(timeZone)
        cal.timeInMillis = nowMillis
        val todayDow = cal.get(Calendar.DAY_OF_WEEK)

        // Find the nearest Friday schedule (today if Friday and before Maghrib, else upcoming Friday)
        val matchingFridayFromWeek = weeklySchedules.firstOrNull { sched ->
            val probe = Calendar.getInstance(timeZone).apply { timeInMillis = sched.maghribMillis }
            probe.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY && sched.maghribMillis > nowMillis
        }

        val fridayMaghrib = when {
            matchingFridayFromWeek != null -> matchingFridayFromWeek.maghribMillis
            todayDow == Calendar.FRIDAY && todaySchedule.maghribMillis > nowMillis -> todaySchedule.maghribMillis
            else -> {
                val daysUntilFriday = ((Calendar.FRIDAY - todayDow) + 7) % 7
                val offsetDays = if (daysUntilFriday == 0) 7 else daysUntilFriday
                todaySchedule.maghribMillis + offsetDays * ONE_DAY_MS
            }
        }

        val hourStart = fridayMaghrib - 60L * 60_000L
        val fridayCal = Calendar.getInstance(timeZone).apply { timeInMillis = fridayMaghrib }
        val isSameDay = fridayCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
            fridayCal.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)

        return when {
            nowMillis in hourStart until fridayMaghrib -> {
                val span = (fridayMaghrib - hourStart).coerceAtLeast(1L)
                GoldenTimeWindow(
                    type = GoldenTimeType.FRIDAY_HOUR,
                    startMillis = hourStart,
                    endMillis = fridayMaghrib,
                    status = GoldenTimeStatus.ACTIVE_NOW,
                    remainingMillis = (fridayMaghrib - nowMillis).coerceAtLeast(0L),
                    progress = ((nowMillis - hourStart).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                )
            }
            isSameDay && nowMillis < hourStart -> {
                GoldenTimeWindow(
                    type = GoldenTimeType.FRIDAY_HOUR,
                    startMillis = hourStart,
                    endMillis = fridayMaghrib,
                    status = GoldenTimeStatus.UPCOMING_TODAY,
                    remainingMillis = (hourStart - nowMillis).coerceAtLeast(0L),
                    progress = 0f
                )
            }
            else -> {
                GoldenTimeWindow(
                    type = GoldenTimeType.FRIDAY_HOUR,
                    startMillis = hourStart,
                    endMillis = fridayMaghrib,
                    status = GoldenTimeStatus.UPCOMING_LATER,
                    remainingMillis = (hourStart - nowMillis).coerceAtLeast(0L),
                    progress = 0f
                )
            }
        }
    }

    /**
     * Computes the exact upcoming alarm trigger timestamp for a GoldenTimeType.
     */
    fun nextTriggerMillis(
        type: GoldenTimeType,
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule?,
        nowMillis: Long,
        timezoneId: String
    ): Long {
        val tz = TimeZone.getTimeZone(timezoneId)
        val weekly = listOfNotNull(todaySchedule, tomorrowSchedule)
        val window = when (type) {
            GoldenTimeType.DUHA -> computeDuhaWindow(todaySchedule, tomorrowSchedule, nowMillis)
            GoldenTimeType.LAST_THIRD -> computeLastThirdWindow(todaySchedule, tomorrowSchedule, nowMillis)
            GoldenTimeType.FRIDAY_HOUR -> computeFridayHourWindow(todaySchedule, weekly, nowMillis, tz)
        }
        return if (window.startMillis > nowMillis + 5_000L) {
            window.startMillis
        } else {
            // Currently active or just passed -> schedule next cycle
            when (type) {
                GoldenTimeType.DUHA -> {
                    val nextStart = (tomorrowSchedule?.sunriseMillis ?: (todaySchedule.sunriseMillis + ONE_DAY_MS)) + 15L * 60_000L
                    if (nextStart > nowMillis + 5_000L) nextStart else nowMillis + ONE_DAY_MS
                }
                GoldenTimeType.LAST_THIRD -> {
                    val nextFajr = tomorrowSchedule?.fajrMillis ?: (todaySchedule.fajrMillis + ONE_DAY_MS)
                    val nightDur = (nextFajr - todaySchedule.maghribMillis).coerceAtLeast(3_600_000L)
                    val candidate = nextFajr - (nightDur / 3L)
                    if (candidate > nowMillis + 5_000L) candidate else candidate + ONE_DAY_MS
                }
                GoldenTimeType.FRIDAY_HOUR -> {
                    window.startMillis + 7L * ONE_DAY_MS
                }
            }
        }
    }
}
