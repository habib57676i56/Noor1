package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.NoorCryptoVault
import com.example.security.NoorEncryptedPrefs
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalIs24HourFormat
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorVisualSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.WorshipStreakCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DailySunnahAct(
    val id: Int,
    val bitMask: Int,
    val titleAr: String,
    val titleEn: String,
    val virtueAr: String,
    val virtueEn: String,
    val icon: ImageVector
)

/**
 * Enforces authentic Islamic time-gating on daily Sunnah acts:
 * A Sunnah prayer or nightly Wird cannot be marked as completed before its valid window enters today.
 */
object SunnahTimeGate {
    private const val DUHA_AFTER_SUNRISE_MS = 15L * 60_000L

    fun entryTimeMillis(act: DailySunnahAct, schedule: DailyPrayerSchedule): Long = when (act.id) {
        0 -> schedule.fajrMillis                              // سنة الفجر: يدخل وقتها مع أذان الفجر
        1 -> schedule.sunriseMillis + DUHA_AFTER_SUNRISE_MS  // صلاة الضحى: تدخل بعد الشروق بـ ١٥ دقيقة
        2 -> schedule.ishaMillis                             // السنن الرواتب (١٢ ركعة): تكتمل بعد دخول العشاء
        3 -> schedule.ishaMillis                             // سورة الملك وآية الكرسي: ورد النوم بعد العشاء
        4 -> schedule.ishaMillis                             // صلاة الوتر: يبدأ وقتها بعد صلاة العشاء
        else -> schedule.fajrMillis
    }

    fun hasEntered(
        act: DailySunnahAct,
        schedule: DailyPrayerSchedule?,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (schedule == null) return true
        return nowMillis >= entryTimeMillis(act, schedule)
    }

    fun entryHintLabel(
        act: DailySunnahAct,
        schedule: DailyPrayerSchedule,
        timezoneId: String,
        lang: AppLanguage,
        is24Hour: Boolean
    ): String {
        val timeText = L10n.formatPrayerTime(
            millis = entryTimeMillis(act, schedule),
            timeZoneId = timezoneId,
            lang = lang,
            is24Hour = is24Hour,
            includeSeconds = false,
            compact = false
        )
        return when (act.id) {
            0 -> L10n.pick(lang, "يبدأ عند الفجر ($timeText)", "Starts at Fajr ($timeText)")
            1 -> L10n.pick(lang, "يبدأ بالضحى ($timeText)", "Starts at Duha ($timeText)")
            2 -> L10n.pick(lang, "يُستكمل عند العشاء ($timeText)", "Completes at Isha ($timeText)")
            3, 4 -> L10n.pick(lang, "يبدأ بعد العشاء ($timeText)", "Starts after Isha ($timeText)")
            else -> L10n.pick(lang, "يبدأ الساعة $timeText", "Starts at $timeText")
        }
    }
}

data class SunnahDailySnapshot(
    val dayKey: String,
    val completedMask: Int,
    val completedCount: Int,
    val totalActs: Int,
    val streakDays: Int,
    val lifetimeActsCompleted: Int,
    val sealVerified: Boolean,
    val bestStreakDays: Int = streakDays,
    val lastFullDay: String = ""
) {
    fun isDone(bitMask: Int): Boolean = (completedMask and bitMask) != 0
}

/**
 * Hardware AES-256-GCM + RFC-5869 HKDF HMAC-SHA256 verified daily Prophetic Sunnah habit store.
 */
object SunnahDailyTrackerStore {
    private const val PREF_FILE = "noor_sunnah_daily_tracker"
    private const val KEY_DAY = "sunnah_day_key"
    private const val KEY_MASK = "sunnah_completed_mask"
    private const val KEY_STREAK = "sunnah_streak_days"
    private const val KEY_BEST_STREAK = "sunnah_best_streak_days"
    private const val KEY_LIFETIME = "sunnah_lifetime_acts"
    private const val KEY_LAST_FULL_DAY = "sunnah_last_full_day"
    private const val KEY_SEAL = "sunnah_hkdf_seal"
    private const val HMAC_DOMAIN = "sunnah_daily_tracker_v1"

