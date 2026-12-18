package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.data.local.catalog.SurahCatalog
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlin.math.ceil

// ---------------------------------------------------------------------------
// 1. SMART HIFZ REPEAT ENGINE (Range, per-Ayah repeat, range loop, echo pause)
// ---------------------------------------------------------------------------

@Immutable
internal data class SmartHifzRepeatConfig(
    val surahNumber: Int,
    val fromAyah: Int,
    val toAyah: Int,
    val perAyahRepeat: Int = 3,
    val rangeRepeat: Int = 2, // 0 = infinite
    val pauseSeconds: Int = 5
)

@Immutable
internal data class SmartHifzRepeatSession(
    val config: SmartHifzRepeatConfig,
    val currentAyah: Int,
    val currentAyahIteration: Int = 1,
    val currentRangeIteration: Int = 1,
    val isEchoPauseActive: Boolean = false,
    val echoSecondsRemaining: Int = 0
)

/**
 * Interactive Smart Hifz Repeat Dialog inside the Mushaf.
 * Lets learners choose Ayah range, per-Ayah repeats, range repeats, and silent echo pause.
 */
@Composable
internal fun MushafSmartHifzRepeatDialog(
    surahNumber: Int,
    initialFromAyah: Int,
    onStartRepeat: (SmartHifzRepeatConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val surah = remember(surahNumber) { SurahCatalog.findSurah(surahNumber) }
    val maxAyah = surah.verseCount.coerceAtLeast(1)

    var fromAyah by remember(surahNumber, initialFromAyah) {
        mutableIntStateOf(initialFromAyah.coerceIn(1, maxAyah))
    }
    var toAyah by remember(surahNumber, initialFromAyah, maxAyah) {
        mutableIntStateOf((initialFromAyah + 2).coerceIn(fromAyah, maxAyah))
    }
    var perAyahRepeat by remember { mutableIntStateOf(3) }
    var rangeRepeat by remember { mutableIntStateOf(2) } // 0 = infinite
    var pauseSeconds by remember { mutableIntStateOf(5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF14211D),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        modifier = Modifier.testTag("mushaf_smart_hifz_repeat_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Repeat, contentDescription = null, tint = GoldBright, modifier = Modifier.size(22.dp))
                Column {
                    Text(
                        text = L10n.pick(lang, "مُكرّر الحفظ الذكي", "Smart Hifz Repeat"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = L10n.pick(lang, "سورة ${surah.nameAr} (${surah.verseCount} آية)", "${surah.nameEn} (${surah.verseCount} ayahs)"),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright.copy(alpha = 0.9f)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // From / To Ayah steppers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactAyahStepper(
                        label = L10n.pick(lang, "من آية", "From"),
                        value = fromAyah,
                        onDecrement = {
                            if (fromAyah > 1) {
                                fromAyah -= 1
                            }
                        },
                        onIncrement = {
                            if (fromAyah < maxAyah) {
                                fromAyah += 1
                                if (toAyah < fromAyah) toAyah = fromAyah
                            }
                        },
                        testTagPrefix = "hifz_from_ayah",
                        modifier = Modifier.weight(1f)
                    )
                    CompactAyahStepper(
                        label = L10n.pick(lang, "إلى آية", "To"),
                        value = toAyah,
                        onDecrement = {
                            if (toAyah > fromAyah) toAyah -= 1
                        },
                        onIncrement = {
                            if (toAyah < maxAyah) toAyah += 1
                        },
                        testTagPrefix = "hifz_to_ayah",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Per-Ayah repeat pills
                OptionChipRow(
                    title = L10n.pick(lang, "تكرار كل آية", "Repeat Each Ayah"),
                    options = listOf(1 to "1×", 2 to "2×", 3 to "3×", 5 to "5×", 7 to "7×"),
                    selected = perAyahRepeat,
                    testTagPrefix = "hifz_per_ayah",
                    onSelect = { perAyahRepeat = it }
                )

                // Full range repeat pills
                OptionChipRow(
                    title = L10n.pick(lang, "تكرار المقطع كاملًا", "Repeat Range"),
                    options = listOf(1 to "1×", 2 to "2×", 3 to "3×", 5 to "5×", 0 to "∞"),
                    selected = rangeRepeat,
                    testTagPrefix = "hifz_range_repeat",
                    onSelect = { rangeRepeat = it }
                )

                // Silent echo pause seconds
                OptionChipRow(
                    title = L10n.pick(lang, "وقفة صامتة للترديد بعد كل آية", "Echo Pause After Each Ayah"),
                    options = listOf(
                        0 to L10n.pick(lang, "لا", "0s"),
                        3 to L10n.pick(lang, "3ث", "3s"),
                        5 to L10n.pick(lang, "5ث", "5s"),
                        8 to L10n.pick(lang, "8ث", "8s"),
                        12 to L10n.pick(lang, "12ث", "12s")
                    ),
                    selected = pauseSeconds,
                    testTagPrefix = "hifz_pause_sec",
                    onSelect = { pauseSeconds = it }
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldBright.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, GoldBright.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "سيُتلى المقطع ($fromAyah–$toAyah) · كل آية $perAyahRepeat مرات مع وقفة $pauseSeconds ثوانٍ لتردّد خلف الشيخ.",
                            "Recites Ayahs $fromAyah–$toAyah · $perAyahRepeat× each with ${pauseSeconds}s echo pause."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFF4D6),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeTo = toAyah.coerceIn(fromAyah, maxAyah)
                    onStartRepeat(
                        SmartHifzRepeatConfig(
                            surahNumber = surahNumber,
                            fromAyah = fromAyah,
                            toAyah = safeTo,
                            perAyahRepeat = perAyahRepeat,
                            rangeRepeat = rangeRepeat,
                            pauseSeconds = pauseSeconds
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("hifz_smart_repeat_start_btn")
            ) {
                Text(L10n.pick(lang, "بدء التكرار", "Start"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(L10n.pick(lang, "إلغاء", "Cancel"), color = Color(0xFFCAD4D0))
            }
        }
    )
}

@Composable
internal fun SmartHifzRepeatStatusBanner(
    session: SmartHifzRepeatSession,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val cfg = session.config
    val rangeIterText = if (cfg.rangeRepeat == 0) "${session.currentRangeIteration}/∞" else "${session.currentRangeIteration}/${cfg.rangeRepeat}"

    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xEB10261F),
        border = BorderStroke(1.1.dp, if (session.isEchoPauseActive) GoldBright else EmeraldPrimary.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("mushaf_smart_hifz_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Repeat,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (session.isEchoPauseActive) {
                    L10n.pick(
                        lang,
                        "ردّد الآية ${session.currentAyah} · ${session.echoSecondsRemaining}ث",
                        "Echo A${session.currentAyah} · ${session.echoSecondsRemaining}s"
                    )
                } else {
                    L10n.pick(
                        lang,
                        "آية ${session.currentAyah} (${session.currentAyahIteration}/${cfg.perAyahRepeat}) · مقطع $rangeIterText",
                        "A${session.currentAyah} (${session.currentAyahIteration}/${cfg.perAyahRepeat}) · Loop $rangeIterText"
                    )
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (session.isEchoPauseActive) GoldBright else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(
                onClick = onStop,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("mushaf_smart_hifz_stop_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.StopCircle,
                    contentDescription = L10n.pick(lang, "إيقاف التكرار", "Stop Repeat"),
                    tint = Color(0xFFFF8F8F),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactAyahStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFCED8D4)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("${testTagPrefix}_dec")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "-", tint = GoldBright, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "$value",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.testTag("${testTagPrefix}_val")
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("${testTagPrefix}_inc")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "+", tint = GoldBright, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun OptionChipRow(
    title: String,
    options: List<Pair<Int, String>>,
    selected: Int,
    testTagPrefix: String,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = GoldBright,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (value, label) ->
                val isPicked = selected == value
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isPicked) EmeraldPrimary else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(
                        width = if (isPicked) 1.3.dp else 0.8.dp,
                        color = if (isPicked) GoldBright else Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(value) }
                        .testTag("${testTagPrefix}_$value")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isPicked) FontWeight.ExtraBold else FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 2. INTERACTIVE DAILY KHATMAH PLAN (10 / 20 / 30 / 60 days, persistent local)
// ---------------------------------------------------------------------------

@Immutable
internal data class KhatmahPlanState(
    val targetDays: Int = 30,
    val currentDay: Int = 1,
    val startPage: Int = 1,
    val startedAtMillis: Long = System.currentTimeMillis()
) {
    val pagesPerDay: Int
        get() = ceil(604.0 / targetDays.coerceIn(1, 365).toDouble()).toInt().coerceAtLeast(1)

    val todayStartPage: Int
        get() = (((currentDay - 1) * pagesPerDay) + 1).coerceIn(1, 604)

    val todayEndPage: Int
        get() = (todayStartPage + pagesPerDay - 1).coerceIn(todayStartPage, 604)

    val completedPages: Int
        get() = ((currentDay - 1) * pagesPerDay).coerceIn(0, 604)

    val progressFraction: Float
        get() = (completedPages.toFloat() / 604f).coerceIn(0f, 1f)

    val isCompleted: Boolean
        get() = currentDay > targetDays || completedPages >= 604
}

internal object KhatmahPlanStore {
    private const val PREFS_NAME = "noor_mushaf_khatmah_plan"
    private const val KEY_TARGET_DAYS = "target_days"
    private const val KEY_CURRENT_DAY = "current_day"
    private const val KEY_START_PAGE = "start_page"
    private const val KEY_STARTED_AT = "started_at"

    fun load(context: Context): KhatmahPlanState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val days = prefs.getInt(KEY_TARGET_DAYS, 30).coerceIn(7, 180)
        val cur = prefs.getInt(KEY_CURRENT_DAY, 1).coerceIn(1, days + 1)
        val startP = prefs.getInt(KEY_START_PAGE, 1).coerceIn(1, 604)
        val started = prefs.getLong(KEY_STARTED_AT, System.currentTimeMillis())
        return KhatmahPlanState(
            targetDays = days,
            currentDay = cur,
            startPage = startP,
            startedAtMillis = started
        )
    }

    fun save(context: Context, state: KhatmahPlanState) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_TARGET_DAYS, state.targetDays)
            .putInt(KEY_CURRENT_DAY, state.currentDay)
            .putInt(KEY_START_PAGE, state.startPage)
            .putLong(KEY_STARTED_AT, state.startedAtMillis)
            .apply()
    }
}

@Composable
internal fun MushafKhatmahPlanDialog(
    plan: KhatmahPlanState,
    currentMushafPage: Int,
    onChangeTargetDays: (Int) -> Unit,
    onMarkTodayDone: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onResetPlan: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val pct = (plan.progressFraction * 100f).toInt().coerceIn(0, 100)
    val startMeta = remember(plan.todayStartPage) { MadinahMushafPageCatalog.pageMeta(plan.todayStartPage) }
    val endMeta = remember(plan.todayEndPage) { MadinahMushafPageCatalog.pageMeta(plan.todayEndPage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF14211D),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        modifier = Modifier.testTag("mushaf_khatmah_plan_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = GoldBright, modifier = Modifier.size(22.dp))
                Text(
                    text = L10n.pick(lang, "خطة الختمة اليومية", "Daily Khatmah Plan"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OptionChipRow(
                    title = L10n.pick(lang, "مدة الختمة (يوم)", "Plan Duration (Days)"),
                    options = listOf(10 to "10", 20 to "20", 30 to "30", 60 to "60"),
                    selected = plan.targetDays,
                    testTagPrefix = "khatmah_days",
                    onSelect = onChangeTargetDays
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0E1B17),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (plan.isCompleted) {
                                    L10n.pick(lang, "مبارك! أتممت الختمة المباركة", "Mubarak! Khatmah Complete")
                                } else {
                                    L10n.pick(lang, "اليوم ${plan.currentDay} من ${plan.targetDays}", "Day ${plan.currentDay} of ${plan.targetDays}")
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldBright
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        LinearProgressIndicator(
                            progress = { plan.progressFraction.coerceAtLeast(0.02f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = GoldBright,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            strokeCap = StrokeCap.Round
                        )

                        Text(
                            text = if (plan.isCompleted) {
                                L10n.pick(lang, "تقبّل الله منك! يمكنك بدء ختمة جديدة متى شئت.", "May Allah accept it! Start a new plan anytime.")
                            } else {
                                L10n.pick(
                                    lang,
                                    "ورد اليوم: من ص ${plan.todayStartPage} (${startMeta.primarySurahNameAr}) إلى ص ${plan.todayEndPage} (${endMeta.primarySurahNameAr}) · ${plan.pagesPerDay} صفحة/يوم",
                                    "Today: p.${plan.todayStartPage} (${startMeta.primarySurahNameEn}) → p.${plan.todayEndPage} (${endMeta.primarySurahNameEn}) · ${plan.pagesPerDay} p/day"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE7EFEA)
                        )

                        if (!plan.isCompleted) {
                            val diff = currentMushafPage - plan.todayStartPage
                            val note = when {
                                currentMushafPage > plan.todayEndPage ->
                                    L10n.pick(lang, "ما شاء الله! أنت متقدم على ورد اليوم.", "MashaAllah! You're ahead of today's goal.")
                                diff >= 0 ->
                                    L10n.pick(lang, "أنت الآن داخل ورد اليوم في ص $currentMushafPage.", "Currently reading today's portion (p.$currentMushafPage).")
                                else ->
                                    L10n.pick(lang, "اقفز إلى ص ${plan.todayStartPage} لتبدأ ورد اليوم.", "Jump to p.${plan.todayStartPage} to begin today.")
                            }
                            Text(
                                text = note,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA9C2B6)
                            )
                        }
                    }
                }

                if (!plan.isCompleted) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onJumpToPage(plan.todayStartPage) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("khatmah_jump_today_btn")
                        ) {
                            Text(
                                text = L10n.pick(lang, "لورد اليوم (ص ${plan.todayStartPage})", "Go p.${plan.todayStartPage}"),
                                maxLines = 1,
                                color = Color.White
                            )
                        }
                        Button(
                            onClick = onMarkTodayDone,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("khatmah_mark_done_btn")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = L10n.pick(lang, "إنجاز اليوم", "Complete"),
                                maxLines = 1,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                TextButton(
                    onClick = onResetPlan,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = 48.dp)
                        .testTag("khatmah_reset_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = Color(0xFFCAD4D0), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = L10n.pick(lang, "بدء ختمة جديدة من ص 1", "Restart Khatmah from p.1"),
                        color = Color(0xFFCAD4D0)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(L10n.pick(lang, "إغلاق", "Close"), color = GoldBright)
            }
        }
    )
}
