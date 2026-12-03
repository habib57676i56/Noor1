package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness3
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.model.AppLanguage
import com.example.notifications.NoorAlarmScheduler
import com.example.notifications.SunnahReminderConfig
import com.example.notifications.SunnahRemindersManager
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess
import com.example.viewmodel.NoorViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class SunnahTimePreset(val hour: Int, val minute: Int, val labelAr: String, val labelEn: String)

/**
 * Smart Sunnah & Islamic Seasons Reminders Hub («منبّهات السنن والمواسم الذكية»):
 * 6 real AlarmManager-backed reminders synced automatically across reboots and rollovers.
 */
@Composable
fun SunnahRemindersScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val noorColors = LocalNoorColors.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var config by remember { mutableStateOf(SunnahRemindersManager.load(context)) }
    var pendingTestKey by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingTestKey?.let { key ->
                SunnahRemindersManager.sendTestSunnahNotification(context, key, lang)
                Toast.makeText(
                    context,
                    L10n.pick(lang, "تم إرسال إشعار تجريبي الآن ✨", "Test Sunnah notification sent ✨"),
                    Toast.LENGTH_SHORT
                ).show()
            }
            pendingTestKey = null
            SunnahRemindersManager.scheduleAll(context, config, lang, prefs.hijriAdjustmentDays)
        } else {
            Toast.makeText(
                context,
                L10n.pick(lang, "يرجى تفعيل إذن الإشعارات لتصلك منبّهات السنن", "Please allow notifications to receive Sunnah reminders"),
                Toast.LENGTH_LONG
            ).show()
            pendingTestKey = null
        }
    }

    fun hasNotificationPermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    fun updateConfig(newCfg: SunnahReminderConfig, toastMsg: String? = null) {
        config = newCfg
        SunnahRemindersManager.saveAndSchedule(context, newCfg, lang, prefs.hijriAdjustmentDays)
        if (newCfg.activeCount > 0 && !hasNotificationPermission() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (toastMsg != null) {
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerTest(key: String) {
        if (hasNotificationPermission()) {
            SunnahRemindersManager.sendTestSunnahNotification(context, key, lang)
            Toast.makeText(
                context,
                L10n.pick(lang, "تم إرسال إشعار تجريبي الآن ✨", "Test notification sent ✨"),
                Toast.LENGTH_SHORT
            ).show()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingTestKey = key
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val todayHijri = remember(prefs.hijriAdjustmentDays) {
        val cal = Calendar.getInstance()
        HijriCalendarEngine.gregorianToHijri(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            dayAdjustment = prefs.hijriAdjustmentDays
        )
    }

    val dateFormatter = remember(lang) {
        val locale = when (lang) {
            AppLanguage.ARABIC -> Locale("ar")
            AppLanguage.UZBEK -> Locale("uz")
            AppLanguage.RUSSIAN -> Locale("ru")
            AppLanguage.ENGLISH -> Locale.ENGLISH
        }
        SimpleDateFormat(if (isAr) "EEE d MMM · HH:mm" else "EEE, d MMM · HH:mm", locale)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sunnah_reminders_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "منبّهات السنن والمواسم 🌙", "Smart Sunnah Reminders 🌙"),
            subtitle = L10n.pick(
                lang,
                "٦ تذكيرات ذكية تلقائية لإحياء السنن النبوية والمواسم الهجرية",
                "6 automatic AlarmManager reminders for Prophetic Sunnah & Hijri seasons"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Master Card + Hijri Status
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF0E3629), Color(0xFF07211A)))
                        )
                        .border(1.4.dp, GoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "اليوم الهجري: ${todayHijri.day} ${todayHijri.monthNameAr} ${todayHijri.year} هـ",
                                        "Today Hijri: ${todayHijri.day} ${todayHijri.monthNameEn} ${todayHijri.year} AH"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GoldPrimary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "«أحب الأعمال إلى الله أدومها وإن قلّ»",
                                        "\"The most beloved deeds to Allah are the most consistent, even if small\""
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = AmiriFontFamily,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (config.activeCount > 0) SemanticSuccess.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f))
                                    .border(1.dp, if (config.activeCount > 0) SemanticSuccess else GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = L10n.pick(lang, "${config.activeCount} / ٦ مفعّل", "${config.activeCount} / 6 Active"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (config.activeCount > 0) SemanticSuccess else GoldPrimary
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val targetAll = !config.allEnabled
                                updateConfig(
                                    config.copy(
                                        kahfFridayEnabled = targetAll,
                                        monThuFastingEnabled = targetAll,
                                        whiteDaysFastingEnabled = targetAll,
                                        duhaPrayerEnabled = targetAll,
                                        witrPrayerEnabled = targetAll,
                                        salawatDailyEnabled = targetAll
                                    ),
                                    toastMsg = if (targetAll) {
                                        L10n.pick(lang, "تم تفعيل جميع منبّهات السنن الستة ✨", "All 6 Sunnah reminders enabled ✨")
                                    } else {
                                        L10n.pick(lang, "تم إيقاف منبّهات السنن", "All Sunnah reminders paused")
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sunnah_master_toggle_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (config.allEnabled) Color(0xFF1B4D3E) else GoldPrimary,
                                contentColor = if (config.allEnabled) Color.White else EmeraldDeep
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (config.allEnabled) {
                                    L10n.pick(lang, "إيقاف جميع المنبّهات مؤقتاً", "Pause All 6 Reminders")
                                } else {
                                    L10n.pick(lang, "تفعيل جميع منبّهات السنن الستة بضغطة واحدة ✨", "Enable All 6 Sunnah Reminders ✨")
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // 1. Friday Surah Al-Kahf
            item {
                val nextTrigger = remember(config.kahfHour, config.kahfMinute) {
                    dateFormatter.format(
                        Date(
                            SunnahRemindersManager.computeNextWeekdayTriggerMillis(
                                targetDaysOfWeek = setOf(Calendar.FRIDAY),
                                hour = config.kahfHour,
                                minute = config.kahfMinute
                            )
                        )
                    )
                }
                SunnahReminderCard(
                    testTagKey = "kahf",
                    icon = Icons.Rounded.MenuBook,
                    accentColor = noorColors.goldAccent,
                    title = L10n.pick(lang, "سورة الكهف يوم الجمعة ✨", "Friday Surah Al-Kahf ✨"),
                    subtitle = L10n.pick(
                        lang,
                        "يُنبّهك كل جمعة لقراءة سورة الكهف: «أضاء له من النور ما بين الجمعتين»",
                        "Reminds you every Friday to recite Surah Al-Kahf for light between two Fridays"
                    ),
                    enabled = config.kahfFridayEnabled,
                    nextTriggerLabel = nextTrigger,
                    currentHour = config.kahfHour,
                    currentMinute = config.kahfMinute,
                    presets = listOf(
                        SunnahTimePreset(8, 0, "٨:٠٠ ص", "08:00"),
                        SunnahTimePreset(9, 0, "٩:٠٠ ص", "09:00"),
                        SunnahTimePreset(10, 30, "١٠:٣٠ ص", "10:30"),
                        SunnahTimePreset(14, 0, "٢:٠٠ م", "14:00")
                    ),
                    onToggle = { enabled -> updateConfig(config.copy(kahfFridayEnabled = enabled)) },
                    onPickTime = { h, m -> updateConfig(config.copy(kahfHour = h, kahfMinute = m, kahfFridayEnabled = true)) },
                    onTest = { triggerTest("kahf") }
                )
            }

            // 2. Monday & Thursday Fasting Eve
            item {
                val nextTrigger = remember(config.monThuHour, config.monThuMinute) {
                    dateFormatter.format(
                        Date(
                            SunnahRemindersManager.computeNextWeekdayTriggerMillis(
                                targetDaysOfWeek = setOf(Calendar.SUNDAY, Calendar.WEDNESDAY),
                                hour = config.monThuHour,
                                minute = config.monThuMinute
                            )
                        )
                    )
                }
                SunnahReminderCard(
                    testTagKey = "mon_thu",
                    icon = Icons.Rounded.Brightness3,
                    accentColor = noorColors.emeraldAccent,
                    title = L10n.pick(lang, "صيام الاثنين والخميس (تذكير الليلة السابقة) 🌙", "Mon & Thu Fasting Eve 🌙"),
                    subtitle = L10n.pick(
                        lang,
                        "يُذكّرك مساء الأحد والأربعاء لتبييت النية وتحضير السحور لصيام السنة",
                        "Reminds you on Sunday & Wednesday nights to intend fasting & prepare Suhoor"
                    ),
                    enabled = config.monThuFastingEnabled,
                    nextTriggerLabel = nextTrigger,
                    currentHour = config.monThuHour,
                    currentMinute = config.monThuMinute,
                    presets = listOf(
                        SunnahTimePreset(19, 30, "٧:٣٠ م", "19:30"),
                        SunnahTimePreset(20, 30, "٨:٣٠ م", "20:30"),
                        SunnahTimePreset(21, 30, "٩:٣٠ م", "21:30"),
                        SunnahTimePreset(22, 0, "١٠:٠٠ م", "22:00")
                    ),
                    onToggle = { enabled -> updateConfig(config.copy(monThuFastingEnabled = enabled)) },
                    onPickTime = { h, m -> updateConfig(config.copy(monThuHour = h, monThuMinute = m, monThuFastingEnabled = true)) },
                    onTest = { triggerTest("mon_thu") }
                )
            }

            // 3. Hijri White Days (13-15) Fasting Eve
            item {
                val nextTrigger = remember(config.whiteDaysHour, config.whiteDaysMinute, prefs.hijriAdjustmentDays) {
                    dateFormatter.format(
                        Date(
                            SunnahRemindersManager.computeNextWhiteDaysEveTriggerMillis(
                                hour = config.whiteDaysHour,
                                minute = config.whiteDaysMinute,
                                hijriAdjustmentDays = prefs.hijriAdjustmentDays
                            )
                        )
                    )
                }
                SunnahReminderCard(
                    testTagKey = "white_days",
                    icon = Icons.Rounded.CalendarMonth,
                    accentColor = if (noorColors.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
                    title = L10n.pick(lang, "صيام الأيام البيض (١٣–١٤–١٥ هجري) 🌕", "Hijri White Days (13–15) 🌕"),
                    subtitle = L10n.pick(
                        lang,
                        "حساب هجري تلقائي يُنبّهك ليلة ١٣ و١٤ و١٥ من كل شهر هجري (باستثناء رمضان)",
                        "Automatic Hijri calendar alert on the eve of the 13th, 14th & 15th (auto-skips Ramadan)"
                    ),
                    enabled = config.whiteDaysFastingEnabled,
                    nextTriggerLabel = nextTrigger,
                    currentHour = config.whiteDaysHour,
                    currentMinute = config.whiteDaysMinute,
                    presets = listOf(
                        SunnahTimePreset(19, 0, "٧:٠٠ م", "19:00"),
                        SunnahTimePreset(20, 0, "٨:٠٠ م", "20:00"),
                        SunnahTimePreset(21, 0, "٩:٠٠ م", "21:00")
                    ),
                    onToggle = { enabled -> updateConfig(config.copy(whiteDaysFastingEnabled = enabled)) },
                    onPickTime = { h, m -> updateConfig(config.copy(whiteDaysHour = h, whiteDaysMinute = m, whiteDaysFastingEnabled = true)) },
                    onTest = { triggerTest("white_days") }
                )
            }

            // 4. Duha Prayer
            item {
                val nextTrigger = remember(config.duhaHour, config.duhaMinute) {
                    dateFormatter.format(Date(NoorAlarmScheduler.computeNextTriggerMillis(config.duhaHour, config.duhaMinute)))
                }
                SunnahReminderCard(
                    testTagKey = "duha",
                    icon = Icons.Rounded.WbSunny,
                    accentColor = if (noorColors.isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                    title = L10n.pick(lang, "صلاة الضحى (صلاة الأوابين) ☀️", "Duha Prayer (Salat al-Awwabin) ☀️"),
                    subtitle = L10n.pick(
                        lang,
                        "تذكير يومي بركعتي الضحى — تُجزئ عن صدقة ٣٦٠ مفصلاً في الجسد",
                        "Daily reminder for 2+ Rak'ahs of Duha — charity for all 360 joints"
                    ),
                    enabled = config.duhaPrayerEnabled,
                    nextTriggerLabel = nextTrigger,
                    currentHour = config.duhaHour,
                    currentMinute = config.duhaMinute,
                    presets = listOf(
                        SunnahTimePreset(8, 30, "٨:٣٠ ص", "08:30"),
                        SunnahTimePreset(9, 30, "٩:٣٠ ص", "09:30"),
                        SunnahTimePreset(10, 30, "١٠:٣٠ ص", "10:30")
                    ),
                    onToggle = { enabled -> updateConfig(config.copy(duhaPrayerEnabled = enabled)) },
                    onPickTime = { h, m -> updateConfig(config.copy(duhaHour = h, duhaMinute = m, duhaPrayerEnabled = true)) },
                    onTest = { triggerTest("duha") }
                )
            }

            // 5. Witr Prayer
            item {
                val nextTrigger = remember(config.witrHour, config.witrMinute) {
                    dateFormatter.format(Date(NoorAlarmScheduler.computeNextTriggerMillis(config.witrHour, config.witrMinute)))
                }
                SunnahReminderCard(
                    testTagKey = "witr",
                    icon = Icons.Rounded.Bedtime,
                    accentColor = if (noorColors.isDark) Color(0xFFA78BFA) else Color(0xFF6D28D9),
                    title = L10n.pick(lang, "صلاة الوتر قبل النوم 🌌", "Witr Prayer Before Sleep 🌌"),
                    subtitle = L10n.pick(
                        lang,
                        "تذكير مسائي هادئ لختم يومك بصلاة الوتر والمناجاة والدعاء",
                        "Peaceful nightly reminder to seal your day with Witr prayer & Dua"
                    ),
                    enabled = config.witrPrayerEnabled,
                    nextTriggerLabel = nextTrigger,
                    currentHour = config.witrHour,
                    currentMinute = config.witrMinute,
                    presets = listOf(
                        SunnahTimePreset(21, 30, "٩:٣٠ م", "21:30"),
                        SunnahTimePreset(22, 15, "١٠:١٥ م", "22:15"),
                        SunnahTimePreset(23, 0, "١١:٠٠ م", "23:00")
                    ),
                    onToggle = { enabled -> updateConfig(config.copy(witrPrayerEnabled = enabled)) },
                    onPickTime = { h, m -> updateConfig(config.copy(witrHour = h, witrMinute = m, witrPrayerEnabled = true)) },
                    onTest = { triggerTest("witr") }
                )
            }

            // 6. Daily Salawat upon Prophet Muhammad ﷺ
            item {
                val nextTrigger = remember(config.salawatHour, config.salawatMinute) {
                    dateFormatter.format(Date(NoorAlarmScheduler.computeNextTriggerMillis(config.salawatHour, config.salawatMinute)))
                }
                SunnahReminderCard(
                    testTagKey = "salawat",
                    icon = Icons.Rounded.Favorite,
                    accentColor = if (noorColors.isDark) Color(0xFFF472B6) else Color(0xFFBE185D),
                    title = L10n.pick(lang, "الصلاة على النبي ﷺ يومياً 🕌", "Daily Salawat Upon the Prophet ﷺ 🕌"),
                    subtitle = L10n.pick(
                        lang,
                        "تذكير يومي عطِر بالإكثار من الصلاة والسلام على رسول الله ﷺ",
                        "Daily fragrant reminder to send abundant Salawat upon Prophet Muhammad ﷺ"
                    ),
                    enabled = config.salawatDailyEnabled,
                    nextTriggerLabel = nextTrigger,
                    currentHour = config.salawatHour,
                    currentMinute = config.salawatMinute,
                    presets = listOf(
                        SunnahTimePreset(13, 0, "١:٠٠ م", "13:00"),
                        SunnahTimePreset(15, 30, "٣:٣٠ م", "15:30"),
                        SunnahTimePreset(17, 0, "٥:٠٠ م", "17:00"),
                        SunnahTimePreset(20, 0, "٨:٠٠ م", "20:00")
                    ),
                    onToggle = { enabled -> updateConfig(config.copy(salawatDailyEnabled = enabled)) },
                    onPickTime = { h, m -> updateConfig(config.copy(salawatHour = h, salawatMinute = m, salawatDailyEnabled = true)) },
                    onTest = { triggerTest("salawat") }
                )
            }
        }
    }
}

@Composable
private fun SunnahReminderCard(
    testTagKey: String,
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String,
    enabled: Boolean,
    nextTriggerLabel: String,
    currentHour: Int,
    currentMinute: Int,
    presets: List<SunnahTimePreset>,
    onToggle: (Boolean) -> Unit,
    onPickTime: (Int, Int) -> Unit,
    onTest: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    LiquidGlassCard(
        goldBorder = enabled,
        modifier = Modifier.testTag("sunnah_card_$testTagKey")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (enabled) 0.22f else 0.10f))
                    .border(1.dp, accentColor.copy(alpha = if (enabled) 0.7f else 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("sunnah_switch_$testTagKey")
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = if (enabled) noorColors.emeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        if (enabled) "الموعد القادم: $nextTriggerLabel" else "الوقت المختار: %02d:%02d".format(Locale.US, currentHour, currentMinute),
                        if (enabled) "Next: $nextTriggerLabel" else "Time: %02d:%02d".format(Locale.US, currentHour, currentMinute)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) noorColors.emeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onTest,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("sunnah_test_$testTagKey"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(L10n.pick(lang, "تجربة", "Test"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { preset ->
                val isSelected = preset.hour == currentHour && preset.minute == currentMinute
                LiquidGlassChip(
                    label = L10n.pick(lang, preset.labelAr, preset.labelEn),
                    selected = isSelected,
                    onClick = { onPickTime(preset.hour, preset.minute) }
                )
            }
        }
    }
}