    private val _syncRevision = MutableStateFlow(0)
    val syncRevision: StateFlow<Int> = _syncRevision.asStateFlow()

    val acts: List<DailySunnahAct> = listOf(
        DailySunnahAct(
            id = 0,
            bitMask = 1 shl 0,
            titleAr = "ركعتا سنة الفجر",
            titleEn = "2 Raka'at Fajr Sunnah",
            virtueAr = "«خيرٌ من الدنيا وما فيها»",
            virtueEn = "Better than the world & all within it",
            icon = Icons.Rounded.WbTwilight
        ),
        DailySunnahAct(
            id = 1,
            bitMask = 1 shl 1,
            titleAr = "صلاة الضحى (الأوابين)",
            titleEn = "Salat al-Duha",
            virtueAr = "«صدقةٌ عن ٣٦٠ مفصلاً كل يوم»",
            virtueEn = "Charity for all 360 joints daily",
            icon = Icons.Rounded.WbSunny
        ),
        DailySunnahAct(
            id = 2,
            bitMask = 1 shl 2,
            titleAr = "السنن الرواتب (١٢ ركعة)",
            titleEn = "12 Sunnah Rawatib",
            virtueAr = "«بُني له بيتٌ في الجنة»",
            virtueEn = "A house built in Paradise",
            icon = Icons.Rounded.Mosque
        ),
        DailySunnahAct(
            id = 3,
            bitMask = 1 shl 3,
            titleAr = "سورة الملك وآية الكرسي",
            titleEn = "Surah Al-Mulk & Ayat Al-Kursi",
            virtueAr = "«المانعة المنجية وحفظُ الليلة»",
            virtueEn = "Protection throughout the night",
            icon = Icons.Rounded.MenuBook
        ),
        DailySunnahAct(
            id = 4,
            bitMask = 1 shl 4,
            titleAr = "صلاة الوتر",
            titleEn = "Witr Night Prayer",
            virtueAr = "«اجعلوا آخر صلاتكم بالليل وتراً»",
            virtueEn = "Seal your night prayers with Witr",
            icon = Icons.Rounded.NightsStay
        )
    )

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun sealPayload(
        day: String,
        mask: Int,
        streak: Int,
        lifetime: Int,
        lastFullDay: String
    ): String = "$day|$mask|$streak|$lifetime|$lastFullDay"

    fun load(context: Context): SunnahDailySnapshot {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val currentDay = todayKey()
        val storedDay = prefs.getString(KEY_DAY, currentDay).orEmpty().ifBlank { currentDay }
        val rawMask = prefs.getInt(KEY_MASK, 0)
        val rawStreak = prefs.getInt(KEY_STREAK, 0).coerceAtLeast(0)
        val rawBestStreak = prefs.getInt(KEY_BEST_STREAK, rawStreak).coerceAtLeast(rawStreak)
        val rawLifetime = prefs.getInt(KEY_LIFETIME, 0).coerceAtLeast(0)
        val lastFullDay = prefs.getString(KEY_LAST_FULL_DAY, "").orEmpty()
        val storedSeal = prefs.getString(KEY_SEAL, "").orEmpty()

        val sealOk = if (storedSeal.isBlank() && rawMask == 0 && rawStreak == 0 && rawLifetime == 0) {
            true
        } else {
            NoorCryptoVault.verifyDomainHmac(
                domain = HMAC_DOMAIN,
                data = sealPayload(storedDay, rawMask, rawStreak, rawLifetime, lastFullDay),
                expectedHex = storedSeal
            )
        }

        // Duolingo-style streak rule: keep yesterday's flame alive until midnight;
        // reset active flame if a full calendar day was missed while preserving bestStreak.
        val missedFullDay = lastFullDay.isNotBlank() &&
            (WorshipStreakCalculator.daysBetween(lastFullDay, currentDay) ?: 0) > 1
        val effectiveStreak = if (missedFullDay) 0 else rawStreak
        val effectiveBest = maxOf(rawBestStreak, rawStreak)

        if (storedDay != currentDay || effectiveStreak != rawStreak || effectiveBest != rawBestStreak) {
            val nextMask = if (storedDay != currentDay) 0 else rawMask
            persist(context, currentDay, nextMask, effectiveStreak, rawLifetime, lastFullDay, effectiveBest)
            return SunnahDailySnapshot(
                dayKey = currentDay,
                completedMask = nextMask,
                completedCount = acts.count { (nextMask and it.bitMask) != 0 },
                totalActs = acts.size,
                streakDays = effectiveStreak,
                lifetimeActsCompleted = rawLifetime,
                sealVerified = sealOk,
                bestStreakDays = effectiveBest,
                lastFullDay = lastFullDay
            )
        }

        val count = acts.count { (rawMask and it.bitMask) != 0 }
        return SunnahDailySnapshot(
            dayKey = currentDay,
            completedMask = rawMask,
            completedCount = count,
            totalActs = acts.size,
            streakDays = effectiveStreak,
            lifetimeActsCompleted = rawLifetime,
            sealVerified = sealOk,
            bestStreakDays = effectiveBest,
            lastFullDay = lastFullDay
        )
    }

