package com.example.data.analytics

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class AppOpenSessionRecord(
    val openedAtMs: Long,
    val durationSec: Long,
    val isColdStart: Boolean,
    val gapSincePreviousMs: Long
)

data class OpenChronicleSnapshot(
    val sessions: List<AppOpenSessionRecord> = emptyList(),
    val hourCounts: IntArray = IntArray(24),
    val weekdayCounts: IntArray = IntArray(7), // Calendar.SUNDAY(1)-1 .. SATURDAY(7)-1
    val totalLifetimeOpens: Long = 0L,
    val firstEverOpenMs: Long = 0L,
    val longestSessionSec: Long = 0L,
    val activeSessionStartedMs: Long = 0L,
    val avgDurationSec: Long = 0L,
    val avgReturnGapMs: Long = 0L,
    val coldStartCount: Int = 0
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is OpenChronicleSnapshot) return false
        return sessions == other.sessions &&
            hourCounts.contentEquals(other.hourCounts) &&
            weekdayCounts.contentEquals(other.weekdayCounts) &&
            totalLifetimeOpens == other.totalLifetimeOpens &&
            firstEverOpenMs == other.firstEverOpenMs &&
            longestSessionSec == other.longestSessionSec &&
            activeSessionStartedMs == other.activeSessionStartedMs
    }

    override fun hashCode(): Int =
        (totalLifetimeOpens * 31L + activeSessionStartedMs).toInt()
}

/**
 * Tracks real app foreground opens, session durations, return gaps, and exact hour/weekday
 * histograms strictly from Android Activity lifecycle callbacks. Zero mock or synthetic data.
 */
object AppOpenChronicleTracker {

    private const val PREFS_NAME = "noor_open_chronicle"
    private const val KEY_SESSIONS = "sessions_v1"
    private const val KEY_HOURS = "hour_counts_v1"
    private const val KEY_WEEKDAYS = "weekday_counts_v1"
    private const val KEY_TOTAL_OPENS = "total_opens_v1"
    private const val KEY_FIRST_OPEN = "first_open_v1"
    private const val KEY_LONGEST_SEC = "longest_sec_v1"
    private const val MAX_RETAINED_SESSIONS = 120
    private const val MIN_GAP_TO_RECORD_MS = 2_500L

    @Volatile
    private var processStarted = false

    @Volatile
    private var activeStartMs = 0L

    @Volatile
    private var loaded = false

    private val lock = Any()
    private val _snapshot = MutableStateFlow(OpenChronicleSnapshot())
    val snapshot: StateFlow<OpenChronicleSnapshot> = _snapshot.asStateFlow()

    fun ensureLoaded(context: Context) {
        synchronized(lock) {
            if (!loaded) {
                loadLocked(context.applicationContext)
                loaded = true
            }
        }
    }

    fun recordAppForeground(context: Context) {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            val appCtx = context.applicationContext
            if (!loaded) {
                loadLocked(appCtx)
                loaded = true
            }
            // Ignore instant recreation / rotation bounce within 2.5s
            if (activeStartMs > 0L && (now - activeStartMs) < MIN_GAP_TO_RECORD_MS) {
                return
            }
            val current = _snapshot.value
            val lastOpen = current.sessions.firstOrNull()?.openedAtMs ?: 0L
            // Ignore rapid duplicate resume within 2.5s when already tracked
            if (lastOpen > 0L && (now - lastOpen) < MIN_GAP_TO_RECORD_MS) {
                activeStartMs = lastOpen
                return
            }

            val isCold = !processStarted
            processStarted = true
            activeStartMs = now

            val gap = if (lastOpen > 0L) (now - lastOpen).coerceAtLeast(0L) else 0L
            val newSession = AppOpenSessionRecord(
                openedAtMs = now,
                durationSec = 0L,
                isColdStart = isCold,
                gapSincePreviousMs = gap
            )
            val updatedSessions = (listOf(newSession) + current.sessions).take(MAX_RETAINED_SESSIONS)

            val cal = Calendar.getInstance().apply { timeInMillis = now }
            val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            val weekday = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)

            val newHours = current.hourCounts.copyOf().also { it[hour]++ }
            val newWeekdays = current.weekdayCounts.copyOf().also { it[weekday]++ }
            val totalOpens = current.totalLifetimeOpens + 1L
            val firstOpen = if (current.firstEverOpenMs > 0L) current.firstEverOpenMs else now

