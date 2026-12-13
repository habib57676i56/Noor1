package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.prefs.UserPreferences
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HijriDateModel
import com.example.security.NoorEncryptedPrefs
import com.example.ui.i18n.L10n
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorVisualSettings
import java.util.Calendar

data class FastingRecommendation(
    val isRecommended: Boolean,
    val isForbidden: Boolean,
    val isTomorrowRecommended: Boolean,
    val titleAr: String,
    val titleEn: String,
    val titleUz: String,
    val titleRu: String,
    val badgeAr: String,
    val badgeEn: String,
    val reasonAr: String,
    val reasonEn: String
)

object SunnahFastingAdvisor {

    fun evaluate(
        cal: Calendar,
        hijri: HijriDateModel,
        tomorrowHijri: HijriDateModel
    ): FastingRecommendation {
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val tomorrowDow = ((dow % 7) + 1)

        val isEidForbidden = (hijri.month == 10 && hijri.day == 1) ||
            (hijri.month == 12 && hijri.day in 10..13)
        if (isEidForbidden) {
            return FastingRecommendation(
                isRecommended = false,
                isForbidden = true,
                isTomorrowRecommended = false,
                titleAr = "يوم عيد / تشريق (يحرم صيامه)",
                titleEn = "Eid / Tashreeq Day (Fasting Prohibited)",
                titleUz = "Hayit / Tashriq kuni (Ro'za taqiqlangan)",
                titleRu = "День праздника (пост запрещён)",
                badgeAr = "يوم فرح وضيافة",
                badgeEn = "Festive Day",
                reasonAr = "أيام العيد والتشريق أيام أكل وشرب وذكر لله عز وجل.",
                reasonEn = "Days of celebration, feasting, and remembrance of Allah."
            )
        }

        if (hijri.month == 9) {
            return FastingRecommendation(
                isRecommended = true,
                isForbidden = false,
                isTomorrowRecommended = true,
                titleAr = "شهر رمضان المبارك · اليوم ${hijri.day}",
                titleEn = "Blessed Ramadan · Day ${hijri.day}",
                titleUz = "Muborak Ramazon · ${hijri.day}-kun",
                titleRu = "Благословенный Рамадан · День ${hijri.day}",
                badgeAr = "فريضة رمضان",
                badgeEn = "Ramadan Fast",
                reasonAr = "أوقات السحور والإفطار مضبوطة تلقائياً على مدينتك.",
                reasonEn = "Suhoor cutoff & Iftar timings synced automatically to your city."
            )
        }

        if (hijri.month == 12 && hijri.day == 9) {
            return FastingRecommendation(
                isRecommended = true,
                isForbidden = false,
                isTomorrowRecommended = false,
                titleAr = "يوم عرفة المبارك (٩ ذو الحجة)",
                titleEn = "Day of Arafah (9 Dhu al-Hijjah)",
                titleUz = "Arafa kuni (9-Zulhijja)",
                titleRu = "День Арафа (9 Зуль-хиджа)",
                badgeAr = "سنة مؤكدة · يكفر سنتين",
                badgeEn = "Arafah Sunnah",
                reasonAr = "صيامه يكفّر السنة الماضية والسنة الباقية (صحيح مسلم).",
                reasonEn = "Fasting Arafah expiates the previous and coming year (Sahih Muslim)."
            )
        }

        if (hijri.month == 1 && hijri.day in 9..10) {
            val isAshura = hijri.day == 10
            return FastingRecommendation(
                isRecommended = true,
                isForbidden = false,
                isTomorrowRecommended = hijri.day == 9,
                titleAr = if (isAshura) "يوم عاشوراء (١٠ محرّم)" else "يوم تاسوعاء (٩ محرّم)",
                titleEn = if (isAshura) "Day of Ashura (10 Muharram)" else "Day of Tasu'a (9 Muharram)",
                titleUz = if (isAshura) "Ashuro kuni (10-Muharram)" else "Tosu'o kuni (9-Muharram)",
                titleRu = if (isAshura) "День Ашура (10 Мухаррам)" else "Тасуа (9 Мухаррам)",
                badgeAr = "صيام محرّم المستحب",
                badgeEn = "Sacred Muharram Fast",
                reasonAr = if (isAshura) {
                    "صيام يوم عاشوراء يكفّر السنة التي قبله (صحيح مسلم)."
                } else {
                    "يُستحب صيام التاسع من محرم مع العاشر اتباعاً للسنة النبوية."
                },
                reasonEn = if (isAshura) {
                    "Fasting Ashura expiates the past year (Sahih Muslim)."
                } else {
                    "Recommended to fast the 9th of Muharram alongside Ashura."
                }
            )
        }

        val isWhiteDay = hijri.day in 13..15
        val isMonThu = dow == Calendar.MONDAY || dow == Calendar.THURSDAY
        if (isWhiteDay || isMonThu) {
            val labelAr = when {
                isWhiteDay && isMonThu -> "الأيام البيض + سنة الإثنين/الخميس"
                isWhiteDay -> "صيام الأيام البيض (${hijri.day} ${hijri.monthNameAr})"
                dow == Calendar.MONDAY -> "صيام سنة يوم الإثنين"
                else -> "صيام سنة يوم الخميس"
            }
            val labelEn = when {
                isWhiteDay && isMonThu -> "White Days + Mon/Thu Sunnah"
                isWhiteDay -> "White Day (${hijri.day} ${hijri.monthNameEn})"
                dow == Calendar.MONDAY -> "Sunnah Fast of Monday"
                else -> "Sunnah Fast of Thursday"
            }
            return FastingRecommendation(
                isRecommended = true,
                isForbidden = false,
                isTomorrowRecommended = hijri.day in 13..14,
                titleAr = labelAr,
                titleEn = labelEn,
                titleUz = labelEn,
                titleRu = labelEn,
                badgeAr = "صيام نافلة اليوم",
                badgeEn = "Sunnah Fast Today",
                reasonAr = "أيام تُعرض فيها الأعمال أو من الأيام البيض التي كان النبي ﷺ يحافظ عليها.",
                reasonEn = "Deeds are presented on Mon/Thu, and the White Days equal a lifetime of fasting."
            )
        }

        val tomorrowWhite = tomorrowHijri.day in 13..15 &&
            !(tomorrowHijri.month == 12 && tomorrowHijri.day == 13)
        val tomorrowMonThu = tomorrowDow == Calendar.MONDAY || tomorrowDow == Calendar.THURSDAY
        val tomorrowArafah = tomorrowHijri.month == 12 && tomorrowHijri.day == 9
        val tomorrowAshura = tomorrowHijri.month == 1 && tomorrowHijri.day in 9..10
        val tomorrowFast = tomorrowWhite || tomorrowMonThu || tomorrowArafah || tomorrowAshura

        if (tomorrowFast) {
            return FastingRecommendation(
                isRecommended = false,
                isForbidden = false,
                isTomorrowRecommended = true,
                titleAr = "غداً يوم صيام سنّة مستحب",
                titleEn = "Recommended Sunnah Fast Tomorrow",
                titleUz = "Ertaga sunnat ro'za kuni",
                titleRu = "Завтра желательный пост-сунна",
                badgeAr = "استعد للسحور الليلة",
                badgeEn = "Prep Sahur Tonight",
                reasonAr = "فعّل منبه السحور الآن لتستيقظ قبل الفجر على صوت السحور المخصص.",
                reasonEn = "Enable the Sahur alarm now to wake up before Fajr with your custom Sahur chime."
            )
        }

        return FastingRecommendation(
            isRecommended = false,
            isForbidden = false,
            isTomorrowRecommended = false,
            titleAr = "رفيق السحور والصيام",
            titleEn = "Suhoor & Sunnah Fasting Companion",
            titleUz = "Saharlik va Sunnat ro'za hamrohi",
            titleRu = "Помощник сухура и поста",
            badgeAr = "السنة الأسبوعية",
            badgeEn = "Weekly Sunnah",
            reasonAr = "تذكير تلقائي للإثنين والخميس والأيام البيض (١٣-١٥) ومزامنة وقت الإمساك.",
            reasonEn = "Smart detection for Mon/Thu, White Days (13–15), and daily Suhoor/Iftar windows."
        )
    }
}

