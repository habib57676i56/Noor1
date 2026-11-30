package com.example.ui.screens.ecosystem

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HadithMemorizationStore
import com.example.data.remote.LiveHadithCategory
import com.example.data.remote.LiveHadithDetail
import com.example.data.remote.LiveHadithSummary
import com.example.data.remote.NoorLiveOnlineService
import com.example.domain.hadith.HadithCollection
import com.example.domain.hadith.HadithDifficulty
import com.example.domain.hadith.HadithMemorizationTrack
import com.example.domain.hadith.SahihHadithItem
import com.example.domain.hadith.SahihainHadithCatalog
import com.example.domain.model.AppLanguage
import com.example.notifications.NoorAlarmScheduler
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import kotlinx.coroutines.launch

private enum class HadithHubTab {
    MEMORIZATION,
    SCHEDULE_REVIEW,
    HARD_EXAM,
    BUKHARI,
    MUSLIM,
    LIVE_ENCYCLOPEDIA
}

@Composable
fun LiveHadithEncyclopediaScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val scope = rememberCoroutineScope()

    val apiLang = when (lang) {
        AppLanguage.ARABIC -> "ar"
        AppLanguage.ENGLISH -> "en"
        AppLanguage.UZBEK -> "uz"
        AppLanguage.RUSSIAN -> "ru"
    }

    var activeTab by remember { mutableStateOf(HadithHubTab.MEMORIZATION) }
    var hifzProgress by remember { mutableStateOf(HadithMemorizationStore.load(context)) }
    var activeTrainerHadith by remember { mutableStateOf<SahihHadithItem?>(null) }
    var celebrationMessage by remember { mutableStateOf<String?>(null) }

    // Live HadeethEnc tab state
    var categories by remember { mutableStateOf<List<LiveHadithCategory>>(emptyList()) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var hadiths by remember { mutableStateOf<List<LiveHadithSummary>>(emptyList()) }
    var currentPage by remember { mutableIntStateOf(1) }
    var filterQuery by remember { mutableStateOf("") }

    var loadingCategories by remember { mutableStateOf(false) }
    var loadingList by remember { mutableStateOf(false) }
    var loadingDetail by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var selectedDetail by remember { mutableStateOf<LiveHadithDetail?>(null) }

    fun loadList(catId: String, page: Int, append: Boolean) {
        scope.launch {
            loadingList = true
            errorMsg = null
            NoorLiveOnlineService.fetchHadithsByCategory(apiLang, catId, page = page, perPage = 25)
                .onSuccess { list ->
                    hadiths = if (append) (hadiths + list).distinctBy { it.id } else list
                    currentPage = page
                }
                .onFailure {
                    errorMsg = L10n.pick(
                        lang,
                        "تعذّر تحميل الأحاديث من الموسوعة الحية — تأكد من الاتصال بالإنترنت",
                        "Unable to load live Hadiths — check internet connection",
                        "Hadislar yuklanmadi — internet aloqasini tekshiring"
                    )
                }
            loadingList = false
        }
    }

    fun loadCategories() {
        scope.launch {
            loadingCategories = true
            errorMsg = null
            NoorLiveOnlineService.fetchHadithCategories(apiLang)
                .onSuccess { cats ->
                    categories = cats
                    val first = cats.firstOrNull()
                    if (first != null) {
                        selectedCategoryId = first.id
                        loadList(first.id, 1, append = false)
                    }
                }
                .onFailure {
                    errorMsg = L10n.pick(
                        lang,
                        "تعذّر الاتصال بموسوعة الحديث النبوي الحية — تأكد من الإنترنت",
                        "Unable to connect to HadeethEnc live encyclopedia — check internet",
                        "Jonli Hadis ensiklopediyasiga ulanib bo'lmadi"
                    )
                }
            loadingCategories = false
        }
    }

    LaunchedEffect(activeTab, apiLang) {
        if (activeTab == HadithHubTab.LIVE_ENCYCLOPEDIA && categories.isEmpty()) {
            loadCategories()
        }
    }

    val savedCustomIds = remember(hifzProgress.customSavedHadiths) {
        hifzProgress.customSavedHadiths.map { it.id }.toSet()
    }

    val combinedPool = remember(hifzProgress.customSavedHadiths) {
        val curatedIds = SahihainHadithCatalog.curatedMemorizationHadiths.map { it.id }.toSet()
        hifzProgress.customSavedHadiths.filterNot { it.id in curatedIds } + SahihainHadithCatalog.curatedMemorizationHadiths
    }

    val visibleHadiths = remember(hadiths, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) hadiths else hadiths.filter { it.title.lowercase().contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_hadith_encyclopedia_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(
                lang,
                "الصحيحان وتحفيظ الحديث",
                "Sahih Bukhari, Muslim & Hifz",
                "Sahih Buxoriy, Muslim va Hadis Hifz",
                "Сахих Бухари, Муслим и Хадисы"
            ),
            subtitle = L10n.pick(
                lang,
                "صحيح البخاري · صحيح مسلم · جدول الحفظ ومراجعة الحُفّاظ والاختبارات الصعبة",
                "Sahih al-Bukhari · Sahih Muslim · Schedule, Memorizer Reviews & Hard Exams",
                "Sahih al-Buxoriy · Sahih Muslim · Jadval, takrorlash va qiyin imtihonlar",
                "Сахих аль-Бухари · Сахих Муслим · Расписание, повторение и сложные экзамены"
            ),
            onBack = onBack
        )

        // 6 Top Module Selector Pills
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                LiquidGlassChip(
                    label = L10n.pick(lang, "تحفيظ الحديث ✨", "Memorize ✨", "Yodlash ✨", "Заучивание ✨"),
                    selected = activeTab == HadithHubTab.MEMORIZATION,
                    onClick = { activeTab = HadithHubTab.MEMORIZATION },
                    modifier = Modifier.testTag("tab_hadith_memorization")
                )
            }
            item {
                LiquidGlassChip(
                    label = L10n.pick(lang, "الجدول والمراجعة 📅", "Schedule & Review 📅", "Jadval va Takror 📅", "График и Повтор 📅"),
                    selected = activeTab == HadithHubTab.SCHEDULE_REVIEW,
                    onClick = { activeTab = HadithHubTab.SCHEDULE_REVIEW },
                    modifier = Modifier.testTag("tab_hadith_schedule_review")
                )
            }
            item {
                LiquidGlassChip(
                    label = L10n.pick(lang, "اختبار الحُفّاظ 🔥", "Hard Exams 🔥", "Qiyin Imtihon 🔥", "Экзамен 🔥"),
                    selected = activeTab == HadithHubTab.HARD_EXAM,
                    onClick = { activeTab = HadithHubTab.HARD_EXAM },
                    modifier = Modifier.testTag("tab_hadith_hard_exam")
                )
            }
            item {
                LiquidGlassChip(
                    label = L10n.pick(lang, "صحيح البخاري", "Sahih Bukhari", "Sahih Buxoriy", "Сахих Бухари"),
                    selected = activeTab == HadithHubTab.BUKHARI,
                    onClick = { activeTab = HadithHubTab.BUKHARI },
                    modifier = Modifier.testTag("tab_sahih_bukhari")
                )
            }
            item {
                LiquidGlassChip(
                    label = L10n.pick(lang, "صحيح مسلم", "Sahih Muslim", "Sahih Muslim", "Сахих Муслим"),
                    selected = activeTab == HadithHubTab.MUSLIM,
                    onClick = { activeTab = HadithHubTab.MUSLIM },
                    modifier = Modifier.testTag("tab_sahih_muslim")
                )
            }
            item {
                LiquidGlassChip(
                    label = L10n.pick(lang, "الموسوعة الحية", "Live HadeethEnc", "Jonli Hadislar", "Энциклопедия"),
                    selected = activeTab == HadithHubTab.LIVE_ENCYCLOPEDIA,
                    onClick = { activeTab = HadithHubTab.LIVE_ENCYCLOPEDIA },
                    modifier = Modifier.testTag("tab_live_hadeethenc")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            HadithHubTab.MEMORIZATION -> {
                HadithMemorizationTab(
                    lang = lang,
                    progress = hifzProgress,
                    celebrationMessage = celebrationMessage,
                    onDismissCelebration = { celebrationMessage = null },
                    onChangeDailyGoal = { newGoal ->
                        hifzProgress = HadithMemorizationStore.setDailyGoal(context, newGoal)
                    },
                    onOpenTrainer = { hadith ->
                        activeTrainerHadith = hadith
                    }
                )
            }

            HadithHubTab.SCHEDULE_REVIEW -> {
                HadithScheduleAndReviewTab(
                    lang = lang,
                    progress = hifzProgress,
                    combinedPool = combinedPool,
                    onUpdateSchedule = { dailyGoal, hour, minute, reminderEnabled ->
                        hifzProgress = HadithMemorizationStore.updateStudySchedule(
                            context = context,
                            dailyGoal = dailyGoal,
                            studyHour = hour,
                            studyMinute = minute,
                            reminderEnabled = reminderEnabled
                        )
                        NoorAlarmScheduler.scheduleHadithHifzReminder(
                            context = context,
                            enabled = reminderEnabled,
                            hour = hour,
                            minute = minute,
                            lang = lang
                        )
                    },
                    onAddCustomHadith = { titleAr, arabicText, narratorAr, sourceAr ->
                        hifzProgress = HadithMemorizationStore.addUserCustomHadith(
                            context = context,
                            titleAr = titleAr,
                            arabicText = arabicText,
                            narratorAr = narratorAr,
                            sourceAr = sourceAr
                        )
                    },
                    onRecordReviewCheck = { hadithId, rememberedWell ->
                        hifzProgress = HadithMemorizationStore.recordReviewCheck(
                            context = context,
                            hadithId = hadithId,
                            rememberedWell = rememberedWell
                        )
                        Toast.makeText(
                            context,
                            if (rememberedWell) {
                                L10n.pick(lang, "بارك الله فيك! تم تمديد فترة المراجعة (+20 نقطة) 🌟", "Great! Next review interval extended (+20 XP) 🌟")
                            } else {
                                L10n.pick(lang, "تمت جدولته للمراجعة العاجلة غداً 🌿", "Scheduled for urgent review tomorrow 🌿")
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onOpenTrainer = { activeTrainerHadith = it },
                    onOpenHardExam = { activeTab = HadithHubTab.HARD_EXAM }
                )
            }

            HadithHubTab.HARD_EXAM -> {
                HadithHardExamTab(
                    lang = lang,
                    progress = hifzProgress,
                    combinedPool = combinedPool,
                    onExamFinished = { summary ->
                        val missedIds = summary.mistakes.map { it.question.hadith.id }.toSet()
                        hifzProgress = HadithMemorizationStore.recordHardExamResult(
                            context = context,
                            scorePercent = summary.scorePercent,
                            passed = summary.passed,
                            xpEarned = summary.xpEarned,
                            missedHadithIds = missedIds
                        )
                    },
                    onGoToReviewCenter = { activeTab = HadithHubTab.SCHEDULE_REVIEW }
                )
            }

            HadithHubTab.BUKHARI -> {
                SahihainCollectionTab(
                    collection = HadithCollection.BUKHARI,
                    lang = lang,
                    memorizedIds = hifzProgress.memorizedIds,
                    savedCustomIds = savedCustomIds,
                    onStartMemorizing = { activeTrainerHadith = it },
                    onBookmarkForMemorization = { item ->
                        hifzProgress = HadithMemorizationStore.saveToPersonalMemorizationList(context, item)
                    }
                )
            }

            HadithHubTab.MUSLIM -> {
                SahihainCollectionTab(
                    collection = HadithCollection.MUSLIM,
                    lang = lang,
                    memorizedIds = hifzProgress.memorizedIds,
                    savedCustomIds = savedCustomIds,
                    onStartMemorizing = { activeTrainerHadith = it },
                    onBookmarkForMemorization = { item ->
                        hifzProgress = HadithMemorizationStore.saveToPersonalMemorizationList(context, item)
                    }
                )
            }

            HadithHubTab.LIVE_ENCYCLOPEDIA -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (categories.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories, key = { it.id }) { cat ->
                                LiquidGlassChip(
                                    label = "${cat.title} (${cat.hadithsCount})",
                                    selected = selectedCategoryId == cat.id,
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        filterQuery = ""
                                        loadList(cat.id, 1, append = false)
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = {
                            Text(L10n.pick(lang, "تصفية الأحاديث بالعنوان...", "Filter hadiths by title...", "Hadislarni sarlavha bo'yicha saralash..."))
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (loadingCategories || loadingDetail) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GoldPrimary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (errorMsg != null) {
                        item {
                            LiquidGlassCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(text = errorMsg.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                                    OutlinedButton(onClick = { loadCategories() }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(L10n.pick(lang, "إعادة المحاولة", "Retry", "Qayta urinish"))
                                    }
                                }
                            }
                        }
                    }

                    items(visibleHadiths, key = { it.id }) { item ->
                        LiquidGlassCard(
                            onClick = {
                                scope.launch {
                                    loadingDetail = true
                                    NoorLiveOnlineService.fetchHadithDetail(apiLang, item.id)
                                        .onSuccess { selectedDetail = it }
                                        .onFailure {
                                            Toast.makeText(
                                                context,
                                                L10n.pick(lang, "تعذّر فتح شرح الحديث", "Unable to open Hadith detail", "Hadis tafsiloti ochilmadi"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    loadingDetail = false
                                }
                            },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = noorColors.goldAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (hadiths.isNotEmpty() && selectedCategoryId != null) {
                        item {
                            OutlinedButton(
                                onClick = {
                                    if (!loadingList) {
                                        loadList(selectedCategoryId!!, currentPage + 1, append = true)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                if (loadingList) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = GoldPrimary)
                                } else {
                                    Text(L10n.pick(lang, "تحميل المزيد من الأحاديث", "Load More Hadiths", "Ko'proq hadis yuklash"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Interactive Gentle Hadith Memorization Trainer Modal
    activeTrainerHadith?.let { trainerItem ->
        HadithMemorizationTrainerDialog(
            hadith = trainerItem,
            lang = lang,
            alreadyMemorized = trainerItem.id in hifzProgress.memorizedIds,
            onDismiss = { activeTrainerHadith = null },
            onCompletedMemorization = { stars ->
                val wasMem = trainerItem.id in hifzProgress.memorizedIds
                hifzProgress = HadithMemorizationStore.markMemorizedOrReviewed(
                    context = context,
                    hadith = trainerItem,
                    earnedStars = stars
                )
                activeTrainerHadith = null
                celebrationMessage = if (wasMem) {
                    L10n.pick(
                        lang,
                        "بارك الله في مراجعتك! ثبت الله حفظك وزادك نوراً (+15 نقطة) ✨",
                        "Blessed review! May Allah keep your memorization firm (+15 XP) ✨"
                    )
                } else {
                    L10n.pick(
                        lang,
                        "ما شاء الله تبارك الله! أتممت حفظ حديث «${trainerItem.titleAr}» — نضّر الله وجهك 🌟",
                        "MashaAllah! You memorized \"${trainerItem.titleEn}\" — may Allah illuminate your heart 🌟"
                    )
                }
                activeTab = HadithHubTab.MEMORIZATION
            }
        )
    }

    // HadeethEnc Live Detail Dialog (with 1-tap Memorize button!)
    selectedDetail?.let { detail ->
        AlertDialog(
            onDismissRequest = { selectedDetail = null },
            title = {
                Text(text = detail.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (detail.grade.isNotBlank() || detail.attribution.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldPrimary.copy(alpha = 0.14f))
                                .border(1.dp, EmeraldPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = listOf(detail.grade, detail.attribution).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                    }

                    if (detail.arabicText.isNotBlank()) {
                        Text(
                            text = detail.arabicText,
                            fontFamily = AmiriFontFamily,
                            fontSize = 19.sp,
                            lineHeight = 32.sp
                        )
                    }

                    if (detail.hadithText.isNotBlank() && detail.hadithText != detail.arabicText) {
                        Text(
                            text = detail.hadithText,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp
                        )
                    }

                    if (detail.explanation.isNotBlank()) {
                        Text(
                            text = L10n.pick(lang, "الشرح:", "Explanation:", "Sharh:"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        Text(
                            text = detail.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 20.sp
                        )
                    }

                    if (detail.hints.isNotEmpty()) {
                        Text(
                            text = L10n.pick(lang, "الفوائد المستنبطة:", "Key Benefits:", "Asosiy foydalar:"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        detail.hints.forEachIndexed { idx, hint ->
                            Text(
                                text = "${idx + 1}. $hint",
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 19.sp
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val customItem = SahihHadithItem(
                                id = "live_${detail.id}",
                                collection = if (detail.attribution.contains("مسلم") || detail.attribution.contains("Muslim", true)) {
                                    HadithCollection.MUSLIM
                                } else {
                                    HadithCollection.BUKHARI
                                },
                                hadithNumber = detail.id.toIntOrNull() ?: 0,
                                bookNumber = 0,
                                bookTitleAr = detail.attribution.ifBlank { "الموسوعة النبوية" },
                                titleAr = detail.title,
                                titleEn = detail.title,
                                arabicText = detail.arabicText.ifBlank { detail.hadithText },
                                translationEn = if (detail.hadithText != detail.arabicText) detail.hadithText else "",
                                gradeAr = detail.grade.ifBlank { "صحيح" },
                                benefitAr = detail.hints.firstOrNull().orEmpty(),
                                track = HadithMemorizationTrack.CHARACTER,
                                difficulty = HadithDifficulty.MEDIUM
                            )
                            hifzProgress = HadithMemorizationStore.saveToPersonalMemorizationList(context, customItem)
                            selectedDetail = null
                            activeTrainerHadith = customItem
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L10n.pick(lang, "احفظ هذا الحديث الآن ✨", "Memorize This Hadith ✨"), fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Hadith", "${detail.hadithText}\n[${detail.grade} - ${detail.attribution}]"))
                                Toast.makeText(context, L10n.pick(lang, "تم النسخ", "Copied", "Nusxalandi"), Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L10n.pick(lang, "نسخ", "Copy", "Nusxa"))
                        }
                        OutlinedButton(
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${detail.title}\n\n${detail.hadithText}\n(${detail.grade} · ${detail.attribution})"
                                    )
                                }
                                context.startActivity(Intent.createChooser(share, "NOOR"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(L10n.pick(lang, "مشاركة", "Share", "Ulashish"))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedDetail = null }) {
                    Text(L10n.pick(lang, "إغلاق", "Close", "Yopish"))
                }
            }
        )
    }
}