    fun toggleAct(
        context: Context,
        act: DailySunnahAct,
        schedule: DailyPrayerSchedule? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): SunnahDailySnapshot {
        val current = load(context)
        if (schedule != null && !SunnahTimeGate.hasEntered(act, schedule, nowMillis)) {
            return current
        }
        val wasDone = current.isDone(act.bitMask)
        val nextMask = if (wasDone) {
            current.completedMask and act.bitMask.inv()
        } else {
            current.completedMask or act.bitMask
        }
        val nextLifetime = if (wasDone) {
            (current.lifetimeActsCompleted - 1).coerceAtLeast(0)
        } else {
            current.lifetimeActsCompleted + 1
        }
        val nextCount = acts.count { (nextMask and it.bitMask) != 0 }
        var lastFullDay = current.lastFullDay
        var nextStreak = current.streakDays
        val yesterdayKey = WorshipStreakCalculator.previousDayKey(current.dayKey)
        if (nextCount >= acts.size && lastFullDay != current.dayKey) {
            nextStreak = when {
                lastFullDay.isNotBlank() && lastFullDay == yesterdayKey -> current.streakDays + 1
                lastFullDay.isBlank() && current.streakDays > 0 -> current.streakDays + 1
                else -> 1
            }
            lastFullDay = current.dayKey
        }
        val nextBest = maxOf(current.bestStreakDays, nextStreak)
        persist(context, current.dayKey, nextMask, nextStreak, nextLifetime, lastFullDay, nextBest)
        _syncRevision.value = _syncRevision.value + 1
        return SunnahDailySnapshot(
            dayKey = current.dayKey,
            completedMask = nextMask,
            completedCount = nextCount,
            totalActs = acts.size,
            streakDays = nextStreak,
            lifetimeActsCompleted = nextLifetime,
            sealVerified = true,
            bestStreakDays = nextBest,
            lastFullDay = lastFullDay
        )
    }

