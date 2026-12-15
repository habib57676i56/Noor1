package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness5
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HijriDateModel
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorVisualSettings
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SacredMomentActionType {
    MORNING_ADHKAR,
    EVENING_ADHKAR,
    PRAYER_TIMES,
    TASBIH
}

data class SacredMomentInsight(
    val phaseId: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val dhikrAr: String,
    val dhikrEn: String,
    val ctaLabelAr: String,
    val ctaLabelEn: String,
    val seasonBadgeAr: String?,
    val seasonBadgeEn: String?,
    val windowProgress: Float,
    val isGoldenMoment: Boolean,
    val actionType: SacredMomentActionType,
    val icon: ImageVector
)

object LiveSacredMomentEngine {
    private const val ONE_DAY_MS = 24L * 3600_000L

    fun evaluate(
        schedule: DailyPrayerSchedule,
        hijriDate: HijriDateModel,
        nowCal: Calendar
    ): SacredMomentInsight {
        val nowMillis = nowCal.timeInMillis
        val dayOfWeek = nowCal.get(Calendar.DAY_OF_WEEK)
        val isFriday = dayOfWeek == Calendar.FRIDAY

        val seasonBadge: Pair<String, String>? = when {
            hijriDate.month == 9 ->
                "شهر رمضان المبارك · ليلة/يوم ${hijriDate.day}" to "Blessed Ramadan · Day ${hijriDate.day}"
            hijriDate.month == 12 && hijriDate.day == 9 ->
                "يوم عرفة · صيامه يكفّر سنتين" to "Day of Arafah · 2 Years Forgiven"
            hijriDate.month == 12 && hijriDate.day in 1..10 ->
                "العشر الأوائل من ذي الحجة" to "Blessed 10 Days of Dhul-Hijjah"
            hijriDate.month == 1 && hijriDate.day == 10 ->
                "يوم عاشوراء المبارك" to "Blessed Day of Ashura"
            isFriday ->
                "يوم الجمعة · أكثروا من الصلاة على النبي ﷺ" to "Friday · Send abundant Salawat ﷺ"
            hijriDate.day in 13..15 ->
                "الأيام البيض (${hijriDate.day} هـ)" to "White Days (${hijriDate.day} Hijri)"
            dayOfWeek == Calendar.MONDAY || dayOfWeek == Calendar.THURSDAY ->
                "سنة الإثنين والخميس" to "Mon/Thu Sunnah Day"
            else -> null
        }

        val duhaStart = schedule.sunriseMillis + 15L * 60_000L
        val duhaEnd = (schedule.dhuhrMillis - 10L * 60_000L).coerceAtLeast(duhaStart + 60_000L)
        val (nightStart, nextFajr) = if (nowMillis < schedule.fajrMillis) {
            (schedule.maghribMillis - ONE_DAY_MS) to schedule.fajrMillis
        } else {
            schedule.maghribMillis to (schedule.fajrMillis + ONE_DAY_MS)
        }
        val nightDuration = (nextFajr - nightStart).coerceAtLeast(3_600_000L)
        val lastThirdStart = nextFajr - (nightDuration / 3L)

        fun progressBetween(start: Long, end: Long): Float {
            if (end <= start) return 0f
            return ((nowMillis - start).toFloat() / (end - start).toFloat()).coerceIn(0f, 1f)
        }

        return when {
            isFriday && nowMillis in schedule.asrMillis until schedule.maghribMillis -> SacredMomentInsight(
                phaseId = "friday_hour",
                titleAr = "ساعة الاستجابة المباركة ✨",
                titleEn = "Friday's Blessed Hour of Dua ✨",
                subtitleAr = "ما بين العصر والمغرب يوم الجمعة حريّ بالإجابة — ألحّ في الدعاء",
                subtitleEn = "Between Asr & Maghrib on Friday — ask Allah with certainty",
                dhikrAr = "اللهم صلِّ وسلِّم وبارك على نبينا محمد ﷺ",
                dhikrEn = "Allahumma salli 'ala Nabiyyina Muhammad ﷺ",
                ctaLabelAr = "أذكار المساء والدعاء",
                ctaLabelEn = "Evening Adhkar",
                seasonBadgeAr = seasonBadge?.first,
                seasonBadgeEn = seasonBadge?.second,
                windowProgress = progressBetween(schedule.asrMillis, schedule.maghribMillis),
                isGoldenMoment = true,
                actionType = SacredMomentActionType.EVENING_ADHKAR,
                icon = Icons.Rounded.AutoAwesome
            )

            nowMillis in lastThirdStart until nextFajr -> SacredMomentInsight(
                phaseId = "last_third",
                titleAr = "الثلث الأخير من الليل 🌙",
                titleEn = "Last Third of the Night 🌙",
                subtitleAr = "وقت النزول الإلهي والاستغفار بالأسحار — ركعتا قيام ووتر",
                subtitleEn = "Sacred Tahajjud hour before Fajr — ask Allah & seek forgiveness",
                dhikrAr = "ربِّ اغفر لي وتب عليّ إنك أنت التواب الرحيم",
                dhikrEn = "Rabbi-ghfir li wa tub 'alayya innaka Anta at-Tawwab ar-Rahim",
                ctaLabelAr = "مواقيت الأسحار",
                ctaLabelEn = "Qiyam & Fajr",
                seasonBadgeAr = seasonBadge?.first,
                seasonBadgeEn = seasonBadge?.second,
                windowProgress = progressBetween(lastThirdStart, nextFajr),
                isGoldenMoment = true,
                actionType = SacredMomentActionType.PRAYER_TIMES,
                icon = Icons.Rounded.NightsStay
            )

            nowMillis in schedule.fajrMillis until schedule.sunriseMillis -> SacredMomentInsight(
                phaseId = "dawn_fajr",
                titleAr = "الفجر المشهود وأذكار الصباح 🌅",
                titleEn = "Blessed Dawn & Morning Adhkar 🌅",
                subtitleAr = "﴿إِنَّ قُرْآنَ الْفَجْرِ كَانَ مَشْهُودًا﴾ — حصِّن يومك الآن",
                subtitleEn = "Begin your morning guarded by Prophetic Morning Adhkar",
                dhikrAr = "أصبحنا وأصبح الملك لله والحمد لله لا إله إلا الله",
                dhikrEn = "Asbahna wa asbahal-mulku lillah walhamdulillah",
                ctaLabelAr = "افتح أذكار الصباح",
                ctaLabelEn = "Morning Adhkar",
                seasonBadgeAr = seasonBadge?.first,
                seasonBadgeEn = seasonBadge?.second,
                windowProgress = progressBetween(schedule.fajrMillis, schedule.sunriseMillis),
                isGoldenMoment = true,
                actionType = SacredMomentActionType.MORNING_ADHKAR,
                icon = Icons.Rounded.WbTwilight
            )

            nowMillis in duhaStart until duhaEnd -> SacredMomentInsight(
                phaseId = "duha_sunnah",
                titleAr = "نافلة الضحى · صلاة الأوابين ☀️",
                titleEn = "Salat al-Duha Window Open ☀️",
                subtitleAr = "ركعتا الضحى تجزئ عن ٣٦٠ صدقة عن كل مفصل في جسدك",
                subtitleEn = "Two Raka'at of Duha fulfill charity for all 360 joints today",
                dhikrAr = "سبحان الله وبحمده، سبحان الله العظيم",
                dhikrEn = "SubhanAllahi wa bihamdihi, SubhanAllahil-'Azim",
                ctaLabelAr = "أذكار الصباح والضحى",
                ctaLabelEn = "Morning Fortress",
                seasonBadgeAr = seasonBadge?.first,
                seasonBadgeEn = seasonBadge?.second,
                windowProgress = progressBetween(duhaStart, duhaEnd),
                isGoldenMoment = true,
                actionType = SacredMomentActionType.MORNING_ADHKAR,
                icon = Icons.Rounded.WbSunny
            )

            nowMillis in schedule.asrMillis until schedule.maghribMillis -> SacredMomentInsight(
                phaseId = "evening_adhkar",
                titleAr = "أذكار المساء والسكينة 🌇",
                titleEn = "Evening Adhkar & Serenity 🌇",
                subtitleAr = "﴿وَسَبِّحْ بِحَمْدِ رَبِّكَ قَبْلَ طُلُوعِ الشَّمْسِ وَقَبْلَ غُرُوبِهَا﴾",
                subtitleEn = "Glorify your Lord before sunset with verified Evening Adhkar",
                dhikrAr = "أمسينا وأمسى الملك لله والحمد لله لا شريك له",
                dhikrEn = "Amsayna wa amsal-mulku lillah walhamdulillah",
                ctaLabelAr = "افتح أذكار المساء",
                ctaLabelEn = "Evening Adhkar",
                seasonBadgeAr = seasonBadge?.first,
                seasonBadgeEn = seasonBadge?.second,
                windowProgress = progressBetween(schedule.asrMillis, schedule.maghribMillis),
                isGoldenMoment = false,
                actionType = SacredMomentActionType.EVENING_ADHKAR,
                icon = Icons.Rounded.Brightness5
            )

            nowMillis in schedule.dhuhrMillis until schedule.asrMillis -> SacredMomentInsight(
                phaseId = "midday_dhikr",
                titleAr = "ذكر الله في ساعات العمل ✨",
                titleEn = "Midday Remembrance & Focus ✨",
                subtitleAr = "اجعل لسانك رطباً بذكر الله بين الظهر والعصر",
                subtitleEn = "Refresh your heart between Dhuhr and Asr with serene Dhikr",
                dhikrAr = "لا حول ولا قوة إلا بالله العلي العظيم",
                dhikrEn = "La hawla wa la quwwata illa billah",
                ctaLabelAr = "المسبحة الإلكترونية",
                ctaLabelEn = "Open Tasbeeh",
                seasonBadgeAr = seasonBadge?.first,
                seasonBadgeEn = seasonBadge?.second,
                windowProgress = progressBetween(schedule.dhuhrMillis, schedule.asrMillis),
                isGoldenMoment = false,
                actionType = SacredMomentActionType.TASBIH,
                icon = Icons.Rounded.WbSunny
            )

            else -> SacredMomentInsight(
                phaseId = "night_wird",
                titleAr = "سكون الليل وورد النوم 🌌",
                titleEn = "Night Calm & Sleep Sunnah 🌌",
                subtitleAr = "اقرأ سورة الملك وآية الكرسي وأوتر قبل النوم لو خشيت فوات الفجر",
                subtitleEn = "Read Surah Al-Mulk, Ayat al-Kursi & pray Witr before resting",
                dhikrAr = "باسمك اللهم أموت وأحيا · أستغفر الله وأتوب إليه",
                dhikrEn = "Bismika Allahumma amutu wa ahya · Astaghfirullah",
                ctaLabelAr = "أذكار المساء والنوم",
                ctaLabelEn = "Night Adhkar",
                seasonBadgeAr = seasonBadge?.first,
                seasonBadgeEn = seasonBadge?.second,
                windowProgress = progressBetween(schedule.maghribMillis, lastThirdStart),
                isGoldenMoment = false,
                actionType = SacredMomentActionType.EVENING_ADHKAR,
                icon = Icons.Rounded.NightsStay
            )
        }
    }
}