object SunnahFastingTracker {
    private const val PREF_FILE = "noor_fasting_companion"
    private const val KEY_FASTED_DATES = "fasted_date_keys_csv"

    fun getFastedDateSet(context: Context): Set<String> {
        val raw = NoorEncryptedPrefs.open(context, PREF_FILE).getString(KEY_FASTED_DATES, "").orEmpty()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun isDateFasted(context: Context, dateKey: String): Boolean {
        return getFastedDateSet(context).contains(dateKey)
    }

    fun getTotalFastedDays(context: Context): Int {
        return getFastedDateSet(context).size
    }

    fun toggleDateFasted(context: Context, dateKey: String): Pair<Boolean, Int> {
        val current = getFastedDateSet(context).toMutableSet()
        val nowFasted = if (current.contains(dateKey)) {
            current.remove(dateKey)
            false
        } else {
            current.add(dateKey)
            true
        }
        NoorEncryptedPrefs.open(context, PREF_FILE)
            .putString(KEY_FASTED_DATES, current.sorted().joinToString(","))
        return nowFasted to current.size
    }
}

/**
 * Interactive Ramadan & Sunnah Fasting Companion Card with Dawn Shimmer accent,
 * live Suhoor/Iftar windows, 1-tap Sahur alarm sync, and AES-256-GCM encrypted fasting log.
 */
@Composable
fun SunnahFastingCompanionCard(
    schedule: DailyPrayerSchedule,
    gregorianCal: Calendar,
    hijriToday: HijriDateModel,
    prefs: UserPreferences,
    lang: AppLanguage,
    is24Hour: Boolean,
    onToggleSahur: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current

    val tomorrowHijri = remember(gregorianCal.timeInMillis, prefs.hijriAdjustmentDays) {
        val tom = (gregorianCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        HijriCalendarEngine.gregorianToHijri(
            year = tom.get(Calendar.YEAR),
            month = tom.get(Calendar.MONTH) + 1,
            day = tom.get(Calendar.DAY_OF_MONTH),
            dayAdjustment = prefs.hijriAdjustmentDays
        )
    }

    val recommendation = remember(gregorianCal.timeInMillis, hijriToday, tomorrowHijri) {
        SunnahFastingAdvisor.evaluate(gregorianCal, hijriToday, tomorrowHijri)
    }

    var isTodayFasted by remember(schedule.dateKey) {
        mutableStateOf(SunnahFastingTracker.isDateFasted(context, schedule.dateKey))
    }
    var totalFastedCount by remember(schedule.dateKey) {
        mutableIntStateOf(SunnahFastingTracker.getTotalFastedDays(context))
    }

    val visualSettings = LocalNoorVisualSettings.current
    val shimmerBrush = if (visualSettings.effectsGoldShimmerEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "dawn_shimmer")
        val shimmerOffset by infiniteTransition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_sweep"
        )
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF38BDF8).copy(alpha = 0.28f),
                noorColors.goldAccent.copy(alpha = 0.72f),
                Color(0xFF34D399).copy(alpha = 0.34f)
            ),
            start = Offset(shimmerOffset * 600f, 0f),
            end = Offset(shimmerOffset * 600f + 260f, 220f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF38BDF8).copy(alpha = 0.28f),
                noorColors.goldAccent.copy(alpha = 0.58f),
                Color(0xFF34D399).copy(alpha = 0.34f)
            )
        )
    }

    val suhoorTimeText = remember(schedule.fajrMillis, prefs.timezoneId, lang, is24Hour) {
        L10n.formatPrayerTime(schedule.fajrMillis, prefs.timezoneId, lang, is24Hour, includeSeconds = false)
    }
    val iftarTimeText = remember(schedule.maghribMillis, prefs.timezoneId, lang, is24Hour) {
        L10n.formatPrayerTime(schedule.maghribMillis, prefs.timezoneId, lang, is24Hour, includeSeconds = false)
    }
    val sahurWakeMillis = schedule.fajrMillis - prefs.sahurMinutesBeforeFajr * 60_000L
    val sahurWakeText = remember(sahurWakeMillis, prefs.timezoneId, lang, is24Hour) {
        L10n.formatPrayerTime(sahurWakeMillis, prefs.timezoneId, lang, is24Hour, includeSeconds = false)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(width = 1.3.dp, brush = shimmerBrush, shape = RoundedCornerShape(22.dp))
            .testTag("sunnah_fasting_companion_card")
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            strong = recommendation.isRecommended || recommendation.isTomorrowRecommended,
            goldBorder = false,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            Color(0xFF38BDF8).copy(alpha = 0.28f),
                                            noorColors.emeraldAccent.copy(alpha = 0.14f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (recommendation.isRecommended) Icons.Rounded.AutoAwesome else Icons.Rounded.WbTwilight,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    recommendation.titleAr,
                                    recommendation.titleEn,
                                    recommendation.titleUz,
                                    recommendation.titleRu
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = L10n.pick(lang, recommendation.reasonAr, recommendation.reasonEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF38BDF8).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, recommendation.badgeAr, recommendation.badgeEn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8),
                            maxLines = 1
                        )
                    }
                }

                // Suhoor & Iftar Timing Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(noorColors.glassSurface.copy(alpha = 0.65f))
                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.24f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NightsStay, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = L10n.pick(lang, "نهاية السحور (الفجر)", "Suhoor Ends (Fajr)", "Saharlik (Bomdod)", "Конец сухура"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = suhoorTimeText,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "تنبيه السحور: $sahurWakeText",
                                "Sahur bell: $sahurWakeText"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF38BDF8)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(noorColors.glassSurface.copy(alpha = 0.65f))
                            .border(1.dp, noorColors.goldAccent.copy(alpha = 0.26f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WbTwilight, null, tint = noorColors.goldAccent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = L10n.pick(lang, "وقت الإفطار (المغرب)", "Iftar Time (Maghrib)", "Iftor (Shom)", "Время ифтара"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = iftarTimeText,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "مجموع أيام الصيام: $totalFastedCount",
                                "Logged fasts: $totalFastedCount"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.emeraldAccent,
                            modifier = Modifier.testTag("fasting_total_count")
                        )
                    }
                }

                // Interactive Sync Sahur + Encrypted Fasting Log Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val sahurActive = prefs.sahurReminderEnabled
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (sahurActive) Color(0xFF38BDF8).copy(alpha = 0.22f)
                                else noorColors.glassSurface
                            )
                            .border(
                                1.dp,
                                if (sahurActive) Color(0xFF38BDF8) else noorColors.glassBorderBottom,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onToggleSahur(!sahurActive) }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("fasting_sync_sahur_chip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (sahurActive) Icons.Rounded.AlarmOn else Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (sahurActive) Color(0xFF38BDF8) else noorColors.goldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (sahurActive) {
                                L10n.pick(lang, "منبه السحور مفعّل", "Sahur Alarm On", "Saharlik yoqilgan", "Будильник сухура вкл")
                            } else {
                                L10n.pick(lang, "تفعيل منبه السحور", "Enable Sahur Alarm", "Saharlikni yoqish", "Вкл. сухур")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sahurActive) Color(0xFF38BDF8) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isTodayFasted) noorColors.emeraldAccent.copy(alpha = 0.24f)
                                else noorColors.glassSurface
                            )
                            .border(
                                1.dp,
                                if (isTodayFasted) noorColors.emeraldAccent else noorColors.glassBorderBottom,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = !recommendation.isForbidden) {
                                val (fastedNow, newTotal) = SunnahFastingTracker.toggleDateFasted(context, schedule.dateKey)
                                isTodayFasted = fastedNow
                                totalFastedCount = newTotal
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("fasting_log_today_chip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isTodayFasted) noorColors.emeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isTodayFasted) {
                                L10n.pick(lang, "صائم اليوم ✓", "Fasted Today ✓", "Bugun ro'zador ✓", "Пост сегодня ✓")
                            } else {
                                L10n.pick(lang, "تسجيل صيام اليوم", "Log Today's Fast", "Ro'zani belgilash", "Отметить пост")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isTodayFasted) noorColors.emeraldAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