    /**
     * Non-destructively merges a cloud-saved Sunnah streak into local hardware-sealed prefs.
     * Restores the user's Duolingo flame & today's completed acts right after reinstall + Google Sign-In.
     */
    fun mergeFromCloud(
        context: Context,
        cloudDayKey: String,
        cloudCompletedMask: Int,
        cloudStreakDays: Int,
        cloudBestStreakDays: Int,
        cloudLifetimeActs: Int,
        cloudLastFullDay: String
    ): SunnahDailySnapshot {
        val local = load(context)
        val today = local.dayKey
        val safeCloudMask = cloudCompletedMask and 31
        val mergedMask = if (cloudDayKey == today) {
            local.completedMask or safeCloudMask
        } else {
            local.completedMask
        }
        val mergedLifetime = maxOf(local.lifetimeActsCompleted, cloudLifetimeActs.coerceAtLeast(0))
        val mergedBest = maxOf(local.bestStreakDays, cloudBestStreakDays.coerceAtLeast(0), cloudStreakDays.coerceAtLeast(0))

        val localAlive = local.lastFullDay.isNotBlank() &&
            (WorshipStreakCalculator.daysBetween(local.lastFullDay, today) ?: Int.MAX_VALUE) in 0..1
        val cloudAlive = cloudLastFullDay.isNotBlank() &&
            (WorshipStreakCalculator.daysBetween(cloudLastFullDay, today) ?: Int.MAX_VALUE) in 0..1

        val (mergedStreak, mergedLastFullDay) = when {
            localAlive && cloudAlive -> {
                val winnerDay = maxOf(local.lastFullDay, cloudLastFullDay)
                maxOf(local.streakDays, cloudStreakDays.coerceAtLeast(0)) to winnerDay
            }
            cloudAlive -> cloudStreakDays.coerceAtLeast(0) to cloudLastFullDay
            localAlive -> local.streakDays to local.lastFullDay
            else -> {
                val latestHistoryDay = listOf(local.lastFullDay, cloudLastFullDay)
                    .filter { it.isNotBlank() }
                    .maxOrNull()
                    .orEmpty()
                0 to latestHistoryDay
            }
        }

        val finalBest = maxOf(mergedBest, mergedStreak)
        persist(context, today, mergedMask, mergedStreak, mergedLifetime, mergedLastFullDay, finalBest)
        _syncRevision.value = _syncRevision.value + 1
        return SunnahDailySnapshot(
            dayKey = today,
            completedMask = mergedMask,
            completedCount = acts.count { (mergedMask and it.bitMask) != 0 },
            totalActs = acts.size,
            streakDays = mergedStreak,
            lifetimeActsCompleted = mergedLifetime,
            sealVerified = true,
            bestStreakDays = finalBest,
            lastFullDay = mergedLastFullDay
        )
    }

    private fun persist(
        context: Context,
        day: String,
        mask: Int,
        streak: Int,
        lifetime: Int,
        lastFullDay: String,
        bestStreak: Int = streak
    ) {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val seal = NoorCryptoVault.computeDomainHmac(
            domain = HMAC_DOMAIN,
            data = sealPayload(day, mask, streak, lifetime, lastFullDay)
        )
        prefs.putString(KEY_DAY, day)
        prefs.putInt(KEY_MASK, mask)
        prefs.putInt(KEY_STREAK, streak)
        prefs.putInt(KEY_BEST_STREAK, bestStreak.coerceAtLeast(streak))
        prefs.putInt(KEY_LIFETIME, lifetime)
        prefs.putString(KEY_LAST_FULL_DAY, lastFullDay)
        prefs.putString(KEY_SEAL, seal)
    }
}

/**
 * Interactive collapsible Home Card for tracking daily Prophetic Sunnah prayers & nightly Adhkar.
 * Hardware AES-256-GCM + HKDF HMAC-SHA256 verified with optional 3D starburst celebration on 5/5 completion.
 */