/**
 * Compact, context-aware Live Sacred Window & Instant Dhikr Impulse card for [HomeScreen].
 * Reacts automatically to time of day (Fajr, Duha, Friday Hour, Evening, Last Third of Night).
 */
@Composable
fun LiveSacredMomentCard(
    schedule: DailyPrayerSchedule,
    hijriDate: HijriDateModel,
    nowCal: Calendar,
    onAction: (SacredMomentActionType) -> Unit,
    onQuickDhikrTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val visualSettings = LocalNoorVisualSettings.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val insight = remember(schedule, hijriDate, nowCal.timeInMillis / 30_000L) {
        LiveSacredMomentEngine.evaluate(schedule, hijriDate, nowCal)
    }

    var localSessionTaps by remember(insight.phaseId) { mutableIntStateOf(0) }
    val pulseBurst = remember { Animatable(0f) }

    LiquidGlassCard(
        goldBorder = insight.isGoldenMoment,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_live_sacred_moment_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (visualSettings.effectsCelebrationsEnabled && pulseBurst.value > 0f && pulseBurst.value < 1f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val t = pulseBurst.value
                    val cx = size.width * 0.85f
                    val cy = size.height * 0.65f
                    val maxR = size.minDimension * 0.5f
                    for (i in 0 until 8) {
                        val angle = (i * 45.0) * PI / 180.0
                        val r = maxR * (0.2f + t * 0.8f)
                        drawCircle(
                            color = (if (i % 2 == 0) GoldBright else EmeraldBright).copy(alpha = (1f - t) * 0.72f),
                            radius = (2.4f + (1f - t) * 2.2f).dp.toPx(),
                            center = Offset(cx + (r * cos(angle)).toFloat(), cy + (r * sin(angle)).toFloat())
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Noor3DFeatureIconTile(
                            icon = insight.icon,
                            contentDescription = null,
                            accentHint = if (insight.isGoldenMoment) GoldBright else noorColors.emeraldAccent,
                            size = 36.dp,
                            cornerRadius = 11.dp,
                            iconSize = 19.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, insight.titleAr, insight.titleEn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (insight.isGoldenMoment) noorColors.goldAccent else noorColors.emeraldAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = L10n.pick(lang, insight.subtitleAr, insight.subtitleEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!insight.seasonBadgeAr.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = L10n.pick(lang, insight.seasonBadgeAr, insight.seasonBadgeEn.orEmpty()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GoldPrimary.copy(alpha = 0.14f))
                                .border(0.9.dp, GoldPrimary.copy(alpha = 0.42f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { insight.windowProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (insight.isGoldenMoment) GoldBright else noorColors.emeraldAccent,
                    trackColor = EmeraldPrimary.copy(alpha = 0.16f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    EmeraldPrimary.copy(alpha = 0.14f),
                                    GoldPrimary.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .border(0.9.dp, GoldPrimary.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(lang, insight.dhikrAr, insight.dhikrEn),
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.22f))
                            .border(1.dp, GoldBright.copy(alpha = 0.65f), CircleShape)
                            .clickable {
                                localSessionTaps += 1
                                onQuickDhikrTap()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (visualSettings.effectsCelebrationsEnabled) {
                                    scope.launch {
                                        pulseBurst.snapTo(0f)
                                        pulseBurst.animateTo(
                                            1f,
                                            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                                        )
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("live_sacred_moment_dhikr_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = L10n.pick(lang, "تسبيحة سريعة", "Quick Dhikr"),
                            tint = noorColors.goldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (localSessionTaps > 0) "+1 ($localSessionTaps)" else "+1",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = noorColors.goldAccent
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldPrimary.copy(alpha = 0.12f))
                        .clickable { onAction(insight.actionType) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("live_sacred_moment_cta_btn"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(lang, insight.ctaLabelAr, insight.ctaLabelEn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