            val snap = buildSnapshot(
                sessions = updatedSessions,
                hourCounts = newHours,
                weekdayCounts = newWeekdays,
                totalLifetimeOpens = totalOpens,
                firstEverOpenMs = firstOpen,
                longestSessionSec = current.longestSessionSec,
                activeStart = activeStartMs
            )
            _snapshot.value = snap
            persistLocked(appCtx, snap)
        }
    }

    fun recordAppBackground(context: Context) {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            if (activeStartMs <= 0L) return
            val appCtx = context.applicationContext
            if (!loaded) {
                loadLocked(appCtx)
                loaded = true
            }
            val durationSec = TimeUnit.MILLISECONDS.toSeconds((now - activeStartMs).coerceAtLeast(0L))
            val current = _snapshot.value
            val started = activeStartMs
            activeStartMs = 0L

            if (current.sessions.isEmpty()) return
            val head = current.sessions.first()
            val updatedHead = if (head.openedAtMs == started) {
                head.copy(durationSec = maxOf(head.durationSec, durationSec))
            } else {
                head
            }
            val updatedSessions = listOf(updatedHead) + current.sessions.drop(1)
            val longest = maxOf(current.longestSessionSec, updatedHead.durationSec)

            val snap = buildSnapshot(
                sessions = updatedSessions,
                hourCounts = current.hourCounts,
                weekdayCounts = current.weekdayCounts,
                totalLifetimeOpens = current.totalLifetimeOpens,
                firstEverOpenMs = current.firstEverOpenMs,
                longestSessionSec = longest,
                activeStart = 0L
            )
            _snapshot.value = snap
            persistLocked(appCtx, snap)
        }
    }

    fun clearHistory(context: Context) {
        synchronized(lock) {
            val appCtx = context.applicationContext
            activeStartMs = 0L
            val empty = OpenChronicleSnapshot()
            _snapshot.value = empty
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
    }

    private fun buildSnapshot(
        sessions: List<AppOpenSessionRecord>,
        hourCounts: IntArray,
        weekdayCounts: IntArray,
        totalLifetimeOpens: Long,
        firstEverOpenMs: Long,
        longestSessionSec: Long,
        activeStart: Long
    ): OpenChronicleSnapshot {
        val finishedDurations = sessions.map { it.durationSec }.filter { it > 0L }
        val avgDur = if (finishedDurations.isNotEmpty()) finishedDurations.average().toLong() else 0L
        val validGaps = sessions.map { it.gapSincePreviousMs }.filter { it > 0L }
        val avgGap = if (validGaps.isNotEmpty()) validGaps.average().toLong() else 0L
        val coldCount = sessions.count { it.isColdStart }
        return OpenChronicleSnapshot(
            sessions = sessions,
            hourCounts = hourCounts,
            weekdayCounts = weekdayCounts,
            totalLifetimeOpens = totalLifetimeOpens,
            firstEverOpenMs = firstEverOpenMs,
            longestSessionSec = longestSessionSec,
            activeSessionStartedMs = activeStart,
            avgDurationSec = avgDur,
            avgReturnGapMs = avgGap,
            coldStartCount = coldCount
        )
    }

    private fun loadLocked(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawSessions = prefs.getString(KEY_SESSIONS, "").orEmpty()
        val sessions = rawSessions.split(";").mapNotNull { chunk ->
            val parts = chunk.split("|")
            if (parts.size < 4) return@mapNotNull null
            val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
            val dur = parts[1].toLongOrNull() ?: 0L
            val cold = parts[2] == "1"
            val gap = parts[3].toLongOrNull() ?: 0L
            AppOpenSessionRecord(ts, dur, cold, gap)
        }.sortedByDescending { it.openedAtMs }

        val hours = parseIntArray(prefs.getString(KEY_HOURS, ""), 24)
        val weekdays = parseIntArray(prefs.getString(KEY_WEEKDAYS, ""), 7)
        val total = prefs.getLong(KEY_TOTAL_OPENS, sessions.size.toLong())
        val first = prefs.getLong(KEY_FIRST_OPEN, sessions.lastOrNull()?.openedAtMs ?: 0L)
        val longest = prefs.getLong(KEY_LONGEST_SEC, sessions.maxOfOrNull { it.durationSec } ?: 0L)

        _snapshot.value = buildSnapshot(
            sessions = sessions,
            hourCounts = hours,
            weekdayCounts = weekdays,
            totalLifetimeOpens = total,
            firstEverOpenMs = first,
            longestSessionSec = longest,
            activeStart = activeStartMs
        )
    }

    private fun persistLocked(context: Context, snap: OpenChronicleSnapshot) {
        val serializedSessions = snap.sessions.joinToString(";") { s ->
            "${s.openedAtMs}|${s.durationSec}|${if (s.isColdStart) 1 else 0}|${s.gapSincePreviousMs}"
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SESSIONS, serializedSessions)
            .putString(KEY_HOURS, snap.hourCounts.joinToString(","))
            .putString(KEY_WEEKDAYS, snap.weekdayCounts.joinToString(","))
            .putLong(KEY_TOTAL_OPENS, snap.totalLifetimeOpens)
            .putLong(KEY_FIRST_OPEN, snap.firstEverOpenMs)
            .putLong(KEY_LONGEST_SEC, snap.longestSessionSec)
            .apply()
    }

    private fun parseIntArray(raw: String?, expectedSize: Int): IntArray {
        val out = IntArray(expectedSize)
        if (raw.isNullOrBlank()) return out
        raw.split(",").forEachIndexed { idx, value ->
            if (idx < expectedSize) {
                out[idx] = value.toIntOrNull()?.coerceAtLeast(0) ?: 0
            }
        }
        return out
    }
}