@Composable
fun SunnahDailyTrackerCard(
    modifier: Modifier = Modifier,
    schedule: DailyPrayerSchedule? = null,
    timezoneId: String = java.util.TimeZone.getDefault().id,
    nowMillis: Long = System.currentTimeMillis(),
    onSnapshotChanged: (SunnahDailySnapshot) -> Unit = {},
    onUserToggled: (SunnahDailySnapshot) -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val is24Hour = LocalIs24HourFormat.current
    val noorColors = LocalNoorColors.current
    val visualSettings = LocalNoorVisualSettings.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val syncRevision by SunnahDailyTrackerStore.syncRevision.collectAsStateWithLifecycle()

    var expanded by rememberSaveable { mutableStateOf(false) }
    var lockedNotice by remember { mutableStateOf<String?>(null) }
    var shakingActId by remember { mutableStateOf<Int?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    var snapshot by remember {
        mutableStateOf(
            SunnahDailySnapshot(
                dayKey = "",
                completedMask = 0,
                completedCount = 0,
                totalActs = SunnahDailyTrackerStore.acts.size,
                streakDays = 0,
                lifetimeActsCompleted = 0,
                sealVerified = true
            )
        )
    }
    LaunchedEffect(syncRevision) {
        val loaded = withContext(Dispatchers.IO) {
            SunnahDailyTrackerStore.load(context)
        }
        snapshot = loaded
        onSnapshotChanged(loaded)
    }
    LaunchedEffect(lockedNotice) {
        if (lockedNotice != null) {
            delay(2600L)
            lockedNotice = null
        }
    }

    val burstAnim = remember { Animatable(0f) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "sunnah_tracker_arrow"
    )
    val availableCount = remember(schedule, nowMillis) {
        SunnahDailyTrackerStore.acts.count { SunnahTimeGate.hasEntered(it, schedule, nowMillis) }
    }
    val allCompleted = snapshot.completedCount >= snapshot.totalActs && snapshot.totalActs > 0

    LiquidGlassCard(
        goldBorder = allCompleted || expanded,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.testTag("home_sunnah_daily_tracker_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (visualSettings.effectsCelebrationsEnabled && burstAnim.value > 0f && burstAnim.value < 1f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val t = burstAnim.value
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.35f
                    val maxR = size.minDimension * 0.45f
                    for (i in 0 until 12) {
                        val angle = (i * 30.0) * PI / 180.0
                        val r = maxR * (0.25f + t * 0.75f)
                        val px = cx + (r * cos(angle)).toFloat()
                        val py = cy + (r * sin(angle)).toFloat()
                        drawCircle(
                            color = (if (i % 2 == 0) GoldBright else EmeraldBright).copy(alpha = (1f - t) * 0.78f),
                            radius = (2.8f + (1f - t) * 2.5f).dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Noor3DFeatureIconTile(
                            icon = if (allCompleted) Icons.Rounded.AutoAwesome else Icons.Rounded.WbSunny,
                            contentDescription = null,
                            accentHint = if (allCompleted) GoldBright else noorColors.emeraldAccent,
                            size = 38.dp,
                            cornerRadius = 12.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = L10n.pick(lang, "متابع السنن النبوية اليومية ✨", "Daily Prophetic Sunnah Tracker ✨"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = noorColors.goldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (snapshot.sealVerified) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = L10n.pick(lang, "موثق ومشفّر", "Encrypted & Verified"),
                                        tint = noorColors.emeraldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (schedule != null) {
                                    L10n.pick(
                                        lang,
                                        "منجز: ${snapshot.completedCount}/${snapshot.totalActs} · متاح الآن: $availableCount/${snapshot.totalActs} · إجمالي: ${snapshot.lifetimeActsCompleted}",
                                        "Done: ${snapshot.completedCount}/${snapshot.totalActs} · Open now: $availableCount/${snapshot.totalActs} · Total: ${snapshot.lifetimeActsCompleted}"
                                    )
                                } else {
                                    L10n.pick(
                                        lang,
                                        "منجز اليوم: ${snapshot.completedCount}/${snapshot.totalActs} · إجمالي: ${snapshot.lifetimeActsCompleted}",
                                        "Today: ${snapshot.completedCount}/${snapshot.totalActs} · Lifetime: ${snapshot.lifetimeActsCompleted}"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    if (snapshot.streakDays > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GoldPrimary.copy(alpha = 0.16f))
                                .border(1.dp, GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${snapshot.streakDays}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary.copy(alpha = 0.14f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.38f), CircleShape)
                            .testTag("home_sunnah_tracker_expand_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = L10n.pick(lang, "توسيع أو طي السنن", "Expand or collapse Sunnah tracker"),
                            tint = noorColors.goldAccent,
                            modifier = Modifier.rotate(arrowRotation)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = {
                        if (snapshot.totalActs <= 0) 0f
                        else (snapshot.completedCount.toFloat() / snapshot.totalActs.toFloat()).coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (allCompleted) GoldBright else noorColors.emeraldAccent,
                    trackColor = EmeraldPrimary.copy(alpha = 0.18f)
                )

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(visible = lockedNotice != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GoldPrimary.copy(alpha = 0.16f))
                                    .border(1.dp, GoldBright.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("sunnah_locked_notice_banner"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockClock,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = lockedNotice.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.goldAccent
                                )
                            }
                        }

                        SunnahDailyTrackerStore.acts.forEach { act ->
                            val hasEntered = SunnahTimeGate.hasEntered(act, schedule, nowMillis)
                            val isDone = hasEntered && snapshot.isDone(act.bitMask)
                            val rowShakeX = if (shakingActId == act.id) shakeOffset.value else 0f
                            val hintLabel = if (!hasEntered && schedule != null) {
                                SunnahTimeGate.entryHintLabel(act, schedule, timezoneId, lang, is24Hour)
                            } else {
                                null
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset { IntOffset(rowShakeX.roundToInt(), 0) }
                                    .alpha(if (hasEntered) 1f else 0.68f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isDone -> EmeraldPrimary.copy(alpha = 0.16f)
                                            !hasEntered -> noorColors.glassSurface.copy(alpha = 0.32f)
                                            else -> noorColors.glassSurface.copy(alpha = 0.55f)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            isDone -> GoldBright.copy(alpha = 0.55f)
                                            !hasEntered -> noorColors.glassBorderBottom.copy(alpha = 0.45f)
                                            else -> noorColors.glassBorderBottom
                                        },
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        if (!hasEntered) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            lockedNotice = L10n.pick(
                                                lang,
                                                "لا يمكن تحديد «${act.titleAr}» قبل دخول وقتها · ${hintLabel.orEmpty()}",
                                                "Cannot check \"${act.titleEn}\" before its time enters · ${hintLabel.orEmpty()}"
                                            )
                                            shakingActId = act.id
                                            scope.launch {
                                                shakeOffset.snapTo(0f)
                                                listOf(-10f, 10f, -7f, 7f, -3f, 0f).forEach { target ->
                                                    shakeOffset.animateTo(target, tween(durationMillis = 42))
                                                }
                                                shakingActId = null
                                            }
                                            return@clickable
                                        }
                                        val prevCount = snapshot.completedCount
                                        val updated = SunnahDailyTrackerStore.toggleAct(
                                            context = context,
                                            act = act,
                                            schedule = schedule,
                                            nowMillis = nowMillis
                                        )
                                        snapshot = updated
                                        onSnapshotChanged(updated)
                                        onUserToggled(updated)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (visualSettings.effectsCelebrationsEnabled &&
                                            updated.completedCount >= updated.totalActs &&
                                            prevCount < updated.totalActs
                                        ) {
                                            scope.launch {
                                                burstAnim.snapTo(0f)
                                                burstAnim.animateTo(
                                                    1f,
                                                    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
                                                )
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("sunnah_act_row_${act.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Noor3DFeatureIconTile(
                                    icon = act.icon,
                                    contentDescription = null,
                                    accentHint = when {
                                        isDone -> GoldBright
                                        hasEntered -> noorColors.emeraldAccent
                                        else -> Color(0xFF94A3B8)
                                    },
                                    size = 32.dp,
                                    cornerRadius = 10.dp,
                                    iconSize = 17.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = L10n.pick(lang, act.titleAr, act.titleEn),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isDone) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = when {
                                            isDone -> noorColors.goldAccent
                                            hasEntered -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = hintLabel ?: L10n.pick(lang, act.virtueAr, act.virtueEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!hasEntered) {
                                            noorColors.goldAccent.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("sunnah_act_hint_${act.id}")
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = when {
                                        isDone -> Icons.Rounded.CheckCircle
                                        hasEntered -> Icons.Rounded.RadioButtonUnchecked
                                        else -> Icons.Rounded.LockClock
                                    },
                                    contentDescription = when {
                                        isDone -> L10n.pick(lang, "منجزة", "Completed")
                                        hasEntered -> L10n.pick(lang, "متاح الآن", "Available now")
                                        else -> L10n.pick(lang, "مقفل حتى دخول الوقت", "Locked until time enters")
                                    },
                                    tint = when {
                                        isDone -> GoldBright
                                        hasEntered -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
                                        else -> noorColors.goldAccent.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier
                                        .size(22.dp)
                                        .then(
                                            if (!hasEntered) Modifier.testTag("sunnah_act_lock_badge_${act.id}")
                                            else Modifier
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
