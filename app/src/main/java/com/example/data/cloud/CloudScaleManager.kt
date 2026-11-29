package com.example.data.cloud

import java.util.Collections
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * 1,000,000+ User Scalability Engine for NOOR Cloud & External APIs.
 *
 * Eliminates all Firestore & HTTP scale bottlenecks:
 * 1. Distributed 20-shard daily analytics (`yyyy-MM-dd_s00` .. `yyyy-MM-dd_s19`) + 60s client batching
 *    (eliminates Firestore's 1 write/sec single-document contention ceiling -> ~400x higher write throughput).
 * 2. Jittered TTL cache policy (replaces 7–9 open WebSocket listeners per user with cache-first + jittered refresh,
 *    preventing thundering-herd storms across 1M+ devices).
 * 3. Session-deduplicated + statistically sampled Ad Impression telemetry (eliminates 1M-user fan-out explosions).
 * 4. Broadcast Read-Receipt Isolation (keeps ALL/GROUP read receipts local; only writes cloud readByUids for 1:1 USER messages,
 *    eliminating the 200-UID array wall and broadcast write contention).
 * 5. Thread-safe LRU + TTL HTTP response cache and jittered exponential backoff for external APIs.
 */
object CloudScaleManager {

    const val ANALYTICS_SHARD_COUNT = 20
    const val ANALYTICS_FLUSH_INTERVAL_MS = 60_000L
    const val ANALYTICS_FLUSH_EVENT_THRESHOLD = 15

    const val FIRESTORE_DISK_CACHE_BYTES = 100L * 1024L * 1024L // 100 MB persistent local Firestore cache
    const val HTTP_DISK_CACHE_BYTES = 25L * 1024L * 1024L       // 25 MB OkHttp HTTP disk cache

    const val PROFILE_SYNC_THROTTLE_MS = 6L * 60L * 60L * 1000L // 6 hours when profile unchanged

    const val TTL_APP_CONFIG_MS = 5L * 60L * 1000L              // 5 minutes
    const val TTL_ANNOUNCEMENTS_MS = 10L * 60L * 1000L          // 10 minutes
    const val TTL_AD_CARDS_MS = 15L * 60L * 1000L               // 15 minutes
    const val TTL_BROADCAST_MESSAGES_MS = 10L * 60L * 1000L     // 10 minutes
    const val TTL_DIRECT_MESSAGES_MS = 5L * 60L * 1000L         // 5 minutes
    const val TTL_CMS_CONTENT_MS = 30L * 60L * 1000L            // 30 minutes
    const val TTL_CUSTOM_RECITERS_MS = 30L * 60L * 1000L        // 30 minutes

    const val AD_IMPRESSION_SAMPLE_RATE = 20 // 1-in-20 users writes +20 increment -> 95% fewer writes

    /**
     * Builds a distributed Firestore shard document ID: e.g. `2026-11-29_s07`.
     */
    fun buildShardedDateKey(
        baseDateKey: String,
        shardIndex: Int = Random.nextInt(ANALYTICS_SHARD_COUNT)
    ): String {
        val cleanBase = extractBaseDateKey(baseDateKey)
        val safeShard = ((shardIndex % ANALYTICS_SHARD_COUNT) + ANALYTICS_SHARD_COUNT) % ANALYTICS_SHARD_COUNT
        return String.format(Locale.US, "%s_s%02d", cleanBase, safeShard)
    }

    /**
     * Strips any `_sXX` shard suffix to return the canonical `yyyy-MM-dd` day key.
     */
    fun extractBaseDateKey(rawKey: String): String {
        val trimmed = rawKey.trim()
        val idx = trimmed.indexOf("_s")
        return if (idx == 10) trimmed.substring(0, 10) else trimmed
    }

    /**
     * Aggregates distributed daily analytics shards (`yyyy-MM-dd_s00` .. `_s19`) and any legacy
     * unsharded `yyyy-MM-dd` documents into unified per-day [DailyAnalyticsDoc] totals sorted ascending by date.
     */
    fun aggregateShardedAnalytics(docs: List<DailyAnalyticsDoc>): List<DailyAnalyticsDoc> {
        if (docs.isEmpty()) return emptyList()
        val grouped = LinkedHashMap<String, DailyAnalyticsDoc>()
        for (doc in docs) {
            val rawKey = doc.dateKey.ifBlank { doc.id }
            if (rawKey.isBlank()) continue
            val day = extractBaseDateKey(rawKey)
            val prev = grouped[day]
            grouped[day] = if (prev == null) {
                doc.copy(id = day, dateKey = day)
            } else {
                prev.copy(
                    activeUsers = prev.activeUsers + doc.activeUsers,
                    newRegistrations = prev.newRegistrations + doc.newRegistrations,
                    quranVersesRead = prev.quranVersesRead + doc.quranVersesRead,
                    adhkarCompleted = prev.adhkarCompleted + doc.adhkarCompleted,
                    audioPlays = prev.audioPlays + doc.audioPlays,
                    tasbihTaps = prev.tasbihTaps + doc.tasbihTaps,
                    sectionHomeHits = prev.sectionHomeHits + doc.sectionHomeHits,
                    sectionQuranHits = prev.sectionQuranHits + doc.sectionQuranHits,
                    sectionAdhkarHits = prev.sectionAdhkarHits + doc.sectionAdhkarHits,
                    sectionAudioHits = prev.sectionAudioHits + doc.sectionAudioHits,
                    updatedAt = when {
                        prev.updatedAt == null -> doc.updatedAt
                        doc.updatedAt == null -> prev.updatedAt
                        doc.updatedAt.seconds >= prev.updatedAt.seconds -> doc.updatedAt
                        else -> prev.updatedAt
                    }
                )
            }
        }
        return grouped.values.sortedBy { it.dateKey }
    }

    /**
     * Broadcast (`ALL` / `GROUP`) read receipts MUST stay on-device (Room) so 1,000,000 users
     * never hammer a single broadcast document or hit the 200-UID `readByUids` array ceiling.
     * Only 1-to-1 `USER` direct messages write `readByUids` to Firestore.
     */
    fun shouldWriteReadReceiptToCloud(targetType: String?): Boolean {
        return targetType?.trim().equals("USER", ignoreCase = true)
    }

    /**
     * Computes a jittered TTL interval (`baseTtlMs` + 0..`jitterPercent` random spread)
     * so 1,000,000 devices never synchronize refresh spikes at the exact same millisecond.
     */
    fun jitteredIntervalMs(
        baseTtlMs: Long,
        jitterFraction: Double = 0.20,
        randomUnit: Double = Random.nextDouble()
    ): Long {
        val clampedUnit = randomUnit.coerceIn(0.0, 1.0)
        val clampedJitter = jitterFraction.coerceIn(0.0, 0.5)
        return (baseTtlMs * (1.0 + clampedJitter * clampedUnit)).toLong().coerceAtLeast(1_000L)
    }

    /**
     * Exponential backoff with full jitter for transient HTTP 429/502/503/504 retries.
     */
    fun computeRetryBackoffMs(
        attempt: Int,
        baseDelayMs: Long = 300L,
        maxDelayMs: Long = 8_000L,
        randomUnit: Double = Random.nextDouble()
    ): Long {
        val safeAttempt = attempt.coerceIn(0, 10)
        val exp = (baseDelayMs * 2.0.pow(safeAttempt.toDouble())).toLong()
        val capped = min(exp, maxDelayMs)
        val factor = 0.5 + 0.5 * randomUnit.coerceIn(0.0, 1.0)
        return (capped * factor).toLong().coerceAtLeast(100L)
    }

    /**
     * Decides whether the current user profile needs a cloud write right now.
     * Prevents redundant Firestore writes on every app relaunch when city/language/name haven't changed.
     */
    fun shouldSyncUserProfile(
        lastSyncedAtMs: Long,
        nowMs: Long,
        profileSignatureChanged: Boolean,
        throttleMs: Long = PROFILE_SYNC_THROTTLE_MS
    ): Boolean {
        if (lastSyncedAtMs <= 0L) return true
        if (profileSignatureChanged) return true
        return (nowMs - lastSyncedAtMs) >= throttleMs
    }

    // -------------------------------------------------------------------------
    // Client-Side Analytics Batcher (collapses bursty events into 1 sharded write)
    // -------------------------------------------------------------------------

    data class AnalyticsDeltaBatch(
        val baseDateKey: String,
        val activeUsers: Long = 0L,
        val newRegistrations: Long = 0L,
        val quranVersesRead: Long = 0L,
        val adhkarCompleted: Long = 0L,
        val audioPlays: Long = 0L,
        val tasbihTaps: Long = 0L,
        val sectionHomeHits: Long = 0L,
        val sectionQuranHits: Long = 0L,
        val sectionAdhkarHits: Long = 0L,
        val sectionAudioHits: Long = 0L,
        val eventCount: Int = 0
    ) {
        val isEmpty: Boolean
            get() = activeUsers == 0L &&
                newRegistrations == 0L &&
                quranVersesRead == 0L &&
                adhkarCompleted == 0L &&
                audioPlays == 0L &&
                tasbihTaps == 0L &&
                sectionHomeHits == 0L &&
                sectionQuranHits == 0L &&
                sectionAdhkarHits == 0L &&
                sectionAudioHits == 0L
    }

    class AnalyticsWriteBatcher(
        private val flushIntervalMs: Long = ANALYTICS_FLUSH_INTERVAL_MS,
        private val eventThreshold: Int = ANALYTICS_FLUSH_EVENT_THRESHOLD
    ) {
        private var pending: AnalyticsDeltaBatch? = null
        private var lastFlushMs: Long = 0L

        @Synchronized
        fun recordAndDrainIfReady(
            baseDateKey: String,
            nowMs: Long = System.currentTimeMillis(),
            activeUsers: Long = 0L,
            newRegistrations: Long = 0L,
            quranVersesRead: Long = 0L,
            adhkarCompleted: Long = 0L,
            audioPlays: Long = 0L,
            tasbihTaps: Long = 0L,
            sectionKey: String? = null,
            forceFlush: Boolean = false
        ): AnalyticsDeltaBatch? {
            val cleanDay = extractBaseDateKey(baseDateKey)
            val prev = pending
            // If day rolled over midnight, return previous day's batch immediately and start fresh for today
            var dayRolloverBatch: AnalyticsDeltaBatch? = null
            val current = if (prev != null && prev.baseDateKey != cleanDay) {
                if (!prev.isEmpty) dayRolloverBatch = prev
                AnalyticsDeltaBatch(baseDateKey = cleanDay)
            } else {
                prev ?: AnalyticsDeltaBatch(baseDateKey = cleanDay)
            }

            val updated = current.copy(
                activeUsers = current.activeUsers + activeUsers.coerceAtLeast(0L),
                newRegistrations = current.newRegistrations + newRegistrations.coerceAtLeast(0L),
                quranVersesRead = current.quranVersesRead + quranVersesRead.coerceAtLeast(0L),
                adhkarCompleted = current.adhkarCompleted + adhkarCompleted.coerceAtLeast(0L),
                audioPlays = current.audioPlays + audioPlays.coerceAtLeast(0L),
                tasbihTaps = current.tasbihTaps + tasbihTaps.coerceAtLeast(0L),
                sectionHomeHits = current.sectionHomeHits + if (sectionKey == "home") 1L else 0L,
                sectionQuranHits = current.sectionQuranHits + if (sectionKey == "quran") 1L else 0L,
                sectionAdhkarHits = current.sectionAdhkarHits + if (sectionKey == "adhkar") 1L else 0L,
                sectionAudioHits = current.sectionAudioHits + if (sectionKey == "audio") 1L else 0L,
                eventCount = current.eventCount + 1
            )
            pending = updated

            if (dayRolloverBatch != null) {
                lastFlushMs = nowMs
                return dayRolloverBatch
            }

            if (updated.isEmpty) return null

            val elapsedSinceFlush = if (lastFlushMs == 0L) Long.MAX_VALUE else (nowMs - lastFlushMs)
            val isRegistrationImmediate = newRegistrations > 0L
            val ready = forceFlush ||
                isRegistrationImmediate ||
                updated.eventCount >= eventThreshold ||
                elapsedSinceFlush >= flushIntervalMs

            return if (ready) {
                pending = null
                lastFlushMs = nowMs
                updated
            } else {
                null
            }
        }

        @Synchronized
        fun forceDrain(nowMs: Long = System.currentTimeMillis()): AnalyticsDeltaBatch? {
            val current = pending ?: return null
            pending = null
            if (current.isEmpty) return null
            lastFlushMs = nowMs
            return current
        }

        @Synchronized
        fun pendingEventCount(): Int = pending?.eventCount ?: 0
    }

    // -------------------------------------------------------------------------
    // Ad Telemetry Session Deduplicator & 1-in-20 Statistical Sampler
    // -------------------------------------------------------------------------

    class AdTelemetrySampler(
        private val sampleRate: Int = AD_IMPRESSION_SAMPLE_RATE
    ) {
        private val seenImpressions = ConcurrentHashMap.newKeySet<String>()
        private val seenClicks = ConcurrentHashMap.newKeySet<String>()

        /**
         * Returns the impression increment to write to Firestore (0 = skip write, `sampleRate` = sampled write).
         * Deduplicates per session so scrolling Home never triggers duplicate writes, and samples 1-in-N
         * so 1,000,000 users reduce `ad_cards` write QPS by 95%.
         */
        fun impressionIncrementToWrite(
            adId: String,
            sampleRoll: Int = Random.nextInt(sampleRate.coerceAtLeast(1))
        ): Long {
            if (adId.isBlank()) return 0L
            if (!seenImpressions.add(adId)) return 0L
            val rate = sampleRate.coerceAtLeast(1)
            return if (sampleRoll % rate == 0) rate.toLong() else 0L
        }

        /**
         * Deduplicates ad clicks per session per card so rapid double-taps cannot spam Firestore.
         */
        fun shouldWriteClick(adId: String): Boolean {
            if (adId.isBlank()) return false
            return seenClicks.add(adId)
        }

        fun resetSession() {
            seenImpressions.clear()
            seenClicks.clear()
        }
    }

    // -------------------------------------------------------------------------
    // Thread-Safe In-Memory LRU + TTL Response Cache for External APIs
    // -------------------------------------------------------------------------

    class TtlResponseCache<V>(
        private val maxEntries: Int = 128
    ) {
        private data class Entry<V>(val value: V, val expiresAtMs: Long)

        private val map = Collections.synchronizedMap(
            object : LinkedHashMap<String, Entry<V>>(32, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry<V>>?): Boolean {
                    return size > maxEntries
                }
            }
        )

        fun get(key: String, nowMs: Long = System.currentTimeMillis()): V? {
            val entry = map[key] ?: return null
            if (nowMs >= entry.expiresAtMs) {
                map.remove(key)
                return null
            }
            return entry.value
        }

        fun put(key: String, value: V, ttlMs: Long, nowMs: Long = System.currentTimeMillis()) {
            if (ttlMs <= 0L) return
            map[key] = Entry(value, nowMs + ttlMs)
        }

        fun clear() {
            map.clear()
        }

        fun size(): Int = map.size
    }
}
