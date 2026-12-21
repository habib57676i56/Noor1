package com.example.ui.screens.companions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.prefs.UserPreferences
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.DailyPrayerSchedule
import com.example.notifications.SunnahRemindersManager
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale

private object WhiteDaysEveStore {
    private const val PREF = "noor_white_days_eve"
    fun loadChecked(ctx: Context): Set<String> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("checked", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.toSet()
        }.getOrDefault(emptySet())
    }
    fun saveChecked(ctx: Context, set: Set<String>) {
        val arr = JSONArray().apply { set.forEach { put(it) } }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("checked", arr.toString()).apply()
    }
}

@Composable
fun WhiteDaysEvePlannerScreen(
    prefs: UserPreferences,
    todaySchedule: DailyPrayerSchedule,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalNoorColors.current

    var config by remember { mutableStateOf(SunnahRemindersManager.load(context)) }
    var checked by remember { mutableStateOf(WhiteDaysEveStore.loadChecked(context)) }

    val whiteDays = remember(prefs.hijriAdjustmentDays) {
        HijriCalendarEngine.getCurrentOrNextWhiteDays(prefs.hijriAdjustmentDays)
    }
    val shortFmt = remember { SimpleDateFormat("EEE d MMM", Locale.getDefault()) }
    val suhoorEnd = todaySchedule.fajrMillis - 10 * 60_000L

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            SunnahRemindersManager.scheduleAll(context, config, lang, prefs.hijriAdjustmentDays)
            Toast.makeText(context, L10n.pick(lang, "تم تفعيل منبّه ليلة ١٢ هجري للأيام البيض ✨", "White Days eve reminder scheduled ✨"), Toast.LENGTH_SHORT).show()
        }
    }

    fun applyConfig(next: com.example.notifications.SunnahReminderConfig) {
        config = next
        SunnahRemindersManager.saveAndSchedule(context, next, lang, prefs.hijriAdjustmentDays)
        if (next.whiteDaysFastingEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val prepItems = listOf(
        "eve_1" to L10n.pick(lang, "استحضار نية الصيام بالقلب قبل طلوع الفجر", "Set heartfelt intention before Fajr"),
        "eve_2" to L10n.pick(lang, "تجهيز ماء وتمر وسحور خفيف قبل النوم", "Prepare water, dates & light Suhoor"),
        "eve_3" to L10n.pick(lang, "تذكير الأهل والأصدقاء بصيام الأيام البيض", "Gently remind family or friends"),
        "eve_4" to L10n.pick(lang, "كتابة ٣ دعوات خاصة للحظة ما قبل المغرب", "Write 3 special duas for before Maghrib"),
        "eve_5" to L10n.pick(lang, "تخصيص وقت هادئ للقرآن والذكر أثناء الصيام", "Plan quiet Quran & Dhikr time")
    )

    val duas = listOf(
        Triple(
            L10n.pick(lang, "عند الإفطار", "At Iftar"),
            "ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ.",
            L10n.pick(lang, "ثابت في سنن أبي داود عند فطر النبي ﷺ.", "Reported when breaking the fast.")
        ),
        Triple(
            L10n.pick(lang, "دعاء ما قبل المغرب (ساعة الإجابة)", "Before Maghrib Dua"),
            "اللَّهُمَّ إِنِّي أَسْأَلُكَ بِرَحْمَتِكَ الَّتِي وَسِعَتْ كُلَّ شَيْءٍ أَنْ تَغْفِرَ لِي.",
            L10n.pick(lang, "للصائم دعوة مستجابة عند فطره لا تُرد.", "A fasting person's supplication before breaking fast is answered.")
        ),
        Triple(
            L10n.pick(lang, "البركة في السحور", "Blessing of Suhoor"),
            "تَسَحَّرُوا فَإِنَّ فِي السَّحُورِ بَرَكَةً.",
            L10n.pick(lang, "متفق عليه — ولو بجرعة ماء أو تمرة.", "Agreed upon — even a sip of water or a date brings blessing.")
        )
    )

    val timePresets = listOf(
        Triple(19, 0, "7:00 م"),
        Triple(20, 0, "8:00 م"),
        Triple(20, 30, "8:30 م"),
        Triple(21, 30, "9:30 م")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("white_days_eve_planner_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "خطة ومنبّه ليلة ١٢ هجري", "White Days Eve Planner"),
            subtitle = L10n.pick(lang, "تجهيز الأيام البيض + منبّه تلقائي + أدعية السحور والإفطار", "Eve-of-12th alarm, prep checklist & fasting duas"),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Upcoming 3 White Days Hero Card
            if (whiteDays.isNotEmpty()) {
                val first = whiteDays.first()
                val isSacred = HijriCalendarEngine.isSacredMonth(first.hijri.month)
                item {
                    LiquidGlassCard(strong = true, goldBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NightsStay, null, tint = GoldBright, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "الأيام البيض: ١٣، ١٤، ١٥ ${first.hijri.monthNameAr}",
                                        "White Days: 13, 14, 15 ${first.hijri.monthNameEn}"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        if (isSacred) "في شهر حرام — أجر مضاعف بإذن الله" else "صيام ثلاثة أيام من كل شهر هجري",
                                        if (isSacred) "During a Sacred Month" else "Monthly Prophetic Sunnah fast"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            whiteDays.forEach { wd ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(GoldPrimary.copy(alpha = 0.14f))
                                        .border(1.dp, GoldBright.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("${wd.hijri.day} ${wd.hijri.monthNameAr}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = GoldBright)
                                    Text(shortFmt.format(wd.gregorian.time), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple(L10n.pick(lang, "إمساك السحور", "Suhoor Ends"), L10n.formatPrayerTime(suhoorEnd, prefs.timezoneId, lang, false), GoldBright),
                                Triple(L10n.pick(lang, "أذان الفجر", "Fajr"), L10n.formatPrayerTime(todaySchedule.fajrMillis, prefs.timezoneId, lang, false), EmeraldPrimary),
                                Triple(L10n.pick(lang, "الإفطار", "Iftar"), L10n.formatPrayerTime(todaySchedule.maghribMillis, prefs.timezoneId, lang, false), GoldPrimary)
                            ).forEach { (lbl, tm, acc) ->
                                Column(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(acc.copy(alpha = 0.12f)).padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(lbl, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(tm, fontWeight = FontWeight.Bold, color = acc)
                                }
                            }
                        }
                    }
                }
            }

            // Real AlarmManager Reminder Toggle + Time Presets
            item {
                LiquidGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (config.whiteDaysFastingEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            null,
                            tint = if (config.whiteDaysFastingEnabled) EmeraldPrimary else colors.goldAccent,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                L10n.pick(lang, "منبّه ليلة ١٢، ١٣، ١٤ هجري التلقائي", "Auto Eve Reminder (12th, 13th, 14th)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                L10n.pick(lang, "يُذكّرك مساء كل ليلة قبل صيام الأيام البيض", "Notifies you the night before each White Day"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.whiteDaysFastingEnabled,
                            onCheckedChange = { enabled ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                applyConfig(config.copy(whiteDaysFastingEnabled = enabled))
                            },
                            modifier = Modifier.testTag("white_days_eve_switch")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        timePresets.forEach { (h, m, label) ->
                            val selected = config.whiteDaysHour == h && config.whiteDaysMinute == m
                            Surface(
                                onClick = {
                                    applyConfig(config.copy(whiteDaysHour = h, whiteDaysMinute = m, whiteDaysFastingEnabled = true))
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) EmeraldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (selected) EmeraldPrimary else Color.Transparent),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            SunnahRemindersManager.sendTestSunnahNotification(context, "white_days", lang)
                            Toast.makeText(context, L10n.pick(lang, "تم إرسال تذكير تجريبي ✨", "Test reminder sent ✨"), Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF1A1405)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(L10n.pick(lang, "تجربة إشعار التذكير الآن", "Send Test Notification"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Eve-of-12th Prep Checklist
            item {
                Text(L10n.pick(lang, "خطة تجهيز ليلة ١٢ هجري", "Eve-of-12th Prep Checklist"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(prepItems, key = { it.first }) { (key, title) ->
                val done = key in checked
                LiquidGlassCard(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val next = if (done) checked - key else checked + key
                        checked = next
                        WhiteDaysEveStore.saveChecked(context, next)
                    },
                    goldBorder = done,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            null,
                            tint = if (done) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = if (done) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }

            // Authentic Fasting & Pre-Maghrib Duas
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WbTwilight, null, tint = GoldBright, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.pick(lang, "أدعية السحور وما قبل الإفطار", "Suhoor & Iftar Duas"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            items(duas) { (title, arabic, note) ->
                LiquidGlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.goldAccent)
                        IconButton(
                            onClick = {
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "$title\n\n$arabic\n\n$note")
                                }, L10n.pick(lang, "مشاركة الدعاء", "Share Dua")))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share Dua", tint = colors.goldAccent)
                        }
                    }
                    Text(
                        text = arabic,
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 23.sp,
                        lineHeight = 39.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
