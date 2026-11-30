package com.example.ui.screens.ecosystem

import android.app.TimePickerDialog
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HadithHifzProgress
import com.example.domain.hadith.HadithReviewItem
import com.example.domain.hadith.HadithScheduleEngine
import com.example.domain.hadith.SahihHadithItem
import com.example.domain.model.AppLanguage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.i18n.L10n
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning

@Composable
fun HadithScheduleAndReviewTab(
    lang: AppLanguage,
    progress: HadithHifzProgress,
    combinedPool: List<SahihHadithItem>,
    onUpdateSchedule: (dailyGoal: Int, hour: Int, minute: Int, reminderEnabled: Boolean) -> Unit,
    onAddCustomHadith: (titleAr: String, arabicText: String, narratorAr: String, sourceAr: String) -> Unit,
    onRecordReviewCheck: (hadithId: String, rememberedWell: Boolean) -> Unit,
    onOpenTrainer: (SahihHadithItem) -> Unit,
    onOpenHardExam: () -> Unit
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current

    var showAddHadithDialog by remember { mutableStateOf(false) }
    var showDueOnly by remember { mutableStateOf(false) }

    val schedulePlan = remember(combinedPool, progress) {
        HadithScheduleEngine.buildMemorizationSchedule(combinedPool, progress)
    }
    val reviewQueue = remember(combinedPool, progress) {
        HadithScheduleEngine.computeReviewQueue(combinedPool, progress)
    }
    val dueCount = remember(reviewQueue) { reviewQueue.count { it.isDueNow } }
    val urgentCount = remember(reviewQueue) { reviewQueue.count { it.isWeakPriority } }
    val displayedReviews = remember(reviewQueue, showDueOnly) {
        if (showDueOnly) reviewQueue.filter { it.isDueNow } else reviewQueue
    }

    val studyTimeFormatted = remember(progress.studyHour, progress.studyMinute) {
        HadithScheduleEngine.formatStudyTime(progress.studyHour, progress.studyMinute)
    }

    fun openTimePicker() {
        TimePickerDialog(
            context,
            { _, pickedHour, pickedMinute ->
                onUpdateSchedule(
                    progress.dailyGoal,
                    pickedHour,
                    pickedMinute,
                    progress.studyReminderEnabled
                )
            },
            progress.studyHour,
            progress.studyMinute,
            true
        ).show()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("hadith_schedule_review_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. SMART SCHEDULE & STUDY TIME PLANNER CARD
        item {
            LiquidGlassCard(strong = true, goldBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "جدول الحفظ وموعد الورد اليومي",
                                    "Daily Memorization Schedule & Time"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "إذا حفظت ${schedulePlan.dailyGoal} حديث يومياً الساعة $studyTimeFormatted ← يُختم ${schedulePlan.estimatedFinishDateAr}",
                                    "At ${schedulePlan.dailyGoal}/day at $studyTimeFormatted -> finish by ${schedulePlan.estimatedFinishDateEn}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Daily Pace Selector (1 / 2 / 3 / 5 Hadiths/day)
                Text(
                    text = L10n.pick(lang, "عدد الأحاديث في الورد اليومي:", "Hadiths per day:"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3, 5).forEach { pace ->
                        LiquidGlassChip(
                            label = L10n.pick(lang, "$pace / يوم", "$pace/day"),
                            selected = progress.dailyGoal == pace,
                            onClick = {
                                onUpdateSchedule(
                                    pace,
                                    progress.studyHour,
                                    progress.studyMinute,
                                    progress.studyReminderEnabled
                                )
                            },
                            modifier = Modifier.testTag("schedule_pace_$pace")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Exact Study Time Presets + Custom Time Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(lang, "وقت الحفظ اليومي: $studyTimeFormatted", "Study Time: $studyTimeFormatted"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { openTimePicker() },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pick_hadith_study_time_btn")
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L10n.pick(lang, "تحديد الوقت", "Set Time"), fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presets = listOf(
                        Triple(6, 0, L10n.pick(lang, "06:00 بعد الفجر", "06:00 Fajr")),
                        Triple(16, 30, L10n.pick(lang, "16:30 بعد العصر", "16:30 Asr")),
                        Triple(20, 30, L10n.pick(lang, "20:30 بعد العشاء", "20:30 Isha"))
                    )
                    items(presets) { (h, m, label) ->
                        LiquidGlassChip(
                            label = label,
                            selected = progress.studyHour == h && progress.studyMinute == m,
                            onClick = {
                                onUpdateSchedule(
                                    progress.dailyGoal,
                                    h,
                                    m,
                                    progress.studyReminderEnabled
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Daily Background Reminder Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldPrimary.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = if (progress.studyReminderEnabled) SemanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, "تنبيه يومي تلقائي لموعد الحفظ", "Daily Study Reminder Alarm"),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "ينبّهك كل يوم الساعة $studyTimeFormatted للالتزام بجدولك",
                                    "Notifies you daily at $studyTimeFormatted"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = progress.studyReminderEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSchedule(
                                progress.dailyGoal,
                                progress.studyHour,
                                progress.studyMinute,
                                enabled
                            )
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = EmeraldDeep, checkedTrackColor = GoldPrimary),
                        modifier = Modifier.testTag("toggle_hadith_schedule_alarm")
                    )
                }
            }
        }

        // 2. UPCOMING SCHEDULED DAYS TIMELINE ("احفظ كذا في وقت كذا")
        if (schedulePlan.upcomingDays.isNotEmpty()) {
            item {
                Text(
                    text = L10n.pick(
                        lang,
                        "📅 جدول الأيام القادمة (متبقّي ${schedulePlan.remainingToMemorize} حديث · ${schedulePlan.totalDaysNeeded} يوم)",
                        "📅 Upcoming Schedule (${schedulePlan.remainingToMemorize} remaining · ${schedulePlan.totalDaysNeeded} days)"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = noorColors.goldAccent
                )
            }

            items(schedulePlan.upcomingDays, key = { "sched_day_${it.dayOffset}" }) { day ->
                LiquidGlassCard(goldBorder = day.isToday) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L10n.pick(lang, day.dateLabelAr, day.dateLabelEn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (day.isToday) GoldPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(GoldPrimary.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "⏰ ${day.timeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    day.hadithsToMemorize.forEachIndexed { idx, item ->
                        if (idx > 0) Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, item.titleAr, item.titleEn),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.sourceCitation(lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onOpenTrainer(item) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (day.isToday) GoldPrimary else EmeraldPrimary,
                                    contentColor = if (day.isToday) EmeraldDeep else Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = L10n.pick(lang, "ابدأ", "Start"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. ADD EXTRA HADITH / PROPHETIC DUA / SUNNAH MATN CARD
        item {
            LiquidGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.AddCircle,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "أضف حديثاً أو متناً إضافياً لجدولك",
                                "Add Extra Hadith or Sunnah Matn"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "احفظ أي حديث إضافي أو دعاء نبوي أو متن علمي وادخله فوراً في جدولك ومراجعتك واختباراتك",
                                "Add any extra Hadith, Prophetic Dua, or text into your schedule, review queue, and hard exams"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { showAddHadithDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_custom_hadith_btn")
                ) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = L10n.pick(lang, "+ إضافة حديث أو متن جديد للحفظ", "+ Add Custom Hadith / Matn"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 4. DEDICATED MEMORIZERS' SPACED-REPETITION REVIEW CENTER
        item {
            LiquidGlassCard(strong = true, goldBorder = urgentCount > 0 || dueCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.pick(lang, "مركز مراجعة الحُفّاظ 🧠", "Memorizers' Review Center 🧠"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = noorColors.goldAccent
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "تكرار متباعد علمي (1 ← 3 ← 7 ← 14 ← 30 ← 60 يوماً) لتثبيت الحديث مدى الحياة",
                                "Scientific spaced repetition (1 -> 3 -> 7 -> 14 -> 30 -> 60 days)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3 KPI Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReviewKpiPill(
                        label = L10n.pick(lang, "مستحق اليوم", "Due Today"),
                        value = "$dueCount",
                        accent = if (dueCount > 0) SemanticWarning else SemanticSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    ReviewKpiPill(
                        label = L10n.pick(lang, "تثبيت عاجل", "Urgent"),
                        value = "$urgentCount",
                        accent = if (urgentCount > 0) SemanticError else EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    ReviewKpiPill(
                        label = L10n.pick(lang, "محفوظاتك", "Memorized"),
                        value = "${progress.memorizedIds.size}",
                        accent = GoldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "الكل (${reviewQueue.size})", "All (${reviewQueue.size})"),
                            selected = !showDueOnly,
                            onClick = { showDueOnly = false }
                        )
                        LiquidGlassChip(
                            label = L10n.pick(lang, "مستحق ($dueCount)", "Due ($dueCount)"),
                            selected = showDueOnly,
                            onClick = { showDueOnly = true }
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenHardExam,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("jump_to_hard_exam_btn")
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L10n.pick(lang, "اختبار صعب", "Hard Exam"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (displayedReviews.isEmpty()) {
            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = SemanticSuccess,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (reviewQueue.isEmpty()) {
                                L10n.pick(
                                    lang,
                                    "ابدأ بحفظ أول حديث من الجدول أعلاه ليظهر هنا في خطة مراجعة الحُفّاظ المتباعدة 🌿",
                                    "Memorize your first Hadith above to unlock your spaced-repetition review queue 🌿"
                                )
                            } else {
                                L10n.pick(
                                    lang,
                                    "ما شاء الله! لا توجد مراجعات متأخرة اليوم — يمكنك خوض اختبار الحُفّاظ الصعب للتحدي 🔥",
                                    "MashaAllah! No overdue reviews today — try the Hard Hafiz Exam for a challenge 🔥"
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(displayedReviews, key = { "rev_${it.hadith.id}" }) { revItem ->
                HadithReviewQueueCard(
                    item = revItem,
                    lang = lang,
                    onRecite = { onOpenTrainer(revItem.hadith) },
                    onMarkSolid = { onRecordReviewCheck(revItem.hadith.id, true) },
                    onMarkNeedsRepeat = { onRecordReviewCheck(revItem.hadith.id, false) }
                )
            }
        }
    }

    if (showAddHadithDialog) {
        AddCustomHadithDialog(
            lang = lang,
            onDismiss = { showAddHadithDialog = false },
            onSave = { title, matn, narrator, source ->
                onAddCustomHadith(title, matn, narrator, source)
                showAddHadithDialog = false
                Toast.makeText(
                    context,
                    L10n.pick(lang, "تمت إضافة الحديث إلى جدولك ومراجعتك ✨", "Added to your schedule & review list ✨"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

@Composable
private fun ReviewKpiPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HadithReviewQueueCard(
    item: HadithReviewItem,
    lang: AppLanguage,
    onRecite: () -> Unit,
    onMarkSolid: () -> Unit,
    onMarkNeedsRepeat: () -> Unit
) {
    val badgeColor = when {
        item.isWeakPriority -> SemanticError
        item.isDueNow -> SemanticWarning
        else -> SemanticSuccess
    }
    LiquidGlassCard(
        goldBorder = item.isWeakPriority || item.isDueNow,
        modifier = Modifier.testTag("review_item_${item.hadith.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = L10n.pick(lang, item.hadith.titleAr, item.hadith.titleEn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = L10n.pick(lang, item.statusLabelAr, item.statusLabelEn),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.hadith.arabicText,
            fontFamily = AmiriFontFamily,
            fontSize = 18.sp,
            lineHeight = 30.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = L10n.pick(
                    lang,
                    "قوة الحفظ: ${item.strengthPercent}% · مستوى ${item.masteryLevel}/5",
                    "Memory Strength: ${item.strengthPercent}% · Lv.${item.masteryLevel}/5"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { item.strengthPercent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = badgeColor
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRecite,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(L10n.pick(lang, "تسميع", "Recite"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onMarkSolid,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(L10n.pick(lang, "أتقنته ✓", "Solid ✓"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onMarkNeedsRepeat,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(L10n.pick(lang, "غداً", "Retry"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AddCustomHadithDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (titleAr: String, arabicText: String, narratorAr: String, sourceAr: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var matn by remember { mutableStateOf("") }
    var narrator by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(L10n.pick(lang, "صحيح البخاري / حفظ شخصي", "Personal Hifz Addition")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = L10n.pick(lang, "إضافة حديث أو متن إضافي للحفظ", "Add Custom Hadith / Matn"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(L10n.pick(lang, "عنوان الحديث أو المتن", "Title")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_hadith_title_input")
                )
                OutlinedTextField(
                    value = matn,
                    onValueChange = { matn = it },
                    label = { Text(L10n.pick(lang, "نص الحديث بالعربية (مطلوب) *", "Arabic Hadith / Matn Text *")) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_hadith_matn_input")
                )
                OutlinedTextField(
                    value = narrator,
                    onValueChange = { narrator = it },
                    label = { Text(L10n.pick(lang, "الصحابي الراوي (اختياري)", "Companion Narrator (optional)")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text(L10n.pick(lang, "المصدر / التخريج", "Source / Attribution")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (matn.trim().isNotEmpty()) {
                        onSave(title, matn, narrator, source)
                    }
                },
                enabled = matn.trim().length >= 6,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                modifier = Modifier.testTag("confirm_save_custom_hadith_btn")
            ) {
                Text(L10n.pick(lang, "حفظ وإدراج في الجدول ✨", "Save to Schedule ✨"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إلغاء", "Cancel"))
            }
        }
    )
}
