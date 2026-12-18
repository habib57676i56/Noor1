package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.prefs.UserPreferences
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.prayer.GoldenTimeStatus
import com.example.domain.prayer.GoldenTimeType
import com.example.domain.prayer.GoldenTimeWindow
import com.example.domain.prayer.GoldenTimesEngine
import com.example.notifications.GoldenTimesReminderManager
import com.example.ui.i18n.L10n
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors

/**
 * Luminous glass card displaying the 3 dynamic prayer-synced Golden Blessed Times:
 * Duha Prayer, Last Third of the Night, and Friday Hour of Response, each with a
 * persistent prayer-relative notification toggle.
 */
@Composable
fun GoldenBlessedTimesCard(
    todaySchedule: DailyPrayerSchedule,
    weeklySchedules: List<DailyPrayerSchedule>,
    nowMillis: Long,
    prefs: UserPreferences,
    lang: AppLanguage,
    is24Hour: Boolean,
    modifier: Modifier = Modifier,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current

    var config by remember { mutableStateOf(GoldenTimesReminderManager.load(context)) }
    val windows = remember(todaySchedule, weeklySchedules, nowMillis / 15_000L, prefs.timezoneId) {
        GoldenTimesEngine.evaluate(todaySchedule, weeklySchedules, nowMillis, prefs.timezoneId)
    }
    val hasAnyActive = windows.any { it.status == GoldenTimeStatus.ACTIVE_NOW }

    val auraTransition = rememberInfiniteTransition(label = "golden_times_aura")
    val auraAlpha by auraTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("golden_blessed_times_card"),
        strong = hasAnyActive,
        goldBorder = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    GoldBright.copy(alpha = if (hasAnyActive) auraAlpha else 0.28f),
                                    GoldPrimary.copy(alpha = 0.12f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = L10n.pick(lang, "مواقيت البركة الذهبية", "Golden Blessed Times"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = noorColors.goldAccent
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "محسوبة تلقائياً من مواقيت صلاتك مع تنبيه اختياري",
                            "Auto-computed from your prayer times with optional alerts"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (hasAnyActive) {
                Text(
                    text = L10n.pick(lang, "نشط الآن", "Active"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0D231C),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(GoldBright.copy(alpha = 0.90f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            windows.forEach { window ->
                GoldenTimeRow(
                    window = window,
                    timezoneId = prefs.timezoneId,
                    lang = lang,
                    is24Hour = is24Hour,
                    reminderEnabled = config.isEnabled(window.type),
                    onToggleReminder = {
                        val updated = config.toggled(window.type)
                        config = updated
                        GoldenTimesReminderManager.saveAndSchedule(
                            context = context,
                            config = updated,
                            prefs = prefs,
                            todaySchedule = todaySchedule,
                            tomorrowSchedule = weeklySchedules.getOrNull(1)
                        )
                        val enabledNow = updated.isEnabled(window.type)
                        val name = goldenTimeTitle(window.type, lang)
                        onMessage(
                            if (enabledNow) {
                                L10n.pick(lang, "تم تفعيل تنبيه $name تلقائياً", "Enabled automatic alert for $name")
                            } else {
                                L10n.pick(lang, "تم إيقاف تنبيه $name", "Disabled alert for $name")
                            }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun GoldenTimeRow(
    window: GoldenTimeWindow,
    timezoneId: String,
    lang: AppLanguage,
    is24Hour: Boolean,
    reminderEnabled: Boolean,
    onToggleReminder: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val isActive = window.status == GoldenTimeStatus.ACTIVE_NOW
    val startText = L10n.formatPrayerTime(window.startMillis, timezoneId, lang, is24Hour, includeSeconds = false, compact = true)
    val endText = L10n.formatPrayerTime(window.endMillis, timezoneId, lang, is24Hour, includeSeconds = false, compact = true)
    val countdownText = formatGoldenCountdown(window.remainingMillis, lang)

    val rowBg = if (isActive) {
        GoldPrimary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
    }
    val rowBorder = if (isActive) {
        GoldBright.copy(alpha = 0.65f)
    } else {
        GoldPrimary.copy(alpha = 0.20f)
    }
    val iconVec = when (window.type) {
        GoldenTimeType.DUHA -> Icons.Rounded.WbSunny
        GoldenTimeType.LAST_THIRD -> Icons.Rounded.NightsStay
        GoldenTimeType.FRIDAY_HOUR -> Icons.Rounded.AutoAwesome
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .border(1.dp, rowBorder, RoundedCornerShape(14.dp))
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("golden_time_row_${window.type.key}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) GoldBright.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVec,
                    contentDescription = null,
                    tint = if (isActive) GoldBright else noorColors.goldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goldenTimeTitle(window.type, lang),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) noorColors.goldAccent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$startText – $endText · " + if (isActive) {
                        L10n.pick(lang, "ينتهي بعد $countdownText", "Ends in $countdownText")
                    } else {
                        L10n.pick(lang, "يبدأ بعد $countdownText", "Starts in $countdownText")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (isActive) noorColors.emeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleReminder,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("golden_time_toggle_${window.type.key}")
            ) {
                Icon(
                    imageVector = if (reminderEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = L10n.pick(lang, "تبديل تنبيه الوقت الذهبي", "Toggle golden time alert"),
                    tint = if (reminderEnabled) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (isActive) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { window.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = GoldBright,
                trackColor = Color.White.copy(alpha = 0.14f)
            )
        }
    }
}

private fun goldenTimeTitle(type: GoldenTimeType, lang: AppLanguage): String = when (type) {
    GoldenTimeType.DUHA -> L10n.pick(lang, "وقت صلاة الضحى", "Duha Prayer Window")
    GoldenTimeType.LAST_THIRD -> L10n.pick(lang, "الثلث الأخير من الليل", "Last Third of the Night")
    GoldenTimeType.FRIDAY_HOUR -> L10n.pick(lang, "ساعة الاستجابة (الجمعة)", "Friday Hour of Response")
}

private fun formatGoldenCountdown(millis: Long, lang: AppLanguage): String {
    val totalMin = (millis / 60_000L).coerceAtLeast(1L)
    val days = totalMin / (24L * 60L)
    val hours = (totalMin % (24L * 60L)) / 60L
    val mins = totalMin % 60L
    return when {
        days > 0L -> L10n.pick(lang, "${days}ي ${hours}س", "${days}d ${hours}h")
        hours > 0L -> L10n.pick(lang, "${hours}س ${mins}د", "${hours}h ${mins}m")
        else -> L10n.pick(lang, "${mins}د", "${mins}m")
    }
}
